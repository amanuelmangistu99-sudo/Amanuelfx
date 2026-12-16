package com.example

import com.example.domain.TradingCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TradingCalculatorsTest {

    @Test
    fun positionSize_calculatesStandardMiniMicroLotsAccurately() {
        val res = TradingCalculators.calculatePositionSize(
            accountBalance = 10_000.0,
            riskPercent = 1.0,
            stopLossPips = 25.0,
            pipValuePerStandardLot = 10.0,
            contractSize = 100_000.0
        )
        assertEquals(100.0, res.riskAmountAccount, 0.001)
        assertEquals(0.40, res.standardLots, 0.001)
        assertEquals(4.0, res.miniLots, 0.01)
        assertEquals(40.0, res.microLots, 0.01)
        assertEquals(40_000.0, res.units, 1.0)
    }

    @Test
    fun riskPercent_calculatesPercentageAndDrawdownTolerance() {
        val res = TradingCalculators.calculateRiskPercent(
            accountBalance = 10_000.0,
            riskAmountUsd = 200.0
        )
        assertEquals(2.0, res.riskPercent, 0.001)
        assertEquals(9_800.0, res.remainingAfterOneLoss, 0.001)
        assertTrue(res.maxConsecutiveLossesToHalf in 34..36)
    }

    @Test
    fun pipValue_calculatesPipAndPipette() {
        val res = TradingCalculators.calculatePipValue(lotSize = 0.5, pipValuePerStandardLot = 10.0)
        assertEquals(5.0, res.valuePerPip, 0.001)
        assertEquals(0.5, res.valuePerPipette, 0.001)
    }

    @Test
    fun margin_calculatesRequiredMarginWithLeverage() {
        val res = TradingCalculators.calculateMargin(
            symbol = "EUR/USD",
            lotSize = 1.0,
            leverage = 100.0,
            currentPrice = 1.1000
        )
        assertEquals(110_000.0, res.notionalValue, 1.0)
        assertEquals(1_100.0, res.requiredMargin, 1.0)
    }

    @Test
    fun riskReward_calculatesRatioAndBreakEvenWinRate() {
        val res = TradingCalculators.calculateRiskReward(
            entryPrice = 1.1000,
            stopLossPrice = 1.0980,
            takeProfitPrice = 1.1060,
            pipSize = 0.0001,
            assumedWinRatePercent = 50.0
        )
        assertEquals(20.0, res.stopDistancePips, 0.1)
        assertEquals(60.0, res.targetDistancePips, 0.1)
        assertEquals(3.0, res.rewardToRiskRatio, 0.01)
        assertEquals(25.0, res.breakEvenWinRatePercent, 0.1)
        assertEquals(1.0, res.expectancyPerR, 0.01)
    }
}
