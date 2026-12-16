package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CandlePaletteOption
import com.example.data.model.CandleStyleOption
import com.example.data.model.ChartBackgroundTheme
import com.example.data.model.ChartVisualConfig
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TerminalSurface

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChartAppearanceSheet(
    visualConfig: ChartVisualConfig,
    onUpdateVisualConfig: ((ChartVisualConfig) -> ChartVisualConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Chart Style & Backgrounds",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Customize terminal backdrop, candlestick type & colors",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close appearance options")
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = GridOutline)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Chart Background Themes
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TERMINAL BACKGROUND THEME",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanTelemetry,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChartBackgroundTheme.entries.forEach { bgTheme ->
                            val preview = resolveChartThemeColors(visualConfig.copy(background = bgTheme))
                            val selected = visualConfig.background == bgTheme
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) EmeraldBull else GridOutline
                                ),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clickable { onUpdateVisualConfig { it.copy(background = bgTheme) } }
                                    .testTag("bg_option_${bgTheme.name}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(preview.backgroundBrush)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preview.bullColor)
                                    )
                                    Text(
                                        text = bgTheme.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (preview.isLightBg) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = EmeraldBull,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Candlestick Type Options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CANDLESTICK TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CandleStyleOption.entries.forEach { styleOpt ->
                            val selected = visualConfig.candleStyle == styleOpt
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateVisualConfig { it.copy(candleStyle = styleOpt) } },
                                label = { Text(styleOpt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldBull
                                ),
                                modifier = Modifier.testTag("candle_style_${styleOpt.name}")
                            )
                        }
                    }
                }

                // 3. Bull/Bear Color Palette Options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CANDLE COLOR PALETTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanTelemetry,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CandlePaletteOption.entries.forEach { pal ->
                            val preview = resolveChartThemeColors(visualConfig.copy(palette = pal))
                            val selected = visualConfig.palette == pal
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateVisualConfig { it.copy(palette = pal) } },
                                leadingIcon = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(preview.bullColor))
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(preview.bearColor))
                                    }
                                },
                                label = { Text(pal.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanTelemetry
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = GridOutline)

                // 4. Grid, Watermark & Period Separators
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CHART CANVAS DETAILS",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    AppearanceToggleRow(
                        title = "Price & Time Gridlines",
                        subtitle = "Show horizontal price and vertical time grid",
                        checked = visualConfig.showGrid,
                        onCheckedChange = { v -> onUpdateVisualConfig { it.copy(showGrid = v) } }
                    )
                    AppearanceToggleRow(
                        title = "Symbol Watermark",
                        subtitle = "Large subtle pair & timeframe watermark behind bars",
                        checked = visualConfig.showWatermark,
                        onCheckedChange = { v -> onUpdateVisualConfig { it.copy(showWatermark = v) } }
                    )
                    AppearanceToggleRow(
                        title = "Session Period Separators",
                        subtitle = "MetaTrader-style vertical dashed period dividers",
                        checked = visualConfig.showPeriodSeparators,
                        onCheckedChange = { v -> onUpdateVisualConfig { it.copy(showPeriodSeparators = v) } }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_appearance_button")
            ) {
                Text("Apply Chart Style", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AppearanceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
