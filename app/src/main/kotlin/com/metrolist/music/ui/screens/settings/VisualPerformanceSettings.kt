package com.metrolist.music.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.shared.logic.PerformanceOption
import com.metrolist.music.utils.PerformanceModes
import com.metrolist.music.utils.preferenceKey
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.screens.setManualFolioMode
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.launch

internal const val VISUAL_PERFORMANCE_SETTINGS_ROUTE = AppRoutes.SettingsVisualPerformance

@Composable
internal fun VisualPerformanceSettings(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode by PerformanceModes.state.collectAsState()
    val (followBattery, setFollowBattery) = rememberPreference(AutoReducedFolioModeKey, true)
    val scrollState = rememberScrollState()

    fun option(id: PerformanceOption, @StringRes title: Int, @StringRes description: Int) = ToggleSettingPresentation(
        title = context.getString(title),
        description = context.getString(description),
        checked = id in mode.selected,
        onCheckedChange = { enabled ->
            scope.launch { context.dataStore.edit { it[id.preferenceKey] = enabled } }
        },
    )

    val groups = listOf(
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.saver_modes),
            items = listOf(
                ToggleSettingPresentation(
                    title = stringResource(R.string.reduced_folio_mode),
                    checked = mode.profiles.lowPerformance,
                    description = stringResource(R.string.reduced_folio_mode_desc),
                    onCheckedChange = { enabled ->
                        scope.launch { context.dataStore.edit { it.setManualFolioMode(enabled) } }
                    },
                ),
                ToggleSettingPresentation(
                    title = stringResource(R.string.auto_reduced_folio_mode),
                    checked = followBattery,
                    description = stringResource(
                        if (mode.profiles.batterySaver) R.string.saver_battery_active
                        else R.string.auto_reduced_folio_mode_desc,
                    ),
                    onCheckedChange = setFollowBattery,
                ),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.saver_low_only),
            items = listOf(
                option(PerformanceOption.Glass, R.string.saver_glass, R.string.saver_glass_desc),
                option(PerformanceOption.Animations, R.string.saver_animations, R.string.saver_animations_desc),
                option(PerformanceOption.Cards, R.string.saver_cards, R.string.saver_cards_desc),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.saver_any),
            items = listOf(
                option(PerformanceOption.Images, R.string.saver_images, R.string.saver_images_desc),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(R.string.saver_battery_or_data),
            items = listOf(
                option(PerformanceOption.Background, R.string.saver_background, R.string.saver_background_desc),
            ),
        ),
        ToggleSettingsGroupPresentation(
            title = stringResource(
                if (mode.profiles.dataSaver) R.string.saver_data_active else R.string.saver_data_inactive,
            ),
            items = listOf(
                option(PerformanceOption.OnlineQuality, R.string.saver_quality, R.string.saver_quality_desc),
                option(PerformanceOption.PlayerCover, R.string.saver_cover, R.string.saver_cover_desc),
                option(PerformanceOption.Downloads, R.string.saver_downloads, R.string.saver_downloads_desc),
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
