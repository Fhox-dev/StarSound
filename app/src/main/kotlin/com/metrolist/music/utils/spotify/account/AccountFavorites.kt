package com.metrolist.music.utils.spotify.account

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.FavoriteSource
import com.metrolist.music.constants.FavoriteSourcePriority
import com.metrolist.music.constants.FavoriteSourcePriorityKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.isSingleRelease
import com.metrolist.music.db.entities.AlbumArtistMap
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.ui.utils.prefetchThumbnails
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.preferencesStore
import com.metrolist.music.utils.spotify.SpotifyExportTrack
import com.metrolist.music.utils.spotify.SpotifyTrackRequests
import com.metrolist.music.utils.spotify.collectReadyTracks
import com.metrolist.music.utils.spotify.findSpotifySong
import com.metrolist.music.utils.spotify.mapSpotifyTracks
import com.metrolist.music.utils.spotify.account.SpotifyPlaylistContents
import com.metrolist.music.utils.spotify.SpotifyTrackCandidateScoring
import com.metrolist.music.utils.spotify.account.SpotifyArtistMatchPolicy
import com.metrolist.music.utils.spotify.account.SpotifyArtistNameCandidate
import com.metrolist.music.utils.spotify.account.FavoriteSyncPolicy
import com.metrolist.music.utils.spotify.account.LibraryImportOrder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.UUID
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import timber.log.Timber

private val favoritesKey = stringPreferencesKey("snapshot")
internal const val SPOTIFY_PLAYLIST_PREFIX = "SPP_"
internal fun isSpotifyPlaylistId(id: String) = id.startsWith(SPOTIFY_PLAYLIST_PREFIX)

internal fun initialLibraryDate(spotify: Boolean, index: Int): LocalDateTime =
    checkNotNull(FavoriteOrderPolicy.initialLibraryDate(spotify, index).toJavaLocalDateTime())

