package com.metrolist.music.utils.spotify

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.TitleFeaturingParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

/** Search the same sources as the search bar. A suggestion still has to identify the recording. */
object SpotifySongSearch {
    suspend fun find(
        source: SpotifyExportTrack,
        album: String?,
        titleFirst: Boolean,
        suggestions: suspend (String) -> List<SongItem>,
        songs: suspend (String) -> List<SongItem>,
        summary: suspend (String) -> List<SongItem>,
    ): SongItem? {
        val title = source.title.trim().ifEmpty { return null }
        val artist = source.artists.firstOrNull()?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val query = "$title $artist"
        var consecutiveFailures = 0
        var video: SongItem? = null

        suspend fun lookup(timeout: Long = 4_000L, fetch: suspend () -> List<SongItem>): SongItem? {
            val candidates = try {
                withTimeoutOrNull(timeout) { fetch() } ?: error("Track search timed out")
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                if (++consecutiveFailures >= 2) {
                    if (error is CancellationException) throw IllegalStateException("Search interrupted", error)
                    throw error
                }
                return null
            }
            consecutiveFailures = 0
            val scored = candidates.mapNotNull { song ->
                if (song.isEpisode || song.id.isBlank()) return@mapNotNull null
                val score = SpotifyTrackCandidateScoring.score(
                    source, album, song.title, song.artists.map { it.name },
                    song.duration?.takeIf { it > 0 }, song.album?.name,
                ) ?: return@mapNotNull null
                song to score
            }
            if (video == null) video = scored.filter { it.first.isVideoSong }.maxByOrNull { it.second }?.first
            val song = scored.filterNot { it.first.isVideoSong }.maxByOrNull { it.second }?.first ?: return null
            // Suggestions often omit the duration. Keep the known length in the playlist.
            return if (song.duration == null && source.durationSeconds != null) {
                song.copy(duration = source.durationSeconds)
            } else song
        }

        if (titleFirst) lookup(1_600) { suggestions(title) }?.let { return it }
        lookup { songs(query) }?.let { return it }
        if (!titleFirst) lookup(1_600) { suggestions(title) }?.let { return it }
        lookup { summary(title) }?.let { return it }
        val plainTitle = TitleFeaturingParser.extract(title)?.first?.takeIf(String::isNotBlank) ?: title
        return lookup { songs(plainTitle) } ?: lookup { summary(query) } ?: video
    }
}
