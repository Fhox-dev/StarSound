/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.constants.Android14AcknowledgedBuildKey
import com.metrolist.music.constants.OnboardingCompletedKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.ui.component.rememberFolioDeviceProfile
import com.metrolist.music.ui.screens.onboarding.OnboardingPage
import com.metrolist.music.ui.screens.onboarding.OnboardingPageFlowPolicy
import com.metrolist.music.ui.screens.onboarding.SharedOnboardingPagerContent
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import com.metrolist.music.viewmodels.HomeViewModel
import java.io.IOException
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(navController: NavController, homeViewModel: HomeViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigationMode = LocalSystemNavigationMode.current
    val device = rememberFolioDeviceProfile()
    val pages = remember(device.needsIntroduction) {
        OnboardingPageFlowPolicy.pages(includeDevicePerformance = device.needsIntroduction)
    }
    val gesturePage = pages.indexOf(OnboardingPage.GestureNavigation)
    val accountPage = pages.indexOf(OnboardingPage.Account)
    val artistsPage = pages.indexOf(OnboardingPage.Artists)
    val pagerState = rememberPagerState { pages.size }
    val reducedMotion = rememberReducedMotion()
    val welcomeEntrance = rememberWelcomeEntrance(reducedMotion, pagerState.currentPage == 0)
    val onWelcome = pagerState.targetPage == 0
    val welcomePlayer = rememberOnboardingWelcomeAudio(onWelcome)
    var fullMotion by rememberSaveable {
        mutableStateOf(!device.lightweight(context.dataStore[ReducedFolioModeKey] ?: device.defaultLightweightMode))
    }
    var changedPerformanceMode by rememberSaveable { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    fun goTo(page: Int) {
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(page)
            else pagerState.animateScrollToPage(page)
        }
    }

    fun finish(artists: List<ArtistItem> = emptyList()) {
        if (finishing) return
        finishing = true
        saveFailed = false
        scope.launch {
            try {
                homeViewModel.saveOnboardingArtists(artists)
                val acceptedBuild = if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    deviceExperienceBuildIdentity(context)
                } else null
                context.dataStore.edit {
                    it[OnboardingCompletedKey] = true
                    if (acceptedBuild != null) it[Android14AcknowledgedBuildKey] = acceptedBuild
                    if (changedPerformanceMode) it.setManualFolioMode(!fullMotion)
                }
                navController.navigate(Screens.Home.route) {
                    popUpTo("onboarding") { inclusive = true }
                }
            } catch (_: IOException) {
                saveFailed = true
            } finally {
                finishing = false
            }
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        if (!finishing) goTo(pagerState.currentPage - 1)
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        OnboardingWelcomeBackdrop(visible = onWelcome, reducedMotion = reducedMotion)
        SharedOnboardingPagerContent(
            pagerState = pagerState,
            welcomeIndicatorAlpha = if (pagerState.currentPage == 0) {
                (2f * welcomeEntrance.value - 1f).coerceIn(0f, 1f)
            } else 1f,
        ) { page ->
            CompositionLocalProvider(LocalExperienceVisible provides (pagerState.settledPage == page)) {
                when (pages[page]) {
                    OnboardingPage.Welcome -> OnboardingWelcomePage(
                        welcomeEntrance,
                        welcomePlayer,
                        leaving = !onWelcome,
                        onNext = { goTo(pages.indexOf(OnboardingPage.Welcome) + 1) },
                    )
                    OnboardingPage.DevicePerformance -> DevicePerformancePage(
                        device = device,
                        fullMotion = fullMotion,
                        onFullMotionChange = {
                            fullMotion = it
                            changedPerformanceMode = true
                        },
                        onNext = { goTo(gesturePage) },
                        applyInsets = false,
                    )
                    OnboardingPage.GestureNavigation -> GestureNavigationFlow(
                        mode = navigationMode,
                        applyInsets = false,
                        onComplete = { goTo(accountPage) },
                    )
                    OnboardingPage.Account -> OnboardingAccountPage(
                        onContinue = { connected ->
                            if (connected) finish() else goTo(artistsPage)
                        },
                        enabled = !finishing,
                        saveFailed = saveFailed,
                    )
                    OnboardingPage.Artists -> OnboardingArtistPage(
                        homeViewModel = homeViewModel,
                        enabled = !finishing,
                        onContinue = ::finish,
                    )
                }
            }
        }
    }
}
