/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.ui.component.AvailableUpdateActions
import com.metrolist.music.ui.component.StarSoundFolioToast as Toast
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.screens.IrideMonthlyDropRoute
import com.metrolist.music.ui.screens.monthlyDropTitle
import com.metrolist.music.ui.screens.rememberCurrentMonthlyDrop
import com.metrolist.music.ui.screens.rememberNavigationIllustrationPhase
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.DiagnosticLog
import com.metrolist.music.utils.MonthlyDropPolicy
import com.metrolist.music.utils.ReleaseInfo
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.rememberPreference

private const val LEAD_DEVELOPER = "Fhox-dev"
private const val LEAD_DEVELOPER_GITHUB = "https://github.com/$LEAD_DEVELOPER"
private const val REPOSITORY = "$LEAD_DEVELOPER_GITHUB/StarSound"

@Composable
fun AboutScreen(navController: NavController) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val scrollState = rememberScrollState()
    val reducedMotion = rememberReducedMotion()
    val tileMotionPhase = rememberNavigationIllustrationPhase().value
    val monthlyDrop = if (MonthlyDropPolicy.enabledForBuild) rememberCurrentMonthlyDrop() else null
    val monthlyDropLabel = if (MonthlyDropPolicy.enabledForBuild) {
        if (monthlyDrop == null) stringResource(R.string.iride_monthly_drop_guide_title)
        else monthlyDropTitle(monthlyDrop.month)
    } else null
    val creditedApps = remember {
        listOf(
            AcknowledgedAppResource(
                "Metrolist", R.drawable.credits_metrolist,
                "https://github.com/MetrolistGroup/Metrolist",
            ),
            AcknowledgedAppResource(
                "SimpMusic", R.drawable.credits_simpmusic,
                "https://github.com/maxrave-dev/SimpMusic",
            ),
            AcknowledgedAppResource(
                "ArchiveTune", R.drawable.credits_archivetune,
                "https://github.com/rukamori/ArchiveTune", needsIconPadding = true,
            ),
            AcknowledgedAppResource(
                "Melo", R.drawable.credits_melo,
                "https://github.com/aarush-io/melo",
            ),
            AcknowledgedAppResource(
                "OpenTune", R.drawable.credits_opentune,
                "https://github.com/justshivv/Opentune",
            ),
            AcknowledgedAppResource(
                "Mochy", R.drawable.credits_mochy,
                "https://github.com/realidkroo/Mochy-Music",
            ),
            AcknowledgedAppResource(
                "BitChord", R.drawable.credits_bitchord,
                "https://github.com/kushagrasinghx/BitChord",
            ),
        )
    }.map { app ->
        AboutAcknowledgedApp(
            name = app.name,
            icon = painterResource(app.icon),
            repository = app.repository,
            needsIconPadding = app.needsIconPadding,
        )
    }

    IridePageFrame(
        title = stringResource(R.string.about),
        scrollState = scrollState,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize().background(Color.Transparent),
    ) {
        SharedAboutContent(
            contentInsets = windowInsets,
            wordmark = painterResource(R.drawable.starsound_wordmark),
            wordmarkDescription = stringResource(R.string.about_iride_name),
            releaseLabel = stringResource(R.string.about_iride_release, BuildConfig.VERSION_NAME),
            updateStatus = { AboutUpdateStatus() },
            repository = REPOSITORY,
            monthlyDropSectionTitle = if (monthlyDropLabel != null) {
                stringResource(R.string.iride_monthly_drop_settings_section)
            } else null,
            monthlyDropTitle = monthlyDropLabel,
            monthlyDropIcon = if (monthlyDropLabel != null) painterResource(R.drawable.ic_logo) else null,
            navigateNextIcon = painterResource(R.drawable.navigate_next),
            leadDeveloperSectionTitle = stringResource(R.string.credits_lead_developer),
            leadDeveloperName = LEAD_DEVELOPER,
            leadDeveloperIcon = painterResource(R.drawable.github),
            licenseTitle = stringResource(R.string.credits_license_name),
            licenseDescription = stringResource(R.string.credits_license_desc),
            licenseIcon = painterResource(R.drawable.info),
            specialThanksTitle = stringResource(R.string.credits_special_thanks),
            acknowledgedApps = creditedApps,
            diagnosticCopyTitle = if (advancedMode) stringResource(R.string.diagnostic_copy_log) else null,
            reducedMotion = reducedMotion,
            tileMotionPhase = tileMotionPhase,
            onMonthlyDropClick = { navController.navigate(IrideMonthlyDropRoute) },
            onLeadDeveloperClick = { uriHandler.openUri(LEAD_DEVELOPER_GITHUB) },
            onLicenseClick = {
                uriHandler.openUri("$REPOSITORY/blob/main/LICENSE")
            },
            onDiagnosticCopy = {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Iride log", DiagnosticLog.snapshot()))
                    Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                }
            },
            onOpenRepository = uriHandler::openUri,
        )
    }
}

@Composable
private fun AboutUpdateStatus() {
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember(attempt) { mutableStateOf<Result<Pair<ReleaseInfo?, Boolean>>?>(null) }
    LaunchedEffect(attempt) {
        result = Updater.checkForAnyUpdate(forceRefresh = attempt > 0)
    }

    val checked = result?.getOrNull()
    val release = checked?.first
    val style = MaterialTheme.typography.labelLarge
    when {
        result == null -> Text(stringResource(R.string.checking_for_updates), style = style)
        release == null -> {
            Text(stringResource(R.string.about_update_unavailable), style = style)
            TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.retry)) }
        }
        else -> {
            val available = checked.second
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(if (available) R.drawable.warning else R.drawable.check),
                    contentDescription = null,
                    tint = if (available) Color(0xFFEAB96A) else Color(0xFF42C984),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (available) {
                        stringResource(R.string.update_dialog_version_available, release.tagName.removePrefix("v"))
                    } else stringResource(R.string.about_up_to_date),
                    style = style,
                )
            }
            if (available) {
                key(release.tagName) { AvailableUpdateActions(release) }
            }
        }
    }
}

private data class AcknowledgedAppResource(
    val name: String,
    val icon: Int,
    val repository: String,
    val needsIconPadding: Boolean = false,
)
