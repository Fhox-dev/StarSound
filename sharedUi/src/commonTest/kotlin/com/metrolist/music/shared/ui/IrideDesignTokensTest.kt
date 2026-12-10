package com.metrolist.music.shared.ui

import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class IrideDesignTokensTest {
    @Test
    fun folioLowPerformanceSurfaceRetainsExistingArgb() {
        assertEquals(Color(0xFF101012), IrideDesignTokens.FolioLowPerformanceSurface)
    }

    @Test
    fun themeColorsRetainExistingArgbValues() {
        assertEquals(Color(0xFFED5564), IrideDesignTokens.DefaultAccent)
        assertEquals(Color.Black, IrideDesignTokens.DarkBackground)
        assertEquals(Color.White, IrideDesignTokens.DarkOnSurface)
        assertEquals(Color(0xFF1A1A1A), IrideDesignTokens.DarkSurfaceVariant)
        assertEquals(Color(0xFFCCCCCC), IrideDesignTokens.DarkOnSurfaceVariant)
        assertEquals(Color.White, IrideDesignTokens.LightBackground)
        assertEquals(Color(0xFF1A1A1A), IrideDesignTokens.LightOnSurface)
        assertEquals(Color(0xFFF0F0F0), IrideDesignTokens.LightSurfaceVariant)
        assertEquals(Color(0xFF444444), IrideDesignTokens.LightOnSurfaceVariant)
    }

    @Test
    fun folioShapeAndTypographyTokensRetainExistingValues() {
        assertEquals(4.dp, IrideDesignTokens.FolioExtraSmallCorner)
        assertEquals(8.dp, IrideDesignTokens.FolioSmallCorner)
        assertEquals(12.dp, IrideDesignTokens.FolioMediumCorner)
        assertEquals(16.dp, IrideDesignTokens.FolioLargeCorner)
        assertEquals(28.dp, IrideDesignTokens.FolioExtraLargeCorner)
        assertEquals(0.6f, IrideDesignTokens.FolioCornerSmoothing)
        assertEquals(0.9f, IrideDesignTokens.FolioSatoshiTextHeightScale)
        assertEquals(34.sp, IrideDesignTokens.FolioTitleFontSize)
        assertEquals(41.sp, IrideDesignTokens.FolioTitleLineHeight)
        assertEquals(34.sp, IrideDesignTokens.FolioHomePageHeadingFontSize)
        assertEquals(42.sp, IrideDesignTokens.FolioHomePageHeadingLineHeight)
        assertEquals((-0.3).sp, IrideDesignTokens.FolioHomePageHeadingLetterSpacing)
        assertEquals(20.sp, IrideDesignTokens.FolioHomeShelfHeadingFontSize)
        assertEquals(27.sp, IrideDesignTokens.FolioHomeShelfHeadingLineHeight)
        assertEquals(1.1f, IrideDesignTokens.FolioHomeShelfHeadingScaleX)
        assertEquals(1.dp, IrideDesignTokens.PanelBorderWidth)
        assertEquals(18.dp, IrideDesignTokens.ControlsCornerRadius)
        assertEquals(3.dp, IrideDesignTokens.ScrollbarWidth)
        assertEquals(20.dp, IrideDesignTokens.ScrollbarTouchTargetWidth)
        assertEquals(6.dp, IrideDesignTokens.ScrollbarEdgeInset)
        assertEquals(10.dp, IrideDesignTokens.ScrollbarVerticalPadding)
        assertEquals(20.dp, IrideDesignTokens.ScrollbarMinimumThumbHeight)
        assertEquals(0.12f, IrideDesignTokens.ScrollbarTrackOpacity)
        assertEquals(0.65f, IrideDesignTokens.ScrollbarThumbOpacity)
        assertEquals(0.55f, IrideDesignTokens.RubberBandResistance)
        assertEquals(1f, IrideDesignTokens.RubberBandDamping)
        assertEquals(Spring.StiffnessLow, IrideDesignTokens.RubberBandStiffness)
        assertEquals(57.sp, IrideDesignTokens.DisplayLargeFontSize)
        assertEquals(64.sp, IrideDesignTokens.DisplayLargeLineHeight)
        assertEquals((-0.25).sp, IrideDesignTokens.DisplayLargeLetterSpacing)
        assertEquals(11.sp, IrideDesignTokens.LabelSmallFontSize)
        assertEquals(16.sp, IrideDesignTokens.LabelSmallLineHeight)
        assertEquals(0.5.sp, IrideDesignTokens.LabelSmallLetterSpacing)
        assertEquals(FontWeight.Normal, IrideDesignTokens.RegularFontWeight)
        assertEquals(FontWeight.Medium, IrideDesignTokens.MediumFontWeight)
        assertEquals(0.sp, IrideDesignTokens.ZeroLetterSpacing)
    }

    @Test
    fun semanticColorTokensRetainExistingOpacityValues() {
        assertEquals(0.45f, IrideDesignTokens.TextTertiaryAlpha)
        assertEquals(0.10f, IrideDesignTokens.StrokeHairlineAlpha)
        assertEquals(0.14f, IrideDesignTokens.StrokeItemSoftAlpha)
        assertEquals(0.22f, IrideDesignTokens.StrokeCardAlpha)
        assertEquals(0.38f, IrideDesignTokens.StrokeOverArtworkAlpha)
        assertEquals(0.06f, IrideDesignTokens.FillSubtleAlpha)
        assertEquals(0.14f, IrideDesignTokens.FillSelectedAlpha)
    }
}
