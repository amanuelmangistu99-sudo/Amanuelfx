package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CandleBar
import com.example.data.model.CandleStyleOption
import com.example.data.model.ChartTimeframe
import com.example.data.model.ChartVisualConfig
import com.example.data.model.IndicatorConfig
import com.example.domain.TechnicalIndicators
import com.example.domain.TradingCalculators
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TabularPriceStyle
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val VioletBB = Color(0xFFA78BFA)
private val Ema200Pink = Color(0xFFF472B6)
private val SarAmber = Color(0xFFFBBF24)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NativeCandleChart(
    symbol: String,
    precision: Int,
    timeframe: ChartTimeframe,
    candles: List<CandleBar>,
    indicators: IndicatorConfig,
    modifier: Modifier = Modifier,
    visualConfig: ChartVisualConfig = ChartVisualConfig(),
    pipSize: Double = 0.0001,
    spreadPips: Double = 1.0,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onOpenIndicators: (() -> Unit)? = null,
    onOpenAppearance: (() -> Unit)? = null
) {
    if (candles.isEmpty()) return

    val themeColors = remember(visualConfig) { resolveChartThemeColors(visualConfig) }
    val displayCandles = remember(candles, visualConfig.candleStyle) {
        if (visualConfig.candleStyle == CandleStyleOption.HEIKIN_ASHI) {
            TechnicalIndicators.computeHeikinAshi(candles)
        } else {
            candles
        }
    }

    val total = displayCandles.size
    val defaultVisible = min(65, total).coerceAtLeast(16)
    var visibleCount by remember(symbol, timeframe, total) {
        mutableFloatStateOf(defaultVisible.toFloat())
    }
    var rightOffsetBars by remember(symbol, timeframe, total) {
        mutableFloatStateOf(0f)
    }
    var crosshairIndex by remember(symbol, timeframe, total) {
        mutableStateOf<Int?>(null)
    }

    val clampedVisible = visibleCount.roundToInt().coerceIn(min(18, total), total)
    val maxOffset = max(0, total - clampedVisible)
    val clampedOffset = rightOffsetBars.roundToInt().coerceIn(0, maxOffset)
    val endIdx = total - clampedOffset
    val startIdx = (endIdx - clampedVisible).coerceAtLeast(0)

    LaunchedEffect(maxOffset) {
        if (rightOffsetBars > maxOffset) rightOffsetBars = maxOffset.toFloat()
    }

    // Indicators computed on real market candles (or HA when HA active, standard is real OHLC for indicators)
    val ema20 = remember(candles) { TechnicalIndicators.computeEma(candles, 20) }
    val sma50 = remember(candles) { TechnicalIndicators.computeSma(candles, 50) }
    val ema200 = remember(candles) { TechnicalIndicators.computeEma(candles, 200) }
    val bb20 = remember(candles) { TechnicalIndicators.computeBollinger(candles, 20, 2.0) }
    val psar = remember(candles) { TechnicalIndicators.computeParabolicSar(candles) }
    val ichimoku = remember(candles) { TechnicalIndicators.computeIchimoku(candles) }
    val rsi14 = remember(candles) { TechnicalIndicators.computeRsi(candles, 14) }
    val macdData = remember(candles) { TechnicalIndicators.computeMacd(candles) }
    val stochData = remember(candles) { TechnicalIndicators.computeStochastic(candles) }
    val atr14 = remember(candles) { TechnicalIndicators.computeAtr(candles, 14) }
    val smcAnalysis = remember(candles) { TechnicalIndicators.analyzeStructure(candles) }

    val activeIdx = (crosshairIndex ?: (endIdx - 1)).coerceIn(0, total - 1)
    val activeBar = displayCandles[activeIdx]
    val barBull = activeBar.close >= activeBar.open
    val barColor = if (barBull) themeColors.bullColor else themeColors.bearColor

    val timePattern = remember(timeframe) {
        if (timeframe == ChartTimeframe.D1) "MMM dd" else "MMM dd HH:mm"
    }
    val timeFmt = remember(timePattern) {
        DateTimeFormatter.ofPattern(timePattern).withZone(ZoneId.systemDefault())
    }
    val activeBarTime = remember(activeBar.epochSeconds, timeFmt) {
        timeFmt.format(Instant.ofEpochSecond(activeBar.epochSeconds))
    }

    val activeSubWindowCount = listOf(
        indicators.rsi14,
        indicators.macd,
        indicators.stochastic,
        indicators.atr14
    ).count { it }

    val textPaint = remember(themeColors.axisTextHex) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor(themeColors.axisTextHex)
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
    }
    val tagTextPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val watermarkPaint = remember(themeColors.watermarkHex) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor(themeColors.watermarkHex)
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val subWatermarkPaint = remember(themeColors.watermarkHex) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor(themeColors.watermarkHex)
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    val spreadPrice = pipSize * spreadPips

    Surface(
        color = themeColors.bgTop,
        shape = RoundedCornerShape(if (isFullscreen) 0.dp else 14.dp),
        border = if (isFullscreen) null else BorderStroke(1.dp, GridOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("native_candle_chart")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top OHLC + Style + Indicators + Zoom + Fullscreen Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalSurface)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$symbol · ${timeframe.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeBarTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanTelemetry
                        )
                        if (visualConfig.candleStyle != CandleStyleOption.CLASSIC) {
                            Surface(
                                color = CyanTelemetry.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = visualConfig.candleStyle.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = CyanTelemetry,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (indicators.bidAskLines) {
                            Surface(
                                color = TerminalSurfaceElevated,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, GridOutline)
                            ) {
                                Text(
                                    text = "Sp ${"%.1f".format(spreadPips)}p",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = GoldAccent,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        OhlcChip("O", TradingCalculators.formatPrice(activeBar.open, precision), barColor)
                        OhlcChip("H", TradingCalculators.formatPrice(activeBar.high, precision), barColor)
                        OhlcChip("L", TradingCalculators.formatPrice(activeBar.low, precision), barColor)
                        OhlcChip("C", TradingCalculators.formatPrice(activeBar.close, precision), barColor)
                        if (indicators.tickVolume && activeBar.volume > 0.0) {
                            OhlcChip("V", formatCompactVolume(activeBar.volume), CyanTelemetry)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenAppearance != null) {
                        IconButton(
                            onClick = onOpenAppearance,
                            modifier = Modifier.testTag("chart_appearance_button")
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = "Chart background and candlestick style",
                                tint = VioletBB,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (onOpenIndicators != null) {
                        IconButton(
                            onClick = onOpenIndicators,
                            modifier = Modifier.testTag("chart_indicators_button")
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Manage MT indicators",
                                tint = GoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            visibleCount = (visibleCount * 0.78f).coerceAtLeast(min(18, total).toFloat())
                        },
                        modifier = Modifier.testTag("chart_zoom_in")
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = CyanTelemetry, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            visibleCount = (visibleCount * 1.28f).coerceAtMost(total.toFloat())
                        },
                        modifier = Modifier.testTag("chart_zoom_out")
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = CyanTelemetry, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            visibleCount = defaultVisible.toFloat()
                            rightOffsetBars = 0f
                            crosshairIndex = null
                        },
                        modifier = Modifier.testTag("chart_reset_zoom")
                    ) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Fit chart", tint = themeColors.bullColor, modifier = Modifier.size(20.dp))
                    }
                    if (onToggleFullscreen != null) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("chart_fullscreen_toggle")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen chart" else "Fullscreen chart",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = themeColors.borderColor)

            // Main Interactive Candlestick Canvas
            val mainModifier = if (isFullscreen) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            } else {
                val mainHeight = when {
                    activeSubWindowCount >= 3 -> 255.dp
                    activeSubWindowCount >= 1 -> 295.dp
                    else -> 360.dp
                }
                Modifier
                    .fillMaxWidth()
                    .height(mainHeight)
            }

            Box(
                modifier = mainModifier.background(themeColors.backgroundBrush)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(total, startIdx, endIdx) {
                            detectTapGestures { offset ->
                                val chartW = (size.width - 142f).coerceAtLeast(1f)
                                val count = (endIdx - startIdx).coerceAtLeast(1)
                                val relX = (offset.x / chartW).coerceIn(0f, 0.999f)
                                val idx = (startIdx + (relX * count).toInt()).coerceIn(startIdx, endIdx - 1)
                                crosshairIndex = if (crosshairIndex == idx) null else idx
                            }
                        }
                        .pointerInput(total) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val width = (size.width - 142f).coerceAtLeast(1f)
                                if (zoom != 1f) {
                                    visibleCount = (visibleCount / zoom).coerceIn(min(18, total).toFloat(), total.toFloat())
                                }
                                if (abs(pan.x) > 0.5f) {
                                    val barsPerPx = visibleCount / width
                                    rightOffsetBars = (rightOffsetBars + pan.x * barsPerPx)
                                        .coerceIn(0f, (total - visibleCount).coerceAtLeast(0f))
                                }
                            }
                        }
                ) {
                    val rightGutter = 142f
                    val bottomGutter = 34f
                    val topPad = 18f
                    val plotWidth = (size.width - rightGutter).coerceAtLeast(1f)
                    val plotHeight = (size.height - bottomGutter - topPad).coerceAtLeast(1f)
                    val slice = displayCandles.subList(startIdx, endIdx)
                    if (slice.isEmpty()) return@Canvas

                    var rawMin = slice.minOf { it.low }
                    var rawMax = slice.maxOf { it.high }
                    if (indicators.supportResistance) {
                        rawMin = min(rawMin, smcAnalysis.support)
                        rawMax = max(rawMax, smcAnalysis.resistance)
                    }
                    if (indicators.bollingerBands) {
                        for (idx in startIdx until endIdx) {
                            bb20.upper[idx]?.let { rawMax = max(rawMax, it) }
                            bb20.lower[idx]?.let { rawMin = min(rawMin, it) }
                        }
                    }
                    if (indicators.ichimoku) {
                        for (idx in startIdx until endIdx) {
                            ichimoku.senkouA[idx]?.let {
                                rawMax = max(rawMax, it)
                                rawMin = min(rawMin, it)
                            }
                            ichimoku.senkouB[idx]?.let {
                                rawMax = max(rawMax, it)
                                rawMin = min(rawMin, it)
                            }
                        }
                    }
                    if (indicators.bidAskLines) {
                        rawMax = max(rawMax, slice.last().close + spreadPrice)
                    }

                    val span = (rawMax - rawMin).coerceAtLeast(rawMax * 0.0005 + 1e-6)
                    val minP = rawMin - span * 0.08
                    val maxP = rawMax + span * 0.08
                    val priceRange = (maxP - minP).coerceAtLeast(1e-8)

                    fun priceToY(p: Double): Float {
                        return topPad + plotHeight * (1f - ((p - minP) / priceRange).toFloat())
                    }

                    val barCount = slice.size
                    val stepX = plotWidth / barCount.toFloat()
                    val candleBodyW = (stepX * 0.66f).coerceIn(3f, 24f)

                    // Background MT-Style Watermark
                    if (visualConfig.showWatermark) {
                        val centerX = plotWidth / 2f
                        val centerY = topPad + plotHeight / 2f
                        drawContext.canvas.nativeCanvas.drawText(
                            symbol,
                            centerX,
                            centerY,
                            watermarkPaint
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "${timeframe.label} · ${visualConfig.candleStyle.label.uppercase()}",
                            centerX,
                            centerY + 36f,
                            subWatermarkPaint
                        )
                    }

                    // Horizontal Price Grid + Right Axis Labels
                    val gridRows = 5
                    for (r in 0..gridRows) {
                        val frac = r.toFloat() / gridRows
                        val y = topPad + plotHeight * frac
                        val priceAtRow = maxP - (priceRange * frac)
                        if (visualConfig.showGrid) {
                            drawLine(
                                color = themeColors.gridColor,
                                start = Offset(0f, y),
                                end = Offset(plotWidth, y),
                                strokeWidth = 1.2f
                            )
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            TradingCalculators.formatPrice(priceAtRow, precision),
                            plotWidth + 10f,
                            y + 8f,
                            textPaint
                        )
                    }

                    // Vertical Time Grid + MT Period Separators + Bottom Time Labels
                    val vertSteps = 4
                    for (v in 0 until vertSteps) {
                        val localIdx = ((v.toFloat() + 0.5f) / vertSteps * barCount).toInt().coerceIn(0, barCount - 1)
                        val x = (localIdx + 0.5f) * stepX
                        if (visualConfig.showGrid) {
                            drawLine(
                                color = themeColors.gridColor,
                                start = Offset(x, topPad),
                                end = Offset(x, topPad + plotHeight),
                                strokeWidth = 1f
                            )
                        }
                        val tsLabel = timeFmt.format(Instant.ofEpochSecond(slice[localIdx].epochSeconds))
                        drawContext.canvas.nativeCanvas.drawText(
                            tsLabel,
                            (x - 42f).coerceIn(4f, plotWidth - 95f),
                            size.height - 8f,
                            textPaint
                        )
                    }

                    if (visualConfig.showPeriodSeparators && barCount > 12) {
                        val sepDash = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)
                        val stepBars = max(12, barCount / 3)
                        var idx = stepBars
                        while (idx < barCount - 2) {
                            val sx = (idx + 0.5f) * stepX
                            drawLine(
                                color = themeColors.borderColor.copy(alpha = 0.7f),
                                start = Offset(sx, topPad),
                                end = Offset(sx, topPad + plotHeight),
                                strokeWidth = 1.1f,
                                pathEffect = sepDash
                            )
                            idx += stepBars
                        }
                    }

                    // Right axis border
                    drawLine(
                        color = themeColors.borderColor,
                        start = Offset(plotWidth, 0f),
                        end = Offset(plotWidth, topPad + plotHeight),
                        strokeWidth = 1.5f
                    )

                    // Tick Volume Histogram at bottom 15% of plot
                    if (indicators.tickVolume) {
                        val hasRealVol = slice.any { it.volume > 0.0 }
                        val vols = slice.map { bar ->
                            if (hasRealVol) bar.volume else (bar.high - bar.low).coerceAtLeast(1e-8)
                        }
                        val maxVol = (vols.maxOrNull() ?: 1.0).coerceAtLeast(1e-8)
                        val volMaxHeight = plotHeight * 0.16f
                        val volBaseY = topPad + plotHeight
                        val volW = (stepX * 0.62f).coerceIn(2f, 18f)
                        slice.forEachIndexed { localIdx, bar ->
                            val frac = (vols[localIdx] / maxVol).toFloat().coerceIn(0.04f, 1f)
                            val h = volMaxHeight * frac
                            val x = (localIdx + 0.5f) * stepX
                            val vCol = if (bar.close >= bar.open) {
                                themeColors.bullColor.copy(alpha = 0.24f)
                            } else {
                                themeColors.bearColor.copy(alpha = 0.24f)
                            }
                            drawRect(
                                color = vCol,
                                topLeft = Offset(x - volW / 2f, volBaseY - h),
                                size = Size(volW, h)
                            )
                        }
                    }

                    // Ichimoku Cloud (Kumo) + Tenkan/Kijun
                    if (indicators.ichimoku) {
                        for (i in (startIdx + 1) until endIdx) {
                            val a0 = ichimoku.senkouA[i - 1]
                            val b0 = ichimoku.senkouB[i - 1]
                            val a1 = ichimoku.senkouA[i]
                            val b1 = ichimoku.senkouB[i]
                            if (a0 != null && b0 != null && a1 != null && b1 != null) {
                                val x0 = ((i - 1 - startIdx) + 0.5f) * stepX
                                val x1 = ((i - startIdx) + 0.5f) * stepX
                                val cloudColor = if (a1 >= b1) {
                                    themeColors.bullColor.copy(alpha = 0.15f)
                                } else {
                                    themeColors.bearColor.copy(alpha = 0.15f)
                                }
                                val path = Path().apply {
                                    moveTo(x0, priceToY(a0))
                                    lineTo(x1, priceToY(a1))
                                    lineTo(x1, priceToY(b1))
                                    lineTo(x0, priceToY(b0))
                                    close()
                                }
                                drawPath(path = path, color = cloudColor)
                            }
                        }
                        drawSubSeriesLine(ichimoku.senkouA, startIdx, endIdx, stepX, ::priceToY, themeColors.bullColor.copy(alpha = 0.45f), 1.3f)
                        drawSubSeriesLine(ichimoku.senkouB, startIdx, endIdx, stepX, ::priceToY, themeColors.bearColor.copy(alpha = 0.45f), 1.3f)
                        drawSubSeriesLine(ichimoku.tenkan, startIdx, endIdx, stepX, ::priceToY, CyanTelemetry, 1.8f)
                        drawSubSeriesLine(ichimoku.kijun, startIdx, endIdx, stepX, ::priceToY, GoldAccent, 2.0f)
                    }

                    // SMC Order Blocks & Fair Value Gaps
                    if (indicators.smcOverlays) {
                        val bullObTopY = priceToY(smcAnalysis.bullObHigh)
                        val bullObBotY = priceToY(smcAnalysis.bullObLow)
                        drawRect(
                            color = themeColors.bullColor.copy(alpha = 0.13f),
                            topLeft = Offset(0f, bullObTopY),
                            size = Size(plotWidth, (bullObBotY - bullObTopY).coerceAtLeast(6f))
                        )
                        val bearObTopY = priceToY(smcAnalysis.bearObHigh)
                        val bearObBotY = priceToY(smcAnalysis.bearObLow)
                        drawRect(
                            color = themeColors.bearColor.copy(alpha = 0.13f),
                            topLeft = Offset(0f, bearObTopY),
                            size = Size(plotWidth, (bearObBotY - bearObTopY).coerceAtLeast(6f))
                        )

                        smcAnalysis.fvgZones.forEach { fvg ->
                            if (fvg.startIdx in startIdx until endIdx) {
                                val localStart = fvg.startIdx - startIdx
                                val x0 = localStart * stepX
                                val yTop = priceToY(fvg.topPrice)
                                val yBot = priceToY(fvg.bottomPrice)
                                val fvgColor = if (fvg.isBullish) CyanTelemetry else GoldAccent
                                drawRect(
                                    color = fvgColor.copy(alpha = 0.18f),
                                    topLeft = Offset(x0, yTop),
                                    size = Size((plotWidth - x0).coerceAtLeast(18f), (yBot - yTop).coerceAtLeast(4f))
                                )
                            }
                        }

                        drawPriceTagLine(
                            y = priceToY(smcAnalysis.resistance),
                            plotWidth = plotWidth,
                            color = themeColors.bearColor.copy(alpha = 0.78f),
                            label = "BSL/OB",
                            dashed = false,
                            paint = tagTextPaint
                        )
                        drawPriceTagLine(
                            y = priceToY(smcAnalysis.support),
                            plotWidth = plotWidth,
                            color = themeColors.bullColor.copy(alpha = 0.78f),
                            label = "SSL/OB",
                            dashed = false,
                            paint = tagTextPaint
                        )
                    }

                    // Support & Resistance Dashed Lines
                    if (indicators.supportResistance) {
                        drawPriceTagLine(
                            y = priceToY(smcAnalysis.resistance),
                            plotWidth = plotWidth,
                            color = themeColors.bearColor,
                            label = "R1 ${TradingCalculators.formatPrice(smcAnalysis.resistance, precision)}",
                            dashed = true,
                            paint = tagTextPaint
                        )
                        drawPriceTagLine(
                            y = priceToY(smcAnalysis.support),
                            plotWidth = plotWidth,
                            color = themeColors.bullColor,
                            label = "S1 ${TradingCalculators.formatPrice(smcAnalysis.support, precision)}",
                            dashed = true,
                            paint = tagTextPaint
                        )
                    }

                    // Bollinger Bands Envelope
                    if (indicators.bollingerBands) {
                        drawSubSeriesLine(bb20.upper, startIdx, endIdx, stepX, ::priceToY, VioletBB.copy(alpha = 0.85f), 2.1f)
                        drawSubSeriesLine(bb20.mid, startIdx, endIdx, stepX, ::priceToY, VioletBB.copy(alpha = 0.45f), 1.4f)
                        drawSubSeriesLine(bb20.lower, startIdx, endIdx, stepX, ::priceToY, VioletBB.copy(alpha = 0.85f), 2.1f)
                    }

                    // Render Selected Candlestick Style (Classic, Hollow, Heikin-Ashi, MT OHLC Bars, Pro Bordered)
                    slice.forEachIndexed { localIdx, bar ->
                        val centerX = (localIdx + 0.5f) * stepX
                        val bull = bar.close >= bar.open
                        val color = if (bull) themeColors.bullColor else themeColors.bearColor

                        val yHigh = priceToY(bar.high)
                        val yLow = priceToY(bar.low)
                        val yOpen = priceToY(bar.open)
                        val yClose = priceToY(bar.close)
                        val bodyTop = min(yOpen, yClose)
                        val bodyHeight = max(abs(yClose - yOpen), 3f)
                        val left = centerX - candleBodyW / 2f

                        when (visualConfig.candleStyle) {
                            CandleStyleOption.OHLC_BARS -> {
                                val tickLen = max(candleBodyW * 0.55f, 3f)
                                drawLine(color, Offset(centerX, yHigh), Offset(centerX, yLow), strokeWidth = 2.4f)
                                drawLine(color, Offset(centerX - tickLen, yOpen), Offset(centerX, yOpen), strokeWidth = 2.4f)
                                drawLine(color, Offset(centerX, yClose), Offset(centerX + tickLen, yClose), strokeWidth = 2.4f)
                            }
                            CandleStyleOption.HOLLOW -> {
                                if (bull) {
                                    // Draw wicks only outside hollow body
                                    drawLine(color, Offset(centerX, yHigh), Offset(centerX, bodyTop), strokeWidth = 2.0f)
                                    drawLine(color, Offset(centerX, bodyTop + bodyHeight), Offset(centerX, yLow), strokeWidth = 2.0f)
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(left, bodyTop),
                                        size = Size(candleBodyW, bodyHeight),
                                        style = Stroke(width = 2.0f)
                                    )
                                } else {
                                    drawLine(color, Offset(centerX, yHigh), Offset(centerX, yLow), strokeWidth = 2.2f)
                                    drawRect(color, Offset(left, bodyTop), Size(candleBodyW, bodyHeight))
                                }
                            }
                            CandleStyleOption.BORDERED -> {
                                drawLine(color, Offset(centerX, yHigh), Offset(centerX, yLow), strokeWidth = 2.1f)
                                drawRect(
                                    color = color.copy(alpha = 0.45f),
                                    topLeft = Offset(left, bodyTop),
                                    size = Size(candleBodyW, bodyHeight)
                                )
                                drawRect(
                                    color = color,
                                    topLeft = Offset(left, bodyTop),
                                    size = Size(candleBodyW, bodyHeight),
                                    style = Stroke(width = 2.0f)
                                )
                            }
                            CandleStyleOption.CLASSIC, CandleStyleOption.HEIKIN_ASHI -> {
                                drawLine(color, Offset(centerX, yHigh), Offset(centerX, yLow), strokeWidth = 2.2f)
                                drawRect(color, Offset(left, bodyTop), Size(candleBodyW, bodyHeight))
                            }
                        }
                    }

                    // Moving Averages Overlays
                    if (indicators.ema20) {
                        drawSubSeriesLine(ema20, startIdx, endIdx, stepX, ::priceToY, CyanTelemetry, 2.8f)
                    }
                    if (indicators.sma50) {
                        drawSubSeriesLine(sma50, startIdx, endIdx, stepX, ::priceToY, GoldAccent, 2.8f)
                    }
                    if (indicators.ema200) {
                        drawSubSeriesLine(ema200, startIdx, endIdx, stepX, ::priceToY, Ema200Pink, 3.0f)
                    }

                    // Parabolic SAR Dots
                    if (indicators.parabolicSar) {
                        val radius = (stepX * 0.22f).coerceIn(2.6f, 5.2f)
                        for (i in startIdx until endIdx) {
                            val pt = psar.getOrNull(i) ?: continue
                            val x = ((i - startIdx) + 0.5f) * stepX
                            val y = priceToY(pt.value)
                            if (y in topPad..(topPad + plotHeight)) {
                                drawCircle(
                                    color = if (pt.isBullish) SarAmber else themeColors.bearColor,
                                    radius = radius,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }

                    // SMC BOS / CHOCH / FVG badges
                    if (indicators.smcOverlays) {
                        smcAnalysis.structureEvents.forEach { ev ->
                            if (ev.index in startIdx until endIdx) {
                                val localIdx = ev.index - startIdx
                                val x = (localIdx + 0.5f) * stepX
                                val y = priceToY(ev.price) + if (ev.isBullish) -14f else 24f
                                val col = if (ev.isBullish) themeColors.bullColor else GoldAccent
                                drawCircle(color = col, radius = 5f, center = Offset(x, priceToY(ev.price)))
                                drawContext.canvas.nativeCanvas.drawText(
                                    ev.label,
                                    (x - 24f).coerceIn(4f, plotWidth - 65f),
                                    y.coerceIn(22f, topPad + plotHeight - 6f),
                                    tagTextPaint
                                )
                            }
                        }
                    }

                    // Live Bid/Ask Lines or Last Price Line
                    val lastClose = candles.subList(startIdx, endIdx).last().close
                    val lastBull = candles.subList(startIdx, endIdx).last().close >= candles.subList(startIdx, endIdx).last().open
                    if (indicators.bidAskLines) {
                        val askPrice = lastClose + spreadPrice
                        val askY = priceToY(askPrice)
                        val bidY = priceToY(lastClose)
                        drawLine(
                            color = themeColors.bearColor.copy(alpha = 0.78f),
                            start = Offset(0f, askY),
                            end = Offset(plotWidth, askY),
                            strokeWidth = 1.4f
                        )
                        if (abs(askY - bidY) > 26f) {
                            drawPriceTagLine(
                                y = askY,
                                plotWidth = plotWidth,
                                color = themeColors.bearColor.copy(alpha = 0.9f),
                                label = TradingCalculators.formatPrice(askPrice, precision),
                                dashed = false,
                                paint = tagTextPaint
                            )
                        }
                        drawPriceTagLine(
                            y = bidY,
                            plotWidth = plotWidth,
                            color = if (lastBull) themeColors.bullColor else themeColors.bearColor,
                            label = TradingCalculators.formatPrice(lastClose, precision),
                            dashed = true,
                            paint = tagTextPaint
                        )
                    } else {
                        drawPriceTagLine(
                            y = priceToY(lastClose),
                            plotWidth = plotWidth,
                            color = if (lastBull) themeColors.bullColor else themeColors.bearColor,
                            label = TradingCalculators.formatPrice(lastClose, precision),
                            dashed = true,
                            paint = tagTextPaint
                        )
                    }

                    // Interactive Crosshair Overlay
                    crosshairIndex?.let { selIdx ->
                        if (selIdx in startIdx until endIdx) {
                            val localIdx = selIdx - startIdx
                            val cx = (localIdx + 0.5f) * stepX
                            val bar = displayCandles[selIdx]
                            val cy = priceToY(bar.close)
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            val crossColor = if (themeColors.isLightBg) Color(0xFF0F172A).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f)
                            drawLine(
                                color = crossColor,
                                start = Offset(cx, topPad),
                                end = Offset(cx, topPad + plotHeight),
                                strokeWidth = 1.5f,
                                pathEffect = dash
                            )
                            drawLine(
                                color = crossColor,
                                start = Offset(0f, cy),
                                end = Offset(plotWidth, cy),
                                strokeWidth = 1.5f,
                                pathEffect = dash
                            )
                            drawCircle(color = CyanTelemetry, radius = 7f, center = Offset(cx, cy))
                        }
                    }
                }

                // Crosshair Info Overlay Pill when trader taps a candle
                if (crosshairIndex != null) {
                    Surface(
                        color = TerminalSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        val rsiStr = if (indicators.rsi14) rsi14.getOrNull(activeIdx)?.let { " · RSI %.1f".format(it) } ?: "" else ""
                        val atrStr = if (indicators.atr14) atr14.getOrNull(activeIdx)?.let { " · ATR ${TradingCalculators.formatPrice(it, precision)}" } ?: "" else ""
                        Text(
                            text = "$activeBarTime · C ${TradingCalculators.formatPrice(activeBar.close, precision)}$rsiStr$atrStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Stacked MT4/MT5 Oscillator Sub-Windows
            IndicatorSubWindowsStack(
                indicators = indicators,
                themeColors = themeColors,
                showGrid = visualConfig.showGrid,
                startIdx = startIdx,
                endIdx = endIdx,
                activeIdx = activeIdx,
                precision = precision,
                rsi14 = rsi14,
                macdData = macdData,
                stochData = stochData,
                atr14 = atr14,
                textPaint = textPaint,
                compactHeight = isFullscreen
            )

            // Active Overlay Legend Footer inside chart frame
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalSurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (indicators.ema20) LegendDot("EMA20", CyanTelemetry)
                    if (indicators.sma50) LegendDot("SMA50", GoldAccent)
                    if (indicators.ema200) LegendDot("EMA200", Ema200Pink)
                    if (indicators.bollingerBands) LegendDot("BB(20,2)", VioletBB)
                    if (indicators.parabolicSar) LegendDot("PSAR", SarAmber)
                    if (indicators.ichimoku) LegendDot("Ichimoku", themeColors.bullColor)
                    if (indicators.tickVolume) LegendDot("Vol", CyanTelemetry.copy(alpha = 0.7f))
                    if (indicators.smcOverlays) LegendDot("SMC", themeColors.bullColor)
                    if (indicators.stochastic) LegendDot("Stoch", CyanTelemetry)
                    if (indicators.atr14) LegendDot("ATR", themeColors.bullColor)
                }
                Text(
                    text = "${visualConfig.background.label} · ${visualConfig.candleStyle.label} · Tap candle for crosshair · Pinch/Drag to zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OhlcChip(label: String, value: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TabularPriceStyle.copy(fontSize = 11.sp), color = color)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, RoundedCornerShape(50))
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

private fun DrawScope.drawPriceTagLine(
    y: Float,
    plotWidth: Float,
    color: Color,
    label: String,
    dashed: Boolean,
    paint: Paint
) {
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = Offset(0f, y),
        end = Offset(plotWidth, y),
        strokeWidth = 1.6f,
        pathEffect = effect
    )
    drawRect(
        color = color,
        topLeft = Offset(plotWidth + 4f, y - 14f),
        size = Size(134f, 28f)
    )
    drawContext.canvas.nativeCanvas.drawText(
        label.take(10),
        plotWidth + 10f,
        y + 8f,
        paint
    )
}

private fun formatCompactVolume(vol: Double): String {
    return when {
        vol >= 1_000_000_000 -> "%.1fB".format(vol / 1_000_000_000)
        vol >= 1_000_000 -> "%.1fM".format(vol / 1_000_000)
        vol >= 1_000 -> "%.1fK".format(vol / 1_000)
        else -> "%.0f".format(vol)
    }
}
