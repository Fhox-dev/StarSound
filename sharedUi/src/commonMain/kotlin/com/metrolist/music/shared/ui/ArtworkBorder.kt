package com.metrolist.music.shared.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp

/** Draws an artwork outline after its pixels, keeping the complete stroke inside its bounds. */
fun Modifier.sharedArtworkOverlayBorder(
    width: Dp,
    color: Color,
    shape: Shape,
): Modifier = drawWithContent {
    drawContent()
    drawSharedArtworkBorder(width.toPx(), color, shape, size)
}

fun DrawScope.drawSharedArtworkBorder(strokePx: Float, color: Color, shape: Shape, bounds: Size) {
    if (strokePx <= 0f || bounds.width <= strokePx || bounds.height <= strokePx) return

    val insetOutline = shape.createOutline(
        size = Size(bounds.width - strokePx, bounds.height - strokePx),
        layoutDirection = layoutDirection,
        density = this,
    )
    translate(left = strokePx / 2f, top = strokePx / 2f) {
        when (insetOutline) {
            is Outline.Generic -> drawPath(insetOutline.path, color, style = Stroke(strokePx))
            is Outline.Rounded -> drawPath(
                Path().apply { addRoundRect(insetOutline.roundRect) },
                color,
                style = Stroke(strokePx),
            )
            is Outline.Rectangle -> drawRect(
                color,
                size = Size(bounds.width - strokePx, bounds.height - strokePx),
                style = Stroke(strokePx),
            )
        }
    }
}
