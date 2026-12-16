package com.example.domain

import com.example.data.model.CandleBar
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class BollingerSeries(
    val upper: List<Double?>,
    val mid: List<Double?>,
    val lower: List<Double?>
)

data class SarPoint(
    val value: Double,
    val isBullish: Boolean
)

data class IchimokuSeries(
    val tenkan: List<Double?>,
    val kijun: List<Double?>,
    val senkouA: List<Double?>,
    val senkouB: List<Double?>,
    val chikou: List<Double?>
)

data class MacdSeries(
    val macd: List<Double?>,
    val signal: List<Double?>,
    val hist: List<Double?>
)

data class StochasticSeries(
    val kLine: List<Double?>,
    val dLine: List<Double?>
)

data class FvgZone(
    val startIdx: Int,
    val topPrice: Double,
    val bottomPrice: Double,
    val isBullish: Boolean
)

data class StructureEvent(
    val index: Int,
    val price: Double,
    val label: String,
    val isBullish: Boolean
)

data class SmcAnalysis(
    val support: Double,
    val resistance: Double,
    val bullObLow: Double,
    val bullObHigh: Double,
    val bearObLow: Double,
    val bearObHigh: Double,
    val fvgZones: List<FvgZone>,
    val structureEvents: List<StructureEvent>
)

object TechnicalIndicators {

    fun computeSma(candles: List<CandleBar>, period: Int): List<Double?> {
        val out = MutableList<Double?>(candles.size) { null }
        if (period <= 0 || candles.size < period) return out
        var sum = 0.0
        for (i in candles.indices) {
            sum += candles[i].close
            if (i >= period) sum -= candles[i - period].close
            if (i >= period - 1) out[i] = sum / period
        }
        return out
    }

    fun computeEma(candles: List<CandleBar>, period: Int): List<Double?> {
        val out = MutableList<Double?>(candles.size) { null }
        if (period <= 0 || candles.size < period) return out
        val k = 2.0 / (period + 1)
        var sum = 0.0
        for (i in 0 until period) {
            sum += candles[i].close
        }
        var ema = sum / period
        out[period - 1] = ema
        for (i in period until candles.size) {
            ema = candles[i].close * k + ema * (1.0 - k)
            out[i] = ema
        }
        return out
    }

    fun computeBollinger(candles: List<CandleBar>, period: Int = 20, mult: Double = 2.0): BollingerSeries {
        val up = MutableList<Double?>(candles.size) { null }
        val mid = MutableList<Double?>(candles.size) { null }
        val low = MutableList<Double?>(candles.size) { null }
        if (period <= 0 || candles.size < period) return BollingerSeries(up, mid, low)
        for (i in period - 1 until candles.size) {
            var sum = 0.0
            for (j in 0 until period) sum += candles[i - j].close
            val mean = sum / period
            var sq = 0.0
            for (j in 0 until period) {
                val d = candles[i - j].close - mean
                sq += d * d
            }
            val std = sqrt(sq / period)
            mid[i] = mean
            up[i] = mean + mult * std
            low[i] = mean - mult * std
        }
        return BollingerSeries(up, mid, low)
    }

