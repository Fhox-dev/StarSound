/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.metrolist.music.db.entities.SearchHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Transaction
    @Query("SELECT * FROM search_history WHERE itemId IS NOT NULL AND itemType IS NOT NULL AND `query` LIKE :query || '%' ORDER BY id DESC")
    fun searchHistory(query: String = ""): Flow<List<SearchHistory>>

    @Query("DELETE FROM search_history WHERE itemId = :itemId AND itemType = :itemType")
    suspend fun deleteSearchHistoryForItem(itemId: String, itemType: String)

    @Transaction
    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistoryRow(searchHistory: SearchHistory)

    @Transaction
    suspend fun insert(searchHistory: SearchHistory) {
        insertSearchHistoryRow(searchHistory)
        trimSearchHistory()
    }

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY id DESC LIMIT 15)")
    suspend fun trimSearchHistory()

    @Delete
    suspend fun delete(searchHistory: SearchHistory)
}
