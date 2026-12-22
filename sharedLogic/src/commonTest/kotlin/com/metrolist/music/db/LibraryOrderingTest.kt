package com.metrolist.music.db

import com.metrolist.music.constants.FavoriteSourcePriority
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.utils.spotify.account.FavoriteOrderPolicy
import com.metrolist.music.utils.spotify.account.LibraryImportOrder
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryOrderingTest {
    @Test
    fun yearWinsOverPrecisionAndSource() {
        fun album(id: String, year: Int?, date: String?) =
            Album(AlbumEntity(id = id, title = id, year = year, releaseDate = date, songCount = 8, duration = 0))
        val rows = listOf(album("2004", 2004, "2004-10-12"), album("unknown", null, null),
            album("2026", 2026, null), album("2025", 2025, "1999-02-01"))
        assertEquals(listOf("2026", "2025", "2004", "unknown"), sortAlbumsByReleaseDate(rows, true).map { it.id })
        assertEquals(listOf("2004", "2025", "2026", "unknown"), sortAlbumsByReleaseDate(rows, false).map { it.id })
    }

    @Test
    fun recentActivityPrecedesAllThreeImportPositions() {
        val yt = FavoriteOrderPolicy.initialLibraryDate(false, 0)
        val sp = FavoriteOrderPolicy.initialLibraryDate(true, 0)
        val local = LocalDateTime(2020, 1, 1, 0, 0)
        val active = LocalDateTime(2026, 12, 1, 0, 0)
        val order = LibraryImportOrder(FavoriteSourcePriority.YOUTUBE_STARSOUND_SPOTIFY, 1700000000000L)
        val dates = listOf(sp, active, yt, local)
        val expected = listOf(active, yt, local, sp)
        assertEquals(expected, order.sort(dates, true) { it })
        assertEquals(expected.reversed(), order.sort(dates, false) { it })
    }
}
