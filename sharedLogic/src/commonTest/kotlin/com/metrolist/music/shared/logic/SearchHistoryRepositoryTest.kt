package com.metrolist.music.shared.logic

import com.metrolist.music.db.daos.SearchHistoryDao
import com.metrolist.music.db.entities.SearchHistory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchHistoryRepositoryTest {
    @Test
    fun artistOpenWriteCompletesWhenCallingScopeIsCancelled() = runTest {
        val dao = RecordingSearchHistoryDao()
        val repository = SearchHistoryRepository(dao)

        val writer = launch { repository.recordArtistOpen("artist-id", "  Artist Name  ", null) }
        runCurrent()
        writer.cancel()
        writer.join()

        assertEquals("Artist Name", dao.inserted.single().title)
    }

    private class RecordingSearchHistoryDao : SearchHistoryDao {
        val inserted = mutableListOf<SearchHistory>()

        override fun searchHistory(query: String): Flow<List<SearchHistory>> = emptyFlow()

        override suspend fun deleteSearchHistoryForItem(itemId: String, itemType: String) = Unit

        override suspend fun clearSearchHistory() = Unit

        override suspend fun insertSearchHistoryRow(searchHistory: SearchHistory) = Unit

        override suspend fun insert(searchHistory: SearchHistory) {
            delay(1)
            inserted += searchHistory
        }

        override suspend fun trimSearchHistory() = Unit

        override suspend fun delete(searchHistory: SearchHistory) = Unit
    }
}
