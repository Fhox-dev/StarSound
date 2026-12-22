package com.metrolist.music.viewmodels

import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import java.text.Normalizer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object PlaylistTrackResolver {
    private val videoLabel = Regex(
        """(?i)^(?:(?:official|oficial|visual|music|lyric|lyrics|musical)\s+)*(?:video\s*clip|video|audio|mv|lyrics?)(?:\s+(?:oficial|official|musical|hd|4k))*$"""
    )
    private val brackets = Regex("""[\[(]([^\])]+)[\])]""")
    private val separator = Regex("""\s+[-–—|]\s+""")
    private val marks = Regex("""\p{M}+""")
    private val punctuation = Regex("""[^\p{L}\p{N}]+""")
    private val collaborators = Regex("""(?i)\s+(?:y|and|&|x|feat\.?|ft\.?)\s+|,\s*""")
    private val channelSuffix = Regex("""(?i)(?:\s*-\s*topic|vevo|\s+official)$""")

    private fun key(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(marks, "").replace(punctuation, " ").trim()

    private fun clean(text: String) = brackets.replace(text) {
        if (videoLabel.matches(key(it.groupValues[1]))) "" else it.value
    }.trim()

    internal class Request(private val source: SongItem) {
        private val parts = clean(source.title).split(separator)
            .filterNot { videoLabel.matches(key(it)) }
        private val embedded = parts.size >= 2
        private val artist = if (embedded) parts.first() else
            source.artists.firstOrNull()?.name.orEmpty().replace(channelSuffix, "").trim()
        private val title = parts.drop(if (embedded) 1 else 0).joinToString(" - ")
        val query = "$title $artist".trim()
        private val titleKey = key(title)
        private val artistKeys = (listOf(artist) + artist.split(collaborators).take(1))
            .map(::key).filter(String::isNotEmpty)

        fun match(items: List<SongItem>): SongItem? = items.asSequence()
            .filter { it.id != source.id && !it.isVideoSong && !it.isEpisode }
            .filter { titleKey.isNotEmpty() && key(clean(it.title)) == titleKey }
            .filter { track -> track.artists.any { key(it.name) in artistKeys } }
            .minByOrNull { track ->
                val from = source.duration ?: 0
                val to = track.duration ?: 0
                if (from > 0 && to > 0) kotlin.math.abs(from - to) else Int.MAX_VALUE
            }
    }

    suspend fun find(source: SongItem): SongItem? {
        val request = Request(source)
        if (request.query.isBlank()) return null
        val songs = YouTube.search(request.query, YouTube.SearchFilter.FILTER_SONG)
        currentCoroutineContext().ensureActive()
        request.match(songs.getOrNull()?.items.orEmpty().filterIsInstance<SongItem>())?.let { return it }
        val summary = YouTube.searchSummary(request.query)
        currentCoroutineContext().ensureActive()
        return request.match(summary.getOrNull()?.summaries.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>())
    }
}
