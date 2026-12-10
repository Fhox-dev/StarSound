/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable

val AppTypography: Typography
    @Composable get() = createIrideTypography(
        displayFontFamily = SatoshiFontFamily,
        bodyFontFamily = IBMPlexMonoFontFamily,
    )
