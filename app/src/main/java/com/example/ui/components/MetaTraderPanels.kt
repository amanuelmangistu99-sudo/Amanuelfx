package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IndicatorConfig
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.domain.TechnicalIndicators
import com.example.domain.TradingCalculators
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketWatchBottomSheet(
    instruments: List<MarketInstrument>,
    selectedSymbol: String,
    initialCategory: MarketCategory?,
    onSelectSymbol: (String) -> Unit,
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
                .heightIn(max = 580.dp)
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
                        text = "Market Watch",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${instruments.size} instruments organized by category",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close market watch")
                }
            }
            Spacer(Modifier.height(10.dp))
            MarketWatchListContent(
                instruments = instruments,
                selectedSymbol = selectedSymbol,
                initialCategory = initialCategory,
                onSelectSymbol = { sym ->
                    onSelectSymbol(sym)
                    onDismiss()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MarketWatchListContent(
    instruments: List<MarketInstrument>,
    selectedSymbol: String,
    initialCategory: MarketCategory?,
    onSelectSymbol: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory) }

    val filtered = remember(instruments, activeCategory, query) {
        val q = query.trim()
        instruments.filter { item ->
            val catMatch = activeCategory == null || item.category == activeCategory
            val qMatch = q.isEmpty() ||
                item.symbol.contains(q, ignoreCase = true) ||
                item.displayName.contains(q, ignoreCase = true) ||
                item.category.label.contains(q, ignoreCase = true)
            catMatch && qMatch
        }
    }

    val grouped = remember(filtered) {
        MarketCategory.entries.mapNotNull { cat ->
            val list = filtered.filter { it.category == cat }
            if (list.isEmpty()) null else cat to list
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter pairs (EUR/USD, XAU, GER40...)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search pairs") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldBull,
                unfocusedBorderColor = GridOutline,
                focusedContainerColor = ObsidianBackground,
                unfocusedContainerColor = ObsidianBackground
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("market_watch_search")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = activeCategory == null,
                onClick = { activeCategory = null },
                label = { Text("All (${instruments.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldBull
                )
            )
            MarketCategory.entries.forEach { cat ->
                val count = instruments.count { it.category == cat }
                FilterChip(
                    selected = activeCategory == cat,
                    onClick = { activeCategory = if (activeCategory == cat) null else cat },
                    label = { Text("${cat.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                        selectedLabelColor = CyanTelemetry
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            grouped.forEach { (category, list) ->
                item(key = "hdr_${category.name}") {
                    Text(
                        text = "${category.label.uppercase()} (${list.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                items(list, key = { "mw_${it.symbol}" }) { item ->
                    val isSelected = item.symbol == selectedSymbol
                    val spreadPips = TechnicalIndicators.typicalSpreadPips(item)
                    val pct = item.percentChange
                    val isUp = (pct ?: 0.0) >= 0.0
                    val changeColor = if (isUp) EmeraldBull else CrimsonBear

                    Surface(
                        color = if (isSelected) EmeraldBull.copy(alpha = 0.14f) else ObsidianBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSelected) EmeraldBull else GridOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSymbol(item.symbol) }
                            .testTag("mw_row_${item.symbolKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.symbol,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    FeedBadge(item.feedType)
                                }
                                Text(
                                    text = "${item.displayName} · Sp ${"%.1f".format(spreadPips)}p",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TradingCalculators.formatPrice(item.price, item.precision),
                                    style = TabularPriceStyle.copy(fontSize = 14.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = pct?.let { "${if (it >= 0) "+" else ""}${"%.2f".format(it)}%" } ?: item.feedType.badge,
                                    style = TabularPriceStyle.copy(fontSize = 11.sp),
                                    color = if (pct != null) changeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IndicatorsManagerSheet(
    indicators: IndicatorConfig,
    onUpdateIndicators: ((IndicatorConfig) -> IndicatorConfig) -> Unit,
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
                        text = "f(x) Technical Indicators",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Configure MT-style overlays, oscillators, volume & SMC structure",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close indicators manager")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick Strategy Presets
            Text(
                text = "QUICK TEMPLATES",
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateIndicators {
                            IndicatorConfig(
                                ema20 = false, sma50 = false, ema200 = false,
                                bollingerBands = false, parabolicSar = false, ichimoku = false,
                                rsi14 = false, macd = false, stochastic = false, atr14 = false,
                                tickVolume = true, supportResistance = true, smcOverlays = false, bidAskLines = true
                            )
                        }
                    },
                    label = { Text("Clean Price Action") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateIndicators {
                            IndicatorConfig(
                                ema20 = true, sma50 = true, ema200 = true,
                                bollingerBands = false, parabolicSar = true, ichimoku = false,
                                rsi14 = true, macd = true, stochastic = false, atr14 = false,
                                tickVolume = true, supportResistance = true, smcOverlays = false, bidAskLines = true
                            )
                        }
                    },
                    label = { Text("Trend Follower") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateIndicators {
                            IndicatorConfig(
                                ema20 = true, sma50 = false, ema200 = false,
                                bollingerBands = true, parabolicSar = false, ichimoku = false,
                                rsi14 = false, macd = false, stochastic = true, atr14 = true,
                                tickVolume = true, supportResistance = true, smcOverlays = false, bidAskLines = true
                            )
                        }
                    },
                    label = { Text("Scalper") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateIndicators {
                            IndicatorConfig(
                                ema20 = true, sma50 = false, ema200 = true,
                                bollingerBands = false, parabolicSar = false, ichimoku = true,
                                rsi14 = true, macd = true, stochastic = false, atr14 = true,
                                tickVolume = true, supportResistance = true, smcOverlays = true, bidAskLines = true
                            )
                        }
                    },
                    label = { Text("Institutional MT5") }
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = GridOutline)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IndicatorGroupHeader("Trend Overlays (Main Window)")
                IndicatorSwitchRow(
                    title = "EMA (20)",
                    subtitle = "Fast Exponential Moving Average · Cyan",
                    checked = indicators.ema20,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(ema20 = v) } }
                )
                IndicatorSwitchRow(
                    title = "SMA (50)",
                    subtitle = "Medium Simple Moving Average · Amber",
                    checked = indicators.sma50,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(sma50 = v) } }
                )
                IndicatorSwitchRow(
                    title = "EMA (200)",
                    subtitle = "Institutional Macro Trend Baseline · Magenta",
                    checked = indicators.ema200,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(ema200 = v) } }
                )
                IndicatorSwitchRow(
                    title = "Bollinger Bands (20, 2)",
                    subtitle = "Volatility upper, mid & lower channel · Violet",
                    checked = indicators.bollingerBands,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(bollingerBands = v) } }
                )
                IndicatorSwitchRow(
                    title = "Parabolic SAR (0.02, 0.2)",
                    subtitle = "Stop-and-reverse trailing trend dots",
                    checked = indicators.parabolicSar,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(parabolicSar = v) } }
                )
                IndicatorSwitchRow(
                    title = "Ichimoku Kinko Hyo (9, 26, 52)",
                    subtitle = "Tenkan-sen, Kijun-sen & Kumo Cloud",
                    checked = indicators.ichimoku,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(ichimoku = v) } }
                )

                HorizontalDivider(color = GridOutline, modifier = Modifier.padding(vertical = 4.dp))
                IndicatorGroupHeader("Oscillators & Volatility (Sub-Windows)")
                IndicatorSwitchRow(
                    title = "RSI (14)",
                    subtitle = "Relative Strength Index with 70 / 30 zones",
                    checked = indicators.rsi14,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(rsi14 = v) } }
                )
                IndicatorSwitchRow(
                    title = "MACD (12, 26, 9)",
                    subtitle = "Histogram, MACD & Signal momentum lines",
                    checked = indicators.macd,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(macd = v) } }
                )
                IndicatorSwitchRow(
                    title = "Stochastic Oscillator (14, 3, 3)",
                    subtitle = "Slow %K and %D with 80 / 20 overbought/oversold",
                    checked = indicators.stochastic,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(stochastic = v) } }
                )
                IndicatorSwitchRow(
                    title = "ATR (14)",
                    subtitle = "Average True Range pip/point volatility",
                    checked = indicators.atr14,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(atr14 = v) } }
                )

                HorizontalDivider(color = GridOutline, modifier = Modifier.padding(vertical = 4.dp))
                IndicatorGroupHeader("Volume, Quotes & Price Structure")
                IndicatorSwitchRow(
                    title = "Tick / Bar Volume",
                    subtitle = "Translucent volume histogram at bottom of chart",
                    checked = indicators.tickVolume,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(tickVolume = v) } }
                )
                IndicatorSwitchRow(
                    title = "Bid / Ask & Spread Lines",
                    subtitle = "Reference Bid & Ask levels with spread badge",
                    checked = indicators.bidAskLines,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(bidAskLines = v) } }
                )
                IndicatorSwitchRow(
                    title = "Support & Resistance (S1 / R1)",
                    subtitle = "Automatic swing support & resistance levels",
                    checked = indicators.supportResistance,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(supportResistance = v) } }
                )
                IndicatorSwitchRow(
                    title = "SMC (BOS, CHOCH, FVG, Order Blocks)",
                    subtitle = "Smart Money liquidity & imbalance zones",
                    checked = indicators.smcOverlays,
                    onCheckedChange = { v -> onUpdateIndicators { it.copy(smcOverlays = v) } }
                )
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_indicators_button")
            ) {
                Text("Apply Indicators to Chart", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IndicatorGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CyanTelemetry,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun IndicatorSwitchRow(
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

fun countActiveIndicators(cfg: IndicatorConfig): Int = listOf(
    cfg.ema20,
    cfg.sma50,
    cfg.ema200,
    cfg.bollingerBands,
    cfg.parabolicSar,
    cfg.ichimoku,
    cfg.rsi14,
    cfg.macd,
    cfg.stochastic,
    cfg.atr14,
    cfg.tickVolume,
    cfg.supportResistance,
    cfg.smcOverlays,
    cfg.bidAskLines
).count { it }
