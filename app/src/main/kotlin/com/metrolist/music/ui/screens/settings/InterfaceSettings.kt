/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.constants.ArtworkExpansionKey
import com.metrolist.music.constants.GestureNavigationKey
import com.metrolist.music.constants.HideDurationForStandardSongsKey
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.IrideSwitch
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.utils.rememberPreference

internal const val INTERFACE_SETTINGS_ROUTE = AppRoutes.SettingsInterface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterfaceSettings(
    navController: NavController,
    activity: Activity,
) {
    val scrollState = rememberScrollState()
    val (artworkExpansion, setArtworkExpansion) = rememberPreference(ArtworkExpansionKey, defaultValue = false)
    val (gestureNavigation, onGestureNavigationChange) = rememberPreference(GestureNavigationKey, defaultValue = true)
    val (hideDurationForStandard, onHideDurationForStandardChange) =
        rememberPreference(HideDurationForStandardSongsKey, defaultValue = true)
    IridePageFrame(
        title = stringResource(R.string.interface_settings),
        scrollState = scrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier.windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp)
            ) {
                Material3SettingsGroup(
                    title = stringResource(R.string.settings_section_navigation),
                    items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.swipe),
                                title = { Text(stringResource(R.string.gesture_navigation)) },
                                description = { Text(stringResource(R.string.gesture_navigation_desc)) },
                                trailingContent = { IrideSwitch(checked = gestureNavigation, onCheckedChange = onGestureNavigationChange) },
                                onClick = { onGestureNavigationChange(!gestureNavigation) },
                            ),
                        ),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Material3SettingsGroup(
                    title = stringResource(R.string.settings_section_behavior),
                    items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.timer),
                                title = {
                                    Text(stringResource(R.string.hide_duration_standard_songs))
                                },
                                description = {
                                    Text(stringResource(R.string.hide_duration_standard_songs_desc))
                                },
                                trailingContent = {
                                    IrideSwitch(
                                        checked = hideDurationForStandard,
                                        onCheckedChange = onHideDurationForStandardChange,
                                        thumbContent = {
                                            Icon(
                                                painter =
                                                    painterResource(
                                                        if (hideDurationForStandard)
                                                            R.drawable.check
                                                        else R.drawable.close
                                                    ),
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        },
                                    )
                                },
                                onClick = {
                                    onHideDurationForStandardChange(!hideDurationForStandard)
                                },
                            ),
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.speed),
                                title = { Text(stringResource(R.string.visual_performance)) },
                                description = { Text(stringResource(R.string.visual_performance_description)) },
                                trailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.navigate_next),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = { navController.navigate(VISUAL_PERFORMANCE_SETTINGS_ROUTE) },
                            ),
                            launcherIconSettingsItem(activity),
                        ),
                )

                Spacer(modifier = Modifier.height(16.dp))
                Material3SettingsGroup(
                    title = stringResource(R.string.settings_section_lab),
                    items = listOf(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.album),
                            title = { Text(stringResource(R.string.artwork_expansion)) },
                            description = { Text(stringResource(R.string.artwork_expansion_desc)) },
                            trailingContent = {
                                IrideSwitch(checked = artworkExpansion, onCheckedChange = setArtworkExpansion)
                            },
                            onClick = { setArtworkExpansion(!artworkExpansion) },
                        ),
                    ),
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
