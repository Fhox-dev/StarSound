package com.metrolist.music.ui.component

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.strokeHairline

@Composable
fun Modifier.starSoundFolioPanelBorder(shape: Shape, progress: Float = 1f): Modifier {
    val stroke = MaterialTheme.colorScheme.strokeHairline
    return border(
        IrideDesignTokens.PanelBorderWidth,
        stroke.copy(alpha = stroke.alpha * progress),
        shape,
    )
}
