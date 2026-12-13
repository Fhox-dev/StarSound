package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.screens.releases.SharedCarouselPageIndicator

/** Android source-compatible adapter for the shared animated pager indicator. */
@Composable
fun CarouselPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    overscrollOffset: Float = 0f,
) {
    SharedCarouselPageIndicator(
        pageCount = pageCount,
        currentPage = currentPage,
        modifier = modifier,
        overscrollOffset = overscrollOffset,
    )
}
