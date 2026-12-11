

package com.my.kizzy.rpc

import com.my.kizzy.gateway.DiscordWebSocket
import com.my.kizzy.gateway.defaultDiscordClientIdentity
import com.my.kizzy.gateway.entities.presence.Activity
import com.my.kizzy.gateway.entities.presence.Assets
import com.my.kizzy.gateway.entities.presence.Metadata
import com.my.kizzy.gateway.entities.presence.Presence
import com.my.kizzy.gateway.entities.presence.Timestamps
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Modified by Zion Huang
 */
open class KizzyRPC(
    private val token: String,
    os: String = defaultDiscordClientIdentity.os,
    browser: String = defaultDiscordClientIdentity.browser,
    device: String = defaultDiscordClientIdentity.device,
    private val userAgent: String = defaultDiscordClientIdentity.userAgent,
    private val superPropertiesBase64: String? = null
) {
    private val discordWebSocket = DiscordWebSocket(token, os, browser, device)
    private val discordApiClient = HttpClient(kizzyRpcHttpClientEngine)

    fun closeRPC() {
        discordWebSocket.close()
    }

    fun isRpcRunning(): Boolean {
        return discordWebSocket.isWebSocketConnected()
    }

    open suspend fun close() {
        if (!isRpcRunning()) {
            discordWebSocket.connect()
        }
        val presence = Presence(
            activities = emptyList()
        )
        discordWebSocket.sendActivity(presence)
    }

    suspend fun setActivity(
        name: String,
        state: String?,
        stateUrl: String? = null,
        details: String?,
        detailsUrl: String? = null,
        largeImage: RpcImage?,
        smallImage: RpcImage?,
        largeText: String? = null,
        smallText: String? = null,
        buttons: List<Pair<String, String>>? = null,
        startTime: Long? = null,
        endTime: Long? = null,
        type: Type = Type.LISTENING,
        statusDisplayType: StatusDisplayType = StatusDisplayType.NAME,
        streamUrl: String? = null,
        applicationId: String? = null,
        status: String? = "online",
        since: Long? = null,
    ) {
        if (!isRpcRunning()) {
            discordWebSocket.connect()
        }

        val resolveExternal: suspend (String) -> String? = { image ->
            if (applicationId.isNullOrBlank()) null
            else fetchExternalAsset(
                client = discordApiClient,
                applicationId = applicationId,
                token = token,
                imageUrl = image,
                userAgent = userAgent,
                superPropertiesBase64 = superPropertiesBase64,
            )
        }

        val presence = Presence(
            activities = listOf(
                Activity(
                    name = name,
                    state = state,
                    stateUrl = stateUrl,
                    details = details,
                    detailsUrl = detailsUrl,
                    type = type.value,
                    statusDisplayType = statusDisplayType.value,
                    timestamps = Timestamps(startTime, endTime),
                    assets = Assets(
                        largeImage = largeImage?.resolveImage(resolveExternal),
                        smallImage = smallImage?.resolveImage(resolveExternal),
                        largeText = largeText,
                        smallText = smallText
                    ),
                    buttons = buttons?.map { it.first },
                    metadata = Metadata(buttonUrls = buttons?.map { it.second }),
                    applicationId = applicationId.takeIf { !buttons.isNullOrEmpty() },
                    url = streamUrl
                )
            ),
            afk = true,
            since = since,
            status = status ?: "online"
        )
        discordWebSocket.sendActivity(presence)
    }

    enum class Type(val value: Int) {
        PLAYING(0),
        STREAMING(1),
        LISTENING(2),
        WATCHING(3),
        COMPETING(5)
    }

    enum class StatusDisplayType(val value: Int) {
        NAME(0),
        STATE(1),
        DETAILS(2)
    }

    companion object {
        suspend fun getUserInfo(
            token: String,
            userAgent: String = defaultDiscordClientIdentity.userAgent,
            superPropertiesBase64: String? = null
        ): Result<UserInfo> = runCatching {
            val client = HttpClient(kizzyRpcHttpClientEngine)
            try {
                val response = client.get("https://discord.com/api/v9/users/@me") {
                    header("Authorization", token)
                    header("User-Agent", userAgent)
                    if (superPropertiesBase64 != null) {
                        header("X-Super-Properties", superPropertiesBase64)
                    }
                }
                    .bodyAsText()
                parseDiscordUserInfo(response)
            } finally {
                client.close()
            }
        }
    }
}

internal fun parseDiscordUserInfo(response: String): UserInfo {
    val json = Json.parseToJsonElement(response).jsonObject
    val id = json.getValue("id").jsonPrimitive.content
    val username = json.getValue("username").jsonPrimitive.content
    val name = json["global_name"]
        ?.takeUnless { it == JsonNull }
        ?.jsonPrimitive
        ?.contentOrNull
        ?: username
    val avatarHash = json["avatar"]?.let {
        if (it == JsonNull) "null" else it.jsonPrimitive.contentOrNull.orEmpty()
    }.orEmpty()
    val avatar = if (avatarHash.isNotEmpty() && avatarHash != "null") {
        "https://cdn.discordapp.com/avatars/$id/$avatarHash.png"
    } else {
        null
    }
    return UserInfo(id, username, name, avatar)
}
