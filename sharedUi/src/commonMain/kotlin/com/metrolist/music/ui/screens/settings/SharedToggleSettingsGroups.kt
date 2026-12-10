package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.component.IrideSwitch
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem

data class ToggleSettingPresentation(
    val title: String,
    val checked: Boolean,
    val description: String? = null,
    val onCheckedChange: (Boolean) -> Unit,
)

data class ToggleSettingsGroupPresentation(
    val title: String,
    val items: List<ToggleSettingPresentation>,
)

/** Shared body renderer for groups of boolean settings. */
@Composable
fun SharedToggleSettingsGroups(
    groups: List<ToggleSettingsGroupPresentation>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        groups.forEach { group ->
            Material3SettingsGroup(
                title = group.title,
                items = group.items.map { setting ->
                    Material3SettingsItem(
                        title = { Text(setting.title) },
                        description = setting.description?.let { description ->
                            { Text(description) }
                        },
                        trailingContent = {
                            IrideSwitch(
                                checked = setting.checked,
                                onCheckedChange = setting.onCheckedChange,
                            )
                        },
                        onClick = { setting.onCheckedChange(!setting.checked) },
                    )
                },
            )
        }
    }
}
