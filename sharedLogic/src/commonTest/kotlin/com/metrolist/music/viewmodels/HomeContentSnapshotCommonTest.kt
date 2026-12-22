package com.metrolist.music.viewmodels

import com.metrolist.music.utils.appendLoadedHomeSections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeContentSnapshotTest {
    @Test fun detailReturnKeepsTheSameRecommendationsAndDefersTheirReplacementUntilLeavingHome() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val snapshot = HomeContentSnapshot(scope)
            val original = listOf("Ma'", "Lil busso")
            val recommendations = MutableStateFlow(original)
            val displayed = snapshot.state(
                "similar", recommendations, List<String>::isNotEmpty,
                mergeWhileVisible = { current, incoming -> appendLoadedHomeSections(current, incoming) { it } },
            )
            recommendations.value = listOf("pending")
            snapshot.retainForDetail()
            recommendations.value = original + "new row"
            assertEquals(original, displayed.value)
            snapshot.setVisible(true)
            assertEquals(original, displayed.value)
            snapshot.retainForDetail()
            recommendations.value = listOf("Mazzini baby", "Shablo")
            assertEquals(original, snapshot.state("similar", recommendations, List<String>::isNotEmpty).value)
            snapshot.setVisible(true)
            assertEquals(original, displayed.value)
            snapshot.setVisible(false)
            assertEquals(recommendations.value, displayed.value)
        } finally {
            scope.cancel()
        }
    }

    @Test fun firstLoadResumesAfterLandingAndLeavingTheDetailStackReleasesPendingData() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val snapshot = HomeContentSnapshot(scope)
            val songs = MutableStateFlow(emptyList<String>())
            val displayed = snapshot.state("songs", songs, List<String>::isNotEmpty)
            snapshot.retainForDetail()
            songs.value = listOf("first load")
            assertEquals(emptyList(), displayed.value)
            snapshot.setVisible(true)
            assertEquals(songs.value, displayed.value)
            snapshot.retainForDetail()
            songs.value = listOf("next visit")
            snapshot.setVisible(false)
            assertEquals(songs.value, displayed.value)
        } finally {
            scope.cancel()
        }
    }

    @Test fun continuesPublishingSectionsAfterTheFirstRecommendationArrives() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val snapshot = HomeContentSnapshot(scope)
            val recommendations = MutableStateFlow<List<Int>?>(null)
            val displayed = snapshot.state(
                "recommendations", recommendations, { !it.isNullOrEmpty() },
                mergeWhileVisible = { current, incoming ->
                    appendLoadedHomeSections(current.orEmpty(), incoming.orEmpty()) { it }
                },
            )
            recommendations.value = listOf(1)
            assertEquals(listOf(1), displayed.value)
            recommendations.value = listOf(2, 1, 3)
            assertEquals(listOf(1, 2, 3), displayed.value)
            recommendations.value = (1..14).toList().reversed()
            assertEquals((1..3).toList() + (4..14).toList().reversed(), displayed.value)
            recommendations.value = listOf(100)
            assertEquals(14, displayed.value?.size)
            snapshot.setVisible(false)
            assertEquals(listOf(100), displayed.value)
        } finally {
            scope.cancel()
        }
    }

    @Test fun queuesMultipleCategoriesAndKeepsCollectingWhenHomeIsNotComposed() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val snapshot = HomeContentSnapshot(scope)
            val songs = MutableStateFlow(listOf("old song"))
            val charts = MutableStateFlow(listOf("old chart"))
            val shownSongs = snapshot.state("songs", songs, List<String>::isNotEmpty)
            val shownCharts = snapshot.state("charts", charts, List<String>::isNotEmpty)
            songs.value = listOf("new song")
            charts.value = listOf("new chart")
            songs.value = listOf("latest song")
            assertEquals(listOf("old song"), shownSongs.value)
            assertEquals(listOf("old chart"), shownCharts.value)
            snapshot.setVisible(false)
            assertEquals(listOf("latest song"), shownSongs.value)
            assertEquals(listOf("new chart"), shownCharts.value)
            charts.value = listOf("background chart")
            snapshot.setVisible(true)
            assertEquals(listOf("background chart"), snapshot.state("charts", charts, List<String>::isNotEmpty).value)
            charts.value = emptyList()
            assertEquals(listOf("background chart"), shownCharts.value)
        } finally {
            scope.cancel()
        }
    }
}
