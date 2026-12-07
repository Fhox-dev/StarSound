/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import com.metrolist.music.R

@Composable
internal fun ArtworkPlaceholder(
    modifier: Modifier = Modifier,
    artistArtwork: Boolean = false,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val iconTint = lerp(backgroundColor, MaterialTheme.colorScheme.onSurface, 0.06f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(backgroundColor),
    ) {
        Icon(
            painter = painterResource(if (artistArtwork) R.drawable.artist else R.drawable.music_note),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.fillMaxSize(0.46f).graphicsLayer {
                scaleX = 3.8f
                scaleY = 3.8f
                if (!artistArtwork) rotationZ = -18f
            },
        )
    }
}
