package com.metrolist.music.ui.component

import com.metrolist.music.navigation.AppRoutes
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.utils.spotify.account.SpotifyLibraryItem
import kotlinx.coroutines.launch

@Composable
internal fun SpotifyLibraryRow(entries: List<SpotifyLibraryItem>, navController: NavController) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = StarSoundFolio.HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(StarSoundFolio.ShelfItemSpacing),
    ) {
        items(entries, key = { it.uri }) { entry ->
            SpotifyLibraryTile(entry, navController, fillMaxWidth = false)
        }
    }
}

@Composable
internal fun SpotifyLibraryTile(
    entry: SpotifyLibraryItem,
    navController: NavController,
    fillMaxWidth: Boolean = true,
) {
    val accounts = LocalSyncUtils.current.accountFavorites
    val player = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val shape = if (entry.kind == "artist") CircleShape else FolioShape(12.dp)
    val artwork = entry.youtubeArtwork ?: entry.artwork
    GridItem(
        title = entry.youtubeTitle ?: entry.title,
        subtitle = entry.youtubeSubtitle.orEmpty(),
        showSubtitle = !entry.youtubeSubtitle.isNullOrBlank(),
        fillMaxWidth = fillMaxWidth,
        modifier = Modifier.clickable {
            scope.launch {
                val track = if (entry.kind == "track") accounts.spotifyTrack(entry.uri) else null
                val route = if (track == null) accounts.libraryDestination(entry) else null
                when {
                    track != null && player != null -> player.playQueue(ListQueue(entry.title, listOf(track.toMediaItem())))
                    route != null -> navController.navigate(route)
                    else -> navController.navigate(AppRoutes.search(listOfNotNull(entry.title, entry.subtitle).joinToString(" ")))
                }
            }
        },
        thumbnailContent = {
            Box(
                Modifier.fillMaxSize().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (artwork == null) {
                    Icon(
                        painterResource(if (entry.kind == "artist") R.drawable.artist else R.drawable.album),
                        null,
                        Modifier.size(36.dp),
                    )
                } else {
                    AsyncImage(artwork, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        },
    )
}

