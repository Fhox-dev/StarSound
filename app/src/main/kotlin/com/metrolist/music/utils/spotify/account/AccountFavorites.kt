package com.metrolist.music.utils.spotify.account

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.FavoriteSourcePriority
import com.metrolist.music.constants.FavoriteSourcePriorityKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.AlbumArtistMap
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.ui.utils.prefetchThumbnails
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.spotify.SpotifyExportTrack
import com.metrolist.music.utils.spotify.account.SpotifyFavoritesApi.PlaylistContents
import com.metrolist.music.utils.spotify.SpotifyTrackMatcher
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

private val Context.favoriteStore by preferencesDataStore("account_favorites")
private val favoritesKey = stringPreferencesKey("snapshot")

@Serializable
private data class FavoriteSnapshot(
    val spotifyOwner: String? = null,
    val spotifyTracks: Map<String, SpotifyLike> = emptyMap(),
    val spotifyTrackBaseline: Long? = null,
    val spotifyTrackInfo: Map<String, SpotifyTrackInfo> = emptyMap(),
    val spotifyLibrary: List<SpotifyLibraryItem> = emptyList(),
    val spotifyAlbumMatches: Map<String, String> = emptyMap(),
    val seededSpotifyAlbums: Set<String> = emptySet(),
    val spotifyImportedKinds: Set<String> = emptySet(),
    val youtubeArtists: Set<String> = emptySet(),
    val youtubeArtistOwner: String? = null,
    val hasYouTubeArtistSnapshot: Boolean = false,
    val youtubePlaylistOwner: String? = null,
    val pendingSpotifyAlbums: Map<String, PendingLike> = emptyMap(),
    val spotifyMatches: Map<String, String> = emptyMap(),
    val pendingSpotify: Map<String, PendingLike> = emptyMap(),
    val youtubeOwner: String? = null,
    val hasYouTubeSnapshot: Boolean = false,
    val youtubeOrder: List<String> = emptyList(),
    val youtubeTrackAddedAt: Map<String, Long> = emptyMap(),
    val youtubeAlbumOwner: String? = null,
    val hasYouTubeAlbumSnapshot: Boolean = false,
    val youtubeAlbumOrder: List<String> = emptyList(),
    val youtubeAlbumAddedAt: Map<String, Long> = emptyMap(),
    val pendingYouTube: Map<String, PendingLike> = emptyMap(),
    val localLikes: Map<String, LocalLike> = emptyMap(),
)

@Serializable
private data class SpotifyLike(val addedAt: Long?)

@Serializable
private data class SpotifyTrackInfo(val title: String, val artist: String, val artwork: String? = null)

@Serializable
private data class LocalLike(
    val liked: Boolean,
    val at: Long,
    val localFile: Boolean = false,
    val youtubeOwner: String? = null,
)

@Serializable
private data class PendingLike(val liked: Boolean, val at: Long)

private fun mergeFavoriteOrders(
    youtube: List<String>,
    spotify: List<String>,
    priority: FavoriteSourcePriority,
): List<String> = when (priority) {
    FavoriteSourcePriority.SPOTIFY -> spotify + youtube
    FavoriteSourcePriority.AUTOMATIC,
    FavoriteSourcePriority.YOUTUBE_MUSIC -> youtube + spotify
}.distinct()

// Reserve two date ranges for the initial import, leaving actual user activity above both.
internal fun initialLibraryDate(spotify: Boolean, index: Int): LocalDateTime =
    LocalDateTime.of(2000, if (spotify) 2 else 1, 25, 0, 0).minusSeconds(index.toLong())

internal fun LocalDateTime?.libraryOrderDate(spotifyFirst: Boolean): LocalDateTime? =
    if (!spotifyFirst && this?.year == 2000) {
        when (monthValue) {
            1 -> plusMonths(1)
            2 -> minusMonths(1)
            else -> this
        }
    } else this

data class UnmatchedSpotifyLike(val uri: String, val title: String?, val artist: String?)

