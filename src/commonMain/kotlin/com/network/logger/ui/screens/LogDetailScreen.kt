package com.network.logger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Topic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.network.logger.data.NetworkLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.network.logger.data.WebSocketDirection
import com.network.logger.storage.LogRepository
import com.network.logger.util.FormattingUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogDetailScreen(
    logId: String,
    repository: LogRepository,
    onNavigateBack: () -> Unit,
    onDelete: () -> Unit,
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val entry = remember { mutableStateOf<NetworkLogEntry?>(null) }

    LaunchedEffect(logId) {
        entry.value = repository.getLogById(logId)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Log Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { entry.value?.let { onShare(shareLog(it)) } }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share"
                        )
                    }
                    IconButton(onClick = {
                        entry.value?.let {
                            repository.deleteLog(it.id)
                            onDelete()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        val currentEntry = entry.value

        if (currentEntry == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Log not found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentEntry) {
                    is NetworkLogEntry.HttpLogEntry -> HttpLogDetail(currentEntry, snackbarHostState)
                    is NetworkLogEntry.WebSocketLogEntry -> WebSocketMessageDetail(currentEntry, snackbarHostState)
                    is NetworkLogEntry.WebSocketConnectionLogEntry -> WebSocketConnectionDetail(currentEntry, snackbarHostState)
                }
            }
        }
    }
}

@Composable
private fun HttpLogDetail(
    entry: NetworkLogEntry.HttpLogEntry,
    snackbarHostState: SnackbarHostState
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Request", "Response")

    Column(modifier = Modifier.padding(16.dp)) {
        // Premium Header Cluster (Method, Status, URL)
        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailBadge(
                            text = entry.method.name,
                            color = when (FormattingUtils.getMethodColor(entry.method)) {
                                com.network.logger.util.MethodColor.GREEN -> Color(0xFF4CAF50)
                                com.network.logger.util.MethodColor.BLUE -> Color(0xFF2196F3)
                                com.network.logger.util.MethodColor.ORANGE -> Color(0xFFFF9800)
                                com.network.logger.util.MethodColor.RED -> Color(0xFFF44336)
                                com.network.logger.util.MethodColor.PURPLE -> Color(0xFF5C6BC0) // Refined Indigo
                                com.network.logger.util.MethodColor.GRAY -> Color(0xFF78909C) // Blue Gray
                            }
                        )
                        
                        entry.responseStatusCode?.let { code ->
                            DetailBadge(
                                text = code.toString(),
                                color = when (FormattingUtils.getStatusColor(code)) {
                                    com.network.logger.util.StatusColor.SUCCESS -> Color(0xFF4CAF50)
                                    com.network.logger.util.StatusColor.REDIRECT -> Color(0xFF2196F3)
                                    com.network.logger.util.StatusColor.CLIENT_ERROR -> Color(0xFFFF9800)
                                    com.network.logger.util.StatusColor.SERVER_ERROR -> Color(0xFFF44336)
                                    com.network.logger.util.StatusColor.UNKNOWN -> Color(0xFF9E9E9E)
                                }
                            )
                        }
                    }
                    
                    Text(
                        text = FormattingUtils.formatTimestamp(entry.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "URL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = entry.url,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Metrics & Performance Clusters
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ClusterCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Timer,
                title = "Duration",
                value = entry.durationMs?.let { FormattingUtils.formatDuration(it) } ?: "N/A",
                color = Color(0xFF3F51B5) // Professional Indigo
            )
            ClusterCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Topic,
                title = "Payload",
                value = FormattingUtils.formatByteSize((entry.requestBody?.length?.toLong() ?: 0L) + (entry.responseBody?.length?.toLong() ?: 0L)),
                color = Color(0xFF00897B) // Professional Teal
            )
        }

        entry.errorMessage?.let {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Custom TabRow
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            divider = {},
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { 
                        Text(
                            title, 
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                        ) 
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> OverviewTab(entry, snackbarHostState)
            1 -> RequestTab(entry, snackbarHostState)
            2 -> ResponseTab(entry, snackbarHostState)
        }
    }
}

