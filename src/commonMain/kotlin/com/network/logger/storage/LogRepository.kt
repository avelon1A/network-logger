package com.network.logger.storage

import com.network.logger.data.LogFilter
import com.network.logger.data.LogStatistics
import com.network.logger.data.NetworkLogEntry
import com.network.logger.data.StatusCodeRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant

/**
 * Repository for storing and managing network logs
 */
interface LogRepository {
    /**
     * All logs as a StateFlow
     */
    val logs: StateFlow<List<NetworkLogEntry>>

    /**
     * Flow of filtered logs based on current filter
     */
    val filteredLogs: Flow<List<NetworkLogEntry>>

    /**
     * Current filter settings
     */
    val currentFilter: StateFlow<LogFilter>

    /**
     * Add a log entry
     */
    fun addLog(entry: NetworkLogEntry)

    /**
     * Add multiple log entries
     */
    fun addLogs(entries: List<NetworkLogEntry>)

    /**
     * Update existing log entry (e.g., when response arrives)
     */
    fun updateLog(entry: NetworkLogEntry)

    /**
     * Delete a specific log entry
     */
    fun deleteLog(id: String)

    /**
     * Clear all logs
     */
    fun clearAllLogs()

    /**
     * Get logs by filter
     */
    fun getLogs(filter: LogFilter): List<NetworkLogEntry>

    /**
     * Get a single log by ID
     */
    fun getLogById(id: String): NetworkLogEntry?

    /**
     * Update filter criteria
     */
    fun updateFilter(filter: LogFilter)

    /**
     * Reset filter to default
     */
    fun resetFilter()

    /**
     * Get statistics for current logs
     */
    fun getStatistics(): LogStatistics

    /**
     * Observe statistics changes
     */
    val statistics: Flow<LogStatistics>
}

/**
 * In-memory implementation of LogRepository with configurable max size
 */
