package com.network.logger.interceptor

import com.network.logger.NetworkLogger
import com.network.logger.data.HttpMethod
import com.network.logger.data.WebSocketDirection
import com.network.logger.data.WebSocketEventType
import com.network.logger.data.WebSocketMessageType
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpClientPlugin
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.HttpRequestPipeline
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.util.AttributeKey
import kotlinx.datetime.Clock

class NetworkLoggerPluginConfig {
    var logger: NetworkLogger? = null
    var filter: (HttpRequestBuilder) -> Boolean = { true }
}

class NetworkLoggerPlugin private constructor(
    private val config: NetworkLoggerPluginConfig
) {
    companion object : HttpClientPlugin<NetworkLoggerPluginConfig, NetworkLoggerPlugin> {
        override val key: AttributeKey<NetworkLoggerPlugin> = AttributeKey("NetworkLoggerPlugin")

        private val requestIdKey   = AttributeKey<String>("NetworkLoggerRequestId")
        private val requestStartKey = AttributeKey<Long>("NetworkLoggerRequestStart")

        override fun prepare(block: NetworkLoggerPluginConfig.() -> Unit): NetworkLoggerPlugin {
            return NetworkLoggerPlugin(NetworkLoggerPluginConfig().apply(block))
        }

        override fun install(plugin: NetworkLoggerPlugin, scope: HttpClient) {
            val logger = plugin.config.logger
                ?: throw IllegalStateException("NetworkLogger must be provided")

            // ── 1. Log outgoing request ──────────────────────────────────────
            scope.requestPipeline.intercept(HttpRequestPipeline.State) {
                if (!plugin.config.filter(context)) return@intercept

                val method = HttpMethod.entries.find { it.name == context.method.value } ?: HttpMethod.GET
                val headers = context.headers.entries()
                    .filter { it.key !in setOf(HttpHeaders.Authorization, HttpHeaders.Cookie) }
                    .associate { it.key to it.value }

                val id = logger.logHttpRequest(
                    url = context.url.toString(),
                    method = method,
                    headers = headers,
                    body = null,
                    contentType = null
                )
                context.attributes.put(requestIdKey, id)
                context.attributes.put(requestStartKey, Clock.System.now().toEpochMilliseconds())
                proceed()
            }

            // ── 2. Observe response WITHOUT consuming the body ───────────────
            // ResponseObserver uses a side-channel copy so the real body stream
            // is untouched and the app can still deserialize its JSON normally.
            ResponseObserver.install(ResponseObserver.prepare {
                onResponse { response ->
                    val requestId   = response.call.attributes.getOrNull(requestIdKey)
                    val startTime   = response.call.attributes.getOrNull(requestStartKey)
                        ?: Clock.System.now().toEpochMilliseconds()
                    val durationMs  = Clock.System.now().toEpochMilliseconds() - startTime

                    // bodyAsText() here reads the observer's copy, not the real stream
                    val body = try { response.bodyAsText() } catch (_: Exception) { null }

                    if (requestId != null) {
                        logger.logHttpResponse(
                            requestId = requestId,
                            statusCode = response.status.value,
                            statusMessage = response.status.description,
                            headers = response.headers.entries().associate { it.key to it.value },
                            body = body,
                            durationMs = durationMs
                        )
                    } else {
                        logger.logHttpExchange(
                            url = response.call.request.url.toString(),
                            method = HttpMethod.entries.find {
                                it.name == response.call.request.method.value
                            } ?: HttpMethod.GET,
                            responseStatusCode = response.status.value,
                            responseStatusMessage = response.status.description,
                            responseBody = body,
                            durationMs = durationMs
                        )
                    }
                }
            }, scope)
        }
    }
}

class WebSocketLogger(
    private val networkLogger: NetworkLogger
) {
    fun logConnecting(url: String, headers: Map<String, List<String>> = emptyMap()) {
        networkLogger.logWebSocketConnection(url, WebSocketEventType.CONNECTING, headers = headers)
    }

    fun logConnected(url: String) {
        networkLogger.logWebSocketConnection(url, WebSocketEventType.CONNECTED)
    }

    fun logClosing(url: String) {
        networkLogger.logWebSocketConnection(url, WebSocketEventType.CLOSING)
    }

    fun logClosed(url: String, code: Short, reason: String) {
        networkLogger.logWebSocketConnection(url, WebSocketEventType.CLOSED, closeCode = code, closeReason = reason)
    }

    fun logFailure(url: String, error: String) {
        networkLogger.logWebSocketConnection(url, WebSocketEventType.FAILURE, error = error)
    }

    fun logMessageSent(url: String, data: String, isBinary: Boolean = false) {
        networkLogger.logWebSocketMessage(
            url = url,
            direction = WebSocketDirection.SENT,
            data = data,
            type = if (isBinary) WebSocketMessageType.BINARY else WebSocketMessageType.TEXT,
            isBinary = isBinary,
            frameSize = data.length
        )
    }

    fun logMessageReceived(url: String, data: String, isBinary: Boolean = false) {
        networkLogger.logWebSocketMessage(
            url = url,
            direction = WebSocketDirection.RECEIVED,
            data = data,
            type = if (isBinary) WebSocketMessageType.BINARY else WebSocketMessageType.TEXT,
            isBinary = isBinary,
            frameSize = data.length
        )
    }

    fun logPing(url: String) {
        networkLogger.logWebSocketMessage(url, WebSocketDirection.SENT, "[PING]", WebSocketMessageType.PING)
    }

    fun logPong(url: String) {
        networkLogger.logWebSocketMessage(url, WebSocketDirection.RECEIVED, "[PONG]", WebSocketMessageType.PONG)
    }
}
