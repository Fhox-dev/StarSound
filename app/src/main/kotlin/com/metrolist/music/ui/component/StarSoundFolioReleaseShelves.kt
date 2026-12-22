package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.metrolist.music.R
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.ThumbnailCornerRadius
import com.metrolist.music.discovery.NewRelease
import com.metrolist.music.discovery.NewReleaseKind
import com.metrolist.music.db.entities.Song
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.screens.releases.ReleaseSpotlightMetrics
import com.metrolist.music.ui.screens.releases.SharedReleaseAlbumCard
import com.metrolist.music.ui.screens.releases.SharedReleaseSpotlight
import com.metrolist.music.ui.theme.textSecondary
import sv.lib.squircleshape.SquircleShape
import kotlinx.coroutines.flow.MutableStateFlow

/** Only songs use Home's four-row quick picks; albums keep individual cover cards. */
@Composable
fun StarSoundFolioReleaseShelf(
    releases: List<NewRelease>,
    resolvingId: String?,
    onClick: (NewRelease) -> Unit,
    onMenuClick: (NewRelease) -> Unit,
    resolvedSongIds: Map<String, String> = emptyMap(),
    minimumRows: Int = 1,
) {
    if (releases.isNotEmpty() && releases.all { !it.isTrack }) {
        StarSoundFolioReleaseAlbumShelf(releases, resolvingId, onClick, onMenuClick)
        return
    }
    val player = LocalPlayerConnection.current
    val database = LocalDatabase.current
    val mediaMetadata by remember(player) {
        player?.mediaMetadata ?: MutableStateFlow<MediaMetadata?>(null)
    }.collectAsStateWithLifecycle()
    val isPlaying by remember(player) {
        player?.isEffectivelyPlaying ?: MutableStateFlow(false)
    }.collectAsStateWithLifecycle()
    SharedQuickPicksCarousel(
        items = releases,
        key = { it.id },
        loading = false,
        contentPadding = StarSoundFolio.HorizontalPadding - 4.dp,
        usePager = true,
        minimumRows = minimumRows,
    ) { release, itemWidth ->
        val songId = resolvedSongIds[release.id]
        val librarySong by remember(database, songId) {
            songId?.let(database::song) ?: MutableStateFlow<Song?>(null)
        }.collectAsStateWithLifecycle(initialValue = null)
        val explicit = release.explicit || librarySong?.song?.explicit == true
        val explicitBlocked = isExplicitTrackBlocked(release.isTrack && explicit)
        val isActive = songId?.let { it == mediaMetadata?.id } == true
        CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
            ListItem(
                title = release.title,
                trackLiked = songId != null && songId in rememberAccountFavoriteSongIds(),
                subtitle = release.artistName,
                subtitleColor = MaterialTheme.colorScheme.textSecondary,
                badges = {
                    if (explicit) com.metrolist.music.ui.component.Icon.Explicit(force = explicitBlocked)
                },
                showDivider = false,
                isActive = isActive,
                isPlaying = isPlaying,
                thumbnailContent = {
                    Box {
                        ItemThumbnail(
                            thumbnailUrl = release.artworkUrl,
                            isActive = isActive,
                            isPlaying = isPlaying,
                            shape = SquircleShape(ThumbnailCornerRadius, cornerSmoothing = .5f),
                            modifier = Modifier.size(ListThumbnailSize),
                            softBorder = true,
                        )
                        if (resolvingId == release.id) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center).size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                },
                trailingContent = {
                    if (songId != null) {
                        val download by LocalDownloadUtil.current.getDownload(songId)
                            .collectAsStateWithLifecycle(initialValue = null)
                        com.metrolist.music.ui.component.Icon.DownloadStatus(
                            download?.state,
                            showProgress = true,
                            songId = songId,
                            artworkUrl = release.artworkUrl,
                        )
                    }
                    SongMenuIconButton(onClick = { onMenuClick(release) }) {
                        TrackOverflowIcon()
                    }
                },
                modifier = Modifier.width(itemWidth).dimBlockedExplicitTrack(explicitBlocked).starSoundFolioCombinedClickable(
                    enabled = !explicitBlocked,
                    onClick = { onClick(release) },
                    onLongClick = {
                        onMenuClick(release)
                    },
                ),
            )
        }
    }
}

@Composable
private fun StarSoundFolioReleaseAlbumShelf(
    releases: List<NewRelease>,
    resolvingId: String?,
    onClick: (NewRelease) -> Unit,
    onMenuClick: (NewRelease) -> Unit,
) {
    SharedYouTubePlaylistRow(releases, key = { it.id }, contentPadding = StarSoundFolio.HorizontalPadding) { release ->
        CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
            SharedReleaseAlbumCard(
                title = release.title,
                artist = release.artistName,
                kindLabel = stringResource(
                    if (release.kind == NewReleaseKind.EP) R.string.new_releases_ep else R.string.new_releases_album,
                ),
                subtitleColor = LocalLibraryTextColor.current ?: MaterialTheme.colorScheme.secondary,
                badges = { if (release.explicit) com.metrolist.music.ui.component.Icon.Explicit() },
                thumbnailContent = {
                    ItemThumbnail(
                        thumbnailUrl = release.artworkUrl,
                        isActive = false,
                        isPlaying = false,
                        shape = FolioShape(ReleaseSpotlightMetrics.AlbumTileCornerRadius),
                        hairlineBorder = true,
                    )
                    if (resolvingId == release.id) {
                        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .35f)),
                            contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                        }
                    }
                },
                modifier = Modifier.starSoundFolioCombinedClickable(
                    onClick = { onClick(release) },
                    onLongClick = { onMenuClick(release) },
                ),
            )
        }
    }
}

@Composable
fun StarSoundFolioReleaseSpotlight(
    releases: List<NewRelease>,
    resolvingId: String?,
    artworkEpoch: Long,
    artwork: suspend (NewRelease) -> String?,
    details: @Composable (NewRelease) -> String,
    onClick: (NewRelease) -> Unit,
) {
    SharedReleaseSpotlight(
        releases = releases,
        resolvingId = resolvingId,
        artworkEpoch = artworkEpoch,
        artwork = artwork,
        details = details,
        onClick = onClick,
        sectionHeader = { SharedHomeSectionTitle(stringResource(R.string.new_releases_spotlight)) },
        justReleasedLabel = stringResource(R.string.new_releases_just_released),
        artworkImage = { url, modifier, contentScale, withCrossfade, onError ->
            val context = LocalContext.current
            if (onError == null && !withCrossfade) {
                AsyncImage(model = url, contentDescription = null, contentScale = contentScale, modifier = modifier)
            } else {
                val request = remember(context, url, withCrossfade) {
                    ImageRequest.Builder(context).data(url).apply {
                        if (withCrossfade) crossfade(true)
                    }.build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = contentScale,
                    onError = { onError?.invoke() },
                    modifier = modifier,
                )
            }
        },
    )
}
