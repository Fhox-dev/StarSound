package com.metrolist.music.ui.screens

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.shared.logic.HomeScrollFrameSampler
import com.metrolist.music.ui.component.LocalPerformance
import com.metrolist.music.utils.PerformanceModes
import com.metrolist.music.utils.dataStore
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MaxLaunches = 5
private val LaunchCountKey = intPreferencesKey("homePerformanceLaunchCount")
private val SlowLaunchCountKey = intPreferencesKey("homePerformanceSlowLaunchCount")
internal val HomePerformanceNoticeKey = booleanPreferencesKey("homePerformanceNoticePending")
internal val LocalHomeScrollSample = compositionLocalOf<HomeScrollSample?> { null }

internal fun MutablePreferences.setManualFolioMode(enabled: Boolean) {
    this[ReducedFolioModeKey] = enabled
    this[LaunchCountKey] = MaxLaunches + 1
    remove(SlowLaunchCountKey)
    remove(HomePerformanceNoticeKey)
}

internal class HomeScrollSample(
    val window: Window,
    private val onResult: (Boolean) -> Unit,
) {
    private val sampler = HomeScrollFrameSampler()
    var complete by mutableStateOf(false)
        private set

    fun record(duration: Long, budget: Long) {
        val result = sampler.record(duration, budget) ?: return
        complete = true
        onResult(result)
    }
}

internal class HomeScrollPerformance {
    var sample by mutableStateOf<HomeScrollSample?>(null)
    var showNotice by mutableStateOf(false)
}

@Composable
internal fun rememberHomeScrollPerformance(window: Window): HomeScrollPerformance {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val monitor = remember(window) { HomeScrollPerformance() }
    LaunchedEffect(context, window) {
        val expiresAt = withContext(Dispatchers.IO) {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime + TimeUnit.DAYS.toMillis(7)
        }
        val store = context.dataStore
        ProcessLifecycleOwner.get().lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                val current = store.data.first()
                monitor.showNotice = current[HomePerformanceNoticeKey] == true
                // Temporary power throttling should not turn into a permanent graphics preference.
                if (PerformanceModes.value.profiles.batterySaver) return@repeatOnLifecycle
                if (System.currentTimeMillis() >= expiresAt || current[ReducedFolioModeKey] == true ||
                    (current[LaunchCountKey] ?: 0) >= MaxLaunches
                ) return@repeatOnLifecycle

                val next = store.edit {
                    if ((it[LaunchCountKey] ?: 0) < MaxLaunches && it[ReducedFolioModeKey] != true) {
                        it[LaunchCountKey] = (it[LaunchCountKey] ?: 0) + 1
                    }
                }
                val launch = next[LaunchCountKey] ?: return@repeatOnLifecycle
                if (launch > MaxLaunches || next[ReducedFolioModeKey] == true) return@repeatOnLifecycle
                delay(2_000)
                monitor.sample = HomeScrollSample(window) { slow ->
                    scope.launch {
                        if (PerformanceModes.value.profiles.batterySaver || System.currentTimeMillis() >= expiresAt) return@launch
                        try {
                            store.edit {
                                if (it[LaunchCountKey] != launch || it[ReducedFolioModeKey] == true) return@edit
                                val slowLaunches = if (slow) (it[SlowLaunchCountKey] ?: 0) + 1 else 0
                                it[SlowLaunchCountKey] = slowLaunches
                                if (slowLaunches >= 2) {
                                    it[ReducedFolioModeKey] = true
                                    it[HomePerformanceNoticeKey] = true
                                }
                            }
                        } catch (_: IOException) {
                            // Keep the current mode when preferences can't be saved.
                        }
                    }
                }
                awaitCancellation()
            } catch (_: IOException) {
                // Sampling is optional when preferences can't be read or saved.
            } finally {
                monitor.sample = null
            }
        }
    }
    return monitor
}

@Composable
internal fun SampleHomeScroll(state: LazyListState) {
    val sample = LocalHomeScrollSample.current ?: return
    if (sample.complete || LocalPerformance.current.profiles.batterySaver) return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsState()
    if (lifecycleState != Lifecycle.State.RESUMED || !state.isScrollInProgress) return

    val view = LocalView.current
    DisposableEffect(sample, state, view) {
        val refreshRate = view.display?.refreshRate?.takeIf { it > 0f } ?: 60f
        val refreshBudget = (1_000_000_000.0 / refreshRate).toLong()
        val handler = Handler(Looper.getMainLooper())
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            if (state.isScrollInProgress && view.hasWindowFocus() &&
                metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L
            ) {
                val deadline = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    metrics.getMetric(FrameMetrics.DEADLINE).takeIf { it > 0L } ?: refreshBudget
                } else refreshBudget
                sample.record(metrics.getMetric(FrameMetrics.TOTAL_DURATION), deadline)
            }
        }
        sample.window.addOnFrameMetricsAvailableListener(listener, handler)
        onDispose { sample.window.removeOnFrameMetricsAvailableListener(listener) }
    }
}
