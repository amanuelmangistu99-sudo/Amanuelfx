package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CandlePaletteOption
import com.example.data.model.ChartBackgroundTheme
import com.example.data.model.ChartVisualConfig
import com.example.data.model.IndicatorConfig
import com.example.domain.MacdSeries
import com.example.domain.StochasticSeries
import com.example.domain.TradingCalculators
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val VioletRsi = Color(0xFFA78BFA)
private val StochDColor = Color(0xFFFB923C)
private val AtrColor = Color(0xFF34D399)

data class ChartThemeColors(
    val bgTop: Color,
    val bgBottom: Color,
    val gridColor: Color,
    val borderColor: Color,
    val axisTextHex: String,
    val watermarkHex: String,
    val bullColor: Color,
    val bearColor: Color,
    val isLightBg: Boolean
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(bgTop, bgBottom))
}

fun resolveChartThemeColors(cfg: ChartVisualConfig): ChartThemeColors {
    val (bull, bear) = when (cfg.palette) {
        CandlePaletteOption.EMERALD_CRIMSON -> EmeraldBull to CrimsonBear
        CandlePaletteOption.CYAN_ROSE -> Color(0xFF06B6D4) to Color(0xFFF43F5E)
        CandlePaletteOption.MT_CLASSIC -> Color(0xFF22C55E) to Color(0xFFDC2626)
        CandlePaletteOption.MONOCHROME -> {
            if (cfg.background == ChartBackgroundTheme.CRISP_LIGHT) {
                Color(0xFF0F172A) to Color(0xFF64748B)
            } else {
                Color(0xFFF1F5F9) to Color(0xFF64748B)
            }
        }
    }

    return when (cfg.background) {
        ChartBackgroundTheme.MIDNIGHT_TERMINAL -> ChartThemeColors(
            bgTop = Color(0xFF0D172B),
            bgBottom = Color(0xFF060A14),
            gridColor = Color(0xFF172540),
            borderColor = GridOutline,
            axisTextHex = "#94A3B8",
            watermarkHex = "#1E293B",
            bullColor = bull,
            bearColor = bear,
            isLightBg = false
        )
        ChartBackgroundTheme.OBSIDIAN_DARK -> ChartThemeColors(
            bgTop = Color(0xFF070B14),
            bgBottom = Color(0xFF070B14),
            gridColor = Color(0xFF131C2E),
            borderColor = GridOutline,
            axisTextHex = "#94A3B8",
            watermarkHex = "#182235",
            bullColor = bull,
            bearColor = bear,
            isLightBg = false
        )
        ChartBackgroundTheme.TRADINGVIEW_SLATE -> ChartThemeColors(
            bgTop = Color(0xFF161A25),
            bgBottom = Color(0xFF11151E),
            gridColor = Color(0xFF212635),
            borderColor = Color(0xFF2A2E39),
            axisTextHex = "#9DB2CE",
            watermarkHex = "#242A3A",
            bullColor = bull,
            bearColor = bear,
            isLightBg = false
        )
        ChartBackgroundTheme.QUANT_EMERALD -> ChartThemeColors(
            bgTop = Color(0xFF071917),
            bgBottom = Color(0xFF040D0C),
            gridColor = Color(0xFF102E29),
            borderColor = Color(0xFF163E37),
            axisTextHex = "#99B8B2",
            watermarkHex = "#11332D",
            bullColor = bull,
            bearColor = bear,
            isLightBg = false
        )
        ChartBackgroundTheme.AMOLED_BLACK -> ChartThemeColors(
            bgTop = Color(0xFF000000),
            bgBottom = Color(0xFF020408),
            gridColor = Color(0xFF111827),
            borderColor = Color(0xFF1F2937),
            axisTextHex = "#9CA3AF",
            watermarkHex = "#141A24",
            bullColor = bull,
            bearColor = bear,
            isLightBg = false
        )
        ChartBackgroundTheme.CRISP_LIGHT -> ChartThemeColors(
            bgTop = Color(0xFFF8FAFC),
            bgBottom = Color(0xFFF1F5F9),
            gridColor = Color(0xFFE2E8F0),
            borderColor = Color(0xFFCBD5E1),
            axisTextHex = "#334155",
            watermarkHex = "#E2E8F0",
            bullColor = bull,
            bearColor = bear,
            isLightBg = true
        )
    }
}

