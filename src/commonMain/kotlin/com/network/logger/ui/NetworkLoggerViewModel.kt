package com.network.logger.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.network.logger.data.HttpMethod
import com.network.logger.data.LogFilter
import com.network.logger.data.LogStatistics
import com.network.logger.data.LogType
import com.network.logger.data.NetworkLogEntry
import com.network.logger.storage.LogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel for the Network Logger UI
 */
class NetworkLoggerViewModel(
    private val repository: LogRepository
) : ViewModel() {

    // UI State
    private val _uiState = MutableStateFlow(LoggerUiState())
    val uiState: StateFlow<LoggerUiState> = _uiState.asStateFlow()

    // Logs
    private val _logs = MutableStateFlow<List<NetworkLogEntry>>(emptyList())
    val logs: StateFlow<List<NetworkLogEntry>> = _logs.asStateFlow()

    // Statistics
    private val _statistics = MutableStateFlow(LogStatistics(0, 0, 0, 0, 0, 0, 0, 0))
    val statistics: StateFlow<LogStatistics> = _statistics.asStateFlow()

    init {
        // Observe filtered logs
        combine(
            repository.logs,
            repository.currentFilter
        ) { allLogs, filter ->
            allLogs.filter { matchesFilter(it, filter) }
        }.onEach { filteredLogs ->
            _logs.value = filteredLogs
        }.launchIn(viewModelScope)

        // Observe statistics
        repository.statistics.onEach { stats ->
            _statistics.value = stats
        }.launchIn(viewModelScope)
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        updateFilter()
    }

    fun toggleLogType(type: LogType) {
        val current = _uiState.value.selectedLogTypes
        val updated = if (current.contains(type)) {
            current - type
        } else {
            current + type
        }
        _uiState.value = _uiState.value.copy(selectedLogTypes = updated)
        updateFilter()
    }

    fun toggleHttpMethod(method: HttpMethod) {
        val current = _uiState.value.selectedMethods
        val updated = if (current.contains(method)) {
            current - method
        } else {
            current + method
        }
        _uiState.value = _uiState.value.copy(selectedMethods = updated)
        updateFilter()
    }

    fun setErrorsOnly(onlyErrors: Boolean) {
        _uiState.value = _uiState.value.copy(showErrorsOnly = onlyErrors)
        updateFilter()
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }

    fun deleteLog(id: String) {
        viewModelScope.launch {
            repository.deleteLog(id)
        }
    }

    fun setFilterExpanded(expanded: Boolean) {
        _uiState.value = _uiState.value.copy(isFilterExpanded = expanded)
    }

    private fun updateFilter() {
        val state = _uiState.value
        val filter = LogFilter(
            searchQuery = state.searchQuery,
            logTypes = state.selectedLogTypes,
            httpMethods = state.selectedMethods,
            onlyErrors = state.showErrorsOnly
        )
        repository.updateFilter(filter)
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
                if (entry.responseStatusCode != null) LogType.HTTP_RESPONSE else LogType.HTTP_REQUEST
            }
            is NetworkLogEntry.WebSocketLogEntry -> LogType.WEBSOCKET_MESSAGE
            is NetworkLogEntry.WebSocketConnectionLogEntry -> LogType.WEBSOCKET_CONNECTION
        }
        if (!filter.logTypes.contains(logType)) return false

        // HTTP specific filters
        if (entry is NetworkLogEntry.HttpLogEntry) {
            if (!filter.httpMethods.contains(entry.method)) return false
            if (filter.onlyErrors && !entry.isError) return false
        }

        return true
    }
}

/**
 * UI State for the Network Logger
 */
data class LoggerUiState(
    val searchQuery: String = "",
    val selectedLogTypes: Set<LogType> = LogType.entries.toSet(),
    val selectedMethods: Set<HttpMethod> = HttpMethod.entries.toSet(),
    val showErrorsOnly: Boolean = false,
    val isFilterExpanded: Boolean = true
)
