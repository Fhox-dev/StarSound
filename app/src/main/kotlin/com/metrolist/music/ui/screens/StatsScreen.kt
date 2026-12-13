/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.PureBlackKey
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.ReverieArchiveDialog
import com.metrolist.music.ui.component.ReverieMonthSelector
import com.metrolist.music.ui.component.IrideFolioPrimaryButton
import com.metrolist.music.ui.screens.stats.SharedStatsEmptyState
import com.metrolist.music.ui.screens.stats.sharedStatsContent
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.StatsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current
    val months by viewModel.listeningMonths.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val mostPlayedSongs by viewModel.mostPlayedSongs.collectAsStateWithLifecycle()
    val mostPlayedSongsStats by viewModel.mostPlayedSongsStats.collectAsStateWithLifecycle()
    val mostPlayedArtists by viewModel.mostPlayedArtists.collectAsStateWithLifecycle()
    val mostPlayedAlbums by viewModel.mostPlayedAlbums.collectAsStateWithLifecycle()
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val lazyListState = rememberLazyListState()

    LaunchedEffect(Unit) { viewModel.syncMostPlaylistsIfNeeded() }


    IridePageLayout(
        titleRes = R.string.stats,
        state = lazyListState,
        showTopBar = true,
        modifier = Modifier,
        bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
    ) {
        sharedStatsContent(
            hasMonthSelector = months.isNotEmpty(),
            monthSelector = {
                ReverieMonthSelector(
                    months = months,
                    selectedMonth = selectedMonth,
                    onSelect = viewModel::selectMonth,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            },
            hasSongs = mostPlayedSongs.isNotEmpty(),
            emptyState = {
                SharedStatsEmptyState(
                    icon = painterResource(R.drawable.music_note),
                    text = stringResource(R.string.stats_not_enough_data),
                )
            },
            artistSectionTitle = { stringResource(R.string.top_artists) },
            hasArtists = mostPlayedArtists.isNotEmpty(),
            artistCarousel = {
                TopItemsCarousel(items = mostPlayedArtists) { index, artist ->
                    TopArtistCard(rank = index + 1, artist = artist.artist) {
                        navController.navigate("artist/${artist.id}")
                    }
                }
            },
            albumSectionTitle = { stringResource(R.string.top_albums) },
            hasAlbums = mostPlayedAlbums.isNotEmpty(),
            albumCarousel = {
                TopItemsCarousel(items = mostPlayedAlbums) { index, album ->
                    TopAlbumCard(rank = index + 1, album = album.album, artists = album.artists) {
                        navController.navigate("album/${album.id}")
                    }
                }
            },
            songSectionTitle = { stringResource(R.string.top_songs) },
            songCarousel = {
                TopItemsCarousel(items = mostPlayedSongs) { index, song ->
                    TopSongCard(rank = index + 1, song = song.song, artists = song.artists) {
                        if (song.id == playerConnection?.mediaMetadata?.value?.id) {
                            playerConnection.togglePlayPause()
                        } else {
                            playerConnection?.playQueue(
                                YouTubeQueue(
                                    endpoint = WatchEndpoint(song.id),
                                    preloadItem = song.toMediaMetadata(),
                                ),
                            )
                        }
                    }
                }
            },
            summary = {
                StatsDataBox(
                    totalMinutes = mostPlayedSongsStats.sumOf { it.timeListened ?: 0L } / 60000,
                    totalSongs = mostPlayedSongsStats.sumOf { it.songCountListened },
                    totalArtists = mostPlayedArtists.size,
                    totalAlbums = mostPlayedAlbums.size,
                )
            },
        )
    }
}

enum class OptionStats {
    WEEKS,
    MONTHS,
    YEARS,
    CONTINUOUS,
}
