package com.metrolist.music.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewReleaseSelectionPolicyTest {
    @Test
    fun mixAliasesAndTitlesResolveToTheSameSharedMood() {
        assertEquals(MixMood.CHILL, MixMood.fromChip("Rilassante"))
        assertEquals(MixMood.CHILL, MixMood.fromMixTitle("Daily Chill Mix"))
        assertEquals(MixMood.ENERGY, MixMood.fromMixTitle("Super Energize Mix"))
        assertNull(MixMood.fromMixTitle("Artist Mixology"))
    }

    @Test
    fun sameSeedBuildsStableHeroAndKeepsOneReleasePerArtist() {
        val releases = (1..6).map { index ->
            NewRelease(
                id = "album-$index",
                title = "Album $index",
                artistName = "Artist $index",
                artworkUrl = "https://example.test/$index.jpg",
                releaseDate = "2026-12-12",
                kind = NewReleaseKind.ALBUM,
                genre = "Pop",
                country = "IT",
            )
        }
        val profile = NewReleaseProfile(genreWeights = mapOf("pop" to 4.0), mood = MixMood.FEEL_GOOD)

        val first = NewReleaseSelectionPolicy.page(releases, emptySet(), profile, "Italy", 17L, 123_456L, 123L)
        val second = NewReleaseSelectionPolicy.page(releases, emptySet(), profile, "Italy", 17L, 123_456L, 123L)

        assertEquals(first, second)
        assertEquals(6, first.hero.size)
        assertEquals(first.hero.size, first.hero.map(NewRelease::artistName).distinct().size)
        assertTrue(first.hero.all { it.id in releases.map(NewRelease::id) })
    }
}
