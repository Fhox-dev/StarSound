/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals

class OnboardingPageFlowPolicyTest {
    @Test
    fun insertsPerformancePageOnlyWhenDeviceNeedsIntroduction() {
        assertEquals(
            listOf(
                OnboardingPage.Welcome,
                OnboardingPage.GestureNavigation,
                OnboardingPage.Account,
                OnboardingPage.Artists,
            ),
            OnboardingPageFlowPolicy.pages(includeDevicePerformance = false),
        )
        assertEquals(
            listOf(
                OnboardingPage.Welcome,
                OnboardingPage.DevicePerformance,
                OnboardingPage.GestureNavigation,
                OnboardingPage.Account,
                OnboardingPage.Artists,
            ),
            OnboardingPageFlowPolicy.pages(includeDevicePerformance = true),
        )
    }
}
