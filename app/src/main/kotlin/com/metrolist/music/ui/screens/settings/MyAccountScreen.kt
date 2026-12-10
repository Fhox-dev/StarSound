/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import com.metrolist.music.ui.component.IrideFolioPrimaryButton
import com.metrolist.music.ui.component.IrideFolioSecondaryButton

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.utils.parseCookieString
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.AccountNameKey
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.constants.DataSyncIdKey
import com.metrolist.music.constants.FavoriteSourcePriority
import com.metrolist.music.constants.FavoriteSourcePriorityKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.MainTopGradientKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.constants.UseLoginForBrowse
import com.metrolist.music.constants.VisitorDataKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.InfoLabel
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.IrideSwitch
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.TextFieldDialog
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.AccountSettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.metrolist.music.ui.component.IrideFolioSettingsPanel
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.screens.ACCOUNT_SIGN_IN_ROUTE
import com.metrolist.music.ui.screens.AccountService
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAccountScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel()

    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (visitorData, onVisitorDataChange) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, onDataSyncIdChange) = rememberPreference(DataSyncIdKey, "")
    val (accountNamePref, onAccountNameChange) = rememberPreference(AccountNameKey, "")
    val (accountEmail, onAccountEmailChange) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, onAccountChannelHandleChange) =
        rememberPreference(AccountChannelHandleKey, "")
    val sync = LocalSyncUtils.current
    val spotifyStatus by sync.accountFavorites.status.collectAsStateWithLifecycle()
    val (favoriteSourcePriority, onFavoriteSourcePriorityChange) =
        rememberEnumPreference(FavoriteSourcePriorityKey, FavoriteSourcePriority.AUTOMATIC)
    val automaticFavoritePriority by sync.accountFavorites.resolvedFavoritePriority
        .collectAsStateWithLifecycle(initialValue = FavoriteSourcePriority.SPOTIFY)

    var showToken by remember { mutableStateOf(false) }
    var showTokenEditor by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var logoutTarget by rememberSaveable { mutableStateOf<AccountService?>(null) }
    var signingOut by remember { mutableStateOf(false) }

    fun closeLogoutDialog() {
        showLogoutDialog = false
        logoutTarget = null
    }

    fun signOut(service: AccountService) {
        if (signingOut) return
        signingOut = true
        scope.launch {
            try {
                when (service) {
                    AccountService.SPOTIFY -> sync.accountFavorites.signOut()
                    AccountService.YOUTUBE_MUSIC -> accountSettingsViewModel.logoutKeepData(
                        context,
                        onInnerTubeCookieChange,
                    )
                }
            } finally {
                signingOut = false
                closeLogoutDialog()
            }
        }
    }

    LaunchedEffect(sync.accountFavorites) {
        sync.accountFavorites.restoreSpotifySignIn()
    }

    if (showLogoutDialog) {
        val target = logoutTarget
        DefaultDialog(
            onDismiss = { if (!signingOut) closeLogoutDialog() },
            title = {
                Text(
                    if (target == null) stringResource(R.string.logout_choose_account_title)
                    else stringResource(
                        R.string.account_remove_access_confirmation,
                        when (target) {
                            AccountService.SPOTIFY -> "Spotify"
                            AccountService.YOUTUBE_MUSIC -> "YouTube Music"
                        },
                    )
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.logout_keep_library_message),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    if (target == null) {
                        if (spotifyStatus.connected) {
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954), contentColor = Color.White),
                                enabled = !signingOut,
                                onClick = { signOut(AccountService.SPOTIFY) },
                            ) {
                                Icon(painterResource(R.drawable.spotify_logo), contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.logout_spotify))
                            }
                        }
                        if (isLoggedIn) {
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0033), contentColor = Color.White),
                                enabled = !signingOut,
                                onClick = { signOut(AccountService.YOUTUBE_MUSIC) },
                            ) {
                                Icon(painterResource(R.drawable.youtube_music_logo), contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.logout_youtube_music))
                            }
                        }
                    } else {
                        IrideFolioPrimaryButton(
                            onClick = { signOut(target) },
                            enabled = !signingOut && when (target) {
                                AccountService.SPOTIFY -> spotifyStatus.connected
                                AccountService.YOUTUBE_MUSIC -> isLoggedIn
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.action_logout))
                        }
                    }
                    if (target != null) {
                        IrideFolioSecondaryButton(
                            onClick = ::closeLogoutDialog,
                            enabled = !signingOut,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                }
            },
        )
    }

    if (showTokenEditor) {
        val text =
            """
            ***INNERTUBE COOKIE*** =$innerTubeCookie
            ***VISITOR DATA*** =$visitorData
            ***DATASYNC ID*** =$dataSyncId
            ***ACCOUNT NAME*** =$accountNamePref
            ***ACCOUNT EMAIL*** =$accountEmail
            ***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandle
        """
                .trimIndent()

        TextFieldDialog(
            initialTextFieldValue = androidx.compose.ui.text.input.TextFieldValue(text),
            onDone = { data ->
                var cookie = ""
                var visitorDataValue = ""
                var dataSyncIdValue = ""
                var accountNameValue = ""
                var accountEmailValue = ""
                var accountChannelHandleValue = ""
                data.split("\n").forEach {
                    when {
                        it.startsWith("***INNERTUBE COOKIE*** =") -> cookie = it.substringAfter("=")
                        it.startsWith("***VISITOR DATA*** =") ->
                            visitorDataValue = it.substringAfter("=")
                        it.startsWith("***DATASYNC ID*** =") ->
                            dataSyncIdValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT NAME*** =") ->
                            accountNameValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT EMAIL*** =") ->
                            accountEmailValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT CHANNEL HANDLE*** =") ->
                            accountChannelHandleValue = it.substringAfter("=")
                    }
                }
                accountSettingsViewModel.saveTokenAndRestart(
                    context = context,
                    cookie = cookie,
                    visitorData = visitorDataValue,
                    dataSyncId = dataSyncIdValue,
                    accountName = accountNameValue,
                    accountEmail = accountEmailValue,
                    accountChannelHandle = accountChannelHandleValue,
                )
            },
            onDismiss = { showTokenEditor = false },
            singleLine = false,
            maxLines = 20,
            isInputValid = { fullText ->
                val cookieLine = fullText.lines().find { it.startsWith("***INNERTUBE COOKIE*** =") }
                val cookieValue =
                    cookieLine?.substringAfter("***INNERTUBE COOKIE*** =")?.trim() ?: ""
                cookieValue.isNotEmpty() && "SAPISID" in parseCookieString(cookieValue)
            },
            extraContent = {
                Spacer(Modifier.height(8.dp))
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            },
        )
    }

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
        title = stringResource(R.string.my_account),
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
                Modifier.windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 20.dp)
            ) {
                val rowIconTint: @Composable (Boolean) -> Color = { enabled ->
                    if (enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                }
                val rowTextColor: @Composable (Boolean) -> Color = { enabled ->
                    if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                }
                val rowTextStyle =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = (-0.1).sp,
                        fontWeight = FontWeight.Bold,
                    )
                val rowDividerColor = MaterialTheme.colorScheme.strokeHairline

                if (advancedMode) Text(
                    text = stringResource(R.string.settings_section_sync_data),
                    style =
                        MaterialTheme.typography.labelLarge.copy(
                            fontFamily = IBMPlexMonoFontFamily,
                            letterSpacing = (-0.1).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    modifier = Modifier.padding(bottom = 6.dp, top = 4.dp),
                )

                if (advancedMode) IrideFolioSettingsPanel(showBorder = false) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .clickable(enabled = isLoggedIn) {
                                            YouTube.useLoginForBrowse = !useLoginForBrowse
                                            onUseLoginForBrowseChange(!useLoginForBrowse)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.library_music),
                                    contentDescription = null,
                                    tint = rowIconTint(isLoggedIn),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    text = stringResource(R.string.other_content),
                                    style = rowTextStyle,
                                    color = rowTextColor(isLoggedIn),
                                    modifier = Modifier.weight(1f),
                                )
                                IrideSwitch(
                                    enabled = isLoggedIn,
                                    checked = useLoginForBrowse,
                                    onCheckedChange = {
                                        YouTube.useLoginForBrowse = it
                                        onUseLoginForBrowseChange(it)
                                    },
                                    thumbContent = {
                                        Icon(
                                            painter =
                                                painterResource(
                                                    if (useLoginForBrowse) R.drawable.check
                                                    else R.drawable.close
                                                ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    },
                                )
                            }
                        HorizontalDivider(
                            color = rowDividerColor,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        if (advancedMode) {
                            HorizontalDivider(
                                color = rowDividerColor,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .clickable(enabled = isLoggedIn) { showToken = !showToken }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.token),
                                    contentDescription = null,
                                    tint = rowIconTint(isLoggedIn),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.show_token),
                                        style = rowTextStyle,
                                        color = rowTextColor(isLoggedIn),
                                    )
                                    if (isLoggedIn) {
                                        Text(
                                            text =
                                                if (showToken) stringResource(R.string.token_shown)
                                                else stringResource(R.string.token_hidden),
                                            style = MaterialTheme.typography.bodySmall,
                                            color =
                                                MaterialTheme.colorScheme.onSurface.copy(
                                                    alpha = 0.4f
                                                ),
                                        )
                                    }
                                }
                                Icon(
                                    painter =
                                        painterResource(
                                            if (showToken) R.drawable.expand_less
                                            else R.drawable.expand_more
                                        ),
                                    contentDescription = null,
                                    tint =
                                        if (!isLoggedIn) rowIconTint(false)
                                        else
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            AnimatedVisibility(
                                visible = showToken && isLoggedIn,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    HorizontalDivider(
                                        color = rowDividerColor,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .clickable { showTokenEditor = true }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.edit),
                                            contentDescription = null,
                                            tint = rowIconTint(true),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(16.dp))
                                        Text(
                                            text = stringResource(R.string.advanced_login),
                                            style = rowTextStyle,
                                            color = rowTextColor(true),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            painter = painterResource(R.drawable.navigate_next),
                                            contentDescription = null,
                                            tint =
                                                MaterialTheme.colorScheme.onSurface.copy(
                                                    alpha = 0.35f
                                                ),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Material3SettingsGroup(
                    items =
                        listOfNotNull(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.backup),
                                title = { Text(stringResource(R.string.backup_restore)) },
                                description = {
                                    Text(stringResource(R.string.settings_storage_desc), style = MaterialTheme.typography.bodySmall)
                                },
                                trailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.navigate_next),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = { navController.navigate("settings/backup_restore") },
                            ),
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.stats),
                                title = { Text(stringResource(R.string.stats)) },
                                trailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.navigate_next),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = { navController.navigate("stats") },
                            ),
                            (if (advancedMode) Material3SettingsItem(
                                icon = painterResource(R.drawable.integration),
                                title = { Text(stringResource(R.string.integrations)) },
                                description = {
                                    Text(
                                        stringResource(R.string.settings_integrations_desc),
                                        style = MaterialTheme.typography.bodySmall,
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
                                onClick = { navController.navigate("settings/integrations") },
                            ) else null),
                            (if (advancedMode) Material3SettingsItem(
                                icon = painterResource(R.drawable.security),
                                title = { Text(stringResource(R.string.privacy)) },
                                description = {
                                    Text(
                                        stringResource(R.string.settings_privacy_desc),
                                        style = MaterialTheme.typography.bodySmall,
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
                                onClick = { navController.navigate("settings/privacy") },
                            ) else null),
                        ),
                    useLowContrast = true,
                    showPanelBorder = false,
                )

                val resolvedPriority =
                    if (favoriteSourcePriority == FavoriteSourcePriority.AUTOMATIC)
                        automaticFavoritePriority
                    else favoriteSourcePriority
                val serviceOrder = remember { mutableStateListOf<AccountService>() }
                LaunchedEffect(resolvedPriority) {
                    val first =
                        if (resolvedPriority == FavoriteSourcePriority.SPOTIFY)
                            AccountService.SPOTIFY
                        else AccountService.YOUTUBE_MUSIC
                    serviceOrder.clear()
                    serviceOrder.addAll(
                        if (first == AccountService.SPOTIFY)
                            listOf(AccountService.SPOTIFY, AccountService.YOUTUBE_MUSIC)
                        else listOf(AccountService.YOUTUBE_MUSIC, AccountService.SPOTIFY)
                    )
                }
                var hasDragged by remember { mutableStateOf(false) }
                val serviceListState = rememberLazyListState()
                val reorderableState = rememberReorderableLazyListState(serviceListState) { from, to ->
                    if (from.index in serviceOrder.indices && to.index in serviceOrder.indices) {
                        serviceOrder.add(to.index, serviceOrder.removeAt(from.index))
                        hasDragged = true
                    }
                }
                LaunchedEffect(reorderableState.isAnyItemDragging, hasDragged) {
                    if (!reorderableState.isAnyItemDragging && hasDragged && serviceOrder.isNotEmpty()) {
                        onFavoriteSourcePriorityChange(
                            if (serviceOrder.first() == AccountService.SPOTIFY)
                                FavoriteSourcePriority.SPOTIFY
                            else FavoriteSourcePriority.YOUTUBE_MUSIC
                        )
                        hasDragged = false
                    }
                }

                Text(
                    text = stringResource(R.string.account_sync_title),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        letterSpacing = (-0.1).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp),
                )
                IrideFolioSettingsPanel(showBorder = false) {
                    LazyColumn(
                        state = serviceListState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 184.dp),
                        userScrollEnabled = false,
                    ) {
                        itemsIndexed(serviceOrder, key = { _, service -> service.name }) { index, service ->
                            ReorderableItem(state = reorderableState, key = service.name) { dragging ->
                                val isSpotify = service == AccountService.SPOTIFY
                                val connected = if (isSpotify) spotifyStatus.connected else isLoggedIn
                                Column(
                                    Modifier.animateItem(
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                ) {
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = rowDividerColor,
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                    SwipeToSignOut(
                                        connected = connected,
                                        actionLabel = stringResource(service.logoutLabel()),
                                        onSignOut = {
                                            logoutTarget = service
                                            showLogoutDialog = true
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (dragging) Modifier.alpha(0.72f) else Modifier)
                                                .clickable {
                                                    navController.navigate(ACCOUNT_SIGN_IN_ROUTE) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    if (isSpotify) R.drawable.spotify_logo else R.drawable.youtube_music_logo
                                                ),
                                                contentDescription = null,
                                                tint = if (isSpotify) Color(0xFF1DB954) else Color(0xFFFF0033),
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(
                                                        if (isSpotify) R.string.onboarding_sign_in_spotify
                                                        else R.string.onboarding_sign_in_youtube_music,
                                                    ),
                                                    style = rowTextStyle,
                                                    color = rowTextColor(true),
                                                )
                                                if (connected) Text(
                                                    text = stringResource(R.string.account_signed_in),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(onClick = {}, modifier = Modifier.draggableHandle()) {
                                                Icon(
                                                    painter = painterResource(R.drawable.drag_handle),
                                                    contentDescription = stringResource(R.string.account_sync_reorder),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isLoggedIn || spotifyStatus.connected) {
                    Material3SettingsGroup(
                        items =
                            listOf(
                                Material3SettingsItem(
                                    leadingContent = {
                                        Box(
                                            modifier =
                                                Modifier.size(40.dp)
                                                    .clip(FolioShape(12.dp))
                                                    .background(
                                                        MaterialTheme.colorScheme.error.copy(
                                                            alpha = 0.1f
                                                        )
                                                    ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.logout),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    },
                                    title = {
                                        Text(
                                            text = stringResource(R.string.action_logout),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = { showLogoutDialog = true },
                                )
                            ),
                        useLowContrast = true,
                        showPanelBorder = false,
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}


private fun AccountService.logoutLabel(): Int = when (this) {
    AccountService.SPOTIFY -> R.string.logout_spotify
    AccountService.YOUTUBE_MUSIC -> R.string.logout_youtube_music
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToSignOut(
    connected: Boolean,
    actionLabel: String,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!connected) {
        content()
        return
    }

    val revealWidth = with(LocalDensity.current) { 64.dp.toPx() }
    val state = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance -> minOf(distance, revealWidth * 1.5f) },
    )
    LaunchedEffect(state.settledValue) {
        if (state.settledValue == SwipeToDismissBoxValue.EndToStart) {
            onSignOut()
            state.reset()
        }
    }
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        modifier = Modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(actionLabel) {
                onSignOut()
                true
            })
        },
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .alpha(if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                            ((abs(state.requireOffset()) / revealWidth - 0.75f) * 4f).coerceIn(0f, 1f)
                        } else 0f)
                        .size(40.dp)
                        .clip(FolioShape(12.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(9.dp),
                )
            }
        },
    ) { content() }
}
