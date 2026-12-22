package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.flow.collectLatest

/** Supplies Iride and system reduced-motion settings to the shared animation. */
@Composable
internal fun rememberIrideBottomDockMotion(): IrideBottomDockMotion =
    rememberIrideBottomDockMotion(reducedMotion = rememberReducedMotion())

// Apply after clickable/selectable so the hit area never shrinks with the artwork.
@Composable
internal fun Modifier.dockPress(
    source: MutableInteractionSource,
    depth: Float = 0.10f,
): Modifier {
    val reduced = rememberReducedMotion()
    val scale = remember(source, reduced) { Animatable(1f) }
    LaunchedEffect(source, reduced) {
        source.interactions.collectLatest { event ->
            val down = event is PressInteraction.Press
            if (!down && event !is PressInteraction.Release && event !is PressInteraction.Cancel) {
                return@collectLatest
            }
            if (reduced) {
                scale.snapTo(if (down) 0.72f else 1f)
            } else if (down) {
                scale.animateTo(1f - depth, spring(dampingRatio = 1f, stiffness = 1450f))
            } else {
                val released = event is PressInteraction.Release
                // A short tap can deliver down/up in one frame. Preserve its initial impulse.
                val velocity = if (released && scale.value > 1f - depth * 0.35f) -depth * 40f else 0f
                scale.animateTo(
                    1f,
                    spring(dampingRatio = if (released) 0.62f else 1f, stiffness = 720f),
                    initialVelocity = velocity,
                )
            }
        }
    }
    return graphicsLayer {
        if (reduced) alpha = scale.value
        else {
            scaleX = scale.value
            scaleY = scale.value
        }
    }
}

// Both clocks outlive the collapsed row, so closing the player never replays its entrance.
internal class DockEntrance(reduced: Boolean) {
    val navigation = Animatable(if (reduced) 1f else 0f)
    val player = Animatable(if (reduced) 1f else 0f)
}

internal val LocalDockEntrance = staticCompositionLocalOf<DockEntrance?> { null }

@Composable
internal fun rememberDockEntrance(visible: Boolean, playerReady: Boolean, simplifyNavigation: Boolean): DockEntrance {
    val reduced = rememberReducedMotion()
    val entrance = remember { DockEntrance(reduced) }
    LaunchedEffect(visible, reduced, simplifyNavigation) {
        if (visible && entrance.navigation.value < 1f) {
            if (reduced || simplifyNavigation) entrance.navigation.snapTo(1f)
            else entrance.navigation.animateTo(1f, tween(310, easing = LinearEasing))
        }
    }
    LaunchedEffect(visible, playerReady, reduced) {
        if (reduced) entrance.player.snapTo(1f)
        else if (!playerReady) entrance.player.snapTo(0f)
        else if (visible && entrance.player.value < 1f) {
            entrance.player.animateTo(1f, tween(350, easing = LinearEasing))
        }
    }
    return entrance
}

internal fun Modifier.dockEntry(
    clock: Animatable<Float, AnimationVector1D>?,
    start: Float,
): Modifier = if (clock == null) this else graphicsLayer {
    val fraction = ((clock.value - start) / 0.58f).coerceIn(0f, 1f)
    val remaining = (1f - fraction) * (1f - fraction)
    alpha = 1f - remaining
}
