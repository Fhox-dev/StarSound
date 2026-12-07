package com.metrolist.music.utils.spotify.account

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal open class SpotifyFailure(message: String, val status: Int? = null) : IOException(message)
internal class SpotifyAuthRequired(message: String) : SpotifyFailure(message, 401)

internal class SpotifyTransport {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun send(request: Request, operation: String): ByteArray = suspendCancellableCoroutine { result ->
        val withAgent = if (request.header("User-Agent") == null) {
            request.newBuilder().header("User-Agent", SpotifyAndroid.userAgent).build()
        } else request
        val call = client.newCall(withAgent)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                result.resumeWithException(SpotifyFailure("$operation: connection failed."))
            }

            override fun onResponse(call: Call, response: Response) {
                val bytes = runCatching {
                    response.use {
                        if (!it.isSuccessful) throw SpotifyFailure("$operation: HTTP ${it.code}.", it.code)
                        it.body.bytes()
                    }
                }
                result.resumeWith(bytes)
            }
        })
    }
}

