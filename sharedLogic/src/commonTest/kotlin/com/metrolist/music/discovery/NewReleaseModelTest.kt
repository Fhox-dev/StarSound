package com.metrolist.music.discovery

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class NewReleaseModelTest {
    @Test
    fun serializableCatalogEntryRoundTripsWithDefaults() {
        val release = NewRelease(
            id = "catalog-42",
            title = "Album",
            artistName = "Artist",
            artworkUrl = "https://example.test/cover.jpg",
            releaseDate = "2026-12-12",
            kind = NewReleaseKind.ALBUM,
            country = "IT",
        )

        val json = Json.encodeToString(release)

        assertEquals(release, Json.decodeFromString<NewRelease>(json))
        assertFalse(NewReleasePage().hasContent)
    }
}
