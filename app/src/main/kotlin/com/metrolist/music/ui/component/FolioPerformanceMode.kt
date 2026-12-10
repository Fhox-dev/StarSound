package com.metrolist.music.ui.component

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.metrolist.music.R
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.shared.logic.FolioEffectPolicy
import com.metrolist.music.shared.logic.FolioPerformancePolicy
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.utils.rememberPreference

internal val FolioLowPerformanceSurfaceColor = IrideDesignTokens.FolioLowPerformanceSurface

internal data class FolioDeviceProfile(val lowRam: Boolean, val sdk: Int) {
    val defaultLightweightMode: Boolean get() = false
    val supportsFullMotion: Boolean get() = sdk >= Build.VERSION_CODES.VANILLA_ICE_CREAM
    val recommendedLowPowerMode: Boolean
        get() = FolioPerformancePolicy.recommendsLightweightMode(lowRam, supportsFullMotion)
    val needsIntroduction: Boolean get() = recommendedLowPowerMode
    fun lightweight(preference: Boolean): Boolean = preference
}

@Composable
internal fun rememberFolioDeviceProfile(): FolioDeviceProfile {
    val context = LocalContext.current
    return remember(context) {
        FolioDeviceProfile(
            lowRam = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true,
            sdk = Build.VERSION.SDK_INT,
        )
    }
}

internal typealias FolioEffect = FolioEffectPolicy

internal val FolioEffect.simplifyKey
    get() = booleanPreferencesKey(simplifyPreferenceKey)

@get:StringRes
internal val FolioEffect.title: Int
    get() = when (this) {
        FolioEffect.FloatingBar -> R.string.visual_effect_floating_bar
        FolioEffect.ActionButtons -> R.string.visual_effect_action_buttons
        FolioEffect.Search -> R.string.visual_effect_search
        FolioEffect.DetailOpening -> R.string.visual_effect_detail_opening
        FolioEffect.PlayerOpening -> R.string.visual_effect_player_opening
        FolioEffect.Menus -> R.string.visual_effect_menus
        FolioEffect.BackGesture -> R.string.visual_effect_back_gesture
        FolioEffect.HomeOpening -> R.string.visual_effect_home_opening
    }

internal val AdvancedLyricsEffectsKey = booleanPreferencesKey("advancedLyricsEffects")
internal val LocalFolioLowPowerMode = staticCompositionLocalOf { false }

@Composable
internal fun rememberSimplifiedFolioEffect(
    effect: FolioEffect,
    lowPowerMode: Boolean = LocalFolioLowPowerMode.current,
): State<Boolean> {
    val simplify = rememberPreference(effect.simplifyKey, true)
    return remember(lowPowerMode, simplify) {
        derivedStateOf { lowPowerMode && simplify.value }
    }
}

/** Recommend lighter effects where needed, while honoring the user's saved choice. */
@Composable
internal fun rememberLightweightFolioMode(): State<Boolean> {
    val context = LocalContext.current.applicationContext
    val device = rememberFolioDeviceProfile()
    val preference = rememberPreference(ReducedFolioModeKey, device.defaultLightweightMode)
    val autoEnabled = rememberPreference(AutoReducedFolioModeKey, true)
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var powerSaveMode by remember(powerManager) { mutableStateOf(powerManager?.isPowerSaveMode == true) }

    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    powerSaveMode = powerManager?.isPowerSaveMode == true
                }
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        powerSaveMode = powerManager?.isPowerSaveMode == true
        onDispose { context.unregisterReceiver(receiver) }
    }

    return remember(device, preference, autoEnabled, powerSaveMode) {
        derivedStateOf {
            FolioPerformancePolicy.shouldUseLightweightMode(
                userSelectedLightweight = device.lightweight(preference.value),
                automaticPowerSaveMode = autoEnabled.value,
                systemPowerSaveEnabled = powerSaveMode,
            )
        }
    }
}
