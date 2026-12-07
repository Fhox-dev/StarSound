package com.metrolist.innertube

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.engine.okhttp.OkHttpConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient

object OfflineNetwork {
    private val state = MutableStateFlow(false)
    val enabled = state.asStateFlow()
    private val calls = ConcurrentHashMap.newKeySet<Call>()
    private val connections = ConcurrentHashMap.newKeySet<HttpURLConnection>()

    fun setEnabled(enabled: Boolean) {
        state.value = enabled
        if (enabled) {
            calls.forEach { it.cancel() }
            connections.forEach { it.disconnect() }
        }
    }

    fun requireOnline() {
        if (enabled.value) throw IOException("Offline mode")
    }

    fun openConnection(url: URL): HttpURLConnection {
        requireOnline()
        val connection = url.openConnection() as HttpURLConnection
        connections.add(connection)
        if (!enabled.value) return connection
        closeConnection(connection)
        throw IOException("Offline mode")
    }

    fun closeConnection(connection: HttpURLConnection) {
        connections.remove(connection)
        connection.disconnect()
    }

    internal val listener = object : EventListener() {
        override fun callStart(call: Call) {
            calls.add(call)
            if (enabled.value) call.cancel()
        }

        override fun callEnd(call: Call) {
            calls.remove(call)
        }

        override fun callFailed(call: Call, ioe: IOException) {
            calls.remove(call)
        }
    }
}

fun OkHttpClient.Builder.respectOfflineMode(): OkHttpClient.Builder =
    eventListener(OfflineNetwork.listener).addInterceptor { chain ->
        OfflineNetwork.requireOnline()
        chain.proceed(chain.request())
    }

object OfflineAwareOkHttp : HttpClientEngineFactory<OkHttpConfig> {
    override fun create(block: OkHttpConfig.() -> Unit) = OkHttp.create {
        block()
        config { respectOfflineMode() }
    }
}
