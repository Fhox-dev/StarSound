package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import com.metrolist.music.ui.component.SharedQuickPicksCarouselContent as CommonQuickPicksCarousel
import com.metrolist.music.ui.component.SharedYouTubePlaylistRowContent as CommonYouTubePlaylistRow

/** Localized shelf header still delegates to Android's existing Folio navigation title. */
@Composable
fun SharedHomeSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onRefreshClick: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    showNavigationArrow: Boolean = false,
    titleMaxLines: Int = 1,
) {
    IrideFolioShelfHeader(
        title = title,
        modifier = modifier,
        onClick = onClick,
        onRefreshClick = onRefreshClick,
        isRefreshing = isRefreshing,
        showNavigationArrow = showNavigationArrow,
        titleMaxLines = titleMaxLines,
    )
}

/** Android item adapter around the shared Quick Picks carousel geometry. */
@Composable
fun <T> SharedQuickPicksCarousel(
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
    CommonQuickPicksCarousel(
        items = items,
        key = key,
        loading = loading,
        contentPadding = contentPadding,
        modifier = modifier,
        gridState = gridState,
        usePager = usePager,
        minimumRows = minimumRows,
    ) { item, width ->
        if (LocalHomeEntrance.current == null) {
            itemContent(item, width)
        } else {
            // Only the leading column needs a stagger. Never walk the full recommendation list.
            val row = items.subList(0, minOf(4, items.size)).indexOf(item).coerceAtLeast(0)
            Box(Modifier.homeMediaEntrance(row, song = true)) { itemContent(item, width) }
        }
    }
}

/** Android Coil prefetch adapter around the shared lazy-row geometry and lookahead policy. */
@Composable
fun <T> SharedYouTubePlaylistRow(
    items: List<T>,
    key: (T) -> Any,
    contentPadding: Dp,
    modifier: Modifier = Modifier,
    prefetchArtwork: ((T) -> String?)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val context = LocalContext.current
    val imageLoader = context.imageLoader
    val requestArtworkPrefetch: suspend (String) -> Unit = remember(context, imageLoader) {
        { url ->
            imageLoader.enqueue(
                ImageRequest.Builder(context)
                    .data(url)
                    .size(448, 448)
                    .precision(Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                    .build(),
            )
        }
    }
    CommonYouTubePlaylistRow(
        items = items,
        key = key,
        contentPadding = contentPadding,
        modifier = modifier,
        prefetchArtwork = prefetchArtwork,
        requestArtworkPrefetch = requestArtworkPrefetch,
        itemContent = itemContent,
    )
}
