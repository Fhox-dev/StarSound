package com.metrolist.music.utils

import com.metrolist.innertube.models.PlaylistItem
import java.text.Normalizer
import java.util.Locale

private val likedMusicPlaylistTitles = setOf(
    "starred",
    "liked music",
    "liked songs",
    "your likes",
    "musica che ti piace",
    "musica che mi piace",
    "brani che ti piacciono",
)

fun PlaylistItem.isLikedMusicPlaylist(): Boolean {
    if (id.equals("LM", ignoreCase = true)) return true

    val normalizedTitle = Normalizer.normalize(title.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    return normalizedTitle in likedMusicPlaylistTitles
}
