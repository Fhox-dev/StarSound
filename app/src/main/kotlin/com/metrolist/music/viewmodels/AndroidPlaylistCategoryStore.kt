package com.metrolist.music.viewmodels

import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.PlaylistCategoryEntity
import com.metrolist.music.db.entities.PlaylistCategorySongMap
import com.metrolist.music.db.entities.PlaylistCategoryWithCount
import kotlinx.coroutines.flow.Flow

/** Room transaction adapter for the shared playlist category controller. */
class AndroidPlaylistCategoryStore(
    private val database: MusicDatabase,
) : PlaylistCategoryStore {
    override fun categoriesForPlaylist(playlistId: String): Flow<List<PlaylistCategoryWithCount>> =
        database.categoriesForPlaylist(playlistId)

    override fun categorySongMapsForPlaylist(playlistId: String): Flow<List<PlaylistCategorySongMap>> =
        database.categorySongMapsForPlaylist(playlistId)

    override suspend fun insertCategory(category: PlaylistCategoryEntity) {
        database.insert(category)
    }

    override suspend fun deleteCategory(category: PlaylistCategoryEntity) {
        database.delete(category)
    }

    override suspend fun insertCategorySongMaps(maps: List<PlaylistCategorySongMap>) {
        database.insertCategorySongMaps(maps)
    }

    override suspend fun reorderCategories(orderedCategoryIds: List<String>) {
        database.withTransaction {
            orderedCategoryIds.forEachIndexed { index, categoryId ->
                updateCategoryPosition(categoryId, index)
            }
        }
    }

    override suspend fun syncAutoCategories(updates: List<Pair<PlaylistCategoryEntity, List<String>>>) {
        database.withTransaction {
            updates.forEach { (category, songIds) ->
                insert(category)
                deleteCategorySongMaps(category.id)
                insertCategorySongMaps(songIds.map { songId ->
                    PlaylistCategorySongMap(categoryId = category.id, songId = songId)
                })
            }
        }
    }
}
