package com.metrolist.music.discovery

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchDiscoveryCommonTest {
    @Test
    fun recognizesExactTitlesAcrossCaseAccentsAndPunctuation() {
        val song = song("audio", "Déjà Vu!")
        assertEquals(song, SearchDiscovery.recognizeSong("  DEJA   VU  ", listOf(song), null))
    }

    @Test
    fun exactArtistSearchDoesNotTurnSameNamedSongIntoSeed() {
        val song = song("anna", "Anna")
        val artist = ArtistItem("UCanna", "Anna", null, shuffleEndpoint = null, radioEndpoint = null)
        assertNull(SearchDiscovery.recognizeSong("ANNA", listOf(song), artist))
        assertEquals(song, SearchDiscovery.recognizeSong("Anna Artist", listOf(song), artist))
    }

    @Test
    fun exactCreditsAndMatchingRecordingsAreDeduplicated() {
        val lead = Artist("Scar", "UC_scar")
        val guest = Artist("18K", "UC_guest")
        val seed = song("album", "Track (feat. 18K)").copy(artists = listOf(lead))
        val alternate = seed.copy(id = "single", title = "Track", artists = listOf(lead, guest))

        assertEquals(listOf(lead, guest), SearchDiscovery.credits(seed, listOf(alternate), emptyList()))
        assertEquals(listOf("18K"), SearchDiscovery.missingCredits(seed, listOf(lead)))
        assertEquals(SearchDiscovery.songKey(seed), SearchDiscovery.songKey(alternate))
    }

    @Test
    fun filtersVideoEpisodesAndDuplicateRecommendations() {
        val audio = song("audio")
        val video = song("video").copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV")
        val episode = song("episode").copy(isEpisode = true)
        val related = song("related")

        val result = SearchDiscovery.songs(listOf(audio, video, episode), audio, listOf(audio, related, related))
        assertEquals(listOf("audio", "related"), result.map { it.id })
    }

    @Test
    fun similarArtistsExcludeCreditsProfilesAndDuplicates() {
        val credited = artist("UC_credited")
        val similar = artist("UC_similar")
        val result = SearchDiscovery.similarArtists(
            listOf(credited, similar, similar, artist("UC_profile").copy(isProfile = true)),
            setOf(credited.id),
        )

        assertEquals(listOf(similar), result)
        assertFalse(SearchDiscovery.duplicatesFirstSongs(artist("UC_other"), listOf(song("first"))))
        assertTrue(SearchDiscovery.duplicatesFirstSongs(song("first"), listOf(song("first"))))
    }

    private fun song(id: String, title: String = "Song $id") = SongItem(
        id = id,
        title = title,
        artists = listOf(Artist("Artist", "UC_artist")),
        thumbnail = "",
    )

    private fun artist(id: String) = ArtistItem(
        id = id,
        title = id,
        thumbnail = null,
        shuffleEndpoint = null,
        radioEndpoint = null,
    )
}
