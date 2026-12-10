package com.metrolist.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.metrolist.music.shared.ui.IrideDesignTokens
import kotlin.test.Test
import kotlin.test.assertEquals

class IrideColorSchemeTest {
    @Test
    fun darkPaletteOverridesOnlyNeutralRoles() {
        val accent = Color(0xFFED5564)
        val result = darkColorScheme(primary = accent).withIrideNeutralSurfaces(darkTheme = true)

        assertEquals(IrideDesignTokens.DarkBackground, result.background)
        assertEquals(IrideDesignTokens.DarkSurface, result.surface)
        assertEquals(IrideDesignTokens.DarkOnSurface, result.onSurface)
        assertEquals(accent, result.primary)
    }

    @Test
    fun lightPaletteOverridesOnlyNeutralRoles() {
        val accent = Color(0xFFED5564)
        val result = lightColorScheme(primary = accent).withIrideNeutralSurfaces(darkTheme = false)

        assertEquals(IrideDesignTokens.LightBackground, result.background)
        assertEquals(IrideDesignTokens.LightSurface, result.surface)
        assertEquals(IrideDesignTokens.LightOnSurface, result.onSurface)
        assertEquals(accent, result.primary)
    }
}