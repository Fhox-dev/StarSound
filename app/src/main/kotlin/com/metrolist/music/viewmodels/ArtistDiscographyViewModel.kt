/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.pages.sortedByReleaseDate
import com.metrolist.music.constants.EnableITunesCatalogKey
import com.metrolist.music.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DiscographyCategory { FROM_ARTIST, APPEARS_ON }

data class DiscographyBucket(
    val category: DiscographyCategory,
    val releases: List<AlbumItem>,
)

fun AlbumItem.releaseType(shelfTitle: String): AlbumReleaseType = when {
    albumType?.contains("EP", ignoreCase = true) == true -> AlbumReleaseType.EP
    albumType?.contains("Single", ignoreCase = true) == true -> AlbumReleaseType.SINGLE
    albumType?.contains("Album", ignoreCase = true) == true -> AlbumReleaseType.ALBUM
    shelfTitle.contains("EP", ignoreCase = true) -> AlbumReleaseType.EP
    shelfTitle.contains("Single", ignoreCase = true) -> AlbumReleaseType.SINGLE
    else -> AlbumReleaseType.ALBUM
}

private val APPEARS_ON_TITLE_HINTS = listOf(
    "appears on", "featured on", "compilation",
    "compare in", "presente in", "presente su", "raccolta",
)

@HiltViewModel
class ArtistDiscographyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val artistId = savedStateHandle.get<String>("artistId")!!

    private val _artistName = MutableStateFlow<String?>(null)
    val artistName = _artistName.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private val _buckets = MutableStateFlow<List<DiscographyBucket>>(emptyList())
    val buckets = _buckets.asStateFlow()

    private val _releaseTypes = MutableStateFlow<Map<String, AlbumReleaseType>>(emptyMap())
    val releaseTypes = _releaseTypes.asStateFlow()

    init {
        viewModelScope.launch {
            context.dataStore.data
                .map { it[EnableITunesCatalogKey] == true }
                .distinctUntilChanged()
                .collectLatest(::loadDiscography)
        }
    }

    private suspend fun loadDiscography(enableITunesCatalog: Boolean) {
        if (!enableITunesCatalog) {
            _buckets.value = _buckets.value.mapNotNull { bucket ->
                val releases = bucket.releases.filterNot { it.id.startsWith("itunes:") }
                releases.takeIf { it.isNotEmpty() }?.let { bucket.copy(releases = it) }
            }
        }
        coroutineScope {
            YouTube.artist(artistId)
                .onSuccess { page ->
                    currentCoroutineContext().ensureActive()
                    _artistName.value = page.artist.title
                    val catalog = async {
                        if (enableITunesCatalog && !page.artist.isProfile) {
                            YouTube.artistCatalogAlbums(page.artist.title)
                        } else emptyList()
                    }

                    val albumSections = page.sections.filter { section -> section.items.any { it is AlbumItem } }
                    val perSection = coroutineScope {
                        albumSections
                            .map { section ->
                                async {
                                    val moreEndpoint = section.moreEndpoint
                                    val items = if (moreEndpoint != null) {
                                        val firstPage = YouTube.artistItems(moreEndpoint).getOrNull()
                                        if (firstPage == null) {
                                            section.items.filterIsInstance<AlbumItem>()
                                        } else {
                                            val allItems = firstPage.items.filterIsInstance<AlbumItem>().toMutableList()
                                            val seenContinuations = mutableSetOf<String>()
                                            var continuation = firstPage.continuation
                                            while (continuation != null && seenContinuations.add(continuation)) {
                                                currentCoroutineContext().ensureActive()
                                                val nextPage = YouTube.artistItemsContinuation(continuation).getOrNull()
                                                    ?: break
                                                allItems += nextPage.items.filterIsInstance<AlbumItem>()
                                                continuation = nextPage.continuation
                                            }
                                            allItems.distinctBy(AlbumItem::id)
                                        }
                                    } else {
                                        section.items.filterIsInstance<AlbumItem>()
                                    }
                                    section.title to items
                                }
                            }
                            .map { it.await() }
                    }

                    val seenIds = HashSet<String>()
                    val own = mutableListOf<AlbumItem>()
                    val appearsOn = mutableListOf<AlbumItem>()
                    val types = HashMap<String, AlbumReleaseType>()

                    perSection.forEach { (title, items) ->
                        val isAppearsOnShelf = APPEARS_ON_TITLE_HINTS.any { title.contains(it, ignoreCase = true) }
                        items.forEach { release ->
                            if (seenIds.add(release.id)) {
                                types[release.id] = release.releaseType(title)
                                if (isAppearsOnShelf) appearsOn.add(release) else own.add(release)
                            }
                        }
                    }

                    val creditedOwn = own.map { release ->
                        if (release.artists.isNullOrEmpty()) {
                            release.copy(artists = listOf(Artist(page.artist.title, page.artist.id)))
                        } else release
                    }
                    val nativeShortReleases = perSection
                        .filter { (title, _) ->
                            title.contains("EP", ignoreCase = true) || title.contains("singl", ignoreCase = true) ||
                                title.contains("singol", ignoreCase = true)
                        }
                        .flatMap { (_, releases) -> releases }
                        .map { release ->
                            if (release.artists.isNullOrEmpty()) {
                                release.copy(artists = listOf(Artist(page.artist.title, page.artist.id)))
                            } else release
                        }
                    val mergedOwn = YouTube.mergeArtistAlbums(creditedOwn, nativeShortReleases, catalog.await())
                    mergedOwn.forEach { release -> types.putIfAbsent(release.id, release.releaseType("")) }
                    _releaseTypes.value = types
                    _buckets.value = listOfNotNull(
                        mergedOwn.takeIf { it.isNotEmpty() }
                            ?.let { DiscographyBucket(DiscographyCategory.FROM_ARTIST, it.sortedByReleaseDate()) },
                        appearsOn.takeIf { it.isNotEmpty() }
                            ?.let { DiscographyBucket(DiscographyCategory.APPEARS_ON, it.sortedByReleaseDate()) },
                    )
                    _loading.value = false
                }
                .onFailure {
                    _loading.value = false
                }
        }
    }
}
