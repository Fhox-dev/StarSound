package com.metrolist.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.utils.LocalReducedMotion

private const val ForceDarkTheme = true

/** Shared color resolver for Compose hosts without Android's wallpaper color API. */
@Composable
fun IrideSharedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeColor: Color = IrideDesignTokens.DefaultAccent,
    reducedMotion: Boolean = LocalReducedMotion.current,
    content: @Composable () -> Unit,
) {
    val dark = darkTheme || ForceDarkTheme
    val colorScheme: ColorScheme = rememberDynamicColorScheme(
        seedColor = themeColor,
        isDark = dark,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = PaletteStyle.TonalSpot,
    )
    IrideThemeProvider(
        baseColorScheme = colorScheme,
        darkTheme = dark,
        reducedMotion = reducedMotion,
        content = content,
    )
}