@Composable
private fun DetailBadge(text: String, color: Color) {
    Surface(
        modifier = Modifier.clip(CircleShape),
        color = color.copy(alpha = 0.12f),
        contentColor = color
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ClusterCard(
    icon: ImageVector,
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = color
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}



@Composable
private fun OverviewTab(entry: NetworkLogEntry.HttpLogEntry, snackbarHostState: SnackbarHostState) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Essential Metadata Card
        DashboardSection(title = "Network Metadata") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MetadataRow("Request URL", entry.url)
                MetadataRow("Timestamp", FormattingUtils.formatTimestamp(entry.timestamp))
                entry.durationMs?.let { MetadataRow("Total Duration", FormattingUtils.formatDuration(it)) }
                entry.responseStatusMessage?.let { MetadataRow("Status Message", it) }
            }
        }

        // Request Headers
        if (entry.requestHeaders.isNotEmpty()) {
            DashboardSection(title = "Request Headers") {
                HeaderList(entry.requestHeaders)
            }
        }

        // Response Headers
        if (entry.responseHeaders.isNotEmpty()) {
            DashboardSection(title = "Response Headers") {
                HeaderList(entry.responseHeaders)
            }
        }
    }
}

@Composable
private fun DashboardSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            letterSpacing = 1.2.sp
        )
        content()
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun HeaderList(headers: Map<String, List<String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            headers.forEach { (key, values) ->
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(
                        text = "$key:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3949AB), // Indigo Blue
                        modifier = Modifier.weight(0.4f)
                    )
                    Text(
                        text = values.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RequestTab(entry: NetworkLogEntry.HttpLogEntry, snackbarHostState: SnackbarHostState) {
    Column {
        SectionTitle("Request Headers")
        if (entry.requestHeaders.isNotEmpty()) {
            HeaderList(entry.requestHeaders)
        } else {
            Text("[No headers]", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        SectionTitle("Request Body")
        ColoredCodeBlock(
            text = entry.requestBody?.let { FormattingUtils.formatBody(it) } ?: "[No body]",
            snackbarHostState = snackbarHostState
        )
    }
}

@Composable
private fun ResponseTab(entry: NetworkLogEntry.HttpLogEntry, snackbarHostState: SnackbarHostState) {
    Column {
        SectionTitle("Response Headers")
        if (entry.responseHeaders.isNotEmpty()) {
            HeaderList(entry.responseHeaders)
        } else {
            Text("[No headers]", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        SectionTitle("Response Body")
        ColoredCodeBlock(
            text = entry.responseBody?.let { FormattingUtils.formatBody(it) } ?: "[No body]",
            snackbarHostState = snackbarHostState
        )
    }
}

@Composable
private fun WebSocketMessageDetail(
    entry: NetworkLogEntry.WebSocketLogEntry,
    snackbarHostState: SnackbarHostState
) {
    Column(modifier = Modifier.padding(16.dp)) {
        // URL
        Text(
            text = entry.url,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (entry.direction) {
                    WebSocketDirection.SENT -> MaterialTheme.colorScheme.primaryContainer
                    WebSocketDirection.RECEIVED -> MaterialTheme.colorScheme.secondaryContainer
                }
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DetailRow("Direction", entry.direction.name)
                DetailRow("Type", entry.type.name)
                DetailRow("Timestamp", FormattingUtils.formatTimestamp(entry.timestamp))
                entry.frameSize?.let { DetailRow("Size", "$it bytes") }
                DetailRow("Binary", if (entry.isBinary) "Yes" else "No")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Data
        SectionTitle("Data")
        ColoredCodeBlock(
            text = if (entry.isBinary) "[Binary data: ${entry.data}]" else FormattingUtils.formatBody(entry.data),
            snackbarHostState = snackbarHostState
        )
    }
}

@Composable
private fun WebSocketConnectionDetail(
    entry: NetworkLogEntry.WebSocketConnectionLogEntry,
    snackbarHostState: SnackbarHostState
) {
    Column(modifier = Modifier.padding(16.dp)) {
        // URL
        Text(
            text = entry.url,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DetailRow("Event Type", entry.eventType.name)
                DetailRow("Timestamp", FormattingUtils.formatTimestamp(entry.timestamp))
                entry.closeCode?.let { DetailRow("Close Code", "$it") }
                entry.closeReason?.let { DetailRow("Close Reason", it) }
                entry.error?.let { DetailRow("Error", it, isError = true) }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Headers
        if (entry.headers.isNotEmpty()) {
            SectionTitle("Headers")
            HeaderList(entry.headers)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, isError: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun ColoredCodeBlock(text: String, snackbarHostState: SnackbarHostState) {
    var annotatedString by remember { mutableStateOf<androidx.compose.ui.text.AnnotatedString?>(null) }

    LaunchedEffect(text) {
        annotatedString = null // Show loading
        annotatedString = withContext(Dispatchers.Default) {
            formatJsonToAnnotatedString(text)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.Color(0xFF1E1E1E) // Dark theme for code
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Copy button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = {
                        // Copy to clipboard (platform-specific implementation needed)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy",
                        tint = androidx.compose.ui.graphics.Color.White
                    )
                }
            }

            HorizontalDivider(color = androidx.compose.ui.graphics.Color(0xFF333333))

            // Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (annotatedString == null) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = annotatedString!!,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun formatJsonToAnnotatedString(json: String) = buildAnnotatedString {
    val keyColor = androidx.compose.ui.graphics.Color(0xFF9CDCFE) // Light blue
    val stringColor = androidx.compose.ui.graphics.Color(0xFFCE9178) // Orange/Brown
    val numberColor = androidx.compose.ui.graphics.Color(0xFFB5CEA8) // Light green
    val booleanColor = androidx.compose.ui.graphics.Color(0xFF569CD6) // Blue
    val nullColor = androidx.compose.ui.graphics.Color(0xFF569CD6) // Blue
    val defaultColor = androidx.compose.ui.graphics.Color(0xFFD4D4D4) // Light gray
    
    // Very simple regex-based syntax highlighter for pretty-printed JSON
    // Matches: "key": | "string" | numbers | true/false/null
    val tokenRegex = """("(?:\\.|[^"\\])*")\s*:|("(?:\\.|[^"\\])*")|(-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)|(true|false)|(null)""".toRegex()
    
    var lastIndex = 0
    tokenRegex.findAll(json).forEach { matchResult ->
        // Add text before token
        withStyle(SpanStyle(color = defaultColor)) {
            append(json.substring(lastIndex, matchResult.range.first))
        }
        
        // Add token with color
        when {
            matchResult.groups[1] != null -> { // Key (includes trailing colon/spaces in regex match)
                val groupText = matchResult.groups[1]!!.value
                withStyle(SpanStyle(color = keyColor)) {
                    append(groupText)
                }
                withStyle(SpanStyle(color = defaultColor)) {
                    // Append the colon and spaces matched
                    val fullMatch = matchResult.value
                    append(fullMatch.substring(groupText.length))
                }
            }
            matchResult.groups[2] != null -> { // String
                withStyle(SpanStyle(color = stringColor)) {
                    append(matchResult.value)
                }
            }
            matchResult.groups[3] != null -> { // Number
                withStyle(SpanStyle(color = numberColor)) {
                    append(matchResult.value)
                }
            }
            matchResult.groups[4] != null -> { // Boolean
                withStyle(SpanStyle(color = booleanColor)) {
                    append(matchResult.value)
                }
            }
            matchResult.groups[5] != null -> { // Null
                withStyle(SpanStyle(color = nullColor)) {
                    append(matchResult.value)
                }
            }
            else -> {
                withStyle(SpanStyle(color = defaultColor)) { append(matchResult.value) }
            }
        }
        lastIndex = matchResult.range.last + 1
    }
    
    // Add remaining text
    withStyle(SpanStyle(color = defaultColor)) {
        append(json.substring(lastIndex))
    }
}

private fun shareLog(entry: NetworkLogEntry): String {
    return when (entry) {
        is NetworkLogEntry.HttpLogEntry -> {
            """
            HTTP Request
            ============
            URL: ${entry.url}
            Method: ${entry.method}
            Time: ${entry.timestamp}
            
            Request Headers:
            ${FormattingUtils.formatHeaders(entry.requestHeaders)}
            
            Request Body:
            ${entry.requestBody ?: "[No body]"}
            
            Response Status: ${entry.responseStatusCode} ${entry.responseStatusMessage ?: ""}
            Duration: ${entry.durationMs?.let { FormattingUtils.formatDuration(it) } ?: "N/A"}
            
            Response Headers:
            ${FormattingUtils.formatHeaders(entry.responseHeaders)}
            
            Response Body:
            ${entry.responseBody ?: "[No body]"}
            """.trimIndent()
        }
        is NetworkLogEntry.WebSocketLogEntry -> {
            """
            WebSocket Message
            =================
            URL: ${entry.url}
            Direction: ${entry.direction}
            Type: ${entry.type}
            Time: ${entry.timestamp}
            
            Data:
            ${entry.data}
            """.trimIndent()
        }
        is NetworkLogEntry.WebSocketConnectionLogEntry -> {
            """
            WebSocket Connection Event
            ==========================
            URL: ${entry.url}
            Event: ${entry.eventType}
            Time: ${entry.timestamp}
            
            Headers:
            ${FormattingUtils.formatHeaders(entry.headers)}
            
            ${entry.closeCode?.let { "Close Code: $it" } ?: ""}
            ${entry.closeReason?.let { "Close Reason: $it" } ?: ""}
            ${entry.error?.let { "Error: $it" } ?: ""}
            """.trimIndent()
        }
    }
}
