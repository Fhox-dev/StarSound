package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartMarket
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartDirectoryEngineTest {
    private val countries = listOf(
        "us", "it", "fr", "de", "gb", "jp", "br", "ca", "es", "pt", "mx", "ar", "au", "nz", "in",
        "kr", "sg", "tw", "nl", "be", "ch", "at", "se", "no", "dk", "fi", "pl", "cz", "za",
    )
    private val codes = listOf("global") + countries
    private val source = codes.joinToString("\n") { code ->
        "<a href=\"country/${code}_daily.html\">Daily chart</a>"
    }

    @Test
    fun usesFreshDiskCacheWithoutNetworkRequest() = runTest {
        val cache = MemoryChartDirectoryCache(Json.encodeToString(CachedChartDirectory(codes, 1_000L)))
        var fetches = 0
        val engine = engine(cache, fetchDirectory = { fetches++; source }, now = { 2_000L })

        engine.refresh()

        assertEquals(0, fetches)
        assertTrue(engine.state.value.hasSourceCatalog)
        assertEquals(codes, engine.state.value.markets.map { it.code })
    }

    @Test
    fun retriesOnceThenSavesAndPublishesTheValidatedDirectory() = runTest {
        val cache = MemoryChartDirectoryCache()
        var attempts = 0
        val waits = mutableListOf<Long>()
        val engine = engine(
            cache = cache,
            fetchDirectory = {
                attempts++
                if (attempts == 1) error("temporary network failure")
                source
            },
            now = { 10_000L },
            wait = { waits += it },
        )

        engine.refresh(force = true)

        assertEquals(2, attempts)
        assertEquals(listOf(500L), waits)
        assertEquals(codes, engine.state.value.markets.map { it.code })
        assertEquals(
            CachedChartDirectory(codes, 10_000L),
            Json.decodeFromString<CachedChartDirectory>(cache.value!!),
        )
        assertTrue(engine.state.value.hasSourceCatalog)
        assertFalse(engine.state.value.refreshFailed)
    }

    @Test
    fun keepsCachedMarketsAndAppliesFailureRetryWindow() = runTest {
        var clock = 90_000_000L
        val cache = MemoryChartDirectoryCache(Json.encodeToString(CachedChartDirectory(codes, 1L)))
        var fetches = 0
        val engine = engine(
            cache = cache,
            fetchDirectory = { fetches++; error("offline") },
            now = { clock },
        )

        engine.refresh()
        assertEquals(2, fetches)
        assertTrue(engine.state.value.hasSourceCatalog)
        assertTrue(engine.state.value.refreshFailed)
        assertFalse(engine.state.value.refreshing)

        clock += 60_000L
        engine.refresh()
        assertEquals(2, fetches)
    }

    private fun engine(
        cache: MemoryChartDirectoryCache,
        fetchDirectory: suspend () -> String,
        now: () -> Long,
        wait: suspend (Long) -> Unit = {},
    ) = ChartDirectoryEngine(
        cache = cache,
        isoCountries = countries.toSet(),
        fetchDirectory = fetchDirectory,
        checkChart = { _, _ -> },
        now = now,
        wait = wait,
    )

    private class MemoryChartDirectoryCache(var value: String? = null) : ChartDirectoryCache {
        override suspend fun read(): String? = value
        override suspend fun write(encoded: String) { value = encoded }
    }
}
