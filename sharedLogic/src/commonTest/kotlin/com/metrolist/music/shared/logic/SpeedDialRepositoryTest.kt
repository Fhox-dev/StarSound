package com.metrolist.music.shared.logic

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.db.daos.SpeedDialDao
import com.metrolist.music.db.entities.SpeedDialItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpeedDialRepositoryTest {
    @Test
    fun togglePinsThenUnpinsUsingTheExistingItemMapping() = runTest {
        val dao = FakeSpeedDialDao()
        val repository = SpeedDialRepository(dao)
        val song = SongItem(
            id = "song-id",
            title = "Song title",
            artists = listOf(Artist("Artist", null)),
            thumbnail = "cover-url",
        )

        assertFalse(repository.observePinned(song.id).first())
        repository.toggle(song)

        assertTrue(repository.observePinned(song.id).first())
        assertEquals("Song title", repository.observeItems().first().single().title)

        repository.toggle(song)

        assertFalse(repository.observePinned(song.id).first())
        assertTrue(repository.observeItems().first().isEmpty())
    }

    private class FakeSpeedDialDao : SpeedDialDao {
        private val items = MutableStateFlow<List<SpeedDialItem>>(emptyList())

        override fun getAll(): Flow<List<SpeedDialItem>> = items

        override suspend fun insert(item: SpeedDialItem) {
            items.value = (items.value.filterNot { it.id == item.id } + item).sortedBy { it.createDate }
        }

        override suspend fun delete(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override fun isPinned(id: String): Flow<Boolean> = items.map { current ->
            current.any { it.id == id }
        }
    }
}
