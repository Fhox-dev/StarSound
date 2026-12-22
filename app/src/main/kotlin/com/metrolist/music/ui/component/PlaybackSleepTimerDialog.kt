package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R
import com.metrolist.music.constants.SleepTimerDefaultKey
import com.metrolist.music.constants.SleepTimerFadeOutKey
import com.metrolist.music.constants.SleepTimerStopAfterCurrentSongKey
import com.metrolist.music.playback.SleepTimer
import com.metrolist.music.utils.makeTimeString
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun PlaybackSleepTimerDialog(timer: SleepTimer, onDismiss: () -> Unit) {
    val defaultMinutes by rememberPreference(SleepTimerDefaultKey, 30f)
    val stopAfterCurrentSong by rememberPreference(SleepTimerStopAfterCurrentSongKey, false)
    val fadeOut by rememberPreference(SleepTimerFadeOutKey, false)
    var minutes by rememberSaveable(defaultMinutes) { mutableFloatStateOf(defaultMinutes.coerceIn(5f, 120f)) }
    val isActive = timer.isActive
    val triggerTime = timer.triggerTime
    val pauseWhenSongEnd = timer.pauseWhenSongEnd
    var timeLeft by remember(timer, triggerTime, pauseWhenSongEnd) {
        mutableLongStateOf(timer.remainingTimeMillis())
    }
    LaunchedEffect(timer, triggerTime, pauseWhenSongEnd) {
        while (timer.isActive) {
            timeLeft = timer.remainingTimeMillis()
            delay(1000L)
        }
    }

    DefaultDialog(
        onDismiss = onDismiss,
        title = { Text(stringResource(R.string.sleep_timer)) },
    ) {
        if (isActive) {
            Text(makeTimeString(timeLeft), style = MaterialTheme.typography.titleLarge)
        } else {
            val selectedMinutes = minutes.roundToInt()
            Text(
                pluralStringResource(R.plurals.minute, selectedMinutes, selectedMinutes),
                style = MaterialTheme.typography.titleLarge,
            )
            IrideSlider(
                value = minutes,
                onValueChange = { minutes = it },
                valueRange = 5f..120f,
                steps = (120 - 5) / 5 - 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            modifier = Modifier.padding(top = StarSoundFolio.DialogActionsTopSpacing),
            verticalArrangement = Arrangement.spacedBy(StarSoundFolio.DialogActionSpacing),
        ) {
            StarSoundFolioPrimaryButton(
                onClick = {
                    if (isActive) timer.clear()
                    else timer.start(minutes.roundToInt(), stopAfterCurrentSong, fadeOut)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (isActive) R.string.sleep_timer_stop else R.string.sleep_timer_start))
            }
            StarSoundFolioSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    }
}

private fun SleepTimer.remainingTimeMillis(): Long =
    when {
        pauseWhenSongEnd -> player.duration.coerceAtLeast(0L) - player.currentPosition.coerceAtLeast(0L)
        triggerTime >= 0L -> triggerTime - System.currentTimeMillis()
        else -> 0L
    }.coerceAtLeast(0L)
