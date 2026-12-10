package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricsShareDimensionsCommonTest {
    @Test
    fun backgroundStyleOrderRemainsStable() {
        assertEquals(
            listOf(LyricsBackgroundStyle.SOLID, LyricsBackgroundStyle.BLUR, LyricsBackgroundStyle.GRADIENT),
            LyricsBackgroundStyle.entries,
        )
    }

    @Test
    fun textSizeThresholdsRemainStable() {
        assertEquals(128f, LyricsShareDimensions.textSize("x".repeat(79)))
        assertEquals(112f, LyricsShareDimensions.textSize("x".repeat(80)))
        assertEquals(112f, LyricsShareDimensions.textSize("x".repeat(179)))
        assertEquals(96f, LyricsShareDimensions.textSize("x".repeat(180)))
    }

    @Test
    fun availableLyricsHeightUsesExistingSquareLayout() {
        assertEquals(840f, LyricsShareDimensions.lyricsHeightLimit(headerHeight = 200f))
    }

    @Test
    fun fittingKeepsPreferredSizeWhenContentAlreadyFits() {
        assertEquals(128f, LyricsShareDimensions.fittedTextSize("short", 300f) { it })
    }

    @Test
    fun fittingReducesLongContentToAvailableHeight() {
        val fitted = LyricsShareDimensions.fittedTextSize("long", 100f) { it * 2f }

        assertTrue(fitted < 128f)
        assertTrue(fitted * 2f <= 100f)
    }
}
