package com.metrolist.music.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AtomicFile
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
import com.metrolist.music.ui.screens.search.SearchGenre
import com.metrolist.music.ui.screens.search.SearchGenreArtistSide
import com.metrolist.music.ui.screens.search.SearchGenreCardArtwork
import com.metrolist.music.ui.screens.search.SearchGenreCoverSide
import com.metrolist.music.ui.screens.search.SearchGenrePersonalization
import com.metrolist.music.ui.utils.resize
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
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
import kotlin.math.sqrt

private const val WEEK_DAYS = 7L
private const val RETRY_INTERVAL_MS = 60 * 60_000L
private const val MISSING_ARTWORK_RETRY_MS = 5 * 60_000L
private const val CARD_TIMEOUT_MS = 24_000L
private const val EXTRA_COVER_TIMEOUT_MS = 2_500L
private const val COLORFUL_COVER_SCORE = 0.20f

private const val PREVIOUS_ARTWORK_FORMAT = 0x47454E33
private const val ARTWORK_FORMAT = 0x47454E34
private const val ARTWORK_HEIGHT = SearchGenreCoverSide + SearchGenreArtistSide

private val genreArtistIds = mapOf(
    "Pop" to "UCzVb0SIXp9q9PeKCcFjsBtA", // Dua Lipa
    "Rap" to "UCjiGsk3ePl9fajUfgNVFGBA", // NF
    "Rock" to "UCwDw2KaS8jRUxAPScL2U8og", // Foo Fighters
    "R&B" to "UCvaP3izVIy3fieneHVV6Drw", // Alicia Keys
    "Latin" to "UCo6JijJGA3IvIiPsawDK3Ww", // Shakira
    "Electronic" to "UCRr1xG_2WIDs18a6cIiCxeA", // Daft Punk
    "K-Pop" to "UC9vrvNSL3xcWGSkV86REBSg", // BTS
    "Reggaeton" to "UCXRloA7YFgCfd6sU2_Y12cA", // Daddy Yankee
    "Country" to "UCXJscayh5BT8m2ZVFQSdeVw", // Dolly Parton
    "Dance" to "UCSyCovCbUAnejYPJhvaP7sg", // Kylie Minogue
    "Indie" to "UC8N13xhRG78YQK7Ppc4Ytrg", // The Strokes
    "Metal" to "UCGexNm_Kw4rdQjLxmpb2EKw", // Metallica
    "Jazz" to "UCIev2PktTH5mI-QlGmbUkiw", // Miles Davis
    "Classical" to "UCF0SxufTSkDZJzT12XfldvQ", // Yo-Yo Ma
    "Afrobeats" to "UCr61sufuLt7_eB7ak1bXHIg", // Burna Boy
    "House" to "UCMqoUCDT2rtlvBS93GXGqDA", // Disclosure
    "Soul" to "UCW02f_MjH8n1uMZhSds4mQQ", // Aretha Franklin
    "EDM" to "UCuACQmW04T3v9Mz_1_suFYw", // Avicii
    "Techno" to "UCY9mik-ITM1YZS6CA4_aUkg", // Jeff Mills
    "Reggae" to "UCBfv87kvVXyNi88URZ1zvCA", // Bob Marley
    "Folk" to "UCvlAqrv-_NlUzyFFhhep7PQ", // Joni Mitchell
    "Punk" to "UCXYTNaRC13Mc0muUaYDrT9g", // Ramones
    "Blues" to "UCqKrqzF3eX7R17m_MIMte4w", // B.B. King
    "Gospel" to "UCpUGMpTEADS3dSY8DVQ6jgg", // Kirk Franklin
    "Trap" to "UC1_liDR4fRFJgH4HoJeV8cw", // Future
    "Drill" to "UCf5wLsx8Np4XczHy0Rg9JMQ", // AXL BEATS
    "Dance-Pop" to "UCGKXb1syicud01CJOOFRykg", // Lady Gaga
    "Phonk" to "UCmx_sxfylJtJWdxpIlhZLRg", // DVRST
)

private class CachedSearchGenreCardArtwork(
    val bitmap: Bitmap,
    val accent: Int?,
) {
    val presentation = SearchGenreCardArtwork(bitmap.asImageBitmap(), accent)
}

