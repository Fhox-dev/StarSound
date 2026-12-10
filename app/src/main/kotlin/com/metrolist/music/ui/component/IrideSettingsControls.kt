/** Metrolist Project (C) 2026 | GPL-3.0 */
package com.metrolist.music.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.component.IrideSharedSlider
import com.metrolist.music.shared.ui.component.IrideSharedSwitch
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.rememberReducedMotion

/** Android theme and motion-preference adapter for the shared switch control. */
@Composable
fun IrideSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") thumbContent: (@Composable () -> Unit)? = null,
) {
    val textPrimary = MaterialTheme.colorScheme.textPrimary
    IrideSharedSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        activeTrackColor = textPrimary,
        inactiveTrackBorderColor = textPrimary.copy(alpha = 0.4f),
        checkedThumbColor = MaterialTheme.colorScheme.background,
        uncheckedThumbColor = textPrimary.copy(alpha = 0.85f),
        modifier = modifier,
    )
}

/** Android theme, shape and motion-preference adapter for the shared slider. */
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
    IrideSharedSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        animateInteraction = animateInteraction,
        reducedMotion = rememberReducedMotion(),
        textPrimaryColor = MaterialTheme.colorScheme.textPrimary,
        thumbShape = FolioShape(3.dp),
        trackShape = FolioShape(1.dp),
    )
}
