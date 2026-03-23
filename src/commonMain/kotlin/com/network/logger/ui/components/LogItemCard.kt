package com.network.logger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.network.logger.data.HttpMethod
import com.network.logger.data.NetworkLogEntry
import com.network.logger.data.WebSocketDirection
import com.network.logger.data.WebSocketEventType
import com.network.logger.util.FormattingUtils

@Composable
fun LogItemCard(
    entry: NetworkLogEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Determine the accent color based on entry type/status
    val accentColor = when (entry) {
        is NetworkLogEntry.HttpLogEntry -> {
            entry.responseStatusCode?.let {
                val statusColor = FormattingUtils.getStatusColor(it)
                when (statusColor) {
                    com.network.logger.util.StatusColor.SUCCESS -> Color(0xFF4CAF50)
                    com.network.logger.util.StatusColor.REDIRECT -> Color(0xFF2196F3)
                    com.network.logger.util.StatusColor.CLIENT_ERROR -> Color(0xFFFF9800)
                    com.network.logger.util.StatusColor.SERVER_ERROR -> Color(0xFFF44336)
                    com.network.logger.util.StatusColor.UNKNOWN -> Color(0xFF9E9E9E)
                }
            } ?: Color(0xFF9E9E9E)
        }
        is NetworkLogEntry.WebSocketLogEntry -> Color(0xFF673AB8) // WS Purple
        is NetworkLogEntry.WebSocketConnectionLogEntry -> Color(0xFF673AB8) // WS Purple
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // High-contrast Sidebar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            // Content Container
            Column(modifier = Modifier.weight(1f)) {
                when (entry) {
                    is NetworkLogEntry.HttpLogEntry -> HttpLogItem(entry)
                    is NetworkLogEntry.WebSocketLogEntry -> WebSocketMessageItem(entry)
                    is NetworkLogEntry.WebSocketConnectionLogEntry -> WebSocketConnectionItem(entry)
                }
            }
        }
    }
}

@Composable
private fun HttpLogItem(entry: NetworkLogEntry.HttpLogEntry) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Main Header Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HttpMethodBadge(entry.method)
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    entry.responseStatusCode?.let { code ->
                        StatusBadge(code)
                    }
                    
                    entry.durationMs?.let { duration ->
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = FormattingUtils.formatDuration(duration),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = FormattingUtils.formatTimestamp(entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = entry.url,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp
            )

            entry.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Segmented Footer for Metrics
        val hasRequestSize = entry.requestBody != null
        val hasResponseSize = entry.responseBody != null
        
        if (hasRequestSize || hasResponseSize) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasRequestSize) {
                        MetricItem(Icons.Default.ArrowUpward, FormattingUtils.formatByteSize(entry.requestBody!!.length.toLong()))
                    }
                    
                    if (hasRequestSize && hasResponseSize) {
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                    
                    if (hasResponseSize) {
                        MetricItem(Icons.Default.ArrowDownward, FormattingUtils.formatByteSize(entry.responseBody!!.length.toLong()))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WebSocketMessageItem(entry: NetworkLogEntry.WebSocketLogEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Direction icon
        val icon = when (entry.direction) {
            WebSocketDirection.SENT -> Icons.Default.ArrowUpward
            WebSocketDirection.RECEIVED -> Icons.Default.ArrowDownward
        }
        val iconColor = when (entry.direction) {
            WebSocketDirection.SENT -> Color(0xFF2196F3) // Blue
            WebSocketDirection.RECEIVED -> Color(0xFF4CAF50) // Green
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // WS badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF673AB8)) // Purple
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "WS",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Message type
                Text(
                    text = entry.type.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // URL
            Text(
                text = FormattingUtils.getShortUrl(entry.url, 50),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = FontFamily.Monospace
            )

            // Data preview
            if (entry.data.isNotEmpty() && !entry.isBinary) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.data.take(100),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (entry.isBinary) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "[Binary: ${entry.frameSize ?: entry.data.length} bytes]",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }

        // Timestamp
        Text(
            text = FormattingUtils.formatTimestamp(entry.timestamp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WebSocketConnectionItem(entry: NetworkLogEntry.WebSocketConnectionLogEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Event icon
        val (icon, iconColor) = when (entry.eventType) {
            WebSocketEventType.CONNECTING -> Icons.Default.Sync to Color(0xFFFF9800) // Orange
            WebSocketEventType.CONNECTED -> Icons.Default.Web to Color(0xFF4CAF50) // Green
            WebSocketEventType.CLOSING -> Icons.Default.Sync to Color(0xFFFF9800) // Orange
            WebSocketEventType.CLOSED -> Icons.Default.Web to Color(0xFF9E9E9E) // Gray
            WebSocketEventType.FAILURE -> Icons.Default.Error to Color(0xFFF44336) // Red
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Event type label
            Text(
                text = FormattingUtils.getWebSocketEventLabel(entry.eventType),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            // URL
            Text(
                text = FormattingUtils.getShortUrl(entry.url, 50),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = FontFamily.Monospace
            )

            // Error if present
            entry.error?.let { error ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Error: $error",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Close reason if present
            entry.closeReason?.let { reason ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Code: ${entry.closeCode}, Reason: $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Timestamp
        Text(
            text = FormattingUtils.formatTimestamp(entry.timestamp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HttpMethodBadge(method: HttpMethod) {
    val (bgColor, textColor) = when (FormattingUtils.getMethodColor(method)) {
        com.network.logger.util.MethodColor.GREEN -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
        com.network.logger.util.MethodColor.BLUE -> Color(0xFFE3F2FD) to Color(0xFF1565C0)
        com.network.logger.util.MethodColor.ORANGE -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        com.network.logger.util.MethodColor.RED -> Color(0xFFFFEBEE) to Color(0xFFC62828)
        com.network.logger.util.MethodColor.PURPLE -> Color(0xFFF3E5F5) to Color(0xFF6A1B9A)
        com.network.logger.util.MethodColor.GRAY -> Color(0xFFF5F5F5) to Color(0xFF424242)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = method.name,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StatusBadge(code: Int) {
    val (bgColor, textColor) = when (FormattingUtils.getStatusColor(code)) {
        com.network.logger.util.StatusColor.SUCCESS -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
        com.network.logger.util.StatusColor.REDIRECT -> Color(0xFFE3F2FD) to Color(0xFF1565C0)
        com.network.logger.util.StatusColor.CLIENT_ERROR -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        com.network.logger.util.StatusColor.SERVER_ERROR -> Color(0xFFFFEBEE) to Color(0xFFC62828)
        com.network.logger.util.StatusColor.UNKNOWN -> Color(0xFFF5F5F5) to Color(0xFF424242)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = code.toString(),
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
