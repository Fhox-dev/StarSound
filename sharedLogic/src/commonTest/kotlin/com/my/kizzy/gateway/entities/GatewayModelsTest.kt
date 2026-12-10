package com.my.kizzy.gateway.entities

import com.my.kizzy.gateway.entities.op.OpCode
import com.my.kizzy.gateway.entities.presence.Activity
import com.my.kizzy.gateway.entities.presence.Presence
import com.my.kizzy.gateway.entities.presence.Timestamps
import com.my.kizzy.gateway.entities.Identify.Companion.toIdentifyPayload
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class GatewayModelsTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun decodesNumericOpCodeAndGatewayPayload() {
        val payload = json.decodeFromString<Payload>(
            """{"op":10,"s":12,"t":"HELLO","d":{"heartbeat_interval":45000}}""",
        )

        assertEquals(OpCode.HELLO, payload.op)
        assertEquals(12, payload.s)
        assertEquals(45000L, payload.d?.jsonObject?.get("heartbeat_interval")?.jsonPrimitive?.long)
        assertEquals(10, json.encodeToString(OpCode.HELLO).toInt())
    }

    @Test
    fun preservesIdentifyWireNamesAndDefaults() {
        val identify = "secret-token".toIdentifyPayload()
        val decoded = json.decodeFromString<Identify>(json.encodeToString(identify))

        assertEquals("secret-token", decoded.token)
        assertEquals("Android", decoded.properties.os)
        assertEquals("Discord Android", decoded.properties.browser)
        assertEquals(16381, decoded.capabilities)
        assertEquals("online", decoded.presence?.status)
        assertEquals(listOf(0, 1), decoded.shard)
    }

    @Test
    fun roundTripsPresenceActivityAndTimestamps() {
        val presence = Presence(
            activities = listOf(
                Activity(
                    name = "Iride",
                    details = "Listening",
                    timestamps = Timestamps(start = 100L, end = 200L),
                ),
            ),
            status = "online",
        )

        val decoded = json.decodeFromString<Presence>(json.encodeToString(presence))
        val activity = assertNotNull(decoded.activities?.single())

        assertEquals("Iride", activity.name)
        assertEquals(100L, activity.timestamps?.start)
        assertEquals(200L, activity.timestamps?.end)
    }
}
