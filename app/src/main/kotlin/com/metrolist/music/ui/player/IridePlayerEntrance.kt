package com.metrolist.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.IrideEntrance
import com.metrolist.music.ui.component.irideEntrance
import com.metrolist.music.ui.utils.IrideTabEntrance
import kotlinx.coroutines.flow.first

private const val PlayerWelcome = "player_opening"

// The expanded content is mounted during a drag. A cancelled drag must leave the welcome available.
@Composable
internal fun rememberPlayerOpening(
    sheetProgress: Float,
    reducedMotion: Boolean,
): PlayerOpening? {
    val first = remember { !IrideTabEntrance.wasRevealed(PlayerWelcome) }
    if (first && sheetProgress >= 1f) LaunchedEffect(Unit) {
        IrideTabEntrance.markRevealed(PlayerWelcome)
    }
    if (reducedMotion) return null
    val compact = !first
    val clock = rememberPlayerClock(if (compact) 210 else 420, sheetProgress >= .62f) ?: return null
    return remember(clock, compact) { PlayerOpening(clock, compact) }
}

internal class PlayerOpening(private val clock: State<Float>, private val compact: Boolean) {
    private fun progress(slot: Int): Float =
        IrideEntrance.progress(clock.value, slot * .10f, .70f)

    val coverScale: Float
        get() = 1f + (1f - progress(0)) * if (compact) .012f else .035f

    fun layer(slot: Int, part: EntrancePart): Modifier = Modifier.graphicsLayer {
        irideEntrance(part, progress(slot), direction = 1f, compact = compact)
        // Keep controls visible while a slow drag is still below the trigger.
        alpha = .22f + .78f * alpha
    }
}

// One short clock per panel. Playback updates, queue reorders and pagination never restart it.
@Composable
private fun rememberPlayerClock(duration: Int, ready: Boolean = true): State<Float>? {
    val clock = remember { Animatable(0f) }
    val start by rememberUpdatedState(ready)
    LaunchedEffect(clock) {
        snapshotFlow { start }.first { it }
        clock.animateTo(1f, tween(duration, easing = LinearEasing))
    }
    val finished by remember(clock) { derivedStateOf { clock.value >= 1f } }
    return if (finished) null else clock.asState()
}

@Composable
internal fun rememberPlayerRows(enabled: Boolean): State<Float>? =
    if (enabled) rememberPlayerClock(310) else null

@Composable
internal fun Modifier.playerRowEntrance(clock: State<Float>?, index: Int): Modifier {
    if (clock == null) return this
    val start = index.coerceIn(0, 5) * .08f
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    return graphicsLayer {
        irideEntrance(
            EntrancePart.Track,
            IrideEntrance.progress(clock.value, start, .60f),
            direction = direction,
            compact = true,
        )
    }
}
