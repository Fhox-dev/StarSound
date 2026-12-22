/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import com.metrolist.music.db.entities.PlaylistCategoryEntity
import com.metrolist.music.db.entities.PlaylistCategorySongMap
import com.metrolist.music.db.entities.PlaylistCategoryWithCount
import com.metrolist.music.utils.sharedIoDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Shared category state and rules for saved and virtual playlists. */
class PlaylistCategoryController(
    private val store: PlaylistCategoryStore,
    private val playlistId: String,
    private val scope: CoroutineScope,
) {
    private val writeMutex = Mutex()

    val categories: StateFlow<List<PlaylistCategoryWithCount>> =
        store
            .categoriesForPlaylist(playlistId)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val songCategoryIds: StateFlow<Map<String, List<String>>> =
        store
            .categorySongMapsForPlaylist(playlistId)
            .map { maps -> maps.groupBy({ it.songId }, { it.categoryId }) }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    fun createCategory(name: String, colorHex: String? = null): PlaylistCategoryEntity {
        val category = PlaylistCategoryEntity(
            playlistId = playlistId,
            name = name,
            colorHex = colorHex,
            position = categories.value.size,
        )
        launchDatabaseWrite { store.insertCategory(category) }
        return category
    }

    /** No-op for auto (genre-derived) categories — those can only be repositioned. */
    fun removeCategory(category: PlaylistCategoryEntity) {
        if (category.isAuto) return
        launchDatabaseWrite { store.deleteCategory(category) }
    }

    fun addSongsToCategories(songIds: List<String>, categoryIds: List<String>) {
        if (songIds.isEmpty() || categoryIds.isEmpty()) return
        val maps = songIds.flatMap { songId ->
            categoryIds.map { categoryId -> PlaylistCategorySongMap(categoryId = categoryId, songId = songId) }
        }
        launchDatabaseWrite { store.insertCategorySongMaps(maps) }
    }

    /** Persists a full drag-reorder result — [orderedCategoryIds] is the new top-to-bottom order. */
    fun reorderCategories(orderedCategoryIds: List<String>) {
        scope.launch(sharedIoDispatcher) {
            writeMutex.withLock {
                store.reorderCategories(orderedCategoryIds)
            }
        }
    }

    /**
     * Upserts one auto category per genre with >=2 matching songs and syncs its membership.
     * Safe to call every time genre resolution
     * settles — matching by name is idempotent, and song maps are fully replaced each time.
     */
    fun syncAutoCategories(genreBySongId: Map<String, List<String>>) {
        val songIdsByGenre = mutableMapOf<String, MutableList<String>>()
        genreBySongId.forEach { (songId, genres) ->
            genres.forEach { genre -> songIdsByGenre.getOrPut(genre) { mutableListOf() }.add(songId) }
        }
        val qualifyingGenres = songIdsByGenre.filterValues { it.size >= 2 }
        if (qualifyingGenres.isEmpty()) return

        val existingAuto = categories.value.filter { it.category.isAuto }
        val existingByName = existingAuto.associateBy { it.category.name }
        var nextPosition = categories.value.size

        scope.launch(sharedIoDispatcher) {
            writeMutex.withLock {
                val updates = qualifyingGenres.map { (genre, songIds) ->
                    val category = existingByName[genre]?.category ?: PlaylistCategoryEntity(
                        playlistId = playlistId,
                        name = genre,
                        isAuto = true,
                        position = nextPosition++,
                    )
                    category to songIds
                }
                store.syncAutoCategories(updates)
            }
        }
    }

    private fun launchDatabaseWrite(block: suspend () -> Unit) {
        scope.launch(sharedIoDispatcher) {
            writeMutex.withLock { block() }
        }
    }
}
