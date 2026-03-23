package com.network.logger.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.network.logger.data.LogStatistics
import com.network.logger.data.NetworkLogEntry
import com.network.logger.ui.NetworkLoggerViewModel
import com.network.logger.util.FormattingUtils
import kotlinx.datetime.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricsScreen(
    viewModel: NetworkLoggerViewModel,
    onNavigateBack: () -> Unit
) {
    val statistics by viewModel.statistics.collectAsState()
    val logs by viewModel.logs.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Network Metrics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Global Overview
            item {
                SectionHeader("Network Overview", Icons.Default.Dashboard)
                Spacer(modifier = Modifier.height(12.dp))
                GlobalStatsGrid(statistics)
            }

            // Performance Insights
            item {
                SectionHeader("Critical Insights", Icons.Default.Speed)
                Spacer(modifier = Modifier.height(12.dp))
                PerformanceInsights(logs)
            }

            // Latency Trends
            item {
                SectionHeader("Latency Trends", Icons.Default.Timeline)
                Spacer(modifier = Modifier.height(12.dp))
                LatencyGraph(logs)
            }

            // Traffic Distribution
            item {
                SectionHeader("Traffic Breakdown", Icons.Default.PieChart)
                Spacer(modifier = Modifier.height(12.dp))
                TrafficBreakdown(statistics)
            }

            // Traffic Density
            item {
                SectionHeader("Traffic Density", Icons.Default.History)
                Spacer(modifier = Modifier.height(12.dp))
                TrafficTimeline(logs)
            }

            // Data Usage
            item {
                SectionHeader("Data Transfer", Icons.Default.CompareArrows)
                Spacer(modifier = Modifier.height(12.dp))
                DataUsageStats(statistics)
            }
            
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun GlobalStatsGrid(stats: LogStatistics) {
    val successRate = if (stats.totalRequests > 0) {
        (stats.totalSuccess.toFloat() / stats.totalRequests.toFloat() * 100).toInt()
    } else 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricWidget(
                label = "Total Traffic",
                value = stats.totalRequests.toString(),
                icon = Icons.Default.CloudQueue,
                color = Color(0xFF6366F1), // Indigo
                modifier = Modifier.weight(1f)
            )
            MetricWidget(
                label = "Success Rate",
                value = "$successRate%",
                icon = Icons.Default.CheckCircle,
                color = Color(0xFF10B981), // Emerald/Green
                modifier = Modifier.weight(1f)
            )
        }
        MetricWidget(
            label = "Avg Latency",
            value = "${stats.averageResponseTime}ms",
            icon = Icons.Default.Timer,
            color = Color(0xFFF59E0B), // Amber
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MetricWidget(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Box(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp).align(Alignment.BottomEnd).offset(8.dp, 8.dp),
                tint = color.copy(alpha = 0.15f)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun TrafficBreakdown(stats: LogStatistics) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            DistributionBar("Successful (2xx)", stats.totalSuccess, stats.totalRequests, Color(0xFF10B981))
            DistributionBar("Client Errors (4xx)", stats.totalErrors, stats.totalRequests, Color(0xFFF43F5E))
            DistributionBar("WS Messages", stats.webSocketMessagesSent + stats.webSocketMessagesReceived, stats.totalRequests + stats.webSocketMessagesSent + stats.webSocketMessagesReceived, Color(0xFF8B5CF6))
        }
    }
}

@Composable
private fun DistributionBar(label: String, value: Int, total: Int, color: Color) {
    val progress = if (total > 0) value.toFloat() / total.toFloat() else 0f
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$value / $total", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.1f)
        )
    }
}

@Composable
private fun PerformanceInsights(logs: List<NetworkLogEntry>) {
    val slowest = logs.filterIsInstance<NetworkLogEntry.HttpLogEntry>()
        .filter { it.durationMs != null }
        .sortedByDescending { it.durationMs }
        .take(3)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (slowest.isEmpty()) {
            Text("No latency data available yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            slowest.forEach { entry ->
                SlowRequestItem(entry)
            }
        }
    }
}

@Composable
private fun SlowRequestItem(entry: NetworkLogEntry.HttpLogEntry) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PriorityHigh, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.url,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.method} • ${entry.responseStatusCode ?: "Pending"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${entry.durationMs}ms",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun LatencyGraph(logs: List<NetworkLogEntry>) {
    val dataPoints = remember(logs) {
        logs.filterIsInstance<NetworkLogEntry.HttpLogEntry>()
            .filter { it.durationMs != null }
            .sortedBy { it.timestamp }
            .takeLast(20)
            .map { it.durationMs!!.toFloat() }
    }

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val maxLatency = if (dataPoints.isNotEmpty()) dataPoints.maxOrNull() ?: 100f else 100f
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (dataPoints.size < 2) return@Canvas
                    
                    val path = Path()
                    val width = size.width
                    val height = size.height
                    val stepX = width / (dataPoints.size - 1)
                    
                    dataPoints.forEachIndexed { index, value ->
                        val x = index * stepX
                        val y = height - (value / maxLatency * height)
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Latency (ms)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Max: ${maxLatency.toInt()}ms", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TrafficTimeline(logs: List<NetworkLogEntry>) {
    val buckets = remember(logs) {
        // Group logs into 10 buckets by relative time
        if (logs.isEmpty()) return@remember emptyList<Int>()
        val now = logs.first().timestamp.toEpochMilliseconds()
        val range = 60 * 60 * 1000L // 1 hour
        val bucketSize = range / 12
        
        val counts = IntArray(12)
        logs.forEach { log ->
            val diff = now - log.timestamp.toEpochMilliseconds()
            val bucketIndex = (diff / bucketSize).toInt()
            if (bucketIndex in 0..11) {
                counts[11 - bucketIndex]++
            }
        }
        counts.toList()
    }

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val maxCount = if (buckets.isNotEmpty()) buckets.maxOrNull() ?: 1 else 1
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                buckets.forEach { count ->
                    val ratio = count.toFloat() / maxCount.toFloat()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(ratio.coerceAtLeast(0.1f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(tint)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Request density (last hour)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DataUsageStats(stats: LogStatistics) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DataCard("Sent", FormattingUtils.formatByteSize(stats.totalDataSent), Icons.Default.Upload, Color(0xFF3B82F6), Modifier.weight(1f))
        DataCard("Received", FormattingUtils.formatByteSize(stats.totalDataReceived), Icons.Default.Download, Color(0xFF06B6D4), Modifier.weight(1f))
    }
}

@Composable
private fun DataCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
