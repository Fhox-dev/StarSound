package com.metrolist.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.metrolist.music.R
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

internal val LocalExperienceVisible = staticCompositionLocalOf { true }

@Composable
internal fun rememberNavigationIllustrationPhase(key: Any? = null): Animatable<Float, *> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reducedMotion = rememberReducedMotion()
    val visible = LocalExperienceVisible.current
    val phase = remember(key) { Animatable(0f) }
    LaunchedEffect(key, reducedMotion, lifecycle, visible) {
        if (reducedMotion || !visible) phase.snapTo(0.52f)
        else lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                phase.snapTo(0f)
                phase.animateTo(1f, tween(5200, easing = LinearEasing))
            }
        }
    }
    return phase
}

internal fun GraphicsLayerScope.applyAccountTileMotion(phase: Float, index: Int, strength: Float = 1f) {
    val cycle = phase * 2f * PI.toFloat()
    translationY += sin(cycle + index * PI.toFloat()) * 5.dp.toPx() * strength
    rotationZ += sin(cycle) * strength * (if (index % 2 == 0) -2f else 2f)
}

@Composable
private fun IdentityMotion(phase: Animatable<Float, *>) {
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
                    val t = (phase.value + packetIndex * 0.25f + sourceIndex * 0.5f) % 1f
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
                drawLine(ink.copy(alpha = 0.10f + 0.04f * cos(phase.value * 2f * PI.toFloat() + index)),
                    Offset(center.x - 70.dp.toPx() + inset, y), Offset(center.x + 70.dp.toPx() - inset, y),
                    4.dp.toPx(), StrokeCap.Round)
            }
        }
        repeat(3) { index ->
            val target = index == 2
            val youtube = index == 1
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
                    applyAccountTileMotion(phase.value, index)
                }.clip(FolioShape(28.dp)).background(paper)
                    .background(ink.copy(alpha = 0.045f)).border(1.dp, ink.copy(alpha = 0.25f), FolioShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(when {
                        target -> R.drawable.ic_logo
                        youtube -> R.drawable.youtube_music_logo
                        else -> R.drawable.spotify_logo
                    }),
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(if (target) 58.dp else 44.dp),
                )
            }
        }
    }
}

/** One gesture per composition; motion pauses when the screen is no longer visible. */
@Composable
internal fun NavigationMotionIllustration(demo: NavigationDemo) {
    val phase = rememberNavigationIllustrationPhase(demo)
    val description = stringResource(when (demo) {
        NavigationDemo.Account -> R.string.experience_diagram_account
        NavigationDemo.Back -> R.string.experience_diagram_back
        NavigationDemo.Settings -> R.string.experience_diagram_settings
    })
    Box(
        Modifier.fillMaxSize().clipToBounds()
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        when (demo) {
            NavigationDemo.Account -> IdentityMotion(phase)
            else -> SharedGestureCutaway(demo, phase.value)
        }
    }
}
