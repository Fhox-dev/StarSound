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
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.metrolist.music.R
import com.metrolist.music.constants.AccountCustomPhotoPathKey
import com.metrolist.music.utils.dataStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfilePhotoScreen(navController: NavController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var launched by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    fun close() { navController.navigateUp() }
    fun failed() {
        android.widget.Toast.makeText(context, R.string.account_profile_photo_error, android.widget.Toast.LENGTH_SHORT).show()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) close() else selected = uri
    }
    LaunchedEffect(selected) {
        val uri = selected
        if (uri != null) {
            bitmap = withContext(Dispatchers.IO) { runCatching { decodeProfilePhoto(context, uri) }.getOrNull() }
            if (bitmap == null) {
                failed()
                close()
            }
        } else if (!launched) {
            launched = true
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    bitmap?.let { image ->
        ProfilePhotoCropper(
            bitmap = image,
            onCancel = { close() },
            onDone = { cropped ->
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val photo = saveProfilePhoto(context, cropped)
                        var previous: String? = null
                        context.dataStore.edit {
                            previous = it[AccountCustomPhotoPathKey]
                            it[AccountCustomPhotoPathKey] = photo.absolutePath
                        }
                        previous?.let { path ->
                            runCatching { File(path).takeIf { it.parentFile == photo.parentFile && it != photo }?.delete() }
                        }
                    }.isSuccess
                }
                if (saved) close() else failed()
            },
            modifier = Modifier.fillMaxSize(),
        )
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
    target.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) }
    return target
}
