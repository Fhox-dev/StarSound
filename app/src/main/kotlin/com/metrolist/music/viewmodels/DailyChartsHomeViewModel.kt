package com.metrolist.music.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartMarkets
import com.metrolist.music.data.remote.HomeChart
import com.metrolist.music.data.remote.HomeChartPolicy
import com.metrolist.music.repository.ChartDirectoryRepository
import com.metrolist.music.repository.ChartListeningHistory
import com.metrolist.music.repository.DailyChartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class DailyChartsHomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DailyChartRepository,
    private val directory: ChartDirectoryRepository,
    private val saved: com.metrolist.music.repository.SavedChartPlaylistRepository,
) : ViewModel() {
    private val visible = MutableStateFlow<List<HomeChart>>(emptyList())
    val cards = visible.asStateFlow()
    internal val cacheRestored = MutableStateFlow(false)
    private val requested = MutableStateFlow(PAGE_SIZE)

    fun toggleBookmark(code: String) {
        val chart = repository.charts.value[code]?.chart ?: return
        viewModelScope.launch {
            try {
                saved.toggleBookmark(chart, repository.tracks.value.mapNotNull { (id, state) ->
                    state.song?.let { id to it }
                }.toMap())
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                timber.log.Timber.w(error, "Could not bookmark chart")
            }
        }
    }

    fun requestMore(shown: Int) {
        requested.update { maxOf(it, shown + PAGE_SIZE) }
    }

    /** Fetch two at a time, keeping priority order even if the second request finishes first. */
    suspend fun browse(locale: Locale) = withContext(Dispatchers.IO) {
        val preferred = HomeChartPolicy.preferredMarket(locale.language, locale.country)
        val listening = ChartListeningHistory.sessionOrder(context)
        if (displayedLocale != locale) {
            visible.value = emptyList()
            displayedLocale = locale
        }
        while (true) {
            val catalog = async { directory.refresh() }
            repository.loadCachedCharts()
            val cards = mutableListOf<HomeChart>()
            val today = LocalDate.now(ZoneOffset.UTC).toString()

            suspend fun check(batch: List<ChartMarket>) = coroutineScope {
                batch.map { market ->
                    async {
                        directory.checkMarket(market)
                        val state = repository.charts.value[market.code]
                        HomeChartPolicy.checkedCard(market, state?.chart, state?.sourceMissing == true, today)
                    }
                }.awaitAll().filterNotNull().let { cards.addAll(it) }
                if (cards.size >= visible.value.size) visible.value = cards.toList()
            }

            val pinned = listOfNotNull(ChartMarket.Global, preferred?.let(::ChartMarket)).distinct()
            if (visible.value.isEmpty()) {
                visible.value = pinned.mapNotNull { market ->
                    val state = repository.charts.value[market.code]
                    HomeChartPolicy.checkedCard(market, state?.chart, state?.sourceMissing == true, today)
                }
            }
            cacheRestored.value = true
            check(pinned)
            catalog.await()
            val source = directory.state.value.takeIf { it.hasSourceCatalog }?.markets ?: ChartMarkets.bootstrap
            // Personal listening wins. Use the editorial popularity order for ties and first launch.
            val popular = source.filterNot { it in pinned }.sortedBy { popularity[it.code] ?: Int.MAX_VALUE }
            val remaining = HomeChartPolicy.ordered(popular, preferred, listening)
            var cursor = 0
            do {
                val goal = requested.value
                while (cursor < remaining.size && cards.size < goal) {
                    val end = minOf(cursor + 2, remaining.size)
                    check(remaining.subList(cursor, end))
                    cursor = end
                }
                visible.value = cards.toList()
                // Resume on horizontal scroll. Periodically re-check missing sources and date rollover.
                val more = withTimeoutOrNull(5 * 60_000L) {
                    requested.first { it > goal && cursor < remaining.size }
                }
            } while (more != null)
        }
    }

    private var displayedLocale: Locale? = null

    private companion object {
        const val PAGE_SIZE = 8
        val popularity = (
            "us gb br mx de fr es it jp in ca kr au ar nl co id se tr ph pl cl pt za ng " +
                "th tw pe dk no fi ie ch be at vn eg sa nz my sg ua il gr cz ro hu ve hk ma " +
                "pk ae do cr ec bo uy gt pa py sk bg kz is lt lv ee cy hn sv ni lu mt by ru ad"
        ).split(' ').withIndex().associate { it.value to it.index }
    }
}
