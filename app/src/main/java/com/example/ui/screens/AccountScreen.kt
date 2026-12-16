package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ProviderApiConfig
import com.example.data.model.SavedArticle
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun AccountScreen(
    userProfile: UserProfile?,
    isAdmin: Boolean,
    watchlist: List<WatchlistItem>,
    savedArticles: List<SavedArticle>,
    providerConfig: ProviderApiConfig,
    onUpdateProfile: (displayName: String, timezone: String, currency: String) -> Unit,
    onSaveProviderConfig: (ProviderApiConfig) -> Unit,
    onOpenChart: (String) -> Unit,
    onOpenNews: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val authUser = Firebase.auth.currentUser
    var displayName by remember(userProfile?.displayName, authUser?.displayName) {
        mutableStateOf(userProfile?.displayName ?: authUser?.displayName ?: "Trader")
    }
    var timezone by remember(userProfile?.preferredTimezone, providerConfig.preferredTimezoneId) {
        mutableStateOf(userProfile?.preferredTimezone ?: providerConfig.preferredTimezoneId)
    }
    var accountCurrency by remember(userProfile?.accountCurrency) {
        mutableStateOf(userProfile?.accountCurrency ?: "USD")
    }

    var twelveDataKey by remember(providerConfig.twelveDataApiKey) { mutableStateOf(providerConfig.twelveDataApiKey) }
    var finnhubKey by remember(providerConfig.finnhubApiKey) { mutableStateOf(providerConfig.finnhubApiKey) }
    var alphaVantageKey by remember(providerConfig.alphaVantageApiKey) { mutableStateOf(providerConfig.alphaVantageApiKey) }
    var newsApiKey by remember(providerConfig.newsApiKey) { mutableStateOf(providerConfig.newsApiKey) }
    var showKeys by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Trader Account & Settings",
                subtitle = "Personal dashboard, saved intelligence, and data provider keys"
            )
        }

        // User Profile Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                border = BorderStroke(1.dp, if (isAdmin) GoldAccent.copy(alpha = 0.55f) else GridOutline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val photo = userProfile?.photoUrl ?: authUser?.photoUrl?.toString()
                        if (!photo.isNullOrBlank()) {
                            AsyncImage(
                                model = photo,
                                contentDescription = "User profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(color = EmeraldBull.copy(alpha = 0.16f), shape = CircleShape, modifier = Modifier.size(54.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = EmeraldBull)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val resolvedEmail = userProfile?.email?.takeIf { it.isNotBlank() }
                                ?: authUser?.email?.takeIf { it.isNotBlank() }
                                ?: authUser?.providerData?.firstOrNull { !it.email.isNullOrBlank() }?.email
                                ?: ""
                            Text(userProfile?.displayName ?: authUser?.displayName ?: "Trader", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(resolvedEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                color = if (isAdmin) GoldAccent.copy(alpha = 0.18f) else CyanTelemetry.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isAdmin) "ADMINISTRATOR" else "TRADER MEMBER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) GoldAccent else CyanTelemetry,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF271700)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_admin_dashboard_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Open Administrator Dashboard", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = TerminalSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Admin Dashboard is restricted to authorized administrators. Sign in with the owner Google account or request admin access from the Users & Permissions panel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = timezone,
                            onValueChange = { timezone = it },
                            label = { Text("Timezone (e.g. UTC, America/New_York)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = accountCurrency,
                            onValueChange = { accountCurrency = it },
                            label = { Text("Currency") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    Button(
                        onClick = {
                            onUpdateProfile(displayName, timezone, accountCurrency)
                            onSaveProviderConfig(providerConfig.copy(preferredTimezoneId = timezone.ifBlank { "System" }))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile Preferences", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Personalized Dashboard: Watchlist & Saved Articles
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                border = BorderStroke(1.dp, GridOutline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldAccent)
                        Text("Personal Watchlist (${watchlist.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (watchlist.isEmpty()) {
                        Text("Tap the star icon on any currency pair or commodity to pin it here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        watchlist.forEach { w ->
                            Surface(
                                color = TerminalSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChart(w.symbol) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(w.symbol, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Open Chart", style = MaterialTheme.typography.labelMedium, color = EmeraldBull)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = CyanTelemetry)
                        Text("Saved Articles (${savedArticles.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (savedArticles.isEmpty()) {
                        Text("Bookmark news or analysis articles to build your reading library.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        savedArticles.forEach { art ->
                            Surface(
                                color = TerminalSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenNews)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(art.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${art.source} · ${art.publishedAtText ?: ""}", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Secure API Keys Configuration (Stored On-Device in DataStore)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                border = BorderStroke(1.dp, GridOutline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = CyanTelemetry)
                            Text("Data Provider API Keys", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { showKeys = !showKeys }) {
                            Icon(
                                imageVector = if (showKeys) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKeys) "Hide API keys" else "Show API keys"
                            )
                        }
                    }
                    Text(
                        text = "Keys are stored securely on-device via DataStore and never published to Firestore or source code. Leave blank to use free public ExchangeRate-API, ECB, Binance, FairEconomy & institutional RSS feeds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ApiKeyField("Twelve Data API Key (FX, Gold, Oil, Indices & Intraday Charts)", twelveDataKey, showKeys) { twelveDataKey = it }
                    ApiKeyField("Finnhub API Key (Forex News & Quotes)", finnhubKey, showKeys) { finnhubKey = it }
                    ApiKeyField("Alpha Vantage API Key (Optional Macro)", alphaVantageKey, showKeys) { alphaVantageKey = it }
                    ApiKeyField("NewsAPI Key (Optional Global Headlines)", newsApiKey, showKeys) { newsApiKey = it }

                    Button(
                        onClick = {
                            onSaveProviderConfig(
                                ProviderApiConfig(
                                    twelveDataApiKey = twelveDataKey,
                                    finnhubApiKey = finnhubKey,
                                    alphaVantageApiKey = alphaVantageKey,
                                    newsApiKey = newsApiKey,
                                    preferredTimezoneId = timezone.ifBlank { "System" }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = Color(0xFF082F49)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Provider Keys & Refresh Feeds", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonBear.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonBear)
                Spacer(Modifier.size(8.dp))
                Text("Sign Out", color = CrimsonBear, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ApiKeyField(
    label: String,
    value: String,
    revealed: Boolean,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (revealed) VisualTransformation.None else PasswordVisualTransformation(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanTelemetry,
            unfocusedBorderColor = GridOutline,
            focusedContainerColor = TerminalSurfaceElevated,
            unfocusedContainerColor = TerminalSurfaceElevated
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
