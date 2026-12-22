/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.metrolist.music.models.listeningBounds
import java.time.YearMonth
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.collections.emptyList

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    val database: MusicDatabase,
    reverieRepository: com.metrolist.music.repository.MonthlyReverieRepository,
) : ViewModel() {
    val listeningMonths = reverieRepository.listeningMonths
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val reverieMonths = reverieRepository.availableMonths
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val firstFullReverieMonth = reverieRepository.firstFullMonth
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val requestedMonth = MutableStateFlow<YearMonth?>(null)
    val selectedMonth = combine(requestedMonth, listeningMonths) { requested, months ->
        requested?.takeIf { it in months } ?: months.firstOrNull() ?: YearMonth.now()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YearMonth.now())

    fun selectMonth(month: YearMonth) { requestedMonth.value = month }

    private val hideVideoSongs = context.dataStore.data
        .map { it[HideVideoSongsKey] ?: false }.distinctUntilChanged()

    val mostPlayedSongsStats = combine(selectedMonth, hideVideoSongs) { month, hide -> month to hide }
        .flatMapLatest { (month, hide) ->
            val bounds = month.listeningBounds()
            database.mostPlayedSongsStats(fromTimeStamp = bounds.first, limit = -1, toTimeStamp = bounds.last)
                .map { songs -> if (hide) songs.filter { !it.isVideo } else songs }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mostPlayedSongs = combine(selectedMonth, hideVideoSongs) { month, hide -> month to hide }
        .flatMapLatest { (month, hide) ->
            val bounds = month.listeningBounds()
            database.mostPlayedSongs(fromTimeStamp = bounds.first, limit = -1, toTimeStamp = bounds.last)
                .map { songs -> if (hide) songs.filter { !it.song.isVideo } else songs }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mostPlayedArtists = selectedMonth.flatMapLatest { month ->
        val bounds = month.listeningBounds()
        database.mostPlayedArtists(fromTimeStamp = bounds.first, limit = -1, toTimeStamp = bounds.last)
            .map { artists -> artists.filter { it.artist.isYouTubeArtist } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mostPlayedAlbums = selectedMonth.flatMapLatest { month ->
        val bounds = month.listeningBounds()
        database.mostPlayedAlbums(fromTimeStamp = bounds.first, limit = -1, toTimeStamp = bounds.last)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun transferSongStats(fromSongId: String, toSongId: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                database.transferSongStats(fromSongId, toSongId)
                onDone?.invoke()
            } catch (t: Throwable) {
                reportException(t)
            }
        }
    }

    val recapPlaylists =
        database
            .playlistsByNameAsc()
            .map { playlists ->
                playlists.filter { playlist ->
                    playlist.playlist.browseId != null &&
                        playlist.playlist.name.contains("recap", ignoreCase = true)
                }
            }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        viewModelScope.launch {
            mostPlayedArtists.collect { artists ->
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
        viewModelScope.launch {
            mostPlayedAlbums.collect { albums ->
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
    }
}
