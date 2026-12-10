package com.metrolist.music.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Stable
class IrideBottomDockMotion internal constructor(
    val offset: State<Offset>,
    val updateDrag: (Offset, Boolean) -> Unit,
) {
    fun reset() = updateDrag(Offset.Zero, false)
}

val LocalIrideBottomDockMotion = staticCompositionLocalOf<IrideBottomDockMotion?> { null }

@Composable
fun rememberIrideBottomDockMotion(reducedMotion: Boolean): IrideBottomDockMotion {
    val dragOffset = remember { mutableStateOf(Offset.Zero) }
    val dragging = remember { mutableStateOf(false) }
    val animatedOffset =
        animateValueAsState(
            targetValue = if (reducedMotion) Offset.Zero else dragOffset.value,
            typeConverter = Offset.VectorConverter,
            animationSpec =
                if (reducedMotion) {
                    snap()
                } else {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = if (dragging.value) 180f else 55f,
                        visibilityThreshold = Offset(0.002f, 0.002f),
                    )
                },
            label = "bottomDockFloatingOffset",
        )
    return remember(animatedOffset) {
        IrideBottomDockMotion(animatedOffset) { offset, isDragging ->
            dragOffset.value = offset
            dragging.value = isDragging
        }
    }
}

// Surface and rows share one draw-layer animation without relaying out the page.
fun Modifier.irideBottomDockMotion(): Modifier = composed {
    val motion = LocalIrideBottomDockMotion.current
    if (motion == null) {
        this
    } else {
        graphicsLayer {
            val offset = motion.offset.value
            translationX = offset.x * 6.dp.toPx()
            translationY = offset.y * 6.dp.toPx()
        }
    }
}
