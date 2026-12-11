package com.metrolist.paxsenix

import kotlin.test.Test

class PaxsenixLyricsServiceTest {
    @Test
    fun serviceCreatesAndClosesItsPlatformClient() {
        PaxsenixLyricsService(appVersion = "test").close()
    }
}
