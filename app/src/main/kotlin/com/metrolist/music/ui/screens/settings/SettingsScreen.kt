/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.metrolist.music.ui.component.IrideCategoryArrow
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.IrideFolioSettingsPanel
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.irideFolioArtworkBorder
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.fillSubtle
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
    val cardRows = listOfNotNull(
        availableUpdate?.takeIf { BuildConfig.UPDATER_AVAILABLE }?.let { release ->
            listOf(
                SettingsOverviewItem(
                    title = R.string.new_version_available,
                    description = stringResource(R.string.version_format, release.versionName),
                    icon = R.drawable.update,
                    accent = Color(0xFFED5564),
                    size = SettingsCardSize.Wide,
                    onClick = { selectedUpdateTag = release.tagName },
                ),
            )
        },
        listOf(
            SettingsOverviewItem(
                title = R.string.my_account,
                description = stringResource(R.string.settings_account_desc),
                icon = R.drawable.person,
                accent = Color(0xFF526A83),
                size = SettingsCardSize.Wide,
                onClick = { navController.navigate("settings/my_account") },
            ),
        ),
        listOf(
            SettingsOverviewItem(
                title = R.string.playback,
                description = stringResource(R.string.settings_playback_desc),
                icon = R.drawable.play,
                accent = Color(0xFF80585B),
                size = SettingsCardSize.Featured,
                onClick = { navController.navigate("settings/player") },
            ),
            SettingsOverviewItem(
                title = R.string.credits_donations,
                description = stringResource(R.string.settings_open_ko_fi_in_browser),
                icon = R.drawable.favorite,
                accent = Color(0xFF79673C),
                size = SettingsCardSize.Featured,
                opensBrowser = true,
                onClick = { uriHandler.openUri("https://ko-fi.com/fhox006") },
            ),
        ),
        listOf(
            SettingsOverviewItem(
                title = R.string.content,
                description = stringResource(R.string.settings_content_desc),
                icon = R.drawable.language,
                accent = Color(0xFF5E744B),
                onClick = { navController.navigate("settings/content") },
            ),
            SettingsOverviewItem(
                title = R.string.ai_integration_settings,
                description = stringResource(R.string.ai_integration_settings_description),
                icon = R.drawable.translate,
                accent = Color(0xFF75628C),
                onClick = { navController.navigate("settings/ai") },
            ),
        ),
        listOf(
            SettingsOverviewItem(
                title = R.string.interface_settings,
                description = stringResource(R.string.settings_appearance_interface_desc),
                icon = R.drawable.palette,
                accent = Color(0xFF8A6247),
                onClick = { navController.navigate(INTERFACE_SETTINGS_ROUTE) },
            ),
            SettingsOverviewItem(
                title = R.string.settings_storage_title,
                description = stringResource(R.string.settings_storage_desc),
                icon = R.drawable.hard_drive,
                accent = Color(0xFF47766D),
                onClick = { navController.navigate("settings/storage") },
            ),
        ),
        if (hasAndroidAuto && advancedMode) {
            listOf(
                SettingsOverviewItem(
                    title = R.string.android_auto,
                    description = stringResource(R.string.android_auto_settings_desc),
                    icon = R.drawable.ic_android_auto,
                    accent = Color(0xFF47766D),
                    onClick = { navController.navigate("settings/android_auto") },
                ),
            )
        } else {
            null
        },
        listOf(
            SettingsOverviewItem(
                title = R.string.about,
                description = stringResource(R.string.settings_system_desc),
                size = SettingsCardSize.Wide,
                version = BuildConfig.VERSION_NAME,
                onClick = { navController.navigate("settings/about") },
            ),
        ),
    )

    val gesturesEnabled = gestureNavigationEnabled()
    val insets = LocalPlayerAwareWindowInsets.current
    IridePageLayout(
        titleRes = R.string.account,
        state = rememberLazyListState(),
        listModifier = Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)),
        contentHorizontalPadding = IrideFolio.HorizontalPadding,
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
        item(key = "account_profile") {
            AccountProfileHeader(
                isLoggedIn = isLoggedIn,
                accountImageModel = accountImageModel,
                accountName = accountName,
                accountHandle = accountChannelHandle.takeIf { it.isNotEmpty() }
                    ?: accountEmail.takeIf { it.isNotEmpty() },
                onEditPhoto = { navController.navigate("settings/profile_photo") },
            )
        }

        if (advancedMode) {
            item(key = "advanced_mode") {
                IrideFolioSettingsPanel(showBorder = false) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.advanced_mode_banner),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
                            color = MaterialTheme.colorScheme.textSecondary,
                        )
                    }
                }
            }
        }

        items(cardRows, key = { it.first().title }) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { item ->
                    SettingsOverviewCard(item, Modifier.weight(1f).fillMaxHeight())
                }
                if (row.size == 1 && row.first().size != SettingsCardSize.Wide) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private enum class SettingsCardSize(val minHeight: Dp, val iconSize: Dp) {
    Compact(120.dp, 96.dp),
    Featured(150.dp, 126.dp),
    Wide(132.dp, 136.dp),
}

