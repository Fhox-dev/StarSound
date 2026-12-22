/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.discovery

import android.content.Context
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.metrolist.innertube.pages.HomePage
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.models.HeroCarouselItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

internal const val HERO_CAROUSEL_TARGET_SIZE = 10

class HeroCarouselGenerator(
    private val database: MusicDatabase,
    context: Context,
) {
    private val artworkVerifier = MusicVideoArtworkVerifier(context)

    suspend fun generate(
        homePage: HomePage?,
        seed: Long,
        fallbackAlbums: List<AlbumItem> = emptyList(),
        previousArtistIds: Set<String> = emptySet(),
        previousFirstArtistId: String? = null,
        hideExplicit: Boolean = false,
        hideVideos: Boolean = false,
        onVideoResolved: suspend (List<HeroCarouselItem.MusicVideo>) -> Unit = {},
    ): List<HeroCarouselItem.MusicVideo> = coroutineScope {
        if (hideVideos) return@coroutineScope emptyList()
        val recent = database.mostPlayedArtists(0L, limit = 80).first()
            .filter { it.artist.isYouTubeArtist && !it.artist.isPodcastChannel }
            .sortedByDescending { it.timeListened }
        val favorites = recent.filter { (it.timeListened ?: 0).toLong() >= 300_000L }
            .ifEmpty { recent }
            .take(20)
            .ifEmpty { database.artistsBookmarkedByCreateDateAsc().first() }
        val feedItems = homePage?.sections.orEmpty().flatMap { it.items }
        val personalSeeds = favorites.filterNot { it.artist.isPodcastChannel }
            .map { HeroCarouselItem.ArtistRadio(it.id, it.artist.name, it.artist.thumbnailUrl) }
        val feedSeeds = feedItems
            .filterIsInstance<ArtistItem>()
            .map { HeroCarouselItem.ArtistRadio(it.id, it.title, it.thumbnail) }
        val trackArtistSeeds = feedItems
            .filterIsInstance<SongItem>()
            .flatMap { it.artists }
            .mapNotNull { artist ->
                artist.id?.let { HeroCarouselItem.ArtistRadio(it, artist.name, null) }
            }
        val albumArtistSeeds = fallbackAlbums
            .flatMap { it.artists.orEmpty() }
            .mapNotNull { artist ->
                artist.id?.let { HeroCarouselItem.ArtistRadio(it, artist.name, null) }
            }
        val selectedPersonalSeeds =
            selectArtistRadios(personalSeeds, previousArtistIds, seed, previousFirstArtistId)
        val personalIds = personalSeeds.mapTo(mutableSetOf()) { it.artistId }
        val fallbackSeeds = selectArtistRadios(
            (feedSeeds + trackArtistSeeds + albumArtistSeeds).filterNot { it.artistId in personalIds },
            previousArtistIds, seed, previousFirstArtistId,
        )
        val seeds = selectedPersonalSeeds.ifEmpty { fallbackSeeds }
        val selected = mutableListOf<HeroCarouselItem.MusicVideo>()
        val covers = mutableListOf<VideoArtworkFingerprint>()
        val feedVideoCandidates = feedItems
            .filterIsInstance<SongItem>()
            .filter { it.musicVideoType == MUSIC_VIDEO_TYPE_OMV && !it.isEpisode && (!hideExplicit || !it.explicit) }
            .distinctBy { it.id }
            .shuffled(Random(seed))
            .take(HERO_CAROUSEL_TARGET_SIZE)
        if (selectedPersonalSeeds.isEmpty()) {
            for (song in feedVideoCandidates) {
                val artist = song.artists.firstOrNull { it.id?.startsWith("UC") == true } ?: continue
                val artistId = artist.id ?: continue
                val artwork = artworkVerifier.verify(song) ?: continue
                if (selected.any { it.song.id == song.id } || covers.any { it.resembles(artwork.fingerprint) }) continue
                selected += HeroCarouselItem.MusicVideo(
                    artistId = artistId,
                    artistName = artist.name,
                    artistThumbnail = feedSeeds.firstOrNull { it.artistId == artistId }?.coverUrl,
                    song = song.copy(thumbnail = artwork.url),
                )
                covers += artwork.fingerprint
                onVideoResolved(selected.toList())
                if (selected.size == HERO_CAROUSEL_TARGET_SIZE) break
            }
        }
        // Three artists at a time; publish validated cards without waiting for the whole shelf.
        for (batch in seeds.chunked(3)) {
            if (selected.size >= HERO_CAROUSEL_TARGET_SIZE) break
            val candidates = batch.map { artist ->
                async {
                    try {
                        var fallback: Pair<HeroCarouselItem.MusicVideo, VideoArtworkFingerprint>? = null
                        withTimeoutOrNull(20_000) {
                            val page = YouTube.artist(artist.artistId).getOrNull() ?: return@withTimeoutOrNull null
                            val songs = page.sections.flatMap { it.items }.filterIsInstance<SongItem>()
                                .filter { it.musicVideoType == MUSIC_VIDEO_TYPE_OMV && !it.isEpisode && (!hideExplicit || !it.explicit) }
                                .distinctBy { it.id }
                                .shuffled(Random(seed xor artist.artistId.hashCode().toLong()))
                                .take(5)
                            for (song in songs) {
                                val cover = artworkVerifier.verify(song) ?: continue
                                val candidate = HeroCarouselItem.MusicVideo(
                                    artistId = artist.artistId,
                                    artistName = artist.artistName,
                                    artistThumbnail = artist.coverUrl,
                                    song = song.copy(thumbnail = cover.url),
                                ) to cover.fingerprint
                                if (cover.faceQuality > 0f) return@withTimeoutOrNull candidate
                                if (fallback == null) fallback = candidate
                            }
                            fallback
                        } ?: fallback
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll()
            for ((video, fingerprint) in candidates.filterNotNull()) {
                if (selected.any { it.song.id == video.song.id } || covers.any { it.resembles(fingerprint) }) continue
                selected += video
                covers += fingerprint
                if (selected.size >= HERO_CAROUSEL_TARGET_SIZE) break
            }
            if (selected.isNotEmpty()) onVideoResolved(selected.toList())
        }
        selected.toList()
    }
}
