package com.metrolist.music.ui.theme

import androidx.compose.ui.graphics.Color
import com.metrolist.music.shared.model.PlayerBackgroundStyle
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerSliderColorsTest {
    @Test
    fun defaultBackdropUsesThemeOutlineWithExistingAlpha() {
        val outline = Color(0xFF123456)
        assertEquals(
            outline.copy(alpha = 0.4f),
            playerSliderInactiveTrackColor(PlayerBackgroundStyle.DEFAULT, true, outline, Color.White),
        )
        assertEquals(
            Color.Black.copy(alpha = 0.3f),
            playerSliderInactiveTrackColor(PlayerBackgroundStyle.DEFAULT, false, outline, Color.Black),
        )
    }

    @Test
    fun artworkBackdropsUseWhiteTrackWithExistingAlpha() {
        PlayerBackgroundStyle.entries
            .filterNot { it == PlayerBackgroundStyle.DEFAULT }
            .forEach { style ->
                assertEquals(
                    Color.White.copy(alpha = 0.4f),
                    playerSliderInactiveTrackColor(style, false, Color.Black, Color.Black),
                )
            }
    }
}