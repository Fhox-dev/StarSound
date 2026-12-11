package com.metrolist.music.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.drawFolioRoundRect
import com.metrolist.music.ui.theme.textPrimary
import androidx.compose.material3.MaterialTheme

enum class NavigationDemo { Account, Settings, Back }

@Composable
fun SharedGestureCutaway(demo: NavigationDemo, phase: Float) {
    val ink = MaterialTheme.colorScheme.textPrimary
    val paper = MaterialTheme.colorScheme.background
    Canvas(Modifier.fillMaxWidth().heightIn(max = 340.dp).fillMaxHeight()) {
        val p = phase
        val opacity = 1f
        val move = motionProgress(p, 0.18f, 0.62f)
        val stroke = 1.2.dp.toPx()
        val radius = CornerRadius(28.dp.toPx())
        val top = 4.dp.toPx()
        val bottom = size.height - 4.dp.toPx()
        val width = minOf(size.width * 0.82f, (bottom - top) * 9f / 16f)
        val left = (size.width - width) / 2f
        val frameSize = Size(width, bottom - top)

        drawFolioRoundRect(ink.copy(alpha = 0.025f * opacity), Offset(left, top), frameSize, radius)
        drawFolioRoundRect(ink.copy(alpha = 0.32f * opacity), Offset(left, top), frameSize, radius, style = Stroke(stroke))

        if (demo == NavigationDemo.Settings) {
            val y = bottom - 22.dp.toPx()
            val center = size.width / 2f
            val spread = width * 0.27f
            val icon = 6.dp.toPx()
            val reset = motionProgress(p, 0.90f, 1f)
            val oldAlpha = 1f - motionProgress(p, 0.2f, 0.43f) + reset
            if (oldAlpha > 0f) {
                val triangle = Path().apply {
                    moveTo(center - spread + icon / 2, y - icon)
                    lineTo(center - spread - icon / 2, y)
                    lineTo(center - spread + icon / 2, y + icon)
                }
                drawPath(triangle, ink.copy(alpha = oldAlpha * 0.7f), style = Stroke(stroke, cap = StrokeCap.Round))
                drawCircle(ink.copy(alpha = oldAlpha * 0.7f), icon, Offset(center, y), style = Stroke(stroke))
                drawRoundRect(ink.copy(alpha = oldAlpha * 0.7f), Offset(center + spread - icon, y - icon),
                    Size(icon * 2, icon * 2), CornerRadius(2.dp.toPx()), style = Stroke(stroke))
            }
            val bar = motionProgress(p, 0.36f, 0.62f) * (1f - reset)
            if (bar > 0f) {
                val halfWidth = width * (0.08f + 0.12f * bar)
                val barY = bottom - 14.dp.toPx()
                drawLine(ink.copy(alpha = bar * opacity), Offset(center - halfWidth, barY),
                    Offset(center + halfWidth, barY), 3.dp.toPx(), StrokeCap.Round)
            }
        } else {
            val release = motionProgress(p, 0.64f, 0.79f)
            val travel = width * (0.28f * move + 0.76f * release)
            val pageLeft = left + 9.dp.toPx() + travel
            val pageTop = top + 9.dp.toPx() + size.height * 0.04f * move
            val pageWidth = width - 18.dp.toPx()
            val pageHeight = bottom - top - 18.dp.toPx() - size.height * 0.08f * move
            val pageAlpha = opacity * (1f - release)
            val phoneOutline = FolioShape(28.dp).createOutline(frameSize, layoutDirection, this)
            val screen = Path().apply {
                when (phoneOutline) {
                    is Outline.Generic -> addPath(phoneOutline.path, Offset(left, top))
                    is Outline.Rounded -> addPath(Path().apply { addRoundRect(phoneOutline.roundRect) }, Offset(left, top))
                    is Outline.Rectangle -> addRect(Rect(Offset(left, top), frameSize))
                }
            }
            clipPath(screen) {
                drawFolioRoundRect(paper, Offset(pageLeft, pageTop), Size(pageWidth, pageHeight), radius)
                drawFolioRoundRect(ink.copy(alpha = 0.07f * pageAlpha), Offset(pageLeft, pageTop), Size(pageWidth, pageHeight), radius)
                drawFolioRoundRect(ink.copy(alpha = 0.28f * pageAlpha), Offset(pageLeft, pageTop), Size(pageWidth, pageHeight), radius, style = Stroke(stroke))
                val restart = motionProgress(p, 0.88f, 1f)
                val start = Offset(left + 9.dp.toPx(), top + 9.dp.toPx())
                val startSize = Size(pageWidth, bottom - top - 18.dp.toPx())
                drawFolioRoundRect(paper.copy(alpha = restart), start, startSize, radius)
                drawFolioRoundRect(ink.copy(alpha = 0.07f * restart), start, startSize, radius)
                drawFolioRoundRect(ink.copy(alpha = 0.28f * restart), start, startSize, radius, style = Stroke(stroke))
            }
            val y = size.height * 0.38f
            val arrowAlpha = motionProgress(p, 0.16f, 0.25f) * (1f - motionProgress(p, 0.65f, 0.77f)) * opacity
            val arrowX = left + width * (0.04f + 0.24f * move)
            val arrowSize = 6.dp.toPx()
            drawCircle(ink.copy(alpha = arrowAlpha), 20.dp.toPx(), Offset(arrowX + arrowSize, y))
            val arrow = Path().apply {
                moveTo(arrowX + arrowSize, y - arrowSize)
                lineTo(arrowX, y)
                lineTo(arrowX + arrowSize, y + arrowSize)
                moveTo(arrowX, y)
                lineTo(arrowX + arrowSize * 2, y)
            }
            drawPath(arrow, paper.copy(alpha = arrowAlpha), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            // The trail begins at the physical edge, showing where the gesture must start.
            drawLine(ink.copy(alpha = arrowAlpha * 0.2f), Offset(left, y),
                Offset(arrowX - 6.dp.toPx(), y), stroke, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.55f * opacity), Offset(size.width * 0.42f, bottom - 10.dp.toPx()),
                Offset(size.width * 0.58f, bottom - 10.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

private fun motionProgress(phase: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((phase - start) / (end - start)).coerceIn(0f, 1f))
