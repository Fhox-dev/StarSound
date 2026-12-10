package com.metrolist.music.ui.component

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.SatoshiFontFamily

data class FolioDisplayHeadings(val page: TextStyle, val shelf: TextStyle)

val LocalFolioDisplayHeadings = staticCompositionLocalOf<FolioDisplayHeadings?> { null }
val LocalFolioTypewriterFont = staticCompositionLocalOf<FontFamily?> { null }

@Composable
fun folioTypewriterFontFamily(): FontFamily =
    LocalFolioTypewriterFont.current ?: IBMPlexMonoFontFamily

/** Two coordinated roles, scoped to the Home experiment rather than the application theme. */
enum class FolioHomeTypeRole {
    Typewriter,
    Display,
}

@Composable
fun TextStyle.homeType(role: FolioHomeTypeRole): TextStyle =
    when (role) {
        FolioHomeTypeRole.Typewriter ->
            copy(
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = FontWeight.Normal,
                textGeometricTransform = TextGeometricTransform(),
            )
        FolioHomeTypeRole.Display ->
            copy(
                fontFamily = SatoshiFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize * IrideDesignTokens.FolioSatoshiTextHeightScale,
                textGeometricTransform = TextGeometricTransform(),
            )
    }

@Composable
fun Typography.homeTypewriter(): Typography =
    copy(
        displayLarge = displayLarge.homeType(FolioHomeTypeRole.Typewriter),
        displayMedium = displayMedium.homeType(FolioHomeTypeRole.Typewriter),
        displaySmall = displaySmall.homeType(FolioHomeTypeRole.Typewriter),
        headlineLarge = headlineLarge.homeType(FolioHomeTypeRole.Typewriter),
        headlineMedium = headlineMedium.homeType(FolioHomeTypeRole.Typewriter),
        headlineSmall = headlineSmall.homeType(FolioHomeTypeRole.Typewriter),
        titleLarge = titleLarge.homeType(FolioHomeTypeRole.Typewriter),
        titleMedium = titleMedium.homeType(FolioHomeTypeRole.Typewriter),
        titleSmall = titleSmall.homeType(FolioHomeTypeRole.Typewriter),
        bodyLarge = bodyLarge.homeType(FolioHomeTypeRole.Typewriter),
        bodyMedium = bodyMedium.homeType(FolioHomeTypeRole.Typewriter),
        bodySmall = bodySmall.homeType(FolioHomeTypeRole.Typewriter),
        labelLarge = labelLarge.homeType(FolioHomeTypeRole.Typewriter),
        labelMedium = labelMedium.homeType(FolioHomeTypeRole.Typewriter),
        labelSmall = labelSmall.homeType(FolioHomeTypeRole.Typewriter),
    )

@Composable
fun createFolioDisplayHeadings(typography: Typography): FolioDisplayHeadings =
    FolioDisplayHeadings(
        page =
            typography.headlineLarge
                .homeType(FolioHomeTypeRole.Display)
                .copy(
                    fontSize = IrideDesignTokens.FolioHomePageHeadingFontSize * IrideDesignTokens.FolioSatoshiTextHeightScale,
                    lineHeight = IrideDesignTokens.FolioHomePageHeadingLineHeight,
                    letterSpacing = IrideDesignTokens.FolioHomePageHeadingLetterSpacing,
                ),
        shelf =
            typography.titleMedium
                .homeType(FolioHomeTypeRole.Display)
                .copy(
                    fontSize = IrideDesignTokens.FolioHomeShelfHeadingFontSize * IrideDesignTokens.FolioSatoshiTextHeightScale,
                    lineHeight = IrideDesignTokens.FolioHomeShelfHeadingLineHeight,
                    letterSpacing = IrideDesignTokens.ZeroLetterSpacing,
                    textGeometricTransform = TextGeometricTransform(
                        scaleX = IrideDesignTokens.FolioHomeShelfHeadingScaleX,
                    ),
                ),
    )
