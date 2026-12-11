package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeClient
import com.metrolist.innertube.utils.sapisidAuthorizationHeader
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.HeadersBuilder
import io.ktor.http.contentType
import io.ktor.http.userAgent

internal fun HeadersBuilder.appendYouTubeCookieAndAuthorization(
    cookie: String?,
    cookieValues: Map<String, String>,
    timestampSeconds: () -> Long,
    origin: String,
    sha1: (String) -> String,
) {
    cookie?.let {
        append("cookie", it)
        if ("SAPISID" !in cookieValues) return@let
        sapisidAuthorizationHeader(cookieValues, timestampSeconds(), origin, sha1)
            ?.let { authorization -> append("Authorization", authorization) }
    }
}

internal fun HttpRequestBuilder.configureYouTubeClientHeaders(
    client: YouTubeClient,
    visitorData: String?,
    cookie: String?,
    cookieValues: Map<String, String>,
    setLogin: Boolean,
    timestampSeconds: Long,
    sha1: (String) -> String,
) {
    contentType(ContentType.Application.Json)
    headers {
        append("X-Goog-Api-Format-Version", "1")
        append("X-YouTube-Client-Name", client.clientId)
        append("X-YouTube-Client-Version", client.clientVersion)
        append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
        append("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
        visitorData?.let { append("X-Goog-Visitor-Id", it) }
        if (setLogin && client.loginSupported) {
            appendYouTubeCookieAndAuthorization(
                cookie = cookie,
                cookieValues = cookieValues,
                timestampSeconds = { timestampSeconds },
                origin = YouTubeClient.ORIGIN_YOUTUBE_MUSIC,
                sha1 = sha1,
            )
        }
    }
    userAgent(client.userAgent)
    parameter("prettyPrint", false)
}
