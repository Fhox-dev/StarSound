package com.metrolist.music.viewmodels

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryOverviewTest {
    @Test
    fun showsCachedCountsDuringAnImportAndResumesLocalUpdates() = runBlocking {
        val counts = MutableStateFlow(80)
        val syncing = MutableStateFlow(true)
        val shown = mutableListOf<Int>()
        val collector = launch(Dispatchers.Unconfined) {
            counts.holdDuringLibraryImport(syncing).distinctUntilChanged().collect { shown.add(it) }
        }
        try {
            counts.value = 10
            counts.value = 82
            assertEquals(listOf(80), shown)
            syncing.value = false
            counts.value = 83
            assertEquals(listOf(80, 82, 83), shown)
            syncing.value = true
            counts.value = 5
            counts.value = 0
            syncing.value = false
            assertEquals(listOf(80, 82, 83, 0), shown)
        } finally {
            collector.cancelAndJoin()
        }
    }
}
