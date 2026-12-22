package com.metrolist.music.repository

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import kotlinx.serialization.Serializable

@Serializable
data class CachedGlobalChartSong(
    val id: String,
    val title: String,
    val artists: List<String>,
    val thumbnail: String,
    val explicit: Boolean = false,
) {
    fun toSongItem() = SongItem(
        id = id,
        title = title,
        artists = artists.map { Artist(name = it, id = null) },
        thumbnail = thumbnail,
        explicit = explicit,
    )

    companion object {
        fun fromSongItem(item: SongItem) = CachedGlobalChartSong(
            id = item.id,
            title = item.title,
            artists = item.artists.map { it.name },
            thumbnail = item.thumbnail,
            explicit = item.explicit,
        )
    }
}

object GlobalTop50CachePolicy {
    const val MAX_AGE_MILLIS = 24 * 60 * 60 * 1_000L

    fun isExpired(lastUpdateMillis: Long, nowMillis: Long): Boolean =
        nowMillis - lastUpdateMillis > MAX_AGE_MILLIS
}
