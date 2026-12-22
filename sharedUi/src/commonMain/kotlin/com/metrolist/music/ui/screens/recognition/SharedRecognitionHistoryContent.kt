package com.metrolist.music.ui.screens.recognition

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

data class RecognitionHistoryRowPresentation(
    val key: String,
    val title: String,
    val artist: String,
    val recognizedAtLabel: String,
    val coverArtUrl: String?,
)

/** Shared empty state and list layout; hosts provide localized text, date labels, and image loading. */
fun LazyListScope.sharedRecognitionHistoryContent(
    rows: List<RecognitionHistoryRowPresentation>,
    emptyLabel: String,
    emptyIcon: Painter,
    deleteIcon: Painter,
    deleteContentDescription: String,
    artworkContent: @Composable (RecognitionHistoryRowPresentation, Modifier) -> Unit,
    itemModifier: @Composable (RecognitionHistoryRowPresentation) -> Modifier = { Modifier },
    onItemClick: (RecognitionHistoryRowPresentation) -> Unit,
    onDelete: (RecognitionHistoryRowPresentation) -> Unit,
) {
    if (rows.isEmpty()) {
        item(key = "empty_recognition_history") {
            Box(
                modifier = Modifier.fillParentMaxHeight(0.75f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = emptyIcon,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = emptyLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        items(rows, key = { "recognition_${it.key}" }) { row ->
            SharedRecognitionHistoryItem(
                title = row.title,
                artist = row.artist,
                recognizedAtLabel = row.recognizedAtLabel,
                deleteIcon = deleteIcon,
                deleteContentDescription = deleteContentDescription,
                modifier = itemModifier(row),
                artworkContent = { artworkModifier -> artworkContent(row, artworkModifier) },
                onClick = { onItemClick(row) },
                onDelete = { onDelete(row) },
            )
        }
    }
}