@Singleton
class AccountFavorites @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
) {
    private val transport = SpotifyTransport()
    private val sessionMutex = Mutex()
    private val refreshMutex = Mutex()
    private val writeMutex = Mutex()
    private val collectionWriteMutex = Mutex()
    private val mutablePlaylistLoads = MutableStateFlow<Set<String>>(emptySet())
    val loadingPlaylists = mutablePlaylistLoads.asStateFlow()
    private val playlistLoads = ConcurrentHashMap.newKeySet<String>()
    private val playlistLoadsCompleted = ConcurrentHashMap.newKeySet<String>()
    private val trackSearchPermits = Semaphore(8)
    private val visibleTrackPermits = Semaphore(4)
    private val favoritesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackRequests = SpotifyTrackRequests(favoritesScope) { track, titleFirst ->
        attempt { findSpotifySong(track.asExportTrack(), track.album, titleFirst) }
    }
    private val unmatchedRetryMutex = Mutex()
    private var unmatchedRetryOwner: String? = null
    private var unmatchedRetryJob: Job? = null
    @Volatile private var activeRefreshJob: Job? = null
    private var session: SpotifySession? = null
    private val mutableStatus = MutableStateFlow(SpotifySyncState())
    val status = mutableStatus.asStateFlow()

    private val favoriteStore = context.preferencesStore("account_favorites")
    @Volatile private var decodedSnapshot: Pair<String?, FavoriteSnapshot>? = null
    private fun decodeSnapshot(raw: String?): FavoriteSnapshot {
        decodedSnapshot?.let { if (it.first == raw) return it.second }
        return FavoriteSnapshotCodec.decode(raw).also { decodedSnapshot = raw to it }
    }
    private val snapshots = favoriteStore.data.map { decodeSnapshot(it[favoritesKey]) }
    private val youtubeOwners = context.dataStore.data.map { preferences ->
        preferences[InnerTubeCookieKey]?.takeIf(String::isNotBlank)?.let {
            preferences[AccountChannelHandleKey]?.takeIf(String::isNotBlank)
                ?: preferences[AccountEmailKey]?.takeIf(String::isNotBlank)
                ?: "youtube"
        }
    }.distinctUntilChanged()
    private val favoritePriority = context.dataStore.data.map { preferences ->
        preferences[FavoriteSourcePriorityKey]?.let { stored ->
            runCatching { FavoriteSourcePriority.valueOf(stored) }.getOrDefault(FavoriteSourcePriority.AUTOMATIC)
        } ?: FavoriteSourcePriority.AUTOMATIC
    }.distinctUntilChanged()

    val importOrder = snapshots.map {
        LibraryImportOrder(it.importPriority?.let(FavoriteSourcePriority::valueOf) ?: FavoriteSourcePriority.AUTOMATIC, it.firstImportAt)
    }.distinctUntilChanged().stateIn(favoritesScope, SharingStarted.Eagerly, LibraryImportOrder())

    suspend fun beginImport(spotify: Boolean) {
        val source = if (spotify) FavoriteSource.SPOTIFY else FavoriteSource.YOUTUBE_MUSIC
        val requested = favoritePriority.first()
        update { FavoriteOrderPolicy.beginImport(it, source, requested, System.currentTimeMillis()) }
    }

    private data class Favorites(val groups: List<List<String>>, val unmatched: List<UnmatchedSpotifyLike>) {
        val songIds = groups.flatten().let { keys ->
            val pending = unmatched.mapTo(hashSetOf()) { it.uri }
            keys.filterNot { it in pending }
        }
    }

    private val favorites = combine(
        snapshots, youtubeOwners, database.favoriteIdsByDate().distinctUntilChanged(),
        database.savedSingleTracks().distinctUntilChanged(),
    ) { snapshot, youtubeOwner, databaseIds, singles ->
        val groups = FavoriteOrderPolicy.orderedGroups(snapshot, youtubeOwner, FavoriteSourcePriority.AUTOMATIC,
            databaseIds, singles.associate { it.id to it.savedAt })
        val unmatched = groups.flatten().mapNotNull { uri ->
            if (uri !in snapshot.spotifyTracks || uri in snapshot.spotifyMatches) return@mapNotNull null
            val info = snapshot.spotifyTrackInfo[uri]
            UnmatchedSpotifyLike(uri, info?.title, info?.artist)
        }
        Favorites(groups, unmatched)
    }.distinctUntilChanged().flowOn(Dispatchers.IO)
        .shareIn(favoritesScope, SharingStarted.Eagerly, replay = 1)

    val favoriteGroups = favorites.map { it.groups }.distinctUntilChanged()
    val favoriteOrder = favorites.map { it.groups.flatten() }.distinctUntilChanged()
    val unmatchedSpotifyLikes = favorites.map { it.unmatched }.distinctUntilChanged()
    val combinedFavoriteSongIds = favorites.map { it.songIds.toSet() }
        .stateIn(favoritesScope, SharingStarted.Eagerly, emptySet())

    val combinedSongs = flow {
        var previous: Favorites? = null
        val songs = mutableMapOf<String, Song>()
        favorites.conflate().collect { rows ->
            val before = previous
            previous = rows
            val ids = rows.songIds
            if (before?.songIds == ids) return@collect
            // While placeholders turn into IDs, read just the new tracks, not the entire library.
            if (before == null || rows.unmatched.size >= before.unmatched.size) songs.clear()
            else songs.keys.retainAll(ids.toSet())
            ids.filterNot(songs::containsKey).chunked(400).forEach { batch ->
                database.getSongsByIds(batch).associateByTo(songs, Song::id)
            }
            emit(ids.mapNotNull { songs[it] }.filterNot { it.song.isEpisode })
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)
        .shareIn(favoritesScope, SharingStarted.Eagerly, replay = 1)

    val combinedCount = combine(combinedSongs, unmatchedSpotifyLikes) { songs, unmatched ->
        songs.size + unmatched.size
    }.distinctUntilChanged()
    val combinedThumbnails = combine(combinedSongs, snapshots) { rows, snapshot ->
        (rows.mapNotNull { it.song.thumbnailUrl } + snapshot.spotifyTracks.keys.mapNotNull {
            snapshot.spotifyTrackInfo[it]?.artwork
        }).distinct().take(4)
    }.distinctUntilChanged()

    suspend fun signIn(email: String, code: suspend (Int) -> String) = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val account = newSession()
            account.connectEmail(email, UUID.randomUUID().toString(), code)
            selectSpotifyAccount(account.username())
            session = account
            mutableStatus.value = SpotifySyncState(connected = true)
        }
    }

    suspend fun signOut(clearLibraryData: Boolean = false) = withContext(Dispatchers.IO) {
        activeRefreshJob?.cancelAndJoin()
        refreshMutex.withLock {
            sessionMutex.withLock {
                SessionVault(context).clear()
                session = null
                if (clearLibraryData) favoriteStore.edit { it.remove(favoritesKey) }
                else update { it.copy(pendingSpotify = emptyMap(), pendingSpotifyAlbums = emptyMap()) }
            }
            playlistLoadsCompleted.clear()
            mutableStatus.value = SpotifySyncState()
        }
    }

    internal suspend fun restoreSpotifySignIn() {
        withContext(Dispatchers.IO) {
            try {
                currentSession()
            } catch (e: IOException) {
                Timber.w(e, "Could not restore the saved Spotify sign-in")
            }
        }
    }

    private suspend fun currentSession(): SpotifySession? = sessionMutex.withLock {
        session?.let { return@withLock it }
        val credential = runCatching { SessionVault(context).load() }.getOrNull() ?: return@withLock null
        newSession().also {
            it.restore(credential)
            selectSpotifyAccount(credential.username)
            session = it
            mutableStatus.value = SpotifySyncState(connected = true)
        }
    }

    private fun newSession(): SpotifySession {
        val prefs = context.getSharedPreferences("spotify_device", Context.MODE_PRIVATE)
        val id = prefs.getString("id", null) ?: UUID.randomUUID().toString().also { value ->
            prefs.edit(commit = true) { putString("id", value) }
        }
        return SpotifySession(context, transport, SessionVault(context), id)
    }

    val library = snapshots.map { it.spotifyLibrary }.distinctUntilChanged()

    suspend fun refreshSpotify() = withContext(Dispatchers.IO) {
        if (!refreshMutex.tryLock()) return@withContext
        val refreshJob = currentCoroutineContext()[Job]
        activeRefreshJob = refreshJob
        try {
            val account = currentSession() ?: return@withContext
            val owner = account.username()
            beginImport(spotify = true)
            mutableStatus.value = mutableStatus.value.copy(syncing = true, failed = false)
            val api = SpotifyFavoritesApi(transport, account)
            supervisorScope {
                val collections = async {
                    writeMutex.withLock {
                        attempt {
                            api.savedCollection().also { collection ->
                                val tracks = collection.filterKeys { it.startsWith("spotify:track:") }
                                update { state ->
                                    if (state.spotifyOwner != owner) state else state.copy(
                                        spotifyTracks = tracks.mapValues { SpotifyLike(it.value?.times(1000L)) },
                                        spotifyTrackBaseline = state.spotifyTrackBaseline
                                            ?: (tracks.values.filterNotNull().maxOrNull()?.times(1000L) ?: System.currentTimeMillis()),
                                        spotifyTrackInfo = state.spotifyTrackInfo.filterKeys { it in tracks },
                                    )
                                }
                                flushSpotifyWrites(api)
                            }
                        }
                    }
                }
                val playlists = async {
                    attempt { api.playlists() }
                }
                val artists = async {
                    attempt { api.savedCollection("artist") }
                }
                val collection = collections.await()
                val albums = async {
                    attempt {
                        val saved = collection.orEmpty()
                        val albumCollection = if (saved.keys.none { it.startsWith("spotify:album:") }) {
                            api.savedCollection("album")
                        } else {
                            saved
                        }
                        val ids = albumCollection.keys.filter { it.startsWith("spotify:album:") }
                        api.entries(ids).map { item ->
                            item.copy(savedAt = albumCollection[item.uri]?.takeIf { it > 0 }?.times(1000L))
                        } to ids.toSet()
                    }
                }
                val playlistImport = async {
                    playlists.await()?.let { importSpotifyPlaylists(owner, api, it) } ?: false
                }
                val trackImport = async { if (collection != null) matchSavedSpotifyTracks(owner, api) }
                val artistImport = async {
                    val followed = artists.await() ?: return@async false
                    val ids = (followed.keys + collection.orEmpty().keys)
                        .filter { it.startsWith("spotify:artist:") }.distinct()
                    val source = attempt { api.entries(ids) } ?: return@async false
                    importSpotifyCollections(owner, "artist", source, ids.toSet())
                }
                val albumImport = async {
                    val source = albums.await() ?: return@async false
                    importSpotifyCollections(owner, "album", source.first.sortedByDescending { it.savedAt }, source.second)
                }
                val success = listOf(playlistImport, artistImport, albumImport).awaitAll().all { it }
                trackImport.await()
                mutableStatus.value = mutableStatus.value.copy(
                    synced = collection != null && success,
                    failed = collection == null || !success,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            timber.log.Timber.w("Spotify library: %s", error.javaClass.simpleName)
            mutableStatus.value = mutableStatus.value.copy(failed = true)
        } finally {
            mutableStatus.value = mutableStatus.value.copy(syncing = false)
            if (activeRefreshJob === refreshJob) activeRefreshJob = null
            refreshMutex.unlock()
        }
    }

    private suspend fun matchSavedSpotifyTracks(owner: String, api: SpotifyFavoritesApi) {
        val cached = snapshots.first()
        if (cached.spotifyOwner != owner) return
        val unknown = cached.spotifyTracks.entries.sortedByDescending { it.value.addedAt }
            .map { it.key }.filter { it !in cached.spotifyTrackInfo || it !in cached.spotifyMatches }
        resolveSavedTracks(owner, api, unknown)
        val saved = snapshots.first()
        if (saved.spotifyOwner != owner) return
        val remaining = saved.spotifyTracks.keys.count { it !in saved.spotifyMatches }
        mutableStatus.update { it.copy(unmatched = remaining) }
        if (remaining > 0) scheduleUnmatchedSpotifyRetries(owner)
    }

    /** Use the indexed local catalogue first, including audio already found for other playlists. */
    private suspend fun localMatches(tracks: List<SpotifyFavoriteTrack>): Map<String, String> {
        if (tracks.isEmpty()) return emptyMap()
        val byTitle = database.catalogSongsByTitle(tracks.map { it.title }.distinct()).groupBy { it.title }
        return tracks.mapNotNull { track ->
            val candidates = byTitle[track.title] ?: return@mapNotNull null
            val source = track.asExportTrack()
            val best = candidates.mapNotNull { song ->
                SpotifyTrackCandidateScoring.score(
                    source, track.album, song.title, song.orderedArtists.map { it.name },
                    song.song.duration.takeIf { it > 0 }, song.song.albumName ?: song.album?.title,
                )?.let { song.id to it }
            }.maxByOrNull { it.second }
            best?.let { track.uri to it.first }
        }.toMap()
    }

    private suspend fun resolveSavedTracks(
        owner: String,
        api: SpotifyFavoritesApi,
        uris: List<String>,
        retry: Boolean = false,
    ) {
        flow {
            for (page in uris.chunked(40)) {
                val state = snapshots.first()
                if (state.spotifyOwner != owner) return@flow
                val active = page.filter { it in state.spotifyTracks }
                val cached = active.mapNotNull { state.spotifyTrackInfo[it]?.track(it) }.associateBy { it.uri }
                val missing = active.filter { it !in cached || (retry && cached[it]?.durationSeconds == null) }
                val fetched = if (missing.isEmpty()) emptyList() else attempt { api.metadata(missing) }.orEmpty()
                val metadata = cached + fetched.associateBy { it.uri }
                val tracks = active.filterNot { it in state.spotifyMatches }.mapNotNull(metadata::get)
                val local = localMatches(tracks)
                if (fetched.isNotEmpty() || local.isNotEmpty()) update { latest ->
                    if (latest.spotifyOwner != owner) latest else latest.copy(
                        spotifyTrackInfo = latest.spotifyTrackInfo + fetched.filter { it.uri in latest.spotifyTracks }
                            .associate { it.uri to it.toTrackInfo() },
                        spotifyMatches = latest.spotifyMatches + local.filterKeys {
                            it in latest.spotifyTracks && it !in latest.spotifyMatches
                        },
                    )
                }
                for (track in tracks) if (track.uri !in local) emit(track to (retry || track.uri in cached))
            }
        }.buffer(80).mapSpotifyTracks(8) { (track, titleFirst) ->
            trackSearchPermits.withPermit {
                trackRequests.find(track, titleFirst)?.let { track.uri to it }
            }
        }.filterNotNull().collectReadyTracks { matches ->
            saveTracks(matches)
            update { state ->
                if (state.spotifyOwner != owner) state else state.copy(
                    spotifyMatches = state.spotifyMatches + matches.filter {
                        it.first in state.spotifyTracks && it.first !in state.spotifyMatches
                    }.associate { (uri, song) -> uri to song.id },
                )
            }
        }
    }

    private suspend fun scheduleUnmatchedSpotifyRetries(owner: String) = unmatchedRetryMutex.withLock {
        if (unmatchedRetryOwner == owner && unmatchedRetryJob?.isActive == true) return@withLock
        unmatchedRetryJob?.cancel()
        unmatchedRetryOwner = owner
        unmatchedRetryJob = favoritesScope.launch {
            var pause = 3_000L
            var cursor = 0
            try {
                while (true) {
                    delay(pause)
                    val snapshot = snapshots.first()
                    if (snapshot.spotifyOwner != owner) return@launch
                    val unresolved = snapshot.spotifyTracks.keys.filterNot { it in snapshot.spotifyMatches }
                    if (unresolved.isEmpty()) return@launch
                    val account = currentSession()?.takeIf { it.username() == owner } ?: return@launch
                    val batchSize = minOf(80, unresolved.size)
                    val tracksToRetry = List(batchSize) { offset -> unresolved[(cursor + offset) % unresolved.size] }
                    cursor = (cursor + batchSize) % unresolved.size
                    val api = SpotifyFavoritesApi(transport, account)
                    attempt { resolveSavedTracks(owner, api, tracksToRetry, retry = true) }
                    val latest = snapshots.first()
                    mutableStatus.value = mutableStatus.value.copy(
                        unmatched = latest.spotifyTracks.keys.count { it !in latest.spotifyMatches },
                    )
                    pause = (pause * 2).coerceAtMost(300_000L)
                }
            } finally {
                unmatchedRetryMutex.withLock {
                    if (unmatchedRetryOwner == owner) {
                        unmatchedRetryOwner = null
                        unmatchedRetryJob = null
                    }
                }
            }
        }
    }

    private suspend fun saveTracks(matches: List<Pair<String, SongItem>>) {
        if (matches.isEmpty()) return
        database.withTransaction {
            matches.forEach { (_, song) ->
                // Resolving an album or playlist track must not turn it into a favorite.
                insert(song.toMediaMetadata()) { it.copy(liked = false, likedDate = null, inLibrary = null, starred = false) }
            }
        }
    }

    private suspend fun resolveSpotifyTracks(metadata: List<SpotifyFavoriteTrack>): Map<String, String> {
        val local = localMatches(metadata)
        val matches = metadata.filterNot { it.uri in local }.asFlow().mapSpotifyTracks(4) { track ->
            trackSearchPermits.withPermit {
                trackRequests.find(track, titleFirst = false)?.let { track.uri to it }
            }
        }.filterNotNull().toList()
        saveTracks(matches)
        return local + matches.associate { (uri, song) -> uri to song.id }
    }

    private suspend fun importSpotifyPlaylists(
        owner: String, api: SpotifyFavoritesApi, playlists: List<SpotifyLibraryItem>,
    ): Boolean = coroutineScope {
        val existing = database.playlistsByNameAsc().first().filter { it.id.startsWith(SPOTIFY_PLAYLIST_PREFIX) }
            .associateBy { it.id }
        val initial = "playlist" !in snapshots.first().spotifyImportedKinds
        val observedAt = LocalDateTime.now()
        val playlistTrackPermits = Semaphore(2)
        val trackImports = mutableListOf<kotlinx.coroutines.Deferred<Boolean>>()
        var success = true
        for (batch in playlists.withIndex().chunked(4)) {
            val prepared = coroutineScope {
                batch.map { (index, item) ->
                    async {
                        val id = spotifyPlaylistId(item.id)
                        val previous = existing[id]?.playlist
                        val addedAt = if (initial) initialLibraryDate(true, index) else observedAt.minusNanos(index * 1_000_000L)
                        val sharedAddedAt = addedAt.toKotlinxLocalDateTime()
                        val playlist = (previous ?: PlaylistEntity(
                            id = id, name = item.title, isEditable = false, isLocal = true,
                            bookmarkedAt = sharedAddedAt,
                            createdAt = sharedAddedAt,
                        )).copy(
                            name = item.title,
                            createdAt = previous?.createdAt ?: sharedAddedAt,
                            bookmarkedAt = previous?.bookmarkedAt ?: sharedAddedAt,
                            thumbnailUrl = item.artwork ?: previous?.thumbnailUrl,
                            remoteSongCount = item.songCount ?: previous?.remoteSongCount,
                        )
                        val contents = attempt { readSpotifyPlaylist(api, playlist) }
                        val artwork = contents?.artwork ?: playlist.thumbnailUrl ?: contents?.let {
                            val covers = attempt { api.metadata(it.tracks.distinct().take(12)) }.orEmpty()
                                .associateBy { track -> track.uri }
                            spotifyPlaylistArtwork(it.tracks.mapNotNull { uri -> covers[uri]?.artwork }.toSet())
                        }
                        playlist.copy(name = contents?.title ?: playlist.name, thumbnailUrl = artwork,
                            remoteSongCount = contents?.total ?: playlist.remoteSongCount) to contents
                    }
                }.awaitAll()
            }
            if (snapshots.first().spotifyOwner != owner) return@coroutineScope false
            database.withTransaction {
                prepared.forEach { (playlist, _) ->
                    if (playlist.id in existing) update(playlist) else insert(playlist)
                }
            }
            prepared.forEach { (playlist, contents) ->
                if (contents != null) trackImports += async {
                    playlistTrackPermits.withPermit { hydrateSpotifyPlaylist(owner, api, playlist, contents) }
                }
            }
            success = success && prepared.all { (_, contents) -> contents != null }
            publishSpotifyItems(owner, batch.mapIndexed { index, item ->
                item.value.copy(artwork = prepared[index].first.thumbnailUrl)
            })
            if (initial && batch.last().index < playlists.lastIndex) delay(100)
        }
        val ids = playlists.map { spotifyPlaylistId(it.id) }.toSet()
        database.withTransaction {
            (existing.keys - ids).forEach { id -> existing[id]?.playlist?.let { delete(it) } }
        }
        finishSpotifyImport(owner, "playlist", playlists.map { it.uri }.toSet())
        val tracksLoaded = trackImports.awaitAll().all { it }
        success && tracksLoaded
    }

    private suspend fun publishSpotifyItems(owner: String, items: List<SpotifyLibraryItem>) {
        val ids = items.map { it.uri }.toSet()
        update { state ->
            if (state.spotifyOwner != owner) state else state.copy(
                spotifyLibrary = state.spotifyLibrary.filterNot { it.uri in ids } +
                    items.filter { state.pendingSpotifyAlbums[it.uri]?.liked != false },
            )
        }
        val connectivity = context.getSystemService(android.net.ConnectivityManager::class.java)
        if (connectivity != null && !connectivity.isActiveNetworkMetered) {
            prefetchThumbnails(context, items.map { it.youtubeArtwork ?: it.artwork }, count = 4, size = 300)
        }
    }

    private suspend fun finishSpotifyImport(owner: String, kind: String, active: Set<String>) {
        update { state ->
            if (state.spotifyOwner != owner) state else state.copy(
                spotifyLibrary = state.spotifyLibrary.filter {
                    it.kind != kind || it.uri in active || state.pendingSpotifyAlbums[it.uri]?.liked == true
                },
                spotifyImportedKinds = state.spotifyImportedKinds + kind,
            )
        }
    }

    private suspend fun importSpotifyCollections(
        owner: String, kind: String, items: List<SpotifyLibraryItem>, active: Set<String>,
    ): Boolean = coroutineScope {
        val before = snapshots.first()
        val cached = before.spotifyLibrary.associateBy(SpotifyLibraryItem::uri)
        val initial = kind !in before.spotifyImportedKinds
        val observedAt = LocalDateTime.now()
        for (batch in items.withIndex().chunked(4)) {
            val convertedBatch = batch.map { (_, source) ->
            val savedMatch = cached[source.uri]?.takeIf { it.youtubeId != null }
            val item = savedMatch?.copy(
                title = source.title, subtitle = source.subtitle, artwork = source.artwork, savedAt = source.savedAt,
            ) ?: source
                async {
                if (item.kind !in setOf("album", "artist") || item.youtubeId != null) return@async item
                trackSearchPermits.withPermit {
                    val query = listOfNotNull(item.title, item.subtitle?.takeIf(String::isNotBlank)).joinToString(" ")
                    when (item.kind) {
                        "album" -> YouTube.search(query, YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
                            ?.items.orEmpty().filterIsInstance<AlbumItem>()
                            .filter { normalizeLibraryTitle(it.title) == normalizeLibraryTitle(item.title) }
                            .mapNotNull { album ->
                                val spotifyArtists = item.subtitle.orEmpty()
                                    .split(",")
                                    .map(::normalizeLibraryTitle)
                                    .filter(String::isNotEmpty)
                                val youtubeArtists = album.artists.orEmpty()
                                    .map { normalizeLibraryTitle(it.name) }
                                    .filter(String::isNotEmpty)
                                val artistMatches = spotifyArtists.count { spotifyArtist ->
                                    youtubeArtists.any { youtubeArtist ->
                                        spotifyArtist == youtubeArtist ||
                                            spotifyArtist.length >= 5 && youtubeArtist.length >= 5 &&
                                            (spotifyArtist.startsWith(youtubeArtist) || youtubeArtist.startsWith(spotifyArtist))
                                    }
                                }
                                if (spotifyArtists.isNotEmpty() && artistMatches == 0) null
                                else album to artistMatches
                            }
                            .sortedByDescending { it.second }
                            .firstOrNull()?.first?.let { album ->
                                item.copy(
                                    youtubeId = album.browseId,
                                    youtubeTitle = album.title,
                                    youtubeSubtitle = album.artists.orEmpty().joinToString(", ") { it.name },
                                    youtubeArtwork = album.thumbnail,
                                    youtubePlaylistId = album.playlistId,
                                    youtubeAlbumType = album.albumType,
                                    youtubeAlbumYear = album.year,
                                    youtubeAlbumReleaseDate = album.releaseDate,
                                    youtubeAlbumExplicit = album.explicit,
                                    youtubeArtists = album.artists.orEmpty().mapIndexedNotNull { index, artist ->
                                        artist.id?.let { SpotifyMatchedArtist(it, artist.name, index) }
                                    },
                                )
                            } ?: item
                        else -> YouTube.search(query, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()
                            ?.items.orEmpty().filterIsInstance<ArtistItem>()
                            .let { matchYouTubeArtist(item.title, it) }
                            ?.let { artist ->
                                item.copy(
                                    youtubeId = artist.id,
                                    youtubeTitle = artist.title,
                                    youtubeArtwork = artist.thumbnail,
                                    youtubeChannelId = artist.channelId,
                                )
                            }
                    }
                }
                }
            }.awaitAll()
            val current = snapshots.first()
            if (current.spotifyOwner != owner) return@coroutineScope false
            val visibleBatch = convertedBatch.map { item ->
                item?.takeUnless { current.pendingSpotifyAlbums[it.uri]?.liked == false }
            }
            publishSpotifyItems(owner, visibleBatch.filterNotNull())
            database.withTransaction {
                for ((index, item) in visibleBatch.withIndex()) {
                    val id = item?.youtubeId ?: continue
                    val addedAt = if (initial) initialLibraryDate(true, batch[index].index) else observedAt.minusNanos(batch[index].index * 1_000_000L)
                    if (kind == "album") {
                        val album = getAlbumEntity(id)
                        val saved = (album ?: AlbumEntity(id = id, title = item.youtubeTitle ?: item.title,
                            playlistId = item.youtubePlaylistId, thumbnailUrl = item.youtubeArtwork ?: item.artwork,
                            songCount = 0, duration = 0, albumType = item.youtubeAlbumType,
                            year = item.youtubeAlbumYear, releaseDate = item.youtubeAlbumReleaseDate,
                            explicit = item.youtubeAlbumExplicit)).copy(
                            albumType = album?.albumType ?: item.youtubeAlbumType,
                            year = album?.year ?: item.youtubeAlbumYear,
                            releaseDate = album?.releaseDate ?: item.youtubeAlbumReleaseDate,
                            bookmarkedAt = album?.bookmarkedAt ?: addedAt.toKotlinxLocalDateTime(),
                        )
                        if (album == null) insert(saved) else update(saved)
                        item.youtubeArtists.forEach { artist ->
                            insert(ArtistEntity(id = artist.id, name = artist.name))
                            insert(AlbumArtistMap(id, artist.id, artist.position))
                        }
                    } else {
                        val artist = getArtistById(id)
                        val saved = (artist ?: ArtistEntity(id = id, name = item.youtubeTitle ?: item.title,
                            channelId = item.youtubeChannelId, thumbnailUrl = item.youtubeArtwork ?: item.artwork))
                            .copy(bookmarkedAt = artist?.bookmarkedAt ?: addedAt.toKotlinxLocalDateTime())
                        if (artist == null) insert(saved) else update(saved)
                    }
                }
            }
            if (kind == "album") {
                visibleBatch.filterNotNull().mapNotNull { it.youtubeId }.distinct().map { id ->
                    async {
                        val album = database.getAlbumEntity(id) ?: return@async
                        if (!album.isSingleRelease() || database.getAlbumSongMapCount(id) > 0) return@async
                        attempt { YouTube.album(id).getOrThrow() }?.let { page ->
                            database.withTransaction { database.insert(page) }
                        }
                    }
                }.awaitAll()
            }
            if (initial && batch.last().index < items.lastIndex) delay(100)
        }
        val state = snapshots.first()
        val youtubeOwner = youtubeOwners.first()
        val youtubeIds = if (kind == "album") {
            state.youtubeAlbumOrder.takeIf { state.youtubeAlbumOwner == youtubeOwner }.orEmpty().toSet()
        } else state.youtubeArtists.takeIf { state.youtubeArtistOwner == youtubeOwner }.orEmpty()
        val stillActive = state.spotifyLibrary.filter { it.kind == kind && it.uri in active }.mapNotNull { it.youtubeId }.toSet()
        val removed = cached.values.filter {
            it.kind == kind && it.uri !in active && it.youtubeId !in stillActive && it.youtubeId !in youtubeIds &&
                state.pendingSpotifyAlbums[it.uri]?.liked != true
        }.mapNotNull { it.youtubeId }.distinct()
        database.withTransaction {
            for (id in removed) {
                if (kind == "album") getAlbumEntity(id)?.let { update(it.copy(bookmarkedAt = null)) }
                else getArtistById(id)?.let { update(it.copy(bookmarkedAt = null)) }
            }
        }
        finishSpotifyImport(owner, kind, active)
        items.size == active.size
    }

    private data class PreparedPlaylist(
        val rows: List<PlaylistSongMap>, val artwork: String?, val total: Int, val complete: Boolean,
    )

    private suspend fun readSpotifyPlaylist(api: SpotifyFavoritesApi, playlist: PlaylistEntity): SpotifyPlaylistContents {
        val spotifyId = playlist.id.removePrefix(SPOTIFY_PLAYLIST_PREFIX)
        return try {
            api.playlistContents(spotifyId)
        } catch (failure: SpotifyFailure) {
            if (failure.status !in 400..499 || failure.status in setOf(401, 429)) throw failure
            api.publicPlaylistContents(spotifyId, playlist.remoteSongCount)
        }
    }

    private suspend fun prepareSpotifyPlaylist(
        owner: String, api: SpotifyFavoritesApi, playlist: PlaylistEntity, contents: SpotifyPlaylistContents,
    ): PreparedPlaylist? {
        val matches = snapshots.first().spotifyMatches.toMutableMap()
        val covers = linkedSetOf<String>()
        val rows = mutableListOf<PlaylistSongMap>()
        val preview = database.playlistSongMaps(playlist.id, 0).isEmpty()
        val firstTracks = contents.tracks.take(4)
        val batches = listOf(firstTracks).filter { it.isNotEmpty() } + contents.tracks.drop(4).chunked(40)
        for ((index, batch) in batches.withIndex()) {
            val missing = batch.distinct().filterNot(matches::containsKey)
            val requested = if (contents.artwork == null && playlist.thumbnailUrl == null && covers.size < 4) {
                batch.distinct()
            } else missing
            val metadata = contents.embedded + attempt { api.metadata(requested) }.orEmpty().associateBy { it.uri }
            batch.mapNotNullTo(covers) { metadata[it]?.artwork }
            val resolved = resolveSpotifyTracks(missing.mapNotNull(metadata::get))
            matches.putAll(resolved)
            if (snapshots.first().spotifyOwner != owner) return null
            batch.mapNotNull(matches::get).forEach { id ->
                rows += PlaylistSongMap(playlistId = playlist.id, songId = id, position = rows.size)
            }
            if (index == 0 && preview && rows.isNotEmpty()) database.withTransaction {
                if (playlistSongMaps(playlist.id, 0).isEmpty()) rows.forEach { insert(it) }
            }
            if (resolved.isNotEmpty()) update { state ->
                if (state.spotifyOwner == owner) state.copy(spotifyMatches = state.spotifyMatches + resolved) else state
            }
        }
        val artwork = contents.artwork ?: spotifyPlaylistArtwork(covers) ?: playlist.thumbnailUrl
        return PreparedPlaylist(rows, artwork, contents.total,
            contents.complete && rows.size == contents.tracks.size && (contents.total == 0 || rows.isNotEmpty()))
    }

    // Adapted from Melo's playlist mosaic for playlists without a custom cover.
    private fun spotifyPlaylistArtwork(covers: Set<String>): String? {
        val ids = covers.mapNotNull { url ->
            url.removePrefix("https://i.scdn.co/image/").takeIf { it.matches(Regex("[a-f0-9]{40}")) }
        }
        return if (ids.size >= 4) "https://mosaic.scdn.co/640/${ids.take(4).joinToString("")}" else covers.firstOrNull()
    }

    private suspend fun MusicDatabase.storeSpotifyPlaylist(
        playlist: PlaylistEntity, prepared: PreparedPlaylist,
    ) {
        if (prepared.complete || prepared.rows.isNotEmpty() &&
            prepared.rows.size >= playlistSongMaps(playlist.id, 0).size) {
            clearPlaylist(playlist.id)
            prepared.rows.forEach { insert(it) }
        }
        update(playlist.copy(thumbnailUrl = prepared.artwork, remoteSongCount = prepared.total))
    }

    private suspend fun hydrateSpotifyPlaylist(
        owner: String, api: SpotifyFavoritesApi, playlist: PlaylistEntity, contents: SpotifyPlaylistContents? = null,
    ): Boolean {
        val id = playlist.id
        if (!playlistLoads.add(id)) return true
        mutablePlaylistLoads.update { it + id }
        return try {
            val prepared = attempt {
                val source = contents ?: readSpotifyPlaylist(api, playlist)
                prepareSpotifyPlaylist(owner, api, playlist, source)
            } ?: return false
            if (snapshots.first().spotifyOwner != owner) return false
            database.withTransaction { storeSpotifyPlaylist(playlist, prepared) }
            if (prepared.complete) playlistLoadsCompleted.add(id)
            prepared.complete
        } finally {
            playlistLoads.remove(id)
            mutablePlaylistLoads.update { it - id }
        }
    }

    suspend fun loadSpotifyPlaylist(localId: String) = withContext(Dispatchers.IO) {
        if (!localId.startsWith(SPOTIFY_PLAYLIST_PREFIX) || localId in playlistLoadsCompleted) return@withContext
        val playlist = database.playlist(localId).first()?.playlist ?: return@withContext
        val account = currentSession() ?: return@withContext
        hydrateSpotifyPlaylist(account.username(), SpotifyFavoritesApi(transport, account), playlist)
    }

    suspend fun unfollowSpotifyPlaylist(localId: String): Boolean = withContext(Dispatchers.IO) {
        val spotifyId = localId
            .takeIf(::isSpotifyPlaylistId)
            ?.removePrefix(SPOTIFY_PLAYLIST_PREFIX)
            ?.takeIf { it.matches(Regex("[0-9A-Za-z]{22}")) }
            ?: return@withContext false

        refreshMutex.withLock {
            val account = currentSession() ?: return@withLock false
            try {
                val owner = account.username()
                SpotifyFavoritesApi(transport, account).unfollowPlaylist(spotifyId)
                val uri = "spotify:playlist:$spotifyId"
                update { state ->
                    if (state.spotifyOwner != owner) state
                    else state.copy(spotifyLibrary = state.spotifyLibrary.filterNot { it.uri == uri })
                }
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.w(error, "Could not remove Spotify playlist from library")
                false
            }
        }
    }

    val homeSpotifyLikes = snapshots.map { state ->
        state.spotifyTracks.entries.sortedByDescending { it.value.addedAt }.asSequence().mapNotNull { (uri, _) ->
            state.spotifyTrackInfo[uri]?.let { SpotifyLibraryItem(uri, it.title, it.artist, it.artwork) }
        }.take(10).toList()
    }.distinctUntilChanged()

    suspend fun spotifyTrack(uri: String): Song? {
        val videoId = snapshots.first().spotifyMatches[uri] ?: return null
        return database.song(videoId).first()
    }

    /** Rows on screen have their own permits, so scrolling never waits behind the library queue. */
    suspend fun resolveUnmatchedSpotifyTrack(uri: String): Song? = withContext(Dispatchers.IO) {
        attempt { resolveVisibleTrack(uri) }
    }

    private suspend fun resolveVisibleTrack(uri: String): Song? =
        visibleTrackPermits.withPermit {
            val state = snapshots.first()
            val owner = state.spotifyOwner ?: return@withPermit null
            if (uri !in state.spotifyTracks) return@withPermit null
            state.spotifyMatches[uri]?.let { return@withPermit database.getSongById(it) }
            val account = currentSession()?.takeIf { it.username() == owner } ?: return@withPermit null
            val cached = state.spotifyTrackInfo[uri]?.track(uri)
            val track = cached ?: SpotifyFavoritesApi(transport, account).metadata(listOf(uri)).firstOrNull()
                ?: return@withPermit null
            val local = localMatches(listOf(track))[uri]
            val id = local ?: trackRequests.find(track, titleFirst = true)?.let { song ->
                saveTracks(listOf(uri to song))
                song.id
            }
            update { latest ->
                if (latest.spotifyOwner != owner || uri !in latest.spotifyTracks) latest else latest.copy(
                    spotifyTrackInfo = if (cached != null) latest.spotifyTrackInfo
                        else latest.spotifyTrackInfo + (uri to track.toTrackInfo()),
                    spotifyMatches = if (id == null || uri in latest.spotifyMatches) latest.spotifyMatches
                        else latest.spotifyMatches + (uri to id),
                )
            }
            val latest = snapshots.first()
            if (latest.spotifyOwner != owner) return@withPermit null
            val remaining = latest.spotifyTracks.keys.count { it !in latest.spotifyMatches }
            mutableStatus.update { it.copy(unmatched = remaining) }
            latest.spotifyMatches[uri]?.let { database.getSongById(it) }
        }

    suspend fun libraryDestination(item: SpotifyLibraryItem): String? {
        if (item.kind == "playlist") return AppRoutes.localPlaylist(spotifyPlaylistId(item.id))
        item.youtubeId?.let { id ->
            return when (item.kind) {
                "album" -> AppRoutes.album(id)
                "artist" -> AppRoutes.artist(id)
                else -> null
            }
        }
        val text = listOfNotNull(item.title, item.subtitle?.takeIf(String::isNotBlank)).joinToString(" ")
        return when (item.kind) {
            "album" -> {
                val albums = YouTube.search(text, YouTube.SearchFilter.FILTER_ALBUM).getOrNull()
                    ?.items.orEmpty().filterIsInstance<AlbumItem>()
                val authors = item.subtitle.orEmpty().split(",").map { it.trim() }.filter(String::isNotEmpty)
                albums.filter { it.title.equals(item.title, true) }
                    .sortedByDescending { album ->
                        album.artists.orEmpty().any { artist -> authors.any { it.equals(artist.name, true) } }
                    }
                    .firstOrNull()?.browseId?.let { AppRoutes.album(it) }
            }
            "artist" -> YouTube.search(text, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items.orEmpty()
                .filterIsInstance<ArtistItem>()
                .let { matchYouTubeArtist(item.title, it) }
                ?.id?.let { AppRoutes.artist(it) }
            else -> null
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        timber.log.Timber.w("Spotify library request: %s", error.javaClass.simpleName)
        null
    }

    // Called only for a user action. A library refresh never mirrors its remote tracks.
    suspend fun recordLike(song: SongEntity, at: Long, youtubeConnected: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (song.isEpisode) return@withContext false
        val owner = if (youtubeConnected && !song.isLocal) youtubeOwners.first() else null
        val account = if (!song.isLocal) currentSession() else null
        var sendToYouTube = false
        update { state ->
            if ((state.localLikes[song.id]?.at ?: Long.MIN_VALUE) > at) return@update state
            val inYouTube = owner != null && state.youtubeOwner == owner &&
                (song.id in state.youtubeOrder || state.pendingYouTube[song.id]?.liked == true)
            val inSpotify = state.spotifyTracks.keys.any { state.spotifyMatches[it] == song.id } ||
                state.pendingSpotify[song.id]?.liked == true
            val targets = FavoriteSyncPolicy.targets(
                liked = song.liked,
                youtubeConnected = owner != null,
                spotifyConnected = account != null,
                inYouTube = inYouTube,
                inSpotify = inSpotify,
            )
            sendToYouTube = targets.youtube
            state.copy(
                localLikes = state.localLikes + (song.id to LocalLike(song.liked, at, song.isLocal, owner, spotifyConnected = account != null)),
                youtubeOwner = owner ?: state.youtubeOwner,
                hasYouTubeSnapshot = state.hasYouTubeSnapshot && (owner == null || owner == state.youtubeOwner),
                youtubeOrder = if (owner == null || owner == state.youtubeOwner) state.youtubeOrder else emptyList(),
                pendingYouTube = if (!sendToYouTube) state.pendingYouTube else
                    state.pendingYouTube.takeIf { owner == state.youtubeOwner }.orEmpty() +
                        (song.id to PendingLike(song.liked, at)),
                pendingSpotify = if (!targets.spotify) state.pendingSpotify else
                    state.pendingSpotify + (song.id to PendingLike(song.liked, at)),
            )
        }
        sendToYouTube
    }

    suspend fun flushSpotifyWrites() = withContext(Dispatchers.IO) {
        val account = currentSession() ?: return@withContext
        writeMutex.withLock { flushSpotifyWrites(SpotifyFavoritesApi(transport, account)) }
    }

    suspend fun toggleAlbumFavorite(album: AlbumEntity) = withContext(Dispatchers.IO) {
        val current = database.getAlbumEntity(album.id) ?: album
        val updated = current.localToggleLike()
        database.update(updated)
        if (!current.isLocal && !current.isUploaded) {
            val author = database.album(current.id).first()?.artists.orEmpty().joinToString(", ") { it.name }
            writeCollectionFavorite("album", current.id, current.title, author, current.thumbnailUrl,
                current.playlistId, updated.bookmarkedAt != null, current.bookmarkedAt)
        }
    }

    suspend fun writeArtistFavorite(
        artist: ArtistEntity,
        channelId: String,
        liked: Boolean,
        previouslyBookmarkedAt: kotlinx.datetime.LocalDateTime? = null,
    ) {
        if (artist.isLocal || artist.isPrivatelyOwnedArtist) return
        writeCollectionFavorite("artist", artist.id, artist.name, "", artist.thumbnailUrl, channelId, liked,
            previouslyBookmarkedAt)
    }

    private suspend fun writeCollectionFavorite(
        kind: String,
        id: String,
        title: String,
        author: String,
        artwork: String?,
        youtubeTarget: String?,
        liked: Boolean,
        previouslyBookmarkedAt: kotlinx.datetime.LocalDateTime?,
    ) = collectionWriteMutex.withLock {
        coroutineScope {
            attempt {
                updateCollectionFavorite(kind, id, title, author, artwork, youtubeTarget, liked,
                    previouslyBookmarkedAt)
            }
        }
    }

    private suspend fun updateCollectionFavorite(
        kind: String,
        id: String,
        title: String,
        author: String,
        artwork: String?,
        youtubeTarget: String?,
        liked: Boolean,
        previouslyBookmarkedAt: kotlinx.datetime.LocalDateTime?,
    ) = supervisorScope {
        val youtubeOwner = youtubeOwners.first()
        val spotifyAccount = attempt { currentSession() }
        val state = snapshots.first()
        val spotifyItems = state.spotifyLibrary.filter {
            it.kind == kind && it.youtubeId == id && state.pendingSpotifyAlbums[it.uri]?.liked != false
        }
        val inYouTubeSnapshot = if (kind == "album") {
            state.hasYouTubeAlbumSnapshot && state.youtubeAlbumOwner == youtubeOwner && id in state.youtubeAlbumOrder
        } else state.hasYouTubeArtistSnapshot && state.youtubeArtistOwner == youtubeOwner && id in state.youtubeArtists
        val importedSource = previouslyBookmarkedAt?.let {
            LibraryImportOrder(
                state.importPriority?.let(FavoriteSourcePriority::valueOf) ?: FavoriteSourcePriority.AUTOMATIC,
                state.firstImportAt,
            ).source(it)
        }
        val dateBelongsToCurrentYouTube = when (kind) {
            "album" -> state.hasYouTubeAlbumSnapshot && state.youtubeAlbumOwner == youtubeOwner
            else -> state.hasYouTubeArtistSnapshot && state.youtubeArtistOwner == youtubeOwner
        }
        val dateBelongsToCurrentSpotify = spotifyAccount != null &&
            state.spotifyOwner == spotifyAccount.username() && kind in state.spotifyImportedKinds
        val inYouTube = inYouTubeSnapshot || importedSource == FavoriteSource.YOUTUBE_MUSIC && dateBelongsToCurrentYouTube
        val inSpotify = spotifyItems.isNotEmpty() ||
            importedSource == FavoriteSource.SPOTIFY && dateBelongsToCurrentSpotify
        val hasImportedOrigin = inYouTubeSnapshot || spotifyItems.isNotEmpty() ||
            importedSource == FavoriteSource.YOUTUBE_MUSIC || importedSource == FavoriteSource.SPOTIFY
        val targets = FavoriteSyncPolicy.targets(
            liked = liked,
            youtubeConnected = youtubeOwner != null,
            spotifyConnected = spotifyAccount != null,
            inYouTube = inYouTube,
            inSpotify = inSpotify,
            hasImportedOrigin = hasImportedOrigin,
        )
        val youtubeWrite = async {
            if (!targets.youtube || youtubeOwner == null) return@async
            val result = if (kind == "album") {
                val playlistId = youtubeTarget ?: YouTube.album(id, withSongs = false).getOrNull()?.album?.playlistId
                    ?: return@async
                YouTube.likePlaylist(playlistId, liked)
            } else {
                val channel = youtubeTarget?.takeIf { it.startsWith("UC") }
                    ?: YouTube.getChannelId(id).takeIf(String::isNotBlank) ?: return@async
                YouTube.subscribeChannel(channel, liked)
            }
            if (result.isSuccess && youtubeOwners.first() == youtubeOwner) update { current ->
                if (kind == "album") {
                    val ids = current.youtubeAlbumOrder.takeIf { current.youtubeAlbumOwner == youtubeOwner }.orEmpty()
                    current.copy(youtubeAlbumOwner = youtubeOwner,
                        youtubeAlbumOrder = if (liked) listOf(id) + ids.filterNot { it == id } else ids - id)
                } else {
                    val ids = current.youtubeArtists.takeIf { current.youtubeArtistOwner == youtubeOwner }.orEmpty()
                    current.copy(youtubeArtistOwner = youtubeOwner, youtubeArtists = if (liked) ids + id else ids - id)
                }
            }
        }
        val spotifyWrite = async {
            if (!targets.spotify) return@async
            val account = spotifyAccount ?: return@async
            val owner = account.username()
            val api = SpotifyFavoritesApi(transport, account)
            val targets = if (spotifyItems.isNotEmpty()) spotifyItems else {
                val query = listOf(title, author).filter(String::isNotBlank).joinToString(" ")
                val candidates = attempt { api.searchEntries(query, kind) }.orEmpty()
                    .filter { normalizeLibraryTitle(it.title) == normalizeLibraryTitle(title) }
                    .filter { kind != "album" || author.isBlank() ||
                        it.subtitle.orEmpty().split(",").any { candidate ->
                            author.split(",").any { normalizeLibraryTitle(it) == normalizeLibraryTitle(candidate) }
                        }
                    }
                candidates.firstOrNull()?.let { candidate ->
                    listOf(candidate.copy(youtubeId = id, youtubeTitle = title, youtubeArtwork = artwork,
                        youtubePlaylistId = youtubeTarget.takeIf { kind == "album" },
                        youtubeChannelId = youtubeTarget.takeIf { kind == "artist" }))
                }.orEmpty()
            }
            if (targets.isEmpty()) return@async
            writeMutex.withLock {
                val at = System.currentTimeMillis()
                update { current ->
                    if (current.spotifyOwner != owner) current else current.copy(
                        spotifyLibrary = if (liked) current.spotifyLibrary + targets.filter { target ->
                            current.spotifyLibrary.none { it.uri == target.uri }
                        } else current.spotifyLibrary,
                        pendingSpotifyAlbums = current.pendingSpotifyAlbums +
                            targets.associate { it.uri to PendingLike(liked, at) },
                    )
                }
                flushSpotifyWrites(api)
            }
        }
        attempt { youtubeWrite.await() }
        attempt { spotifyWrite.await() }
        Unit
    }

    suspend fun youtubeCollectionIds(kind: String): Set<String> {
        val owner = youtubeOwners.first() ?: return emptySet()
        val state = snapshots.first()
        return if (kind == "album") state.youtubeAlbumOrder.takeIf { state.youtubeAlbumOwner == owner }.orEmpty().toSet()
        else state.youtubeArtists.takeIf { state.youtubeArtistOwner == owner }.orEmpty()
    }

    suspend fun spotifyCollectionIds(kind: String): Set<String> = snapshots.first().let { state ->
        state.spotifyLibrary.filter { it.kind == kind && state.pendingSpotifyAlbums[it.uri]?.liked != false }
            .mapNotNull { it.youtubeId }.toSet()
    }

    suspend fun isInitialYouTubeImport(kind: String): Boolean {
        val owner = youtubeOwners.first() ?: return false
        val state = snapshots.first()
        return when (kind) {
            "album" -> state.youtubeAlbumOwner != owner || !state.hasYouTubeAlbumSnapshot
            "artist" -> state.youtubeArtistOwner != owner || !state.hasYouTubeArtistSnapshot
            else -> state.youtubePlaylistOwner != owner
        }
    }

    suspend fun recordYouTubeArtists(ids: Set<String>) {
        val owner = youtubeOwners.first() ?: return
        update { it.copy(youtubeArtistOwner = owner, youtubeArtists = ids, hasYouTubeArtistSnapshot = true) }
    }

    suspend fun recordYouTubePlaylists() {
        val owner = youtubeOwners.first() ?: return
        update { it.copy(youtubePlaylistOwner = owner) }
    }

    private suspend fun flushSpotifyWrites(api: SpotifyFavoritesApi) {
        val snapshot = snapshots.first()
        var failed = false
        for ((songId, pending) in snapshot.pendingSpotify) {
            try {
                val existing = snapshot.spotifyMatches.filterValues { it == songId }.keys
                val saved = existing.filter { it in snapshot.spotifyTracks }
                val targets = if (pending.liked) {
                    saved.take(1).ifEmpty {
                        existing.take(1).ifEmpty { listOfNotNull(matchSpotify(api, songId)) }
                    }
                } else {
                    saved.ifEmpty { if (existing.isEmpty()) listOfNotNull(matchSpotify(api, songId)) else existing.toList() }
                }
                // Check an uncached recording before the first save so an existing date is preserved.
                val originalDates = if (pending.liked && saved.isEmpty() && targets.isNotEmpty()) api.savedTracks() else emptyMap()
                if (!pending.liked || saved.isEmpty()) {
                    for (uri in targets) {
                        if (!pending.liked || uri !in originalDates) api.setSaved(uri, (pending.at / 1000L).takeIf { pending.liked })
                    }
                }
                update { state ->
                    val likes = state.spotifyTracks.toMutableMap()
                    for (uri in targets) {
                        if (pending.liked) {
                            val date = if (uri in originalDates) originalDates[uri]?.times(1000L) else pending.at
                            likes.putIfAbsent(uri, SpotifyLike(date))
                        } else likes.remove(uri)
                    }
                    state.copy(
                        spotifyTracks = likes,
                        spotifyMatches = state.spotifyMatches + targets.associateWith { songId },
                        pendingSpotify = if (state.pendingSpotify[songId] == pending) state.pendingSpotify - songId
                            else state.pendingSpotify,
                    )
                }
                failed = failed || targets.isEmpty()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
        for ((uri, pending) in snapshot.pendingSpotifyAlbums) {
            try {
                api.setSaved(uri, (pending.at / 1000L).takeIf { pending.liked })
                update { state ->
                    state.copy(
                        spotifyLibrary = if (pending.liked) state.spotifyLibrary.map { item ->
                            if (item.uri == uri) item.copy(savedAt = pending.at) else item
                        } else state.spotifyLibrary.filterNot { it.uri == uri },
                        pendingSpotifyAlbums = if (state.pendingSpotifyAlbums[uri] == pending)
                            state.pendingSpotifyAlbums - uri else state.pendingSpotifyAlbums,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
        if (snapshot.pendingSpotify.isNotEmpty() || snapshot.pendingSpotifyAlbums.isNotEmpty()) {
            mutableStatus.value = mutableStatus.value.copy(writeFailed = failed)
        }
    }

    suspend fun discardYouTubeWrites() {
        update { it.copy(pendingYouTube = emptyMap()) }
    }

    suspend fun pendingYouTubeWrites(): Map<String, Boolean> {
        val owner = youtubeOwners.first() ?: return emptyMap()
        val snapshot = snapshots.first()
        return snapshot.pendingYouTube.takeIf { snapshot.youtubeOwner == owner }.orEmpty().mapValues { it.value.liked }
    }

    suspend fun confirmYouTubeWrite(id: String, liked: Boolean) {
        val owner = youtubeOwners.first() ?: return
        update { snapshot ->
            if (snapshot.youtubeOwner != owner || snapshot.pendingYouTube[id]?.liked != liked) snapshot
            else snapshot.copy(
                pendingYouTube = snapshot.pendingYouTube - id,
                youtubeOrder = if (liked) listOf(id) + snapshot.youtubeOrder.filterNot { it == id }
                    else snapshot.youtubeOrder.filterNot { it == id },
            )
        }
    }

    suspend fun recordYouTubeLibrary(ids: List<String>, pending: Set<String>): List<String> {
        val owner = youtubeOwners.first() ?: return emptyList()
        val distinctIds = ids.distinct()
        val remote = distinctIds.toHashSet()
        val observedAt = System.currentTimeMillis()
        var removed = emptyList<String>()
        update { old ->
            val sameAccount = old.youtubeOwner == owner
            val pendingWrites = old.pendingYouTube.takeIf { sameAccount }.orEmpty()
            removed = if (sameAccount) old.youtubeOrder.filter { it !in remote && it !in pending && it !in pendingWrites && old.localLikes[it]?.liked != true }
                else emptyList()
            val knownTracks = old.youtubeOrder.toHashSet()
            val newlyObserved = if (sameAccount && old.hasYouTubeSnapshot) {
                distinctIds.filter { it !in knownTracks && it !in pending && it !in pendingWrites }
            } else emptyList()
            val activity = old.youtubeTrackAddedAt.takeIf { sameAccount }.orEmpty()
                .filterKeys { it in remote } + newlyObserved.associateWith { observedAt }
            old.copy(
                youtubeOwner = owner, hasYouTubeSnapshot = true, youtubeOrder = distinctIds,
                youtubeTrackAddedAt = activity,
                pendingYouTube = pendingWrites,
            )
        }
        return removed
    }

    suspend fun recordYouTubeAlbums(ids: List<String>) {
        val owner = youtubeOwners.first() ?: return
        val distinctIds = ids.distinct()
        val remote = distinctIds.toHashSet()
        val observedAt = System.currentTimeMillis()
        update { old ->
            val sameAccount = old.youtubeAlbumOwner == owner
            val newlyObserved = if (sameAccount && old.hasYouTubeAlbumSnapshot) {
                distinctIds.filterNot(old.youtubeAlbumOrder.toHashSet()::contains)
            } else emptyList()
            old.copy(
                youtubeAlbumOwner = owner,
                hasYouTubeAlbumSnapshot = true,
                youtubeAlbumOrder = distinctIds,
                youtubeAlbumAddedAt = old.youtubeAlbumAddedAt.takeIf { sameAccount }.orEmpty()
                    .filterKeys { it in remote } + newlyObserved.associateWith { observedAt },
            )
        }
    }


    private suspend fun matchSpotify(api: SpotifyFavoritesApi, songId: String): String? {
        val song = database.song(songId).first() ?: return null
        val names = song.artists.map { it.name }
        val artist = names.firstOrNull() ?: return null
        val source = SpotifyExportTrack(song.song.title, names, song.song.duration.takeIf { it > 0 }, "")
        return api.search("${song.song.title} $artist").mapNotNull { track ->
            SpotifyTrackCandidateScoring.score(
                source = source,
                sourceAlbum = song.song.albumName,
                title = track.title,
                artists = track.artists,
                durationSeconds = track.durationSeconds,
                album = track.album,
            )
                ?.let { track.uri to it }
        }.maxByOrNull { it.second }?.first
    }

    private fun matchYouTubeArtist(title: String, candidates: List<ArtistItem>): ArtistItem? {
        val selected = SpotifyArtistMatchPolicy.select(
            title,
            candidates.map { SpotifyArtistNameCandidate(it.id, it.title) },
        ) ?: return null
        return candidates.firstOrNull { it.id == selected.id }
    }

    private fun normalizeLibraryTitle(title: String): String =
        SpotifyArtistMatchPolicy.normalizeLibraryTitle(title)

    private suspend fun selectSpotifyAccount(username: String) {
        update { old ->
            if (old.spotifyOwner == username) old else old.copy(
                spotifyOwner = username, spotifyTracks = emptyMap(), spotifyMatches = emptyMap(),
                spotifyTrackInfo = emptyMap(), spotifyLibrary = emptyList(),
                spotifyAlbumMatches = emptyMap(), seededSpotifyAlbums = emptySet(),
                spotifyImportedKinds = emptySet(), spotifyTrackBaseline = null,
                pendingSpotifyAlbums = emptyMap(),
                pendingSpotify = emptyMap(),
            )
        }
    }

    private suspend fun update(block: (FavoriteSnapshot) -> FavoriteSnapshot) {
        favoriteStore.edit { data ->
            val previous = decodeSnapshot(data[favoritesKey])
            val updated = block(previous)
            if (previous != updated) {
                val encoded = FavoriteSnapshotCodec.encode(updated)
                data[favoritesKey] = encoded
                decodedSnapshot = encoded to updated
            }
        }
    }

    companion object {
        fun spotifyPlaylistId(id: String) = "$SPOTIFY_PLAYLIST_PREFIX$id"
    }

}

