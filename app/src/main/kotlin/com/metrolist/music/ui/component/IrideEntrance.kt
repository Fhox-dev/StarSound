package com.metrolist.music.ui.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.utils.IrideMotion

@PublishedApi
internal enum class EntrancePart { Heading, Controls, Track, Card }

/** One motion curve for the tab clocks, shelves and collection pages. No spring or overshoot. */
internal object IrideEntrance {
    val easing = CubicBezierEasing(0.30f, 0.06f, 0.18f, 0.83f)
    const val stepMs = 48
    const val itemMs = 330
    const val scrollMs = 175

    fun progress(elapsed: Float, start: Float, duration: Float): Float =
        easing.transform(((elapsed - start) / duration).coerceIn(0f, 1f))

    // Limit the whole stagger, even on a tablet or with very small text.
    fun delayMs(index: Int, visible: Int): Int =
        minOf(index * stepMs, index * 350 / (visible - 1).coerceAtLeast(1))
}

/** A row settles against its trailing edge. Cards turn towards the viewer around their centre. */
internal fun GraphicsLayerScope.irideEntrance(
    part: EntrancePart,
    progress: Float,
    direction: Float,
    strength: Float = 1f,
    compact: Boolean = false,
    fadeOnly: Boolean = false,
) {
    val remaining = 1f - progress
    alpha = 1f - remaining * if (compact) 0.52f else 1f
    if (fadeOnly) return

    val depth = remaining * strength * if (compact) 0.48f else 1f
    when (part) {
        EntrancePart.Heading -> translationY = depth * 14.dp.toPx()
        EntrancePart.Controls -> {
            translationY = depth * 12.dp.toPx()
            scaleX = 1f - depth * 0.045f
            scaleY = scaleX
        }
        EntrancePart.Track -> {
            transformOrigin = TransformOrigin(if (direction > 0) 1f else 0f, 0.5f)
            translationY = depth * 8.dp.toPx()
            scaleX = 1f - depth * 0.085f
            scaleY = scaleX
        }
        EntrancePart.Card -> {
            transformOrigin = TransformOrigin(0.5f, 0.65f)
            cameraDistance = size.maxDimension.coerceAtLeast(1f) * IrideMotion.SectionCameraDistanceFactor
            translationY = depth * 17.dp.toPx()
            rotationY = direction * depth * -11f
            scaleX = 1f - depth * 0.13f
            scaleY = scaleX
        }
    }
}
