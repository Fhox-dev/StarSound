package com.metrolist.music.discovery

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.ui.screens.search.SearchGenrePersonalization

/** IDs stay stable when the editorial order of the search grid changes. */
class WelcomeGenre private constructor(val name: String) {
    val id = "welcome_" + name.lowercase().replace("&", "n")
    val title = "Welcome to $name"

    fun asPlaylistItem() = PlaylistItem(
        id, title, Artist("StarSound", null), "25", null, null, null, null,
    )

    companion object {
        private val genres = SearchGenrePersonalization.featured.map { WelcomeGenre(it.name) }
        private val byId = genres.associateBy { it.id }

        fun fromId(id: String) = if (id.startsWith("welcome_")) byId[id] else null

        fun forQuery(query: String): WelcomeGenre? {
            val name = query.trim()
            return genres.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }
    }
}

/** The genre playlist intentionally appears in both Top Result and the Playlist shelf. */
fun welcomeFirst(playlist: PlaylistItem?, items: List<YTItem>): List<YTItem> =
    if (playlist == null) items else listOf(playlist) + items.filterNot { it.id == playlist.id }
