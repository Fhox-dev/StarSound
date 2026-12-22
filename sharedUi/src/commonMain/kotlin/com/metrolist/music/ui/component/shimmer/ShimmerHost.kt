/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component.shimmer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.valentinilk.shimmer.defaultShimmerTheme
import com.valentinilk.shimmer.shimmer
import com.metrolist.music.ui.utils.LocalReducedMotion
import com.metrolist.music.shared.ui.IrideDesignTokens

@Composable
fun ShimmerHost(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    showGradient: Boolean = true,
    shimmerEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val baseModifier = if (!shimmerEnabled || LocalReducedMotion.current) modifier else modifier
        .shimmer()
        .graphicsLayer(alpha = 0.99f)

    Column(
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = verticalArrangement,
        modifier = if (showGradient) {
            baseModifier.drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = IrideDesignTokens.ShimmerLowOpacity))),
                    blendMode = BlendMode.DstIn,
                )
            }
        } else {
            baseModifier
        },
        content = content,
    )
}

internal val IrideShimmerTheme =
    defaultShimmerTheme.copy(
        blendMode = BlendMode.DstIn,
        animationSpec =
        infiniteRepeatable(
            animation =
            tween(
                durationMillis = IrideDesignTokens.ShimmerDurationMillis,
                easing = LinearEasing,
                delayMillis = IrideDesignTokens.ShimmerDelayMillis,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        shaderColors =
        listOf(
            Color.White.copy(alpha = IrideDesignTokens.ShimmerLowOpacity),
            Color.White.copy(alpha = IrideDesignTokens.ShimmerPeakOpacity),
            Color.White.copy(alpha = IrideDesignTokens.ShimmerLowOpacity),
        ),
    )
