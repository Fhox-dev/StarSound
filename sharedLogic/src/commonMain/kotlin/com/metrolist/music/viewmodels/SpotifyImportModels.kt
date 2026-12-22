package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.spotify.SpotifyExportTrack

enum class SpotifyImportPhase { PENDING, RESOLVING, READY, FAILED, SAVED }

enum class SpotifyImportError { INVALID_FILE, FILE_TOO_LARGE, READ_FAILED, SAVE_FAILED }

data class SpotifyImportPlaylist(
    val id: String,
    val name: String,
    val sourceName: String = name,
    val total: Int,
    val processed: Int = 0,
    val matched: Int = 0,
    val unmatched: Int = 0,
    val failed: Int = 0,
    val thumbnails: List<String> = emptyList(),
    val coverThumbnails: List<String> = emptyList(),
    val spotifyArtworkUrl: String? = null,
    val tracks: List<SpotifyImportTrack> = emptyList(),
    val phase: SpotifyImportPhase = SpotifyImportPhase.PENDING,
    val savedPlaylistId: String? = null,
)

data class SpotifyImportTrack(
    val title: String,
    val artists: List<String>,
    val albumArtworkUrl: String?,
    val matchedSong: SongItem? = null,
    val resolved: Boolean = false,
)

sealed interface SpotifyImportTrackOutcome {
    data class Matched(val song: SongItem) : SpotifyImportTrackOutcome
    data object Unmatched : SpotifyImportTrackOutcome
    data object Failed : SpotifyImportTrackOutcome
}

data class SpotifyImportUiState(
    val playlists: List<SpotifyImportPlaylist> = emptyList(),
    val reading: Boolean = false,
    val saving: Boolean = false,
    val error: SpotifyImportError? = null,
    val savedCount: Int = 0,
) {
    val canSave: Boolean
        get() = !reading && !saving && playlists.none {
            it.phase == SpotifyImportPhase.PENDING || it.phase == SpotifyImportPhase.RESOLVING
        } && playlists.any { it.phase == SpotifyImportPhase.READY && it.matched > 0 }
}

/** Pure projection from imported rows and resolution results to the visible card state. */
object SpotifyImportStatePolicy {
    fun previewTracks(
        tracks: List<SpotifyExportTrack>,
        outcomes: List<SpotifyImportTrackOutcome?>,
    ): List<SpotifyImportTrack> = tracks.mapIndexed { index, track ->
        SpotifyImportTrack(
            title = track.title,
            artists = track.artists,
            albumArtworkUrl = track.albumArtworkUrl,
            matchedSong = (outcomes.getOrNull(index) as? SpotifyImportTrackOutcome.Matched)?.song,
            resolved = outcomes.getOrNull(index) != null,
        )
    }

    fun recordResolvedTrack(
        current: SpotifyImportPlaylist,
        sourceTracks: List<SpotifyExportTrack>,
        outcomes: List<SpotifyImportTrackOutcome?>,
        index: Int,
    ): SpotifyImportPlaylist {
        val outcome = outcomes.getOrNull(index) ?: return current
        val matched = outcomes.filterIsInstance<SpotifyImportTrackOutcome.Matched>()
        val exportCover = sourceTracks.take(4).mapNotNull { it.albumArtworkUrl }
        val resolvedCover = outcomes.take(4)
            .filterIsInstance<SpotifyImportTrackOutcome.Matched>()
            .mapNotNull { it.song.thumbnail }
        return current.copy(
            processed = current.processed + 1,
            matched = current.matched + if (outcome is SpotifyImportTrackOutcome.Matched) 1 else 0,
            unmatched = current.unmatched + if (outcome == SpotifyImportTrackOutcome.Unmatched) 1 else 0,
            failed = current.failed + if (outcome == SpotifyImportTrackOutcome.Failed) 1 else 0,
            thumbnails = matched.mapNotNull { it.song.thumbnail }.take(4),
            coverThumbnails = exportCover.ifEmpty { resolvedCover },
            tracks = previewTracks(sourceTracks, outcomes),
        )
    }

    fun refreshResolvedTracks(
        current: SpotifyImportPlaylist,
        sourceTracks: List<SpotifyExportTrack>,
        outcomes: List<SpotifyImportTrackOutcome?>,
    ): SpotifyImportPlaylist {
        val matched = outcomes.filterIsInstance<SpotifyImportTrackOutcome.Matched>()
        val exportCover = sourceTracks.take(4).mapNotNull { it.albumArtworkUrl }
        val resolvedCover = outcomes.take(4)
            .filterIsInstance<SpotifyImportTrackOutcome.Matched>()
            .mapNotNull { it.song.thumbnail }
        return current.copy(
            processed = outcomes.count { it != null },
            matched = matched.size,
            unmatched = outcomes.count { it == SpotifyImportTrackOutcome.Unmatched },
            failed = outcomes.count { it == SpotifyImportTrackOutcome.Failed },
            thumbnails = matched.mapNotNull { it.song.thumbnail }.take(4),
            coverThumbnails = exportCover.ifEmpty { resolvedCover },
            tracks = previewTracks(sourceTracks, outcomes),
        )
    }
}
