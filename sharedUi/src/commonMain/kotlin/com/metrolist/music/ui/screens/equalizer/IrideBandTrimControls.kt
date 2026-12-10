package com.metrolist.music.ui.screens.equalizer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.metrolist.music.eq.data.ParametricEQBand
import com.metrolist.music.shared.logic.eq.EqEditorProfilePolicy

/** Shared layout and logarithmic mappings for selected-band frequency and Q controls. */
@Composable
fun IrideBandTrimControls(
    index: Int,
    bands: List<ParametricEQBand>,
    selectedBandLabel: String,
    resetLabel: String,
    frequencyLabel: String,
    frequencyValueText: String,
    qFactorLabel: String,
    qValueText: String,
    primaryColor: Color,
    secondaryColor: Color,
    headerStyle: TextStyle,
    resetStyle: TextStyle,
    valueStyle: TextStyle,
    slider: @Composable (Float, (Float) -> Unit, Modifier) -> Unit,
    onFrequencyChange: (Int, Double) -> Unit,
    onQChange: (Int, Double) -> Unit,
    onReset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (index !in bands.indices) return
    val band = bands[index]
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = selectedBandLabel,
                style = headerStyle.copy(color = primaryColor.copy(alpha = 0.9f)),
                modifier = Modifier.weight(1f),
            )
            BasicText(
                text = resetLabel,
                style = resetStyle.copy(color = secondaryColor),
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onReset(index) }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            )
        }
        TrimSliderRow(
            label = frequencyLabel,
            valueText = frequencyValueText,
            sliderValue = EqEditorProfilePolicy.frequencyFraction(index, band.frequency),
            valueStyle = valueStyle,
            secondaryColor = secondaryColor,
            primaryColor = primaryColor,
            slider = slider,
            onSliderChange = { fraction ->
                onFrequencyChange(index, EqEditorProfilePolicy.frequencyAtFraction(index, fraction))
            },
        )
        Spacer(Modifier.height(6.dp))
        TrimSliderRow(
            label = qFactorLabel,
            valueText = qValueText,
            sliderValue = EqEditorProfilePolicy.qFraction(band.q),
            valueStyle = valueStyle,
            secondaryColor = secondaryColor,
            primaryColor = primaryColor,
            slider = slider,
            onSliderChange = { fraction ->
                onQChange(index, EqEditorProfilePolicy.qAtFraction(fraction))
            },
        )
    }
}

@Composable
private fun TrimSliderRow(
    label: String,
    valueText: String,
    sliderValue: Float,
    valueStyle: TextStyle,
    secondaryColor: Color,
    primaryColor: Color,
    slider: @Composable (Float, (Float) -> Unit, Modifier) -> Unit,
    onSliderChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = label, style = valueStyle.copy(color = secondaryColor))
            Spacer(Modifier.weight(1f))
            BasicText(text = valueText, style = valueStyle.copy(color = primaryColor))
        }
        slider(sliderValue, onSliderChange, Modifier.padding(top = 2.dp))
    }
}
