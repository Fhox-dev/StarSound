/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.music.ui.screens

import com.metrolist.music.navigation.AppRoutes
import android.app.Activity
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.util.Locale
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import com.metrolist.music.ui.component.LocalAnimatedVisibilityScope
import com.metrolist.music.ui.component.CollectionExpansionPage
import com.metrolist.music.ui.component.LocalDetailMotion
import com.metrolist.music.ui.component.isIrideArtworkDetailPage
import com.metrolist.music.ui.component.isIrideLibrarySectionPage
import com.metrolist.music.ui.component.rememberDetailMotion
import com.metrolist.music.ui.component.LocalCollectionSourceEntry
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.navArgument
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.PureBlackKey
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.ui.component.IrideArtistPageSurface
import com.metrolist.music.ui.screens.artist.ArtistAlbumsScreen
import com.metrolist.music.ui.screens.artist.ArtistDiscographyScreen
import com.metrolist.music.ui.screens.artist.ArtistGameScreen
import com.metrolist.music.ui.screens.artist.ArtistItemsScreen
import com.metrolist.music.ui.screens.artist.ArtistScreen
import com.metrolist.music.ui.screens.artist.ArtistSongsScreen
import com.metrolist.music.ui.screens.equalizer.EqEditorScreen
import com.metrolist.music.ui.screens.library.LibraryCategory
import com.metrolist.music.ui.screens.library.LibraryScreen
import com.metrolist.music.ui.screens.playlist.AutoPlaylistScreen
import com.metrolist.music.ui.screens.playlist.DailyChartScreen
import com.metrolist.music.ui.screens.playlist.DailyChartsWorldScreen
import com.metrolist.music.ui.screens.playlist.LocalPlaylistScreen
import com.metrolist.music.ui.screens.playlist.OnlinePlaylistScreen
import com.metrolist.music.ui.screens.playlist.TopPlaylistScreen
import com.metrolist.music.ui.screens.podcast.OnlinePodcastScreen
import com.metrolist.music.ui.screens.recognition.RecognitionHistoryScreen
import com.metrolist.music.ui.screens.recognition.RecognitionScreen
import com.metrolist.music.ui.screens.search.OnlineSearchResult
import com.metrolist.music.ui.screens.search.SearchScreen
import com.metrolist.music.ui.screens.search.RockModuleScreen
import com.metrolist.music.ui.screens.settings.AboutScreen
import com.metrolist.music.ui.screens.settings.AiSettings
import com.metrolist.music.ui.screens.settings.AndroidAutoSettings
import com.metrolist.music.ui.screens.settings.BackupAndRestore
import com.metrolist.music.ui.screens.settings.ContentSettings
import com.metrolist.music.ui.screens.settings.DesignTestScreen
import com.metrolist.music.ui.screens.settings.DarkMode
import com.metrolist.music.ui.theme.ForceDarkTheme
import com.metrolist.music.ui.screens.settings.DiscordLoginScreen
import com.metrolist.music.ui.screens.settings.InterfaceSettings
import com.metrolist.music.ui.screens.settings.INTERFACE_SETTINGS_ROUTE
import com.metrolist.music.ui.screens.settings.VISUAL_PERFORMANCE_SETTINGS_ROUTE
import com.metrolist.music.ui.screens.settings.VisualPerformanceSettings
import com.metrolist.music.ui.screens.settings.PlayerSettings
import com.metrolist.music.ui.screens.settings.MyAccountScreen
import com.metrolist.music.ui.screens.settings.NotesScreen
import com.metrolist.music.ui.screens.settings.PrivacySettings
import com.metrolist.music.ui.screens.settings.RomanizationSettings
import com.metrolist.music.ui.screens.settings.SettingsScreen
import com.metrolist.music.ui.screens.settings.TileNavigationPanel
import com.metrolist.music.ui.screens.settings.isSettingsRoute
import com.metrolist.music.ui.screens.settings.ProfilePhotoScreen
import com.metrolist.music.ui.screens.settings.StorageSettings
import com.metrolist.music.ui.screens.settings.UpdaterScreen
import com.metrolist.music.ui.screens.SpotifyImportScreen
import com.metrolist.music.ui.screens.settings.integrations.DiscordSettings
import com.metrolist.music.ui.screens.settings.integrations.IntegrationScreen
import com.metrolist.music.ui.screens.settings.integrations.LastFMSettings
import com.metrolist.music.ui.screens.settings.integrations.ListenTogetherSettings
import com.metrolist.music.ui.screens.wrapped.WrappedScreen
import com.metrolist.music.ui.screens.GenresScreen
import com.metrolist.music.ui.screens.IrideScreen
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.delay
import com.metrolist.music.viewmodels.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.NavigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState,
    libraryFilter: MutableState<Boolean>,
    homeViewModel: HomeViewModel,
) {
    portraitComposable(AppRoutes.Onboarding) {
        OnboardingScreen(navController = navController, homeViewModel = homeViewModel)
    }

    portraitComposable(Screens.ListenTogether.route) {
        ListenTogetherScreen(navController, showTopBar = false)
    }

    portraitComposable(route = AppRoutes.ListenTogetherFromTopbar) {
        ListenTogetherScreen(navController, showTopBar = true)
    }

    portraitComposable(AppRoutes.History) { HistoryScreen(navController) }
    // Redirect restored navigation state from the retired News tab.
    portraitComposable(AppRoutes.NewReleases) {
        LaunchedEffect(Unit) {
            navController.navigate(Screens.Home.route) {
                popUpTo(AppRoutes.NewReleases) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    portraitComposable(AppRoutes.AllCharts) { com.metrolist.music.ui.screens.playlist.AllChartsScreen(navController) }
    portraitComposable(AppRoutes.Stats) { StatsScreen(navController) }
    dialog(
        route = AppRoutes.Reverie,
        arguments = listOf(navArgument("month") { type = NavType.StringType }),
        dialogProperties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
        ),
    ) { entry ->
        val month = entry.arguments?.getString("month")?.let { value ->
            runCatching { java.time.YearMonth.parse(value) }.getOrNull()
        }
        if (month != null) {
            ReverieScreen(navController, month)
        } else {
            LaunchedEffect(Unit) { navController.navigateUp() }
        }
    }
    portraitComposable(AppRoutes.Notes) { NotesScreen(navController) }
    portraitComposable(AppRoutes.Iride) {
        var readyToAnimate by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { delay(320); readyToAnimate = true }
        IrideScreen(navController, readyToAnimate = readyToAnimate)
    }
    portraitComposable(
        route = AppRoutes.VideoPlayer,
        arguments = listOf(
            navArgument("videoId") { type = NavType.StringType },
            navArgument("title") { type = NavType.StringType; nullable = true },
        )
    ) {
        VideoPlayerScreen(
            navController = navController,
            videoId = it.arguments?.getString("videoId").orEmpty(),
            initialTitle = it.arguments?.getString("title"),
        )
    }
    portraitComposable(AppRoutes.MoodAndGenres) { MoodAndGenresScreen(navController) }
    portraitComposable(AppRoutes.Genres) { GenresScreen(navController = navController) }
    portraitComposable(AppRoutes.RockModule) { RockModuleScreen(navController = navController) }
    portraitComposable(AppRoutes.AccountProfile) { AccountScreen(navController) }

    portraitComposable(
        route = AppRoutes.Browse,
        arguments = listOf(navArgument("browseId") { type = NavType.StringType })
    ) {
        BrowseScreen(
            navController,
            it.arguments?.getString("browseId")
        )
    }

    portraitComposable(
        route = AppRoutes.SearchQuery,
        arguments = listOf(navArgument("query") { type = NavType.StringType }),
    ) { backStackEntry ->
        OnlineSearchResult(
            navController = navController,
            savedStateHandle = backStackEntry.savedStateHandle
        )
    }

    portraitComposable(
        route = AppRoutes.AlbumDetailOffline,
        arguments = listOf(
            navArgument("albumId") { type = NavType.StringType },
            navArgument("offline") { type = NavType.BoolType; defaultValue = false },
        )
    ) { backStackEntry ->
        AlbumScreen(navController, isOffline = backStackEntry.arguments?.getBoolean("offline") == true)
    }

    portraitComposable(
        route = AppRoutes.ArtistDetail,
        arguments = listOf(
            navArgument("artistId") { type = NavType.StringType },
            navArgument("isPodcastChannel") { type = NavType.BoolType; defaultValue = false },
            navArgument("portraitSource") { type = NavType.StringType; nullable = true; defaultValue = null },
        )
    ) {
        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
            ArtistScreen(navController, portraitSourceKey = it.arguments?.getString("portraitSource"))
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistSongs,
        arguments = listOf(navArgument("artistId") { type = NavType.StringType })
    ) { entry ->
        IrideArtistPageSurface(requireNotNull(entry.arguments?.getString("artistId"))) {
            ArtistSongsScreen(navController)
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistGame,
        arguments = listOf(navArgument("artistId") { type = NavType.StringType })
    ) { entry ->
        IrideArtistPageSurface(requireNotNull(entry.arguments?.getString("artistId"))) {
            ArtistGameScreen(navController)
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistAlbums,
        arguments = listOf(navArgument("artistId") { type = NavType.StringType })
    ) { entry ->
        IrideArtistPageSurface(requireNotNull(entry.arguments?.getString("artistId"))) {
            ArtistAlbumsScreen(navController, scrollBehavior)
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistDiscography,
        arguments = listOf(navArgument("artistId") { type = NavType.StringType })
    ) { entry ->
        IrideArtistPageSurface(requireNotNull(entry.arguments?.getString("artistId"))) {
            ArtistDiscographyScreen(navController)
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistItems,
        arguments = listOf(
            navArgument("artistId") { type = NavType.StringType },
            navArgument("browseId") { type = NavType.StringType; nullable = true },
            navArgument("params") { type = NavType.StringType; nullable = true }
        )
    ) { entry ->
        IrideArtistPageSurface(requireNotNull(entry.arguments?.getString("artistId"))) {
            ArtistItemsScreen(navController)
        }
    }

    portraitComposable(
        route = AppRoutes.ArtistMix,
        arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
    ) { entry ->
        com.metrolist.music.ui.screens.playlist.ArtistMixScreen(
            navController, entry.arguments?.getString("playlistId").orEmpty(),
        )
    }

    portraitComposable(AppRoutes.DailyCharts) {
        DailyChartsWorldScreen(navController)
    }

    portraitComposable(
        route = AppRoutes.NewReleasesChart,
        arguments = listOf(navArgument("market") { type = NavType.StringType }),
    ) {
        DailyChartScreen(navController, englishTitle = true)
    }

    portraitComposable(
        route = AppRoutes.DailyChart,
        arguments = listOf(navArgument("market") { type = NavType.StringType }),
    ) {
        DailyChartScreen(navController)
    }

    portraitComposable(
        route = AppRoutes.OnlinePlaylist,
        arguments = listOf(
            navArgument("playlistId") { type = NavType.StringType },
            navArgument("offline") { type = NavType.BoolType; defaultValue = false },
        )
    ) { backStackEntry ->
        OnlinePlaylistScreen(navController, isOffline = backStackEntry.arguments?.getBoolean("offline") == true)
    }

    portraitComposable(
        route = AppRoutes.OnlinePodcast,
        arguments = listOf(navArgument("podcastId") { type = NavType.StringType })
    ) {
        OnlinePodcastScreen(navController, scrollBehavior)
    }

    portraitComposable(
        route = AppRoutes.LocalPlaylist,
        arguments = listOf(
            navArgument("playlistId") { type = NavType.StringType },
            navArgument("offline") { type = NavType.BoolType; defaultValue = false },
        )
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getString("playlistId").orEmpty()
        val offline = backStackEntry.arguments?.getBoolean("offline") == true
        // Keep the entry that owns the artwork and reopen the playlist's live source.
        when (GeneratedPlaylist.fromId(id)) {
            GeneratedPlaylist.DISCOVER_WEEKLY,
            GeneratedPlaylist.WEEKLY_MOST,
            GeneratedPlaylist.MONTHLY_MOST ->
                LaunchedEffect(id) { navController.navigateUp() }
            GeneratedPlaylist.GENRE_DISCOVERY -> when {
                !GeneratedPlaylist.GENRE_DISCOVERY_ENABLED -> LaunchedEffect(id) { navController.navigateUp() }
                offline -> LocalPlaylistScreen(navController, isOffline = true)
                else -> com.metrolist.music.ui.screens.playlist.RapDiscoveryScreen(navController, id)
            }
            GeneratedPlaylist.WELCOME -> com.metrolist.music.ui.screens.playlist.WelcomePlaylistScreen(navController, id)
            GeneratedPlaylist.CHART -> DailyChartScreen(navController, englishTitle = true)
            GeneratedPlaylist.MY_TOP -> TopPlaylistScreen(navController)
            GeneratedPlaylist.ARTIST_RADIO, GeneratedPlaylist.ARTIST_TOP_TRACKS ->
                if (offline) LocalPlaylistScreen(navController, isOffline = true)
                else com.metrolist.music.ui.screens.playlist.ArtistMixScreen(navController, id)
            else -> LocalPlaylistScreen(navController, isOffline = offline)
        }
    }

    portraitComposable(
        route = AppRoutes.AutoPlaylist,
        arguments = listOf(
            navArgument("playlist") { type = NavType.StringType },
            navArgument("offline") { type = NavType.BoolType; defaultValue = false },
        )
    ) { backStackEntry ->
        AutoPlaylistScreen(navController, isOffline = backStackEntry.arguments?.getBoolean("offline") == true)
    }

    portraitComposable(
        route = AppRoutes.CachePlaylist,
        arguments = listOf(navArgument("playlist") { type = NavType.StringType })
    ) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.CACHE, initialCache = true)
    }

    portraitComposable(
        route = AppRoutes.TopPlaylist,
        arguments = listOf(navArgument("top") { type = NavType.StringType })
    ) {
        TopPlaylistScreen(navController)
    }

    portraitComposable(
        route = AppRoutes.YouTubeBrowse,
        arguments = listOf(
            navArgument("browseId") { type = NavType.StringType; nullable = true },
            navArgument("params") { type = NavType.StringType; nullable = true }
        )
    ) {
        YouTubeBrowseScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsProfilePhoto) {
        ProfilePhotoScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsMyAccount) {
        MyAccountScreen(navController)
    }

    portraitComposable(ACCOUNT_SIGN_IN_ROUTE) {
        OnboardingAccountPage(
            onContinue = { navController.popBackStack() },
            enabled = true,
            saveFailed = false,
            modifier = Modifier.safeDrawingPadding(),
        )
    }

    portraitComposable(AppRoutes.MusicImport) {
        MusicImportScreen(navController)
    }

    portraitComposable(AppRoutes.AppleMusicImport) {
        AppleMusicImportScreen(navController)
    }

    portraitComposable(INTERFACE_SETTINGS_ROUTE) {
        InterfaceSettings(navController, activity)
    }
    portraitComposable(VISUAL_PERFORMANCE_SETTINGS_ROUTE) {
        VisualPerformanceSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsContent) {
        ContentSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsContentDesignTest) {
        DesignTestScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsContentRomanization) {
        RomanizationSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsAi) {
        AiSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsPlayer) {
        PlayerSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsStorage) {
        StorageSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsPrivacy) {
        PrivacySettings(navController)
    }

    portraitComposable(AppRoutes.SettingsBackupRestore) {
        BackupAndRestore(navController)
    }

    portraitComposable(AppRoutes.SettingsIntegrations) {
        IntegrationScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsDiscord) {
        DiscordSettings(navController, snackbarHostState)
    }

    portraitComposable(AppRoutes.SettingsLastFm) {
        LastFMSettings(navController)
    }

    portraitComposable(route = AppRoutes.SettingsListenTogether) {
        ListenTogetherSettings(navController)
    }

    portraitComposable(AppRoutes.SettingsDiscordLogin) {
        DiscordLoginScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsUpdater) {
        UpdaterScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsAbout) {
        AboutScreen(navController)
    }

    portraitComposable(IrideMonthlyDropRoute) {
        IrideMonthlyDropScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsEqualizer) {
        EqEditorScreen(navController)
    }

    portraitComposable(AppRoutes.Login) {
        LoginScreen(navController)
    }

    portraitComposable(AppRoutes.Wrapped) {
        WrappedScreen(navController)
    }

    portraitComposable(
        route = AppRoutes.Recognition,
        arguments = listOf(navArgument("autoStart") { type = NavType.BoolType; defaultValue = false })
    ) {
        RecognitionScreen(navController, it.arguments?.getBoolean("autoStart") ?: false)
    }

    portraitComposable(AppRoutes.RecognitionHistory) {
        RecognitionHistoryScreen(navController)
    }

    portraitComposable(AppRoutes.SettingsAndroidAuto) {
        AndroidAutoSettings(navController, scrollBehavior)
    }

    portraitComposable(AppRoutes.SpotifyImport) {
        SpotifyImportScreen(navController = navController)
    }

    portraitComposable(AppRoutes.LibraryPlaylists) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.PLAYLISTS)
    }
    portraitComposable(AppRoutes.LibrarySongs) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.SONGS)
    }
    portraitComposable(AppRoutes.LibrarySongsLocal) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.LOCAL_SONGS)
    }
    portraitComposable(AppRoutes.LibraryAlbums) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.ALBUMS)
    }
    portraitComposable(AppRoutes.LibraryArtists) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.ARTISTS)
    }
    portraitComposable(AppRoutes.LibraryPlaylistsOffline) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.PLAYLISTS, initialOffline = true)
    }
    portraitComposable(AppRoutes.LibrarySongsOffline) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.SONGS, initialOffline = true)
    }
    portraitComposable(AppRoutes.LibraryAlbumsOffline) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.ALBUMS, initialOffline = true)
    }
    portraitComposable(AppRoutes.LibraryArtistsOffline) {
        LibraryScreen(navController = navController, initialCategory = LibraryCategory.ARTISTS, initialOffline = true)
    }
}

