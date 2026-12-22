package com.metrolist.innertube.pages

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.utils.albumReleaseDateParts
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

fun List<AlbumItem>.sortedByReleaseDate(): List<AlbumItem> = sortedWith(
    compareBy<AlbumItem> { it.releaseDateSortKey() == null }
        .thenByDescending { it.releaseDateSortKey() }
        .thenBy { it.title.lowercase() }
        .thenBy { it.id },
)

/** Select the latest confirmed release without treating catalog-only matches as YouTube releases. */
fun ArtistPage.latestNativeRelease(): Pair<ArtistSection, AlbumItem>? = ownReleaseSections()
    .flatMap { section ->
        section.items.asSequence()
            .filterIsInstance<AlbumItem>()
            .filter { !it.browseId.startsWith("itunes:") && !it.id.startsWith("itunes:") }
            .map { section to it }
    }
    .maxByOrNull { (_, album) -> album.releaseDateSortKey() ?: LocalDate(1, 1, 1) }

fun ArtistPage.latestRelease(
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
): Pair<ArtistSection, AlbumItem>? {
    val native = latestNativeRelease()
    val latestCatalog = ownReleases()
        .filter { (_, album) -> album.browseId.startsWith("itunes:") || album.id.startsWith("itunes:") }
        .mapNotNull { release ->
            val date = release.second.releaseDateSortKey()
            if (date != null && date <= today) release to date else null
        }
        .maxByOrNull { (_, date) -> date }
    val nativeDate = native?.second?.releaseDateSortKey()
    return if (latestCatalog != null && (native == null || nativeDate != null && latestCatalog.second > nativeDate)) {
        latestCatalog.first
    } else native
}

private fun ArtistPage.ownReleaseSections(): Sequence<ArtistSection> = sections.asSequence()
    .filter { section ->
        val title = section.title
        val isReleaseShelf = listOf("album", "singl", "singol", "EP", "latest", "uscita", "release")
            .any { title.contains(it, ignoreCase = true) }
        val isOtherArtistsShelf = listOf(
            "appears on", "featured on", "compilation", "compare in", "presente in", "presente su", "raccolta",
        ).any { title.contains(it, ignoreCase = true) }
        isReleaseShelf && !isOtherArtistsShelf
    }

private fun ArtistPage.ownReleases(): Sequence<Pair<ArtistSection, AlbumItem>> = ownReleaseSections()
    .flatMap { section ->
        section.items.asSequence()
            .filterIsInstance<AlbumItem>()
            .map { section to it }
    }

private fun AlbumItem.releaseDateSortKey(): LocalDate? = releaseDate
    ?.takeIf { it.length == 10 }
    ?.let { albumReleaseDateParts(it, year = null) }
    ?.let { parts -> LocalDate(parts.year, parts.month, parts.day) }
