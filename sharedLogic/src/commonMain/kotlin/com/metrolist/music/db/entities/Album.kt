/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.music.data.remote.AlbumReleaseDateSource

@Immutable
data class Album(
    @Embedded
    val album: AlbumEntity,
    @Relation(
        entity = ArtistEntity::class,
        entityColumns = ["id"],
        parentColumns = ["id"],
        associateBy =
        Junction(
            value = AlbumArtistMap::class,
            parentColumns = ["albumId"],
            entityColumns = ["artistId"],
        ),
    )
    val artists: List<ArtistEntity> = emptyList(),
    val songCountListened: Int? = 0,
    val timeListened: Long? = 0
) : LocalItem() {
    override val id: String
        get() = album.id
    override val title: String
        get() = album.title
    override val thumbnailUrl: String?
        get() = album.thumbnailUrl
}

fun AlbumEntity.isSingleRelease(): Boolean {
    val type = albumType?.trim()?.lowercase().orEmpty()
    return when {
        type == "ep" || type.startsWith("ep ") || "extended play" in type -> false
        songCount == 1 -> true
        else -> "single" in type || "singol" in type
    }
}

fun AlbumItem.toAlbumEntity() = Album(
    album = AlbumEntity(
        id = browseId,
        playlistId = playlistId.takeIf(String::isNotBlank),
        title = title,
        year = year,
        releaseDate = releaseDate,
        releaseDateSource = if (releaseDate != null || year != null) AlbumReleaseDateSource.YOUTUBE_MUSIC else null,
        albumType = albumType,
        thumbnailUrl = thumbnail,
        explicit = explicit,
        songCount = if (albumType?.contains("Single", ignoreCase = true) == true) 1 else 0,
        duration = 0,
    ),
    artists = artists?.mapNotNull { a -> a.id?.let { ArtistEntity(id = it, name = a.name) } } ?: emptyList(),
)