private data class SettingsOverviewItem(
    @StringRes val title: Int,
    val description: String,
    @DrawableRes val icon: Int? = null,
    val accent: Color = Color.Unspecified,
    val size: SettingsCardSize = SettingsCardSize.Compact,
    val version: String? = null,
    val opensBrowser: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
private fun SettingsOverviewCard(item: SettingsOverviewItem, modifier: Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.99f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "settingsCardPressScale",
    )
    val wide = item.size == SettingsCardSize.Wide
    val textWidth = if (wide && item.version == null) 0.60f else 1f

    Box(
        modifier = modifier
            .heightIn(min = item.size.minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(FolioShape(18.dp))
            .background(MaterialTheme.colorScheme.fillSubtle)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = item.description.takeIf { item.opensBrowser },
                onClick = item.onClick,
            ),
    ) {
        if (item.icon != null) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = item.accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = if (wide) 22.dp else 30.dp, y = (-24).dp)
                    .size(item.size.iconSize),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    top = if (wide) 14.dp else item.size.iconSize - 37.dp,
                    end = 12.dp,
                    bottom = 14.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (item.version != null) {
                Text(
                    text = item.version,
                    modifier = Modifier.align(Alignment.End).padding(bottom = 8.dp),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.textSecondary,
                    textAlign = TextAlign.End,
                )
            }
            Text(
                text = stringResource(item.title),
                modifier = Modifier.fillMaxWidth(textWidth),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = MaterialTheme.colorScheme.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(Modifier.weight(1f)) {
                    Text(
                        text = item.description,
                        modifier = Modifier.fillMaxWidth(textWidth),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = IBMPlexMonoFontFamily,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                        ),
                        color = MaterialTheme.colorScheme.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IrideCategoryArrow(
                    icon = if (item.opensBrowser) R.drawable.ic_iride_arrow_up_right else R.drawable.navigate_next,
                )
            }
        }
    }
}

@Composable
private fun AccountProfileHeader(
    isLoggedIn: Boolean,
    accountImageModel: Any?,
    accountName: String,
    accountHandle: String?,
    onEditPhoto: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditableAccountAvatar(
            imageModel = accountImageModel,
            size = 88.dp,
            onClick = onEditPhoto,
            showEditBadge = true,
            modifier = Modifier.irideFolioArtworkBorder(CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            if (isLoggedIn) {
                Text(
                    text = accountName.ifEmpty { stringResource(R.string.my_account) },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = MaterialTheme.colorScheme.textPrimary,
                    textAlign = TextAlign.Start,
                )
                if (accountHandle != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = accountHandle,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
                        color = MaterialTheme.colorScheme.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.sign_in_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        lineHeight = 22.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = MaterialTheme.colorScheme.textSecondary,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}
