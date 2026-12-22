/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.music.R
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.ui.utils.rememberReducedMotion

data class LinkSegment(
    val text: String,
    val url: String? = null,
)

@Composable
fun ExpandableText(
    text: String = "",
    runs: List<LinkSegment>? = null,
    modifier: Modifier = Modifier,
    collapsedMaxLines: Int = 3,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var hasOverflow by rememberSaveable { mutableStateOf(false) }
    val linkColor = MaterialTheme.colorScheme.onBackground
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant

    val annotatedText: AnnotatedString = remember(text, runs, linkColor) {
        if (runs.isNullOrEmpty()) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                runs.forEach { segment ->
                    if (segment.url != null) {
                        withLink(
                            LinkAnnotation.Url(
                                segment.url,
                                TextLinkStyles(style = SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold)),
                            ),
                        ) {
                            append(segment.text)
                        }
                    } else {
                        append(segment.text)
                    }
                }
            }
        }
    }

    val reducedMotion = rememberReducedMotion()
    Column(modifier = if (reducedMotion) modifier else modifier.animateContentSize()) {
        Text(
            text = annotatedText,
            style = MaterialTheme.typography.bodyMedium.copy(color = bodyColor),
            maxLines = if (isExpanded) Int.MAX_VALUE else collapsedMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                hasOverflow = result.hasVisualOverflow || result.lineCount > collapsedMaxLines
            },
        )
        if (hasOverflow) {
            StarSoundFolioTertiaryButton(
                label = stringResource(if (isExpanded) R.string.show_less else R.string.show_more),
                icon = if (isExpanded) R.drawable.expand_less else R.drawable.expand_more,
                onClick = { isExpanded = !isExpanded },
            )
        }
    }
}