    fun computeParabolicSar(
        candles: List<CandleBar>,
        step: Double = 0.02,
        maxAf: Double = 0.20
    ): List<SarPoint?> {
        val out = MutableList<SarPoint?>(candles.size) { null }
        if (candles.size < 3) return out

        var isUp = candles[1].close >= candles[0].close
        var af = step
        var ep = if (isUp) max(candles[0].high, candles[1].high) else min(candles[0].low, candles[1].low)
        var sar = if (isUp) min(candles[0].low, candles[1].low) else max(candles[0].high, candles[1].high)

        out[1] = SarPoint(sar, isUp)

        for (i in 2 until candles.size) {
            val bar = candles[i]
            val prev1 = candles[i - 1]
            val prev2 = candles[i - 2]

            var nextSar = sar + af * (ep - sar)
            if (isUp) {
                nextSar = min(nextSar, min(prev1.low, prev2.low))
                if (bar.low < nextSar) {
                    isUp = false
                    nextSar = max(ep, bar.high)
                    ep = bar.low
                    af = step
                } else {
                    if (bar.high > ep) {
                        ep = bar.high
                        af = min(af + step, maxAf)
                    }
                }
            } else {
                nextSar = max(nextSar, max(prev1.high, prev2.high))
                if (bar.high > nextSar) {
                    isUp = true
                    nextSar = min(ep, bar.low)
                    ep = bar.high
                    af = step
                } else {
                    if (bar.low < ep) {
                        ep = bar.low
                        af = min(af + step, maxAf)
                    }
                }
            }
            sar = nextSar
            out[i] = SarPoint(sar, isUp)
        }
        return out
    }

    fun computeIchimoku(candles: List<CandleBar>): IchimokuSeries {
        val n = candles.size
        val tenkan = MutableList<Double?>(n) { null }
        val kijun = MutableList<Double?>(n) { null }
        val rawSenkouA = MutableList<Double?>(n) { null }
        val rawSenkouB = MutableList<Double?>(n) { null }
        val senkouA = MutableList<Double?>(n) { null }
        val senkouB = MutableList<Double?>(n) { null }
        val chikou = MutableList<Double?>(n) { null }

        fun midpoint(endIdx: Int, period: Int): Double? {
            if (endIdx < period - 1) return null
            var hi = -Double.MAX_VALUE
            var lo = Double.MAX_VALUE
            for (j in (endIdx - period + 1)..endIdx) {
                hi = max(hi, candles[j].high)
                lo = min(lo, candles[j].low)
            }
            return (hi + lo) / 2.0
        }

        for (i in 0 until n) {
            val t = midpoint(i, 9)
            val k = midpoint(i, 26)
            tenkan[i] = t
            kijun[i] = k
            if (t != null && k != null) {
                rawSenkouA[i] = (t + k) / 2.0
            }
            rawSenkouB[i] = midpoint(i, 52)
        }

        // Standard MT4/MT5 26-bar forward shift for Kumo (Senkou A & B) and 26-bar backward shift for Chikou
        val shift = 26
        for (i in 0 until n) {
            if (i >= shift) {
                senkouA[i] = rawSenkouA[i - shift]
                senkouB[i] = rawSenkouB[i - shift]
            }
            if (i + shift < n) {
                chikou[i] = candles[i + shift].close
            }
        }
        return IchimokuSeries(tenkan, kijun, senkouA, senkouB, chikou)
    }

    fun computeRsi(candles: List<CandleBar>, period: Int = 14): List<Double?> {
        val out = MutableList<Double?>(candles.size) { null }
        if (period <= 0 || candles.size <= period) return out
        var gains = 0.0
        var losses = 0.0
        for (i in 1..period) {
            val diff = candles[i].close - candles[i - 1].close
            if (diff >= 0) gains += diff else losses -= diff
        }
        var avgGain = gains / period
        var avgLoss = losses / period
        for (i in period until candles.size) {
            if (i > period) {
                val diff = candles[i].close - candles[i - 1].close
                avgGain = (avgGain * (period - 1) + if (diff > 0) diff else 0.0) / period
                avgLoss = (avgLoss * (period - 1) + if (diff < 0) -diff else 0.0) / period
            }
            val rsi = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
            out[i] = rsi.coerceIn(0.0, 100.0)
        }
        return out
    }

