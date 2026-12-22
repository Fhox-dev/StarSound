/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)

package com.metrolist.music.viewmodels

import android.content.Context
import timber.log.Timber
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.utils.needsPreciseAlbumReleaseDate
import com.metrolist.innertube.utils.completed
import com.metrolist.music.constants.AlbumSortDescendingKey
import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.AlbumSortTypeKey
import com.metrolist.music.constants.ArtistFilter
import com.metrolist.music.constants.ArtistFilterKey
import com.metrolist.music.constants.ArtistSongSortDescendingKey
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.constants.ArtistSongSortTypeKey
import com.metrolist.music.constants.ArtistSortDescendingKey
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.ArtistSortTypeKey
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.constants.HideYoutubeShortsKey
import com.metrolist.music.constants.LibraryFilter
import com.metrolist.music.constants.PlaylistSortDescendingKey
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.constants.PlaylistSortTypeKey
import com.metrolist.music.constants.SongSortDescendingKey
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.constants.SongSortTypeKey
import com.metrolist.music.constants.DismissedListenedAlbumsKey
import com.metrolist.music.constants.DismissedContinueListeningAlbumsKey
import com.metrolist.music.constants.ContinueListeningHiddenKey
import com.metrolist.music.constants.ContinueListeningIgnoredVisitsKey
import com.metrolist.music.constants.ContinueListeningLastIgnoredVisitKey
import com.metrolist.music.constants.DismissedSuggestedFollowArtistsKey
import com.metrolist.music.constants.RecentlySuggestedAlbumsKey
import com.metrolist.music.constants.TopSize
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.data.remote.AlbumReleaseDateRepository
import com.metrolist.music.data.remote.AlbumReleaseDateSource
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.isSingleRelease
import com.metrolist.music.db.entities.GlobalAlbumPlayEvent
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.discovery.AlbumRecommendationsGenerator
import com.metrolist.music.discovery.AndroidAlbumRecommendationsDataSource
import com.metrolist.music.extensions.filterExplicit
import com.metrolist.music.extensions.filterExplicitAlbums
import com.metrolist.music.extensions.filterVideoSongs
import com.metrolist.music.extensions.filterYoutubeShorts
import com.metrolist.music.extensions.matchesNormalizedQuery
import com.metrolist.music.extensions.normalizeForSearch
import com.metrolist.music.extensions.toEnum
import com.metrolist.music.models.DischiPerTeItem
import com.metrolist.music.playback.DownloadUtil
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.repository.DailyChartRepository
import com.metrolist.music.utils.PodcastRefreshTrigger
import com.metrolist.music.utils.SyncUtils
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import com.metrolist.music.utils.reportException
import androidx.core.net.toUri
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import com.metrolist.music.ui.component.StarSoundFolioToast as Toast

@HiltViewModel
class LibrarySongsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    downloadUtil: DownloadUtil,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _allSongsLoaded = MutableStateFlow(false)
    val allSongsLoaded = _allSongsLoaded.asStateFlow()
    val debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val allSongs =
        context.dataStore.data
            .map {
                Triple(
                    it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE),
                    it[SongSortDescendingKey] ?: true,
                    it[HideVideoSongsKey] ?: false,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending, hideVideoSongs) ->
                database.songs(sortType, descending)
                    .map { it.filterVideoSongs(hideVideoSongs) }
                    .onStart { _allSongsLoaded.value = false }
                    .onEach { _allSongsLoaded.value = true }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedSongs =
        context.dataStore.data
            .map {
                Pair(
                    it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE),
                    it[SongSortDescendingKey] ?: true,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending) ->
                combine(database.downloadedSongs(sortType, descending), downloadUtil.downloads, downloadUtil.artworkRevision) { songs, _, _ ->
                    withContext(Dispatchers.IO) { songs.filter { downloadUtil.isSongFullyDownloaded(it.id, it.song.thumbnailUrl ?: it.album?.thumbnailUrl) } }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localSongs = database.localSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun syncLikedSongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedSongs() }
    }

    fun syncLibrarySongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLibrarySongs() }
    }

    fun syncUploadedSongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncUploadedSongs() }
    }
}

private const val SUGGESTED_FOLLOW_MIN_PLAYS = 10

