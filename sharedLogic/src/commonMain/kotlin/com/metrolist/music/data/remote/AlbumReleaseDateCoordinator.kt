package com.metrolist.music.data.remote

import com.metrolist.innertube.utils.albumReleaseDateParts
import com.metrolist.innertube.utils.morePreciseAlbumReleaseDate
import com.metrolist.innertube.utils.needsPreciseAlbumReleaseDate
import com.metrolist.music.db.entities.Album

/** Platform operations used to fill in a precise release date without changing saved metadata. */
interface AlbumReleaseDateCatalog {
    suspend fun appleMusicReleaseDate(title: String, artist: String, year: Int?): String?
    suspend fun musicBrainzReleaseDate(title: String, artist: String, year: Int?): String?
    suspend fun currentAlbum(id: String): Album?
    suspend fun updateAlbumReleaseDate(
        id: String,
        releaseDate: String,
        releaseDateSource: String,
        previousReleaseDate: String?,
        previousReleaseDateSource: String?,
        previousYear: Int?,
    )
}

/** Shared fallback order, metadata race check, and conditional persistence for album release dates. */
class AlbumReleaseDateCoordinator(private val catalog: AlbumReleaseDateCatalog) {
    suspend fun enrich(album: Album) {
        val previousDate = album.album.releaseDate
        val year = album.album.year?.takeIf { it in 1..9999 }
        val previousSource = album.album.releaseDateSource
        val hasYoutubeDate = previousSource == AlbumReleaseDateSource.YOUTUBE_MUSIC
        if (!needsPreciseAlbumReleaseDate(previousDate, year) && !hasYoutubeDate) return
        val artist = album.artists.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: return
        val lookupYear = year ?: albumReleaseDateParts(previousDate, year = null)?.year
        val baselineDate = previousDate
            ?.takeIf { !hasYoutubeDate && it.length == 10 && albumReleaseDateParts(it, year = null) != null }
            ?: lookupYear?.toString()
        val musicBrainzDate = morePreciseAlbumReleaseDate(
            baselineDate,
            catalog.musicBrainzReleaseDate(album.title, artist, lookupYear),
            lookupYear,
        )?.takeIf { it.length == 10 }
        val candidate = musicBrainzDate?.let { it to AlbumReleaseDateSource.MUSICBRAINZ }
            ?: morePreciseAlbumReleaseDate(
                baselineDate,
                catalog.appleMusicReleaseDate(album.title, artist, lookupYear),
                lookupYear,
            )?.takeIf { it.length == 10 }
                ?.let { it to AlbumReleaseDateSource.APPLE_MUSIC }
            ?: return

        val current = catalog.currentAlbum(album.id) ?: return
        if (current.title != album.title || current.album.year != album.album.year ||
            current.artists.firstOrNull()?.name != artist
        ) return
        val currentHasYoutubeDate = current.album.releaseDateSource == AlbumReleaseDateSource.YOUTUBE_MUSIC
        val currentBaseline = current.album.releaseDate
            ?.takeIf {
                !currentHasYoutubeDate && it.length == 10 && albumReleaseDateParts(it, year = null) != null
            }
            ?: lookupYear?.toString()
        val date = morePreciseAlbumReleaseDate(currentBaseline, candidate.first, lookupYear) ?: return
        catalog.updateAlbumReleaseDate(
            current.id,
            date,
            candidate.second,
            current.album.releaseDate,
            current.album.releaseDateSource,
            current.album.year,
        )
    }
}
