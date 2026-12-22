/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens

import com.metrolist.music.ui.component.isExplicitSong
import androidx.compose.foundation.ExperimentalFoundationApi
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.constants.GridItemSize
import com.metrolist.music.constants.GridItemsSizeKey
import com.metrolist.music.constants.GridThumbnailHeight
import com.metrolist.music.constants.SmallGridThumbnailHeight
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.NavigationTitle
import com.metrolist.music.ui.component.YouTubeGridItem
import com.metrolist.music.ui.screens.explore.SharedExploreContent
import com.metrolist.music.ui.screens.explore.SharedExploreSection
import com.metrolist.music.ui.menu.YouTubeAlbumMenu
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.viewmodels.ChartsViewModel
import com.metrolist.music.viewmodels.ExploreViewModel
import com.metrolist.music.utils.rememberEnumPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    navController: NavController,
    exploreViewModel: ExploreViewModel = hiltViewModel(),
    chartsViewModel: ChartsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val explorePage by exploreViewModel.explorePage.collectAsState()
    val chartsPage by chartsViewModel.chartsPage.collectAsState()
    val isChartsLoading by chartsViewModel.isLoading.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop by
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()
            ?: return

    LaunchedEffect(Unit) {
        if (chartsPage == null) {
            chartsViewModel.loadCharts()
        }
    }

    LaunchedEffect(scrollToTop) {
        if (scrollToTop) {
            scrollState.animateScrollTo(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    IridePageFrame(
        title = stringResource(R.string.iride_explore_title),
        scrollState = scrollState,
        modifier = Modifier.fillMaxSize(),
    ) {
        SharedExploreContent(
            isLoading = isChartsLoading || chartsPage == null || explorePage == null,
            gridItemHeight =
                if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight
                else SmallGridThumbnailHeight,
            newReleaseAlbums = explorePage?.newReleaseAlbums,
            topMusicVideos = chartsPage?.topMusicVideoSongs(),
            moodAndGenres = explorePage?.moodAndGenres,
            activeAlbumId = mediaMetadata?.album?.id,
            activeSongId = mediaMetadata?.id,
            isPlaying = isPlaying,
            bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            onMoodAndGenresClick = { navController.navigate(AppRoutes.MoodAndGenres) },
            onMoodClick = { item ->
                navController.navigate(AppRoutes.youTubeBrowse(item.endpoint.browseId, item.endpoint.params))
            },
            sectionTitle = { section, onClick ->
                NavigationTitle(
                    title = stringResource(
                        when (section) {
                            SharedExploreSection.NewReleases -> R.string.new_release_albums
                            SharedExploreSection.TopMusicVideos -> R.string.top_music_videos
                            SharedExploreSection.MoodAndGenres -> R.string.mood_and_genres
                        }
                    ),
                    onClick = onClick,
                )
            },
            albumContent = { album, isActive, playing, itemModifier ->
                YouTubeGridItem(
                    item = album,
                    isActive = isActive,
                    isPlaying = playing,
                    coroutineScope = coroutineScope,
                    modifier = Modifier.starSoundFolioCombinedClickable(
                        onClick = { navController.navigate(AppRoutes.album(album.id)) },
                        onLongClick = {
                            menuState.show(anchored = true) {
                                YouTubeAlbumMenu(
                                    albumItem = album,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ).then(itemModifier),
                )
            },
            songContent = { video, isActive, playing, itemModifier ->
                YouTubeGridItem(
                    item = video,
                    isActive = isActive,
                    isPlaying = playing,
                    coroutineScope = coroutineScope,
                    modifier = Modifier.starSoundFolioCombinedClickable(
                        explicitTrack = video.isExplicitSong(),
                        onClick = {
                            if (video.id == mediaMetadata?.id) {
                                playerConnection.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    YouTubeQueue(
                                        endpoint = WatchEndpoint(videoId = video.id),
                                        preloadItem = video.toMediaMetadata(),
                                    )
                                )
                            }
                        },
                        onLongClick = {
                            menuState.show(anchored = true) {
                                YouTubeSongMenu(
                                    song = video,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ).then(itemModifier),
                )
            },
            moodContent = { item, itemModifier, onClick ->
                MoodAndGenresButton(
                    title = item.title,
                    onClick = onClick,
                    modifier = itemModifier,
                )
            },
        )
    }
}
