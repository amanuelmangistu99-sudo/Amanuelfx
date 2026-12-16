package com.example

import com.example.data.model.CandleBar
import com.example.domain.TechnicalIndicators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class TechnicalIndicatorsTest {

    private fun sampleCandles(count: Int = 90): List<CandleBar> {
        return List(count) { idx ->
            val base = 1.0800 + idx * 0.0004 + sin(idx * 0.35) * 0.0025
            val open = base - 0.0003
            val close = base + 0.0005 * if (idx % 3 == 0) -1.0 else 1.0
            val high = maxOf(open, close) + 0.0012
            val low = minOf(open, close) - 0.0011
            CandleBar(
                epochSeconds = 1_700_000_000L + idx * 3600L,
                open = open,
                high = high,
                low = low,
                close = close,
                volume = 1200.0 + idx * 15.0
            )
        }
    }

    @Test
    fun smaAndEma_computeExpectedSeriesLengthsAndValues() {
        val candles = sampleCandles(60)
        val sma50 = TechnicalIndicators.computeSma(candles, 50)
        val ema20 = TechnicalIndicators.computeEma(candles, 20)

        assertNull(sma50[48])
        assertNotNull(sma50[49])
        assertNull(ema20[18])
        assertNotNull(ema20[19])
        assertTrue(ema20.last()!! > 1.08)
    }

    @Test
    fun parabolicSar_producesAlternatingOrTrendingDotsWithinBounds() {
        val candles = sampleCandles(70)
        val sar = TechnicalIndicators.computeParabolicSar(candles)
        val nonNull = sar.filterNotNull()
        assertEquals(candles.size - 1, nonNull.size)
        assertTrue(nonNull.all { it.value > 0.5 && it.value < 2.0 })
    }

    @Test
    fun ichimoku_computesTenkanKijunAndShiftedKumo() {
        val candles = sampleCandles(90)
        val ichi = TechnicalIndicators.computeIchimoku(candles)

        assertNull(ichi.tenkan[7])
        assertNotNull(ichi.tenkan[8])
        assertNull(ichi.kijun[24])
        assertNotNull(ichi.kijun[25])
        // Senkou A starts after 26-period Kijun + 26-bar shift = index 51
        assertNotNull(ichi.senkouA.last())
        assertNotNull(ichi.senkouB.last())
    }

    @Test
    fun oscillators_rsiStochasticAtrMacdStayWithinValidBounds() {
        val candles = sampleCandles(80)
        val rsi = TechnicalIndicators.computeRsi(candles, 14)
        val stoch = TechnicalIndicators.computeStochastic(candles)
        val atr = TechnicalIndicators.computeAtr(candles, 14)
        val macd = TechnicalIndicators.computeMacd(candles)

        val lastRsi = rsi.last()!!
        val lastK = stoch.kLine.last()!!
        val lastD = stoch.dLine.last()!!
        val lastAtr = atr.last()!!

        assertTrue(lastRsi in 0.0..100.0)
        assertTrue(lastK in 0.0..100.0)
        assertTrue(lastD in 0.0..100.0)
        assertTrue(lastAtr > 0.0)
        assertNotNull(macd.macd.last())
        assertNotNull(macd.signal.last())
        assertNotNull(macd.hist.last())
    }

    @Test
    fun heikinAshi_preservesBarCountAndHighLowEnvelope() {
        val candles = sampleCandles(40)
        val ha = TechnicalIndicators.computeHeikinAshi(candles)
        assertEquals(candles.size, ha.size)
        ha.forEach { bar ->
            assertTrue(bar.high >= maxOf(bar.open, bar.close))
            assertTrue(bar.low <= minOf(bar.open, bar.close))
        }
    }
}
