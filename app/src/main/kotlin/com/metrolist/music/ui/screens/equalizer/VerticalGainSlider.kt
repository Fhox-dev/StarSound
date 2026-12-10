package com.metrolist.music.ui.screens.equalizer

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import androidx.compose.ui.unit.sp

/** Android typography/color and locale adapter for the shared EQ gain slider. */
@Composable
fun VerticalGainSlider(
    value: Double,
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onValueChange: (Double) -> Unit,
    onValueClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.textPrimary,
) {
    val valueStyle = LocalTextStyle.current.merge(
        TextStyle(
            fontFamily = IBMPlexMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
        ),
    )
    val labelStyle = LocalTextStyle.current.merge(
        TextStyle(fontFamily = IBMPlexMonoFontFamily, fontSize = 9.sp),
    )
    IrideVerticalGainSlider(
        value = value,
        valueText = EqCurve.formatGain(value),
        label = label,
        selected = selected,
        onSelect = onSelect,
        onValueChange = onValueChange,
        onValueClick = onValueClick,
        accent = accent,
        labelColor = MaterialTheme.colorScheme.textSecondary,
        valueTextStyle = valueStyle,
        labelTextStyle = labelStyle,
        modifier = modifier,
    )
}
