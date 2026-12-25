package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.util.CompatTime
import org.json.JSONObject
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MewEvoEvaluator {

    private val overridesCacheLock = Any()
    private val overridesCache = object : LinkedHashMap<String, Map<String, String>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean = size > 8
    }

    private data class PendingOrbTrade(
        val hi: Double,
        val lo: Double,
        val size: Double,
        val dir: Int,
        val breakoutBar: Int,
        val boxStartBar: Int,
        val boxEndBar: Int,
        var resolved: Boolean = false
    )

    private data class Tp2Tracker(
        val dir: Int,
        val target: Double,
        val stop: Double,
        val startBar: Int
    )

    private class TradeVisualHandles(
        var profitBox: PineBox? = null,
        var riskBox: PineBox? = null,
        var entryLine: PineLine? = null,
        var slLine: PineLine? = null,
        var tp1Line: PineLine? = null,
        var tp2Line: PineLine? = null,
        var entryLabel: PineLabel? = null,
        var slLabel: PineLabel? = null,
        var tp1Label: PineLabel? = null,
        var tp2Label: PineLabel? = null,
        var resultLabel: PineLabel? = null
    )

    fun evaluate(
        scriptId: String,
        scriptTitle: String,
        candles: List<Candle>,
        h1Candles: List<Candle>,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        overridesJson: String,
        series: CandleSeriesSnapshot? = null
    ): IndicatorRenderModel {
        if (candles.isEmpty()) {
            return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        }

        val overrides = parseOverrides(overridesJson)
        fun intIn(key: String, def: Int) = overrides[key]?.toIntOrNull() ?: def
        fun floatIn(key: String, def: Double) = overrides[key]?.toDoubleOrNull() ?: def
        fun boolIn(key: String, def: Boolean) = overrides[key]?.toBooleanStrictOrNull() ?: def
        fun strIn(key: String, def: String) = overrides[key] ?: def

        // Inputs · MEW
        val emaLength1m = max(1, intIn("emaLength1m", 15))
        val emaLength5m = max(1, intIn("emaLength5m", 12))
        val emaLength15m = max(1, intIn("emaLength15m", 9))
        val rsiLength = max(1, intIn("rsiLength", 14))
        val rsiOB = floatIn("rsiOB", 70.0)
        val rsiMid = floatIn("rsiMid", 50.0)
        val rsiOS = floatIn("rsiOS", 30.0)
        val lbL = max(1, intIn("lbL", 5))
        val lbR = max(1, intIn("lbR", 3))
        val tp1R = floatIn("tp1R", 1.0)
        val tp2R = floatIn("tp2R", 2.0)

        val showEMA = boolIn("showEMA", true)
        val emaWidth = intIn("emaWidth", 2).coerceIn(1, 5)
        val showRSI = boolIn("showRSI", true)
        val rsiWidth = intIn("rsiWidth", 2).coerceIn(1, 5)
        val showRsiLevels = boolIn("showRsiLevels", true)
        val showRsiFill = boolIn("showRsiFill", true)
        val showDivLines = boolIn("showDivLines", true)
        val divNormalWidth = intIn("divNormalWidth", 1).coerceIn(1, 5)
        val divHqWidth = intIn("divHqWidth", 2).coerceIn(1, 5)
        val showTradeBoxes = boolIn("showTradeBoxes", true)
        val showTradeLines = boolIn("showTradeLines", true)
        val entryLineWidth = intIn("entryLineWidth", 2).coerceIn(1, 5)
        val entryLineStyle = mapLineStyle(strIn("entryLineStyleInput", "Sólida"))
        val slLineWidth = intIn("slLineWidth", 2).coerceIn(1, 5)
        val slLineStyle = mapLineStyle(strIn("slLineStyleInput", "Sólida"))
        val tp1LineWidth = intIn("tp1LineWidth", 2).coerceIn(1, 5)
        val tp1LineStyle = mapLineStyle(strIn("tp1LineStyleInput", "Sólida"))
        val tp2LineWidth = intIn("tp2LineWidth", 2).coerceIn(1, 5)
        val tp2LineStyle = mapLineStyle(strIn("tp2LineStyleInput", "Sólida"))

        val priceLabelPosition = strIn("priceLabelPosition", "Izquierda")
        val priceLabelsOnLeft = priceLabelPosition == "Izquierda"
        val priceLabelStyle = if (priceLabelsOnLeft) PineLabelStyle.LABEL_RIGHT else PineLabelStyle.LABEL_LEFT
        val priceLabelSize = mapTextSize(strIn("priceLabelSizeInput", "Pequeña"))
        val resultLabelSize = mapTextSize(strIn("resultLabelSizeInput", "Normal"))
        val showSetupInEntryLabel = boolIn("showSetupInEntryLabel", true)
        val showEntryLabel = boolIn("showEntryLabel", true)
        val showSlLabel = boolIn("showSlLabel", true)
        val showTp1Label = boolIn("showTp1Label", true)
        val showTp2Label = boolIn("showTp2Label", true)
        val showWinLabel = boolIn("showWinLabel", true)
        val showLoseLabel = boolIn("showLoseLabel", true)
        val showNoEntryLabel = boolIn("showNoEntryLabel", true)

        val historyMode = strIn("historyMode", "Automática")
        val showLatestHidden = boolIn("showLatestHidden", true)
        val tradeVisualsEnabled = historyMode != "Historial oculto" || showLatestHidden
        val keepFullHistory = historyMode == "Historial"

        val showDashboard = boolIn("showDashboard", true)
        val dashboardPositionInput = strIn("dashboardPositionInput", "Superior derecha")

        // Inputs · ORB EVO
        val useAutoSession = boolIn("useAutoSession", true)
        val hStart = intIn("hStart", 8).coerceIn(0, 23)
        val mStart = intIn("mStart", 30).coerceIn(0, 59)
        val hEnd = intIn("hEnd", 10).coerceIn(0, 23)
        val mEnd = intIn("mEnd", 0).coerceIn(0, 59)
        val tzManual = strIn("tzManual", "UTC-5")
        val boxWidth = intIn("boxWidth", 2).coerceIn(1, 4)
        val onlyToday = boolIn("onlyToday", true)
        val atrLen = intIn("atrLen", 14).coerceIn(5, 50)
        val ampFactor = floatIn("ampFactor", 1.0).coerceIn(0.5, 2.0)

        // Asset detection (exact Mew Evo rules)
        val tickerL = symbolMeta.symbol.lowercase()
        val displayL = symbolMeta.displayName.lowercase()
        val descL = symbolMeta.description.lowercase()
        val isCrypto = symbolMeta.assetClass == AssetClass.CRYPTO

        val isSP = tickerL.contains("spx") || tickerL.contains("sp500") || tickerL.contains("us500") ||
            tickerL.contains("spy") || tickerL.contains("gspc") || descL.contains("s&p 500") || descL.contains("sp 500")
        val isNQ = tickerL.contains("ndx") || tickerL.contains("nas100") || tickerL.contains("us100") ||
            tickerL.contains("qqq") || displayL.contains("nas100") || descL.contains("nasdaq 100")
        val isRTY = tickerL.contains("rut") || tickerL.contains("us2000") || tickerL.contains("iwm") ||
            displayL.contains("us2000") || descL.contains("russell 2000")
        val isJP225 = tickerL.contains("jp225") || tickerL.contains("ni225") || tickerL.contains("n225") ||
            tickerL.contains("nkd") || descL.contains("nikkei 225")
        val isDAX = tickerL.contains("dax") || tickerL.contains("gdaxi") || tickerL.contains("fdax") || descL.contains("dax")
        val isFTSE = tickerL.contains("ftse") || tickerL.contains("uk100") || descL.contains("ftse 100")
        val isSX5E = tickerL.contains("sx5e") || tickerL.contains("stoxx50") || descL.contains("euro stoxx 50")
        val isHSI = tickerL.contains("hsi") || tickerL.contains("hangseng") || descL.contains("hang seng")
        val isASX = tickerL.contains("asx") || tickerL.contains("axjo") || tickerL.contains("aus200") || descL.contains("asx 200")

        val isGold = symbolMeta.assetClass == AssetClass.GOLD || tickerL.contains("xau") ||
            tickerL.contains("gold") || tickerL.contains("oro") || tickerL.contains("gc=f") ||
            tickerL.contains("paxg") || descL.contains("gold") || descL.contains("oro")

        val allowed = !isCrypto && !isGold && (isSP || isNQ || isRTY || isJP225 || isDAX || isFTSE || isSX5E || isHSI || isASX)

        // Timeframe gate
        val is1m = timeframe == Timeframe.M1
        val is5m = timeframe == Timeframe.M5
        val is15m = timeframe == Timeframe.M15
        val isSupported = !allowed && (is1m || is5m || is15m)

        val maxChainMs: Long? = when {
            is15m -> 2L * 24L * 60L * 60_000L
            is1m -> 240L * 60_000L
            is5m -> 480L * 60_000L
            else -> null
        }

        val n = candles.size
        val seriesSnap = series?.takeIf { it.size == n } ?: CandleSeriesSnapshot.fromCandles(candles)
        val openArr = seriesSnap.open
        val highArr = seriesSnap.high
        val lowArr = seriesSnap.low
        val closeArr = seriesSnap.close
        val timeArr = seriesSnap.timeMs

        val emaValue: DoubleArray = when {
            !isSupported -> DoubleArray(n).also { it.fill(Double.NaN) }
            is1m -> PineTechnicalLib.ema(closeArr, emaLength1m)
            is5m -> PineTechnicalLib.ema(closeArr, emaLength5m)
            is15m -> PineTechnicalLib.ema(closeArr, emaLength15m)
            else -> DoubleArray(n).also { it.fill(Double.NaN) }
        }

        val rsiValue = PineTechnicalLib.rsi(closeArr, rsiLength)
        val lowPeak = PineTechnicalLib.pivotLow(rsiValue, lbL, lbR)
        val highPeak = PineTechnicalLib.pivotHigh(rsiValue, lbL, lbR)
        val atrArr = PineTechnicalLib.atr(highArr, lowArr, closeArr, atrLen)

        // 1H EMA 200 (lookahead_off: strictly use last confirmed 1H bar whose close <= current bar close time)
        val ema200_1h = computeH1Ema200(candles, h1Candles, timeframe.ms)

        // Colors matching Mew Evo
        val emaColor = Color(0xFF2962FF)
        val rsiBaseColor = Color(0xFF2962FF)
        val rsiObTintColor = Color(0x9900E676)
        val rsiOsTintColor = Color(0x99FF3B69)
        val bullHqColor = Color(0xFF93FF00)
        val bullNormalColor = Color(0x7393FF00)
        val bearHqColor = Color(0xFFE91E63)
        val bearNormalColor = Color(0x73E91E63)

        val longProfitBg = Color(0x1F00E676)
        val longProfitBorder = Color(0x5900E676)
        val longRiskBg = Color(0x24FF3B69)
        val longRiskBorder = Color(0x66FF3B69)
        val shortProfitBg = Color(0x1F00E676)
        val shortProfitBorder = Color(0x5900E676)
        val shortRiskBg = Color(0x24FF3B69)
        val shortRiskBorder = Color(0x66FF3B69)

        val entryLineColor = Color.White
        val slLineColor = Color(0xFFFF3B69)
        val tp1LineColor = Color(0xFFCCFF00)
        val tp2LineColor = Color(0xFF00E676)

        val entryPendingBg = Color(0xFF525A6E)
        val entryFilledBg = Color(0xFF2962FF)
        val slLabelBg = Color(0xFFFF3B69)
        val tp1LabelBg = Color(0xFFCCFF00)
        val tp2LabelBg = Color(0xFF00E676)
        val winLabelBg = Color(0xFFCCFF00)
        val loseLabelBg = Color(0xFFFF3B69)
        val noEntryLabelBg = Color(0xFFFF9800)

        // Output drawing collections (ordered)
        val allLines = mutableListOf<PineLine>()
        val allBoxes = mutableListOf<PineBox>()
        val allLabels = mutableListOf<PineLabel>()
        val alertTriggers = mutableListOf<PineAlertTrigger>()

        // Active Mew state
        var prevLowRsi = Double.NaN
        var prevLowPrice = Double.NaN
        var prevLowBar = -1
        var bullTouched50 = false

        var prevHighRsi = Double.NaN
        var prevHighPrice = Double.NaN
        var prevHighBar = -1
        var bearTouched50 = false

        val minSincePrevLowSeries = DoubleArray(n) { Double.NaN }
        val maxSincePrevHighSeries = DoubleArray(n) { Double.NaN }
        var minSincePrevLow = Double.NaN
        var maxSincePrevHigh = Double.NaN

        var bullChainCount = 0
        var bullChainHQ = false
        var bullChainLastBar = -1
        var bearChainCount = 0
        var bearChainHQ = false
        var bearChainLastBar = -1

        var bullAnchorRsi = Double.NaN
        var bullAnchorPrice = Double.NaN
        var bullAnchorTime = -1L
        var bullEntryPeakCount = 0
        var bullAnchorTouched50 = false
        var bullEntryHQ = false

        var bearAnchorRsi = Double.NaN
        var bearAnchorPrice = Double.NaN
        var bearAnchorTime = -1L
        var bearEntryPeakCount = 0
        var bearAnchorTouched50 = false
        var bearEntryHQ = false

        var setupDir = 0
        var setupType = ""
        var setupCount = 0
        var setupSL = Double.NaN
        var setupPeakBar = -1

        var orderState = 0
        var tradeDir = 0
        var tradeEntry = Double.NaN
        var tradeSL = Double.NaN
        var tradeTP1 = Double.NaN
        var tradeTP2 = Double.NaN
        var tradeSignalBar = -1
        var tradeFillBar = -1

        var currentHandles = TradeVisualHandles()
        val keptHandles = mutableListOf<TradeVisualHandles>()

        var histEntryBar = -1
        var histEntryPrice = Double.NaN
        var histEntrySL = Double.NaN
        var histShortEntryBar = -1
        var histShortEntryPrice = Double.NaN
        var histShortEntrySL = Double.NaN

        var winCount = 0
        var loseCount = 0
        var noEntryCount = 0
        var openedCount = 0
        var tp2Count = 0
        val tp2Trackers = mutableListOf<Tp2Tracker>()

        fun clearLatestVisuals() {
            currentHandles.profitBox?.let { allBoxes.remove(it) }
            currentHandles.riskBox?.let { allBoxes.remove(it) }
            currentHandles.entryLine?.let { allLines.remove(it) }
            currentHandles.slLine?.let { allLines.remove(it) }
            currentHandles.tp1Line?.let { allLines.remove(it) }
            currentHandles.tp2Line?.let { allLines.remove(it) }
            currentHandles.entryLabel?.let { allLabels.remove(it) }
            currentHandles.slLabel?.let { allLabels.remove(it) }
            currentHandles.tp1Label?.let { allLabels.remove(it) }
            currentHandles.tp2Label?.let { allLabels.remove(it) }
            currentHandles.resultLabel?.let { allLabels.remove(it) }
            currentHandles = TradeVisualHandles()
        }

        fun archiveOrClearBeforeNewTrade() {
            if (!keepFullHistory) {
                clearLatestVisuals()
            } else {
                keptHandles.add(currentHandles)
                currentHandles = TradeVisualHandles()
            }
        }

        fun setTradeRightEdge(endBar: Int) {
            currentHandles.profitBox?.let { old ->
                val updated = old.copy(rightBarIndex = endBar)
                val idx = allBoxes.indexOf(old)
                if (idx >= 0) allBoxes[idx] = updated
                currentHandles.profitBox = updated
            }
            currentHandles.riskBox?.let { old ->
                val updated = old.copy(rightBarIndex = endBar)
                val idx = allBoxes.indexOf(old)
                if (idx >= 0) allBoxes[idx] = updated
                currentHandles.riskBox = updated
            }
            fun updateLineX2(line: PineLine?, setter: (PineLine?) -> Unit) {
                if (line == null) return
                val updated = line.copy(x2BarIndex = endBar)
                val idx = allLines.indexOf(line)
                if (idx >= 0) allLines[idx] = updated
                setter(updated)
            }
            updateLineX2(currentHandles.entryLine) { currentHandles.entryLine = it }
            updateLineX2(currentHandles.slLine) { currentHandles.slLine = it }
            updateLineX2(currentHandles.tp1Line) { currentHandles.tp1Line = it }
            updateLineX2(currentHandles.tp2Line) { currentHandles.tp2Line = it }
        }

        fun updateRightLabelsX(rightBar: Int) {
            if (priceLabelsOnLeft) return
            fun updateLabelX(lbl: PineLabel?, setter: (PineLabel?) -> Unit) {
                if (lbl == null) return
                val updated = lbl.copy(barIndex = rightBar)
                val idx = allLabels.indexOf(lbl)
                if (idx >= 0) allLabels[idx] = updated
                setter(updated)
            }
            updateLabelX(currentHandles.entryLabel) { currentHandles.entryLabel = it }
            updateLabelX(currentHandles.slLabel) { currentHandles.slLabel = it }
            updateLabelX(currentHandles.tp1Label) { currentHandles.tp1Label = it }
            updateLabelX(currentHandles.tp2Label) { currentHandles.tp2Label = it }
        }

        fun createTradeVisuals(
            startBar: Int,
            rightBar: Int,
            dir: Int,
            entry: Double,
            sl: Double,
            tp1: Double,
            tp2: Double,
            entryText: String,
            filledInitially: Boolean
        ) {
            if (!tradeVisualsEnabled) return
            val priceLabelBar = if (priceLabelsOnLeft) startBar else rightBar
            if (showTradeBoxes) {
                val pBox = if (dir == 1) {
                    PineBox(startBar, tp2, rightBar, entry, longProfitBorder, longProfitBg, 1, forceOverlay = true)
                } else {
                    PineBox(startBar, entry, rightBar, tp2, shortProfitBorder, shortProfitBg, 1, forceOverlay = true)
                }
                val rBox = if (dir == 1) {
                    PineBox(startBar, entry, rightBar, sl, longRiskBorder, longRiskBg, 1, forceOverlay = true)
                } else {
                    PineBox(startBar, sl, rightBar, entry, shortRiskBorder, shortRiskBg, 1, forceOverlay = true)
                }
                allBoxes.add(pBox)
                allBoxes.add(rBox)
                currentHandles.profitBox = pBox
                currentHandles.riskBox = rBox
            }
            if (showTradeLines) {
                val eLine = PineLine(startBar, entry, rightBar, entry, entryLineColor, entryLineWidth, entryLineStyle, true)
                val sLine = PineLine(startBar, sl, rightBar, sl, slLineColor, slLineWidth, slLineStyle, true)
                val t1Line = PineLine(startBar, tp1, rightBar, tp1, tp1LineColor, tp1LineWidth, tp1LineStyle, true)
                val t2Line = PineLine(startBar, tp2, rightBar, tp2, tp2LineColor, tp2LineWidth, tp2LineStyle, true)
                allLines.add(eLine)
                allLines.add(sLine)
                allLines.add(t1Line)
                allLines.add(t2Line)
                currentHandles.entryLine = eLine
                currentHandles.slLine = sLine
                currentHandles.tp1Line = t1Line
                currentHandles.tp2Line = t2Line
            }
            if (showEntryLabel) {
                val lbl = PineLabel(
                    barIndex = priceLabelBar,
                    price = entry,
                    text = entryText,
                    style = priceLabelStyle,
                    bgColor = if (filledInitially) entryFilledBg else entryPendingBg,
                    textColor = Color.White,
                    size = priceLabelSize,
                    forceOverlay = true
                )
                allLabels.add(lbl)
                currentHandles.entryLabel = lbl
            }
            if (showSlLabel) {
                val lbl = PineLabel(
                    barIndex = priceLabelBar,
                    price = sl,
                    text = "SL ${PineTechnicalLib.formatPrice(sl, symbolMeta.minTick)}",
                    style = priceLabelStyle,
                    bgColor = slLabelBg,
                    textColor = Color.White,
                    size = priceLabelSize,
                    forceOverlay = true
                )
                allLabels.add(lbl)
                currentHandles.slLabel = lbl
            }
            if (showTp1Label) {
                val lbl = PineLabel(
                    barIndex = priceLabelBar,
                    price = tp1,
                    text = "TP1 ${PineTechnicalLib.formatPrice(tp1, symbolMeta.minTick)}",
                    style = priceLabelStyle,
                    bgColor = tp1LabelBg,
                    textColor = Color.Black,
                    size = priceLabelSize,
                    forceOverlay = true
                )
                allLabels.add(lbl)
                currentHandles.tp1Label = lbl
            }
            if (showTp2Label) {
                val lbl = PineLabel(
                    barIndex = priceLabelBar,
                    price = tp2,
                    text = "TP2 ${PineTechnicalLib.formatPrice(tp2, symbolMeta.minTick)}",
                    style = priceLabelStyle,
                    bgColor = tp2LabelBg,
                    textColor = Color.White,
                    size = priceLabelSize,
                    forceOverlay = true
                )
                allLabels.add(lbl)
                currentHandles.tp2Label = lbl
            }
        }

        // ── ORB EVO STATE ──
        val orbTimeoutMin = 120L
        val orbTimeoutMs = orbTimeoutMin * 60_000L
        val (baseMinAmp, baseMaxAmp) = when {
            isSP -> 0.25 to 0.90
            isNQ -> 0.35 to 1.00
            isRTY -> 0.40 to 1.20
            isDAX -> 0.30 to 1.05
            isFTSE -> 0.20 to 0.70
            isSX5E -> 0.30 to 1.00
            isJP225 -> 0.35 to 1.15
            isHSI -> 0.35 to 1.10
            isASX -> 0.25 to 0.90
            else -> 0.25 to 0.90
        }
        val minAmp = baseMinAmp * ampFactor
        val maxAmp = baseMaxAmp * ampFactor

        val (finalHStart, finalMStart, finalHEnd, finalMEnd, finalTz) = if (useAutoSession) {
            val (openH, openM, tz) = when {
                isSP || isNQ || isRTY -> Triple(9, 30, "America/New_York")
                isJP225 -> Triple(9, 0, "Asia/Tokyo")
                isDAX -> Triple(9, 0, "Europe/Berlin")
                isFTSE -> Triple(8, 0, "Europe/London")
                isSX5E -> Triple(9, 0, "Europe/Berlin")
                isHSI -> Triple(9, 30, "Asia/Hong_Kong")
                isASX -> Triple(10, 0, "Australia/Sydney")
                else -> Triple(9, 30, symbolMeta.timezone)
            }
            val startTotal = openH * 60 + openM - 60
            val endTotal = openH * 60 + openM + 30
            AutoSession(startTotal / 60, startTotal % 60, endTotal / 60, endTotal % 60, tz)
        } else {
            AutoSession(hStart, mStart, hEnd, mEnd, tzManual)
        }

        val timeZone = resolveZoneId(finalTz)
        val sessionChecker = if (allowed) {
            SessionWindowChecker(timeZone, finalHStart, finalMStart, finalHEnd, finalMEnd)
        } else {
            null
        }
        var prevInOrb = false
        var orbHi = Double.NaN
        var orbLo = Double.NaN
        var orbStartBar = -1
        var orbEndBar = -1
        var orbEndTime = -1L
        var orbBox: PineBox? = null
        var ampLabel: PineLabel? = null
        var sessionResult = 0
        var breakoutRecorded = false
        var breakoutDir = 0
        var breakoutBar = -1
        val pendingOrbTrades = mutableListOf<PendingOrbTrade>()

        var extUp05Line: PineLine? = null
        var extUp10Line: PineLine? = null
        var extDn05Line: PineLine? = null
        var extDn10Line: PineLine? = null
        val extLabels = mutableListOf<PineLabel>()
        var extExpireTime = -1L

        val neutralBg = Color(0x262196F3)
        val neutralBorder = Color(0xFF2196F3)
        val orbLongBg = Color(0x2E00E676)
        val orbLongBorder = Color(0xFF00E676)
        val orbShortBg = Color(0x2EFF3B69)
        val orbShortBorder = Color(0xFFFF3B69)
        val noBreakBg = Color(0x2EFACC15)
        val noBreakBorder = Color(0xFFFACC15)

        // ── BAR-BY-BAR EVALUATION LOOP ──
        for (i in 0 until n) {
            val confirmed = candles[i].isConfirmed
            val barTime = timeArr[i]
            val lowVal = lowArr[i]
            val highVal = highArr[i]
            val closeVal = closeArr[i]

            // Update swing extremes & 50 touches
            if (confirmed && i >= lbR && !rsiValue[i - lbR].isNaN()) {
                if (prevLowBar >= 0) {
                    minSincePrevLow = if (minSincePrevLow.isNaN()) lowVal else min(minSincePrevLow, lowVal)
                }
                if (prevHighBar >= 0) {
                    maxSincePrevHigh = if (maxSincePrevHigh.isNaN()) highVal else max(maxSincePrevHigh, highVal)
                }
                val rsiAtPivot = rsiValue[i - lbR]
                if (!prevLowRsi.isNaN() && rsiAtPivot >= rsiMid) bullTouched50 = true
                if (!prevHighRsi.isNaN() && rsiAtPivot <= rsiMid) bearTouched50 = true
                if (isSupported) {
                    if (!bullAnchorRsi.isNaN() && rsiAtPivot >= rsiMid) bullAnchorTouched50 = true
                    if (!bearAnchorRsi.isNaN() && rsiAtPivot <= rsiMid) bearAnchorTouched50 = true
                }
            }
            minSincePrevLowSeries[i] = minSincePrevLow
            maxSincePrevHighSeries[i] = maxSincePrevHigh

            if (confirmed && orderState == 0 && !setupSL.isNaN()) {
                if (setupDir == 1) setupSL = min(setupSL, lowVal)
                else if (setupDir == -1) setupSL = max(setupSL, highVal)
            }

            // Pivot low found
            if (confirmed && !lowPeak[i].isNaN() && i >= lbR) {
                val pivotBar = i - lbR
                val currentRsi = rsiValue[pivotBar]
                val currentPrice = lowArr[pivotBar]
                val currentTime = timeArr[pivotBar]

                if (!currentRsi.isNaN() && currentRsi <= rsiOS) {
                    val minSwingAtPivot = minSincePrevLowSeries[pivotBar]
                    val isLowestInSwing = minSwingAtPivot.isNaN() || currentPrice <= minSwingAtPivot
                    val normalBull = !prevLowRsi.isNaN() && prevLowRsi <= rsiOS &&
                        currentRsi > prevLowRsi && currentPrice < prevLowPrice && isLowestInSwing
                    val hqBull = normalBull && bullTouched50

                    if (normalBull) {
                        val continuesChain = bullChainCount >= 2 && bullChainLastBar >= 0 && bullChainLastBar == prevLowBar
                        if (continuesChain) bullChainCount += 1 else {
                            bullChainCount = 2
                            bullChainHQ = false
                        }
                        bullChainHQ = bullChainHQ || hqBull
                        bullChainLastBar = pivotBar
                        val divColor = if (bullChainHQ) bullHqColor else bullNormalColor
                        if (showDivLines && !allowed && prevLowBar >= 0) {
                            allLines.add(
                                PineLine(
                                    x1BarIndex = prevLowBar,
                                    y1 = prevLowRsi,
                                    x2BarIndex = pivotBar,
                                    y2 = currentRsi,
                                    color = divColor,
                                    width = if (bullChainHQ) divHqWidth else divNormalWidth,
                                    style = PineLineStyle.SOLID,
                                    forceOverlay = false
                                )
                            )
                        }
                    } else {
                        bullChainCount = 0
                        bullChainHQ = false
                        bullChainLastBar = -1
                    }

                    if (isSupported) {
                        val sweptBull = !prevLowRsi.isNaN() && currentRsi < prevLowRsi
                        val expiredBull = bullAnchorTime >= 0 && maxChainMs != null && (currentTime - bullAnchorTime) >= maxChainMs
                        val restartBull = bullAnchorRsi.isNaN() || sweptBull || expiredBull

                        if (restartBull) {
                            if (orderState == 0 && setupDir == 1) {
                                setupDir = 0
                                setupType = ""
                                setupCount = 0
                                setupSL = Double.NaN
                                setupPeakBar = -1
                            }
                            bullAnchorRsi = currentRsi
                            bullAnchorPrice = currentPrice
                            bullAnchorTime = currentTime
                            bullEntryPeakCount = 1
                            bullAnchorTouched50 = false
                            bullEntryHQ = false
                        } else {
                            bullEntryPeakCount += 1
                            val insideWindow = maxChainMs == null || (currentTime - bullAnchorTime) < maxChainMs
                            val validBull = bullEntryPeakCount >= 2 && insideWindow &&
                                currentRsi > bullAnchorRsi && currentPrice < bullAnchorPrice && isLowestInSwing

                            if (validBull) {
                                bullEntryHQ = bullEntryHQ || bullAnchorTouched50
                                if (orderState == 0) {
                                    setupDir = 1
                                    setupType = if (bullEntryHQ) "HQ" else "NORMAL"
                                    setupCount = bullEntryPeakCount
                                    setupSL = lowArr[pivotBar]
                                    setupPeakBar = pivotBar

                                    // Invalidate opposing bear anchor
                                    bearAnchorRsi = Double.NaN
                                    bearAnchorPrice = Double.NaN
                                    bearAnchorTime = -1L
                                    bearEntryPeakCount = 0
                                    bearAnchorTouched50 = false
                                    bearEntryHQ = false

                                    // Back-dating in blind bars (1 .. lbR - 1)
                                    for (k in 1 until lbR) {
                                        val idx = i - k
                                        if (idx > 0 && !emaValue[idx].isNaN() && !emaValue[idx - 1].isNaN()) {
                                            if (closeArr[idx] > emaValue[idx] && closeArr[idx - 1] <= emaValue[idx - 1]) {
                                                histEntryBar = idx
                                                histEntryPrice = emaValue[idx]
                                                var sl = lowArr[i - lbR]
                                                for (m in k..lbR) {
                                                    sl = min(sl, lowArr[i - m])
                                                }
                                                histEntrySL = sl
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    prevLowRsi = currentRsi
                    prevLowPrice = currentPrice
                    prevLowBar = pivotBar
                    minSincePrevLow = currentPrice
                    bullTouched50 = false
                }
            }

            // Pivot high found
            if (confirmed && !highPeak[i].isNaN() && i >= lbR) {
                val pivotBar = i - lbR
                val currentRsi = rsiValue[pivotBar]
                val currentPrice = highArr[pivotBar]
                val currentTime = timeArr[pivotBar]

                if (!currentRsi.isNaN() && currentRsi >= rsiOB) {
                    val maxSwingAtPivot = maxSincePrevHighSeries[pivotBar]
                    val isHighestInSwing = maxSwingAtPivot.isNaN() || currentPrice >= maxSwingAtPivot
                    val normalBear = !prevHighRsi.isNaN() && prevHighRsi >= rsiOB &&
                        currentRsi < prevHighRsi && currentPrice > prevHighPrice && isHighestInSwing
                    val hqBear = normalBear && bearTouched50

                    if (normalBear) {
                        val continuesChain = bearChainCount >= 2 && bearChainLastBar >= 0 && bearChainLastBar == prevHighBar
                        if (continuesChain) bearChainCount += 1 else {
                            bearChainCount = 2
                            bearChainHQ = false
                        }
                        bearChainHQ = bearChainHQ || hqBear
                        bearChainLastBar = pivotBar
                        val divColor = if (bearChainHQ) bearHqColor else bearNormalColor
                        if (showDivLines && !allowed && prevHighBar >= 0) {
                            allLines.add(
                                PineLine(
                                    x1BarIndex = prevHighBar,
                                    y1 = prevHighRsi,
                                    x2BarIndex = pivotBar,
                                    y2 = currentRsi,
                                    color = divColor,
                                    width = if (bearChainHQ) divHqWidth else divNormalWidth,
                                    style = PineLineStyle.SOLID,
                                    forceOverlay = false
                                )
                            )
                        }
                    } else {
                        bearChainCount = 0
                        bearChainHQ = false
                        bearChainLastBar = -1
                    }

                    if (isSupported) {
                        val sweptBear = !prevHighRsi.isNaN() && currentRsi > prevHighRsi
                        val expiredBear = bearAnchorTime >= 0 && maxChainMs != null && (currentTime - bearAnchorTime) >= maxChainMs
                        val restartBear = bearAnchorRsi.isNaN() || sweptBear || expiredBear

                        if (restartBear) {
                            if (orderState == 0 && setupDir == -1) {
                                setupDir = 0
                                setupType = ""
                                setupCount = 0
                                setupSL = Double.NaN
                                setupPeakBar = -1
                            }
                            bearAnchorRsi = currentRsi
                            bearAnchorPrice = currentPrice
                            bearAnchorTime = currentTime
                            bearEntryPeakCount = 1
                            bearAnchorTouched50 = false
                            bearEntryHQ = false
                        } else {
                            bearEntryPeakCount += 1
                            val insideWindow = maxChainMs == null || (currentTime - bearAnchorTime) < maxChainMs
                            val validBear = bearEntryPeakCount >= 2 && insideWindow &&
                                currentRsi < bearAnchorRsi && currentPrice > bearAnchorPrice && isHighestInSwing

                            if (validBear) {
                                bearEntryHQ = bearEntryHQ || bearAnchorTouched50
                                if (orderState == 0) {
                                    setupDir = -1
                                    setupType = if (bearEntryHQ) "HQ" else "NORMAL"
                                    setupCount = bearEntryPeakCount
                                    setupSL = highArr[pivotBar]
                                    setupPeakBar = pivotBar

                                    // Invalidate opposing bull anchor
                                    bullAnchorRsi = Double.NaN
                                    bullAnchorPrice = Double.NaN
                                    bullAnchorTime = -1L
                                    bullEntryPeakCount = 0
                                    bullAnchorTouched50 = false
                                    bullEntryHQ = false

                                    for (k in 1 until lbR) {
                                        val idx = i - k
                                        if (idx > 0 && !emaValue[idx].isNaN() && !emaValue[idx - 1].isNaN()) {
                                            if (closeArr[idx] < emaValue[idx] && closeArr[idx - 1] >= emaValue[idx - 1]) {
                                                histShortEntryBar = idx
                                                histShortEntryPrice = emaValue[idx]
                                                var sl = highArr[i - lbR]
                                                for (m in k..lbR) {
                                                    sl = max(sl, highArr[i - m])
                                                }
                                                histShortEntrySL = sl
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    prevHighRsi = currentRsi
                    prevHighPrice = currentPrice
                    prevHighBar = pivotBar
                    maxSincePrevHigh = currentPrice
                    bearTouched50 = false
                }
            }

            // Execute historical back-dated LONG
            if (orderState == 0 && setupDir == 1 && histEntryBar >= 0) {
                val risk = histEntryPrice - histEntrySL
                if (risk > symbolMeta.minTick) {
                    archiveOrClearBeforeNewTrade()
                    tradeDir = 1
                    tradeEntry = histEntryPrice
                    tradeSL = histEntrySL
                    tradeTP1 = tradeEntry + risk * tp1R
                    tradeTP2 = tradeEntry + risk * tp2R
                    tradeSignalBar = histEntryBar
                    tradeFillBar = histEntryBar
                    orderState = 2
                    openedCount += 1

                    val rightBar = i + 1
                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryTxt = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    createTradeVisuals(histEntryBar, rightBar, 1, tradeEntry, tradeSL, tradeTP1, tradeTP2, entryTxt, filledInitially = true)

                    for (k in (i - histEntryBar - 1) downTo 1) {
                        val barIdx = i - k
                        if (lowArr[barIdx] <= tradeSL) {
                            setTradeRightEdge(barIdx)
                            loseCount += 1
                            if (tradeVisualsEnabled && showLoseLabel) {
                                val rLbl = PineLabel(barIdx, tradeSL, "LOSE", PineLabelStyle.LABEL_LEFT, loseLabelBg, Color.White, resultLabelSize, true)
                                allLabels.add(rLbl)
                                currentHandles.resultLabel = rLbl
                            }
                            orderState = 0
                            tradeDir = 0
                            break
                        }
                        if (highArr[barIdx] >= tradeTP1) {
                            setTradeRightEdge(barIdx)
                            winCount += 1
                            if (tradeVisualsEnabled && showWinLabel) {
                                val rLbl = PineLabel(barIdx, tradeTP1, "WIN", PineLabelStyle.LABEL_LEFT, winLabelBg, Color.Black, resultLabelSize, true)
                                allLabels.add(rLbl)
                                currentHandles.resultLabel = rLbl
                            }
                            orderState = 0
                            tradeDir = 0
                            break
                        }
                    }
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                    histEntryBar = -1
                    histEntryPrice = Double.NaN
                    histEntrySL = Double.NaN
                }
            }

            // Execute historical back-dated SHORT
            if (orderState == 0 && setupDir == -1 && histShortEntryBar >= 0) {
                val risk = histShortEntrySL - histShortEntryPrice
                if (risk > symbolMeta.minTick) {
                    archiveOrClearBeforeNewTrade()
                    tradeDir = -1
                    tradeEntry = histShortEntryPrice
                    tradeSL = histShortEntrySL
                    tradeTP1 = tradeEntry - risk * tp1R
                    tradeTP2 = tradeEntry - risk * tp2R
                    tradeSignalBar = histShortEntryBar
                    tradeFillBar = histShortEntryBar
                    orderState = 2
                    openedCount += 1

                    val rightBar = i + 1
                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryTxt = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    createTradeVisuals(histShortEntryBar, rightBar, -1, tradeEntry, tradeSL, tradeTP1, tradeTP2, entryTxt, filledInitially = true)

                    for (k in (i - histShortEntryBar - 1) downTo 1) {
                        val barIdx = i - k
                        if (highArr[barIdx] >= tradeSL) {
                            setTradeRightEdge(barIdx)
                            loseCount += 1
                            if (tradeVisualsEnabled && showLoseLabel) {
                                val rLbl = PineLabel(barIdx, tradeSL, "LOSE", PineLabelStyle.LABEL_LEFT, loseLabelBg, Color.White, resultLabelSize, true)
                                allLabels.add(rLbl)
                                currentHandles.resultLabel = rLbl
                            }
                            orderState = 0
                            tradeDir = 0
                            break
                        }
                        if (lowArr[barIdx] <= tradeTP1) {
                            setTradeRightEdge(barIdx)
                            winCount += 1
                            if (tradeVisualsEnabled && showWinLabel) {
                                val rLbl = PineLabel(barIdx, tradeTP1, "WIN", PineLabelStyle.LABEL_LEFT, winLabelBg, Color.Black, resultLabelSize, true)
                                allLabels.add(rLbl)
                                currentHandles.resultLabel = rLbl
                            }
                            orderState = 0
                            tradeDir = 0
                            break
                        }
                    }
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                    histShortEntryBar = -1
                    histShortEntryPrice = Double.NaN
                    histShortEntrySL = Double.NaN
                }
            }

            // Real-time EMA crosses
            val longCross = isSupported && confirmed && PineTechnicalLib.crossover(closeArr, emaValue, i)
            val shortCross = isSupported && confirmed && PineTechnicalLib.crossunder(closeArr, emaValue, i)

            if (orderState == 0 && setupDir == 1 && setupPeakBar >= 0 && i > setupPeakBar && longCross) {
                var rtSL = lowArr[(i - lbR).coerceAtLeast(0)]
                for (k in 0..lbR) {
                    if (i - k >= 0) rtSL = min(rtSL, lowArr[i - k])
                }
                val risk = emaValue[i] - rtSL
                if (risk > symbolMeta.minTick) {
                    archiveOrClearBeforeNewTrade()
                    tradeDir = 1
                    tradeEntry = emaValue[i]
                    tradeSL = rtSL
                    tradeTP1 = tradeEntry + risk * tp1R
                    tradeTP2 = tradeEntry + risk * tp2R
                    tradeSignalBar = i
                    tradeFillBar = -1
                    orderState = 1

                    val rightBar = i + 1
                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val pendingEntryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    createTradeVisuals(i, rightBar, 1, tradeEntry, tradeSL, tradeTP1, tradeTP2, pendingEntryText, filledInitially = false)

                    if (i == n - 1 || i == n - 2) {
                        alertTriggers.add(
                            PineAlertTrigger(
                                title = "Mew Evo — LONG ($setupType$countText)",
                                message = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)} | SL ${PineTechnicalLib.formatPrice(tradeSL, symbolMeta.minTick)} | TP1 ${PineTechnicalLib.formatPrice(tradeTP1, symbolMeta.minTick)}",
                                barIndex = i,
                                barTimeMs = barTime
                            )
                        )
                    }

                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
            }

            if (orderState == 0 && setupDir == -1 && setupPeakBar >= 0 && i > setupPeakBar && shortCross) {
                var rtSL = highArr[(i - lbR).coerceAtLeast(0)]
                for (k in 0..lbR) {
                    if (i - k >= 0) rtSL = max(rtSL, highArr[i - k])
                }
                val risk = rtSL - emaValue[i]
                if (risk > symbolMeta.minTick) {
                    archiveOrClearBeforeNewTrade()
                    tradeDir = -1
                    tradeEntry = emaValue[i]
                    tradeSL = rtSL
                    tradeTP1 = tradeEntry - risk * tp1R
                    tradeTP2 = tradeEntry - risk * tp2R
                    tradeSignalBar = i
                    tradeFillBar = -1
                    orderState = 1

                    val rightBar = i + 1
                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val pendingEntryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    createTradeVisuals(i, rightBar, -1, tradeEntry, tradeSL, tradeTP1, tradeTP2, pendingEntryText, filledInitially = false)

                    if (i == n - 1 || i == n - 2) {
                        alertTriggers.add(
                            PineAlertTrigger(
                                title = "Mew Evo — SHORT ($setupType$countText)",
                                message = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)} | SL ${PineTechnicalLib.formatPrice(tradeSL, symbolMeta.minTick)} | TP1 ${PineTechnicalLib.formatPrice(tradeTP1, symbolMeta.minTick)}",
                                barIndex = i,
                                barTimeMs = barTime
                            )
                        )
                    }

                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
            }

            if (orderState != 0) {
                val rightBar = i + 1
                setTradeRightEdge(rightBar)
                updateRightLabelsX(rightBar)
            }

            // Fill or NO ENTRY
            if (confirmed && orderState == 1 && i > tradeSignalBar) {
                val filled = if (tradeDir == 1) lowVal <= tradeEntry else highVal >= tradeEntry
                val reachedTP1 = if (tradeDir == 1) highVal >= tradeTP1 else lowVal <= tradeTP1

                if (filled) {
                    orderState = 2
                    tradeFillBar = i
                    openedCount += 1
                    currentHandles.entryLabel?.let { old ->
                        val updated = old.copy(
                            text = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}",
                            bgColor = entryFilledBg
                        )
                        val idx = allLabels.indexOf(old)
                        if (idx >= 0) allLabels[idx] = updated
                        currentHandles.entryLabel = updated
                    }
                } else if (reachedTP1) {
                    setTradeRightEdge(i)
                    noEntryCount += 1
                    if (tradeVisualsEnabled && showNoEntryLabel) {
                        val rLbl = PineLabel(i, tradeTP1, "NO ENTRY", PineLabelStyle.LABEL_LEFT, noEntryLabelBg, Color.White, resultLabelSize, true)
                        allLabels.add(rLbl)
                        currentHandles.resultLabel = rLbl
                    }
                    orderState = 0
                    tradeDir = 0
                }
            }

            // Resolution (fill bar does not decide outcome)
            if (confirmed && orderState == 2 && tradeFillBar >= 0 && i > tradeFillBar) {
                val hitSL = if (tradeDir == 1) lowVal <= tradeSL else highVal >= tradeSL
                val hitTP1 = if (tradeDir == 1) highVal >= tradeTP1 else lowVal <= tradeTP1

                if (hitSL) {
                    setTradeRightEdge(i)
                    loseCount += 1
                    if (tradeVisualsEnabled && showLoseLabel) {
                        val rLbl = PineLabel(i, tradeSL, "LOSE", PineLabelStyle.LABEL_LEFT, loseLabelBg, Color.White, resultLabelSize, true)
                        allLabels.add(rLbl)
                        currentHandles.resultLabel = rLbl
                    }
                    orderState = 0
                    tradeDir = 0
                } else if (hitTP1) {
                    setTradeRightEdge(i)
                    winCount += 1
                    if (tradeVisualsEnabled && showWinLabel) {
                        val rLbl = PineLabel(i, tradeTP1, "WIN", PineLabelStyle.LABEL_LEFT, winLabelBg, Color.Black, resultLabelSize, true)
                        allLabels.add(rLbl)
                        currentHandles.resultLabel = rLbl
                    }
                    val hitTP2Now = if (tradeDir == 1) highVal >= tradeTP2 else lowVal <= tradeTP2
                    if (hitTP2Now) {
                        tp2Count += 1
                    } else {
                        tp2Trackers.add(Tp2Tracker(tradeDir, tradeTP2, tradeSL, i))
                    }
                    orderState = 0
                    tradeDir = 0
                }
            }

            // TP2 background trackers
            if (confirmed && tp2Trackers.isNotEmpty()) {
                var idx = tp2Trackers.size - 1
                while (idx >= 0) {
                    val tr = tp2Trackers[idx]
                    if (i > tr.startBar) {
                        val hitStop = if (tr.dir == 1) lowVal <= tr.stop else highVal >= tr.stop
                        val hitTp2 = if (tr.dir == 1) highVal >= tr.target else lowVal <= tr.target
                        if (hitStop || hitTp2) {
                            if (!hitStop && hitTp2) tp2Count += 1
                            tp2Trackers.removeAt(idx)
                        }
                    }
                    idx--
                }
            }

            // ── ORB EVO (indices only) ──
            if (allowed) {
                val inORB = sessionChecker?.isInside(barTime) ?: false
                val newORB = inORB && !prevInOrb
                val endORB = !inORB && prevInOrb
                prevInOrb = inORB

                if (newORB) {
                    orbHi = highVal
                    orbLo = lowVal
                    orbStartBar = i
                    orbEndBar = -1
                    orbEndTime = -1L
                    sessionResult = 0
                    breakoutRecorded = false
                    breakoutDir = 0
                    breakoutBar = -1
                    if (onlyToday) {
                        orbBox?.let { allBoxes.remove(it) }
                        ampLabel?.let { allLabels.remove(it) }
                    }
                    val newBox = PineBox(i, orbHi, i, orbLo, neutralBorder, neutralBg, boxWidth, forceOverlay = true)
                    allBoxes.add(newBox)
                    orbBox = newBox
                } else if (inORB) {
                    val curOrb = orbBox
                    if (curOrb != null) {
                        orbHi = max(orbHi, highVal)
                        orbLo = min(orbLo, lowVal)
                        val updated = curOrb.copy(topPrice = orbHi, bottomPrice = orbLo, rightBarIndex = i)
                        val idx = allBoxes.indexOf(curOrb)
                        if (idx >= 0) allBoxes[idx] = updated
                        orbBox = updated
                    }
                }

                if (endORB) {
                    orbEndBar = max(0, i - 1)
                    orbEndTime = barTime
                    val amp = if (orbLo != 0.0 && !orbHi.isNaN() && !orbLo.isNaN()) (orbHi - orbLo) / orbLo * 100.0 else Double.NaN
                    if (!amp.isNaN() && (amp < minAmp || amp > maxAmp)) {
                        val txt = if (amp < minAmp) {
                            "ORB BAJO ${"%.2f".format(java.util.Locale.US, amp)}%"
                        } else {
                            "ORB ALTO ${"%.2f".format(java.util.Locale.US, amp)}%"
                        }
                        val lbl = PineLabel(orbEndBar, orbHi, txt, PineLabelStyle.LABEL_LOWER_LEFT, Color(0xCCFF9800), Color.White, PineTextSize.SMALL, true)
                        allLabels.add(lbl)
                        ampLabel = lbl
                    }

                    // 0.5x / 1.0x extensions
                    if (!orbHi.isNaN() && !orbLo.isNaN()) {
                        extUp05Line?.let { allLines.remove(it) }
                        extUp10Line?.let { allLines.remove(it) }
                        extDn05Line?.let { allLines.remove(it) }
                        extDn10Line?.let { allLines.remove(it) }
                        extLabels.forEach { allLabels.remove(it) }
                        extLabels.clear()
                        val extSize = orbHi - orbLo
                        extExpireTime = orbEndTime + orbTimeoutMs
                        val expireBars = max(1, (orbTimeoutMs / timeframe.ms).toInt())
                        val x2 = i + expireBars
                        extUp05Line = PineLine(i, orbHi + extSize * 0.5, x2, orbHi + extSize * 0.5, Color(0xA600E676), 1, PineLineStyle.DASHED, true).also { allLines.add(it) }
                        extUp10Line = PineLine(i, orbHi + extSize, x2, orbHi + extSize, Color(0xA6FF3B69), 1, PineLineStyle.DASHED, true).also { allLines.add(it) }
                        extDn05Line = PineLine(i, orbLo - extSize * 0.5, x2, orbLo - extSize * 0.5, Color(0xA600E676), 1, PineLineStyle.DASHED, true).also { allLines.add(it) }
                        extDn10Line = PineLine(i, orbLo - extSize, x2, orbLo - extSize, Color(0xA6FF3B69), 1, PineLineStyle.DASHED, true).also { allLines.add(it) }
                        val extSpecs = listOf(
                            Triple(orbHi + extSize * 0.5, "+0.5x", Color(0xD900E676)),
                            Triple(orbHi + extSize, "+1.0x", Color(0xD9FF3B69)),
                            Triple(orbLo - extSize * 0.5, "-0.5x", Color(0xD900E676)),
                            Triple(orbLo - extSize, "-1.0x", Color(0xD9FF3B69))
                        )
                        extSpecs.forEach { (price, tag, col) ->
                            val lbl = PineLabel(i, price, "ORB $tag", PineLabelStyle.LABEL_LEFT, col.copy(alpha = 0.22f), Color.White, PineTextSize.TINY, true)
                            extLabels.add(lbl)
                            allLabels.add(lbl)
                        }
                    }
                }

                val orbReady = !inORB && orbEndTime > 0L && !orbHi.isNaN() && !orbLo.isNaN()
                val elapsedMin = if (orbReady) (barTime - orbEndTime) / 60_000.0 else Double.NaN
                val withinWindow = orbReady && elapsedMin >= 0.0 && elapsedMin <= orbTimeoutMin

                val validBreakUp = withinWindow && confirmed && !breakoutRecorded && closeVal > orbHi
                val validBreakDn = withinWindow && confirmed && !breakoutRecorded && closeVal < orbLo

                if (validBreakUp || validBreakDn) {
                    breakoutRecorded = true
                    breakoutDir = if (validBreakUp) 1 else -1
                    breakoutBar = i
                    sessionResult = breakoutDir
                    orbBox?.let { old ->
                        val updated = old.copy(
                            bgColor = if (breakoutDir == 1) orbLongBg else orbShortBg,
                            borderColor = if (breakoutDir == 1) orbLongBorder else orbShortBorder
                        )
                        val idx = allBoxes.indexOf(old)
                        if (idx >= 0) allBoxes[idx] = updated
                        orbBox = updated
                    }
                    if (i == n - 1 || i == n - 2) {
                        alertTriggers.add(
                            PineAlertTrigger(
                                title = if (validBreakUp) "Mew Evo — ORB LONG breakout" else "Mew Evo — ORB SHORT breakout",
                                message = if (validBreakUp) "ORB: cierre confirmado sobre ORB High." else "ORB: cierre confirmado bajo ORB Low.",
                                barIndex = i,
                                barTimeMs = barTime
                            )
                        )
                    }
                }

                if (orbReady && sessionResult == 0 && !breakoutRecorded && elapsedMin > orbTimeoutMin) {
                    sessionResult = 2
                    orbBox?.let { old ->
                        val updated = old.copy(bgColor = noBreakBg, borderColor = noBreakBorder)
                        val idx = allBoxes.indexOf(old)
                        if (idx >= 0) allBoxes[idx] = updated
                        orbBox = updated
                    }
                }

                val orbSize = if (!orbHi.isNaN() && !orbLo.isNaN()) orbHi - orbLo else Double.NaN
                val ampPct = if (!orbLo.isNaN() && orbLo != 0.0) (orbHi - orbLo) / orbLo * 100.0 else Double.NaN
                val rangeValid = !ampPct.isNaN() && ampPct >= minAmp && ampPct <= maxAmp

                if ((validBreakUp || validBreakDn) && rangeValid) {
                    pendingOrbTrades.add(
                        PendingOrbTrade(orbHi, orbLo, orbSize, if (validBreakUp) 1 else -1, i, orbStartBar, orbEndBar, false)
                    )
                }

                for (tr in pendingOrbTrades) {
                    if (!tr.resolved && i > tr.breakoutBar) {
                        val target = if (tr.dir == 1) tr.hi + tr.size else tr.lo - tr.size
                        val stop = if (tr.dir == 1) tr.lo else tr.hi
                        val targetTouched = if (tr.dir == 1) highVal >= target else lowVal <= target
                        val stopTouched = if (tr.dir == 1) lowVal <= stop else highVal >= stop
                        val result = when {
                            targetTouched -> 1
                            stopTouched -> -1
                            else -> 0
                        }
                        if (result != 0) {
                            val labelX = ((tr.boxStartBar + tr.boxEndBar) / 2.0).roundToInt()
                            val atrVal = if (atrArr[i].isNaN()) 0.0 else atrArr[i]
                            val labelY = tr.hi + max(atrVal * 0.12, symbolMeta.minTick * 10.0)
                            allLabels.add(
                                PineLabel(
                                    barIndex = labelX,
                                    price = labelY,
                                    text = if (result == 1) "WIN" else "LOSE",
                                    style = PineLabelStyle.LABEL_DOWN,
                                    bgColor = if (result == 1) Color(0xFF487A63) else Color(0xFF8B5256),
                                    textColor = Color(0xFFEEF2F4),
                                    size = PineTextSize.SMALL,
                                    forceOverlay = true
                                )
                            )
                            tr.resolved = true
                        }
                    }
                }

                if (extExpireTime > 0L && barTime >= extExpireTime) {
                    extUp05Line?.let { allLines.remove(it) }
                    extUp10Line?.let { allLines.remove(it) }
                    extDn05Line?.let { allLines.remove(it) }
                    extDn10Line?.let { allLines.remove(it) }
                    extLabels.forEach { allLabels.remove(it) }
                    extLabels.clear()
                    extUp05Line = null
                    extUp10Line = null
                    extDn05Line = null
                    extDn10Line = null
                    extExpireTime = -1L
                }
            }
        }

        // Overlay plots
        val overlayPlots = mutableListOf<PlotSeries>()
        if (showEMA && isSupported) {
            overlayPlots.add(
                PlotSeries(
                    id = "ema_mew",
                    title = "EMA Mew",
                    values = emaValue,
                    defaultColor = emaColor,
                    lineWidth = emaWidth,
                    forceOverlay = true
                )
            )
        }
        if (allowed) {
            overlayPlots.add(
                PlotSeries(
                    id = "ema_200_1h",
                    title = "EMA 200 1H",
                    values = ema200_1h,
                    defaultColor = Color(0xFF2962FF),
                    lineWidth = 2,
                    forceOverlay = true
                )
            )
        }

        // Subpane plots (RSI universal)
        val subpanePlots = mutableListOf<PlotSeries>()
        val subpaneFills = mutableListOf<FillBand>()
        if (showRSI) {
            val rsiColors = Array<Color?>(n) { i ->
                val v = rsiValue[i]
                when {
                    v.isNaN() -> rsiBaseColor
                    v >= rsiOB -> rsiObTintColor
                    v <= rsiOS -> rsiOsTintColor
                    else -> rsiBaseColor
                }
            }
            subpanePlots.add(
                PlotSeries(
                    id = "rsi",
                    title = "RSI",
                    values = rsiValue,
                    colors = rsiColors,
                    defaultColor = rsiBaseColor,
                    lineWidth = rsiWidth,
                    forceOverlay = false
                )
            )
        }
        if (showRsiLevels) {
            subpanePlots.add(
                PlotSeries(
                    id = "rsi_ob",
                    title = "RSI OB",
                    values = DoubleArray(n).also { it.fill(rsiOB) },
                    defaultColor = Color(0xFF6B7488),
                    lineWidth = 1,
                    forceOverlay = false,
                    style = PinePlotStyle.CIRCLES
                )
            )
            subpanePlots.add(
                PlotSeries(
                    id = "rsi_mid",
                    title = "RSI MID",
                    values = DoubleArray(n).also { it.fill(rsiMid) },
                    defaultColor = Color(0xFF6B7488),
                    lineWidth = 1,
                    forceOverlay = false,
                    style = PinePlotStyle.CIRCLES
                )
            )
            subpanePlots.add(
                PlotSeries(
                    id = "rsi_os",
                    title = "RSI OS",
                    values = DoubleArray(n).also { it.fill(rsiOS) },
                    defaultColor = Color(0xFF6B7488),
                    lineWidth = 1,
                    forceOverlay = false,
                    style = PinePlotStyle.CIRCLES
                )
            )
        }
        if (showRsiFill && showRSI) {
            subpaneFills.add(
                FillBand(
                    id = "rsi_ob_fill",
                    seriesIdA = "rsi",
                    upperThreshold = 100.0,
                    lowerThreshold = rsiOB,
                    topColor = Color(0x6600E676),
                    bottomColor = Color(0x0500E676),
                    isOverbought = true
                )
            )
            subpaneFills.add(
                FillBand(
                    id = "rsi_os_fill",
                    seriesIdA = "rsi",
                    upperThreshold = rsiOS,
                    lowerThreshold = 0.0,
                    topColor = Color(0x05FF3B69),
                    bottomColor = Color(0x66FF3B69),
                    isOverbought = false
                )
            )
        }

        // Dashboard Table
        val tables = mutableListOf<PineTable>()
        if (showDashboard && isSupported) {
            val closed = winCount + loseCount
            val winRateStr = if (closed > 0) "${"%.2f".format(java.util.Locale.US, 100.0 * winCount / closed)}%" else "—"
            val tableBg = Color(0xE6111827)
            val headerBg = Color(0xFF374151)
            val cells = listOf(
                PineTableCell(0, 0, "RESULTADO", headerBg, Color.White),
                PineTableCell(0, 1, "TOTAL", headerBg, Color.White),
                PineTableCell(1, 0, "WIN", tableBg, Color(0xFFCCFF00)),
                PineTableCell(1, 1, winCount.toString(), tableBg, Color(0xFFCCFF00)),
                PineTableCell(2, 0, "LOSE", tableBg, Color(0xFFFF3B69)),
                PineTableCell(2, 1, loseCount.toString(), tableBg, Color(0xFFFF3B69)),
                PineTableCell(3, 0, "TP2", tableBg, Color(0xFF00E676)),
                PineTableCell(3, 1, tp2Count.toString(), tableBg, Color(0xFF00E676)),
                PineTableCell(4, 0, "WIN RATE", tableBg, Color.White),
                PineTableCell(4, 1, winRateStr, tableBg, Color.White)
            )
            tables.add(
                PineTable(
                    position = mapDashboardPosition(dashboardPositionInput),
                    rows = 5,
                    cols = 2,
                    bgColor = tableBg,
                    borderColor = Color(0x55FFFFFF),
                    borderWidth = 1,
                    cells = cells
                )
            )
        }

        val statusBadge = when {
            allowed -> "ORB EVO + 1H EMA200"
            isSupported -> "MEW ${timeframe.code.uppercase()}"
            else -> "DIV + RSI"
        }

        val latestEma = emaValue.lastOrNull { !it.isNaN() }
        val latestEma200H1 = ema200_1h.lastOrNull { !it.isNaN() }
        val activeStatusText = when {
            orderState == 1 -> "${if (tradeDir == 1) "LONG" else "SHORT"} · PENDING ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}"
            orderState == 2 -> "${if (tradeDir == 1) "LONG" else "SHORT"} · LIVE @ ${PineTechnicalLib.formatPrice(tradeEntry, symbolMeta.minTick)}"
            isSupported && setupDir != 0 -> {
                val dirLabel = if (setupDir == 1) "LONG" else "SHORT"
                val cnt = if (setupCount > 2) " ${setupCount}x" else ""
                "$dirLabel $setupType$cnt"
            }
            allowed && sessionResult == 1 -> "ORB LONG"
            allowed && sessionResult == -1 -> "ORB SHORT"
            allowed && sessionResult == 2 -> "ORB NO BREAK"
            else -> ""
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            overlayPlots = overlayPlots,
            subpanePlots = subpanePlots,
            subpaneFills = subpaneFills,
            lines = allLines,
            boxes = allBoxes,
            labels = allLabels,
            tables = tables,
            alertTriggers = alertTriggers,
            mewStats = MewStatsSummary(
                winCount = winCount,
                loseCount = loseCount,
                tp2Count = tp2Count,
                noEntryCount = noEntryCount,
                openedCount = openedCount,
                isMewSupported = isSupported,
                isOrbIndex = allowed,
                statusBadge = statusBadge,
                latestEmaValue = latestEma,
                latestEma200H1Value = latestEma200H1,
                activeDir = if (orderState != 0) tradeDir else setupDir,
                activeSetupType = setupType,
                activeSetupCount = setupCount,
                activeOrderState = orderState,
                activeEntryPrice = if (orderState != 0) tradeEntry else null,
                activeSlPrice = if (orderState != 0) tradeSL else if (setupDir != 0 && !setupSL.isNaN()) setupSL else null,
                activeTp1Price = if (orderState != 0) tradeTP1 else null,
                activeStatusText = activeStatusText
            ),
            hasSubpane = showRSI || showRsiLevels || (!allowed && showDivLines)
        )
    }

    private data class AutoSession(val sH: Int, val sM: Int, val eH: Int, val eM: Int, val tz: String)

    private fun resolveZoneId(tz: String): TimeZone = CompatTime.resolveTimeZone(tz)

    internal class SessionWindowChecker(
        private val timeZone: TimeZone,
        sH: Int,
        sM: Int,
        eH: Int,
        eM: Int
    ) {
        private val startMin = sH * 60 + sM
        private val endMin = eH * 60 + eM
        private val wrapsMidnight = startMin > endMin
        private val useDaylightTime = timeZone.useDaylightTime()
        private val fixedOffsetSec: Long = timeZone.rawOffset / 1000L
        private var cachedHourBucket: Long = Long.MIN_VALUE
        private var cachedOffsetSec: Long = fixedOffsetSec

        fun isInside(barTimeMs: Long): Boolean {
            val offsetSec = if (!useDaylightTime) {
                fixedOffsetSec
            } else {
                val hourBucket = CompatTime.floorDiv(barTimeMs, 1_800_000L) // half-hour granularity covers 30m/60m DST shifts cleanly
                if (hourBucket != cachedHourBucket) {
                    cachedOffsetSec = timeZone.getOffset(barTimeMs) / 1000L
                    cachedHourBucket = hourBucket
                }
                cachedOffsetSec
            }
            val localEpochSec = CompatTime.floorDiv(barTimeMs, 1000L) + offsetSec
            val epochDay = CompatTime.floorDiv(localEpochSec, 86_400L)
            val dayOfWeek = CompatTime.floorMod(epochDay + 3L, 7L).toInt() + 1
            if (dayOfWeek == 6 || dayOfWeek == 7) return false
            val curMin = CompatTime.floorMod(localEpochSec, 86_400L).toInt() / 60
            return if (!wrapsMidnight) {
                curMin in startMin until endMin
            } else {
                curMin >= startMin || curMin < endMin
            }
        }
    }

    private fun computeH1Ema200(
        candles: List<Candle>,
        h1Candles: List<Candle>,
        chartTfMs: Long
    ): DoubleArray {
        val n = candles.size
        val out = DoubleArray(n) { Double.NaN }
        if (h1Candles.isEmpty()) return out
        val h1Closes = DoubleArray(h1Candles.size) { h1Candles[it].close }
        val h1Ema = PineTechnicalLib.ema(h1Closes, 200)
        val h1Ms = Timeframe.H1.ms

        var h1Ptr = 0
        for (i in 0 until n) {
            val barCloseTime = candles[i].openTimeMs + chartTfMs
            while (h1Ptr + 1 < h1Candles.size && (h1Candles[h1Ptr + 1].openTimeMs + h1Ms) <= barCloseTime) {
                h1Ptr++
            }
            if ((h1Candles[h1Ptr].openTimeMs + h1Ms) <= barCloseTime) {
                out[i] = h1Ema[h1Ptr]
            }
        }
        return out
    }

    private fun mapLineStyle(styleName: String): PineLineStyle = when (styleName) {
        "Discontinua" -> PineLineStyle.DASHED
        "Punteada" -> PineLineStyle.DOTTED
        else -> PineLineStyle.SOLID
    }

    private fun mapTextSize(sizeName: String): PineTextSize = when (sizeName) {
        "Minúscula" -> PineTextSize.TINY
        "Normal" -> PineTextSize.NORMAL
        "Grande" -> PineTextSize.LARGE
        else -> PineTextSize.SMALL
    }

    private fun mapDashboardPosition(pos: String): PineTablePosition = when (pos) {
        "Superior izquierda" -> PineTablePosition.TOP_LEFT
        "Superior centro" -> PineTablePosition.TOP_CENTER
        "Superior derecha" -> PineTablePosition.TOP_RIGHT
        "Centro izquierda" -> PineTablePosition.MIDDLE_LEFT
        "Centro" -> PineTablePosition.MIDDLE_CENTER
        "Centro derecha" -> PineTablePosition.MIDDLE_RIGHT
        "Inferior izquierda" -> PineTablePosition.BOTTOM_LEFT
        "Inferior centro" -> PineTablePosition.BOTTOM_CENTER
        else -> PineTablePosition.BOTTOM_RIGHT
    }

    private fun parseOverrides(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        synchronized(overridesCacheLock) {
            overridesCache[json]?.let { return it }
        }
        val parsed = runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        }.getOrElse {
            parseFlatJsonFallback(json)
        }
        synchronized(overridesCacheLock) {
            overridesCache[json] = parsed
        }
        return parsed
    }

    private fun parseFlatJsonFallback(json: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val pairRegex = Regex("\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"])*)\"|([^,}\\s]+))")
        pairRegex.findAll(json).forEach { m ->
            val key = m.groupValues[1]
            val value = if (m.groupValues[2].isNotEmpty() || m.value.substringAfter(':').trimStart().startsWith("\"")) {
                m.groupValues[2].replace("\\\"", "\"")
            } else {
                m.groupValues[3]
            }
            out[key] = value
        }
        return out
    }
}
