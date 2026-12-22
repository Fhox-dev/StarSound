package com.metrolist.music.ui.player

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.BottomSheetState

@Composable
internal fun IrideMp3PlaybackGlyph(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(if (isPlaying) R.drawable.ic_iride_pause_rounded else R.drawable.ic_iride_play_rounded),
        contentDescription = null,
        modifier = modifier.graphicsLayer {
            translationX = if (isPlaying) 0f else size.width * 0.04f
        },
        tint = Color.White,
    )
}

@Composable
internal fun IrideMp3PlayerHandle(
    state: BottomSheetState,
    screenHeight: Dp,
    isExpandable: Boolean,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier,
    handleAlpha: Float = 1f,
) = com.metrolist.music.ui.component.StarSoundFolioDragHandle(
    state, screenHeight, isExpandable, contentColor, modifier, handleAlpha = handleAlpha,
)
