package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metrolist.music.models.ReveriePalette
import com.metrolist.music.ui.component.SharedReverieBackdrop

@Composable
internal fun rememberReverieMotionTime(running: Boolean): State<Float> {
    val time = rememberSaveable { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ -> resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(running, resumed) {
        if (!running || !resumed) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (true) withFrameNanos { frame ->
            time.floatValue += (frame - previous) / 1_000_000f
            previous = frame
        }
    }
    return time
}

/** Fine nested contours morph over light paper, without filled shapes. */
@Composable
internal fun ReverieBackdrop(chapter: Int, palette: ReveriePalette, reducedMotion: Boolean, modifier: Modifier = Modifier, variant: Int = 0) {
    SharedReverieBackdrop(chapter, palette, reducedMotion, modifier, variant)
}
