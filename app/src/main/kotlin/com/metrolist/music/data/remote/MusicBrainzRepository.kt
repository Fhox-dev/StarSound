/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.data.remote

import com.metrolist.music.repository.createCatalogHttpClient
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/** Android DI adapter around the shared MusicBrainz protocol and release-date logic. */
@Singleton
class MusicBrainzRepository @Inject constructor() {
    private val service = MusicBrainzAlbumReleaseService(createCatalogHttpClient()) { error ->
        Timber.e(error, "MusicBrainz: release date lookup failed")
    }

    suspend fun getAlbumReleaseDate(
        albumTitle: String,
        artistName: String?,
        year: Int?,
    ): String? = service.getAlbumReleaseDate(albumTitle, artistName, year)
}
