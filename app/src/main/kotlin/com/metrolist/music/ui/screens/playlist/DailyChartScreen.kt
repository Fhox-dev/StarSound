package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.models.toMediaMetadata
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.HomeChartPolicy
import com.metrolist.music.data.remote.DailyChartSearchPolicy
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.db.entities.isCustomPlaylistImage
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.repository.ChartTrackStatus
import com.metrolist.music.ui.component.StarSoundFolioRankedSongRow
import com.metrolist.music.ui.component.TrackAssociationPlaceholder
import com.metrolist.music.ui.component.chartCountryName
import com.metrolist.music.ui.component.formatTrackArtistCredits
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.DailyChartViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun chartTitle(market: ChartMarket, count: Int = 100, englishTitle: Boolean = false): String =
    stringResource(R.string.new_charts_playlist_title, chartCountryName(market.code, LocalConfiguration.current.locales[0], stringResource(R.string.new_charts_global)))

internal fun chartDate(date: String) = LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyChartScreen(navController: NavController, viewModel: DailyChartViewModel = hiltViewModel(), englishTitle: Boolean = false) {
    val charts by viewModel.charts.collectAsStateWithLifecycle()
    val trackStates by viewModel.tracks.collectAsStateWithLifecycle()
    val online by viewModel.online.collectAsStateWithLifecycle()
    val savedPlaylist by viewModel.savedPlaylist.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val chartState = charts[viewModel.market.code]
    val chart = chartState?.chart
    val playlistId = ChartPlaylistIdentity.id(viewModel.market)
    val thumbnailUrl = savedPlaylist?.playlist?.thumbnailUrl?.takeIf(::isCustomPlaylistImage)
    val title = chartTitle(viewModel.market)
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val hideExplicit by rememberPreference(HideExplicitKey, false)
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
    val isThisPlaylistPlaying = queueTitle == title && isPlaying
    val bookmarked = savedPlaylist?.playlist?.bookmarkedAt != null
    val resolvedSongs = chart?.tracks.orEmpty().mapNotNull { trackStates[it.spotifyId]?.song }
    val allResolved = chart != null && resolvedSongs.size == chart.tracks.size
    val actions = if (chart == null) null else generatedPlaylistActions(
        navController = navController,
        songs = remember(resolvedSongs) { resolvedSongs.map { it.toMediaMetadata() } },
        bookmarked = bookmarked,
        saving = saving,
        onToggleBookmark = viewModel::toggleBookmark,
        allResolved = allResolved,
        resolveSongs = { viewModel.resolveDownloadSongs().map { it.toMediaMetadata() } },
    )
    val search = rememberPlaylistSearch()
    val tracks = chart?.tracks.orEmpty()
    LaunchedEffect(tracks, online) {
        if (online && tracks.isNotEmpty()) {
            val cached = viewModel.tracks.value
            val now = System.currentTimeMillis()
            viewModel.rowLoader.preload(tracks.filter { cached[it.spotifyId]?.freshSong(now) == null })
        }
    }
    val visibleTracks = remember(tracks, search.query.text) {
        DailyChartSearchPolicy.filter(tracks, search.query.text)
    }
    val chartError = if (chartState?.refreshFailed == true) stringResource(R.string.new_charts_unavailable) else null
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, viewModel) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.watchChart()
        }
    }
    PlaylistContentLayout(
        title = title,
        playlistId = playlistId,
        artworkUrl = thumbnailUrl,
        navController = navController,
        search = search,
        menuSections = actions?.menuSections.orEmpty(),
        actions = { actions?.bookmark?.invoke() },
    ) {
        if (chart == null) {
            playlistPlaceholder(isLoading = chartError == null, error = chartError) { viewModel.refresh(force = true) }
            return@PlaylistContentLayout
        }
        playlistContent(
            title = title,
            generated = GeneratedPlaylist.CHART,
            onRefresh = { viewModel.refresh(force = true) },
            playlistId = playlistId,
            thumbnailUrl = thumbnailUrl,
            thumbnails = resolvedSongs.map { it.thumbnail }
                .ifEmpty { savedPlaylist?.songThumbnails?.filterNotNull().orEmpty() },
            count = tracks.size,
            totalDuration = if (allResolved) resolvedSongs.sumOf { it.duration ?: 0 } else 0,
            search = search,
            onShuffleClick = {
                if (!isListenTogetherGuest) viewModel.play(null, title, hideExplicit, shuffle = true) { playerConnection.playQueue(it) }
            },
            onPlayClick = {
                if (!isListenTogetherGuest) {
                    if (queueTitle == title) playerConnection.togglePlayPause()
                    else viewModel.play(null, title, hideExplicit) { playerConnection.playQueue(it) }
                }
            },
            isPlaying = isThisPlaylistPlaying,
            notice = if (HomeChartPolicy.showHumanitarianNotice(viewModel.market.code)) {
                { PlaylistNotice(AnnotatedString(stringResource(R.string.chart_humanitarian_notice)), warning = true) }
            } else null,
        )
        playlistSearchEmpty(search, visibleTracks.isEmpty() && tracks.isNotEmpty())
        items(visibleTracks, key = { it.spotifyId }) { track ->
            val trackState = trackStates[track.spotifyId]
            val song = trackState?.song
            val hidden = hideExplicit && song?.explicit == true
            val onPlay = {
                if (!isListenTogetherGuest) {
                    if (song != null && song.id == mediaMetadata?.id) playerConnection.togglePlayPause()
                    else viewModel.play(track.rank, title, hideExplicit) { playerConnection.playQueue(it) }
                }
            }
            if (song == null) {
                LaunchedEffect(track.spotifyId, lifecycle, online) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        viewModel.rowLoader.whileVisible(track, online)
                    }
                }
            }
            Box(playlistRowMotion()) {
                StarSoundFolioRankedSongRow(rank = track.rank, movement = track.movement) {
                    if (song != null) {
                        PlaylistTrack(
                            song = song,
                            navController = navController,
                            isActive = song.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            enabled = !hidden,
                            animateRow = false,
                            onPlay = onPlay,
                        )
                    } else {
                        TrackAssociationPlaceholder(
                            title = track.title,
                            artist = formatTrackArtistCredits(track.artists, track.title),
                        )
                    }
                }
            }
        }
    }
}
