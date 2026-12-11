/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.metrolist.music.db.entities.AlbumPlayEvent
import com.metrolist.music.db.entities.Event
import com.metrolist.music.db.entities.EventWithSong
import com.metrolist.music.db.entities.GlobalAlbumPlayEvent
import com.metrolist.music.db.entities.RotationSongStats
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
