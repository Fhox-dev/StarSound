package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.screens.englishResources
import androidx.compose.ui.unit.dp
import com.metrolist.music.R

data class UpdateRoamingPrompt(
    val versionName: String,
    val downloadSize: String,
)

@Composable
fun UpdateRoamingDialog(
    prompt: UpdateRoamingPrompt,
    onDownloadNow: () -> Unit,
    onWaitForWifi: () -> Unit,
) {
    val english = englishResources()
    StarSoundFolioAlertDialog(
        onDismissRequest = onWaitForWifi,
        title = { Text(english.getString(R.string.update_roaming_title)) },
        text = {
            Column {
                Text(english.getString(R.string.update_roaming_message, prompt.versionName, prompt.downloadSize))
                Spacer(Modifier.height(8.dp))
                Text(english.getString(R.string.update_roaming_question))
            }
        },
        confirmButton = {
            StarSoundFolioPrimaryButton(onClick = onDownloadNow) {
                Text(english.getString(R.string.update_roaming_download_now))
            }
        },
        dismissButton = {
            StarSoundFolioSecondaryButton(onClick = onWaitForWifi) {
                Text(english.getString(R.string.update_roaming_wait_wifi))
            }
        },
    )
}
