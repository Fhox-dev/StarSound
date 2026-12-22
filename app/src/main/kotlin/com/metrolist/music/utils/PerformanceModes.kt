package com.metrolist.music.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.shared.logic.FolioEffectPolicy
import com.metrolist.music.shared.logic.PerformanceOption
import com.metrolist.music.shared.logic.PerformanceProfiles
import com.metrolist.music.shared.logic.PerformanceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal val PerformanceOption.preferenceKey get() = booleanPreferencesKey(key)

// Preserve an explicit opt-out when several old switches become one.
private fun Preferences.selected(option: PerformanceOption): Boolean {
    this[option.preferenceKey]?.let { return it }
    fun enabled(effect: FolioEffectPolicy) = this[booleanPreferencesKey(effect.simplifyPreferenceKey)] != false
    return when (option) {
        PerformanceOption.Glass -> enabled(FolioEffectPolicy.FloatingBar) && enabled(FolioEffectPolicy.ActionButtons)
        PerformanceOption.Animations -> enabled(FolioEffectPolicy.Search) && enabled(FolioEffectPolicy.HomeOpening) &&
            enabled(FolioEffectPolicy.Menus) && enabled(FolioEffectPolicy.BackGesture)
        PerformanceOption.Cards -> enabled(FolioEffectPolicy.DetailOpening)
        else -> option.defaultEnabled
    }
}

/** One application-scoped source for Compose, playback and downloads, even without an Activity. */
internal object PerformanceModes {
    private val current = MutableStateFlow(PerformanceState())
    val state = current.asStateFlow()
    val value get() = state.value

    fun start(context: Context, scope: CoroutineScope) {
        val power = context.getSystemService(PowerManager::class.java)
        val network = context.getSystemService(ConnectivityManager::class.java)
        var settings = context.dataStore.snapshot()
        var batterySaver = false
        var dataSaver = false

        fun publish() {
            val profiles = PerformanceProfiles(
                lowPerformance = settings[ReducedFolioModeKey] == true,
                batterySaver = settings[AutoReducedFolioModeKey] != false && batterySaver,
                dataSaver = dataSaver,
            )
            current.value = PerformanceState(profiles, PerformanceOption.entries.filterTo(mutableSetOf()) {
                settings.selected(it)
            })
        }

        fun refreshSystem() {
            batterySaver = power?.isPowerSaveMode == true
            // Android can exempt the app from background restrictions while Data Saver is still on.
            dataSaver = when (network?.restrictBackgroundStatus) {
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED,
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED -> true
                else -> false
            }
            publish()
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refreshSystem()
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED).apply {
            addAction(ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshSystem()
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = refreshSystem()
        })
        scope.launch(Dispatchers.Main.immediate) {
            context.dataStore.data.collect {
                settings = it
                publish()
            }
        }
    }
}
