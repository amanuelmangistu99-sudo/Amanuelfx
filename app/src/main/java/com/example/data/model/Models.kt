package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = "member",
    val preferredTimezone: String = "UTC",
    val accountCurrency: String = "USD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val symbol: String = "",
    val displayName: String = "",
    val category: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedArticle(
    @DocumentId val id: String = "",
    val articleKey: String = "",
    val title: String = "",
    val source: String = "",
    val category: String = "",
    val summary: String? = null,
    val url: String? = null,
    val imageUrl: String? = null,
    val publishedAtText: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Broker(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val logoUrl: String? = null,
    val regulation: String = "",
    val platforms: String = "",
    val instruments: String = "",
    val minDeposit: String? = null,
    val spreadsFrom: String? = null,
    val maxLeverage: String? = null,
    val rating: String? = null,
    val pros: String? = null,
    val cons: String? = null,
    val websiteUrl: String = "",
    val affiliateUrl: String = "",
    val featured: Boolean = false,
    val published: Boolean = true,
    val clickCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PropFirm(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val logoUrl: String? = null,
    val challengeTypes: String = "",
    val challengePrice: String? = null,
    val rating: String? = null,
    val profitTarget: String = "",
    val maxDailyDrawdown: String = "",
    val maxOverallDrawdown: String = "",
    val profitSplit: String = "",
    val accountSizes: String = "",
    val payoutFrequency: String? = null,
    val minTradingDays: String? = null,
    val maxAllocation: String? = null,
    val platforms: String? = null,
    val tradingRules: String? = null,
    val pros: String? = null,
    val cons: String? = null,
    val websiteUrl: String? = null,
    val affiliateUrl: String = "",
    val featured: Boolean = false,
    val published: Boolean = true,
    val clickCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Article(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = "FOREX_NEWS",
    val sourceName: String = "Xsychofx Research",
    val pairTag: String? = null,
    val marketBias: String? = null,
    val imageUrl: String? = null,
    val externalUrl: String? = null,
    val published: Boolean = true,
    val featured: Boolean = false,
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val country: String = "",
    val currency: String = "USD",
    val impact: String = "MEDIUM",
    val eventEpochMillis: Long = 0L,
    val previousValue: String? = null,
    val forecastValue: String? = null,
    val actualValue: String? = null,
    val details: String? = null,
    val sourceName: String = "Admin Desk",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SiteSettings(
    @DocumentId val id: String = "main",
    val siteName: String = "Xsychofx Markets",
    val heroHeadline: String = "Institutional Forex & Macro Terminal",
    val heroSubtitle: String = "Live currency rates, interactive technical charts, macro calendar, verified news, and partner comparisons.",
    val marketStatusBanner: String? = null,
    val showHeroSection: Boolean = true,
    val showMarketTicker: Boolean = true,
    val showNewsSection: Boolean = true,
    val showCalendarSection: Boolean = true,
    val showFeaturedPartners: Boolean = true,
    val calendarSourceMode: String = "HYBRID",
    val newsSourceMode: String = "HYBRID",
    val disclaimerText: String? = "Trading forex and CFDs carries high risk. Market feeds are labeled with their provider and latency status.",
    val contactEmail: String? = "support@xsychofx.com",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AffiliateClick(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val partnerType: String = "BROKER",
    val partnerName: String = "",
    val referralUrl: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class MarketCategory(val label: String) {
    MAJOR("Majors"),
    MINOR("Minors"),
    EXOTIC("Exotics"),
    METALS_COMMODITIES("Metals & Oil"),
    CRYPTO("Crypto"),
    INDICES("Indices")
}

enum class DataFeedType(val badge: String) {
    LIVE("LIVE"),
    DELAYED("DELAYED"),
    UNAVAILABLE("NOT CONFIGURED"),
    SIMULATED("SIMULATED")
}

data class MarketInstrument(
    val symbol: String,
    val displayName: String,
    val baseCurrency: String,
    val quoteCurrency: String,
    val category: MarketCategory,
    val precision: Int,
    val pipSize: Double,
    val twelveDataSymbol: String,
    val price: Double? = null,
    val dailyChange: Double? = null,
    val percentChange: Double? = null,
    val marketOpen: Boolean = true,
    val feedType: DataFeedType = DataFeedType.UNAVAILABLE,
    val sourceLabel: String = "Provider not fetched",
    val lastUpdatedText: String = "--"
) {
    val symbolKey: String
        get() = symbol.replace("/", "_").replace(" ", "_")
}

data class CandleBar(
    val epochSeconds: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double = 0.0
)

enum class ChartTimeframe(val label: String, val twelveDataInterval: String, val binanceInterval: String, val secondsPerBar: Long) {
    M1("1m", "1min", "1m", 60L),
    M5("5m", "5min", "5m", 300L),
    M15("15m", "15min", "15m", 900L),
    M30("30m", "30min", "30m", 1800L),
    H1("1H", "1h", "1h", 3600L),
    H4("4H", "4h", "4h", 14400L),
    D1("1D", "1day", "1d", 86400L)
}

data class IndicatorConfig(
    val ema20: Boolean = true,
    val sma50: Boolean = false,
    val ema200: Boolean = false,
    val bollingerBands: Boolean = false,
    val parabolicSar: Boolean = false,
    val ichimoku: Boolean = false,
    val rsi14: Boolean = true,
    val macd: Boolean = false,
    val stochastic: Boolean = false,
    val atr14: Boolean = false,
    val tickVolume: Boolean = true,
    val supportResistance: Boolean = true,
    val smcOverlays: Boolean = false,
    val bidAskLines: Boolean = true
)

enum class ChartBackgroundTheme(val label: String) {
    MIDNIGHT_TERMINAL("Midnight Gradient"),
    OBSIDIAN_DARK("Obsidian Dark"),
    TRADINGVIEW_SLATE("Pro Slate"),
    QUANT_EMERALD("Quant Emerald"),
    AMOLED_BLACK("AMOLED Black"),
    CRISP_LIGHT("Institutional Light")
}

enum class CandleStyleOption(val label: String) {
    CLASSIC("Classic"),
    HOLLOW("Hollow"),
    HEIKIN_ASHI("Heikin-Ashi"),
    OHLC_BARS("MT OHLC Bars"),
    BORDERED("Pro Bordered")
}

enum class CandlePaletteOption(val label: String) {
    EMERALD_CRIMSON("Emerald / Crimson"),
    CYAN_ROSE("Cyan / Rose"),
    MT_CLASSIC("MT Lime / Red"),
    MONOCHROME("Mono Silver / Slate")
}

data class ChartVisualConfig(
    val background: ChartBackgroundTheme = ChartBackgroundTheme.MIDNIGHT_TERMINAL,
    val candleStyle: CandleStyleOption = CandleStyleOption.CLASSIC,
    val palette: CandlePaletteOption = CandlePaletteOption.EMERALD_CRIMSON,
    val showGrid: Boolean = true,
    val showWatermark: Boolean = true,
    val showPeriodSeparators: Boolean = true
)

enum class CalendarImpact(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): CalendarImpact =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

data class CalendarFeedItem(
    val id: String,
    val title: String,
    val country: String,
    val currency: String,
    val impact: CalendarImpact,
    val eventEpochMillis: Long,
    val previousValue: String,
    val forecastValue: String,
    val actualValue: String,
    val details: String,
    val sourceName: String,
    val isAdminManaged: Boolean
)

enum class NewsCategory(val label: String, val firestoreKey: String) {
    ALL("All", "ALL"),
    FOREX_NEWS("Forex News", "FOREX_NEWS"),
    GOLD_USD("Gold & USD", "GOLD_USD"),
    CENTRAL_BANKS("Central Banks", "CENTRAL_BANKS"),
    FED_MACRO("Fed & Macro", "FED_MACRO"),
    ANALYSIS("Analysis", "ANALYSIS"),
    EDUCATION("Education", "EDUCATION");

    companion object {
        fun fromKey(key: String?): NewsCategory =
            entries.firstOrNull { it.firestoreKey == key || it.name == key } ?: FOREX_NEWS
    }
}

data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val body: String,
    val category: NewsCategory,
    val sourceName: String,
    val pairTag: String? = null,
    val marketBias: String? = null,
    val imageUrl: String? = null,
    val externalUrl: String? = null,
    val publishedEpochMillis: Long,
    val publishedAtText: String,
    val isAdminManaged: Boolean = false,
    val featured: Boolean = false
)

data class ProviderApiConfig(
    val twelveDataApiKey: String = "",
    val finnhubApiKey: String = "",
    val alphaVantageApiKey: String = "",
    val newsApiKey: String = "",
    val preferredTimezoneId: String = "System"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
