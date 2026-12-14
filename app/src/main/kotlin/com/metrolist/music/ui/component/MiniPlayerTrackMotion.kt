package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.constants.SwipeSensitivityKey
import com.metrolist.music.constants.SwipeThumbnailKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt

@Stable
internal class MiniPlayerTrackMotion {
    var offsetDp by mutableFloatStateOf(0f)
    var preview by mutableIntStateOf(0)
    var armed by mutableStateOf(false)
    var pending by mutableIntStateOf(0)
    var rolls by mutableIntStateOf(0)

    fun resetDrag() {
        offsetDp = 0f
        preview = 0
        armed = false
    }

    fun request(step: Int, connection: PlayerConnection) {
        pending = step
        if (step > 0) connection.seekToNext() else connection.seekToPreviousAlways()
    }
}

@Composable
internal fun rememberTrackMotion(id: String): MiniPlayerTrackMotion {
    val motion = remember { MiniPlayerTrackMotion() }
    var previousId by remember { mutableStateOf(id) }
    // A skip may be asynchronous (fade, cast). Only confirm when metadata changes.
    LaunchedEffect(id) {
        if (previousId != id) {
            previousId = id
            if (motion.pending > 0) motion.rolls++
            motion.pending = 0
            motion.resetDrag()
        }
    }
    LaunchedEffect(motion.pending) {
        if (motion.pending != 0) {
            delay(1500)
            motion.pending = 0
        }
    }
    return motion
}

@Composable
internal fun Modifier.trackSwipe(
    motion: MiniPlayerTrackMotion,
    id: String,
    connection: PlayerConnection,
    enabled: Boolean,
): Modifier {
    val swipeEnabled by rememberPreference(SwipeThumbnailKey, true)
    val sensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val reduced = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    if (!enabled || !swipeEnabled || id.isBlank()) return this
    return pointerInput(motion, connection, id, sign, sensitivity, reduced) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var travel = Offset.Zero
            var horizontal = false
            var ticked = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    travel += change.positionChange()
                    if (!horizontal) {
                        if (!change.pressed) break
                        if (travel.getDistance() <= viewConfiguration.touchSlop) continue
                        // Leave vertical movement to BottomSheet, even on a diagonal start.
                        if (abs(travel.y) >= abs(travel.x)) break
                        horizontal = true
                    }
                    change.consume()
                    val distance = sign * travel.x / density
                    val hasPrevious = connection.player.hasPreviousMediaItem()
                    val hasNext = connection.canSkipNext.value && connection.player.hasNextMediaItem()
                    val target = dockTrackStep(distance, sensitivity, hasPrevious, hasNext)
                    if (!change.pressed) {
                        if (target != 0 && connection.mediaMetadata.value?.id == id) {
                            motion.request(target, connection)
                        }
                        break
                    }
                    val available = when {
                        distance < 0f && hasNext -> 1
                        distance > 0f && hasPrevious -> -1
                        else -> 0
                    }
                    if (!reduced) {
                        val limit = if (available != 0) 42f else 7f
                        val scaled = distance * if (available != 0) 0.68f else 0.24f
                        motion.offsetDp = sign * scaled / sqrt(1f + scaled * scaled / (limit * limit))
                    }
                    motion.preview = available
                    motion.armed = target != 0
                    if (!ticked && motion.armed && !reduced) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        ticked = true
                    }
                }
            } finally {
                motion.resetDrag()
            }
        }
    }
}

@Composable
internal fun TrackContent(
    metadata: MediaMetadata,
    animate: Boolean,
    modifier: Modifier,
    textMotion: MiniPlayerTrackMotion? = null,
    content: @Composable (MediaMetadata) -> Unit,
) {
    if (!animate || rememberReducedMotion()) {
        Box(modifier) { content(metadata) }
        return
    }
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    // Capture direction before the skip request is cleared. Artwork only crossfades.
    val direction = remember(metadata.id, sign) { sign * (textMotion?.pending ?: 0) }
    AnimatedContent(
        targetState = metadata,
        contentKey = { it.id },
        modifier = modifier,
        transitionSpec = {
            if (direction == 0) {
                (fadeIn(tween(145)) togetherWith fadeOut(tween(100))).using(null)
            } else {
                val enter = fadeIn(tween(190)) + slideInHorizontally(tween(220)) { direction * it / 5 }
                val exit = fadeOut(tween(125)) + slideOutHorizontally(tween(170)) { -direction * it / 5 }
                (enter togetherWith exit).using(null)
            }
        },
        label = "miniPlayerTrack",
    ) { track ->
        if (textMotion == null) {
            content(track)
        } else {
            val outgoing = track.id != metadata.id
            val target = if (outgoing) -direction * 35f else textMotion.offsetDp
            val offset by animateFloatAsState(
                target,
                if (!outgoing && target != 0f) snap() else spring(dampingRatio = 0.91f, stiffness = 610f),
                label = "miniPlayerTextTravel",
            )
            Box(Modifier.graphicsLayer { translationX = offset.dp.toPx() }) { content(track) }
        }
    }
}

// Include both existing gaps in the stationary text viewport. Glyphs fade through
// the gaps before reaching the artwork or controls. At rest all text is opaque.
internal fun Modifier.trackTextEdges(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val edge = (IrideMiniPlayerInfoSpacing.toPx() / size.width.coerceAtLeast(1f)).coerceAtMost(0.49f)
            val mask = Brush.horizontalGradient(
                0f to Color.Transparent,
                edge to Color.Black,
                1f - edge to Color.Black,
                1f to Color.Transparent,
            )
            onDrawWithContent {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
        }
        .padding(horizontal = IrideMiniPlayerInfoSpacing)
