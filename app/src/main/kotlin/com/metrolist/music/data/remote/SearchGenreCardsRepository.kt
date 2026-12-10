package com.metrolist.music.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AtomicFile
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.music.ui.screens.search.SearchGenre
import com.metrolist.music.ui.screens.search.SearchGenrePersonalization
import com.metrolist.music.ui.screens.search.isLayeredSearchGenreCard
import com.metrolist.music.ui.utils.resize
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters.previousOrSame
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

private const val WEEK_DAYS = 7L
private const val RETRY_INTERVAL_MS = 60 * 60_000L
private const val CARD_TIMEOUT_MS = 24_000L

internal const val SearchGenreCoverSide = 384
internal const val SearchGenreArtistSide = 216
internal const val SearchGenreAccentSide = SearchGenreCoverSide - SearchGenreArtistSide
private const val TRACK_ARTWORK_SIDE = SearchGenreCoverSide / 2
private const val ARTWORK_FORMAT = 0x47454E32

internal class SearchGenreCardArtwork(
    internal val bitmap: Bitmap,
    val palette: List<Int>,
    val hasArtist: Boolean,
    val albumCount: Int,
) {
    val image: ImageBitmap = bitmap.asImageBitmap()
}

@Singleton
internal class SearchGenreCardsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private data class Cached(val week: LocalDate, val slot: Int, val artwork: SearchGenreCardArtwork)

    private val directory = context.cacheDir.resolve("search_genre_cards_v1")
    private val genres = SearchGenrePersonalization.featured
    private val cards = MutableStateFlow<Map<String, SearchGenreCardArtwork>>(emptyMap())
    val artwork: StateFlow<Map<String, SearchGenreCardArtwork>> = cards.asStateFlow()

    // Called once from App, independently of the search screen's lifetime.
    suspend fun keepWarm(networkStatus: StateFlow<Boolean>) {
        val saved = genres.associateWith { genre -> (0..1).mapNotNull { read(genre, it) } }.toMutableMap()
        fun publish(week: LocalDate) {
            cards.value = saved.mapNotNull { (genre, entries) ->
                entries.visibleOn(week)?.let { genre.name to it.artwork }
            }.toMap()
        }

        val foreground = ProcessLifecycleOwner.get().lifecycle.currentStateFlow
            .map { it.isAtLeast(Lifecycle.State.STARTED) }.distinctUntilChanged()
        combine(networkStatus, OfflineNetwork.enabled, foreground) { connected, offline, active ->
            connected && !offline && active
        }
            .collectLatest { online ->
                while (true) {
                    val now = ZonedDateTime.now()
                    val week = now.toLocalDate().with(previousOrSame(DayOfWeek.MONDAY))
                    val nextWeek = week.plusDays(WEEK_DAYS)
                    val preparationDay = nextWeek.minusDays(1)
                    val preparingNextWeek = now.toLocalDate() >= preparationDay
                    publish(week)

                    if (online) {
                        val pending = genres.mapIndexedNotNull { index, genre ->
                            val entries = saved.getValue(genre)
                            val target = if (preparingNextWeek && entries.visibleOn(week) != null) nextWeek else week
                            val layered = isLayeredSearchGenreCard(index)
                            val ready = entries.any {
                                it.week == target && (!layered || it.artwork.hasArtist && it.artwork.albumCount == 2)
                            }
                            if (ready) null else Triple(genre, target, layered)
                        }
                        for (batch in pending.chunked(2)) {
                            val prepared = coroutineScope {
                                batch.map { (genre, target, layered) ->
                                    async {
                                        val image = withTimeoutOrNull(CARD_TIMEOUT_MS) {
                                            prepare(genre, layered, target)
                                        }
                                        Triple(genre, target, image)
                                    }
                                }.awaitAll()
                            }
                            for ((genre, target, image) in prepared) {
                                if (image == null) continue
                                val history = saved.getValue(genre)
                                val visible = history.visibleOn(week)
                                val existing = history.firstOrNull { it.week == target }
                                val previous = existing ?: visible
                                if (previous != null && image.hasFewerLayersThan(previous.artwork)) continue
                                if (existing != null && !existing.artwork.hasFewerLayersThan(image)) continue
                                // Keep the visible copy intact until the replacement is ready.
                                val slot = existing?.slot ?: (1 - (visible?.slot ?: 1))
                                val replacement = Cached(target, slot, image)
                                saved[genre] = if (write(genre, replacement)) {
                                    history.filterNot { it.slot == slot } + replacement
                                } else history
                            }
                            publish(week)
                            if (LocalDate.now().with(previousOrSame(DayOfWeek.MONDAY)) != week) break
                        }
                    }

                    val boundary = if (preparingNextWeek) nextWeek else preparationDay
                    val untilBoundary = Duration.between(
                        ZonedDateTime.now(), boundary.atStartOfDay(now.zone),
                    ).toMillis()
                    delay(untilBoundary.coerceIn(1L, RETRY_INTERVAL_MS))
                }
            }
    }

    private fun List<Cached>.visibleOn(week: LocalDate): Cached? =
        filter { it.week <= week }.maxByOrNull { it.week }

    private fun SearchGenreCardArtwork.hasFewerLayersThan(previous: SearchGenreCardArtwork): Boolean =
        albumCount < previous.albumCount || (previous.hasArtist && !hasArtist)

    private suspend fun prepare(genre: SearchGenre, layered: Boolean, week: LocalDate): SearchGenreCardArtwork? = try {
        findArtwork(genre, layered, week)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private suspend fun findArtwork(genre: SearchGenre, layered: Boolean, week: LocalDate): SearchGenreCardArtwork? {
        val items = YouTube.searchSummary(genre.name).getOrThrow().summaries.flatMap { it.items }
        fun List<PlaylistItem>.ranked() = filterNot { it.isPodcast }.sortedWith(
            compareByDescending<PlaylistItem> { GenreArtworkParser.matchesTitle(genre.name, it.title) }
                .thenBy { !it.thumbnail.isNullOrBlank() },
        )
        val summaryPlaylists = items.filterIsInstance<PlaylistItem>().ranked()
        val playlists = if (summaryPlaylists.take(2).any { it.thumbnail.isNullOrBlank() }) {
            summaryPlaylists
        } else {
            val community = YouTube.search(genre.name, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST)
                .getOrNull()?.items.orEmpty().filterIsInstance<PlaylistItem>()
            coroutineContext.ensureActive()
            (community + summaryPlaylists).distinctBy { it.id }.ranked()
        }

        for (playlist in playlists.take(2)) {
            val songs = YouTube.playlist(playlist.id).getOrNull()?.songs.orEmpty()
                .filterNot { it.explicit || it.isEpisode }
            coroutineContext.ensureActive()
            var artist: Bitmap? = null
            var albums = emptyList<Bitmap>()
            if (layered) {
                val credits = songs.flatMap { it.artists }.mapNotNull { it.id }
                val matchingArtist = items.filterIsInstance<ArtistItem>()
                    .firstOrNull { !it.isProfile && it.id in credits && it.thumbnail != null }
                val representativeId = matchingArtist?.id ?: credits.groupingBy { it }.eachCount()
                    .maxByOrNull { it.value }?.key
                val artistPage = representativeId?.let { YouTube.artist(it).getOrNull() }
                coroutineContext.ensureActive()
                artist = loadTile(artistPage?.artist?.thumbnail ?: matchingArtist?.thumbnail, SearchGenreArtistSide)
                val artistAlbums = artistPage?.sections.orEmpty().flatMap { it.items }.filterIsInstance<AlbumItem>()
                val searchAlbums = items.filterIsInstance<AlbumItem>()
                    .filter { it.artists.orEmpty().any { credit -> credit.id in credits } }
                val trackCovers = songs.filter { it.album != null && !it.isVideoSong }.map { it.thumbnail }
                val albumUrls = (searchAlbums + artistAlbums).filterNot { it.explicit }
                    .sortedByDescending { it.year ?: 0 }.map { it.thumbnail } + trackCovers
                albums = buildList {
                    for (url in albumUrls.distinctBy { it.substringBefore('=') }.take(4)) {
                        val side = if (isEmpty()) SearchGenreCoverSide else SearchGenreAccentSide
                        loadTile(url, side)?.let(::add)
                        if (size == 2) break
                    }
                }
            }
            val sheet = Bitmap.createBitmap(
                SearchGenreCoverSide,
                SearchGenreCoverSide + if (artist != null || albums.size == 2) SearchGenreArtistSide else 0,
                Bitmap.Config.ARGB_8888,
            )
            val canvas = Canvas(sheet)
            val leadAlbum = albums.firstOrNull()
            if (leadAlbum != null) {
                canvas.drawSquare(leadAlbum, 0, 0, SearchGenreCoverSide)
            } else if (!drawMosaic(canvas, songs.map { it.thumbnail }, week)) {
                sheet.recycle()
                continue
            }
            val palette = coverPalette(sheet)
            artist?.let { canvas.drawSquare(it, 0, SearchGenreCoverSide, SearchGenreArtistSide) }
            albums.getOrNull(1)?.let {
                canvas.drawSquare(it, SearchGenreArtistSide, SearchGenreCoverSide, SearchGenreAccentSide)
            }
            return SearchGenreCardArtwork(sheet, palette, artist != null, albums.size)
        }
        return null
    }

    private suspend fun loadTile(url: String?, side: Int): Bitmap? {
        if (url.isNullOrBlank()) return null
        val result = context.imageLoader.execute(
            ImageRequest.Builder(context).data(url.resize(side, side))
                .size(side).allowHardware(false)
                .memoryCachePolicy(CachePolicy.DISABLED).build(),
        )
        return (result as? SuccessResult)?.image?.toBitmap()
    }

    private suspend fun drawMosaic(canvas: Canvas, urls: List<String>, week: LocalDate): Boolean {
        val thumbnails = urls.distinctBy { it.substringBefore('=') }.take(16)
        if (thumbnails.size < 4) return false
        val weekNumber = week.toEpochDay() / WEEK_DAYS
        val offset = Math.floorMod(weekNumber * 4, thumbnails.size.toLong()).toInt()
        val candidates = (thumbnails.drop(offset) + thumbnails.take(offset)).take(6)
        var index = 0
        for (url in candidates) {
            val bitmap = loadTile(url, TRACK_ARTWORK_SIDE) ?: continue
            val side = TRACK_ARTWORK_SIDE
            canvas.drawSquare(bitmap, (index % 2) * side, (index / 2) * side, side)
            index++
            if (index == 4) return true
        }
        return false
    }

    private fun coverPalette(sheet: Bitmap): List<Int> {
        val palette = Palette.from(sheet)
            .setRegion(0, 0, SearchGenreCoverSide, SearchGenreCoverSide)
            .resizeBitmapArea(96 * 96)
            .maximumColorCount(12)
            .clearFilters()
            .generate()
        return (listOfNotNull(palette.dominantSwatch, palette.vibrantSwatch, palette.mutedSwatch) +
            palette.swatches.sortedByDescending { it.population }).map { it.rgb }.distinct().take(3)
    }

    private fun Canvas.drawSquare(bitmap: Bitmap, x: Int, y: Int, outputSide: Int) {
        val side = minOf(bitmap.width, bitmap.height)
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        drawBitmap(
            bitmap, Rect(left, top, left + side, top + side),
            Rect(x, y, x + outputSide, y + outputSide), Paint(Paint.FILTER_BITMAP_FLAG),
        )
    }

    private fun file(genre: SearchGenre, slot: Int) = AtomicFile(directory.resolve("${genre.name}-$slot"))

    private fun read(genre: SearchGenre, slot: Int): Cached? = try {
        DataInputStream(file(genre, slot).openRead()).use { input ->
            if (input.readInt() != ARTWORK_FORMAT) return null
            val week = LocalDate.ofEpochDay(input.readLong())
            val hasArtist = input.readBoolean()
            val albums = input.readUnsignedByte()
            val paletteSize = input.readUnsignedByte()
            if (albums > 2 || paletteSize > 3) return null
            val palette = List(paletteSize) { input.readInt() }
            val bitmap = BitmapFactory.decodeStream(input) ?: return null
            val height = SearchGenreCoverSide + if (hasArtist || albums == 2) SearchGenreArtistSide else 0
            if (bitmap.width != SearchGenreCoverSide || bitmap.height != height) return null
            Cached(week, slot, SearchGenreCardArtwork(bitmap, palette, hasArtist, albums))
        }
    } catch (_: IOException) {
        null
    } catch (_: java.time.DateTimeException) {
        null
    }

    private fun write(genre: SearchGenre, entry: Cached): Boolean {
        val file = file(genre, entry.slot)
        val stream = try {
            file.startWrite()
        } catch (_: IOException) {
            return false
        }
        return try {
            val output = DataOutputStream(stream)
            output.writeInt(ARTWORK_FORMAT)
            output.writeLong(entry.week.toEpochDay())
            output.writeBoolean(entry.artwork.hasArtist)
            output.writeByte(entry.artwork.albumCount)
            output.writeByte(entry.artwork.palette.size)
            entry.artwork.palette.forEach(output::writeInt)
            if (!entry.artwork.bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IOException("Could not encode search genre artwork")
            }
            file.finishWrite(stream)
            true
        } catch (_: IOException) {
            file.failWrite(stream)
            false
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SearchGenreCardsEntryPoint {
    fun searchGenreCards(): SearchGenreCardsRepository
}
