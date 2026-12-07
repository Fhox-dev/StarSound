package com.metrolist.music.ui.player

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.theme.InterFontFamily

@Composable
internal fun IrideArtistText(
    mediaMetadata: MediaMetadata,
    color: Color,
    fontSize: TextUnit,
    onArtistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = InterFontFamily,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    onArtistSearch: ((String) -> Unit)? = null,
) {
    val openArtist by rememberUpdatedState(onArtistClick)
    val searchArtist by rememberUpdatedState(onArtistSearch)
    val canSearch = onArtistSearch != null
    val annotated = remember(mediaMetadata.artists, canSearch) {
        buildAnnotatedString {
            val styles = TextLinkStyles(pressedStyle = SpanStyle(textDecoration = TextDecoration.Underline))
            mediaMetadata.artists.forEachIndexed { index, artist ->
                val artistId = artist.id?.takeIf(String::isNotBlank)
                if (artistId != null || (canSearch && artist.name.isNotBlank())) {
                    withLink(LinkAnnotation.Clickable("artist_$index", styles) {
                        if (artistId != null) openArtist(artistId) else searchArtist?.invoke(artist.name)
                    }) { append(artist.name) }
                } else {
                    append(artist.name)
                }
                if (index != mediaMetadata.artists.lastIndex) append(", ")
            }
        }
    }

    Text(
        text = annotated,
        color = color,
        fontFamily = fontFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
