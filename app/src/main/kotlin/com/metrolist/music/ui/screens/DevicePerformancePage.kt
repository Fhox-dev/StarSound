package com.metrolist.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.FolioDeviceProfile
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.screens.performance.SharedMemoryLoadCard

@Composable
internal fun DevicePerformancePage(
    device: FolioDeviceProfile,
    fullMotion: Boolean,
    onFullMotionChange: (Boolean) -> Unit,
    onNext: () -> Unit,
    applyInsets: Boolean = true,
    continueEnabled: Boolean = true,
    saveFailed: Boolean = false,
    detectedScrollJank: Boolean = false,
) {
    val visible = LocalExperienceVisible.current
    val reducedMotion = rememberReducedMotion()
    val target = when {
        !fullMotion -> 0.28f
        device.lowRam -> 0.94f
        else -> 0.66f
    }
    val load = remember { Animatable(0f) }
    LaunchedEffect(visible, target, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) load.snapTo(target)
        else load.animateTo(target, tween(650, easing = IrideMotion.EaseOutQuart))
    }

    ExperiencePage(
        title = stringResource(R.string.onboarding_performance_title),
        description = stringResource(
            when {
                detectedScrollJank -> R.string.home_performance_scroll_body
                device.lowRam -> R.string.onboarding_performance_memory_body
                else -> R.string.onboarding_performance_system_body
            },
        ),
        illustration = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SharedMemoryLoadCard(
                    load = load.value,
                    fullMotion = fullMotion,
                    onFullMotionChange = onFullMotionChange,
                    loadLabel = stringResource(
                        if (detectedScrollJank) R.string.home_performance_graphics_load
                        else R.string.onboarding_performance_load,
                    ),
                    fullMotionLabel = stringResource(R.string.onboarding_performance_full),
                )
            }
        },
        applyInsets = applyInsets,
        details = {
            if (!detectedScrollJank && device.lowRam && !device.supportsFullMotion) {
                Text(
                    stringResource(R.string.onboarding_performance_system_hint),
                    color = MaterialTheme.colorScheme.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        },
        actions = {
            ExperienceButton(stringResource(R.string.onboarding_continue), onNext, enabled = continueEnabled)
            if (saveFailed) {
                Text(stringResource(R.string.experience_save_failed), color = MaterialTheme.colorScheme.textSecondary)
            }
        },
    )
}
