package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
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
import com.metrolist.music.ui.utils.IrideTabEntrance

internal val LocalHomeEntrance = staticCompositionLocalOf<HomeEntrance?> { null }
private val LocalShelfReveal = staticCompositionLocalOf<ShelfReveal?> { null }

private const val WelcomeMs = 1000f
private const val RevealMs = 800f

internal class HomeEntrance(val list: LazyListState, val reduced: Boolean, val play: Boolean) {
    val elapsed = Animatable(if (play) 0f else WelcomeMs)
    val header = derivedStateOf {
        IrideMotion.EaseOutQuart.transform((elapsed.value / 350f).coerceIn(0f, 1f))
    }
    val seen = IrideTabEntrance.sectionsFor("home_reveals")
    val shownThisVisit = mutableSetOf<String>()
    var heroPresented = false
}

@Composable
internal fun rememberHomeEntrance(list: LazyListState, reduced: Boolean, fromTab: Boolean): HomeEntrance {
    val entrance = remember(list, reduced) {
        val play = !reduced && (fromTab || !IrideTabEntrance.wasRevealed("home")) &&
            list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0
        HomeEntrance(list, reduced, play)
    }
    LaunchedEffect(entrance) {
        IrideTabEntrance.markRevealed("home")
        if (entrance.play) {
            entrance.elapsed.animateTo(WelcomeMs, tween(WelcomeMs.toInt(), easing = LinearEasing))
        }
    }
    return entrance
}

// One animation per shelf, shared by its heading, rows and artwork. Children read it only at draw time.
private class ShelfReveal {
    val time = Animatable(0f)
    val finished = derivedStateOf { time.value >= RevealMs }
    var compact = false

    fun progress(start: Float, duration: Float): Float =
        IrideMotion.EaseOutQuart.transform(((time.value - start) / duration).coerceIn(0f, 1f))
}

@Composable
internal fun HomeShelfContent(
    entrance: HomeEntrance,
    sectionKey: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reveal = remember(entrance, sectionKey) {
        val welcome = entrance.elapsed.value < WelcomeMs
        if (entrance.reduced || sectionKey in entrance.shownThisVisit ||
            (!welcome && sectionKey in entrance.seen)
        ) null else ShelfReveal()
    }
    val modifier = if (reveal != null && !reveal.finished.value) {
        val view = LocalView.current
        val bottomInset = LocalPlayerAwareWindowInsets.current.getBottom(LocalDensity.current)
        var position by remember(reveal) { mutableFloatStateOf(-1f) }
        LaunchedEffect(reveal, position) {
            if (position < 0f) return@LaunchedEffect
            entrance.shownThisVisit.add(sectionKey)
            entrance.seen.add(sectionKey)
            val scrolling = entrance.list.isScrollInProgress
            val elapsed = entrance.elapsed.value
            // Slow artwork arriving at the top still gets the full reveal.
            reveal.compact = scrolling || !entrance.play || (elapsed >= WelcomeMs && position > 0.8f)
            // Late data joins immediately. No shelf waits for a preceding network request.
            val delay = if (reveal.compact) 0 else (55f + position * 210f - elapsed).toInt().coerceAtLeast(0)
            reveal.time.animateTo(
                RevealMs,
                tween(if (reveal.compact) 420 else RevealMs.toInt(), delayMillis = delay, easing = LinearEasing),
            )
        }
        Modifier.onGloballyPositioned { coordinates ->
            if (position < 0f) {
                val bounds = coordinates.boundsInWindow()
                val visibleBottom = (view.height - bottomInset).coerceAtLeast(1)
                if (bounds.height > 0f && bounds.width > 0f && bounds.top < visibleBottom) {
                    position = (bounds.top / visibleBottom).coerceIn(0f, 1f)
                }
            }
        }.graphicsLayer {
            val remaining = 1f - reveal.progress(0f, 575f)
            alpha = 1f - (if (reveal.compact) 0.58f else 1f) * remaining
            translationY = remaining * (if (reveal.compact) 14.dp else 30.dp).toPx()
            transformOrigin = TransformOrigin(0.5f, 0f)
            scaleX = 1f - remaining * if (reveal.compact) 0.018f else 0.05f
            scaleY = scaleX
        }
    } else Modifier
    CompositionLocalProvider(LocalShelfReveal provides reveal) {
        Column(Modifier.fillMaxWidth().then(modifier), content = content)
    }
}

@Composable
internal fun Modifier.homeMediaEntrance(index: Int, song: Boolean = false): Modifier {
    val reveal = LocalShelfReveal.current ?: return this
    if (reveal.finished.value) return this
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val start = 55f + index.coerceIn(0, 4) * 55f
    return graphicsLayer {
        val remaining = 1f - reveal.progress(start, 520f)
        val depth = remaining * if (reveal.compact) 0.55f else 1f
        alpha = 1f - depth
        if (song) {
            // Only use the space freed by the scale. The overflow button stays inside the page.
            scaleX = 1f - depth * 0.10f
            translationX = direction * size.width * (1f - scaleX) * 0.5f
            scaleY = scaleX
        } else {
            transformOrigin = TransformOrigin(0.5f, 0.65f)
            cameraDistance = size.maxDimension.coerceAtLeast(1f) * 2.5f
            rotationY = direction * depth * -13f
            scaleX = 1f - depth * 0.18f
            scaleY = scaleX
        }
    }
}
