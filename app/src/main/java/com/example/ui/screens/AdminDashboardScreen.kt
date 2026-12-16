package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.FirestoreRepository
import com.example.data.model.AdminRecord
import com.example.data.model.AffiliateClick
import com.example.data.model.Article
import com.example.data.model.Broker
import com.example.data.model.CalendarEvent
import com.example.data.model.NewsCategory
import com.example.data.model.PropFirm
import com.example.data.model.SiteSettings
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

private enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    USERS("Users"),
    PROP_FIRMS("Prop Firms"),
    BROKERS("Brokers"),
    ARTICLES("News & Analysis"),
    CALENDAR("Calendar"),
    AFFILIATES("Affiliates"),
    WEBSITE("Website")
}

@Composable
fun AdminDashboardScreen(
    brokers: List<Broker>,
    propFirms: List<PropFirm>,
    articles: List<Article>,
    calendarEvents: List<CalendarEvent>,
    affiliateClicks: List<AffiliateClick>,
    users: List<UserProfile>,
    adminRecords: List<AdminRecord>,
    siteSettings: SiteSettings,
    onBack: () -> Unit,
    onSaveBroker: (Broker) -> Unit,
    onSetBrokerPublished: (String, Boolean) -> Unit,
    onDeleteBroker: (String) -> Unit,
    onSavePropFirm: (PropFirm) -> Unit,
    onSetPropFirmPublished: (String, Boolean) -> Unit,
    onDeletePropFirm: (String) -> Unit,
    onSaveArticle: (Article) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onSaveCalendarEvent: (CalendarEvent) -> Unit,
    onDeleteCalendarEvent: (String) -> Unit,
    onSaveSiteSettings: (SiteSettings) -> Unit,
    onSetAdminPermission: (uid: String, email: String, grant: Boolean) -> Unit,
    onAdminUpdateUser: (uid: String, displayName: String, timezone: String, currency: String) -> Unit,
    onDeleteUser: (uid: String) -> Unit
) {
    BackHandler { onBack() }

    var section by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var editingBroker by remember { mutableStateOf<Pair<Boolean, Broker?>>(false to null) }
    var editingFirm by remember { mutableStateOf<Pair<Boolean, PropFirm?>>(false to null) }
    var editingArticle by remember { mutableStateOf<Triple<Boolean, Article?, String>>(Triple(false, null, NewsCategory.FOREX_NEWS.firestoreKey)) }
    var editingEvent by remember { mutableStateOf<Pair<Boolean, CalendarEvent?>>(false to null) }

    var userQuery by remember { mutableStateOf("") }
    var userRoleFilter by remember { mutableStateOf("ALL") }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var confirmingDeleteUser by remember { mutableStateOf<UserProfile?>(null) }

    if (editingBroker.first) {
        BrokerEditorDialog(
            initial = editingBroker.second,
            onDismiss = { editingBroker = false to null },
            onSave = {
                onSaveBroker(it)
                editingBroker = false to null
            }
        )
    }

    if (editingFirm.first) {
        PropFirmEditorDialog(
            initial = editingFirm.second,
            onDismiss = { editingFirm = false to null },
            onSave = {
                onSavePropFirm(it)
                editingFirm = false to null
            }
        )
    }

    if (editingArticle.first) {
        ArticleEditorDialog(
            initial = editingArticle.second,
            defaultCategory = editingArticle.third,
            onDismiss = { editingArticle = Triple(false, null, NewsCategory.FOREX_NEWS.firestoreKey) },
            onSave = {
                onSaveArticle(it)
                editingArticle = Triple(false, null, NewsCategory.FOREX_NEWS.firestoreKey)
            }
        )
    }

    if (editingEvent.first) {
        CalendarEventEditorDialog(
            initial = editingEvent.second,
            onDismiss = { editingEvent = false to null },
            onSave = {
                onSaveCalendarEvent(it)
                editingEvent = false to null
            }
        )
    }

    editingUser?.let { target ->
        AdminEditUserDialog(
            user = target,
            onDismiss = { editingUser = null },
            onSave = { name, tz, currency ->
                onAdminUpdateUser(target.userId, name, tz, currency)
                editingUser = null
            }
        )
    }

    confirmingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmingDeleteUser = null },
            containerColor = TerminalSurface,
            title = { Text("Remove User Record?") },
            text = { Text("Remove ${target.displayName} (${target.email}) from the trader directory and revoke any admin privileges?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target.userId)
                        confirmingDeleteUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBear, contentColor = Color.White)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDeleteUser = null }) { Text("Cancel") }
            }
        )
    }

    val adminCount = remember(users, adminRecords) {
        users.count { u ->
            u.email.equals(FirestoreRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) ||
                adminRecords.any { it.uid == u.userId }
        }
    }

    val filteredUsers = remember(users, adminRecords, userQuery, userRoleFilter) {
        val q = userQuery.trim()
        users.filter { u ->
            val isAdm = u.email.equals(FirestoreRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) ||
                adminRecords.any { it.uid == u.userId }
            val roleOk = when (userRoleFilter) {
                "ADMIN" -> isAdm
                "MEMBER" -> !isAdm
                else -> true
            }
            val queryOk = q.isBlank() ||
                u.displayName.contains(q, ignoreCase = true) ||
                u.email.contains(q, ignoreCase = true) ||
                u.accountCurrency.contains(q, ignoreCase = true)
            roleOk && queryOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Executive Admin Header Bar
        Surface(color = TerminalSurface, border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.38f))) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(GoldAccent.copy(alpha = 0.12f), TerminalSurface)
                        )
                    )
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back from Admin Dashboard")
                            }
                            Column {
                                Text("Administrator Dashboard", style = MaterialTheme.typography.titleLarge, color = GoldAccent, fontWeight = FontWeight.Bold)
                                Text("Control users, prop firms, brokers, news & market analysis", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminSection.entries.forEach { s ->
                            FilterChip(
                                selected = section == s,
                                onClick = { section = s },
                                label = { Text(s.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldAccent.copy(alpha = 0.24f),
                                    selectedLabelColor = GoldAccent
                                ),
                                modifier = Modifier.testTag("admin_tab_${s.name}")
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                AdminSection.OVERVIEW -> {
                    item {
                        AdminOverviewHeroCard(
                            brokers = brokers,
                            propFirms = propFirms,
                            articles = articles,
                            calendarEvents = calendarEvents,
                            users = users,
                            adminCount = adminCount
                        )
                    }
                    item {
                        AdminQuickStudioGrid(
                            onNewPropFirm = { editingFirm = true to null },
                            onNewBroker = { editingBroker = true to null },
                            onNewAnalysis = { editingArticle = Triple(true, null, NewsCategory.ANALYSIS.firestoreKey) },
                            onNewNews = { editingArticle = Triple(true, null, NewsCategory.FOREX_NEWS.firestoreKey) },
                            onNewEvent = { editingEvent = true to null },
                            onOpenUsers = { section = AdminSection.USERS },
                            onOpenWebsite = { section = AdminSection.WEBSITE }
                        )
                    }
                }

                AdminSection.USERS -> {
                    item {
                        AdminUsersManagementHeader(
                            query = userQuery,
                            onQueryChange = { userQuery = it },
                            roleFilter = userRoleFilter,
                            onRoleFilterChange = { userRoleFilter = it },
                            totalUsers = users.size,
                            adminCount = adminCount
                        )
                    }
                    if (filteredUsers.isEmpty()) {
                        item { AdminUsersEmptyState() }
                    } else {
                        items(filteredUsers, key = { it.userId }) { u ->
                            AdminUserControlCard(
                                user = u,
                                adminRecords = adminRecords,
                                onSetAdminPermission = onSetAdminPermission,
                                onEditUser = { editingUser = it },
                                onDeleteUser = { confirmingDeleteUser = it }
                            )
                        }
                    }
                }

                AdminSection.PROP_FIRMS -> {
                    item {
                        Button(
                            onClick = { editingFirm = true to null },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF271700)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_prop_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Add New Prop Firm (Price, Rate & Rules)", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (propFirms.isEmpty()) {
                        item { EmptyStateCard(title = "No prop firms added", message = "Tap 'Add New Prop Firm' to configure price, trust rating, rules, and referral URL.") }
                    } else {
                        items(propFirms, key = { it.id }) { f ->
                            val priceTag = f.challengePrice?.let { "$it · " } ?: ""
                            val rateTag = f.rating?.let { "★ $it · " } ?: ""
                            AdminListingCard(
                                title = f.name,
                                subtitle = "$priceTag$rateTag${f.profitSplit} Split · ${f.accountSizes} · ${f.clickCount} clicks",
                                urlPreview = f.affiliateUrl,
                                badgeLabel = f.challengeTypes,
                                published = f.published,
                                featured = f.featured,
                                onTogglePublish = { onSetPropFirmPublished(f.id, !f.published) },
                                onEdit = { editingFirm = true to f },
                                onDelete = { onDeletePropFirm(f.id) }
                            )
                        }
                    }
                }

                AdminSection.BROKERS -> {
                    item {
                        Button(
                            onClick = { editingBroker = true to null },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_broker_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Add New Forex Broker", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (brokers.isEmpty()) {
                        item { EmptyStateCard(title = "No brokers added", message = "Tap 'Add New Broker' to add spreads, deposit, rating, and your referral link.") }
                    } else {
                        items(brokers, key = { it.id }) { b ->
                            val spreadTag = b.spreadsFrom?.let { "$it · " } ?: ""
                            val rateTag = b.rating?.let { "★ $it · " } ?: ""
                            AdminListingCard(
                                title = b.name,
                                subtitle = "$rateTag$spreadTag${b.regulation} · ${b.clickCount} clicks",
                                urlPreview = b.affiliateUrl,
                                badgeLabel = b.minDeposit?.let { "Min $it" },
                                published = b.published,
                                featured = b.featured,
                                onTogglePublish = { onSetBrokerPublished(b.id, !b.published) },
                                onEdit = { editingBroker = true to b },
                                onDelete = { onDeleteBroker(b.id) }
                            )
                        }
                    }
                }

                AdminSection.ARTICLES -> {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { editingArticle = Triple(true, null, NewsCategory.ANALYSIS.firestoreKey) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = Color(0xFF082F49)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("admin_add_analysis_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Market Analysis", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { editingArticle = Triple(true, null, NewsCategory.FOREX_NEWS.firestoreKey) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("admin_add_article_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Publish News", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (articles.isEmpty()) {
                        item { EmptyStateCard(title = "No custom articles published", message = "Publish forex news, market analysis setups, central bank breakdowns, or trading guides.") }
                    } else {
                        items(articles, key = { it.id }) { a ->
                            val tagInfo = listOfNotNull(a.pairTag, a.marketBias).joinToString(" · ").ifBlank { null }
                            AdminListingCard(
                                title = a.title,
                                subtitle = "${NewsCategory.fromKey(a.category).label} · ${a.sourceName}",
                                urlPreview = a.summary,
                                badgeLabel = tagInfo,
                                published = a.published,
                                featured = a.featured,
                                onTogglePublish = { onSaveArticle(a.copy(published = !a.published)) },
                                onEdit = { editingArticle = Triple(true, a, a.category) },
                                onDelete = { onDeleteArticle(a.id) }
                            )
                        }
                    }
                }

                AdminSection.CALENDAR -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                            border = BorderStroke(1.dp, GridOutline),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Economic Calendar Data Source", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "HYBRID" to "Hybrid (Feed + Admin)",
                                        "FOREX_FACTORY_FEED" to "External Feed Only",
                                        "ADMIN_ONLY" to "Admin Manual Only"
                                    ).forEach { (mode, label) ->
                                        FilterChip(
                                            selected = siteSettings.calendarSourceMode == mode,
                                            onClick = { onSaveSiteSettings(siteSettings.copy(calendarSourceMode = mode)) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Button(
                                    onClick = { editingEvent = true to null },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text("Add Manual Calendar Event", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    items(calendarEvents, key = { it.id }) { ev ->
                        AdminListingCard(
                            title = "${ev.currency} · ${ev.title}",
                            subtitle = "${ev.country} · ${ev.impact} · Forecast: ${ev.forecastValue ?: "--"}",
                            urlPreview = ev.details ?: "",
                            badgeLabel = ev.impact,
                            published = ev.published,
                            featured = false,
                            onTogglePublish = { onSaveCalendarEvent(ev.copy(published = !ev.published)) },
                            onEdit = { editingEvent = true to ev },
                            onDelete = { onDeleteCalendarEvent(ev.id) }
                        )
                    }
                }

                AdminSection.AFFILIATES -> {
                    item {
                        val totalPartnerClicks = brokers.sumOf { it.clickCount } + propFirms.sumOf { it.clickCount }
                        val topPartners = (brokers.map { Triple("BROKER", it.name, it.clickCount) } +
                            propFirms.map { Triple("PROP FIRM", it.name, it.clickCount) })
                            .sortedByDescending { it.third }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                            border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Affiliate Performance Overview", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatBox("Total Clicks", "$totalPartnerClicks", EmeraldBull)
                                    StatBox("Active Brokers", "${brokers.count { it.published }}", CyanTelemetry)
                                    StatBox("Active Prop Firms", "${propFirms.count { it.published }}", GoldAccent)
                                }
                                if (topPartners.isNotEmpty()) {
                                    Text("Most-Clicked Partners", style = MaterialTheme.typography.titleSmall, color = GoldAccent)
                                    topPartners.take(5).forEach { (type, name, clicks) ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("[$type] $name", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text("$clicks clicks", style = TabularPriceStyle, color = EmeraldBull)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("All Configured Referral URLs", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }

                    items(brokers, key = { "aff_b_${it.id}" }) { b ->
                        ReferralAuditRow("BROKER", b.name, b.affiliateUrl, b.clickCount)
                    }
                    items(propFirms, key = { "aff_p_${it.id}" }) { f ->
                        ReferralAuditRow("PROP FIRM", f.name, f.affiliateUrl, f.clickCount)
                    }

                    if (affiliateClicks.isNotEmpty()) {
                        item {
                            Text("Recent Referral Click Log", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                        items(affiliateClicks.take(15), key = { it.id }) { clk ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TerminalSurfaceElevated),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${clk.partnerName} (${clk.partnerType})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(clk.referralUrl, style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                AdminSection.WEBSITE -> {
                    item {
                        WebsiteSettingsEditorCard(
                            siteSettings = siteSettings,
                            onSave = onSaveSiteSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminListingCard(
    title: String,
    subtitle: String,
    urlPreview: String,
    badgeLabel: String? = null,
    published: Boolean,
    featured: Boolean,
    onTogglePublish: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, if (published) GridOutline else CrimsonBear.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (featured) {
                            Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                                Text("FEATURED", style = MaterialTheme.typography.labelSmall, color = GoldAccent, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                            }
                        }
                        if (!published) {
                            Surface(color = CrimsonBear.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                                Text("DRAFT", style = MaterialTheme.typography.labelSmall, color = CrimsonBear, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                            }
                        }
                    }
                    if (!badgeLabel.isNullOrBlank()) {
                        Text(badgeLabel, style = MaterialTheme.typography.labelSmall, color = GoldAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyanTelemetry, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    IconButton(onClick = onTogglePublish) {
                        Icon(
                            imageVector = if (published) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (published) "Unpublish" else "Publish",
                            tint = if (published) EmeraldBull else GoldAccent
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = CyanTelemetry)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonBear)
                    }
                }
            }
            if (urlPreview.isNotBlank()) {
                Text(urlPreview, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ReferralAuditRow(type: String, name: String, url: String, clicks: Long) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GridOutline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("[$type] $name", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(url.ifBlank { "No referral URL set" }, style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("$clicks clicks", style = TabularPriceStyle, color = EmeraldBull, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize), color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WebsiteSettingsEditorCard(
    siteSettings: SiteSettings,
    onSave: (SiteSettings) -> Unit
) {
    var siteName by remember(siteSettings.siteName) { mutableStateOf(siteSettings.siteName) }
    var headline by remember(siteSettings.heroHeadline) { mutableStateOf(siteSettings.heroHeadline) }
    var subtitle by remember(siteSettings.heroSubtitle) { mutableStateOf(siteSettings.heroSubtitle) }
    var banner by remember(siteSettings.marketStatusBanner) { mutableStateOf(siteSettings.marketStatusBanner ?: "") }
    var disclaimer by remember(siteSettings.disclaimerText) { mutableStateOf(siteSettings.disclaimerText ?: "") }
    var contact by remember(siteSettings.contactEmail) { mutableStateOf(siteSettings.contactEmail ?: "") }
    var showHero by remember(siteSettings.showHeroSection) { mutableStateOf(siteSettings.showHeroSection) }
    var showTicker by remember(siteSettings.showMarketTicker) { mutableStateOf(siteSettings.showMarketTicker) }
    var showNews by remember(siteSettings.showNewsSection) { mutableStateOf(siteSettings.showNewsSection) }
    var showCalendar by remember(siteSettings.showCalendarSection) { mutableStateOf(siteSettings.showCalendarSection) }
    var showPartners by remember(siteSettings.showFeaturedPartners) { mutableStateOf(siteSettings.showFeaturedPartners) }
    var newsMode by remember(siteSettings.newsSourceMode) { mutableStateOf(siteSettings.newsSourceMode) }

    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GridOutline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Manage Website Sections & Branding", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(siteName, { siteName = it }, label = { Text("Brand Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(headline, { headline = it }, label = { Text("Homepage Hero Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subtitle, { subtitle = it }, label = { Text("Homepage Hero Subtitle") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(banner, { banner = it }, label = { Text("Market Status Banner Badge (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(disclaimer, { disclaimer = it }, label = { Text("Risk Disclaimer") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(contact, { contact = it }, label = { Text("Support / Contact Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            ToggleRow("Show Hero Banner", showHero) { showHero = it }
            ToggleRow("Show Market Status Ticker", showTicker) { showTicker = it }
            ToggleRow("Show Economic Calendar Highlights", showCalendar) { showCalendar = it }
            ToggleRow("Show Latest News Highlights", showNews) { showNews = it }
            ToggleRow("Show Featured Brokers & Prop Firms", showPartners) { showPartners = it }

            Text("News Source Mode", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("HYBRID" to "Hybrid (RSS + Admin)", "RSS_FEEDS" to "External RSS Only", "ADMIN_ONLY" to "Admin Only").forEach { (m, l) ->
                    FilterChip(selected = newsMode == m, onClick = { newsMode = m }, label = { Text(l) })
                }
            }

            Button(
                onClick = {
                    onSave(
                        siteSettings.copy(
                            siteName = siteName,
                            heroHeadline = headline,
                            heroSubtitle = subtitle,
                            marketStatusBanner = banner.ifBlank { null },
                            disclaimerText = disclaimer.ifBlank { null },
                            contactEmail = contact.ifBlank { null },
                            showHeroSection = showHero,
                            showMarketTicker = showTicker,
                            showNewsSection = showNews,
                            showCalendarSection = showCalendar,
                            showFeaturedPartners = showPartners,
                            newsSourceMode = newsMode
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Website Configuration", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
