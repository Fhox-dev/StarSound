package com.metrolist.music.ui.screens.search

import android.os.Build
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.IrideFolioContextMotionSpec
import com.metrolist.music.ui.component.irideFolioBackTranslationX

internal data class SearchBackPull(
    val revision: Int,
    val fromEditor: Boolean,
    val touchY: Float,
    val direction: Float,
    val progress: Float,
    val exitProgress: Float = 0f,
) {
    val travelProgress: Float get() = lerp(progress, SearchBackExitTravel, exitProgress)
}

internal val LocalSearchResultBackPull = compositionLocalOf<State<SearchBackPull?>?> { null }

internal val SearchBackTravel = IrideFolio.BackGestureTravel
internal const val SearchBackExitTravel = 1.35f
internal val SearchBackRowOverscan = SearchBackTravel * SearchBackExitTravel

/** Measure the neighboring covers beyond both edges and preserve the resting content alignment. */
internal fun Modifier.searchBackRowOverscan(): Modifier = layout { measurable, constraints ->
    val overscan = SearchBackRowOverscan.roundToPx()
    val width = constraints.maxWidth + 2 * overscan
    val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, row.height) { row.place(-overscan, 0) }
}

internal fun searchBackBlur(drag: Float, exit: Float = 0f): Float {
    val lateDrag = ((drag - 0.76f) / 0.24f).coerceIn(0f, 1f)
    val lateExit = ((exit - 0.42f) / 0.58f).coerceIn(0f, 1f)
    val focus = (1f - lateDrag * lateDrag) * (1f - lateExit * lateExit)
    return IrideFolioContextMotionSpec.panelBlurProgress(focus)
}

/** The open editor owns Back so the IME cannot finish the gesture before the scene sees it. */
@Composable
internal fun SearchEditorPredictiveBack(
    enabled: Boolean,
    revision: Int,
    onStart: () -> Unit,
    onProgress: (Float, Int, Float) -> Unit,
    onCancel: () -> Unit,
    onCommit: () -> Unit,
) {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val view = LocalView.current
    val start by rememberUpdatedState(onStart)
    val sample by rememberUpdatedState(onProgress)
    val cancel by rememberUpdatedState(onCancel)
    val commit by rememberUpdatedState(onCommit)
    LifecycleResumeEffect(view, revision) {
        val dispatcher = view.findOnBackInvokedDispatcher()
        var gestureInProgress = false
        val callback = object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) {
                gestureInProgress = true
                start()
                onBackProgressed(backEvent)
            }

            override fun onBackProgressed(backEvent: BackEvent) {
                if (gestureInProgress) sample(backEvent.touchY, backEvent.swipeEdge, backEvent.progress)
            }

            override fun onBackCancelled() {
                if (!gestureInProgress) return
                gestureInProgress = false
                cancel()
            }

            override fun onBackInvoked() {
                gestureInProgress = false
                commit()
            }
        }
        dispatcher?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
        onPauseOrDispose {
            dispatcher?.unregisterOnBackInvokedCallback(callback)
            if (gestureInProgress) {
                gestureInProgress = false
                cancel()
            }
        }
    }
}

@Composable
internal fun searchResultBackPullModifier(travelScale: Float = 1f): Modifier {
    val pullState = LocalSearchResultBackPull.current ?: return Modifier
    var bounds by remember { mutableStateOf(Rect.Zero) }
    return Modifier
        .onGloballyPositioned { coordinates ->
            val visible = coordinates.boundsInWindow()
            val windowY = coordinates.positionOnScreen().y - coordinates.positionInWindow().y
            bounds = Rect(0f, visible.top + windowY, 0f, visible.bottom + windowY)
        }
        .graphicsLayer {
            val pull = pullState.value
            translationX = if (pull == null) {
                0f
            } else {
                irideFolioBackTranslationX(
                    touchY = pull.touchY,
                    boundsTop = bounds.top,
                    boundsBottom = bounds.bottom,
                    direction = pull.direction,
                    progress = pull.travelProgress,
                    travelPx = SearchBackTravel.toPx(),
                    influenceDistancePx = IrideFolio.BackGestureInfluenceDistance.toPx(),
                    travelScale = travelScale,
                )
            }
        }
}
