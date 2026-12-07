package com.metrolist.music.ui.player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.metrolist.music.R
import com.metrolist.music.constants.ShowExplicitBadgeKey
import com.metrolist.music.utils.rememberPreference

private const val ExplicitBadgeInlineId = "explicitBadge"

@Composable
internal fun ExplicitBadgeText(
    title: String,
    explicit: Boolean,
    modifier: Modifier = Modifier,
    color: Color,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val showExplicitBadge by rememberPreference(ShowExplicitBadgeKey, defaultValue = false)
    val showBadge = explicit && showExplicitBadge
    val annotatedTitle =
        remember(title, showBadge) {
            buildAnnotatedString {
                append(title)
                if (showBadge) {
                    append(" ")
                    appendInlineContent(ExplicitBadgeInlineId, "\uFFFC")
                }
            }
        }
    val badgePainter = painterResource(R.drawable.explicit)
    val inlineContent =
        remember(badgePainter, color, showBadge) {
            if (showBadge) {
                mapOf(
                    ExplicitBadgeInlineId to
                        InlineTextContent(
                            placeholder =
                                Placeholder(
                                    width = 0.82.em,
                                    height = 0.82.em,
                                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                                ),
                        ) {
                            Icon(
                                painter = badgePainter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                )
            } else {
                emptyMap()
            }
        }

    Text(
        text = annotatedTitle,
        inlineContent = inlineContent,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}
