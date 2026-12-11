package com.metrolist.music.ui.screens.performance

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.screens.experience.SharedExperiencePage
import com.metrolist.music.ui.utils.IrideMotion

fun performancePreviewLoadTarget(fullMotion: Boolean, lowRam: Boolean): Float = when {
    !fullMotion -> 0.28f
    lowRam -> 0.94f
    else -> 0.66f
}

@Composable
fun SharedDevicePerformancePage(
    visible: Boolean,
    reducedMotion: Boolean,
    targetLoad: Float,
    fullMotion: Boolean,
    onFullMotionChange: (Boolean) -> Unit,
    title: String,
    description: String,
    loadLabel: String,
    fullMotionLabel: String,
    applyInsets: Boolean = true,
    details: @Composable ColumnScope.() -> Unit = {},
    actions: @Composable ColumnScope.() -> Unit,
) {
    val load = remember { Animatable(0f) }
    LaunchedEffect(visible, targetLoad, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) load.snapTo(targetLoad)
        else load.animateTo(targetLoad, tween(650, easing = IrideMotion.EaseOutQuart))
    }

    SharedExperiencePage(
        title = title,
        description = description,
        illustration = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SharedMemoryLoadCard(
                    load = load.value,
                    fullMotion = fullMotion,
                    onFullMotionChange = onFullMotionChange,
                    loadLabel = loadLabel,
                    fullMotionLabel = fullMotionLabel,
                )
            }
        },
        applyInsets = applyInsets,
        details = details,
        actions = actions,
    )
}
