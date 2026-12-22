package com.metrolist.music.repository

import com.metrolist.music.db.daos.EventDao
import com.metrolist.music.models.ReverieMonth
import com.metrolist.music.models.coveredReverieMonths
import com.metrolist.music.models.firstFullReverieMonth
import com.metrolist.music.models.homeReverieMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class ReverieContentFilters(val hideVideo: Boolean, val hideExplicit: Boolean)

/** Shared month coverage and home-card state; platform adapters supply clock and preference storage. */
class MonthlyReverieStore(
    database: EventDao,
    private val today: StateFlow<LocalDate>,
    installationDate: LocalDate,
    contentFilters: Flow<ReverieContentFilters>,
    seenMonths: Flow<Set<String>>,
    private val persistSeenMonth: suspend (String) -> Unit,
) {
    private val sessionMonths = MutableStateFlow<Set<String>>(emptySet())

    val listeningMonths: Flow<List<ReverieMonth>> = combine(database.listeningMonths(), today) { months, date ->
        val current = ReverieMonth(date.year, date.monthNumber)
        months.map(String::toReverieMonth).filter { it <= current }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val eligibleMonths = contentFilters.distinctUntilChanged().flatMapLatest { filters ->
        database.reverieMonthActivity(filters.hideVideo, filters.hideExplicit)
    }.map { rows -> rows.filter { it.eligible }.map { it.month.toReverieMonth() } }
        .distinctUntilChanged()

    private val trackingStarted = database.firstListeningTimestamp().map { timestamp ->
        val firstListeningDate = timestamp?.let {
            Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
        }
        minOf(installationDate, firstListeningDate ?: installationDate)
    }.distinctUntilChanged()

    val firstFullMonth = trackingStarted.map(::firstFullReverieMonth).distinctUntilChanged()

    val completedMonths = combine(eligibleMonths, today, trackingStarted, ::coveredReverieMonths)
        .distinctUntilChanged()

    val availableMonths: Flow<List<ReverieMonth>> = completedMonths

    val homeMonth = combine(
        completedMonths,
        today,
        seenMonths.distinctUntilChanged(),
        sessionMonths,
        ::homeReverieMonth,
    ).distinctUntilChanged()

    suspend fun markHomeSeen(month: ReverieMonth) {
        val key = month.toString()
        if (key in sessionMonths.value) return
        sessionMonths.value = sessionMonths.value + key
        persistSeenMonth(key)
    }

    fun clearSession() {
        sessionMonths.value = emptySet()
    }
}

private fun String.toReverieMonth(): ReverieMonth {
    val separator = lastIndexOf('-')
    require(separator > 0) { "Invalid listening month: $this" }
    return ReverieMonth(
        year = substring(0, separator).toInt(),
        month = substring(separator + 1).toInt(),
    )
}
