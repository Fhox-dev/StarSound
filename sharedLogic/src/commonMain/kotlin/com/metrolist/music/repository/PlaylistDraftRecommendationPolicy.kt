package com.metrolist.music.repository

/** Platform-neutral fields used to rank candidate tracks for a playlist draft. */
data class PlaylistDraftSong(
    val id: String,
    val title: String,
    val artists: List<String>,
    val isEpisode: Boolean,
)

/** Playlist creation result shared by Android, desktop, and Apple presentation state. */
data class CreatedPlaylist(val id: String, val savedLocally: Boolean)

/** Keeps the existing artist/title ranking and page rotation independent of Media3 and Room. */
object PlaylistDraftRecommendationPolicy {
    fun uniquePlaylistName(base: String, existingNames: Collection<String>): String {
        val names = existingNames.map { it.lowercase() }.toSet()
        if (base.lowercase() !in names) return base
        var suffix = 2
        while ("$base $suffix".lowercase() in names) suffix++
        return "$base $suffix"
    }

    fun recommendations(
        candidates: List<PlaylistDraftSong>,
        selected: List<PlaylistDraftSong>,
        title: String,
        page: Int,
    ): List<PlaylistDraftSong> {
        val selectedIds = selected.map { it.id }.toSet()
        val artists = selected.flatMap { it.artists }.map { it.lowercase() }.toSet()
        val words = title.lowercase().split(Regex("\\W+")).filter { it.length >= 3 }
        val ranked = candidates.asSequence()
            .filterNot { it.id in selectedIds || it.isEpisode }
            .distinctBy { it.id }
            .sortedByDescending { song ->
                val artistMatch = song.artists.count { it.lowercase() in artists }
                val text = "${song.title} ${song.artists.joinToString { it }}".lowercase()
                artistMatch * 2 + words.count { it in text }
            }
            .toList()
        if (ranked.isEmpty()) return emptyList()
        val start = ((page.toLong() * 8) % ranked.size).toInt()
        return (ranked.drop(start) + ranked.take(start)).take(12)
    }
}
