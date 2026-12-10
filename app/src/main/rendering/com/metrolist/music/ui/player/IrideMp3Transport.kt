package com.metrolist.music.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.iridePunchScale
import com.metrolist.music.ui.component.rememberIridePunchAnimation
import com.metrolist.music.ui.utils.pressScale
import com.metrolist.music.ui.utils.rememberReducedMotion

@Composable
internal fun IrideMp3Transport(
    geometry: IrideMp3WheelGeometry,
    isPlaying: Boolean,
    isGuest: Boolean,
    isMuted: Boolean,
    canSkipNext: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val playPausePunch = rememberIridePunchAnimation()
    val reducedMotion = rememberReducedMotion()
    var previousRolls by remember { mutableIntStateOf(0) }
    var nextRolls by remember { mutableIntStateOf(0) }
    Box(
        Modifier.requiredSize(geometry.diameter, geometry.centerSize),
        contentAlignment = Alignment.Center,
    ) {
        WheelZone(
            Alignment.CenterStart,
            geometry.zoneSize,
            0.dp,
            onClick = {
                previousRolls++
                onPrevious()
            },
            enabled = !isGuest,
        ) {
            IrideAnimatedSkipVisual(
                forward = false,
                rolls = previousRolls,
                animate = !reducedMotion,
                size = minOf(geometry.zoneSize * 0.72f, 50.dp),
                description = stringResource(R.string.mp3_previous),
            )
        }
        WheelZone(
            Alignment.CenterEnd,
            geometry.zoneSize,
            0.dp,
            onClick = {
                nextRolls++
                onNext()
            },
            enabled = !isGuest && canSkipNext,
        ) {
            IrideAnimatedSkipVisual(
                forward = true,
                rolls = nextRolls,
                animate = !reducedMotion,
                size = minOf(geometry.zoneSize * 0.72f, 50.dp),
                description = stringResource(R.string.mp3_next),
            )
        }
        val interaction = remember { MutableInteractionSource() }
        val label =
            stringResource(
                if (isGuest) R.string.mp3_mute
                else if (isPlaying) R.string.mp3_pause else R.string.mp3_play
            )
        Box(
            Modifier.size(geometry.centerSize)
                .pressScale(interaction, pressedScale = .88f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClickLabel = label,
                    onClick = {
                        playPausePunch.play()
                        onPlayPause()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isGuest)
                Icon(
                    painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_up),
                    label,
                    tint = Color.White,
                    modifier = Modifier.size(geometry.iconSize).iridePunchScale(playPausePunch),
                )
            else
                IridePlayPauseVisual(
                    isPlaying = isPlaying,
                    size = geometry.centerSize,
                    animate = !reducedMotion,
                    modifier = Modifier.iridePunchScale(playPausePunch)
                        .semantics { contentDescription = label },
                )
        }
    }
}
