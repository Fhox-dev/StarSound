/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.metrolist.music.shared.ui.IrideDesignTokens

// Follow the artwork contrast on tinted pages and use a soft grey on light surfaces.
private val placeholderInk: Color
    @Composable get() {
        val foreground = LocalArtworkContentColor.current ?: MaterialTheme.colorScheme.onSurface
        return if (foreground.luminance() > 0.5f) Color.White else Color(0xFF647082)
    }

val IrideArtworkPlaceholderColor: Color
    @Composable get() = placeholderInk.copy(alpha = IrideDesignTokens.ArtworkPlaceholderOpacity)

val IrideTitlePlaceholderColor: Color
    @Composable get() = placeholderInk.copy(alpha = IrideDesignTokens.TextPlaceholderOpacity)

val IrideSubtitlePlaceholderColor: Color
    @Composable get() = placeholderInk.copy(alpha = IrideDesignTokens.SubtitlePlaceholderOpacity)

@Composable
fun ArtworkPlaceholder(
    modifier: Modifier = Modifier,
    color: Color = IrideArtworkPlaceholderColor,
) {
    Box(modifier = modifier.background(color))
}
