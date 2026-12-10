/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.IrideDesignTokens

// TODO: Define or import actual M3 Expressive font families if needed.

fun createIrideTypography(displayFontFamily: FontFamily, bodyFontFamily: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.DisplayLargeFontSize,
        lineHeight = IrideDesignTokens.DisplayLargeLineHeight,
        letterSpacing = IrideDesignTokens.DisplayLargeLetterSpacing
    ),
    displayMedium = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.DisplayMediumFontSize,
        lineHeight = IrideDesignTokens.DisplayMediumLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    displaySmall = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.DisplaySmallFontSize,
        lineHeight = IrideDesignTokens.DisplaySmallLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    headlineLarge = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.HeadlineLargeFontSize,
        lineHeight = IrideDesignTokens.HeadlineLargeLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    headlineMedium = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.HeadlineMediumFontSize,
        lineHeight = IrideDesignTokens.HeadlineMediumLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    headlineSmall = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.HeadlineSmallFontSize,
        lineHeight = IrideDesignTokens.HeadlineSmallLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    titleLarge = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.TitleLargeFontSize,
        lineHeight = IrideDesignTokens.TitleLargeLineHeight,
        letterSpacing = IrideDesignTokens.ZeroLetterSpacing
    ),
    titleMedium = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.MediumFontWeight,
        fontSize = IrideDesignTokens.TitleMediumFontSize,
        lineHeight = IrideDesignTokens.TitleMediumLineHeight,
        letterSpacing = IrideDesignTokens.TitleMediumLetterSpacing
    ),
    titleSmall = TextStyle(
        fontFamily = displayFontFamily,
        fontWeight = IrideDesignTokens.MediumFontWeight,
        fontSize = IrideDesignTokens.TitleSmallFontSize,
        lineHeight = IrideDesignTokens.TitleSmallLineHeight,
        letterSpacing = IrideDesignTokens.TitleSmallLetterSpacing
    ),
    bodyLarge = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.BodyLargeFontSize,
        lineHeight = IrideDesignTokens.BodyLargeLineHeight,
        letterSpacing = IrideDesignTokens.BodyLargeLetterSpacing
    ),
    bodyMedium = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.BodyMediumFontSize,
        lineHeight = IrideDesignTokens.BodyMediumLineHeight,
        letterSpacing = IrideDesignTokens.BodyMediumLetterSpacing
    ),
    bodySmall = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.RegularFontWeight,
        fontSize = IrideDesignTokens.BodySmallFontSize,
        lineHeight = IrideDesignTokens.BodySmallLineHeight,
        letterSpacing = IrideDesignTokens.BodySmallLetterSpacing
    ),
    labelLarge = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.MediumFontWeight,
        fontSize = IrideDesignTokens.LabelLargeFontSize,
        lineHeight = IrideDesignTokens.LabelLargeLineHeight,
        letterSpacing = IrideDesignTokens.LabelLargeLetterSpacing
    ),
    labelMedium = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.MediumFontWeight,
        fontSize = IrideDesignTokens.LabelMediumFontSize,
        lineHeight = IrideDesignTokens.LabelMediumLineHeight,
        letterSpacing = IrideDesignTokens.LabelMediumLetterSpacing
    ),
    labelSmall = TextStyle(
        fontFamily = bodyFontFamily,
        fontWeight = IrideDesignTokens.MediumFontWeight,
        fontSize = IrideDesignTokens.LabelSmallFontSize,
        lineHeight = IrideDesignTokens.LabelSmallLineHeight,
        letterSpacing = IrideDesignTokens.LabelSmallLetterSpacing
    )
)
