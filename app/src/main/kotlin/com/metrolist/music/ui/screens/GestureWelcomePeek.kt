package com.metrolist.music.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.metrolist.music.R
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.exp

/** A local preview of the real page; it never changes the navigation stack or its backdrop. */
@Composable
internal fun GestureWelcomePeek(content: @Composable () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val visible = LocalExperienceVisible.current
    val scope = rememberCoroutineScope()
    val recovery = remember { Animatable(1f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var amount by remember { mutableFloatStateOf(0f) }
    var verticalTravel by remember { mutableFloatStateOf(0f) }
    var direction by remember { mutableFloatStateOf(1f) }

    fun settle() {
        settling = scope.launch {
            recovery.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 450f))
        }
    }

    PredictiveBackHandler(enabled = visible) { events ->
        settling?.cancel()
        recovery.stop()
        // Retain a partially recovered preview when another swipe begins immediately.
        val initialAmount = amount * recovery.value
        recovery.snapTo(1f)
        amount = initialAmount
        verticalTravel = 0f
        var firstY: Float? = null
        try {
            events.collect { event ->
                if (firstY == null) firstY = event.touchY
                direction = if (event.swipeEdge == 0) 1f else -1f
                val pull = (1f - exp(-3f * event.progress.coerceIn(0f, 1f))) * 0.35f
                amount = initialAmount + (0.35f - initialAmount) * (pull / 0.35f)
                verticalTravel = (event.touchY - firstY) * 0.45f
            }
            // Non-predictive Android back callbacks still get a readable, contained response.
            if (amount < 0.12f) amount = 0.24f
            settle()
        } catch (cancelled: CancellationException) {
            settle()
            throw cancelled
        }
    }

    SharedGestureWelcomePeek(
        message = androidx.compose.ui.res.stringResource(R.string.experience_gesture_easter_egg),
        reducedMotion = reducedMotion,
        amount = amount,
        recovery = recovery.value,
        verticalTravel = verticalTravel,
        direction = direction,
        content = content,
    )
}
