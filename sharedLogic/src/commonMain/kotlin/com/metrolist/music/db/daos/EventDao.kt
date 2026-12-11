/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.metrolist.music.db.entities.AlbumPlayEvent
import com.metrolist.music.db.entities.CategoryStats
import com.metrolist.music.db.entities.Event
import com.metrolist.music.db.entities.EventWithSong
import com.metrolist.music.db.entities.GlobalAlbumPlayEvent
import com.metrolist.music.db.entities.RotationSongStats
import com.metrolist.music.models.ReverieMonthActivity
import kotlinx.coroutines.flow.Flow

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
    fun clearListenHistory()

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
}
