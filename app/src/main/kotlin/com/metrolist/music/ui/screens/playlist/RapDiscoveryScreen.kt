package com.metrolist.music.ui.screens.playlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.metrolist.music.LocalDatabase
import com.metrolist.music.R
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.discovery.RapDiscovery
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.ui.component.playlistExpansionTarget
import java.time.LocalDate
import kotlinx.coroutines.flow.first

@Composable
internal fun RapDiscoveryScreen(navController: NavController, id: String) {
    val database = LocalDatabase.current
    val day = LocalDate.now()
    var retry by remember(id) { mutableIntStateOf(0) }
    val result by produceState<Pair<Boolean, RapDiscovery.Playlist?>>(true to null, id, day, retry) {
        value = true to null
        value = false to RapDiscovery.generate(id, day)
    }
    val search = rememberPlaylistSearch()
    val (loading, playlist) = result
    if (playlist == null) {
        val stored by produceState(false, id, loading) {
            if (!loading) value = database.playlist(id).first() != null
        }
        if (stored) {
            LocalPlaylistScreen(navController)
            return
        }
        PlaylistContentLayout(
            title = "Discovery", playlistId = id, artworkUrl = null, navController = navController,
            search = search, actions = {},
        ) {
            playlistPlaceholder(loading, "Dati insufficienti per selezionare almeno 40 brani. Riprova più tardi.") { retry++ }
        }
        return
    }

    val artist = playlist.card.artist
    val title = if (artist != null) stringResource(R.string.artist_best_tracks_title, artist.name) else playlist.card.title
    OfficialPlaylistContent(
        navController, id, title, artist?.url, playlist.tracks, GeneratedPlaylist.GENRE_DISCOVERY,
        AppRoutes.localPlaylist(id), search, viewCounts = playlist.views,
        artwork = { modifier ->
            if (artist != null) ArtistMixArtwork(
                HomeArtistMix(artist, playlist.tracks),
                modifier.playlistExpansionTarget(artworkKey = id, branded = true),
            )
        },
    )
}
