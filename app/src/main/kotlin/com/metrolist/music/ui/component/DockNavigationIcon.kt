package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.screens.Screens
import kotlinx.coroutines.flow.collectLatest

private val DockIconSize = 22.dp
private val PressSpec = tween<Float>(110, easing = CubicBezierEasing(.3f, 0f, .2f, 1f))
private val bounce = floatArrayOf(0f, .263f, .744f, 1.108f, 1.242f, 1.195f, 1.08f, .983f,
    .943f, .949f, .976f, 1.001f, 1.013f, 1.013f, 1.007f, 1f, 1f)
private val ReleaseSpec = tween<Float>(580, easing = Easing { fraction ->
    val x = fraction * bounce.lastIndex
    val i = x.toInt().coerceIn(0, bounce.lastIndex - 1)
    bounce[i] + (bounce[i + 1] - bounce[i]) * (x - i)
})

private class DockFaces(outer: String, cutout: String) {
    val filled = PathParser().parsePathString(outer).toPath()
    val outline = PathParser().parsePathString(outer + cutout).toPath().apply {
        fillType = PathFillType.EvenOdd
    }
}

private val homeFaces by lazy {
    DockFaces(
        "M12 2.46L20.5 9.85V21.5H13.5V15.5H10.5V21.5H3.5V9.85Z",
        "M12 5.1L5.5 10.76V19.5H8.5V13.5H15.5V19.5H18.5V10.76Z",
    )
}
private val libraryFaces by lazy {
    DockFaces(
        "M17 3H7C5.9 3 5 3.9 5 5V21L12 18 19 21V5C19 3.9 18.1 3 17 3Z",
        "M17 18L12 15.82 7 18V5H17Z",
    )
}
private val searchFaces by lazy {
    DockFaces(
        "M13.3344 14.7486A6.5 6.5 0 1 1 14.7486 13.3344L20.4871 19.0729 19.0729 20.4871Z",
        "M5 9.5A4.5 4.5 0 1 0 14 9.5A4.5 4.5 0 1 0 5 9.5Z",
    )
}

@Composable
internal fun DockNavigationIcon(
    screen: Screens,
    filled: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val faces = when (screen) {
        Screens.Home -> homeFaces
        Screens.Library -> libraryFaces
        Screens.Search -> searchFaces
        else -> null
    }
    if (faces == null) {
        Icon(
            painter = painterResource(if (filled) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = null,
            tint = color,
            modifier = modifier.size(DockIconSize),
        )
        return
    }
    Canvas(modifier.size(DockIconSize)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(if (filled) faces.filled else faces.outline, color)
        }
    }
}

// Share one press cycle between the icon and label, each scaling around its own center.
@Composable
internal fun Modifier.dockTabPress(source: InteractionSource, reducedMotion: Boolean): Modifier {
    if (reducedMotion) return this
    val pressure = remember(source) { Animatable(0f) }
    LaunchedEffect(source) {
        source.interactions.collectLatest { event ->
            when (event) {
                is PressInteraction.Press -> pressure.animateTo(1f, PressSpec)
                is PressInteraction.Release -> {
                    // Compose can dispatch both events in the same frame on a short tap.
                    if (pressure.value < .35f) pressure.animateTo(1f, PressSpec)
                    pressure.animateTo(0f, ReleaseSpec)
                }
                is PressInteraction.Cancel -> pressure.animateTo(0f, PressSpec)
            }
        }
    }
    return graphicsLayer {
        val press = pressure.value
        scaleX = 1f - .15f * press
        scaleY = scaleX
        translationY = DockIconSize.toPx() * (1.6f / 24f) * press
    }
}