class InMemoryLogRepository(
    private val maxLogSize: Int = DEFAULT_MAX_LOG_SIZE
) : LogRepository {

    companion object {
        const val DEFAULT_MAX_LOG_SIZE = 1000
    }

    private val _logs = MutableStateFlow<List<NetworkLogEntry>>(emptyList())
    override val logs: StateFlow<List<NetworkLogEntry>> = _logs.asStateFlow()

    private val _currentFilter = MutableStateFlow(LogFilter())
    override val currentFilter: StateFlow<LogFilter> = _currentFilter.asStateFlow()

    override val filteredLogs: Flow<List<NetworkLogEntry>> = combine(
        _logs,
        _currentFilter
    ) { logs, filter ->
        logs.filter { entry -> matchesFilter(entry, filter) }
    }

    override val statistics: Flow<LogStatistics> = _logs.map { calculateStatistics(it) }

    override fun addLog(entry: NetworkLogEntry) {
        val current = _logs.value.toMutableList()
        current.add(0, entry) // Add to beginning (newest first)

        // Trim to max size
        if (current.size > maxLogSize) {
            current.subList(maxLogSize, current.size).clear()
        }

        _logs.value = current
    }

    override fun addLogs(entries: List<NetworkLogEntry>) {
        entries.forEach { addLog(it) }
    }

    override fun updateLog(entry: NetworkLogEntry) {
        val current = _logs.value.toMutableList()
        val index = current.indexOfFirst { it.id == entry.id }
        if (index != -1) {
            current[index] = entry
            _logs.value = current
        }
    }

    override fun deleteLog(id: String) {
        _logs.value = _logs.value.filter { it.id != id }
    }

    override fun clearAllLogs() {
        _logs.value = emptyList()
    }

    override fun getLogs(filter: LogFilter): List<NetworkLogEntry> {
        return _logs.value.filter { matchesFilter(it, filter) }
    }

    override fun getLogById(id: String): NetworkLogEntry? {
        return _logs.value.find { it.id == id }
    }

    override fun updateFilter(filter: LogFilter) {
        _currentFilter.value = filter
    }

    override fun resetFilter() {
        _currentFilter.value = LogFilter()
    }

    override fun getStatistics(): LogStatistics {
        return calculateStatistics(_logs.value)
    }

    private fun matchesFilter(entry: NetworkLogEntry, filter: LogFilter): Boolean {
        // Search query filter
        if (filter.searchQuery.isNotBlank()) {
            val query = filter.searchQuery.lowercase()
            val matchesSearch = when (entry) {
                is NetworkLogEntry.HttpLogEntry -> {
                    entry.url.lowercase().contains(query) ||
                    entry.method.name.lowercase().contains(query) ||
                    entry.requestBody?.lowercase()?.contains(query) == true ||
                    entry.responseBody?.lowercase()?.contains(query) == true ||
                    entry.errorMessage?.lowercase()?.contains(query) == true
                }
                is NetworkLogEntry.WebSocketLogEntry -> {
                    entry.url.lowercase().contains(query) ||
                    entry.data.lowercase().contains(query) ||
                    entry.direction.name.lowercase().contains(query)
                }
                is NetworkLogEntry.WebSocketConnectionLogEntry -> {
                    entry.url.lowercase().contains(query) ||
                    entry.eventType.name.lowercase().contains(query) ||
                    entry.error?.lowercase()?.contains(query) == true
                }
            }
            if (!matchesSearch) return false
        }

        // Log type filter
        val logType = when (entry) {
            is NetworkLogEntry.HttpLogEntry -> {
                if (entry.responseStatusCode != null) {
                    com.network.logger.data.LogType.HTTP_RESPONSE
                } else {
                    com.network.logger.data.LogType.HTTP_REQUEST
                }
            }
            is NetworkLogEntry.WebSocketLogEntry -> com.network.logger.data.LogType.WEBSOCKET_MESSAGE
            is NetworkLogEntry.WebSocketConnectionLogEntry -> com.network.logger.data.LogType.WEBSOCKET_CONNECTION
        }
        if (!filter.logTypes.contains(logType)) return false

        // HTTP specific filters
        if (entry is NetworkLogEntry.HttpLogEntry) {
            // HTTP method filter
            if (!filter.httpMethods.contains(entry.method)) return false

            // Status code range filter
            filter.statusCodeRange?.let { range ->
                entry.responseStatusCode?.let { code ->
                    if (code !in range.range) return false
                } ?: return false
            }

            // Only errors filter
            if (filter.onlyErrors && !entry.isError) return false
        }

        // Time range filter
        filter.startTime?.let { if (entry.timestamp < it) return false }
        filter.endTime?.let { if (entry.timestamp > it) return false }

        return true
    }

    private fun calculateStatistics(logs: List<NetworkLogEntry>): LogStatistics {
        val httpLogs = logs.filterIsInstance<NetworkLogEntry.HttpLogEntry>()
        val wsLogs = logs.filterIsInstance<NetworkLogEntry.WebSocketLogEntry>()

        val totalSuccess = httpLogs.count { it.isSuccess }
        val totalErrors = httpLogs.count { it.isError }

        val avgResponseTime = if (httpLogs.isNotEmpty()) {
            httpLogs.mapNotNull { it.durationMs }.average().toLong()
        } else 0L

        val totalDataSent = httpLogs.sumOf { entry ->
            (entry.requestBody?.length ?: 0).toLong()
        } + wsLogs.filter { it.direction == com.network.logger.data.WebSocketDirection.SENT }
            .sumOf { it.data.length.toLong() }

        val totalDataReceived = httpLogs.sumOf { entry ->
            (entry.responseBody?.length ?: 0).toLong()
        } + wsLogs.filter { it.direction == com.network.logger.data.WebSocketDirection.RECEIVED }
            .sumOf { it.data.length.toLong() }

        return LogStatistics(
            totalRequests = httpLogs.size,
            totalSuccess = totalSuccess,
            totalErrors = totalErrors,
            averageResponseTime = avgResponseTime,
            totalDataSent = totalDataSent,
            totalDataReceived = totalDataReceived,
            webSocketMessagesSent = wsLogs.count { it.direction == com.network.logger.data.WebSocketDirection.SENT },
            webSocketMessagesReceived = wsLogs.count { it.direction == com.network.logger.data.WebSocketDirection.RECEIVED }
        )
    }
}

/**
 * Singleton for accessing the default log repository
 */
object LogRepositoryProvider {
    val instance: LogRepository by lazy {
        InMemoryLogRepository()
    }
}
