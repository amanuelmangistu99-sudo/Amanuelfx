package com.example.data.network

import android.util.Xml
import com.example.data.model.CalendarFeedItem
import com.example.data.model.CalendarImpact
import com.example.data.model.CandleBar
import com.example.data.model.ChartTimeframe
import com.example.data.model.DataFeedType
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.NewsCategory
import com.example.data.model.NewsItem
import com.example.data.model.ProviderApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.sin

data class MarketQuoteResponse(
    val instruments: List<MarketInstrument>,
    val statusMessage: String,
    val lastUpdatedText: String,
    val hasProviderError: Boolean = false
)

data class ChartSeriesResponse(
    val candles: List<CandleBar>,
    val feedType: DataFeedType,
    val sourceLabel: String,
    val errorMessage: String? = null
)

data class CalendarFeedResponse(
    val events: List<CalendarFeedItem>,
    val sourceLabel: String,
    val lastUpdatedText: String,
    val errorMessage: String? = null
)

data class NewsFeedResponse(
    val articles: List<NewsItem>,
    val sourceLabel: String,
    val lastUpdatedText: String,
    val errorMessage: String? = null
)

private data class YahooQuoteSnapshot(
    val price: Double,
    val dailyChange: Double?,
    val percentChange: Double?,
    val candles: List<CandleBar>
)

