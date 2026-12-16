package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Broker
import com.example.data.model.PropFirm
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

@Composable
fun PartnersScreen(
    brokersState: UiState<List<Broker>>,
    propFirmsState: UiState<List<PropFirm>>,
    isAdmin: Boolean,
    onOpenAdminDashboard: () -> Unit,
    onTrackAndOpenAffiliate: (partnerId: String, partnerType: String, partnerName: String, url: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Forex Brokers, 1 = Prop Firms

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = if (selectedTab == 0) "Forex Brokers" else "Prop Firms",
                subtitle = "Pricing, ratings, drawdown rules & verified referral links",
                actionLabel = if (isAdmin) "Manage" else null,
                onActionClick = if (isAdmin) onOpenAdminDashboard else null
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("tab_forex_brokers")
                ) { Text("Forex Brokers") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("tab_prop_firms")
                ) { Text("Prop Firms") }
            }
        }

        if (selectedTab == 0) {
            when (brokersState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldBull)
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(Icons.Rounded.AccountBalance, "Unable to load brokers", brokersState.message)
                }
                is UiState.Success -> {
                    if (brokersState.data.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AccountBalance,
                                title = "No Forex Brokers Published Yet",
                                message = if (isAdmin) "Open Admin Dashboard -> Brokers to add spreads, deposit info, and your referral URL." else "Brokers added by the administrator will appear here."
                            )
                            if (isAdmin) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = onOpenAdminDashboard,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Add Broker in Admin Dashboard", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        items(brokersState.data, key = { it.id }) { broker ->
                            BrokerCard(
                                broker = broker,
                                onOpenWebsite = { openSafeExternalUrl(context, broker.websiteUrl) },
                                onOpenAccount = {
                                    val target = broker.affiliateUrl.ifBlank { broker.websiteUrl }
                                    onTrackAndOpenAffiliate(broker.id, "BROKER", broker.name, target)
                                    openSafeExternalUrl(context, target)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            when (propFirmsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldAccent)
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(Icons.Rounded.EmojiEvents, "Unable to load prop firms", propFirmsState.message)
                }
                is UiState.Success -> {
                    if (propFirmsState.data.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "No Prop Firms Published Yet",
                                message = if (isAdmin) "Open Admin Dashboard -> Prop Firms to add challenge price, rate, rules, and referral URL." else "Prop firms configured by the administrator will appear here."
                            )
                            if (isAdmin) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = onOpenAdminDashboard,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF271700)),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Add Prop Firm in Admin Dashboard", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        items(propFirmsState.data, key = { it.id }) { firm ->
                            PropFirmCard(
                                firm = firm,
                                onOpenWebsite = { firm.websiteUrl?.takeIf { it.isNotBlank() }?.let { openSafeExternalUrl(context, it) } },
                                onGetStarted = {
                                    val target = firm.affiliateUrl.ifBlank { firm.websiteUrl.orEmpty() }
                                    onTrackAndOpenAffiliate(firm.id, "PROP_FIRM", firm.name, target)
                                    openSafeExternalUrl(context, target)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrokerCard(
    broker: Broker,
    onOpenWebsite: () -> Unit,
    onOpenAccount: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, if (broker.featured) EmeraldBull.copy(alpha = 0.6f) else GridOutline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (broker.featured) EmeraldBull.copy(alpha = 0.08f) else TerminalSurface,
                            TerminalSurface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PartnerLogo(logoUrl = broker.logoUrl, name = broker.name, accent = EmeraldBull)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(broker.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (broker.featured) {
                            Surface(color = EmeraldBull.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text("FEATURED", style = MaterialTheme.typography.labelSmall, color = EmeraldBull, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text("Regulated: ${broker.regulation.ifBlank { "Check website" }}", style = MaterialTheme.typography.labelMedium, color = CyanTelemetry, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!broker.rating.isNullOrBlank()) {
                    RatingPill(rating = broker.rating, color = GoldAccent)
                }
            }

            Text(broker.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!broker.minDeposit.isNullOrBlank() || !broker.spreadsFrom.isNullOrBlank() || !broker.maxLeverage.isNullOrBlank()) {
                Surface(color = TerminalSurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GridOutline)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (!broker.spreadsFrom.isNullOrBlank()) {
                            FirmMetric("Spreads From", broker.spreadsFrom, EmeraldBull, Modifier.weight(1f))
                        }
                        if (!broker.minDeposit.isNullOrBlank()) {
                            FirmMetric("Min Deposit", broker.minDeposit, GoldAccent, Modifier.weight(1f))
                        }
                        if (!broker.maxLeverage.isNullOrBlank()) {
                            FirmMetric("Max Leverage", broker.maxLeverage, CyanTelemetry, Modifier.weight(1f))
                        }
                    }
                }
            }

            InfoChipRow("Platforms", broker.platforms)
            InfoChipRow("Instruments", broker.instruments)

            ProsConsBlock(pros = broker.pros, cons = broker.cons)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (broker.websiteUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onOpenWebsite,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Website")
                    }
                }
                Button(
                    onClick = onOpenAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("broker_open_account_${broker.id}")
                ) {
                    Text("Open Account", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.size(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun PropFirmCard(
    firm: PropFirm,
    onOpenWebsite: () -> Unit,
    onGetStarted: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, if (firm.featured) GoldAccent.copy(alpha = 0.65f) else GridOutline),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (firm.featured) GoldAccent.copy(alpha = 0.09f) else TerminalSurface,
                            TerminalSurface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PartnerLogo(logoUrl = firm.logoUrl, name = firm.name, accent = GoldAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(firm.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (firm.featured) {
                            Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text("FEATURED", style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(firm.challengeTypes, style = MaterialTheme.typography.labelMedium, color = GoldAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!firm.rating.isNullOrBlank()) {
                    RatingPill(rating = firm.rating, color = GoldAccent)
                }
            }

            if (!firm.challengePrice.isNullOrBlank()) {
                Surface(
                    color = EmeraldBull.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Challenge Pricing", style = MaterialTheme.typography.labelMedium, color = EmeraldBull)
                        Text(firm.challengePrice, style = TabularPriceStyle, color = EmeraldBull, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(firm.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Key Challenge Metrics Grid
            Surface(color = TerminalSurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GridOutline)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FirmMetric("Profit Target", firm.profitTarget, EmeraldBull, Modifier.weight(1f))
                        FirmMetric("Profit Split", firm.profitSplit, GoldAccent, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FirmMetric("Max Daily DD", firm.maxDailyDrawdown, CrimsonBear, Modifier.weight(1f))
                        FirmMetric("Max Overall DD", firm.maxOverallDrawdown, CrimsonBear, Modifier.weight(1f))
                    }
                    if (!firm.payoutFrequency.isNullOrBlank() || !firm.minTradingDays.isNullOrBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            FirmMetric("Payout Cycle", firm.payoutFrequency ?: "--", CyanTelemetry, Modifier.weight(1f))
                            FirmMetric("Min Trading Days", firm.minTradingDays ?: "--", CyanTelemetry, Modifier.weight(1f))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FirmMetric("Account Sizes", firm.accountSizes, CyanTelemetry, Modifier.weight(1f))
                        if (!firm.maxAllocation.isNullOrBlank()) {
                            FirmMetric("Max Allocation", firm.maxAllocation, GoldAccent, Modifier.weight(1f))
                        }
                    }
                }
            }

            if (!firm.platforms.isNullOrBlank()) {
                InfoChipRow("Platforms", firm.platforms)
            }
            if (!firm.tradingRules.isNullOrBlank()) {
                InfoChipRow("Trading Rules", firm.tradingRules)
            }

            ProsConsBlock(pros = firm.pros, cons = firm.cons)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (!firm.websiteUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onOpenWebsite,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Website")
                    }
                }
                Button(
                    onClick = onGetStarted,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF271700)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("prop_get_started_${firm.id}")
                ) {
                    Text("Get Started", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.size(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun RatingPill(rating: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Star, contentDescription = "Rating", tint = color, modifier = Modifier.size(14.dp))
            Text(rating, style = TabularPriceStyle, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PartnerLogo(logoUrl: String?, name: String, accent: Color) {
    if (!logoUrl.isNullOrBlank()) {
        AsyncImage(
            model = logoUrl,
            contentDescription = "$name logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(TerminalSurfaceElevated)
        )
    } else {
        Surface(
            color = accent.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun InfoChipRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$label:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FirmMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.ifBlank { "--" }, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProsConsBlock(pros: String?, cons: String?) {
    if (pros.isNullOrBlank() && cons.isNullOrBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!pros.isNullOrBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(16.dp))
                Text("Pros: $pros", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (!cons.isNullOrBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, tint = CrimsonBear, modifier = Modifier.size(16.dp))
                Text("Cons: $cons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