@HiltViewModel
class LibraryArtistsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _allArtistsLoaded = MutableStateFlow(false)
    val allArtistsLoaded = _allArtistsLoaded.asStateFlow()
    val debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private val dismissedSuggestedFollowIds = context.dataStore.data
        .map { prefs ->
            prefs[DismissedSuggestedFollowArtistsKey]?.let { json ->
                runCatching { Json.decodeFromString<List<String>>(json) }.getOrNull()
            }?.toSet().orEmpty()
        }

    val suggestedFollowArtists = combine(
        database.mostPlayedArtists(fromTimeStamp = 0L, limit = 50),
        database.artistsBookmarked(ArtistSortType.CREATE_DATE, true)
            .map { bookmarked ->
                bookmarked.map { it.artist.name.trim().lowercase() }.toSet() to
                    bookmarked.mapNotNull { it.artist.channelId }.toSet()
            },
        dismissedSuggestedFollowIds,
    ) { played, (bookmarkedNames, bookmarkedChannelIds), dismissed ->
        played.filter {
            it.artist.bookmarkedAt == null &&
                !it.artist.isLocal &&
                it.artist.isYouTubeArtist &&
                it.songCount >= SUGGESTED_FOLLOW_MIN_PLAYS &&
                it.id !in dismissed &&
                it.artist.channelId !in bookmarkedChannelIds &&
                it.artist.name.trim().lowercase() !in bookmarkedNames
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun dismissSuggestedFollowArtist(artistId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val existing = prefs[DismissedSuggestedFollowArtistsKey]?.let { json ->
                    runCatching { Json.decodeFromString<List<String>>(json) }.getOrNull()
                }.orEmpty()
                prefs[DismissedSuggestedFollowArtistsKey] =
                    Json.encodeToString((existing.toSet() + artistId).toList())
            }
        }
    }

    fun followSuggestedArtist(artistId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            database.artist(artistId).first()?.let { artist ->
                val updated = artist.artist.localToggleLike()
                database.update(updated)
                syncUtils.accountFavorites.writeArtistFavorite(updated, updated.channelId ?: updated.id,
                    updated.bookmarkedAt != null, previouslyBookmarkedAt = artist.artist.bookmarkedAt)
            }
        }
    }

    val allArtists =
        context.dataStore.data
            .map {
                Triple(
                    it[ArtistFilterKey].toEnum(ArtistFilter.LIKED),
                    it[ArtistSortTypeKey].toEnum(ArtistSortType.CREATE_DATE),
                    it[ArtistSortDescendingKey] ?: true,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (filter, sortType, descending) ->
                when (filter) {
                    ArtistFilter.LIKED -> database.artistsBookmarked(sortType, descending)
                    ArtistFilter.LIBRARY -> database.artists(sortType, descending)
                }
            }
            .onEach { _allArtistsLoaded.value = true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredArtists =
        combine(allArtists, searchQuery) { artists, query ->
            val normalizedQuery = query.normalizeForSearch()
            artists
                .filter { artist ->
                    matchesNormalizedQuery(normalizedQuery, artist.artist.name)
                }
                .distinctBy { it.id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncArtistsSubscriptions() }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            allArtists.collect { artists ->
                artists
                    .map { it.artist }
                    .filter {
                        it.thumbnailUrl == null || Duration.between(
                            requireNotNull(it.lastUpdateTime.toJavaLocalDateTime()),
                            LocalDateTime.now()
                        ) > Duration.ofDays(10)
                    }.forEach { artist ->
                        YouTube.artist(artist.id).onSuccess { artistPage ->
                            database.query {
                                update(artist, artistPage)
                            }
                        }
                    }
            }
        }
    }
}

@Serializable
private data class TimestampedAlbumId(val id: String, val timestamp: Long)

private const val CONTINUE_LISTENING_MIN_STREAK = 3

private fun deriveContinueListeningCandidates(events: List<GlobalAlbumPlayEvent>): Map<String, LocalDateTime> {
    val result = linkedMapOf<String, LocalDateTime>()
    var i = 0
    while (i < events.size) {
        val albumId = events[i].albumId
        var j = i
        while (j < events.size && events[j].albumId == albumId) j++
        if (j - i >= CONTINUE_LISTENING_MIN_STREAK && albumId !in result) {
            result[albumId] = requireNotNull(events[i].timestamp.toJavaLocalDateTime())
        }
        i = j
    }
    return result
}