@Singleton
internal class SearchGenreCardsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private data class Cached(
        val week: LocalDate,
        val slot: Int,
        val artwork: CachedSearchGenreCardArtwork,
        val needsRefresh: Boolean = false,
    )

    private data class AlbumCover(val bitmap: Bitmap, val accent: Int?, val score: Float)

    private val directory = context.cacheDir.resolve("search_genre_cards_v1")
    private val genres = SearchGenrePersonalization.featured
    private val cards = MutableStateFlow<Map<String, SearchGenreCardArtwork>>(emptyMap())
    val artwork: StateFlow<Map<String, SearchGenreCardArtwork>> = cards.asStateFlow()

    // Called once from App, independently of the search screen's lifetime.
    suspend fun keepWarm(networkStatus: StateFlow<Boolean>) {
        val saved = genres.associateWith { genre -> (0..1).mapNotNull { read(genre, it) } }.toMutableMap()
        fun publish(week: LocalDate) {
            cards.value = saved.mapNotNull { (genre, entries) ->
                entries.visibleOn(week)?.let { genre.name to it.artwork.presentation }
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
                        val pending = genres.mapNotNull { genre ->
                            val entries = saved.getValue(genre)
                            val visible = entries.visibleOn(week)
                            val target = if (preparingNextWeek && visible?.needsRefresh == false) nextWeek else week
                            if (entries.any { it.week == target && !it.needsRefresh }) null else genre to target
                        }
                        channelFlow {
                            val requests = Semaphore(2)
                            for ((genre, target) in pending) {
                                launch {
                                    requests.withPermit {
                                        val image = withTimeoutOrNull(CARD_TIMEOUT_MS) {
                                            prepare(genre, target)
                                        }
                                        if (image != null) {
                                            send(Triple(genre, target, image))
                                        } else {
                                            Timber.d("Search genre artwork unavailable for %s", genre.name)
                                        }
                                    }
                                }
                            }
                        }
                            .takeWhile { LocalDate.now().with(previousOrSame(DayOfWeek.MONDAY)) == week }
                            .collect { (genre, target, image) ->
                                val history = saved.getValue(genre)
                                val visible = history.visibleOn(week)
                                // Keep the visible copy intact until the replacement is ready.
                                val slot = history.firstOrNull { it.week == target }?.slot ?: (1 - (visible?.slot ?: 1))
                                val replacement = Cached(target, slot, image)
                                if (write(genre, replacement)) {
                                    saved[genre] = history.filterNot { it.slot == slot } + replacement
                                    publish(week)
                                }
                            }
                    }

                    val boundary = if (preparingNextWeek) nextWeek else preparationDay
                    val untilBoundary = Duration.between(
                        ZonedDateTime.now(), boundary.atStartOfDay(now.zone),
                    ).toMillis()
                    val retry = if (online && saved.values.any { it.visibleOn(week)?.needsRefresh != false }) {
                        MISSING_ARTWORK_RETRY_MS
                    } else RETRY_INTERVAL_MS
                    delay(untilBoundary.coerceIn(1L, retry))
                }
            }
    }

    private fun List<Cached>.visibleOn(week: LocalDate): Cached? =
        filter { it.week <= week }.maxByOrNull { it.week }

    private suspend fun prepare(genre: SearchGenre, week: LocalDate): CachedSearchGenreCardArtwork? = try {
        findArtwork(genre, week)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Timber.d(error, "Unable to prepare search genre artwork for %s", genre.name)
        null
    }

    private suspend fun findArtwork(genre: SearchGenre, week: LocalDate): CachedSearchGenreCardArtwork? {
        val artistId = genreArtistIds[genre.name] ?: return null
        val artistPage = YouTube.artist(artistId).getOrThrow()
        val portraitUrl = artistPage.artist.thumbnail?.takeIf { it.isNotBlank() } ?: return null
        val releaseSections = artistPage.sections.filter { section -> section.items.any { it is AlbumItem } }
        val albumSection = releaseSections.firstOrNull { it.title.contains("album", ignoreCase = true) }
            ?: releaseSections.firstOrNull()
            ?: return null
        val portrait = loadTile(portraitUrl, SearchGenreArtistSide) ?: return null
        val cover = loadCover(albumSection.items.filterIsInstance<AlbumItem>(), portraitUrl, week)
            ?: albumSection.moreEndpoint?.let { endpoint ->
                val discography = YouTube.artistItems(endpoint).getOrThrow()
                loadCover(discography.items.filterIsInstance<AlbumItem>(), portraitUrl, week)
            }
            ?: return null

        val sheet = Bitmap.createBitmap(SearchGenreCoverSide, ARTWORK_HEIGHT, Bitmap.Config.ARGB_8888)
        Canvas(sheet).apply {
            drawSquare(cover.bitmap, 0, 0, SearchGenreCoverSide)
            drawSquare(portrait, 0, SearchGenreCoverSide, SearchGenreArtistSide)
        }
        return CachedSearchGenreCardArtwork(sheet, cover.accent ?: artworkPalette(portrait).accent())
    }

    private suspend fun loadCover(albums: List<AlbumItem>, portraitUrl: String, week: LocalDate): AlbumCover? {
        val portraitIdentity = portraitUrl.substringBefore('=')
        val urls = albums.filterNot { it.explicit }.map { it.thumbnail }
            .filter { it.isNotBlank() && it.substringBefore('=') != portraitIdentity }
            .distinctBy { it.substringBefore('=') }
            .take(8)
        if (urls.isEmpty()) return null
        val seed = week.toEpochDay() / WEEK_DAYS + portraitIdentity.hashCode()
        val offset = Math.floorMod(seed, urls.size.toLong()).toInt()
        var best: AlbumCover? = null
        for (url in (urls.drop(offset) + urls.take(offset)).take(4)) {
            val bitmap = if (best == null) {
                loadTile(url, SearchGenreCoverSide)
            } else {
                withTimeoutOrNull(EXTRA_COVER_TIMEOUT_MS) { loadTile(url, SearchGenreCoverSide) }
            } ?: continue
            val palette = artworkPalette(bitmap)
            val pixels = palette.swatches.sumOf { it.population }.coerceAtLeast(1)
            val score = palette.swatches.sumOf { chroma(it.rgb).toDouble() * it.population }.toFloat() / pixels
            val candidate = AlbumCover(bitmap, palette.accent(), score)
            if (score >= COLORFUL_COVER_SCORE) return candidate
            if (score > (best?.score ?: -1f)) best = candidate
        }
        return best
    }

    private suspend fun loadTile(url: String, side: Int): Bitmap? {
        return listOf(url.resize(side, side), url).distinct().firstNotNullOfOrNull { candidate ->
            val result = context.imageLoader.execute(
                ImageRequest.Builder(context).data(candidate)
                    .size(side).allowHardware(false)
                    .memoryCachePolicy(CachePolicy.DISABLED).build(),
            )
            (result as? SuccessResult)?.image?.toBitmap()
        }
    }

    private fun artworkPalette(bitmap: Bitmap): Palette {
        val side = minOf(bitmap.width, bitmap.height)
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        return Palette.from(bitmap)
            .setRegion(left, top, left + side, top + side)
            .resizeBitmapArea(64 * 64)
            .maximumColorCount(16)
            .clearFilters()
            .generate()
    }

    private fun Palette.accent(): Int? {
        val minimumPopulation = swatches.sumOf { it.population } * 0.03f
        return swatches.filter { it.population >= minimumPopulation && chroma(it.rgb) >= 0.16f }
            .maxByOrNull { chroma(it.rgb) * sqrt(it.population.toFloat()) }
            ?.rgb
    }

    private fun chroma(color: Int): Float {
        val red = (color ushr 16) and 255
        val green = (color ushr 8) and 255
        val blue = color and 255
        return (maxOf(red, green, blue) - minOf(red, green, blue)) / 255f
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
            val format = input.readInt()
            if (format != ARTWORK_FORMAT && format != PREVIOUS_ARTWORK_FORMAT) return null
            val week = LocalDate.ofEpochDay(input.readLong())
            val paletteSize = input.readUnsignedByte()
            if (paletteSize > 3) return null
            val accent = List(paletteSize) { input.readInt() }.firstOrNull { chroma(it) >= 0.16f }
            val bitmap = BitmapFactory.decodeStream(input) ?: return null
            if (bitmap.width != SearchGenreCoverSide || bitmap.height != ARTWORK_HEIGHT) return null
            Cached(week, slot, CachedSearchGenreCardArtwork(bitmap, accent), needsRefresh = format != ARTWORK_FORMAT)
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
            val accent = entry.artwork.accent
            output.writeByte(if (accent == null) 0 else 1)
            accent?.let(output::writeInt)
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