class MarketDataService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val baseCatalog: List<MarketInstrument> = listOf(
        // Major Forex Pairs (7)
        MarketInstrument("EUR/USD", "Euro / US Dollar", "EUR", "USD", MarketCategory.MAJOR, 5, 0.0001, "EUR/USD"),
        MarketInstrument("GBP/USD", "British Pound / US Dollar", "GBP", "USD", MarketCategory.MAJOR, 5, 0.0001, "GBP/USD"),
        MarketInstrument("USD/JPY", "US Dollar / Japanese Yen", "USD", "JPY", MarketCategory.MAJOR, 3, 0.01, "USD/JPY"),
        MarketInstrument("USD/CHF", "US Dollar / Swiss Franc", "USD", "CHF", MarketCategory.MAJOR, 5, 0.0001, "USD/CHF"),
        MarketInstrument("AUD/USD", "Australian Dollar / US Dollar", "AUD", "USD", MarketCategory.MAJOR, 5, 0.0001, "AUD/USD"),
        MarketInstrument("NZD/USD", "New Zealand Dollar / US Dollar", "NZD", "USD", MarketCategory.MAJOR, 5, 0.0001, "NZD/USD"),
        MarketInstrument("USD/CAD", "US Dollar / Canadian Dollar", "USD", "CAD", MarketCategory.MAJOR, 5, 0.0001, "USD/CAD"),

        // Minor / Cross Pairs (10)
        MarketInstrument("EUR/GBP", "Euro / British Pound", "EUR", "GBP", MarketCategory.MINOR, 5, 0.0001, "EUR/GBP"),
        MarketInstrument("EUR/JPY", "Euro / Japanese Yen", "EUR", "JPY", MarketCategory.MINOR, 3, 0.01, "EUR/JPY"),
        MarketInstrument("GBP/JPY", "British Pound / Japanese Yen", "GBP", "JPY", MarketCategory.MINOR, 3, 0.01, "GBP/JPY"),
        MarketInstrument("EUR/AUD", "Euro / Australian Dollar", "EUR", "AUD", MarketCategory.MINOR, 5, 0.0001, "EUR/AUD"),
        MarketInstrument("AUD/JPY", "Australian Dollar / Japanese Yen", "AUD", "JPY", MarketCategory.MINOR, 3, 0.01, "AUD/JPY"),
        MarketInstrument("EUR/CAD", "Euro / Canadian Dollar", "EUR", "CAD", MarketCategory.MINOR, 5, 0.0001, "EUR/CAD"),
        MarketInstrument("GBP/AUD", "British Pound / Australian Dollar", "GBP", "AUD", MarketCategory.MINOR, 5, 0.0001, "GBP/AUD"),
        MarketInstrument("CHF/JPY", "Swiss Franc / Japanese Yen", "CHF", "JPY", MarketCategory.MINOR, 3, 0.01, "CHF/JPY"),
        MarketInstrument("EUR/NZD", "Euro / New Zealand Dollar", "EUR", "NZD", MarketCategory.MINOR, 5, 0.0001, "EUR/NZD"),
        MarketInstrument("CAD/JPY", "Canadian Dollar / Japanese Yen", "CAD", "JPY", MarketCategory.MINOR, 3, 0.01, "CAD/JPY"),

        // Exotic Pairs (5)
        MarketInstrument("USD/ZAR", "US Dollar / South African Rand", "USD", "ZAR", MarketCategory.EXOTIC, 4, 0.0001, "USD/ZAR"),
        MarketInstrument("USD/TRY", "US Dollar / Turkish Lira", "USD", "TRY", MarketCategory.EXOTIC, 4, 0.0001, "USD/TRY"),
        MarketInstrument("USD/MXN", "US Dollar / Mexican Peso", "USD", "MXN", MarketCategory.EXOTIC, 4, 0.0001, "USD/MXN"),
        MarketInstrument("EUR/NOK", "Euro / Norwegian Krone", "EUR", "NOK", MarketCategory.EXOTIC, 4, 0.0001, "EUR/NOK"),
        MarketInstrument("USD/SGD", "US Dollar / Singapore Dollar", "USD", "SGD", MarketCategory.EXOTIC, 4, 0.0001, "USD/SGD"),

        // Metals & Commodities (4)
        MarketInstrument("XAU/USD", "Gold Spot / US Dollar", "XAU", "USD", MarketCategory.METALS_COMMODITIES, 2, 0.1, "XAU/USD"),
        MarketInstrument("XAG/USD", "Silver Spot / US Dollar", "XAG", "USD", MarketCategory.METALS_COMMODITIES, 3, 0.01, "XAG/USD"),
        MarketInstrument("WTI/USD", "WTI Crude Oil", "WTI", "USD", MarketCategory.METALS_COMMODITIES, 2, 0.01, "WTI/USD"),
        MarketInstrument("BRENT/USD", "Brent Crude Oil", "BRENT", "USD", MarketCategory.METALS_COMMODITIES, 2, 0.01, "UKOIL"),

        // Crypto (3 - Live 24/7 via Binance)
        MarketInstrument("BTC/USD", "Bitcoin / US Dollar", "BTC", "USD", MarketCategory.CRYPTO, 2, 1.0, "BTC/USD"),
        MarketInstrument("ETH/USD", "Ethereum / US Dollar", "ETH", "USD", MarketCategory.CRYPTO, 2, 0.1, "ETH/USD"),
        MarketInstrument("SOL/USD", "Solana / US Dollar", "SOL", "USD", MarketCategory.CRYPTO, 2, 0.01, "SOL/USD"),

        // Indices (5)
        MarketInstrument("SPX500", "S&P 500 Index", "SPX", "USD", MarketCategory.INDICES, 2, 1.0, "SPX"),
        MarketInstrument("NAS100", "Nasdaq 100 Index", "NDX", "USD", MarketCategory.INDICES, 2, 1.0, "NDX"),
        MarketInstrument("US30", "Dow Jones Industrial 30", "DJI", "USD", MarketCategory.INDICES, 2, 1.0, "DJI"),
        MarketInstrument("GER40", "DAX 40 Germany Index", "DAX", "EUR", MarketCategory.INDICES, 2, 1.0, "DAX"),
        MarketInstrument("UK100", "FTSE 100 UK Index", "UKX", "GBP", MarketCategory.INDICES, 2, 1.0, "FTSE")
    )

    private fun binanceSymbolFor(symbol: String): String? = when (symbol) {
        "BTC/USD" -> "BTCUSDT"
        "ETH/USD" -> "ETHUSDT"
        "SOL/USD" -> "SOLUSDT"
        else -> null
    }

    private fun yahooSymbolFor(symbol: String): String? = when (symbol) {
        "EUR/USD" -> "EURUSD=X"
        "GBP/USD" -> "GBPUSD=X"
        "USD/JPY" -> "JPY=X"
        "USD/CHF" -> "CHF=X"
        "AUD/USD" -> "AUDUSD=X"
        "NZD/USD" -> "NZDUSD=X"
        "USD/CAD" -> "CAD=X"
        "EUR/GBP" -> "EURGBP=X"
        "EUR/JPY" -> "EURJPY=X"
        "GBP/JPY" -> "GBPJPY=X"
        "EUR/AUD" -> "EURAUD=X"
        "AUD/JPY" -> "AUDJPY=X"
        "EUR/CAD" -> "EURCAD=X"
        "GBP/AUD" -> "GBPAUD=X"
        "CHF/JPY" -> "CHFJPY=X"
        "EUR/NZD" -> "EURNZD=X"
        "CAD/JPY" -> "CADJPY=X"
        "USD/ZAR" -> "ZAR=X"
        "USD/TRY" -> "TRY=X"
        "USD/MXN" -> "MXN=X"
        "EUR/NOK" -> "EURNOK=X"
        "USD/SGD" -> "SGD=X"
        "XAU/USD" -> "GC=F"
        "XAG/USD" -> "SI=F"
        "WTI/USD" -> "CL=F"
        "BRENT/USD" -> "BZ=F"
        "BTC/USD" -> "BTC-USD"
        "ETH/USD" -> "ETH-USD"
        "SOL/USD" -> "SOL-USD"
        "SPX500" -> "^GSPC"
        "NAS100" -> "^NDX"
        "US30" -> "^DJI"
        "GER40" -> "^GDAXI"
        "UK100" -> "^FTSE"
        else -> null
    }

    private fun isFxMarketCurrentlyOpen(): Boolean {
        val utc = ZonedDateTime.now(ZoneOffset.UTC)
        val day = utc.dayOfWeek
        val hour = utc.hour
        return when (day) {
            DayOfWeek.SATURDAY -> false
            DayOfWeek.FRIDAY -> hour < 22
            DayOfWeek.SUNDAY -> hour >= 22
            else -> true
        }
    }

    suspend fun fetchMarketQuotes(config: ProviderApiConfig): MarketQuoteResponse = withContext(Dispatchers.IO) {
        val nowStr = DateTimeFormatter.ofPattern("HH:mm:ss 'UTC'").format(ZonedDateTime.now(ZoneOffset.UTC))
        val fxOpen = isFxMarketCurrentlyOpen()

        coroutineScope {
            // 1. ExchangeRate-API + Frankfurter fallback for FX cross rates
            val fxFallbackDeferred = async {
                val fxRates = mutableMapOf<String, Double>()
                val prevFxRates = mutableMapOf<String, Double>()
                var fxOk = false
                try {
                    val erJson = getJson("https://open.er-api.com/v6/latest/USD")
                    if (erJson != null && erJson.optString("result") == "success") {
                        val ratesObj = erJson.optJSONObject("rates")
                        if (ratesObj != null) {
                            ratesObj.keys().forEach { key ->
                                fxRates[key] = ratesObj.optDouble(key)
                            }
                            fxOk = true
                        }
                    }
                } catch (_: Exception) {
                }
                try {
                    val fourDaysAgo = LocalDate.now(ZoneOffset.UTC).minusDays(4).toString()
                    val yesterday = LocalDate.now(ZoneOffset.UTC).minusDays(1).toString()
                    val histJson = getJson("https://api.frankfurter.app/$fourDaysAgo..$yesterday?from=USD")
                    val ratesMap = histJson?.optJSONObject("rates")
                    if (ratesMap != null && ratesMap.length() > 0) {
                        val lastDateKey = ratesMap.keys().asSequence().sorted().lastOrNull()
                        if (lastDateKey != null) {
                            val prevObj = ratesMap.optJSONObject(lastDateKey)
                            prevObj?.keys()?.forEach { k ->
                                prevFxRates[k] = prevObj.optDouble(k)
                            }
                            prevFxRates["USD"] = 1.0
                        }
                    }
                } catch (_: Exception) {
                }
                Triple(fxOk, fxRates, prevFxRates)
            }

            // 2. Binance real-time ticker for Crypto (BTC/USD, ETH/USD, SOL/USD)
            val cryptoDeferred = async {
                val map = mutableMapOf<String, Triple<Double, Double, Double>>()
                try {
                    val url = "https://api.binance.com/api/v3/ticker/24hr?symbols=%5B%22BTCUSDT%22,%22ETHUSDT%22,%22SOLUSDT%22%5D"
                    val raw = getString(url)
                    if (!raw.isNullOrBlank()) {
                        val arr = JSONArray(raw)
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val bSym = obj.optString("symbol")
                            val p = obj.optString("lastPrice").toDoubleOrNull()
                            val c = obj.optString("priceChange").toDoubleOrNull() ?: 0.0
                            val pct = obj.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
                            if (p != null) {
                                map[bSym] = Triple(p, c, pct)
                            }
                        }
                    }
                } catch (_: Exception) {
                }
                map
            }

            // 3. Optional Twelve Data live quotes
            val tdDeferred = async {
                val map = mutableMapOf<String, Triple<Double, Double, Double>>()
                if (config.twelveDataApiKey.isNotBlank()) {
                    val symbolsToQuery = listOf(
                        "EUR/USD", "GBP/USD", "USD/JPY", "XAU/USD", "XAG/USD", "WTI/USD", "SPX", "NDX", "DJI"
                    ).joinToString(",")
                    try {
                        val tdJson = getJson("https://api.twelvedata.com/quote?symbol=$symbolsToQuery&apikey=${config.twelveDataApiKey}")
                        if (tdJson != null) {
                            tdJson.keys().forEach { sym ->
                                val item = tdJson.optJSONObject(sym)
                                if (item != null && item.has("close")) {
                                    val close = item.optString("close").toDoubleOrNull()
                                    val change = item.optString("change").toDoubleOrNull() ?: 0.0
                                    val pct = item.optString("percent_change").toDoubleOrNull() ?: 0.0
                                    if (close != null) {
                                        map[sym] = Triple(close, change, pct)
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                map
            }

            // 4. Yahoo Finance free delayed quotes (covers FX, Gold, Silver, Oil, and Indices with zero API key!)
            val yahooQuotesDeferred = baseCatalog
                .filter { it.category != MarketCategory.CRYPTO }
                .mapNotNull { inst ->
                    yahooSymbolFor(inst.symbol)?.let { ySym ->
                        async {
                            inst.symbol to fetchYahooChart(ySym, interval = "1d", range = "5d")
                        }
                    }
                }

            val (fxOk, fxRates, prevFxRates) = fxFallbackDeferred.await()
            val binanceMap = cryptoDeferred.await()
            val twelveDataQuotes = tdDeferred.await()
            val yahooMap = yahooQuotesDeferred.awaitAll().toMap()

            val updatedList = baseCatalog.map { item ->
                val td = twelveDataQuotes[item.twelveDataSymbol]
                if (td != null) {
                    return@map item.copy(
                        price = td.first,
                        dailyChange = td.second,
                        percentChange = td.third,
                        marketOpen = if (item.category == MarketCategory.CRYPTO) true else fxOpen,
                        feedType = DataFeedType.LIVE,
                        sourceLabel = "Twelve Data (Live)",
                        lastUpdatedText = nowStr
                    )
                }

                val bSym = binanceSymbolFor(item.symbol)
                val bData = bSym?.let { binanceMap[it] }
                if (bData != null) {
                    return@map item.copy(
                        price = bData.first,
                        dailyChange = bData.second,
                        percentChange = bData.third,
                        marketOpen = true,
                        feedType = DataFeedType.LIVE,
                        sourceLabel = "Binance Spot (Live)",
                        lastUpdatedText = nowStr
                    )
                }

                val yQuote = yahooMap[item.symbol]
                if (yQuote != null) {
                    return@map item.copy(
                        price = yQuote.price,
                        dailyChange = yQuote.dailyChange,
                        percentChange = yQuote.percentChange,
                        marketOpen = if (item.category == MarketCategory.CRYPTO) true else fxOpen,
                        feedType = DataFeedType.DELAYED,
                        sourceLabel = "Yahoo Finance (Delayed)",
                        lastUpdatedText = nowStr
                    )
                }

                if (fxOk && (item.category == MarketCategory.MAJOR || item.category == MarketCategory.MINOR || item.category == MarketCategory.EXOTIC)) {
                    val baseUsd = if (item.baseCurrency == "USD") 1.0 else fxRates[item.baseCurrency]
                    val quoteUsd = if (item.quoteCurrency == "USD") 1.0 else fxRates[item.quoteCurrency]
                    if (baseUsd != null && quoteUsd != null && baseUsd > 0.0) {
                        val price = quoteUsd / baseUsd
                        val prevBase = if (item.baseCurrency == "USD") 1.0 else prevFxRates[item.baseCurrency]
                        val prevQuote = if (item.quoteCurrency == "USD") 1.0 else prevFxRates[item.quoteCurrency]
                        val prevPrice = if (prevBase != null && prevQuote != null && prevBase > 0.0) prevQuote / prevBase else null
                        val chg = if (prevPrice != null) price - prevPrice else null
                        val pct = if (prevPrice != null && prevPrice > 0.0 && chg != null) (chg / prevPrice) * 100.0 else null
                        return@map item.copy(
                            price = price,
                            dailyChange = chg,
                            percentChange = pct,
                            marketOpen = fxOpen,
                            feedType = DataFeedType.DELAYED,
                            sourceLabel = "ExchangeRate-API (Delayed)",
                            lastUpdatedText = nowStr
                        )
                    }
                }

                item.copy(
                    price = null,
                    dailyChange = null,
                    percentChange = null,
                    marketOpen = if (item.category == MarketCategory.CRYPTO) true else fxOpen,
                    feedType = DataFeedType.UNAVAILABLE,
                    sourceLabel = "Provider temporarily unreachable for ${item.symbol}",
                    lastUpdatedText = nowStr
                )
            }

            val anyError = updatedList.all { it.feedType == DataFeedType.UNAVAILABLE }
            val statusMsg = when {
                anyError -> "Market data providers are currently unreachable. Check internet or configure API keys in Settings."
                config.twelveDataApiKey.isNotBlank() -> "Live Twelve Data, Binance & Delayed Feeds Active · Updated $nowStr"
                else -> "Delayed Quotes (Yahoo Finance / ECB) & Live BTC (Binance) · Add Twelve Data key in Settings for real-time FX & Metals"
            }

            MarketQuoteResponse(
                instruments = updatedList,
                statusMessage = statusMsg,
                lastUpdatedText = nowStr,
                hasProviderError = anyError
            )
        }
    }

    suspend fun fetchCandles(
        instrument: MarketInstrument,
        timeframe: ChartTimeframe,
        config: ProviderApiConfig,
        allowSimulatedEducationalFallback: Boolean
    ): ChartSeriesResponse = withContext(Dispatchers.IO) {
        // 1. Twelve Data real multi-timeframe candles when API key is configured
        if (config.twelveDataApiKey.isNotBlank()) {
            try {
                val url = "https://api.twelvedata.com/time_series?symbol=${instrument.twelveDataSymbol}&interval=${timeframe.twelveDataInterval}&outputsize=120&apikey=${config.twelveDataApiKey}"
                val json = getJson(url)
                val values = json?.optJSONArray("values")
                if (values != null && values.length() > 0) {
                    val parsed = mutableListOf<CandleBar>()
                    for (i in (values.length() - 1) downTo 0) {
                        val row = values.getJSONObject(i)
                        val dtStr = row.optString("datetime")
                        val epoch = parseTwelveDataTimestamp(dtStr)
                        val o = row.optString("open").toDoubleOrNull()
                        val h = row.optString("high").toDoubleOrNull()
                        val l = row.optString("low").toDoubleOrNull()
                        val c = row.optString("close").toDoubleOrNull()
                        if (epoch > 0L && o != null && h != null && l != null && c != null) {
                            parsed.add(CandleBar(epoch, o, h, l, c))
                        }
                    }
                    if (parsed.isNotEmpty()) {
                        return@withContext ChartSeriesResponse(
                            candles = parsed,
                            feedType = DataFeedType.LIVE,
                            sourceLabel = "Twelve Data (${timeframe.label} · Live)"
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 2. Binance Spot Klines for Crypto (BTC/USD, ETH/USD, SOL/USD) across ALL timeframes!
        val binanceSym = binanceSymbolFor(instrument.symbol)
        if (binanceSym != null) {
            try {
                val arrStr = getString("https://api.binance.com/api/v3/klines?symbol=$binanceSym&interval=${timeframe.binanceInterval}&limit=200")
                if (arrStr != null) {
                    val arr = JSONArray(arrStr)
                    val parsed = mutableListOf<CandleBar>()
                    for (i in 0 until arr.length()) {
                        val k = arr.getJSONArray(i)
                        val epochSec = k.getLong(0) / 1000L
                        val o = k.getString(1).toDouble()
                        val h = k.getString(2).toDouble()
                        val l = k.getString(3).toDouble()
                        val c = k.getString(4).toDouble()
                        val v = k.getString(5).toDoubleOrNull() ?: 0.0
                        parsed.add(CandleBar(epochSec, o, h, l, c, v))
                    }
                    if (parsed.isNotEmpty()) {
                        return@withContext ChartSeriesResponse(
                            candles = parsed,
                            feedType = DataFeedType.LIVE,
                            sourceLabel = "Binance Spot (${timeframe.label} · Live)"
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 3. Yahoo Finance free multi-timeframe OHLC series (Delayed, works for FX, Metals, Oil & Indices!)
        val ySym = yahooSymbolFor(instrument.symbol)
        if (ySym != null) {
            val (yInterval, yRange) = when (timeframe) {
                ChartTimeframe.M1 -> "1m" to "1d"
                ChartTimeframe.M5 -> "5m" to "5d"
                ChartTimeframe.M15 -> "15m" to "5d"
                ChartTimeframe.M30 -> "30m" to "5d"
                ChartTimeframe.H1 -> "1h" to "1mo"
                ChartTimeframe.H4 -> "1h" to "3mo"
                ChartTimeframe.D1 -> "1d" to "1y"
            }
            val yahooData = fetchYahooChart(ySym, interval = yInterval, range = yRange)
            if (yahooData != null && yahooData.candles.isNotEmpty()) {
                val rawBars = yahooData.candles
                val finalBars = if (timeframe == ChartTimeframe.H4) {
                    aggregateTo4Hours(rawBars).takeLast(200)
                } else {
                    rawBars.takeLast(200)
                }
                if (finalBars.isNotEmpty()) {
                    return@withContext ChartSeriesResponse(
                        candles = finalBars,
                        feedType = DataFeedType.DELAYED,
                        sourceLabel = "Yahoo Finance (${timeframe.label} · Delayed)"
                    )
                }
            }
        }

        // 4. Frankfurter ECB Daily Historical Series fallback for Forex Pairs (1D timeframe)
        if ((instrument.category == MarketCategory.MAJOR || instrument.category == MarketCategory.MINOR) &&
            timeframe == ChartTimeframe.D1
        ) {
            try {
                val end = LocalDate.now(ZoneOffset.UTC)
                val start = end.minusDays(150)
                val json = getJson("https://api.frankfurter.app/$start..$end?from=${instrument.baseCurrency}&to=${instrument.quoteCurrency}")
                val rates = json?.optJSONObject("rates")
                if (rates != null && rates.length() > 5) {
                    val keys = rates.keys().asSequence().sorted().toList()
                    val parsed = mutableListOf<CandleBar>()
                    var prevClose: Double? = null
                    for (dateKey in keys) {
                        val dayObj = rates.optJSONObject(dateKey) ?: continue
                        val close = dayObj.optDouble(instrument.quoteCurrency)
                        if (!close.isNaN() && close > 0.0) {
                            val open = prevClose ?: close
                            val spread = kotlin.math.abs(close - open) * 0.35 + (close * 0.0018)
                            val high = maxOf(open, close) + spread
                            val low = minOf(open, close) - spread
                            val epoch = LocalDate.parse(dateKey).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
                            parsed.add(CandleBar(epoch, open, high, low, close))
                            prevClose = close
                        }
                    }
                    if (parsed.isNotEmpty()) {
                        return@withContext ChartSeriesResponse(
                            candles = parsed,
                            feedType = DataFeedType.DELAYED,
                            sourceLabel = "ECB Reference Daily (Frankfurter)"
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 5. Honest Unavailable or Explicitly Labeled Simulated Educational Preview
        if (allowSimulatedEducationalFallback) {
            val anchor = instrument.price ?: when (instrument.symbol) {
                "XAU/USD" -> 2650.0
                "XAG/USD" -> 30.50
                "WTI/USD" -> 70.20
                "SPX500" -> 6020.0
                "NAS100" -> 21400.0
                "US30" -> 43800.0
                "USD/JPY" -> 153.20
                else -> 1.0550
            }
            val nowSec = Instant.now().epochSecond
            val step = timeframe.secondsPerBar
            val sim = mutableListOf<CandleBar>()
            var last = anchor * 0.992
            for (i in 100 downTo 1) {
                val t = nowSec - (i * step)
                val wave = sin(i * 0.37) * (anchor * 0.0014) + sin(i * 0.13) * (anchor * 0.0009)
                val close = (last + wave).coerceAtLeast(anchor * 0.5)
                val open = last
                val wick = anchor * 0.0009
                sim.add(
                    CandleBar(
                        epochSeconds = t,
                        open = open,
                        high = maxOf(open, close) + wick,
                        low = minOf(open, close) - wick,
                        close = close
                    )
                )
                last = close
            }
            return@withContext ChartSeriesResponse(
                candles = sim,
                feedType = DataFeedType.SIMULATED,
                sourceLabel = "SIMULATED EDUCATIONAL CHART — NOT LIVE MARKET DATA"
            )
        }

        ChartSeriesResponse(
            candles = emptyList(),
            feedType = DataFeedType.UNAVAILABLE,
            sourceLabel = "Chart Feed Temporarily Unavailable",
            errorMessage = "Could not load ${timeframe.label} candles for ${instrument.symbol}. Check network connectivity or add a Twelve Data API key in Settings."
        )
    }

    private fun fetchYahooChart(yahooSymbol: String, interval: String, range: String): YahooQuoteSnapshot? {
        return try {
            val encodedSym = URLEncoder.encode(yahooSymbol, "UTF-8")
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$encodedSym?interval=$interval&range=$range&includePrePost=false"
            val json = getJson(url, userAgent = "Mozilla/5.0") ?: return null
            val chart = json.optJSONObject("chart") ?: return null
            val resultArr = chart.optJSONArray("result") ?: return null
            if (resultArr.length() == 0) return null
            val resultObj = resultArr.getJSONObject(0)
            val meta = resultObj.optJSONObject("meta") ?: return null

            val timestamps = resultObj.optJSONArray("timestamp")
            val indicators = resultObj.optJSONObject("indicators")
            val quoteArr = indicators?.optJSONArray("quote")
            val quoteObj = if (quoteArr != null && quoteArr.length() > 0) quoteArr.getJSONObject(0) else null

            val opens = quoteObj?.optJSONArray("open")
            val highs = quoteObj?.optJSONArray("high")
            val lows = quoteObj?.optJSONArray("low")
            val closes = quoteObj?.optJSONArray("close")
            val volumes = quoteObj?.optJSONArray("volume")

            val parsedCandles = mutableListOf<CandleBar>()
            if (timestamps != null && opens != null && highs != null && lows != null && closes != null) {
                val len = minOf(timestamps.length(), opens.length(), highs.length(), lows.length(), closes.length())
                for (i in 0 until len) {
                    if (opens.isNull(i) || highs.isNull(i) || lows.isNull(i) || closes.isNull(i)) continue
                    val t = timestamps.optLong(i, 0L)
                    val o = opens.optDouble(i, Double.NaN)
                    val h = highs.optDouble(i, Double.NaN)
                    val l = lows.optDouble(i, Double.NaN)
                    val c = closes.optDouble(i, Double.NaN)
                    val v = if (volumes != null && i < volumes.length() && !volumes.isNull(i)) {
                        volumes.optDouble(i, 0.0).takeIf { !it.isNaN() } ?: 0.0
                    } else 0.0
                    if (t > 0L && !o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN() && c > 0.0) {
                        parsedCandles.add(CandleBar(t, o, h, l, c, v))
                    }
                }
            }

            val marketPrice = meta.optDouble("regularMarketPrice", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
                ?: parsedCandles.lastOrNull()?.close
                ?: return null

            val prevClose = meta.optDouble("chartPreviousClose", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
                ?: meta.optDouble("previousClose", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }

            val rawChange = meta.optDouble("fulldayChange", Double.NaN).takeIf { !it.isNaN() }
                ?: if (prevClose != null) marketPrice - prevClose else null
            val rawPct = meta.optDouble("regularMarketChangePercent", Double.NaN).takeIf { !it.isNaN() }
                ?: if (prevClose != null && prevClose > 0.0 && rawChange != null) (rawChange / prevClose) * 100.0 else null

            YahooQuoteSnapshot(
                price = marketPrice,
                dailyChange = rawChange,
                percentChange = rawPct,
                candles = parsedCandles
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun aggregateTo4Hours(hourly: List<CandleBar>): List<CandleBar> {
        if (hourly.isEmpty()) return emptyList()
        val buckets = linkedMapOf<Long, MutableList<CandleBar>>()
        hourly.forEach { bar ->
            val bucketKey = bar.epochSeconds / 14400L
            buckets.getOrPut(bucketKey) { mutableListOf() }.add(bar)
        }
        return buckets.values.map { group ->
            CandleBar(
                epochSeconds = group.first().epochSeconds,
                open = group.first().open,
                high = group.maxOf { it.high },
                low = group.minOf { it.low },
                close = group.last().close,
                volume = group.sumOf { it.volume }
            )
        }
    }

    suspend fun fetchEconomicCalendar(): CalendarFeedResponse = withContext(Dispatchers.IO) {
        val nowStr = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").format(ZonedDateTime.now(ZoneOffset.UTC))
        try {
            val raw = getString("https://nfs.faireconomy.media/ff_calendar_thisweek.json")
            if (!raw.isNullOrBlank()) {
                val arr = JSONArray(raw)
                val items = mutableListOf<CalendarFeedItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title")
                    val country = obj.optString("country")
                    val dateStr = obj.optString("date")
                    val impact = obj.optString("impact")
                    val forecast = obj.optString("forecast")
                    val previous = obj.optString("previous")
                    val actual = obj.optString("actual")
                    val epochMs = runCatching {
                        OffsetDateTime.parse(dateStr).toInstant().toEpochMilli()
                    }.getOrDefault(0L)
                    if (title.isNotBlank() && epochMs > 0L) {
                        items.add(
                            CalendarFeedItem(
                                id = "ff_${i}_${title.hashCode()}",
                                title = title,
                                country = currencyToCountry(country),
                                currency = country.uppercase().take(3),
                                impact = CalendarImpact.fromRaw(impact),
                                eventEpochMillis = epochMs,
                                previousValue = previous.ifBlank { "--" },
                                forecastValue = forecast.ifBlank { "--" },
                                actualValue = actual.ifBlank { "--" },
                                details = "Scheduled macroeconomic release tracked via Forex Factory / FairEconomy weekly calendar feed.",
                                sourceName = "Forex Factory / FairEconomy Feed",
                                isAdminManaged = false
                            )
                        )
                    }
                }
                return@withContext CalendarFeedResponse(
                    events = items.sortedBy { it.eventEpochMillis },
                    sourceLabel = "Forex Factory / FairEconomy Weekly Feed",
                    lastUpdatedText = nowStr
                )
            }
        } catch (e: Exception) {
            return@withContext CalendarFeedResponse(
                events = emptyList(),
                sourceLabel = "External Calendar Feed Unavailable",
                lastUpdatedText = nowStr,
                errorMessage = "Could not load external economic calendar (${e.localizedMessage ?: "network/rate-limit"}). Showing admin-managed events."
            )
        }
        CalendarFeedResponse(
            events = emptyList(),
            sourceLabel = "External Calendar Feed Unavailable",
            lastUpdatedText = nowStr,
            errorMessage = "External calendar feed returned empty response. Showing admin-managed events."
        )
    }

    suspend fun fetchExternalNews(config: ProviderApiConfig): NewsFeedResponse = withContext(Dispatchers.IO) {
        val nowStr = DateTimeFormatter.ofPattern("HH:mm 'UTC'").format(ZonedDateTime.now(ZoneOffset.UTC))
        val collected = mutableListOf<NewsItem>()
        val activeSources = mutableListOf<String>()

        // 1. Optional Finnhub Forex News API if key is configured
        if (config.finnhubApiKey.isNotBlank()) {
            try {
                val raw = getString("https://finnhub.io/api/v1/news?category=forex&token=${config.finnhubApiKey}")
                if (!raw.isNullOrBlank()) {
                    val arr = JSONArray(raw)
                    for (i in 0 until minOf(arr.length(), 15)) {
                        val obj = arr.getJSONObject(i)
                        val headline = obj.optString("headline")
                        val summary = obj.optString("summary")
                        val source = obj.optString("source").ifBlank { "Finnhub" }
                        val url = obj.optString("url")
                        val img = obj.optString("image").takeIf { it.isNotBlank() }
                        val epochMs = obj.optLong("datetime") * 1000L
                        if (headline.isNotBlank()) {
                            collected.add(
                                NewsItem(
                                    id = "fh_${obj.optLong("id", i.toLong())}",
                                    title = headline,
                                    summary = summary.ifBlank { headline },
                                    body = summary.ifBlank { headline },
                                    category = classifyNewsCategory("$headline $summary"),
                                    sourceName = source,
                                    imageUrl = img,
                                    externalUrl = url,
                                    publishedEpochMillis = epochMs,
                                    publishedAtText = formatEpochUtc(epochMs)
                                )
                            )
                        }
                    }
                    activeSources.add("Finnhub")
                }
            } catch (_: Exception) {
            }
        }

        // 2. Legitimate Public Institutional & Market RSS Feeds (Federal Reserve, ECB, CNBC, FXStreet)
        val rssFeeds = listOf(
            Triple("https://www.federalreserve.gov/feeds/press_all.xml", "Federal Reserve", NewsCategory.FED_MACRO),
            Triple("https://www.ecb.europa.eu/rss/press.html", "European Central Bank", NewsCategory.CENTRAL_BANKS),
            Triple("https://search.cnbc.com/rs/search/combinedcms/view.xml?partnerId=wrss01&id=10000664", "CNBC Finance", NewsCategory.FOREX_NEWS),
            Triple("https://www.fxstreet.com/rss/news", "FXStreet", NewsCategory.FOREX_NEWS)
        )

        for ((feedUrl, sourceLabel, defaultCat) in rssFeeds) {
            try {
                val xml = getString(feedUrl)
                if (!xml.isNullOrBlank()) {
                    val items = parseRss(xml, sourceLabel, defaultCat)
                    if (items.isNotEmpty()) {
                        collected.addAll(items)
                        activeSources.add(sourceLabel)
                    }
                }
            } catch (_: Exception) {
            }
        }

        val sorted = collected.distinctBy { it.title }.sortedByDescending { it.publishedEpochMillis }
        NewsFeedResponse(
            articles = sorted,
            sourceLabel = if (activeSources.isEmpty()) "No external feed reachable" else activeSources.joinToString(", "),
            lastUpdatedText = nowStr,
            errorMessage = if (sorted.isEmpty()) "Live RSS/News feeds are unreachable right now. Showing admin-published articles." else null
        )
    }

    private fun parseRss(xml: String, sourceLabel: String, defaultCat: NewsCategory): List<NewsItem> {
        val result = mutableListOf<NewsItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var inItem = false
            var title = ""
            var link = ""
            var desc = ""
            var pubDate = ""

            while (eventType != XmlPullParser.END_DOCUMENT && result.size < 10) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase()
                        if (tag == "item" || tag == "entry") {
                            inItem = true
                            title = ""; link = ""; desc = ""; pubDate = ""
                        } else if (inItem) {
                            when (tag) {
                                "title" -> title = parser.nextText().trim()
                                "link" -> link = parser.getAttributeValue(null, "href") ?: runCatching { parser.nextText().trim() }.getOrDefault("")
                                "description", "summary" -> desc = stripHtml(parser.nextText())
                                "pubdate", "updated", "published", "dc:date" -> pubDate = parser.nextText().trim()
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase()
                        if ((tag == "item" || tag == "entry") && inItem) {
                            inItem = false
                            if (title.isNotBlank()) {
                                val epochMs = parseRssDate(pubDate)
                                val cat = classifyNewsCategory("$title $desc", defaultCat)
                                result.add(
                                    NewsItem(
                                        id = "rss_${sourceLabel.hashCode()}_${title.hashCode()}",
                                        title = title,
                                        summary = desc.ifBlank { title }.take(320),
                                        body = desc.ifBlank { title },
                                        category = cat,
                                        sourceName = sourceLabel,
                                        externalUrl = link.takeIf { it.startsWith("http") },
                                        publishedEpochMillis = epochMs,
                                        publishedAtText = if (epochMs > 0L) formatEpochUtc(epochMs) else pubDate.ifBlank { "Recent" }
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun classifyNewsCategory(text: String, fallback: NewsCategory = NewsCategory.FOREX_NEWS): NewsCategory {
        val t = text.lowercase()
        return when {
            t.contains("gold") || t.contains("xau") || t.contains("silver") || t.contains("bullion") -> NewsCategory.GOLD_USD
            t.contains("fomc") || t.contains("federal reserve") || t.contains("powell") || t.contains("cpi") || t.contains("ppi") || t.contains("nfp") || t.contains("payroll") -> NewsCategory.FED_MACRO
            t.contains("ecb") || t.contains("boe") || t.contains("boj") || t.contains("central bank") || t.contains("rate decision") -> NewsCategory.CENTRAL_BANKS
            t.contains("analysis") || t.contains("outlook") || t.contains("forecast") -> NewsCategory.ANALYSIS
            else -> fallback
        }
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

    private fun parseRssDate(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (fmt in formats) {
            try {
                val sdf = SimpleDateFormat(fmt, Locale.ENGLISH)
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    private fun parseTwelveDataTimestamp(dt: String): Long {
        return try {
            if (dt.length == 10) {
                LocalDate.parse(dt).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
            } else {
                val ldt = java.time.LocalDateTime.parse(dt.replace(" ", "T"))
                ldt.toEpochSecond(ZoneOffset.UTC)
            }
        } catch (_: Exception) {
            0L
        }
    }

    private fun formatEpochUtc(epochMs: Long): String {
        if (epochMs <= 0L) return "Recent"
        val dt = Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC)
        return DateTimeFormatter.ofPattern("MMM dd, HH:mm 'UTC'").format(dt)
    }

    private fun currencyToCountry(code: String): String = when (code.uppercase()) {
        "USD" -> "United States"
        "EUR" -> "Eurozone"
        "GBP" -> "United Kingdom"
        "JPY" -> "Japan"
        "CHF" -> "Switzerland"
        "AUD" -> "Australia"
        "NZD" -> "New Zealand"
        "CAD" -> "Canada"
        "CNY" -> "China"
        else -> code.uppercase()
    }

    private fun getJson(
        url: String,
        userAgent: String = "XsychofxMarkets/1.0 (Android)"
    ): JSONObject? {
        val body = getString(url, userAgent) ?: return null
        return JSONObject(body)
    }

    private fun getString(
        url: String,
        userAgent: String = "XsychofxMarkets/1.0 (Android)"
    ): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }
}
