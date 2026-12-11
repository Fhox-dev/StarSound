package com.my.kizzy.rpc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class KizzyCommonTest {
    @Test
    fun userInfoKeepsDiscordAvatarAndGlobalNameMapping() {
        assertEquals(
            UserInfo(
                id = "42",
                username = "iride",
                name = "Iride",
                avatar = "https://cdn.discordapp.com/avatars/42/avatar-hash.png",
            ),
            parseDiscordUserInfo("""{"id":"42","username":"iride","global_name":"Iride","avatar":"avatar-hash"}"""),
        )
    }

    @Test
    fun userInfoFallsBackToUsernameWhenGlobalNameAndAvatarAreNull() {
        assertEquals(
            UserInfo(id = "42", username = "iride", name = "iride", avatar = null),
            parseDiscordUserInfo("""{"id":"42","username":"iride","global_name":null,"avatar":null}"""),
        )
    }

    @Test
    fun externalArtworkCacheReusesSuccessfulFetch() = runTest {
        var fetchCount = 0
        val key = "kizzy-test-cache-key"

        val first = ArtworkCache.getOrFetch(key) { fetchCount++; "mp:assets/one" }
        val second = ArtworkCache.getOrFetch(key) { fetchCount++; "mp:assets/two" }

        assertEquals("mp:assets/one", first)
        assertEquals("mp:assets/one", second)
        assertEquals(1, fetchCount)
    }
}
