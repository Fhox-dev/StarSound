/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas as BitmapCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Curved wash under the artwork, leaving the leading edge clear for the label. */
fun Modifier.irideArtworkGradient(
    color: Color,
    variation: Int = 0,
    opacity: Float = 0.72f,
): Modifier = drawWithCache {
    val width = 192
    val height = 96
    val gradient = ImageBitmap(width, height)
    val canvas = BitmapCanvas(gradient)
    val paint = Paint().apply { isAntiAlias = false }
    val ltr = layoutDirection == LayoutDirection.Ltr
    val colors = irideFadeStops(color, opacity)
    // Warp one continuous fade across the height, then interpolate the rows when drawing it.
    for (row in 0 until height) {
        val y = (row + 0.5f) / height
        val wave = sin(2.0 * PI * (y * 0.85 + variation * 0.14)).toFloat()
        val start = width * (0.16f + wave * 0.09f)
        val end = width * (0.98f + wave * 0.05f + y * y * y * 0.09f)
        paint.shader = LinearGradientShader(
            from = Offset(if (ltr) start else width - start, 0f),
            to = Offset(if (ltr) end else width - end, 0f),
            colors = colors,
        )
        canvas.drawRect(Rect(0f, row.toFloat(), width.toFloat(), row + 1f), paint)
    }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind {
        if (target.width > 0 && target.height > 0) {
            drawImage(gradient, dstSize = target, filterQuality = FilterQuality.Low)
        }
    }
}

/** One hue, with the same soft falloff for Search artwork and chart ribbons. */
internal fun irideFadeStops(color: Color, opacity: Float): List<Color> = List(17) { stop ->
    val progress = stop / 16f
    val eased = progress * progress * (3f - 2f * progress)
    color.copy(alpha = eased * opacity)
}
