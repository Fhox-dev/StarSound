package com.metrolist.music.ui.screens

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.ChartsPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExplorePresentationPolicyTest {
    @Test
    fun selectsOnlySongsFromTheTopMusicVideosSection() {
        val song = SongItem("song", "Song", emptyList(), thumbnail = "song")
        val album = AlbumItem("album", "", title = "Album", artists = null, thumbnail = "album")
        val page = ChartsPage(
            sections = listOf(
                ChartsPage.ChartSection("Other", listOf(song), ChartsPage.ChartType.TOP),
                ChartsPage.ChartSection("Top music videos", listOf(album, song), ChartsPage.ChartType.TOP),
            ),
            continuation = null,
        )

        assertEquals(listOf(song), page.topMusicVideoSongs())
    }

    @Test
    fun returnsNullWhenTheServerSectionIsAbsent() {
        val page = ChartsPage(emptyList(), continuation = null)

        assertNull(page.topMusicVideoSongs())
    }
}
