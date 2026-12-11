package com.metrolist.music.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary

@Composable
fun SharedOnboardingPagerIndicator(
    currentPage: Int,
    pageCount: Int,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .padding(top = 4.dp, bottom = 16.dp)
            .graphicsLayer { this.alpha = alpha }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = currentPage.toFloat(),
                    range = 0f..(pageCount - 1).toFloat(),
                    steps = pageCount - 2,
                )
        },
    ) {
        repeat(pageCount) { index ->
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 3.dp)
                    .clip(FolioShape(1.dp))
                    .background(
                        if (currentPage == index) MaterialTheme.colorScheme.textPrimary
                        else MaterialTheme.colorScheme.strokeHairline,
                    ),
            )
        }
    }
}
