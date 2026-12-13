package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import kotlin.random.Random

/** Shared sorting, ranking, deduplication, and shelf construction for the New Releases page. */
object NewReleaseSelectionPolicy {
    fun orderedFollowedTracks(tracks: List<NewRelease>): List<NewRelease> = tracks.sortedWith(
        compareBy<NewRelease> {
            when (it.kind) {
                NewReleaseKind.SINGLE -> 0
                NewReleaseKind.EP -> 1
                NewReleaseKind.ALBUM -> 2
            }
        }.thenBy { it.releaseDate }.thenBy { it.id },
    )

    fun discoveryAlbums(
        candidates: List<AlbumItem>,
        shown: List<NewRelease>,
        hideExplicit: Boolean,
    ): List<AlbumItem> {
        val claimed = shown.filterNot { it.isTrack }.flatMap { release ->
            val title = normalize(albumFamilyTitle(release.title))
            artistNames(release).map { "$it|$title" }
        }.toMutableSet()
        return candidates.distinctBy { it.id }.filter { album ->
            if (hideExplicit && album.explicit) return@filter false
            val title = normalize(albumFamilyTitle(album.title))
            val keys = album.artists.orEmpty().map { "${normalize(it.name)}|$title" }
                .ifEmpty { listOf(album.id) }
            if (keys.any { it in claimed }) false else {
                claimed.addAll(keys)
                true
            }
        }
    }

