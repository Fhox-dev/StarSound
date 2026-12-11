package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ReveriePaletteCommonTest {
    @Test
    fun monthlyEditionAndChapterOrderStayStableAcrossEveryMonth() {
        val editions = (1..12).map { reverieEdition(2026, it) }
        assertEquals(12, editions.map { it.primary }.distinct().size)
        assertTrue(editions.all { it.primary != REVERIE_PAPER })

        val available = ReverieChapter.entries
        var previous: List<ReverieChapter>? = null
        for (month in 1..12) {
            val order = reverieChapterOrder(2026, month, available)
            assertEquals(order, reverieChapterOrder(2026, month, available))
            assertEquals(available.toSet(), order.toSet())
            assertEquals(listOf(ReverieChapter.SONG, ReverieChapter.POSTER), order.takeLast(2))
            assertNotEquals(previous, order)
            previous = order

            val palette = reverieMonthPalette(2026, month)
            val opening = reverieChapterPalettes(2026, month, available, emptyMap())
                .getValue(ReverieChapter.OVERTURE)
            assertEquals(palette, opening)
            assertTrue(reverieColorContrast(opening.accent, opening.background) >= 3.0)
        }
    }

    @Test
    fun artworkOwnsItsTintAndEditorialPalettesStayDistinct() {
        for (month in 1..12) for (artwork in listOf(0xFFF87912.toInt(), 0xFF888888.toInt())) {
            val chapters = ReverieChapter.entries
            val sources = chapters.associateWith { artwork }
            val palettes = reverieChapterPalettes(2026, month, chapters, sources)
            listOf(
                ReverieChapter.OVERTURE,
                ReverieChapter.ARTIST,
                ReverieChapter.ALBUM,
                ReverieChapter.SONG,
                ReverieChapter.POSTER,
            ).forEach { chapter -> assertEquals(reveriePalette(artwork), palettes.getValue(chapter)) }
            val editorial = listOf(
                ReverieChapter.TIME,
                ReverieChapter.RHYTHM,
                ReverieChapter.GENRES,
                ReverieChapter.COLOURS,
            )
            assertEquals(4, editorial.map { palettes.getValue(it).background }.distinct().size)
        }
    }

    @Test
    fun pigmentsAndContrastCorrectionRemainLocaleIndependentAndReadable() {
        assertEquals(reverieGenreColor("indie rock"), reverieGenreColor("  INDIE   Rock  "))
        assertTrue(listOf("rock", "pop", "jazz", "hip hop").map(::reverieGenreColor).distinct().size >= 3)

        val paper = reverieMonthPalette(2026, 1).background
        val red = readableReverieColor(0xFFEA3422.toInt(), paper)
        assertTrue(reverieColorContrast(red, paper) >= 4.5)
        assertTrue((red shr 16 and 255) > (red and 255) + 30)
        assertNotEquals(reveriePalette(0xFFCC3222.toInt()), reveriePalette(0xFF2244DD.toInt()))
    }
}
