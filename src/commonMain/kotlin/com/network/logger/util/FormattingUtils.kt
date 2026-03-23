package com.network.logger.util

import com.network.logger.data.HttpMethod
import com.network.logger.data.NetworkLogEntry
import com.network.logger.data.WebSocketDirection
import com.network.logger.data.WebSocketEventType
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/**
 * Utility functions for formatting network log data for display
 */
object FormattingUtils {

    private val numberFormatter = object {
        fun format(value: Long): String = value.toString()
    }

    /**
     * Format timestamp to readable string
     */
    fun formatTimestamp(instant: Instant): String {
        val localDateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        return "${localDateTime.hour.toString().padStart(2, '0')}:" +
               "${localDateTime.minute.toString().padStart(2, '0')}:" +
               "${localDateTime.second.toString().padStart(2, '0')}." +
               "${(instant.toEpochMilliseconds() % 1000).toString().padStart(3, '0')}"
    }

    /**
     * Format file size in bytes to human readable format
     */
    fun formatByteSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }

    /**
     * Format duration in milliseconds
     */
    fun formatDuration(ms: Long): String {
        return when {
            ms < 1000 -> "${ms}ms"
            else -> {
                val sec100 = (ms / 10.0).roundToInt()
                "${sec100 / 100}.${(sec100 % 100).toString().padStart(2, '0')}s"
            }
        }
    }

    /**
     * Get HTTP method color
     */
    fun getMethodColor(method: HttpMethod): MethodColor {
        return when (method) {
            HttpMethod.GET -> MethodColor.GREEN
            HttpMethod.POST -> MethodColor.BLUE
            HttpMethod.PUT -> MethodColor.ORANGE
            HttpMethod.DELETE -> MethodColor.RED
            HttpMethod.PATCH -> MethodColor.PURPLE
            HttpMethod.HEAD -> MethodColor.GRAY
            HttpMethod.OPTIONS -> MethodColor.GRAY
        }
    }

    /**
     * Get status code color
     */
    fun getStatusColor(code: Int): StatusColor {
        return when {
            code in 200..299 -> StatusColor.SUCCESS
            code in 300..399 -> StatusColor.REDIRECT
            code in 400..499 -> StatusColor.CLIENT_ERROR
            code in 500..599 -> StatusColor.SERVER_ERROR
            else -> StatusColor.UNKNOWN
        }
    }

    /**
     * Get WebSocket direction label
     */
    fun getWebSocketDirectionLabel(direction: WebSocketDirection): String {
        return when (direction) {
            WebSocketDirection.SENT -> "↑ SENT"
            WebSocketDirection.RECEIVED -> "↓ RECEIVED"
        }
    }

    /**
     * Get WebSocket event type label
     */
    fun getWebSocketEventLabel(eventType: WebSocketEventType): String {
        return when (eventType) {
            WebSocketEventType.CONNECTING -> "Connecting..."
            WebSocketEventType.CONNECTED -> "Connected"
            WebSocketEventType.CLOSING -> "Closing..."
            WebSocketEventType.CLOSED -> "Closed"
            WebSocketEventType.FAILURE -> "Failed"
        }
    }

    /**
     * Format HTTP headers for display
     */
    fun formatHeaders(headers: Map<String, List<String>>): String {
        return headers.entries.joinToString("\n") { (key, values) ->
            "$key: ${values.joinToString(", ")}"
        }
    }

    /**
     * Get short URL for display (removes protocol and truncates)
     */
    fun getShortUrl(url: String, maxLength: Int = 50): String {
        val cleaned = url.replace(Regex("^https?://"), "")
        return if (cleaned.length > maxLength) {
            cleaned.take(maxLength / 2) + "..." + cleaned.takeLast(maxLength / 2 - 3)
        } else cleaned
    }

    /**
     * Format body content for display (handles JSON formatting)
     */
    fun formatBody(body: String?): String {
        if (body == null) return "[No Body]"
        if (body == "[Streaming content]" || body == "[Body too large]") return body

        // Try to format JSON
        return try {
            val jsonElement = kotlinx.serialization.json.Json.parseToJsonElement(body)
            kotlinx.serialization.json.Json {
                prettyPrint = true
                prettyPrintIndent = "  "
            }.encodeToString(jsonElement)
        } catch (e: Exception) {
            // Not valid JSON, return as-is
            body
        }
    }

    /**
     * Get log entry summary text
     */
    fun getLogSummary(entry: NetworkLogEntry): String {
        return when (entry) {
            is NetworkLogEntry.HttpLogEntry -> {
                val status = entry.responseStatusCode?.toString() ?: "..."
                val duration = entry.durationMs?.let { " (${formatDuration(it)})" } ?: ""
                "${entry.method.name} ${getShortUrl(entry.url)} → $status$duration"
            }
            is NetworkLogEntry.WebSocketLogEntry -> {
                "WS ${getWebSocketDirectionLabel(entry.direction)} - ${getShortUrl(entry.url)}"
            }
            is NetworkLogEntry.WebSocketConnectionLogEntry -> {
                "WS ${getWebSocketEventLabel(entry.eventType)} - ${getShortUrl(entry.url)}"
            }
        }
    }
}

enum class MethodColor {
    GREEN, BLUE, ORANGE, RED, PURPLE, GRAY
}

enum class StatusColor {
    SUCCESS, REDIRECT, CLIENT_ERROR, SERVER_ERROR, UNKNOWN
}
