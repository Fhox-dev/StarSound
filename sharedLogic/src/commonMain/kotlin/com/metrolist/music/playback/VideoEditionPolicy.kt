package com.metrolist.music.playback

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.metrolist.music.utils.ArtistNameMatcher
import com.metrolist.music.utils.decomposeUnicode
import kotlin.math.abs
import kotlin.math.roundToLong

data class VideoEditionArtist(
    val id: String?,
    val name: String,
)

data class VideoEditionSource(
    val id: String,
    val title: String,
    val artists: List<VideoEditionArtist>,
    val duration: Int,
    val musicVideoType: String? = null,
    val isEpisode: Boolean = false,
)

object VideoEditionPolicy {
    private val editionNoise = setOf("official", "music", "video", "audio", "hd", "4k", "feat", "featuring")
    private val editionAccents = Regex("\\p{M}")
    private val editionSuffix = Regex("\\([^)]*(official|video|audio|lyrics)[^)]*\\)|\\[[^]]*(official|video|audio|lyrics)[^]]*]")
    private val editionSeparator = Regex("[^\\p{L}\\p{N}]+")
    private val disallowedVideoTitle = Regex(
        "(?i)(^|[^\\p{L}\\p{N}])(?:lyrics?|karaoke|instrumental|backing[ -]?track|sing[ -]?along|cover|re[ -]?upload(?:ed)?|unofficial|fan[ -]?made|fan[ -]?edit|tribute|nightcore|slowed|sped[ -]?up|reaction|tutorial|visuali[sz]er|audio[ -]?only|full[ -]?album)(?=$|[^\\p{L}\\p{N}])",
    )

    fun proportionalVideoPosition(position: Long, sourceDuration: Long, targetDuration: Long): Long {
        if (targetDuration <= 0) return position.coerceAtLeast(0)
        if (sourceDuration <= 0) return position.coerceIn(0, targetDuration - 1)
        return ((position.coerceAtLeast(0).toDouble() / sourceDuration) * targetDuration)
            .roundToLong().coerceIn(0, targetDuration - 1)
    }

    fun isAllowedOfficialVideoTitle(title: String): Boolean =
        title.isNotBlank() && !disallowedVideoTitle.containsMatchIn(title)

    fun isOfficialMusicVideoForArtist(
        song: SongItem,
        artistName: String,
        artistIds: Set<String>,
    ): Boolean = song.musicVideoType == MUSIC_VIDEO_TYPE_OMV &&
        !song.isEpisode &&
        isAllowedOfficialVideoTitle(song.title) &&
        song.artists.any { credit ->
            (credit.id != null && credit.id in artistIds) ||
                ArtistNameMatcher.normalize(artistName).isNotBlank() &&
                ArtistNameMatcher.normalize(credit.name) == ArtistNameMatcher.normalize(artistName)
        }

    fun isOfficialVideoMetadata(metadata: VideoEditionSource): Boolean =
        metadata.musicVideoType == MUSIC_VIDEO_TYPE_OMV &&
            isAllowedOfficialVideoTitle(metadata.title) &&
            metadata.artists.any { artist -> ArtistNameMatcher.normalize(artist.name).isNotBlank() }

    fun isOfficialVideoEdition(source: VideoEditionSource, candidate: SongItem): Boolean {
        if (candidate.musicVideoType != MUSIC_VIDEO_TYPE_OMV || candidate.isEpisode ||
            !isAllowedOfficialVideoTitle(candidate.title) || source.artists.isEmpty()
        ) return false

        val matchingArtist = candidate.artists.any { credit ->
            source.artists.any { artist ->
                (artist.id != null && credit.id == artist.id) ||
                    ArtistNameMatcher.normalize(artist.name).isNotBlank() &&
                    ArtistNameMatcher.normalize(credit.name) == ArtistNameMatcher.normalize(artist.name)
            }
        }
        if (!matchingArtist) return false

        val artistNames = source.artists.map { it.name }
        val sourceTitle = editionTitleWords(source.title, artistNames)
        val candidateTitle = editionTitleWords(candidate.title, artistNames)
        if (sourceTitle.isEmpty() || candidateTitle.isEmpty()) return false
        val overlap = sourceTitle.intersect(candidateTitle).size.toDouble()
        val sourceCoverage = overlap / sourceTitle.size
        val candidatePrecision = overlap / candidateTitle.size
        val minimumCoverage = if (sourceTitle.size == 1) 1.0 else 0.8
        if (sourceCoverage < minimumCoverage || candidatePrecision < 0.5) return false

        val sourceDuration = source.duration
        val candidateDuration = candidate.duration
        if (sourceDuration > 0 && candidateDuration != null && candidateDuration > 0 &&
            abs(sourceDuration - candidateDuration) > maxOf(30, sourceDuration / 5)
        ) return false
        return true
    }

