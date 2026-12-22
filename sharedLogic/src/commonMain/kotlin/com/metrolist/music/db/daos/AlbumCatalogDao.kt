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
import com.metrolist.music.db.entities.AlbumArtistMap
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.AlbumWithSongs
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumCatalogDao {
    @Query("UPDATE album SET albumType = :albumType WHERE id = :albumId AND albumType IS NULL")
    suspend fun updateAlbumTypeIfMissing(albumId: String, albumType: String)

    @Query("SELECT * FROM album WHERE id = :id LIMIT 1")
    suspend fun getAlbumEntity(id: String): AlbumEntity?

    @Query("SELECT COUNT(*) FROM song_album_map WHERE albumId = :albumId")
    suspend fun getAlbumSongMapCount(albumId: String): Int

    @Query("DELETE FROM song_album_map WHERE albumId = :albumId")
    suspend fun clearAlbumSongs(albumId: String)

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL) ORDER BY rowId")
    fun albumsByCreateDateAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL) ORDER BY title")
    fun albumsByNameAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL) ORDER BY year")
    fun albumsByYearAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL) ORDER BY songCount")
    fun albumsBySongCountAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL) ORDER BY duration")
    fun albumsByLengthAsc(): Flow<List<Album>>

    @Transaction
    @Query("SELECT * FROM album WHERE noteTitle IS NOT NULL OR noteRating IS NOT NULL OR noteText IS NOT NULL ORDER BY rowId DESC")
    fun albumsWithNotes(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*
        FROM album
                 JOIN song
                      ON song.albumId = album.id
        WHERE EXISTS(SELECT * FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        GROUP BY album.id
        ORDER BY SUM(song.totalPlayTime)
        """,
    )
    fun albumsByPlayTimeAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt, rowId")
    fun albumsLikedByCreateDateAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY title")
    fun albumsLikedByNameAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY year")
    fun albumsLikedByYearAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY songCount")
    fun albumsLikedBySongCountAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY duration")
    fun albumsLikedByLengthAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*
        FROM album
                 LEFT JOIN song ON song.albumId = album.id
        WHERE album.bookmarkedAt IS NOT NULL
        GROUP BY album.id
        ORDER BY COALESCE(SUM(song.totalPlayTime), 0), album.id
        """,
    )
    fun albumsLikedByPlayTimeAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE isUploaded = 1 ORDER BY rowId")
    fun albumsUploadedByCreateDateAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY title")
    fun albumsUploadedByNameAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE isUploaded = 1 ORDER BY year")
    fun albumsUploadedByYearAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY songCount")
    fun albumsUploadedBySongCountAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY duration")
    fun albumsUploadedByLengthAsc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*
        FROM album
                 JOIN song
                      ON song.albumId = album.id
        WHERE bookmarkedAt IS NOT NULL
        GROUP BY album.id
        ORDER BY SUM(song.totalPlayTime)
        """,
    )
    fun albumsUploadedByPlayTimeAsc(): Flow<List<Album>>

    @Query("UPDATE album SET releaseDate = :releaseDate, releaseDateSource = :releaseDateSource WHERE id = :albumId AND releaseDate IS :previousReleaseDate AND releaseDateSource IS :previousReleaseDateSource AND year IS :previousYear")
    suspend fun updateAlbumReleaseDate(
        albumId: String,
        releaseDate: String,
        releaseDateSource: String,
        previousReleaseDate: String?,
        previousReleaseDateSource: String?,
        previousYear: Int?,
    )

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT * FROM album WHERE id = :id")
    fun album(id: String): Flow<Album?>

    @Transaction
    @Query("SELECT * FROM album WHERE id = :albumId")
    fun albumWithSongs(albumId: String): Flow<AlbumWithSongs?>

    @Transaction
    @Query("SELECT * FROM album_artist_map WHERE albumId = :albumId")
    suspend fun albumArtistMaps(albumId: String): List<AlbumArtistMap>

    @Transaction
    @Query("SELECT * FROM album WHERE id IN (:ids)")
    fun albumsByIds(ids: List<String>): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*, (SELECT SUM(song.totalPlayTime) FROM song WHERE song.albumId = album.id) AS timeListened FROM album
        WHERE album.songCount > 0
          AND album.songCount = (
              SELECT COUNT(*) FROM song WHERE song.albumId = album.id AND song.isDownloaded = 1
          )
        ORDER BY (SELECT MAX(song.dateDownload) FROM song WHERE song.albumId = album.id) DESC
        """,
    )
    fun albumsDownloadedByDateDesc(): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.* FROM album
        WHERE (
            SELECT COUNT(*) FROM song
            WHERE song.albumId = album.id AND song.isDownloaded = 1
              AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
        ) >= 2
        OR (
            album.songCount > 0
            AND album.songCount = (
                SELECT COUNT(*) FROM song
                WHERE song.albumId = album.id AND song.isDownloaded = 1
                  AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
            )
        )
        ORDER BY (SELECT MAX(song.dateDownload) FROM song WHERE song.albumId = album.id) DESC
        """,
    )
    fun albumsWithDownloadedSongsByDateDesc(): Flow<List<Album>>
}