private fun Album.isEligibleContinueListeningRelease(): Boolean {
    if (album.isSingleRelease()) return false
    val type = album.albumType?.trim()?.lowercase() ?: return false
    return when {
        type.contains("single") || type.contains("singol") -> false
        type == "ep" || type.startsWith("ep ") || type.contains("extended play") -> album.songCount > 1
        type.contains("album") -> true
        else -> false
    }
}

@HiltViewModel
class LibraryAlbumsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
    private val releaseDateRepository: AlbumReleaseDateRepository,
    private val downloadUtil: DownloadUtil,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _allAlbumsLoaded = MutableStateFlow(false)
    val allAlbumsLoaded = _allAlbumsLoaded.asStateFlow()
    private val _downloadedAlbumsLoaded = MutableStateFlow(false)
    val downloadedAlbumsLoaded = _downloadedAlbumsLoaded.asStateFlow()
    val debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val allAlbums =
        context.dataStore.data
            .map {
                Triple(
                    it[AlbumSortTypeKey].toEnum(AlbumSortType.CREATE_DATE),
                    it[AlbumSortDescendingKey] ?: true,
                    it[HideExplicitKey] ?: false,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending, hideExplicit) ->
                database.albumsLiked(sortType, descending)
                    .map { it.filterExplicitAlbums(hideExplicit) }
        }
        .onEach { _allAlbumsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedAlbums = context.dataStore.data
        .map {
            Triple(
                it[AlbumSortTypeKey].toEnum(AlbumSortType.CREATE_DATE),
                it[AlbumSortDescendingKey] ?: true,
                it[HideExplicitKey] ?: false,
            )
        }.distinctUntilChanged()
        .flatMapLatest { (sortType, descending, hideExplicit) ->
            combine(
                database.albumsDownloaded(sortType, descending),
                downloadUtil.downloads,
                downloadUtil.artworkRevision,
            ) { albums, _, _ -> albums }.mapLatest { albums ->
                withContext(Dispatchers.IO) {
                    albums.filterNot { it.album.isSingleRelease() }
                        .filter { downloadUtil.isAlbumFullyDownloaded(it.id) }
                        .filterExplicitAlbums(hideExplicit)
                }
            }
        }
        .onEach { _downloadedAlbumsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val attempted = mutableSetOf<Triple<String, Int?, Pair<String?, String?>>>()
            combine(allAlbums, downloadedAlbums) { saved, downloaded ->
                (saved + downloaded).distinctBy { it.id }
            }.collectLatest { albums ->
                    for (album in albums) {
                        val hasYoutubeDate = album.album.releaseDateSource == AlbumReleaseDateSource.YOUTUBE_MUSIC
                        if (!hasYoutubeDate &&
                            !needsPreciseAlbumReleaseDate(album.album.releaseDate, album.album.year)
                        ) continue
                        val key = Triple(
                            album.id,
                            album.album.year,
                            album.album.releaseDate to album.album.releaseDateSource,
                        )
                        if (key in attempted) continue
                        releaseDateRepository.enrich(album)
                        attempted.add(key)
                    }
            }
        }
    }

    val likedAlbumsSongs = database.songsInBookmarkedAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isProcessingDownloads = MutableStateFlow(false)
    val isProcessingDownloads = _isProcessingDownloads.asStateFlow()

    fun downloadAllFavoriteAlbums() {
        viewModelScope.launch(Dispatchers.IO) {
            val albums = allAlbums.value
            if (albums.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        com.metrolist.music.R.string.no_favorite_albums_to_download,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                return@launch
            }
            _isProcessingDownloads.value = true
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    com.metrolist.music.R.string.download_all_favorite_albums_started,
                    Toast.LENGTH_SHORT,
                ).show()
            }
            try {
                val allSongs = mutableListOf<com.metrolist.music.db.entities.Song>()
                for (album in albums) {
                    var songs = database.albumSongs(album.id).first()
                    if (songs.isEmpty()) {
                        runCatching {
                            val ytResult = YouTube.album(album.id)
                            val albumPage = ytResult.getOrNull()
                            if (albumPage != null) {
                                val current = database.album(album.id).first()
                                database.withTransaction {
                                    if (current == null) {
                                        insert(albumPage)
                                    } else {
                                        update(current.album, albumPage)
                                    }
                                }
                                songs = database.albumSongs(album.id).first()
                            }
                        }
                    }
                    allSongs.addAll(songs)
                }
                val distinctSongs = allSongs.distinctBy { it.id }
                distinctSongs.forEach { song ->
                    val downloadRequest = androidx.media3.exoplayer.offline.DownloadRequest
                        .Builder(song.id, song.id.toUri())
                        .setCustomCacheKey(song.id)
                        .setData(song.song.title.toByteArray())
                        .build()
                    androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                        context,
                        com.metrolist.music.playback.ExoDownloadService::class.java,
                        downloadRequest,
                        false,
                    )
                }
            } finally {
                _isProcessingDownloads.value = false
            }
        }
    }

    fun removeAllFavoriteAlbumsDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessingDownloads.value = true
            try {
                val songIds = mutableSetOf<String>()
                songIds.addAll(likedAlbumsSongs.value.map { it.id })
                for (album in allAlbums.value) {
                    val songs = database.albumSongs(album.id).first()
                    songIds.addAll(songs.map { it.id })
                }
                songIds.forEach { songId ->
                    androidx.media3.exoplayer.offline.DownloadService.sendRemoveDownload(
                        context,
                        com.metrolist.music.playback.ExoDownloadService::class.java,
                        songId,
                        false,
                    )
                }
            } finally {
                _isProcessingDownloads.value = false
            }
        }
    }

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedAlbums() }
    }

    private val albumRecommendationsGenerator = AlbumRecommendationsGenerator(AndroidAlbumRecommendationsDataSource(database))
    val recommendedAlbums = MutableStateFlow(LibraryAlbumsCache.recommendedAlbums)
    val isRegeneratingRecommendedAlbums = MutableStateFlow(false)

    fun loadRecommendedAlbums() {
        if (recommendedAlbums.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            isRegeneratingRecommendedAlbums.value = true
            try {
                generateRecommendedAlbums()
            } finally {
                isRegeneratingRecommendedAlbums.value = false
            }
        }
    }

    fun regenerateRecommendedAlbums() {
        viewModelScope.launch(Dispatchers.IO) {
            isRegeneratingRecommendedAlbums.value = true
            try {
                generateRecommendedAlbums()
            } finally {
                isRegeneratingRecommendedAlbums.value = false
            }
        }
    }

    private val recommendationCooldownMs = Duration.ofDays(3).toMillis()

    private suspend fun generateRecommendedAlbums() {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val explorePage = HomeCache.explorePage ?: YouTube.explore().getOrNull()?.also {
            HomeCache.explorePage = it
        }
        val cutoff = System.currentTimeMillis() - recommendationCooldownMs
        val recentlySuggestedIds = context.dataStore.data.first()[RecentlySuggestedAlbumsKey]?.let { json ->
            runCatching { Json.decodeFromString<List<TimestampedAlbumId>>(json) }.getOrNull()
        }.orEmpty().filter { it.timestamp >= cutoff }.map { it.id }.toSet()

        val generated = albumRecommendationsGenerator.generateForLibrary(
            explorePage = explorePage,
            hideExplicit = hideExplicit,
            seed = System.currentTimeMillis(),
            excludedAlbumIds = allAlbums.value.map { it.id }.toSet(),
            recentlySuggestedIds = recentlySuggestedIds,
        )
        recommendedAlbums.value = generated
        LibraryAlbumsCache.recommendedAlbums = generated
        recordSuggestedAlbums(generated.map { it.id })
    }

    private suspend fun recordSuggestedAlbums(ids: List<String>) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        val pruneCutoff = now - recommendationCooldownMs * 3
        context.dataStore.edit { prefs ->
            val existing = prefs[RecentlySuggestedAlbumsKey]?.let { json ->
                runCatching { Json.decodeFromString<List<TimestampedAlbumId>>(json) }.getOrNull()
            }.orEmpty().filter { it.timestamp >= pruneCutoff }
            val merged = (existing + ids.map { TimestampedAlbumId(it, now) })
                .groupBy { it.id }
                .map { (_, entries) -> entries.maxByOrNull { it.timestamp }!! }
            prefs[RecentlySuggestedAlbumsKey] = Json.encodeToString(merged)
        }
    }

    private val dismissedContinueListeningAlbums = context.dataStore.data
        .map { prefs ->
            prefs[DismissedContinueListeningAlbumsKey]?.let { json ->
                runCatching { Json.decodeFromString<List<TimestampedAlbumId>>(json) }.getOrNull()
            }.orEmpty().associate { it.id to it.timestamp }
        }

    val isContinueListeningHidden = context.dataStore.data
        .map { it[ContinueListeningHiddenKey] ?: false }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val recentAlbumPlayEvents = database.recentGlobalAlbumPlayEvents(300)

    val continueListeningAlbums: StateFlow<List<Album>> = combine(
        recentAlbumPlayEvents,
        allAlbums,
        dismissedContinueListeningAlbums,
    ) { events, saved, dismissed ->
        val savedIds = saved.map { it.id }.toSet()
        deriveContinueListeningCandidates(events)
            .filterKeys { it !in savedIds }
            .filter { (id, timestamp) ->
                val dismissedAt = dismissed[id] ?: return@filter true
                timestamp.toInstant(ZoneOffset.UTC).toEpochMilli() > dismissedAt
            }
    }.flatMapLatest { candidates ->
        if (candidates.isEmpty()) {
            flowOf(emptyList<Album>())
        } else {
            database.albumsByIds(candidates.keys.toList()).map { albums ->
                albums
                    .filter { it.isEligibleContinueListeningRelease() }
                    .sortedByDescending { candidates[it.id] }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun recordContinueListeningVisit(selectedAlbum: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val current = ContinueListeningVisibilityState(
                    ignoredVisits = prefs[ContinueListeningIgnoredVisitsKey] ?: 0,
                    lastIgnoredVisitAtMs = prefs[ContinueListeningLastIgnoredVisitKey],
                    hidden = prefs[ContinueListeningHiddenKey] ?: false,
                )
                val next = current.recordVisit(selectedAlbum, System.currentTimeMillis())
                prefs[ContinueListeningIgnoredVisitsKey] = next.ignoredVisits
                next.lastIgnoredVisitAtMs?.let { prefs[ContinueListeningLastIgnoredVisitKey] = it }
                if (next.hidden) prefs[ContinueListeningHiddenKey] = true
            }
        }
    }

    fun hideContinueListening() {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit { it[ContinueListeningHiddenKey] = true }
        }
    }

    fun dismissContinueListeningAlbum(albumId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            context.dataStore.edit { prefs ->
                val existing = prefs[DismissedContinueListeningAlbumsKey]?.let { json ->
                    runCatching { Json.decodeFromString<List<TimestampedAlbumId>>(json) }.getOrNull()
                }.orEmpty().filterNot { it.id == albumId }
                prefs[DismissedContinueListeningAlbumsKey] = Json.encodeToString(existing + TimestampedAlbumId(albumId, now))
            }
        }
    }

    private val dismissedListenedAlbumIds = context.dataStore.data
        .map { prefs ->
            prefs[DismissedListenedAlbumsKey]?.let { json ->
                runCatching { Json.decodeFromString<List<String>>(json) }.getOrNull()
            }?.toSet().orEmpty()
        }

    val recentlyListenedAlbums = combine(
        database.mostPlayedAlbums(fromTimeStamp = 0L, limit = 50),
        allAlbums,
        dismissedListenedAlbumIds,
    ) { played, saved, dismissed ->
        val savedIds = saved.map { it.id }.toSet()
        played.filter { (it.songCountListened ?: 0) >= 2 && it.id !in savedIds && it.id !in dismissed }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearRecentlyListened() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentIds = recentlyListenedAlbums.value.map { it.id }.toSet()
            if (currentIds.isEmpty()) return@launch
            context.dataStore.edit { prefs ->
                val existing = prefs[DismissedListenedAlbumsKey]?.let { json ->
                    runCatching { Json.decodeFromString<List<String>>(json) }.getOrNull()
                }.orEmpty()
                prefs[DismissedListenedAlbumsKey] = Json.encodeToString((existing.toSet() + currentIds).toList())
            }
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // Include saved singles that have no cached tracks yet, even if hidden from the album grid.
            database.albumsLikedByCreateDateAsc().collect { albums ->
                albums
                    .filter {
                        it.album.songCount == 0 || (it.album.isSingleRelease() && database.getAlbumSongMapCount(it.id) == 0)
                    }.forEach { album ->
                        YouTube
                            .album(album.id)
                            .onSuccess { albumPage ->
                                database.withTransaction { database.update(album.album, albumPage) }
                            }.onFailure {
                                reportException(it)
                                if (it.message?.contains("NOT_FOUND") == true) {
                                    database.query {
                                        delete(album.album)
                                    }
                                }
                            }
                    }
            }
        }
    }
}

