package com.metrolist.music.viewmodels

import com.metrolist.music.R
import android.content.Context
import android.os.SystemClock
import android.util.LruCache
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.constants.HideVideoOnlyResultsKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.constants.HideVideosInLibraryKey
import com.metrolist.music.constants.MaxResolvedTrackCacheSizeKey
import com.metrolist.music.constants.ResolveVideoSongsKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import com.metrolist.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.metrolist.music.constants.SongSortType
import com.metrolist.innertube.models.Artist
import javax.inject.Inject

@HiltViewModel
class OnlinePlaylistViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val database: MusicDatabase
) : ViewModel() {

    private data class CacheKey(val id: String, val cookie: String?, val videoOptions: VideoOptions)
    private data class VideoOptions(
        val hideVideos: Boolean,
        val resolve: Boolean,
        val hideUnmatched: Boolean,
        val hideInLibrary: Boolean,
    )
    private data class CachedPlaylist(
        val playlist: PlaylistItem,
        val songs: List<SongItem>,
        val rawSongs: List<SongItem>,
        val continuation: String?,
        val loadedAt: Long,
    )
    private companion object {
        val trackCache = LruCache<Pair<String?, String>, SongItem>(1000)
        const val ReuseWindowMs = 120_000L
        val snapshots = LruCache<CacheKey, CachedPlaylist>(4)
    }

    private val playlistId = savedStateHandle.get<String>("playlistId")!!

    private val normalizedPlaylistId = playlistId.removePrefix("VL")
    val isPodcastPlaylist = normalizedPlaylistId == "RDPN" || normalizedPlaylistId == "SE"

    private val cacheKey = CacheKey(normalizedPlaylistId, YouTube.cookie, VideoOptions(
        context.dataStore.get(HideVideoSongsKey, false),
        context.dataStore.get(ResolveVideoSongsKey, true),
        context.dataStore.get(HideVideoOnlyResultsKey, false),
        context.dataStore.get(HideVideosInLibraryKey, false),
    ))
    private val cached = if (isPodcastPlaylist) null else snapshots.get(cacheKey)
    private var loadedAt = cached?.loadedAt ?: 0L
    private var rawSongs = cached?.rawSongs.orEmpty()
    val playlist = MutableStateFlow(cached?.playlist)
    val playlistSongs = MutableStateFlow(cached?.songs.orEmpty())

    private val _isLoading = MutableStateFlow(cached == null)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    val dbPlaylist = database.playlistByBrowseId(playlistId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    var continuation: String? = cached?.continuation
        private set

    private var proactiveLoadJob: Job? = null
    private val resolutionSlots = Semaphore(3)
    private val scheduled = mutableSetOf<String>()
    private val replacements = mutableMapOf<String, SongItem?>()
    private val options = cacheKey.videoOptions
    private val cacheLimit = context.dataStore.get(MaxResolvedTrackCacheSizeKey, 1000)

    init {
        trackCache.resize(if (cacheLimit < 0) Int.MAX_VALUE else cacheLimit.coerceAtLeast(1))
        if (cached == null || SystemClock.elapsedRealtime() - cached.loadedAt >= ReuseWindowMs) {
            fetchInitialPlaylistData()
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                showSongs(rawSongs)
                if (continuation != null) startProactiveBackgroundLoading()
            }
        }
    }

    private fun fetchInitialPlaylistData() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = playlist.value == null
            _error.value = null
            continuation = null
            proactiveLoadJob?.cancel()

            if (isPodcastPlaylist) {
                fetchPodcastPlaylist()
            } else {
                fetchRegularPlaylist()
            }
        }
    }

    private suspend fun fetchPodcastPlaylist() {
        when (normalizedPlaylistId) {
            "RDPN" -> {
                YouTube.newEpisodes()
                    .onSuccess { episodes ->
                        playlist.value = PlaylistItem(
                            id = playlistId,
                            title = context.getString(R.string.new_episodes),
                            author = null,
                            songCountText = context.resources.getQuantityString(R.plurals.n_episode, episodes.size, episodes.size),
                            thumbnail = episodes.firstOrNull()?.thumbnail ?: "",
                            playEndpoint = null,
                            shuffleEndpoint = null,
                            radioEndpoint = null,
                        )
                        playlistSongs.value = applySongFilters(episodes)
                        _isLoading.value = false
                    }.onFailure {
                        _error.value = it.message
                        _isLoading.value = false
                    }
            }

            "SE" -> {
                val result = YouTube.episodesForLater()
                val episodes = result.getOrNull() ?: emptyList()

                if (result.isSuccess && episodes.isNotEmpty()) {
                    playlist.value = PlaylistItem(
                        id = playlistId,
                        title = context.getString(R.string.episodes_for_later),
                        author = null,
                        songCountText = context.resources.getQuantityString(R.plurals.n_episode, episodes.size, episodes.size),
                        thumbnail = episodes.firstOrNull()?.thumbnail ?: "",
                        playEndpoint = null,
                        shuffleEndpoint = null,
                        radioEndpoint = null,
                    )
                    playlistSongs.value = applySongFilters(episodes)
                    _isLoading.value = false
                } else {
                    loadLocalSavedEpisodes()
                }
            }
        }
    }

    private suspend fun fetchRegularPlaylist() {
        YouTube.playlist(playlistId)
            .onSuccess { page ->
                loadedAt = SystemClock.elapsedRealtime()
                playlist.value = page.playlist
                showSongs(page.songs)
                continuation = page.songsContinuation
                _isLoading.value = false

                if (continuation != null) {
                    startProactiveBackgroundLoading()
                }
            }
            .onFailure {
                _error.value = it.message
                _isLoading.value = false
                reportException(it)
            }
    }

    private suspend fun loadLocalSavedEpisodes() {
        val saved = database.savedPodcastEpisodes(SongSortType.CREATE_DATE, true)
            .firstOrNull() ?: emptyList()

        val songItems = saved.map {
            SongItem(
                id = it.song.id,
                title = it.song.title,
                artists = it.artists.map { a -> Artist(a.id, a.name) },
                album = it.album?.let { a -> com.metrolist.innertube.models.Album(a.id, a.title) },
                duration = it.song.duration,
                thumbnail = it.song.thumbnailUrl ?: "",
                explicit = it.song.explicit,
                endpoint = null
            )
        }

        playlist.value = PlaylistItem(
            id = playlistId,
            title = context.getString(R.string.episodes_for_later),
            author = null,
            songCountText = context.resources.getQuantityString(R.plurals.n_episode, songItems.size, songItems.size),
            thumbnail = songItems.firstOrNull()?.thumbnail ?: "",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )

        playlistSongs.value = applySongFilters(songItems)
        _isLoading.value = false
    }

    private fun startProactiveBackgroundLoading() {
        proactiveLoadJob?.cancel()

        proactiveLoadJob = viewModelScope.launch(Dispatchers.IO) {
            var token = continuation

            while (token != null && isActive) {
                if (_isLoadingMore.value) break

                YouTube.playlistContinuation(token)
                    .onSuccess {
                        showSongs(it.songs, append = true)

                        token = it.continuation
                        continuation = token
                    }
                    .onFailure {
                        token = null
                    }
            }
        }
    }

    fun loadMoreSongs() {
        if (_isLoadingMore.value) return
        val token = continuation ?: return

        proactiveLoadJob?.cancel()
        _isLoadingMore.value = true

        viewModelScope.launch(Dispatchers.IO) {
            YouTube.playlistContinuation(token)
                .onSuccess {
                    showSongs(it.songs, append = true)
                    continuation = it.continuation
                }

            _isLoadingMore.value = false

            if (continuation != null) {
                startProactiveBackgroundLoading()
            }
        }
    }

    fun retry() {
        proactiveLoadJob?.cancel()
        fetchInitialPlaylistData()
    }

    private fun applySongFilters(songs: List<SongItem>): List<SongItem> =
        songs.distinctBy { it.id }.filterNot { options.hideVideos && it.isVideoSong }

    // Keep source order even when hidden videos resolve out of order or more pages arrive.
    @Synchronized
    private fun showSongs(page: List<SongItem>, append: Boolean = false) {
        rawSongs = (if (append) rawSongs + page else page).distinctBy { it.id }
        if (!options.resolve) {
            playlistSongs.value = applySongFilters(rawSongs)
            return
        }
        page.filter { it.isVideoSong && !it.isEpisode && scheduled.add(it.id) }.forEach { video ->
            val cachedTrack = if (cacheLimit == 0) null else trackCache.get(cacheKey.cookie to video.id)
            if (cachedTrack != null) {
                replacements[video.id] = cachedTrack
            } else {
                viewModelScope.launch(Dispatchers.IO) {
                    resolutionSlots.withPermit {
                        val track = PlaylistTrackResolver.find(video)
                        if (isActive) completeResolution(video.id, track)
                    }
                }
            }
        }
        publishSongs()
    }

    @Synchronized
    private fun completeResolution(id: String, track: SongItem?) {
        if (track != null && cacheLimit != 0) trackCache.put(cacheKey.cookie to id, track)
        replacements[id] = track
        publishSongs()
    }

    private fun publishSongs() {
        val library = playlistId.startsWith("VL") || playlistId.startsWith("PL") || playlistId == "LM"
        val hideUnmatched = if (library) options.hideInLibrary else options.hideUnmatched
        playlistSongs.value = rawSongs.mapNotNull { source ->
            val track = replacements[source.id]
            when {
                track != null -> track.copy(setVideoId = source.setVideoId)
                source.isVideoSong && options.hideVideos -> null
                hideUnmatched && source.id in replacements -> null
                else -> source
            }
        }.distinctBy { it.id }
    }

    override fun onCleared() {
        proactiveLoadJob?.cancel()
        if (!isPodcastPlaylist && loadedAt > 0L) playlist.value?.let { current ->
            snapshots.put(cacheKey, CachedPlaylist(current, playlistSongs.value, rawSongs, continuation, loadedAt))
        }
        super.onCleared()
    }
}