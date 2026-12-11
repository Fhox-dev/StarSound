package com.metrolist.music.playback

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.models.MediaMetadata

/** Video selection policy lives in sharedLogic; this adapter preserves Android call sites. */
private fun MediaMetadata.toVideoEditionSource() = VideoEditionSource(
    id = id,
    title = title,
    artists = artists.map { VideoEditionArtist(it.id, it.name) },
    duration = duration,
    musicVideoType = musicVideoType,
    isEpisode = isEpisode,
)

/** A video's favorite belongs to its matched audio track, never a stale match from another item. */
internal fun favoriteMetadataForEdition(
    current: MediaMetadata?,
    videoMediaId: String?,
    audio: MediaMetadata?,
): MediaMetadata? {
    current ?: return null
    if (current.id != videoMediaId) return current.takeUnless { it.isVideoSong }
    return audio?.takeUnless { it.isVideoSong }
}

internal fun proportionalVideoPosition(position: Long, sourceDuration: Long, targetDuration: Long): Long =
    VideoEditionPolicy.proportionalVideoPosition(position, sourceDuration, targetDuration)

internal fun rankVideoEditions(source: MediaMetadata, candidates: List<SongItem>): List<SongItem> =
    VideoEditionPolicy.rankVideoEditions(source.toVideoEditionSource(), candidates)

internal fun isAllowedOfficialVideoTitle(title: String): Boolean =
    VideoEditionPolicy.isAllowedOfficialVideoTitle(title)

internal fun isOfficialMusicVideoForArtist(
    song: SongItem,
    artistName: String,
    artistIds: Set<String>,
): Boolean = VideoEditionPolicy.isOfficialMusicVideoForArtist(song, artistName, artistIds)

internal fun isOfficialVideoMetadata(metadata: MediaMetadata): Boolean =
    VideoEditionPolicy.isOfficialVideoMetadata(metadata.toVideoEditionSource())

internal fun isOfficialVideoEdition(source: MediaMetadata, candidate: SongItem): Boolean =
    VideoEditionPolicy.isOfficialVideoEdition(source.toVideoEditionSource(), candidate)

internal fun matchingAudioEdition(source: MediaMetadata, candidates: List<SongItem>): SongItem? =
    VideoEditionPolicy.matchingAudioEdition(source.toVideoEditionSource(), candidates)

fun youtubeVideoThumbnail(videoId: String, original: String? = null): String =
    VideoEditionPolicy.youtubeVideoThumbnail(videoId, original)
