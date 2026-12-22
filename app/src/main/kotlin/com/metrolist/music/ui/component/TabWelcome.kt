package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.IrideTabEntrance

internal val LocalTabWelcome = staticCompositionLocalOf<TabWelcome?> { null }
private const val WelcomeMs = 1000f
internal const val WelcomeStepMs = IrideEntrance.stepMs * 1f

internal class TabWelcome(
    val play: Boolean,
    val intensity: Float = 1f,
    val itemMotion: DetailMotion? = null,
) {
    val elapsed = Animatable(if (play) 0f else WelcomeMs)
    val header = derivedStateOf { progress(0f, 350f) }
    val control = derivedStateOf { progress(70f, 410f) }
    val finished = derivedStateOf { elapsed.value >= WelcomeMs }

    fun progress(start: Float, duration: Float): Float =
        IrideEntrance.progress(elapsed.value, start, duration)
}

@Composable
internal fun rememberTabWelcome(
    tab: Screens,
    skip: Boolean,
    reduceItems: Boolean = skip,
    atTop: () -> Boolean,
): TabWelcome {
    // Sample the scroll position just once. Returning to the top never starts a new welcome.
    val welcome = remember(tab, skip, reduceItems) {
        TabWelcome(
            play = !skip && !IrideTabEntrance.wasRevealed(tab.route) && atTop(),
            itemMotion = DetailMotion(reduced = reduceItems, simplified = false),
        )
    }
    LaunchedEffect(welcome) {
        // Consume the visit before the first frame, even if navigation interrupts the animation.
        IrideTabEntrance.markRevealed(tab.route)
        if (welcome.play) {
            welcome.elapsed.animateTo(WelcomeMs, tween(WelcomeMs.toInt(), easing = LinearEasing))
        }
    }
    return welcome
}

// Account is pushed as a page. A new push plays again, popping a child restores the page.
@Composable
internal fun rememberAccountWelcome(skip: Boolean, atTop: () -> Boolean): TabWelcome {
    val started = rememberSaveable { mutableStateOf(false) }
    val welcome = remember(skip) { TabWelcome(!skip && !started.value && atTop(), intensity = 0.6f) }
    LaunchedEffect(welcome) {
        started.value = true
        if (welcome.play) welcome.elapsed.animateTo(WelcomeMs, tween(610, easing = LinearEasing))
    }
    return welcome
}

@Composable
internal fun Modifier.tabHeaderEntrance(welcome: TabWelcome?): Modifier =
    if (welcome == null || welcome.finished.value) this else graphicsLayer { alpha = welcome.header.value }

/** The tab clock orders the first viewport. Later cards enter when they reach the viewport. */
@Composable
internal fun Modifier.tabItemEntrance(startMs: Float, cardIndex: Int? = null): Modifier {
    val welcome = LocalTabWelcome.current ?: return this
    val duration = IrideMotion.PageEntrance.toFloat()
    val start = (startMs + (cardIndex ?: 0) * WelcomeStepMs).coerceAtMost(WelcomeMs - duration)
    val part = if (cardIndex == null) EntrancePart.Heading else EntrancePart.Card
    welcome.itemMotion?.let { return visibleItemEntrance(part, it, welcome, start) }
    if (welcome.finished.value) return this
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    return graphicsLayer {
        irideEntrance(
            part = part,
            progress = welcome.progress(start, duration),
            direction = direction,
            strength = welcome.intensity,
        )
    }
}
