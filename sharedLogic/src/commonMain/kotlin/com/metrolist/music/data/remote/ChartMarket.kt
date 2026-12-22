package com.metrolist.music.data.remote

import kotlin.jvm.JvmInline

/** Platform-neutral market identity and source URL for daily charts. */
@JvmInline
value class ChartMarket(val code: String) {
    init {
        require(code == "global" || code.matches(Regex("[a-z]{2}")))
    }

    val url: String get() = "https://kworb.net/spotify/country/${code}_daily.html"

    companion object {
        val Global = ChartMarket("global")
        val Italy = ChartMarket("it")
        val UnitedStates = ChartMarket("us")
        val home = listOf(Global, Italy, UnitedStates)
    }
}
