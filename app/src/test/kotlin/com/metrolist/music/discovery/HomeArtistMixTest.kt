package com.metrolist.music.discovery

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeArtistMixTest {
    private val lead = MixPortrait("UC0", "Lead", "portrait")
    private val guests = listOf(MixPortrait("UCA", "Guest", "a"), MixPortrait("UCB", "Second", "b"))
    private val songs = (1..30).map { number ->
        SongItem("id$number", "Song $number", listOf(Artist("Guest", "UCA"), Artist("Second", "UCB")), thumbnail = "art")
    }
    private val filters = MixFilters(explicit = true, videos = true)

    @Test
    fun preservesProviderOrderAfterFilteringAndDeduplication() {
        val input = listOf(
            songs[4].copy(explicit = true), songs[6].copy(isEpisode = true),
            songs[7].copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV"), songs.first(),
        ) + songs
        assertEquals(songs.take(25), filters.tracks(input))
        assertEquals(songs.take(3), filters.tracks(songs.take(3)))
    }

    @Test
    fun excludesLeadAndDuplicateGuestsByIdAndName() {
        val variants = listOf(Artist("Other", "UC0"), Artist(" LEAD ", "UC1"), Artist("GUEST", "UC2"),
            Artist("Another name", "UCB"), Artist("No channel", null))
        // UCB has one more credit and should rank first.
        assertEquals(listOf("UCB", "UCA"),
            radioGuests(lead, songs + songs.first().copy(artists = variants)).map { it.id })
    }

    @Test
    fun growsToFifteenDifferentArtistsPerRowAndRotatesWithoutChangingTracks() {
        val radios = (1..15).map { HomeArtistMix(lead.copy(id = "R$it", name = "Radio $it"), songs.take(25), guests) }
        val tops = (1..15).map { HomeArtistMix(lead.copy(id = "T$it", name = "Top $it"), songs.take(25)) }
        val oldDuplicate = radios.first().copy(guests = emptyList())
        val catalog = HomeMixCatalog("today", filters, radios + oldDuplicate + tops)
        assertTrue(catalog.complete)
        assertEquals(15, catalog.radios.size)
        assertEquals(tops, catalog.topTracks)
        val rotated = catalog.rotated(3)
        assertEquals(radios[3], rotated.radios.first())
        assertEquals(tops[3], rotated.topTracks.first())
        assertEquals(30, rotated.mixes.map { it.artist.id }.distinct().size)
    }

    @Test
    fun requiresFourCompleteDifferentRadiosAndRetainsTopTracksIndependently() {
        val radios = (1..4).map { HomeArtistMix(lead.copy(id = "UC$it"), songs.take(25), guests) }
        val top = HomeArtistMix(lead, songs.take(5))
        val catalog = HomeMixCatalog("2026-12-20", filters, radios.take(3) + top)
        assertTrue(catalog.radios.isEmpty())
        assertEquals(listOf(top), catalog.topTracks)
        assertTrue(catalog.copy(mixes = catalog.mixes + radios.first()).radios.isEmpty())
        assertTrue(catalog.copy(mixes = catalog.mixes + radios.last().copy(tracks = songs.take(24))).radios.isEmpty())
        assertTrue(catalog.copy(mixes = catalog.mixes + radios.last().copy(guests = guests.take(1))).radios.isEmpty())
        val complete = catalog.copy(mixes = radios + top)
        val restored = Json.decodeFromString<HomeMixCatalog>(Json.encodeToString(complete))
        assertEquals(radios, restored.radios)
        assertEquals(listOf(top), restored.topTracks)
    }
}