    fun rankVideoEditions(source: VideoEditionSource, candidates: List<SongItem>): List<SongItem> =
        rankEditions(source, candidates.filter { isOfficialVideoEdition(source, it) })

    fun matchingAudioEdition(source: VideoEditionSource, candidates: List<SongItem>): SongItem? {
        val artists = source.artists.flatMap { editionWords(it.name) }.toSet()
        val originalTitle = editionWords(source.title)
        val title = (originalTitle - artists).ifEmpty { originalTitle }
        if (title.isEmpty()) return null
        return rankEditions(source, candidates.filterNot { it.isVideoSong }).firstOrNull { candidate ->
            val words = editionWords(candidate.title)
            val credits = candidate.artists.flatMap { editionWords(it.name) }.toSet()
            val titleOverlap = title.intersect(words).size.toDouble() / title.size
            val artistOverlap = artists.intersect(credits + words).size.toDouble() / artists.size.coerceAtLeast(1)
            val duration = candidate.duration ?: 0
            val durationMatches = source.duration <= 0 || duration <= 0 ||
                abs(source.duration.toLong() - duration) <= maxOf(45L, source.duration / 4L)
            !candidate.isVideoSong && titleOverlap >= .75 &&
                (artists.isEmpty() || artistOverlap >= .5) && durationMatches
        }
    }

    fun youtubeVideoThumbnail(videoId: String, original: String? = null): String = original
        ?.takeIf { it.startsWith("https://i.ytimg.com/vi/$videoId/") || it.startsWith("https://i.ytimg.com/vi_webp/$videoId/") }
        ?.substringBefore('?')?.substringBefore('=') ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    private fun editionWords(text: String): Set<String> = decomposeUnicode(text, compatibility = false)
        .replace(editionAccents, "").lowercase()
        .replace(editionSuffix, " ").split(editionSeparator)
        .filter { it.isNotBlank() && it !in editionNoise }.toSet()

    private fun editionTitleWords(title: String, artistNames: List<String>): Set<String> {
        var cleaned = title
        for (artistName in artistNames.sortedByDescending(String::length)) {
            if (artistName.isBlank()) continue
            val artist = Regex.escape(artistName.trim())
            cleaned = cleaned
                .replace(Regex("(?i)^\\s*$artist\\s*[-â€“â€”:]\\s*"), "")
                .replace(Regex("(?i)\\s*[-â€“â€”:]\\s*$artist\\s*$"), "")
        }
        return decomposeUnicode(cleaned, compatibility = false)
            .replace(editionAccents, "")
            .replace(editionSuffix, " ")
            .lowercase()
            .split(editionSeparator)
            .filter { it.isNotBlank() && it !in editionNoise }
            .toSet()
    }

    private fun rankEditions(source: VideoEditionSource, candidates: List<SongItem>): List<SongItem> {
        val artists = source.artists.flatMap { editionWords(it.name) }.toSet()
        val originalTitle = editionWords(source.title)
        val title = (originalTitle - artists).ifEmpty { originalTitle }
        fun score(item: SongItem): Double {
            val words = editionWords(item.title)
            val artistWords = item.artists.flatMap { editionWords(it.name) }.toSet()
            val titleMatch = title.intersect(words).size.toDouble() / title.size.coerceAtLeast(1)
            val creditedArtistMatch = artists.intersect(artistWords).size.toDouble() / artists.size.coerceAtLeast(1)
            val titleArtistMatch = artists.intersect(words).size.toDouble() / artists.size.coerceAtLeast(1)
            val artistMatch = maxOf(creditedArtistMatch, titleArtistMatch * .6)
            val matchingArtistChannel = source.artists.mapNotNull { it.id }.toSet()
                .intersect(item.artists.mapNotNull { it.id }.toSet()).isNotEmpty()
            val duration = item.duration ?: 0
            val durationPenalty = if (source.duration > 0 && duration > 0) {
                (abs(source.duration.toLong() - duration).toDouble() / source.duration).coerceAtMost(1.0)
            } else 0.0
            val officialVideoBonus = if (item.musicVideoType == MUSIC_VIDEO_TYPE_OMV) {
                if (matchingArtistChannel) 100.0 else 40.0
            } else -100.0
            val nonVisualTitlePenalty = if (
                Regex("\\b(lyrics?|audio|visualizer|karaoke)\\b", RegexOption.IGNORE_CASE).containsMatchIn(item.title)
            ) 8.0 else 0.0
            return officialVideoBonus + titleMatch * 4 + artistMatch * 3 - durationPenalty - nonVisualTitlePenalty
        }
        return candidates.asSequence()
            .distinctBy { it.id }
            .sortedByDescending(::score)
            .toList()
    }
}
