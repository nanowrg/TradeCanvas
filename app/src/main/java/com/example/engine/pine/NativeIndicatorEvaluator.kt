package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.Candle
import com.example.model.Timeframe
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Native Kotlin evaluators for complex DegenView-parity indicators that render multi-color
 * histograms, VPVR horizontal profile boxes, SMC Order Blocks / BOS / CHoCH, Fair Value Gaps,
 * Williams Fractals, Liquidity Sweeps, Trend Flips (ATR 10x3), Bollinger Squeeze, HTF EMA, and
 * Multi-TF Stats Table without requiring external libraries.
 */
object NativeIndicatorEvaluator {

    const val ID_VOL_TURNOVER = "cat_vol_turnover"
    const val ID_TREND_FLIPS = "cat_trend_flips"
    const val ID_VPVR = "cat_vpvr"
    const val ID_VOL_SPIKE = "cat_vol_spike"
    const val ID_WILLIAMS_FRACTALS = "cat_williams_fractals"
    const val ID_FVG = "cat_fvg"
    const val ID_SMC_OB = "cat_smc_ob"
    const val ID_LIQ_SWEEP = "cat_liq_sweep"
    const val ID_BB_SQUEEZE = "cat_bb_squeeze"
    const val ID_HTF_EMA = "cat_htf_ema"
    const val ID_STATS_TABLE = "cat_stats_table"

    private val nativeInputDefs: Map<String, List<PineInputDef>> = mapOf(
        ID_VOL_TURNOVER to listOf(
            PineInputDef("unitMode", "Métrica / Unit", "Volumen", PineInputType.StringOptionsInput(listOf("Volumen", "Turnover ($)")), "Volumen"),
            PineInputDef("maLength", "Vol MA", "Volumen", PineInputType.IntInput(2, 200), "20")
        ),
        ID_TREND_FLIPS to listOf(
            PineInputDef("atrLength", "ATR Periodo", "Trend Flips", PineInputType.IntInput(2, 100), "10"),
            PineInputDef("factor", "Factor ATR", "Trend Flips", PineInputType.FloatInput(0.5, 10.0, 0.1), "3.0")
        ),
        ID_VPVR to listOf(
            PineInputDef("bins", "Filas (Bins)", "VPVR", PineInputType.IntInput(8, 48), "24"),
            PineInputDef("lookbackBars", "Velas rango", "VPVR", PineInputType.IntInput(20, 500), "140"),
            PineInputDef("valueAreaPct", "Value Area %", "VPVR", PineInputType.IntInput(50, 90), "70")
        ),
        ID_VOL_SPIKE to listOf(
            PineInputDef("maLength", "Vol MA", "Volume Spike", PineInputType.IntInput(5, 200), "20"),
            PineInputDef("spikeMult", "Multiplicador Spike", "Volume Spike", PineInputType.FloatInput(1.2, 6.0, 0.1), "2.0")
        ),
        ID_WILLIAMS_FRACTALS to listOf(
            PineInputDef("period", "Velas por lado", "Fractals", PineInputType.IntInput(2, 5), "2")
        ),
        ID_FVG to listOf(
            PineInputDef("minGapAtr", "Gap mínimo (xATR)", "FVG", PineInputType.FloatInput(0.0, 2.0, 0.05), "0.15"),
            PineInputDef("maxBoxes", "Máx zonas FVG", "FVG", PineInputType.IntInput(3, 30), "12")
        ),
        ID_SMC_OB to listOf(
            PineInputDef("swingLen", "Swing Length", "SMC", PineInputType.IntInput(3, 20), "5"),
            PineInputDef("maxOrderBlocks", "Máx Order Blocks", "SMC", PineInputType.IntInput(2, 16), "8")
        ),
        ID_LIQ_SWEEP to listOf(
            PineInputDef("swingLen", "Swing Length", "Liquidity", PineInputType.IntInput(3, 25), "6"),
            PineInputDef("maxSweeps", "Máx Barridos", "Liquidity", PineInputType.IntInput(2, 20), "10")
        ),
        ID_BB_SQUEEZE to listOf(
            PineInputDef("bbLength", "BB Length", "Squeeze", PineInputType.IntInput(5, 100), "20"),
            PineInputDef("bbMult", "BB StdDev", "Squeeze", PineInputType.FloatInput(0.5, 5.0, 0.1), "2.0"),
            PineInputDef("kcLength", "KC Length", "Squeeze", PineInputType.IntInput(5, 100), "20"),
            PineInputDef("kcMult", "KC ATR Mult", "Squeeze", PineInputType.FloatInput(0.5, 5.0, 0.1), "1.5")
        ),
        ID_HTF_EMA to listOf(
            PineInputDef("htf", "Temporalidad HTF", "HTF EMA", PineInputType.StringOptionsInput(listOf("15m", "1h", "4h", "1d")), "4h"),
            PineInputDef("fastLen", "EMA Rápida", "HTF EMA", PineInputType.IntInput(2, 200), "21"),
            PineInputDef("slowLen", "EMA Lenta", "HTF EMA", PineInputType.IntInput(5, 400), "50")
        ),
        ID_STATS_TABLE to listOf(
            PineInputDef("rsiLength", "RSI Periodo", "Stats Table", PineInputType.IntInput(2, 50), "14"),
            PineInputDef("atrLength", "ATR Periodo", "Stats Table", PineInputType.IntInput(2, 50), "14"),
            PineInputDef(
                "position",
                "Esquina",
                "Stats Table",
                PineInputType.StringOptionsInput(listOf("Inferior izquierda", "Inferior derecha", "Superior izquierda", "Superior derecha")),
                "Inferior izquierda"
            )
        )
    )

    fun isNativeIndicator(scriptId: String): Boolean = scriptId in nativeInputDefs

    fun getInputsFor(scriptId: String): List<PineInputDef>? = nativeInputDefs[scriptId]

