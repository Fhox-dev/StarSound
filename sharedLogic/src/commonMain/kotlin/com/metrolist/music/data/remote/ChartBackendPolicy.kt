package com.metrolist.music.data.remote

/** Time, routing, and saved-ranking rules shared by chart repository adapters. */
object ChartBackendPolicy {
    const val PLAYLIST_PREFIX = "LP_CHART_"
    const val CHART_REFRESH_INTERVAL_MILLIS = 4 * 60 * 60 * 1000L
    private const val UTC_DAY_MILLIS = 24 * 60 * 60 * 1000L

    fun playlistId(marketCode: String): String = PLAYLIST_PREFIX + marketCode

    fun marketCode(playlistId: String, isoCountryCodes: Set<String>): String? {
        if (!playlistId.startsWith(PLAYLIST_PREFIX)) return null
        val code = playlistId.removePrefix(PLAYLIST_PREFIX)
        return code.takeIf { it == "global" || it in isoCountryCodes }
    }

    fun needsRefresh(checkedAt: Long, now: Long): Boolean =
        now < checkedAt || utcEpochDay(now) != utcEpochDay(checkedAt) ||
            now - checkedAt >= CHART_REFRESH_INTERVAL_MILLIS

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
