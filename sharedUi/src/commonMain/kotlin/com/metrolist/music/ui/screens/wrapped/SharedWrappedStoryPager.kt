/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SharedWrappedStoryPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pages: List<WrappedScreenType> = WrappedScreenSequence.pages,
    pageContent: @Composable (page: Int, screen: WrappedScreenType) -> Unit,
) {
    VerticalPager(state = state, modifier = modifier) { page ->
        pageContent(page, pages[page])
    }
}
