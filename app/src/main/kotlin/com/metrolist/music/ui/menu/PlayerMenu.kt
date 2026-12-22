/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.menu

import com.metrolist.music.navigation.AppRoutes
import androidx.compose.foundation.shape.CircleShape

import android.content.Context
import com.metrolist.music.ui.component.StarSoundFolioToast as Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AdvancedModeKey
import com.metrolist.music.constants.ListItemHeight
import com.metrolist.music.constants.PlayerWheelAction
import com.metrolist.music.constants.PlayerWheelActionKey
import com.metrolist.music.constants.VarispeedKey
import com.metrolist.music.listentogether.ConnectionState
import com.metrolist.music.listentogether.ListenTogetherEvent
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.StarSoundFolioAlertDialog
import com.metrolist.music.ui.component.PlaybackSleepTimerDialog
import com.metrolist.music.ui.component.StarSoundFolioContextMenu
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import com.metrolist.music.ui.component.ListDialog
import com.metrolist.music.ui.component.Material3MenuItemData
import com.metrolist.music.ui.component.folioMenuAction
import com.metrolist.music.ui.component.folioMenuArtwork
import com.metrolist.music.ui.component.rememberMenuActionScope
import com.metrolist.music.ui.player.IridePlayerDialMenu
import com.metrolist.music.utils.rememberPreference
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun PlayerMenu(
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    isQueueTrigger: Boolean? = false,
    onShowDetailsDialog: () -> Unit,
    onDismiss: () -> Unit,
    showDissolve: Boolean = false,
    showWheelActionSetting: Boolean = true,
    minimalPlayerMenu: Boolean = false,
    onShowComments: (() -> Unit)? = null,
    onShowListenTogether: (() -> Unit)? = null,
    onReturnToPlayer: (() -> Unit)? = null,
    onShowQueue: (() -> Unit)? = null,
    onShowVideo: (() -> Unit)? = null,
    onShowLyrics: (() -> Unit)? = null,
    onFindSimilar: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onClosePlayer: (() -> Unit)? = null,
) {
    mediaMetadata ?: return
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val playerVolume = playerConnection.service.playerVolume.collectAsState()
    val queueSourceRoute by playerConnection.queueSourceRoute.collectAsState()

    val castHandler =
        remember(playerConnection) {
            try {
                playerConnection.service.castConnectionHandler
            } catch (e: Exception) {
                null
            }
        }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
    val castVolume by
        castHandler?.castVolume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    val castDeviceName by
        castHandler?.castDeviceName?.collectAsState() ?: remember { mutableStateOf<String?>(null) }

    val varispeedMode by rememberPreference(VarispeedKey, defaultValue = false)
    val repeatMode by playerConnection.repeatMode.collectAsState()
    var playerWheelActionValue by rememberPreference(
        PlayerWheelActionKey,
        defaultValue = PlayerWheelAction.RADIO.preferenceValue,
    )
    val playerWheelAction = PlayerWheelAction.fromPreferenceValue(playerWheelActionValue)
    val (advancedMode) = rememberPreference(AdvancedModeKey, defaultValue = false)
    val librarySong by database.song(mediaMetadata.id).collectAsState(initial = null)

    val coroutineScope = rememberMenuActionScope()

    var showSleepTimerDialog by rememberSaveable { mutableStateOf(false) }
    var showPlayerWheelActionDialog by rememberSaveable { mutableStateOf(false) }

    val download by
        LocalDownloadUtil.current.getDownload(mediaMetadata.id).collectAsState(initial = null)

    val albumData by database.album(mediaMetadata.album?.id ?: "").collectAsState(initial = null)

    val artists = remember(mediaMetadata.artists) { mediaMetadata.artists.filter { it.id != null } }

    var showChoosePlaylistDialog by rememberSaveable { mutableStateOf(false) }

    var showListenTogetherDialog by rememberSaveable { mutableStateOf(false) }

    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState =
        listenTogetherManager
            ?.role
            ?.collectAsState(initial = com.metrolist.music.listentogether.RoomRole.NONE)
    val isListenTogetherGuest =
        listenTogetherRoleState?.value == com.metrolist.music.listentogether.RoomRole.GUEST
    val pendingSuggestions by
        listenTogetherManager?.pendingSuggestions?.collectAsState(initial = emptyList())
            ?: remember { mutableStateOf(emptyList()) }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            database.withTransaction { insert(mediaMetadata) }
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { YouTube.addToPlaylist(it, mediaMetadata.id) }
            }
            listOf(mediaMetadata.id)
        },
        onGetSongIds = { listOf(mediaMetadata.id) },
        onDismiss = { showChoosePlaylistDialog = false },
    )

    ListenTogetherDialog(
        visible = showListenTogetherDialog,
        mediaMetadata = mediaMetadata,
        onDismiss = { showListenTogetherDialog = false },
    )

    var showSelectArtistDialog by rememberSaveable { mutableStateOf(false) }

    if (showSelectArtistDialog) {
        ListDialog(onDismiss = { showSelectArtistDialog = false }) {
            items(artists) { artist ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier =
                        Modifier.fillParentMaxWidth()
                            .height(ListItemHeight)
                            .clickable {
                                artist.id?.let { navController.navigate(AppRoutes.artist(it)) }
                                showSelectArtistDialog = false
                                playerBottomSheetState.collapseSoft()
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = artist.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    var showSharePlatformDialog by rememberSaveable { mutableStateOf(false) }

    if (showSharePlatformDialog) {
        ShareSongDialog(
            mediaMetadata = mediaMetadata,
            onDismiss = { showSharePlatformDialog = false },
            onPlatformSelected = {
                showSharePlatformDialog = false
                onDismiss()
            },
        )
    }

    var showPitchTempoDialog by rememberSaveable { mutableStateOf(false) }

    if (showPitchTempoDialog) {
        TempoPitchDialog(onDismiss = { showPitchTempoDialog = false })
    }

    var showSpeedDialog by rememberSaveable { mutableStateOf(false) }

    if (showSpeedDialog) {
        SpeedDialog(onDismiss = { showSpeedDialog = false })
    }

    if (showSleepTimerDialog) {
        PlaybackSleepTimerDialog(
            timer = playerConnection.service.sleepTimer,
            onDismiss = { showSleepTimerDialog = false },
        )
    }

    if (showPlayerWheelActionDialog && minimalPlayerMenu) {
        IridePlayerDialMenu {
            showPlayerWheelActionDialog = false
            onDismiss()
        }
    } else if (showPlayerWheelActionDialog) {
        ListDialog(onDismiss = { showPlayerWheelActionDialog = false }) {
            item {
                Text(
                    text = stringResource(R.string.player_bottom_action_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            items(PlayerWheelAction.entries) { action ->
                val actionTitle =
                    stringResource(
                        when (action) {
                            PlayerWheelAction.RADIO -> R.string.radio
                            PlayerWheelAction.SHUFFLE -> R.string.shuffle
                            PlayerWheelAction.REPEAT -> R.string.repeat
                        }
                    )
                val actionIcon =
                    when (action) {
                        PlayerWheelAction.RADIO -> R.drawable.radio
                        PlayerWheelAction.SHUFFLE -> R.drawable.shuffle
                        PlayerWheelAction.REPEAT -> R.drawable.repeat
                    }
                Row(
                    modifier =
                        Modifier.fillMaxWidth().height(ListItemHeight)
                            .clickable {
                                playerWheelActionValue = action.preferenceValue
                                showPlayerWheelActionDialog = false
                            }
                            .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(actionIcon), contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(actionTitle, modifier = Modifier.weight(1f), fontSize = 17.sp)
                    RadioButton(
                        selected = playerWheelAction == action,
                        onClick = {
                            playerWheelActionValue = action.preferenceValue
                            showPlayerWheelActionDialog = false
                        },
                    )
                }
            }
        }
    }

    val playerWheelActionTitle =
        stringResource(
            when (playerWheelAction) {
                PlayerWheelAction.RADIO -> R.string.radio
                PlayerWheelAction.SHUFFLE -> R.string.shuffle
                PlayerWheelAction.REPEAT -> R.string.repeat
            }
        )
    val playerWheelActionIcon =
        when (playerWheelAction) {
            PlayerWheelAction.RADIO -> R.drawable.radio
            PlayerWheelAction.SHUFFLE -> R.drawable.shuffle
            PlayerWheelAction.REPEAT -> R.drawable.repeat
        }

    StarSoundFolioContextMenu(
        items =
            buildList {
                if (showDissolve) add(com.metrolist.music.ui.component.folioDissolveAction())
                queueSourceRoute?.let { sourceRoute ->
                    add(
                        folioMenuAction(
                            R.string.go_to_source,
                            R.drawable.arrow_back,
                            {
                                navController.navigate(sourceRoute) { launchSingleTop = true }
                                playerBottomSheetState.collapseSoft()
                            },
                        )
                    )
                }
                addAll(
                    listOf(
                        when (download?.state) {
                            Download.STATE_COMPLETED ->
                                Material3MenuItemData(
                                    actionId = R.string.remove_download,
                                    title = {
                                        Text(text = stringResource(R.string.remove_download))
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.track_downloaded),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    onClick = {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            mediaMetadata.id,
                                            false,
                                        )
                                    },
                                )
                            Download.STATE_QUEUED,
                            Download.STATE_DOWNLOADING ->
                                Material3MenuItemData(
                                    actionId = R.string.downloading,
                                    title = {
                                        Text(text = stringResource(R.string.folio_cancel_download))
                                    },
                                    icon = {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    },
                                    onClick = {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            mediaMetadata.id,
                                            false,
                                        )
                                    },
                                )
                            else ->
                                Material3MenuItemData(
                                    actionId = R.string.action_download,
                                    title = {
                                        Text(text = stringResource(R.string.action_download))
                                    },
                                    description = {
                                        Text(text = stringResource(R.string.download_desc))
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.track_download),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    onClick = {
                                        database.transaction { insert(mediaMetadata) }
                                        val downloadRequest =
                                            DownloadRequest.Builder(
                                                    mediaMetadata.id,
                                                    mediaMetadata.id.toUri(),
                                                )
                                                .setCustomCacheKey(mediaMetadata.id)
                                                .setData(mediaMetadata.title.toByteArray())
                                                .build()
                                        DownloadService.sendAddDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            downloadRequest,
                                            false,
                                        )
                                    },
                                )
                        }
                    )
                )
                add(
                    folioMenuAction(
                        R.string.add_to_playlist,
                        R.drawable.playlist_add,
                        { showChoosePlaylistDialog = true },
                    )
                )
                if (artists.isNotEmpty())
                    add(
                        folioMenuAction(
                                R.string.view_artist,
                                R.drawable.artist,
                                {
                                    if (artists.size == 1) {
                                        artists[0].id?.let { navController.navigate(AppRoutes.artist(it)) }
                                        playerBottomSheetState.collapseSoft()
                                        onDismiss()
                                    } else showSelectArtistDialog = true
                                },
                                text =
                                    stringResource(
                                        if (artists.size > 1) R.string.song_menu_view_artists
                                        else R.string.view_artist
                                    ),
                            )
                            .copy(
                                icon = {
                                    folioMenuArtwork(
                                        librarySong?.artists?.firstOrNull()?.thumbnailUrl,
                                        true,
                                        R.drawable.artist,
                                    )
                                }
                            )
                    )
                mediaMetadata.album?.let { album ->
                    add(
                        folioMenuAction(
                                R.string.view_album,
                                R.drawable.album,
                                {
                                    navController.navigate(
                                        if (album.id.startsWith("MPREb_")) AppRoutes.album(album.id)
                                        else AppRoutes.onlinePodcast(album.id)
                                    )
                                    playerBottomSheetState.collapseSoft()
                                },
                            )
                            .copy(
                                icon = {
                                    folioMenuArtwork(
                                        albumData?.album?.thumbnailUrl
                                            ?: mediaMetadata.thumbnailUrl,
                                        false,
                                        R.drawable.album,
                                    )
                                }
                            )
                    )
                }
                add(
                    folioMenuAction(
                        R.string.share,
                        R.drawable.share,
                        { showSharePlatformDialog = true },
                    )
                )
                if (!isListenTogetherGuest) {
                    add(
                        folioMenuAction(
                            R.string.sleep_timer,
                            R.drawable.bedtime,
                            { showSleepTimerDialog = true },
                        )
                    )
                    add(
                        folioMenuAction(
                                R.string.repeat_one,
                                if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.repeat_one
                                else R.drawable.repeat,
                                {
                                    playerConnection.player.repeatMode =
                                        if (repeatMode == Player.REPEAT_MODE_ONE)
                                            Player.REPEAT_MODE_OFF
                                        else Player.REPEAT_MODE_ONE
                                },
                            )
                            .copy(selected = repeatMode == Player.REPEAT_MODE_ONE)
                    )
                }
                if (showWheelActionSetting) {
                    val editDial = folioMenuAction(
                        label = if (minimalPlayerMenu) R.string.minimal_edit_dial else R.string.player_bottom_action,
                        icon = playerWheelActionIcon,
                        onClick = { showPlayerWheelActionDialog = true },
                        text = if (minimalPlayerMenu) stringResource(R.string.minimal_edit_dial) else null,
                    )
                    add(if (minimalPlayerMenu) editDial else editDial.copy(description = { Text(playerWheelActionTitle) }))
                }
                if (!minimalPlayerMenu) {
                    onReturnToPlayer?.let { action ->
                        add(folioMenuAction(R.string.mp3_now_playing, R.drawable.play, onClick = { action(); onDismiss() }))
                    }
                    onShowQueue?.let { action ->
                        add(folioMenuAction(R.string.mp3_manage_queue, R.drawable.queue_music, onClick = { action(); onDismiss() }))
                    }
                    onShowVideo?.let { action ->
                        add(folioMenuAction(R.string.mp3_watch_track_video, R.drawable.ic_iride_play, onClick = { action(); onDismiss() }))
                    }
                    onShowLyrics?.let { action ->
                        add(folioMenuAction(R.string.mp3_read_lyrics, R.drawable.ic_iride_quote, onClick = { action(); onDismiss() }))
                    }
                    onFindSimilar?.let { action ->
                        add(folioMenuAction(R.string.mp3_song_info, R.drawable.search, onClick = { action(); onDismiss() }))
                    }
                    onShowComments?.let { action ->
                        add(folioMenuAction(R.string.comments, R.drawable.comment, onClick = { action(); onDismiss() }))
                    }
                    onShowListenTogether?.let { action ->
                        add(folioMenuAction(R.string.listen_together, R.drawable.group, onClick = { action(); onDismiss() }))
                    }
                    onToggleFullscreen?.let { action ->
                        add(
                            folioMenuAction(
                                if (isFullscreen) R.string.minimal_exit_fullscreen else R.string.minimal_fullscreen,
                                if (isFullscreen) R.drawable.ic_iride_fullscreen_exit else R.drawable.fullscreen,
                                onClick = { action(); onDismiss() },
                            )
                        )
                    }
                    onClosePlayer?.let { action ->
                        add(folioMenuAction(R.string.mp3_close, R.drawable.arrow_back, onClick = { action(); onDismiss() }))
                    }
                }
                addAll(
                    buildList {
                        add(
                            Material3MenuItemData(
                                actionId = R.string.details,
                                title = { Text(text = stringResource(R.string.details)) },
                                description = {
                                    Text(text = stringResource(R.string.details_desc))
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.info),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                onClick = {
                                    onShowDetailsDialog()
                                    onDismiss()
                                },
                            )
                        )
                        if (isQueueTrigger != true && advancedMode) {
                            add(
                                Material3MenuItemData(
                                    actionId = R.string.advanced,
                                    title = { Text(text = stringResource(R.string.advanced)) },
                                    description = {
                                        Text(text = stringResource(R.string.advanced_desc))
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.tune),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    onClick = {
                                        if (!varispeedMode) showPitchTempoDialog = true
                                        else showSpeedDialog = true
                                    },
                                )
                            )
                        }
                    }
                )
            },
        visible =
            !showChoosePlaylistDialog &&
                !showSelectArtistDialog &&
                !showSharePlatformDialog &&
                !showSleepTimerDialog &&
                !showPlayerWheelActionDialog &&
                !showListenTogetherDialog &&
                !showPitchTempoDialog &&
                !showSpeedDialog,
        onDismiss = onDismiss,
        retainOpenActions =
            setOf(
                R.string.folio_dissolve,
                R.string.add_to_playlist,
                R.string.view_artist,
                R.string.share,
                R.string.sleep_timer,
                R.string.minimal_edit_dial,
                R.string.player_bottom_action,
                R.string.listen_together,
                R.string.advanced,
            ),
    )
}

@Composable
fun TempoPitchDialog(onDismiss: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    var tempo by remember { mutableFloatStateOf(playerConnection.player.playbackParameters.speed) }
    var transposeValue by remember {
        mutableIntStateOf(
            round(12 * log2(playerConnection.player.playbackParameters.pitch)).toInt()
        )
    }
    val updatePlaybackParameters = {
        playerConnection.player.playbackParameters =
            PlaybackParameters(tempo, 2f.pow(transposeValue.toFloat() / 12))
    }
    val listenTogetherManager = com.metrolist.music.LocalListenTogetherManager.current
    val isInRoom = listenTogetherManager?.isInRoom ?: false

    StarSoundFolioAlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tempo_and_pitch)) },
        dismissButton = {
            StarSoundFolioSecondaryButton(
                onClick = {
                    tempo = 1f
                    transposeValue = 0
                    updatePlaybackParameters()
                }
            ) {
                Text(stringResource(R.string.reset))
            }
        },
        confirmButton = {
            StarSoundFolioPrimaryButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
        text = {
            Column {
                if (!isInRoom) {
                    ValueAdjuster(
                        icon = R.drawable.speed,
                        currentValue = tempo,
                        values = (0..35).map { round((0.25f + it * 0.05f) * 100) / 100 },
                        onValueUpdate = {
                            tempo = it
                            updatePlaybackParameters()
                        },
                        valueText = { "x$it" },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                ValueAdjuster(
                    icon = R.drawable.discover_tune,
                    currentValue = transposeValue,
                    values = (-12..12).toList(),
                    onValueUpdate = {
                        transposeValue = it
                        updatePlaybackParameters()
                    },
                    valueText = { "${if (it > 0) "+" else ""}$it" },
                )
            }
        },
    )
}

@Composable
fun SpeedDialog(onDismiss: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    var speed by remember { mutableFloatStateOf(playerConnection.player.playbackParameters.speed) }
    val updatePlaybackParameters = {
        playerConnection.player.playbackParameters = PlaybackParameters(speed, speed)
    }
    val listenTogetherManager = com.metrolist.music.LocalListenTogetherManager.current

    StarSoundFolioAlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.speed)) },
        dismissButton = {
            StarSoundFolioSecondaryButton(
                onClick = {
                    speed = 1f
                    updatePlaybackParameters()
                }
            ) {
                Text(stringResource(R.string.reset))
            }
        },
        confirmButton = {
            StarSoundFolioPrimaryButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
        text = {
            Column {
                ValueAdjuster(
                    icon = R.drawable.speed,
                    currentValue = speed,
                    values = (0..35).map { round((0.25f + it * 0.05f) * 100) / 100 },
                    onValueUpdate = {
                        speed = it
                        updatePlaybackParameters()
                    },
                    valueText = { "x$it" },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        },
    )
}

@Composable
fun <T> ValueAdjuster(
    @DrawableRes icon: Int,
    currentValue: T,
    values: List<T>,
    onValueUpdate: (T) -> Unit,
    valueText: (T) -> String,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )

        IconButton(
            enabled = currentValue != values.first(),
            onClick = { onValueUpdate(values[values.indexOf(currentValue) - 1]) },
        ) {
            Icon(painter = painterResource(R.drawable.remove), contentDescription = null)
        }

        Text(
            text = valueText(currentValue),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(80.dp),
        )

        IconButton(
            enabled = currentValue != values.last(),
            onClick = { onValueUpdate(values[values.indexOf(currentValue) + 1]) },
        ) {
            Icon(painter = painterResource(R.drawable.add), contentDescription = null)
        }
    }
}

