package com.metrolist.innertube

import java.io.IOException
import java.net.Proxy

class InnerTube private constructor(
    private val transport: InnerTubeAndroidTransport,
) : InnerTubeApi(
    httpClient = transport.httpClient,
    shouldRetryRequest = { it is IOException },
    onRetry = transport::evictConnections,
) {
    constructor() : this(InnerTubeAndroidTransport())

    fun evictConnections() = transport.evictConnections()

    fun resetConnections() = transport.resetConnections()

    var proxy: Proxy?
        get() = transport.proxy
        set(value) {
            transport.proxy = value
        }

    var proxyAuth: String?
        get() = transport.proxyAuth
        set(value) {
            transport.proxyAuth = value
        }
}