@Composable
fun IndicatorSubWindowsStack(
    indicators: IndicatorConfig,
    themeColors: ChartThemeColors,
    showGrid: Boolean,
    startIdx: Int,
    endIdx: Int,
    activeIdx: Int,
    precision: Int,
    rsi14: List<Double?>,
    macdData: MacdSeries,
    stochData: StochasticSeries,
    atr14: List<Double?>,
    textPaint: Paint,
    compactHeight: Boolean
) {
    val activeCount = listOf(
        indicators.rsi14,
        indicators.macd,
        indicators.stochastic,
        indicators.atr14
    ).count { it }
    if (activeCount == 0) return

    val paneHeight: Dp = when {
        compactHeight && activeCount >= 3 -> 54.dp
        compactHeight -> 66.dp
        activeCount >= 3 -> 68.dp
        else -> 82.dp
    }

    val labelColor = if (themeColors.isLightBg) Color(0xFF334155) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        if (indicators.rsi14) {
            val valAtBar = rsi14.getOrNull(activeIdx)
            val rsiTxt = valAtBar?.let { "%.1f".format(it) } ?: "--"
            val rsiColor = when {
                valAtBar != null && valAtBar >= 70.0 -> themeColors.bearColor
                valAtBar != null && valAtBar <= 30.0 -> themeColors.bullColor
                else -> VioletRsi
            }
            SubWindowFrame(
                title = "RSI(14)",
                valueText = rsiTxt,
                valueColor = rsiColor,
                labelColor = labelColor,
                themeColors = themeColors,
                height = paneHeight
            ) {
                val rightGutter = 142f
                val plotWidth = (size.width - rightGutter).coerceAtLeast(1f)
                val padY = 20f
                val plotH = (size.height - padY - 8f).coerceAtLeast(1f)
                val barCount = (endIdx - startIdx).coerceAtLeast(1)
                val stepX = plotWidth / barCount.toFloat()

                drawRightBorder(themeColors.borderColor, plotWidth, size.height)

                fun rsiY(v: Double): Float = padY + plotH * (1f - (v / 100.0).toFloat())
                val y70 = rsiY(70.0)
                val y50 = rsiY(50.0)
                val y30 = rsiY(30.0)
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                drawLine(themeColors.bearColor.copy(alpha = 0.45f), Offset(0f, y70), Offset(plotWidth, y70), 1.2f, pathEffect = dash)
                if (showGrid) {
                    drawLine(themeColors.gridColor, Offset(0f, y50), Offset(plotWidth, y50), 1f)
                }
                drawLine(themeColors.bullColor.copy(alpha = 0.45f), Offset(0f, y30), Offset(plotWidth, y30), 1.2f, pathEffect = dash)
                drawContext.canvas.nativeCanvas.drawText("70", plotWidth + 12f, y70 + 7f, textPaint)
                drawContext.canvas.nativeCanvas.drawText("30", plotWidth + 12f, y30 + 7f, textPaint)
                drawSubSeriesLine(rsi14, startIdx, endIdx, stepX, ::rsiY, VioletRsi, 2.3f)
            }
        }

        if (indicators.macd) {
            val mVal = macdData.macd.getOrNull(activeIdx)
            val sVal = macdData.signal.getOrNull(activeIdx)
            val macdTxt = if (mVal != null && sVal != null) {
                "${"%.4f".format(mVal)} / ${"%.4f".format(sVal)}"
            } else "--"
            SubWindowFrame(
                title = "MACD(12,26,9)",
                valueText = macdTxt,
                valueColor = CyanTelemetry,
                labelColor = labelColor,
                themeColors = themeColors,
                height = paneHeight
            ) {
                val rightGutter = 142f
                val plotWidth = (size.width - rightGutter).coerceAtLeast(1f)
                val padY = 20f
                val plotH = (size.height - padY - 8f).coerceAtLeast(1f)
                val barCount = (endIdx - startIdx).coerceAtLeast(1)
                val stepX = plotWidth / barCount.toFloat()

                drawRightBorder(themeColors.borderColor, plotWidth, size.height)

                val macdSlice = (startIdx until endIdx).mapNotNull { macdData.hist[it] } +
                    (startIdx until endIdx).mapNotNull { macdData.macd[it] } +
                    (startIdx until endIdx).mapNotNull { macdData.signal[it] }
                val maxAbs = (macdSlice.maxOfOrNull { abs(it) } ?: 0.001).coerceAtLeast(1e-7)
                fun macdY(v: Double): Float {
                    val norm = ((v / maxAbs).toFloat() + 1f) / 2f
                    return padY + plotH * (1f - norm)
                }
                val zeroY = macdY(0.0)
                if (showGrid) {
                    drawLine(themeColors.gridColor, Offset(0f, zeroY), Offset(plotWidth, zeroY), 1.2f)
                }

                val histW = (stepX * 0.55f).coerceIn(2f, 16f)
                for (i in startIdx until endIdx) {
                    val hVal = macdData.hist[i] ?: continue
                    val x = ((i - startIdx) + 0.5f) * stepX
                    val yVal = macdY(hVal)
                    val top = min(yVal, zeroY)
                    val h = max(abs(yVal - zeroY), 2f)
                    drawRect(
                        color = if (hVal >= 0) themeColors.bullColor.copy(alpha = 0.58f) else themeColors.bearColor.copy(alpha = 0.58f),
                        topLeft = Offset(x - histW / 2f, top),
                        size = Size(histW, h)
                    )
                }
                drawSubSeriesLine(macdData.macd, startIdx, endIdx, stepX, ::macdY, CyanTelemetry, 2.1f)
                drawSubSeriesLine(macdData.signal, startIdx, endIdx, stepX, ::macdY, GoldAccent, 2.1f)
                drawContext.canvas.nativeCanvas.drawText("0.0", plotWidth + 12f, zeroY + 7f, textPaint)
            }
        }

        if (indicators.stochastic) {
            val kVal = stochData.kLine.getOrNull(activeIdx)
            val dVal = stochData.dLine.getOrNull(activeIdx)
            val stochTxt = if (kVal != null && dVal != null) {
                "%K ${"%.1f".format(kVal)} · %D ${"%.1f".format(dVal)}"
            } else "--"
            SubWindowFrame(
                title = "Stoch(14,3,3)",
                valueText = stochTxt,
                valueColor = CyanTelemetry,
                labelColor = labelColor,
                themeColors = themeColors,
                height = paneHeight
            ) {
                val rightGutter = 142f
                val plotWidth = (size.width - rightGutter).coerceAtLeast(1f)
                val padY = 20f
                val plotH = (size.height - padY - 8f).coerceAtLeast(1f)
                val barCount = (endIdx - startIdx).coerceAtLeast(1)
                val stepX = plotWidth / barCount.toFloat()

                drawRightBorder(themeColors.borderColor, plotWidth, size.height)

                fun stochY(v: Double): Float = padY + plotH * (1f - (v / 100.0).toFloat())
                val y80 = stochY(80.0)
                val y20 = stochY(20.0)
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                drawLine(themeColors.bearColor.copy(alpha = 0.45f), Offset(0f, y80), Offset(plotWidth, y80), 1.2f, pathEffect = dash)
                drawLine(themeColors.bullColor.copy(alpha = 0.45f), Offset(0f, y20), Offset(plotWidth, y20), 1.2f, pathEffect = dash)
                drawContext.canvas.nativeCanvas.drawText("80", plotWidth + 12f, y80 + 7f, textPaint)
                drawContext.canvas.nativeCanvas.drawText("20", plotWidth + 12f, y20 + 7f, textPaint)
                drawSubSeriesLine(stochData.kLine, startIdx, endIdx, stepX, ::stochY, CyanTelemetry, 2.2f)
                drawSubSeriesLine(stochData.dLine, startIdx, endIdx, stepX, ::stochY, StochDColor, 2.0f)
            }
        }

        if (indicators.atr14) {
            val aVal = atr14.getOrNull(activeIdx)
            val atrTxt = aVal?.let { TradingCalculators.formatPrice(it, precision) } ?: "--"
            SubWindowFrame(
                title = "ATR(14)",
                valueText = atrTxt,
                valueColor = AtrColor,
                labelColor = labelColor,
                themeColors = themeColors,
                height = paneHeight
            ) {
                val rightGutter = 142f
                val plotWidth = (size.width - rightGutter).coerceAtLeast(1f)
                val padY = 20f
                val plotH = (size.height - padY - 8f).coerceAtLeast(1f)
                val barCount = (endIdx - startIdx).coerceAtLeast(1)
                val stepX = plotWidth / barCount.toFloat()

                drawRightBorder(themeColors.borderColor, plotWidth, size.height)

                val sliceVals = (startIdx until endIdx).mapNotNull { atr14.getOrNull(it) }
                if (sliceVals.isNotEmpty()) {
                    val minA = sliceVals.min()
                    val maxA = sliceVals.max()
                    val spanA = (maxA - minA).coerceAtLeast(maxA * 0.05 + 1e-8)
                    val lo = (minA - spanA * 0.1).coerceAtLeast(0.0)
                    val hi = maxA + spanA * 0.1
                    val rng = (hi - lo).coerceAtLeast(1e-8)
                    fun atrY(v: Double): Float = padY + plotH * (1f - ((v - lo) / rng).toFloat())

                    if (showGrid) {
                        drawLine(themeColors.gridColor, Offset(0f, atrY(maxA)), Offset(plotWidth, atrY(maxA)), 1f)
                    }
                    drawSubSeriesLine(atr14, startIdx, endIdx, stepX, ::atrY, AtrColor, 2.3f)
                    drawContext.canvas.nativeCanvas.drawText(
                        TradingCalculators.formatPrice(maxA, precision),
                        plotWidth + 10f,
                        padY + 12f,
                        textPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun SubWindowFrame(
    title: String,
    valueText: String,
    valueColor: Color,
    labelColor: Color,
    themeColors: ChartThemeColors,
    height: Dp,
    onDraw: DrawScope.() -> Unit
) {
    HorizontalDivider(color = themeColors.borderColor)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(themeColors.bgBottom)
    ) {
        Canvas(modifier = Modifier.fillMaxSize(), onDraw = onDraw)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$title: ",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun DrawScope.drawRightBorder(borderColor: Color, plotWidth: Float, height: Float) {
    drawLine(
        color = borderColor,
        start = Offset(plotWidth, 0f),
        end = Offset(plotWidth, height),
        strokeWidth = 1.5f
    )
}

internal fun DrawScope.drawSubSeriesLine(
    series: List<Double?>,
    startIdx: Int,
    endIdx: Int,
    stepX: Float,
    valueToY: (Double) -> Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path()
    var started = false
    for (i in startIdx until endIdx) {
        val v = series.getOrNull(i)
        if (v == null || v.isNaN()) continue
        val x = ((i - startIdx) + 0.5f) * stepX
        val y = valueToY(v)
        if (!started) {
            path.moveTo(x, y)
            started = true
        } else {
            path.lineTo(x, y)
        }
    }
    if (started) {
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
    }
}
