package com.metrolist.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal val IrideMiniPlayerControlGlyphSize = 18.dp

private fun DrawScope.miniPlayerGlyphStroke() =
    Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
internal fun IrideMiniPlayerStarVisual(
    isFavorite: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val star = remember { Path() }
    Canvas(modifier.requiredSize(IrideMiniPlayerControlGlyphSize)) {
        val side = size.minDimension
        star.reset()
        repeat(10) { point ->
            val angle = -PI / 2 + point * PI / 5
            val radius = if (point % 2 == 0) .40f else .185f
            val x = (.5f + radius * cos(angle).toFloat()) * side
            val y = (.538f + radius * sin(angle).toFloat()) * side
            if (point == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        if (isFavorite) drawPath(star, tint, style = Fill)
        drawPath(star, tint, style = miniPlayerGlyphStroke())
    }
}

/**
 * Morphing play/pause and rolling skip glyph adapted from OpenTune's GPL-3.0 player controls.
 * Source: https://github.com/justshivv/Opentune/blob/8d9c283efc4bbde4b4b3132d08a755b978689901/app/src/main/java/com/opentune/ui/player/PlayerButtons.kt
 */
@Composable
internal fun IridePlayPauseVisual(
    isPlaying: Boolean,
    size: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    miniPlayer: Boolean = false,
) {
    Box(
        modifier.requiredSize(size),
        contentAlignment = Alignment.Center,
    ) {
        IrideMorphingPlayPauseGlyph(
            playing = isPlaying,
            color = tint,
            animate = animate,
            miniPlayer = miniPlayer,
            modifier = Modifier.requiredSize(if (miniPlayer) size else size * 0.62f),
        )
    }
}

@Composable
internal fun IrideAnimatedSkipVisual(
    forward: Boolean,
    rolls: Int,
    animate: Boolean,
    size: Dp,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    miniPlayer: Boolean = false,
) {
    val roll = remember { Animatable(1f) }
    val lean = remember { Animatable(0f) }
    val direction = if (forward) 1f else -1f
    LaunchedEffect(rolls, animate) {
        if (rolls == 0) return@LaunchedEffect
        if (!animate) {
            roll.snapTo(1f)
            lean.snapTo(0f)
            return@LaunchedEffect
        }
        roll.snapTo(0f)
        lean.snapTo(1f)
        launch { lean.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 260f)) }
        roll.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Box(
        modifier
            .requiredSize(size)
            .graphicsLayer {
                // Composite the overlapping arrows before applying the disabled opacity.
                alpha = tint.alpha
                rotationZ = direction * (2f * lean.value)
                translationX = direction * (1.dp.toPx() * lean.value)
            }
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        IrideRollingSkipGlyph(
            forward = forward,
            progress = { roll.value },
            color = tint.copy(alpha = 1f),
            miniPlayer = miniPlayer,
            modifier = Modifier.requiredSize(if (miniPlayer) size else size * 0.78f),
        )
    }
}

@Composable
private fun IrideMorphingPlayPauseGlyph(
    playing: Boolean,
    color: Color,
    animate: Boolean,
    miniPlayer: Boolean,
    modifier: Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = if (animate) spring(dampingRatio = 0.62f, stiffness = 420f) else snap(),
        label = "iridePlayPauseGlyph",
    )
    val shapes = if (miniPlayer) MINI_PLAYER_PLAY_TO_PAUSE else PLAY_TO_PAUSE
    val paths = remember(shapes) { List(shapes.size) { Path() } }
    Canvas(modifier) {
        val t = progress.coerceIn(0f, 1f)
        val overshoot = 1f + 0.6f * abs(progress - t)
        val glyphScale = if (miniPlayer) 1f else (1f - 0.07f * sin(PI.toFloat() * t)) * overshoot
        val side = size.minDimension
        scale(glyphScale, glyphScale) {
            shapes.forEachIndexed { index, (from, to) ->
                val path = paths[index]
                path.reset()
                for (i in 0 until 4) {
                    val x = (from[2 * i] + (to[2 * i] - from[2 * i]) * t) * side
                    val y = (from[2 * i + 1] + (to[2 * i + 1] - from[2 * i + 1]) * t) * side
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                if (!miniPlayer) {
                    drawPath(path, color, style = Fill)
                    drawPath(path, color, style = Stroke(width = side * .09f, join = StrokeJoin.Round))
                }
            }
            if (miniPlayer) {
                paths.forEach { drawPath(it, color, style = Fill) }
                drawPath(
                    Path.combine(PathOperation.Union, paths[0], paths[1]),
                    color,
                    style = miniPlayerGlyphStroke(),
                )
            }
        }
    }
}

@Composable
private fun IrideRollingSkipGlyph(
    forward: Boolean,
    progress: () -> Float,
    color: Color,
    miniPlayer: Boolean,
    modifier: Modifier,
) {
    val path = remember { Path() }
    Canvas(modifier) {
        val fraction = progress()
        scale(if (forward) 1f else -1f, 1f) {
            val nudge = sin(PI.toFloat() * fraction) * size.minDimension * 0.06f
            translate(left = nudge) { drawRollingArrows(path, fraction, color, miniPlayer) }
        }
    }
}

private fun DrawScope.drawRollingArrows(path: Path, progress: Float, color: Color, miniPlayer: Boolean) {
    val side = size.minDimension
    val headWidth = 0.42f * side
    val headHeight = (if (miniPlayer) .74f else .6f) * side
    val pitch = if (miniPlayer) .32f * side else headWidth
    val centerY = size.height / 2f
    val start = (size.width - headWidth - pitch) / 2f
    val shift = progress * pitch
    val stroke = if (miniPlayer) miniPlayerGlyphStroke() else Stroke(width = side * .06f, join = StrokeJoin.Round)

    fun arrow(left: Float, scale: Float, alpha: Float) {
        if (scale <= 0.01f || alpha <= 0.01f) return
        val width = headWidth * scale
        val height = headHeight * scale
        path.apply {
            reset()
            moveTo(left, centerY - height / 2f)
            lineTo(left + width, centerY)
            lineTo(left, centerY + height / 2f)
            close()
        }
        val ink = color.copy(alpha = color.alpha * alpha)
        drawPath(path, ink, style = Fill)
        drawPath(path, ink, style = stroke)
    }

    arrow(start, progress, progress)
    arrow(start + shift, 1f, 1f)
    arrow(start + pitch + shift, 1f - progress, 1f - progress)
}

private val PLAY_TO_PAUSE = listOf(
    floatArrayOf(0.20f, 0.13f, 0.53f, 0.315f, 0.53f, 0.685f, 0.20f, 0.87f) to
        floatArrayOf(0.21f, 0.14f, 0.39f, 0.14f, 0.39f, 0.86f, 0.21f, 0.86f),
    floatArrayOf(0.53f, 0.315f, 0.86f, 0.5f, 0.86f, 0.5f, 0.53f, 0.685f) to
        floatArrayOf(0.61f, 0.14f, 0.79f, 0.14f, 0.79f, 0.86f, 0.61f, 0.86f),
)

private val MINI_PLAYER_PLAY_TO_PAUSE = listOf(
    floatArrayOf(.13f, .13f, .5f, .315f, .5f, .685f, .13f, .87f) to
        floatArrayOf(.15f, .13f, .35f, .13f, .35f, .87f, .15f, .87f),
    floatArrayOf(.5f, .315f, .87f, .5f, .87f, .5f, .5f, .685f) to
        floatArrayOf(.65f, .13f, .85f, .13f, .85f, .87f, .65f, .87f),
)
