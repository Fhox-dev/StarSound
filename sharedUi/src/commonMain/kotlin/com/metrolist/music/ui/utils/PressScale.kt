package com.metrolist.music.ui.utils

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Shrinks slightly while held, using the motion preference supplied by the platform host. */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    if (LocalReducedMotion.current) return this
    var pressed by remember(interactionSource) { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        var release: Job? = null
        var start: kotlin.time.TimeMark? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    release?.cancel()
                    start = kotlin.time.TimeSource.Monotonic.markNow()
                    pressed = true
                }
                is PressInteraction.Release -> {
                    val elapsed = start?.elapsedNow()?.inWholeMilliseconds ?: 0L
                    release = launch {
                        // A tap can begin and end in the same frame.
                        delay((72L - elapsed).coerceAtLeast(0L))
                        pressed = false
                    }
                }
                is PressInteraction.Cancel -> {
                    release?.cancel()
                    pressed = false
                }
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) spring(dampingRatio = 0.96f, stiffness = 1050f) else IrideMotion.PressSpring,
        label = "irideTapScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
