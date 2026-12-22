package com.metrolist.music.data.remote

import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.BrowseEndpoint
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.pages.ArtistItemsContinuationPage
import com.metrolist.innertube.pages.ArtistItemsPage
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.utils.AlbumDeluxeBlock
import javax.inject.Inject

/** Android catalog adapter; candidate ranking and traversal live in sharedLogic. */
class AlbumDeluxeRepository @Inject constructor() {
    private val coordinator = AlbumDeluxeCoordinator(
        object : AlbumDeluxeCatalog {
            override suspend fun album(id: String): AlbumPage? = YouTube.album(id).getOrNull()

            override suspend fun artist(id: String): ArtistPage? = YouTube.artist(id).getOrNull()

            override suspend fun artistItems(endpoint: BrowseEndpoint): ArtistItemsPage? =
                YouTube.artistItems(endpoint).getOrNull()

            override suspend fun artistItemsContinuation(continuation: String): ArtistItemsContinuationPage? =
                YouTube.artistItemsContinuation(continuation).getOrNull()

            override suspend fun appleMusicAlbumReleaseDate(
                title: String,
                artist: String?,
                year: Int?,
            ): String? = YouTube.appleMusicAlbumReleaseDate(title, artist, year)
        },
    )

    suspend fun find(page: AlbumPage, onMatch: (AlbumDeluxeBlock) -> Unit) = coordinator.find(page, onMatch)
}
