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
        assertEquals(20.dp, IrideDesignTokens.FolioHorizontalPadding)
        assertEquals(18.dp, IrideDesignTokens.FolioShelfPagerFooterHeight)
        assertEquals(4.05.dp, IrideDesignTokens.FolioShelfMosaicGap)
        assertEquals(18.sp, IrideDesignTokens.FolioShelfTitleFontSize)
        assertEquals(24.dp, IrideDesignTokens.FolioShelfTopPadding)
        assertEquals(12.dp, IrideDesignTokens.FolioShelfBottomPadding)
        assertEquals(12.dp, IrideDesignTokens.FolioShelfItemSpacing)
        assertEquals(4, IrideDesignTokens.FolioShelfSkeletonTileCount)
        assertEquals(6.dp, IrideDesignTokens.FolioShelfSkeletonCaptionGap)
        assertEquals(0.65f, IrideDesignTokens.FolioShelfSkeletonCaptionWidthFraction)
        assertEquals(3.dp, IrideDesignTokens.FolioShelfSkeletonCaptionCorner)
        assertEquals(6.dp, IrideDesignTokens.FolioShelfSkeletonArtworkCorner)
        assertEquals(190.dp, IrideDesignTokens.FolioSectionSkeletonHeadingWidth)
        assertEquals(40.dp, IrideDesignTokens.FolioSectionSkeletonControlsHeight)
        assertEquals(64.dp, IrideDesignTokens.FolioSectionSkeletonControlsHeightOffset)
        assertEquals(148.dp, IrideDesignTokens.FolioSectionSkeletonHeroHeight)
        assertEquals(12.dp, IrideDesignTokens.FolioSectionSkeletonHeroCorner)
        assertEquals(4.dp, IrideDesignTokens.FolioSectionSkeletonSongInset)
        assertEquals(4, IrideDesignTokens.FolioSectionSkeletonMaximumSongRows)
        assertEquals(58.dp, IrideDesignTokens.ListItemHeight)
        assertEquals(48.dp, IrideDesignTokens.ListThumbnailSize)
        assertEquals(3.dp, IrideDesignTokens.ThumbnailCornerRadius)
        assertEquals(6.dp, IrideDesignTokens.ListItemHorizontalPadding)
        assertEquals(4.dp, IrideDesignTokens.ListThumbnailPadding)
        assertEquals(6.dp, IrideDesignTokens.ListItemTextHorizontalPadding)
        assertEquals(16.dp, IrideDesignTokens.TextPlaceholderHeight)
        assertEquals(4.dp, IrideDesignTokens.TextPlaceholderVerticalPadding)
        assertEquals(0.dp, IrideDesignTokens.TextPlaceholderCorner)
        assertEquals(0.25f, IrideDesignTokens.TextPlaceholderMinimumWidthFraction)
        assertEquals(0.5f, IrideDesignTokens.TextPlaceholderWidthVariance)
        assertEquals(0.12f, IrideDesignTokens.TextPlaceholderOpacity)
        assertEquals(0.25f, IrideDesignTokens.ShimmerLowOpacity)
        assertEquals(0.50f, IrideDesignTokens.ShimmerPeakOpacity)
        assertEquals(42.dp, IrideDesignTokens.SettingsSwitchTrackWidth)
        assertEquals(24.dp, IrideDesignTokens.SettingsSwitchTrackHeight)
        assertEquals(18.dp, IrideDesignTokens.SettingsSwitchThumbSize)
        assertEquals(3.dp, IrideDesignTokens.SettingsSwitchInset)
        assertEquals(1.dp, IrideDesignTokens.SettingsSwitchBorderWidth)
        assertEquals(0.35f, IrideDesignTokens.SettingsControlDisabledOpacity)
        assertEquals(2.dp, IrideDesignTokens.SettingsSliderIdleTrackHeight)
        assertEquals(6.dp, IrideDesignTokens.SettingsSliderPressedTrackHeight)
        assertEquals(220, IrideDesignTokens.SettingsSliderTrackAnimationMillis)
        assertEquals(0.5f, IrideDesignTokens.SettingsSliderTrackEasingX1)
        assertEquals(0.2f, IrideDesignTokens.SettingsSliderTrackEasingY1)
        assertEquals(0.4f, IrideDesignTokens.SettingsSliderTrackEasingX2)
        assertEquals(1f, IrideDesignTokens.SettingsSliderTrackEasingY2)
        assertEquals(100, IrideDesignTokens.SettingsSliderProgressAnimationMillis)
        assertEquals(14.dp, IrideDesignTokens.SettingsSliderThumbSize)
        assertEquals(0.2f, IrideDesignTokens.SettingsSliderInactiveTrackOpacity)
        assertEquals(0.9f, IrideDesignTokens.SettingsSliderActiveTrackOpacity)
        assertEquals(0.4f, IrideDesignTokens.SettingsSwitchInactiveTrackBorderAlpha)
        assertEquals(0.85f, IrideDesignTokens.SettingsSwitchUncheckedThumbAlpha)
        assertEquals(3.dp, IrideDesignTokens.SettingsSliderThumbCorner)
        assertEquals(1.dp, IrideDesignTokens.SettingsSliderTrackCorner)
        assertEquals(800, IrideDesignTokens.ShimmerDurationMillis)
        assertEquals(250, IrideDesignTokens.ShimmerDelayMillis)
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
