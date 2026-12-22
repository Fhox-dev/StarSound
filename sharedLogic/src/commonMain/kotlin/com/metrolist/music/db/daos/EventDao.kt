/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.RewriteQueriesToDropUnusedColumns
import androidx.room3.Transaction
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.AlbumPlayEvent
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.CategoryStats
import com.metrolist.music.db.entities.Event
import com.metrolist.music.db.entities.EventWithSong
import com.metrolist.music.db.entities.GlobalAlbumPlayEvent
import com.metrolist.music.db.entities.RotationSongStats
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongWithStats
import com.metrolist.music.models.ReverieMonthActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Clock

@Dao
interface EventDao {
    @Transaction
    @Query("SELECT * FROM event ORDER BY rowId DESC")
    fun events(): Flow<List<EventWithSong>>

    @Query("SELECT songId, SUM(playTime) AS playTime FROM event WHERE timestamp >= :fromTimestamp GROUP BY songId")
    fun rotationSongStats(fromTimestamp: Long): Flow<List<RotationSongStats>>

    @Query("SELECT DISTINCT songId FROM event WHERE timestamp >= :fromTimestamp")
    fun recentlyPlayedSongIds(fromTimestamp: Long): Flow<List<String>>

    @Query("SELECT DISTINCT songId FROM event WHERE songId IN (:songIds)")
    fun playedSongIds(songIds: List<String>): Flow<List<String>>

    @Transaction
    @Query("SELECT * FROM event ORDER BY rowId ASC LIMIT 1")
    fun firstEvent(): Flow<EventWithSong?>

    @Query("SELECT DISTINCT strftime('%Y-%m', timestamp / 1000, 'unixepoch') FROM event WHERE playTime > 0 ORDER BY 1 DESC")
    fun listeningMonths(): Flow<List<String>>

    @Query("SELECT MIN(timestamp) FROM event WHERE playTime > 0")
    fun firstListeningTimestamp(): Flow<Long?>

    @Query(
        """
        SELECT strftime('%Y-%m', e.timestamp / 1000, 'unixepoch') AS month,
               COUNT(DISTINCT e.songId) AS tracks, SUM(e.playTime) AS milliseconds,
               COUNT(DISTINCT strftime('%Y-%m-%d', e.timestamp / 1000, 'unixepoch')) AS days
        FROM event e JOIN song s ON s.id = e.songId
        WHERE e.playTime > 0 AND s.isEpisode = 0
          AND (:hideVideo = 0 OR s.isVideo = 0) AND (:hideExplicit = 0 OR s.explicit = 0)
        GROUP BY month ORDER BY month DESC
        """,
    )
    fun reverieMonthActivity(hideVideo: Boolean, hideExplicit: Boolean): Flow<List<ReverieMonthActivity>>

    @Transaction
    @Query("SELECT * FROM event WHERE timestamp > :fromTimestamp AND timestamp <= :toTimestamp AND playTime > 0 ORDER BY timestamp, id")
    fun reverieEvents(fromTimestamp: Long, toTimestamp: Long): Flow<List<EventWithSong>>

    @Transaction
    @Query("SELECT * FROM event ORDER BY rowId DESC LIMIT 1")
    fun latestEvent(): Flow<EventWithSong?>

    @Transaction
    @Query(
        """
        SELECT event.* FROM event
        INNER JOIN (SELECT songId, MAX(rowId) AS maxRowId FROM event GROUP BY songId) latest
            ON event.rowId = latest.maxRowId
        ORDER BY event.rowId DESC
        LIMIT :limit
        """,
    )
    fun recentEventsPerSong(limit: Int): Flow<List<EventWithSong>>

    @Query("SELECT COUNT(*) FROM event")
    fun eventCount(): Flow<Int>

    @Query("SELECT SUM(playTime) FROM event WHERE timestamp >= :fromTimeStamp AND timestamp <= :toTimeStamp")
    fun getTotalPlayTimeInRange(fromTimeStamp: Long, toTimeStamp: Long): Flow<Long?>

