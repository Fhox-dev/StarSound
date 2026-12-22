package com.metrolist.music.ui.screens.playlist

import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.discovery.WelcomeGenre
import com.metrolist.music.discovery.rememberWelcomePlaylist
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.LocalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.metrolist.music.discovery.mixDays
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.discovery.ArtistTrackViewRefreshIntervalMillis
import com.metrolist.music.discovery.HomeMixStore
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.ui.component.playlistExpansionTarget

@Composable
internal fun ArtistMixScreen(navController: NavController, id: String) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    var retry by remember(id) { mutableIntStateOf(0) }
    var refresh by remember(id) { mutableIntStateOf(0) }
    var refreshing by remember(id) { mutableStateOf(false) }
    val result by produceState<Pair<Boolean, HomeArtistMix?>>(true to null, id, retry, refresh) {
        if (refresh == 0) value = true to null
        val cached = HomeMixStore.find(context, id)
        value = false to cached
        var force = refresh > 0
        if (cached?.radio == true) {
            mixDays().collectLatest { day ->
                HomeMixStore.refreshRadio(context, database, id, day, force)?.let { value = false to it }
                refreshing = false
                force = false
            }
        } else if (cached != null) {
            while (true) {
                HomeMixStore.refreshTopTrackViews(context, id, force)?.let { value = false to it }
                refreshing = false
                force = false
                delay(ArtistTrackViewRefreshIntervalMillis)
            }
        }
    }
    val (loading, mix) = result
    val search = rememberPlaylistSearch()
    if (mix == null) {
        val stored by produceState(false, id, loading) {
            if (!loading) value = database.playlist(id).first() != null
        }
        if (stored) {
            LocalPlaylistScreen(navController)
            return
        }
        val error = stringResource(R.string.home_mood_load_error)
        PlaylistContentLayout(
            title = "", playlistId = id, artworkUrl = null, navController = navController,
            search = search, actions = {},
        ) {
            playlistPlaceholder(loading, error) { retry++ }
        }
        return
    }
    val playlistTitle = if (mix.radio) mix.title else stringResource(R.string.artist_best_tracks_title, mix.artist.name)
    OfficialPlaylistContent(
        navController, id, playlistTitle, mix.artist.url, mix.tracks, mix.generated, AppRoutes.artistMix(id), search,
        onRefresh = {
            if (!refreshing) {
                refreshing = true
                refresh++
            }
        },
        viewCounts = if (mix.radio) emptyMap() else mix.viewCounts,
        artwork = { ArtistMixArtwork(mix, it.playlistExpansionTarget(artworkKey = id, branded = true)) },
    )
}

@Composable
internal fun WelcomePlaylistScreen(navController: NavController, id: String) {
    val genre = WelcomeGenre.fromId(id) ?: return
    val playlist = rememberWelcomePlaylist(id) ?: return
    val description = remember(playlist.description) {
        buildAnnotatedString {
            playlist.description.split('*').forEachIndexed { index, part ->
                if (index % 2 == 0) append(part)
                else withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(part) }
            }
        }
    }
    OfficialPlaylistContent(
        navController, id, genre.title, playlist.portrait, playlist.tracks, GeneratedPlaylist.WELCOME,
        AppRoutes.localPlaylist(id), rememberPlaylistSearch(),
        notice = { PlaylistEditorialDescription(description) },
    )
}

@Composable
internal fun OfficialPlaylistContent(
    navController: NavController,
    id: String,
    playlistTitle: String,
    portrait: String?,
    songs: List<SongItem>,
    generated: GeneratedPlaylist,
    sourceRoute: String,
    search: PlaylistSearch,
    viewCounts: Map<String, Long> = emptyMap(),
    artwork: (@Composable (Modifier) -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    notice: (@Composable () -> Unit)? = null,
) {
    val player = LocalPlayerConnection.current ?: return
    val manager = LocalListenTogetherManager.current
    val guest = manager?.isInRoom == true && !manager.isHost
    val current by player.mediaMetadata.collectAsStateWithLifecycle()
    val playing by player.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val queueRoute by player.queueSourceRoute.collectAsStateWithLifecycle()
    val actions = rememberLivePlaylistActions(
        navController, id, playlistTitle, remember(songs) { songs.map { it.toMediaMetadata() } },
        thumbnailUrl = portrait,
    )
    val query = search.query.text.trim()
    val hideExplicit by rememberPreference(HideExplicitKey, false)
    val visible = remember(songs, query, hideExplicit) {
        songs.filter { song ->
            if (hideExplicit && song.explicit) return@filter false
            query.isBlank() || song.title.contains(query, true) ||
                song.artists.any { it.name.contains(query, true) }
        }
    }
    val loaded = queueRoute == sourceRoute && visible.any { it.id == current?.id }
    fun play(items: List<SongItem>, index: Int = 0) {
        if (!guest && items.isNotEmpty()) player.playQueue(
            ListQueue(playlistTitle, items.map { it.toMediaItem() }, index, sourceRoute = sourceRoute),
        )
    }
    PlaylistContentLayout(
        title = playlistTitle, playlistId = id, artworkUrl = portrait, navController = navController,
        search = search, menuSections = actions.menuSections, actions = { actions.bookmark() },
    ) {
        playlistContent(
            title = playlistTitle, playlistId = id, thumbnailUrl = null, thumbnails = emptyList(),
            generated = generated, onRefresh = onRefresh,
            count = songs.size, totalDuration = songs.sumOf { it.duration ?: 0 },
            search = search, isPlaying = loaded && playing,
            onShuffleClick = { play(visible.shuffled()) },
            onPlayClick = {
                if (!guest && loaded) player.togglePlayPause() else play(visible)
            },
            artwork = artwork, notice = notice,
        )
        playlistSearchEmpty(search, visible.isEmpty())
        itemsIndexed(visible, key = { _, song -> song.id }) { index, song ->
            PlaylistTrack(
                song,
                navController,
                current?.id == song.id,
                playing,
                enabled = !guest,
                viewCount = viewCounts[song.id],
            ) {
                if (loaded && current?.id == song.id) player.togglePlayPause() else play(visible, index)
            }
        }
    }
}
