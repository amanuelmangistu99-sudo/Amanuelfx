package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiChatTurn
import com.example.data.firebase.AiMarketBrief
import com.example.data.firebase.FirestoreRepository
import com.example.data.firebase.GeminiAnalystService
import com.example.data.local.ProviderSettingsStore
import com.example.data.model.AdminRecord
import com.example.data.model.AffiliateClick
import com.example.data.model.Article
import com.example.data.model.Broker
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarFeedItem
import com.example.data.model.CalendarImpact
import com.example.data.model.ChartTimeframe
import com.example.data.model.ChartVisualConfig
import com.example.data.model.DataFeedType
import com.example.data.model.IndicatorConfig
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.NewsCategory
import com.example.data.model.NewsItem
import com.example.data.model.PropFirm
import com.example.data.model.ProviderApiConfig
import com.example.data.model.SavedArticle
import com.example.data.model.SiteSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.data.network.ChartSeriesResponse
import com.example.data.network.MarketDataService
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

class TerminalViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val marketService: MarketDataService,
    private val settingsStore: ProviderSettingsStore,
    val currentUserId: String,
    private val geminiService: GeminiAnalystService = GeminiAnalystService()
) : ViewModel() {

    companion object {
        private const val TAG = "TerminalVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    // --- USER & ADMIN STATE ---
    val isAdmin: StateFlow<Boolean> = firestoreRepo.observeIsAdmin(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val userProfile: StateFlow<UserProfile?> = firestoreRepo.observeUserProfile(currentUserId)
        .catch { err ->
            val fsErr = unwrapFirestoreError(err)
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Profile error", fsErr ?: err)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val siteSettings: StateFlow<SiteSettings> = firestoreRepo.observeSiteSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SiteSettings())

    val providerConfig: StateFlow<ProviderApiConfig> = settingsStore.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProviderApiConfig())

    val watchlist: StateFlow<List<WatchlistItem>> = firestoreRepo.observeWatchlist(currentUserId)
        .catch { err ->
            val fsErr = unwrapFirestoreError(err)
            if (fsErr == null && err is CancellationException) throw err
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val savedArticles: StateFlow<List<SavedArticle>> = firestoreRepo.observeSavedArticles(currentUserId)
        .catch { err ->
            val fsErr = unwrapFirestoreError(err)
            if (fsErr == null && err is CancellationException) throw err
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- PUBLISHED DIRECTORY & CONTENT FLOWS ---
    val publishedBrokers: StateFlow<UiState<List<Broker>>> =
        firestoreRepo.observePublishedBrokers().asUiState("Failed to load brokers")

    val publishedPropFirms: StateFlow<UiState<List<PropFirm>>> =
        firestoreRepo.observePublishedPropFirms().asUiState("Failed to load prop firms")

    private val publishedAdminArticles = firestoreRepo.observePublishedArticles()
        .catch { err ->
            val fsErr = unwrapFirestoreError(err)
            if (fsErr == null && err is CancellationException) throw err
            emit(emptyList())
        }

    private val publishedAdminEvents = firestoreRepo.observePublishedCalendarEvents()
        .catch { err ->
            val fsErr = unwrapFirestoreError(err)
            if (fsErr == null && err is CancellationException) throw err
            emit(emptyList())
        }

    // --- ADMIN-ONLY FLOWS (GATED BY isAdmin) ---
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminBrokers: StateFlow<List<Broker>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllBrokersAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminPropFirms: StateFlow<List<PropFirm>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllPropFirmsAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminArticles: StateFlow<List<Article>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllArticlesAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminCalendarEvents: StateFlow<List<CalendarEvent>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllCalendarEventsAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminUsers: StateFlow<List<UserProfile>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllUsersAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminRecords: StateFlow<List<AdminRecord>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAllAdmins().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAffiliateClicks: StateFlow<List<AffiliateClick>> = isAdmin.flatMapLatest { admin ->
        if (admin) firestoreRepo.observeAffiliateClicksAdmin().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- MARKET QUOTES STATE ---
    private val _instruments = MutableStateFlow(marketService.baseCatalog)
    val instruments: StateFlow<List<MarketInstrument>> = _instruments.asStateFlow()

    private val _marketLoading = MutableStateFlow(true)
    val marketLoading: StateFlow<Boolean> = _marketLoading.asStateFlow()

    private val _marketStatusMessage = MutableStateFlow("Connecting to market data providers...")
    val marketStatusMessage: StateFlow<String> = _marketStatusMessage.asStateFlow()

    private val _selectedCategory = MutableStateFlow<MarketCategory?>(null)
    val selectedCategory: StateFlow<MarketCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // --- CHARTS & TECHNICAL ANALYSIS STATE ---
    private val _selectedChartSymbol = MutableStateFlow("EUR/USD")
    val selectedChartSymbol: StateFlow<String> = _selectedChartSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(ChartTimeframe.D1)
    val selectedTimeframe: StateFlow<ChartTimeframe> = _selectedTimeframe.asStateFlow()

    private val _indicators = MutableStateFlow(IndicatorConfig())
    val indicators: StateFlow<IndicatorConfig> = _indicators.asStateFlow()

    private val _chartVisualConfig = MutableStateFlow(ChartVisualConfig())
    val chartVisualConfig: StateFlow<ChartVisualConfig> = _chartVisualConfig.asStateFlow()

    private val _allowSimulatedChart = MutableStateFlow(false)
    val allowSimulatedChart: StateFlow<Boolean> = _allowSimulatedChart.asStateFlow()

    private val _chartState = MutableStateFlow<UiState<ChartSeriesResponse>>(UiState.Loading)
    val chartState: StateFlow<UiState<ChartSeriesResponse>> = _chartState.asStateFlow()

    // --- ECONOMIC CALENDAR STATE ---
    private val _externalCalendarEvents = MutableStateFlow<List<CalendarFeedItem>>(emptyList())
    private val _calendarMeta = MutableStateFlow(Pair("Loading calendar...", ""))
    private val _calendarError = MutableStateFlow<String?>(null)
    private val _calendarLoading = MutableStateFlow(true)
    val calendarMeta: StateFlow<Pair<String, String>> = _calendarMeta.asStateFlow()
    val calendarError: StateFlow<String?> = _calendarError.asStateFlow()
    val calendarLoading: StateFlow<Boolean> = _calendarLoading.asStateFlow()

    val mergedCalendarEvents: StateFlow<List<CalendarFeedItem>> = combine(
        _externalCalendarEvents,
        publishedAdminEvents,
        siteSettings
    ) { ext, adminEvents, settings ->
        val mappedAdmin = adminEvents.map { ev ->
            CalendarFeedItem(
                id = ev.id,
                title = ev.title,
                country = ev.country,
                currency = ev.currency,
                impact = CalendarImpact.fromRaw(ev.impact),
                eventEpochMillis = ev.eventEpochMillis,
                previousValue = ev.previousValue?.ifBlank { "--" } ?: "--",
                forecastValue = ev.forecastValue?.ifBlank { "--" } ?: "--",
                actualValue = ev.actualValue?.ifBlank { "--" } ?: "--",
                details = ev.details ?: "",
                sourceName = ev.sourceName,
                isAdminManaged = true
            )
        }
        when (settings.calendarSourceMode) {
            "ADMIN_ONLY" -> mappedAdmin
            "FOREX_FACTORY_FEED" -> ext
            else -> (mappedAdmin + ext)
        }.sortedBy { it.eventEpochMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- NEWS STATE ---
    private val _externalNews = MutableStateFlow<List<NewsItem>>(emptyList())
    private val _newsMeta = MutableStateFlow(Pair("Loading news...", ""))
    private val _newsError = MutableStateFlow<String?>(null)
    private val _newsLoading = MutableStateFlow(true)
    val newsMeta: StateFlow<Pair<String, String>> = _newsMeta.asStateFlow()
    val newsError: StateFlow<String?> = _newsError.asStateFlow()
    val newsLoading: StateFlow<Boolean> = _newsLoading.asStateFlow()

    val mergedNews: StateFlow<List<NewsItem>> = combine(
        _externalNews,
        publishedAdminArticles,
        siteSettings
    ) { ext, adminArts, settings ->
        val mappedAdmin = adminArts.map { a ->
            val epochMs = a.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val formatted = DateTimeFormatter.ofPattern("MMM dd, HH:mm 'UTC'")
                .format(Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC))
            NewsItem(
                id = a.id,
                title = a.title,
                summary = a.summary,
                body = a.body,
                category = NewsCategory.fromKey(a.category),
                sourceName = a.sourceName,
                pairTag = a.pairTag,
                marketBias = a.marketBias,
                imageUrl = a.imageUrl,
                externalUrl = a.externalUrl,
                publishedEpochMillis = epochMs,
                publishedAtText = formatted,
                isAdminManaged = true,
                featured = a.featured
            )
        }
        when (settings.newsSourceMode) {
            "ADMIN_ONLY" -> mappedAdmin
            "RSS_FEEDS" -> ext
            else -> (mappedAdmin + ext)
        }.sortedByDescending { it.publishedEpochMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- GEMINI AI MARKET ANALYST STATE ---
    private val _aiBriefState = MutableStateFlow<UiState<AiMarketBrief>?>(null)
    val aiBriefState: StateFlow<UiState<AiMarketBrief>?> = _aiBriefState.asStateFlow()

    private val _aiChatMessages = MutableStateFlow<List<AiChatTurn>>(emptyList())
    val aiChatMessages: StateFlow<List<AiChatTurn>> = _aiChatMessages.asStateFlow()

    private val _aiChatLoading = MutableStateFlow(false)
    val aiChatLoading: StateFlow<Boolean> = _aiChatLoading.asStateFlow()

    private val _aiChatError = MutableStateFlow<String?>(null)
    val aiChatError: StateFlow<String?> = _aiChatError.asStateFlow()

    // --- TRANSIENT ACTION FEEDBACK ---
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { firestoreRepo.ensureUserProfile(it) }
        }
        refreshAllMarketFeeds()
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun setCategoryFilter(category: MarketCategory?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectChartInstrument(symbol: String) {
        _selectedChartSymbol.value = symbol
        loadChartCandles()
    }

    fun selectTimeframe(tf: ChartTimeframe) {
        _selectedTimeframe.value = tf
        loadChartCandles()
    }

    fun updateIndicators(transform: (IndicatorConfig) -> IndicatorConfig) {
        _indicators.value = transform(_indicators.value)
    }

    fun updateChartVisualConfig(transform: (ChartVisualConfig) -> ChartVisualConfig) {
        _chartVisualConfig.value = transform(_chartVisualConfig.value)
    }

    fun setAllowSimulatedChart(allow: Boolean) {
        _allowSimulatedChart.value = allow
        loadChartCandles()
    }

    fun refreshAllMarketFeeds() {
        refreshQuotes()
        loadChartCandles()
        refreshCalendar()
        refreshNews()
    }

    fun refreshQuotes() {
        viewModelScope.launch {
            _marketLoading.value = true
            val cfg = settingsStore.configFlow.first()
            val resp = marketService.fetchMarketQuotes(cfg)
            _instruments.value = resp.instruments
            _marketStatusMessage.value = resp.statusMessage
            _marketLoading.value = false
        }
    }

    fun loadChartCandles() {
        viewModelScope.launch {
            _chartState.value = UiState.Loading
            val cfg = settingsStore.configFlow.first()
            val instrument = _instruments.value.firstOrNull { it.symbol == _selectedChartSymbol.value }
                ?: marketService.baseCatalog.first()
            val result = marketService.fetchCandles(
                instrument = instrument,
                timeframe = _selectedTimeframe.value,
                config = cfg,
                allowSimulatedEducationalFallback = _allowSimulatedChart.value
            )
            _chartState.value = UiState.Success(result)
        }
    }

    fun refreshCalendar() {
        viewModelScope.launch {
            _calendarLoading.value = true
            val resp = marketService.fetchEconomicCalendar()
            _externalCalendarEvents.value = resp.events
            _calendarMeta.value = Pair(resp.sourceLabel, resp.lastUpdatedText)
            _calendarError.value = resp.errorMessage
            _calendarLoading.value = false
        }
    }

    fun refreshNews() {
        viewModelScope.launch {
            _newsLoading.value = true
            val cfg = settingsStore.configFlow.first()
            val resp = marketService.fetchExternalNews(cfg)
            _externalNews.value = resp.articles
            _newsMeta.value = Pair(resp.sourceLabel, resp.lastUpdatedText)
            _newsError.value = resp.errorMessage
            _newsLoading.value = false
        }
    }

    // --- GEMINI AI ANALYST ACTIONS ---

    fun generateAiInstrumentBrief(symbol: String = _selectedChartSymbol.value) {
        viewModelScope.launch {
            _selectedChartSymbol.value = symbol
            _aiBriefState.value = UiState.Loading
            try {
                val instrument = _instruments.value.firstOrNull { it.symbol == symbol }
                    ?: marketService.baseCatalog.first()
                val candles = (_chartState.value as? UiState.Success)?.data?.candles.orEmpty()
                val brief = geminiService.generateStructuredBrief(
                    instrument = instrument,
                    timeframe = _selectedTimeframe.value,
                    candles = candles,
                    upcomingEvents = mergedCalendarEvents.value,
                    recentNews = mergedNews.value
                )
                _aiBriefState.value = UiState.Success(brief)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI brief generation timed out", e)
                _aiBriefState.value = UiState.Error("Gemini analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate Gemini market brief", e)
                _aiBriefState.value = UiState.Error(e.localizedMessage ?: "Failed to generate market analysis.")
            }
        }
    }

    fun sendAiChatMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || _aiChatLoading.value) return

        val historySnapshot = _aiChatMessages.value
        val userTurn = AiChatTurn(id = UUID.randomUUID().toString(), isUser = true, text = cleanPrompt)
        val assistantId = UUID.randomUUID().toString()
        val placeholderTurn = AiChatTurn(id = assistantId, isUser = false, text = "", isStreaming = true)

        _aiChatError.value = null
        _aiChatLoading.value = true
        _aiChatMessages.value = historySnapshot + userTurn + placeholderTurn

        viewModelScope.launch {
            try {
                val activeInst = _instruments.value.firstOrNull { it.symbol == _selectedChartSymbol.value }
                    ?: marketService.baseCatalog.first()
                val candles = (_chartState.value as? UiState.Success)?.data?.candles.orEmpty()

                val reply = geminiService.streamAnalystReply(
                    historyTurns = historySnapshot,
                    userMessage = cleanPrompt,
                    instruments = _instruments.value,
                    activeInstrument = activeInst,
                    timeframe = _selectedTimeframe.value,
                    candles = candles,
                    upcomingEvents = mergedCalendarEvents.value,
                    recentNews = mergedNews.value,
                    onPartialUpdate = { partial ->
                        _aiChatMessages.value = _aiChatMessages.value.map { turn ->
                            if (turn.id == assistantId) turn.copy(text = partial, isStreaming = true) else turn
                        }
                    }
                )

                if (reply.isBlank()) {
                    _aiChatMessages.value = _aiChatMessages.value.filterNot { it.id == assistantId }
                    _aiChatError.value = "Model returned an empty response."
                } else {
                    _aiChatMessages.value = _aiChatMessages.value.map { turn ->
                        if (turn.id == assistantId) turn.copy(text = reply, isStreaming = false) else turn
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiChatMessages.value = _aiChatMessages.value.filterNot { it.id == assistantId && it.text.isBlank() }
                    .map { if (it.id == assistantId) it.copy(isStreaming = false) else it }
                _aiChatError.value = "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _aiChatMessages.value = _aiChatMessages.value.filterNot { it.id == assistantId && it.text.isBlank() }
                    .map { if (it.id == assistantId) it.copy(isStreaming = false) else it }
                _aiChatError.value = e.localizedMessage ?: "Failed to reach Gemini AI service."
            } finally {
                _aiChatLoading.value = false
            }
        }
    }

    fun clearAiChat() {
        _aiChatMessages.value = emptyList()
        _aiChatError.value = null
    }

    // --- USER ACTIONS ---

    fun toggleWatchlist(instrument: MarketInstrument) {
        viewModelScope.launch {
            val saved = watchlist.value.any { it.symbol == instrument.symbol }
            val res = firestoreRepo.toggleWatchlist(instrument, saved)
            _actionMessage.value = res.fold(
                onSuccess = { added -> if (added) "${instrument.symbol} added to watchlist" else "${instrument.symbol} removed from watchlist" },
                onFailure = { it.localizedMessage ?: "Watchlist update failed" }
            )
        }
    }

    fun toggleSaveArticle(article: NewsItem) {
        viewModelScope.launch {
            val saved = savedArticles.value.any { it.articleKey == sanitizeKey(article.id) }
            val res = firestoreRepo.toggleSaveArticle(article, saved)
            _actionMessage.value = res.fold(
                onSuccess = { added -> if (added) "Article saved to your profile" else "Article removed from saved" },
                onFailure = { it.localizedMessage ?: "Failed to update saved articles" }
            )
        }
    }

    fun updateProfile(displayName: String, preferredTimezone: String, accountCurrency: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateUserProfile(displayName, preferredTimezone, accountCurrency)
            _actionMessage.value = res.fold(
                onSuccess = { "Profile updated" },
                onFailure = { it.localizedMessage ?: "Failed to update profile" }
            )
        }
    }

    fun saveProviderConfig(config: ProviderApiConfig) {
        viewModelScope.launch {
            settingsStore.saveConfig(config)
            _actionMessage.value = "API provider settings saved securely on device"
            refreshAllMarketFeeds()
        }
    }

    fun trackPartnerClick(partnerId: String, partnerType: String, partnerName: String, referralUrl: String) {
        viewModelScope.launch {
            firestoreRepo.recordAffiliateClick(partnerId, partnerType, partnerName, referralUrl)
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveBroker(broker: Broker) {
        viewModelScope.launch {
            val res = firestoreRepo.saveBroker(broker)
            _actionMessage.value = res.fold(
                onSuccess = { "Broker saved" },
                onFailure = { it.localizedMessage ?: "Failed to save broker" }
            )
        }
    }

    fun setBrokerPublished(brokerId: String, published: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.setBrokerPublished(brokerId, published)
            _actionMessage.value = res.fold(
                onSuccess = { if (published) "Broker published" else "Broker unpublished" },
                onFailure = { it.localizedMessage ?: "Failed to update broker" }
            )
        }
    }

    fun deleteBroker(brokerId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteBroker(brokerId)
            _actionMessage.value = res.fold(
                onSuccess = { "Broker deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete broker" }
            )
        }
    }

    fun savePropFirm(firm: PropFirm) {
        viewModelScope.launch {
            val res = firestoreRepo.savePropFirm(firm)
            _actionMessage.value = res.fold(
                onSuccess = { "Prop firm saved" },
                onFailure = { it.localizedMessage ?: "Failed to save prop firm" }
            )
        }
    }

    fun setPropFirmPublished(firmId: String, published: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.setPropFirmPublished(firmId, published)
            _actionMessage.value = res.fold(
                onSuccess = { if (published) "Prop firm published" else "Prop firm unpublished" },
                onFailure = { it.localizedMessage ?: "Failed to update prop firm" }
            )
        }
    }

    fun deletePropFirm(firmId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deletePropFirm(firmId)
            _actionMessage.value = res.fold(
                onSuccess = { "Prop firm deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete prop firm" }
            )
        }
    }

    fun saveArticle(article: Article) {
        viewModelScope.launch {
            val res = firestoreRepo.saveArticle(article)
            _actionMessage.value = res.fold(
                onSuccess = { "Article published/updated" },
                onFailure = { it.localizedMessage ?: "Failed to save article" }
            )
        }
    }

    fun deleteArticle(articleId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteArticle(articleId)
            _actionMessage.value = res.fold(
                onSuccess = { "Article deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete article" }
            )
        }
    }

    fun saveCalendarEvent(event: CalendarEvent) {
        viewModelScope.launch {
            val res = firestoreRepo.saveCalendarEvent(event)
            _actionMessage.value = res.fold(
                onSuccess = { "Calendar event saved" },
                onFailure = { it.localizedMessage ?: "Failed to save calendar event" }
            )
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteCalendarEvent(eventId)
            _actionMessage.value = res.fold(
                onSuccess = { "Calendar event deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete event" }
            )
        }
    }

    fun saveSiteSettings(settings: SiteSettings) {
        viewModelScope.launch {
            val res = firestoreRepo.saveSiteSettings(settings)
            _actionMessage.value = res.fold(
                onSuccess = { "Website configuration saved" },
                onFailure = { it.localizedMessage ?: "Failed to save website settings" }
            )
        }
    }

    fun setAdminPermission(targetUid: String, targetEmail: String, grant: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.setAdminPermission(targetUid, targetEmail, grant)
            _actionMessage.value = res.fold(
                onSuccess = { if (grant) "Admin access granted" else "Admin access revoked" },
                onFailure = { it.localizedMessage ?: "Failed to update permissions" }
            )
        }
    }

    fun adminUpdateUserPreferences(
        targetUid: String,
        displayName: String,
        preferredTimezone: String,
        accountCurrency: String
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.adminUpdateUserPreferences(targetUid, displayName, preferredTimezone, accountCurrency)
            _actionMessage.value = res.fold(
                onSuccess = { "User profile updated" },
                onFailure = { it.localizedMessage ?: "Failed to update user" }
            )
        }
    }

    fun deleteUserProfile(targetUid: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteUserProfile(targetUid)
            _actionMessage.value = res.fold(
                onSuccess = { "User record removed" },
                onFailure = { it.localizedMessage ?: "Failed to delete user" }
            )
        }
    }

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "id" }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackError, root)
                emit(UiState.Error(root.localizedMessage ?: fallbackError))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
