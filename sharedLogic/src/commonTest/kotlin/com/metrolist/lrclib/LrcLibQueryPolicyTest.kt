package com.metrolist.lrclib

import kotlin.test.Test
import kotlin.test.assertEquals

class LrcLibQueryPolicyTest {
    @Test
    fun removesExistingVideoAndFeatureSuffixesFromTitles() {
        assertEquals("Song", LrcLibQueryPolicy.cleanTitle(" Song (Official Video) "))
        assertEquals("Song", LrcLibQueryPolicy.cleanTitle("Song [Lyrics]"))
        assertEquals("Song", LrcLibQueryPolicy.cleanTitle("Song 【Remastered】"))
        assertEquals("Song", LrcLibQueryPolicy.cleanTitle("Song | Topic"))
        assertEquals("Song", LrcLibQueryPolicy.cleanTitle("Song (feat. Guest Artist)"))
    }

    @Test
    fun keepsFirstArtistBeforeExistingCollaboratorSeparators() {
        assertEquals("Artist A", LrcLibQueryPolicy.cleanArtist(" Artist A feat. Artist B "))
        assertEquals("Artist A", LrcLibQueryPolicy.cleanArtist("Artist A & Artist B"))
        assertEquals("Solo Artist", LrcLibQueryPolicy.cleanArtist("Solo Artist"))
    }

    @Test
    fun textSimilarityKeepsNormalizationContainmentAndEditDistanceRules() {
        assertEquals(1.0, LrcLibQueryPolicy.calculateStringSimilarity(" Song ", "song"), 0.0)
        assertEquals(0.0, LrcLibQueryPolicy.calculateStringSimilarity("", "song"), 0.0)
        assertEquals(0.8, LrcLibQueryPolicy.calculateStringSimilarity("long track", "track"), 0.0)
        assertEquals(0.8, LrcLibQueryPolicy.calculateStringSimilarity("abcdefgh", "abcdefghi"), 0.0)
        assertEquals(1.0 - 3.0 / 7.0, LrcLibQueryPolicy.calculateStringSimilarity("kitten", "sitting"), 0.0000000001)
    }
}
