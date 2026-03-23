package com.network.logger.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.network.logger.data.HttpMethod
import com.network.logger.data.LogType

@Composable
fun FilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedLogTypes: Set<LogType>,
    onLogTypeToggle: (LogType) -> Unit,
    selectedMethods: Set<HttpMethod>,
    onMethodToggle: (HttpMethod) -> Unit,
    showErrorsOnly: Boolean,
    onShowErrorsOnlyChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (expanded) 12.dp else 4.dp)
        ) {
            // Modern Search Pill
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp),
                placeholder = { 
                    Text(
                        "Search logs...", 
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ) 
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                textStyle = MaterialTheme.typography.bodyMedium
            )

            androidx.compose.animation.AnimatedVisibility(visible = expanded) {
                Column {
                    // Section Divider Label
                    Text(
                        text = "FILTERS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        letterSpacing = 1.sp
                    )

                    // Log type filter chips
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogType.entries.forEach { type ->
                            val isSelected = selectedLogTypes.contains(type)
                            VibrantChip(
                                selected = isSelected,
                                onClick = { onLogTypeToggle(type) },
                                label = type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // HTTP method filter chips
                    if (selectedLogTypes.any { it == LogType.HTTP_REQUEST || it == LogType.HTTP_RESPONSE }) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HttpMethod.entries.forEach { method ->
                                val isSelected = selectedMethods.contains(method)
                                VibrantChip(
                                    selected = isSelected,
                                    onClick = { onMethodToggle(method) },
                                    label = method.name,
                                    color = Color(0xFF3F51B5) // Professional Indigo
                                )
                            }
                        }
                    }

                    // Quick Toggle Filters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VibrantChip(
                            selected = showErrorsOnly,
                            onClick = { onShowErrorsOnlyChange(!showErrorsOnly) },
                            label = "Errors Only",
                            color = Color(0xFFF44336) // Red for errors
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VibrantChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (selected) color else color.copy(alpha = 0.05f)
    val contentColor = if (selected) Color.White else color
    val borderColor = if (selected) Color.Transparent else color.copy(alpha = 0.2f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
        color = backgroundColor,
        contentColor = contentColor,
        // Removed dynamic shadow elevation to prevent layout shifts
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
        }
    }
}
