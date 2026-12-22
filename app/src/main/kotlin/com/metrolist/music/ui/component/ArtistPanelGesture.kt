package com.metrolist.music.ui.component

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.exp

internal class IridePanelGestureMotion {
    var backActive by mutableStateOf(false)
    var backProgress by mutableFloatStateOf(0f)
    var amount by mutableFloatStateOf(0f)
    var horizontal by mutableFloatStateOf(0f)
    var verticalTravel by mutableFloatStateOf(0f)
    val recovery = Animatable(1f)

    val shrink: Float get() = (amount * recovery.value).coerceIn(0f, 0.35f)
    val progress: Float get() = if (backActive) (backProgress * recovery.value).coerceIn(0f, 1f) else 0f

    fun frame(frame: Rect): Rect {
        val residual = recovery.value.coerceIn(0f, 1f)
        return IrideExpansionMotion.gestureFrame(
            frame, shrink, horizontal * residual, verticalTravel * residual,
        )
    }
}

/** Gesture ownership is separate from rendering; panel and artwork use the same geometry. */
@Composable
internal fun rememberIridePanelGesture(
    enabled: Boolean,
    onDismiss: () -> Boolean,
): IridePanelGestureMotion {
    val motion = remember { IridePanelGestureMotion() }
    val recovery = motion.recovery
    val scope = rememberCoroutineScope()
    var recoveryJob by remember { mutableStateOf<Job?>(null) }
    val navigation = LocalIrideExpansionBackdrop.current
    val previewSourceEntryId = LocalCollectionExpansionNavigation.current?.source?.entryId
        ?: LocalArtistPortraitNavigation.current?.seed?.sourceEntryId
    suspend fun restorePanel() {
        recovery.animateTo(0f, tween(IrideExpansionMotion.OpeningDuration / 2, easing = IrideExpansionMotion.ClosingEasing))
        navigation?.endGesturePreview(motion)
        motion.backActive = false
        motion.backProgress = 0f
    }
    DisposableEffect(navigation) {
        onDispose { navigation?.endGesturePreview(motion) }
    }
    val lightweightMode by rememberSimplifiedFolioEffect(FolioEffect.DetailOpening)
    PredictiveBackHandler(enabled = enabled && !lightweightMode) { events ->
        recoveryJob?.cancel()
        try {
            recovery.stop()
            val startAmount = motion.amount * recovery.value
            val startHorizontal = motion.horizontal * recovery.value
            val startVertical = motion.verticalTravel * recovery.value
            val startBackProgress = motion.backProgress * recovery.value
            recovery.snapTo(1f)
            motion.amount = startAmount
            motion.horizontal = startHorizontal
            motion.verticalTravel = startVertical
            motion.backProgress = startBackProgress
            motion.backActive = true
            var firstY = 0f
            var started = false
            events.collect { event ->
                if (!started) {
                    firstY = event.touchY
                    started = true
                    previewSourceEntryId?.let { navigation?.show(it) }
                    navigation?.previewGesture = motion
                }
                val direction = if (event.swipeEdge == 0) 1f else -1f
                val fraction = event.progress.coerceIn(0f, 1f)
                motion.backProgress = startBackProgress + (1f - startBackProgress) * fraction
                val drag = (1f - exp(-3f * fraction)) * 0.35f
                motion.amount = startAmount * (1f - fraction) + drag
                motion.horizontal = startHorizontal * (1f - fraction) + direction * drag
                motion.verticalTravel = startVertical + (event.touchY - firstY) * 0.45f
            }
            // Navigation interpolates from this exact dragged frame to the source tile.
            // Keep the preview visible until navigation has installed the closing flight.
            if (!onDismiss()) {
                restorePanel()
            }
        } catch (cancelled: CancellationException) {
            recoveryJob = scope.launch { restorePanel() }
            throw cancelled
        }
    }
    return motion
}
