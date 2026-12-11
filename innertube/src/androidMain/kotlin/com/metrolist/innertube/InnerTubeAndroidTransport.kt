package com.metrolist.innertube

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.*
import java.net.Proxy
import java.util.concurrent.TimeUnit

internal class InnerTubeAndroidTransport {
    @Volatile
    private var dispatcher = okhttp3.Dispatcher()

    private val connectionPool = okhttp3.ConnectionPool(
        5,
        2,
        TimeUnit.MINUTES,
    )

    @Volatile
    var httpClient = createClient()
        private set

    fun evictConnections() {
        connectionPool.evictAll()
    }

    fun resetConnections() {
        // Reads can be replayed after a handover. Let account and playlist mutations finish.
        val readPaths = setOf(
            "browse",
            "search",
            "next",
            "player",
            "get_search_suggestions",
            "get_queue",
            "get_transcript",
            "timedtext",
            "sw.js_data",
        )
        for (call in dispatcher.queuedCalls() + dispatcher.runningCalls()) {
            if (call.request().url.pathSegments.lastOrNull() in readPaths) call.cancel()
        }
        connectionPool.evictAll()
    }

    var proxy: Proxy? = null
        set(value) {
            field = value
            val previousClient = httpClient
            dispatcher = okhttp3.Dispatcher()
            httpClient = createClient()
            previousClient.close()
        }

    var proxyAuth: String? = null

    private fun createClient(): HttpClient {
        val clientDispatcher = dispatcher
        return HttpClient(OfflineAwareOkHttp) {
            configureInnerTubeCommonClient()

            engine {
                config {
                    dispatcher(clientDispatcher)
                    connectionPool(this@InnerTubeAndroidTransport.connectionPool)

                    connectTimeout(10, TimeUnit.SECONDS)
                    readTimeout(15, TimeUnit.SECONDS)
                    writeTimeout(15, TimeUnit.SECONDS)
                    protocols(listOf(okhttp3.Protocol.HTTP_2, okhttp3.Protocol.HTTP_1_1))
                    retryOnConnectionFailure(true)

                    this@InnerTubeAndroidTransport.proxy?.let { proxyConfig ->
                        proxy(proxyConfig)
                    }
                    this@InnerTubeAndroidTransport.proxyAuth?.let { auth ->
                        proxyAuthenticator { _, response ->
                            response.request.newBuilder()
                                .header("Proxy-Authorization", auth)
                                .build()
                        }
                    }
                }
            }

        }
    }
}
