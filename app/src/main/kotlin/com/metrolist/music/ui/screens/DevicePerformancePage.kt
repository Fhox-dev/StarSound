package com.metrolist.music.ui.screens

import android.app.ActivityManager
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.metrolist.music.ui.utils.formatFileSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.FolioDeviceProfile
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.screens.performance.SharedDevicePerformancePage
import com.metrolist.music.ui.screens.performance.performancePreviewLoadTarget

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
    val english = englishResources()
    val context = LocalContext.current
    val deviceMemory = remember(context) {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(info)
        info.totalMem.takeIf { it > 0L }?.let(::formatFileSize)
    }
    val visible = LocalExperienceVisible.current
    val reducedMotion = rememberReducedMotion()
    SharedDevicePerformancePage(
        visible = visible,
        reducedMotion = reducedMotion,
        targetLoad = performancePreviewLoadTarget(fullMotion, device.lowRam),
        fullMotion = fullMotion,
        onFullMotionChange = onFullMotionChange,
        title = english.getString(R.string.onboarding_performance_title),
        description = english.getString(
            when {
                detectedScrollJank -> R.string.home_performance_scroll_body
                device.lowRam -> R.string.onboarding_performance_memory_body
                else -> R.string.onboarding_performance_system_body
            },
        ),
        loadLabel = english.getString(
            if (detectedScrollJank) R.string.home_performance_graphics_load
            else R.string.onboarding_performance_load,
        ),
        fullMotionLabel = english.getString(R.string.onboarding_performance_full),
        applyInsets = applyInsets,
        details = {
            deviceMemory?.let {
                Text(
                    english.getString(R.string.storage_device_memory, it),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.textSecondary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            if (!detectedScrollJank && device.lowRam && !device.supportsFullMotion) {
                Text(
                    english.getString(R.string.onboarding_performance_system_hint),
                    color = MaterialTheme.colorScheme.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        },
        actions = {
            ExperienceButton(english.getString(R.string.onboarding_continue), onNext, enabled = continueEnabled)
            if (saveFailed) {
                Text(english.getString(R.string.experience_save_failed), color = MaterialTheme.colorScheme.textSecondary)
            }
        },
    )
}
