package com.metrolist.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
internal fun OnboardingLaunchOverlay(reveal: OnboardingLaunchReveal, currentRoute: String?) {
    BackHandler {}
    SharedOnboardingLaunchOverlay(reveal, currentRoute)
}
