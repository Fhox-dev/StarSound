/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.rememberReducedMotion

/**
 * Drop-in replacement for Material 3's [Switch]. Falls through to the stock [Switch] unless New
 * Iride UI is on, in which case it renders a flat monochrome pill (white fill/border on black,
 * no Material color) matching the rest of the New Iride UI settings styling.
 */
@Composable
fun IrideSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbContent: (@Composable () -> Unit)? = null,
) {
    val trackWidth = 42.dp
    val trackHeight = 24.dp
    val thumbSize = 18.dp
    val inset = 3.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - inset else inset,
        label = "irideSwitchThumbOffset",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onCheckedChange == null) {
        Modifier
    } else {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
        ) { onCheckedChange(!checked) }
    }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .background(if (checked) MaterialTheme.colorScheme.textPrimary else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (checked) Color.Transparent
                else MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.4f),
                shape = CircleShape,
            )
            .then(clickModifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(
                    if (checked) MaterialTheme.colorScheme.background
                    else MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.85f)
                ),
        )
    }
}

/**
 * Drop-in replacement for Material 3's [Slider]. Falls through to the stock [Slider] unless New
 * Iride UI is on, in which case it renders a hairline white track with a small square-cut thumb
 * instead of the Material pill track, matching the rest of the New Iride UI settings styling.
 */
@Composable
fun IrideSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    animateInteraction: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val animated = animateInteraction && !rememberReducedMotion()
    val trackHeight = if (animateInteraction) {
        val pressed by interactionSource.collectIsPressedAsState()
        val dragged by interactionSource.collectIsDraggedAsState()
        val height by animateDpAsState(
            targetValue = if (enabled && (pressed || dragged)) 6.dp else 2.dp,
            animationSpec = if (animated) {
                tween(220, easing = CubicBezierEasing(0.5f, 0.2f, 0.4f, 1f))
            } else {
                snap()
            },
            label = "irideSliderTrackHeight",
        )
        height
    } else {
        2.dp
    }

    val rangeWidth = valueRange.endInclusive - valueRange.start
    fun fractionFor(sliderValue: Float): Float =
        if (rangeWidth > 0) ((sliderValue - valueRange.start) / rangeWidth).coerceIn(0f, 1f) else 0f

    val animatedFraction = if (animated) {
        animateFloatAsState(fractionFor(value), tween(100), label = "irideSliderProgress")
    } else {
        null
    }
    var trackWidth by remember { mutableIntStateOf(0) }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.alpha(if (enabled) 1f else 0.35f),
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        interactionSource = interactionSource,
        onValueChangeFinished = onValueChangeFinished,
        thumb = { sliderState ->
            // Slider retains snapped placement, gesture handling, and accessibility.
            val visualOffset = if (animatedFraction != null) {
                Modifier.graphicsLayer {
                    translationX = (animatedFraction.value - fractionFor(sliderState.value)) * trackWidth * direction
                }
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .then(visualOffset)
                    .clip(FolioShape(3.dp))
                    .background(MaterialTheme.colorScheme.textPrimary),
            )
        },
        track = { sliderState ->
            val fraction = animatedFraction?.value ?: fractionFor(sliderState.value)
            val measureTrack = if (animated) Modifier.onSizeChanged { trackWidth = it.width } else Modifier
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .then(measureTrack)
                    .clip(FolioShape(1.dp))
                    .background(MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.2f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.9f)),
                )
            }
        },
    )
}
