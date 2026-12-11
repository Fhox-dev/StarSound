package com.metrolist.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class NavigationIdentityArtwork { Iride, YouTubeMusic, Spotify }

@Composable
fun SharedNavigationIdentityIllustration(
    phase: Float,
    iconContent: @Composable (NavigationIdentityArtwork, Color, Modifier) -> Unit,
) {
    val ink = MaterialTheme.colorScheme.textPrimary
    val paper = MaterialTheme.colorScheme.background
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val spread = minOf(maxWidth * 0.22f, 78.dp)
        val tileSize = minOf(maxWidth * 0.28f, 100.dp)
        val sourceOffsets = listOf(
            (-spread - tileSize * 0.12f) to (-tileSize * 0.72f),
            (-spread + tileSize * 0.12f) to (tileSize * 0.72f),
        )
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val line = 1.dp.toPx()
            sourceOffsets.forEachIndexed { sourceIndex, sourceOffset ->
                val start = center + Offset(sourceOffset.first.toPx(), sourceOffset.second.toPx())
                val end = center + Offset((spread * 0.52f).toPx(), 0f)
                val connection = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(center.x, start.y, center.x, end.y, end.x, end.y)
                }
                drawPath(connection, ink.copy(alpha = 0.16f), style = Stroke(line))
                repeat(3) { packetIndex ->
                    val t = (phase + packetIndex * 0.25f + sourceIndex * 0.5f) % 1f
                    val u = 1f - t
                    val x = u * u * u * start.x + 3 * u * u * t * center.x +
                        3 * u * t * t * center.x + t * t * t * end.x
                    val y = u * u * u * start.y + 3 * u * u * t * start.y +
                        3 * u * t * t * end.y + t * t * t * end.y
                    drawCircle(ink.copy(alpha = 0.65f), 2.5.dp.toPx(), Offset(x, y))
                }
            }
            repeat(3) { index ->
                val y = center.y + 112.dp.toPx() + index * 13.dp.toPx()
                val inset = index * 10.dp.toPx()
                drawLine(ink.copy(alpha = 0.10f + 0.04f * cos(phase * 2f * PI.toFloat() + index)),
                    Offset(center.x - 70.dp.toPx() + inset, y), Offset(center.x + 70.dp.toPx() - inset, y),
                    4.dp.toPx(), StrokeCap.Round)
            }
        }
        repeat(3) { index ->
            val target = index == 2
            val (offsetX, offsetY) = when (index) {
                0 -> -spread - tileSize * 0.12f to -tileSize * 0.72f
                1 -> -spread + tileSize * 0.12f to tileSize * 0.72f
                else -> spread * 0.52f to 0.dp
            }
            Box(
                Modifier.size(tileSize).graphicsLayer {
                    translationX = offsetX.toPx()
                    translationY = offsetY.toPx()
                    rotationZ += if (index == 0) -8f else if (index == 1) 7f else 0f
                    applyAccountTileMotion(phase, index)
                }.clip(FolioShape(28.dp)).background(paper)
                    .background(ink.copy(alpha = 0.045f)).border(1.dp, ink.copy(alpha = 0.25f), FolioShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val artwork = when (index) {
                    0 -> NavigationIdentityArtwork.Spotify
                    1 -> NavigationIdentityArtwork.YouTubeMusic
                    else -> NavigationIdentityArtwork.Iride
                }
                iconContent(artwork, ink, Modifier.size(if (target) 58.dp else 44.dp))
            }
        }
    }
}

fun GraphicsLayerScope.applyAccountTileMotion(phase: Float, index: Int, strength: Float = 1f) {
    val cycle = phase * 2f * PI.toFloat()
    translationY += sin(cycle + index * PI.toFloat()) * 5.dp.toPx() * strength
    rotationZ += sin(cycle) * strength * (if (index % 2 == 0) -2f else 2f)
}
