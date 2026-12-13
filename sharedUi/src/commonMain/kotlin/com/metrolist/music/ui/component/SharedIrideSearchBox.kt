package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.IrideShapes
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary

/** Common Folio search field; platform adapters supply artwork and the clear-action label. */
@Composable
fun SharedIrideSearchBox(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    placeholderText: String,
    focusRequester: FocusRequester,
    onFocusChanged: (FocusState) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    searchIcon: Painter,
    clearIcon: Painter,
    clearDescription: String,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val textColor = MaterialTheme.colorScheme.textPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IrideDesignTokens.CollectionSearchBoxHeight)
            .sharedFolioInputSurface()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                focusRequester.requestFocus()
                keyboardController?.show()
            },
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(
                start = IrideDesignTokens.CollectionSearchBoxLeadingPadding,
                end = IrideDesignTokens.CollectionSearchBoxTrailingPadding,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = searchIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.textSecondary,
                modifier = Modifier.padding(end = IrideDesignTokens.CollectionSearchIconGap)
                    .size(IrideDesignTokens.CollectionSearchIconSize),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).focusRequester(focusRequester).onFocusChanged(onFocusChanged),
                textStyle = TextStyle(
                    color = textColor.copy(alpha = IrideDesignTokens.CollectionSearchTextOpacity),
                    fontFamily = IBMPlexMonoFontFamily,
                    fontSize = IrideDesignTokens.CollectionSearchFontSize,
                ),
                cursorBrush = SolidColor(textColor),
                singleLine = true,
                decorationBox = { innerTextField ->
                    if (query.text.isEmpty()) Text(text = placeholderText, style = sharedIrideSearchLabelStyle())
                    innerTextField()
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            )
            if (query.text.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        painter = clearIcon,
                        contentDescription = clearDescription,
                        tint = MaterialTheme.colorScheme.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.sharedFolioInputSurface(): Modifier =
    clip(IrideShapes.Controls).background(MaterialTheme.colorScheme.fillSubtle)

@Composable
private fun sharedIrideSearchLabelStyle() = TextStyle(
    color = MaterialTheme.colorScheme.textSecondary,
    fontFamily = IBMPlexMonoFontFamily,
    fontSize = IrideDesignTokens.CollectionSearchFontSize,
)
