package com.metrolist.music.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TitleFeaturingParserTest {
    @Test
    fun detectsParentheticalBracketedAndTrailingFeaturingCredits() {
        assertEquals("Song" to listOf("Guest"), TitleFeaturingParser.extract("Song (feat. Guest)"))
        assertEquals("Song" to listOf("Guest One", "Guest Two"), TitleFeaturingParser.extract("Song [featuring Guest One & Guest Two]"))
        assertEquals("Song" to listOf("Guest", "Another"), TitleFeaturingParser.extract("Song ft Guest / Another"))
    }

    @Test
    fun keepsUnmarkedTitlesAndRejectsEmptyCreditLists() {
        assertNull(TitleFeaturingParser.extract("Song with guest"))
        assertNull(TitleFeaturingParser.extract("Song (feat. )"))
        assertFalse(TitleFeaturingParser.looksFeatured("Song with guest"))
    }

    @Test
    fun quickCheckIsCaseInsensitiveAndDoesNotRequireFullParsing() {
        assertTrue(TitleFeaturingParser.looksFeatured("Song FEAT Guest"))
        assertTrue(TitleFeaturingParser.looksFeatured("Song ft. Guest"))
        assertEquals("Song", TitleFeaturingParser.extract("Song feat Guest")?.first)
    }
}
