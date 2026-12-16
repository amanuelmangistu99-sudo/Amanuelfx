package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketInstrument
import com.example.domain.TradingCalculators
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

private enum class CalculatorMode(val title: String) {
    POSITION_SIZE("Position Size"),
    RISK_PERCENT("Risk %"),
    PIP_VALUE("Pip Value"),
    MARGIN("Margin"),
    RISK_REWARD("Risk : Reward")
}

@Composable
fun CalculatorsScreen(instruments: List<MarketInstrument>) {
    var mode by remember { mutableStateOf(CalculatorMode.POSITION_SIZE) }
    var selectedSymbol by remember { mutableStateOf("EUR/USD") }
    val activeInstrument = remember(instruments, selectedSymbol) {
        instruments.firstOrNull { it.symbol == selectedSymbol } ?: instruments.first()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Trading Calculators",
                subtitle = "Mobile-ready position sizing, risk, pip value, margin & R:R tools"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatorMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldBull.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldBull
                        ),
                        modifier = Modifier.testTag("calc_tab_${m.name}")
                    )
                }
            }
        }

        // Instrument Picker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                instruments.take(12).forEach { inst ->
                    FilterChip(
                        selected = inst.symbol == activeInstrument.symbol,
                        onClick = { selectedSymbol = inst.symbol },
                        label = { Text(inst.symbol) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                            selectedLabelColor = CyanTelemetry
                        )
                    )
                }
            }
        }

        item {
            when (mode) {
                CalculatorMode.POSITION_SIZE -> PositionSizeCalculatorCard(activeInstrument)
                CalculatorMode.RISK_PERCENT -> RiskPercentCalculatorCard()
                CalculatorMode.PIP_VALUE -> PipValueCalculatorCard(activeInstrument)
                CalculatorMode.MARGIN -> MarginCalculatorCard(activeInstrument)
                CalculatorMode.RISK_REWARD -> RiskRewardCalculatorCard(activeInstrument)
            }
        }
    }
}

