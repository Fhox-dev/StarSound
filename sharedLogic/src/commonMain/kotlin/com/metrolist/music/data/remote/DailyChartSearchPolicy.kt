package com.metrolist.music.data.remote

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.TitleFeaturingParser
import com.metrolist.music.utils.decomposeUnicode

/** Local filtering and catalogue lookup for daily charts. */
object DailyChartSearchPolicy {
    private val marks = Regex("[\\p{M}'’]+")
    private val separators = Regex("[^\\p{L}\\p{N}]+")

    private fun searchable(text: String) = decomposeUnicode(text, compatibility = false)
        .lowercase().replace(marks, "").replace(separators, " ").trim()

    fun filter(tracks: List<ChartTrack>, query: String): List<ChartTrack> {
        if (query.isBlank()) return tracks
        val normalized = searchable(query)
        if (normalized.isEmpty()) return tracks.filter { query.trim() in it.title }
        val terms = normalized.split(' ')
        return tracks.filter { track ->
            val text = searchable(track.title + " " + track.artists.joinToString(" "))
            terms.all { it in text }
        }
    }

    /** Prefer the audio catalogue. Check the displayed credits before broadening to title alone. */
    suspend fun findSong(
        track: ChartTrack,
        songs: suspend (String) -> List<SongItem>,
        summary: suspend (String) -> List<SongItem>,
        suggestions: suspend (String) -> List<SongItem> = { emptyList() },
    ): SongItem? {
        val query = (track.title + " " + track.artists.first()).trim()
        match(track, songs(query))?.let { return it }
        val parsed = TitleFeaturingParser.extract(track.title)
        val artists = (track.artists + parsed?.second.orEmpty()).distinctBy { it.lowercase() }
        val fullQuery = buildString {
            append(parsed?.first ?: track.title)
            append(" ").append(artists.first())
            if (artists.size > 1) append(" feat. ").append(artists.drop(1).joinToString(", "))
        }
        val searchCredits = artists.size > 1 || '(' in artists.first() || '（' in artists.first()
        if (searchCredits) {
            match(track, summary(fullQuery))?.let { return it }
        }
        val plainTitle = track.title.trim().trimEnd('!', '?', '.', '…', '！', '？').trim().ifBlank { track.title }
        return match(track, summary(plainTitle))
            ?: match(track, suggestions(track.title))
            ?: match(track, songs(plainTitle))
            ?: (if (!searchCredits || fullQuery != query) match(track, summary(query)) else null)
            ?: match(track, suggestions(query))
            ?: match(track, songs(track.artists.first() + " " + track.title))
    }

    fun match(track: ChartTrack, candidates: List<SongItem>): SongItem? =
        ChartTrackMatcher.bestMatch(track, candidates, allowAlbumAudio = true)
}
