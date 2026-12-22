package com.metrolist.music.discovery

import com.metrolist.innertube.models.SongItem
import kotlin.random.Random

/** Candidate filters and stable selection rules for Discovery Weekly. */
object DiscoveryWeeklyPolicy {
    const val TARGET_SIZE = 25
    const val MAX_PER_ARTIST = 2
    const val SEED_COUNT = 15
    const val PER_SEED_CANDIDATES = 4
    const val MIN_CANDIDATES = 10

    private val viralPattern = Regex(
        """(sped up|slowed( down)?|nightcore|8d audio|tiktok|\bmashup\b|\bedit\b)""",
        RegexOption.IGNORE_CASE,
    )

    fun toleratesViral(historyTitles: List<String>): Boolean = historyTitles.isEmpty() ||
        historyTitles.count(viralPattern::containsMatchIn).toDouble() / historyTitles.size >= 0.15

    fun eligible(
        song: SongItem,
        excludedIds: Set<String>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        toleratesViral: Boolean,
    ): Boolean = song.id !in excludedIds &&
        (!hideExplicit || !song.explicit) &&
        (!hideVideoSongs || !song.isVideoSong) &&
        (toleratesViral || !viralPattern.containsMatchIn(song.title))

    fun eligibleSongs(
        songs: List<SongItem>,
        excludedIds: Set<String>,
        hideExplicit: Boolean,
        hideVideoSongs: Boolean,
        toleratesViral: Boolean,
    ): List<SongItem> = songs.filter {
        eligible(it, excludedIds, hideExplicit, hideVideoSongs, toleratesViral)
    }

    fun rankAndLimit(candidates: List<SongItem>, seed: Long): List<SongItem> {
        val perArtistCount = mutableMapOf<String, Int>()
        return candidates.distinctBy { it.id }
            .shuffled(Random(seed))
            .filter { song ->
                val artistKey = song.artists.firstOrNull()?.id ?: song.artists.firstOrNull()?.name ?: song.id
                val count = perArtistCount[artistKey] ?: 0
                (count < MAX_PER_ARTIST).also { keep -> if (keep) perArtistCount[artistKey] = count + 1 }
            }
            .take(TARGET_SIZE)
    }
}
