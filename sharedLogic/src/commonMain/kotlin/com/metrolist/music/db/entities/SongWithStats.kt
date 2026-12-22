/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.Junction
import androidx.room3.Relation

data class SongWithStats(
    val id: String,
    val title: String,
    @Relation(
        entity = ArtistEntity::class,
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(
            value = SortedSongArtistMap::class,
            parentColumns = ["songId"],
            entityColumns = ["artistId"]
        )
    )
    val artists: List<ArtistEntity>,
    val thumbnailUrl: String,
    val artistName: String?,
    val songCountListened: Int,
    val timeListened: Long?,
    val isVideo: Boolean = false,
)
