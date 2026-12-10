package com.metrolist.music.ui.component

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Stable
internal class IrideFolioBackGestureState {
    var pull by mutableStateOf<IrideFolioBackPull?>(null)
    var bounds by mutableStateOf(Rect.Zero)
    var recovery: Job? = null
}

internal data class IrideFolioBackPull(
    val touchY: Float,
    val direction: Float,
    val progress: Float,
)

@Composable
internal fun rememberIrideFolioBackGestureState(): IrideFolioBackGestureState = remember {
    IrideFolioBackGestureState()
}

@Composable
internal fun IrideFolioBackGestureHandler(
    state: IrideFolioBackGestureState,
    enabled: Boolean,
    onBack: () -> Unit,
    simplifyInLowPowerMode: Boolean = true,
) {
    val lightweightMode = simplifyInLowPowerMode && rememberSimplifiedFolioEffect(FolioEffect.BackGesture).value
    val reducedMotion = rememberReducedMotion()
    val animatePull = !lightweightMode && !reducedMotion
    val scope = rememberCoroutineScope()
    val latestOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(enabled, state) {
        if (!enabled) {
            state.recovery?.cancel()
            state.recovery = null
            state.pull = null
        }
    }

    PredictiveBackHandler(enabled = enabled) { events ->
        state.recovery?.cancel()
        state.recovery = null
        state.pull = null
        var origin: IrideFolioBackPull? = null
        try {
            events.collect { event ->
                if (!animatePull) return@collect
                val direction = when (event.swipeEdge) {
                    BackEventCompat.EDGE_LEFT -> 1f
                    BackEventCompat.EDGE_RIGHT -> -1f
                    else -> 0f
                }
                if (direction == 0f) return@collect
                val pull = origin ?: IrideFolioBackPull(
                    touchY = event.touchY,
                    direction = direction,
                    progress = 0f,
                ).also { origin = it }
                state.pull = pull.copy(progress = event.progress.coerceIn(0f, 1f))
            }
        } catch (cancelled: CancellationException) {
            val pull = state.pull
            if (pull != null) {
                state.recovery = scope.launch {
                    animate(
                        initialValue = pull.progress,
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 350f),
                    ) { value, _ ->
                        state.pull = pull.copy(progress = value.coerceAtLeast(0f))
                    }
                    state.pull = null
                }
            }
            throw cancelled
        }
        state.pull = state.pull?.copy(progress = 1f)
        latestOnBack()
    }
}

internal fun Modifier.irideFolioBackMotion(state: IrideFolioBackGestureState): Modifier =
    onGloballyPositioned { coordinates ->
        val visible = coordinates.boundsInWindow()
        val screenOffset = coordinates.positionOnScreen().y - coordinates.positionInWindow().y
        state.bounds = Rect(0f, visible.top + screenOffset, 0f, visible.bottom + screenOffset)
    }.graphicsLayer {
        val pull = state.pull
        translationX = if (pull == null) {
            0f
        } else {
            irideFolioBackTranslationX(
                touchY = pull.touchY,
                boundsTop = state.bounds.top,
                boundsBottom = state.bounds.bottom,
                direction = pull.direction,
                progress = pull.progress,
                travelPx = IrideFolio.BackGestureTravel.toPx(),
                influenceDistancePx = IrideFolio.BackGestureInfluenceDistance.toPx(),
            )
        }
    }

internal fun irideFolioBackTranslationX(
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
