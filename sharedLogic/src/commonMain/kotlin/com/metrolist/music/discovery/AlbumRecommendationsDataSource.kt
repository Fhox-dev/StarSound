package com.metrolist.music.discovery

import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist

/** Local history and remote artist pages consumed by the common album recommender. */
interface AlbumRecommendationsDataSource {
    suspend fun mostPlayedAlbums(fromTimeStamp: Long, limit: Int, toTimeStamp: Long): List<Album>
    suspend fun mostPlayedArtists(fromTimeStamp: Long, limit: Int, toTimeStamp: Long): List<Artist>
    suspend fun artist(id: String): ArtistPage?
}
