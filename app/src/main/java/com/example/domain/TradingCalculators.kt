package com.example.domain

import kotlin.math.abs
import kotlin.math.pow

data class PositionSizeResult(
    val riskAmountAccount: Double,
    val standardLots: Double,
    val miniLots: Double,
    val microLots: Double,
    val units: Double,
    val pipValuePerStandardLot: Double
)

data class RiskPercentResult(
    val riskPercent: Double,
    val remainingAfterOneLoss: Double,
    val maxConsecutiveLossesToHalf: Int
)

data class PipValueResult(
    val valuePerPip: Double,
    val valuePerPipette: Double,
    val units: Double
)

data class MarginResult(
    val requiredMargin: Double,
    val notionalValue: Double,
    val marginPercent: Double
)

data class RiskRewardResult(
    val stopDistancePips: Double,
    val targetDistancePips: Double,
    val rewardToRiskRatio: Double,
    val breakEvenWinRatePercent: Double,
    val expectancyPerR: Double
)

object TradingCalculators {

    /**
     * Calculates pip value in USD per 1 standard lot (100,000 units for FX, 100 oz for Gold, 1 BTC).
     */
    fun pipValuePerStandardLotUsd(
        symbol: String,
        currentPrice: Double,
        pipSize: Double,
        contractSize: Double = defaultContractSize(symbol)
    ): Double {
        if (currentPrice <= 0.0 || pipSize <= 0.0) return 10.0
        val quote = symbol.substringAfter("/", "USD").uppercase()
        return when (quote) {
            "USD", "USDT" -> contractSize * pipSize
            else -> {
                // Quote currency is non-USD (e.g. USD/JPY, USD/CHF, USD/CAD) -> convert quote pip value back to USD
                if (symbol.startsWith("USD/")) {
                    (contractSize * pipSize) / currentPrice
                } else {
                    // Cross pair fallback approximation using 10.0 when quote != USD
                    contractSize * pipSize
                }
            }
        }
    }

    fun defaultContractSize(symbol: String): Double {
        val clean = symbol.uppercase()
        return when {
            clean.contains("XAU") -> 100.0
            clean.contains("XAG") -> 5000.0
            clean.contains("WTI") || clean.contains("OIL") -> 1000.0
            clean.contains("BTC") -> 1.0
            clean.contains("US30") || clean.contains("SPX") || clean.contains("NAS") -> 1.0
            else -> 100_000.0
        }
    }

    fun calculatePositionSize(
        accountBalance: Double,
        riskPercent: Double,
        stopLossPips: Double,
        pipValuePerStandardLot: Double,
        contractSize: Double = 100_000.0
    ): PositionSizeResult {
        if (accountBalance <= 0.0 || riskPercent <= 0.0 || stopLossPips <= 0.0 || pipValuePerStandardLot <= 0.0) {
            return PositionSizeResult(0.0, 0.0, 0.0, 0.0, 0.0, pipValuePerStandardLot.coerceAtLeast(0.0))
        }
        val riskAmount = accountBalance * (riskPercent / 100.0)
        val lots = riskAmount / (stopLossPips * pipValuePerStandardLot)
        return PositionSizeResult(
            riskAmountAccount = riskAmount,
            standardLots = lots,
            miniLots = lots * 10.0,
            microLots = lots * 100.0,
            units = lots * contractSize,
            pipValuePerStandardLot = pipValuePerStandardLot
        )
    }

    fun calculateRiskPercent(
        accountBalance: Double,
        riskAmountUsd: Double
    ): RiskPercentResult {
        if (accountBalance <= 0.0 || riskAmountUsd <= 0.0) {
            return RiskPercentResult(0.0, accountBalance.coerceAtLeast(0.0), 0)
        }
        val pct = (riskAmountUsd / accountBalance) * 100.0
        val remaining = (accountBalance - riskAmountUsd).coerceAtLeast(0.0)
        // How many consecutive fixed-percentage losses until equity drops below 50%
        var equity = 1.0
        var count = 0
        val fraction = (pct / 100.0).coerceIn(0.0001, 0.9999)
        while (equity > 0.5 && count < 1000) {
            equity *= (1.0 - fraction)
            count++
        }
        return RiskPercentResult(
            riskPercent = pct,
            remainingAfterOneLoss = remaining,
            maxConsecutiveLossesToHalf = count
        )
    }

    fun calculatePipValue(
        lotSize: Double,
        pipValuePerStandardLot: Double,
        contractSize: Double = 100_000.0
    ): PipValueResult {
        if (lotSize <= 0.0 || pipValuePerStandardLot <= 0.0) {
            return PipValueResult(0.0, 0.0, 0.0)
        }
        val perPip = lotSize * pipValuePerStandardLot
        return PipValueResult(
            valuePerPip = perPip,
            valuePerPipette = perPip / 10.0,
            units = lotSize * contractSize
        )
    }

    fun calculateMargin(
        symbol: String,
        lotSize: Double,
        leverage: Double,
        currentPrice: Double,
        contractSize: Double = defaultContractSize(symbol)
    ): MarginResult {
        if (lotSize <= 0.0 || leverage <= 0.0 || currentPrice <= 0.0) {
            return MarginResult(0.0, 0.0, 0.0)
        }
        val notionalUsd = when {
            symbol.startsWith("USD/") -> lotSize * contractSize
            else -> lotSize * contractSize * currentPrice
        }
        val requiredMargin = notionalUsd / leverage
        return MarginResult(
            requiredMargin = requiredMargin,
            notionalValue = notionalUsd,
            marginPercent = (1.0 / leverage) * 100.0
        )
    }

    fun calculateRiskReward(
        entryPrice: Double,
        stopLossPrice: Double,
        takeProfitPrice: Double,
        pipSize: Double,
        assumedWinRatePercent: Double = 50.0
    ): RiskRewardResult {
        if (entryPrice <= 0.0 || stopLossPrice <= 0.0 || takeProfitPrice <= 0.0 || pipSize <= 0.0) {
            return RiskRewardResult(0.0, 0.0, 0.0, 0.0, 0.0)
        }
        val slDist = abs(entryPrice - stopLossPrice) / pipSize
        val tpDist = abs(takeProfitPrice - entryPrice) / pipSize
        val rr = if (slDist > 0.0) tpDist / slDist else 0.0
        val breakEven = if (rr > 0.0) (1.0 / (1.0 + rr)) * 100.0 else 100.0
        val winProb = (assumedWinRatePercent / 100.0).coerceIn(0.0, 1.0)
        val expectancy = (winProb * rr) - ((1.0 - winProb) * 1.0)
        return RiskRewardResult(
            stopDistancePips = slDist,
            targetDistancePips = tpDist,
            rewardToRiskRatio = rr,
            breakEvenWinRatePercent = breakEven,
            expectancyPerR = expectancy
        )
    }

    fun formatPrice(value: Double?, precision: Int): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "--"
        val factor = 10.0.pow(precision)
        val rounded = kotlin.math.round(value * factor) / factor
        return "%.${precision}f".format(rounded)
    }
}
