package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A page supplies its own tint. The player never controls the navigation background. */
@Composable
internal fun TopScreenGradientBackground(
    topColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = StarSoundFolio.ArtworkGradientHeight,
    middleBrightness: Float = 0.45f,
) {
    val currentTopColor = rememberUpdatedState(topColor)
    Box(
        modifier.fillMaxWidth().height(height)
            .invalidateFrostOnChanges { currentTopColor.value }
            .background(
                Brush.verticalGradient(
                    0f to topColor,
                    0.45f to topColor.irideDimmed(middleBrightness),
                    1f to Color.Black,
                ),
            )
            .irideBackgroundGrain(fadeOut = true),
    )
}
