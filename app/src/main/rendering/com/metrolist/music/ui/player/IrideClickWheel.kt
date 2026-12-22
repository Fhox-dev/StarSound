package com.metrolist.music.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.datastore.preferences.core.edit
import com.metrolist.music.R
import com.metrolist.music.constants.PlayerWheelAction
import com.metrolist.music.constants.PlayerWheelActionKey
import com.metrolist.music.ui.component.FrostBackdrop
import com.metrolist.music.ui.component.StarSoundFolioContextMenu
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.folioMenuAction
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.component.iridePunchScale
import com.metrolist.music.ui.component.rememberIridePunchAnimation
import com.metrolist.music.ui.component.rememberMenuActionScope
import com.metrolist.music.ui.theme.DmSansFontFamily
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.pressScale
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.launch

@Composable
internal fun IrideClickWheel(
    isPlaying: Boolean,
    isShuffleActive: Boolean,
    repeatMode: Int,
    isMenuOpen: Boolean,
    onMenuClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    isListenTogetherGuest: Boolean,
    isMuted: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onRadioClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onCenterClick: () -> Unit,
    wheelSize: Dp,
    modifier: Modifier = Modifier,
    minimal: Boolean = false,
    minimalBackdrop: FrostBackdrop? = null,
    isRadioActive: Boolean = false,
) {
    val scale = wheelSize / 233.dp
    val reducedMotion = rememberReducedMotion()
    val centerPunch = rememberIridePunchAnimation()
    var previousRolls by remember { mutableIntStateOf(0) }
    var nextRolls by remember { mutableIntStateOf(0) }
    val selectedActionValue by rememberPreference(
        PlayerWheelActionKey,
        PlayerWheelAction.RADIO.preferenceValue,
    )
    val selectedAction = PlayerWheelAction.fromPreferenceValue(selectedActionValue)
    val menuState = LocalMenuState.current
    val selectedActionActive =
        when (selectedAction) {
            PlayerWheelAction.RADIO -> isRadioActive
            PlayerWheelAction.SHUFFLE -> isShuffleActive
            PlayerWheelAction.REPEAT -> repeatMode != Player.REPEAT_MODE_OFF
        }
    val selectedActionClick =
        when (selectedAction) {
            PlayerWheelAction.RADIO -> onRadioClick
            PlayerWheelAction.SHUFFLE -> onShuffleClick
            PlayerWheelAction.REPEAT -> onRepeatClick
        }
    val selectedActionDescription =
        when (selectedAction) {
            PlayerWheelAction.RADIO -> stringResource(R.string.radio)
            PlayerWheelAction.SHUFFLE ->
                stringResource(if (isShuffleActive) R.string.mp3_shuffle_on else R.string.mp3_shuffle_off)
            PlayerWheelAction.REPEAT ->
                stringResource(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.repeat_mode_one
                        Player.REPEAT_MODE_ALL -> R.string.repeat_mode_all
                        else -> R.string.repeat_mode_off
                    }
                )
        }
    val geometry = IrideMp3WheelGeometry(wheelSize)
    val centerSize = if (minimal) wheelSize * 0.42f else geometry.centerSize
    // Each zone spans the ring band, putting its icon and selected halo on the same midpoint.
    val zoneSize = (wheelSize - centerSize) / 2
    val edgeInset = if (minimal) 2.dp else 0.dp
    val iconSize = if (minimal) wheelSize * 0.12f else geometry.iconSize
    val sharedTransportGlyphSize = minOf(wheelSize * 0.16f, 36.dp)
    val skipVisualSize = if (minimal) sharedTransportGlyphSize / 0.78f else minOf(zoneSize * 0.72f, 50.dp)
    val playPauseVisualSize = if (minimal) sharedTransportGlyphSize / 0.62f else centerSize
    val actionHighlight by animateColorAsState(
        if (selectedActionActive) Color.White.copy(alpha = 0.12f) else Color.Transparent,
        if (reducedMotion || (minimal && selectedAction == PlayerWheelAction.RADIO)) snap()
        else tween(IrideMotion.Short), label = "mp3BottomAction",
    )
    val ringSurface = if (minimal) {
        Modifier.irideMinimalPlayerControlSurface(minimalBackdrop, CircleShape)
    } else {
        Modifier.mp3MatteSurface(IrideMp3WheelSurfaceColor)
            .innerShadow(CircleShape, Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.35f)))
            .border(1.dp, IrideMp3WheelBorderColor, CircleShape)
    }
    Box(modifier.size(wheelSize), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize()
                .then(if (minimal) Modifier else Modifier.clip(CircleShape))
                .drawWithCache {
                    val radius = centerSize.toPx() / 2f
                    val center = Path().apply { addOval(Rect(size.width / 2f - radius, size.height / 2f - radius,
                        size.width / 2f + radius, size.height / 2f + radius)) }
                    onDrawWithContent { clipPath(center, ClipOp.Difference) { this@onDrawWithContent.drawContent() } }
                }
                .then(ringSurface),
        )
        WheelZone(
            alignment = Alignment.TopCenter,
            size = zoneSize,
            edgeInset = edgeInset,
            onClick = if (isMenuOpen) onMoveUp else onMenuClick,
        ) {
            AnimatedContent(
                targetState = isMenuOpen,
                transitionSpec = {
                    (fadeIn(tween(if (reducedMotion) 0 else IrideMotion.Short)) +
                        scaleIn(initialScale = 0.82f, animationSpec = tween(if (reducedMotion) 0 else IrideMotion.Short)))
                        .togetherWith(
                            fadeOut(tween(if (reducedMotion) 0 else IrideMotion.Quick)) +
                                scaleOut(targetScale = 0.82f, animationSpec = tween(if (reducedMotion) 0 else IrideMotion.Quick))
                        )
                },
                label = "mp3MenuControl",
                modifier = Modifier.fillMaxSize(),
            ) { menuOpen ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (menuOpen) {
                        Icon(
                            painterResource(R.drawable.expand_less), stringResource(R.string.mp3_move_up),
                            tint = Color.White, modifier = Modifier.size(28.dp),
                        )
                    } else {
                        Text(
                            stringResource(R.string.mp3_menu), color = Color.White,
                            fontFamily = if (minimal) DmSansFontFamily else IBMPlexMonoFontFamily,
                            fontWeight = if (minimal) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = (12 * scale).sp, letterSpacing = if (minimal) 0.2.sp else 0.8.sp,
                        )
                    }
                }
            }
        }
        WheelZone(
            alignment = Alignment.CenterEnd,
            size = zoneSize,
            edgeInset = edgeInset,
            onClick = {
                nextRolls++
                onNextClick()
            },
            enabled = !isListenTogetherGuest,
        ) {
            IrideAnimatedSkipVisual(
                forward = true,
                rolls = nextRolls,
                animate = !reducedMotion,
                size = skipVisualSize,
                description = stringResource(R.string.mp3_next),
            )
        }
        WheelZone(
            alignment = Alignment.CenterStart,
            size = zoneSize,
            edgeInset = edgeInset,
            onClick = {
                previousRolls++
                onPreviousClick()
            },
            enabled = !isListenTogetherGuest,
        ) {
            IrideAnimatedSkipVisual(
                forward = false,
                rolls = previousRolls,
                animate = !reducedMotion,
                size = skipVisualSize,
                description = stringResource(R.string.mp3_previous),
            )
        }
        WheelZone(
            alignment = Alignment.BottomCenter,
            size = zoneSize,
            edgeInset = edgeInset,
            onClick = if (isMenuOpen) onMoveDown else selectedActionClick,
            enabled = isMenuOpen || !isListenTogetherGuest,
            onLongClickLabel = if (minimal && !isMenuOpen) stringResource(R.string.minimal_edit_dial) else null,
            onLongClick = if (minimal && !isMenuOpen) {
                { menuState.show(anchored = true) { IridePlayerDialMenu(menuState::dismiss) } }
            } else null,
        ) {
            AnimatedContent(
                targetState = isMenuOpen to selectedAction,
                transitionSpec = {
                    (fadeIn(tween(if (reducedMotion) 0 else IrideMotion.Short)) +
                        scaleIn(initialScale = 0.72f, animationSpec = tween(if (reducedMotion) 0 else IrideMotion.Short)))
                        .togetherWith(
                            fadeOut(tween(if (reducedMotion) 0 else IrideMotion.Quick)) +
                                scaleOut(targetScale = 0.72f, animationSpec = tween(if (reducedMotion) 0 else IrideMotion.Quick))
                        )
                },
                label = "mp3RadioControl",
                modifier = Modifier.fillMaxSize(),
            ) { (menuOpen, action) ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (menuOpen) {
                        Icon(
                            painterResource(R.drawable.expand_more), stringResource(R.string.mp3_move_down),
                            tint = Color.White, modifier = Modifier.size(28.dp),
                        )
                    } else {
                        Box(
                            Modifier.size(zoneSize * 0.72f).background(actionHighlight, CircleShape)
                                .semantics { stateDescription = selectedActionDescription },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(bottomActionIcon(action, repeatMode, minimal)),
                                selectedActionDescription,
                                tint = if (isListenTogetherGuest) IrideMp3DimIconColor else Color.White,
                                modifier = Modifier.size(
                                    if (minimal && action == PlayerWheelAction.RADIO) minOf(iconSize * 1.2f, zoneSize)
                                    else iconSize,
                                ),
                            )
                        }
                    }
                }
            }
        }
        val centerInteraction = remember { MutableInteractionSource() }
        val centerDescription = stringResource(
            if (isMenuOpen) R.string.mp3_select
            else if (isListenTogetherGuest) R.string.mp3_mute
            else if (isPlaying) R.string.mp3_pause else R.string.mp3_play,
        )
        Box(
            modifier = Modifier.size(centerSize)
                .pressScale(centerInteraction, pressedScale = 0.88f)
                .then(if (minimal) Modifier else Modifier.border(1.dp, IrideMp3WheelCenterBorderColor, CircleShape))
                .semantics { contentDescription = centerDescription }
                .starSoundFolioCombinedClickable(
                    interactionSource = centerInteraction,
                    indication = null,
                    onClick = {
                        centerPunch.play()
                        onCenterClick()
                    },
                    onLongClick = {
                        centerPunch.play()
                        onPlayPauseClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box {
                if (isListenTogetherGuest) {
                    Crossfade(
                        targetState = isMuted,
                        animationSpec = tween(if (reducedMotion) 0 else IrideMotion.Quick),
                        label = "mp3Mute",
                        modifier = Modifier.size(iconSize),
                    ) { muted ->
                        Icon(
                            painter = painterResource(if (muted) R.drawable.volume_off else R.drawable.volume_up),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.fillMaxSize().iridePunchScale(centerPunch),
                        )
                    }
                } else {
                    IridePlayPauseVisual(
                        isPlaying = isPlaying,
                        size = playPauseVisualSize,
                        animate = !reducedMotion,
                        modifier = Modifier.iridePunchScale(centerPunch),
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.WheelZone(
    alignment: Alignment,
    size: Dp,
    // Distance from the wheel's outer edge to the zone's center — centers it in the outer half
    // of the ring band (between the rim and the center hole) instead of a flat margin that
    // ignored how big that band actually was.
    edgeInset: Dp,
    onClick: () -> Unit,
    enabled: Boolean = true,
    // Touch target size; defaults to the icon size. The bottom play/pause zone widens it so a tap
    // landing slightly left/right of the icon still hits instead of falling through to the
    // player's background collapse-on-tap and dropping to the mini player.
    hitWidth: Dp = size,
    hitHeight: Dp = size,
    // Nudges the zone off its raw edge-aligned spot, in sync with the other 3 zones, so the ring
    // of buttons reads as a slightly wider circle centered in the gray band.
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val interactionModifier = if (onLongClick == null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
    } else {
        Modifier.starSoundFolioCombinedClickable(
            interactionSource = interactionSource,
            enabled = enabled,
            onClick = onClick,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick,
        )
    }
    Box(
        modifier =
            Modifier.align(alignment)
                .padding(edgeInset)
                .offset(x = offsetX, y = offsetY)
                .size(width = hitWidth, height = hitHeight)
                .then(interactionModifier),
        // Anchor the icon to the zone's own edge so a widened hit box grows inward (toward the
        // wheel center) without shifting the icon off its spot.
        contentAlignment = alignment,
    ) {
        Box(
            modifier =
                Modifier.size(size)
                    .pressScale(interactionSource, pressedScale = 0.88f),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
    }
}

@Composable
internal fun IridePlayerDialMenu(onDismiss: () -> Unit) {
    val actionValue by rememberPreference(PlayerWheelActionKey, PlayerWheelAction.RADIO.preferenceValue)
    val currentAction = PlayerWheelAction.fromPreferenceValue(actionValue)
    val preferences = LocalContext.current.dataStore
    val scope = rememberMenuActionScope()
    StarSoundFolioContextMenu(
        items = PlayerWheelAction.entries.map { action ->
            val label = when (action) {
                PlayerWheelAction.RADIO -> R.string.radio
                PlayerWheelAction.SHUFFLE -> R.string.shuffle
                PlayerWheelAction.REPEAT -> R.string.repeat
            }
            folioMenuAction(
                label = label,
                icon = bottomActionIcon(action, Player.REPEAT_MODE_ONE, minimal = true),
                onClick = {
                    scope.launch {
                        preferences.edit { it[PlayerWheelActionKey] = action.preferenceValue }
                    }
                },
                selected = currentAction == action,
                section = 0,
            )
        },
        onDismiss = onDismiss,
        useSongActionPolicy = false,
    )
}

private fun bottomActionIcon(action: PlayerWheelAction, repeatMode: Int, minimal: Boolean): Int =
    when (action) {
        PlayerWheelAction.RADIO -> if (minimal) R.drawable.ic_iride_minimal_radio else R.drawable.radio
        PlayerWheelAction.SHUFFLE -> R.drawable.shuffle
        PlayerWheelAction.REPEAT ->
            if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.repeat_one else R.drawable.repeat
    }
