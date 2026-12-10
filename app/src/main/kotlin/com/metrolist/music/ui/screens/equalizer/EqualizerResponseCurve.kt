package com.metrolist.music.ui.screens.equalizer

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.eq.data.ParametricEQBand
import com.metrolist.music.ui.theme.textPrimary

/** Android theme adapter for the shared EQ response renderer. */
@Composable
fun EqualizerResponseCurve(
    bands: List<ParametricEQBand>,
    bassBoostDb: Double,
    preampDb: Double,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    height: Dp = 128.dp,
    lineColor: Color = MaterialTheme.colorScheme.textPrimary,
) {
    IrideEqualizerResponseCurve(
        bands = bands,
        bassBoostDb = bassBoostDb,
        preampDb = preampDb,
        selectedIndex = selectedIndex,
        lineColor = lineColor,
        modifier = modifier,
        height = height,
    )
}
