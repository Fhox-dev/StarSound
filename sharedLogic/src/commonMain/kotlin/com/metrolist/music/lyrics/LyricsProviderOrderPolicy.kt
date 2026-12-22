package com.metrolist.music.lyrics

enum class LyricsTier { PLAIN, SYNCED_LINE, SYNCED_WORD }

/** Stable provider identifiers and preference ordering shared by lyric adapters. */
object LyricsProviderOrderPolicy {
    val providerNames = listOf(
        "LrcLib",
        "BetterLyricsUnison",
        "BetterLyricsSillaba",
        "BetterLyrics",
        "Paxsenix",
        "KuGou",
        "LyricsPlus",
        "YouTubeSubtitle",
        "YouTube",
    )

    fun deserialize(orderString: String): List<String> = if (orderString.isBlank()) {
        providerNames
    } else {
        orderString.split(",").map { it.trim() }.filter { it in providerNames }
    }

    fun serialize(providers: List<String>): String = providers
        .filter { it in providerNames }
        .joinToString(",")

    fun tieBreakPriority(providerName: String): Int = providerNames.indexOf(providerName)
        .let { if (it == -1) Int.MAX_VALUE else it }
}
