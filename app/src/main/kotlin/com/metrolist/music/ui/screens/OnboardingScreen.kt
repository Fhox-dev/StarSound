/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.constants.Android14AcknowledgedBuildKey
import com.metrolist.music.constants.OnboardingCompletedKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.ui.component.rememberFolioDeviceProfile
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary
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
    val gesturePage = if (device.needsIntroduction) 2 else 1
    val accountPage = gesturePage + 1
    val artistsPage = accountPage + 1
    val pagerState = rememberPagerState { artistsPage + 1 }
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
                val acceptedBuild = if (device.sdk == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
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
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                CompositionLocalProvider(LocalExperienceVisible provides (pagerState.settledPage == page)) {
                    when (page) {
                        0 -> OnboardingWelcomePage(welcomeEntrance, welcomePlayer, leaving = !onWelcome, onNext = { goTo(1) })
                        gesturePage -> GestureNavigationFlow(
                            mode = navigationMode,
                            applyInsets = false,
                            onComplete = { goTo(accountPage) },
                        )
                        accountPage -> OnboardingAccountPage(
                            onContinue = { connected ->
                                if (connected) finish() else goTo(artistsPage)
                            },
                            enabled = !finishing,
                            saveFailed = saveFailed,
                        )
                        artistsPage -> OnboardingArtistPage(
                            homeViewModel = homeViewModel,
                            enabled = !finishing,
                            onContinue = ::finish,
                        )
                        else -> DevicePerformancePage(
                            device = device,
                            fullMotion = fullMotion,
                            onFullMotionChange = {
                                fullMotion = it
                                changedPerformanceMode = true
                            },
                            onNext = { goTo(gesturePage) },
                            applyInsets = false,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp, bottom = 16.dp)
                    .graphicsLayer {
                        alpha = if (pagerState.currentPage == 0) (2f * welcomeEntrance.value - 1f).coerceIn(0f, 1f) else 1f
                    }
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = pagerState.currentPage.toFloat(),
                            range = 0f..(pagerState.pageCount - 1).toFloat(),
                            steps = pagerState.pageCount - 2,
                        )
                    },
            ) {
                repeat(pagerState.pageCount) { index ->
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 3.dp)
                            .clip(FolioShape(1.dp))
                            .background(
                                if (pagerState.currentPage == index) MaterialTheme.colorScheme.textPrimary
                                else MaterialTheme.colorScheme.strokeHairline,
                            ),
                    )
                }
            }
        }
    }
}