    fun evaluate(
        scriptId: String,
        scriptTitle: String,
        candles: List<Candle>,
        timeframe: Timeframe,
        overridesJson: String,
        series: CandleSeriesSnapshot? = null
    ): IndicatorRenderModel? {
        if (!isNativeIndicator(scriptId)) return null
        if (candles.isEmpty()) {
            return IndicatorRenderModel(
                scriptId = scriptId,
                scriptTitle = scriptTitle,
                hasSubpane = scriptId in setOf(ID_VOL_TURNOVER, ID_VOL_SPIKE, ID_BB_SQUEEZE)
            )
        }
        val s = series?.takeIf { it.size == candles.size } ?: CandleSeriesSnapshot.fromCandles(candles)
        val overrides = parseOverrides(overridesJson)
        return when (scriptId) {
            ID_VOL_TURNOVER -> evalVolumeTurnover(scriptId, scriptTitle, s, overrides)
            ID_TREND_FLIPS -> evalTrendFlips(scriptId, scriptTitle, s, overrides)
            ID_VPVR -> evalVpvr(scriptId, scriptTitle, s, overrides)
            ID_VOL_SPIKE -> evalVolumeSpike(scriptId, scriptTitle, s, overrides)
            ID_WILLIAMS_FRACTALS -> evalWilliamsFractals(scriptId, scriptTitle, s, overrides)
            ID_FVG -> evalFairValueGaps(scriptId, scriptTitle, s, overrides)
            ID_SMC_OB -> evalSmcOrderBlocks(scriptId, scriptTitle, s, overrides)
            ID_LIQ_SWEEP -> evalLiquiditySweeps(scriptId, scriptTitle, s, overrides)
            ID_BB_SQUEEZE -> evalBollingerSqueeze(scriptId, scriptTitle, s, overrides)
            ID_HTF_EMA -> evalHtfEma(scriptId, scriptTitle, s, timeframe, overrides)
            ID_STATS_TABLE -> evalStatsTable(scriptId, scriptTitle, s, timeframe, overrides)
            else -> null
        }
    }