    @Query("SELECT COUNT(DISTINCT songId) FROM event WHERE timestamp >= :fromTimeStamp AND timestamp <= :toTimeStamp")
    fun getUniqueSongCountInRange(fromTimeStamp: Long, toTimeStamp: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(DISTINCT artistId)
        FROM event
        JOIN song_artist_map ON event.songId = song_artist_map.songId
        WHERE timestamp >= :fromTimeStamp AND timestamp <= :toTimeStamp
        """,
    )
    fun getUniqueArtistCountInRange(fromTimeStamp: Long, toTimeStamp: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(DISTINCT albumId)
        FROM event
        JOIN song ON event.songId = song.id
        WHERE timestamp >= :fromTimeStamp AND timestamp <= :toTimeStamp
        """,
    )
    fun getUniqueAlbumCountInRange(fromTimeStamp: Long, toTimeStamp: Long): Flow<Int>

    @Query("SELECT DISTINCT songId FROM event")
    suspend fun allPlayedSongIds(): List<String>

    @Query(
        """
        SELECT MIN(name) AS name, MAX(colorHex) AS colorHex,
               COUNT(*) AS songCountListened, SUM(playTime) AS timeListened
        FROM (
            SELECT e.id, MIN(pc.name) AS name, MAX(pc.colorHex) AS colorHex, e.playTime
            FROM event e
            JOIN song s ON s.id = e.songId
            JOIN playlist_category_song_map map ON map.songId = e.songId
            JOIN playlist_category pc ON pc.id = map.categoryId
            WHERE e.timestamp > :fromTimestamp AND e.timestamp <= :toTimestamp
              AND e.playTime > 0 AND s.isEpisode = 0
              AND (:hideVideo = 0 OR s.isVideo = 0)
              AND (:hideExplicit = 0 OR s.explicit = 0)
            GROUP BY e.id, LOWER(TRIM(pc.name))
        )
        GROUP BY LOWER(TRIM(name))
        ORDER BY timeListened DESC, name
        LIMIT 4
        """,
    )
    fun reverieCategories(fromTimestamp: Long, toTimestamp: Long, hideVideo: Boolean, hideExplicit: Boolean): Flow<List<CategoryStats>>

    @Transaction
    @Query("DELETE FROM event")
    suspend fun clearListenHistory()

    @Query(
        """
        SELECT event.* FROM event
        JOIN song_album_map ON song_album_map.songId = event.songId
        WHERE song_album_map.albumId = :albumId
        ORDER BY event.timestamp DESC
        LIMIT 1
        """,
    )
    fun latestAlbumEvent(albumId: String): Flow<Event?>

    @Query(
        """
        SELECT event.songId AS songId, song_album_map.`index` AS songIndex, event.timestamp AS timestamp
        FROM event
        JOIN song_album_map ON song_album_map.songId = event.songId
        WHERE song_album_map.albumId = :albumId
        ORDER BY event.timestamp DESC
        LIMIT :limit
        """,
    )
    fun recentAlbumPlayEvents(albumId: String, limit: Int = 20): Flow<List<AlbumPlayEvent>>

