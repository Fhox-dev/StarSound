package com.metrolist.music.ui.screens

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.pages.BrowseResult
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowsePresentationPolicyTest {
    @Test
    fun ordersMixtapesThenSongArtistThenRemainingAndRemovesDuplicateIds() {
        val mixtape = PlaylistItem(
            id = "RDmix",
            title = "Mix",
            author = null,
            songCountText = null,
            thumbnail = null,
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val song = SongItem(id = "shared", title = "Song", artists = emptyList(), thumbnail = "song")
        val artist = ArtistItem(
            id = "artist",
            title = "Artist",
            thumbnail = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val album = AlbumItem(
            browseId = "album",
            playlistId = "",
            title = "Album",
            artists = null,
            thumbnail = "album",
        )
        val duplicateSong = song.copy(title = "Duplicate song")
        val input = BrowseResult(
            title = null,
            items = listOf(
                BrowseResult.Item("remaining", listOf(album, duplicateSong)),
                BrowseResult.Item("artists", listOf(artist, song)),
                BrowseResult.Item("mix", listOf(mixtape)),
                BrowseResult.Item("empty after dedup", listOf(song.copy(title = "Duplicate again"))),
            ),
        )

        val result = input.presentationSections()

        assertEquals(listOf("mix", "artists", "remaining"), result.map { it.title })
        assertEquals(listOf("RDmix", "artist", "shared", "album"), result.flatMap { it.items }.map { it.id })
        assertEquals("Song", result[1].items.last().title)
    }
}