    fun computeMacd(candles: List<CandleBar>): MacdSeries {
        val n = candles.size
        val macd = MutableList<Double?>(n) { null }
        val sig = MutableList<Double?>(n) { null }
        val hist = MutableList<Double?>(n) { null }
        if (n < 26) return MacdSeries(macd, sig, hist)

        val k12 = 2.0 / 13.0
        val k26 = 2.0 / 27.0
        val k9 = 2.0 / 10.0
        var e12 = candles[0].close
        var e26 = candles[0].close
        var signalVal = 0.0
        var signalInit = false

        for (i in candles.indices) {
            val c = candles[i].close
            e12 = if (i == 0) c else c * k12 + e12 * (1.0 - k12)
            e26 = if (i == 0) c else c * k26 + e26 * (1.0 - k26)
            if (i >= 25) {
                val m = e12 - e26
                macd[i] = m
                signalVal = if (!signalInit) {
                    signalInit = true
                    m
                } else {
                    m * k9 + signalVal * (1.0 - k9)
                }
                sig[i] = signalVal
                hist[i] = m - signalVal
            }
        }
        return MacdSeries(macd, sig, hist)
    }

    fun computeStochastic(
        candles: List<CandleBar>,
        kPeriod: Int = 14,
        kSlowing: Int = 3,
        dPeriod: Int = 3
    ): StochasticSeries {
        val n = candles.size
        val slowK = MutableList<Double?>(n) { null }
        val slowD = MutableList<Double?>(n) { null }
        if (n < kPeriod) return StochasticSeries(slowK, slowD)

        val rawK = MutableList<Double?>(n) { null }
        for (i in (kPeriod - 1) until n) {
            var hi = -Double.MAX_VALUE
            var lo = Double.MAX_VALUE
            for (j in (i - kPeriod + 1)..i) {
                hi = max(hi, candles[j].high)
                lo = min(lo, candles[j].low)
            }
            val range = hi - lo
            rawK[i] = if (range > 0.0) ((candles[i].close - lo) / range * 100.0).coerceIn(0.0, 100.0) else 50.0
        }

        // Smooth raw %K with SMA(kSlowing) -> %K
        for (i in (kPeriod - 1 + kSlowing - 1) until n) {
            var sum = 0.0
            var count = 0
            for (j in 0 until kSlowing) {
                val v = rawK[i - j]
                if (v != null) {
                    sum += v
                    count++
                }
            }
            if (count == kSlowing) slowK[i] = sum / kSlowing
        }

        // Smooth %K with SMA(dPeriod) -> %D
        for (i in (kPeriod - 1 + kSlowing - 1 + dPeriod - 1) until n) {
            var sum = 0.0
            var count = 0
            for (j in 0 until dPeriod) {
                val v = slowK[i - j]
                if (v != null) {
                    sum += v
                    count++
                }
            }
            if (count == dPeriod) slowD[i] = sum / dPeriod
        }

        return StochasticSeries(slowK, slowD)
    }

    fun computeAtr(candles: List<CandleBar>, period: Int = 14): List<Double?> {
        val n = candles.size
        val out = MutableList<Double?>(n) { null }
        if (period <= 0 || n <= period) return out

        val tr = DoubleArray(n)
        tr[0] = candles[0].high - candles[0].low
        for (i in 1 until n) {
            val prevC = candles[i - 1].close
            val hl = candles[i].high - candles[i].low
            val hc = abs(candles[i].high - prevC)
            val lc = abs(candles[i].low - prevC)
            tr[i] = max(hl, max(hc, lc))
        }

        var sum = 0.0
        for (i in 1..period) sum += tr[i]
        var atr = sum / period
        out[period] = atr

        for (i in (period + 1) until n) {
            atr = (atr * (period - 1) + tr[i]) / period
            out[i] = atr
        }
        return out
    }

