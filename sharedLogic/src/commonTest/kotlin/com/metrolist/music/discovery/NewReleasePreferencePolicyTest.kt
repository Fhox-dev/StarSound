/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewReleasePreferencePolicyTest {
    @Test
    fun artistTextNormalizationRemovesAccentsAndPunctuationWithRootCaseRules() {
        assertEquals("beyonce feat cafe", NewReleasePreferencePolicy.normalize("Beyoncé feat. CAFÉ"))
        assertEquals("istanbul", NewReleasePreferencePolicy.normalize("İstanbul"))
    }

    @Test
    fun genreFamiliesKeepExistingRecommendationBuckets() {
        assertEquals("rap", NewReleasePreferencePolicy.genreFamily("Hip-Hop/Rap"))
        assertEquals("electronic", NewReleasePreferencePolicy.genreFamily("Deep House"))
        assertEquals("folk", NewReleasePreferencePolicy.genreFamily("Acoustic"))
        assertEquals("ambient", NewReleasePreferencePolicy.genreFamily("New Age"))
        assertEquals("unknown style", NewReleasePreferencePolicy.genreFamily("Unknown Style"))
        assertEquals("", NewReleasePreferencePolicy.genreFamily(null))
    }

    @Test
    fun editionFamiliesPreserveRecordingVersionsAndTrackKinds() {
        assertEquals("Work", NewReleasePreferencePolicy.albumFamilyTitle("Work (Deluxe Edition)"))
        assertEquals("Work", NewReleasePreferencePolicy.albumFamilyTitle("Work – Single"))
        assertEquals("Work (Live Edition)", NewReleasePreferencePolicy.albumFamilyTitle("Work (Live Edition)"))
        assertTrue(NewReleasePreferencePolicy.isAlbumEdition("Work Deluxe"))
        assertFalse(NewReleasePreferencePolicy.isAlbumEdition("Work – Single"))
        assertEquals(NewReleaseKind.SINGLE, NewReleasePreferencePolicy.kind("Work – Single", 12))
        assertEquals(NewReleaseKind.EP, NewReleasePreferencePolicy.kind("Work", 6))
        assertEquals(NewReleaseKind.ALBUM, NewReleasePreferencePolicy.kind("Work", null))
    }

    @Test
    fun familyKeysAndArtistAliasesUseSharedNormalization() {
        assertEquals("beyonce|work|false", NewReleasePreferencePolicy.familyKey("Beyoncé", "Work Deluxe", false))
        assertEquals(
            setOf("beyonce", "beyonce knowles", "featured artist"),
            NewReleasePreferencePolicy.artistNames(setOf("Beyonce Knowles", "Featured Artist"), "Beyoncé"),
        )
    }
}
