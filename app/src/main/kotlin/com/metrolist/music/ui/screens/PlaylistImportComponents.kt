package com.metrolist.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.screens.spotify.SharedSpotifyImportCard
import com.metrolist.music.ui.screens.spotify.SharedSpotifyImportCover
import com.metrolist.music.ui.screens.spotify.SharedSpotifyImportDetail
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.viewmodels.SpotifyImportPhase
import com.metrolist.music.viewmodels.SpotifyImportPlaylist

@Composable
internal fun PlaylistImportCard(
    playlist: SpotifyImportPlaylist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    SharedSpotifyImportCard(
        playlist = playlist,
        trackCountLabel = pluralStringResource(R.plurals.playlist_draft_tracks, playlist.total, playlist.total),
        remainingLabel = stringResource(
            R.string.spotify_import_loading_remaining,
            (playlist.total - playlist.processed).coerceAtLeast(0),
        ),
        invalidExportLabel = stringResource(R.string.spotify_exportify_invalid_csv),
        artwork = { artworkModifier ->
            PlaylistImportCover(
                title = playlist.name,
                playlistId = playlist.id,
                spotifyArtworkUrl = playlist.spotifyArtworkUrl,
                fallbackArtworkUrls = playlist.coverThumbnails,
                busy = playlist.phase == SpotifyImportPhase.PENDING || playlist.phase == SpotifyImportPhase.RESOLVING,
                modifier = artworkModifier,
            )
        },
        savedIcon = {
            Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = stringResource(R.string.music_import_saved),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
internal fun PlaylistImportDetail(
    playlist: SpotifyImportPlaylist,
    onBack: () -> Unit,
) {
    SharedSpotifyImportDetail(
        playlist = playlist,
        trackCountLabel = pluralStringResource(R.plurals.playlist_draft_tracks, playlist.total, playlist.total),
        unknownArtistLabel = stringResource(R.string.widget_recognizer_unknown_artist),
        backIcon = {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.back))
        },
        cover = { coverModifier ->
            PlaylistImportCover(
                title = playlist.name,
                playlistId = playlist.id,
                spotifyArtworkUrl = playlist.spotifyArtworkUrl,
                fallbackArtworkUrls = playlist.coverThumbnails,
                busy = playlist.phase == SpotifyImportPhase.PENDING || playlist.phase == SpotifyImportPhase.RESOLVING,
                modifier = coverModifier,
            )
        },
        trackArtwork = { track, artworkModifier ->
            val artworkUrl = track.matchedSong?.thumbnail?.takeIf(String::isNotBlank) ?: track.albumArtworkUrl
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = artworkModifier,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun PlaylistImportCover(
    title: String,
    playlistId: String,
    spotifyArtworkUrl: String?,
    fallbackArtworkUrls: List<String>,
    busy: Boolean,
    modifier: Modifier = Modifier,
) {
    var artworkFailed by remember(spotifyArtworkUrl) { mutableStateOf(false) }
    SharedSpotifyImportCover(
        busy = busy,
        loadingLabel = stringResource(R.string.spotify_import_loading),
        shape = CollectionArtworkShape,
        modifier = modifier,
    ) { artworkModifier ->
        if (!spotifyArtworkUrl.isNullOrBlank() && !artworkFailed) {
            AsyncImage(
                model = spotifyArtworkUrl,
                contentDescription = stringResource(R.string.spotify_import_playlist_cover),
                contentScale = ContentScale.Crop,
                onError = { artworkFailed = true },
                modifier = artworkModifier,
            )
        } else if (fallbackArtworkUrls.isNotEmpty()) {
            PlaylistTrackMosaic(fallbackArtworkUrls, artworkModifier)
        } else {
            PlaylistArtwork(
                title = title,
                playlistId = playlistId,
                modifier = artworkModifier,
                shape = CollectionArtworkShape,
                showBadge = false,
            )
        }
    }
}

@Composable
private fun PlaylistTrackMosaic(artworkUrls: List<String>, modifier: Modifier = Modifier) {
    Column(modifier) {
        repeat(2) { row ->
            Row(Modifier.weight(1f)) {
                repeat(2) { column ->
                    val index = row * 2 + column
                    val url = artworkUrls.getOrElse(index) { artworkUrls.first() }
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).height(300.dp),
                    )
                }
            }
        }
    }
}
