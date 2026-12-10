/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.metrolist.music.shared.model.PlayerBackgroundStyle

/** Shared color configuration used by all player slider styles. */
object PlayerSliderColors {
    @Composable
    fun getSliderColors(
        activeColor: Color,
        playerBackground: PlayerBackgroundStyle,
        useDarkTheme: Boolean,
    ): SliderColors {
        val inactiveTrackColor = playerSliderInactiveTrackColor(
            playerBackground = playerBackground,
            useDarkTheme = useDarkTheme,
            outlineColor = MaterialTheme.colorScheme.outline,
            onSurfaceColor = MaterialTheme.colorScheme.onSurface,
        )
        return SliderDefaults.colors(
            activeTrackColor = activeColor,
            activeTickColor = activeColor,
            thumbColor = activeColor,
            inactiveTrackColor = inactiveTrackColor,
            disabledActiveTrackColor = activeColor,
            disabledInactiveTrackColor = inactiveTrackColor,
            disabledThumbColor = activeColor,
        )
    }
}

internal fun playerSliderInactiveTrackColor(
    playerBackground: PlayerBackgroundStyle,
    useDarkTheme: Boolean,
    outlineColor: Color,
    onSurfaceColor: Color,
): Color = when (playerBackground) {
    PlayerBackgroundStyle.DEFAULT -> {
        if (useDarkTheme) outlineColor.copy(alpha = 0.4f) else onSurfaceColor.copy(alpha = 0.3f)
    }
    PlayerBackgroundStyle.BLUR,
    PlayerBackgroundStyle.GRADIENT,
    PlayerBackgroundStyle.ANIMATED_GRADIENT,
    PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT,
    -> Color.White.copy(alpha = 0.4f)
}