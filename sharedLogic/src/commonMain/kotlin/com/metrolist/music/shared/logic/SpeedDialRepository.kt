package com.metrolist.music.shared.logic

import com.metrolist.innertube.models.YTItem
import com.metrolist.music.db.daos.SpeedDialDao
import com.metrolist.music.db.entities.SpeedDialItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Shared Speed Dial operations over the platform-provided Room DAO. */
class SpeedDialRepository(
    private val dao: SpeedDialDao,
) {
    fun observeItems(): Flow<List<SpeedDialItem>> = dao.getAll()

    fun observePinned(id: String): Flow<Boolean> = dao.isPinned(id)

    suspend fun insert(item: SpeedDialItem) = dao.insert(item)

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun toggle(item: YTItem) {
        val stored = SpeedDialItem.fromYTItem(item)
        if (dao.isPinned(stored.id).first()) {
            dao.delete(stored.id)
        } else {
            dao.insert(stored)
        }
    }
}
