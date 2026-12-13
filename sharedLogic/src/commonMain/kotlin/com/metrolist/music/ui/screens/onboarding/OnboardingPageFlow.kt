/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.onboarding

enum class OnboardingPage {
    Welcome,
    DevicePerformance,
    GestureNavigation,
    Account,
    Artists,
}

object OnboardingPageFlowPolicy {
    fun pages(includeDevicePerformance: Boolean): List<OnboardingPage> = buildList {
        add(OnboardingPage.Welcome)
        if (includeDevicePerformance) add(OnboardingPage.DevicePerformance)
        add(OnboardingPage.GestureNavigation)
        add(OnboardingPage.Account)
        add(OnboardingPage.Artists)
    }
}
