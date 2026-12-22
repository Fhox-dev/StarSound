package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.ThumbnailCornerRadius
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.utils.makeTimeString
import com.metrolist.music.viewmodels.PlaylistDraftError
import com.metrolist.music.viewmodels.PlaylistDraftSection
import com.metrolist.music.viewmodels.PlaylistDraftState
import sv.lib.squircleshape.SquircleShape

/** The entire draft presentation lives in Folio; entry points supply only state and actions. */
@Composable
fun StarSoundFolioPlaylistComposer(
    draft: PlaylistDraftState,
    deviceSongs: List<MediaMetadata>,
    onNameChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSectionChange: (PlaylistDraftSection) -> Unit,
    onImport: () -> Unit,
    onToggleSong: (MediaMetadata) -> Unit,
    onRetrySeeds: () -> Unit,
    onCreate: () -> Unit,
    playlistId: String? = null,
    playlistThumbnailUrl: String? = null,
) {
    val focus = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf(TextFieldValue(draft.query)) }
    val selectedIds = remember(draft.songs) { draft.songs.map { it.id }.toSet() }
    val discovering = draft.section == PlaylistDraftSection.DISCOVER
    val tracks = when (draft.section) {
        PlaylistDraftSection.DISCOVER -> draft.suggestions
        PlaylistDraftSection.IMPORT -> deviceSongs
        PlaylistDraftSection.TRACKS -> draft.songs
    }
    val busy = draft.preparing ||
        (discovering && draft.loading) ||
        (draft.section == PlaylistDraftSection.IMPORT && draft.importing)
    val existingIds = remember(draft.existingSongs) { draft.existingSongs.map { it.id }.toSet() }
    val selectedLabel = pluralStringResource(R.plurals.playlist_draft_tracks, draft.songs.size, draft.songs.size)
    val allSongs = remember(draft.existingSongs, draft.songs) { draft.existingSongs + draft.songs }
    val duration = remember(allSongs) { allSongs.sumOf { it.duration.coerceAtLeast(0).toLong() } }
    val totalLabel = pluralStringResource(R.plurals.playlist_draft_tracks, allSongs.size, allSongs.size)

    IridePageLayout(
        title = stringResource(if (draft.addingToPlaylist) R.string.playlist_draft_add_music else R.string.playlist_draft_title),
        state = listState,
        showTopBar = true,
        bottomPadding = StarSoundFolio.PlaylistDraftSectionGap,
        actions = {
            if (!draft.addingToPlaylist || draft.songs.isNotEmpty()) {
                val saveLabel = stringResource(when {
                    draft.saving -> R.string.playlist_draft_saving
                    draft.addingToPlaylist -> R.string.playlist_draft_add
                    else -> R.string.playlist_draft_create
                })
                StarSoundFolioPrimaryIconButton(
                    onClick = { focus.clearFocus(); onCreate() },
                    size = StarSoundFolio.ControlSurfaceSize,
                    enabled = !draft.preparing && !draft.saving && !draft.importing &&
                        draft.error != PlaylistDraftError.INITIAL_SONGS,
                ) {
                    if (draft.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(StarSoundFolio.CollectionActionIconSize).semantics { contentDescription = saveLabel },
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current,
                        )
                    } else {
                        Icon(painterResource(R.drawable.check), saveLabel, Modifier.size(StarSoundFolio.CollectionActionIconSize))
                    }
                }
            }
        },
    ) {
        item(key = "draft_identity") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = StarSoundFolio.HorizontalPadding,
                    vertical = StarSoundFolio.PlaylistDraftSectionGap,
                ),
                horizontalArrangement = Arrangement.spacedBy(StarSoundFolio.PlaylistDraftSectionGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistThumbnail(
                    title = draft.name,
                    size = StarSoundFolio.PlaylistDraftArtworkSize,
                    shape = StarSoundFolio.PlaylistDraftArtworkShape,
                    thumbnailUrl = playlistThumbnailUrl,
                    thumbnails = allSongs.mapNotNull { it.thumbnailUrl },
                    hasItems = allSongs.isNotEmpty(),
                    playlistId = playlistId,
                    showBadge = false,
                    softBorder = true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(StarSoundFolio.DialogActionSpacing),
                ) {
                    val nameLabel = stringResource(R.string.playlist_draft_name)
                    val nameStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = StarSoundFolio.PlaylistDraftNameFontSize,
                        lineHeight = StarSoundFolio.PlaylistDraftNameLineHeight,
                        color = MaterialTheme.colorScheme.textPrimary,
                    )
                    BasicTextField(
                        value = draft.name,
                        onValueChange = onNameChange,
                        enabled = !draft.saving && !draft.preparing,
                        readOnly = draft.addingToPlaylist,
                        singleLine = true,
                        textStyle = nameStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.textPrimary),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = nameLabel },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        decorationBox = { field ->
                            Box {
                                if (draft.name.isEmpty()) {
                                    Text(
                                        stringResource(R.string.playlist_draft_untitled),
                                        style = nameStyle,
                                        color = MaterialTheme.colorScheme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                field()
                            }
                        },
                    )
                    Text(
                        text = if (duration > 0) "$totalLabel · ${makeTimeString(duration * 1000)}" else totalLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = IBMPlexMonoFontFamily),
                        color = MaterialTheme.colorScheme.textSecondary,
                    )
                }
            }
        }
        item(key = "draft_sections") {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = StarSoundFolio.HorizontalPadding,
                    vertical = StarSoundFolio.DialogSectionSpacing,
                ),
                horizontalArrangement = Arrangement.spacedBy(StarSoundFolio.DialogActionSpacing),
                verticalArrangement = Arrangement.spacedBy(StarSoundFolio.DialogActionSpacing),
            ) {
                PlaylistDraftSection.entries.forEach { section ->
                    StarSoundFolioChoiceButton(
                        selected = draft.section == section,
                        onClick = {
                            focus.clearFocus()
                            onSectionChange(section)
                        },
                        modifier = Modifier.align(Alignment.CenterVertically),
                        enabled = !draft.saving,
                    ) {
                        Text(when (section) {
                            PlaylistDraftSection.DISCOVER -> stringResource(R.string.playlist_draft_discover)
                            PlaylistDraftSection.IMPORT -> stringResource(R.string.playlist_draft_import)
                            PlaylistDraftSection.TRACKS -> selectedLabel
                        })
                    }
                }
                if (draft.preparing || (discovering && draft.loading)) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterVertically).size(StarSoundFolio.ShelfSelectorIconSize),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.textSecondary,
                    )
                }
            }
        }
        if (discovering) {
            item(key = "draft_search") {
                IrideSearchBox(
                    query = query,
                    onQueryChange = {
                        if (!draft.saving) {
                            query = it
                            onQueryChange(it.text)
                        }
                    },
                    placeholderText = stringResource(R.string.playlist_draft_search),
                    focusRequester = searchFocus,
                    onFocusChanged = {},
                    onSearch = { focus.clearFocus() },
                    onClear = {
                        if (!draft.saving) {
                            query = TextFieldValue()
                            onQueryChange("")
                        }
                    },
                    modifier = Modifier.padding(horizontal = StarSoundFolio.HorizontalPadding),
                )
            }
        }
        if (draft.section == PlaylistDraftSection.IMPORT) {
            item(key = "draft_import") {
                StarSoundFolioPrimaryButton(
                    onClick = onImport,
                    enabled = !draft.saving && !busy,
                    prominent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = StarSoundFolio.HorizontalPadding),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.library_music_outlined),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = StarSoundFolio.DialogActionSpacing)
                            .size(StarSoundFolio.ShelfSelectorIconSize),
                    )
                    Text(stringResource(if (draft.importing) R.string.playlist_draft_importing else R.string.playlist_draft_import_music))
                }
            }
            if (draft.importFailed) {
                item(key = "draft_import_error") {
                    StarSoundFolioDraftMessage(stringResource(R.string.playlist_draft_import_failed))
                }
            }
        }
        if (draft.error != null) {
            item(key = "draft_error") {
                StarSoundFolioDraftMessage(
                    text = stringResource(
                        if (draft.error == PlaylistDraftError.INITIAL_SONGS) R.string.playlist_draft_seed_error
                        else R.string.playlist_draft_save_error,
                    ),
                    onRetry = if (draft.error == PlaylistDraftError.INITIAL_SONGS) onRetrySeeds else onCreate,
                )
            }
        }
        if (discovering && draft.unavailable) {
            item(key = "draft_network") {
                StarSoundFolioDraftMessage(stringResource(R.string.playlist_draft_offline))
            }
        }
        items(tracks, key = { "draft_song_${it.id}" }) { song ->
            StarSoundFolioDraftSong(
                song = song,
                selected = song.id in selectedIds || song.id in existingIds,
                enabled = !draft.saving && !draft.preparing && song.id !in existingIds,
                onToggle = { onToggleSong(song) },
            )
        }
        if (tracks.isEmpty() && !busy && draft.error == null) {
            item(key = "draft_empty") {
                StarSoundFolioDraftMessage(
                    stringResource(
                        when {
                            draft.section == PlaylistDraftSection.TRACKS -> R.string.playlist_draft_empty_selection
                            draft.section == PlaylistDraftSection.IMPORT -> R.string.playlist_draft_empty_local
                            draft.query.isNotBlank() -> R.string.playlist_draft_no_results
                            else -> R.string.playlist_draft_start
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun StarSoundFolioDraftSong(song: MediaMetadata, selected: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val presses = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    ListItem(
        title = song.title,
        subtitle = {
            Text(
                song.artists.joinToString { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = song.thumbnailUrl,
                isActive = false,
                isPlaying = false,
                modifier = Modifier.size(ListThumbnailSize),
                shape = SquircleShape(radius = ThumbnailCornerRadius, cornerSmoothing = 0.5f),
                softBorder = true,
            )
        },
        trailingContent = {
            Box(
                Modifier.size(StarSoundFolio.CollectionActionTouchTargetSize),
                contentAlignment = Alignment.Center,
            ) {
                IrideCheckbox(checked = selected, onCheckedChange = null, enabled = enabled, interactionSource = presses)
            }
        },
        modifier = Modifier.toggleable(
            interactionSource = presses,
            indication = null,
            value = selected,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = { onToggle() },
        ),
    )
}

@Composable
private fun StarSoundFolioDraftMessage(text: String, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = StarSoundFolio.HorizontalPadding,
            vertical = StarSoundFolio.PlaylistDraftSectionGap,
        ),
        verticalArrangement = Arrangement.spacedBy(StarSoundFolio.DialogSectionSpacing),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
            color = MaterialTheme.colorScheme.textSecondary,
        )
        if (onRetry != null) {
            StarSoundFolioSecondaryButton(onClick = onRetry) {
                Text(stringResource(R.string.playlist_draft_retry))
            }
        }
    }
}
