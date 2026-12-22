package com.metrolist.music.shared.logic

import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.utils.browsingThumbnail
import kotlin.test.Test
import kotlin.test.assertEquals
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
    fun eachProfileEnablesOnlyTheApprovedOptions() {
        val graphics = setOf(PerformanceOption.Glass, PerformanceOption.Animations, PerformanceOption.Cards)
        val images = setOf(PerformanceOption.Images)
        val background = images + PerformanceOption.Background
        val data = background + setOf(PerformanceOption.PlayerCover, PerformanceOption.Downloads, PerformanceOption.OnlineQuality)
        val all = PerformanceOption.entries.toSet()
        for (low in listOf(false, true)) for (battery in listOf(false, true)) for (saver in listOf(false, true)) {
            val profiles = PerformanceProfiles(low, battery, saver)
            val expected = buildSet {
                if (low) addAll(graphics + images)
                if (battery) addAll(background)
                if (saver) addAll(data)
            }
            val mode = PerformanceState(profiles, all)
            assertEquals(expected, all.filterTo(mutableSetOf(), mode::active), profiles.toString())
            assertFalse(graphics.any(mode.copyForPlayer()::active))
            assertEquals(saver, mode.copyForPlayer().smallerPlayerCover)
            assertEquals(if (saver) AudioQuality.LOW else AudioQuality.HIGHEST, mode.streamingQuality(AudioQuality.HIGHEST))
            for (disabled in all) {
                val custom = mode.copy(selected = all - disabled)
                assertEquals(expected - disabled, all.filterTo(mutableSetOf(), custom::active))
            }
        }
    }

    @Test
    fun playerArtworkRequiresBothExplicitConsentAndDataSaver() {
        val initial = PerformanceState(PerformanceProfiles(dataSaver = true))
        assertTrue(initial.lowerOnlineQuality)
        assertFalse(initial.smallerPlayerCover)
        val chosen = initial.copy(selected = setOf(PerformanceOption.PlayerCover))
        assertTrue(chosen.smallerPlayerCover)
        assertFalse(chosen.lowerOnlineQuality)
        val off = chosen.copy(profiles = PerformanceProfiles(lowPerformance = true, batterySaver = true))
        assertFalse(off.smallerPlayerCover)
        assertTrue(off.copy(profiles = initial.profiles).smallerPlayerCover)
    }

    @Test
    fun thumbnailLimitsKeepAspectRatioAndNeverEnlargeImages() {
        val base = "https://lh3.googleusercontent.com/cover"
        assertEquals(base + "=w256-h128-p", (base + "=w800-h400-p").browsingThumbnail())
        assertEquals(base + "=s256-c", (base + "=s1200-c").browsingThumbnail())
        val small = base + "=w160-h160"
        assertEquals(small, small.browsingThumbnail())
        val other = "https://example.org/a=w1200-h1200"
        assertEquals(other, other.browsingThumbnail())
        assertEquals("https://is1-ssl.mzstatic.com/image/256x256bb.jpg",
            "https://is1-ssl.mzstatic.com/image/1200x1200bb.jpg".browsingThumbnail())
    }
}
