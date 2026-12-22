/** Iride Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.component

import com.metrolist.music.ui.utils.formatFileSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.utils.ReleaseInfo
import com.metrolist.music.utils.UpdateDownloadState
import com.metrolist.music.utils.UpdateDownloader
import com.metrolist.music.utils.UpdateNetworkPolicy
import com.metrolist.music.utils.UpdateNetworkStatus
import com.metrolist.music.utils.Updater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import androidx.compose.ui.Alignment

@Composable
fun AppUpdateDialog(release: ReleaseInfo, downloadOnOpen: Boolean = true, onDismiss: () -> Unit) {
    StarSoundFolioDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(StarSoundFolio.DialogContentPadding),
        ) {
            Text(
                text = stringResource(R.string.update_dialog_title_new_version),
                style = MaterialTheme.typography.headlineSmall,
            )
            key(release.tagName) {
                AvailableUpdateActions(
                    release = release,
                    downloadOnOpen = downloadOnOpen,
                    horizontalPadding = 0.dp,
                )
            }
            Spacer(Modifier.height(StarSoundFolio.DialogActionSpacing))
            StarSoundFolioTertiaryButton(
                label = stringResource(R.string.update_dialog_back),
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
internal fun AvailableUpdateActions(
    release: ReleaseInfo,
    downloadOnOpen: Boolean = false,
    horizontalPadding: Dp = 16.dp,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val releaseTag = release.tagName
    val downloadUrl = Updater.getDownloadUrlForCurrentVariant(release)
    var downloadState by remember { mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle) }
    var canInstallPackages by remember { mutableStateOf(UpdateDownloader.canInstallPackages(context)) }
    var startingDownload by remember { mutableStateOf(downloadOnOpen) }
    var roamingPrompt by remember { mutableStateOf<UpdateRoamingPrompt?>(null) }
    var actionError by remember { mutableStateOf<Int?>(null) }
    var waitingForPermission by rememberSaveable { mutableStateOf(false) }

    fun openInstaller() {
        val opened = runCatching { UpdateDownloader.promptInstall(context, releaseTag) }
            .onFailure { Timber.tag("Updater").w(it, "Could not open the Android installer") }
            .getOrDefault(false)
        actionError = if (opened) null else R.string.update_install_open_failed
    }

    val installPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        canInstallPackages = UpdateDownloader.canInstallPackages(context)
        if (waitingForPermission && canInstallPackages) openInstaller()
        waitingForPermission = false
    }

    LaunchedEffect(releaseTag) {
        while (isActive) {
            downloadState = withContext(Dispatchers.IO) {
                UpdateDownloader.queryDownloadState(context, releaseTag)
            }
            canInstallPackages = UpdateDownloader.canInstallPackages(context)
            delay(1_000)
        }
    }

    fun requestDownload(allowOverRoaming: Boolean = false) {
        val url = downloadUrl ?: return
        startingDownload = true
        actionError = null
        scope.launch {
            try {
                val currentState = withContext(Dispatchers.IO) {
                    UpdateDownloader.queryDownloadState(context, releaseTag)
                }
                downloadState = currentState
                if (currentState == UpdateDownloadState.ReadyToInstall ||
                    currentState is UpdateDownloadState.Downloading
                ) return@launch

                if (!allowOverRoaming &&
                    UpdateNetworkPolicy.currentStatus(context) == UpdateNetworkStatus.ROAMING_CONFIRMATION_REQUIRED
                ) {
                    val bytes = release.assets.firstOrNull { it.downloadUrl == url }?.size ?: 0L
                    roamingPrompt = UpdateRoamingPrompt(
                        versionName = release.versionName,
                        downloadSize = if (bytes > 0) formatFileSize(bytes)
                            else context.getString(R.string.storage_size_unknown),
                    )
                    return@launch
                }

                UpdateDownloader.enqueueUpdate(
                    context,
                    url,
                    release.versionName,
                    releaseTag = releaseTag,
                    allowOverRoaming = allowOverRoaming,
                )
                downloadState = withContext(Dispatchers.IO) {
                    UpdateDownloader.queryDownloadState(context, releaseTag)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.tag("Updater").w(error, "Could not start update download")
                actionError = R.string.update_download_failed
            } finally {
                startingDownload = false
            }
        }
    }

    LaunchedEffect(downloadOnOpen) {
        if (downloadOnOpen) requestDownload()
    }

    roamingPrompt?.let { prompt ->
        UpdateRoamingDialog(
            prompt = prompt,
            onDownloadNow = {
                roamingPrompt = null
                requestDownload(allowOverRoaming = true)
            },
            onWaitForWifi = { roamingPrompt = null },
        )
    }

    Spacer(Modifier.height(8.dp))
    StarSoundFolioPrimaryButton(
        prominent = true,
        onClick = {
            actionError = null
            when (downloadState) {
                UpdateDownloadState.ReadyToInstall -> {
                    if (UpdateDownloader.canInstallPackages(context)) {
                        openInstaller()
                    } else {
                        waitingForPermission = true
                        runCatching { installPermission.launch(UpdateDownloader.installPermissionIntent(context)) }
                            .onFailure {
                                Timber.tag("Updater").w(it, "Could not open installation settings")
                                waitingForPermission = false
                                actionError = R.string.update_install_open_failed
                            }
                    }
                }
                is UpdateDownloadState.Downloading -> Unit
                else -> requestDownload()
            }
        },
        enabled = !startingDownload && !waitingForPermission && when (downloadState) {
            UpdateDownloadState.ReadyToInstall -> true
            is UpdateDownloadState.Downloading -> false
            else -> downloadUrl != null
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
    ) {
        Text(
            when (val state = downloadState) {
                UpdateDownloadState.ReadyToInstall -> stringResource(R.string.update_action_install_update)
                is UpdateDownloadState.Downloading ->
                    stringResource(R.string.update_state_downloading_percent, state.progressPercent)
                is UpdateDownloadState.Failed -> stringResource(R.string.update_action_retry)
                UpdateDownloadState.Idle -> stringResource(
                    if (startingDownload) R.string.update_state_starting_download else R.string.update_action_download,
                )
            },
        )
    }

}
