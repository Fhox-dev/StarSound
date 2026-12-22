package com.metrolist.music.constants

import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryPreferenceEnumsTest {
    @Test
    fun persistedFiltersAndSortOrdersRemainStable() {
        assertEquals(listOf("LIBRARY", "LIKED", "DOWNLOADED", "UPLOADED"), SongFilter.entries.map { it.name })
        assertEquals(listOf("LIBRARY", "LIKED"), ArtistFilter.entries.map { it.name })
        assertEquals(listOf("LIBRARY", "LIKED", "UPLOADED"), AlbumFilter.entries.map { it.name })
        assertEquals(listOf("EPISODES", "CHANNELS", "DOWNLOADED"), PodcastFilter.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "ARTIST", "PLAY_TIME", "RECENTLY_PLAYED"), SongSortType.entries.map { it.name })
        assertEquals(listOf("CUSTOM", "CREATE_DATE", "NAME", "ARTIST", "PLAY_TIME"), PlaylistSongSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "ARTIST", "PLAY_TIME"), AutoPlaylistSongSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "SONG_COUNT", "PLAY_TIME", "RECENTLY_PLAYED"), ArtistSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "PLAY_TIME"), ArtistSongSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "ARTIST", "YEAR", "SONG_COUNT", "LENGTH", "PLAY_TIME", "RECENTLY_PLAYED"), AlbumSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "SONG_COUNT", "LAST_UPDATED", "RECENTLY_PLAYED"), PlaylistSortType.entries.map { it.name })
        assertEquals(listOf("CREATE_DATE", "NAME", "LAST_UPDATED", "RECENTLY_PLAYED"), MixSortType.entries.map { it.name })
        assertEquals(listOf("BIG", "SMALL"), GridItemSize.entries.map { it.name })
    }
}
