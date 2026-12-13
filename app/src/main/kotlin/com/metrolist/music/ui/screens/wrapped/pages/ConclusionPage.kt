package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R

@Composable
fun ConclusionPage(onClose: () -> Unit) {
    SharedWrappedConclusionPage(
        logoContentDescription = stringResource(R.string.wrapped_logo_content_description),
        thankYouText = stringResource(R.string.wrapped_thank_you),
        specialThanksText = stringResource(R.string.wrapped_special_thanks),
        closeLabel = stringResource(R.string.wrapped_close),
        logo = { modifier, contentDescription ->
            Icon(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = contentDescription,
                modifier = modifier,
                tint = Color.White,
            )
        },
        onClose = onClose,
    )
}
