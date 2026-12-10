package com.metrolist.music.ui.theme

import androidx.compose.material3.ColorScheme
import com.metrolist.music.shared.ui.IrideDesignTokens

/** Keeps generated accent roles while applying Iride's monochrome surface palette. */
fun ColorScheme.withIrideNeutralSurfaces(darkTheme: Boolean): ColorScheme =
    if (darkTheme) {
        copy(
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
        copy(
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