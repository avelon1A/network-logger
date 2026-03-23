package com.network.logger.interceptor

import com.network.logger.NetworkLogger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.http.HttpMethod
import io.ktor.websocket.Frame
import io.ktor.websocket.readText

suspend fun DefaultClientWebSocketSession.sendTextLogged(
    logger: WebSocketLogger,
    url: String,
    text: String
) {
    logger.logMessageSent(url, text)
    send(Frame.Text(text))
}

fun logIncomingFrame(logger: WebSocketLogger, url: String, frame: Frame) {
    when (frame) {
        is Frame.Text -> logger.logMessageReceived(url, frame.readText())
        is Frame.Binary -> logger.logMessageReceived(url, "[Binary frame]", isBinary = true)
        is Frame.Ping -> logger.logPing(url)
        is Frame.Pong -> logger.logPong(url)
        is Frame.Close -> logger.logClosed(url, 1000, "Closed")
        else -> Unit
    }
}

suspend fun HttpClient.loggingWebSocket(
    method: HttpMethod = HttpMethod.Get,
    host: String,
    port: Int? = null,
    path: String = "/",
    request: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {},
    logger: NetworkLogger,
    handler: suspend DefaultClientWebSocketSession.(WebSocketLogger, String) -> Unit
) {
    val wsLogger = WebSocketLogger(logger)
    val url = buildString {
        append(if (port == 443) "wss://" else "ws://")
        append(host)
        port?.let { append(":$it") }
        append(path)
    }

    wsLogger.logConnecting(url)

    try {
        webSocket(method = method, host = host, port = port, path = path, request = request) {
            wsLogger.logConnected(url)
            handler(wsLogger, url)
            wsLogger.logClosing(url)
        }
    } catch (e: Exception) {
        wsLogger.logFailure(url, e.message ?: "WebSocket error")
        throw e
    }
}
