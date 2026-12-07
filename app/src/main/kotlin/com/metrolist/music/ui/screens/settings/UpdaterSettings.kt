/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.MainTopGradientKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.AvailableUpdateActions
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdaterScreen(navController: NavController) {
    var isChecking by remember { mutableStateOf(false) }
    val availableUpdate by Updater.availableUpdate.collectAsStateWithLifecycle()
    var checkedVersion by remember { mutableStateOf<String?>(null) }
    val latestVersion = availableUpdate?.versionName ?: checkedVersion
    var checkError by remember { mutableStateOf<String?>(null) }
    val failedToCheckUpdatesTemplate = stringResource(R.string.failed_to_check_updates)
    val unknownError = stringResource(R.string.error_unknown)

    val coroutineScope = rememberCoroutineScope()

    fun performManualCheck() {
        coroutineScope.launch {
            isChecking = true
            checkError = null
            Updater.checkForAnyUpdate(forceRefresh = true)
                .onSuccess { (releaseInfo, _) -> checkedVersion = releaseInfo?.versionName }
                .onFailure {
                    checkError = String.format(failedToCheckUpdatesTemplate, it.message ?: unknownError)
                }
            isChecking = false
        }
    }

    val settingsScrollState = rememberScrollState()
    val mainTopGradient by rememberPreference(MainTopGradientKey, defaultValue = true)
    val playerBackgroundStyle by
        rememberEnumPreference(
            PlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT,
        )
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata by
        remember(playerConnection) {
                playerConnection?.mediaMetadata ?: MutableStateFlow<MediaMetadata?>(null)
            }
            .collectAsStateWithLifecycle()

    IridePageFrame(
        title = stringResource(R.string.updater),
        scrollState = settingsScrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize(),
        background = {
            if (mainTopGradient) {
                TopScreenGradientBackground(
                    mediaMetadata = mediaMetadata,
                    playerBackground = playerBackgroundStyle,
                )
            } else {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .windowInsetsPadding(
                            LocalPlayerAwareWindowInsets.current
                                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(
                    Modifier.windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            .only(WindowInsetsSides.Top)
                    )
                )

                Spacer(Modifier.height(4.dp))

                Material3SettingsGroup(
                    title = stringResource(R.string.current_version),
                    items =
                        listOf(
                            Material3SettingsItem(
                                title = {
                                    Text(
                                        stringResource(
                                            R.string.version_format,
                                            BuildConfig.VERSION_NAME,
                                        )
                                    )
                                },
                                description = {
                                    val arch = BuildConfig.ARCHITECTURE
                                    val variant = if (BuildConfig.CAST_AVAILABLE) "GMS" else "FOSS"
                                    Text("$arch - $variant")
                                },
                            )
                        ),
                )

                Spacer(Modifier.height(16.dp))

                Material3SettingsGroup(
                    title = stringResource(R.string.check_for_updates_title),
                    items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.refresh),
                                title = {
                                    if (isChecking) {
                                        Text(stringResource(R.string.checking_for_updates))
                                    } else if (latestVersion != null) {
                                        Text(
                                            stringResource(
                                                R.string.latest_version_format,
                                                latestVersion,
                                            )
                                        )
                                    } else {
                                        Text(stringResource(R.string.check_for_updates_button))
                                    }
                                },
                                trailingContent = {
                                    if (isChecking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.padding(end = 16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else if (availableUpdate != null) {
                                        Icon(
                                            painter = painterResource(R.drawable.download),
                                            contentDescription =
                                                stringResource(R.string.update_available_title),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                },
                                onClick = { if (!isChecking) performManualCheck() },
                            )
                        ),
                )

                checkError?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                availableUpdate?.let { release ->
                    key(release.tagName) {
                        AvailableUpdateActions(release)
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}
