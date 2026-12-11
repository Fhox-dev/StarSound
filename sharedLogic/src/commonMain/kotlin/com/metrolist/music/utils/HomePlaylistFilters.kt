package com.metrolist.music.utils

import com.metrolist.innertube.models.PlaylistItem

fun PlaylistItem.isLikedMusicPlaylist(): Boolean {
    val normalizedTitle = decomposeUnicode(title.trim().lowercase(), compatibility = false)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    return isLikedMusicPlaylistIdentity(id, normalizedTitle)
}
