package com.example.data.firebase

import android.util.Log
import com.example.data.model.CalendarFeedItem
import com.example.data.model.CandleBar
import com.example.data.model.ChartTimeframe
import com.example.data.model.MarketInstrument
import com.example.data.model.NewsItem
import com.example.domain.TradingCalculators
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiMarketBrief(
    val symbol: String,
    val timeframeLabel: String,
    val bias: String,
    val confidence: String,
    val summary: String,
    val keyLevels: String,
    val catalysts: String,
    val riskNote: String
)

data class AiChatTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class GeminiAnalystService {

    companion object {
        private const val TAG = "GeminiAnalyst"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private val sharedSystemInstruction = content {
        text(
            "You are the Xsychofx Markets institutional FX, commodities, crypto, and macro analyst. " +
                "Provide concise, objective technical and macroeconomic analysis grounded strictly in the market telemetry, " +
                "candle levels, calendar releases, and headlines provided in the prompt. Never fabricate live quotes or news, " +
                "and remind users that commentary is educational market analysis rather than personalized financial advice."
        )
    }

    private val briefSchema = Schema.obj(
        properties = mapOf(
            "bias" to Schema.enumeration(
                values = listOf("BULLISH", "BEARISH", "NEUTRAL"),
                description = "Directional technical and macro bias for the instrument"
            ),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Analyst confidence based on structure clarity and catalyst alignment"
            ),
            "summary" to Schema.string(description = "2-3 sentence synthesis of current price action and macro context"),
            "keyLevels" to Schema.string(description = "Key support, resistance, equilibrium, and liquidity zones to watch"),
            "catalysts" to Schema.string(description = "Relevant economic calendar releases and macro news drivers"),
            "riskNote" to Schema.string(description = "Short educational risk management and invalidation reminder")
        )
    )

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun structuredBriefConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = briefSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val primaryBriefModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredBriefConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackBriefModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredBriefConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStructuredBrief(
        instrument: MarketInstrument,
        timeframe: ChartTimeframe,
        candles: List<CandleBar>,
        upcomingEvents: List<CalendarFeedItem>,
        recentNews: List<NewsItem>
    ): AiMarketBrief {
        val prompt = buildContextPrompt(
            instrument = instrument,
            timeframe = timeframe,
            candles = candles,
            upcomingEvents = upcomingEvents,
            recentNews = recentNews
        ) + "\nAnalyze ${instrument.symbol} (${instrument.displayName}) on the ${timeframe.label} timeframe and populate all schema fields."

        val rawJson = runWithFallback(
            primary = primaryBriefModel,
            fallback = fallbackBriefModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model returned an empty structured response.")
        }

        val json = JSONObject(rawJson)
        return AiMarketBrief(
            symbol = instrument.symbol,
            timeframeLabel = timeframe.label,
            bias = json.optString("bias", "NEUTRAL"),
            confidence = json.optString("confidence", "MEDIUM"),
            summary = json.getString("summary"),
            keyLevels = json.getString("keyLevels"),
            catalysts = json.getString("catalysts"),
            riskNote = json.getString("riskNote")
        )
    }

    suspend fun streamAnalystReply(
        historyTurns: List<AiChatTurn>,
        userMessage: String,
        instruments: List<MarketInstrument>,
        activeInstrument: MarketInstrument,
        timeframe: ChartTimeframe,
        candles: List<CandleBar>,
        upcomingEvents: List<CalendarFeedItem>,
        recentNews: List<NewsItem>,
        onPartialUpdate: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = historyTurns
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(12)
            .map { turn ->
                content(role = if (turn.isUser) "user" else "model") {
                    text(turn.text)
                }
            }

        val marketContextHeader = buildString {
            appendLine("[Live/Delayed Terminal Context]")
            appendLine(
                buildContextPrompt(
                    instrument = activeInstrument,
                    timeframe = timeframe,
                    candles = candles,
                    upcomingEvents = upcomingEvents,
                    recentNews = recentNews
                )
            )
            val snapshotSummary = instruments.filter { it.price != null }.take(8).joinToString(" | ") { inst ->
                "${inst.symbol}: ${TradingCalculators.formatPrice(inst.price, inst.precision)} (${inst.feedType.badge})"
            }
            if (snapshotSummary.isNotBlank()) {
                appendLine("Market Snapshot: $snapshotSummary")
            }
            appendLine()
            append("User Question: $userMessage")
        }

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(marketContextHeader).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialUpdate(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    private fun buildContextPrompt(
        instrument: MarketInstrument,
        timeframe: ChartTimeframe,
        candles: List<CandleBar>,
        upcomingEvents: List<CalendarFeedItem>,
        recentNews: List<NewsItem>
    ): String = buildString {
        appendLine("Active Instrument: ${instrument.symbol} (${instrument.displayName})")
        appendLine("Latest Quote: ${TradingCalculators.formatPrice(instrument.price, instrument.precision)} · Feed: ${instrument.sourceLabel}")
        if (candles.isNotEmpty()) {
            val high = candles.maxOf { it.high }
            val low = candles.minOf { it.low }
            val latest = candles.last()
            val prev = candles.first()
            appendLine(
                "Chart ($timeframe · ${candles.size} bars): Open=${TradingCalculators.formatPrice(prev.open, instrument.precision)}, " +
                    "Range High=${TradingCalculators.formatPrice(high, instrument.precision)}, " +
                    "Range Low=${TradingCalculators.formatPrice(low, instrument.precision)}, " +
                    "Last Close=${TradingCalculators.formatPrice(latest.close, instrument.precision)}"
            )
        }
        val relevantEvents = upcomingEvents
            .filter { it.currency == instrument.baseCurrency || it.currency == instrument.quoteCurrency || it.impact.name == "HIGH" }
            .take(5)
        if (relevantEvents.isNotEmpty()) {
            appendLine("Upcoming Macro Events:")
            relevantEvents.forEach { ev ->
                appendLine("- [${ev.currency} ${ev.impact.label}] ${ev.title} (Forecast: ${ev.forecastValue}, Prev: ${ev.previousValue})")
            }
        }
        val topNews = recentNews.take(4)
        if (topNews.isNotEmpty()) {
            appendLine("Recent Headlines:")
            topNews.forEach { n ->
                appendLine("- (${n.sourceName}) ${n.title}")
            }
        }
    }
}
