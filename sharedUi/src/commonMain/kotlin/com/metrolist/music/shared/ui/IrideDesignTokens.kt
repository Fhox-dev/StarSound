package com.metrolist.music.shared.ui

import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual values used by the existing Android UI and future shared screens. */
object IrideDesignTokens {
    val DefaultAccent = Color(0xFFED5564)
    val FolioLowPerformanceSurface = Color(0xFF101012)

    val DarkBackground = Color.Black
    val DarkOnBackground = Color.White
    val DarkSurface = Color.Black
    val DarkOnSurface = Color.White
    val DarkSurfaceVariant = Color(0xFF1A1A1A)
    val DarkOnSurfaceVariant = Color(0xFFCCCCCC)
    val DarkSurfaceContainerLowest = Color.Black
    val DarkSurfaceContainerLow = Color(0xFF0D0D0D)
    val DarkSurfaceContainer = Color(0xFF121212)
    val DarkSurfaceContainerHigh = Color(0xFF1E1E1E)
    val DarkSurfaceContainerHighest = Color(0xFF282828)
    val DarkInverseSurface = Color.White
    val DarkInverseOnSurface = Color.Black
    val DarkOutline = Color(0xFF8A8A8A)
    val DarkOutlineVariant = Color(0xFF3A3A3A)
    val DarkScrim = Color.Black
    val DarkSurfaceBright = Color(0xFF2C2C2C)
    val DarkSurfaceDim = Color.Black

    val LightBackground = Color.White
    val LightOnBackground = Color(0xFF1A1A1A)
    val LightSurface = Color.White
    val LightOnSurface = Color(0xFF1A1A1A)
    val LightSurfaceVariant = Color(0xFFF0F0F0)
    val LightOnSurfaceVariant = Color(0xFF444444)
    val LightSurfaceContainerLowest = Color.White
    val LightSurfaceContainerLow = Color(0xFFFAFAFA)
    val LightSurfaceContainer = Color(0xFFF5F5F5)
    val LightSurfaceContainerHigh = Color(0xFFEFEFEF)
    val LightSurfaceContainerHighest = Color(0xFFE5E5E5)
    val LightInverseSurface = Color(0xFF1A1A1A)
    val LightInverseOnSurface = Color.White
    val LightOutline = Color(0xFF757575)
    val LightOutlineVariant = Color(0xFFDDDDDD)
    val LightScrim = Color.Black
    val LightSurfaceBright = Color.White
    val LightSurfaceDim = Color(0xFFE8E8E8)

    val FolioExtraSmallCorner = 4.dp
    val FolioSmallCorner = 8.dp
    val FolioMediumCorner = 12.dp
    val FolioLargeCorner = 16.dp
    val FolioExtraLargeCorner = 28.dp
    const val FolioCornerSmoothing = 0.6f
    const val FolioSatoshiTextHeightScale = 0.9f
    val FolioTitleFontSize = 34.sp
    val FolioTitleLineHeight = 41.sp
    val FolioHomePageHeadingFontSize = 34.sp
    val FolioHomePageHeadingLineHeight = 42.sp
    val FolioHomePageHeadingLetterSpacing = (-0.3).sp
    val FolioHomeShelfHeadingFontSize = 20.sp
    val FolioHomeShelfHeadingLineHeight = 27.sp
    const val FolioHomeShelfHeadingScaleX = 1.1f
    val PanelBorderWidth = 1.dp
    val ControlsCornerRadius = 18.dp
    val FolioHorizontalPadding = 20.dp
    val FolioShelfPagerFooterHeight = 18.dp
    val FolioShelfMosaicGap = 4.05.dp
    val FolioShelfTitleFontSize = 18.sp
    val FolioShelfTopPadding = 24.dp
    val FolioShelfBottomPadding = 12.dp
    val FolioShelfItemSpacing = 12.dp
    val FolioShelfSkeletonTileCount = 4
    val FolioShelfSkeletonCaptionGap = 6.dp
    const val FolioShelfSkeletonCaptionWidthFraction = 0.65f
    val FolioShelfSkeletonCaptionCorner = 3.dp
    val FolioShelfSkeletonArtworkCorner = 6.dp
    val FolioSectionSkeletonHeadingWidth = 190.dp
    val FolioSectionSkeletonControlsHeight = 40.dp
    val FolioSectionSkeletonControlsHeightOffset = 64.dp
    val FolioSectionSkeletonHeroHeight = 148.dp
    val FolioSectionSkeletonHeroCorner = 12.dp
    val FolioSectionSkeletonSongInset = 4.dp
    const val FolioSectionSkeletonMaximumSongRows = 4
    val ListItemHeight = 58.dp
    val ListThumbnailSize = 48.dp
    val ThumbnailCornerRadius = 3.dp
    val ListItemHorizontalPadding = 6.dp
    val ListThumbnailPadding = 4.dp
    val ListItemTextHorizontalPadding = 6.dp
    val TextPlaceholderHeight = 16.dp
    val TextPlaceholderVerticalPadding = 4.dp
    val TextPlaceholderCorner = 0.dp
    const val TextPlaceholderMinimumWidthFraction = 0.25f
    const val TextPlaceholderWidthVariance = 0.5f
    const val TextPlaceholderOpacity = 0.12f
    const val ShimmerLowOpacity = 0.25f
    const val ShimmerPeakOpacity = 0.50f
    const val ShimmerDurationMillis = 800
    const val ShimmerDelayMillis = 250
    val ScrollbarWidth = 3.dp
    val ScrollbarTouchTargetWidth = 20.dp
    val ScrollbarEdgeInset = 6.dp
    val ScrollbarVerticalPadding = 10.dp
    val ScrollbarMinimumThumbHeight = 20.dp
    const val ScrollbarTrackOpacity = 0.12f
    const val ScrollbarThumbOpacity = 0.65f
    const val RubberBandResistance = 0.55f
    const val RubberBandDamping = 1f
    val RubberBandStiffness = Spring.StiffnessLow
    val FolioBackGestureTravel = 50.dp
    val FolioBackGestureInfluenceDistance = 88.dp

