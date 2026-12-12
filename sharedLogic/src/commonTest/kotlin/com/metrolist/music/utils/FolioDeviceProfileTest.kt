package com.metrolist.music.utils

import com.metrolist.music.ui.component.FolioDeviceProfile
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FolioDeviceProfileTest {
    @Test fun recommendationsNeverOverrideSavedChoice() {
        val modern = FolioDeviceProfile(lowRam = false, supportsFullMotion = true)
        val legacy = modern.copy(supportsFullMotion = false)
        val lowRam = modern.copy(lowRam = true)

        assertFalse(modern.needsIntroduction)
        assertTrue(legacy.needsIntroduction)
        assertTrue(lowRam.needsIntroduction)
        assertFalse(lowRam.copy(supportsFullMotion = false).lightweight(preference = false))
        assertFalse(lowRam.lightweight(preference = false))
        assertTrue(lowRam.lightweight(preference = true))
        assertFalse(legacy.lightweight(preference = legacy.lowRam))
        assertFalse(modern.lightweight(preference = modern.lowRam))
        for (supportsFullMotion in listOf(false, true)) {
            assertFalse(FolioDeviceProfile(lowRam = false, supportsFullMotion = supportsFullMotion).defaultLightweightMode)
            assertFalse(FolioDeviceProfile(lowRam = true, supportsFullMotion = supportsFullMotion).defaultLightweightMode)
        }
    }
}
