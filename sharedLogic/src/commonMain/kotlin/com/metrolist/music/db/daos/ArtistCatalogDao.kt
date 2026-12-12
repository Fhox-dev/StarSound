/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RewriteQueriesToDropUnusedColumns
import androidx.room.RoomWarnings
import androidx.room.Transaction
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Song
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtistCatalogDao {
    @Query("SELECT * FROM artist WHERE id = :id LIMIT 1")
    fun getArtistById(id: String): ArtistEntity?

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE songCount > 0 ORDER BY rowId")
    fun artistsByCreateDateAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE songCount > 0 ORDER BY name")
    fun artistsByNameAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE songCount > 0 ORDER BY songCount")
    fun artistsBySongCountAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT artist.*,
               (SELECT COUNT(1)
                FROM song_artist_map
                         JOIN song ON song_artist_map.songId = song.id
                WHERE artistId = artist.id
                  AND song.inLibrary IS NOT NULL) AS songCount
        FROM artist
                 JOIN(SELECT artistId, SUM(totalPlayTime) AS totalPlayTime
                      FROM song_artist_map
                               JOIN song
                                    ON song_artist_map.songId = song.id
                      GROUP BY artistId
                      ORDER BY totalPlayTime)
                     ON artist.id = artistId
        WHERE songCount > 0
        """,
    )
    fun artistsByPlayTimeAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt")
    fun artistsBookmarkedByCreateDateAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE bookmarkedAt IS NOT NULL ORDER BY name")
    fun artistsBookmarkedByNameAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE bookmarkedAt IS NOT NULL ORDER BY songCount")
    fun artistsBookmarkedBySongCountAsc(): Flow<List<Artist>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT artist.*,
               (SELECT COUNT(1)
                FROM song_artist_map
                         JOIN song ON song_artist_map.songId = song.id
                WHERE artistId = artist.id
                  AND song.inLibrary IS NOT NULL) AS songCount
        FROM artist
                 JOIN(SELECT artistId, SUM(totalPlayTime) AS totalPlayTime
                      FROM song_artist_map
                               JOIN song
                                    ON song_artist_map.songId = song.id
                      GROUP BY artistId
                      ORDER BY totalPlayTime)
                     ON artist.id = artistId
        WHERE bookmarkedAt IS NOT NULL
        """,
    )
    fun artistsBookmarkedByPlayTimeAsc(): Flow<List<Artist>>

    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount FROM artist WHERE id = :id")
    fun artist(id: String): Flow<Artist?>

    @Transaction
    @Query("SELECT song.* FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = :artistId AND inLibrary IS NOT NULL ORDER BY inLibrary")
    fun artistSongsByCreateDateAsc(artistId: String): Flow<List<Song>>

    @Transaction
    @Query("SELECT song.* FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = :artistId AND inLibrary IS NOT NULL ORDER BY title")
    fun artistSongsByNameAsc(artistId: String): Flow<List<Song>>

    @Transaction
    @Query("SELECT song.* FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = :artistId AND inLibrary IS NOT NULL ORDER BY totalPlayTime")
    fun artistSongsByPlayTimeAsc(artistId: String): Flow<List<Song>>

    @Transaction
    @RewriteQueriesToDropUnusedColumns
    @Query(
        """
        SELECT s.*
        FROM song s
        JOIN (
            SELECT e.songId, SUM(e.playTime) as totalPlayTime
            FROM event e
            JOIN song_artist_map sam ON e.songId = sam.songId
            WHERE sam.artistId = :artistId AND e.timestamp >= :fromTimeStamp AND e.timestamp <= :toTimeStamp
            GROUP BY e.songId
        ) AS play_times ON s.id = play_times.songId
        ORDER BY play_times.totalPlayTime DESC
        """,
    )
    fun mostPlayedSongsByArtist(artistId: String, fromTimeStamp: Long, toTimeStamp: Long): Flow<List<Song>>

    @Transaction
    @Query("SELECT song.* FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = :artistId AND inLibrary IS NOT NULL LIMIT :previewSize")
    fun artistSongsPreview(artistId: String, previewSize: Int = 3): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song_artist_map
        JOIN song ON song_artist_map.songId = song.id
        WHERE song_artist_map.artistId = :artistId AND song.liked
        ORDER BY song.totalPlayTime DESC
        """,
    )
    fun artistLikedSongs(artistId: String): Flow<List<Song>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM song_artist_map
            JOIN song ON song_artist_map.songId = song.id
            WHERE song_artist_map.artistId = :artistId AND song.liked
        )
        """,
    )
    fun artistHasLikedSongs(artistId: String): Flow<Boolean>

    @Transaction
    @Query("SELECT song.* FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = :artistId AND position > 0")
    fun artistFeaturedSongs(artistId: String): Flow<List<Song>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*, count(song.dateDownload) downloadCount
        FROM album_artist_map
            JOIN album ON album_artist_map.albumId = album.id
            JOIN song ON album_artist_map.albumId = song.albumId
        WHERE artistId = :artistId
        GROUP BY album.id
        """,
    )
    fun artistAlbums(artistId: String): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        WITH artist_albums AS (
            SELECT album.*,
                COALESCE(
                    CASE
                        WHEN length(album.releaseDate) = 10
                            AND CAST(substr(album.releaseDate, 1, 4) AS INTEGER) BETWEEN 1 AND 9999
                            THEN date(album.releaseDate)
                        WHEN length(album.releaseDate) = 7
                            AND CAST(substr(album.releaseDate, 1, 4) AS INTEGER) BETWEEN 1 AND 9999
                            THEN date(album.releaseDate || '-01')
                        WHEN length(album.releaseDate) = 4
                            AND CAST(album.releaseDate AS INTEGER) BETWEEN 1 AND 9999
                            THEN date(album.releaseDate || '-01-01')
                    END,
                    CASE
                        WHEN album.year BETWEEN 1 AND 9999 THEN printf('%04d-01-01', album.year)
                    END
                ) AS normalizedReleaseDate
            FROM album_artist_map
                JOIN album ON album_artist_map.albumId = album.id
            WHERE album_artist_map.artistId = :artistId
                AND EXISTS (SELECT 1 FROM song WHERE song.albumId = album.id)
            ORDER BY normalizedReleaseDate IS NULL,
                normalizedReleaseDate DESC,
                COALESCE(album.bookmarkedAt, album.inLibrary, album.lastUpdateTime) DESC,
                album.title COLLATE NOCASE,
                album.id
            LIMIT :previewSize
        )
        SELECT artist_albums.*, count(song.dateDownload) downloadCount
        FROM artist_albums
            JOIN song ON artist_albums.id = song.albumId
        GROUP BY artist_albums.id
        ORDER BY artist_albums.normalizedReleaseDate IS NULL,
            artist_albums.normalizedReleaseDate DESC,
            COALESCE(artist_albums.bookmarkedAt, artist_albums.inLibrary, artist_albums.lastUpdateTime) DESC,
            artist_albums.title COLLATE NOCASE,
            artist_albums.id
        """,
    )
    fun artistAlbumsPreview(artistId: String, previewSize: Int = 6): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*, count(song.dateDownload) downloadCount
        FROM album_artist_map
            JOIN album ON album_artist_map.albumId = album.id
            JOIN song ON album_artist_map.albumId = song.albumId
        WHERE album_artist_map.artistId IN (:artistIds)
        GROUP BY album.id
        """,
    )
    fun artistAlbumsForArtists(artistIds: List<String>): Flow<List<Album>>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT album.*, count(song.dateDownload) downloadCount
        FROM song_artist_map
            JOIN song ON song_artist_map.songId = song.id
            JOIN album ON song.albumId = album.id
        WHERE song_artist_map.artistId = :artistId
        GROUP BY album.id
        """,
    )
    fun artistCreditedAlbums(artistId: String): Flow<List<Album>>
}
