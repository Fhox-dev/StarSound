/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.RoomWarnings
import androidx.room3.Transaction
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.Song
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogSearchDao {
    @Transaction
    @Query("SELECT * FROM song WHERE title LIKE '%' || :query || '%' AND (inLibrary IS NOT NULL OR liked = 1) LIMIT :previewSize")
    fun searchSongs(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Song>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        "SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE name LIKE '%' || :query || '%' AND (songCount > 0 OR bookmarkedAt IS NOT NULL) LIMIT :previewSize",
    )
    fun searchArtists(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT * FROM album WHERE
            (title LIKE '%' || :query || '%'
                OR EXISTS(SELECT * FROM album_artist_map JOIN artist ON album_artist_map.artistId = artist.id WHERE album_artist_map.albumId = album.id AND artist.name LIKE '%' || :query || '%'))
            AND (bookmarkedAt IS NOT NULL OR inLibrary IS NOT NULL OR EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL))
        LIMIT :previewSize
        """,
    )
    fun searchAlbums(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Album>>

    @Transaction
    @Query(
        "SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount FROM playlist WHERE name LIKE '%' || :query || '%' LIMIT :previewSize",
    )
    fun searchPlaylists(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Playlist>>

    @Transaction
    @Query("SELECT * FROM song WHERE title LIKE '%' || :query || '%' AND (isEpisode = 0 OR isEpisode IS NULL)")
    fun searchSongsForDownloadFilter(query: String): Flow<List<Song>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT * FROM album WHERE
            (title LIKE '%' || :query || '%'
                OR EXISTS(SELECT * FROM album_artist_map JOIN artist ON album_artist_map.artistId = artist.id WHERE album_artist_map.albumId = album.id AND artist.name LIKE '%' || :query || '%'))
            AND album.songCount > 0
            AND album.songCount = (SELECT COUNT(*) FROM song WHERE song.albumId = album.id AND song.isDownloaded = 1)
        """,
    )
    fun searchDownloadedAlbums(query: String): Flow<List<Album>>
}
