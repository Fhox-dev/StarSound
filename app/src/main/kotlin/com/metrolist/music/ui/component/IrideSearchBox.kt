/** Metrolist Project (C) 2026 | GPL-3.0 */
package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textSecondary

val IrideSearchBoxHeight = IrideDesignTokens.CollectionSearchBoxHeight

/** Android adapter supplies drawable resources and the localized clear-search label. */
@Composable
fun IrideSearchBox(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    placeholderText: String,
    focusRequester: FocusRequester,
    onFocusChanged: (FocusState) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SharedIrideSearchBox(
        query = query,
        onQueryChange = onQueryChange,
        placeholderText = placeholderText,
        focusRequester = focusRequester,
        onFocusChanged = onFocusChanged,
        onSearch = onSearch,
        onClear = onClear,
        searchIcon = painterResource(R.drawable.search),
        clearIcon = painterResource(R.drawable.close),
        clearDescription = stringResource(R.string.iride_clear_search),
        modifier = modifier,
    )
}

@Composable
internal fun IrideSearchAction(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IrideSearchBoxHeight)
            .starSoundFolioInputSurface()
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = irideSearchLabelStyle(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(painterResource(R.drawable.storage), null, tint = MaterialTheme.colorScheme.textSecondary)
    }
}

@Composable
internal fun Modifier.starSoundFolioInputSurface(): Modifier =
    clip(StarSoundFolio.ControlsShape).background(MaterialTheme.colorScheme.fillSubtle)

@Composable
private fun irideSearchLabelStyle() = TextStyle(
    color = MaterialTheme.colorScheme.textSecondary,
    fontFamily = IBMPlexMonoFontFamily,
    fontSize = IrideDesignTokens.CollectionSearchFontSize,
)
