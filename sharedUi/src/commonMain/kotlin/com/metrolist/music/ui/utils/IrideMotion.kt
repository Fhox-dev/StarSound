package com.metrolist.music.ui.utils

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/** Shared animation tokens used by Iride's Android and multiplatform UI. */
object IrideMotion {
    /** Entrances: fast start, long soft landing. The house easing. */
    val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** Movement of something already on screen (height, scroll, container resize). */
    val EaseOutQuart = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

    const val Quick = 160
    const val Short = 240
    const val Medium = 300
    const val Long = 420
    const val PageEntrance = 520
    const val Fullscreen = 520
    const val ProgressInteraction = 120
    const val ProgressPlayback = 120

    /** Gap between siblings in a cascade. Short enough to read as one gesture, not a queue. */
    const val StaggerStep = 40

    /** Physical entrance shared by complete Folio sections, including their heading. */
    const val SectionArtworkBudgetMillis = 400L
    const val SectionEntranceStiffness = 650f
    const val SectionEntranceTilt = -18f
    const val SectionEntranceDepthScale = 0.08f
    const val SectionCameraDistanceFactor = 2.5f

    /** Press feedback for cards and rows. */
    val PressSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh,
    )

    /** Shared placement animation for headers and shelves. */
    val PlacementSpec = tween<IntOffset>(Medium, easing = EaseOutQuart)
}
