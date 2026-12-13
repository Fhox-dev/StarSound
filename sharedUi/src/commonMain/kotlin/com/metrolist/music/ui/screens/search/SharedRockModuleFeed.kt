package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.SharedQuickPicksCarouselContent
import com.metrolist.music.ui.component.SharedYouTubePlaylistRowContent
import com.metrolist.music.ui.theme.textSecondary

data class SharedRockModuleContent(
    val songs: List<SongItem>,
    val playlists: List<PlaylistItem>,
    val songsLoading: Boolean,
    val songsFailed: Boolean,
    val playlistsLoading: Boolean,
    val playlistsFailed: Boolean,
)

enum class SharedRockModuleText {
    TRENDING_SONGS,
    COMMUNITY_PLAYLISTS,
    LOAD_ERROR,
    EMPTY_SONGS,
    LOADING_PLAYLISTS,
    EMPTY_PLAYLISTS,
}

object SharedRockModuleFeedPolicy {
    fun songsMessage(songsLoading: Boolean, hasSongs: Boolean, failed: Boolean): SharedRockModuleText? =
        when {
            songsLoading || hasSongs -> null
            failed -> SharedRockModuleText.LOAD_ERROR
            else -> SharedRockModuleText.EMPTY_SONGS
        }

    fun playlistsMessage(loading: Boolean, hasPlaylists: Boolean, failed: Boolean): SharedRockModuleText? =
        when {
            loading -> SharedRockModuleText.LOADING_PLAYLISTS
            hasPlaylists -> null
            failed -> SharedRockModuleText.LOAD_ERROR
            else -> SharedRockModuleText.EMPTY_PLAYLISTS
        }
}

/** Shared Rock module feed structure; playback, navigation, localized copy, and item cards stay injected. */
fun LazyListScope.sharedRockModuleFeed(
    content: SharedRockModuleContent,
    label: @Composable LazyItemScope.(SharedRockModuleText) -> String,
    isPlaying: Boolean,
    activeSongId: String?,
    onRefreshSongs: () -> Unit,
    onRefreshPlaylists: () -> Unit,
    header: @Composable LazyItemScope.(title: String, isRefreshing: Boolean, onRefresh: () -> Unit) -> Unit,
    songItem: @Composable LazyItemScope.(song: SongItem, isActive: Boolean, isPlaying: Boolean, width: Dp) -> Unit,
    playlistItem: @Composable LazyItemScope.(playlist: PlaylistItem) -> Unit,
) {
    item(key = "rock_trending_title") {
        header(label(SharedRockModuleText.TRENDING_SONGS), content.songsLoading, onRefreshSongs)
    }
    item(key = "rock_trending_songs") {
        SharedQuickPicksCarouselContent(
            items = content.songs.take(20),
            key = { "rock_song_${it.id}" },
            loading = content.songsLoading,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { song, itemWidth ->
            songItem(song, song.id == activeSongId, isPlaying, itemWidth)
        }
    }
    SharedRockModuleFeedPolicy.songsMessage(
        content.songsLoading, content.songs.isNotEmpty(), content.songsFailed,
    )?.let { message ->
        item(key = "rock_songs_empty") { SharedRockModuleMessage(label(message)) }
    }

    item(key = "rock_community_title") {
        header(label(SharedRockModuleText.COMMUNITY_PLAYLISTS), content.playlistsLoading, onRefreshPlaylists)
    }
    val playlistMessage = SharedRockModuleFeedPolicy.playlistsMessage(
        content.playlistsLoading, content.playlists.isNotEmpty(), content.playlistsFailed,
    )
    if (playlistMessage != null) {
        item(key = if (content.playlistsLoading) "rock_community_loading" else "rock_community_empty") {
            SharedRockModuleMessage(label(playlistMessage))
        }
    } else {
        item(key = "rock_community_row") {
            SharedYouTubePlaylistRowContent(
                items = content.playlists,
                key = { "rock_playlist_${it.id}" },
                contentPadding = IrideDesignTokens.FolioHorizontalPadding,
                itemContent = { playlist -> playlistItem(playlist) },
            )
        }
    }
}

@Composable
private fun SharedRockModuleMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.textSecondary,
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
    )
}
