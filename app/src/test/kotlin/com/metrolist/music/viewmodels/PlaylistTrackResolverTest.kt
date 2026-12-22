package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistTrackResolverTest {
    private fun song(title: String, artist: String) =
        SongItem(id = title, title = title, artists = listOf(Artist(artist, null)), thumbnail = "", duration = 200)

    @Test fun labelUpload() {
        val request = PlaylistTrackResolver.Request(song("La Habitación Roja - Febrero (Video oficial)", "Mushroom Pillow"))
        val track = song("Febrero", "La Habitacion Roja")
        assertEquals("Febrero La Habitación Roja", request.query)
        assertEquals(track, request.match(listOf(song("Prefiero Estar Contigo", "La Habitación Roja"), track)))
        assertNull(request.match(listOf(song("Febrero", "Other"), song("Febrero (Live)", "La Habitación Roja"))))
    }

    @Test fun videoPrefix() {
        val request = PlaylistTrackResolver.Request(song("Videoclip - Second - Rincón exquisito", "AlMagno"))
        val track = song("Rincón exquisito", "Second")
        assertEquals(track, request.match(listOf(track)))
    }

    @Test fun collaborationAndIntro() {
        val request = PlaylistTrackResolver.Request(song("Depedro y Vetusta Morla - Diciembre (Vídeo Oficial)", "Fany Rowley"))
        val track = song("Diciembre", "Depedro").copy(duration = 165)
        assertEquals(track, request.match(listOf(track)))
        assertNull(request.match(listOf(track.copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV"), track.copy(isEpisode = true))))
    }
}
