package com.metrolist.music.ui.screens.library

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.db.LibrarySortRepository
import com.metrolist.music.repository.GlobalTop50Service
import com.metrolist.music.ui.theme.IrideSharedTheme

/** Shared root used by desktop and the iOS host for the local library and chart view. */
@Composable
fun SharedLibraryApp(
    library: LibrarySortRepository,
    chartService: GlobalTop50Service,
) {
    val songs by remember(library) { library.songs(SongSortType.NAME, descending = false) }
        .collectAsState(initial = emptyList())
    val albums by remember(library) { library.albums(AlbumSortType.CREATE_DATE, descending = true) }
        .collectAsState(initial = emptyList())
    val artists by remember(library) { library.artists(ArtistSortType.NAME, descending = false) }
        .collectAsState(initial = emptyList())
    val playlists by remember(library) { library.playlists(PlaylistSortType.NAME, descending = false) }
        .collectAsState(initial = emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var chartRows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var selectedTrack by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 4 && chartRows == null) {
            chartRows = chartService.fetchGlobalTop50()
        }
    }

    val tracks = when (selectedTab) {
        0 -> songs.map { song ->
            SharedMusicTrackRow(
                key = "library:${song.id}",
                title = song.song.title,
                artist = song.orderedArtists.joinToString { it.name },
                detail = song.song.albumName.orEmpty(),
            )
        }
        1 -> albums.map { album ->
            SharedMusicTrackRow(
                key = "album:${album.id}",
                title = album.album.title,
                artist = album.artists.joinToString { it.name },
                detail = album.album.year?.toString() ?: album.album.albumType.orEmpty(),
            )
        }
        2 -> artists.map { artist ->
            SharedMusicTrackRow(
                key = "artist:${artist.id}",
                title = artist.artist.name,
                artist = "Artista",
                detail = "${artist.songCount} brani ascoltati",
            )
        }
        3 -> playlists.map { playlist ->
            SharedMusicTrackRow(
                key = "playlist:${playlist.id}",
                title = playlist.playlist.name,
                artist = "Playlist",
                detail = "${playlist.songCount} brani",
            )
        }
        else -> chartRows.orEmpty().mapIndexed { index, (artist, title) ->
            SharedMusicTrackRow(
                key = "global:$index:$artist:$title",
                title = title,
                artist = artist,
                detail = "Top ${index + 1} · Spotify Global",
            )
        }
    }

    IrideSharedTheme {
        SharedMusicLibraryScreen(
            title = "Iride",
            subtitle = selectedTrack?.let { "Selezionato: $it" }
                ?: "La tua musica, con la stessa libreria condivisa.",
            tabs = listOf("Brani", "Album", "Artisti", "Playlist", "Top 50 globale"),
            selectedTab = selectedTab,
            searchQuery = searchQuery,
            searchLabel = "Cerca titolo o artista",
            tracks = tracks,
            emptyLabel = when {
                selectedTab == 4 && chartRows == null -> "Caricamento classifica…"
                selectedTab == 4 -> "Classifica non disponibile in questo momento."
                selectedTab in 0..3 -> "Questa sezione della libreria è vuota."
                else -> "Nessun elemento disponibile."
            },
            onTabSelected = { selectedTab = it },
            onSearchQueryChanged = { searchQuery = it },
            modifier = Modifier.fillMaxSize(),
            onTrackSelected = { selectedTrack = it.title },
        )
    }
}
