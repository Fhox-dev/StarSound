package com.metrolist.music.ui.screens.releases

import com.metrolist.music.discovery.NewRelease
import com.metrolist.music.discovery.NewReleaseKind
import com.metrolist.music.discovery.NewReleasePage
import com.metrolist.music.discovery.NewReleaseSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SharedReleaseFeedPlanTest {
    @Test
    fun preservesReleaseFeedOrderStableKeysAndSectionLimit() {
        val release = release("release")
        val sections = (1..10).map { index ->
            NewReleaseSection("genre_$index", "Genre $index", listOf(release("section_$index")))
        }
        val page = NewReleasePage(
            hero = listOf(release("hero")),
            followedAlbums = listOf(release("followed_album")),
            followedSingles = listOf(release("followed_song")),
            albums = listOf(release("for_you")),
            songs = listOf(release("wave")),
            sections = sections,
        )

        val rows = SharedReleaseFeedPlan.rows(page, loading = true)

        assertEquals(
            listOf(
                "release_spotlight", "followed_albums", "followed_songs", "release_albums", "release_songs",
                "release_charts", "release_section_genre_1", "release_section_genre_2", "release_section_genre_3",
                "release_section_genre_4", "release_section_genre_5", "release_section_genre_6", "release_section_genre_7",
                "release_section_genre_8",
            ),
            rows.map(SharedReleaseFeedRow::key),
        )
        assertIs<SharedReleaseFeedContent.Spotlight>(rows.first().content)
        assertIs<SharedReleaseFeedContent.Charts>(rows[5].content)
    }

    @Test
    fun showsHeroPlaceholderOnlyWhileLoadingAndAlwaysKeepsChartsRow() {
        val emptyPage = NewReleasePage()

        val loadingRows = SharedReleaseFeedPlan.rows(emptyPage, loading = true)
        val idleRows = SharedReleaseFeedPlan.rows(emptyPage, loading = false)

        assertEquals(listOf("release_hero_placeholder", "release_charts"), loadingRows.map { it.key })
        assertIs<SharedReleaseFeedContent.SpotlightPlaceholder>(loadingRows.first().content)
        assertEquals(listOf("release_charts"), idleRows.map { it.key })
    }

    private fun release(id: String) = NewRelease(
        id = id,
        title = id,
        artistName = "Artist",
        artworkUrl = "https://example.test/$id.jpg",
        releaseDate = "2026-10-02",
        kind = NewReleaseKind.ALBUM,
        country = "it",
    )
}
