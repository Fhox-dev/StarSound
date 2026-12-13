/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.metrolist.music.R

@Composable
fun AutoResizingText(text: String, modifier: Modifier = Modifier, style: TextStyle) {
    com.metrolist.music.ui.screens.wrapped.components.AutoResizingText(text, modifier, style)
}

@Composable
fun WrappedIntro(onNext: () -> Unit) {
    SharedWrappedIntroScreen(
        year = stringResource(R.string.wrapped_year),
        title = stringResource(R.string.wrapped_intro_title),
        subtitle = stringResource(R.string.wrapped_intro_subtitle),
        buttonLabel = stringResource(R.string.wrapped_intro_button),
        logo = { modifier ->
            Icon(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = stringResource(R.string.wrapped_logo_content_description),
                modifier = modifier,
            )
        },
        onNext = onNext,
    )
}
