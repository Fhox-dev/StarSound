package com.metrolist.music.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt

/** Inline content ends above the footer; expanded content continues behind its fading controls. */
@Composable
fun IrideMp3DisplayLayout(
    expansion: Float,
    modifier: Modifier = Modifier,
    reserveFooterWhenVisible: Boolean = false,
    controlsOpacity: Float = 1f,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val footer = measurables[1].measure(constraints.copy(minHeight = 0))
        val reservedFraction =
            irideMp3DisplayReservedFraction(
                expansion = expansion,
                reserveFooterWhenVisible = reserveFooterWhenVisible,
                controlsOpacity = controlsOpacity,
            )
        val reservedHeight = (footer.height * reservedFraction).roundToInt()
        val viewportHeight = (constraints.maxHeight - reservedHeight).coerceAtLeast(0)
        val viewport =
            measurables[0].measure(
                constraints.copy(minHeight = viewportHeight, maxHeight = viewportHeight),
            )
        layout(constraints.maxWidth, constraints.maxHeight) {
            viewport.placeRelative(0, 0)
            footer.placeRelative(0, constraints.maxHeight - footer.height)
        }
    }
}

internal fun irideMp3DisplayReservedFraction(
    expansion: Float,
    reserveFooterWhenVisible: Boolean,
    controlsOpacity: Float,
): Float =
    if (reserveFooterWhenVisible) {
        1f - expansion * (1f - controlsOpacity.coerceIn(0f, 1f))
    } else {
        1f - expansion
    }
