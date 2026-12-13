/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.metrolist.music.ui.component.IrideFolioToast as Toast
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.screens.IrideMonthlyDropRoute
import com.metrolist.music.ui.screens.monthlyDropTitle
import com.metrolist.music.ui.screens.rememberCurrentMonthlyDrop
import com.metrolist.music.ui.screens.rememberNavigationIllustrationPhase
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.DiagnosticLog
import com.metrolist.music.utils.MonthlyDropPolicy
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.MutableStateFlow

private const val LEAD_DEVELOPER_GITHUB = "https://github.com/Fhox006"

@Composable
fun AboutScreen(navController: NavController) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    val windowInsets = LocalPlayerAwareWindowInsets.current.only(
        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
    )
    val scrollState = rememberScrollState()
    val mainTopGradient by rememberPreference(MainTopGradientKey, defaultValue = true)
    val playerBackgroundStyle by rememberEnumPreference(
        PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT,
    )
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata by remember(playerConnection) {
        playerConnection?.mediaMetadata ?: MutableStateFlow<MediaMetadata?>(null)
    }.collectAsStateWithLifecycle()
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
        background = {
            if (mainTopGradient) {
                TopScreenGradientBackground(
                    mediaMetadata = mediaMetadata,
                    playerBackground = playerBackgroundStyle,
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background),
                )
            }
        },
    ) {
        SharedAboutContent(
            scrollState = scrollState,
            contentInsets = windowInsets,
            wordmark = painterResource(R.drawable.starsound_wordmark),
            wordmarkDescription = stringResource(R.string.about_iride_name),
            releaseLabel = stringResource(R.string.about_iride_release, BuildConfig.VERSION_NAME),
            monthlyDropSectionTitle = if (monthlyDropLabel != null) {
                stringResource(R.string.iride_monthly_drop_settings_section)
            } else null,
            monthlyDropTitle = monthlyDropLabel,
            monthlyDropIcon = if (monthlyDropLabel != null) painterResource(R.drawable.ic_logo) else null,
            navigateNextIcon = painterResource(R.drawable.navigate_next),
            leadDeveloperSectionTitle = stringResource(R.string.credits_lead_developer),
            leadDeveloperName = "Fhox006",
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
                uriHandler.openUri("https://github.com/Fhox-dev/StarSound/blob/main/LICENSE")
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

private data class AcknowledgedAppResource(
    val name: String,
    val icon: Int,
    val repository: String,
    val needsIconPadding: Boolean = false,
)
