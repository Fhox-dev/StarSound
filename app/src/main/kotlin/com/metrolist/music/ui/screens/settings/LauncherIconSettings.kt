package com.metrolist.music.ui.screens.settings

import android.app.Activity
import android.graphics.drawable.AdaptiveIconDrawable
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import com.metrolist.music.R
import com.metrolist.music.constants.LauncherIconReturnKey
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.LocalStarSoundFolioPressIndication
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.utils.IconUtils
import com.metrolist.music.utils.LauncherIcon
import com.metrolist.music.utils.dataStore
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val launcherPreviewSize = 58.dp
private val launcherPreviewShape = FolioShape(19.dp)

@Composable
internal fun launcherIconSettingsItem(activity: Activity) = Material3SettingsItem(
    icon = painterResource(R.drawable.palette),
    title = { Text(stringResource(R.string.launcher_icon_title)) },
    bottomContent = { LauncherIconPicker(activity) },
)

@Composable
private fun LauncherIconPicker(activity: Activity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember(context) { mutableStateOf(IconUtils.currentIcon(context)) }
    var changingIcon by remember { mutableStateOf(false) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selected.ordinal - 1).coerceAtLeast(0))
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .rubberBandOverscroll(Orientation.Horizontal, listState)
            .selectableGroup(),
        state = listState,
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = StarSoundFolio.SettingsRowHorizontalPadding,
            end = StarSoundFolio.SettingsRowHorizontalPadding,
            bottom = 14.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(LauncherIcon.entries, key = { it.name }) { icon ->
            val isSelected = icon == selected
            val interactionSource = remember(icon) { MutableInteractionSource() }
            val colorLabel = stringResource(icon.label)
            val label = if (icon.isOriginalStar) {
                stringResource(R.string.launcher_icon_original_variant, colorLabel)
            } else {
                colorLabel
            }
            val preview = remember(context, icon) {
                ContextCompat.getDrawable(context, icon.resource) as AdaptiveIconDrawable
            }
            Box(
                modifier = Modifier
                    .size(launcherPreviewSize)
                    .clip(launcherPreviewShape)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = LocalStarSoundFolioPressIndication.current,
                        role = Role.RadioButton,
                        onClick = {
                            if (changingIcon) return@selectable
                            changingIcon = true
                            scope.launch {
                                try {
                                    if (IconUtils.isOnlyActive(context, icon)) return@launch
                                    // Save the return destination before changing the launcher alias.
                                    context.dataStore.edit { it[LauncherIconReturnKey] = icon.name }
                                    IconUtils.setIcon(context, icon)
                                    selected = icon
                                    ActivityCompat.recreate(activity)
                                } catch (error: Exception) {
                                    when (error) {
                                        is IOException, is IllegalArgumentException, is SecurityException -> {
                                            selected = IconUtils.currentIcon(context)
                                            Toast.makeText(context, R.string.launcher_icon_error, Toast.LENGTH_SHORT).show()
                                        }
                                        else -> throw error
                                    }
                                } finally {
                                    changingIcon = false
                                }
                            }
                        },
                    )
                    .semantics { contentDescription = label }
                    .then(
                        if (isSelected) Modifier.border(2.dp, Color.White, launcherPreviewShape)
                        else Modifier,
                    ),
            ) {
                Canvas(Modifier.matchParentSize()) {
                    // Android positions the adaptive layers within the viewport. The preview supplies its own mask.
                    preview.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                    drawIntoCanvas { canvas ->
                        preview.background.draw(canvas.nativeCanvas)
                        preview.foreground.draw(canvas.nativeCanvas)
                    }
                }
            }
        }
    }
}
