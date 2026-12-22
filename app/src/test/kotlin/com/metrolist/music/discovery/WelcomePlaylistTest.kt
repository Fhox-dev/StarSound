package com.metrolist.music.discovery

import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.screens.search.SearchGenrePersonalization
import com.metrolist.music.ui.screens.search.searchPlaylistRoute
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomePlaylistTest {
    @Test
    fun everyGenreHasAPlayableOrderedCatalogAndOfficialArtwork() {
        val assets = listOf(File("src/main/assets/welcome"), File("app/src/main/assets/welcome")).first { it.isDirectory }
        val genres = SearchGenrePersonalization.featured
        assertEquals(28, genres.size)
        val ids = mutableSetOf<String>()
        genres.forEach { genre ->
            val welcome = requireNotNull(WelcomeGenre.forQuery(" ${genre.name.uppercase()} "))
            assertTrue(ids.add(welcome.id))
            assertEquals("Welcome to ${genre.name}", welcome.title)
            assertEquals(GeneratedPlaylist.WELCOME, GeneratedPlaylist.fromId(welcome.id))
            assertEquals(AppRoutes.localPlaylist(welcome.id), welcome.asPlaylistItem().searchPlaylistRoute())
            val data = Json.decodeFromString<WelcomePlaylist>(File(assets, "${welcome.id}.json").readText())
            assertTrue(data.description.isNotBlank())
            assertEquals(0, data.description.count { it == '*' } % 2)
            assertEquals(5, (data.guests + data.portrait).distinct().size)
            assertEquals(25, data.tracks.size)
            assertEquals(25, data.tracks.distinctBy { it.id }.size)
            assertTrue(data.tracks.all {
                it.id.matches(Regex("[A-Za-z0-9_-]{11}")) && it.title.isNotBlank() &&
                    it.artists.isNotEmpty() && (it.duration ?: 0) > 0 && it.thumbnail.startsWith("https://")
            })
        }
    }

    @Test
    fun promoteOnlyExactQueriesAndKeepOtherResultsInOrder() {
        val welcome = requireNotNull(WelcomeGenre.forQuery("R&B")).asPlaylistItem()
        assertEquals("welcome_rnb", welcome.id)
        val other = welcome.copy(id = "PLother", title = "Other")
        val results = listOf(other, welcome, welcome)
        assertEquals(listOf(welcome, other), welcomeFirst(welcome, results))
        assertEquals(listOf(welcome), welcomeFirst(welcome, emptyList()))
        assertEquals(results, welcomeFirst(null, results))
        assertEquals(AppRoutes.onlinePlaylist(other.id), other.searchPlaylistRoute())
        assertNull(WelcomeGenre.forQuery("Pop Smoke"))
        assertNull(WelcomeGenre.forQuery("rock ballads"))
        assertNull(WelcomeGenre.forQuery(""))
        assertNull(GeneratedPlaylist.fromId("welcome_unknown"))
    }
}
