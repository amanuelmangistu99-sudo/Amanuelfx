package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.FirestoreRepository
import com.example.data.model.AdminRecord
import com.example.data.model.Article
import com.example.data.model.Broker
import com.example.data.model.CalendarEvent
import com.example.data.model.PropFirm
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

@Composable
internal fun AdminOverviewHeroCard(
    brokers: List<Broker>,
    propFirms: List<PropFirm>,
    articles: List<Article>,
    calendarEvents: List<CalendarEvent>,
    users: List<UserProfile>,
    adminCount: Int
) {
    val totalClicks = brokers.sumOf { it.clickCount } + propFirms.sumOf { it.clickCount }
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            GoldAccent.copy(alpha = 0.14f),
                            TerminalSurface,
                            EmeraldBull.copy(alpha = 0.10f)
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Command Center", style = MaterialTheme.typography.titleLarge, color = GoldAccent, fontWeight = FontWeight.Bold)
                        Text("Full control over users, prop firms, brokers, analysis & macro data", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        color = GoldAccent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "LIVE ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniTile("Users", "${users.size}", "$adminCount admins", CyanTelemetry, Modifier.weight(1f))
                    KpiMiniTile("Prop Firms", "${propFirms.size}", "${propFirms.count { it.published }} live", GoldAccent, Modifier.weight(1f))
                    KpiMiniTile("Brokers", "${brokers.size}", "${brokers.count { it.published }} live", EmeraldBull, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniTile("News & Analysis", "${articles.size}", "${articles.count { it.category == "ANALYSIS" }} setups", CyanTelemetry, Modifier.weight(1f))
                    KpiMiniTile("Calendar", "${calendarEvents.size}", "${calendarEvents.count { it.published }} live", GoldAccent, Modifier.weight(1f))
                    KpiMiniTile("Clicks", "$totalClicks", "Tracked refs", EmeraldBull, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KpiMiniTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TerminalSurfaceElevated.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize), color = accent, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun AdminQuickStudioGrid(
    onNewPropFirm: () -> Unit,
    onNewBroker: () -> Unit,
    onNewAnalysis: () -> Unit,
    onNewNews: () -> Unit,
    onNewEvent: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Quick Create & Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = "Post Market Analysis",
                subtitle = "Pair, bias & chart view",
                accent = CyanTelemetry,
                onClick = onNewAnalysis,
                modifier = Modifier.weight(1f).testTag("quick_add_analysis")
            )
            QuickActionTile(
                icon = Icons.Rounded.EmojiEvents,
                title = "Add Prop Firm",
                subtitle = "Price, rate & rules",
                accent = GoldAccent,
                onClick = onNewPropFirm,
                modifier = Modifier.weight(1f).testTag("quick_add_prop")
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
                icon = Icons.Rounded.AccountBalance,
                title = "Add Forex Broker",
                subtitle = "Spreads, deposit & ref",
                accent = EmeraldBull,
                onClick = onNewBroker,
                modifier = Modifier.weight(1f).testTag("quick_add_broker")
            )
            QuickActionTile(
                icon = Icons.Rounded.Newspaper,
                title = "Publish Forex News",
                subtitle = "Macro & Fed updates",
                accent = EmeraldBull,
                onClick = onNewNews,
                modifier = Modifier.weight(1f).testTag("quick_add_news")
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
                icon = Icons.Rounded.CalendarMonth,
                title = "Add Macro Event",
                subtitle = "CPI, NFP, FOMC data",
                accent = GoldAccent,
                onClick = onNewEvent,
                modifier = Modifier.weight(1f).testTag("quick_add_event")
            )
            QuickActionTile(
                icon = Icons.Rounded.People,
                title = "Control Users",
                subtitle = "Roles, prefs & access",
                accent = CyanTelemetry,
                onClick = onOpenUsers,
                modifier = Modifier.weight(1f).testTag("quick_open_users")
            )
        }
        QuickActionTile(
            icon = Icons.Rounded.Settings,
            title = "Site Branding, Hero Banner & Data Feed Modes",
            subtitle = "Customize headlines, visibility toggles, RSS & calendar sources",
            accent = GoldAccent,
            onClick = onOpenWebsite,
            modifier = Modifier.fillMaxWidth().testTag("quick_open_website")
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun AdminUsersManagementHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    roleFilter: String,
    onRoleFilterChange: (String) -> Unit,
    totalUsers: Int,
    adminCount: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = TerminalSurface),
            border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("User Directory & Access Control", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("$totalUsers registered accounts · $adminCount administrators", style = MaterialTheme.typography.bodySmall, color = CyanTelemetry)
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = GoldAccent)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search trader name, email, or currency...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search users") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanTelemetry,
                unfocusedBorderColor = GridOutline,
                focusedContainerColor = TerminalSurface,
                unfocusedContainerColor = TerminalSurface
            ),
            modifier = Modifier.fillMaxWidth().testTag("admin_user_search")
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All Users", "ADMIN" to "Admins Only", "MEMBER" to "Traders").forEach { (key, label) ->
                FilterChip(
                    selected = roleFilter == key,
                    onClick = { onRoleFilterChange(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                        selectedLabelColor = CyanTelemetry
                    )
                )
            }
        }
    }
}

