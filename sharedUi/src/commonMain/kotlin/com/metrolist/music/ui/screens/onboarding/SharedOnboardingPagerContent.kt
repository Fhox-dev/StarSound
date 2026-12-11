package com.metrolist.music.ui.screens.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun SharedOnboardingPagerContent(
    pagerState: PagerState,
    welcomeIndicatorAlpha: Float,
    pageContent: @Composable (Int) -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page -> pageContent(page) }
        SharedOnboardingPagerIndicator(
            currentPage = pagerState.currentPage,
            pageCount = pagerState.pageCount,
            alpha = welcomeIndicatorAlpha,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
