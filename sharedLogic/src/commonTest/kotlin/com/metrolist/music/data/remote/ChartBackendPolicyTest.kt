package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChartBackendPolicyTest {
    private val isoCodes = setOf("it", "us", "jp", "gb")

    @Test
    fun playlistIdsKeepChartSourceAndRejectUnrelatedOrUnsafeRoutes() {
        assertEquals("LP_CHART_it", ChartBackendPolicy.playlistId("it"))
        assertEquals("LP_CHART_global", ChartBackendPolicy.playlistId("global"))
        assertEquals("it", ChartBackendPolicy.marketCode("LP_CHART_it", isoCodes))
        assertEquals("global", ChartBackendPolicy.marketCode("LP_CHART_global", isoCodes))
        listOf(
            "", "LP_LIKED", "LPabc", "RDTMAabc", "LP_CHART_", "LP_CHART_IT", "LP_CHART_GLOBAL",
            "LP_CHART_zz", "LP_CHART_it/../global", "LP_CHART_global?market=it",
        ).forEach { assertNull(ChartBackendPolicy.marketCode(it, isoCodes), it) }
    }

    @Test
    fun freshChartIsReusedUntilTheNextUtcDay() {
        val noonUtc = 12L * 60 * 60 * 1000
        assertFalse(ChartBackendPolicy.needsRefresh(noonUtc, noonUtc + 3 * 60 * 60 * 1000))
        assertFalse(ChartBackendPolicy.needsRefresh(noonUtc, noonUtc + 4 * 60 * 60 * 1000))
        assertFalse(ChartBackendPolicy.needsRefresh(noonUtc, 86_399_999L))
        assertTrue(ChartBackendPolicy.needsRefresh(noonUtc, 86_400_000L))
        assertEquals(1L, ChartBackendPolicy.millisUntilNextDay(86_399_999L))
        assertTrue(ChartBackendPolicy.needsRefresh(86_399_000L, 86_401_000L))
        assertTrue(ChartBackendPolicy.needsRefresh(1_000L, 999L))
        assertFalse(ChartBackendPolicy.needsRefresh(-1L, -1L))
    }

    @Test
    fun savedRankingOnlyAdvancesWithinTheLiveDateWindow() {
        val today = "2026-10-07"
        assertTrue(ChartBackendPolicy.shouldUpdateSavedChart("2026-10-05", null, today))
        assertTrue(ChartBackendPolicy.shouldUpdateSavedChart("2026-10-05", "2026-10-05", today))
        assertTrue(ChartBackendPolicy.shouldUpdateSavedChart("2026-10-06", "2026-10-05", today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("2026-10-04", "2026-10-05", today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("2022-04-07", null, today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("2026-09-29", null, today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("2026-10-09", null, today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("broken", null, today))
        assertFalse(ChartBackendPolicy.shouldUpdateSavedChart("2026-02-30", null, today))
        assertTrue(ChartBackendPolicy.shouldUpdateSavedChart("2026-09-30", null, today))
    }

    @Test
    fun rankingReplacementPreservesIncrementalResolutions() {
        val fingerprint = "fingerprint-a"
        assertFalse(ChartBackendPolicy.shouldReplaceSavedChart(fingerprint, fingerprint, "2026-10-05", "2026-10-05"))
        assertFalse(ChartBackendPolicy.shouldReplaceSavedChart(null, fingerprint, "2026-10-05", "2026-10-05"))
        assertTrue(ChartBackendPolicy.shouldReplaceSavedChart(fingerprint, "fingerprint-b", "2026-10-05", "2026-10-05"))
        assertTrue(ChartBackendPolicy.shouldReplaceSavedChart(fingerprint, fingerprint, "2026-10-05", "2026-10-06"))
    }
}
