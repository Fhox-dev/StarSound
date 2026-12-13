/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.models

enum class ReverieAvailabilityStatus { PARTIAL, UPCOMING, INSUFFICIENT }

data class ReverieAvailability(
    val status: ReverieAvailabilityStatus,
    val firstFullMonth: ReverieMonth,
    val followingMonth: ReverieMonth,
)

fun reverieAvailability(
    month: ReverieMonth,
    firstCoveredMonth: ReverieMonth?,
    currentMonth: ReverieMonth,
): ReverieAvailability {
    val partial = firstCoveredMonth != null && month < firstCoveredMonth
    val status = when {
        partial -> ReverieAvailabilityStatus.PARTIAL
        month >= currentMonth -> ReverieAvailabilityStatus.UPCOMING
        else -> ReverieAvailabilityStatus.INSUFFICIENT
    }
    val first = if (partial) requireNotNull(firstCoveredMonth) else {
        firstCoveredMonth?.takeIf { it > currentMonth } ?: currentMonth
    }
    return ReverieAvailability(status, first, first.plusMonths(1))
}
