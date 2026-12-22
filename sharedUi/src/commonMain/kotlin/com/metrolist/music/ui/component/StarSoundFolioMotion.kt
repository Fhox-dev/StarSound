package com.metrolist.music.ui.component

import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

data class FolioContextFrame(val pressure: Float = 0f, val reveal: Float = 0f)

val StarSoundFolioContextFrameConverter = TwoWayConverter<FolioContextFrame, AnimationVector2D>(
    convertToVector = { AnimationVector2D(it.pressure, it.reveal) },
    convertFromVector = { FolioContextFrame(it.v1, it.v2) },
)

object StarSoundFolioContextMotionSpec {
    const val SourceCompression = 0.06f
    const val PanelInitialScale = 0.94f
    val PanelBlurRadius = 14.dp
    val PanelMaximumTravel = 8.dp
    val AnticipationEasing = CubicBezierEasing(0.35f, 0f, 0.65f, 1f)
    val OpenSpring = spring(
        dampingRatio = 0.84f,
        stiffness = 460f,
        visibilityThreshold = FolioContextFrame(0.001f, 0.001f),
    )
    val ReturnSpring = spring(
        dampingRatio = 1f,
        stiffness = 900f,
        visibilityThreshold = FolioContextFrame(0.001f, 0.001f),
    )

    fun panelBlurProgress(reveal: Float): Float {
        val focus = reveal.coerceIn(0f, 1f)
        return 1f - focus * focus
    }

    fun panelOpacity(reveal: Float): Float {
        val dispersion = 1f - reveal.coerceIn(0f, 1f)
        val fade = ((dispersion - 0.4f) / 0.6f).coerceIn(0f, 1f)
        return 1f - fade * fade * (3f - 2f * fade)
    }

    val CloseTween = tween<FolioContextFrame>(
        durationMillis = 300,
        easing = CubicBezierEasing(0.2f, 0f, 0.2f, 1f),
    )
    val LightweightTween = tween<FolioContextFrame>(
        durationMillis = 140,
        easing = CubicBezierEasing(0.2f, 0f, 0.2f, 1f),
    )
}

fun starSoundFolioBackTranslationX(
    touchY: Float,
    boundsTop: Float,
    boundsBottom: Float,
    direction: Float,
    progress: Float,
    travelPx: Float,
    influenceDistancePx: Float,
    travelScale: Float = 1f,
): Float {
    val distance = maxOf(boundsTop - touchY, touchY - boundsBottom, 0f)
    val influence = 1f / (1f + distance / influenceDistancePx.coerceAtLeast(1f))
    return direction * travelPx * travelScale * progress * influence
}
