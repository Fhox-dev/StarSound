/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import com.metrolist.music.discovery.WelcomeGenre

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.metrolist.music.data.remote.ChartBackendPolicy
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime

enum class PlaylistCadence { DAILY, WEEKLY, MONTHLY }

/** Generated content is independent of YouTube mirroring (isAutoSync) and edit permissions. */
enum class GeneratedPlaylist(val cadence: PlaylistCadence?) {
    ARTIST_RADIO(PlaylistCadence.DAILY),
    ARTIST_TOP_TRACKS(PlaylistCadence.DAILY),
    CHART(PlaylistCadence.DAILY),
    DISCOVER_WEEKLY(PlaylistCadence.WEEKLY),
    WEEKLY_MOST(PlaylistCadence.WEEKLY),
    MONTHLY_MOST(PlaylistCadence.MONTHLY),
    // My Top is a live query over listening history, with no scheduled refresh.
    MY_TOP(null),
    WELCOME(null),
    GENRE_DISCOVERY(null);

    val isRecurring get() = cadence != null

    companion object {
        // Keep the experiment dormant on all builds, including restored navigation entries.
        const val GENRE_DISCOVERY_ENABLED = false
        const val GENRE_DISCOVERY_PREFIX = "discovery_rap_it_"
        const val AUTO_BOOKMARKED_PLAYLISTS_ENABLED = false

        fun isVisible(id: String): Boolean = when (id) {
            PlaylistEntity.DISCOVER_WEEKLY_PLAYLIST_ID,
            PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID,
            PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID -> AUTO_BOOKMARKED_PLAYLISTS_ENABLED
            else -> GENRE_DISCOVERY_ENABLED || !id.startsWith(GENRE_DISCOVERY_PREFIX)
        }

        fun fromId(id: String): GeneratedPlaylist? = when {
            id == PlaylistEntity.DISCOVER_WEEKLY_PLAYLIST_ID -> DISCOVER_WEEKLY
            id == PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID -> WEEKLY_MOST
            id == PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID -> MONTHLY_MOST
            id.startsWith(ChartBackendPolicy.PLAYLIST_PREFIX) &&
                ChartBackendPolicy.supportsMarket(id.removePrefix(ChartBackendPolicy.PLAYLIST_PREFIX)) -> CHART
            id.startsWith(GENRE_DISCOVERY_PREFIX) -> GENRE_DISCOVERY
            WelcomeGenre.fromId(id) != null -> WELCOME
            id.startsWith("radio_UC") -> ARTIST_RADIO
            id.startsWith("top_UC") -> ARTIST_TOP_TRACKS
            id.startsWith("top_playlist/") && id.substringAfter('/').toIntOrNull() != null -> MY_TOP
            else -> null
        }
    }
}

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey val id: String = generatePlaylistId(),
    val name: String,
    val browseId: String? = null,
    val createdAt: LocalDateTime? = currentLocalDateTime(),
    val lastUpdateTime: LocalDateTime? = currentLocalDateTime(),
    @ColumnInfo(name = "isEditable", defaultValue = true.toString())
    val isEditable: Boolean = true,
    val bookmarkedAt: LocalDateTime? = null,
    val remoteSongCount: Int? = null,
    val playEndpointParams: String? = null,
    val thumbnailUrl: String? = null,
    val shuffleEndpointParams: String? = null,
    val radioEndpointParams: String? = null,
    @ColumnInfo(name = "isLocal", defaultValue = false.toString())
    val isLocal: Boolean = false,
    @ColumnInfo(name = "isAutoSync", defaultValue = false.toString())
    val isAutoSync: Boolean = false,
) {
    companion object {
        const val LIKED_PLAYLIST_ID = "LP_LIKED"
        const val DOWNLOADED_PLAYLIST_ID = "LP_DOWNLOADED"
        const val STARRED_PLAYLIST_ID = "LP_STARRED"
        const val WEEKLY_MOST_PLAYLIST_ID = "LP_WEEKLY_MOST"
        const val MONTHLY_MOST_PLAYLIST_ID = "LP_MONTHLY_MOST"
        const val DISCOVER_WEEKLY_PLAYLIST_ID = "LP_DISCOVER_WEEKLY"

        fun generatePlaylistId() = "LP" + generateRandomAlphabeticIdSuffix()
    }

    val generated: GeneratedPlaylist?
        get() = GeneratedPlaylist.fromId(id)

    // A ranking's publication time is not a user edit.
    val libraryUpdateTime: LocalDateTime?
        get() = if (generated?.isRecurring == true) bookmarkedAt ?: createdAt else lastUpdateTime

    val shareLink: String?
        get() = browseId?.let { "https://music.youtube.com/playlist?list=$it" }

    fun localToggleLike() = copy(
        bookmarkedAt = if (bookmarkedAt != null) null else currentLocalDateTime(),
    )
}
