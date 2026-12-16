package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Broker
import com.example.data.model.CalendarFeedItem
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.NewsItem
import com.example.data.model.PropFirm
import com.example.data.model.SiteSettings
import com.example.data.model.WatchlistItem
import com.example.domain.TradingCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ImpactBadge
import com.example.ui.components.InstrumentCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MarketsHomeScreen(
    siteSettings: SiteSettings,
    instruments: List<MarketInstrument>,
    watchlist: List<WatchlistItem>,
    marketLoading: Boolean,
    marketStatusMessage: String,
    selectedCategory: MarketCategory?,
    searchQuery: String,
    upcomingEvents: List<CalendarFeedItem>,
    latestNews: List<NewsItem>,
    featuredBrokers: List<Broker>,
    featuredPropFirms: List<PropFirm>,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (MarketCategory?) -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenChart: (String) -> Unit,
    onToggleWatchlist: (MarketInstrument) -> Unit,
    onNavigateTab: (String) -> Unit
) {
    var watchlistOnly by remember { mutableStateOf(false) }
    val watchSymbols = remember(watchlist) { watchlist.map { it.symbol }.toSet() }

    val filteredInstruments = remember(instruments, selectedCategory, searchQuery, watchlistOnly, watchSymbols) {
        instruments.filter { item ->
            val catOk = selectedCategory == null || item.category == selectedCategory
            val watchOk = !watchlistOnly || item.symbol in watchSymbols
            val q = searchQuery.trim()
            val searchOk = q.isEmpty() ||
                item.symbol.contains(q, ignoreCase = true) ||
                item.displayName.contains(q, ignoreCase = true) ||
                item.category.label.contains(q, ignoreCase = true)
            catOk && watchOk && searchOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (siteSettings.showHeroSection) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_terminal_hero_1797451065779),
                        contentDescription = "Xsychofx Markets hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianBackground.copy(alpha = 0.94f),
                                        ObsidianBackground.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = EmeraldBull.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = siteSettings.siteName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBull,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (!siteSettings.marketStatusBanner.isNullOrBlank()) {
                                Surface(
                                    color = GoldAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = siteSettings.marketStatusBanner,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = siteSettings.heroHeadline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = siteSettings.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (siteSettings.showMarketTicker) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, GridOutline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = marketStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanTelemetry,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onRefreshMarkets,
                                modifier = Modifier.testTag("refresh_markets_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh market prices",
                                    tint = EmeraldBull
                                )
                            }
                        }
                        if (marketLoading) {
                            LinearProgressIndicator(
                                color = EmeraldBull,
                                trackColor = TerminalSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Watchlist quick strip
        if (watchlist.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Your Watchlist", subtitle = "Synced to your Google account")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(watchlist, key = { it.symbol }) { item ->
                            val liveItem = instruments.firstOrNull { it.symbol == item.symbol }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TerminalSurfaceElevated),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { onOpenChart(item.symbol) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                                        Text(item.symbol, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Text(
                                        text = if (liveItem != null) TradingCalculators.formatPrice(liveItem.price, liveItem.precision) else "--",
                                        style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                                        color = EmeraldBull
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search + Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Market Overview",
                    subtitle = "Tap any instrument to launch interactive TradingView charts"
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search EUR/USD, Gold, BTC, SPX500...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search instruments") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldBull,
                        unfocusedBorderColor = GridOutline,
                        focusedContainerColor = TerminalSurface,
                        unfocusedContainerColor = TerminalSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null && !watchlistOnly,
                        onClick = { watchlistOnly = false; onCategorySelected(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldBull.copy(alpha = 0.2f), selectedLabelColor = EmeraldBull)
                    )
                    FilterChip(
                        selected = watchlistOnly,
                        onClick = { watchlistOnly = !watchlistOnly },
                        label = { Text("Watchlist (${watchlist.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldAccent.copy(alpha = 0.2f), selectedLabelColor = GoldAccent)
                    )
                    MarketCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat && !watchlistOnly,
                            onClick = {
                                watchlistOnly = false
                                onCategorySelected(if (selectedCategory == cat) null else cat)
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldBull.copy(alpha = 0.2f), selectedLabelColor = EmeraldBull)
                        )
                    }
                }
            }
        }

        if (filteredInstruments.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching instruments",
                    message = "Clear your search filter or switch market categories."
                )
            }
        } else {
            items(filteredInstruments, key = { it.symbol }) { instrument ->
                InstrumentCard(
                    instrument = instrument,
                    isWatchlisted = instrument.symbol in watchSymbols,
                    onOpenChart = { onOpenChart(instrument.symbol) },
                    onToggleWatchlist = { onToggleWatchlist(instrument) }
                )
            }
        }

        // Upcoming Economic Events Preview
        if (siteSettings.showCalendarSection && upcomingEvents.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Economic Calendar Highlights",
                    subtitle = "Local timezone (${ZoneId.systemDefault().id})",
                    actionLabel = "Full Calendar",
                    onActionClick = { onNavigateTab("calendar") }
                )
            }
            items(upcomingEvents.take(3), key = { "home_ev_${it.id}" }) { ev ->
                val localTime = DateTimeFormatter.ofPattern("EEE HH:mm")
                    .format(Instant.ofEpochMilli(ev.eventEpochMillis).atZone(ZoneId.systemDefault()))
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, GridOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { onNavigateTab("calendar") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ev.currency} · ${ev.title}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("$localTime · Forecast: ${ev.forecastValue} · Prev: ${ev.previousValue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ImpactBadge(ev.impact)
                    }
                }
            }
        }

        // Latest News Preview
        if (siteSettings.showNewsSection && latestNews.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Latest Macro & Forex News",
                    subtitle = "Attributed market sources & editorial research",
                    actionLabel = "All News",
                    onActionClick = { onNavigateTab("news") }
                )
            }
            items(latestNews.take(3), key = { "home_news_${it.id}" }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, if (item.featured) CyanTelemetry.copy(alpha = 0.45f) else GridOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { onNavigateTab("news") }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${item.category.label.uppercase()} · ${item.sourceName}", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry)
                            if (!item.pairTag.isNullOrBlank()) {
                                Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                                    Text(item.pairTag, style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                            }
                            if (!item.marketBias.isNullOrBlank()) {
                                Surface(color = EmeraldBull.copy(alpha = 0.14f), shape = RoundedCornerShape(4.dp)) {
                                    Text(item.marketBias, style = MaterialTheme.typography.labelSmall, color = EmeraldBull, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                            }
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Featured Partners Preview
        if (siteSettings.showFeaturedPartners && (featuredBrokers.isNotEmpty() || featuredPropFirms.isNotEmpty())) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Featured Brokers & Prop Firms",
                    subtitle = "Admin-curated trading partners",
                    actionLabel = "Compare All",
                    onActionClick = { onNavigateTab("partners") }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    featuredBrokers.take(4).forEach { broker ->
                        val badgeSuffix = broker.rating?.let { " ★ $it" } ?: ""
                        val detailParts = listOfNotNull(
                            broker.spreadsFrom?.takeIf { it.isNotBlank() },
                            broker.regulation.takeIf { it.isNotBlank() } ?: broker.platforms.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        PartnerPreviewPill(
                            badge = "BROKER$badgeSuffix",
                            name = broker.name,
                            detail = detailParts.ifBlank { broker.description },
                            color = EmeraldBull,
                            onClick = { onNavigateTab("partners") }
                        )
                    }
                    featuredPropFirms.take(4).forEach { firm ->
                        val badgeSuffix = firm.rating?.let { " ★ $it" } ?: ""
                        val detailParts = listOfNotNull(
                            firm.challengePrice?.takeIf { it.isNotBlank() },
                            "Split ${firm.profitSplit}".takeIf { firm.profitSplit.isNotBlank() }
                        ).joinToString(" · ")
                        PartnerPreviewPill(
                            badge = "PROP FIRM$badgeSuffix",
                            name = firm.name,
                            detail = detailParts.ifBlank { "Target ${firm.profitTarget}" },
                            color = GoldAccent,
                            onClick = { onNavigateTab("partners") }
                        )
                    }
                }
            }
        }

        // Disclaimer footer
        if (!siteSettings.disclaimerText.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurfaceElevated.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, GridOutline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = siteSettings.disclaimerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnerPreviewPill(
    badge: String,
    name: String,
    detail: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(badge, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
            Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
