package com.metrolist.music.utils

import com.metrolist.music.ui.component.FolioDeviceProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolioDeviceProfileTest {
    @Test fun recommendationsNeverOverrideSavedChoice() {
        val modern = FolioDeviceProfile(lowRam = false, sdk = 35)
        val legacy = modern.copy(sdk = 34)
        val lowRam = modern.copy(lowRam = true)

        assertFalse(modern.needsIntroduction)
        assertTrue(legacy.needsIntroduction)
        assertTrue(lowRam.needsIntroduction)
        assertFalse(lowRam.copy(sdk = 34).lightweight(preference = false))
        assertFalse(lowRam.lightweight(preference = false))
        assertTrue(lowRam.lightweight(preference = true))
        assertFalse(legacy.lightweight(preference = legacy.lowRam))
        assertFalse(modern.lightweight(preference = modern.lowRam))
        for (sdk in listOf(28, 31, 34, 35, 36)) {
            assertFalse(FolioDeviceProfile(lowRam = false, sdk = sdk).defaultLightweightMode)
            assertFalse(FolioDeviceProfile(lowRam = true, sdk = sdk).defaultLightweightMode)
        }
    }
}
