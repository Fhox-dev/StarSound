/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.textSecondary

@Composable
fun SharedAlbumArtistSupport(
    label: String,
    wordmark: Painter,
    wordmarkDescription: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 56.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            modifier = Modifier.widthIn(max = 176.dp),
            color = colorScheme.textSecondary,
            style = MaterialTheme.typography.labelSmall.copy(lineBreak = LineBreak.Heading),
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .size(width = 96.dp, height = 48.dp)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Image(
                painter = wordmark,
                contentDescription = wordmarkDescription,
                modifier = Modifier.size(width = 64.dp, height = 22.dp),
                colorFilter = if (colorScheme.surface.luminance() < 0.3f) {
                    ColorFilter.tint(colorScheme.textSecondary)
                } else {
                    null
                },
            )
        }
    }
}
