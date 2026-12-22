/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import android.os.SystemClock
import android.util.LruCache
import com.metrolist.music.db.entities.AlbumWithSongs
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.music.data.remote.AlbumReleaseDateRepository
import com.metrolist.music.data.remote.AlbumDeluxeRepository
import com.metrolist.music.utils.AlbumDeluxeGroupingEnabled
import com.metrolist.music.utils.AlbumDeluxeBlock
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.utils.NetworkConnectivityObserver
import com.metrolist.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class AlbumViewModel
@Inject
constructor(
    private val database: MusicDatabase,
    private val releaseDateRepository: AlbumReleaseDateRepository,
    private val deluxeRepository: AlbumDeluxeRepository,
    private val networkConnectivity: NetworkConnectivityObserver,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private data class CachedAlbumPage(val page: AlbumPage, val loadedAt: Long)

    private companion object {
        const val ReuseWindowMs = 120_000L
        val snapshots = LruCache<String, AlbumWithSongs>(8)
        val pages = LruCache<String, CachedAlbumPage>(8)
        val deluxeBlocks = LruCache<String, AlbumDeluxeBlock>(32)
    }

    internal val artworkOnline = networkConnectivity.networkStatus
    val albumId = savedStateHandle.get<String>("albumId")!!
    private val cachedPage = pages.get(albumId)
    val playlistId = MutableStateFlow(cachedPage?.page?.album?.playlistId.orEmpty())
    val unavailableSongs = MutableStateFlow(cachedPage?.page?.unavailableSongs.orEmpty())
    private val _deluxeBlock = MutableStateFlow(deluxeBlocks.get(albumId))
    val deluxeBlock = _deluxeBlock.asStateFlow()
    private var deluxeJob: Job? = null

    private fun loadDeluxeBlock(page: AlbumPage) {
        if (!AlbumDeluxeGroupingEnabled) return
        deluxeJob?.cancel()
        _deluxeBlock.value = null
        deluxeBlocks.remove(albumId)
        deluxeJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                deluxeRepository.find(page) { block ->
                    deluxeBlocks.put(albumId, block)
                    _deluxeBlock.value = block
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.d(error, "Deluxe album metadata unavailable")
            }
        }
    }

    val albumWithSongs =
        database
            .albumWithSongs(albumId)
            .map { album ->
                if (album == null || album.artists.size < 2) return@map album
                val order = database.albumArtistMaps(albumId).associate { it.artistId to it.order }
                album.copy(artists = album.artists.sortedBy { order[it.id] ?: Int.MAX_VALUE })
            }
            .onEach { album ->
                if (album == null) snapshots.remove(albumId) else snapshots.put(albumId, album)
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, snapshots.get(albumId))

    // The full release date stays on AlbumEntity. Catalog rows are shared with the date lookup.
    val albumGenre = albumWithSongs
        .map { album -> album?.let { Triple(it.album.title, it.artists.firstOrNull()?.name, it.album.year) } }
        .distinctUntilChanged()
        .mapLatest { key ->
            if (key == null || OfflineNetwork.enabled.value) null
            else YouTube.albumGenre(albumId, key.first, key.second, key.third)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // As in Mochy Music's AlbumScreen, read the first track's saved codec and bitrate, if available.
    val albumFormat = albumWithSongs
        .map { it?.songs?.firstOrNull()?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else database.format(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var otherVersions = MutableStateFlow(cachedPage?.page?.otherVersions.orEmpty())
    private val _isLoading = MutableStateFlow(snapshots.get(albumId) == null)
    val isLoading = _isLoading.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    val hasError = _hasError.asStateFlow()
    private var albumLoadJob: Job? = null

    init {
        if (cachedPage != null && _deluxeBlock.value == null) loadDeluxeBlock(cachedPage.page)
        if (cachedPage == null || snapshots.get(albumId) == null ||
            SystemClock.elapsedRealtime() - cachedPage.loadedAt >= ReuseWindowMs
        ) fetchFromYouTube()

        viewModelScope.launch {
            networkConnectivity.networkChanged.debounce(500L).collect {
                if (!OfflineNetwork.enabled.value && networkConnectivity.networkStatus.value &&
                    (_hasError.value || albumLoadJob?.isActive == true)
                ) {
                    Timber.d("Network restored — auto-retrying album fetch for %s", albumId)
                    retry()
                }
            }
        }
    }

    fun retry() {
        _hasError.value = false
        _isLoading.value = true
        fetchFromYouTube()
    }

    private fun fetchFromYouTube() {
        albumLoadJob?.cancel()
        albumLoadJob = viewModelScope.launch {
            try {
                withTimeout(20_000L) {
                    val album = database.album(albumId).first()
                    val firstResult = withTimeoutOrNull(8_000L) { YouTube.album(albumId) }
                    val ytResult = if (!OfflineNetwork.enabled.value && networkConnectivity.networkStatus.value &&
                        (firstResult == null || firstResult.exceptionOrNull() is IOException)
                    ) {
                        YouTube.evictConnections()
                        YouTube.album(albumId)
                    } else {
                        firstResult ?: Result.failure(IOException("Album request timed out"))
                    }
                    currentCoroutineContext().ensureActive()

                    ytResult
                        .onSuccess { albumPage ->
                            unavailableSongs.value = albumPage.unavailableSongs
                            playlistId.value = albumPage.album.playlistId
                            otherVersions.value = albumPage.otherVersions
                            database.withTransaction {
                                if (album == null) {
                                    insert(albumPage)
                                } else {
                                    update(album.album, albumPage)
                                }
                            }
                            pages.put(albumId, CachedAlbumPage(albumPage, SystemClock.elapsedRealtime()))
                            loadDeluxeBlock(albumPage)
                            _isLoading.value = false
                        }.onFailure {
                            reportException(it)
                            if (it.message?.contains("NOT_FOUND") == true) {
                                database.query {
                                    album?.album?.let { delete(it) }
                                }
                            }
                            _hasError.value = true
                            _isLoading.value = false
                        }

                    if (ytResult.isSuccess) {
                        viewModelScope.launch(Dispatchers.IO) {
                            database.album(albumId).first()?.let { releaseDateRepository.enrich(it) }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _hasError.value = true
                _isLoading.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
                _hasError.value = true
                _isLoading.value = false
            }
        }
    }
}
