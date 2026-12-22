/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.RoomWarnings
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.PodcastEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PodcastDao {
    @Query("SELECT * FROM podcast WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt DESC")
    fun subscribedPodcasts(): Flow<List<PodcastEntity>>

    @Query("SELECT * FROM podcast WHERE id = :id")
    fun podcast(id: String): Flow<PodcastEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM podcast WHERE channelId = :channelId AND bookmarkedAt IS NOT NULL)")
    fun hasSubscribedPodcastByChannelId(channelId: String): Flow<Boolean>

    @Transaction
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    @Query(
        """
        SELECT *, (SELECT COUNT(1) FROM song_artist_map JOIN song ON song_artist_map.songId = song.id WHERE artistId = artist.id AND song.inLibrary IS NOT NULL) AS songCount
        FROM artist
        WHERE artist.bookmarkedAt IS NOT NULL
        AND artist.isPodcastChannel = 1
        ORDER BY artist.name COLLATE NOCASE ASC
        """,
    )
    fun bookmarkedPodcastChannels(): Flow<List<Artist>>

    @Query("SELECT * FROM podcast WHERE channelId = :channelId")
    fun podcastsByChannelId(channelId: String): Flow<List<PodcastEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(podcast: PodcastEntity): Long

    @Update
    suspend fun update(podcast: PodcastEntity)

    @Upsert
    suspend fun upsert(podcast: PodcastEntity)

    @Delete
    suspend fun delete(podcast: PodcastEntity)
}