    const val TextTertiaryAlpha = 0.45f
    const val StrokeHairlineAlpha = 0.10f
    const val StrokeItemSoftAlpha = 0.14f
    const val StrokeCardAlpha = 0.22f
    const val StrokeOverArtworkAlpha = 0.38f
    const val FillSubtleAlpha = 0.06f
    const val FillSelectedAlpha = 0.14f

    val RegularFontWeight = FontWeight.Normal
    val MediumFontWeight = FontWeight.Medium
    val ZeroLetterSpacing = 0.sp

    val DisplayLargeFontSize = 57.sp
    val DisplayLargeLineHeight = 64.sp
    val DisplayLargeLetterSpacing = (-0.25).sp
    val DisplayMediumFontSize = 45.sp
    val DisplayMediumLineHeight = 52.sp
    val DisplaySmallFontSize = 36.sp
    val DisplaySmallLineHeight = 44.sp
    val HeadlineLargeFontSize = 32.sp
    val HeadlineLargeLineHeight = 40.sp
    val HeadlineMediumFontSize = 28.sp
    val HeadlineMediumLineHeight = 36.sp
    val HeadlineSmallFontSize = 24.sp
    val HeadlineSmallLineHeight = 32.sp
    val TitleLargeFontSize = 22.sp
    val TitleLargeLineHeight = 28.sp
    val TitleMediumFontSize = 16.sp
    val TitleMediumLineHeight = 24.sp
    val TitleMediumLetterSpacing = 0.15.sp
    val TitleSmallFontSize = 14.sp
    val TitleSmallLineHeight = 20.sp
    val TitleSmallLetterSpacing = 0.1.sp
    val BodyLargeFontSize = 16.sp
    val BodyLargeLineHeight = 24.sp
    val BodyLargeLetterSpacing = 0.5.sp
    val BodyMediumFontSize = 14.sp
    val BodyMediumLineHeight = 20.sp
    val BodyMediumLetterSpacing = 0.25.sp
    val BodySmallFontSize = 12.sp
    val BodySmallLineHeight = 16.sp
    val BodySmallLetterSpacing = 0.4.sp
    val LabelLargeFontSize = 14.sp
    val LabelLargeLineHeight = 20.sp
    val LabelLargeLetterSpacing = 0.1.sp
    val LabelMediumFontSize = 12.sp
    val LabelMediumLineHeight = 16.sp
    val LabelMediumLetterSpacing = 0.5.sp
    val LabelSmallFontSize = 11.sp
    val LabelSmallLineHeight = 16.sp
    val LabelSmallLetterSpacing = 0.5.sp
}
