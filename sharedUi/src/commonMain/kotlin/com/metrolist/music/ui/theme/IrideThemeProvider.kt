package com.metrolist.music.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.metrolist.music.ui.utils.LocalReducedMotion
import com.metrolist.music.ui.component.shimmer.IrideShimmerTheme
import com.valentinilk.shimmer.LocalShimmerTheme

/** Applies Iride's shared surfaces, shapes and typography around platform-resolved colors. */
@Composable
fun IrideThemeProvider(
    baseColorScheme: ColorScheme,
    darkTheme: Boolean,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(baseColorScheme, darkTheme) {
        baseColorScheme.withIrideNeutralSurfaces(darkTheme)
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalShimmerTheme provides IrideShimmerTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = IrideShapes.Folio,
            typography = AppTypography,
            content = content,
        )
    }
}