@HiltViewModel
class LibraryPlaylistsViewModel
@Inject
constructor(
    downloadUtil: DownloadUtil,
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
    private val charts: DailyChartRepository,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _allPlaylistsLoaded = MutableStateFlow(false)
    val allPlaylistsLoaded = _allPlaylistsLoaded.asStateFlow()
    val debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val allPlaylists =
        context.dataStore.data
            .map {
                Triple(
                    it[PlaylistSortTypeKey].toEnum(PlaylistSortType.RECENTLY_PLAYED),
                    it[PlaylistSortDescendingKey] ?: true,
                    it[HideYoutubeShortsKey] ?: false
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending, hideYoutubeShorts) ->
                charts.withChartUpdates(database.playlists(sortType, descending)).map { playlists ->
                    playlists
                        .filter { ChartPlaylistIdentity.visibleInLibrary(it.id) }
                        .filterYoutubeShorts(hideYoutubeShorts)
                }
            }
            .onEach { _allPlaylistsLoaded.value = true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedPlaylistIds = downloadUtil.completePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val likedSongCount: StateFlow<Int?> = syncUtils.accountFavorites.combinedCount
        .map<Int, Int?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val likedSongThumbnails: StateFlow<List<String>?> = syncUtils.accountFavorites.combinedThumbnails
        .map<List<String>, List<String>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncSavedPlaylists() }
    }

    fun downloadAllPlaylists() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { syncUtils.syncSavedPlaylistsSuspend() }
            val playlists = database.playlists(PlaylistSortType.CREATE_DATE, descending = true).first()
            val songs = mutableListOf<com.metrolist.music.db.entities.PlaylistSong>()
            for (playlist in playlists.filterNot { it.id == PlaylistEntity.LIKED_PLAYLIST_ID }) {
                songs += database.playlistSongs(playlist.id).first()
            }
            songs.distinctBy { it.song.id }.forEach { playlistSong ->
                val song = playlistSong.song.song
                val request = androidx.media3.exoplayer.offline.DownloadRequest.Builder(
                    song.id,
                    song.id.toUri(),
                ).setCustomCacheKey(song.id)
                    .setData(song.title.toByteArray())
                    .build()
                androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                    context,
                    com.metrolist.music.playback.ExoDownloadService::class.java,
                    request,
                    false,
                )
            }
        }
    }

    val topValue =
        context.dataStore.data
            .map { it[TopSize] ?: "50" }
            .distinctUntilChanged()
}

