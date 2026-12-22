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
data class AlbumWithSongs(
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
    val artists: List<ArtistEntity>,
    @Relation(
        entity = SongEntity::class,
        entityColumns = ["id"],
        parentColumns = ["id"],
        associateBy =
        Junction(
            value = SortedSongAlbumMap::class,
            parentColumns = ["albumId"],
            entityColumns = ["songId"],
        ),
    )
    val songs: List<Song>,
)
