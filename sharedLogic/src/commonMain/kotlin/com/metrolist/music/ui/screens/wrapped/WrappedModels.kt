/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import com.metrolist.innertube.models.AccountInfo
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.SongWithStats

object WrappedConstants {
    const val YEAR = 2025
    const val PLAYLIST_NAME = "StarSound 2025"
}

data class MessagePair(val range: LongRange, val tease: String, val reveal: String)

sealed class PlaylistCreationState {
    object Idle : PlaylistCreationState()
    object Creating : PlaylistCreationState()
    object Success : PlaylistCreationState()
}

data class WrappedState(
    val accountInfo: AccountInfo? = null,
    val totalMinutes: Long = 0,
    val topSongs: List<SongWithStats> = emptyList(),
    val topArtists: List<Artist> = emptyList(),
    val top5Albums: List<Album> = emptyList(),
    val topAlbum: Album? = null,
    val uniqueSongCount: Int = 0,
    val uniqueArtistCount: Int = 0,
    val totalAlbums: Int = 0,
    val isDataReady: Boolean = false,
    val trackMap: Map<WrappedScreenType, String?> = emptyMap(),
    val playlistCreationState: PlaylistCreationState = PlaylistCreationState.Idle,
)

data class WrappedStatsSnapshot(
    val accountInfo: AccountInfo?,
    val topSongs: List<SongWithStats>,
    val topArtists: List<Artist>,
    val topAlbums: List<Album>,
    val uniqueSongCount: Int,
    val uniqueArtistCount: Int,
    val totalAlbumCount: Int,
    val totalPlayTimeMs: Long,
)

fun WrappedState.withStats(snapshot: WrappedStatsSnapshot): WrappedState = copy(
    accountInfo = snapshot.accountInfo,
    topSongs = snapshot.topSongs,
    topArtists = snapshot.topArtists,
    top5Albums = snapshot.topAlbums,
    topAlbum = snapshot.topAlbums.firstOrNull(),
    uniqueSongCount = snapshot.uniqueSongCount,
    uniqueArtistCount = snapshot.uniqueArtistCount,
    totalAlbums = snapshot.totalAlbumCount,
    totalMinutes = snapshot.totalPlayTimeMs / 1000 / 60,
)

sealed class WrappedScreenType {
    object Welcome : WrappedScreenType()
    object MinutesTease : WrappedScreenType()
    object MinutesReveal : WrappedScreenType()
    object TotalSongs : WrappedScreenType()
    object TopSongReveal : WrappedScreenType()
    object Top5Songs : WrappedScreenType()
    object TotalAlbums : WrappedScreenType()
    object TopAlbumReveal : WrappedScreenType()
    object Top5Albums : WrappedScreenType()
    object TotalArtists : WrappedScreenType()
    object TopArtistReveal : WrappedScreenType()
    object Top5Artists : WrappedScreenType()
    object Playlist : WrappedScreenType()
    object Conclusion : WrappedScreenType()
}

object WrappedScreenSequence {
    val pages: List<WrappedScreenType> = listOf(
        WrappedScreenType.Welcome,
        WrappedScreenType.MinutesTease,
        WrappedScreenType.MinutesReveal,
        WrappedScreenType.TotalSongs,
        WrappedScreenType.TopSongReveal,
        WrappedScreenType.Top5Songs,
        WrappedScreenType.TotalAlbums,
        WrappedScreenType.TopAlbumReveal,
        WrappedScreenType.Top5Albums,
        WrappedScreenType.TotalArtists,
        WrappedScreenType.TopArtistReveal,
        WrappedScreenType.Top5Artists,
        WrappedScreenType.Playlist,
        WrappedScreenType.Conclusion,
    )
}