@HiltViewModel
class ArtistSongsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val artistId = savedStateHandle.get<String>("artistId")!!
    val artist =
        database
            .artist(artistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val songs =
        context.dataStore.data
            .map {
                Pair(
                    it[ArtistSongSortTypeKey].toEnum(ArtistSongSortType.CREATE_DATE) to (it[ArtistSongSortDescendingKey]
                        ?: true),
                    it[HideVideoSongsKey] ?: false
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortDesc, hideVideoSongs) ->
                val (sortType, descending) = sortDesc
                database.artistSongs(artistId, sortType, descending).map { it.filterVideoSongs(hideVideoSongs) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@HiltViewModel
class LibraryMixViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    private val database: MusicDatabase,
    private val charts: DailyChartRepository,
    private val syncUtils: SyncUtils,
    private val downloadUtil: DownloadUtil,
) : ViewModel() {
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val isLibraryMode: MutableState<Boolean> = mutableStateOf(true)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    val debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private var started = false

    fun onOverviewPresented(autoSync: Boolean) {
        if (started) return
        started = true
        if (autoSync) syncUtils.tryAutoSync()
        refreshMissingArtwork()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _isRefreshing.value = true
            try {
                YouTube.evictConnections()
                syncUtils.resetState()
                syncUtils.reInjectCredentials()
                syncUtils.performFullSyncSuspend()
                HomeCache.clear()
                LibraryAlbumsCache.clear()
            } catch (e: Exception) {
                Timber.e(e, "Library refresh failed")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    val topValue =
        context.dataStore.data
            .map { it[TopSize] ?: "50" }
            .distinctUntilChanged()
    private val artists =
        database
            .artistsBookmarked(
                ArtistSortType.CREATE_DATE,
                true,
            ).shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)
    private val albums = context.dataStore.data
        .map { it[HideExplicitKey] ?: false }
        .distinctUntilChanged()
        .flatMapLatest { hideExplicit ->
            database.albumsLiked(AlbumSortType.CREATE_DATE, true).map { it.filterExplicitAlbums(hideExplicit) }
        }.flowOn(Dispatchers.Default).shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)
    private val songs = context.dataStore.data
        .map { Pair(it[HideVideoSongsKey] ?: false, it[HideYoutubeShortsKey] ?: false) }
        .distinctUntilChanged()
        .flatMapLatest { (hideVideoSongs, _) ->
            combine(
                database.songs(SongSortType.CREATE_DATE, true),
                syncUtils.accountFavorites.combinedSongs
            ) { librarySongs, likedSongs ->
                (librarySongs + likedSongs)
                    .distinctBy { it.id }
                    .filterVideoSongs(hideVideoSongs)
            }
        }
    var uploadedSongs = database
        .uploadedSongs(SongSortType.CREATE_DATE, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var downloadedAlbums = combine(
        database.albumsDownloadedByDateDesc(),
        downloadUtil.downloads,
        downloadUtil.artworkRevision,
    ) { albums, _, _ -> albums }
        .mapLatest { albums ->
            withContext(Dispatchers.IO) {
                albums.filterNot { it.album.isSingleRelease() }
                    .filter { downloadUtil.isAlbumFullyDownloaded(it.id) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloadedSongs = combine(
        database.downloadedSongs(SongSortType.CREATE_DATE, descending = true),
        downloadUtil.downloads,
        downloadUtil.artworkRevision,
    ) { songs, _, _ -> songs }
        .mapLatest { songs ->
            withContext(Dispatchers.IO) {
                songs.filter { song ->
                    downloadUtil.isSongFullyDownloaded(
                        song.id,
                        song.thumbnailUrl ?: song.album?.thumbnailUrl,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloadedPlaylistIds = downloadUtil.completePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    private val playlists = context.dataStore.data
        .map { it[HideYoutubeShortsKey] ?: false }
        .distinctUntilChanged()
        .flatMapLatest { hideYoutubeShorts ->
            charts.withChartUpdates(database.playlists(PlaylistSortType.CREATE_DATE, true)).map { playlists ->
                playlists
                    .filter { ChartPlaylistIdentity.visibleInLibrary(it.id) }
                    .filterYoutubeShorts(hideYoutubeShorts)
            }
        }

    private val importing = combine(syncUtils.syncState, syncUtils.accountFavorites.status) { youtube, spotify ->
        youtube.librarySyncing || spotify.syncing
    }.distinctUntilChanged()

    // Wait for real values from every source. An empty library and a pending query are distinct.
    internal val overview = combine(
        albums,
        artists,
        playlists,
        combine(songs, database.localSongs(), ::LibraryTracks),
        combine(
            database.lastLikedSongDate(),
            syncUtils.accountFavorites.combinedCount,
            syncUtils.accountFavorites.combinedThumbnails,
            ::LibraryLikes,
        ),
        ::LibraryOverview,
    ).holdDuringLibraryImport(importing)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private fun refreshMissingArtwork() {
        viewModelScope.launch(Dispatchers.IO) {
            albums.collect { albums ->
                albums
                    .filter {
                        it.album.songCount == 0
                    }.forEach { album ->
                        YouTube
                            .album(album.id)
                            .onSuccess { albumPage ->
                                database.withTransaction { database.update(album.album, albumPage) }
                            }.onFailure {
                                reportException(it)
                                if (it.message?.contains("NOT_FOUND") == true) {
                                    database.query {
                                        delete(album.album)
                                    }
                                }
                            }
                    }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            artists.collect { artists ->
                artists
                    .map { it.artist }
                    .filter {
                        it.thumbnailUrl == null ||
                                Duration.between(
                                    requireNotNull(it.lastUpdateTime.toJavaLocalDateTime()),
                                    LocalDateTime.now(),
                                ) > Duration.ofDays(10)
                    }.forEach { artist ->
                        YouTube.artist(artist.id).onSuccess { artistPage ->
                            database.query {
                                update(artist, artistPage)
                            }
                        }
                    }
            }
        }
    }
}

@HiltViewModel
class LibraryPodcastsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val subscribedChannels = database.subscribedPodcasts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _sePlaylist = MutableStateFlow<com.metrolist.innertube.models.PlaylistItem?>(null)
    val sePlaylist = _sePlaylist.asStateFlow()

    private val _rdpnPlaylist = MutableStateFlow<com.metrolist.innertube.models.PlaylistItem?>(null)
    val rdpnPlaylist = _rdpnPlaylist.asStateFlow()

    private val _apiPodcastChannels = MutableStateFlow<List<ArtistItem>>(emptyList())

    val podcastChannels = kotlinx.coroutines.flow.combine(
        _apiPodcastChannels,
        database.bookmarkedPodcastChannels()
    ) { apiChannels, localPodcastChannels ->
        val localAsArtistItems = localPodcastChannels.map { artist ->
            ArtistItem(
                id = artist.id,
                title = artist.artist.name,
                thumbnail = artist.artist.thumbnailUrl,
                shuffleEndpoint = null,
                radioEndpoint = null,
            )
        }

        val apiIds = apiChannels.map { it.id }.toSet()
        val uniqueLocalChannels = localAsArtistItems.filter { it.id !in apiIds }
        apiChannels + uniqueLocalChannels
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedEpisodes =
        context.dataStore.data
            .map {
                Pair(
                    it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE) to (it[SongSortDescendingKey] ?: true),
                    it[HideExplicitKey] ?: false
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortDesc, hideExplicit) ->
                val (sortType, descending) = sortDesc
                database.downloadedPodcastEpisodes(sortType, descending).map { it.filterExplicit(hideExplicit) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedEpisodes =
        context.dataStore.data
            .map {
                Pair(
                    it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE) to (it[SongSortDescendingKey] ?: true),
                    it[HideExplicitKey] ?: false
                )
            }.distinctUntilChanged()
            .flatMapLatest { (sortDesc, hideExplicit) ->
                val (sortType, descending) = sortDesc
                database.savedPodcastEpisodes(sortType, descending).map { it.filterExplicit(hideExplicit) }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private suspend fun fetchSePlaylist() {
        YouTube.library("FEmusic_liked_playlists").completed().onSuccess {
            _sePlaylist.value = it.items
                .filterIsInstance<com.metrolist.innertube.models.PlaylistItem>()
                .find { it.id == "SE" }
        }.onFailure {
            timber.log.Timber.e(it, "[PODCAST] Failed to fetch SE playlist")
        }
    }

    private suspend fun fetchPodcastChannels() {
        YouTube.libraryPodcastChannels().onSuccess { page ->
            val channels = page.items.filterIsInstance<ArtistItem>()
            _apiPodcastChannels.value = channels
            timber.log.Timber.d("[PODCAST] Fetched ${channels.size} podcast channels from YT Music")
        }.onFailure {
            timber.log.Timber.e(it, "[PODCAST] Failed to fetch podcast channels")
        }
    }

    private suspend fun fetchRdpnPlaylist() {
        YouTube.newEpisodesPlaylistInfo().onSuccess { item ->
            _rdpnPlaylist.value = item
            timber.log.Timber.d("[PODCAST] RDPN playlist: ${item.title}, thumbnail: ${item.thumbnail}")
        }.onFailure {
            timber.log.Timber.e(it, "[PODCAST] Failed to fetch RDPN playlist info")
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            fetchSePlaylist()
        }
        viewModelScope.launch(Dispatchers.IO) {
            fetchPodcastChannels()
        }
        viewModelScope.launch(Dispatchers.IO) {
            fetchRdpnPlaylist()
        }
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.syncPodcastSubscriptionsSuspend()
        }
        viewModelScope.launch(Dispatchers.IO) {
            PodcastRefreshTrigger.refreshFlow.collect {
                kotlinx.coroutines.delay(1500)
                fetchPodcastChannels()
            }
        }
    }

    fun clearPodcastData() {
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.clearPodcastData()
        }
    }

    suspend fun refreshAll() {
        fetchSePlaylist()
        fetchPodcastChannels()
        fetchRdpnPlaylist()
        syncUtils.syncPodcastSubscriptionsSuspend()
        syncUtils.syncEpisodesForLaterSuspend()
    }

    /**
     * Force refresh podcast channels. Called when screen becomes visible.
     */
    fun refreshChannels() {
        viewModelScope.launch(Dispatchers.IO) {
            fetchPodcastChannels()
        }
    }
}

@HiltViewModel
class LibraryViewModel
@Inject
constructor() : ViewModel() {
    private val curScreen = mutableStateOf(LibraryFilter.LIBRARY)
    val filter: MutableState<LibraryFilter> = curScreen
}
