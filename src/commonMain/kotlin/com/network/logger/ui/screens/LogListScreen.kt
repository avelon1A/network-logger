package com.network.logger.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.network.logger.data.HttpMethod
import com.network.logger.data.LogType
import com.network.logger.data.NetworkLogEntry
import com.network.logger.ui.NetworkLoggerViewModel
import com.network.logger.ui.components.FilterBar
import com.network.logger.ui.components.LogItemCard
import com.network.logger.ui.components.StatsBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogListScreen(
    viewModel: NetworkLoggerViewModel,
    onNavigateBack: () -> Unit,
    onLogClick: (String) -> Unit,
    onNavigateToMetrics: () -> Unit,
    onShareLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val statistics by viewModel.statistics.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Network Logs", 
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Filter expand/collapse
                    IconButton(onClick = { viewModel.setFilterExpanded(!uiState.isFilterExpanded) }) {
                        Icon(
                            imageVector = if (uiState.isFilterExpanded)
                                Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (uiState.isFilterExpanded) "Collapse" else "Expand"
                        )
                    }

                    // Metrics
                    IconButton(onClick = onNavigateToMetrics) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Metrics"
                        )
                    }

                    // Share
                    IconButton(onClick = onShareLogs) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share"
                        )
                    }

                    // Clear all
                    IconButton(onClick = { viewModel.clearLogs() }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear All"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                // Stats Bar
                StatsBar(stats = statistics)
            }

            item {
                // Filter Bar
                FilterBar(
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    selectedLogTypes = uiState.selectedLogTypes,
                    onLogTypeToggle = { viewModel.toggleLogType(it) },
                    selectedMethods = uiState.selectedMethods,
                    onMethodToggle = { viewModel.toggleHttpMethod(it) },
                    showErrorsOnly = uiState.showErrorsOnly,
                    onShowErrorsOnlyChange = { viewModel.setErrorsOnly(it) },
                    expanded = uiState.isFilterExpanded
                )
            }

            item {
                androidx.compose.material3.HorizontalDivider()
                // Log count
                Text(
                    text = "${logs.size} entries",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold
                )
            }

            if (logs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No logs found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = logs,
                    key = { it.id }
                ) { entry ->
                    LogItemCard(
                        entry = entry,
                        onClick = { onLogClick(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun LogListContent(
    logs: List<NetworkLogEntry>,
    onLogClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (logs.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No logs found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                items = logs,
                key = { it.id }
            ) { entry ->
                LogItemCard(
                    entry = entry,
                    onClick = { onLogClick(entry.id) }
                )
            }
        }
    }
}
