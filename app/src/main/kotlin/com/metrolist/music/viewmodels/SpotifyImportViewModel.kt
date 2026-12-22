package com.metrolist.music.viewmodels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.utils.spotify.SpotifyExportParser
import com.metrolist.music.utils.spotify.SpotifyExportPlaylist
import com.metrolist.music.utils.spotify.SpotifyExportTooLargeException
import com.metrolist.music.utils.spotify.SpotifyExportTrack
import com.metrolist.music.utils.spotify.SpotifyTrackMatcher
import com.metrolist.music.utils.spotify.findSpotifySong
import com.metrolist.music.utils.spotify.mapSpotifyTracks
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.URI
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlin.math.min

@HiltViewModel
class SpotifyImportViewModel @Inject constructor(
    private val database: MusicDatabase,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SpotifyImportUiState())
    val uiState = mutableUiState.asStateFlow()

    private data class StagedPlaylist(
        val export: SpotifyExportPlaylist,
        val outcomes: MutableList<SpotifyImportTrackOutcome?>,
    )

    // Staging mutates only on the main dispatcher. Searches alone run on IO.
    private val staged = mutableMapOf<String, StagedPlaylist>()
    private val playlistJobs = mutableMapOf<String, Job>()
    private val playlistRetryJobs = mutableMapOf<String, Job>()
    private val artworkByPlaylistName = mutableMapOf<String, String>()
    private val searchCache = mutableMapOf<String, Deferred<SpotifyImportTrackOutcome>>()
    private val cacheMutex = Mutex()
    private val searchConcurrency = 8
    private val searchPermits = Semaphore(searchConcurrency)
    private val consecutiveSearchFailures = AtomicInteger()
    private var activeReads = 0

    fun importUri(uri: Uri) {
        readExport {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: uri.lastPathSegment.orEmpty()
            val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException()
            input to name
        }
    }

    fun importFile(file: File, name: String = file.name) {
        readExport(open = {
            if (file.length() > SpotifyExportParser.MAX_BYTES) throw SpotifyExportTooLargeException()
            file.inputStream() to name
        }, cleanup = { cleanupOwnedExport(file) })
    }

    fun importBytes(bytes: ByteArray, fileName: String) {
        readExport {
            if (bytes.size > SpotifyExportParser.MAX_BYTES) throw SpotifyExportTooLargeException()
            ByteArrayInputStream(bytes) to fileName
        }
    }

    private fun stageImports(playlists: List<SpotifyExportPlaylist>) {
        val added = playlists.filter { export ->
            staged.values.none { it.export.fingerprint == export.fingerprint }
        }.distinctBy { it.fingerprint }.map { export ->
            val id = UUID.randomUUID().toString()
            staged[id] = StagedPlaylist(export, MutableList(export.tracks.size) { null })
            SpotifyImportPlaylist(
                id = id,
                name = if (export.name.trim().equals("Liked", ignoreCase = true)) {
                    context.getString(com.metrolist.music.R.string.spotify_exportify_liked_playlist_name)
                } else export.name,
                sourceName = export.name,
                total = export.tracks.size,
                coverThumbnails = export.tracks.take(4).mapNotNull { it.albumArtworkUrl },
                spotifyArtworkUrl = artworkByPlaylistName[playlistNameKey(export.name)],
                tracks = previewTracks(staged.getValue(id)),
                phase = if (export.invalid) SpotifyImportPhase.FAILED else SpotifyImportPhase.PENDING,
            )
        }
        mutableUiState.update { it.copy(playlists = it.playlists + added) }
        added.filter { it.phase != SpotifyImportPhase.FAILED }.forEach { resolve(it.id) }
    }

    private fun readExport(cleanup: (() -> Unit)? = null, open: () -> Pair<InputStream, String>) {
        activeReads++
        mutableUiState.update { it.copy(reading = true, error = null) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val (input, name) = open()
                    input.use { SpotifyExportParser.parse(it, name) }
                }
                // An export completed during saving waits for that transaction before staging.
                uiState.first { !it.saving }
                stageImports(result.playlists)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableUiState.update {
                    it.copy(error = when (error) {
                        is SpotifyExportTooLargeException -> SpotifyImportError.FILE_TOO_LARGE
                        is IllegalArgumentException -> SpotifyImportError.INVALID_FILE
                        else -> SpotifyImportError.READ_FAILED
                    })
                }
            } finally {
                if (cleanup != null) withContext(NonCancellable + Dispatchers.IO) { cleanup() }
                activeReads--
                mutableUiState.update { it.copy(reading = activeReads > 0) }
            }
        }
    }

    private fun cleanupOwnedExport(file: File) {
        runCatching {
            val root = File(context.cacheDir, "exportify").canonicalFile
            val target = file.canonicalFile
            if (target.toPath().startsWith(root.toPath()) && target != root) {
                target.delete()
                target.parentFile?.takeUnless { it == root }?.delete()
            }
        }
    }

    private fun resolve(id: String) {
        val playlist = staged[id] ?: return
        playlistJobs[id]?.cancel()
        playlistJobs[id] = viewModelScope.launch {
            updateCard(id) { it.copy(phase = SpotifyImportPhase.RESOLVING) }
            playlist.export.tracks.indices.filter { playlist.outcomes[it] == null }.asFlow()
                .mapSpotifyTracks(searchConcurrency) { index -> index to resolveTrack(playlist.export.tracks[index]) }
                .collect { (index, outcome) ->
                    playlist.outcomes[index] = outcome
                    updateCard(id) {
                        SpotifyImportStatePolicy.recordResolvedTrack(
                            current = it,
                            sourceTracks = playlist.export.tracks,
                            outcomes = playlist.outcomes,
                            index = index,
                        )
                    }
                }
            updateCard(id) { it.copy(phase = SpotifyImportPhase.READY) }
            if (playlist.outcomes.any { it !is SpotifyImportTrackOutcome.Matched }) {
                scheduleUnmatchedRetries(id)
            }
        }
    }

    private fun scheduleUnmatchedRetries(id: String) {
        if (playlistRetryJobs[id]?.isActive == true) return
        playlistRetryJobs[id] = viewModelScope.launch {
            var pause = 3_000L
            while (true) {
                delay(pause)
                val playlist = staged[id] ?: return@launch
                val retryGroups = playlist.outcomes.indices
                    .filter { playlist.outcomes[it] !is SpotifyImportTrackOutcome.Matched }
                    .groupBy { trackKey(playlist.export.tracks[it]) }
                    .values.toList()
                if (retryGroups.isEmpty()) return@launch
                consecutiveSearchFailures.set(0)
                retryGroups.asFlow().mapSpotifyTracks(searchConcurrency) { indices ->
                    indices to resolveTrack(playlist.export.tracks[indices.first()], retry = true)
                }.collect { (indices, outcome) ->
                    indices.forEach { index -> playlist.outcomes[index] = outcome }
                    updateCard(id) { current ->
                        SpotifyImportStatePolicy.refreshResolvedTracks(
                            current = current,
                            sourceTracks = playlist.export.tracks,
                            outcomes = playlist.outcomes,
                        )
                    }
                    if (outcome is SpotifyImportTrackOutcome.Matched) {
                        persistResolvedTrack(id, indices.first(), outcome.song)
                    }
                }
                pause = (pause * 2).coerceAtMost(300_000L)
            }
        }
    }

    fun setPlaylistArtwork(playlistName: String, artworkUrl: String) {
        if (!isSpotifyArtworkUrl(artworkUrl)) return
        val key = playlistNameKey(playlistName)
        if (key.isBlank()) return
        artworkByPlaylistName[key] = artworkUrl
        mutableUiState.update { state ->
            state.copy(
                playlists = state.playlists.map { playlist ->
                    if (playlistNameKey(playlist.sourceName) == key) {
                        playlist.copy(spotifyArtworkUrl = artworkUrl)
                    } else playlist
                },
            )
        }
    }

    private fun previewTracks(playlist: StagedPlaylist): List<SpotifyImportTrack> =
        SpotifyImportStatePolicy.previewTracks(playlist.export.tracks, playlist.outcomes)

    private fun playlistNameKey(name: String) =
        name.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)

    private suspend fun resolveTrack(track: SpotifyExportTrack, retry: Boolean = false): SpotifyImportTrackOutcome {
        if (track.title.isBlank() || track.artists.isEmpty()) return SpotifyImportTrackOutcome.Unmatched
        val key = trackKey(track)
        val deferred = cacheMutex.withLock {
            if (retry && searchCache[key]?.isCompleted == true) searchCache.remove(key)
            searchCache.getOrPut(key) {
                viewModelScope.async(Dispatchers.IO) {
                    searchPermits.withPermit { search(track, titleFirst = retry) }
                }
            }
        }
        return deferred.await()
    }

    private suspend fun persistResolvedTrack(playlistId: String, position: Int, song: SongItem) {
        val savedId = mutableUiState.value.playlists.firstOrNull { it.id == playlistId }?.savedPlaylistId ?: return
        database.withTransaction {
            if (playlistSongMaps(savedId, 0).none { it.songId == song.id }) {
                insert(song.toMediaMetadata())
                insert(PlaylistSongMap(playlistId = savedId, songId = song.id, position = position))
            }
        }
    }

    private suspend fun search(track: SpotifyExportTrack, titleFirst: Boolean): SpotifyImportTrackOutcome {
        // Stop thousands of doomed requests when connectivity or the search service fails.
        if (consecutiveSearchFailures.get() >= 6) return SpotifyImportTrackOutcome.Failed
        repeat(2) { attempt ->
            try {
                val song = findSpotifySong(track, titleFirst = titleFirst)
                consecutiveSearchFailures.set(0)
                return song?.let { SpotifyImportTrackOutcome.Matched(it) } ?: SpotifyImportTrackOutcome.Unmatched
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (attempt == 0) delay(250)
            }
        }
        consecutiveSearchFailures.incrementAndGet()
        return SpotifyImportTrackOutcome.Failed
    }

    fun remove(id: String) {
        if (mutableUiState.value.saving) return
        playlistJobs.remove(id)?.cancel()
        playlistRetryJobs.remove(id)?.cancel()
        staged.remove(id)
        mutableUiState.update { it.copy(playlists = it.playlists.filterNot { card -> card.id == id }) }
        if (staged.isEmpty()) {
            viewModelScope.launch {
                cacheMutex.withLock {
                    searchCache.values.forEach { it.cancel() }
                    searchCache.clear()
                }
            }
        }
    }

    fun clearError() = mutableUiState.update { it.copy(error = null) }

    fun saveReadyPlaylists() {
        if (!mutableUiState.value.canSave) return
        val cards = mutableUiState.value.playlists.filter { it.phase == SpotifyImportPhase.READY && it.matched > 0 }
        mutableUiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val saved = mutableMapOf<String, PlaylistEntity>()
                cards.forEach { card ->
                    saved[card.id] = PlaylistEntity(
                        name = card.name,
                        isLocal = true,
                        bookmarkedAt = currentLocalDateTime(),
                        thumbnailUrl = cachePlaylistArtwork(card),
                    )
                }
                database.withTransaction {
                    cards.forEach { card ->
                        val entity = saved.getValue(card.id)
                        insert(entity)
                        staged.getValue(card.id).outcomes.forEachIndexed { index, result ->
                            val outcome = result as? SpotifyImportTrackOutcome.Matched ?: return@forEachIndexed
                            insert(outcome.song.toMediaMetadata())
                            insert(PlaylistSongMap(playlistId = entity.id, songId = outcome.song.id, position = index))
                        }
                    }
                }
                // The save flag blocks edits/imports until the transaction and UI state agree.
                mutableUiState.update {
                    it.copy(
                        saving = false,
                        savedCount = it.savedCount + saved.size,
                        playlists = it.playlists.map { card -> saved[card.id]?.let { entity ->
                            card.copy(phase = SpotifyImportPhase.SAVED, savedPlaylistId = entity.id)
                        } ?: card },
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableUiState.update { it.copy(saving = false, error = SpotifyImportError.SAVE_FAILED) }
            }
        }
    }

    private suspend fun cachePlaylistArtwork(playlist: SpotifyImportPlaylist): String? = withContext(Dispatchers.IO) {
        val artwork = playlist.spotifyArtworkUrl?.let { url -> loadSpotifyArtwork(url) }
            ?: createTrackMosaic(playlist.coverThumbnails)
        if (artwork == null) return@withContext null

        val directory = File(context.filesDir, "playlist_covers")
        if (!directory.exists() && !directory.mkdirs()) return@withContext null
        val file = File(directory, "spotify_${playlist.id}.jpg")
        try {
            file.outputStream().buffered().use { output ->
                check(artwork.compress(Bitmap.CompressFormat.JPEG, 92, output))
            }
            Uri.fromFile(file).toString()
        } catch (error: CancellationException) {
            file.delete()
            throw error
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    private suspend fun loadSpotifyArtwork(url: String): Bitmap? {
        if (!isSpotifyArtworkUrl(url)) return null
        return try {
            context.imageLoader.execute(
                ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .build(),
            ).image?.toBitmap()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun createTrackMosaic(urls: List<String>): Bitmap? {
        if (urls.isEmpty()) return null
        val images = mutableListOf<Bitmap>()
        for (url in urls.take(4)) loadSpotifyArtwork(url)?.let(images::add)
        if (images.isEmpty()) return null

        val size = 512
        val cellSize = size / 2
        val mosaic = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(mosaic)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        repeat(4) { index ->
            val image = images[index % images.size]
            val side = min(image.width, image.height)
            val source = Rect(
                (image.width - side) / 2,
                (image.height - side) / 2,
                (image.width + side) / 2,
                (image.height + side) / 2,
            )
            val left = (index % 2) * cellSize
            val top = (index / 2) * cellSize
            canvas.drawBitmap(image, source, Rect(left, top, left + cellSize, top + cellSize), paint)
        }
        return mosaic
    }

    private fun updateCard(id: String, transform: (SpotifyImportPlaylist) -> SpotifyImportPlaylist) {
        mutableUiState.update { state ->
            state.copy(playlists = state.playlists.map { if (it.id == id) transform(it) else it })
        }
    }

    private fun trackKey(track: SpotifyExportTrack) = SpotifyTrackMatcher.cacheKey(track)

    private fun isSpotifyArtworkUrl(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            (host == "scdn.co" || host.endsWith(".scdn.co") || host.endsWith(".spotifycdn.com"))
    }
}
