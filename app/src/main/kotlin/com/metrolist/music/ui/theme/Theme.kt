/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val DefaultThemeColor = IrideDesignTokens.DefaultAccent

/**
 * Kill-switch for the light theme: implementation is complete but hidden from
 * settings until polished. While true, every theme resolver locks to dark
 * regardless of the stored DarkMode preference.
 */
const val ForceDarkTheme = true

@Composable
fun IrideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = darkTheme || ForceDarkTheme
    val useSystemDynamicColor = (themeColor == DefaultThemeColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)

    val baseColorScheme = if (useSystemDynamicColor) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        rememberDynamicColorScheme(
            seedColor = themeColor,
            isDark = dark,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            style = PaletteStyle.TonalSpot
        )
    }

    // Neutral surfaces mirror the app's monochrome identity; accent roles
    // (primary/secondary/tertiary) are kept from the generated base scheme.
    val colorScheme = remember(baseColorScheme, dark) {
        if (dark) {
            baseColorScheme.copy(
                background = IrideDesignTokens.DarkBackground,
                onBackground = IrideDesignTokens.DarkOnBackground,
                surface = IrideDesignTokens.DarkSurface,
                onSurface = IrideDesignTokens.DarkOnSurface,
                surfaceVariant = IrideDesignTokens.DarkSurfaceVariant,
                onSurfaceVariant = IrideDesignTokens.DarkOnSurfaceVariant,
                surfaceContainerLowest = IrideDesignTokens.DarkSurfaceContainerLowest,
                surfaceContainerLow = IrideDesignTokens.DarkSurfaceContainerLow,
                surfaceContainer = IrideDesignTokens.DarkSurfaceContainer,
                surfaceContainerHigh = IrideDesignTokens.DarkSurfaceContainerHigh,
                surfaceContainerHighest = IrideDesignTokens.DarkSurfaceContainerHighest,
                inverseSurface = IrideDesignTokens.DarkInverseSurface,
                inverseOnSurface = IrideDesignTokens.DarkInverseOnSurface,
                outline = IrideDesignTokens.DarkOutline,
                outlineVariant = IrideDesignTokens.DarkOutlineVariant,
                scrim = IrideDesignTokens.DarkScrim,
                surfaceBright = IrideDesignTokens.DarkSurfaceBright,
                surfaceDim = IrideDesignTokens.DarkSurfaceDim,
            )
        } else {
            baseColorScheme.copy(
                background = IrideDesignTokens.LightBackground,
                onBackground = IrideDesignTokens.LightOnBackground,
                surface = IrideDesignTokens.LightSurface,
                onSurface = IrideDesignTokens.LightOnSurface,
                surfaceVariant = IrideDesignTokens.LightSurfaceVariant,
                onSurfaceVariant = IrideDesignTokens.LightOnSurfaceVariant,
                surfaceContainerLowest = IrideDesignTokens.LightSurfaceContainerLowest,
                surfaceContainerLow = IrideDesignTokens.LightSurfaceContainerLow,
                surfaceContainer = IrideDesignTokens.LightSurfaceContainer,
                surfaceContainerHigh = IrideDesignTokens.LightSurfaceContainerHigh,
                surfaceContainerHighest = IrideDesignTokens.LightSurfaceContainerHighest,
                inverseSurface = IrideDesignTokens.LightInverseSurface,
                inverseOnSurface = IrideDesignTokens.LightInverseOnSurface,
                outline = IrideDesignTokens.LightOutline,
                outlineVariant = IrideDesignTokens.LightOutlineVariant,
                scrim = IrideDesignTokens.LightScrim,
                surfaceBright = IrideDesignTokens.LightSurfaceBright,
                surfaceDim = IrideDesignTokens.LightSurfaceDim,
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = FolioShapes,
        typography = AppTypography,
        content = content
    )
}

private val FolioShapes = Shapes(
    extraSmall = FolioShape(IrideDesignTokens.FolioExtraSmallCorner),
    small = FolioShape(IrideDesignTokens.FolioSmallCorner),
    medium = FolioShape(IrideDesignTokens.FolioMediumCorner),
    large = FolioShape(IrideDesignTokens.FolioLargeCorner),
    extraLarge = FolioShape(IrideDesignTokens.FolioExtraLargeCorner),
)

suspend fun Bitmap.extractThemeColor(): Color = withContext(Dispatchers.Default) {
    val colorsToPopulation = Palette.from(this@extractThemeColor)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    Color(rankedColors.first())
}

suspend fun Bitmap.extractGradientColors(): List<Color> = withContext(Dispatchers.Default) {
    val extractedColors = Palette.from(this@extractGradientColors)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val orderedColors = Score.score(extractedColors, 2, 0xff4285f4.toInt(), true)
        .sortedByDescending { Color(it).luminance() }
    if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF595959), Color(0xFF0D0D0D))
}

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
