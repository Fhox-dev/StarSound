/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music

import com.metrolist.music.ui.component.IrideFolioDialog
import com.metrolist.music.ui.component.IrideFolioToastHost
import com.metrolist.music.ui.component.IrideFolioToast

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.metrolist.music.ui.component.IrideArtistNavigationTransitions
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.isIrideArtworkDetailPage
import com.metrolist.music.ui.component.isIrideLibrarySectionPage
import com.metrolist.music.ui.component.FolioEffect
import com.metrolist.music.ui.component.simplifyKey
import com.metrolist.music.ui.component.LocalFolioLowPowerMode
import com.metrolist.music.ui.component.rememberSimplifiedFolioEffect
import com.metrolist.music.ui.component.rememberLightweightFolioMode
import com.metrolist.music.ui.component.LocalArtistPortraitNavigation
import com.metrolist.music.ui.component.usesSimpleSearchSectionMotion
import com.metrolist.music.ui.component.LocalCollectionExpansionNavigation
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import kotlin.math.roundToInt
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import java.time.LocalDate
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.constants.OfflineModeKey
import com.metrolist.music.constants.AppBarHeight
import com.metrolist.music.constants.AppLanguageKey
import com.metrolist.music.constants.AutoReducedFolioModeKey
import com.metrolist.music.constants.FullyTranslatedAppLanguageNames
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.DefaultOpenTabKey
import com.metrolist.music.constants.DisableScreenshotKey
import com.metrolist.music.constants.DynamicThemeKey
import com.metrolist.music.constants.EnableHighRefreshRateKey
import com.metrolist.music.constants.DataSyncIdKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.LauncherIconReturnKey
import com.metrolist.music.constants.OnboardingCompletedKey
import com.metrolist.music.constants.LastUpdateCheckKey
import com.metrolist.music.constants.OpeningRevealDateKey
import com.metrolist.music.constants.PendingUpdateNotesKey
import com.metrolist.music.constants.PendingUpdateTagKey
import com.metrolist.music.constants.PendingUpdateVersionNameKey
import com.metrolist.music.constants.PlayerAnchorKey
import com.metrolist.music.constants.ListenTogetherInTopBarKey
import com.metrolist.music.constants.ListenTogetherUsernameKey
import com.metrolist.music.constants.LyricsProviderOrderKey
import com.metrolist.music.constants.MiniPlayerHeight
import com.metrolist.music.constants.NavigationBarHeight
import com.metrolist.music.constants.PauseListenHistoryKey
import com.metrolist.music.constants.PreferredLyricsProvider
import com.metrolist.music.constants.PreferredLyricsProviderKey
import com.metrolist.music.constants.PureBlackKey
import com.metrolist.music.constants.ReducedFolioModeKey
import com.metrolist.music.constants.SYSTEM_DEFAULT
import com.metrolist.music.constants.SelectedThemeColorKey
import com.metrolist.music.constants.SimpMusicMigrationDoneKey
import com.metrolist.music.constants.CompactTopNavigationBarKey
import com.metrolist.music.constants.StopMusicOnTaskClearKey
import com.metrolist.music.constants.LastSessionEndedAtKey
import com.metrolist.music.constants.VisitorDataKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.extensions.toEnum
import com.metrolist.music.lyrics.LyricsProviderRegistry
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.DownloadUtil
import com.metrolist.music.playback.MusicService
import com.metrolist.music.utils.MiniPlayerSnapshotStore
import com.metrolist.music.playback.MusicService.MusicBinder
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.AppNavigationRail
import com.metrolist.music.ui.component.TopNavigationBar
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.LocalPageNavigationAppearance
import com.metrolist.music.ui.component.LocalFloatingPanelAppearance
import com.metrolist.music.ui.component.rememberFloatingPanelAppearance
import com.metrolist.music.ui.component.PageNavigationAppearance
import com.metrolist.music.ui.component.DebugBubble
import com.metrolist.music.ui.component.FloatingPillBottomSpacing
import com.metrolist.music.ui.component.FloatingBottomNavigation
import com.metrolist.music.ui.component.FloatingBottomNavigationHeight
import com.metrolist.music.ui.component.FrostedPlayerNavigationBackdrop
import com.metrolist.music.ui.component.iridePlayerExpansionPhase
import com.metrolist.music.ui.component.iridePlayerDockBottomSpacing
import com.metrolist.music.ui.component.LocalDockEntrance
import com.metrolist.music.ui.component.dockEntry
import com.metrolist.music.ui.component.rememberDockEntrance
import com.metrolist.music.ui.component.irideBottomDockBottomInset
import com.metrolist.music.ui.component.irideBottomDockHorizontalInset
import com.metrolist.music.ui.component.IrideMp3TopPeekFraction
import com.metrolist.music.ui.component.rememberFrostBackdrop
import com.metrolist.music.ui.component.recordFrostBackdrop
import com.metrolist.music.ui.component.invalidateFrostOnChanges
import com.metrolist.music.ui.component.LocalScreenFrostBackground
import com.metrolist.music.ui.component.IrideMiniPlayerHeight
import com.metrolist.music.ui.component.IrideMiniPlayerNavigationSpacing
import com.metrolist.music.ui.component.BottomSheetMenu
import com.metrolist.music.ui.component.BottomSheetPage
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.observeSongMenuAnchor
import com.metrolist.music.ui.component.LocalScreenFrostBackdrop
import com.metrolist.music.ui.component.LocalSongMenuFooterHeight
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.collapsedAnchor
import com.metrolist.music.ui.component.dismissedAnchor
import com.metrolist.music.ui.component.persistablePlayerAnchor
import com.metrolist.music.ui.component.rememberBottomSheetState
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.ui.player.BottomSheetPlayer
import com.metrolist.music.ui.player.IrideMp3PlayerHandle
import com.metrolist.music.ui.player.irideMp3NavigationAlpha
import com.metrolist.music.ui.player.IrideBridgeState
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.screens.ACCOUNT_SIGN_IN_ROUTE
import com.metrolist.music.ui.screens.NavigationBuilder
import com.metrolist.music.ui.screens.LocalHomeScrollSample
import com.metrolist.music.ui.screens.rememberHomeScrollPerformance
import com.metrolist.music.ui.screens.settings.DarkMode
import com.metrolist.music.ui.screens.settings.INTERFACE_SETTINGS_ROUTE
import com.metrolist.music.ui.screens.settings.NavigationTab
import com.metrolist.music.ui.screens.settings.isSettingsRoute
import com.metrolist.music.ui.screens.settings.isSettingsTileRoute
import com.metrolist.music.ui.screens.settings.settingsPageEnter
import com.metrolist.music.ui.screens.settings.settingsPageExit
import com.metrolist.music.ui.theme.ColorSaver
import com.metrolist.music.ui.theme.DefaultThemeColor
import com.metrolist.music.ui.theme.ForceDarkTheme
import com.metrolist.music.ui.theme.IrideTheme
import com.metrolist.music.ui.theme.extractThemeColor
import com.metrolist.music.ui.utils.appBarScrollBehavior
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.utils.resetHeightOffset
import com.metrolist.music.utils.IconUtils
import com.metrolist.music.utils.LauncherIcon
import com.metrolist.music.utils.SyncUtils
import com.metrolist.music.utils.UpdateDownloader
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.reportException
import com.metrolist.music.utils.setAppLocale
import com.metrolist.music.ui.utils.prefetchThumbnails
import com.metrolist.music.viewmodels.HomeViewModel
import com.metrolist.music.viewmodels.SharedContentViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        private const val ACTION_SEARCH = "com.metrolist.music.action.SEARCH"
        private const val ACTION_LIBRARY = "com.metrolist.music.action.LIBRARY"
        const val ACTION_RECOGNITION = "com.metrolist.music.action.RECOGNITION"
        const val EXTRA_AUTO_START_RECOGNITION = "auto_start_recognition"
        private const val FIRST_FRAME_HOLD_TIMEOUT_MS = 200L
        private var hasStartedOpeningReveal = false

        /** Reopening after at least this long counts as a fresh session, not a quick app switch. */
        private const val COLD_SESSION_GAP_MS = 8L * 60 * 60 * 1000

    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var listenTogetherManager: com.metrolist.music.listentogether.ListenTogetherManager

    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null

    private var playerConnection: PlayerConnection? = null
    private var playerConnectionSnapshot by mutableStateOf<PlayerConnection?>(null)
    private var hasResumedOnce = false
    private var isServiceBound = false
    private var playerConnectionRetry: Job? = null

    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                playerConnectionRetry?.cancel()
                if (service is MusicBinder) {
                    try {
                        playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                        playerConnectionSnapshot = playerConnection
                        Timber.tag("MainActivity").d("PlayerConnection created successfully")
                        listenTogetherManager.setPlayerConnection(playerConnection)
                    } catch (e: Exception) {
                        Timber.tag("MainActivity").e(e, "Failed to create PlayerConnection")
                        playerConnectionRetry = lifecycleScope.launch {
                            delay(500)
                            try {
                                playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                                playerConnectionSnapshot = playerConnection
                                listenTogetherManager.setPlayerConnection(playerConnection)
                            } catch (e2: Exception) {
                                Timber.tag("MainActivity").e(e2, "Failed to create PlayerConnection on retry")
                            }
                        }
                    }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                clearPlayerConnection()
            }

            override fun onBindingDied(name: ComponentName?) {
                safeUnbindService("onBindingDied()")
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    bindPlaybackService()
                }
            }
        }

    private fun clearPlayerConnection() {
        playerConnectionRetry?.cancel()
        playerConnectionRetry = null
        listenTogetherManager.setPlayerConnection(null)
        playerConnection?.dispose()
        playerConnection = null
        playerConnectionSnapshot = null
    }

    private fun bindPlaybackService() {
        if (isServiceBound) return
        isServiceBound = bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            BIND_AUTO_CREATE,
        )
    }

    private fun safeUnbindService(source: String) {
        if (!isServiceBound) return
        try {
            unbindService(serviceConnection)
        } catch (e: IllegalArgumentException) {
            Timber.tag("MainActivity").w(e, "Service was not bound when attempting to unbind in $source")
        } finally {
            isServiceBound = false
            clearPlayerConnection()
        }
    }

    override fun onStart() {
        super.onStart()
        // Optional notifications are disabled; do not request notification permission.
        // Re-asking here on every launch would only nag users who deliberately declined:
        // Android silences the prompt after two denials anyway, so the call is dead weight.

        if (!MusicService.isRunning) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.startForegroundService(this, Intent(this, MusicService::class.java))
            } else {
                startService(Intent(this, MusicService::class.java))
            }
        }
        bindPlaybackService()
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        val refreshCloudPlaylists = hasResumedOnce
        hasResumedOnce = true
        lifecycleScope.launch {
            val prefs = dataStore.data.first()
            val cookie = prefs[InnerTubeCookieKey]
            val visitorData = prefs[VisitorDataKey]

            if (!cookie.isNullOrEmpty()) {
                YouTube.cookie = cookie
            }
            if (!visitorData.isNullOrEmpty() && visitorData != "null") {
                YouTube.visitorData = visitorData
            }
            prefs[DataSyncIdKey]?.takeIf { it.isNotEmpty() }?.let { raw ->
                YouTube.dataSyncId = if (raw.contains("||")) {
                    if (raw.endsWith("||")) raw.substringBefore("||") else raw.substringAfter("||")
                } else {
                    raw
                }
            }

            if ((cookie != null && YouTube.cookie == null) ||
                (visitorData != null && YouTube.visitorData == null)) {
                (application as App).initializeSettings()
            }

            if (refreshCloudPlaylists) syncUtils.tryAutoSync()
        }
    }

    private fun persistableAnchor(anchor: Int): Int = persistablePlayerAnchor(anchor)

    override fun onDestroy() {
        if (isFinishing) {
            listenTogetherManager.disconnect()
            val anchor = persistableAnchor(App.playerAnchorCache)
            App.setPlayerAnchorCache(anchor)
            CoroutineScope(Dispatchers.IO).launch {
                dataStore.edit { it[PlayerAnchorKey] = anchor }
            }
        }
        super.onDestroy()
        val stopServiceOnClear =
            dataStore.get(StopMusicOnTaskClearKey, false) &&
                playerConnection?.isPlaying?.value == true &&
                isFinishing
        if (isServiceBound) {
            safeUnbindService("onDestroy()")
        }
        if (stopServiceOnClear) {
            stopService(Intent(this, MusicService::class.java))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::navController.isInitialized) {
            handleDeepLinkIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // Theme choice before the first frame. These reads go through the snapshot-backed
        // DataStore operator: after App.onCreate has warmed the store they never touch disk,
        // so unlike the previous runBlocking round trip they cannot stall the main thread
        // even on a cold process.
        val darkModeRaw = dataStore[DarkModeKey]
        val pureBlackPreferred = dataStore[PureBlackKey] ?: false
        val systemDark =
            (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        val useDark = when (darkModeRaw) {
            "ON" -> true
            "OFF" -> false
            else -> systemDark
        }
        // Light theme is hidden while ForceDarkTheme is on: always boot with the dark splash.
        if (!ForceDarkTheme && !useDark && !pureBlackPreferred) {
            setTheme(R.style.Theme_StarSound_Splash_Light)
        } else {
            setTheme(R.style.Theme_StarSound_Splash)
        }
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        listenTogetherManager.initialize()


        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val locale =
                dataStore[AppLanguageKey]
                    ?.takeIf { it in FullyTranslatedAppLanguageNames }
                    ?.let { Locale.forLanguageTag(it) }
                    ?: Locale.getDefault()
            setAppLocale(this, locale)
        }

        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        holdFirstFrameUntilReady()
        setContent {
            IrideApp(
                playerConnection = playerConnectionSnapshot,
                database = database,
                downloadUtil = downloadUtil,
                syncUtils = syncUtils,
            )
        }
        // A task can restore saved state on the first launch of a new process.
        val lowPowerMode = dataStore[ReducedFolioModeKey] == true ||
            ((dataStore[AutoReducedFolioModeKey] ?: true) &&
                getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true)
        val skipOpeningReveal =
            (lowPowerMode && dataStore[FolioEffect.HomeOpening.simplifyKey] != false) ||
                getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
        val today = LocalDate.now().toString()
        if (!skipOpeningReveal &&
            dataStore[OpeningRevealDateKey] != today &&
            (savedInstanceState == null || !hasStartedOpeningReveal)
        ) {
            hasStartedOpeningReveal = splash.installOpeningReveal(findViewById(android.R.id.content))
            if (hasStartedOpeningReveal) {
                lifecycleScope.launch(Dispatchers.IO) {
                    dataStore.edit { it[OpeningRevealDateKey] = today }
                }
            }
        }
    }

    /**
     * Holds the very first frame back so the app is published with its layout already settled
     * against the real window insets, rather than publishing one laid out against a 0dp navigation
     * bar and visibly re-laying the mini player out when the insets land.
     *
     * Insets are dispatched before the first measure/layout, but the composition reading them
     * re-runs after it — so the second traversal is the first whose layout is settled. That is the
     * entire wait: roughly one frame, not a fixed delay. Composition, measure and layout keep
     * running throughout; only the publish waits, which is what the platform's splash handoff is
     * for. The deadline is a safety net for a device that never produces a second traversal.
     *
     * Deliberately NOT waiting on the MusicService binding: that used to matter only because
     * LocalPlayerConnection was a static CompositionLocal whose null -> instance flip recomposed
     * the world. With that fixed the bind is invisible, and waiting on it just held the launch —
     * and everything downstream of it, artwork included — for hundreds of milliseconds.
     */
    private fun holdFirstFrameUntilReady() {
        val content = findViewById<View>(android.R.id.content)
        val deadline = SystemClock.uptimeMillis() + FIRST_FRAME_HOLD_TIMEOUT_MS
        var traversals = 0
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    val ready = ++traversals >= 2 || SystemClock.uptimeMillis() >= deadline
                    if (ready) {
                        content.viewTreeObserver.removeOnPreDrawListener(this)
                    } else {
                        content.postInvalidateOnAnimation()
                    }
                    return ready
                }
            },
        )
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
    @Composable
    private fun IrideApp(
        playerConnection: PlayerConnection?,
        database: MusicDatabase,
        downloadUtil: DownloadUtil,
        syncUtils: SyncUtils,
    ) {
        val onboardingCompleted by rememberPreference(OnboardingCompletedKey, defaultValue = false)
        if (BuildConfig.UPDATER_AVAILABLE) {
            LaunchedEffect(Unit) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    delay(5_000)
                    Updater.checkForAnyUpdate()
                        .onSuccess { (_, hasUpdate) ->
                            dataStore.edit { prefs ->
                                prefs[LastUpdateCheckKey] = System.currentTimeMillis()
                                if (!hasUpdate) {
                                    prefs.remove(PendingUpdateTagKey)
                                    prefs.remove(PendingUpdateVersionNameKey)
                                    prefs.remove(PendingUpdateNotesKey)
                                }
                            }
                            if (!hasUpdate) {
                                UpdateDownloader.discardObsoleteDownload(applicationContext)
                            }
                        }
                        .onFailure {
                            Timber.tag("Updater").w(it, "Automatic update check failed")
                        }
                }
            }
        }

        val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
        val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)

        LaunchedEffect(enableHighRefreshRate) {
            val window = this@MainActivity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val layoutParams = window.attributes
                if (enableHighRefreshRate) {
                    val display = window.windowManager.defaultDisplay
                    val currentMode = display.mode
                    val modes = display.supportedModes
                    val highestRefreshMode = modes
                        .filter {
                            it.physicalWidth == currentMode.physicalWidth &&
                                it.physicalHeight == currentMode.physicalHeight
                        }
                        .maxByOrNull { it.refreshRate }
                        ?: modes.maxByOrNull { it.refreshRate }
                    layoutParams.preferredDisplayModeId = highestRefreshMode?.modeId ?: 0
                } else {
                    val modes = window.windowManager.defaultDisplay.supportedModes
                    val mode60 =
                        modes.firstOrNull { kotlin.math.abs(it.refreshRate - 60f) < 1f }
                            ?: modes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }

                    if (mode60 != null) {
                        layoutParams.preferredDisplayModeId = mode60.modeId
                    }
                }
                window.attributes = layoutParams
            } else {
                val params = window.attributes
                if (enableHighRefreshRate) {
                    params.preferredRefreshRate =
                        window.windowManager.defaultDisplay.supportedModes.maxOfOrNull { it.refreshRate } ?: 0f
                } else {
                    params.preferredRefreshRate = 60f
                }
                window.attributes = params
            }
        }

        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme =
            remember(darkTheme, isSystemInDarkTheme) {
                ForceDarkTheme ||
                    if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            }

        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val pureBlack =
            remember(pureBlackEnabled, useDarkTheme) {
                pureBlackEnabled && useDarkTheme
            }

        val playbackMetadata by remember(playerConnection) {
            playerConnection?.mediaMetadata ?: MutableStateFlow<MediaMetadata?>(null)
        }.collectAsStateWithLifecycle()

        val (selectedThemeColorInt) = rememberPreference(SelectedThemeColorKey, defaultValue = DefaultThemeColor.toArgb())
        val selectedThemeColor = Color(selectedThemeColorInt)

        var targetThemeColor by rememberSaveable(stateSaver = ColorSaver) {
            mutableStateOf(selectedThemeColor)
        }
        var animateThemeColor by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(1200)
            animateThemeColor = true
        }
        val themeColor by animateColorAsState(
            targetValue = targetThemeColor,
            animationSpec = if (animateThemeColor) tween(durationMillis = 600) else snap(),
            label = "themeColor"
        )
        val themeColorCache = remember { LinkedHashMap<String, Color>(21, 0.75f, true) }

        LaunchedEffect(selectedThemeColor) {
            if (!enableDynamicTheme) {
                targetThemeColor = selectedThemeColor
            }
        }

        LaunchedEffect(playerConnection, enableDynamicTheme, selectedThemeColor) {
            val playerConnection = playerConnection
            if (!enableDynamicTheme || playerConnection == null) {
                targetThemeColor = selectedThemeColor
                return@LaunchedEffect
            }

            playerConnection.service.currentMediaMetadata.collectLatest { song ->
                val thumbnailUrl = song?.thumbnailUrl
                if (thumbnailUrl != null) {
                    val cached = themeColorCache[thumbnailUrl]
                    if (cached != null) {
                        targetThemeColor = cached
                        return@collectLatest
                    }

                    withContext(Dispatchers.IO) {
                        try {
                            val result =
                                imageLoader.execute(
                                    ImageRequest
                                        .Builder(this@MainActivity)
                                        .data(thumbnailUrl)
                                        .allowHardware(false)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .networkCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(false)
                                        .build(),
                                )
                            val extractedColor = result.image?.toBitmap()?.extractThemeColor() ?: selectedThemeColor
                            targetThemeColor = extractedColor
                            themeColorCache[thumbnailUrl] = extractedColor
                            if (themeColorCache.size > 20) {
                                themeColorCache.entries.iterator().also {
                                    it.next()
                                    it.remove()
                                }
                            }
                        } catch (e: Exception) {
                            targetThemeColor = selectedThemeColor
                        }
                    }
                } else {
                    targetThemeColor = selectedThemeColor
                }
            }
        }

        IrideTheme(
            darkTheme = useDarkTheme,
            pureBlack = pureBlack,
            themeColor = themeColor,
        ) {
            val systemNavigationMode by com.metrolist.music.utils.rememberSystemNavigationMode()
            val homeScrollPerformance = rememberHomeScrollPerformance(window)
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface),
            ) {
                val density = LocalDensity.current
                val lowPowerMode by rememberLightweightFolioMode()
                val simplifiedPlayerOpening by rememberSimplifiedFolioEffect(FolioEffect.PlayerOpening, lowPowerMode)
                val simplifiedDetailOpening by rememberSimplifiedFolioEffect(FolioEffect.DetailOpening, lowPowerMode)
                val simplifiedDock by rememberSimplifiedFolioEffect(FolioEffect.FloatingBar, lowPowerMode)
                val configuration = LocalWindowInfo.current
                val cutoutInsets = WindowInsets.displayCutout
                val windowsInsets = WindowInsets.systemBars
                val insetLayoutKey = "${resources.configuration.orientation}_${density.density}"
                // System-bar visibility may resize the content window while the activity is
                // backgrounded. Keep player anchors stable until orientation or width changes.
                val playerViewportHeight = remember(insetLayoutKey, maxWidth) { maxHeight }
                val liveBottomInsetPx = WindowInsets.navigationBarsIgnoringVisibility.getBottom(density)
                val rootInsets = androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView)
                val bottomInsetPx = if (liveBottomInsetPx > 0) liveBottomInsetPx else {
                    rootInsets?.getInsetsIgnoringVisibility(androidx.core.view.WindowInsetsCompat.Type.navigationBars())?.bottom
                        ?: MiniPlayerSnapshotStore.bottomInsetPx(insetLayoutKey)
                }
                val bottomInset = with(density) { bottomInsetPx.toDp() }
                LaunchedEffect(insetLayoutKey, bottomInsetPx) {
                    MiniPlayerSnapshotStore.updateBottomInset(insetLayoutKey, bottomInsetPx)
                }
                val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

                val navController = rememberNavController()

                LaunchedEffect(Unit) {
                    if (dataStore.data.first()[SimpMusicMigrationDoneKey] != true) {
                        dataStore.edit { settings ->
                            val currentOrder = settings[LyricsProviderOrderKey] ?: ""
                            if (currentOrder.contains("SimpMusic") || !currentOrder.contains("Paxsenix")) {
                                val orderList = currentOrder.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() && it != "SimpMusic" }
                                    .toMutableList()
                                if (!orderList.contains("Paxsenix")) {
                                    orderList.add("Paxsenix")
                                }
                                settings[LyricsProviderOrderKey] = orderList.joinToString(",")
                            }

                            if (settings[PreferredLyricsProviderKey] == "SIMPMUSIC") {
                                settings[PreferredLyricsProviderKey] = PreferredLyricsProvider.LRCLIB.name
                            }

                            settings[SimpMusicMigrationDoneKey] = true
                        }
                    }
                }

                val homeViewModel: HomeViewModel = hiltViewModel()
                LaunchedEffect(homeViewModel) {
                    if (onboardingCompleted) return@LaunchedEffect

                    homeViewModel.warmOnboardingHome()
                    val initialHomePage = homeViewModel.homePage.first { it != null }
                        ?: return@LaunchedEffect
                    val initialArtworkUrls = initialHomePage.sections
                        .asSequence()
                        .flatMap { section -> section.items.asSequence() }
                        .mapNotNull { item -> item.thumbnail }
                        .distinct()
                        .take(24)
                        .toList()

                    prefetchThumbnails(
                        context = this@MainActivity,
                        urls = initialArtworkUrls,
                        count = 24,
                    )
                }
                val sharedContentViewModel: SharedContentViewModel = hiltViewModel()
                val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                val (listenTogetherInTopBar) = rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
                val (compactTopNavigationBar) = rememberPreference(CompactTopNavigationBarKey, defaultValue = true)
                val offlineMode by rememberPreference(OfflineModeKey, false)
                val initiallyOffline = remember { offlineMode }
                val libraryFilter = rememberSaveable { mutableStateOf(true) }
                val navigationItems =
                    remember(listenTogetherInTopBar, offlineMode) {
                        if (offlineMode) return@remember listOf(Screens.Library)
                        val filtered = Screens.MainScreens.filter {
                            it != Screens.ListenTogether || !listenTogetherInTopBar
                        }
                        filtered.sortedBy { screen ->
                            when (screen) {
                                Screens.Home -> 0
                                Screens.Library -> 1
                                Screens.Search -> 2
                                Screens.Account -> 3
                                else -> 4
                            }
                        }
                    }
                val navigationBarItems = remember(navigationItems) {
                    navigationItems.filterNot { it == Screens.Account }
                }
                val composeNavigator = remember(navController) {
                    navController.navigatorProvider.getNavigator<ComposeNavigator>("composable")
                }
                // NavHost attaches its navigator later in this composition. Wait for its first
                // entry before accessing navigator state, including when restoring a saved stack.
                val navigationBackStack = if (navBackStackEntry != null && composeNavigator.isAttached) {
                    composeNavigator.backStack.collectAsState().value
                } else {
                    emptyList()
                }
                LaunchedEffect(offlineMode, navBackStackEntry) {
                    if (!offlineMode || !composeNavigator.isAttached) return@LaunchedEffect
                    val entry = navBackStackEntry ?: return@LaunchedEffect
                    val route = entry.destination.route
                    // Keep settings open while switching modes. Rebase the stack after leaving them.
                    if (route == "settings" || route?.startsWith("settings/") == true) {
                        return@LaunchedEffect
                    }
                    val allowedOffline = when (route) {
                        Screens.Library.route, Screens.Account.route,
                        "library_albums_offline", "library_playlists_offline", "library_songs_offline" -> true
                        "album/{albumId}?offline={offline}",
                        "local_playlist/{playlistId}?offline={offline}",
                        "online_playlist/{playlistId}?offline={offline}" ->
                            entry.arguments?.getBoolean("offline") == true
                        "auto_playlist/{playlist}?offline={offline}" ->
                            entry.arguments?.getString("playlist") == "all_tracks" &&
                                entry.arguments?.getBoolean("offline") == true
                        else -> false
                    }
                    val libraryRoot = composeNavigator.backStack.value.firstOrNull()?.destination?.route ==
                        Screens.Library.route
                    if (!allowedOffline || !libraryRoot) {
                        navController.navigate(Screens.Library.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                val activeNavigationRoute = navigationBackStack.lastOrNull { entry ->
                    navigationItems.any { it.route == entry.destination.route }
                }?.destination?.route
                val defaultOpenTab =
                    remember {
                        dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                    }
                val tabOpenedFromShortcut =
                    remember {
                        when (intent?.action) {
                            ACTION_SEARCH -> NavigationTab.LIBRARY
                            ACTION_LIBRARY -> NavigationTab.SEARCH
                            else -> null
                        }
                    }

                val topLevelScreens =
                    remember {
                        listOf(
                            Screens.Home.route,
                            Screens.Library.route,
                            Screens.ListenTogether.route,
                            "settings",
                        )
                    }

                val (query, onQueryChange) =
                    rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }

                val onSearch: (String) -> Unit =
                    remember {
                        { searchQuery ->
                            if (searchQuery.isNotEmpty()) {
                                navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")

                            }
                        }
                    }

                val onboardingCompleted = remember { dataStore[OnboardingCompletedKey] ?: false }
                val currentRoute by remember {
                    derivedStateOf { navBackStackEntry?.destination?.route ?: "onboarding".takeUnless { onboardingCompleted } }
                }

                val isFullscreenStory = currentRoute == "wrapped" || currentRoute?.startsWith("reverie/") == true
                val isAccountSignIn = currentRoute == ACCOUNT_SIGN_IN_ROUTE
                val showPlayerAndNavigation = !isFullscreenStory && currentRoute != "onboarding" && !isAccountSignIn
                val inSearchScreen by remember {
                    derivedStateOf { currentRoute?.startsWith("search/") == true }
                }
                val hideSearchDockForIme = WindowInsets.ime.getBottom(density) > 0
                val isTopLevelRoute by remember {
                    derivedStateOf {
                        currentRoute == null ||
                            navigationItems.any { it.route == currentRoute } ||
                            currentRoute?.startsWith("search/") == true
                    }
                }
                val isLandscape = configuration.containerDpSize.width > configuration.containerDpSize.height

                val showRail = false

                val curtainMode = !showRail
                val legacyPlayer = false

                val classicTopPeek = if (curtainMode) playerViewportHeight * IrideMp3TopPeekFraction else 0.dp
                val playerTopPeek = if (legacyPlayer) classicTopPeek else 0.dp
                val playerScreenHeight = maxHeight
                val bottomDockInset = maxOf(
                    irideBottomDockBottomInset(),
                    with(density) { WindowInsets.navigationBarsIgnoringVisibility.getBottom(this).toDp() },
                )
                val playerReady = playbackMetadata != null
                val dockReducedMotion = rememberReducedMotion()
                val playerDockFraction by animateFloatAsState(
                    targetValue = if (playerReady) 1f else 0f,
                    animationSpec = if (dockReducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 450f),
                    label = "playerDockVisibility",
                )
                val collapsedDockHeight = FloatingBottomNavigationHeight + IrideMiniPlayerNavigationSpacing +
                    IrideMiniPlayerHeight * playerDockFraction

                val playerBottomSheetState =
                    rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        initialAnchor = persistableAnchor(App.playerAnchorCache),
                        collapsedBound = (if (curtainMode) bottomDockInset else bottomInset) + when {
                            curtainMode -> FloatingBottomNavigationHeight +
                                (IrideMiniPlayerHeight + IrideMiniPlayerNavigationSpacing) * if (playerReady) 1f else 0f
                            !showRail -> MiniPlayerHeight + FloatingPillBottomSpacing
                            else -> MiniPlayerHeight
                        },
                        expandedBound = playerViewportHeight - playerTopPeek,
                        preventDismissDrag = curtainMode,
                        onAnchorPersist = { anchor ->
                            App.setPlayerAnchorCache(anchor)
                            lifecycleScope.launch(Dispatchers.IO) {
                                dataStore.edit { it[PlayerAnchorKey] = persistableAnchor(anchor) }
                            }
                        },
                    )

                val playerCoversSystemBars by remember(playerBottomSheetState) {
                    derivedStateOf { playerBottomSheetState.progress >= 0.95f }
                }
                val useDarkSystemBarAppearance = useDarkTheme ||
                    (showPlayerAndNavigation && playerCoversSystemBars) || isFullscreenStory
                LaunchedEffect(useDarkSystemBarAppearance, systemNavigationMode) {
                    setSystemBarAppearance(
                        useDarkSystemBarAppearance,
                        lightNavigationIcons = systemNavigationMode == com.metrolist.music.utils.SystemNavigationMode.ThreeButtons,
                    )
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(playerBottomSheetState, lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            lifecycleScope.launch(Dispatchers.IO) {
                                dataStore.edit {
                                    it[PlayerAnchorKey] = persistableAnchor(App.playerAnchorCache)
                                    it[LastSessionEndedAtKey] = System.currentTimeMillis()
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val curtainActive = curtainMode

                val irideBridgeState = remember { IrideBridgeState() }

                val playerAwareWindowInsets =
                    remember(bottomInset, bottomDockInset, showRail, isTopLevelRoute, curtainActive, playerBottomSheetState.isDismissed, isAccountSignIn) {
                        val bottom = when {
                            isAccountSignIn -> bottomInset
                            curtainActive -> playerBottomSheetState.collapsedBound + 6.dp
                            !showRail -> bottomInset + MiniPlayerHeight + FloatingPillBottomSpacing
                            !playerBottomSheetState.isDismissed -> bottomInset + MiniPlayerHeight
                            else -> bottomInset
                        }
                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                    }
                appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    },
                )

                val topAppBarScrollBehavior =
                    appBarScrollBehavior(
                        canScroll = {
                            !inSearchScreen &&
                                (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        },
                    )

                LaunchedEffect(navBackStackEntry) {
                    if ((currentRoute == Screens.Search.route || inSearchScreen) && playerBottomSheetState.progress > 0f) {
                        playerBottomSheetState.collapseSoft()
                    }
                    if (inSearchScreen) {
                        val searchQuery =
                            withContext(Dispatchers.IO) {
                                val rawQuery = navBackStackEntry?.arguments?.getString("query") ?: ""
                                try {
                                    URLDecoder.decode(rawQuery, "UTF-8")
                                } catch (e: IllegalArgumentException) {
                                    rawQuery
                                }
                            }
                        onQueryChange(
                            TextFieldValue(
                                searchQuery,
                                TextRange(searchQuery.length),
                            ),
                        )
                    } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        onQueryChange(TextFieldValue())
                    }

                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        if (navigationItems.fastAny { it.route == previousTab }) {
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    topAppBarScrollBehavior.state.resetHeightOffset()

                    navController.currentBackStackEntry?.destination?.route?.let {
                        setPreviousTab(it)
                    }
                }

                LaunchedEffect(playerConnection, curtainMode) {
                    val connection = playerConnection ?: return@LaunchedEffect
                    connection.mediaMetadata.collectLatest { metadata ->
                        val mediaId = metadata?.id
                        if (curtainMode && mediaId != null &&
                            playerBottomSheetState.isDismissed
                        ) {
                            playerBottomSheetState.collapseSoft()
                        } else if (!curtainMode && metadata == null) {
                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        }
                    }
                }

                val coroutineScope = rememberCoroutineScope()
                var sharedSong: SongItem? by remember {
                    mutableStateOf(null)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    val launchIntent = pendingIntent ?: intent
                    pendingIntent = null
                    val openedFromLauncher = launchIntent.action == Intent.ACTION_MAIN
                    handleRecognitionIntent(launchIntent, navController)
                    handleDeepLinkIntent(launchIntent, navController)
                    restoreLauncherIconSettings(navController, openedFromLauncher)
                }

                DisposableEffect(Unit) {
                    val listener =
                        Consumer<Intent> { intent ->
                            handleRecognitionIntent(intent, navController)
                            handleDeepLinkIntent(intent, navController)
                            if (intent.action == Intent.ACTION_MAIN) {
                                coroutineScope.launch { restoreLauncherIconSettings(navController, openedFromLauncher = true) }
                            }
                        }

                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val baseBg = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer

                val onNavItemClick: (Screens, Boolean) -> Unit =
                    remember(navController, composeNavigator, navigationItems, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                        navigate@ { screen: Screens, _: Boolean ->
                            if (!composeNavigator.isAttached) return@navigate
                            if (playerBottomSheetState.isExpanded) {
                                playerBottomSheetState.collapseSoft()
                            }
                            val activeRoot = composeNavigator.backStack.value.lastOrNull { entry ->
                                navigationItems.any { it.route == entry.destination.route }
                            }?.destination?.route
                            if (activeRoot == screen.route) {
                                navController.popBackStack(screen.route, inclusive = false)
                                val targetEntry = navController.currentBackStackEntry
                                when (screen) {
                                    Screens.Search -> {
                                        val count = targetEntry?.savedStateHandle?.get<Int>("scrollToTopCount") ?: 0
                                        targetEntry?.savedStateHandle?.set("scrollToTopCount", count + 1)
                                    }
                                    Screens.Library -> targetEntry?.savedStateHandle?.set("resetLibrary", true)
                                    else -> targetEntry?.savedStateHandle?.set("scrollToTop", true)
                                }
                            } else {
                                navController.navigate(screen.route) {
                                    // Save the root too: Home can own an album/artist stack.
                                    if (activeRoot != null) {
                                        popUpTo(activeRoot) {
                                            inclusive = true
                                            saveState = true
                                        }
                                    }
                                    launchSingleTop = true
                                    restoreState = !offlineMode
                                }
                            }
                            coroutineScope.launch { topAppBarScrollBehavior.state.resetHeightOffset() }
                        }
                    }

                val topNavBarController = remember(navigationItems, activeNavigationRoute, currentRoute, onNavItemClick, compactTopNavigationBar, accountImageUrl) {
                    TopNavBarController(
                        navigationItems = navigationItems,
                        currentRoute = activeNavigationRoute ?: currentRoute,
                        onItemClick = onNavItemClick,
                        compact = compactTopNavigationBar,
                        accountImageUrl = accountImageUrl,
                    )
                }
                val navigationBackdrop = rememberFrostBackdrop(
                    blurredScale = 0.5f,
                    stableBlur = true,
                )
                val songMenuState = LocalMenuState.current
                val songMenuBackdrop = rememberFrostBackdrop(
                    blurredScale = 0.5f,
                    rasterizeContent = true,
                    stableBlur = true,
                )
                val pageNavigationAppearance = remember(navBackStackEntry) {
                    PageNavigationAppearance(navBackStackEntry?.id)
                }
                val floatingPanelAppearance = rememberFloatingPanelAppearance(pageNavigationAppearance, navigationBackdrop)
                val pageBackgroundBackdrop = rememberFrostBackdrop(
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    captureOnly = true,
                )
                // Cache the small blur steps instead of allocating a native effect on each animation frame.
                val playerPageBlurEffects = remember(density.density, simplifiedPlayerOpening) {
                    if (!simplifiedPlayerOpening && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        List(21) { step ->
                            if (step == 0) null else {
                                val radius = with(density) { 5.dp.toPx() } * step / 20f
                                androidx.compose.ui.graphics.BlurEffect(
                                    radius, radius, androidx.compose.ui.graphics.TileMode.Clamp,
                                )
                            }
                        }
                    } else emptyList()
                }
                val dockEntrance = rememberDockEntrance(
                    visible = currentRoute != null && currentRoute != "onboarding" && showPlayerAndNavigation,
                    playerReady = playerReady,
                )
                val folioDragOverlay = remember { com.metrolist.music.ui.component.IrideFolioDragOverlayState() }
                val onboardingLaunchReveal = remember { com.metrolist.music.ui.screens.OnboardingLaunchReveal() }
                var artistTransitionTouchLocked by remember { mutableStateOf(false) }
                var artistTransitionBackLocked by remember { mutableStateOf(false) }

                CompositionLocalProvider(
                    com.metrolist.music.ui.screens.LocalSystemNavigationMode provides systemNavigationMode,
                    LocalFolioLowPowerMode provides lowPowerMode,
                    LocalHomeScrollSample provides homeScrollPerformance.sample,
                    com.metrolist.music.ui.screens.LocalOnboardingLaunchReveal provides onboardingLaunchReveal,
                    androidx.compose.foundation.LocalOverscrollFactory provides null,
                    com.metrolist.music.ui.component.LocalFolioDragOverlay provides folioDragOverlay,
                    LocalDatabase provides database,
                    LocalContentColor provides if (pureBlack) Color.White else contentColorFor(MaterialTheme.colorScheme.surface),
                    LocalPlayerConnection provides playerConnection,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalDownloadUtil provides downloadUtil,
                    LocalSyncUtils provides syncUtils,
                    LocalListenTogetherManager provides listenTogetherManager,
                    LocalTopNavBarController provides topNavBarController,
                    LocalScreenFrostBackground provides pageBackgroundBackdrop,
                    LocalPageNavigationAppearance provides pageNavigationAppearance,
                    LocalFloatingPanelAppearance provides floatingPanelAppearance,
                    LocalDockEntrance provides dockEntrance,
                ) {
                    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
                    val playerSafeBottom = safeDrawing.calculateBottomPadding()
                    val playerLayoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    val playerSafeWidth = (maxWidth - safeDrawing.calculateLeftPadding(playerLayoutDirection) -
                        safeDrawing.calculateRightPadding(playerLayoutDirection)).coerceAtLeast(0.dp)
                    val dockHorizontalInset = irideBottomDockHorizontalInset()
                    val floatingNavigationAlpha by remember(
                        playerBottomSheetState, legacyPlayer, irideBridgeState, playerSafeWidth,
                        playerSafeBottom, dockHorizontalInset, playerTopPeek,
                    ) {
                        derivedStateOf {
                            when {
                                playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed -> 1f
                                playerBottomSheetState.isExpanded || irideBridgeState.mp3FullscreenActive -> 0f
                                legacyPlayer -> irideBridgeState.miniPlayerAlpha
                                else -> {
                                    val progress = playerBottomSheetState.progress
                                    val dockFraction = 1f - iridePlayerExpansionPhase(progress)
                                    val panelWidth = (playerSafeWidth - dockHorizontalInset * 2 * dockFraction)
                                        .coerceAtLeast(0.dp)
                                    irideMp3NavigationAlpha(
                                        progress = progress,
                                        pillBottom = playerBottomSheetState.value - playerTopPeek * progress -
                                            (playerBottomSheetState.collapsedBound - IrideMiniPlayerHeight -
                                                FloatingBottomNavigationHeight).coerceAtLeast(0.dp) * dockFraction,
                                        panelWidth = panelWidth,
                                        panelHeight = playerBottomSheetState.expandedBound - playerTopPeek,
                                        bottomInset = playerSafeBottom,
                                        miniPlayerHeight = IrideMiniPlayerHeight,
                                    )
                                }
                            }
                        }
                    }
                    val dockNavigationHeight = bottomDockInset + FloatingBottomNavigationHeight
                    val dockClearance = dockNavigationHeight * floatingNavigationAlpha
                    val navigationOffset = if (curtainActive && legacyPlayer) dockNavigationHeight - dockClearance else 0.dp
                    val dockBottomSpacing = if (curtainActive && !legacyPlayer) {
                        iridePlayerDockBottomSpacing(bottomDockInset, playerBottomSheetState.progress)
                    } else bottomDockInset
                    val movingSheetHeight = playerBottomSheetState.value
                    val dockPanelHeight = if (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed) {
                        bottomDockInset + collapsedDockHeight
                    } else movingSheetHeight
                    val dockContentColor = floatingPanelAppearance.contentColor
                    val showBottomDock = showPlayerAndNavigation && !hideSearchDockForIme
                    val navAnimationsEnabled = !dockReducedMotion
                    val navEnterDuration = if (navAnimationsEnabled) IrideMotion.Short else 0
                    val navExitDuration = if (navAnimationsEnabled) 100 else 0
                    val onboardingDockEntryAlpha by animateFloatAsState(
                        targetValue = if (currentRoute == "onboarding") 0f else 1f,
                        animationSpec = tween(
                            durationMillis = navEnterDuration - navExitDuration,
                            delayMillis = navExitDuration,
                            easing = IrideMotion.EaseOutExpo,
                        ),
                        label = "onboardingDockEntry",
                    )
                    val floatingNavigationVisible = showBottomDock &&
                        floatingNavigationAlpha > 0f && onboardingDockEntryAlpha > 0f

                    // Capture the visible page, player and navigation before drawing any song menu.
                    Box(
                        Modifier.fillMaxSize()
                            .observeSongMenuAnchor(songMenuState)
                            .recordFrostBackdrop(
                                songMenuBackdrop,
                                enabled = songMenuState.isVisible && songMenuState.anchored,
                                trackScroll = true,
                            ),
                    ) {
                        // Blur the page itself so its rounded edges and every exposed area stay continuous.
                        Box(
                            Modifier.fillMaxSize()
                                .invalidateFrostOnChanges {
                                    playerBottomSheetState.progress
                                    folioDragOverlay.progress
                                }
                                .graphicsLayer {
                                    val playerProgress = if (curtainActive && showPlayerAndNavigation) {
                                        iridePlayerExpansionPhase(playerBottomSheetState.progress)
                                    } else 0f
                                    val progress = maxOf(playerProgress, folioDragOverlay.progress)
                                    renderEffect = if (simplifiedPlayerOpening) null else {
                                        playerPageBlurEffects.getOrNull((progress * 20f).toInt())
                                    }
                                    alpha = 1f - 0.14f * progress
                                }
                                .recordFrostBackdrop(
                                    navigationBackdrop,
                                    enabled = (navigationBackdrop?.recordingRequests ?: 0) > 0,
                                    trackScroll = true,
                                )
                        ) {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                // Folio pages own their transparent title and controls.
                                topBar = {},
                                bottomBar = {
                                    if (!curtainMode && showBottomDock && !playerBottomSheetState.isDismissed) {
                                        BottomSheetPlayer(
                                            minimalPlayer = !legacyPlayer,
                                            state = playerBottomSheetState,
                                            navController = navController,
                                            pureBlack = pureBlack,
                                            showPeekContent = showRail,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize(),
                            ) {
                                Row(Modifier.fillMaxSize()) {
                                    val onRailSearchLongClick: () -> Unit =
                                        remember(navController) {
                                            {
                                                navController.navigate("recognition") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }

                                    if (showRail && showPlayerAndNavigation) {
                                        AppNavigationRail(
                                            navigationItems = navigationBarItems,
                                            currentRoute = activeNavigationRoute ?: currentRoute,
                                            onItemClick = onNavItemClick,
                                            pureBlack = pureBlack,
                                            onSearchLongClick = onRailSearchLongClick,
                                            accountImageUrl = accountImageUrl,
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .weight(1f),
                                    ) {
                                        Box(
                                            Modifier.fillMaxSize()
                                                // A completed predictive-back pop can leave this retained
                                                // capture displaying its pre-gesture frame until scroll invalidates it.
                                                .invalidateFrostOnChanges { navBackStackEntry?.id }
                                                .recordFrostBackdrop(pageBackgroundBackdrop)
                                                .background(Color.Black),
                                        )

                                        fun topLevelIndex(route: String?) = navigationItems.indexOfFirst { it.route == route }
                                        val topLevelFadeDuration = if (navAnimationsEnabled) 210 else 0
                                        val tabOffset = with(density) { 18.dp.roundToPx() } *
                                            if (playerLayoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) -1 else 1
                                        val navForwardOffset = with(density) { 40.dp.roundToPx() }
                                        val lightweightDetailEnterEasing = remember { CubicBezierEasing(0.33f, 0f, 0.25f, 1f) }
                                        val lightweightDetailExitEasing = remember { CubicBezierEasing(0.34f, 0f, 0.46f, 1f) }

                                        IrideArtistNavigationTransitions(
                                            navController,
                                            onTransitionLockChanged = { touchLocked, backLocked ->
                                                artistTransitionTouchLocked = touchLocked
                                                artistTransitionBackLocked = backLocked
                                            },
                                        ) {
                                            val portraitNavigation = LocalArtistPortraitNavigation.current
                                            val collectionNavigation = LocalCollectionExpansionNavigation.current
                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.hasCollectionTransition(): Boolean =
                                                collectionNavigation?.isPair(initialState, targetState) == true

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.hasArtworkTransition(): Boolean =
                                                portraitNavigation?.isPair(initialState, targetState) == true ||
                                                    hasCollectionTransition()

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.isDetailTransition(): Boolean =
                                                navAnimationsEnabled &&
                                                    initialState.destination.route != "onboarding" &&
                                                    targetState.destination.route != "onboarding" &&
                                                    (initialState.isIrideArtworkDetailPage() || targetState.isIrideArtworkDetailPage())

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.isLibrarySectionTransition(): Boolean =
                                                navAnimationsEnabled &&
                                                    initialState.destination.route != "onboarding" &&
                                                    targetState.destination.route != "onboarding" &&
                                                    (initialState.isIrideLibrarySectionPage() || targetState.isIrideLibrarySectionPage())

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.isSettingsTransition(): Boolean =
                                                initialState.destination.route.isSettingsRoute() ||
                                                    targetState.destination.route.isSettingsRoute()

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.pageEnter(pop: Boolean): EnterTransition {
                                                val outgoing = initialState
                                                val incoming = targetState
                                                if (isSettingsTransition()) {
                                                    if (!navAnimationsEnabled) return EnterTransition.None
                                                    return settingsPageEnter(
                                                        showMosaic = incoming.destination.route == Screens.Account.route &&
                                                            outgoing.destination.route.isSettingsTileRoute(),
                                                    )
                                                }
                                                if (hasArtworkTransition()) {
                                                    if (hasCollectionTransition() && pop) {
                                                        val spec = IrideExpansionMotion.flightSpec<Float>(opening = false)
                                                        return scaleIn(animationSpec = spec, initialScale = 0.92f) +
                                                            fadeIn(animationSpec = spec, initialAlpha = 0.45f)
                                                    }
                                                    return EnterTransition.None
                                                }

                                                val currentRouteIndex = topLevelIndex(incoming.destination.route)
                                                val previousRouteIndex = topLevelIndex(outgoing.destination.route)
                                                if (currentRouteIndex != -1 && previousRouteIndex != -1) {
                                                    val fade = fadeIn(tween(topLevelFadeDuration, easing = IrideMotion.EaseOutQuart))
                                                    if (!navAnimationsEnabled || currentRouteIndex == previousRouteIndex ||
                                                        navigationItems[currentRouteIndex] !in navigationBarItems ||
                                                        navigationItems[previousRouteIndex] !in navigationBarItems
                                                    ) return fade
                                                    val direction = currentRouteIndex.compareTo(previousRouteIndex)
                                                    return fade + slideInHorizontally(
                                                        tween(topLevelFadeDuration, easing = IrideMotion.EaseOutQuart),
                                                    ) { direction * tabOffset }
                                                }
                                                val librarySectionTransition = isLibrarySectionTransition()
                                                val crossfade = isDetailTransition() || librarySectionTransition
                                                val simpleSearch = usesSimpleSearchSectionMotion(initialState, targetState)
                                                val duration = if (crossfade) 225 else navEnterDuration - navExitDuration
                                                val delay = if (crossfade) 0 else navExitDuration
                                                val easing = when {
                                                    crossfade && simplifiedDetailOpening -> lightweightDetailEnterEasing
                                                    crossfade -> IrideExpansionMotion.OpeningEasing
                                                    else -> IrideMotion.EaseOutExpo
                                                }
                                                val fade = fadeIn(tween(duration, delayMillis = delay, easing = easing))
                                                if (!navAnimationsEnabled ||
                                                    incoming.destination.route == "onboarding" ||
                                                    outgoing.destination.route == "onboarding" ||
                                                    (crossfade && ((!simplifiedDetailOpening && !simpleSearch) || librarySectionTransition))
                                                ) return fade

                                                val offset = if (simpleSearch) {
                                                    if (pop) -navForwardOffset else navForwardOffset
                                                } else if (pop) {
                                                    if (previousRouteIndex != -1 && previousRouteIndex < currentRouteIndex) {
                                                        navForwardOffset
                                                    } else {
                                                        -navForwardOffset
                                                    }
                                                } else if (currentRouteIndex == -1 || currentRouteIndex > previousRouteIndex) {
                                                    navForwardOffset
                                                } else {
                                                    -navForwardOffset
                                                }
                                                return fade + slideInHorizontally(
                                                    tween(
                                                        duration,
                                                        delayMillis = delay,
                                                        easing = easing,
                                                    ),
                                                ) { offset }
                                            }

                                            fun AnimatedContentTransitionScope<NavBackStackEntry>.pageExit(pop: Boolean): ExitTransition {
                                                val outgoing = initialState
                                                val incoming = targetState
                                                if (isSettingsTransition()) {
                                                    if (!navAnimationsEnabled) return ExitTransition.None
                                                    return settingsPageExit(
                                                        keepMosaic = outgoing.destination.route == Screens.Account.route &&
                                                            incoming.destination.route.isSettingsTileRoute(),
                                                    )
                                                }
                                                if (hasArtworkTransition()) {
                                                    if (hasCollectionTransition() && !pop) {
                                                        val spec = IrideExpansionMotion.flightSpec<Float>(opening = true)
                                                        return scaleOut(animationSpec = spec, targetScale = 0.92f) +
                                                            fadeOut(animationSpec = spec, targetAlpha = 0.45f)
                                                    }
                                                    return ExitTransition.None
                                                }

                                                val currentRouteIndex = topLevelIndex(outgoing.destination.route)
                                                val targetRouteIndex = topLevelIndex(incoming.destination.route)
                                                if (currentRouteIndex != -1 && targetRouteIndex != -1) {
                                                    val fade = fadeOut(tween(topLevelFadeDuration, easing = IrideMotion.EaseOutQuart))
                                                    if (!navAnimationsEnabled || targetRouteIndex == currentRouteIndex ||
                                                        navigationItems[targetRouteIndex] !in navigationBarItems ||
                                                        navigationItems[currentRouteIndex] !in navigationBarItems
                                                    ) return fade
                                                    val direction = targetRouteIndex.compareTo(currentRouteIndex)
                                                    return fade + slideOutHorizontally(
                                                        tween(topLevelFadeDuration, easing = IrideMotion.EaseOutQuart),
                                                    ) { -direction * tabOffset }
                                                }
                                                val librarySectionTransition = isLibrarySectionTransition()
                                                val crossfade = isDetailTransition() || librarySectionTransition
                                                val simpleSearch = usesSimpleSearchSectionMotion(initialState, targetState)
                                                val duration = if (crossfade) 190 else navExitDuration
                                                val easing = when {
                                                    crossfade && simplifiedDetailOpening -> lightweightDetailExitEasing
                                                    crossfade -> IrideExpansionMotion.ClosingEasing
                                                    else -> IrideMotion.EaseOutQuart
                                                }
                                                val fade = fadeOut(tween(duration, easing = easing))
                                                if (!navAnimationsEnabled ||
                                                    outgoing.destination.route == "onboarding" ||
                                                    incoming.destination.route == "onboarding" ||
                                                    (crossfade && ((!simplifiedDetailOpening && !simpleSearch) || librarySectionTransition))
                                                ) return fade

                                                val offset = if (simpleSearch) {
                                                    if (pop) navForwardOffset else -navForwardOffset
                                                } else if (pop) {
                                                    if (currentRouteIndex != -1 && currentRouteIndex < targetRouteIndex) {
                                                        -navForwardOffset
                                                    } else {
                                                        navForwardOffset
                                                    }
                                                } else if (targetRouteIndex == -1 || targetRouteIndex > currentRouteIndex) {
                                                    -navForwardOffset
                                                } else {
                                                    navForwardOffset
                                                }
                                                return fade + slideOutHorizontally(
                                                    tween(duration, easing = easing),
                                                ) { offset }
                                            }
                                            NavHost(
                                                navController = navController,
                                                startDestination =
                                                    if (!onboardingCompleted) {
                                                        "onboarding"
                                                    } else if (initiallyOffline) {
                                                        Screens.Library.route
                                                    } else {
                                                        when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                                            NavigationTab.HOME -> Screens.Home
                                                            NavigationTab.LIBRARY -> Screens.Library
                                                            else -> Screens.Home
                                                        }.route
                                                    },
                                                enterTransition = { pageEnter(pop = false) },
                                                exitTransition = { pageExit(pop = false) },
                                                popEnterTransition = { pageEnter(pop = true) },
                                                popExitTransition = { pageExit(pop = true) },
                                                modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                            ) {
                                                NavigationBuilder(
                                                    navController = navController,
                                                    scrollBehavior = topAppBarScrollBehavior,
                                                    activity = this@MainActivity,
                                                    snackbarHostState = snackbarHostState,
                                                    libraryFilter = libraryFilter,
                                                    homeViewModel = homeViewModel,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (simplifiedDock && curtainActive && showBottomDock) {
                                Box(
                                    Modifier.fillMaxSize()
                                        .graphicsLayer {
                                            alpha = iridePlayerExpansionPhase(playerBottomSheetState.progress)
                                        }
                                        .background(Color.Black),
                                )
                            }
                        }

                        // One surface contains the player row, divider and all navigation tabs.
                        if (curtainActive && showBottomDock) {
                            FrostedPlayerNavigationBackdrop(
                                collapsedHeight = bottomDockInset + collapsedDockHeight,
                                panelHeight = dockPanelHeight,
                                expansion = playerBottomSheetState.progress,
                                dividerAlpha = floatingNavigationAlpha * playerDockFraction,
                                playerVisibility = playerDockFraction,
                                backdrop = navigationBackdrop,
                                contentColor = dockContentColor,
                                backgroundColor = floatingPanelAppearance.backgroundColor,
                                surfaceAlpha = floatingPanelAppearance.surfaceAlpha,
                                navigationOffset = navigationOffset,
                                minimalPlayer = !legacyPlayer,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .dockEntry(dockEntrance.navigation, 0f)
                                    .graphicsLayer { alpha = onboardingDockEntryAlpha },
                            )
                        }


                        if (curtainActive && showBottomDock) {
                            if (legacyPlayer && playerBottomSheetState.progress > 0f && !irideBridgeState.mp3FullscreenActive) {
                                val closePlayerDescription = stringResource(R.string.mp3_close)
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(playerTopPeek)
                                        .semantics { contentDescription = closePlayerDescription }
                                        .draggable(
                                            state = playerBottomSheetState,
                                            orientation = Orientation.Vertical,
                                            onDragStopped = { velocity -> playerBottomSheetState.performFling(-velocity, null) },
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = playerBottomSheetState::collapseSoft,
                                        ),
                                ) {}
                            }
                            if (playerDockFraction > 0f) {
                                BottomSheetPlayer(
                                    minimalPlayer = !legacyPlayer,
                                    state = playerBottomSheetState,
                                    navController = navController,
                                    pureBlack = pureBlack,
                                    showPeekContent = showRail,
                                    bridgeState = irideBridgeState,
                                    expandedTopInset = playerTopPeek,
                                    dockNavigationClearance = if (legacyPlayer) dockNavigationHeight - navigationOffset else dockClearance,
                                    dockNavigationAlpha = floatingNavigationAlpha,
                                    modifier = Modifier.graphicsLayer { alpha = playerDockFraction },
                                )
                            }
                            if (legacyPlayer && !irideBridgeState.mp3FullscreenActive) {
                                IrideMp3PlayerHandle(
                                    state = playerBottomSheetState,
                                    screenHeight = playerScreenHeight + (playerBottomSheetState.value - movingSheetHeight),
                                    isExpandable = playbackMetadata != null,
                                    contentColor = floatingPanelAppearance.contentColor,
                                    handleAlpha = ((playerBottomSheetState.progress - 0.65f) / 0.3f).coerceIn(0f, 1f),
                                )
                            }
                        }

                        // Navigation stays above the collapsed player's touch layer; menus stay above both.
                        if (currentRoute != "onboarding") {
                            FloatingBottomNavigation(
                                navigationItems = navigationBarItems,
                                currentRoute = activeNavigationRoute ?: currentRoute,
                                onItemClick = onNavItemClick,
                                contentColor = dockContentColor,
                                visible = floatingNavigationVisible,
                                expansionProgress = playerBottomSheetState.progress,
                                dockBottomSpacing = dockBottomSpacing,
                                dockSurfaceHeight = maxOf(collapsedDockHeight, dockPanelHeight - dockBottomSpacing),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = dockBottomSpacing)
                                    .height(FloatingBottomNavigationHeight)
                                    .graphicsLayer {
                                        alpha = floatingNavigationAlpha * onboardingDockEntryAlpha
                                        translationY = navigationOffset.toPx()
                                    },
                            )
                        }
                    }

                    val playerFooterHeight = if (playerBottomSheetState.isDismissed) {
                        bottomInset
                    } else playerBottomSheetState.collapsedBound
                    val songMenuFooterHeight = if (floatingNavigationVisible) {
                        maxOf(
                            playerFooterHeight,
                            bottomDockInset + FloatingBottomNavigationHeight,
                        )
                    } else playerFooterHeight
                    CompositionLocalProvider(
                        LocalScreenFrostBackdrop provides songMenuBackdrop,
                        LocalSongMenuFooterHeight provides songMenuFooterHeight,
                    ) {
                        BottomSheetMenu(
                            state = LocalMenuState.current,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }

                    BottomSheetPage(
                        state = LocalBottomSheetPageState.current,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    sharedSong?.let { song ->
                        playerConnection?.let {
                            IrideFolioDialog(onDismissRequest = { sharedSong = null }) {

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        YouTubeSongMenu(
                                            song = song,
                                            navController = navController,
                                            onDismiss = { sharedSong = null },
                                        )
                                    }

                            }
                        }
                    }

                    DebugBubble()
                    if (artistTransitionTouchLocked) {
                        if (artistTransitionBackLocked) {
                            androidx.activity.compose.BackHandler { }
                        }
                        Box(
                            Modifier.fillMaxSize().pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent().changes.forEach { it.consume() }
                                    }
                                }
                            },
                        )
                    }
                    if (systemNavigationMode == com.metrolist.music.utils.SystemNavigationMode.ThreeButtons) {
                        val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(navigationBarHeight + 32.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.5f to Color.Black.copy(alpha = 0.82f),
                                        1f to Color.Black,
                                    ),
                                ),
                        )
                    }

                        if (currentRoute != "onboarding" && !isFullscreenStory) {
                            IrideFolioToastHost(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = bottomDockInset + collapsedDockHeight + 16.dp),
                            )
                        }
                        com.metrolist.music.ui.screens.OnboardingLaunchOverlay(onboardingLaunchReveal, currentRoute)
                }
            }
            com.metrolist.music.ui.screens.DeviceExperienceGate(systemNavigationMode, homeScrollPerformance.showNotice)
        }
    }

    private suspend fun restoreLauncherIconSettings(
        navController: NavHostController,
        openedFromLauncher: Boolean,
    ) {
        try {
            val pendingIcon = dataStore.data.first()[LauncherIconReturnKey] ?: return
            val currentRoute = navController.currentBackStackEntryFlow.first().destination.route
            val alreadyShowingInterface = currentRoute == INTERFACE_SETTINGS_ROUTE
            if (!alreadyShowingInterface && (!openedFromLauncher || currentRoute == "onboarding")) return

            val icon = LauncherIcon.fromSavedName(pendingIcon)
            if (!alreadyShowingInterface && icon != null && IconUtils.isActive(this, icon)) {
                navController.navigate("settings") { launchSingleTop = true }
                navController.navigate(INTERFACE_SETTINGS_ROUTE)
            }
            dataStore.edit { preferences ->
                if (preferences[LauncherIconReturnKey] == pendingIcon) {
                    preferences.remove(LauncherIconReturnKey)
                }
            }
        } catch (error: IOException) {
            Timber.w(error, "Could not restore appearance settings after changing the launcher icon")
        }
    }

    /**
     * Handles the ACTION_RECOGNITION intent sent from the Music Recognizer Widget.
     * Always navigates to the recognition screen to show the result.
     */
    private fun handleRecognitionIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (OfflineNetwork.enabled.value || intent.action != ACTION_RECOGNITION) return
        val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START_RECOGNITION, false)
        intent.action = null
        intent.removeExtra(EXTRA_AUTO_START_RECOGNITION)
        navController.navigate(if (autoStart) "recognition?autoStart=true" else "recognition") {
            launchSingleTop = true
        }
    }

    private fun handleDeepLinkIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (OfflineNetwork.enabled.value) return
        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        intent.data = null
        intent.removeExtra(Intent.EXTRA_TEXT)
        val coroutineScope = lifecycle.coroutineScope

        val listenCode =
            uri.getQueryParameter("code")
                ?: uri.getQueryParameter("room")
                ?: uri.pathSegments.getOrNull(1)
        val isListenLink = uri.pathSegments.firstOrNull() == "listen" || uri.host?.equals("listen", ignoreCase = true) == true
        if (!listenCode.isNullOrBlank() && isListenLink) {
            val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
            listenTogetherManager.joinRoom(listenCode, username)
            return
        }

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> {
                uri.getQueryParameter("list")?.let { playlistId ->
                    if (playlistId.startsWith("OLAK5uy_")) {
                        coroutineScope.launch(Dispatchers.IO) {
                            YouTube
                                .albumSongs(playlistId)
                                .onSuccess { songs ->
                                    songs.firstOrNull()?.album?.id?.let { browseId ->
                                        withContext(Dispatchers.Main) {
                                            navController.navigate("album/$browseId")
                                        }
                                    }
                                }.onFailure { reportException(it) }
                        }
                    } else {
                        navController.navigate("online_playlist/$playlistId")
                    }
                }
            }

            "browse" -> {
                uri.lastPathSegment?.let { browseId ->
                    navController.navigate("album/$browseId")
                }
            }

            "channel", "c" -> {
                uri.lastPathSegment?.let { artistId ->
                    navController.navigate("artist/$artistId")
                }
            }

            "search" -> {
                uri.getQueryParameter("q")?.let {
                    navController.navigate("search/${URLEncoder.encode(it, "UTF-8")}")
                }
            }

            else -> {
                val videoId =
                    when {
                        path == "watch" -> uri.getQueryParameter("v")
                        uri.host == "youtu.be" -> uri.pathSegments.firstOrNull()
                        else -> null
                    }

                val playlistId = uri.getQueryParameter("list")

                if (videoId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(listOf(videoId), playlistId)
                            .onSuccess { queue ->
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                                            queue.firstOrNull()?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                } else if (playlistId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(null, playlistId)
                            .onSuccess { queue ->
                                val firstItem = queue.firstOrNull()
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                                            firstItem?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                }
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean, lightNavigationIcons: Boolean = false) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !lightNavigationIcons && !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection = compositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalListenTogetherManager = staticCompositionLocalOf<com.metrolist.music.listentogether.ListenTogetherManager?> { null }
val LocalIsPlayerExpanded = compositionLocalOf { false }

data class TopNavBarController(
    val navigationItems: List<Screens>,
    val currentRoute: String?,
    val onItemClick: (Screens, Boolean) -> Unit,
    val compact: Boolean = false,
    val accountImageUrl: String? = null,
)
val LocalTopNavBarController = compositionLocalOf<TopNavBarController?> { null }
