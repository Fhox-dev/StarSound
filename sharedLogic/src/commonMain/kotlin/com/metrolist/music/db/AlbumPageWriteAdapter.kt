package com.metrolist.music.db

import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.Artist as InnertubeArtist
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.data.remote.AlbumReleaseDateSource
import com.metrolist.music.repository.AlbumArtistInput
import com.metrolist.music.repository.AlbumWriteInput
import com.metrolist.music.repository.TrackArtistInput
import com.metrolist.music.repository.TrackWriteInput

/** Converts a fetched album page into database-neutral write records. */
fun AlbumPage.toLibraryWriteInput(): AlbumWriteInput {
    val incomingAlbum = AlbumEntity(
        id = album.browseId,
        playlistId = album.playlistId.takeIf(String::isNotBlank),
        title = album.title,
        year = album.year,
        releaseDate = releaseDate ?: album.releaseDate,
        releaseDateSource = if (releaseDate != null || album.releaseDate != null || album.year != null) {
            AlbumReleaseDateSource.YOUTUBE_MUSIC
        } else {
            null
        },
        albumType = album.albumType,
        thumbnailUrl = album.thumbnail,
        songCount = songs.size,
        duration = songs.sumOf { it.duration ?: 0 },
        explicit = album.explicit || songs.any { it.explicit },
    )
    val tracks = songs.map { song -> song.toLibraryTrackWriteInput(album) }
    val albumArtists = album.artists?.map { artist: InnertubeArtist -> AlbumArtistInput(id = artist.id, name = artist.name) }
    return AlbumWriteInput(album = incomingAlbum, tracks = tracks, artists = albumArtists)
}

fun SongItem.toLibraryTrackWriteInput(albumOverride: AlbumItem? = null): TrackWriteInput {
    val isExternalAlbumTrack = albumOverride?.browseId?.startsWith("itunes:") == true
    return TrackWriteInput(
        song = SongEntity(
            id = id,
            title = title,
            duration = duration ?: -1,
            thumbnailUrl = if (isExternalAlbumTrack) albumOverride?.thumbnail else thumbnail,
            albumId = if (isExternalAlbumTrack) albumOverride?.browseId else album?.id,
            albumName = if (isExternalAlbumTrack) albumOverride?.title else album?.name,
            explicit = explicit,
            libraryAddToken = libraryAddToken,
            libraryRemoveToken = libraryRemoveToken,
            isVideo = isVideoSong,
            isEpisode = isEpisode,
            uploadEntityId = uploadEntityId,
        ),
        artists = artists.map { artist -> TrackArtistInput(id = artist.id, name = artist.name) },
    )
}
