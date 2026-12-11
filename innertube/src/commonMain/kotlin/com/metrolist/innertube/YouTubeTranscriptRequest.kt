package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeClient
import com.metrolist.innertube.models.YouTubeLocale
import com.metrolist.innertube.models.body.GetTranscriptBody
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
internal fun HttpRequestBuilder.configureYouTubeTranscriptRequest(
    client: YouTubeClient,
    locale: YouTubeLocale,
    videoId: String,
) {
    parameter("key", "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX3")
    headers {
        append("Content-Type", "application/json")
    }
    setBody(
        GetTranscriptBody(
            context = client.toContext(locale, null, null),
            params = Base64.Default.encode("\n${11.toChar()}$videoId".encodeToByteArray()),
        )
    )
}
