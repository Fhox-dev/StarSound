package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.constants.PlayerLowResolutionCoversKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.ui.component.AdvancedLyricsEffectsKey
import com.metrolist.music.ui.component.FolioEffect
import com.metrolist.music.ui.component.simplifyKey
import com.metrolist.music.ui.component.title
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.screens.settings.ToggleSettingPresentation
import com.metrolist.music.ui.screens.settings.ToggleSettingsGroupPresentation
import com.metrolist.music.ui.screens.settings.SharedToggleSettingsGroups
import com.metrolist.music.ui.screens.setManualFolioMode
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.launch

internal const val VISUAL_PERFORMANCE_SETTINGS_ROUTE = "settings/interface/visual_performance"

@Composable
internal fun VisualPerformanceSettings(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lowPowerMode = rememberPreference(ReducedFolioModeKey, false)
    val (autoLowPower, setAutoLowPower) = rememberPreference(AutoReducedFolioModeKey, true)
    val (lowResolutionCovers, setLowResolutionCovers) = rememberPreference(PlayerLowResolutionCoversKey, false)
    val (advancedLyrics, setAdvancedLyrics) = rememberPreference(AdvancedLyricsEffectsKey, true)

    val scrollState = rememberScrollState()
    val effectSettings = FolioEffect.entries.map { effect ->
        key(effect) {
            val (simplified, setSimplified) = rememberPreference(effect.simplifyKey, true)
            ToggleSettingPresentation(
                title = stringResource(effect.title),
                checked = simplified,
                onCheckedChange = setSimplified,
            )
        }
    }
    val groups = listOf(
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.visual_performance_battery),
            items = listOf(
                ToggleSettingPresentation(
                    title = stringResource(R.string.reduced_folio_mode),
                    checked = lowPowerMode.value,
                    description = stringResource(R.string.visual_performance_low_power_description),
                    onCheckedChange = { enabled ->
                        scope.launch { context.dataStore.edit { it.setManualFolioMode(enabled) } }
                    },
                ),
                ToggleSettingPresentation(
                    title = stringResource(R.string.auto_reduced_folio_mode),
                    checked = autoLowPower,
                    description = stringResource(R.string.auto_reduced_folio_mode_desc),
                    onCheckedChange = setAutoLowPower,
                ),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.visual_effects_to_simplify),
            items = effectSettings,
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.player_artwork_settings),
            items = listOf(
                ToggleSettingPresentation(
                    title = stringResource(R.string.player_low_resolution_covers),
                    checked = lowResolutionCovers,
                    description = stringResource(R.string.player_low_resolution_covers_desc),
                    onCheckedChange = setLowResolutionCovers,
                ),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.lyrics),
            items = listOf(
                ToggleSettingPresentation(
                    title = stringResource(R.string.visual_effect_advanced_lyrics),
                    checked = advancedLyrics,
                    description = stringResource(R.string.visual_effect_advanced_lyrics_description),
                    onCheckedChange = setAdvancedLyrics,
                ),
            ),
        ),
    )
    IridePageFrame(
        title = stringResource(R.string.visual_performance),
        scrollState = scrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
    ) {
        SharedToggleSettingsGroups(
            groups = groups,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .padding(
                    start = IrideDesignTokens.SettingsPageHorizontalInset,
                    end = IrideDesignTokens.SettingsPageHorizontalInset,
                    bottom = IrideDesignTokens.SettingsPageBottomInset,
                ),
        )
    }
}
