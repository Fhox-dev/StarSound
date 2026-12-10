package com.metrolist.music.ui.screens.search

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.input.TextFieldState
import com.metrolist.music.ui.utils.rememberReducedMotion

@Composable
internal fun SearchTextField(
    state: TextFieldState,
    editing: Boolean,
    confirmationCursorVisible: Boolean,
    textStyle: TextStyle,
    placeholder: String,
    placeholderStyle: TextStyle,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    IrideSearchTextField(
        state = state,
        editing = editing,
        confirmationCursorVisible = confirmationCursorVisible,
        textStyle = textStyle,
        placeholder = { Text(placeholder, style = placeholderStyle, maxLines = 1) },
        onSubmit = onSubmit,
        reducedMotion = rememberReducedMotion(),
        modifier = modifier,
    )
}
