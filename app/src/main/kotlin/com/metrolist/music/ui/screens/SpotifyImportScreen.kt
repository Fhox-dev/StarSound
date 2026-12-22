package com.metrolist.music.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.constants.AppleMusicImportConnectedKey
import com.metrolist.music.constants.SpotifyImportConnectedKey
import com.metrolist.music.ui.component.ExportifyPageError
import com.metrolist.music.ui.component.ExportifyWebView
import com.metrolist.music.ui.component.StarSoundFolioMenuAction
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import com.metrolist.music.ui.component.StarSoundFolioBrowserSurface
import com.metrolist.music.ui.component.SHOW_FOLIO_TOP_END_EXTRAS
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.PlaylistExportService
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.SpotifyImportError
import com.metrolist.music.viewmodels.SpotifyImportPhase
import com.metrolist.music.viewmodels.SpotifyImportViewModel

@Composable
fun SpotifyImportScreen(navController: NavController) = ServicePlaylistImportScreen(navController, PlaylistExportService.SPOTIFY)

@Composable
fun AppleMusicImportScreen(navController: NavController) = ServicePlaylistImportScreen(navController, PlaylistExportService.APPLE_MUSIC)

@Composable
private fun ServicePlaylistImportScreen(
    navController: NavController,
    service: PlaylistExportService,
    viewModel: SpotifyImportViewModel = hiltViewModel(
        viewModelStoreOwner = LocalContext.current.findImportActivity() ?: error("Playlist import requires an activity"),
        key = "playlist_import_$service",
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val spotify = service == PlaylistExportService.SPOTIFY
    val (advancedMode, _) = rememberPreference(AdvancedModeKey, false)
    var connected by rememberPreference(if (spotify) SpotifyImportConnectedKey else AppleMusicImportConnectedKey, false)
    var loading by remember { mutableStateOf(true) }
    var receiving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<ExportifyPageError?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var changeAccount by remember { mutableIntStateOf(0) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::importUri) }
    val chooseFile: () -> Unit = {
        picker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*", "application/zip", "application/x-zip-compressed", "application/octet-stream"))
    }
    val bottom = LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    val browserHeight = (LocalConfiguration.current.screenHeightDp * 0.46f).dp.coerceIn(300.dp, 440.dp)
    BackHandler(enabled = selectedPlaylistId != null) { selectedPlaylistId = null }
    IridePageFrame(
        title = stringResource(if (spotify) R.string.spotify_import_playlists else R.string.music_import_apple),
        scrollState = rememberScrollState(),
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        menuSections = listOf(buildList {
            add(StarSoundFolioMenuAction(stringResource(R.string.spotify_exportify_import_csv), R.drawable.download, chooseFile))
            if (advancedMode) {
                add(StarSoundFolioMenuAction(stringResource(R.string.spotify_exportify_reload), R.drawable.refresh, { reload++ }))
                if (spotify) add(StarSoundFolioMenuAction(stringResource(R.string.spotify_exportify_change_account), R.drawable.person, {
                    connected = false
                    changeAccount++
                }))
            }
        }),
    ) {
        // Keep the browser composed while reviewing results, including multi-file exports.
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(if (spotify) R.string.spotify_exportify_instructions else R.string.music_services_apple_instructions),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StarSoundFolioBrowserSurface(Modifier.fillMaxWidth(0.88f).height(browserHeight)) {
                Box(Modifier.fillMaxSize()) {
                    ExportifyWebView(
                        modifier = Modifier.fillMaxSize(), service = service, handleBackNavigation = false,
                        forwardUnconsumedScrollToParent = !spotify,
                        reloadRequest = reload, changeAccountRequest = changeAccount,
                        onConnected = { if (!connected) connected = true }, connectionKnown = connected,
                        onExport = { file ->
                            receiving = false
                            viewModel.importFile(file)
                        },
                        onPlaylistArtwork = viewModel::setPlaylistArtwork,
                        onError = { failure = ExportifyPageError.Connection; loading = false; receiving = false },
                        onLoading = { active -> loading = active; if (active) failure = null },
                        onPageError = { error -> failure = error; loading = false; receiving = false },
                        onDownloadStarted = { receiving = true },
                    )
                    if (loading && !receiving) {
                        Box(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (SHOW_FOLIO_TOP_END_EXTRAS && receiving) {
                        CircularProgressIndicator(
                            Modifier.align(Alignment.TopEnd).padding(12.dp).size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    failure?.let { error ->
                        Column(
                            Modifier.fillMaxSize().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        ) {
                            Text(if (error is ExportifyPageError.Http) stringResource(R.string.spotify_exportify_http_error, error.statusCode)
                                else stringResource(R.string.spotify_exportify_connection_error))
                            if (advancedMode) StarSoundFolioSecondaryButton(onClick = { reload++ }) {
                                Text(stringResource(R.string.spotify_exportify_reload))
                            }
                            StarSoundFolioSecondaryButton(onClick = chooseFile) { Text(stringResource(R.string.spotify_exportify_choose_file)) }
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.spotify_exportify_results_below),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.reading || receiving) Text(stringResource(R.string.music_import_reading), style = MaterialTheme.typography.bodySmall)
            state.error?.let { error ->
                Text(stringResource(when (error) {
                    SpotifyImportError.INVALID_FILE -> R.string.music_services_invalid_file
                    SpotifyImportError.FILE_TOO_LARGE -> R.string.spotify_exportify_file_too_large
                    SpotifyImportError.READ_FAILED -> R.string.spotify_exportify_read_failed
                    SpotifyImportError.SAVE_FAILED -> R.string.spotify_exportify_save_failed
                }), color = MaterialTheme.colorScheme.error)
            }
            AnimatedContent(
                targetState = selectedPlaylistId,
                transitionSpec = {
                    if (targetState != null) {
                        slideInHorizontally(tween(260)) { it } + fadeIn(tween(180)) togetherWith
                            slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(160))
                    } else {
                        slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(180)) togetherWith
                            slideOutHorizontally(tween(260)) { it } + fadeOut(tween(160))
                    }
                },
                label = "spotifyImportPlaylistDetail",
            ) { playlistId ->
                val selectedPlaylist = state.playlists.firstOrNull { it.id == playlistId }
                if (selectedPlaylist == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.playlists.chunked(2).forEach { rowPlaylists ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowPlaylists.forEach { playlist ->
                                    PlaylistImportCard(
                                        playlist = playlist,
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectedPlaylistId = playlist.id },
                                    )
                                }
                                if (rowPlaylists.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    PlaylistImportDetail(
                        playlist = selectedPlaylist,
                        onBack = { selectedPlaylistId = null },
                    )
                }
            }
            if (state.playlists.any { it.phase != SpotifyImportPhase.SAVED }) {
                StarSoundFolioPrimaryButton(onClick = viewModel::saveReadyPlaylists, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (state.saving) R.string.music_import_saving else R.string.spotify_exportify_save))
                }
            }
        }
    }
}

internal tailrec fun Context.findImportActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findImportActivity()
    else -> null
}
