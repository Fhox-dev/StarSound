package com.metrolist.music.discovery

import com.metrolist.innertube.YouTube
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import kotlinx.coroutines.flow.first

/** Supplies Room history and YouTube artist pages to the shared recommender. */
class AndroidAlbumRecommendationsDataSource(
    private val database: MusicDatabase,
) : AlbumRecommendationsDataSource {
    override suspend fun mostPlayedAlbums(fromTimeStamp: Long, limit: Int, toTimeStamp: Long): List<Album> =
        database.mostPlayedAlbums(fromTimeStamp, limit = limit, toTimeStamp = toTimeStamp).first()

    override suspend fun mostPlayedArtists(fromTimeStamp: Long, limit: Int, toTimeStamp: Long): List<Artist> =
        database.mostPlayedArtists(fromTimeStamp, limit = limit, toTimeStamp = toTimeStamp).first()

    override suspend fun artist(id: String) = YouTube.artist(id).getOrNull()
}
