package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily

/** Common title/artwork arrangement; the platform adapter supplies the artwork renderer. */
@Composable
fun SharedGeneratedPlaylistHeader(
    title: String,
    metadataLine: String,
    artwork: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    metadataModifier: Modifier = Modifier,
) {
    val coverShape = CollectionArtworkShape
    Column(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = IrideDesignTokens.FolioHorizontalPadding)
            .padding(
                top = IrideDesignTokens.GeneratedPlaylistTopPadding,
                bottom = IrideDesignTokens.GeneratedPlaylistBottomPadding,
            ),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val coverModifier = Modifier.size(IrideDesignTokens.GeneratedPlaylistArtworkSize).shadow(
                IrideDesignTokens.GeneratedPlaylistArtworkShadow,
                coverShape,
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            )
            artwork(coverModifier)
        }
        Spacer(Modifier.height(IrideDesignTokens.GeneratedPlaylistTitleGap))
        IrideCollectionTitle(title = title, modifier = titleModifier)
        Spacer(Modifier.height(IrideDesignTokens.GeneratedPlaylistMetadataGap))
        Text(
            text = metadataLine,
            style = TextStyle(
                fontFamily = IBMPlexMonoFontFamily,
                fontSize = IrideDesignTokens.GeneratedPlaylistMetadataFontSize,
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            modifier = metadataModifier.fillMaxWidth(),
        )
    }
}
