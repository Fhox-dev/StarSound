/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

internal class IridePunchAnimation(
    private val progress: Animatable<Float, AnimationVector1D>,
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean,
    private val scaleAmount: Float,
) {
    val scale: Float
        get() = 1f + sin(PI * progress.value).toFloat() * scaleAmount

    fun play() {
        if (reducedMotion) return
        scope.launch {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(420, easing = IrideMotion.EaseOutExpo),
            )
        }
    }
}

@Composable
internal fun rememberIridePunchAnimation(scaleAmount: Float = 0.28f): IridePunchAnimation {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    return remember(progress, scope, reducedMotion, scaleAmount) {
        IridePunchAnimation(progress, scope, reducedMotion, scaleAmount)
    }
}

internal fun Modifier.iridePunchScale(animation: IridePunchAnimation): Modifier =
    graphicsLayer {
        scaleX = animation.scale
        scaleY = animation.scale
    }
