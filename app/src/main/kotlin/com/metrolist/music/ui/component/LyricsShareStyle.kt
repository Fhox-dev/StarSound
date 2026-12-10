package com.metrolist.music.ui.component

import androidx.core.graphics.ColorUtils

/** Android bitmap color conversion; share dimensions and text fitting live in sharedUi. */
internal object LyricsShareStyle {
    const val Width = LyricsShareDimensions.Width
    const val Padding = LyricsShareDimensions.Padding
    const val CoverSize = LyricsShareDimensions.CoverSize
    const val CoverRadius = LyricsShareDimensions.CoverRadius
    const val CoverGap = LyricsShareDimensions.CoverGap
    const val HeaderGap = LyricsShareDimensions.HeaderGap
    const val TitleSize = LyricsShareDimensions.TitleSize
    const val ArtistSize = LyricsShareDimensions.ArtistSize
    const val LineSpacing = LyricsShareDimensions.LineSpacing
    const val FooterGap = LyricsShareDimensions.FooterGap
    const val LogoHeight = LyricsShareDimensions.LogoHeight
    const val LogoWidth = LyricsShareDimensions.LogoWidth

    fun textSize(text: String): Float = LyricsShareDimensions.textSize(text)

    fun lyricsHeightLimit(headerHeight: Float): Float = LyricsShareDimensions.lyricsHeightLimit(headerHeight)

    fun fittedTextSize(text: String, heightLimit: Float, measureHeight: (Float) -> Float): Float =
        LyricsShareDimensions.fittedTextSize(text, heightLimit, measureHeight)

    fun gradientColors(background: Int): IntArray = intArrayOf(
        ColorUtils.blendARGB(background, android.graphics.Color.WHITE, 0.06f),
        ColorUtils.blendARGB(background, android.graphics.Color.BLACK, 0.10f),
    )
}
