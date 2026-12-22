package com.metrolist.music.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.StarSoundFolioContextMotionSpec
import com.metrolist.music.ui.component.starSoundFolioBackTranslationX

/** State shared by Android and browser hosts while the search scene follows a back gesture. */
data class SearchBackPull(
    val revision: Int,
    val fromEditor: Boolean,
    val touchY: Float,
    val direction: Float,
    val progress: Float,
    val exitProgress: Float = 0f,
) {
    val travelProgress: Float get() = lerp(progress, SearchBackExitTravel, exitProgress)
}

const val SearchBackExitTravel = 1.35f
val LocalSearchResultBackPull = compositionLocalOf<State<SearchBackPull?>?> { null }

val SearchBackTravel = IrideDesignTokens.FolioBackGestureTravel
val SearchBackRowOverscan = SearchBackTravel * SearchBackExitTravel
private val SearchBackInfluenceDistance = IrideDesignTokens.FolioBackGestureInfluenceDistance

/** Measure neighboring covers beyond both edges while preserving the original row alignment. */
fun Modifier.searchBackRowOverscan(): Modifier = layout { measurable, constraints ->
    val overscan = SearchBackRowOverscan.roundToPx()
    val width = constraints.maxWidth + 2 * overscan
    val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, row.height) { row.place(-overscan, 0) }
}

fun searchBackBlur(drag: Float, exit: Float = 0f): Float {
    val lateDrag = ((drag - 0.76f) / 0.24f).coerceIn(0f, 1f)
    val lateExit = ((exit - 0.42f) / 0.58f).coerceIn(0f, 1f)
    val focus = (1f - lateDrag * lateDrag) * (1f - lateExit * lateExit)
    return StarSoundFolioContextMotionSpec.panelBlurProgress(focus)
}

@Composable
fun searchResultBackPullModifier(travelScale: Float = 1f): Modifier {
    val pullState = LocalSearchResultBackPull.current ?: return Modifier
    var bounds by remember { mutableStateOf(Rect.Zero) }
    return Modifier
        .onGloballyPositioned { coordinates ->
            val visible = coordinates.boundsInWindow()
            val windowY = coordinates.screenWindowOffsetY()
            bounds = Rect(0f, visible.top + windowY, 0f, visible.bottom + windowY)
        }
        .graphicsLayer {
            val pull = pullState.value
            translationX = if (pull == null) {
                0f
            } else {
                starSoundFolioBackTranslationX(
                    touchY = pull.touchY,
                    boundsTop = bounds.top,
                    boundsBottom = bounds.bottom,
                    direction = pull.direction,
                    progress = pull.travelProgress,
                    travelPx = SearchBackTravel.toPx(),
                    influenceDistancePx = SearchBackInfluenceDistance.toPx(),
                    travelScale = travelScale,
                )
            }
        }
}
