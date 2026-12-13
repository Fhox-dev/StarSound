package com.metrolist.music.ui.screens.explore

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.MoodAndGenres
import com.metrolist.music.shared.ui.IrideDesignTokens

enum class SharedExploreSection {
    NewReleases,
    TopMusicVideos,
    MoodAndGenres,
}

/** Shared section order and responsive layouts; Android adapters provide navigation and cards. */
@Composable
fun SharedExploreContent(
    isLoading: Boolean,
    gridItemHeight: Dp,
    newReleaseAlbums: List<AlbumItem>?,
    topMusicVideos: List<SongItem>?,
    moodAndGenres: List<MoodAndGenres.Item>?,
    activeAlbumId: String?,
    activeSongId: String?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onMoodAndGenresClick: () -> Unit,
    onMoodClick: (MoodAndGenres.Item) -> Unit,
    sectionTitle: @Composable (SharedExploreSection, (() -> Unit)?) -> Unit,
    albumContent: @Composable (AlbumItem, Boolean, Boolean, Modifier) -> Unit,
    songContent: @Composable (SongItem, Boolean, Boolean, Modifier) -> Unit,
    moodContent: @Composable (MoodAndGenres.Item, Modifier, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (isLoading) {
            SharedExploreLoadingContent(gridItemHeight = gridItemHeight)
        } else {
            newReleaseAlbums?.let { albums ->
                sectionTitle(SharedExploreSection.NewReleases, null)
                LazyRow(
                    contentPadding = WindowInsets.systemBars
                        .only(WindowInsetsSides.Horizontal)
                        .asPaddingValues(),
                ) {
                    items(
                        items = albums.distinctBy { it.id },
                        key = { "explore_album_${it.id}" },
                    ) { album ->
                        albumContent(
                            album,
                            activeAlbumId == album.id,
                            isPlaying,
                            Modifier.animateItem(),
                        )
                    }
                }
            }

            topMusicVideos?.let { videos ->
                sectionTitle(SharedExploreSection.TopMusicVideos, null)
                LazyRow(
                    contentPadding = WindowInsets.systemBars
                        .only(WindowInsetsSides.Horizontal)
                        .asPaddingValues(),
                ) {
                    items(
                        items = videos.distinctBy { it.id },
                        key = { "explore_video_${it.id}" },
                    ) { video ->
                        songContent(
                            video,
                            activeSongId == video.id,
                            isPlaying,
                            Modifier.animateItem(),
                        )
                    }
                }
            }

            moodAndGenres?.let { items ->
                sectionTitle(SharedExploreSection.MoodAndGenres, onMoodAndGenresClick)
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(IrideDesignTokens.MoodGenreGridRows),
                    contentPadding = PaddingValues(IrideDesignTokens.MoodGenreGridPadding),
                    modifier = Modifier
                        .height(
                            (
                                IrideDesignTokens.MoodGenreButtonHeight +
                                    IrideDesignTokens.MoodGenreButtonRowPadding * 2
                                ) * IrideDesignTokens.MoodGenreGridRows +
                                    IrideDesignTokens.MoodGenreGridBottomPadding,
                        ),
                ) {
                    items(items) { item ->
                        moodContent(
                            item,
                            Modifier
                                .padding(IrideDesignTokens.MoodGenreGridPadding)
                                .width(IrideDesignTokens.MoodGenreGridItemWidth),
                        ) { onMoodClick(item) }
                    }
                }
            }
        }

        Spacer(Modifier.height(bottomPadding))
    }
}