    @Query(
        """
        SELECT event.songId AS songId, song_album_map.albumId AS albumId, event.timestamp AS timestamp
        FROM event
        JOIN song_album_map ON song_album_map.songId = event.songId
        ORDER BY event.timestamp DESC
        LIMIT :limit
        """,
    )
    fun recentGlobalAlbumPlayEvents(limit: Int = 300): Flow<List<GlobalAlbumPlayEvent>>

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM (SELECT relatedSongId, COUNT(1) AS referredCount
              FROM related_song_map
              WHERE songId IN (SELECT songId
                         FROM (SELECT songId
                               FROM event
                               ORDER BY ROWID DESC
                               LIMIT 5)
                         UNION
                         SELECT songId
                         FROM (SELECT songId
                               FROM event
                               WHERE timestamp > :now - 86400000 * 7
                               GROUP BY songId
                               ORDER BY SUM(playTime) DESC
                               LIMIT 5)
                         UNION
                         SELECT id
                         FROM (SELECT id
                               FROM song
                               ORDER BY totalPlayTime DESC
                               LIMIT 10))
              GROUP BY relatedSongId) map
                 JOIN song ON song.id = map.relatedSongId
        ORDER BY referredCount DESC
        LIMIT 100
        """,
    )
    fun quickPicks(now: Long = Clock.System.now().toEpochMilliseconds()): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM event
        JOIN song ON event.songId = song.id
        WHERE event.timestamp > (:now - 86400000 * 7 * 2)
        GROUP BY song.albumId
        HAVING song.albumId IS NOT NULL
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit
        OFFSET :offset
        """,
    )
    fun getRecommendationAlbum(
        now: Long = Clock.System.now().toEpochMilliseconds(),
        limit: Int = 5,
        offset: Int = 0,
    ): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT s.id, s.title, s.thumbnailUrl, s.isVideo,
               (SELECT name FROM artist WHERE id = sam.artistId) as artistName,
               (SELECT COUNT(1)
                FROM event
                WHERE songId = s.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS songCountListened,
               (SELECT SUM(event.playTime)
                FROM event
                WHERE songId = s.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS timeListened
        FROM song s
        LEFT JOIN song_artist_map sam ON s.id = sam.songId
        JOIN (SELECT songId
              FROM event
              WHERE timestamp > :fromTimeStamp
                AND timestamp <= :toTimeStamp
              GROUP BY songId
              ORDER BY SUM(playTime) DESC
              LIMIT :limit) AS top_songs ON s.id = top_songs.songId
        GROUP BY s.id
        ORDER BY timeListened DESC
        LIMIT :limit OFFSET :offset
        """,
    )
    fun mostPlayedSongsStats(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long? = currentLocalDateTime().toInstant(TimeZone.UTC).toEpochMilliseconds(),
    ): Flow<List<SongWithStats>>

    @Transaction
    @RewriteQueriesToDropUnusedColumns
    @Query(
        """
        SELECT song.*,
               (SELECT COUNT(1)
                FROM event
                WHERE songId = song.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS songCountListened,
               (SELECT SUM(event.playTime)
                FROM event
                WHERE songId = song.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS timeListened
        FROM song
        JOIN (SELECT songId
              FROM event
              WHERE timestamp > :fromTimeStamp
                AND timestamp <= :toTimeStamp
              GROUP BY songId
              ORDER BY SUM(playTime) DESC
              LIMIT :limit)
        ON song.id = songId
        LIMIT :limit
        OFFSET :offset
        """,
    )
    fun mostPlayedSongs(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long? = currentLocalDateTime().toInstant(TimeZone.UTC).toEpochMilliseconds(),
    ): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT artist.*,
               (SELECT COUNT(1)
                FROM song_artist_map
                         JOIN event ON song_artist_map.songId = event.songId
                WHERE artistId = artist.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS songCount,
               (SELECT SUM(event.playTime)
                FROM song_artist_map
                         JOIN event ON song_artist_map.songId = event.songId
                WHERE artistId = artist.id
                  AND timestamp > :fromTimeStamp AND timestamp <= :toTimeStamp) AS timeListened
        FROM artist
                 JOIN(SELECT artistId, SUM(songTotalPlayTime) AS totalPlayTime
                      FROM song_artist_map
                               JOIN (SELECT songId, SUM(playTime) AS songTotalPlayTime
                                     FROM event
                                     WHERE timestamp > :fromTimeStamp
                                     AND timestamp <= :toTimeStamp
                                     GROUP BY songId) AS e
                                    ON song_artist_map.songId = e.songId
                      GROUP BY artistId
                      ORDER BY totalPlayTime DESC
                      LIMIT :limit
                      OFFSET :offset)
                     ON artist.id = artistId
        """,
    )
    fun mostPlayedArtists(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long? = currentLocalDateTime().toInstant(TimeZone.UTC).toEpochMilliseconds(),
    ): Flow<List<Artist>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT artist.*,
               (SELECT COUNT(1)
                FROM song_artist_map
                         JOIN event ON song_artist_map.songId = event.songId
                WHERE artistId = artist.id) AS songCount
        FROM artist
                 LEFT JOIN(SELECT artistId, SUM(songTotalPlayTime) AS totalPlayTime
                      FROM song_artist_map
                               JOIN (SELECT songId, SUM(playTime) AS songTotalPlayTime
                                     FROM event
                                     GROUP BY songId) AS e
                                    ON song_artist_map.songId = e.songId
                      GROUP BY artistId
                      ORDER BY totalPlayTime DESC) AS artistTotalPlayTime
                     ON artist.id = artistId
                     OR artist.bookmarkedAt IS NOT NULL
                     ORDER BY
                      CASE
                        WHEN artistTotalPlayTime.artistId IS NULL THEN 1
                        ELSE 0
                      END,
                      artistTotalPlayTime.totalPlayTime DESC
        """,
    )
    fun allArtistsByPlayTime(): Flow<List<Artist>>

    @Transaction
    @Query(
        """
        SELECT album.*,
               COUNT(DISTINCT song_album_map.songId) as downloadCount,
               (SELECT COUNT(1)
                FROM song_album_map
                         JOIN event e ON song_album_map.songId = e.songId
                WHERE albumId = album.id
                  AND e.timestamp > :fromTimeStamp
                  AND e.timestamp <= :toTimeStamp) AS songCountListened,
               (SELECT SUM(e.playTime)
                FROM song_album_map
                         JOIN event e ON song_album_map.songId = e.songId
                WHERE albumId = album.id
                  AND e.timestamp > :fromTimeStamp
                  AND e.timestamp <= :toTimeStamp) AS timeListened
        FROM album
        JOIN song_album_map ON album.id = song_album_map.albumId
        WHERE album.id IN (
            SELECT sam.albumId
            FROM event
                     JOIN song_album_map sam ON event.songId = sam.songId
            WHERE event.timestamp > :fromTimeStamp
              AND event.timestamp <= :toTimeStamp
            GROUP BY sam.albumId
            HAVING sam.albumId IS NOT NULL
        )
        GROUP BY album.id
        ORDER BY timeListened DESC
        LIMIT :limit OFFSET :offset
        """,
    )
    fun mostPlayedAlbums(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long? = currentLocalDateTime().toInstant(TimeZone.UTC).toEpochMilliseconds(),
    ): Flow<List<Album>>

    @Query(
        """
        SELECT MIN(pc.name) AS name,
               MAX(pc.colorHex) AS colorHex,
               COUNT(DISTINCT e.id) AS songCountListened,
               SUM(e.playTime) AS timeListened
        FROM event e
        JOIN playlist_category_song_map map ON map.songId = e.songId
        JOIN playlist_category pc ON pc.id = map.categoryId
        WHERE e.timestamp > :fromTimeStamp AND e.timestamp <= :toTimeStamp
        GROUP BY LOWER(TRIM(pc.name))
        ORDER BY timeListened DESC
        LIMIT :limit
        """,
    )
    fun mostPlayedCategories(
        fromTimeStamp: Long,
        limit: Int = 8,
        toTimeStamp: Long? = currentLocalDateTime().toInstant(TimeZone.UTC).toEpochMilliseconds(),
    ): Flow<List<CategoryStats>>

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM (SELECT n.songId AS eid,
                     SUM(playTime) AS oldPlayTime,
                     newPlayTime
              FROM event
                       JOIN
                   (SELECT songId, SUM(playTime) AS newPlayTime
                    FROM event
                    WHERE timestamp > (:now - 86400000 * 30 * 1)
                    GROUP BY songId
                    ORDER BY newPlayTime) as n
                   ON event.songId = n.songId
              WHERE timestamp < (:now - 86400000 * 30 * 1)
              GROUP BY n.songId
              ORDER BY oldPlayTime) AS t
                 JOIN song on song.id = t.eid
        WHERE 0.4 * t.oldPlayTime > t.newPlayTime
        LIMIT 100
        """,
    )
    fun forgottenFavorites(now: Long = Clock.System.now().toEpochMilliseconds()): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM event
                 JOIN song ON event.songId = song.id
        WHERE event.timestamp > (:now - 86400000 * 7 * 2)
        GROUP BY song.albumId
        HAVING song.albumId IS NOT NULL
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit
        OFFSET :offset
        """,
    )
    fun recommendedAlbum(
        now: Long = Clock.System.now().toEpochMilliseconds(),
        limit: Int = 5,
        offset: Int = 0,
    ): Flow<List<Song>>
}
