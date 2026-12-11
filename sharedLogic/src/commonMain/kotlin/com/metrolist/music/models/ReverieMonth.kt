package com.metrolist.music.models

/** Calendar month value shared by monthly recap logic and platform calendar adapters. */
data class ReverieMonth(val year: Int, val month: Int) : Comparable<ReverieMonth> {
    init {
        require(month in 1..12) { "month must be in 1..12" }
    }

    override fun compareTo(other: ReverieMonth): Int {
        val yearOrder = year.compareTo(other.year)
        return if (yearOrder != 0) yearOrder else month.compareTo(other.month)
    }

    fun plusMonths(monthCount: Long): ReverieMonth {
        val currentIndex = year.toLong() * 12 + month - 1
        require(
            if (monthCount >= 0) currentIndex <= Long.MAX_VALUE - monthCount
            else currentIndex >= Long.MIN_VALUE - monthCount,
        ) {
            "resulting month is out of range"
        }
        val monthIndex = currentIndex + monthCount
        val newYear = floorDiv(monthIndex, 12)
        require(newYear in MIN_YEAR..MAX_YEAR) { "resulting year is out of range" }
        val newMonth = (monthIndex - newYear * 12).toInt() + 1
        return ReverieMonth(newYear.toInt(), newMonth)
    }

    fun minusMonths(monthCount: Long): ReverieMonth {
        require(monthCount != Long.MIN_VALUE) { "resulting month is out of range" }
        return plusMonths(-monthCount)
    }

    override fun toString(): String = "${yearString(year)}-${month.toString().padStart(2, '0')}"

    private fun yearString(value: Int): String = when {
        value in 0..9_999 -> value.toString().padStart(4, '0')
        value < 0 -> "-${(-value.toLong()).toString().padStart(4, '0')}"
        else -> "+${value.toString().padStart(5, '0')}"
    }

    private companion object {
        const val MIN_YEAR = -999_999_999L
        const val MAX_YEAR = 999_999_999L

        fun floorDiv(value: Long, divisor: Long): Long {
            val quotient = value / divisor
            val remainder = value % divisor
            return if (remainder != 0L && value < 0) quotient - 1 else quotient
        }
    }
}
