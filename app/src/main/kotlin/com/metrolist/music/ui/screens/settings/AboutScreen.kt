/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.metrolist.music.ui.component.IrideFolioToast as Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.constants.MainTopGradientKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.screens.IrideMonthlyDropRoute
import com.metrolist.music.ui.screens.applyAccountTileMotion
import com.metrolist.music.ui.screens.rememberNavigationIllustrationPhase
import com.metrolist.music.ui.screens.monthlyDropTitle
import com.metrolist.music.ui.screens.rememberCurrentMonthlyDrop
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.DiagnosticLog
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.MonthlyDropPolicy
import kotlinx.coroutines.flow.MutableStateFlow

private const val LEAD_DEVELOPER_GITHUB = "https://github.com/Fhox006"

@Composable
fun AboutScreen(navController: NavController) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    val windowInsets =
        LocalPlayerAwareWindowInsets.current.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        )
    val scrollState = rememberScrollState()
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
        title = stringResource(R.string.about),
        scrollState = scrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize().background(Color.Transparent),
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
                    Modifier.fillMaxSize()
                        .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal))
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 28.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.starsound_wordmark),
                        contentDescription = stringResource(R.string.about_iride_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.widthIn(max = 288.dp).fillMaxWidth().height(88.dp),
                    )
                    Text(
                        text = stringResource(R.string.about_iride_release, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (MonthlyDropPolicy.enabledForBuild) {
                    val drop = rememberCurrentMonthlyDrop()
                    Material3SettingsGroup(
                        title = stringResource(R.string.iride_monthly_drop_settings_section),
                        items =
                            listOf(
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.ic_logo),
                                    iconContainerColor = Color(0xFF7549D5),
                                    title = {
                                        Text(
                                            if (drop == null) stringResource(R.string.iride_monthly_drop_guide_title)
                                            else monthlyDropTitle(drop.month),
                                        )
                                    },
                                    trailingContent = {
                                        Icon(
                                            painter = painterResource(R.drawable.navigate_next),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        navController.navigate(IrideMonthlyDropRoute)
                                    },
                                ),
                            ),
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Material3SettingsGroup(
                    title = stringResource(R.string.credits_lead_developer),
                    items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.github),
                                title = { Text("Fhox006") },
                                trailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.navigate_next),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = { uriHandler.openUri(LEAD_DEVELOPER_GITHUB) },
                            )
                    ),
                )

                Spacer(Modifier.height(12.dp))

                Material3SettingsGroup(
                    items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.info),
                                title = { Text(stringResource(R.string.credits_license_name)) },
                                description = {
                                    Text(stringResource(R.string.credits_license_desc))
                                },
                                onClick = {
                                    uriHandler.openUri(
                                        "https://github.com/Fhox-dev/StarSound/blob/main/LICENSE"
                                    )
                                },
                            )
                        )
                )

                Spacer(Modifier.height(16.dp))

                if (advancedMode) {
                    Material3SettingsGroup(
                        items =
                        listOf(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.content_copy),
                                title = { Text(stringResource(R.string.diagnostic_copy_log)) },
                                onClick = {
                                    try {
                                        val clipboard =
                                            context.getSystemService(Context.CLIPBOARD_SERVICE)
                                                as ClipboardManager
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "Iride log",
                                                DiagnosticLog.snapshot(),
                                            )
                                        )
                                        Toast.makeText(
                                                context,
                                                R.string.copied_to_clipboard,
                                                Toast.LENGTH_SHORT,
                                            )
                                            .show()
                                    } catch (_: Exception) {}
                                },
                            )
                        )
                )

                    Spacer(Modifier.height(16.dp))
                }

                AboutAcknowledgements(onOpenRepository = uriHandler::openUri)

                Spacer(Modifier.windowInsetsPadding(windowInsets.only(WindowInsetsSides.Bottom)))
            }
        }
    }
}


private data class AcknowledgedApp(val name: String, val icon: Int, val repository: String)

// The credit icons come from the linked projects' official branding assets.
private val acknowledgedApps = listOf(
    AcknowledgedApp("Metrolist", R.drawable.credits_metrolist, "https://github.com/MetrolistGroup/Metrolist"),
    AcknowledgedApp("SimpMusic", R.drawable.credits_simpmusic, "https://github.com/maxrave-dev/SimpMusic"),
    AcknowledgedApp("ArchiveTune", R.drawable.credits_archivetune, "https://github.com/rukamori/ArchiveTune"),
    AcknowledgedApp("Melo", R.drawable.credits_melo, "https://github.com/aarush-io/melo"),
    AcknowledgedApp("OpenTune", R.drawable.credits_opentune, "https://github.com/justshivv/Opentune"),
)

@Composable
private fun AboutAcknowledgements(onOpenRepository: (String) -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val phase = rememberNavigationIllustrationPhase()
    val tileShape = FolioShape(17.dp)
    Text(
        text = stringResource(R.string.credits_special_thanks),
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = IBMPlexMonoFontFamily),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.textSecondary,
        modifier = Modifier.padding(top = 4.dp),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        acknowledgedApps.forEachIndexed { index, app ->
            Surface(
                onClick = { onOpenRepository(app.repository) },
                modifier = Modifier.size(52.dp).graphicsLayer {
                    if (!reducedMotion) applyAccountTileMotion(phase.value, index)
                },
                shape = tileShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(app.icon),
                        contentDescription = app.name,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(FolioShape(8.dp))
                            .background(Color(0xFF161616))
                            .padding(if (app.icon == R.drawable.credits_archivetune) 4.dp else 0.dp),
                    )
                }
            }
        }
    }
}
