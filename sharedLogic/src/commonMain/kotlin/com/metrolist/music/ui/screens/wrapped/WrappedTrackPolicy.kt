/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import kotlin.random.Random

object WrappedTrackPolicy {
    fun selectIntroSong(topSongIds: List<String>, random: Random = Random.Default): String {
        val introSongPool = topSongIds.subList(5, topSongIds.size)
        return introSongPool.randomOrNull(random) ?: topSongIds.last()
    }

    fun selectAlbumSong(topSongId: String, albumSongIds: List<String>, random: Random = Random.Default): String =
        albumSongIds.randomOrNull(random) ?: topSongId

    fun selectArtistSong(topSongId: String, artistSongIds: List<String>, random: Random = Random.Default): String {
        val artistTopSong = artistSongIds.firstOrNull() ?: return topSongId
        if (artistTopSong != topSongId) return artistTopSong

        return artistSongIds.getOrNull(1)
            ?: artistSongIds.filter { it != topSongId }.randomOrNull(random)
            ?: artistTopSong
    }

    fun selectEndSong(topSongIds: List<String>, random: Random = Random.Default): String {
        val endSongPool = topSongIds.subList(2, 5)
        return endSongPool.randomOrNull(random) ?: topSongIds[2]
    }

    fun createTrackMap(
        introSongId: String,
        topSongId: String,
        albumSongId: String,
        artistSongId: String,
        endSongId: String,
    ): Map<WrappedScreenType, String> = buildMap {
        put(WrappedScreenType.Welcome, introSongId)
        put(WrappedScreenType.MinutesTease, introSongId)
        put(WrappedScreenType.MinutesReveal, introSongId)
        put(WrappedScreenType.TotalSongs, topSongId)
        put(WrappedScreenType.TopSongReveal, topSongId)
        put(WrappedScreenType.Top5Songs, topSongId)
        put(WrappedScreenType.TotalAlbums, albumSongId)
        put(WrappedScreenType.TopAlbumReveal, albumSongId)
        put(WrappedScreenType.Top5Albums, albumSongId)
        put(WrappedScreenType.TotalArtists, artistSongId)
        put(WrappedScreenType.TopArtistReveal, artistSongId)
        put(WrappedScreenType.Top5Artists, artistSongId)
        put(WrappedScreenType.Playlist, endSongId)
        put(WrappedScreenType.Conclusion, "2-p9DM2Xvsc")
    }
}