    fun page(
        freshReleases: List<NewRelease>,
        trendingIds: Set<String>,
        profile: NewReleaseProfile,
        countryName: String,
        visit: Long,
        now: Long,
        checkedAt: Long,
    ): NewReleasePage {
        val albums = freshReleases.filter { !it.isTrack && it.kind != NewReleaseKind.SINGLE }
            .groupBy(::familyKey).mapNotNull { (_, variants) ->
                bestEdition(variants)?.copy(
                    followed = variants.any { it.followed },
                    sourceArtistNames = variants.flatMap { it.sourceArtistNames }.toSet(),
                )
            }
        val tracks = freshReleases.filter { it.isTrack }.sortedByDescending { it.followed }
            .distinctBy(::familyKey)

        fun score(item: NewRelease): Double {
            val family = genreFamily(item.genre)
            val artist = artistNames(item).maxOfOrNull { profile.artistWeights[it] ?: 0.0 } ?: 0.0
            val moodAffinity = when (profile.mood) {
                MixMood.CHILL, MixMood.SLEEP, MixMood.FOCUS -> family in setOf("ambient", "jazz", "classical", "folk", "soul")
                MixMood.ENERGY, MixMood.WORKOUT, MixMood.PARTY -> family in setOf("rap", "electronic", "rock", "latin")
                MixMood.ROMANTIC, MixMood.SAD -> family in setOf("soul", "pop", "folk")
                MixMood.FEEL_GOOD -> family in setOf("pop", "electronic", "latin")
                null -> false
            }
            return artist + (profile.genreWeights[family] ?: 0.0) + (if (item.followed) 20.0 else 0.0) +
                (if (moodAffinity) 2.0 else 0.0)
        }

        fun ranked(items: List<NewRelease>, seed: Long): List<NewRelease> =
            items.shuffled(Random(seed)).sortedByDescending(::score)

        fun diverse(items: List<NewRelease>, limit: Int): List<NewRelease> {
            val counts = mutableMapOf<String, Int>()
            return items.filter { item ->
                val artist = normalize(item.artistName)
                val count = counts[artist] ?: 0
                if (count >= 3) false else {
                    counts[artist] = count + 1
                    true
                }
            }.take(limit)
        }

        val heroSeed = now / (12 * 60 * 60_000L)
        val familiar = albums.filter { it.followed ||
            artistNames(it).any { name -> (profile.artistWeights[name] ?: 0.0) > 0.0 } }
        val discovery = albums.filterNot { it in familiar }
        val familiarPicks = ranked(familiar, heroSeed)
            .distinctBy { normalize(it.artistName) }.take(4)
        val discoveryPicks = ranked(discovery, heroSeed)
            .distinctBy { normalize(it.artistName) }.take(4)
        val hero = (familiarPicks + discoveryPicks + ranked(albums, heroSeed))
            .distinctBy { normalize(it.artistName) }.take(8).shuffled(Random(heroSeed))

        // Spotlight is a preview; followed albums must remain complete in their own shelf.
        val followedAlbums = albums.filter { it.followed }.sortedByDescending(NewRelease::releaseDate)
        val collectionKinds = freshReleases.filterNot { it.isTrack }.filter { it.collectionId != null }
            .associate { it.collectionId to it.kind }
        val followedSingles = orderedFollowedTracks(tracks.filter { it.followed }.map { track ->
            track.copy(kind = collectionKinds[track.collectionId]
                ?: track.kind.takeUnless { it == NewReleaseKind.SINGLE }
                ?: track.collectionTitle?.let { kind(it, track.trackCount) }
                ?: track.kind)
        })

        val claimed = (hero + followedAlbums + followedSingles).map(::familyKey).toMutableSet()
        fun unclaimed(items: List<NewRelease>): List<NewRelease> = items.filter { familyKey(it) !in claimed }
        fun claim(items: List<NewRelease>): List<NewRelease> {
            claimed += items.map(::familyKey)
            return items
        }

        val personalizedAlbums = claim(diverse(
            ranked(unclaimed(albums.filter { !it.followed && it.kind == NewReleaseKind.ALBUM }), visit),
            16,
        ))
        val rankedTracks = ranked(unclaimed(tracks), visit)
        val personal = diverse(rankedTracks.filter { score(it) > 0.0 }, 12)
        val personalIds = personal.map(NewRelease::id).toSet()
        val trends = diverse(
            unclaimed(tracks).filter { it.id in trendingIds && it.id !in personalIds }.shuffled(Random(visit + 1)),
            12,
        )
        val songs = claim((0 until maxOf(personal.size, trends.size)).flatMap { index ->
            listOfNotNull(personal.getOrNull(index), trends.getOrNull(index))
        }.let { selected ->
            (selected + diverse(rankedTracks.filter { it.id !in selected.map(NewRelease::id) }, 24)).take(24)
        })

        val shelves = mutableListOf<NewReleaseSection>()
        fun shelf(id: String, subject: String, items: List<NewRelease>) {
            val selected = diverse(ranked(unclaimed(items), visit + id.hashCode()), 14)
            if (selected.size >= 2) shelves += NewReleaseSection(id, subject, claim(selected))
        }
        fun local(item: NewRelease): Boolean = artistNames(item).any { it in profile.localChartArtists }

        shelf("eps", "", albums.filter { it.kind == NewReleaseKind.EP })
        shelf("local", countryName, albums.filter(::local))
        val genres = albums.filter { !it.genre.isNullOrBlank() }
            .groupBy { genreFamily(it.genre) }
            .entries.sortedByDescending { profile.genreWeights[it.key] ?: 0.0 }
        genres.take(3).forEach { (family, items) ->
            shelf("genre_$family", items.first().genre.orEmpty(), items)
            shelf("songs_$family", items.first().genre.orEmpty(),
                tracks.filter { genreFamily(it.genre) == family })
        }
        shelf("discovery", "", albums.filter { !it.followed && score(it) > 0 })
        shelf("world", "", albums.filterNot(::local))

        return NewReleasePage(
            hero = hero,
            followedAlbums = followedAlbums,
            followedSingles = followedSingles,
            albums = personalizedAlbums,
            songs = songs,
            sections = shelves.take(8),
            checkedAt = checkedAt,
        )
    }

    private fun normalize(value: String): String = NewReleasePreferencePolicy.normalize(value)
    private fun albumFamilyTitle(title: String): String = NewReleasePreferencePolicy.albumFamilyTitle(title)
    private fun genreFamily(value: String?): String = NewReleasePreferencePolicy.genreFamily(value)
    private fun kind(title: String, trackCount: Int?): NewReleaseKind = NewReleasePreferencePolicy.kind(title, trackCount)
    private fun artistNames(release: NewRelease): Set<String> =
        NewReleasePreferencePolicy.artistNames(release.sourceArtistNames, release.artistName)
    private fun familyKey(release: NewRelease): String =
        NewReleasePreferencePolicy.familyKey(release.artistName, release.title, release.isTrack)

    private fun bestEdition(variants: List<NewRelease>): NewRelease? = variants
        .sortedWith(compareByDescending<NewRelease> { it.playable }.thenByDescending { it.trackCount ?: 0 }
            .thenByDescending { it.title != albumFamilyTitle(it.title) }.thenByDescending { it.explicit })
        .firstOrNull()
}
