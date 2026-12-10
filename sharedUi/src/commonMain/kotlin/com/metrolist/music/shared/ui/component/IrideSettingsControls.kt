package com.metrolist.music.shared.ui.component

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens

@Composable
fun IrideSharedSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean,
    activeTrackColor: Color,
    inactiveTrackBorderColor: Color,
    checkedThumbColor: Color,
    uncheckedThumbColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackWidth = IrideDesignTokens.SettingsSwitchTrackWidth
    val trackHeight = IrideDesignTokens.SettingsSwitchTrackHeight
    val thumbSize = IrideDesignTokens.SettingsSwitchThumbSize
    val inset = IrideDesignTokens.SettingsSwitchInset
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - inset else inset,
        label = "irideSwitchThumbOffset",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onCheckedChange == null) Modifier else {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
        ) { onCheckedChange(!checked) }
    }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .alpha(if (enabled) 1f else IrideDesignTokens.SettingsControlDisabledOpacity)
            .clip(SwitchShape)
            .background(if (checked) activeTrackColor else Color.Transparent)
            .border(
                width = IrideDesignTokens.SettingsSwitchBorderWidth,
                color = if (checked) Color.Transparent else inactiveTrackBorderColor,
                shape = SwitchShape,
            )
            .then(clickModifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(SwitchShape)
                .background(if (checked) checkedThumbColor else uncheckedThumbColor),
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun IrideSharedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    animateInteraction: Boolean = false,
    reducedMotion: Boolean,
    textPrimaryColor: Color,
    thumbShape: Shape,
    trackShape: Shape,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val animated = animateInteraction && !reducedMotion
    val trackHeight = if (animateInteraction) {
        val pressed by interactionSource.collectIsPressedAsState()
        val dragged by interactionSource.collectIsDraggedAsState()
        animateDpAsState(
            targetValue = if (enabled && (pressed || dragged)) {
                IrideDesignTokens.SettingsSliderPressedTrackHeight
            } else {
                IrideDesignTokens.SettingsSliderIdleTrackHeight
            },
            animationSpec = if (animated) {
                tween(
                    IrideDesignTokens.SettingsSliderTrackAnimationMillis,
                    easing = CubicBezierEasing(
                        IrideDesignTokens.SettingsSliderTrackEasingX1,
                        IrideDesignTokens.SettingsSliderTrackEasingY1,
                        IrideDesignTokens.SettingsSliderTrackEasingX2,
                        IrideDesignTokens.SettingsSliderTrackEasingY2,
                    ),
                )
            } else {
                snap()
            },
            label = "irideSliderTrackHeight",
        ).value
    } else {
        IrideDesignTokens.SettingsSliderIdleTrackHeight
    }

    val rangeWidth = valueRange.endInclusive - valueRange.start
    fun fractionFor(sliderValue: Float): Float =
        if (rangeWidth > 0) ((sliderValue - valueRange.start) / rangeWidth).coerceIn(0f, 1f) else 0f

    val animatedFraction = if (animated) {
        animateFloatAsState(
            fractionFor(value),
            tween(IrideDesignTokens.SettingsSliderProgressAnimationMillis),
            label = "irideSliderProgress",
        )
    } else {
        null
    }
    var trackWidth by remember { mutableIntStateOf(0) }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.alpha(
            if (enabled) 1f else IrideDesignTokens.SettingsControlDisabledOpacity
        ),
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        interactionSource = interactionSource,
        onValueChangeFinished = onValueChangeFinished,
        thumb = { sliderState ->
            val visualOffset = if (animatedFraction != null) {
                Modifier.graphicsLayer {
                    translationX = (animatedFraction.value - fractionFor(sliderState.value)) * trackWidth * direction
                }
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .size(IrideDesignTokens.SettingsSliderThumbSize)
                    .then(visualOffset)
                    .clip(thumbShape)
                    .background(textPrimaryColor),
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
                    .clip(trackShape)
                    .background(textPrimaryColor.copy(alpha = IrideDesignTokens.SettingsSliderInactiveTrackOpacity)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(textPrimaryColor.copy(alpha = IrideDesignTokens.SettingsSliderActiveTrackOpacity)),
                )
            }
        },
    )
}

private val SwitchShape = androidx.compose.foundation.shape.CircleShape
