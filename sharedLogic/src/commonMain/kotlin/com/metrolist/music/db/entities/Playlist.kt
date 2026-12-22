/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation

@Immutable
data class Playlist(
    @Embedded
    val playlist: PlaylistEntity,
    val songCount: Int,
    @Relation(
        entity = SongEntity::class,
        entityColumns = ["id"],
        parentColumns = ["id"],
        projection = ["thumbnailUrl"],
        associateBy =
        Junction(
            value = PlaylistSongMapPreview::class,
            parentColumns = ["playlistId"],
            entityColumns = ["songId"],
        ),
    )
    val songThumbnails: List<String?>,
) : LocalItem() {
    override val id: String
        get() = playlist.id
    override val title: String
        get() = playlist.name
    override val thumbnailUrl: String?
        get() = playlist.thumbnailUrl
    val thumbnails: List<String>
        get() {
            val playlistThumbnail = playlist.thumbnailUrl
            return if (playlistThumbnail != null) listOf(playlistThumbnail) else songThumbnails.filterNotNull()
        }
}
