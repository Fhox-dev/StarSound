package com.metrolist.music.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** The gradient travels with the portrait in both directions. */
internal fun Modifier.artistPortraitFinish(
    pigment: Color,
    fadeStart: Float = 0.60f,
    fadeEnd: Float = 0.96f,
    drawBottomStroke: Boolean = true,
    opacity: () -> Float = { 1f },
): Modifier = drawWithCache {
    val stops = Array(65) { index ->
        val fraction = index / 64f
        val height = fadeStart + (fadeEnd - fadeStart) * fraction
        height to pigment.copy(alpha = 1f - artistArtworkPhotoOpacity(0.60f + 0.36f * fraction))
    }
    val gradient = Brush.verticalGradient(
        colorStops = stops,
        endY = size.height,
    )
    onDrawWithContent {
        drawContent()
        val finishAlpha = opacity().coerceIn(0f, 1f)
        if (finishAlpha <= 0f) return@onDrawWithContent
        drawRect(gradient, alpha = finishAlpha)
        if (drawBottomStroke) {
            drawRect(
                pigment,
                topLeft = Offset(0f, (size.height - 2f).coerceAtLeast(0f)),
                size = Size(size.width, 2f),
                alpha = finishAlpha,
            )
        }
    }
}

/** Fades portrait pixels into the actual background beneath them. */
internal fun Modifier.artistPortraitFadeIntoBackground(
    fadeStart: Float = 0.60f,
    fadeEnd: Float = 0.96f,
    opacity: () -> Float = { 1f },
): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val stops = Array(65) { index ->
        val fraction = index / 64f
        val height = fadeStart + (fadeEnd - fadeStart) * fraction
        height to Color.Black.copy(alpha = 1f - artistArtworkPhotoOpacity(0.60f + 0.36f * fraction))
    }
    val mask = Brush.verticalGradient(colorStops = stops, endY = size.height)
    onDrawWithContent {
        drawContent()
        val fadeAlpha = opacity().coerceIn(0f, 1f)
        if (fadeAlpha > 0f) {
            drawRect(mask, alpha = fadeAlpha, blendMode = BlendMode.DstOut)
        }
    }
}

/** Fades page content out at the top edge of the persistent player controls. */
internal fun Modifier.artistPortraitFadeIntoPlayerControls(
    controlsHeightPx: Int,
    fadeHeightPx: Float,
    opacity: () -> Float = { 1f },
): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    if (size.height <= 0f || controlsHeightPx <= 0) {
        onDrawWithContent { drawContent() }
    } else {
        val fadeEnd = (size.height - controlsHeightPx).coerceIn(0f, size.height)
        val fadeStart = (fadeEnd - fadeHeightPx.coerceAtLeast(1f)).coerceAtLeast(0f)
        val fadeRange = (fadeEnd - fadeStart).coerceAtLeast(1f)
        val stops = Array(65) { index ->
            val fraction = index / 64f
            val y = fadeStart + fadeRange * fraction
            (y / size.height) to Color.Black.copy(alpha = 1f - artistArtworkPhotoOpacity(0.60f + 0.36f * fraction))
        }
        val mask = Brush.verticalGradient(colorStops = stops, endY = size.height)
        onDrawWithContent {
            drawContent()
            val fadeAlpha = opacity().coerceIn(0f, 1f)
            if (fadeAlpha > 0f) {
                drawRect(mask, alpha = fadeAlpha, blendMode = BlendMode.DstOut)
            }
        }
    }
}
