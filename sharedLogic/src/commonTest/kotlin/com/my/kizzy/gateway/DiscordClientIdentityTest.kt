package com.my.kizzy.gateway

import kotlin.test.Test
import kotlin.test.assertFalse

class DiscordClientIdentityTest {
    @Test
    fun platformIdentityHasRequiredGatewayHeaders() {
        assertFalse(defaultDiscordClientIdentity.os.isBlank())
        assertFalse(defaultDiscordClientIdentity.browser.isBlank())
        assertFalse(defaultDiscordClientIdentity.device.isBlank())
        assertFalse(defaultDiscordClientIdentity.userAgent.isBlank())
    }
}