@Composable
fun ListenTogetherDialog(visible: Boolean, mediaMetadata: MediaMetadata?, onDismiss: () -> Unit) {
    if (!visible) return

    val context = LocalContext.current
    val listenTogetherManager = com.metrolist.music.LocalListenTogetherManager.current
    val joiningRoomTemplate = stringResource(R.string.joining_room)

    if (listenTogetherManager == null) {
        ListDialog(onDismiss = onDismiss) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.group),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.listen_together),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.listen_together_not_configured),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    StarSoundFolioPrimaryButton(onClick = onDismiss) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
        return
    }

    val connectionState by listenTogetherManager.connectionState.collectAsState()
    val roomState by listenTogetherManager.roomState.collectAsState()
    val userId by listenTogetherManager.userId.collectAsState()
    val pendingJoinRequests by listenTogetherManager.pendingJoinRequests.collectAsState()
    val pendingSuggestions by listenTogetherManager.pendingSuggestions.collectAsState()

    var savedUsername by
        rememberPreference(com.metrolist.music.constants.ListenTogetherUsernameKey, "")
    var roomCodeInput by rememberSaveable { mutableStateOf("") }
    var usernameInput by rememberSaveable { mutableStateOf(savedUsername) }

    var isCreatingRoom by rememberSaveable { mutableStateOf(false) }
    var isJoiningRoom by rememberSaveable { mutableStateOf(false) }
    var joinErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedUserForMenu by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedUsername by rememberSaveable { mutableStateOf<String?>(null) }

    val waitingForApprovalText = stringResource(R.string.waiting_for_approval)
    val invalidRoomCodeText = stringResource(R.string.invalid_room_code)
    val joinRequestDeniedText = stringResource(R.string.join_request_denied)

    if (selectedUserForMenu != null && selectedUsername != null) {
        ListDialog(
            onDismiss = {
                selectedUserForMenu = null
                selectedUsername = null
            }
        ) {
            item {
                Row(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.group),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.manage_user),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = selectedUsername ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            item {
                Surface(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable {
                            selectedUserForMenu?.let {
                                listenTogetherManager.kickUser(it, context.getString(R.string.listen_together_removed_by_host))
                            }
                            selectedUserForMenu = null
                            selectedUsername = null
                        },
                    shape = FolioShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.kick_user),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = stringResource(R.string.kick_user_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            item {
                Surface(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable {
                            selectedUserForMenu?.let { userId ->
                                selectedUsername?.let { username ->
                                    listenTogetherManager.blockUser(username)
                                    listenTogetherManager.kickUser(
                                        userId,
                                        context.getString(R.string.user_blocked_by_host),
                                    )
                                }
                            }
                            selectedUserForMenu = null
                            selectedUsername = null
                        },
                    shape = FolioShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permanently_kick_user),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.permanently_kick_user_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            item {
                Surface(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable {
                            selectedUserForMenu?.let { listenTogetherManager.transferHost(it) }
                            selectedUserForMenu = null
                            selectedUsername = null
                        },
                    shape = FolioShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.crown),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.transfer_ownership),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.transfer_ownership_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
        return
    }

    LaunchedEffect(savedUsername) {
        if (usernameInput.isBlank() && savedUsername.isNotBlank()) {
            usernameInput = savedUsername
        }
    }

    LaunchedEffect(listenTogetherManager) {
        listenTogetherManager.events.collect { event ->
            when (event) {
                is ListenTogetherEvent.JoinRejected -> {
                    val reason = event.reason
                    joinErrorMessage =
                        when {
                            reason.isNullOrBlank() -> joinRequestDeniedText
                            reason.contains("invalid", ignoreCase = true) == true ->
                                invalidRoomCodeText
                            else -> context.getString(R.string.join_request_denied_reason, reason)
                        }
                    isJoiningRoom = false
                    isCreatingRoom = false
                }

                is ListenTogetherEvent.JoinApproved -> {
                    isJoiningRoom = false
                    joinErrorMessage = null
                }

                is ListenTogetherEvent.RoomCreated -> {
                    isCreatingRoom = false
                    val clipboard =
                        context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                            as android.content.ClipboardManager
                    val clip =
                        android.content.ClipData.newPlainText(context.getString(R.string.listen_together_invite_link), event.roomCode)
                    clipboard.setPrimaryClip(clip)
                }

                else -> {}
            }
        }
    }

    val isInRoom = listenTogetherManager.isInRoom
    val isHost = roomState?.hostId == userId

    ListDialog(onDismiss = onDismiss) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                Icon(
                    painter = painterResource(R.drawable.group),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text =
                        if (isInRoom) {
                            if (isHost) stringResource(R.string.hosting_room)
                            else stringResource(R.string.in_room)
                        } else {
                            stringResource(R.string.listen_together)
                        },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = FolioShape(16.dp),
                color =
                    when (connectionState) {
                        ConnectionState.CONNECTED ->
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ConnectionState.CONNECTING,
                        ConnectionState.RECONNECTING ->
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                        ConnectionState.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.surfaceVariant
                    },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier.size(10.dp)
                                    .background(
                                        color =
                                            when (connectionState) {
                                                ConnectionState.CONNECTED ->
                                                    MaterialTheme.colorScheme.primary
                                                ConnectionState.CONNECTING,
                                                ConnectionState.RECONNECTING ->
                                                    MaterialTheme.colorScheme.secondary
                                                ConnectionState.ERROR ->
                                                    MaterialTheme.colorScheme.error
                                                ConnectionState.DISCONNECTED ->
                                                    MaterialTheme.colorScheme.outline
                                            },
                                        shape = CircleShape,
                                    )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text =
                                when (connectionState) {
                                    ConnectionState.CONNECTED ->
                                        stringResource(R.string.listen_together_connected)
                                    ConnectionState.CONNECTING ->
                                        stringResource(R.string.listen_together_connecting)
                                    ConnectionState.RECONNECTING ->
                                        stringResource(R.string.listen_together_reconnecting)
                                    ConnectionState.ERROR ->
                                        stringResource(R.string.listen_together_error)
                                    ConnectionState.DISCONNECTED ->
                                        stringResource(R.string.listen_together_disconnected)
                                },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color =
                                when (connectionState) {
                                    ConnectionState.CONNECTED -> MaterialTheme.colorScheme.primary
                                    ConnectionState.CONNECTING,
                                    ConnectionState.RECONNECTING ->
                                        MaterialTheme.colorScheme.secondary
                                    ConnectionState.ERROR -> MaterialTheme.colorScheme.error
                                    ConnectionState.DISCONNECTED ->
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }

                    if (
                        connectionState == ConnectionState.CONNECTING ||
                            connectionState == ConnectionState.RECONNECTING
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (
                            connectionState == ConnectionState.DISCONNECTED ||
                                connectionState == ConnectionState.ERROR
                        ) {
                            StarSoundFolioPrimaryButton(
                                onClick = { listenTogetherManager.connect() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.connect))
                            }
                        } else {
                            StarSoundFolioPrimaryButton(
                                onClick = { listenTogetherManager.disconnect() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.disconnect))
                            }
                            StarSoundFolioPrimaryButton(
                                onClick = { listenTogetherManager.forceReconnect() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.reconnect))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        if (connectionState == ConnectionState.CONNECTED && !isInRoom) {
            item {
                Text(
                    text = stringResource(R.string.listen_together_background_disconnect_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (isInRoom) {
            roomState?.let { room ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = FolioShape(16.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.room_code),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = room.roomCode,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 6.sp,
                                )
                            }
                            if (isHost) {
                                Spacer(modifier = Modifier.height(12.dp))
                                val inviteLink =
                                    remember(room.roomCode) {
                                        "https://metrolist.meowery.eu/listen?code=${room.roomCode}"
                                    }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    StarSoundFolioPrimaryButton(
                                        onClick = {
                                            val clipboard =
                                                context.getSystemService(Context.CLIPBOARD_SERVICE)
                                                    as android.content.ClipboardManager
                                            val clip =
                                                android.content.ClipData.newPlainText(
                                                    context.getString(R.string.listen_together_invite_link),
                                                    inviteLink,
                                                )
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(
                                                    context,
                                                    R.string.copied_to_clipboard,
                                                    Toast.LENGTH_SHORT,
                                                )
                                                .show()
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.link),
                                            contentDescription = stringResource(R.string.copy_link),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.copy_link))
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    StarSoundFolioPrimaryButton(
                                        onClick = {
                                            val clipboard =
                                                context.getSystemService(Context.CLIPBOARD_SERVICE)
                                                    as android.content.ClipboardManager
                                            val clip =
                                                android.content.ClipData.newPlainText(
                                                    context.getString(R.string.room_code),
                                                    room.roomCode,
                                                )
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(
                                                    context,
                                                    R.string.copied_to_clipboard,
                                                    Toast.LENGTH_SHORT,
                                                )
                                                .show()
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.content_copy),
                                            contentDescription = stringResource(R.string.copy_code),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.copy_code))
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                val connectedUsers = room.users.filter { it.isConnected }

                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Text(
                            text = stringResource(R.string.connected_users, connectedUsers.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            connectedUsers.forEach { user ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier =
                                        Modifier.width(72.dp)
                                            .clickable(
                                                enabled = isHost && user.userId != userId,
                                                onClick = {
                                                    selectedUserForMenu = user.userId
                                                    selectedUsername = user.username
                                                },
                                            ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Surface(
                                            modifier = Modifier.size(52.dp),
                                            shape = CircleShape,
                                            color =
                                                if (user.isHost) {
                                                    MaterialTheme.colorScheme.primary
                                                } else if (user.userId == userId) {
                                                    MaterialTheme.colorScheme.secondary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                Text(
                                                    text = user.username.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color =
                                                        if (user.isHost) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else if (user.userId == userId) {
                                                            MaterialTheme.colorScheme.onSecondary
                                                        } else {
                                                            MaterialTheme.colorScheme
                                                                .onSurfaceVariant
                                                        },
                                                )
                                            }
                                        }

                                        if (user.isHost || user.userId == userId) {
                                            Surface(
                                                modifier =
                                                    Modifier.align(Alignment.BottomEnd)
                                                        .offset(x = 4.dp, y = 4.dp)
                                                        .size(18.dp),
                                                shape = CircleShape,
                                                color =
                                                    if (user.isHost)
                                                        MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.secondary,
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.fillMaxSize(),
                                                ) {
                                                    Icon(
                                                        painter =
                                                            painterResource(
                                                                if (user.isHost) R.drawable.crown
                                                                else R.drawable.person
                                                            ),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = user.username,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight =
                                            if (user.userId == userId) FontWeight.Bold
                                            else FontWeight.Medium,
                                        color =
                                            if (user.isHost) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )

                                    if (user.isHost) {
                                        Text(
                                            text = stringResource(R.string.host_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        )
                                    } else if (user.userId == userId) {
                                        Text(
                                            text = stringResource(R.string.you_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                MaterialTheme.colorScheme.secondary.copy(
                                                    alpha = 0.8f
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isHost && pendingJoinRequests.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.pending_requests),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(pendingJoinRequests) { request ->
                        Surface(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = FolioShape(12.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        modifier = Modifier.size(36.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary,
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Text(
                                                text = request.username.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = request.username,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            listenTogetherManager.approveJoin(request.userId)
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.check),
                                            contentDescription = stringResource(R.string.approve),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            listenTogetherManager.rejectJoin(
                                                request.userId,
                                                context.getString(R.string.listen_together_rejected_by_host),
                                            )
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.close),
                                            contentDescription = stringResource(R.string.reject),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isHost && pendingSuggestions.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.pending_suggestions),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(pendingSuggestions) { suggestion ->
                        Surface(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = FolioShape(12.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.queue_music),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.trackInfo.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = suggestion.fromUsername,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            listenTogetherManager.approveSuggestion(
                                                suggestion.suggestionId
                                            )
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.check),
                                            contentDescription = stringResource(R.string.approve),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            listenTogetherManager.rejectSuggestion(
                                                suggestion.suggestionId,
                                                context.getString(R.string.listen_together_rejected_by_host),
                                            )
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.close),
                                            contentDescription = stringResource(R.string.reject),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StarSoundFolioSecondaryButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        StarSoundFolioPrimaryButton(
                            onClick = {
                                listenTogetherManager.leaveRoom()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.logout),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.leave_room))
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = FolioShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.listen_together_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        OutlinedTextField(
                            value = usernameInput,
                            onValueChange = { usernameInput = it },
                            label = { Text(stringResource(R.string.username)) },
                            placeholder = { Text(stringResource(R.string.enter_username)) },
                            leadingIcon = {
                                Icon(
                                    painterResource(R.drawable.person),
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            trailingIcon = {
                                if (usernameInput.isNotBlank()) {
                                    IconButton(onClick = { usernameInput = "" }) {
                                        Icon(painterResource(R.drawable.close), null)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = FolioShape(12.dp),
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        HorizontalDivider()

                        Text(
                            text = stringResource(R.string.join_existing_room),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = {
                                roomCodeInput =
                                    it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8)
                            },
                            label = { Text(stringResource(R.string.room_code)) },
                            placeholder = { Text("ABCD1234") },
                            supportingText = {
                                Text(
                                    text = "${roomCodeInput.length}/8",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painterResource(R.drawable.token),
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            singleLine = true,
                            shape = FolioShape(12.dp),
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (isJoiningRoom) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = waitingForApprovalText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }

                        joinErrorMessage?.let { msg ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = FolioShape(8.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Icon(
                                        painterResource(R.drawable.error),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StarSoundFolioPrimaryButton(
                            onClick = {
                                val username =
                                    usernameInput.takeIf { it.isNotBlank() } ?: savedUsername
                                val finalUsername = username.trim()
                                if (finalUsername.isNotBlank()) {
                                    savedUsername = finalUsername
                                    Toast.makeText(
                                            context,
                                            R.string.creating_room,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                    isCreatingRoom = true
                                    isJoiningRoom = false
                                    joinErrorMessage = null
                                    listenTogetherManager.connect()
                                    listenTogetherManager.createRoom(finalUsername)
                                } else {
                                    Toast.makeText(
                                            context,
                                            R.string.error_username_empty,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled =
                                (usernameInput.trim().isNotBlank() || savedUsername.isNotBlank()),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.add),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.create_room))
                        }

                        if (roomCodeInput.length == 8) {
                            StarSoundFolioPrimaryButton(
                                onClick = {
                                    val username =
                                        usernameInput.takeIf { it.isNotBlank() } ?: savedUsername
                                    val finalUsername = username.trim()
                                    if (finalUsername.isNotBlank()) {
                                        savedUsername = finalUsername
                                        Toast.makeText(
                                                context,
                                                String.format(joiningRoomTemplate, roomCodeInput),
                                                Toast.LENGTH_SHORT,
                                            )
                                            .show()
                                        isJoiningRoom = true
                                        isCreatingRoom = false
                                        joinErrorMessage = null
                                        listenTogetherManager.connect()
                                        listenTogetherManager.joinRoom(roomCodeInput, finalUsername)
                                    } else {
                                        Toast.makeText(
                                                context,
                                                R.string.error_username_empty,
                                                Toast.LENGTH_SHORT,
                                            )
                                            .show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled =
                                    (usernameInput.trim().isNotBlank() ||
                                        savedUsername.isNotBlank()),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.login),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.join_room))
                            }
                        }
                    }

                    StarSoundFolioSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
