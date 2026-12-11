package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.strokeCard

@Composable
fun SharedVinylPeekDisc(
    size: Dp,
    rotationDegrees: Float,
    isLoaded: Boolean,
    modifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
) {
    val labelFraction = IrideDesignTokens.VinylPeekDiscLabelFraction
    val grooveColor = MaterialTheme.colorScheme.fillSubtle
    val borderColor = MaterialTheme.colorScheme.strokeCard
    AnimatedVisibility(
        visible = isLoaded,
        enter = fadeIn(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.size(size)
                .graphicsLayer { rotationZ = rotationDegrees }
                .shadow(IrideDesignTokens.VinylPeekDiscShadowElevation, CircleShape, clip = false)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(IrideDesignTokens.VinylPeekDiscBaseBottom)
                    val outerRadius = this.size.minDimension / 2f * IrideDesignTokens.VinylPeekDiscOuterRadiusFraction
                    val labelRadius = this.size.minDimension / 2f * labelFraction
                    drawCircle(
                        color = grooveColor,
                        radius = labelRadius + IrideDesignTokens.VinylPeekDiscRingGap.toPx(),
                        center = center,
                    )
                    repeat(IrideDesignTokens.VinylPeekDiscGrooveCount) { index ->
                        val fraction = index / (IrideDesignTokens.VinylPeekDiscGrooveCount - 1f)
                        val radius = outerRadius -
                            (outerRadius - labelRadius - IrideDesignTokens.VinylPeekDiscOuterGrooveInset.toPx()) * fraction
                        drawCircle(
                            color = grooveColor,
                            radius = radius,
                            center = center,
                            style = Stroke(width = IrideDesignTokens.VinylPeekDiscGrooveStrokeWidth.toPx()),
                        )
                    }
                }
                .border(
                    width = IrideDesignTokens.VinylPeekDiscBorderWidth,
                    color = borderColor,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val labelModifier = Modifier.align(Alignment.Center)
                .fillMaxSize(labelFraction)
                .shadow(IrideDesignTokens.VinylPeekDiscLabelShadowElevation, CircleShape, clip = false)
                .clip(CircleShape)
                .border(
                    width = IrideDesignTokens.VinylPeekDiscLabelBorderWidth,
                    color = borderColor,
                    shape = CircleShape,
                )
            artwork(labelModifier)
            Box(
                Modifier.align(Alignment.Center)
                    .fillMaxSize(IrideDesignTokens.VinylPeekDiscSpindleFraction)
                    .clip(CircleShape)
                    .background(IrideDesignTokens.VinylPeekDiscBaseBottom)
                    .border(
                        IrideDesignTokens.VinylPeekDiscSpindleBorderWidth,
                        IrideDesignTokens.VinylPeekDiscSpindleBorder,
                        CircleShape,
                    ),
            )
        }
    }
}
