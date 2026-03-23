package com.network.logger.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.network.logger.storage.LogRepository
import com.network.logger.ui.screens.LogListScreen

object NetworkLoggerRoutes {
    const val LIST = "network_logger_list"
    const val METRICS = "network_logger_metrics"
}

fun NavGraphBuilder.networkLoggerGraph(
    repository: LogRepository,
    navController: NavController,
    onShare: (String) -> Unit = {}
) {
    composable(NetworkLoggerRoutes.LIST) {
        val viewModel = rememberNetworkLoggerViewModel(repository)

        LogListScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.navigateUp() },
            onLogClick = { },
            onNavigateToMetrics = { navController.navigate(NetworkLoggerRoutes.METRICS) },
            onShareLogs = {
                val logs = repository.logs.value
                onShare(exportLogsToString(logs))
            }
        )
    }

    composable(NetworkLoggerRoutes.METRICS) {
        val viewModel = rememberNetworkLoggerViewModel(repository)
        com.network.logger.ui.screens.MetricsScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.navigateUp() }
        )
    }
}

fun NavController.navigateToNetworkLogger() {
    navigate(NetworkLoggerRoutes.LIST)
}

@Composable
expect fun rememberNetworkLoggerViewModel(repository: LogRepository): NetworkLoggerViewModel

private fun exportLogsToString(logs: List<com.network.logger.data.NetworkLogEntry>): String {
    val sb = StringBuilder()
    sb.appendLine("Network Logs Export")
    sb.appendLine("Generated: ${kotlinx.datetime.Clock.System.now()}")
    sb.appendLine("Total entries: ${logs.size}")
    sb.appendLine("=".repeat(50))
    sb.appendLine()

    logs.forEach { entry ->
        sb.appendLine(when (entry) {
            is com.network.logger.data.NetworkLogEntry.HttpLogEntry -> {
                """
                [HTTP] ${entry.method} ${entry.url}
                Time: ${entry.timestamp}
                Status: ${entry.responseStatusCode ?: "Pending"}
                Duration: ${entry.durationMs?.let { "${it}ms" } ?: "N/A"}
                """.trimIndent()
            }
            is com.network.logger.data.NetworkLogEntry.WebSocketLogEntry -> {
                """
                [WebSocket] ${entry.direction} ${entry.type}
                URL: ${entry.url}
                Time: ${entry.timestamp}
                Size: ${entry.frameSize ?: entry.data.length} bytes
                """.trimIndent()
            }
            is com.network.logger.data.NetworkLogEntry.WebSocketConnectionLogEntry -> {
                """
                [WebSocket] ${entry.eventType}
                URL: ${entry.url}
                Time: ${entry.timestamp}
                """.trimIndent()
            }
        })
        sb.appendLine("-".repeat(30))
        sb.appendLine()
    }

    return sb.toString()
}
