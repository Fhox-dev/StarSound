package com.metrolist.music.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.ui.screens.releases.SharedCarouselPageIndicator
import com.metrolist.music.ui.player.sharedLazyGridSnapLayoutInfoProvider
import com.metrolist.music.ui.component.shimmer.ListItemPlaceHolder
import kotlin.math.abs

/** Density-independent layout rules for the Folio Quick Picks grid. */
object SharedQuickPicksLayoutPolicy {
    fun rows(itemCount: Int, minimumRows: Int): Int =
        maxOf(minimumRows, minOf(4, itemCount)).coerceIn(1, 4)

    fun columns(contentWidthDp: Float, columnSpacingDp: Float = 12f): Int =
        if ((contentWidthDp - columnSpacingDp) / 2f >= 320f) 2 else 1

    fun itemWidthFactor(containerWidthDp: Float): Float =
        if (containerWidthDp * 0.475f >= 320f) 0.475f else 0.9f

    fun itemIndex(page: Int, column: Int, row: Int, rows: Int, columns: Int): Int =
        page * rows * columns + column * rows + row
}

/** Shared carousel layout. Each platform supplies only its item renderer. */
@Composable
fun <T> SharedQuickPicksCarouselContent(
    items: List<T>,
    key: (T) -> Any,
    loading: Boolean,
    contentPadding: Dp,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    usePager: Boolean = false,
    minimumRows: Int = 1,
    itemContent: @Composable (item: T, itemWidth: Dp) -> Unit,
) {
    if (loading) {
        ShimmerHost(modifier = modifier.fillMaxWidth(), showGradient = false, shimmerEnabled = false) {
            repeat(4) {
                ListItemPlaceHolder(Modifier.padding(horizontal = contentPadding))
            }
            if (usePager) Spacer(Modifier.height(IrideDesignTokens.FolioShelfPagerFooterHeight))
        }
    } else if (items.isNotEmpty() && usePager) {
        SharedQuickPicksPager(
            items = items,
            itemKey = key,
            contentPadding = contentPadding,
            minimumRows = minimumRows,
            modifier = modifier,
            itemContent = itemContent,
        )
    } else if (items.isNotEmpty()) {
        SharedSongCarousel(
            items = items,
            itemKey = key,
            contentPadding = PaddingValues(horizontal = contentPadding),
            gridState = gridState,
            modifier = modifier,
            itemContent = itemContent,
        )
    }
}

@Composable
private fun <T> SharedQuickPicksPager(
    items: List<T>,
    itemKey: (T) -> Any,
    contentPadding: Dp,
    minimumRows: Int,
    modifier: Modifier,
    itemContent: @Composable (item: T, itemWidth: Dp) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val rows = SharedQuickPicksLayoutPolicy.rows(items.size, minimumRows)
        val columnSpacing = 12.dp
        val contentWidth = (maxWidth - contentPadding * 2).coerceAtLeast(0.dp)
        val columns = SharedQuickPicksLayoutPolicy.columns(contentWidth.value, columnSpacing.value)
        val itemsPerPage = rows * columns
        val pageCount = (items.size + itemsPerPage - 1) / itemsPerPage
        val pagerState = rememberPagerState(pageCount = { pageCount })
        val pagerPull = rememberRubberBandPull()

        Column(Modifier.fillMaxWidth()) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = contentPadding),
                pageSpacing = columnSpacing,
                overscrollEffect = null,
                modifier = Modifier.fillMaxWidth()
                    .height(IrideDesignTokens.ListItemHeight * rows)
                    .rubberBandOverscroll(
                        androidx.compose.foundation.gestures.Orientation.Horizontal,
                        pagerState,
                        pagerPull,
                    ),
            ) { page ->
                val pageProgress = (
                    1f - abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                ).coerceIn(0f, 1f)
                CompositionLocalProvider(LocalTrackLikedPageProgress provides pageProgress) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(columnSpacing)) {
                        repeat(columns) { column ->
                            BoxWithConstraints(Modifier.weight(1f)) {
                                val itemWidth = maxWidth
                                Column(Modifier.fillMaxWidth()) {
                                    repeat(rows) { row ->
                                        Box(Modifier.fillMaxWidth().height(IrideDesignTokens.ListItemHeight)) {
                                            // Preserve column-first ordering, including partial last pages.
                                            val index = SharedQuickPicksLayoutPolicy.itemIndex(page, column, row, rows, columns)
                                            items.getOrNull(index)?.let { item ->
                                                key(itemKey(item)) { itemContent(item, itemWidth) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(IrideDesignTokens.FolioShelfPagerFooterHeight)) {
                SharedCarouselPageIndicator(
                    pageCount = pageCount,
                    currentPage = pagerState.currentPage,
                    overscrollOffset = pagerPull.offset,
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun <T> SharedSongCarousel(
    items: List<T>,
    itemKey: (T) -> Any,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    modifier: Modifier,
    itemContent: @Composable (item: T, itemWidth: Dp) -> Unit,
) {
    val rows = minOf(4, items.size).coerceAtLeast(1)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val itemWidthFactor = SharedQuickPicksLayoutPolicy.itemWidthFactor(maxWidth.value)
        val itemWidth = maxWidth * itemWidthFactor
        val snapLayoutInfoProvider = remember(gridState) {
            sharedLazyGridSnapLayoutInfoProvider(
                lazyGridState = gridState,
                positionInLayout = { layoutSize, itemSize ->
                    layoutSize * itemWidthFactor / 2f - itemSize / 2f
                },
            )
        }
        LazyHorizontalGrid(
            state = gridState,
            rows = GridCells.Fixed(rows),
            flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
            contentPadding = contentPadding,
            overscrollEffect = null,
            modifier = Modifier.fillMaxWidth()
                .height(IrideDesignTokens.ListItemHeight * rows)
                .rubberBandOverscroll(Orientation.Horizontal, gridState),
        ) {
            items(items, key = itemKey) { item ->
                itemContent(item, itemWidth)
            }
        }
    }
}

/** Common lazy-row geometry; adapters provide image prefetch and card rendering. */
@Composable
fun <T> SharedYouTubePlaylistRowContent(
    items: List<T>,
    key: (T) -> Any,
    contentPadding: Dp,
    modifier: Modifier = Modifier,
    prefetchArtwork: ((T) -> String?)? = null,
    requestArtworkPrefetch: (suspend (String) -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val listState = rememberLazyListState()
    val prefetchedArtwork = remember(items) { mutableSetOf<String>() }
    if (prefetchArtwork != null && requestArtworkPrefetch != null) {
        LaunchedEffect(listState, items, prefetchArtwork, requestArtworkPrefetch) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .collect { lastVisibleIndex ->
                    if (lastVisibleIndex == null) return@collect
                    val firstUpcomingIndex = lastVisibleIndex + 1
                    val lastUpcomingIndex = minOf(lastVisibleIndex + 3, items.lastIndex)
                    for (index in firstUpcomingIndex..lastUpcomingIndex) {
                        val url = prefetchArtwork(items[index]) ?: continue
                        if (prefetchedArtwork.add(url)) requestArtworkPrefetch(url)
                    }
                }
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = contentPadding),
        horizontalArrangement = Arrangement.spacedBy(IrideDesignTokens.FolioShelfItemSpacing),
        overscrollEffect = null,
        modifier = modifier.fillMaxWidth().rubberBandOverscroll(
            androidx.compose.foundation.gestures.Orientation.Horizontal,
            listState,
        ),
    ) {
        items(items, key = key) { item -> itemContent(item) }
    }
}