    private fun evalVolumeTurnover(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val open = s.open
        val close = s.close
        val volume = s.volume
        val unitMode = overrides["unitMode"] ?: "Volumen"
        val maLen = (overrides["maLength"]?.toIntOrNull() ?: 20).coerceIn(2, 200)
        val useTurnover = unitMode.contains("Turnover", ignoreCase = true)

        val baseVol = if (useTurnover) null else DoubleArray(n) { volume[it].coerceAtLeast(0.0) }
        val turnoverArr = DoubleArray(n) { volume[it].coerceAtLeast(0.0) * close[it].coerceAtLeast(0.0) }
        val primary = if (useTurnover) turnoverArr else baseVol!!
        val primaryMa = PineTechnicalLib.sma(primary, maLen)

        val bullCol = Color(0xFF00E676).copy(alpha = 0.78f)
        val bearCol = Color(0xFFFF3B69).copy(alpha = 0.78f)
        val barColors = Array<Color?>(n) { i ->
            if (close[i] >= open[i]) bullCol else bearCol
        }
        val latestTurnover = turnoverArr.lastOrNull() ?: 0.0
        val titleWithTurnover = "$scriptTitle · ${formatCompactUsd(latestTurnover)}"

        val subPlots = listOf(
            PlotSeries(
                id = "vol_main",
                title = if (useTurnover) "Turnover ($)" else "Volume",
                values = primary,
                colors = barColors,
                defaultColor = bullCol,
                lineWidth = 2,
                forceOverlay = false,
                style = PinePlotStyle.HISTOGRAM
            ),
            PlotSeries(
                id = "vol_ma",
                title = if (useTurnover) "Turnover MA($maLen)" else "Vol MA($maLen)",
                values = primaryMa,
                defaultColor = Color(0xFFFACC15),
                lineWidth = 2,
                forceOverlay = false,
                style = PinePlotStyle.LINE
            ),
            PlotSeries(
                id = "vol_turnover_ref",
                title = "Turnover ($)",
                values = turnoverArr,
                defaultColor = Color(0xFF38BDF8),
                lineWidth = 1,
                forceOverlay = false,
                style = PinePlotStyle.LINE,
                visible = false
            )
        )
        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = titleWithTurnover,
            subpanePlots = subPlots,
            hasSubpane = true
        )
    }

    private fun evalTrendFlips(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val atrLen = (overrides["atrLength"]?.toIntOrNull() ?: 10).coerceIn(2, 100)
        val factor = (overrides["factor"]?.toDoubleOrNull() ?: 3.0).coerceIn(0.5, 10.0)
        val high = s.high
        val low = s.low
        val close = s.close
        val timeMs = s.timeMs
        val (st, dir) = PineTechnicalLib.supertrend(high, low, close, factor, atrLen)

        val bullCol = Color(0xFF00E676)
        val bearCol = Color(0xFFFF3B69)
        val colors = Array<Color?>(n) { i -> if (dir[i] < 0.0) bullCol else bearCol }
        val labels = mutableListOf<PineLabel>()
        val alerts = mutableListOf<PineAlertTrigger>()

        for (i in 1 until n) {
            if (st[i].isNaN() || st[i - 1].isNaN()) continue
            if (dir[i] < 0.0 && dir[i - 1] > 0.0) {
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = low[i],
                        text = "FLIP ▲",
                        style = PineLabelStyle.LABEL_UP,
                        bgColor = bullCol.copy(alpha = 0.90f),
                        textColor = Color(0xFF0B0E14),
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                if (i == n - 1) {
                    alerts.add(PineAlertTrigger("Trend Flip Bullish", "ATR(${atrLen}x${factor}) flipped Bullish", i, timeMs[i]))
                }
            } else if (dir[i] > 0.0 && dir[i - 1] < 0.0) {
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = high[i],
                        text = "FLIP ▼",
                        style = PineLabelStyle.LABEL_DOWN,
                        bgColor = bearCol.copy(alpha = 0.90f),
                        textColor = Color.White,
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                if (i == n - 1) {
                    alerts.add(PineAlertTrigger("Trend Flip Bearish", "ATR(${atrLen}x${factor}) flipped Bearish", i, timeMs[i]))
                }
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            overlayPlots = listOf(
                PlotSeries(
                    id = "trend_flip_trail",
                    title = "Trend Flip ($atrLen×$factor)",
                    values = st,
                    colors = colors,
                    defaultColor = bullCol,
                    lineWidth = 2,
                    forceOverlay = true,
                    style = PinePlotStyle.LINE
                )
            ),
            labels = labels.takeLast(40),
            alertTriggers = alerts,
            hasSubpane = false
        )
    }

    private fun evalVpvr(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val open = s.open
        val high = s.high
        val low = s.low
        val close = s.close
        val volume = s.volume
        val bins = (overrides["bins"]?.toIntOrNull() ?: 24).coerceIn(8, 48)
        val lookback = (overrides["lookbackBars"]?.toIntOrNull() ?: 140).coerceIn(20, 500)
        val vaPct = (overrides["valueAreaPct"]?.toIntOrNull() ?: 70).coerceIn(50, 95) / 100.0

        val startIdx = max(0, n - lookback)
        val endIdx = n - 1
        var minLow = Double.POSITIVE_INFINITY
        var maxHigh = Double.NEGATIVE_INFINITY
        for (i in startIdx..endIdx) {
            if (low[i] < minLow) minLow = low[i]
            if (high[i] > maxHigh) maxHigh = high[i]
        }
        if (!minLow.isFinite() || !maxHigh.isFinite() || maxHigh - minLow <= 1e-12) {
            return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        }

        val step = (maxHigh - minLow) / bins
        val bullVols = DoubleArray(bins)
        val bearVols = DoubleArray(bins)
        for (i in startIdx..endIdx) {
            val typical = (high[i] + low[i] + close[i]) / 3.0
            val binIdx = ((typical - minLow) / step).toInt().coerceIn(0, bins - 1)
            val v = volume[i].coerceAtLeast(1.0)
            if (close[i] >= open[i]) bullVols[binIdx] += v else bearVols[binIdx] += v
        }

        val totalVols = DoubleArray(bins) { bullVols[it] + bearVols[it] }
        val maxBinVol = totalVols.maxOrNull()?.coerceAtLeast(1e-9) ?: 1.0
        var pocIdx = 0
        for (b in 1 until bins) {
            if (totalVols[b] > totalVols[pocIdx]) pocIdx = b
        }

        val totalSum = totalVols.sum()
        var accVa = totalVols[pocIdx]
        var loVa = pocIdx
        var hiVa = pocIdx
        while (accVa < totalSum * vaPct && (loVa > 0 || hiVa < bins - 1)) {
            val leftV = if (loVa > 0) totalVols[loVa - 1] else -1.0
            val rightV = if (hiVa < bins - 1) totalVols[hiVa + 1] else -1.0
            if (rightV >= leftV && hiVa < bins - 1) {
                hiVa++
                accVa += totalVols[hiVa]
            } else if (loVa > 0) {
                loVa--
                accVa += totalVols[loVa]
            } else {
                break
            }
        }

        val maxBarWidth = max(6, min(32, (endIdx - startIdx + 1) / 3))
        val boxes = mutableListOf<PineBox>()
        for (b in 0 until bins) {
            val binVol = totalVols[b]
            if (binVol <= 0.0) continue
            val ratio = (binVol / maxBinVol).coerceIn(0.08, 1.0)
            val barW = max(1, (ratio * maxBarWidth).toInt())
            val rightBar = endIdx
            val leftBar = max(startIdx, rightBar - barW)
            val bottomP = minLow + b * step
            val topP = bottomP + step * 0.88
            val inVa = b in loVa..hiVa
            val isPoc = b == pocIdx
            val isBullDominant = bullVols[b] >= bearVols[b]
            val fillColor = when {
                isPoc -> Color(0xFFFACC15).copy(alpha = 0.55f)
                inVa && isBullDominant -> Color(0xFF00E676).copy(alpha = 0.34f)
                inVa -> Color(0xFFFF3B69).copy(alpha = 0.34f)
                else -> Color(0xFF64748B).copy(alpha = 0.22f)
            }
            val borderColor = when {
                isPoc -> Color(0xFFFACC15)
                inVa -> fillColor.copy(alpha = 0.70f)
                else -> fillColor.copy(alpha = 0.40f)
            }
            boxes.add(
                PineBox(
                    leftBarIndex = leftBar,
                    topPrice = topP,
                    rightBarIndex = rightBar,
                    bottomPrice = bottomP,
                    borderColor = borderColor,
                    bgColor = fillColor,
                    borderWidth = if (isPoc) 2 else 1,
                    forceOverlay = true
                )
            )
        }

        val pocPrice = minLow + (pocIdx + 0.5) * step
        val vahPrice = minLow + (hiVa + 1) * step
        val valPrice = minLow + loVa * step

        val lines = listOf(
            PineLine(startIdx, pocPrice, endIdx, pocPrice, Color(0xFFFACC15), 2, PineLineStyle.SOLID, true),
            PineLine(startIdx, vahPrice, endIdx, vahPrice, Color(0xFF38BDF8), 1, PineLineStyle.DASHED, true),
            PineLine(startIdx, valPrice, endIdx, valPrice, Color(0xFF38BDF8), 1, PineLineStyle.DASHED, true)
        )
        val labels = listOf(
            PineLabel(endIdx, pocPrice, "POC", PineLabelStyle.LABEL_RIGHT, Color(0xFFFACC15), Color(0xFF0B0E14), PineTextSize.TINY, true),
            PineLabel(endIdx, vahPrice, "VAH", PineLabelStyle.LABEL_RIGHT, Color(0xFF38BDF8), Color(0xFF0B0E14), PineTextSize.TINY, true),
            PineLabel(endIdx, valPrice, "VAL", PineLabelStyle.LABEL_RIGHT, Color(0xFF38BDF8), Color(0xFF0B0E14), PineTextSize.TINY, true)
        )

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            lines = lines,
            boxes = boxes,
            labels = labels,
            hasSubpane = false
        )
    }

    private fun evalVolumeSpike(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val open = s.open
        val high = s.high
        val low = s.low
        val close = s.close
        val rawVol = s.volume
        val timeMs = s.timeMs
        val maLen = (overrides["maLength"]?.toIntOrNull() ?: 20).coerceIn(5, 200)
        val spikeMult = (overrides["spikeMult"]?.toDoubleOrNull() ?: 2.0).coerceIn(1.2, 6.0)
        val vol = DoubleArray(n) { rawVol[it].coerceAtLeast(0.0) }
        val volMa = PineTechnicalLib.sma(vol, maLen)
        val rVol = DoubleArray(n) { i ->
            val ma = volMa[i]
            if (ma.isNaN() || ma <= 1e-12) 1.0 else (vol[i] / ma)
        }
        val colors = Array<Color?>(n) { i ->
            when {
                rVol[i] >= spikeMult && close[i] >= open[i] -> Color(0xFFCCFF00)
                rVol[i] >= spikeMult -> Color(0xFFFF3B69)
                else -> Color(0xFF64748B).copy(alpha = 0.55f)
            }
        }
        val labels = mutableListOf<PineLabel>()
        val alerts = mutableListOf<PineAlertTrigger>()
        for (i in maLen until n) {
            if (rVol[i] >= spikeMult) {
                val bull = close[i] >= open[i]
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = if (bull) high[i] else low[i],
                        text = "VOL ${String.format(Locale.US, "%.1f", rVol[i])}x",
                        style = if (bull) PineLabelStyle.LABEL_DOWN else PineLabelStyle.LABEL_UP,
                        bgColor = if (bull) Color(0xFFCCFF00) else Color(0xFFFF3B69),
                        textColor = if (bull) Color(0xFF0B0E14) else Color.White,
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                if (i == n - 1) {
                    alerts.add(
                        PineAlertTrigger(
                            title = "Volume Spike",
                            message = "Relative volume ${String.format(Locale.US, "%.2f", rVol[i])}x >= ${spikeMult}x",
                            barIndex = i,
                            barTimeMs = timeMs[i]
                        )
                    )
                }
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            subpanePlots = listOf(
                PlotSeries(
                    id = "vol_spike_rvol",
                    title = "Rel Vol (x)",
                    values = rVol,
                    colors = colors,
                    defaultColor = Color(0xFFCCFF00),
                    lineWidth = 2,
                    forceOverlay = false,
                    style = PinePlotStyle.HISTOGRAM
                ),
                PlotSeries(
                    id = "vol_spike_thresh",
                    title = "Spike ${spikeMult}x",
                    values = DoubleArray(n).also { it.fill(spikeMult) },
                    defaultColor = Color(0xFFFF9800),
                    lineWidth = 1,
                    forceOverlay = false,
                    style = PinePlotStyle.LINE
                )
            ),
            labels = labels.takeLast(25),
            alertTriggers = alerts,
            hasSubpane = true
        )
    }

    private fun evalWilliamsFractals(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val side = (overrides["period"]?.toIntOrNull() ?: 2).coerceIn(2, 5)
        val high = s.high
        val low = s.low
        val upPlot = DoubleArray(n).also { it.fill(Double.NaN) }
        val downPlot = DoubleArray(n).also { it.fill(Double.NaN) }
        val labels = mutableListOf<PineLabel>()

        for (i in side until (n - side)) {
            var isUp = true
            var isDown = true
            for (k in (i - side)..(i + side)) {
                if (k == i) continue
                if (high[k] >= high[i]) isUp = false
                if (low[k] <= low[i]) isDown = false
            }
            if (isUp) {
                upPlot[i] = high[i]
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = high[i],
                        text = "▼",
                        style = PineLabelStyle.LABEL_DOWN,
                        bgColor = Color(0xFFFF3B69).copy(alpha = 0.85f),
                        textColor = Color.White,
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
            }
            if (isDown) {
                downPlot[i] = low[i]
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = low[i],
                        text = "▲",
                        style = PineLabelStyle.LABEL_UP,
                        bgColor = Color(0xFF00E676).copy(alpha = 0.85f),
                        textColor = Color(0xFF0B0E14),
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            overlayPlots = listOf(
                PlotSeries("fractal_high", "Fractal High", upPlot, defaultColor = Color(0xFFFF3B69), lineWidth = 2, forceOverlay = true, style = PinePlotStyle.CIRCLES),
                PlotSeries("fractal_low", "Fractal Low", downPlot, defaultColor = Color(0xFF00E676), lineWidth = 2, forceOverlay = true, style = PinePlotStyle.CIRCLES)
            ),
            labels = labels.takeLast(50),
            hasSubpane = false
        )
    }

    private fun evalFairValueGaps(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        if (n < 4) return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        val minGapAtr = (overrides["minGapAtr"]?.toDoubleOrNull() ?: 0.15).coerceIn(0.0, 3.0)
        val maxBoxes = (overrides["maxBoxes"]?.toIntOrNull() ?: 12).coerceIn(2, 40)

        val high = s.high
        val low = s.low
        val close = s.close
        val atr = PineTechnicalLib.atr(high, low, close, 14)

        val boxes = mutableListOf<PineBox>()
        val labels = mutableListOf<PineLabel>()
        val bullCol = Color(0xFF00E676)
        val bearCol = Color(0xFFFF3B69)

        for (i in 2 until n) {
            val a = atr[i].takeIf { !it.isNaN() } ?: ((high[i] - low[i]).coerceAtLeast(1e-9))
            val minGap = a * minGapAtr
            // Bullish FVG: candle[i].low > candle[i-2].high
            val bullGap = low[i] - high[i - 2]
            if (bullGap > minGap) {
                var endBar = n - 1
                for (j in (i + 1) until n) {
                    if (low[j] <= high[i - 2]) {
                        endBar = j
                        break
                    }
                }
                if (endBar >= n - 60) {
                    boxes.add(
                        PineBox(
                            leftBarIndex = i - 1,
                            topPrice = low[i],
                            rightBarIndex = endBar,
                            bottomPrice = high[i - 2],
                            borderColor = bullCol.copy(alpha = 0.72f),
                            bgColor = bullCol.copy(alpha = 0.18f),
                            borderWidth = 1,
                            forceOverlay = true
                        )
                    )
                    labels.add(
                        PineLabel(
                            barIndex = i - 1,
                            price = (low[i] + high[i - 2]) * 0.5,
                            text = "FVG+",
                            style = PineLabelStyle.LABEL_LEFT,
                            bgColor = bullCol.copy(alpha = 0.78f),
                            textColor = Color(0xFF0B0E14),
                            size = PineTextSize.TINY,
                            forceOverlay = true
                        )
                    )
                }
            }
            // Bearish FVG: candle[i].high < candle[i-2].low
            val bearGap = low[i - 2] - high[i]
            if (bearGap > minGap) {
                var endBar = n - 1
                for (j in (i + 1) until n) {
                    if (high[j] >= low[i - 2]) {
                        endBar = j
                        break
                    }
                }
                if (endBar >= n - 60) {
                    boxes.add(
                        PineBox(
                            leftBarIndex = i - 1,
                            topPrice = low[i - 2],
                            rightBarIndex = endBar,
                            bottomPrice = high[i],
                            borderColor = bearCol.copy(alpha = 0.72f),
                            bgColor = bearCol.copy(alpha = 0.18f),
                            borderWidth = 1,
                            forceOverlay = true
                        )
                    )
                    labels.add(
                        PineLabel(
                            barIndex = i - 1,
                            price = (low[i - 2] + high[i]) * 0.5,
                            text = "FVG-",
                            style = PineLabelStyle.LABEL_LEFT,
                            bgColor = bearCol.copy(alpha = 0.78f),
                            textColor = Color.White,
                            size = PineTextSize.TINY,
                            forceOverlay = true
                        )
                    )
                }
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            boxes = boxes.takeLast(maxBoxes),
            labels = labels.takeLast(maxBoxes),
            hasSubpane = false
        )
    }

    private fun evalSmcOrderBlocks(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        if (n < 15) return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        val open = s.open
        val high = s.high
        val low = s.low
        val close = s.close
        val swingLen = (overrides["swingLen"]?.toIntOrNull() ?: 5).coerceIn(2, 20)
        val maxObs = (overrides["maxOrderBlocks"]?.toIntOrNull() ?: 8).coerceIn(2, 20)

        var lastSwingHighPrice = Double.NaN
        var lastSwingHighIdx = -1
        var lastSwingLowPrice = Double.NaN
        var lastSwingLowIdx = -1
        var structureBias = 0 // 1 = bullish, -1 = bearish

        val boxes = mutableListOf<PineBox>()
        val lines = mutableListOf<PineLine>()
        val labels = mutableListOf<PineLabel>()
        val bullCol = Color(0xFF00E676)
        val bearCol = Color(0xFFFF3B69)

        for (i in swingLen until n) {
            val pivotIdx = i - swingLen
            if (pivotIdx >= swingLen) {
                var isHigh = true
                var isLow = true
                val pHigh = high[pivotIdx]
                val pLow = low[pivotIdx]
                for (k in (pivotIdx - swingLen) until pivotIdx) {
                    if (high[k] >= pHigh) isHigh = false
                    if (low[k] <= pLow) isLow = false
                }
                for (k in (pivotIdx + 1)..(pivotIdx + swingLen)) {
                    if (high[k] > pHigh) isHigh = false
                    if (low[k] < pLow) isLow = false
                }
                if (isHigh) {
                    lastSwingHighPrice = pHigh
                    lastSwingHighIdx = pivotIdx
                }
                if (isLow) {
                    lastSwingLowPrice = pLow
                    lastSwingLowIdx = pivotIdx
                }
            }

            // Bullish BOS / CHoCH
            if (!lastSwingHighPrice.isNaN() && lastSwingHighIdx >= 0 && close[i] > lastSwingHighPrice) {
                val tag = if (structureBias == -1) "CHoCH ▲" else "BOS ▲"
                structureBias = 1
                lines.add(PineLine(lastSwingHighIdx, lastSwingHighPrice, i, lastSwingHighPrice, bullCol, 2, PineLineStyle.DASHED, true))
                labels.add(
                    PineLabel(
                        barIndex = (lastSwingHighIdx + i) / 2,
                        price = lastSwingHighPrice,
                        text = tag,
                        style = PineLabelStyle.LABEL_DOWN,
                        bgColor = bullCol.copy(alpha = 0.85f),
                        textColor = Color(0xFF0B0E14),
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                // Find last opposite (bearish) candle before displacement
                var obIdx = -1
                for (k in (i - 1) downTo max(0, lastSwingHighIdx - 6)) {
                    if (close[k] < open[k]) {
                        obIdx = k
                        break
                    }
                }
                if (obIdx >= 0) {
                    boxes.add(
                        PineBox(
                            leftBarIndex = obIdx,
                            topPrice = high[obIdx],
                            rightBarIndex = n - 1,
                            bottomPrice = low[obIdx],
                            borderColor = bullCol.copy(alpha = 0.78f),
                            bgColor = bullCol.copy(alpha = 0.16f),
                            borderWidth = 1,
                            forceOverlay = true
                        )
                    )
                }
                lastSwingHighPrice = Double.NaN
            }

            // Bearish BOS / CHoCH
            if (!lastSwingLowPrice.isNaN() && lastSwingLowIdx >= 0 && close[i] < lastSwingLowPrice) {
                val tag = if (structureBias == 1) "CHoCH ▼" else "BOS ▼"
                structureBias = -1
                lines.add(PineLine(lastSwingLowIdx, lastSwingLowPrice, i, lastSwingLowPrice, bearCol, 2, PineLineStyle.DASHED, true))
                labels.add(
                    PineLabel(
                        barIndex = (lastSwingLowIdx + i) / 2,
                        price = lastSwingLowPrice,
                        text = tag,
                        style = PineLabelStyle.LABEL_UP,
                        bgColor = bearCol.copy(alpha = 0.85f),
                        textColor = Color.White,
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                var obIdx = -1
                for (k in (i - 1) downTo max(0, lastSwingLowIdx - 6)) {
                    if (close[k] > open[k]) {
                        obIdx = k
                        break
                    }
                }
                if (obIdx >= 0) {
                    boxes.add(
                        PineBox(
                            leftBarIndex = obIdx,
                            topPrice = high[obIdx],
                            rightBarIndex = n - 1,
                            bottomPrice = low[obIdx],
                            borderColor = bearCol.copy(alpha = 0.78f),
                            bgColor = bearCol.copy(alpha = 0.16f),
                            borderWidth = 1,
                            forceOverlay = true
                        )
                    )
                }
                lastSwingLowPrice = Double.NaN
            }
        }

        if (!lastSwingHighPrice.isNaN() && lastSwingHighIdx in 0 until (n - 1)) {
            lines.add(PineLine(lastSwingHighIdx, lastSwingHighPrice, n - 1, lastSwingHighPrice, bullCol.copy(alpha = 0.6f), 1, PineLineStyle.DOTTED, true))
            labels.add(
                PineLabel(
                    barIndex = n - 1,
                    price = lastSwingHighPrice,
                    text = "Weak High",
                    style = PineLabelStyle.LABEL_LEFT,
                    bgColor = bullCol.copy(alpha = 0.7f),
                    textColor = Color(0xFF0B0E14),
                    size = PineTextSize.TINY,
                    forceOverlay = true
                )
            )
        }
        if (!lastSwingLowPrice.isNaN() && lastSwingLowIdx in 0 until (n - 1)) {
            lines.add(PineLine(lastSwingLowIdx, lastSwingLowPrice, n - 1, lastSwingLowPrice, bearCol.copy(alpha = 0.6f), 1, PineLineStyle.DOTTED, true))
            labels.add(
                PineLabel(
                    barIndex = n - 1,
                    price = lastSwingLowPrice,
                    text = "Weak Low",
                    style = PineLabelStyle.LABEL_LEFT,
                    bgColor = bearCol.copy(alpha = 0.7f),
                    textColor = Color.White,
                    size = PineTextSize.TINY,
                    forceOverlay = true
                )
            )
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            lines = lines.takeLast(maxObs * 2),
            boxes = boxes.takeLast(maxObs),
            labels = labels.takeLast(maxObs * 2),
            hasSubpane = false
        )
    }

    private fun evalLiquiditySweeps(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        if (n < 15) return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        val high = s.high
        val low = s.low
        val close = s.close
        val timeMs = s.timeMs
        val swingLen = (overrides["swingLen"]?.toIntOrNull() ?: 6).coerceIn(2, 25)
        val maxSweeps = (overrides["maxSweeps"]?.toIntOrNull() ?: 10).coerceIn(2, 25)

        var swingHigh = Double.NaN
        var swingHighIdx = -1
        var swingLow = Double.NaN
        var swingLowIdx = -1

        val lines = mutableListOf<PineLine>()
        val labels = mutableListOf<PineLabel>()
        val alerts = mutableListOf<PineAlertTrigger>()
        val bullCol = Color(0xFF00E676)
        val bearCol = Color(0xFFFF9800)

        for (i in swingLen until n) {
            val pivotIdx = i - swingLen
            if (pivotIdx >= swingLen) {
                var isHigh = true
                var isLow = true
                val pHigh = high[pivotIdx]
                val pLow = low[pivotIdx]
                for (k in (pivotIdx - swingLen) until pivotIdx) {
                    if (high[k] >= pHigh) isHigh = false
                    if (low[k] <= pLow) isLow = false
                }
                for (k in (pivotIdx + 1)..(pivotIdx + swingLen)) {
                    if (high[k] > pHigh) isHigh = false
                    if (low[k] < pLow) isLow = false
                }
                if (isHigh) {
                    swingHigh = pHigh
                    swingHighIdx = pivotIdx
                }
                if (isLow) {
                    swingLow = pLow
                    swingLowIdx = pivotIdx
                }
            }

            // Bearish liquidity sweep (BSL): wick above swingHigh, close back below
            if (!swingHigh.isNaN() && swingHighIdx >= 0 && high[i] > swingHigh && close[i] < swingHigh) {
                lines.add(PineLine(swingHighIdx, swingHigh, i, swingHigh, bearCol, 1, PineLineStyle.DOTTED, true))
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = high[i],
                        text = "BSL SWEEP",
                        style = PineLabelStyle.LABEL_DOWN,
                        bgColor = bearCol.copy(alpha = 0.88f),
                        textColor = Color(0xFF0B0E14),
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                if (i == n - 1) {
                    alerts.add(PineAlertTrigger("BSL Liquidity Sweep", "Buy-side liquidity swept & rejected", i, timeMs[i]))
                }
                swingHigh = Double.NaN
            }

            // Bullish liquidity sweep (SSL): wick below swingLow, close back above
            if (!swingLow.isNaN() && swingLowIdx >= 0 && low[i] < swingLow && close[i] > swingLow) {
                lines.add(PineLine(swingLowIdx, swingLow, i, swingLow, bullCol, 1, PineLineStyle.DOTTED, true))
                labels.add(
                    PineLabel(
                        barIndex = i,
                        price = low[i],
                        text = "SSL SWEEP",
                        style = PineLabelStyle.LABEL_UP,
                        bgColor = bullCol.copy(alpha = 0.88f),
                        textColor = Color(0xFF0B0E14),
                        size = PineTextSize.TINY,
                        forceOverlay = true
                    )
                )
                if (i == n - 1) {
                    alerts.add(PineAlertTrigger("SSL Liquidity Sweep", "Sell-side liquidity swept & reclaimed", i, timeMs[i]))
                }
                swingLow = Double.NaN
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            lines = lines.takeLast(maxSweeps * 2),
            labels = labels.takeLast(maxSweeps),
            alertTriggers = alerts,
            hasSubpane = false
        )
    }

    private fun evalBollingerSqueeze(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val bbLen = (overrides["bbLength"]?.toIntOrNull() ?: 20).coerceIn(5, 100)
        val bbMult = (overrides["bbMult"]?.toDoubleOrNull() ?: 2.0).coerceIn(0.5, 5.0)
        val kcLen = (overrides["kcLength"]?.toIntOrNull() ?: 20).coerceIn(5, 100)
        val kcMult = (overrides["kcMult"]?.toDoubleOrNull() ?: 1.5).coerceIn(0.5, 5.0)

        val (mom, squeezeOn) = PineTechnicalLib.bollingerSqueeze(s.high, s.low, s.close, bbLen, bbMult, kcLen, kcMult)

        val momColors = Array<Color?>(n) { i ->
            val v = mom[i]
            val prev = if (i > 0) mom[i - 1] else Double.NaN
            if (v.isNaN()) null
            else if (v >= 0.0) {
                if (prev.isNaN() || v >= prev) Color(0xFF00E676) else Color(0xFF1B5E20)
            } else {
                if (prev.isNaN() || v <= prev) Color(0xFFFF3B69) else Color(0xFF881337)
            }
        }
        val zeroDots = DoubleArray(n) { i -> if (mom[i].isNaN()) Double.NaN else 0.0 }
        val dotColors = Array<Color?>(n) { i ->
            if (squeezeOn[i]) Color(0xFFFF3B69) else Color(0xFF00E676)
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            subpanePlots = listOf(
                PlotSeries(
                    id = "sqz_mom",
                    title = "SQZ Momentum",
                    values = mom,
                    colors = momColors,
                    defaultColor = Color(0xFF00E676),
                    lineWidth = 2,
                    forceOverlay = false,
                    style = PinePlotStyle.HISTOGRAM
                ),
                PlotSeries(
                    id = "sqz_dots",
                    title = "Squeeze",
                    values = zeroDots,
                    colors = dotColors,
                    defaultColor = Color(0xFFFF3B69),
                    lineWidth = 3,
                    forceOverlay = false,
                    style = PinePlotStyle.CIRCLES
                )
            ),
            hasSubpane = true
        )
    }

    private fun evalHtfEma(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        currentTimeframe: Timeframe,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val timeMs = s.timeMs
        val close = s.close
        val htfCode = overrides["htf"] ?: "4h"
        val htf = Timeframe.fromCode(htfCode).let {
            if (it.ms <= currentTimeframe.ms) Timeframe.H4 else it
        }
        val fastLen = (overrides["fastLen"]?.toIntOrNull() ?: 21).coerceIn(2, 200)
        val slowLen = (overrides["slowLen"]?.toIntOrNull() ?: 50).coerceIn(5, 400)

        val barToBucket = IntArray(n)
        var bucketCount = 0
        var curBucketKey = Long.MIN_VALUE
        var htfCap = max(16, n / 4 + 2)
        var htfClosesBuf = DoubleArray(htfCap)
        var lastClose = 0.0

        for (i in 0 until n) {
            val key = timeMs[i] / htf.ms
            val c = close[i]
            if (key != curBucketKey) {
                if (curBucketKey != Long.MIN_VALUE) {
                    if (bucketCount >= htfCap) {
                        htfCap *= 2
                        htfClosesBuf = htfClosesBuf.copyOf(htfCap)
                    }
                    htfClosesBuf[bucketCount++] = lastClose
                }
                curBucketKey = key
            }
            lastClose = c
            barToBucket[i] = bucketCount
        }
        if (curBucketKey != Long.MIN_VALUE) {
            if (bucketCount >= htfCap) {
                htfClosesBuf = htfClosesBuf.copyOf(bucketCount + 1)
            }
            htfClosesBuf[bucketCount++] = lastClose
        }

        val htfCloses = if (bucketCount == htfClosesBuf.size) htfClosesBuf else htfClosesBuf.copyOf(bucketCount)
        val htfFast = PineTechnicalLib.ema(htfCloses, min(fastLen, max(2, htfCloses.size / 2)))
        val htfSlow = PineTechnicalLib.ema(htfCloses, min(slowLen, max(3, htfCloses.size)))

        val fastOverlay = DoubleArray(n) { i ->
            val b = barToBucket[i].coerceIn(0, max(0, htfFast.lastIndex))
            htfFast.getOrNull(b) ?: Double.NaN
        }
        val slowOverlay = DoubleArray(n) { i ->
            val b = barToBucket[i].coerceIn(0, max(0, htfSlow.lastIndex))
            htfSlow.getOrNull(b) ?: Double.NaN
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = "$scriptTitle (${htf.label})",
            overlayPlots = listOf(
                PlotSeries("htf_ema_fast", "HTF ${htf.label} EMA $fastLen", fastOverlay, defaultColor = Color(0xFFCCFF00), lineWidth = 2, forceOverlay = true),
                PlotSeries("htf_ema_slow", "HTF ${htf.label} EMA $slowLen", slowOverlay, defaultColor = Color(0xFF38BDF8), lineWidth = 2, forceOverlay = true)
            ),
            hasSubpane = false
        )
    }

    private fun evalStatsTable(
        scriptId: String,
        scriptTitle: String,
        s: CandleSeriesSnapshot,
        timeframe: Timeframe,
        overrides: Map<String, String>
    ): IndicatorRenderModel {
        val n = s.size
        val rsiLen = (overrides["rsiLength"]?.toIntOrNull() ?: 14).coerceIn(2, 50)
        val atrLen = (overrides["atrLength"]?.toIntOrNull() ?: 14).coerceIn(2, 50)
        val posStr = overrides["position"] ?: "Inferior izquierda"
        val tablePos = when {
            posStr.contains("Superior", true) && posStr.contains("derecha", true) -> PineTablePosition.TOP_RIGHT
            posStr.contains("Superior", true) -> PineTablePosition.TOP_LEFT
            posStr.contains("derecha", true) -> PineTablePosition.BOTTOM_RIGHT
            else -> PineTablePosition.BOTTOM_LEFT
        }

        val high = s.high
        val low = s.low
        val close = s.close
        val timeMs = s.timeMs
        val ema21 = PineTechnicalLib.ema(close, min(21, max(2, n / 3)))
        val rsiArr = PineTechnicalLib.rsi(close, min(rsiLen, max(2, n / 3)))
        val atrArr = PineTechnicalLib.atr(high, low, close, min(atrLen, max(2, n / 3)))

        val lastClose = close.last()
        val lastRsi = rsiArr.lastOrNull { !it.isNaN() } ?: 50.0
        val lastAtr = atrArr.lastOrNull { !it.isNaN() } ?: 0.0
        val atrPct = if (lastClose > 0.0) (lastAtr / lastClose) * 100.0 else 0.0
        val curBiasBull = (ema21.lastOrNull { !it.isNaN() } ?: lastClose) <= lastClose

        fun resampleBias(tf: Timeframe): Boolean {
            val tfMs = tf.ms
            var cap = max(16, n / 4 + 2)
            var closesBuf = DoubleArray(cap)
            var count = 0
            var curBucket = Long.MIN_VALUE
            var curClose = 0.0
            for (i in 0 until n) {
                val bucket = timeMs[i] / tfMs
                if (bucket != curBucket) {
                    if (curBucket != Long.MIN_VALUE) {
                        if (count >= cap) {
                            cap *= 2
                            closesBuf = closesBuf.copyOf(cap)
                        }
                        closesBuf[count++] = curClose
                    }
                    curBucket = bucket
                }
                curClose = close[i]
            }
            if (curBucket != Long.MIN_VALUE) {
                if (count >= cap) {
                    closesBuf = closesBuf.copyOf(count + 1)
                }
                closesBuf[count++] = curClose
            }
            if (count < 3) return curBiasBull
            val closes = if (count == closesBuf.size) closesBuf else closesBuf.copyOf(count)
            val e = PineTechnicalLib.ema(closes, min(9, closes.size))
            val lastE = e.lastOrNull { !it.isNaN() } ?: closes.last()
            return closes.last() >= lastE
        }

        val b15m = resampleBias(Timeframe.M15)
        val b1h = resampleBias(Timeframe.H1)
        val b4h = resampleBias(Timeframe.H4)
        val b1d = resampleBias(Timeframe.D1)

        val bgHeader = Color(0xFF1A2232).copy(alpha = 0.92f)
        val bgCell = Color(0xFF0E131D).copy(alpha = 0.88f)
        val bullCol = Color(0xFF00E676)
        val bearCol = Color(0xFFFF3B69)
        val textWhite = Color(0xFFE6EDF3)
        val accentCol = Color(0xFFCCFF00)

        fun biasText(b: Boolean) = if (b) "BULL ▲" else "BEAR ▼"
        fun biasColor(b: Boolean) = if (b) bullCol else bearCol

        val cells = listOf(
            PineTableCell(0, 0, "Multi-TF", bgHeader, accentCol, PineTextSize.TINY),
            PineTableCell(0, 1, timeframe.label, bgHeader, textWhite, PineTextSize.TINY),
            PineTableCell(1, 0, "15m / 1H", bgCell, textWhite, PineTextSize.TINY),
            PineTableCell(1, 1, "${if (b15m) "▲" else "▼"} / ${if (b1h) "▲" else "▼"}", bgCell, biasColor(b1h), PineTextSize.TINY),
            PineTableCell(2, 0, "4H / 1D", bgCell, textWhite, PineTextSize.TINY),
            PineTableCell(2, 1, "${biasText(b4h)} | ${if (b1d) "1D▲" else "1D▼"}", bgCell, biasColor(b4h), PineTextSize.TINY),
            PineTableCell(3, 0, "RSI($rsiLen)", bgCell, textWhite, PineTextSize.TINY),
            PineTableCell(3, 1, String.format(Locale.US, "%.1f", lastRsi), bgCell, if (lastRsi >= 70.0) bearCol else if (lastRsi <= 30.0) bullCol else textWhite, PineTextSize.TINY),
            PineTableCell(4, 0, "ATR %", bgCell, textWhite, PineTextSize.TINY),
            PineTableCell(4, 1, String.format(Locale.US, "%.2f%%", atrPct), bgCell, accentCol, PineTextSize.TINY)
        )

        val table = PineTable(
            position = tablePos,
            rows = 5,
            cols = 2,
            bgColor = bgCell,
            borderColor = Color(0xFF2B3448),
            borderWidth = 1,
            cells = cells
        )
        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            tables = listOf(table),
            hasSubpane = false
        )
    }

    private fun parseOverrides(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val map = HashMap<String, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun formatCompactUsd(valUsd: Double): String {
        if (!valUsd.isFinite() || valUsd <= 0.0) return "$0"
        return when {
            valUsd >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", valUsd / 1_000_000_000.0)
            valUsd >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", valUsd / 1_000_000.0)
            valUsd >= 1_000.0 -> String.format(Locale.US, "$%.1fK", valUsd / 1_000.0)
            else -> String.format(Locale.US, "$%.0f", valUsd)
        }
    }
}
