package com.metrolist.music.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.utils.pressScale

/** Collection searches use Folio's fixed corners and borderless surface. */
@Composable
fun StarSoundFolioCollectionSearchBox(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    placeholderText: String,
    focusRequester: FocusRequester,
    onFocusChanged: (FocusState) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier.padding(horizontal = StarSoundFolio.HorizontalPadding, vertical = 8.dp),
) {
    IrideSearchBox(
        query = query,
        onQueryChange = onQueryChange,
        placeholderText = placeholderText,
        focusRequester = focusRequester,
        onFocusChanged = onFocusChanged,
        onSearch = onSearch,
        onClear = onClear,
        modifier = modifier,
    )
}

/** Screens supply behavior and icons; Folio owns all collection control styling. */
data class StarSoundFolioCollectionAction(
    @DrawableRes val icon: Int,
    val contentDescription: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val pressEffect: IridePressEffect = IridePressEffect.Punch,
)

@Composable
fun StarSoundFolioCollectionControlPanel(
    leadingAction: StarSoundFolioCollectionAction,
    onPlayClick: () -> Unit,
    isPlaying: Boolean,
    trailingAction: StarSoundFolioCollectionAction? = null,
    modifier: Modifier = Modifier,
    playEnabled: Boolean = true,
    pressedScale: Float = StarSoundFolio.CollectionPressedScale,
    playSize: Dp = StarSoundFolio.CollectionPlaySize,
) {
    val trailingButton: (@Composable () -> Unit)? = trailingAction?.let { action ->
        { StarSoundFolioCollectionActionButton(action, pressedScale) }
    }
    SharedFolioCollectionControlPanel(
        leadingAction = { StarSoundFolioCollectionActionButton(leadingAction, pressedScale) },
        playAction = { StarSoundFolioCollectionPlayButton(onPlayClick, isPlaying, playEnabled, pressedScale, playSize) },
        trailingAction = trailingButton,
        modifier = modifier.detailItemEntrance(EntrancePart.Controls),
    )
}

@Composable
private fun StarSoundFolioCollectionActionButton(
    action: StarSoundFolioCollectionAction,
    pressedScale: Float,
) {
    Box(
        modifier = Modifier.size(StarSoundFolio.CollectionActionTouchTargetSize),
        contentAlignment = Alignment.Center,
    ) {
        StarSoundFolioSecondaryIconButton(action, pressedScale)
    }
}

@Composable
private fun StarSoundFolioCollectionPlayButton(
    onClick: () -> Unit,
    isPlaying: Boolean,
    enabled: Boolean,
    pressedScale: Float,
    playSize: Dp,
) {
    val icon = painterResource(if (isPlaying) StarSoundFolio.CollectionPauseIcon else StarSoundFolio.CollectionPlayIcon)
    val label = stringResource(if (isPlaying) R.string.pause else R.string.play)
    val interactions = remember { MutableInteractionSource() }
    val punchAnimation = rememberIridePunchAnimation(StarSoundFolio.CollectionPlayPunchScale)
    Box(
        Modifier
            .size(playSize)
            .iridePunchScale(punchAnimation)
            .pressScale(interactions, pressedScale = pressedScale)
            .clip(StarSoundFolio.CollectionButtonShape)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val edge = StarSoundFolio.CollectionPlayIconSize.toPx() * (playSize / StarSoundFolio.CollectionPlaySize)
                val iconSize = Size(edge, edge)
                val left = (size.width - edge) / 2f +
                    if (isPlaying) 0f else StarSoundFolio.CollectionPlayIconOffset.toPx()
                val top = (size.height - edge) / 2f
                val maskBounds = Rect(Offset(left, top), iconSize)
                val mask = Paint().apply { blendMode = BlendMode.DstOut }
                onDrawWithContent {
                    drawContent()
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(maskBounds, mask)
                        translate(left, top) { with(icon) { draw(iconSize) } }
                        canvas.restore()
                    }
                }
            }
            .background(Color.White.copy(alpha = if (enabled) 1f else StarSoundFolio.ButtonDisabledOpacity))
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    punchAnimation.play()
                    onClick()
                },
            ),
    )
}
