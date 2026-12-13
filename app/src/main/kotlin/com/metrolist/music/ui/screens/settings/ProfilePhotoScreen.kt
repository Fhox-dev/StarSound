/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AccountCustomPhotoPathKey
import com.metrolist.music.ui.component.EditableAccountAvatar
import com.metrolist.music.ui.component.IrideFolioPrimaryButton
import com.metrolist.music.ui.component.IrideFolioSecondaryButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.HomeViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfilePhotoScreen(navController: NavController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val (customPhotoPath, setCustomPhotoPath) = rememberPreference(AccountCustomPhotoPathKey, "")
    val homeViewModel: HomeViewModel = hiltViewModel()
    val remotePhoto by homeViewModel.accountImageUrl.collectAsStateWithLifecycle()
    var savingPhoto by remember { mutableStateOf(false) }
    var failedToSave by remember { mutableStateOf(false) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedBitmap) {
        if (selectedBitmap != null) {
            cropperBitmap = selectedBitmap
        } else {
            delay(180)
            cropperBitmap = null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            savingPhoto = true
            failedToSave = false
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching { decodeProfilePhoto(context, uri) }.getOrNull()
                }
                savingPhoto = false
                if (bitmap == null) {
                    failedToSave = true
                } else {
                    selectedBitmap = bitmap
                }
            }
        }
    }

    val photoModel: Any? = when {
        customPhotoPath.isNotBlank() && File(customPhotoPath).isFile -> File(customPhotoPath)
        !remotePhoto.isNullOrBlank() -> remotePhoto
        else -> null
    }

    Box(Modifier.fillMaxSize()) {
        IridePageLayout(
            titleRes = R.string.account_profile_photo,
            state = listState,
            contentHorizontalPadding = 20.dp,
            bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            showTopBar = !gestureNavigationEnabled(),
            navigationIcon = if (gestureNavigationEnabled()) null else ({
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.back))
                }
            }),
        ) {
            item(key = "account_profile_photo") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Spacer(Modifier.height(16.dp))
                    Box(contentAlignment = Alignment.Center) {
                        EditableAccountAvatar(
                            imageModel = photoModel,
                            size = 132.dp,
                            onClick = { if (!savingPhoto) picker.launch(arrayOf("image/*")) },
                        )
                    }
                    Text(
                        text = stringResource(R.string.account_profile_photo_description),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = IBMPlexMonoFontFamily),
                        color = MaterialTheme.colorScheme.textSecondary,
                    )
                    IrideFolioPrimaryButton(
                        onClick = { picker.launch(arrayOf("image/*")) },
                        enabled = !savingPhoto,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.account_profile_photo_choose),
                            color = MaterialTheme.colorScheme.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (customPhotoPath.isNotBlank()) {
                        IrideFolioSecondaryButton(
                            onClick = {
                                val oldPath = customPhotoPath
                                setCustomPhotoPath("")
                                scope.launch(Dispatchers.IO) {
                                    runCatching {
                                        val directory = File(context.filesDir, "profile-photos")
                                        File(oldPath).takeIf { it.parentFile?.canonicalFile == directory.canonicalFile }?.delete()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.account_profile_photo_remove))
                        }
                    }
                    if (failedToSave) {
                        Text(
                            text = stringResource(R.string.account_profile_photo_error),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedBitmap != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 5 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 7 },
        ) {
            cropperBitmap?.let { bitmap ->
                ProfilePhotoCropper(
                    bitmap = bitmap,
                    onCancel = { selectedBitmap = null },
                    onSelectNewImage = { picker.launch(arrayOf("image/*")) },
                    onDone = { croppedBitmap ->
                        savingPhoto = true
                        val newPhoto = withContext(Dispatchers.IO) {
                            runCatching { saveProfilePhoto(context, croppedBitmap) }.getOrNull()
                        }
                        savingPhoto = false
                        if (newPhoto == null) {
                            failedToSave = true
                        } else {
                            val oldPath = customPhotoPath
                            setCustomPhotoPath(newPhoto.absolutePath)
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val directory = File(context.filesDir, "profile-photos")
                                    File(oldPath).takeIf { it.parentFile?.canonicalFile == directory.canonicalFile }?.delete()
                                }
                            }
                            selectedBitmap = null
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun decodeProfilePhoto(context: android.content.Context, uri: Uri): Bitmap {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    val maxDimension = 2048
    if (bitmap.width <= maxDimension && bitmap.height <= maxDimension) return bitmap
    val scale = maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
    return Bitmap.createScaledBitmap(
        bitmap,
        (bitmap.width * scale).toInt(),
        (bitmap.height * scale).toInt(),
        true,
    )
}

private fun saveProfilePhoto(context: android.content.Context, bitmap: Bitmap): File {
    val directory = File(context.filesDir, "profile-photos").apply { mkdirs() }
    val target = File(directory, "avatar-${System.currentTimeMillis()}.jpg")
    target.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output) }
    return target
}
