package com.metrolist.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

const val OnboardingWelcomeSceneMillis = 4000
private const val WelcomeBlackHoldMillis = 100

val OnboardingWelcomeEaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

@Composable
fun rememberWelcomeEntrance(reducedMotion: Boolean, startsOnWelcome: Boolean): Animatable<Float, *> {
    var hasPlayed by rememberSaveable { mutableStateOf(false) }
    val entrance = remember { Animatable(if (reducedMotion || !startsOnWelcome || hasPlayed) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            hasPlayed = true
            entrance.snapTo(1f)
        } else if (!hasPlayed && entrance.value < 1f) {
            hasPlayed = true
            delay(WelcomeBlackHoldMillis.toLong())
            entrance.animateTo(1f, tween(OnboardingWelcomeSceneMillis - WelcomeBlackHoldMillis, easing = LinearEasing))
        }
    }
    return entrance
}

fun Modifier.welcomeEntrance(
    phase: Animatable<Float, *>,
    start: Float,
    end: Float,
    tilt: Float = 0f,
    floatPhase: Animatable<Float, *>? = null,
    floatIndex: Int = 0,
) = graphicsLayer {
    val progress = OnboardingWelcomeEaseInOut.transform(((phase.value - start) / (end - start)).coerceIn(0f, 1f))
    val depth = 1f - progress
    alpha = progress
    translationY = depth * 22.dp.toPx()
    rotationZ = tilt * (1f + depth)
    rotationX = 22f * depth
    cameraDistance = 16.dp.toPx()
    scaleX = 0.24f + 0.76f * progress
    scaleY = scaleX
    if (floatPhase != null) applyAccountTileMotion(floatPhase.value, floatIndex, (1f - 5f * depth).coerceAtLeast(0f))
}
