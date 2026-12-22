package com.metrolist.music.ui.screens.spotify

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.IrideArtworkPlaceholderColor
import com.metrolist.music.ui.component.trackPlaceholderLine
import com.metrolist.music.viewmodels.SpotifyImportPhase
import com.metrolist.music.viewmodels.SpotifyImportPlaylist
import com.metrolist.music.viewmodels.SpotifyImportTrack

/** Busy scrim and progress treatment for Spotify artwork, shared across UI targets. */
@Composable
fun SharedSpotifyImportCover(
    busy: Boolean,
    loadingLabel: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
) {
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

    Box(modifier.clip(shape).background(IrideArtworkPlaceholderColor)) {
        artwork(Modifier.fillMaxSize())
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
                    text = loadingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
        }
    }
}

/** Spotify import card layout. Artwork and localized labels remain platform supplied. */
@Composable
fun SharedSpotifyImportCard(
    playlist: SpotifyImportPlaylist,
    trackCountLabel: String,
    remainingLabel: String,
    invalidExportLabel: String,
    artwork: @Composable (Modifier) -> Unit,
    savedIcon: (@Composable () -> Unit)?,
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
            artwork(Modifier.fillMaxWidth().aspectRatio(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = trackCountLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (playlist.phase == SpotifyImportPhase.SAVED) savedIcon?.invoke()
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
                            text = remainingLabel,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            } else if (playlist.phase == SpotifyImportPhase.FAILED) {
                Text(
                    text = invalidExportLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Spotify import details list. Icons, localized labels, and image loading stay in the adapter. */
@Composable
fun SharedSpotifyImportDetail(
    playlist: SpotifyImportPlaylist,
    trackCountLabel: String,
    unknownArtistLabel: String,
    backIcon: @Composable () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    trackArtwork: @Composable (SpotifyImportTrack, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) { backIcon() }
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        cover(Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally).aspectRatio(1f))
        Text(
            text = trackCountLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        playlist.tracks.forEach { track ->
            SharedSpotifyImportTrackRow(
                track = track,
                unknownArtistLabel = unknownArtistLabel,
                artwork = trackArtwork,
            )
        }
    }
}

@Composable
private fun SharedSpotifyImportTrackRow(
    track: SpotifyImportTrack,
    unknownArtistLabel: String,
    artwork: @Composable (SpotifyImportTrack, Modifier) -> Unit,
) {
    val song = track.matchedSong
    val title = song?.title?.takeIf(String::isNotBlank) ?: track.title
    val artists = song?.artists?.map { it.name }?.takeIf(List<String>::isNotEmpty) ?: track.artists
    val credit = artists.joinToString()
    val pending = song == null

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .then(if (pending) Modifier.clearAndSetSemantics { } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(9.dp))
                .background(IrideArtworkPlaceholderColor),
            contentAlignment = Alignment.Center,
        ) {
            if (!pending) artwork(track, Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (pending) Modifier.trackPlaceholderLine(title, isTitle = true) else Modifier,
            )
            Text(
                text = credit.ifBlank { unknownArtistLabel },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (pending) Modifier.trackPlaceholderLine(credit, isTitle = false) else Modifier,
            )
        }
    }
}
