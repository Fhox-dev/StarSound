/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton

import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Song
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.menu.NoteRatingStars
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(navController: NavController) {
    val database = LocalDatabase.current
    val albums by database.albumsWithNotes().collectAsState(initial = emptyList())
    val songs by database.songsWithNotes().collectAsState(initial = emptyList())

    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    val albumsListState = rememberLazyListState()
    val songsListState = rememberLazyListState()

    IridePageLayout(
        titleRes = R.string.notes_screen_title,
        state = if (tabIndex == 0) albumsListState else songsListState,
        showTopBar = true,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        contentHorizontalPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        bottomPadding =
            LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 32.dp,
    ) {
        item(key = "notes_tabs") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabColors =
                    SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.inverseSurface,
                        activeContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor =
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = tabColors,
                    label = {
                        Text(
                            text = stringResource(R.string.notes_tab_albums),
                            fontFamily = IBMPlexMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = tabColors,
                    label = {
                        Text(
                            text = stringResource(R.string.notes_tab_tracks),
                            fontFamily = IBMPlexMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }
        }
        if (tabIndex == 0) {
            if (albums.isEmpty()) {
                item(key = "empty_album_notes") {
                    EmptyNotesState(stringResource(R.string.notes_empty_albums))
                }
            } else {
                items(albums, key = { it.id }) { album ->
                    LongPressToDeleteNoteRow(
                        onDelete = {
                            database.query {
                                update(
                                    album.album.copy(
                                        noteTitle = null,
                                        noteRating = null,
                                        noteText = null,
                                    )
                                )
                            }
                        }
                    ) {
                        AlbumNoteRow(album)
                    }
                }
            }
        } else {
            if (songs.isEmpty()) {
                item(key = "empty_song_notes") {
                    EmptyNotesState(stringResource(R.string.notes_empty_tracks))
                }
            } else {
                items(songs, key = { it.id }) { song ->
                    LongPressToDeleteNoteRow(
                        onDelete = {
                            database.query {
                                update(
                                    song.song.copy(
                                        noteTitle = null,
                                        noteRating = null,
                                        noteText = null,
                                    )
                                )
                            }
                        }
                    ) {
                        SongNoteRow(song)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotesState(text: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(bottom = 80.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = IBMPlexMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        )
    }
}

@Composable
private fun LongPressToDeleteNoteRow(
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DefaultDialog(
            onDismiss = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.notes_delete_title)) },
            content = {
                Text(
                    text = stringResource(R.string.notes_delete_message),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                StarSoundFolioSecondaryButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
                StarSoundFolioPrimaryButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
        )
    }

    Box(
        modifier =
            Modifier.starSoundFolioCombinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {
                    showDeleteDialog = true
                },
            )
    ) {
        content()
    }
}

@Composable
private fun NoteRow(
    coverUrl: String?,
    title: String,
    author: String,
    noteTitle: String,
    noteRating: Float?,
    noteText: String,
) {
    SharedNoteRow(
        title = title,
        author = author,
        noteTitle = noteTitle,
        noteText = noteText,
        hasRating = noteRating != null,
        artworkContent = { artworkModifier ->
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = artworkModifier,
            )
        },
        ratingContent = { ratingModifier ->
            NoteRatingStars(rating = requireNotNull(noteRating), modifier = ratingModifier)
        },
    )
}

@Composable
private fun AlbumNoteRow(album: Album) {
    NoteRow(
        coverUrl = album.thumbnailUrl,
        title = album.title,
        author = album.artists.joinToString { it.name },
        noteTitle = album.album.noteTitle.orEmpty(),
        noteRating = album.album.noteRating,
        noteText = album.album.noteText.orEmpty(),
    )
}

@Composable
private fun SongNoteRow(song: Song) {
    NoteRow(
        coverUrl = song.thumbnailUrl,
        title = song.title,
        author = song.artists.joinToString { it.name },
        noteTitle = song.song.noteTitle.orEmpty(),
        noteRating = song.song.noteRating,
        noteText = song.song.noteText.orEmpty(),
    )
}