// The song cards open automatic playlists, but their shared bounds use the library card keys.
internal fun NavBackStackEntry.libraryTileRoute(): String? {
    if (destination.route == AppRoutes.CachePlaylist && arguments?.getString("playlist") == "cached") {
        return AppRoutes.cachePlaylist("cached")
    }
    if (isIrideLibrarySectionPage()) return destination.route
    if (destination.route?.substringBefore('?') != AppRoutes.AutoPlaylist.substringBefore('?')) return null
    return when (arguments?.getString("playlist")) {
        "all_tracks" -> if (arguments?.getBoolean("offline") == true) AppRoutes.LibrarySongsOffline else AppRoutes.LibrarySongs
        "local_songs" -> AppRoutes.LibrarySongsLocal
        "uploaded" -> AppRoutes.autoPlaylist("uploaded")
        else -> null
    }
}

private fun NavGraphBuilder.portraitComposable(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedVisibilityScope.(NavBackStackEntry) -> Unit,
) {
    composable(route = route, arguments = arguments) { entry ->
        val animatedScope = this
        PortraitNavigationContent(route, entry, animatedScope) {
            content(animatedScope, entry)
        }
    }
}

@Composable
internal fun PortraitNavigationContent(
    route: String,
    entry: NavBackStackEntry,
    animatedScope: AnimatedVisibilityScope,
    content: @Composable () -> Unit,
) {
    val libraryTile = entry.libraryTileRoute()
    val english = route == AppRoutes.Library || route == AppRoutes.SettingsStorage ||
        route == AppRoutes.Onboarding || libraryTile != null
    val resources = if (english) englishResources() else LocalResources.current
    val musicPage = entry.isIrideArtworkDetailPage() || entry.isIrideLibrarySectionPage() ||
        AppRoutes.isMusicDetailRoute(route) || route in AppRoutes.MusicSectionRoutes
    CompositionLocalProvider(
        LocalResources provides resources,
        LocalAnimatedVisibilityScope provides animatedScope,
        LocalCollectionSourceEntry provides entry.id,
        LocalDetailMotion provides if (musicPage) rememberDetailMotion() else null,
    ) {
        CollectionExpansionPage(entry) {
            when {
                libraryTile != null -> animatedScope.TileNavigationPanel(
                    libraryTile,
                    tile = true,
                    content = content,
                )
                entry.destination.route.isSettingsRoute() -> animatedScope.TileNavigationPanel(
                    route,
                    content = content,
                )
                else -> content()
            }
        }
    }
}

@Composable
internal fun englishResources(): android.content.res.Resources {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    return remember(context, config) {
        context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.ENGLISH) }).resources
    }
}
