package com.network.logger

import com.network.logger.data.HttpMethod
import com.network.logger.data.NetworkLogEntry
import com.network.logger.data.WebSocketDirection
import com.network.logger.data.WebSocketEventType
import com.network.logger.data.WebSocketMessageType
import com.network.logger.storage.LogRepository
import kotlinx.datetime.Clock
import kotlin.random.Random

/**
 * Main interface for logging network activity
 */
interface NetworkLogger {
    /**
     * Log an HTTP request (before sending)
     * @return The log entry ID for updating later with response
     */
    fun logHttpRequest(
        url: String,
        method: HttpMethod,
        headers: Map<String, List<String>> = emptyMap(),
        body: String? = null,
        contentType: String? = null
    ): String

    /**
     * Log an HTTP response
     */
    fun logHttpResponse(
        requestId: String,
        statusCode: Int,
        statusMessage: String? = null,
        headers: Map<String, List<String>> = emptyMap(),
        body: String? = null,
        durationMs: Long? = null
    )

    /**
     * Log an HTTP error
     */
    fun logHttpError(
        requestId: String,
        errorMessage: String,
        durationMs: Long? = null
    )

    /**
     * Log a complete HTTP exchange (request + response at once)
     */
    fun logHttpExchange(
        url: String,
        method: HttpMethod,
        requestHeaders: Map<String, List<String>> = emptyMap(),
        requestBody: String? = null,
        responseStatusCode: Int,
        responseStatusMessage: String? = null,
        responseHeaders: Map<String, List<String>> = emptyMap(),
        responseBody: String? = null,
        durationMs: Long? = null,
        errorMessage: String? = null
    )

    /**
     * Log a WebSocket message
     */
    fun logWebSocketMessage(
        url: String,
        direction: WebSocketDirection,
        data: String,
        type: WebSocketMessageType = WebSocketMessageType.TEXT,
        isBinary: Boolean = false,
        frameSize: Int? = null
    )

    /**
     * Log a WebSocket connection event
     */
    fun logWebSocketConnection(
        url: String,
        eventType: WebSocketEventType,
        headers: Map<String, List<String>> = emptyMap(),
        closeCode: Short? = null,
        closeReason: String? = null,
        error: String? = null
    )

    /**
     * Get the underlying log repository
     */
    fun getRepository(): LogRepository

    /**
     * Clear all logs
     */
    fun clearLogs()
}

/**
 * Default implementation of NetworkLogger
 */
class NetworkLoggerImpl(
    private val repository: LogRepository
) : NetworkLogger {

    override fun logHttpRequest(
        url: String,
        method: HttpMethod,
        headers: Map<String, List<String>>,
        body: String?,
        contentType: String?
    ): String {
        val id = generateId()
        val entry = NetworkLogEntry.HttpLogEntry(
            id = id,
            url = url,
            method = method,
            requestHeaders = headers,
            requestBody = body,
            contentType = contentType,
            timestamp = Clock.System.now()
        )
        repository.addLog(entry)
        return id
    }

    override fun logHttpResponse(
        requestId: String,
        statusCode: Int,
        statusMessage: String?,
        headers: Map<String, List<String>>,
        body: String?,
        durationMs: Long?
    ) {
        val existingEntry = repository.getLogById(requestId)
        if (existingEntry is NetworkLogEntry.HttpLogEntry) {
            val updatedEntry = existingEntry.copy(
                responseStatusCode = statusCode,
                responseStatusMessage = statusMessage,
                responseHeaders = headers,
                responseBody = body,
                durationMs = durationMs
            )
            repository.updateLog(updatedEntry)
        }
    }

    override fun logHttpError(
        requestId: String,
        errorMessage: String,
        durationMs: Long?
    ) {
        val existingEntry = repository.getLogById(requestId)
        if (existingEntry is NetworkLogEntry.HttpLogEntry) {
            val updatedEntry = existingEntry.copy(
                errorMessage = errorMessage,
                durationMs = durationMs
            )
            repository.updateLog(updatedEntry)
        }
    }

    override fun logHttpExchange(
        url: String,
        method: HttpMethod,
        requestHeaders: Map<String, List<String>>,
        requestBody: String?,
        responseStatusCode: Int,
        responseStatusMessage: String?,
        responseHeaders: Map<String, List<String>>,
        responseBody: String?,
        durationMs: Long?,
        errorMessage: String?
    ) {
        val entry = NetworkLogEntry.HttpLogEntry(
            id = generateId(),
            url = url,
            method = method,
            requestHeaders = requestHeaders,
            requestBody = requestBody,
            responseStatusCode = responseStatusCode,
            responseStatusMessage = responseStatusMessage,
            responseHeaders = responseHeaders,
            responseBody = responseBody,
            durationMs = durationMs,
            errorMessage = errorMessage,
            timestamp = Clock.System.now()
        )
        repository.addLog(entry)
    }

    override fun logWebSocketMessage(
        url: String,
        direction: WebSocketDirection,
        data: String,
        type: WebSocketMessageType,
        isBinary: Boolean,
        frameSize: Int?
    ) {
        val entry = NetworkLogEntry.WebSocketLogEntry(
            id = generateId(),
            url = url,
            direction = direction,
            type = type,
            data = data,
            isBinary = isBinary,
            frameSize = frameSize,
            timestamp = Clock.System.now()
        )
        repository.addLog(entry)
    }

    override fun logWebSocketConnection(
        url: String,
        eventType: WebSocketEventType,
        headers: Map<String, List<String>>,
        closeCode: Short?,
        closeReason: String?,
        error: String?
    ) {
        val entry = NetworkLogEntry.WebSocketConnectionLogEntry(
            id = generateId(),
            url = url,
            eventType = eventType,
            headers = headers,
            closeCode = closeCode,
            closeReason = closeReason,
            error = error,
            timestamp = Clock.System.now()
        )
        repository.addLog(entry)
    }

    override fun getRepository(): LogRepository = repository

    override fun clearLogs() {
        repository.clearAllLogs()
    }

    private fun generateId(): String {
        return "${Clock.System.now().toEpochMilliseconds()}_${Random.nextInt(10000)}"
    }
}

/**
 * Singleton provider for default NetworkLogger instance
 */
object NetworkLoggerProvider {
    val logger: NetworkLogger by lazy {
        NetworkLoggerImpl(com.network.logger.storage.LogRepositoryProvider.instance)
    }
}
