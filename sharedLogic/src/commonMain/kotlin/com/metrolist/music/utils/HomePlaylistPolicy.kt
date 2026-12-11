package com.metrolist.music.utils

private val likedMusicPlaylistTitles = setOf(
    "starred",
    "liked music",
    "liked songs",
    "your likes",
    "musica che ti piace",
    "musica che mi piace",
    "brani che ti piacciono",
)

/** Applies the same playlist identity rules after shared Unicode normalization. */
fun isLikedMusicPlaylistIdentity(id: String, normalizedTitle: String): Boolean =
    id.equals("LM", ignoreCase = true) || normalizedTitle in likedMusicPlaylistTitles
