package com.metrolist.music.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.ThumbnailCornerRadius
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textSecondary
import sv.lib.squircleshape.SquircleShape

/** One quiet destination picker for both library tracks and imported tracks. */
@Composable
fun StarSoundFolioPlaylistPicker(
    playlists: List<Playlist>,
    containingSong: Set<String>,
    busy: Boolean = false,
    failed: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onSelect: (Playlist) -> Unit,
) {
    var query by remember { mutableStateOf(TextFieldValue()) }
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val editableById = remember(playlists) {
        playlists.filter { it.playlist.isEditable }.associateBy { it.id }
    }
    // Saving updates lastUpdateTime while the picker is still open.
    val orderedIds = remember(editableById.keys) {
        editableById.values.sortedWith(
            compareByDescending<Playlist> { it.playlist.lastUpdateTime ?: it.playlist.createdAt }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.playlist.name },
        ).map { it.id }
    }
    val visible = remember(editableById, orderedIds, query.text) {
        val search = query.text.trim()
        orderedIds.mapNotNull(editableById::get)
            .filter { it.playlist.name.contains(search, ignoreCase = true) }
    }
    StarSoundFolioDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        backGestureEnabled = !busy,
    ) {
        Column(
            Modifier.heightIn(max = StarSoundFolio.PlaylistPickerMaxHeight)
                .imePadding()
                .padding(top = StarSoundFolio.DialogContentPadding),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = StarSoundFolio.HorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.playlist_picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(StarSoundFolio.ShelfSelectorIconSize),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.textSecondary,
                    )
                }
                IrideOutlineIconButton(
                    onClick = onDismiss,
                    icon = R.drawable.close,
                    contentDescription = stringResource(R.string.playlist_picker_close),
                    iconSize = StarSoundFolio.CollectionActionIconSize,
                    enabled = !busy,
                )
            }
            StarSoundFolioSecondaryButton(
                onClick = onCreate,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = StarSoundFolio.HorizontalPadding,
                    vertical = StarSoundFolio.DialogSectionSpacing,
                ),
            ) {
                Icon(painterResource(R.drawable.add), null, Modifier.size(StarSoundFolio.CollectionActionIconSize))
                Spacer(Modifier.size(StarSoundFolio.DialogActionSpacing))
                Text(stringResource(R.string.playlist_draft_title))
            }
            if (editableById.size > 6) {
                StarSoundFolioCollectionSearchBox(
                    query = query,
                    onQueryChange = { if (!busy) query = it },
                    placeholderText = stringResource(R.string.playlist_picker_search),
                    focusRequester = focus,
                    onFocusChanged = {},
                    onSearch = {},
                    onClear = { if (!busy) query = TextFieldValue() },
                    modifier = Modifier.padding(horizontal = StarSoundFolio.HorizontalPadding),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().starSoundFolioGestures(listState),
                overscrollEffect = null,
                contentPadding = PaddingValues(vertical = StarSoundFolio.DialogActionSpacing),
            ) {
                if (failed) {
                    item(key = "playlist_add_error") {
                        Text(
                            stringResource(R.string.playlist_picker_add_error),
                            modifier = Modifier.padding(StarSoundFolio.HorizontalPadding),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.textSecondary,
                        )
                    }
                }
                items(visible, key = { it.id }) { playlist ->
                    ListItem(
                        title = playlist.playlist.name,
                        subtitle = {
                            Text(
                                pluralStringResource(R.plurals.playlist_draft_tracks, playlist.songCount, playlist.songCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.textSecondary,
                            )
                        },
                        thumbnailContent = {
                            PlaylistThumbnail(
                                title = playlist.title,
                                thumbnailUrl = playlist.playlist.thumbnailUrl,
                                thumbnails = playlist.songThumbnails.filterNotNull(),
                                hasItems = playlist.songCount > 0 || (playlist.playlist.remoteSongCount ?: 0) > 0,
                                playlistId = playlist.playlist.browseId ?: playlist.id,
                                size = ListThumbnailSize,
                                shape = SquircleShape(ThumbnailCornerRadius, cornerSmoothing = 0.5f),
                                softBorder = true,
                            )
                        },
                        trailingContent = {
                            Box(Modifier.size(StarSoundFolio.CollectionActionTouchTargetSize), contentAlignment = Alignment.Center) {
                                if (playlist.id in containingSong) {
                                    Icon(painterResource(R.drawable.check), stringResource(R.string.playlist_picker_contains),
                                        Modifier.size(StarSoundFolio.CollectionActionIconSize))
                                }
                            }
                        },
                        modifier = Modifier.clickable(enabled = !busy) { onSelect(playlist) },
                    )
                }
                if (visible.isEmpty() && query.text.isNotBlank()) {
                    item {
                        Text(
                            stringResource(R.string.playlist_picker_no_results),
                            modifier = Modifier.padding(StarSoundFolio.HorizontalPadding),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.textSecondary,
                        )
                    }
                }
            }
        }
    }
}
