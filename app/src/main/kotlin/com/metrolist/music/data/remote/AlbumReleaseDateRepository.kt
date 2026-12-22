/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.data.remote

import com.metrolist.innertube.YouTube
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.Album
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlbumReleaseDateRepository @Inject constructor(
    private val database: MusicDatabase,
    private val musicBrainzRepository: MusicBrainzRepository,
) {
    private val coordinator = AlbumReleaseDateCoordinator(
        object : AlbumReleaseDateCatalog {
            override suspend fun appleMusicReleaseDate(title: String, artist: String, year: Int?): String? =
                YouTube.appleMusicAlbumReleaseDate(title, artist, year)

            override suspend fun musicBrainzReleaseDate(title: String, artist: String, year: Int?): String? =
                musicBrainzRepository.getAlbumReleaseDate(title, artist, year)

            override suspend fun currentAlbum(id: String): Album? = database.album(id).first()

            override suspend fun updateAlbumReleaseDate(
                id: String,
                releaseDate: String,
                releaseDateSource: String,
                previousReleaseDate: String?,
                previousReleaseDateSource: String?,
                previousYear: Int?,
            ) = database.updateAlbumReleaseDate(
                id,
                releaseDate,
                releaseDateSource,
                previousReleaseDate,
                previousReleaseDateSource,
                previousYear,
            )
        },
    )

    suspend fun enrich(album: Album) = coordinator.enrich(album)
}
