package com.metrolist.music.viewmodels

import com.metrolist.music.db.entities.PlaylistCategoryEntity
import com.metrolist.music.db.entities.PlaylistCategorySongMap
import com.metrolist.music.db.entities.PlaylistCategoryWithCount
import kotlinx.coroutines.flow.Flow

/** Platform persistence boundary used by the shared playlist category controller. */
interface PlaylistCategoryStore {
    fun categoriesForPlaylist(playlistId: String): Flow<List<PlaylistCategoryWithCount>>
    fun categorySongMapsForPlaylist(playlistId: String): Flow<List<PlaylistCategorySongMap>>
    suspend fun insertCategory(category: PlaylistCategoryEntity)
    suspend fun deleteCategory(category: PlaylistCategoryEntity)
    suspend fun insertCategorySongMaps(maps: List<PlaylistCategorySongMap>)
    suspend fun reorderCategories(orderedCategoryIds: List<String>)
    suspend fun syncAutoCategories(updates: List<Pair<PlaylistCategoryEntity, List<String>>>)
}