    fun analyzeStructure(candles: List<CandleBar>): SmcAnalysis {
        if (candles.isEmpty()) {
            return SmcAnalysis(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, emptyList(), emptyList())
        }
        val window = min(60, candles.size)
        val start = candles.size - window
        var minLow = Double.MAX_VALUE
        var maxHigh = -Double.MAX_VALUE
        var minIdx = start
        var maxIdx = start
        for (i in start until candles.size) {
            if (candles[i].low < minLow) {
                minLow = candles[i].low
                minIdx = i
            }
            if (candles[i].high > maxHigh) {
                maxHigh = candles[i].high
                maxIdx = i
            }
        }
        val bullObBar = candles[minIdx]
        val bearObBar = candles[maxIdx]

        val fvgList = mutableListOf<FvgZone>()
        val events = mutableListOf<StructureEvent>()
        for (i in max(2, start + 2) until candles.size) {
            val c0 = candles[i - 2]
            val c1 = candles[i - 1]
            val c2 = candles[i]
            if (c2.low > c0.high && c1.close > c1.open && fvgList.size < 4) {
                fvgList.add(FvgZone(i - 1, c2.low, c0.high, isBullish = true))
            } else if (c2.high < c0.low && c1.close < c1.open && fvgList.size < 4) {
                fvgList.add(FvgZone(i - 1, c0.low, c2.high, isBullish = false))
            }
        }

        val lastIdx = candles.lastIndex
        if (lastIdx > start + 5) {
            val prevHigh = (start until lastIdx).maxOf { candles[it].high }
            val prevLow = (start until lastIdx).minOf { candles[it].low }
            val lastBar = candles[lastIdx]
            if (lastBar.close > prevHigh * 0.9992) {
                events.add(StructureEvent(lastIdx, lastBar.high, "BOS+", isBullish = true))
            } else if (lastBar.close < prevLow * 1.0008) {
                events.add(StructureEvent(lastIdx, lastBar.low, "CHOCH-", isBullish = false))
            } else {
                events.add(StructureEvent(maxIdx, bearObBar.high, "BSL", isBullish = false))
                events.add(StructureEvent(minIdx, bullObBar.low, "SSL", isBullish = true))
            }
        }

        return SmcAnalysis(
            support = minLow,
            resistance = maxHigh,
            bullObLow = bullObBar.low,
            bullObHigh = max(bullObBar.open, bullObBar.close),
            bearObLow = min(bearObBar.open, bearObBar.close),
            bearObHigh = bearObBar.high,
            fvgZones = fvgList,
            structureEvents = events
        )
    }

    /**
     * Converts standard OHLC candles into Heikin-Ashi smoothed trend candlesticks.
     */
    fun computeHeikinAshi(candles: List<CandleBar>): List<CandleBar> {
        if (candles.isEmpty()) return emptyList()
        val out = ArrayList<CandleBar>(candles.size)
        var prevHaOpen = (candles[0].open + candles[0].close) / 2.0
        var prevHaClose = (candles[0].open + candles[0].high + candles[0].low + candles[0].close) / 4.0

        candles.forEachIndexed { idx, bar ->
            val haClose = (bar.open + bar.high + bar.low + bar.close) / 4.0
            val haOpen = if (idx == 0) {
                (bar.open + bar.close) / 2.0
            } else {
                (prevHaOpen + prevHaClose) / 2.0
            }
            val haHigh = max(bar.high, max(haOpen, haClose))
            val haLow = min(bar.low, min(haOpen, haClose))
            out.add(
                CandleBar(
                    epochSeconds = bar.epochSeconds,
                    open = haOpen,
                    high = haHigh,
                    low = haLow,
                    close = haClose,
                    volume = bar.volume
                )
            )
            prevHaOpen = haOpen
            prevHaClose = haClose
        }
        return out
    }

    /**
     * Typical institutional reference spread in pips for Bid/Ask display on chart.
     */
    fun typicalSpreadPips(instrument: MarketInstrument): Double = when (instrument.category) {
        MarketCategory.MAJOR -> if (instrument.symbol == "EUR/USD") 0.8 else 1.2
        MarketCategory.MINOR -> 2.1
        MarketCategory.EXOTIC -> 8.5
        MarketCategory.METALS_COMMODITIES -> if (instrument.symbol.startsWith("XAU")) 2.4 else 3.0
        MarketCategory.CRYPTO -> 15.0
        MarketCategory.INDICES -> 1.5
    }
}
