package com.metrolist.music.discovery

import kotlin.test.Test
import kotlin.test.assertEquals

class NewReleaseSectionLabelPolicyTest {
    @Test
    fun mapsSpecialAndLocalizedGenreSectionIds() {
        assertEquals(
            NewReleaseSectionLabel(NewReleaseSectionLabelKind.COUNTRY, subject = "Italy"),
            NewReleaseSectionLabelPolicy.label(NewReleaseSection("local", "Italy", emptyList())),
        )
        assertEquals(
            NewReleaseSectionLabel(NewReleaseSectionLabelKind.LATEST_EPS),
            NewReleaseSectionLabelPolicy.label(NewReleaseSection("eps", "", emptyList())),
        )
        assertEquals(
            NewReleaseSectionLabel(NewReleaseSectionLabelKind.GENRE_TRACKS, "Rap", "rap"),
            NewReleaseSectionLabelPolicy.label(NewReleaseSection("songs_rap", "Rap", emptyList())),
        )
    }

    @Test
    fun unknownGenreKeepsLocalizedFallbackSubject() {
        assertEquals(
            NewReleaseSectionLabel(NewReleaseSectionLabelKind.GENRE_ALBUMS, "Shoegaze", "shoegaze"),
            NewReleaseSectionLabelPolicy.label(NewReleaseSection("genre_shoegaze", "Shoegaze", emptyList())),
        )
    }
}
