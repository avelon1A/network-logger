package com.network.logger.data

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

/**
 * Sealed class representing different types of network logs
 */
sealed class NetworkLogEntry {
    abstract val id: String
    abstract val timestamp: Instant
    abstract val url: String

    /**
     * HTTP REST request/response log entry
     */
    @Serializable
    data class HttpLogEntry(
        override val id: String,
        override val timestamp: Instant = Clock.System.now(),
        override val url: String,
        val method: HttpMethod,
        val requestHeaders: Map<String, List<String>> = emptyMap(),
        val requestBody: String? = null,
        val responseStatusCode: Int? = null,
        val responseStatusMessage: String? = null,
        val responseHeaders: Map<String, List<String>> = emptyMap(),
        val responseBody: String? = null,
        val errorMessage: String? = null,
        val durationMs: Long? = null,
        val contentType: String? = null
    ) : NetworkLogEntry() {

        val isSuccess: Boolean
            get() = responseStatusCode != null && responseStatusCode in 200..299

        val isError: Boolean
            get() = errorMessage != null || (responseStatusCode != null && responseStatusCode >= 400)
    }

    /**
     * WebSocket message log entry
     */
    @Serializable
    data class WebSocketLogEntry(
        override val id: String,
        override val timestamp: Instant = Clock.System.now(),
        override val url: String,
        val direction: WebSocketDirection,
        val type: WebSocketMessageType,
        val data: String,
        val frameSize: Int? = null,
        val isBinary: Boolean = false
    ) : NetworkLogEntry()

    /**
     * WebSocket connection event log
     */
    @Serializable
    data class WebSocketConnectionLogEntry(
        override val id: String,
        override val timestamp: Instant = Clock.System.now(),
        override val url: String,
        val eventType: WebSocketEventType,
        val headers: Map<String, List<String>> = emptyMap(),
        val closeCode: Short? = null,
        val closeReason: String? = null,
        val error: String? = null
    ) : NetworkLogEntry()
}

@Serializable
enum class HttpMethod {
    GET, POST, PUT, DELETE, PATCH, HEAD, OPTIONS
}

@Serializable
enum class WebSocketDirection {
    SENT,      // Client to Server
    RECEIVED   // Server to Client
}

@Serializable
enum class WebSocketMessageType {
    TEXT,
    BINARY,
    PING,
    PONG,
    CLOSE,
    CONNECT,
    DISCONNECT,
    ERROR
}

@Serializable
enum class WebSocketEventType {
    CONNECTING,
    CONNECTED,
    CLOSING,
    CLOSED,
    FAILURE
}

/**
 * Filter options for network logs
 */
data class LogFilter(
    val searchQuery: String = "",
    val logTypes: Set<LogType> = LogType.entries.toSet(),
    val httpMethods: Set<HttpMethod> = HttpMethod.entries.toSet(),
    val statusCodeRange: StatusCodeRange? = null,
    val startTime: Instant? = null,
    val endTime: Instant? = null,
    val onlyErrors: Boolean = false
)

enum class LogType {
    HTTP_REQUEST,
    HTTP_RESPONSE,
    WEBSOCKET_MESSAGE,
    WEBSOCKET_CONNECTION
}

enum class StatusCodeRange(val label: String, val range: IntRange) {
    INFORMATIONAL("1xx", 100..199),
    SUCCESS("2xx", 200..299),
    REDIRECTION("3xx", 300..399),
    CLIENT_ERROR("4xx", 400..499),
    SERVER_ERROR("5xx", 500..599);

    companion object {
        fun fromCode(code: Int): StatusCodeRange? {
            return entries.find { code in it.range }
        }
    }
}

/**
 * Statistics for network logs
 */
data class LogStatistics(
    val totalRequests: Int,
    val totalSuccess: Int,
    val totalErrors: Int,
    val averageResponseTime: Long,
    val totalDataSent: Long,
    val totalDataReceived: Long,
    val webSocketMessagesSent: Int,
    val webSocketMessagesReceived: Int
)
