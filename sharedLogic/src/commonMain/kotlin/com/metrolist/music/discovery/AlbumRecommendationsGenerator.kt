/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.filterExplicit
import com.metrolist.innertube.pages.ExplorePage
import com.metrolist.music.extensions.filterGenuineFavorites
import com.metrolist.music.models.DischiPerTeItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.random.Random

/**
 * Builds the "Dischi scelti per te" mix: a handful of albums the user already
 * plays, some they haven't touched in a while, a big serving of new albums
 * from artists similar to the ones they like, some globally popular new
 * albums outside their usual taste, and the odd unheard album from an
 * artist they already know.
 */
class AlbumRecommendationsGenerator(
    private val dataSource: AlbumRecommendationsDataSource,
) {
    private val targetSize = 20
    private val categoryPercents = listOf(10, 15, 50, 20, 10)

    suspend fun generate(
        explorePage: ExplorePage?,
        hideExplicit: Boolean,
        seed: Long,
    ): List<DischiPerTeItem> {
        val random = Random(seed)
        val now = Clock.System.now().toEpochMilliseconds()
        val recentFrom = now - 14L * 24 * 60 * 60 * 1000
        val staleFrom = now - 365L * 24 * 60 * 60 * 1000
        val staleTo = now - 30L * 24 * 60 * 60 * 1000

        val recentAlbums = dataSource.mostPlayedAlbums(fromTimeStamp = recentFrom, limit = 15, toTimeStamp = now)
            .filter { it.album.thumbnailUrl != null && it.album.songCount > 1 }
        val recentAlbumIds = recentAlbums.map { it.id }.toSet()

        val staleAlbums = dataSource.mostPlayedAlbums(fromTimeStamp = staleFrom, toTimeStamp = staleTo, limit = 15)
            .filter { it.album.thumbnailUrl != null && it.album.songCount > 1 && it.id !in recentAlbumIds }

        val knownArtists = dataSource.mostPlayedArtists(fromTimeStamp = staleFrom, limit = 20, toTimeStamp = now)
            .filter { it.artist.isYouTubeArtist }
            .filterGenuineFavorites()
        val knownArtistIds = knownArtists.map { it.id }.toSet()

        val allKnownAlbumIds = dataSource.mostPlayedAlbums(fromTimeStamp = 0L, limit = 200, toTimeStamp = now)
            .map { it.id }.toSet()

        val similarArtistAlbums = knownArtists.shuffled(random).take(5).flatMap { artist ->
            val relatedArtists = dataSource.artist(artist.id)
                ?.sections?.flatMap { it.items }
                ?.filterIsInstance<ArtistItem>()
                ?.filterNot { it.id in knownArtistIds }
                ?.distinctBy { it.id }
                ?.shuffled(random)?.take(2)
                .orEmpty()
            relatedArtists.mapNotNull { relatedArtist ->
                dataSource.artist(relatedArtist.id)
                    ?.sections?.flatMap { it.items }
                    ?.filterIsInstance<AlbumItem>()
                    ?.filterNot { it.isSingleRelease() }
                    ?.maxByOrNull { it.year ?: 0 }
                    ?.let { album -> album to relatedArtist.title }
            }
        }.distinctBy { it.first.id }.filter { !it.first.explicit || !hideExplicit }

        val unheardKnownArtistAlbums = knownArtists.shuffled(random).take(6).mapNotNull { artist ->
            dataSource.artist(artist.id)
                ?.sections?.flatMap { it.items }
                ?.filterIsInstance<AlbumItem>()
                ?.filterNot { it.id in allKnownAlbumIds || it.isSingleRelease() }
                ?.shuffled(random)?.firstOrNull()
                ?.let { album -> album to artist.title }
        }.distinctBy { it.first.id }.filter { !it.first.explicit || !hideExplicit }

        val distantNewReleases = explorePage?.newReleaseAlbums
            ?.distinctBy { it.id }
            ?.filter { it.artists?.firstOrNull()?.id !in knownArtistIds }
            ?.filterNot { it.isSingleRelease() }
            ?.filterExplicit(hideExplicit)
            .orEmpty()

        val rawCounts = categoryPercents.map { pct -> targetSize * pct / 100 }.toMutableList()
        val overshoot = rawCounts.sum() - targetSize
        rawCounts[2] -= overshoot

        val result = mutableListOf<DischiPerTeItem>()
        result += recentAlbums.shuffled(random).take(rawCounts[0]).map { DischiPerTeItem.Local(it) }
        result += staleAlbums.shuffled(random).take(rawCounts[1]).map { DischiPerTeItem.Local(it) }
        result += similarArtistAlbums.shuffled(random).take(rawCounts[2])
            .map { (album, artistName) -> DischiPerTeItem.Remote(album, fallbackArtistName = artistName) }
        result += distantNewReleases.shuffled(random).take(rawCounts[3]).map { DischiPerTeItem.Remote(it) }
        result += unheardKnownArtistAlbums.shuffled(random).take(rawCounts[4])
            .map { (album, artistName) -> DischiPerTeItem.Remote(album, fallbackArtistName = artistName) }

        return result.distinctBy { it.id }.shuffled(random)
    }

    /**
     * Builds the "Recommended Albums" carousel for the Library Albums screen. Mostly discovery
     * (never-heard albums from known/related artists and recent releases), plus two small local
     * slices pulled from the user's own play history: albums barely touched (a nudge to finish
     * them) and — rarely, at low weight — albums already played a lot (so favorites aren't
     * excluded forever, just not shoved in the user's face). `recentlySuggestedIds` are ids
     * surfaced in a recent regeneration; each bucket prefers albums outside that set and only
     * falls back to them if its fresh pool runs short, so nothing is excluded permanently.
     */
    suspend fun generateForLibrary(
        explorePage: ExplorePage?,
        hideExplicit: Boolean,
        seed: Long,
        excludedAlbumIds: Set<String>,
        recentlySuggestedIds: Set<String> = emptySet(),
    ): List<DischiPerTeItem> {
        val random = Random(seed)
        val now = Clock.System.now().toEpochMilliseconds()
        val currentYear = Clock.System.todayIn(TimeZone.currentSystemDefault()).year
        val targetSize = 20
        val lightlyPlayedCount = 3
        val heavilyPlayedCount = if (random.nextInt(100) < 20) 1 else 0
        val localCount = lightlyPlayedCount + heavilyPlayedCount
        val unknownCount = ((targetSize - localCount) * 5 / 100).coerceAtLeast(1)
        val similarCount = targetSize - localCount - unknownCount

        val knownArtists = dataSource.mostPlayedArtists(fromTimeStamp = 0L, limit = 25, toTimeStamp = now)
            .filter { it.artist.isYouTubeArtist }
            .filterGenuineFavorites()
        val knownArtistIds = knownArtists.map { it.id }.toSet()

        val playedAlbums = dataSource.mostPlayedAlbums(fromTimeStamp = 0L, limit = 500, toTimeStamp = now)
        val playedAlbumIds = playedAlbums.map { it.id }.toSet()
        val fullExclusion = excludedAlbumIds + playedAlbumIds

        val lightlyPlayedPool = playedAlbums.filter {
            it.album.songCount > 1 && (it.songCountListened ?: 0) in 1..2 && it.id !in excludedAlbumIds
        }
        val heavilyPlayedPool = playedAlbums.filter {
            it.album.songCount > 1 && (it.songCountListened ?: 0) >= 8 && it.id !in excludedAlbumIds
        }
        val lightlyPlayedSelected = selectPreferringFresh(
            lightlyPlayedPool, lightlyPlayedCount, recentlySuggestedIds, random,
        ) { it.id }
        val heavilyPlayedSelected = selectPreferringFresh(
            heavilyPlayedPool, heavilyPlayedCount, recentlySuggestedIds, random,
        ) { it.id }

        val usedRelatedArtistIds = mutableSetOf<String>()
        val similarArtistAlbums = knownArtists.shuffled(random).take(10).flatMap { artist ->
            val relatedArtists = dataSource.artist(artist.id)
                ?.sections?.flatMap { it.items }
                ?.filterIsInstance<ArtistItem>()
                ?.filterNot { it.id in knownArtistIds }
                ?.distinctBy { it.id }
                ?.shuffled(random)?.take(3)
                .orEmpty()
            relatedArtists.mapNotNull { relatedArtist ->
                val album = dataSource.artist(relatedArtist.id)
                    ?.sections?.flatMap { it.items }
                    ?.filterIsInstance<AlbumItem>()
                    ?.filterNot { it.id in fullExclusion || it.isSingleRelease() }
                    ?.shuffled(random)?.firstOrNull()
                if (album != null) usedRelatedArtistIds += relatedArtist.id
                album?.let { it to relatedArtist.title }
            }
        }.distinctBy { it.first.id }.filter { !it.first.explicit || !hideExplicit }

        val unknownArtistAlbums = explorePage?.newReleaseAlbums
            ?.distinctBy { it.id }
            ?.filter { album ->
                val artistId = album.artists?.firstOrNull()?.id
                album.id !in fullExclusion && artistId !in knownArtistIds && artistId !in usedRelatedArtistIds
            }
            ?.filterNot { it.isSingleRelease() }
            ?.filterExplicit(hideExplicit)
            .orEmpty()

        val similarSelected = selectWithAgeSplitPreferringFresh(
            similarArtistAlbums, similarCount, currentYear, random, recentlySuggestedIds, { it.first.id },
        ) { it.first.year }
        val unknownSelected = selectWithAgeSplitPreferringFresh(
            unknownArtistAlbums, unknownCount, currentYear, random, recentlySuggestedIds, { it.id },
        ) { it.year }

        val result = mutableListOf<DischiPerTeItem>()
        result += lightlyPlayedSelected.map { DischiPerTeItem.Local(it) }
        result += heavilyPlayedSelected.map { DischiPerTeItem.Local(it) }
        result += similarSelected.map { (album, artistName) -> DischiPerTeItem.Remote(album, fallbackArtistName = artistName) }
        result += unknownSelected.map { DischiPerTeItem.Remote(it) }

        val shortBy = targetSize - result.size
        if (shortBy > 0) {
            val similarLeftover = similarArtistAlbums.filterNot { pair -> similarSelected.any { it.first.id == pair.first.id } }
            val unknownLeftover = unknownArtistAlbums.filterNot { album -> unknownSelected.any { it.id == album.id } }
            val topUp = (similarLeftover.map { (album, artistName) -> DischiPerTeItem.Remote(album, fallbackArtistName = artistName) } +
                unknownLeftover.map { DischiPerTeItem.Remote(it) }).shuffled(random).take(shortBy)
            result += topUp
        }

        return result.distinctBy { it.id }.shuffled(random)
    }
}