data class SpotifySyncState(
    val connected: Boolean = false,
    val syncing: Boolean = false,
    val synced: Boolean = false,
    val unmatched: Int = 0,
    val failed: Boolean = false,
    val writeFailed: Boolean = false,
)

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
    private val trackSearchPermits = Semaphore(3)
    private val favoritesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var activeRefreshJob: Job? = null
    private var session: SpotifySession? = null
    private val mutableStatus = MutableStateFlow(SpotifySyncState())
    val status = mutableStatus.asStateFlow()

    private val snapshots = context.favoriteStore.data.map { decode(it[favoritesKey]) }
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

    private data class Favorites(
        val dates: Map<String, Long?>,
        val youtubeOrder: List<String>,
        val mergedOrder: List<String>,
        val priority: FavoriteSourcePriority,
        val allowLegacyLikes: Boolean,
    )

    private val favorites = combine(snapshots, youtubeOwners, favoritePriority) { snapshot, youtubeOwner, configuredPriority ->
        val dates = linkedMapOf<String, Long?>()
        fun add(id: String, at: Long?) {
            val previous = dates[id]
            if (id !in dates || at != null && (previous == null || at > previous)) dates[id] = at
        }
        val hasYouTubeSnapshot = youtubeOwner != null && snapshot.youtubeOwner == youtubeOwner && snapshot.hasYouTubeSnapshot
        val youtubeOrder = snapshot.youtubeOrder.takeIf { hasYouTubeSnapshot }.orEmpty()
        youtubeOrder.forEach { id ->
            val local = snapshot.localLikes[id]
            if (local?.liked != false) add(id, local?.at)
        }
        snapshot.localLikes.forEach { (id, like) ->
            if (like.liked && (like.localFile || like.youtubeOwner == null || like.youtubeOwner == youtubeOwner)) {
                add(id, like.at)
            }
        }
        snapshot.spotifyTracks.forEach { (uri, like) ->
            val id = snapshot.spotifyMatches[uri] ?: return@forEach
            if (snapshot.pendingSpotify[id]?.liked != false) add(id, like.addedAt)
        }
        val spotifyOrder = snapshot.spotifyTracks.entries
            .sortedByDescending { it.value.addedAt }
            .mapNotNull { (uri, _) -> snapshot.spotifyMatches[uri] }
            .filter { snapshot.pendingSpotify[it]?.liked != false }
        val priority = if (configuredPriority == FavoriteSourcePriority.AUTOMATIC) {
            FavoriteSourcePriority.SPOTIFY
        } else configuredPriority
        Favorites(
            dates = dates,
            youtubeOrder = youtubeOrder,
            mergedOrder = mergeFavoriteOrders(youtubeOrder, spotifyOrder, priority),
            priority = priority,
            allowLegacyLikes = youtubeOwner == null && snapshot.youtubeOwner == null,
        )
    }.distinctUntilChanged()

    val resolvedFavoritePriority = favorites.map { it.priority }.distinctUntilChanged()
    val combinedFavoriteSongIds = favorites
        .map { it.dates.keys.toSet() }
        .distinctUntilChanged()
        .stateIn(favoritesScope, SharingStarted.Eagerly, emptySet())

    private val resolvedFavorites = favorites.map { favorites ->
        favorites.dates.keys.toList().chunked(400).flatMap { database.getSongsByIds(it) } to favorites
    }

    val combinedSongs = combine(
        database.starredSongsByRowIdAsc(), database.likedSongsByNameAsc(), resolvedFavorites,
    ) { stars, previousLikes, (likes, favorites) ->
        val order = favorites.mergedOrder.withIndex().associate { (index, id) -> id to index }
        val youtubeOrder = favorites.youtubeOrder.withIndex().associate { (index, id) -> id to index }
        val local = previousLikes.filter { !it.song.isEpisode && (it.song.isLocal || favorites.allowLegacyLikes) }
        (stars + likes + local).filterNot { it.song.isEpisode }.distinctBy(Song::id).sortedWith(
            compareBy<Song> { order[it.id] ?: Int.MAX_VALUE }
                .thenBy { youtubeOrder[it.id] ?: Int.MAX_VALUE },
        )
    }.distinctUntilChanged().flowOn(Dispatchers.IO)
        .shareIn(favoritesScope, SharingStarted.Eagerly, replay = 1)

    val unmatchedSpotifyLikes = snapshots.map { snapshot ->
        snapshot.spotifyTracks.entries.asSequence()
            .filter { it.key !in snapshot.spotifyMatches }
            .sortedByDescending { it.value.addedAt }
            .map { (uri, _) ->
                val info = snapshot.spotifyTrackInfo[uri]
                UnmatchedSpotifyLike(uri, info?.title, info?.artist)
            }.toList()
    }.distinctUntilChanged()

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
                if (clearLibraryData) context.favoriteStore.edit { it.remove(favoritesKey) }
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
                    importSpotifyCollections(owner, "album", source.first, source.second)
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
        val unknown = cached.spotifyTracks.keys.filter { it !in cached.spotifyTrackInfo || it !in cached.spotifyMatches }
        coroutineScope {
            val batches = Channel<List<SpotifyFavoriteTrack>>(Channel.UNLIMITED)
            launch {
                try {
                    for (batch in unknown.chunked(40)) {
                        val metadata = attempt { api.metadata(batch) } ?: break
                        update { state ->
                            if (state.spotifyOwner != owner) state else state.copy(
                                spotifyTrackInfo = state.spotifyTrackInfo + metadata.filter { it.uri in state.spotifyTracks }
                                    .associate { it.uri to SpotifyTrackInfo(it.title, it.artists.joinToString(", "), it.artwork) }
                            )
                        }
                        batches.send(metadata)
                    }
                } finally {
                    batches.close()
                }
            }
            for (metadataPage in batches) for (metadata in metadataPage.chunked(4)) {
                val known = snapshots.first().spotifyMatches
                val resolved = resolveSpotifyTracks(metadata.filterNot { it.uri in known })
                update { state ->
                    if (state.spotifyOwner != owner) state else state.copy(spotifyMatches = state.spotifyMatches + resolved)
                }
            }
        }
        val saved = snapshots.first()
        mutableStatus.value = mutableStatus.value.copy(unmatched = saved.spotifyTracks.keys.count { it !in saved.spotifyMatches })
    }

    private suspend fun resolveSpotifyTracks(metadata: List<SpotifyFavoriteTrack>): Map<String, String> {
        val matches = coroutineScope {
            metadata.map { track ->
                async {
                    trackSearchPermits.withPermit { attempt { matchYouTube(track) }?.let { track.uri to it } }
                }
            }.awaitAll().filterNotNull()
        }
        if (matches.isNotEmpty()) {
            database.withTransaction {
                matches.forEach { (_, song) ->
                    val metadata = song.toMediaMetadata()
                    // Resolving an album or playlist track must not turn it into a favorite.
                    insert(metadata) { it.copy(liked = false, likedDate = null, inLibrary = null, starred = false) }
                }
            }
        }
        return matches.associate { (uri, song) -> uri to song.id }
    }

    private suspend fun importSpotifyPlaylists(
        owner: String, api: SpotifyFavoritesApi, playlists: List<SpotifyLibraryItem>,
    ): Boolean = coroutineScope {
        val existing = database.playlistsByNameAsc().first().filter { it.id.startsWith(SPOTIFY_PLAYLIST_PREFIX) }
            .associateBy { it.id }
        val initial = "playlist" !in snapshots.first().spotifyImportedKinds
        val playlistTrackPermits = Semaphore(2)
        val trackImports = mutableListOf<kotlinx.coroutines.Deferred<Boolean>>()
        var success = true
        for (batch in playlists.withIndex().chunked(4)) {
            val prepared = coroutineScope {
                batch.map { (index, item) ->
                    async {
                        val id = spotifyPlaylistId(item.id)
                        val previous = existing[id]?.playlist
                        val addedAt = if (initial) initialLibraryDate(true, index) else LocalDateTime.now()
                        val sharedAddedAt = addedAt.toKotlinxLocalDateTime()
                        val playlist = (previous ?: PlaylistEntity(
                            id = id, name = item.title, isEditable = false, isLocal = true,
                            bookmarkedAt = sharedAddedAt,
                            createdAt = sharedAddedAt,
                        )).copy(
                            name = item.title,
                            createdAt = if (initial) sharedAddedAt else previous?.createdAt ?: sharedAddedAt,
                            bookmarkedAt = if (initial) sharedAddedAt else previous?.bookmarkedAt ?: sharedAddedAt,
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
            (existing.keys - ids).forEach { id -> existing[id]?.playlist?.let(::delete) }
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
                visibleBatch.forEachIndexed { index, item ->
                    val id = item?.youtubeId ?: return@forEachIndexed
                    val addedAt = if (initial) initialLibraryDate(true, batch[index].index) else LocalDateTime.now()
                    if (kind == "album") {
                        val album = getAlbumEntity(id)
                        val saved = (album ?: AlbumEntity(id = id, title = item.youtubeTitle ?: item.title,
                            playlistId = item.youtubePlaylistId, thumbnailUrl = item.youtubeArtwork ?: item.artwork,
                            songCount = 0, duration = 0, albumType = item.youtubeAlbumType,
                            year = item.youtubeAlbumYear, releaseDate = item.youtubeAlbumReleaseDate,
                            explicit = item.youtubeAlbumExplicit)).copy(
                            bookmarkedAt = album?.bookmarkedAt?.takeUnless {
                                initial && item.uri in before.seededSpotifyAlbums && id !in before.youtubeAlbumOrder
                            } ?: addedAt.toKotlinxLocalDateTime(),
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
            removed.forEach { id ->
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

    private suspend fun readSpotifyPlaylist(api: SpotifyFavoritesApi, playlist: PlaylistEntity): PlaylistContents {
        val spotifyId = playlist.id.removePrefix(SPOTIFY_PLAYLIST_PREFIX)
        return try {
            api.playlistContents(spotifyId)
        } catch (failure: SpotifyFailure) {
            if (failure.status !in 400..499 || failure.status in setOf(401, 429)) throw failure
            api.publicPlaylistContents(spotifyId, playlist.remoteSongCount)
        }
    }

    private suspend fun prepareSpotifyPlaylist(
        owner: String, api: SpotifyFavoritesApi, playlist: PlaylistEntity, contents: PlaylistContents,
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
                if (playlistSongMaps(playlist.id, 0).isEmpty()) rows.forEach(::insert)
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

    private fun com.metrolist.music.db.DatabaseDao.storeSpotifyPlaylist(
        playlist: PlaylistEntity, prepared: PreparedPlaylist,
    ) {
        if (prepared.complete || prepared.rows.isNotEmpty() &&
            prepared.rows.size >= playlistSongMaps(playlist.id, 0).size) {
            clearPlaylist(playlist.id)
            prepared.rows.forEach(::insert)
        }
        update(playlist.copy(thumbnailUrl = prepared.artwork, remoteSongCount = prepared.total))
    }

    private suspend fun hydrateSpotifyPlaylist(
        owner: String, api: SpotifyFavoritesApi, playlist: PlaylistEntity, contents: PlaylistContents? = null,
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

    val homeSpotifyLikes = snapshots.map { state ->
        state.spotifyTracks.entries.sortedByDescending { it.value.addedAt }.asSequence().mapNotNull { (uri, _) ->
            state.spotifyTrackInfo[uri]?.let { SpotifyLibraryItem(uri, it.title, it.artist, it.artwork) }
        }.take(10).toList()
    }.distinctUntilChanged()

    suspend fun spotifyTrack(uri: String): Song? {
        val videoId = snapshots.first().spotifyMatches[uri] ?: return null
        return database.song(videoId).first()
    }

    suspend fun resolveUnmatchedSpotifyTrack(uri: String): Song? = withContext(Dispatchers.IO) {
        spotifyTrack(uri)?.let { return@withContext it }
        val account = currentSession() ?: return@withContext null
        val owner = account.username()
        if (snapshots.first().spotifyOwner != owner) return@withContext null
        val track = SpotifyFavoritesApi(transport, account).metadata(listOf(uri)).firstOrNull()
            ?: return@withContext null
        val resolved = resolveSpotifyTracks(listOf(track))[uri] ?: return@withContext null
        update { state ->
            if (state.spotifyOwner == owner) state.copy(spotifyMatches = state.spotifyMatches + (uri to resolved)) else state
        }
        mutableStatus.value = mutableStatus.value.copy(unmatched = snapshots.first().let { state ->
            state.spotifyTracks.keys.count { it !in state.spotifyMatches }
        })
        database.song(resolved).first()
    }

    suspend fun libraryDestination(item: SpotifyLibraryItem): String? {
        if (item.kind == "playlist") return "local_playlist/${spotifyPlaylistId(item.id)}"
        item.youtubeId?.let { id ->
            return when (item.kind) {
                "album" -> "album/$id"
                "artist" -> "artist/$id"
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
                    .firstOrNull()?.browseId?.let { "album/$it" }
            }
            "artist" -> YouTube.search(text, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items.orEmpty()
                .filterIsInstance<ArtistItem>()
                .let { matchYouTubeArtist(item.title, it) }
                ?.id?.let { "artist/$it" }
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
            val spotifySaved = state.spotifyTracks.keys.any { state.spotifyMatches[it] == song.id }
            val youtubeSaved = state.youtubeOwner == owner &&
                (song.id in state.youtubeOrder || state.pendingYouTube[song.id]?.liked == true)
            sendToYouTube = owner != null && (song.liked || youtubeSaved || !spotifySaved)
            val sendToSpotify = account != null && (song.liked || spotifySaved || state.pendingSpotify[song.id]?.liked == true)
            if ((state.localLikes[song.id]?.at ?: Long.MIN_VALUE) > at) return@update state
            state.copy(
                localLikes = state.localLikes + (song.id to LocalLike(song.liked, at, song.isLocal, owner)),
                youtubeOwner = owner ?: state.youtubeOwner,
                hasYouTubeSnapshot = state.hasYouTubeSnapshot && (owner == null || owner == state.youtubeOwner),
                youtubeOrder = if (owner == null || owner == state.youtubeOwner) state.youtubeOrder else emptyList(),
                pendingYouTube = if (!sendToYouTube) state.pendingYouTube else
                    state.pendingYouTube.takeIf { owner == state.youtubeOwner }.orEmpty() +
                        (song.id to PendingLike(song.liked, at)),
                pendingSpotify = if (!sendToSpotify) state.pendingSpotify else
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
                current.playlistId, updated.bookmarkedAt != null)
        }
    }

    suspend fun writeArtistFavorite(artist: ArtistEntity, channelId: String, liked: Boolean) {
        if (artist.isLocal || artist.isPrivatelyOwnedArtist) return
        writeCollectionFavorite("artist", artist.id, artist.name, "", artist.thumbnailUrl, channelId, liked)
    }

    private suspend fun writeCollectionFavorite(
        kind: String, id: String, title: String, author: String, artwork: String?, youtubeTarget: String?, liked: Boolean,
    ) = collectionWriteMutex.withLock {
        coroutineScope {
            attempt { updateCollectionFavorite(kind, id, title, author, artwork, youtubeTarget, liked) }
        }
    }

    private suspend fun updateCollectionFavorite(
        kind: String, id: String, title: String, author: String, artwork: String?, youtubeTarget: String?, liked: Boolean,
    ) = supervisorScope {
        val state = snapshots.first()
        val spotifyItems = state.spotifyLibrary.filter { it.kind == kind && it.youtubeId == id }
        val youtubeOwner = youtubeOwners.first()
        val fromYouTube = if (kind == "album") {
            state.youtubeAlbumOwner == youtubeOwner && id in state.youtubeAlbumOrder
        } else state.youtubeArtistOwner == youtubeOwner && id in state.youtubeArtists
        val youtubeWrite = async {
            if (youtubeOwner == null || (!liked && spotifyItems.isNotEmpty() && !fromYouTube)) return@async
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
            if (!liked && spotifyItems.isEmpty()) return@async
            val account = currentSession() ?: return@async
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
            removed = if (sameAccount) old.youtubeOrder.filter { it !in remote && it !in pending && it !in pendingWrites }
                else emptyList()
            val knownTracks = old.youtubeOrder.toHashSet()
            val newlyObserved = if (sameAccount && old.hasYouTubeSnapshot) {
                distinctIds.filter { it !in knownTracks && it !in pending && it !in pendingWrites }
            } else emptyList()
            val activity = old.youtubeTrackAddedAt.takeIf { sameAccount }.orEmpty()
                .filterKeys { it in remote } + newlyObserved.associateWith { observedAt }
            val localLikes = old.localLikes.filter { (id, like) ->
                (like.localFile || like.youtubeOwner == null) && like.liked ||
                    sameAccount && like.youtubeOwner == owner &&
                    (id in pending || id in pendingWrites || like.liked && id in remote)
            }
            old.copy(
                youtubeOwner = owner, hasYouTubeSnapshot = true, youtubeOrder = distinctIds,
                youtubeTrackAddedAt = activity,
                localLikes = localLikes, pendingYouTube = pendingWrites,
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

    private suspend fun matchYouTube(track: SpotifyFavoriteTrack): SongItem? {
        val artist = track.artists.firstOrNull() ?: return null
        val source = track.asExportTrack()
        fun best(songs: List<SongItem>) = songs.asSequence().filterNot { it.isEpisode }.mapNotNull { song ->
            matchScore(source, track.album, song.title, song.artists.map { it.name }, song.duration, song.album?.name)
                ?.let { song to (it - if (song.isVideoSong) 0.05 else 0.0) }
        }.maxByOrNull { it.second }?.first
        val query = "${track.title} $artist"
        return best(YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrThrow().items.filterIsInstance<SongItem>())
            ?: best(YouTube.searchSummary(query).getOrNull()?.summaries.orEmpty()
                .flatMap { it.items }.filterIsInstance<SongItem>())
    }

    private suspend fun matchSpotify(api: SpotifyFavoritesApi, songId: String): String? {
        val song = database.song(songId).first() ?: return null
        val names = song.artists.map { it.name }
        val artist = names.firstOrNull() ?: return null
        val source = SpotifyExportTrack(song.song.title, names, song.song.duration.takeIf { it > 0 }, "")
        return api.search("${song.song.title} $artist").mapNotNull { track ->
            matchScore(source, song.song.albumName, track.title, track.artists, track.durationSeconds, track.album)
                ?.let { track.uri to it }
        }.maxByOrNull { it.second }?.first
    }

    private fun SpotifyFavoriteTrack.asExportTrack() = SpotifyExportTrack(title, artists, durationSeconds, uri)

    private fun matchScore(
        source: SpotifyExportTrack, sourceAlbum: String?, title: String, artists: List<String>,
        duration: Int?, album: String?,
    ): Double? {
        val score = SpotifyTrackMatcher.score(source, title, artists, duration) ?: return null
        if (versions(source.title, sourceAlbum) != versions(title, album)) return null
        if (score < 0.91) return null
        return score + if (sourceAlbum != null && sourceAlbum.equals(album, ignoreCase = true)) 0.08 else 0.0
    }

    private fun versions(title: String, album: String?) = Regex("\\b(remaster(?:ed)?|deluxe|anniversary)\\b", RegexOption.IGNORE_CASE)
        .findAll("$title ${album.orEmpty()}").map { it.value.lowercase().removeSuffix("ed") }.toSet()

    private fun matchYouTubeArtist(title: String, candidates: List<ArtistItem>): ArtistItem? {
        val normalized = normalizeLibraryTitle(title)
        if (normalized.length < 2) return null

        val uniqueCandidates = candidates.distinctBy(ArtistItem::id)
        val exactMatches = uniqueCandidates.filter { normalizeLibraryTitle(it.title) == normalized }
        if (exactMatches.size == 1) return exactMatches.single()
        if (exactMatches.size > 1) return null

        // Allow small spelling variants while avoiding broad prefix/token matches that can
        // silently link a different artist with a similar name.
        val maxDistance = when {
            normalized.length < 7 -> 0
            normalized.length < 13 -> 1
            else -> 2
        }
        if (maxDistance == 0) return null

        val ranked = uniqueCandidates.mapNotNull { candidate ->
            val candidateName = normalizeLibraryTitle(candidate.title)
            if (candidateName.length < 2) return@mapNotNull null
            val distance = artistNameEditDistance(normalized, candidateName, maxDistance)
            if (distance > maxDistance) null else candidate to distance
        }.sortedBy { it.second }

        val best = ranked.firstOrNull() ?: return null
        val hasAmbiguousRunnerUp = ranked.drop(1).firstOrNull()?.second?.let { it <= best.second } == true
        return best.first.takeUnless { hasAmbiguousRunnerUp }
    }

    private fun artistNameEditDistance(first: String, second: String, cutoff: Int): Int {
        if (kotlin.math.abs(first.length - second.length) > cutoff) return cutoff + 1
        var previous = IntArray(second.length + 1) { it }
        for (i in first.indices) {
            val current = IntArray(second.length + 1)
            current[0] = i + 1
            var rowMinimum = current[0]
            for (j in second.indices) {
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + if (first[i] == second[j]) 0 else 1,
                )
                rowMinimum = minOf(rowMinimum, current[j + 1])
            }
            if (rowMinimum > cutoff) return cutoff + 1
            previous = current
        }
        return previous[second.length]
    }

    private fun normalizeLibraryTitle(title: String): String =
        java.text.Normalizer.normalize(title.lowercase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .filter(Char::isLetterOrDigit)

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
        context.favoriteStore.edit { data ->
            val previous = decode(data[favoritesKey])
            val updated = block(previous)
            if (previous != updated) data[favoritesKey] = Json.encodeToString(updated)
        }
    }

    companion object {
        private const val SPOTIFY_PLAYLIST_PREFIX = "SPP_"
        fun spotifyPlaylistId(id: String) = "$SPOTIFY_PLAYLIST_PREFIX$id"
    }

    private fun decode(raw: String?): FavoriteSnapshot = raw?.let {
        runCatching { Json.decodeFromString<FavoriteSnapshot>(it) }.getOrNull()
    } ?: FavoriteSnapshot()
}

