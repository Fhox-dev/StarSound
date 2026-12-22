/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.metrolist.music.db.entities.SetVideoIdEntity

@Dao
interface SetVideoIdDao {
    @Query("SELECT * FROM set_video_id WHERE videoId = :videoId")
    suspend fun get(videoId: String): SetVideoIdEntity?

    @Upsert
    suspend fun insert(entity: SetVideoIdEntity)

    @Query("DELETE FROM set_video_id WHERE videoId NOT IN (SELECT videoId FROM set_video_id ORDER BY timestamp DESC LIMIT :limit)")
    suspend fun trim(limit: Int)

    @Query("DELETE FROM set_video_id")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM set_video_id")
    suspend fun count(): Int
}
