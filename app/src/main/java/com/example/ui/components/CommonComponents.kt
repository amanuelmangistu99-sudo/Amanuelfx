package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CalendarImpact
import com.example.data.model.DataFeedType
import com.example.data.model.MarketInstrument
import com.example.domain.TradingCalculators
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface

fun openSafeExternalUrl(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    val normalized = when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> ""
    }
    if (normalized.isEmpty()) {
        Toast.makeText(context, "Invalid or missing URL", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun FeedBadge(feedType: DataFeedType, modifier: Modifier = Modifier) {
    val (bg, fg) = when (feedType) {
        DataFeedType.LIVE -> EmeraldBull.copy(alpha = 0.16f) to EmeraldBull
        DataFeedType.DELAYED -> CyanTelemetry.copy(alpha = 0.16f) to CyanTelemetry
        DataFeedType.SIMULATED -> GoldAccent.copy(alpha = 0.18f) to GoldAccent
        DataFeedType.UNAVAILABLE -> SlateTextMuted.copy(alpha = 0.18f) to SlateTextMuted
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Text(
            text = feedType.badge,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ImpactBadge(impact: CalendarImpact, modifier: Modifier = Modifier) {
    val (bg, fg) = when (impact) {
        CalendarImpact.HIGH -> CrimsonBear.copy(alpha = 0.18f) to CrimsonBear
        CalendarImpact.MEDIUM -> GoldAccent.copy(alpha = 0.18f) to GoldAccent
        CalendarImpact.LOW -> EmeraldBull.copy(alpha = 0.16f) to EmeraldBull
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = impact.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Surface(
                color = EmeraldBull.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldBull,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun InstrumentCard(
    instrument: MarketInstrument,
    isWatchlisted: Boolean,
    onOpenChart: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = instrument.percentChange
    val isPositive = (pct ?: 0.0) >= 0.0
    val changeColor = when {
        pct == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isPositive -> EmeraldBull
        else -> CrimsonBear
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GridOutline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart)
            .testTag("instrument_card_${instrument.symbolKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = instrument.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FeedBadge(instrument.feedType)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = instrument.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (instrument.marketOpen) "Market Open" else "Market Closed",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (instrument.marketOpen) EmeraldBull else GoldAccent
                    )
                    Text(
                        text = "· ${instrument.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = TradingCalculators.formatPrice(instrument.price, instrument.precision),
                    style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (pct != null && instrument.dailyChange != null) {
                    val sign = if (isPositive) "+" else ""
                    Text(
                        text = "$sign${TradingCalculators.formatPrice(instrument.dailyChange, instrument.precision)} ($sign${"%.2f".format(pct)}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = changeColor
                    )
                } else {
                    Text(
                        text = if (instrument.feedType == DataFeedType.UNAVAILABLE) "API key needed" else "--",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onToggleWatchlist,
                modifier = Modifier.testTag("watchlist_toggle_${instrument.symbolKey}")
            ) {
                Icon(
                    imageVector = if (isWatchlisted) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isWatchlisted) "Remove ${instrument.symbol} from watchlist" else "Add ${instrument.symbol} to watchlist",
                    tint = if (isWatchlisted) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.AutoMirrored.Rounded.ShowChart,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GridOutline),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = CyanTelemetry.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(24.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
