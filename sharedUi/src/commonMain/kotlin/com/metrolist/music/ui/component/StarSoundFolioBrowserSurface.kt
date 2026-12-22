package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import com.metrolist.music.ui.theme.IrideShapes

/** Browser content uses the same rounded tonal surface as Iride settings. */
@Composable
fun StarSoundFolioBrowserSurface(
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = IrideShapes.Controls
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .starSoundFolioPanelBorder(shape),
        content = content,
    )
}