@Composable
internal fun AdminUserControlCard(
    user: UserProfile,
    adminRecords: List<AdminRecord>,
    onSetAdminPermission: (uid: String, email: String, grant: Boolean) -> Unit,
    onEditUser: (UserProfile) -> Unit,
    onDeleteUser: (UserProfile) -> Unit
) {
    val isBootstrap = user.email.equals(FirestoreRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    val hasAdminDoc = adminRecords.any { it.uid == user.userId } || isBootstrap

    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, if (hasAdminDoc) GoldAccent.copy(alpha = 0.45f) else GridOutline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = (if (hasAdminDoc) GoldAccent else CyanTelemetry).copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, (if (hasAdminDoc) GoldAccent else CyanTelemetry).copy(alpha = 0.45f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = user.displayName.take(2).uppercase().ifBlank { "TR" },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (hasAdminDoc) GoldAccent else CyanTelemetry,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Surface(
                            color = (if (hasAdminDoc) GoldAccent else CyanTelemetry).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = if (isBootstrap) "OWNER" else if (hasAdminDoc) "ADMIN" else "MEMBER",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasAdminDoc) GoldAccent else CyanTelemetry,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(user.email.ifBlank { "Google Account" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "Timezone: ${user.preferredTimezone} · Base: ${user.accountCurrency}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Admin Access", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!isBootstrap) {
                        Switch(
                            checked = hasAdminDoc,
                            onCheckedChange = { grant -> onSetAdminPermission(user.userId, user.email, grant) }
                        )
                    } else {
                        Text("Locked (Owner)", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                    }
                }
                Row {
                    IconButton(onClick = { onEditUser(user) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit user details", tint = CyanTelemetry)
                    }
                    if (!isBootstrap) {
                        IconButton(onClick = { onDeleteUser(user) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove user profile", tint = CrimsonBear)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminEditUserDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (displayName: String, timezone: String, currency: String) -> Unit
) {
    var displayName by remember { mutableStateOf(user.displayName) }
    var timezone by remember { mutableStateOf(user.preferredTimezone) }
    var currency by remember { mutableStateOf(user.accountCurrency) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        title = { Text("Manage Trader Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = CyanTelemetry)
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Display Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(timezone, { timezone = it }, label = { Text("Preferred Timezone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(currency, { currency = it }, label = { Text("Account Currency (e.g. USD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, timezone, currency) },
                enabled = displayName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22))
            ) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun AdminUsersEmptyState() {
    EmptyStateCard(
        icon = Icons.Rounded.People,
        title = "No matching users",
        message = "Adjust your search filter or wait for traders to sign in with Google."
    )
}
