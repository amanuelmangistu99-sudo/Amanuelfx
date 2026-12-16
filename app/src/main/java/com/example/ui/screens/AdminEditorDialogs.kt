package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Article
import com.example.data.model.Broker
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarImpact
import com.example.data.model.NewsCategory
import com.example.data.model.PropFirm
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TerminalSurface
import java.io.File
import java.util.UUID

private fun copyPickedMediaToInternalFile(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "admin_media").apply { mkdirs() }
        val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        Uri.fromFile(outFile).toString()
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun FormSectionLabel(title: String, color: Color = CyanTelemetry) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun BrokerEditorDialog(
    initial: Broker?,
    onDismiss: () -> Unit,
    onSave: (Broker) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var logoUrl by remember { mutableStateOf(initial?.logoUrl ?: "") }
    var regulation by remember { mutableStateOf(initial?.regulation ?: "") }
    var platforms by remember { mutableStateOf(initial?.platforms ?: "MT4, MT5, cTrader") }
    var instruments by remember { mutableStateOf(initial?.instruments ?: "Forex, Gold, Indices, Crypto") }
    var minDeposit by remember { mutableStateOf(initial?.minDeposit ?: "") }
    var spreadsFrom by remember { mutableStateOf(initial?.spreadsFrom ?: "") }
    var maxLeverage by remember { mutableStateOf(initial?.maxLeverage ?: "") }
    var rating by remember { mutableStateOf(initial?.rating ?: "") }
    var pros by remember { mutableStateOf(initial?.pros ?: "") }
    var cons by remember { mutableStateOf(initial?.cons ?: "") }
    var websiteUrl by remember { mutableStateOf(initial?.websiteUrl ?: "") }
    var affiliateUrl by remember { mutableStateOf(initial?.affiliateUrl ?: "") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            copyPickedMediaToInternalFile(context, uri)?.let { logoUrl = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        title = { Text(if (initial == null) "Add Forex Broker" else "Edit Broker") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormSectionLabel("Broker Identity", EmeraldBull)
                OutlinedTextField(name, { name = it }, label = { Text("Broker Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description*") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(logoUrl, { logoUrl = it }, label = { Text("Logo URL or Picked Image") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick logo", modifier = Modifier.size(18.dp))
                    }
                }

                FormSectionLabel("Pricing, Rating & Conditions")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rating, { rating = it }, label = { Text("Rating (e.g. 4.8/5)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(minDeposit, { minDeposit = it }, label = { Text("Min Deposit (e.g. $10)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(spreadsFrom, { spreadsFrom = it }, label = { Text("Spreads From (0.0 pips)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(maxLeverage, { maxLeverage = it }, label = { Text("Max Leverage (1:500)") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                FormSectionLabel("Regulation & Markets")
                OutlinedTextField(regulation, { regulation = it }, label = { Text("Regulation (e.g. FCA, ASIC)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(platforms, { platforms = it }, label = { Text("Trading Platforms") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(instruments, { instruments = it }, label = { Text("Available Instruments") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pros, { pros = it }, label = { Text("Advantages (Pros)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cons, { cons = it }, label = { Text("Disadvantages (Cons)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                FormSectionLabel("Referral & Links", GoldAccent)
                OutlinedTextField(websiteUrl, { websiteUrl = it }, label = { Text("Website URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(affiliateUrl, { affiliateUrl = it }, label = { Text("Exact Affiliate Referral URL*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.size(12.dp))
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured on Home", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: Broker()).copy(
                            name = name,
                            description = description,
                            logoUrl = logoUrl.ifBlank { null },
                            regulation = regulation,
                            platforms = platforms,
                            instruments = instruments,
                            minDeposit = minDeposit.ifBlank { null },
                            spreadsFrom = spreadsFrom.ifBlank { null },
                            maxLeverage = maxLeverage.ifBlank { null },
                            rating = rating.ifBlank { null },
                            pros = pros.ifBlank { null },
                            cons = cons.ifBlank { null },
                            websiteUrl = websiteUrl,
                            affiliateUrl = affiliateUrl,
                            featured = featured,
                            published = published
                        )
                    )
                },
                enabled = name.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22))
            ) { Text("Save Broker") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PropFirmEditorDialog(
    initial: PropFirm?,
    onDismiss: () -> Unit,
    onSave: (PropFirm) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var logoUrl by remember { mutableStateOf(initial?.logoUrl ?: "") }
    var challengeTypes by remember { mutableStateOf(initial?.challengeTypes ?: "1-Step, 2-Step") }
    var challengePrice by remember { mutableStateOf(initial?.challengePrice ?: "") }
    var rating by remember { mutableStateOf(initial?.rating ?: "") }
    var profitTarget by remember { mutableStateOf(initial?.profitTarget ?: "8% / 5%") }
    var maxDailyDD by remember { mutableStateOf(initial?.maxDailyDrawdown ?: "5%") }
    var maxOverallDD by remember { mutableStateOf(initial?.maxOverallDrawdown ?: "10%") }
    var profitSplit by remember { mutableStateOf(initial?.profitSplit ?: "85%") }
    var accountSizes by remember { mutableStateOf(initial?.accountSizes ?: "$10K - $200K") }
    var payoutFrequency by remember { mutableStateOf(initial?.payoutFrequency ?: "") }
    var minTradingDays by remember { mutableStateOf(initial?.minTradingDays ?: "") }
    var maxAllocation by remember { mutableStateOf(initial?.maxAllocation ?: "") }
    var platforms by remember { mutableStateOf(initial?.platforms ?: "") }
    var tradingRules by remember { mutableStateOf(initial?.tradingRules ?: "") }
    var pros by remember { mutableStateOf(initial?.pros ?: "") }
    var cons by remember { mutableStateOf(initial?.cons ?: "") }
    var websiteUrl by remember { mutableStateOf(initial?.websiteUrl ?: "") }
    var affiliateUrl by remember { mutableStateOf(initial?.affiliateUrl ?: "") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            copyPickedMediaToInternalFile(context, uri)?.let { logoUrl = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        title = { Text(if (initial == null) "Add Prop Firm" else "Edit Prop Firm") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormSectionLabel("Company & Brand", GoldAccent)
                OutlinedTextField(name, { name = it }, label = { Text("Company Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description*") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(logoUrl, { logoUrl = it }, label = { Text("Logo URL or Picked Image") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick logo", modifier = Modifier.size(18.dp))
                    }
                }

                FormSectionLabel("Price, Rate & Account Tiers", EmeraldBull)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(challengePrice, { challengePrice = it }, label = { Text("Challenge Price ($49 - $999)") }, singleLine = true, modifier = Modifier.weight(1.1f))
                    OutlinedTextField(rating, { rating = it }, label = { Text("Rate / Score (4.9/5)") }, singleLine = true, modifier = Modifier.weight(0.9f))
                }
                OutlinedTextField(challengeTypes, { challengeTypes = it }, label = { Text("Challenge Types (1-Step, 2-Step, Instant)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(accountSizes, { accountSizes = it }, label = { Text("Account Sizes ($5K - $200K)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                FormSectionLabel("Targets, Drawdown & Payouts")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(profitTarget, { profitTarget = it }, label = { Text("Profit Target") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(profitSplit, { profitSplit = it }, label = { Text("Profit Split") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(maxDailyDD, { maxDailyDD = it }, label = { Text("Max Daily DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(maxOverallDD, { maxOverallDD = it }, label = { Text("Max Overall DD") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(payoutFrequency, { payoutFrequency = it }, label = { Text("Payout Schedule") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(minTradingDays, { minTradingDays = it }, label = { Text("Min Trading Days") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(maxAllocation, { maxAllocation = it }, label = { Text("Max Allocation & Scaling Plan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(platforms, { platforms = it }, label = { Text("Platforms (MT4, MT5, cTrader)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tradingRules, { tradingRules = it }, label = { Text("Rules (News, EAs, Weekend Holding)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                FormSectionLabel("Evaluation Notes & Affiliate URL", GoldAccent)
                OutlinedTextField(pros, { pros = it }, label = { Text("Advantages (Pros)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cons, { cons = it }, label = { Text("Disadvantages (Cons)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(websiteUrl, { websiteUrl = it }, label = { Text("Website URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(affiliateUrl, { affiliateUrl = it }, label = { Text("Exact Referral URL*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.size(12.dp))
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: PropFirm()).copy(
                            name = name,
                            description = description,
                            logoUrl = logoUrl.ifBlank { null },
                            challengeTypes = challengeTypes,
                            challengePrice = challengePrice.ifBlank { null },
                            rating = rating.ifBlank { null },
                            profitTarget = profitTarget,
                            maxDailyDrawdown = maxDailyDD,
                            maxOverallDrawdown = maxOverallDD,
                            profitSplit = profitSplit,
                            accountSizes = accountSizes,
                            payoutFrequency = payoutFrequency.ifBlank { null },
                            minTradingDays = minTradingDays.ifBlank { null },
                            maxAllocation = maxAllocation.ifBlank { null },
                            platforms = platforms.ifBlank { null },
                            tradingRules = tradingRules.ifBlank { null },
                            pros = pros.ifBlank { null },
                            cons = cons.ifBlank { null },
                            websiteUrl = websiteUrl.ifBlank { null },
                            affiliateUrl = affiliateUrl,
                            featured = featured,
                            published = published
                        )
                    )
                },
                enabled = name.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF271700))
            ) { Text("Save Prop Firm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ArticleEditorDialog(
    initial: Article?,
    defaultCategory: String = NewsCategory.FOREX_NEWS.firestoreKey,
    onDismiss: () -> Unit,
    onSave: (Article) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: defaultCategory) }
    var sourceName by remember { mutableStateOf(initial?.sourceName ?: "Xsychofx Research") }
    var pairTag by remember { mutableStateOf(initial?.pairTag ?: "") }
    var marketBias by remember { mutableStateOf(initial?.marketBias ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var externalUrl by remember { mutableStateOf(initial?.externalUrl ?: "") }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            copyPickedMediaToInternalFile(context, uri)?.let { imageUrl = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        title = { Text(if (initial == null) "Publish News / Market Analysis" else "Edit Article") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormSectionLabel("Category & Market Setup")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NewsCategory.entries.filter { it != NewsCategory.ALL }.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { cat ->
                                FilterChip(
                                    selected = category == cat.firestoreKey,
                                    onClick = { category = cat.firestoreKey },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pairTag,
                        onValueChange = { pairTag = it },
                        label = { Text("Pair Tag (e.g. XAU/USD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sourceName,
                        onValueChange = { sourceName = it },
                        label = { Text("Source Attribution") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Directional Bias (Optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BULLISH" to EmeraldBull, "BEARISH" to CrimsonBear, "NEUTRAL" to GoldAccent, "" to CyanTelemetry).forEach { (biasKey, color) ->
                        FilterChip(
                            selected = marketBias == biasKey,
                            onClick = { marketBias = biasKey },
                            label = { Text(biasKey.ifBlank { "None" }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color
                            )
                        )
                    }
                }

                if (category == NewsCategory.ANALYSIS.firestoreKey && body.isBlank()) {
                    OutlinedButton(
                        onClick = {
                            body = "1. Market Structure & Trend:\n- Higher timeframe bias:\n\n2. Key Liquidity & Levels:\n- Resistance / Supply:\n- Support / Demand:\n\n3. Macro & Session Catalyst:\n- Key invalidation level:"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanTelemetry)
                        Spacer(Modifier.size(6.dp))
                        Text("Insert Market Analysis Template")
                    }
                }

                FormSectionLabel("Content & Media", EmeraldBull)
                OutlinedTextField(title, { title = it }, label = { Text("Headline*") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(summary, { summary = it }, label = { Text("Summary*") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(body, { body = it }, label = { Text("Full Analysis / Article Content*") }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Featured Chart/Image URL or Pick") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick image", modifier = Modifier.size(18.dp))
                    }
                }
                OutlinedTextField(externalUrl, { externalUrl = it }, label = { Text("Optional External Reference URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published")
                    Spacer(Modifier.size(12.dp))
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: Article()).copy(
                            title = title,
                            summary = summary,
                            body = body,
                            category = category,
                            sourceName = sourceName,
                            pairTag = pairTag.ifBlank { null },
                            marketBias = marketBias.ifBlank { null },
                            imageUrl = imageUrl.ifBlank { null },
                            externalUrl = externalUrl.ifBlank { null },
                            published = published,
                            featured = featured
                        )
                    )
                },
                enabled = title.isNotBlank() && summary.isNotBlank() && body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22))
            ) { Text("Save & Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CalendarEventEditorDialog(
    initial: CalendarEvent?,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var country by remember { mutableStateOf(initial?.country ?: "United States") }
    var currency by remember { mutableStateOf(initial?.currency ?: "USD") }
    var impact by remember { mutableStateOf(initial?.impact ?: "HIGH") }
    var hoursFromNow by remember { mutableStateOf("2") }
    var prev by remember { mutableStateOf(initial?.previousValue ?: "") }
    var forecast by remember { mutableStateOf(initial?.forecastValue ?: "") }
    var actual by remember { mutableStateOf(initial?.actualValue ?: "") }
    var details by remember { mutableStateOf(initial?.details ?: "") }
    var sourceName by remember { mutableStateOf(initial?.sourceName ?: "Admin Desk") }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        title = { Text(if (initial == null) "Add Economic Event" else "Edit Event") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Event Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(country, { country = it }, label = { Text("Country*") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(currency, { currency = it }, label = { Text("Currency*") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                if (initial == null) {
                    OutlinedTextField(hoursFromNow, { hoursFromNow = it }, label = { Text("Hours from now (UTC schedule)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarImpact.entries.forEach { imp ->
                        FilterChip(
                            selected = impact == imp.name,
                            onClick = { impact = imp.name },
                            label = { Text(imp.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(prev, { prev = it }, label = { Text("Previous") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(forecast, { forecast = it }, label = { Text("Forecast") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(actual, { actual = it }, label = { Text("Actual") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(details, { details = it }, label = { Text("Event Details") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sourceName, { sourceName = it }, label = { Text("Source Attribution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val epoch = initial?.eventEpochMillis?.takeIf { it > 0L }
                        ?: (System.currentTimeMillis() + ((hoursFromNow.toLongOrNull() ?: 2L) * 3_600_000L))
                    onSave(
                        (initial ?: CalendarEvent()).copy(
                            title = title,
                            country = country,
                            currency = currency.uppercase(),
                            impact = impact,
                            eventEpochMillis = epoch,
                            previousValue = prev.ifBlank { null },
                            forecastValue = forecast.ifBlank { null },
                            actualValue = actual.ifBlank { null },
                            details = details.ifBlank { null },
                            sourceName = sourceName,
                            published = published
                        )
                    )
                },
                enabled = title.isNotBlank() && country.isNotBlank() && currency.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22))
            ) { Text("Save Event") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
