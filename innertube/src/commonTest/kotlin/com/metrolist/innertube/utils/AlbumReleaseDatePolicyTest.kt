package com.metrolist.innertube.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlbumReleaseDatePolicyTest {
    @Test
    fun parsesYearMonthAndCalendarValidDates() {
        assertEquals(ParsedAlbumReleaseDate(2026), parseAlbumReleaseDateParts("2026"))
        assertEquals(ParsedAlbumReleaseDate(2026, 7), parseAlbumReleaseDateParts("2026-07"))
        assertEquals(ParsedAlbumReleaseDate(2024, 2, 29), parseAlbumReleaseDateParts("2024-02-29"))
        assertNull(parseAlbumReleaseDateParts("2023-02-29"))
        assertNull(parseAlbumReleaseDateParts("2026-13-01"))
        assertNull(parseAlbumReleaseDateParts("0000"))
        assertNull(parseAlbumReleaseDateParts(" 2026"))
    }

    @Test
    fun albumReleaseDatePartsUsesSameValidYearFallbackAsPlatformAdapters() {
        assertEquals(ParsedAlbumReleaseDate(2026), albumReleaseDateParts("invalid", 2026))
        assertEquals(ParsedAlbumReleaseDate(2026, 7), albumReleaseDateParts("2026-07", null))
        assertNull(albumReleaseDateParts("invalid", 0))
    }

    @Test
    fun precisionPolicyKeepsEditionYearAndNeverDowngradesDate() {
        assertTrue(needsPreciseAlbumReleaseDate("2026-07", 2026))
        assertTrue(needsPreciseAlbumReleaseDate("2025-07-10", 2026))
        assertFalse(needsPreciseAlbumReleaseDate("2026-07-10", 2026))
        assertEquals("2026-07-10", morePreciseAlbumReleaseDate("2026-07", "2026-07-10", 2026))
        assertNull(morePreciseAlbumReleaseDate("2026-07-10", "2026-07-11", 2026))
        assertNull(morePreciseAlbumReleaseDate("2026", "2025-07-10", 2026))
    }
}
