package com.metrolist.music.discovery

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.parseToJsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewReleaseCatalogPolicyTest {
    @Test
    fun freshnessUsesInclusiveFridayThroughTodayBounds() {
        val today = "2026-10-07"
        val weekStart = "2026-10-02"

        assertEquals(today, NewReleaseCatalogPolicy.date("2026-10-07", today, weekStart))
        assertEquals(weekStart, NewReleaseCatalogPolicy.date("2026-10-02T07:00:00Z", today, weekStart))
        assertNull(NewReleaseCatalogPolicy.date("2026-10-01", today, weekStart))
        assertNull(NewReleaseCatalogPolicy.date("2026-10-08", today, weekStart))
        assertNull(NewReleaseCatalogPolicy.date("not-a-date", today, weekStart))
    }

    @Test
    fun parsesCommonFeedFieldsAndKeepsExistingCatalogNormalization() {
        val item = Json.parseToJsonElement(
            """{"kind":"albums","id":"123","name":"New Album","artistName":"Artist","releaseDate":"2026-10-07","artworkUrl100":"https://example.test/100x100bb.jpg","genres":[{"genreId":"14"}],"trackCount":"10","country":"IT"}""",
        ).jsonObject

        val release = NewReleaseCatalogPolicy.parse(
            item = item,
            country = "IT",
            today = "2026-10-07",
            weekStart = "2026-10-02",
            feed = true,
        )

        assertEquals("apple:album:123", release?.id)
        assertEquals("New Album", release?.title)
        assertEquals("https://example.test/1200x1200bb.jpg", release?.artworkUrl)
        assertEquals("Pop", release?.genre)
        assertEquals("it", release?.country)
        assertEquals(NewReleaseKind.ALBUM, release?.kind)
    }
}
