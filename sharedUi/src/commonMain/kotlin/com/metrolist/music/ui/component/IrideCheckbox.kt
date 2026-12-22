package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.LocalReducedMotion
import com.metrolist.music.ui.utils.pressScale

/** Pass the row's interaction source and a null callback when the row owns the toggle. */
@Composable
fun IrideCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.textPrimary,
    size: Dp = 22.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    IrideTriStateCheckbox(
        state = if (checked) ToggleableState.On else ToggleableState.Off,
        onClick = onCheckedChange?.let { change -> { change(!checked) } },
        modifier = modifier,
        enabled = enabled,
        color = color,
        size = size,
        interactionSource = interactionSource,
    )
}

@Composable
fun IrideTriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.textPrimary,
    size: Dp = 22.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState(
        if (state == ToggleableState.Off) 0f else 1f,
        tween(if (reduced) 0 else 210, easing = IrideMotion.EaseOutQuart),
        label = "Selection fill",
    )
    val dash by animateFloatAsState(
        if (state == ToggleableState.Indeterminate) 1f else 0f,
        tween(if (reduced) 0 else 180),
        label = "Partial selection",
    )
    val shape = remember(size) { FolioShape(size * 0.39f) }
    val ink = if (color.luminance() > 0.179f) Color.Black else Color.White
    val target = if (onClick == null) Modifier else Modifier
        .minimumInteractiveComponentSize()
        .triStateToggleable(
            state = state,
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Checkbox,
            onClick = onClick,
        )
    Box(modifier.then(target), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.size(size)
                .pressScale(interactionSource, pressedScale = 0.84f)
                .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
                .background(color.copy(alpha = progress), shape)
                .border(1.7.dp, color.copy(alpha = 0.66f + 0.34f * progress), shape),
        ) {
            val reveal = ((progress - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (reveal == 0f) return@Canvas
            val side = this.size.minDimension
            val start = Offset(0.24f, 0.5f) * side
            val bend = lerp(Offset(0.43f, 0.69f), Offset(0.43f, 0.5f), dash) * side
            val end = lerp(Offset(0.76f, 0.32f), Offset(0.76f, 0.5f), dash) * side
            drawLine(ink, start, lerp(start, bend, (reveal / 0.36f).coerceAtMost(1f)), side * 0.105f, StrokeCap.Round)
            if (reveal > 0.36f) {
                drawLine(ink, bend, lerp(bend, end, (reveal - 0.36f) / 0.64f), side * 0.105f, StrokeCap.Round)
            }
        }
    }
}
