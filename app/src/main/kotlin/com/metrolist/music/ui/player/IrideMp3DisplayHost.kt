package com.metrolist.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.metrolist.music.ui.component.IrideFolioBackGestureHandler
import com.metrolist.music.ui.component.irideFolioBackMotion
import com.metrolist.music.ui.component.rememberIrideFolioBackGestureState
import com.metrolist.music.ui.component.rememberLightweightFolioMode
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Stable
internal class IrideMp3DisplayState {
    var fullscreen by mutableStateOf(false)
        private set

    var fullscreenActive by mutableStateOf(false)
        internal set

    var controlsVisible by mutableStateOf(true)
        private set

    var keepControlsVisible by mutableStateOf(false)
    internal var touching by mutableStateOf(false)
    internal var interaction by mutableIntStateOf(0)

    fun requestFullscreen(expand: Boolean) {
        if (expand) fullscreenActive = true
        fullscreen = expand
        revealControls()
    }

    fun resetFullscreen() {
        fullscreen = false
        fullscreenActive = false
    }

    fun revealControls() {
        controlsVisible = true
        interaction++
    }

    fun toggleControls() {
        controlsVisible = !controlsVisible
        interaction++
    }

    internal fun hideControls() {
        controlsVisible = false
    }
}

@Immutable
internal data class IrideMp3DisplayPresentation(val expansion: Float, val controlsOpacity: Float)

internal const val LYRICS_CONTROLS_TIMEOUT_MS = 4_000L
internal val lyricsControlsFade = tween<Float>(160, easing = CubicBezierEasing(.42f, 0f, .4f, 1f))

/** Keeps the display attached to the same Compose owner and Android window at every size. */
@Composable
internal fun IrideMp3DisplayHost(
    state: IrideMp3DisplayState,
    mediaId: String,
    inlineLeft: Dp,
    inlineTop: Dp,
    inlineWidth: Dp,
    inlineHeight: Dp,
    inlineScale: Float,
    modifier: Modifier,
    displayModifier: Modifier,
    lyricsPage: Boolean,
    allowAutoHide: Boolean,
    content: @Composable (IrideMp3DisplayPresentation) -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val lightweightMode by rememberLightweightFolioMode()
    val simplifiedMotion = reducedMotion || lightweightMode
    val expansion = remember { Animatable(0f) }
    LaunchedEffect(state.fullscreen, simplifiedMotion) {
        val target = if (state.fullscreen) 1f else 0f
        expansion.animateTo(
            target,
            tween(
                if (simplifiedMotion) 0
                else (IrideMotion.Fullscreen * abs(target - expansion.value)).roundToInt(),
                easing = IrideMotion.EaseOutQuart,
            ),
        )
        if (!state.fullscreen) {
            state.fullscreenActive = false
        }
    }
    val controlsOpacity by
        animateFloatAsState(
            if (!state.fullscreenActive || state.controlsVisible || expansion.value < 1f) 1f
            else 0f,
            when {
                simplifiedMotion -> tween(0)
                lyricsPage -> lyricsControlsFade
                else -> tween(IrideMotion.Long)
            },
            label = "mp3DisplayControls",
        )
    val accessibility = LocalAccessibilityManager.current
    val defaultTimeout = if (lyricsPage) LYRICS_CONTROLS_TIMEOUT_MS else 3_000L
    val timeout =
        accessibility?.calculateRecommendedTimeoutMillis(
            defaultTimeout,
            containsIcons = true,
            containsText = true,
            containsControls = true,
        ) ?: defaultTimeout
    LaunchedEffect(mediaId) { state.revealControls() }
    LaunchedEffect(lyricsPage, allowAutoHide) {
        if (lyricsPage && !allowAutoHide && !state.controlsVisible) state.revealControls()
    }
    LaunchedEffect(
        state.fullscreenActive,
        state.controlsVisible,
        state.touching,
        state.interaction,
        state.keepControlsVisible,
        expansion.value == 1f,
        timeout,
        allowAutoHide,
    ) {
        if (
            state.fullscreenActive &&
                expansion.value == 1f &&
                state.controlsVisible &&
                !state.touching &&
                !state.keepControlsVisible &&
                allowAutoHide
        ) {
            delay(timeout)
            state.hideControls()
        }
    }
    val backGesture = rememberIrideFolioBackGestureState()
    IrideFolioBackGestureHandler(
        state = backGesture,
        enabled = state.fullscreenActive,
        onBack = { state.requestFullscreen(false) },
    )
    Layout(
        modifier = modifier.fillMaxSize().irideFolioBackMotion(backGesture),
        content = {
            Box(
                Modifier.graphicsLayer {
                    val scale = lerp(inlineScale, 1f, expansion.value)
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }.then(displayModifier).fillMaxSize().pointerInput(state, state.fullscreenActive, lyricsPage) {
                    if (!state.fullscreenActive) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val controlsWereHidden = !state.controlsVisible
                        state.touching = true
                        var isTap = true
                        try {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }) {
                                    isTap = false
                                }
                                if (controlsWereHidden && isTap && event.changes.none { it.pressed }) {
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            state.touching = false
                        }
                        if (controlsWereHidden && isTap) state.revealControls()
                        else state.interaction++
                    }
                }
            ) {
                content(IrideMp3DisplayPresentation(expansion.value, controlsOpacity))
            }
        },
    ) { measurables, constraints ->
        val progress = expansion.value
        val width = lerp(inlineWidth.toPx(), constraints.maxWidth.toFloat(), progress)
        val height = lerp(inlineHeight.toPx(), constraints.maxHeight.toFloat(), progress)
        val display = measurables.single().measure(
            Constraints.fixed(width.roundToInt().coerceAtLeast(0), height.roundToInt().coerceAtLeast(0))
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            display.place(
                (inlineLeft.toPx() * (1f - progress)).roundToInt(),
                (inlineTop.toPx() * (1f - progress)).roundToInt(),
            )
        }
    }
}
