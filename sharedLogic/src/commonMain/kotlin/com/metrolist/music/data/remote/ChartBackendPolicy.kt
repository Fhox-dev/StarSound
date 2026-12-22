package com.metrolist.music.data.remote

import okio.ByteString.Companion.encodeUtf8

/** Time, routing, and saved-ranking rules shared by chart repository adapters. */
object ChartBackendPolicy {
    const val PLAYLIST_PREFIX = "LP_CHART_"
    private val savedMarketCodes = setOf(
        "global", "us", "gb", "ad", "ar", "au", "at", "by", "be", "bo", "br", "bg", "ca", "cl", "co", "cr",
        "cy", "cz", "dk", "do", "ec", "eg", "sv", "ee", "fi", "fr", "de", "gr", "gt", "hn", "hk", "hu",
        "is", "in", "id", "ie", "il", "it", "jp", "kz", "lv", "lt", "lu", "my", "mt", "mx", "ma", "nl",
        "nz", "ni", "ng", "no", "pk", "pa", "py", "pe", "ph", "pl", "pt", "ro", "ru", "sa", "sg", "sk",
        "za", "kr", "es", "sd", "se", "ch", "tw", "th", "tr", "ua", "ae", "uy", "ve", "vn",
    )
    private const val UTC_DAY_MILLIS = 24 * 60 * 60 * 1000L

    fun playlistId(marketCode: String): String = PLAYLIST_PREFIX + marketCode

    fun supportsMarket(marketCode: String): Boolean = marketCode in savedMarketCodes

    fun rankingFingerprint(date: String, orderedTrackIds: List<String>): String {
        val source = "$date\n${orderedTrackIds.joinToString("\n")}".encodeUtf8()
        return "IRIDE_CHART_V1:" + source.sha256().hex()
    }

    fun marketCode(playlistId: String, isoCountryCodes: Set<String>): String? {
        if (!playlistId.startsWith(PLAYLIST_PREFIX)) return null
        val code = playlistId.removePrefix(PLAYLIST_PREFIX)
        return code.takeIf { it == "global" || it in isoCountryCodes }
    }

    fun needsRefresh(checkedAt: Long, now: Long): Boolean =
        now < checkedAt || utcEpochDay(now) != utcEpochDay(checkedAt)

    fun millisUntilNextDay(now: Long): Long = UTC_DAY_MILLIS - now.mod(UTC_DAY_MILLIS)

    fun shouldUpdateSavedChart(sourceDate: String, savedDate: String?, today: String): Boolean = runCatching {
        val sourceDay = ChartDatePolicy.dayNumber(sourceDate)
        val todayDay = ChartDatePolicy.dayNumber(today)
        sourceDay >= todayDay - 7 && sourceDay <= todayDay + 1 &&
            (savedDate == null || sourceDay >= ChartDatePolicy.dayNumber(savedDate))
    }.getOrDefault(false)

    fun shouldReplaceSavedChart(
        previousFingerprint: String?,
        currentFingerprint: String,
        savedDate: String?,
        sourceDate: String,
    ): Boolean = (savedDate != null && ChartDatePolicy.dayNumber(sourceDate) > ChartDatePolicy.dayNumber(savedDate)) ||
        (previousFingerprint != null && previousFingerprint != currentFingerprint)

    private fun utcEpochDay(epochMillis: Long): Long {
        val quotient = epochMillis / UTC_DAY_MILLIS
        return if (epochMillis < 0 && epochMillis % UTC_DAY_MILLIS != 0L) quotient - 1 else quotient
    }
}
