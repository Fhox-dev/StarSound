package com.metrolist.music.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Applies Iride's shared surfaces, shapes and typography around platform-resolved colors. */
@Composable
fun IrideThemeProvider(
    baseColorScheme: ColorScheme,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(baseColorScheme, darkTheme) {
        baseColorScheme.withIrideNeutralSurfaces(darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = IrideShapes.Folio,
        typography = AppTypography,
        content = content,
    )
}
