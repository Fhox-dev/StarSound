/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.metrolist.music.db.entities.PlayCountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayCountDao {
    @Query("SELECT sum(count) from playCount WHERE song = :songId")
    fun getLifetimePlayCount(songId: String?): Flow<Int>

    @Query("SELECT sum(count) from playCount WHERE song = :songId AND year = :year")
    fun getPlayCountByYear(songId: String?, year: Int): Flow<Int>

    @Query("SELECT count from playCount WHERE song = :songId AND year = :year AND month = :month")
    fun getPlayCountByMonth(songId: String?, year: Int, month: Int): Flow<Int>

    @Query("SELECT COALESCE((SELECT count FROM playCount WHERE song = :songId AND year = :year AND month = :month), 0)")
    suspend fun getPlayCountByMonthValue(songId: String, year: Int, month: Int): Int

    @Query("UPDATE playCount SET count = count + 1 WHERE song = :songId AND year = :year AND month = :month")
    suspend fun incrementPlayCount(songId: String, year: Int, month: Int)

    @Query("UPDATE event SET songId = :toSongId WHERE songId = :fromSongId")
    suspend fun transferEvents(fromSongId: String, toSongId: String): Int

    @Query("SELECT * FROM playCount WHERE song = :fromSongId")
    suspend fun getPlayCountsForSong(fromSongId: String): List<PlayCountEntity>

    @Query(
        """
        UPDATE playCount
        SET count = count + :delta
        WHERE song = :toSongId AND year = :year AND month = :month
        """,
    )
    suspend fun addToPlayCountRow(toSongId: String, year: Int, month: Int, delta: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayCount(row: PlayCountEntity): Long

    @Query("DELETE FROM playCount WHERE song = :fromSongId")
    suspend fun deletePlayCountsForSong(fromSongId: String): Int

    @Query("UPDATE song SET totalPlayTime = totalPlayTime + :playTime WHERE id = :songId")
    suspend fun incrementTotalPlayTime(songId: String, playTime: Long)

    @Query("SELECT SUM(playTime) FROM event WHERE songId = :songId")
    suspend fun getTotalPlayTimeForSong(songId: String): Long?

    @Transaction
    suspend fun transferSongStats(fromSongId: String, toSongId: String) {
        require(fromSongId != toSongId) { "fromSongId and toSongId must differ" }

        val movedPlayTime = getTotalPlayTimeForSong(fromSongId) ?: 0L
        transferEvents(fromSongId, toSongId)

        val rows = getPlayCountsForSong(fromSongId)
        for (row in rows) {
            val updated = addToPlayCountRow(toSongId, row.year, row.month, row.count)
            if (updated == 0) {
                insertPlayCount(
                    PlayCountEntity(
                        song = toSongId,
                        year = row.year,
                        month = row.month,
                        count = row.count,
                    ),
                )
            }
        }
        deletePlayCountsForSong(fromSongId)

        if (movedPlayTime != 0L) {
            incrementTotalPlayTime(toSongId, movedPlayTime)
            incrementTotalPlayTime(fromSongId, -movedPlayTime)
        }
    }
}
