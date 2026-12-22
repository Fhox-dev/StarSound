package com.metrolist.music.ui.screens.search

import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.isExplicitTrackBlocked
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.SharedHomeSectionTitle
import com.metrolist.music.ui.component.YouTubeGridItem
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.screens.search.SharedRockModuleContent
import com.metrolist.music.ui.screens.search.SharedRockModuleText
import com.metrolist.music.ui.screens.search.sharedRockModuleFeed
import com.metrolist.music.viewmodels.RockModuleViewModel

@Composable
fun RockModuleScreen(
    navController: NavController,
    viewModel: RockModuleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playerConnection = LocalPlayerConnection.current
    val isPlaying =
        playerConnection?.isEffectivelyPlaying?.collectAsStateWithLifecycle()?.value ?: false
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsStateWithLifecycle()?.value

    IridePageLayout(
        titleRes = R.string.rock_module_title,
        showTopBar = true,
        bottomPadding =
            LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 20.dp,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
    ) {
        sharedRockModuleFeed(
            content = SharedRockModuleContent(
                songs = state.songs,
                playlists = state.playlists,
                songsLoading = state.songsLoading,
                songsFailed = state.songsFailed,
                playlistsLoading = state.playlistsLoading,
                playlistsFailed = state.playlistsFailed,
            ),
            label = { text ->
                stringResource(
                    when (text) {
                        SharedRockModuleText.TRENDING_SONGS -> R.string.rock_trending_songs
                        SharedRockModuleText.COMMUNITY_PLAYLISTS -> R.string.rock_community_playlists
                        SharedRockModuleText.LOAD_ERROR -> R.string.rock_module_load_error
                        SharedRockModuleText.EMPTY_SONGS -> R.string.rock_module_empty_songs
                        SharedRockModuleText.LOADING_PLAYLISTS -> R.string.rock_module_loading
                        SharedRockModuleText.EMPTY_PLAYLISTS -> R.string.rock_module_empty_playlists
                    },
                )
            },
            isPlaying = isPlaying,
            activeSongId = mediaMetadata?.id,
            onRefreshSongs = viewModel::refresh,
            onRefreshPlaylists = viewModel::refresh,
            header = { title, isRefreshing, onRefresh ->
                SharedHomeSectionTitle(title, onRefreshClick = onRefresh, isRefreshing = isRefreshing)
            },
            songItem = { song, isActive, playing, itemWidth ->
                RockSongItem(
                    song = song,
                    isActive = isActive,
                    isPlaying = playing,
                    modifier =
                        Modifier.padding(end = 4.dp).clickable(enabled = !isExplicitTrackBlocked(song.explicit)) {
                            if (song.id == mediaMetadata?.id) {
                                playerConnection?.togglePlayPause()
                            } else {
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        song.endpoint ?: WatchEndpoint(videoId = song.id),
                                        song.toMediaMetadata(),
                                    )
                                )
                            }
                        },
                    itemWidth = itemWidth,
                )
            },
            playlistItem = { playlist ->
                RockPlaylistItem(playlist = playlist) {
                    navController.navigate(AppRoutes.onlinePlaylist(playlist.id.removePrefix("VL")))
                }
            },
        )
    }
}

@Composable
private fun RockSongItem(
    song: SongItem,
    isActive: Boolean,
    isPlaying: Boolean,
    itemWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    YouTubeListItem(
        item = song,
        isActive = isActive,
        isPlaying = isPlaying,
        isSwipeable = false,
        modifier = modifier.width(itemWidth),
    )
}

@Composable
private fun RockPlaylistItem(
    playlist: PlaylistItem,
    onClick: () -> Unit,
) {
    YouTubeGridItem(
        item = playlist,
        modifier = Modifier.clickable(onClick = onClick),
        coroutineScope = null,
    )
}
