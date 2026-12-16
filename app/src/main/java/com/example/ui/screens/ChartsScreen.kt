package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CandleBar
import com.example.data.model.CandleStyleOption
import com.example.data.model.ChartBackgroundTheme
import com.example.data.model.ChartTimeframe
import com.example.data.model.ChartVisualConfig
import com.example.data.model.DataFeedType
import com.example.data.model.IndicatorConfig
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.UiState
import com.example.data.network.ChartSeriesResponse
import com.example.domain.TechnicalIndicators
import com.example.domain.TradingCalculators
import com.example.ui.components.ChartAppearanceSheet
import com.example.ui.components.FeedBadge
import com.example.ui.components.IndicatorsManagerSheet
import com.example.ui.components.MarketWatchBottomSheet
import com.example.ui.components.MarketWatchListContent
import com.example.ui.components.NativeCandleChart
import com.example.ui.components.countActiveIndicators
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import org.json.JSONArray
import org.json.JSONObject

private val VioletAccent = Color(0xFFA78BFA)

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChartsScreen(
    instruments: List<MarketInstrument>,
    selectedSymbol: String,
    selectedTimeframe: ChartTimeframe,
    indicators: IndicatorConfig,
    visualConfig: ChartVisualConfig,
    allowSimulated: Boolean,
    chartState: UiState<ChartSeriesResponse>,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onUpdateIndicators: ((IndicatorConfig) -> IndicatorConfig) -> Unit,
    onUpdateVisualConfig: ((ChartVisualConfig) -> ChartVisualConfig) -> Unit,
    onToggleSimulated: (Boolean) -> Unit,
    onRefreshChart: () -> Unit,
    onOpenSettings: () -> Unit,
    onAnalyzeWithAi: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activeInstrument = remember(instruments, selectedSymbol) {
        instruments.firstOrNull { it.symbol == selectedSymbol } ?: instruments.first()
    }
    var selectedChartCategory by remember(activeInstrument.symbol) {
        mutableStateOf<MarketCategory?>(activeInstrument.category)
    }
    val categoryInstruments = remember(instruments, selectedChartCategory) {
        val cat = selectedChartCategory
        if (cat == null) instruments else instruments.filter { it.category == cat }
    }

    var showMarketWatchSheet by remember { mutableStateOf(false) }
    var showIndicatorsSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }

    var useTradingViewWeb by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val payloadJson = remember(chartState, indicators, activeInstrument) {
        val data = (chartState as? UiState.Success)?.data
        if (data == null || data.candles.isEmpty()) null
        else buildChartPayloadJson(
            symbol = activeInstrument.symbol,
            precision = activeInstrument.precision,
            candles = data.candles,
            indicators = indicators
        )
    }
    val latestPayloadJson by rememberUpdatedState(payloadJson)

    val inlinedHtml = remember(context) {
        runCatching {
            val html = context.assets.open("chart.html").bufferedReader().use { it.readText() }
            val js = context.assets.open("lightweight-charts.js").bufferedReader().use { it.readText() }
            html.replace("<!--INLINE_LIGHTWEIGHT_CHARTS-->", "<script>$js</script>")
        }.getOrNull()
    }

    LaunchedEffect(payloadJson, pageLoaded, useTradingViewWeb) {
        val web = webViewRef
        val json = payloadJson
        if (useTradingViewWeb && web != null && pageLoaded && json != null) {
            web.evaluateJavascript("window.renderChart($json);", null)
        }
    }

    val activeIndicatorCount = remember(indicators) { countActiveIndicators(indicators) }
    val spreadPips = remember(activeInstrument) { TechnicalIndicators.typicalSpreadPips(activeInstrument) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showSideMarketWatch = maxWidth >= 860.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Persistent MetaTrader-style Market Watch Sidebar on Tablets / Wide Displays
            if (showSideMarketWatch) {
                Surface(
                    color = TerminalSurface,
                    border = BorderStroke(1.dp, GridOutline),
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Market Watch (${instruments.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "All pairs grouped by MT category",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanTelemetry
                        )
                        Spacer(Modifier.height(8.dp))
                        MarketWatchListContent(
                            instruments = instruments,
                            selectedSymbol = activeInstrument.symbol,
                            initialCategory = null,
                            onSelectSymbol = onSelectSymbol,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top MT Terminal Action Row: Market Watch, f(x) Indicators, Style & Background, Fullscreen
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!showSideMarketWatch) {
                                OutlinedButton(
                                    onClick = { showMarketWatchSheet = true },
                                    border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_market_watch_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Pairs (${instruments.size})", maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(16.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = { showIndicatorsSheet = true },
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_indicators_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("f(x) ($activeIndicatorCount)", maxLines = 1, color = GoldAccent)
                            }
                            OutlinedButton(
                                onClick = { showAppearanceSheet = true },
                                border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_appearance_button")
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Style & Bg", maxLines = 1, color = VioletAccent)
                            }
                            Button(
                                onClick = { isFullscreen = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_fullscreen_button")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Full Screen", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        // Category Filter Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedChartCategory == null,
                                onClick = { selectedChartCategory = null },
                                label = { Text("All (${instruments.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldBull
                                )
                            )
                            MarketCategory.entries.forEach { cat ->
                                val count = instruments.count { it.category == cat }
                                FilterChip(
                                    selected = selectedChartCategory == cat,
                                    onClick = {
                                        selectedChartCategory = if (selectedChartCategory == cat) null else cat
                                    },
                                    label = { Text("${cat.label} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                        selectedLabelColor = CyanTelemetry
                                    ),
                                    modifier = Modifier.testTag("chart_cat_${cat.name}")
                                )
                            }
                        }

                        // Instrument Selector Strip filtered by chosen category
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categoryInstruments.forEach { inst ->
                                FilterChip(
                                    selected = inst.symbol == activeInstrument.symbol,
                                    onClick = { onSelectSymbol(inst.symbol) },
                                    label = { Text(inst.symbol) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                                        selectedLabelColor = EmeraldBull
                                    ),
                                    modifier = Modifier.testTag("chart_sym_${inst.symbolKey}")
                                )
                            }
                        }
                    }
                }

                // Price Header + Timeframe Bar
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                        border = BorderStroke(1.dp, GridOutline),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(activeInstrument.symbol, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                                        val chartFeed = (chartState as? UiState.Success)?.data?.feedType ?: activeInstrument.feedType
                                        FeedBadge(chartFeed)
                                    }
                                    Text(
                                        text = "${activeInstrument.displayName} · ${activeInstrument.category.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val latestCandlePrice = (chartState as? UiState.Success)?.data?.candles?.lastOrNull()?.close
                                    val displayPrice = activeInstrument.price ?: latestCandlePrice
                                    Text(
                                        text = TradingCalculators.formatPrice(displayPrice, activeInstrument.precision),
                                        style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                                        color = EmeraldBull
                                    )
                                    IconButton(onClick = onRefreshChart) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload chart", tint = CyanTelemetry)
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ChartTimeframe.entries.forEach { tf ->
                                    FilterChip(
                                        selected = selectedTimeframe == tf,
                                        onClick = { onSelectTimeframe(tf) },
                                        label = { Text(tf.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                            selectedLabelColor = CyanTelemetry
                                        ),
                                        modifier = Modifier.testTag("tf_${tf.label}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Candlestick Style & Background Options Strip
                item {
                    QuickAppearanceAndIndicatorBar(
                        indicators = indicators,
                        visualConfig = visualConfig,
                        useTradingViewWeb = useTradingViewWeb,
                        onUpdateIndicators = onUpdateIndicators,
                        onUpdateVisualConfig = onUpdateVisualConfig,
                        onToggleWebRenderer = { useTradingViewWeb = !useTradingViewWeb }
                    )
                }

                // Interactive Candlestick Chart
                item {
                    when (chartState) {
                        is UiState.Loading -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ObsidianBackground),
                                border = BorderStroke(1.dp, GridOutline),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = EmeraldBull)
                                }
                            }
                        }
                        is UiState.Error -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                                border = BorderStroke(1.dp, GridOutline),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(chartState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                            }
                        }
                        is UiState.Success -> {
                            val data = chartState.data
                            if (data.feedType == DataFeedType.SIMULATED) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = GoldAccent.copy(alpha = 0.14f)),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = GoldAccent)
                                        Text(
                                            text = "SIMULATED EDUCATIONAL DATA — NOT LIVE MARKET PRICES. Configure a Twelve Data API key in Settings for live intraday feeds.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldAccent,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (data.candles.isEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                                    border = BorderStroke(1.dp, GridOutline),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = data.sourceLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GoldAccent
                                        )
                                        Text(
                                            text = data.errorMessage ?: "No candlestick data available from configured providers.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onOpenSettings,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22))
                                            ) {
                                                Icon(Icons.Rounded.Settings, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Configure API Key", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(onClick = { onToggleSimulated(true) }) {
                                                Text("Sample Preview", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (!useTradingViewWeb || inlinedHtml == null) {
                                    NativeCandleChart(
                                        symbol = activeInstrument.symbol,
                                        precision = activeInstrument.precision,
                                        timeframe = selectedTimeframe,
                                        candles = data.candles,
                                        indicators = indicators,
                                        visualConfig = visualConfig,
                                        pipSize = activeInstrument.pipSize,
                                        spreadPips = spreadPips,
                                        isFullscreen = false,
                                        onToggleFullscreen = { isFullscreen = true },
                                        onOpenIndicators = { showIndicatorsSheet = true },
                                        onOpenAppearance = { showAppearanceSheet = true }
                                    )
                                } else {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = ObsidianBackground),
                                        border = BorderStroke(1.dp, GridOutline),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(420.dp)
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                WebView(ctx).apply {
                                                    layoutParams = ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    setBackgroundColor(android.graphics.Color.parseColor("#070B14"))
                                                    webViewClient = object : WebViewClient() {
                                                        override fun onPageFinished(view: WebView?, url: String?) {
                                                            pageLoaded = true
                                                            latestPayloadJson?.let { json ->
                                                                view?.evaluateJavascript("window.renderChart($json);", null)
                                                            }
                                                        }
                                                    }
                                                    loadDataWithBaseURL(
                                                        "https://xsychofx.local/",
                                                        inlinedHtml,
                                                        "text/html",
                                                        "UTF-8",
                                                        null
                                                    )
                                                    webViewRef = this
                                                }
                                            },
                                            update = { view ->
                                                webViewRef = view
                                                if (pageLoaded) {
                                                    latestPayloadJson?.let { json ->
                                                        view.evaluateJavascript("window.renderChart($json);", null)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                // Chart Telemetry & SMC Structure Summary
                                val candles = data.candles
                                val high = candles.maxOfOrNull { it.high }
                                val low = candles.minOfOrNull { it.low }
                                val latest = candles.last()
                                val eqMid = if (high != null && low != null) (high + low) / 2.0 else null

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                                    border = BorderStroke(1.dp, GridOutline),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Structure & Liquidity Zones (SMC / S&R)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = data.sourceLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanTelemetry
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            StructureStat("Resistance / BSL", TradingCalculators.formatPrice(high, activeInstrument.precision), MaterialTheme.colorScheme.error)
                                            StructureStat("Equilibrium / FVG", TradingCalculators.formatPrice(eqMid, activeInstrument.precision), GoldAccent)
                                            StructureStat("Support / SSL", TradingCalculators.formatPrice(low, activeInstrument.precision), EmeraldBull)
                                        }
                                        Text(
                                            text = "Last Close: ${TradingCalculators.formatPrice(latest.close, activeInstrument.precision)} · Range Bias: ${if (eqMid != null && latest.close >= eqMid) "Premium (Bullish BOS watch)" else "Discount (Bullish OB / SSL watch)"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (onAnalyzeWithAi != null) {
                                            Button(
                                                onClick = onAnalyzeWithAi,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CyanTelemetry,
                                                    contentColor = Color(0xFF082F49)
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("chart_analyze_ai_button")
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Generate Gemini AI Setup Brief", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Educational Simulated Fallback (if feeds fail)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = allowSimulated,
                                                onCheckedChange = onToggleSimulated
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
    }

    // Standard-mode sheets (rendered inside Dialog when isFullscreen is true so they appear above it)
    if (!isFullscreen) {
        TerminalModalSheets(
            showMarketWatchSheet = showMarketWatchSheet,
            showIndicatorsSheet = showIndicatorsSheet,
            showAppearanceSheet = showAppearanceSheet,
            instruments = instruments,
            selectedSymbol = activeInstrument.symbol,
            initialCategory = selectedChartCategory,
            indicators = indicators,
            visualConfig = visualConfig,
            onSelectSymbol = onSelectSymbol,
            onUpdateIndicators = onUpdateIndicators,
            onUpdateVisualConfig = onUpdateVisualConfig,
            onDismissMarketWatch = { showMarketWatchSheet = false },
            onDismissIndicators = { showIndicatorsSheet = false },
            onDismissAppearance = { showAppearanceSheet = false }
        )
    }

    // Immersive Full-Screen Candlestick Terminal with Rich Options Dock
    if (isFullscreen) {
        val candles = (chartState as? UiState.Success)?.data?.candles.orEmpty()
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler { isFullscreen = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Fullscreen Terminal Bar: Pair Picker, Timeframes, Style, Indicators, Exit
                    Surface(color = TerminalSurface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showMarketWatchSheet = true },
                                border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CandlestickChart, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(activeInstrument.symbol, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(16.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ChartTimeframe.entries.forEach { tf ->
                                    FilterChip(
                                        selected = selectedTimeframe == tf,
                                        onClick = { onSelectTimeframe(tf) },
                                        label = { Text(tf.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                            selectedLabelColor = CyanTelemetry
                                        )
                                    )
                                }
                            }
                            IconButton(onClick = { showAppearanceSheet = true }) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Background and candle styles", tint = VioletAccent)
                            }
                            IconButton(onClick = { showIndicatorsSheet = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Indicators", tint = GoldAccent)
                            }
                            IconButton(onClick = { isFullscreen = false }) {
                                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    HorizontalDivider(color = GridOutline)

                    if (candles.isNotEmpty()) {
                        NativeCandleChart(
                            symbol = activeInstrument.symbol,
                            precision = activeInstrument.precision,
                            timeframe = selectedTimeframe,
                            candles = candles,
                            indicators = indicators,
                            visualConfig = visualConfig,
                            pipSize = activeInstrument.pipSize,
                            spreadPips = spreadPips,
                            isFullscreen = true,
                            onToggleFullscreen = { isFullscreen = false },
                            onOpenIndicators = { showIndicatorsSheet = true },
                            onOpenAppearance = { showAppearanceSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EmeraldBull)
                        }
                    }

                    // Bottom Fullscreen Dock: Instant Candlestick, Background & Indicator Options
                    HorizontalDivider(color = GridOutline)
                    Surface(color = TerminalSurfaceElevated) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Candlestick Type Quick Switchers
                            CandleStyleOption.entries.forEach { st ->
                                FilterChip(
                                    selected = visualConfig.candleStyle == st,
                                    onClick = { onUpdateVisualConfig { it.copy(candleStyle = st) } },
                                    label = { Text(st.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldBull.copy(alpha = 0.22f),
                                        selectedLabelColor = EmeraldBull
                                    )
                                )
                            }
                            // Background Theme Quick Switchers
                            ChartBackgroundTheme.entries.forEach { bg ->
                                FilterChip(
                                    selected = visualConfig.background == bg,
                                    onClick = { onUpdateVisualConfig { it.copy(background = bg) } },
                                    label = { Text("Bg: ${bg.label.substringBefore(" ")}", maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = VioletAccent
                                    )
                                )
                            }
                            // Quick Indicator & Canvas Option Toggles
                            FilterChip(
                                selected = indicators.ema20,
                                onClick = { onUpdateIndicators { it.copy(ema20 = !it.ema20) } },
                                label = { Text("EMA20") }
                            )
                            FilterChip(
                                selected = indicators.ema200,
                                onClick = { onUpdateIndicators { it.copy(ema200 = !it.ema200) } },
                                label = { Text("EMA200") }
                            )
                            FilterChip(
                                selected = indicators.bollingerBands,
                                onClick = { onUpdateIndicators { it.copy(bollingerBands = !it.bollingerBands) } },
                                label = { Text("BB") }
                            )
                            FilterChip(
                                selected = indicators.parabolicSar,
                                onClick = { onUpdateIndicators { it.copy(parabolicSar = !it.parabolicSar) } },
                                label = { Text("PSAR") }
                            )
                            FilterChip(
                                selected = indicators.ichimoku,
                                onClick = { onUpdateIndicators { it.copy(ichimoku = !it.ichimoku) } },
                                label = { Text("Ichimoku") }
                            )
                            FilterChip(
                                selected = indicators.rsi14,
                                onClick = { onUpdateIndicators { it.copy(rsi14 = !it.rsi14) } },
                                label = { Text("RSI") }
                            )
                            FilterChip(
                                selected = indicators.macd,
                                onClick = { onUpdateIndicators { it.copy(macd = !it.macd) } },
                                label = { Text("MACD") }
                            )
                            FilterChip(
                                selected = indicators.stochastic,
                                onClick = { onUpdateIndicators { it.copy(stochastic = !it.stochastic) } },
                                label = { Text("Stoch") }
                            )
                            FilterChip(
                                selected = indicators.atr14,
                                onClick = { onUpdateIndicators { it.copy(atr14 = !it.atr14) } },
                                label = { Text("ATR") }
                            )
                            FilterChip(
                                selected = indicators.smcOverlays,
                                onClick = { onUpdateIndicators { it.copy(smcOverlays = !it.smcOverlays) } },
                                label = { Text("SMC") }
                            )
                            FilterChip(
                                selected = visualConfig.showWatermark,
                                onClick = { onUpdateVisualConfig { it.copy(showWatermark = !it.showWatermark) } },
                                label = { Text("Watermark") }
                            )
                            FilterChip(
                                selected = visualConfig.showGrid,
                                onClick = { onUpdateVisualConfig { it.copy(showGrid = !it.showGrid) } },
                                label = { Text("Grid") }
                            )
                        }
                    }
                }

                TerminalModalSheets(
                    showMarketWatchSheet = showMarketWatchSheet,
                    showIndicatorsSheet = showIndicatorsSheet,
                    showAppearanceSheet = showAppearanceSheet,
                    instruments = instruments,
                    selectedSymbol = activeInstrument.symbol,
                    initialCategory = selectedChartCategory,
                    indicators = indicators,
                    visualConfig = visualConfig,
                    onSelectSymbol = onSelectSymbol,
                    onUpdateIndicators = onUpdateIndicators,
                    onUpdateVisualConfig = onUpdateVisualConfig,
                    onDismissMarketWatch = { showMarketWatchSheet = false },
                    onDismissIndicators = { showIndicatorsSheet = false },
                    onDismissAppearance = { showAppearanceSheet = false }
                )
            }
        }
    }
}

@Composable
private fun QuickAppearanceAndIndicatorBar(
    indicators: IndicatorConfig,
    visualConfig: ChartVisualConfig,
    useTradingViewWeb: Boolean,
    onUpdateIndicators: ((IndicatorConfig) -> IndicatorConfig) -> Unit,
    onUpdateVisualConfig: ((ChartVisualConfig) -> ChartVisualConfig) -> Unit,
    onToggleWebRenderer: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Row 1: Candlestick Types & Background Quick Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CandleStyleOption.entries.forEach { st ->
                FilterChip(
                    selected = visualConfig.candleStyle == st,
                    onClick = { onUpdateVisualConfig { it.copy(candleStyle = st) } },
                    label = { Text(st.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldBull
                    )
                )
            }
            ChartBackgroundTheme.entries.forEach { bg ->
                FilterChip(
                    selected = visualConfig.background == bg,
                    onClick = { onUpdateVisualConfig { it.copy(background = bg) } },
                    label = { Text("Bg: ${bg.label.substringBefore(" ")}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                        selectedLabelColor = VioletAccent
                    )
                )
            }
        }

        // Row 2: All 14 MT Indicators + Renderer Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = indicators.ema20, onClick = { onUpdateIndicators { it.copy(ema20 = !it.ema20) } }, label = { Text("EMA 20") })
            FilterChip(selected = indicators.sma50, onClick = { onUpdateIndicators { it.copy(sma50 = !it.sma50) } }, label = { Text("SMA 50") })
            FilterChip(selected = indicators.ema200, onClick = { onUpdateIndicators { it.copy(ema200 = !it.ema200) } }, label = { Text("EMA 200") })
            FilterChip(selected = indicators.bollingerBands, onClick = { onUpdateIndicators { it.copy(bollingerBands = !it.bollingerBands) } }, label = { Text("Bollinger") })
            FilterChip(selected = indicators.parabolicSar, onClick = { onUpdateIndicators { it.copy(parabolicSar = !it.parabolicSar) } }, label = { Text("PSAR") })
            FilterChip(selected = indicators.ichimoku, onClick = { onUpdateIndicators { it.copy(ichimoku = !it.ichimoku) } }, label = { Text("Ichimoku") })
            FilterChip(selected = indicators.rsi14, onClick = { onUpdateIndicators { it.copy(rsi14 = !it.rsi14) } }, label = { Text("RSI 14") })
            FilterChip(selected = indicators.macd, onClick = { onUpdateIndicators { it.copy(macd = !it.macd) } }, label = { Text("MACD") })
            FilterChip(selected = indicators.stochastic, onClick = { onUpdateIndicators { it.copy(stochastic = !it.stochastic) } }, label = { Text("Stochastic") })
            FilterChip(selected = indicators.atr14, onClick = { onUpdateIndicators { it.copy(atr14 = !it.atr14) } }, label = { Text("ATR 14") })
            FilterChip(selected = indicators.tickVolume, onClick = { onUpdateIndicators { it.copy(tickVolume = !it.tickVolume) } }, label = { Text("Volume") })
            FilterChip(selected = indicators.bidAskLines, onClick = { onUpdateIndicators { it.copy(bidAskLines = !it.bidAskLines) } }, label = { Text("Bid/Ask") })
            FilterChip(selected = indicators.supportResistance, onClick = { onUpdateIndicators { it.copy(supportResistance = !it.supportResistance) } }, label = { Text("S/R") })
            FilterChip(selected = indicators.smcOverlays, onClick = { onUpdateIndicators { it.copy(smcOverlays = !it.smcOverlays) } }, label = { Text("SMC") })
            FilterChip(
                selected = useTradingViewWeb,
                onClick = onToggleWebRenderer,
                label = { Text(if (useTradingViewWeb) "Renderer: TV Web" else "Renderer: MT Terminal") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldBull
                )
            )
        }
    }
}

@Composable
private fun TerminalModalSheets(
    showMarketWatchSheet: Boolean,
    showIndicatorsSheet: Boolean,
    showAppearanceSheet: Boolean,
    instruments: List<MarketInstrument>,
    selectedSymbol: String,
    initialCategory: MarketCategory?,
    indicators: IndicatorConfig,
    visualConfig: ChartVisualConfig,
    onSelectSymbol: (String) -> Unit,
    onUpdateIndicators: ((IndicatorConfig) -> IndicatorConfig) -> Unit,
    onUpdateVisualConfig: ((ChartVisualConfig) -> ChartVisualConfig) -> Unit,
    onDismissMarketWatch: () -> Unit,
    onDismissIndicators: () -> Unit,
    onDismissAppearance: () -> Unit
) {
    if (showMarketWatchSheet) {
        MarketWatchBottomSheet(
            instruments = instruments,
            selectedSymbol = selectedSymbol,
            initialCategory = initialCategory,
            onSelectSymbol = onSelectSymbol,
            onDismiss = onDismissMarketWatch
        )
    }
    if (showIndicatorsSheet) {
        IndicatorsManagerSheet(
            indicators = indicators,
            onUpdateIndicators = onUpdateIndicators,
            onDismiss = onDismissIndicators
        )
    }
    if (showAppearanceSheet) {
        ChartAppearanceSheet(
            visualConfig = visualConfig,
            onUpdateVisualConfig = onUpdateVisualConfig,
            onDismiss = onDismissAppearance
        )
    }
}

@Composable
private fun StructureStat(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize), color = color, fontWeight = FontWeight.Bold)
    }
}

private fun buildChartPayloadJson(
    symbol: String,
    precision: Int,
    candles: List<CandleBar>,
    indicators: IndicatorConfig
): String {
    val arr = JSONArray()
    candles.forEach { bar ->
        arr.put(
            JSONObject().apply {
                put("time", bar.epochSeconds)
                put("open", bar.open)
                put("high", bar.high)
                put("low", bar.low)
                put("close", bar.close)
            }
        )
    }
    val indObj = JSONObject().apply {
        put("ema20", indicators.ema20)
        put("sma50", indicators.sma50)
        put("bb", indicators.bollingerBands)
        put("rsi", indicators.rsi14)
        put("macd", indicators.macd)
        put("sr", indicators.supportResistance)
        put("smc", indicators.smcOverlays)
    }
    return JSONObject().apply {
        put("symbol", symbol)
        put("precision", precision)
        put("candles", arr)
        put("indicators", indObj)
    }.toString()
}
