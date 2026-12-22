package com.metrolist.music.ui.component

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal val LocalDetailMotion = staticCompositionLocalOf<DetailMotion?> { null }

internal class EntranceSlot(val top: Float, val start: Float) {
    var delayMs = 0
}

/** Only siblings ready on the same frame share a stagger. Off-screen rows never reserve time. */
internal class DetailMotion(val reduced: Boolean, val simplified: Boolean) {
    private var pending = mutableListOf<EntranceSlot>()

    suspend fun delayFor(slot: EntranceSlot): Int {
        val batch = pending
        batch.add(slot)
        try {
            withFrameNanos { }
            if (pending === batch) {
                pending = mutableListOf()
                batch.sortWith(compareBy(EntranceSlot::top, EntranceSlot::start))
                batch.forEachIndexed { index, item ->
                    item.delayMs = IrideEntrance.delayMs(index, batch.size)
                }
            }
            return slot.delayMs
        } finally {
            if (pending === batch) batch.remove(slot)
        }
    }
}

@Composable
internal fun rememberDetailMotion(effect: FolioEffect = FolioEffect.DetailOpening): DetailMotion {
    val simplified by rememberSimplifiedFolioEffect(effect)
    val reduced = rememberReducedMotion()
    return remember(reduced, simplified) { DetailMotion(reduced, simplified) }
}

/** The shared artwork flight already moves the cover, including on the way back. */
@Composable
internal fun Modifier.detailCoverEntrance(): Modifier {
    val expanding = LocalCollectionExpansionProgress.current != null
    return if (remember { expanding }) this else detailItemEntrance(EntrancePart.Card)
}

/** Scoped to the lazy item's saved state. A new navigation entry gets its own reveal. */
@PublishedApi
@Composable
internal fun Modifier.detailItemEntrance(part: EntrancePart = EntrancePart.Track): Modifier {
    val home = LocalHomeEntrance.current?.welcome
    val motion = LocalDetailMotion.current ?: home?.itemMotion ?: return this
    return visibleItemEntrance(part, motion, home)
}

// Only the first 16% follows the item while it is still behind the dock. Holding still there
// must never consume the timed entrance. Short track rows need less lead than artwork.
internal fun dockPreview(top: Float, edge: Float, height: Float, maxLead: Float): Float {
    val lead = minOf(height * 0.25f, maxLead)
    if (lead <= 0f || top < edge) return 0f
    return 0.16f * (1f - (top - edge) / lead).coerceIn(0f, 1f)
}

@Composable
internal fun Modifier.visibleItemEntrance(
    part: EntrancePart,
    motion: DetailMotion,
    welcome: TabWelcome? = null,
    startMs: Float? = null,
): Modifier {
    if (motion.reduced) return this
    val scrolling = LocalIridePageScrolling.current ?: return this
    val shown = rememberSaveable { mutableStateOf(false) }
    val progress = remember { if (shown.value) null else Animatable(0f) } ?: return this
    val finished by remember(progress) { derivedStateOf { progress.value >= 1f } }
    if (finished) return this

    val view = LocalView.current
    val density = LocalDensity.current
    val inset = LocalPlayerAwareWindowInsets.current.getBottom(density)
    val lead = with(density) { 20.dp.toPx() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val expansion = LocalIrideExpansionContentMotion.current
    val transition = LocalAnimatedVisibilityScope.current?.transition
    var slot by remember { mutableStateOf<EntranceSlot?>(null) }
    var compact by remember { mutableStateOf(false) }
    var preview by remember { mutableFloatStateOf(0f) }
    // Interrupt a pending cascade on the first drag. Stopping the drag must not restart it.
    val moving = compact || scrolling.value
    LaunchedEffect(slot, motion, moving) {
        val visible = slot ?: return@LaunchedEffect
        shown.value = true
        compact = moving
        if (welcome?.play == false && !compact) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        // A warm cache must not spend the entire entrance behind the opening artwork.
        if (welcome == null && !compact && (expansion != null || transition != null)) {
            withTimeoutOrNull(if (expansion == null) 160L else 450L) {
                snapshotFlow {
                    if (expansion != null) expansion.fraction >= 0.92f
                    else transition?.currentState != EnterExitState.PreEnter
                }.first { it }
            }
        }
        val opening = welcome != null && !welcome.finished.value
        val delay = when {
            compact -> 0
            opening && startMs != null -> (startMs - welcome.elapsed.value).toInt().coerceAtLeast(0)
            else -> motion.delayFor(visible)
        }
        progress.animateTo(
            1f,
            tween(
                durationMillis = when {
                    compact -> IrideEntrance.scrollMs
                    opening -> IrideMotion.PageEntrance
                    else -> IrideEntrance.itemMs
                },
                delayMillis = if (motion.simplified) delay / 2 else delay,
                easing = IrideEntrance.easing,
            ),
        )
    }

    return onGloballyPositioned { coordinates ->
        if (slot != null) return@onGloballyPositioned
        val bounds = coordinates.boundsInWindow()
        if (bounds.isEmpty || bounds.bottom <= 0f) return@onGloballyPositioned
        val edge = (view.height - inset).toFloat()
        if (bounds.top >= edge) {
            preview = dockPreview(bounds.top, edge, coordinates.size.height.toFloat(), lead)
            return@onGloballyPositioned
        }
        compact = scrolling.value || preview > 0f || bounds.width < coordinates.size.width * 0.35f
        slot = EntranceSlot(bounds.top, direction * bounds.center.x)
    }.graphicsLayer {
        val fraction = if (welcome?.play == false && !compact && !scrolling.value) 1f
            else preview + (1f - preview) * progress.value
        irideEntrance(part, fraction, direction, compact = compact || preview > 0f, fadeOnly = motion.simplified)
    }
}
