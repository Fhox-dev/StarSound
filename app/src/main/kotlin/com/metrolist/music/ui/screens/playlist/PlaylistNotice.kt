package com.metrolist.music.ui.screens.playlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R
import com.metrolist.music.ui.component.StarSoundFolio

@Composable
internal fun PlaylistNotice(text: AnnotatedString, warning: Boolean = false) {
    PlaylistEditorialDescription(text, warning = warning)
}

@Composable
internal fun PlaylistEditorialDescription(text: AnnotatedString, warning: Boolean = false) {
    var expanded by rememberSaveable(text.text) { mutableStateOf(false) }
    var canExpand by remember(text.text) { mutableStateOf(false) }
    var collapsedText by remember(text.text) { mutableStateOf(text) }
    val moreLabel = stringResource(R.string.playlist_description_more)
    val lessLabel = stringResource(R.string.playlist_description_less)
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold),
    )
    val displayText = remember(text, expanded, canExpand, collapsedText, moreLabel, lessLabel, linkStyles) {
        buildAnnotatedString {
            append(if (expanded || !canExpand) text else collapsedText)
            if (expanded) {
                append(" ")
                withLink(LinkAnnotation.Clickable("playlist_description_less", linkStyles) { expanded = false }) {
                    append(lessLabel)
                }
            } else if (canExpand) {
                append("… ")
                withLink(LinkAnnotation.Clickable("playlist_description_more", linkStyles) { expanded = true }) {
                    append(moreLabel)
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = StarSoundFolio.HorizontalPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (warning) Icon(
            painterResource(R.drawable.warning),
            contentDescription = null,
            tint = Color(0xFFFF9F32),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White.copy(alpha = 0.76f),
                lineHeight = 18.sp,
            ),
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            onTextLayout = { layout ->
                if (!expanded && !canExpand && layout.hasVisualOverflow && layout.lineCount >= 2) {
                    var end = (layout.getLineEnd(1, visibleEnd = true) - (moreLabel.length * 2 + 3))
                        .coerceAtLeast(layout.getLineStart(1))
                        .coerceAtMost(text.length)
                    while (end > 0 && text.text[end - 1].isWhitespace()) end--
                    collapsedText = text.subSequence(0, end)
                    canExpand = true
                }
            },
        )
    }
}
