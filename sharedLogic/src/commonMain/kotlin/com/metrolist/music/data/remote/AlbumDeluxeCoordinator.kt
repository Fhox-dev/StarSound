package com.metrolist.music.data.remote

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.BrowseEndpoint
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.pages.ArtistItemsContinuationPage
import com.metrolist.innertube.pages.ArtistItemsPage
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.innertube.utils.morePreciseAlbumReleaseDate
import com.metrolist.music.utils.AlbumDeluxeBlock
import com.metrolist.music.utils.detectAlbumDeluxe
import com.metrolist.music.utils.sharedAlbumEdge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** Platform adapter for catalog requests used by the shared deluxe-album coordinator. */
interface AlbumDeluxeCatalog {
    suspend fun album(id: String): AlbumPage?
    suspend fun artist(id: String): ArtistPage?
    suspend fun artistItems(endpoint: BrowseEndpoint): ArtistItemsPage?
    suspend fun artistItemsContinuation(continuation: String): ArtistItemsContinuationPage?
    suspend fun appleMusicAlbumReleaseDate(title: String, artist: String?, year: Int?): String?
}

/** Shared deluxe-release matching and bounded catalog traversal. */
class AlbumDeluxeCoordinator(private val catalog: AlbumDeluxeCatalog) {
    suspend fun find(page: AlbumPage, onMatch: (AlbumDeluxeBlock) -> Unit) {
        var best: AlbumDeluxeBlock? = null
        val visited = mutableSetOf(page.album.id)
        var datedPage: AlbumPage? = null

        suspend fun withDate(value: AlbumPage): AlbumPage {
            if ((value.releaseDate ?: value.album.releaseDate)?.length == 10) return value
            val artist = value.album.artists?.firstOrNull()?.name ?: return value
            val date = morePreciseAlbumReleaseDate(
                value.releaseDate ?: value.album.releaseDate,
                catalog.appleMusicAlbumReleaseDate(value.album.title, artist, value.album.year),
                value.album.year,
            )
            return value.copy(releaseDate = date ?: value.releaseDate ?: value.album.releaseDate)
        }

        suspend fun inspect(items: List<AlbumItem>) {
            for (item in items) {
                if (!visited.add(item.id)) continue
                val candidateYear = item.year
                val currentYear = page.album.year
                if (candidateYear != null && currentYear != null && candidateYear > currentYear) continue
                try {
                    withTimeoutOrNull(CANDIDATE_TIMEOUT_MS) {
                        val previous = catalog.album(item.id) ?: return@withTimeoutOrNull
                        if (sharedAlbumEdge(page.songs, previous.songs) == null) return@withTimeoutOrNull
                        val needsDates = page.album.year == null || previous.album.year == null ||
                            page.album.year == previous.album.year
                        val current = if (needsDates) {
                            datedPage ?: withDate(page).also { datedPage = it }
                        } else page
                        val match = detectAlbumDeluxe(current, if (needsDates) withDate(previous) else previous)
                            ?: return@withTimeoutOrNull
                        if (match.songIds.size > (best?.songIds?.size ?: 0)) {
                            best = match
                            onMatch(match)
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Missing catalog metadata must not interrupt the album screen.
                }
            }
        }

        withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
            inspect(page.otherVersions + page.similarAlbums)
            for (artist in page.album.artists.orEmpty()) {
                val id = artist.id ?: continue
                val artistPage = catalog.artist(id) ?: continue
                for (section in artistPage.sections.filter { it.items.any { item -> item is AlbumItem } }) {
                    inspect(section.items.filterIsInstance<AlbumItem>())
                    val endpoint = section.moreEndpoint ?: continue
                    val albums = catalog.artistItems(endpoint) ?: continue
                    inspect(albums.items.filterIsInstance<AlbumItem>())
                    var continuation = albums.continuation
                    val seen = mutableSetOf<String>()
                    while (continuation != null && seen.add(continuation)) {
                        val next = catalog.artistItemsContinuation(continuation) ?: break
                        inspect(next.items.filterIsInstance<AlbumItem>())
                        continuation = next.continuation
                    }
                }
            }
        }
    }

    private companion object {
        const val CANDIDATE_TIMEOUT_MS = 8_000L
        const val SEARCH_TIMEOUT_MS = 60_000L
    }
}
