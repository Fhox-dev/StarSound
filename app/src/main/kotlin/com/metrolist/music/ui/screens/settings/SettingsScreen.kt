/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import com.metrolist.music.navigation.AppRoutes
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.metrolist.innertube.utils.parseCookieString
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountCustomPhotoPathKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.AccountNameKey
import com.metrolist.music.constants.AccountPhotoUrlKey
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.OfflineModeKey
import com.metrolist.music.ui.component.AppUpdateDialog
import com.metrolist.music.ui.component.EditableAccountAvatar
import com.metrolist.music.ui.component.ExpandableSettingsSection
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.LocalPerformance
import com.metrolist.music.ui.component.LocalTabWelcome
import com.metrolist.music.ui.component.WelcomeStepMs
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.rememberStarSoundFolioPressIndication
import com.metrolist.music.ui.component.rememberAccountWelcome
import com.metrolist.music.ui.component.tabItemEntrance
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.HomeViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isSettingsRoot = currentBackStackEntry?.destination?.route == Screens.Account.route
    val offlineMode by rememberPreference(OfflineModeKey, false)
    val previousRoute = navController.previousBackStackEntry?.destination?.route
    val popToPrevious = offlineMode || previousRoute == Screens.Library.route || previousRoute == Screens.Home.route
    val goBack: () -> Unit = {
        if (popToPrevious) {
            navController.popBackStack()
        } else {
            navController.navigate(Screens.Home.route) {
                popUpTo(Screens.Account.route) { inclusive = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    BackHandler(enabled = isSettingsRoot && !popToPrevious, onBack = goBack)
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val hasAndroidAuto = remember {
        try {
            context.packageManager.getPackageInfo("com.google.android.projection.gearhead", 0)
            true
        } catch (e: Exception) { false }
    }

    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    val (accountEmail, _) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, _) = rememberPreference(AccountChannelHandleKey, "")
    val (innerTubeCookie, _) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
    val (accountNamePref, _) = rememberPreference(AccountNameKey, "")
    val (accountPhotoUrlPref, _) = rememberPreference(AccountPhotoUrlKey, "")
    val (customAccountPhotoPath, _) = rememberPreference(AccountCustomPhotoPathKey, "")

    val homeViewModel: HomeViewModel = hiltViewModel()
    val accountNameFlow by homeViewModel.accountName.collectAsState()
    val accountImageUrlFlow by homeViewModel.accountImageUrl.collectAsState()

    val accountName = if (accountNameFlow != "Guest") accountNameFlow else accountNamePref
    val accountImageModel: Any? = File(customAccountPhotoPath).takeIf {
        customAccountPhotoPath.isNotBlank() && it.isFile
    } ?: if (isLoggedIn) {
        accountImageUrlFlow ?: accountPhotoUrlPref.takeIf { it.isNotEmpty() }
    } else {
        null
    }

    val availableUpdate by Updater.availableUpdate.collectAsStateWithLifecycle()
    var selectedUpdateTag by rememberSaveable { mutableStateOf<String?>(null) }
    if (BuildConfig.UPDATER_AVAILABLE) {
        availableUpdate?.takeIf { it.tagName == selectedUpdateTag }?.let { release ->
            AppUpdateDialog(release, onDismiss = { selectedUpdateTag = null })
        }
    }

    val reducedMotion = rememberReducedMotion()
    val listState = rememberLazyListState()
    val welcome = rememberAccountWelcome(reducedMotion || LocalPerformance.current.animations) {
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
    }

    val gesturesEnabled = gestureNavigationEnabled()
    val insets = LocalPlayerAwareWindowInsets.current
    CompositionLocalProvider(LocalTabWelcome provides welcome) {
        IridePageLayout(
            titleRes = R.string.settings,
            state = listState,
            listModifier = Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)),
            contentHorizontalPadding = StarSoundFolio.HorizontalPadding,
            navigationIcon = if (gesturesEnabled) null else ({
                IconButton(onClick = goBack) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }),
            showTopBar = !gesturesEnabled,
            bottomPadding = insets.asPaddingValues().calculateBottomPadding() + 16.dp,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (BuildConfig.UPDATER_AVAILABLE && availableUpdate != null) {
                item(key = "available_update") {
                    availableUpdate?.let { release ->
                        SettingsLink(
                            icon = R.drawable.update,
                            highlighted = true,
                            label = stringResource(R.string.settings_outdated),
                            detail = stringResource(R.string.settings_update_to, release.tagName),
                            onClick = { selectedUpdateTag = release.tagName },
                        )
                    }
                }
            }

            item(key = "account_profile") {
                AccountProfileHeader(
                    isLoggedIn = isLoggedIn,
                    accountImageModel = accountImageModel,
                    accountName = accountName.takeIf { it.isNotBlank() }
                        ?: accountChannelHandle.takeIf { it.isNotEmpty() }
                        ?: accountEmail.takeIf { it.isNotEmpty() },
                    onAccount = { navController.navigate(AppRoutes.SettingsMyAccount) },
                    onEditPhoto = { navController.navigate(AppRoutes.SettingsProfilePhoto) },
                )
            }

            item(key = "settings_categories") {
                SettingsMosaic(
                    reducedMotion = reducedMotion,
                    navigate = { navController.navigate(it) },
                )
            }

            item(key = "settings_links") {
                SettingsFooter(
                    onTranslation = { navController.navigate(AppRoutes.SettingsAi) },
                    onPrivacy = { navController.navigate(AppRoutes.SettingsPrivacy) },
                    onAbout = { navController.navigate(AppRoutes.SettingsAbout) },
                    onSupport = { uriHandler.openUri("https://ko-fi.com/fhox006") },
                )
            }

            if (hasAndroidAuto && advancedMode) {
                item(key = "android_auto") {
                    SettingsLink(
                        icon = R.drawable.ic_android_auto,
                        label = stringResource(R.string.android_auto),
                        onClick = { navController.navigate(AppRoutes.SettingsAndroidAuto) },
                    )
                }
            }

            if (advancedMode) {
                item(key = "advanced_mode") {
                    ExpandableSettingsSection(
                        title = stringResource(R.string.advanced_mode),
                        modifier = Modifier.tabItemEntrance(440f).settingsCardSurface().padding(horizontal = 14.dp),
                        icon = painterResource(R.drawable.info),
                    ) {
                        Text(
                            text = stringResource(R.string.advanced_mode_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.textSecondary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsLink(
    @DrawableRes icon: Int,
    label: String,
    detail: String? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tabItemEntrance(if (highlighted) 0f else 395f)
            .clickable(
                interactionSource = null,
                indication = rememberStarSoundFolioPressIndication(),
                role = Role.Button,
                onClick = onClick,
            )
            .settingsCardSurface()
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = if (highlighted) colors.primary else colors.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = settingsTitleStyle().copy(fontSize = 16.sp, letterSpacing = (-0.3).sp),
                color = colors.textPrimary,
                modifier = Modifier.padding(end = 8.dp).align(Alignment.CenterVertically),
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
                    color = colors.textSecondary,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        }
    }
}

@Composable
private fun SettingsFooter(
    onTranslation: () -> Unit,
    onPrivacy: () -> Unit,
    onAbout: () -> Unit,
    onSupport: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().tabItemEntrance(340f)) {
        val twoColumns = maxWidth >= 280.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsFooterRow(
                twoColumns = twoColumns,
                start = { modifier ->
                    SettingsFooterLink(
                        modifier = modifier,
                        icon = R.drawable.ic_iride_quote,
                        label = stringResource(R.string.lyrics_translation),
                        accent = Color(0xFFEE58D7),
                        onClick = onTranslation,
                    )
                },
                end = { modifier ->
                    SettingsFooterLink(
                        modifier = modifier,
                        icon = R.drawable.security,
                        label = stringResource(R.string.privacy),
                        accent = Color(0xFF00CFCE),
                        onClick = onPrivacy,
                    )
                },
            )
            SettingsFooterRow(
                twoColumns = twoColumns,
                start = { modifier ->
                    SettingsFooterLink(
                        modifier = modifier,
                        icon = R.drawable.info,
                        label = stringResource(R.string.about),
                        accent = Color(0xFF7285FF),
                        onClick = onAbout,
                    )
                },
                end = { modifier ->
                    SettingsFooterLink(
                        modifier = modifier,
                        icon = R.drawable.ic_heart_outline,
                        label = stringResource(R.string.credits_donations),
                        externalAction = stringResource(R.string.settings_open_ko_fi_in_browser),
                        accent = Color(0xFFFF4C70),
                        onClick = onSupport,
                    )
                },
            )
        }
    }
}

@Composable
private fun SettingsFooterRow(
    twoColumns: Boolean,
    start: @Composable (Modifier) -> Unit,
    end: @Composable (Modifier) -> Unit,
) {
    if (twoColumns) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            start(Modifier.weight(0.57f).fillMaxHeight())
            end(Modifier.weight(0.43f).fillMaxHeight())
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            start(Modifier.fillMaxWidth())
            end(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsFooterLink(
    modifier: Modifier,
    @DrawableRes icon: Int,
    label: String,
    accent: Color,
    externalAction: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clickable(
                interactionSource = null,
                indication = rememberStarSoundFolioPressIndication(),
                role = Role.Button,
                onClickLabel = externalAction,
                onClick = onClick,
            )
            .settingsCardSurface(),
    ) {
        Box(Modifier.matchParentSize()) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    .offset(x = 10.dp, y = (-17).dp)
                    .size(54.dp),
            )
        }
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .padding(start = 14.dp, end = 12.dp, top = 36.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = settingsTitleStyle().copy(fontSize = 15.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
                color = colors.textPrimary,
            )
            if (externalAction != null) {
                Icon(
                    painterResource(R.drawable.ic_iride_arrow_up_right),
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun AccountProfileHeader(
    isLoggedIn: Boolean,
    accountImageModel: Any?,
    accountName: String?,
    onAccount: () -> Unit,
    onEditPhoto: () -> Unit,
) {
    val accountLabel = stringResource(R.string.my_account)
    val subtitle = if (isLoggedIn) accountName else stringResource(R.string.sign_in_desc)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tabItemEntrance(WelcomeStepMs)
            .clickable(
                interactionSource = null,
                indication = rememberStarSoundFolioPressIndication(),
                role = Role.Button,
                onClick = onAccount,
            )
            .settingsCardSurface()
            .heightIn(min = 76.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditableAccountAvatar(
            imageModel = accountImageModel,
            size = 48.dp,
            onClick = onEditPhoto,
            showEditBadge = true,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = accountLabel,
                style = settingsTitleStyle().copy(fontSize = 19.sp, lineHeight = 23.sp),
                color = MaterialTheme.colorScheme.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
