package com.metrolist.music.ui.screens

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2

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
