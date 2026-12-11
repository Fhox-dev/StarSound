package com.metrolist.music.ui.screens

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.exp

// Shared by the album screen and onboarding welcome scene to keep the vinyl motion consistent.
const val AlbumDiscPeekFraction = 0.30f
const val AlbumCoverShiftFraction = 0.12f
const val AlbumDiscDegreesPerSecond = 100f
const val AlbumDiscRevealMs = 900

fun angleOfTouch(position: Offset, center: Offset): Float {
    val dx = position.x - center.x
    val dy = position.y - center.y
    return (atan2(dy, dx).toDouble() * 180.0 / PI).toFloat()
}

/** Platform-independent scratch math; Android still supplies touch and audio-engine events. */
object AlbumDiscScratchPolicy {
    const val MsPerRevolution = 3600L
    const val FrictionPerSecond = 3.2f
    const val CoastSettleEpsilon = 0.02
    const val MaxScratchVelocity = 12.0
    const val HoldTimeoutMs = 70L

    fun shortestAngleDelta(lastAngle: Float, currentAngle: Float): Float {
        var delta = currentAngle - lastAngle
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    fun scratchVelocity(deltaDegrees: Float, deltaMs: Long): Double =
        (((deltaDegrees / 360f * MsPerRevolution) / deltaMs).toDouble())
            .coerceIn(-MaxScratchVelocity, MaxScratchVelocity)

    fun smoothVelocity(previous: Double, instantaneous: Double): Double =
        previous + (instantaneous - previous) * 0.35

    fun isCoasting(velocity: Double): Boolean =
        kotlin.math.abs(velocity - 1.0) > CoastSettleEpsilon

    fun coastVelocity(velocity: Double, deltaSeconds: Double): Double =
        1.0 + (velocity - 1.0) * exp(-FrictionPerSecond * deltaSeconds)

    fun coastRotationDelta(velocity: Double, deltaSeconds: Double): Float =
        (velocity * deltaSeconds * 1000.0 / MsPerRevolution * 360f).toFloat()

    fun rotationAfterDelta(rotation: Float, deltaDegrees: Float): Float =
        (rotation + deltaDegrees + 360f) % 360f
}
