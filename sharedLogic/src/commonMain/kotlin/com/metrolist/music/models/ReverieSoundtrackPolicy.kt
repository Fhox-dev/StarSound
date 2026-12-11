package com.metrolist.music.models

/** Platform-free track facts needed to keep recap chapter soundtracks varied. */
data class ReverieSoundtrackCandidate(
    val key: String,
    val id: String,
    val artistIds: Set<String?>,
    val artistKeys: Set<String>,
    val albumId: String?,
)

/** Selects tracks in chapter order while preserving spotlight tracks and avoiding adjacent artists. */
fun assignReverieSoundtracks(
    chapters: List<ReverieChapter>,
    available: List<ReverieSoundtrackCandidate>,
    genreCandidate: ReverieSoundtrackCandidate?,
    artistId: String?,
    albumId: String?,
): Map<ReverieChapter, ReverieSoundtrackCandidate> {
    val tracks = available.distinctBy { it.id }
    val spotlights = setOf(ReverieChapter.SONG, ReverieChapter.ARTIST, ReverieChapter.ALBUM)
    val used = mutableSetOf<String>()
    val artistUses = mutableMapOf<String, Int>()
    val selected = linkedMapOf<ReverieChapter, ReverieSoundtrackCandidate>()

    fun preferred(chapter: ReverieChapter): List<ReverieSoundtrackCandidate> = when (chapter) {
        ReverieChapter.SONG -> tracks.take(1)
        ReverieChapter.ARTIST -> tracks.filter { artistId in it.artistIds }
        ReverieChapter.ALBUM -> tracks.filter { it.albumId == albumId }
        ReverieChapter.GENRES -> listOfNotNull(genreCandidate)
        else -> emptyList()
    }

    fun choose(chapter: ReverieChapter): ReverieSoundtrackCandidate? {
        val candidates = tracks.filter { it.id !in used }
        val preferred = preferred(chapter)
        val previous = chapters.getOrNull(chapters.indexOf(chapter) - 1)
            ?.let { selected[it]?.artistKeys }.orEmpty()
        val selection = preferred.firstOrNull { it.id !in used }
            ?: preferred.firstOrNull().takeIf { chapter in spotlights }
            ?: candidates.minWithOrNull(
                compareBy<ReverieSoundtrackCandidate> { track -> track.artistKeys.count { it in previous } }
                    .thenBy { track -> track.artistKeys.sumOf { artistUses[it] ?: 0 } },
            )
            ?: tracks.firstOrNull()
        selection?.let {
            used.add(it.id)
            it.artistKeys.forEach { key -> artistUses[key] = (artistUses[key] ?: 0) + 1 }
        }
        return selection
    }

    if (tracks.size >= chapters.size) {
        listOf(ReverieChapter.SONG, ReverieChapter.ARTIST, ReverieChapter.ALBUM)
            .filter { it in chapters }
            .forEach { chapter -> choose(chapter)?.let { selected[chapter] = it } }
    }

    var pairTrack: ReverieSoundtrackCandidate? = null
    var pairSize = 0
    chapters.forEach { chapter ->
        if (chapter in spotlights) {
            if (chapter !in selected) choose(chapter)?.let { selected[chapter] = it }
            pairTrack = null
            pairSize = 0
        } else {
            if (pairSize == 0) pairTrack = choose(chapter)
            pairTrack?.let { selected[chapter] = it }
            pairSize = (pairSize + 1) % 2
        }
    }
    return selected
}
