package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.local.ProviderSettingsStore
import com.example.data.model.UiState
import com.example.data.network.MarketDataService
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAnalystScreen
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.MarketsHomeScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PartnersScreen
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.XsychofxTheme
import com.example.ui.viewmodel.TerminalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI, ViewModel, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            XsychofxTheme {
                AppContent()
            }
        }
    }
}

private enum class TerminalTab(
    val routeKey: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MARKETS("markets", "Markets", Icons.AutoMirrored.Rounded.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    CHARTS("charts", "Charts", Icons.Rounded.CandlestickChart, Icons.Outlined.CandlestickChart),
    CALENDAR("calendar", "Calendar", Icons.AutoMirrored.Rounded.EventNote, Icons.AutoMirrored.Outlined.EventNote),
    NEWS("news", "News", Icons.Rounded.Newspaper, Icons.Outlined.Newspaper),
    PARTNERS("partners", "Partners", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
    AI_ANALYST("ai", "AI Analyst", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TOOLS("tools", "Tools", Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    ACCOUNT("account", "Account", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: TerminalViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        TerminalViewModel(
                            firestoreRepo = FirestoreRepository(db),
                            marketService = MarketDataService(),
                            settingsStore = ProviderSettingsStore(app.applicationContext),
                            currentUserId = uid
                        )
                    }
                }
            )
            XsychofxTerminalShell(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XsychofxTerminalShell(viewModel: TerminalViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(TerminalTab.MARKETS) }
    var showAdminDashboard by remember { mutableStateOf(false) }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val siteSettings by viewModel.siteSettings.collectAsStateWithLifecycle()
    val providerConfig by viewModel.providerConfig.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()

    val instruments by viewModel.instruments.collectAsStateWithLifecycle()
    val marketLoading by viewModel.marketLoading.collectAsStateWithLifecycle()
    val marketStatus by viewModel.marketStatusMessage.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val selectedChartSymbol by viewModel.selectedChartSymbol.collectAsStateWithLifecycle()
    val selectedTimeframe by viewModel.selectedTimeframe.collectAsStateWithLifecycle()
    val indicators by viewModel.indicators.collectAsStateWithLifecycle()
    val chartVisualConfig by viewModel.chartVisualConfig.collectAsStateWithLifecycle()
    val allowSimulated by viewModel.allowSimulatedChart.collectAsStateWithLifecycle()
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()

    val calendarEvents by viewModel.mergedCalendarEvents.collectAsStateWithLifecycle()
    val calendarMeta by viewModel.calendarMeta.collectAsStateWithLifecycle()
    val calendarError by viewModel.calendarError.collectAsStateWithLifecycle()
    val calendarLoading by viewModel.calendarLoading.collectAsStateWithLifecycle()

    val newsItems by viewModel.mergedNews.collectAsStateWithLifecycle()
    val newsMeta by viewModel.newsMeta.collectAsStateWithLifecycle()
    val newsError by viewModel.newsError.collectAsStateWithLifecycle()
    val newsLoading by viewModel.newsLoading.collectAsStateWithLifecycle()

    val brokersState by viewModel.publishedBrokers.collectAsStateWithLifecycle()
    val propFirmsState by viewModel.publishedPropFirms.collectAsStateWithLifecycle()

    val adminBrokers by viewModel.adminBrokers.collectAsStateWithLifecycle()
    val adminPropFirms by viewModel.adminPropFirms.collectAsStateWithLifecycle()
    val adminArticles by viewModel.adminArticles.collectAsStateWithLifecycle()
    val adminEvents by viewModel.adminCalendarEvents.collectAsStateWithLifecycle()
    val adminClicks by viewModel.adminAffiliateClicks.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminRecords by viewModel.adminRecords.collectAsStateWithLifecycle()

    val aiBriefState by viewModel.aiBriefState.collectAsStateWithLifecycle()
    val aiChatMessages by viewModel.aiChatMessages.collectAsStateWithLifecycle()
    val aiChatLoading by viewModel.aiChatLoading.collectAsStateWithLifecycle()
    val aiChatError by viewModel.aiChatError.collectAsStateWithLifecycle()

    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            viewModel.clearActionMessage()
        }
    }

    val featuredBrokers = remember(brokersState) {
        (brokersState as? UiState.Success)?.data?.filter { it.featured }?.ifEmpty {
            (brokersState as? UiState.Success)?.data.orEmpty()
        }.orEmpty()
    }
    val featuredPropFirms = remember(propFirmsState) {
        (propFirmsState as? UiState.Success)?.data?.filter { it.featured }?.ifEmpty {
            (propFirmsState as? UiState.Success)?.data.orEmpty()
        }.orEmpty()
    }

    val navigateToRoute: (String) -> Unit = { route ->
        showAdminDashboard = false
        activeTab = TerminalTab.entries.firstOrNull { it.routeKey == route } ?: TerminalTab.MARKETS
    }

    BackHandler(enabled = !showAdminDashboard && activeTab != TerminalTab.MARKETS) {
        activeTab = TerminalTab.MARKETS
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBackground)) {
        val isWideScreen = maxWidth >= 680.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!showAdminDashboard) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = siteSettings.siteName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = EmeraldBull.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "FX",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldBull,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            Surface(
                                color = if (activeTab == TerminalTab.AI_ANALYST) CyanTelemetry.copy(alpha = 0.24f) else CyanTelemetry.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .padding(end = 6.dp)
                                    .clickable { activeTab = TerminalTab.AI_ANALYST }
                                    .testTag("topbar_ai_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Market Analyst", tint = CyanTelemetry, modifier = Modifier.size(16.dp))
                                    Text("AI", style = MaterialTheme.typography.labelLarge, color = CyanTelemetry)
                                }
                            }
                            if (isAdmin) {
                                Surface(
                                    color = GoldAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .padding(end = 8.dp)
                                        .clickable { showAdminDashboard = true }
                                        .testTag("topbar_admin_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = GoldAccent, modifier = Modifier.size(18.dp))
                                        Text("Admin", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = TerminalSurface)
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && !showAdminDashboard) {
                    NavigationBar(
                        containerColor = TerminalSurface,
                        tonalElevation = 0.dp
                    ) {
                        val mobileTabs = listOf(
                            TerminalTab.MARKETS,
                            TerminalTab.CHARTS,
                            TerminalTab.CALENDAR,
                            TerminalTab.NEWS,
                            TerminalTab.PARTNERS,
                            TerminalTab.TOOLS,
                            TerminalTab.ACCOUNT
                        )
                        // Show primary 5 in bottom bar? Wait: M3 NavigationBar supports 3-5 items cleanly without crowding labels!
                        // Let's check: 5 clean items or 6? With 5 items in bottom bar, labels never wrap!
                        // Wait: where do Tools & Account live if 5? Or we can show 5 tabs in bottom bar + top-bar quick icons for Tools & Account, OR compact 5 tabs!
                        // Even better: 5 primary tabs (Markets, Charts, Calendar, News, Partners) + TopBar quick buttons for Calculators & Account on mobile, and all 7 in NavigationRail on wide screens!
                        // Let's verify: having 5 crisp NavigationBar items + TopAppBar Calculators & Account buttons guarantees 48dp touch targets and zero squished labels on phones!
                        listOf(
                            TerminalTab.MARKETS,
                            TerminalTab.CHARTS,
                            TerminalTab.CALENDAR,
                            TerminalTab.NEWS,
                            TerminalTab.PARTNERS
                        ).forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBull,
                                    selectedTextColor = EmeraldBull,
                                    indicatorColor = EmeraldBull.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_${tab.routeKey}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen && !showAdminDashboard) {
                    NavigationRail(
                        containerColor = TerminalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.size(8.dp))
                        TerminalTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldBull,
                                    selectedTextColor = EmeraldBull,
                                    indicatorColor = EmeraldBull.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("rail_${tab.routeKey}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Mobile quick-access strip for Calculators & Account when using 5-item NavigationBar
                    if (!isWideScreen && !showAdminDashboard) {
                        Surface(
                            color = TerminalSurface,
                            border = BorderStroke(1.dp, GridOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (activeTab == TerminalTab.TOOLS) EmeraldBull.copy(alpha = 0.16f) else ObsidianBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (activeTab == TerminalTab.TOOLS) EmeraldBull.copy(alpha = 0.5f) else GridOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTab = TerminalTab.TOOLS }
                                        .testTag("nav_tools")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = EmeraldBull, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Calculators", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    color = if (activeTab == TerminalTab.ACCOUNT) EmeraldBull.copy(alpha = 0.16f) else ObsidianBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (activeTab == TerminalTab.ACCOUNT) EmeraldBull.copy(alpha = 0.5f) else GridOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTab = TerminalTab.ACCOUNT }
                                        .testTag("nav_account")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Account & Keys", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1100.dp)
                            .align(Alignment.CenterHorizontally)
                    ) {
                        if (showAdminDashboard && isAdmin) {
                            AdminDashboardScreen(
                                brokers = adminBrokers,
                                propFirms = adminPropFirms,
                                articles = adminArticles,
                                calendarEvents = adminEvents,
                                affiliateClicks = adminClicks,
                                users = adminUsers,
                                adminRecords = adminRecords,
                                siteSettings = siteSettings,
                                onBack = { showAdminDashboard = false },
                                onSaveBroker = viewModel::saveBroker,
                                onSetBrokerPublished = viewModel::setBrokerPublished,
                                onDeleteBroker = viewModel::deleteBroker,
                                onSavePropFirm = viewModel::savePropFirm,
                                onSetPropFirmPublished = viewModel::setPropFirmPublished,
                                onDeletePropFirm = viewModel::deletePropFirm,
                                onSaveArticle = viewModel::saveArticle,
                                onDeleteArticle = viewModel::deleteArticle,
                                onSaveCalendarEvent = viewModel::saveCalendarEvent,
                                onDeleteCalendarEvent = viewModel::deleteCalendarEvent,
                                onSaveSiteSettings = viewModel::saveSiteSettings,
                                onSetAdminPermission = viewModel::setAdminPermission,
                                onAdminUpdateUser = viewModel::adminUpdateUserPreferences,
                                onDeleteUser = viewModel::deleteUserProfile
                            )
                        } else {
                            when (activeTab) {
                                TerminalTab.MARKETS -> MarketsHomeScreen(
                                    siteSettings = siteSettings,
                                    instruments = instruments,
                                    watchlist = watchlist,
                                    marketLoading = marketLoading,
                                    marketStatusMessage = marketStatus,
                                    selectedCategory = selectedCategory,
                                    searchQuery = searchQuery,
                                    upcomingEvents = calendarEvents,
                                    latestNews = newsItems,
                                    featuredBrokers = featuredBrokers,
                                    featuredPropFirms = featuredPropFirms,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onCategorySelected = viewModel::setCategoryFilter,
                                    onRefreshMarkets = viewModel::refreshQuotes,
                                    onOpenChart = { sym ->
                                        viewModel.selectChartInstrument(sym)
                                        activeTab = TerminalTab.CHARTS
                                    },
                                    onToggleWatchlist = viewModel::toggleWatchlist,
                                    onNavigateTab = navigateToRoute
                                )

                                TerminalTab.CHARTS -> ChartsScreen(
                                    instruments = instruments,
                                    selectedSymbol = selectedChartSymbol,
                                    selectedTimeframe = selectedTimeframe,
                                    indicators = indicators,
                                    visualConfig = chartVisualConfig,
                                    allowSimulated = allowSimulated,
                                    chartState = chartState,
                                    onSelectSymbol = viewModel::selectChartInstrument,
                                    onSelectTimeframe = viewModel::selectTimeframe,
                                    onUpdateIndicators = viewModel::updateIndicators,
                                    onUpdateVisualConfig = viewModel::updateChartVisualConfig,
                                    onToggleSimulated = viewModel::setAllowSimulatedChart,
                                    onRefreshChart = viewModel::loadChartCandles,
                                    onOpenSettings = { activeTab = TerminalTab.ACCOUNT },
                                    onAnalyzeWithAi = {
                                        viewModel.generateAiInstrumentBrief(selectedChartSymbol)
                                        activeTab = TerminalTab.AI_ANALYST
                                    }
                                )

                                TerminalTab.CALENDAR -> CalendarScreen(
                                    events = calendarEvents,
                                    calendarMeta = calendarMeta,
                                    calendarError = calendarError,
                                    isLoading = calendarLoading,
                                    preferredTimezoneId = providerConfig.preferredTimezoneId,
                                    onRefresh = viewModel::refreshCalendar
                                )

                                TerminalTab.NEWS -> NewsScreen(
                                    articles = newsItems,
                                    savedArticles = savedArticles,
                                    newsMeta = newsMeta,
                                    newsError = newsError,
                                    isLoading = newsLoading,
                                    onRefresh = viewModel::refreshNews,
                                    onToggleSaveArticle = viewModel::toggleSaveArticle
                                )

                                TerminalTab.PARTNERS -> PartnersScreen(
                                    brokersState = brokersState,
                                    propFirmsState = propFirmsState,
                                    isAdmin = isAdmin,
                                    onOpenAdminDashboard = { if (isAdmin) showAdminDashboard = true },
                                    onTrackAndOpenAffiliate = viewModel::trackPartnerClick
                                )

                                TerminalTab.AI_ANALYST -> AiAnalystScreen(
                                    instruments = instruments,
                                    selectedSymbol = selectedChartSymbol,
                                    selectedTimeframe = selectedTimeframe,
                                    briefState = aiBriefState,
                                    chatMessages = aiChatMessages,
                                    chatLoading = aiChatLoading,
                                    chatError = aiChatError,
                                    onSelectSymbol = viewModel::selectChartInstrument,
                                    onGenerateBrief = viewModel::generateAiInstrumentBrief,
                                    onSendChat = viewModel::sendAiChatMessage,
                                    onClearChat = viewModel::clearAiChat
                                )

                                TerminalTab.TOOLS -> CalculatorsScreen(instruments = instruments)

                                TerminalTab.ACCOUNT -> AccountScreen(
                                    userProfile = userProfile,
                                    isAdmin = isAdmin,
                                    watchlist = watchlist,
                                    savedArticles = savedArticles,
                                    providerConfig = providerConfig,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onSaveProviderConfig = viewModel::saveProviderConfig,
                                    onOpenChart = { sym ->
                                        viewModel.selectChartInstrument(sym)
                                        activeTab = TerminalTab.CHARTS
                                    },
                                    onOpenNews = { activeTab = TerminalTab.NEWS },
                                    onOpenAdminDashboard = { if (isAdmin) showAdminDashboard = true },
                                    onSignOut = { signOutUser(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
