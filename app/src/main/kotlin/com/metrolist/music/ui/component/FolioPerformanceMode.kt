package com.metrolist.music.ui.component

import android.app.ActivityManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.metrolist.music.shared.logic.FolioEffectPolicy
import com.metrolist.music.shared.logic.PerformanceState
import com.metrolist.music.shared.ui.IrideDesignTokens

internal val FolioLowPerformanceSurfaceColor = IrideDesignTokens.FolioLowPerformanceSurface

@Composable
internal fun rememberFolioDeviceProfile(): FolioDeviceProfile {
    val context = LocalContext.current
    return remember(context) {
        FolioDeviceProfile(
            lowRam = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true,
            supportsFullMotion = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM,
        )
    }
}

internal typealias FolioEffect = FolioEffectPolicy

internal val AdvancedLyricsEffectsKey = booleanPreferencesKey("advancedLyricsEffects")
internal val LocalPerformance = compositionLocalOf { PerformanceState() }

@Composable
internal fun rememberSimplifiedFolioEffect(effect: FolioEffect): State<Boolean> {
    val mode = LocalPerformance.current
    return rememberUpdatedState(
        when (effect) {
            FolioEffect.ActionButtons, FolioEffect.FloatingBar -> mode.glass
            FolioEffect.DetailOpening -> mode.cards
            FolioEffect.Menus, FolioEffect.HomeOpening, FolioEffect.Search, FolioEffect.BackGesture -> mode.animations
            FolioEffect.PlayerOpening -> false
        },
    )
}
