// Adapted for StarSound on 2026-12-20 from Mochy Music (GPL-3.0), realidkroo and contributors.
// https://github.com/realidkroo/Mochy-Music/tree/bb90ad3f0577347d4fffff4115501c94669076bc/app/src/main/kotlin/com/mochyy/mochymusic
// ui/component/detail/PlaylistDetail.kt and ui/screens/AlbumScreen.kt
package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.metrolist.innertube.utils.albumReleaseDateParts
import com.metrolist.music.R
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.ShowExplicitBadgeKey
import com.metrolist.music.db.entities.AlbumWithSongs
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.resize
import com.metrolist.music.utils.rememberPreference

internal val AlbumTitleGap = 22.dp
private val CreatorAvatarSize = 16.dp
internal val CreatorAvatarNameGap = 6.dp
@Composable
internal fun creatorNameTextStyle() = TextStyle(
    fontFamily = IBMPlexMonoFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 15.sp,
    lineHeight = 18.sp,
    letterSpacing = (-0.04).em,
)
internal val CreatorNameTextColor = Color.White.copy(alpha = 0.88f)

@Composable
internal fun AlbumTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = TextStyle(
            fontFamily = IBMPlexMonoFontFamily, fontWeight = FontWeight.Bold,
            fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.06).em,
        ),
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun AlbumHeader(
    album: AlbumWithSongs,
    songs: List<Song>,
    onArtistClick: (ArtistEntity) -> Unit,
) {
    val hideExplicit by rememberPreference(HideExplicitKey, defaultValue = false)
    val showBadge by rememberPreference(ShowExplicitBadgeKey, defaultValue = false)
    val totalSeconds = remember(songs) { songs.sumOf { it.song.duration.coerceAtLeast(0) } }
    val statsStyle = TextStyle(
        fontFamily = IBMPlexMonoFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = (-0.02).em,
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(top = AlbumTitleGap, bottom = 6.dp)
            .detailItemEntrance(EntrancePart.Heading),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AlbumTitle(album.album.title)
        if (album.artists.isNotEmpty()) {
            Spacer(Modifier.height(3.dp))
            CreatorRow(album.artists, statsStyle, onArtistClick)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = albumStats(
                year = albumReleaseDateParts(album.album.releaseDate, year = null)?.year ?: album.album.year,
                songCountText = pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                totalSeconds = totalSeconds,
                explicit = showBadge && !hideExplicit && album.album.explicit,
                explicitTag = "Explicit",
            ),
            style = statsStyle,
            color = Color.White.copy(alpha = 0.62f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CreatorRow(creators: List<ArtistEntity>, statsStyle: TextStyle, onClick: (ArtistEntity) -> Unit) {
    val shown = creators.take(3)
    val avatar = CreatorAvatarSize
    val step = 11.dp
    var expanded by remember(creators.map { it.id }) { mutableStateOf(false) }
    val remaining = creators.size - 2
    val more = if (remaining > 0) pluralStringResource(R.plurals.album_more_artists, remaining, remaining) else ""
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(width = avatar + step * (shown.size - 1), height = avatar)) {
            shown.forEachIndexed { index, creator ->
                CreatorAvatar(
                    creator = creator,
                    statsStyle = statsStyle,
                    modifier = Modifier
                        .offset(x = step * index)
                        .zIndex((shown.size - index).toFloat())
                        .clickable { onClick(creator) },
                )
            }
        }
        Spacer(Modifier.width(CreatorAvatarNameGap))
        Text(
            text = buildAnnotatedString {
                val visible = if (expanded) creators else creators.take(2)
                visible.forEachIndexed { index, artist ->
                    if (index > 0) append(if (index == creators.lastIndex) " & " else ", ")
                    withLink(LinkAnnotation.Clickable(artist.id) { onClick(artist) }) { append(artist.name) }
                }
                if (!expanded && remaining > 0) {
                    append(" & ")
                    withLink(LinkAnnotation.Clickable("more") { expanded = true }) { append(more) }
                }
            },
            style = creatorNameTextStyle(),
            color = CreatorNameTextColor,
            textAlign = TextAlign.Center,
            maxLines = if (expanded) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CreatorAvatarFrame(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.White.copy(alpha = 0.28f),
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(CreatorAvatarSize)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
    ) { content() }
}

@Composable
private fun CreatorAvatar(creator: ArtistEntity, statsStyle: TextStyle, modifier: Modifier = Modifier) {
    val url = creator.thumbnailUrl?.takeIf(String::isNotBlank)
        ?: rememberArtistThumbnail(
            id = creator.id,
            name = creator.name,
            youtubeUrl = null,
            channelId = creator.channelId,
            externalEnabled = !creator.isLocal && !creator.isPodcastChannel && !creator.isPrivatelyOwnedArtist,
        )
    CreatorAvatarFrame(modifier) {
        if (url != null) {
            AsyncImage(
                model = url.resize(120, 120),
                contentDescription = creator.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = creator.name.take(1).uppercase(),
                style = statsStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
    }
}

internal fun albumStats(year: Int?, songCountText: String, totalSeconds: Int, explicit: Boolean, explicitTag: String): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return listOfNotNull(
        year?.toString(),
        songCountText,
        (if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m").takeIf { totalSeconds > 0 },
        explicitTag.takeIf { explicit },
    ).joinToString(" · ")
}
