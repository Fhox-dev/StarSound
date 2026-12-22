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
import androidx.room3.Transaction
import androidx.room3.Update
import com.metrolist.music.db.entities.PlaylistCategoryEntity
import com.metrolist.music.db.entities.PlaylistCategorySongMap
import com.metrolist.music.db.entities.PlaylistCategoryWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistCategoryDao {
    @Transaction
    @Query(
        """
        SELECT playlist_category.*, COUNT(playlist_category_song_map.songId) AS songCount
        FROM playlist_category
        LEFT JOIN playlist_category_song_map ON playlist_category.id = playlist_category_song_map.categoryId
        WHERE playlist_category.playlistId = :playlistId
        GROUP BY playlist_category.id
        ORDER BY playlist_category.position
        """,
    )
    fun categoriesForPlaylist(playlistId: String): Flow<List<PlaylistCategoryWithCount>>

    @Transaction
    @Query(
        """
        SELECT playlist_category_song_map.*
        FROM playlist_category_song_map
        JOIN playlist_category ON playlist_category.id = playlist_category_song_map.categoryId
        WHERE playlist_category.playlistId = :playlistId
        """,
    )
    fun categorySongMapsForPlaylist(playlistId: String): Flow<List<PlaylistCategorySongMap>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: PlaylistCategoryEntity)

    @Update
    suspend fun update(category: PlaylistCategoryEntity)

    @Delete
    suspend fun delete(category: PlaylistCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategorySongMaps(maps: List<PlaylistCategorySongMap>)

    @Query("DELETE FROM playlist_category_song_map WHERE categoryId = :categoryId")
    suspend fun deleteCategorySongMaps(categoryId: String)

    @Query("UPDATE playlist_category SET position = :position WHERE id = :categoryId")
    suspend fun updateCategoryPosition(categoryId: String, position: Int)

    @Query("DELETE FROM playlist_category WHERE playlistId = :playlistId")
    suspend fun deleteCategoriesForPlaylist(playlistId: String)
}
