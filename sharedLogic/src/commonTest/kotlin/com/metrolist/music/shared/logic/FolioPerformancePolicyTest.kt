package com.metrolist.music.shared.logic

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FolioPerformancePolicyTest {
    @Test
    fun recommendsLightweightModeForLowRamOrLimitedMotionDevices() {
        assertTrue(FolioPerformancePolicy.recommendsLightweightMode(lowRamDevice = true, supportsFullMotion = true))
        assertTrue(FolioPerformancePolicy.recommendsLightweightMode(lowRamDevice = false, supportsFullMotion = false))
        assertFalse(FolioPerformancePolicy.recommendsLightweightMode(lowRamDevice = false, supportsFullMotion = true))
    }

    @Test
    fun automaticModeFollowsSystemPowerSaverWithoutChangingManualChoice() {
        assertTrue(
            FolioPerformancePolicy.shouldUseLightweightMode(
                userSelectedLightweight = false,
                automaticPowerSaveMode = true,
                systemPowerSaveEnabled = true,
            ),
        )
        assertFalse(
            FolioPerformancePolicy.shouldUseLightweightMode(
                userSelectedLightweight = false,
                automaticPowerSaveMode = false,
                systemPowerSaveEnabled = true,
            ),
        )
        assertTrue(
            FolioPerformancePolicy.shouldUseLightweightMode(
                userSelectedLightweight = true,
                automaticPowerSaveMode = false,
                systemPowerSaveEnabled = false,
            ),
        )
    }
}