@Composable
private fun PositionSizeCalculatorCard(instrument: MarketInstrument) {
    var balanceText by remember { mutableStateOf("10000") }
    var riskPctText by remember { mutableStateOf("1.0") }
    var slPipsText by remember { mutableStateOf("25") }
    var priceOverrideText by remember(instrument.symbol, instrument.price) {
        mutableStateOf(instrument.price?.let { TradingCalculators.formatPrice(it, instrument.precision) } ?: "1.0800")
    }

    val balance = balanceText.toDoubleOrNull() ?: 0.0
    val riskPct = riskPctText.toDoubleOrNull() ?: 0.0
    val slPips = slPipsText.toDoubleOrNull() ?: 0.0
    val refPrice = priceOverrideText.toDoubleOrNull() ?: 1.0
    val contractSize = TradingCalculators.defaultContractSize(instrument.symbol)
    val pipPerLot = TradingCalculators.pipValuePerStandardLotUsd(instrument.symbol, refPrice, instrument.pipSize, contractSize)
    val res = TradingCalculators.calculatePositionSize(balance, riskPct, slPips, pipPerLot, contractSize)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalcCard {
            CalcNumberField("Account Balance (USD)", balanceText) { balanceText = it }
            CalcNumberField("Risk Percentage (%)", riskPctText) { riskPctText = it }
            CalcNumberField("Stop Loss (Pips)", slPipsText) { slPipsText = it }
            CalcNumberField("${instrument.symbol} Price Reference", priceOverrideText) { priceOverrideText = it }
        }
        ResultCard(title = "Recommended Position Size (${instrument.symbol})") {
            ResultMetricRow("Standard Lots (1.00)", "%.2f lots".format(res.standardLots), EmeraldBull)
            ResultMetricRow("Mini Lots (0.10)", "%.2f mini".format(res.miniLots), CyanTelemetry)
            ResultMetricRow("Micro Lots (0.01)", "%.1f micro".format(res.microLots), MaterialTheme.colorScheme.onSurface)
            ResultMetricRow("Exact Units", "%,.0f units".format(res.units), MaterialTheme.colorScheme.onSurface)
            ResultMetricRow("Risk Amount", "$%.2f".format(res.riskAmountAccount), GoldAccent)
            ResultMetricRow("Pip Value / Std Lot", "$%.2f / pip".format(res.pipValuePerStandardLot), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RiskPercentCalculatorCard() {
    var balanceText by remember { mutableStateOf("10000") }
    var riskAmountText by remember { mutableStateOf("150") }

    val balance = balanceText.toDoubleOrNull() ?: 0.0
    val riskAmt = riskAmountText.toDoubleOrNull() ?: 0.0
    val res = TradingCalculators.calculateRiskPercent(balance, riskAmt)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalcCard {
            CalcNumberField("Account Balance (USD)", balanceText) { balanceText = it }
            CalcNumberField("Dollar Risk Amount (USD)", riskAmountText) { riskAmountText = it }
        }
        ResultCard(title = "Risk Exposure Breakdown") {
            ResultMetricRow("Risk Percentage", "%.2f%%".format(res.riskPercent), if (res.riskPercent <= 2.0) EmeraldBull else GoldAccent)
            ResultMetricRow("Balance After 1 Loss", "$%.2f".format(res.remainingAfterOneLoss), MaterialTheme.colorScheme.onSurface)
            ResultMetricRow("Losses to 50% Drawdown", "${res.maxConsecutiveLossesToHalf} trades", CyanTelemetry)
        }
    }
}

@Composable
private fun PipValueCalculatorCard(instrument: MarketInstrument) {
    var lotSizeText by remember { mutableStateOf("1.0") }
    var priceText by remember(instrument.symbol, instrument.price) {
        mutableStateOf(instrument.price?.let { TradingCalculators.formatPrice(it, instrument.precision) } ?: "1.0800")
    }

    val lots = lotSizeText.toDoubleOrNull() ?: 0.0
    val price = priceText.toDoubleOrNull() ?: 1.0
    val contractSize = TradingCalculators.defaultContractSize(instrument.symbol)
    val perStdLot = TradingCalculators.pipValuePerStandardLotUsd(instrument.symbol, price, instrument.pipSize, contractSize)
    val res = TradingCalculators.calculatePipValue(lots, perStdLot, contractSize)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalcCard {
            CalcNumberField("Position Size (Lots)", lotSizeText) { lotSizeText = it }
            CalcNumberField("${instrument.symbol} Exchange Rate", priceText) { priceText = it }
        }
        ResultCard(title = "Pip Value (${instrument.symbol})") {
            ResultMetricRow("Value per 1 Pip", "$%.2f".format(res.valuePerPip), EmeraldBull)
            ResultMetricRow("Value per 1 Pipette (0.1 pip)", "$%.3f".format(res.valuePerPipette), CyanTelemetry)
            ResultMetricRow("Total Exposure", "%,.0f units".format(res.units), MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun MarginCalculatorCard(instrument: MarketInstrument) {
    var lotsText by remember { mutableStateOf("1.0") }
    var leverageIdx by remember { mutableIntStateOf(2) }
    val leverageOptions = listOf(30.0, 50.0, 100.0, 200.0, 500.0)
    var priceText by remember(instrument.symbol, instrument.price) {
        mutableStateOf(instrument.price?.let { TradingCalculators.formatPrice(it, instrument.precision) } ?: "1.0800")
    }

    val lots = lotsText.toDoubleOrNull() ?: 0.0
    val price = priceText.toDoubleOrNull() ?: 1.0
    val leverage = leverageOptions[leverageIdx]
    val res = TradingCalculators.calculateMargin(instrument.symbol, lots, leverage, price)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalcCard {
            CalcNumberField("Trade Volume (Lots)", lotsText) { lotsText = it }
            CalcNumberField("${instrument.symbol} Current Price", priceText) { priceText = it }
            Text("Account Leverage", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leverageOptions.forEachIndexed { idx, lev ->
                    FilterChip(
                        selected = leverageIdx == idx,
                        onClick = { leverageIdx = idx },
                        label = { Text("1:${lev.toInt()}") }
                    )
                }
            }
        }
        ResultCard(title = "Margin Requirement (${instrument.symbol})") {
            ResultMetricRow("Required Margin", "$%.2f".format(res.requiredMargin), GoldAccent)
            ResultMetricRow("Notional Position Value", "$%,.2f".format(res.notionalValue), MaterialTheme.colorScheme.onSurface)
            ResultMetricRow("Margin Requirement %", "%.2f%%".format(res.marginPercent), CyanTelemetry)
        }
    }
}

@Composable
private fun RiskRewardCalculatorCard(instrument: MarketInstrument) {
    val base = instrument.price ?: 1.0850
    var entryText by remember(instrument.symbol) { mutableStateOf(TradingCalculators.formatPrice(base, instrument.precision)) }
    var slText by remember(instrument.symbol) { mutableStateOf(TradingCalculators.formatPrice(base - (25 * instrument.pipSize), instrument.precision)) }
    var tpText by remember(instrument.symbol) { mutableStateOf(TradingCalculators.formatPrice(base + (65 * instrument.pipSize), instrument.precision)) }
    var winRateText by remember { mutableStateOf("45") }

    val entry = entryText.toDoubleOrNull() ?: 0.0
    val sl = slText.toDoubleOrNull() ?: 0.0
    val tp = tpText.toDoubleOrNull() ?: 0.0
    val wr = winRateText.toDoubleOrNull() ?: 50.0
    val res = TradingCalculators.calculateRiskReward(entry, sl, tp, instrument.pipSize, wr)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalcCard {
            CalcNumberField("Entry Price", entryText) { entryText = it }
            CalcNumberField("Stop Loss Price", slText) { slText = it }
            CalcNumberField("Take Profit Price", tpText) { tpText = it }
            CalcNumberField("Expected Win Rate (%)", winRateText) { winRateText = it }
        }
        ResultCard(title = "Risk-to-Reward Projection") {
            ResultMetricRow("Risk : Reward Ratio", "1 : %.2f".format(res.rewardToRiskRatio), EmeraldBull)
            ResultMetricRow("Stop Distance", "%.1f pips".format(res.stopDistancePips), MaterialTheme.colorScheme.error)
            ResultMetricRow("Target Distance", "%.1f pips".format(res.targetDistancePips), EmeraldBull)
            ResultMetricRow("Break-Even Win Rate", "%.1f%%".format(res.breakEvenWinRatePercent), CyanTelemetry)
            ResultMetricRow("Expectancy per Trade", "%.2f R".format(res.expectancyPerR), if (res.expectancyPerR >= 0.0) EmeraldBull else MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun CalcCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurface),
        border = BorderStroke(1.dp, GridOutline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
private fun CalcNumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldBull,
            unfocusedBorderColor = GridOutline,
            focusedContainerColor = TerminalSurfaceElevated,
            unfocusedContainerColor = TerminalSurfaceElevated
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ResultCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TerminalSurfaceElevated),
        border = BorderStroke(1.dp, EmeraldBull.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ResultMetricRow(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TabularPriceStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize), color = valueColor, fontWeight = FontWeight.Bold)
    }
}
