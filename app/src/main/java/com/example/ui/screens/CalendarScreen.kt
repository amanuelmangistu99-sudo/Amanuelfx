package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CalendarFeedItem
import com.example.data.model.CalendarImpact
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ImpactBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    events: List<CalendarFeedItem>,
    calendarMeta: Pair<String, String>,
    calendarError: String?,
    isLoading: Boolean,
    preferredTimezoneId: String,
    onRefresh: () -> Unit
) {
    val zoneId = remember(preferredTimezoneId) {
        if (preferredTimezoneId == "System" || preferredTimezoneId.isBlank()) {
            ZoneId.systemDefault()
        } else {
            runCatching { ZoneId.of(preferredTimezoneId) }.getOrDefault(ZoneId.systemDefault())
        }
    }

    var selectedImpact by remember { mutableStateOf<CalendarImpact?>(null) }
    var selectedCurrency by remember { mutableStateOf("ALL") }
    var selectedDateFilter by remember { mutableStateOf("ALL") }
    var expandedEventId by remember { mutableStateOf<String?>(null) }

    val currencies = remember(events) {
        listOf("ALL") + events.map { it.currency }.distinct().sorted()
    }

    val filteredEvents = remember(events, selectedImpact, selectedCurrency, selectedDateFilter, zoneId) {
        val today = LocalDate.now(zoneId)
        val tomorrow = today.plusDays(1)
        events.filter { ev ->
            val impOk = selectedImpact == null || ev.impact == selectedImpact
            val curOk = selectedCurrency == "ALL" || ev.currency.equals(selectedCurrency, ignoreCase = true)
            val evDate = Instant.ofEpochMilli(ev.eventEpochMillis).atZone(zoneId).toLocalDate()
            val dateOk = when (selectedDateFilter) {
                "TODAY" -> evDate == today
                "TOMORROW" -> evDate == tomorrow
                else -> true
            }
            impOk && curOk && dateOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Economic Calendar",
                subtitle = "Local Timezone: ${zoneId.id}"
            )
        }

        // Source & Last Update Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                border = BorderStroke(1.dp, GridOutline),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Source: ${calendarMeta.first}", style = MaterialTheme.typography.labelLarge, color = CyanTelemetry)
                            if (calendarMeta.second.isNotBlank()) {
                                Text("Last updated: ${calendarMeta.second}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh calendar", tint = EmeraldBull)
                        }
                    }
                    if (isLoading) {
                        LinearProgressIndicator(color = EmeraldBull, trackColor = TerminalSurfaceElevated, modifier = Modifier.fillMaxWidth())
                    }
                    if (!calendarError.isNullOrBlank()) {
                        Text(calendarError, style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                    }
                }
            }
        }

        // Date & Impact Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All Dates", "TODAY" to "Today", "TOMORROW" to "Tomorrow").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedDateFilter == key,
                            onClick = { selectedDateFilter = key },
                            label = { Text(label) }
                        )
                    }
                    CalendarImpact.entries.forEach { imp ->
                        FilterChip(
                            selected = selectedImpact == imp,
                            onClick = { selectedImpact = if (selectedImpact == imp) null else imp },
                            label = { Text("${imp.label} Impact") }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currencies.forEach { cur ->
                        FilterChip(
                            selected = selectedCurrency == cur,
                            onClick = { selectedCurrency = cur },
                            label = { Text(cur) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                selectedLabelColor = CyanTelemetry
                            )
                        )
                    }
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.EventNote,
                    title = "No economic events match filters",
                    message = "Adjust date, currency, or impact filters, or add manual events in the Admin Dashboard."
                )
            }
        } else {
            items(filteredEvents, key = { it.id }) { ev ->
                val zoned = Instant.ofEpochMilli(ev.eventEpochMillis).atZone(zoneId)
                val dateTimeLabel = DateTimeFormatter.ofPattern("EEE, MMM dd · HH:mm").format(zoned)
                val expanded = expandedEventId == ev.id

                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, GridOutline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedEventId = if (expanded) null else ev.id }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = TerminalSurfaceElevated,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = ev.currency,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Column {
                                    Text(ev.country, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(dateTimeLabel, style = MaterialTheme.typography.labelMedium, color = CyanTelemetry)
                                }
                            }
                            ImpactBadge(ev.impact)
                        }

                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CalendarMetric("Actual", ev.actualValue, if (ev.actualValue != "--") EmeraldBull else MaterialTheme.colorScheme.onSurfaceVariant)
                            CalendarMetric("Forecast", ev.forecastValue, MaterialTheme.colorScheme.onSurface)
                            CalendarMetric("Previous", ev.previousValue, MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (expanded) {
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                color = TerminalSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = ev.details.ifBlank { "No additional release notes." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Source: ${ev.sourceName}" + if (ev.isAdminManaged) " (Admin Curated)" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize), color = color)
    }
}
