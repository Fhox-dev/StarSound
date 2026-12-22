/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.playback

import com.metrolist.innertube.respectOfflineMode

import android.content.Context
import android.net.ConnectivityManager
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.innertube.YouTube
import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.constants.AudioQualityKey
import com.metrolist.music.constants.MuzzaPlayerLogicKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.FormatEntity
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.di.DownloadCache
import com.metrolist.music.utils.NetworkConnectivityObserver
import com.metrolist.music.utils.OfflineArtwork
import com.metrolist.music.utils.PerformanceModes
import com.metrolist.music.utils.YTPlayerUtils
import com.metrolist.music.utils.enumPreference
import com.metrolist.music.utils.preference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.playlistCoverKey
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import timber.log.Timber
import java.time.LocalDateTime
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Singleton

// Request metadata survives a process restart and is replaced by a manual download of the same ID.
private const val AutomaticDownloadPrefix = "\u0000starsound:auto\u0000"
private const val WaitingForWifi = 431

internal val Download.notificationTitle: String
    get() = request.data.decodeToString().removePrefix(AutomaticDownloadPrefix)

@Singleton
class DownloadUtil
@Inject
constructor(
    @ApplicationContext private val context: Context,
    val database: MusicDatabase,
    val databaseProvider: DatabaseProvider,
    @DownloadCache val downloadCache: SimpleCache,
) {
    private val TAG = "DownloadUtil"
    private val connectivityManager = context.getSystemService<ConnectivityManager>()!!
    private val audioQuality by enumPreference(context, AudioQualityKey, AudioQuality.AUTO)
    private val muzzaPlayerLogicEnabled by preference(context, MuzzaPlayerLogicKey, true)
    private val songUrlCache = HashMap<String, Pair<String, Long>>()
    private val network = NetworkConnectivityObserver(context)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val downloads = MutableStateFlow<Map<String, Download>>(emptyMap())
    val artworkRevision = MutableStateFlow(0)
    private val artworkMutex = Mutex()

    /** Cancelling a playlist must leave previously completed tracks on the device. */
    fun cancelPendingDownloads(ids: Iterable<String>) {
        for (id in ids.distinct()) {
            when (downloads.value[id]?.state) {
                Download.STATE_QUEUED, Download.STATE_DOWNLOADING ->
                    DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, id, false)
            }
        }
    }

    fun enqueueAutomaticDownload(id: String, title: String) {
        // Never turn a user's manual request into a Wi-Fi-only one.
        when (downloads.value[id]?.state) {
            Download.STATE_COMPLETED, Download.STATE_QUEUED, Download.STATE_DOWNLOADING, Download.STATE_STOPPED -> return
        }
        val request = DownloadRequest.Builder(id, id.toUri())
            .setCustomCacheKey(id)
            .setData((AutomaticDownloadPrefix + title).encodeToByteArray())
            .build()
        val wait = PerformanceModes.value.wifiDownloads && !network.isWifiConnected()
        DownloadService.sendAddDownload(
            context, ExoDownloadService::class.java, request,
            if (wait) WaitingForWifi else Download.STOP_REASON_NONE, false,
        )
    }

    private val dataSourceFactory =
        ResolvingDataSource.Factory(
            OkHttpDataSource.Factory(
                OkHttpClient.Builder().respectOfflineMode()
                    .proxy(YouTube.proxy)
                    .proxyAuthenticator { _, response ->
                        YouTube.proxyAuth?.let { auth ->
                            response.request.newBuilder()
                                .header("Proxy-Authorization", auth)
                                .build()
                        } ?: response.request
                    }
                    .build(),
            ),
        ) { dataSpec ->
            OfflineNetwork.requireOnline()
            val mediaId = dataSpec.key ?: error("No media id")

            songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.let {
                return@Factory dataSpec.withUri(it.first.toUri())
            }

            val playbackData = runBlocking(Dispatchers.IO) {
                if (muzzaPlayerLogicEnabled) {
                    YTPlayerUtils.playerResponseForPlaybackMuzza(
                        mediaId,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                    )
                } else {
                    YTPlayerUtils.playerResponseForPlayback(
                        mediaId,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                    )
                }
            }.getOrThrow()
            val format = playbackData.format

            scope.launch {
                database.upsert(
                    FormatEntity(
                        id = mediaId,
                        itag = format.itag,
                        mimeType = format.mimeType.split(";")[0],
                        codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"").orEmpty(),
                        bitrate = format.bitrate,
                        sampleRate = format.audioSampleRate,
                        contentLength = format.contentLength ?: 0L,
                        loudnessDb = playbackData.audioConfig?.loudnessDb,
                        perceptualLoudnessDb = playbackData.audioConfig?.perceptualLoudnessDb,
                        playbackUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                    ),
                )

                database.query {
                    val existing = getSongByIdShared(mediaId)?.song

                    val updatedSong =
                        existing ?: SongEntity(
                            id = mediaId,
                            title = playbackData.videoDetails?.title ?: "Unknown",
                            duration = playbackData.videoDetails?.lengthSeconds?.toIntOrNull() ?: 0,
                            thumbnailUrl = playbackData.videoDetails?.thumbnail?.thumbnails?.lastOrNull()?.url,
                            isDownloaded = false,
                        )

                    upsert(updatedSong)
                }
            }

            val streamUrl = playbackData.streamUrl.let {
                "${it}&range=0-${format.contentLength ?: 10000000}"
            }

            songUrlCache[mediaId] = streamUrl to (System.currentTimeMillis() + playbackData.streamExpiresInSeconds * 1000L)
            dataSpec.withUri(streamUrl.toUri())
        }

    val downloadNotificationHelper =
        DownloadNotificationHelper(context, ExoDownloadService.CHANNEL_ID)

    @OptIn(DelicateCoroutinesApi::class)
    val downloadManager: DownloadManager =
        DownloadManager(
            context,
            databaseProvider,
            downloadCache,
            dataSourceFactory,
            Executor(Runnable::run)
        ).apply {
            maxParallelDownloads = 3
            addListener(
                object : DownloadManager.Listener {
                    override fun onDownloadChanged(
                        downloadManager: DownloadManager,
                        download: Download,
                        finalException: Exception?,
                    ) {
                        val id = download.request.id
                        val completed = download.state == Download.STATE_COMPLETED
                        val invalid = completed && cachedDownloadLength(download) == null
                        downloads.update { map ->
                            if (invalid) map - id else map + (id to download)
                        }

                        scope.launch {
                            when (download.state) {
                                Download.STATE_COMPLETED -> {
                                    database.updateDownloadedInfo(
                                        id,
                                        !invalid,
                                        if (invalid) null else LocalDateTime.now(),
                                    )
                                }
                                Download.STATE_FAILED,
                                Download.STATE_STOPPED,
                                Download.STATE_REMOVING -> {
                                    database.updateDownloadedInfo(download.request.id, false, null)
                                }
                                else -> {
                                }
                            }
                        }
                    }

                    override fun onDownloadRemoved(
                        downloadManager: DownloadManager,
                        download: Download,
                    ) {
                        val downloadId = download.request.id

                        scope.launch {
                            runCatching {
                                database.updateDownloadedInfo(downloadId, false, null)
                            }.onSuccess {
                                downloads.update { map ->
                                    map.toMutableMap().apply {
                                        remove(downloadId)
                                    }
                                }
                                Timber.tag(TAG).d("Successfully removed download $downloadId from in-memory map")
                            }.onFailure { error ->
                                Timber.tag(TAG).e(error, "Failed to update database for removed download $downloadId, keeping in-memory entry")
                            }
                        }
                    }
                }
            )
        }

    init {
        val result = mutableMapOf<String, Download>()
        val invalid = mutableListOf<String>()
        downloadManager.downloadIndex.getDownloads().use { cursor ->
            while (cursor.moveToNext()) {
                val download = cursor.download
                val id = download.request.id
                if (download.state == Download.STATE_COMPLETED && cachedDownloadLength(download) == null) {
                    invalid += id
                } else {
                    result[id] = download
                }
            }
        }
        downloads.value = result
        scope.launch(Dispatchers.Main.immediate) {
            val wifiOnly = PerformanceModes.state.map { it.wifiDownloads }.distinctUntilChanged()
            combine(wifiOnly, network.wifiConnected, downloads) { onlyWifi, connected, entries ->
                val wait = onlyWifi && !connected
                entries.values.mapNotNull { item ->
                    val shouldPause = wait && item.stopReason == Download.STOP_REASON_NONE &&
                        (item.state == Download.STATE_QUEUED || item.state == Download.STATE_DOWNLOADING)
                    val shouldResume = !wait && item.state == Download.STATE_STOPPED && item.stopReason == WaitingForWifi
                    if ((!shouldPause && !shouldResume) ||
                        !item.request.data.decodeToString().startsWith(AutomaticDownloadPrefix)
                    ) return@mapNotNull null
                    item.request.id to if (wait) WaitingForWifi else Download.STOP_REASON_NONE
                }
            }.distinctUntilChanged().collect { changes ->
                for ((id, reason) in changes) downloadManager.setStopReason(id, reason)
            }
        }
        scope.launch {
            invalid.forEach { id ->
                if (id !in downloads.value) database.updateDownloadedInfo(id, false, null)
            }
        }

        scope.launch(Dispatchers.Main.immediate) {
            OfflineNetwork.enabled.collect { offline ->
                if (offline) downloadManager.pauseDownloads()
                else downloadManager.resumeDownloads()
            }
        }
        scope.launch {
            val completedIds = downloads.map { entries ->
                entries.values.filter { it.state == Download.STATE_COMPLETED }.map { it.request.id }.toSet()
            }.distinctUntilChanged()
            combine(completedIds, OfflineNetwork.enabled, network.networkStatus,
                database.playlistsByNameAsc().map { rows -> rows.map { it.playlist.thumbnailUrl to it.songCount } }.distinctUntilChanged()
            ) { ids, offline, connected, _ -> if (offline || !connected) emptySet() else ids }
            .collectLatest { ids ->
                if (ids.isEmpty()) return@collectLatest
                val songs = ids.filter { cachedDownloadLength(it) != null }
                    .chunked(500).flatMap { database.getSongsByIds(it) }
                val albumIds = songs.mapNotNull { it.album?.id ?: it.song.albumId }.distinct()
                val albums = albumIds.chunked(500).flatMap { database.albumsByIds(it).first() }
                val covers = database.playlistIdsWithDownloadedSongs().first().mapNotNull { id ->
                    database.playlist(id).first()?.playlist?.thumbnailUrl
                }
                val urls = (covers + songs.mapNotNull { it.song.thumbnailUrl } + albums.mapNotNull { it.thumbnailUrl }).distinct()
                artworkMutex.withLock {
                    if (ids.none { downloads.value[it]?.state == Download.STATE_COMPLETED }) return@withLock
                    for (url in urls) {
                        currentCoroutineContext().ensureActive()
                        if (!OfflineArtwork.isSaved(context, url)) {
                            runCatching { OfflineArtwork.save(context, url) }
                            artworkRevision.update { it + 1 }
                        }
                    }
                }
                artworkRevision.update { it + 1 }
            }
        }
    }

    /** Let Media3 update its index and the normal removal listeners before reclaiming orphaned files. */
    suspend fun removeOfflineDownloads() = withContext(Dispatchers.IO) {
        val audioKeys = downloadCache.keys.toSet()
        val tracked = downloads.value.keys.toSet()
        val removed = withTimeoutOrNull(120_000L) {
            withContext(Dispatchers.Main.immediate) {
                downloadManager.removeAllDownloads()
                while (!downloadManager.isIdle) delay(100)
            }
            downloads.first { entries -> tracked.none { it in entries } }
            true
        }
        check(removed == true) { "Download removal did not finish" }
        for (key in downloadCache.keys) {
            if (key in audioKeys && key !in downloads.value) {
                downloadCache.removeResource(key)
                database.updateDownloadedInfo(key, false, null)
            }
        }
        // A cover request may already have been writing when the user confirmed deletion.
        artworkMutex.withLock {
            try {
                OfflineArtwork.clearDownloads(context)
            } finally {
                artworkRevision.update { it + 1 }
            }
        }
    }

    fun cachedDownloadLength(songId: String): Long? =
        downloads.value[songId]?.takeIf { it.state == Download.STATE_COMPLETED }?.let(::cachedDownloadLength)

    fun isSongFullyDownloaded(songId: String, artworkUrl: String?): Boolean =
        cachedDownloadLength(songId) != null && OfflineArtwork.isSaved(context, artworkUrl)

    fun hasLocalArtwork(artworkUrl: String?): Boolean = OfflineArtwork.isSaved(context, artworkUrl)

    fun completePlaylists() = combine(
        database.playlistsByNameAsc(), downloads, artworkRevision, context.dataStore.data,
    ) { playlists, entries, _, preferences ->
        playlists.filter { row ->
            val playlist = row.playlist
            if (row.songCount == 0 || (playlist.remoteSongCount ?: 0) > row.songCount) return@filter false
            val cover = preferences[playlistCoverKey(playlist.browseId ?: row.id)] ?: playlist.thumbnailUrl
            // Without a URL the UI renders the bundled playlist pattern.
            if (!cover.isNullOrBlank() && !hasLocalArtwork(cover)) return@filter false
            val tracks = database.playlistSongs(row.id).first()
            tracks.size == row.songCount && tracks.all { track ->
                val song = track.song
                entries[song.id]?.state == Download.STATE_COMPLETED &&
                    isSongFullyDownloaded(song.id, song.song.thumbnailUrl ?: song.album?.thumbnailUrl)
            }
        }.mapTo(mutableSetOf<String>()) { it.id }.toSet()
    }.flowOn(Dispatchers.IO)

    suspend fun isAlbumFullyDownloaded(albumId: String): Boolean {
        val album = database.albumWithSongs(albumId).first() ?: return false
        val artwork = album.album.thumbnailUrl
        return album.album.songCount > 0 &&
            album.songs.size == album.album.songCount &&
            OfflineArtwork.isSaved(context, artwork) &&
            album.songs.all { song ->
                isSongFullyDownloaded(song.id, song.thumbnailUrl ?: artwork)
            }
    }

    private fun cachedDownloadLength(download: Download): Long? {
        if (download.state != Download.STATE_COMPLETED) return null
        val songId = download.request.id
        val length = ContentMetadata.getContentLength(downloadCache.getContentMetadata(songId))
            .takeIf { it > 0 }
            ?: download.contentLength.takeIf { it > 0 }
            ?: download.bytesDownloaded.takeIf { it > 0 }
            ?: return null
        return length.takeIf { it > 0 && downloadCache.isCached(songId, 0, it) }
    }

    fun getDownload(songId: String): Flow<Download?> = downloads.map { it[songId] }

    fun release() {
        scope.cancel()
        network.unregister()
    }
}
