package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily

/** Shared note card layout; artwork and the rating control remain platform supplied slots. */
@Composable
fun SharedNoteRow(
    title: String,
    author: String,
    noteTitle: String,
    noteText: String,
    artworkContent: @Composable (Modifier) -> Unit,
    ratingContent: @Composable (Modifier) -> Unit,
    hasRating: Boolean,
    modifier: Modifier = Modifier,
) {
    val cardShape = FolioShape(10.dp)
    Row(
        modifier = modifier.fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), cardShape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.width(76.dp)) {
            artworkContent(Modifier.size(76.dp).clip(FolioShape(6.dp)))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (noteTitle.isNotBlank()) {
                Text(
                    text = noteTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (hasRating) {
                ratingContent(Modifier.padding(top = if (noteTitle.isNotBlank()) 4.dp else 0.dp))
            }
            if (noteText.isNotBlank()) {
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.padding(
                        top = if (noteTitle.isNotBlank() || hasRating) 6.dp else 0.dp,
                    ),
                )
            }
        }
    }
}
