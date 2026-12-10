package com.metrolist.music.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.constants.PlayerLowResolutionCoversKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.ui.component.AdvancedLyricsEffectsKey
import com.metrolist.music.ui.component.FolioEffect
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.IrideSwitch
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.gestureNavigationEnabled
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
    IridePageFrame(
        title = stringResource(R.string.visual_performance),
        scrollState = scrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
    ) {
        Column(
            Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Material3SettingsGroup(
                title = stringResource(R.string.visual_performance_battery),
                items = listOf(
                    visualEffectSwitch(
                        R.string.reduced_folio_mode,
                        lowPowerMode.value,
                        R.string.visual_performance_low_power_description,
                    ) { enabled ->
                        scope.launch { context.dataStore.edit { it.setManualFolioMode(enabled) } }
                    },
                    visualEffectSwitch(
                        R.string.auto_reduced_folio_mode,
                        autoLowPower,
                        R.string.auto_reduced_folio_mode_desc,
                        setAutoLowPower,
                    ),
                ),
            )
            Material3SettingsGroup(
                title = stringResource(R.string.visual_effects_to_simplify),
                items = FolioEffect.entries.map { effect ->
                    key(effect) {
                        val (simplified, setSimplified) = rememberPreference(effect.simplifyKey, true)
                        visualEffectSwitch(effect.title, simplified, onChange = setSimplified)
                    }
                },
            )
            Material3SettingsGroup(
                title = stringResource(R.string.player_artwork_settings),
                items = listOf(
                    visualEffectSwitch(
                        R.string.player_low_resolution_covers,
                        lowResolutionCovers,
                        R.string.player_low_resolution_covers_desc,
                        setLowResolutionCovers,
                    ),
                ),
            )
            Material3SettingsGroup(
                title = stringResource(R.string.lyrics),
                items = listOf(
                    visualEffectSwitch(
                        R.string.visual_effect_advanced_lyrics,
                        advancedLyrics,
                        R.string.visual_effect_advanced_lyrics_description,
                        setAdvancedLyrics,
                    ),
                ),
            )
        }
    }
}

private fun visualEffectSwitch(
    @StringRes title: Int,
    checked: Boolean,
    @StringRes description: Int? = null,
    onChange: (Boolean) -> Unit,
) = Material3SettingsItem(
    title = { Text(stringResource(title)) },
    description = if (description == null) null else ({ Text(stringResource(description)) }),
    trailingContent = { IrideSwitch(checked = checked, onCheckedChange = onChange) },
    onClick = { onChange(!checked) },
)
