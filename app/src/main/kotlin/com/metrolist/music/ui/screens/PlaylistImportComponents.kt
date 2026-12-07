package com.metrolist.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.viewmodels.SpotifyImportPhase
import com.metrolist.music.viewmodels.SpotifyImportPlaylist
import com.metrolist.music.viewmodels.SpotifyImportTrack

@Composable
internal fun PlaylistImportCard(
    playlist: SpotifyImportPlaylist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val resolving = playlist.phase == SpotifyImportPhase.PENDING || playlist.phase == SpotifyImportPhase.RESOLVING
    val progress = when {
        playlist.total <= 0 -> 0f
        resolving -> playlist.processed.toFloat() / playlist.total
        else -> 1f
    }

    Surface(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlaylistImportCover(
                title = playlist.name,
                playlistId = playlist.id,
                spotifyArtworkUrl = playlist.spotifyArtworkUrl,
                fallbackArtworkUrls = playlist.coverThumbnails,
                busy = resolving,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.spotify_import_track_count, playlist.matched, playlist.total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (playlist.phase == SpotifyImportPhase.SAVED) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = stringResource(R.string.music_import_saved),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (playlist.total > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    if (resolving) {
                        Text(
                            text = stringResource(
                                R.string.spotify_import_loading_remaining,
                                (playlist.total - playlist.processed).coerceAtLeast(0),
                            ),
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            } else if (playlist.phase == SpotifyImportPhase.FAILED) {
                Text(
                    text = stringResource(R.string.spotify_exportify_invalid_csv),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
internal fun PlaylistImportDetail(
    playlist: SpotifyImportPlaylist,
    onBack: () -> Unit,
) {
    val unavailable = playlist.tracks.filter { it.resolved && it.matchedSong == null }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.back))
            }
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        PlaylistImportCover(
            title = playlist.name,
            playlistId = playlist.id,
            spotifyArtworkUrl = playlist.spotifyArtworkUrl,
            fallbackArtworkUrls = playlist.coverThumbnails,
            busy = playlist.phase == SpotifyImportPhase.PENDING || playlist.phase == SpotifyImportPhase.RESOLVING,
            modifier = Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally).aspectRatio(1f),
        )
        Text(
            text = stringResource(R.string.spotify_import_track_count, playlist.matched, playlist.total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        playlist.tracks.filter { it.matchedSong != null }.forEach { track ->
            PlaylistImportTrackRow(track = track, unavailable = false)
        }
        if (unavailable.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            Text(
                text = stringResource(R.string.spotify_import_unmatched_tracks),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            unavailable.forEach { track -> PlaylistImportTrackRow(track = track, unavailable = true) }
        }
    }
}

@Composable
private fun PlaylistImportTrackRow(track: SpotifyImportTrack, unavailable: Boolean) {
    val song = track.matchedSong
    val title = song?.title?.takeIf(String::isNotBlank) ?: track.title
    val artists = song?.artists?.map { it.name }?.takeIf(List<String>::isNotEmpty) ?: track.artists
    val artworkUrl = song?.thumbnail?.takeIf(String::isNotBlank) ?: track.albumArtworkUrl

    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (unavailable) 0.48f else 1f).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = artists.joinToString().ifBlank { stringResource(R.string.widget_recognizer_unknown_artist) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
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
    val pulse = rememberInfiniteTransition(label = "spotifyPlaylistCoverPulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.43f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "spotifyPlaylistCoverScrim",
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (busy) pulseAlpha else 0f,
        animationSpec = tween(650),
        label = "spotifyPlaylistCoverScrimFade",
    )

    Box(modifier.clip(CollectionArtworkShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (!spotifyArtworkUrl.isNullOrBlank() && !artworkFailed) {
            AsyncImage(
                model = spotifyArtworkUrl,
                contentDescription = stringResource(R.string.spotify_import_playlist_cover),
                contentScale = ContentScale.Crop,
                onError = { artworkFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else if (fallbackArtworkUrls.isNotEmpty()) {
            PlaylistTrackMosaic(fallbackArtworkUrls, Modifier.fillMaxSize())
        } else {
            PlaylistArtwork(
                title = title,
                playlistId = playlistId,
                modifier = Modifier.fillMaxSize(),
                shape = CollectionArtworkShape,
                showBadge = false,
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrimAlpha)))
        AnimatedVisibility(
            visible = busy,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(420)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                )
                Text(
                    text = stringResource(R.string.spotify_import_loading),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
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
