package com.example.ui.chart

import androidx.compose.ui.geometry.Offset
import com.example.data.local.ChartDrawingEntity
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import com.example.model.Timeframe
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class VolumeProfileBin(
    val priceLow: Double,
    val priceHigh: Double,
    val totalVol: Double
)

enum class PositionOutcome {
    OPEN,
    TP_HIT,
    SL_HIT
}

data class PositionRiskMetrics(
    val qty: Double,
    val riskUsd: Double,
    val rewardUsd: Double,
    val rrRatio: Double,
    val tpPct: Double,
    val slPct: Double
)

object DrawingMath {

    private const val BRUSH_PREFIX = "BRUSH:"

    val fibRatios: List<Double> = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0)
    val fibExtRatios: List<Double> = listOf(0.0, 0.382, 0.618, 1.0, 1.272, 1.618, 2.618)
    val fibTimeRatios: List<Int> = listOf(0, 1, 2, 3, 5, 8, 13, 21, 34)
    val fibCircleRatios: List<Double> = listOf(0.236, 0.382, 0.5, 0.618, 0.786, 1.0, 1.618)

    fun extractDisplayLabel(raw: String): String =
        if (raw.startsWith(BRUSH_PREFIX)) "" else raw

    fun computeFibLevels(p1: Double, p2: Double, customRatios: List<Double> = emptyList()): List<Pair<Double, Double>> {
        val diff = p2 - p1
        val ratios = customRatios.ifEmpty { fibRatios }
        return ratios.map { r -> r to (p2 - diff * r) }
    }

    fun computeFibExtensionLevels(p1: Double, p2: Double, p3: Double, customRatios: List<Double> = emptyList()): List<Pair<Double, Double>> {
        val origin = if (p3 != 0.0) p3 else (p1 + p2) * 0.5
        val impulse = p2 - p1
        val ratios = customRatios.ifEmpty { fibExtRatios }
        return ratios.map { r -> r to (origin + impulse * r) }
    }

    fun encodeBrushPoints(points: List<Pair<Long, Double>>): String {
        if (points.isEmpty()) return ""
        val sb = StringBuilder(BRUSH_PREFIX)
        val capped = if (points.size > 160) {
            val step = (points.size / 160.0).coerceAtLeast(1.0)
            buildList {
                var idx = 0.0
                while (idx < points.size) {
                    add(points[idx.toInt()])
                    idx += step
                }
                if (lastOrNull() != points.last()) add(points.last())
            }
        } else points
        capped.forEachIndexed { idx, (t, p) ->
            if (idx > 0) sb.append(';')
            sb.append(t).append(',').append(String.format(Locale.US, "%.8g", p))
        }
        return sb.toString()
    }

    fun decodeBrushPoints(raw: String): List<Pair<Long, Double>> {
        if (!raw.startsWith(BRUSH_PREFIX)) return emptyList()
        val body = raw.removePrefix(BRUSH_PREFIX)
        if (body.isBlank()) return emptyList()
        val out = ArrayList<Pair<Long, Double>>(32)
        body.split(';').forEach { token ->
            val comma = token.indexOf(',')
            if (comma > 0) {
                val t = token.substring(0, comma).toLongOrNull()
                val p = token.substring(comma + 1).toDoubleOrNull()
                if (t != null && p != null && p.isFinite()) {
                    out.add(t to p)
                }
            }
        }
        return out
    }

    fun resolveFreehandPoints(entity: ChartDrawingEntity): List<Pair<Long, Double>> {
        val fromJson = DrawingJsonCodec.decodePointsJson(entity.pointsJson)
        if (fromJson.isNotEmpty()) return fromJson
        return decodeBrushPoints(entity.labelText)
    }

    fun resolveStoredVertices(entity: ChartDrawingEntity): List<Pair<Long, Double>> {
        return DrawingJsonCodec.decodePointsJson(entity.pointsJson)
    }

    fun shiftBrushPoints(raw: String, deltaTimeMs: Long, deltaPrice: Double): String {
        val pts = decodeBrushPoints(raw)
        if (pts.isEmpty()) return raw
        return encodeBrushPoints(pts.map { (t, p) -> (t + deltaTimeMs) to (p + deltaPrice) })
    }

    fun isVisibleOnTimeframe(timeframeVisibilityJson: String, activeTimeframe: Timeframe): Boolean {
        val tags = DrawingJsonCodec.decodeTimeframeVisibility(timeframeVisibilityJson)
        if (tags.isEmpty()) return true
        return tags.any { tag ->
            when (tag.uppercase(Locale.US)) {
                "LE_15M" -> activeTimeframe.minutes <= 15
                "LE_1H" -> activeTimeframe.minutes <= 60
                "GE_1H" -> activeTimeframe.minutes >= 60
                "GE_4H" -> activeTimeframe.minutes >= 240
                else -> tag.equals(activeTimeframe.code, ignoreCase = true)
            }
        }
    }

    fun vertexLabelsForTool(tool: DrawingToolType, count: Int): List<String> = when (tool) {
        DrawingToolType.XABCD_PATTERN -> listOf("X", "A", "B", "C", "D")
        DrawingToolType.CYPHER_PATTERN -> listOf("X", "A", "B", "C", "D")
        DrawingToolType.ABCD_PATTERN -> listOf("A", "B", "C", "D")
        DrawingToolType.THREE_DRIVES -> listOf("0", "1", "A", "2", "B", "3")
        DrawingToolType.HEAD_SHOULDERS -> listOf("B1", "LS", "N1", "H", "N2", "RS", "B2")
        DrawingToolType.ELLIOTT_IMPULSE -> listOf("(0)", "(1)", "(2)", "(3)", "(4)", "(5)")
        DrawingToolType.ELLIOTT_CORRECTION -> listOf("(0)", "(A)", "(B)", "(C)")
        DrawingToolType.ELLIOTT_TRIPLE_COMBO -> listOf("(0)", "(W)", "(X)", "(Y)", "(XX)", "(Z)")
        else -> (1..count).map { "P$it" }
    }

    fun computeDefaultLongShortPlacement(
        isLong: Boolean,
        entryPrice: Double,
        timeMs1: Long,
        candles: List<Candle>,
        barIdx: Int,
        timeframeMs: Long,
        minTick: Double
    ): Triple<Double, Double, Long> {
        val safeTick = max(1e-8, minTick)
        var atrSum = 0.0
        var atrCount = 0
        if (candles.isNotEmpty()) {
            val end = barIdx.coerceIn(0, candles.lastIndex)
            val start = (end - 14).coerceAtLeast(1)
            for (i in start..end) {
                val c = candles[i]
                val prevClose = candles[i - 1].close
                val tr = maxOf(c.high - c.low, abs(c.high - prevClose), abs(c.low - prevClose))
                if (tr.isFinite() && tr > 0.0) {
                    atrSum += tr
                    atrCount++
                }
            }
        }
        val avgAtr = if (atrCount > 0) atrSum / atrCount else abs(entryPrice) * 0.006
        val risk = maxOf(avgAtr * 1.4, abs(entryPrice) * 0.004, safeTick * 12.0)
        val tp = if (isLong) entryPrice + risk * 2.0 else max(safeTick, entryPrice - risk * 2.0)
        val sl = if (isLong) max(safeTick, entryPrice - risk) else entryPrice + risk
        val timeMs2 = timeMs1 + max(1_000L, timeframeMs) * 16L
        return Triple(tp, sl, timeMs2)
    }

    fun computeLongShortTargets(
        isLong: Boolean,
        entry: Double,
        price2: Double,
        price3: Double,
        minTick: Double
    ): Pair<Double, Double> {
        val tick = max(1e-8, minTick)
        if (price3 != 0.0) {
            return if (isLong) {
                val sl = price3.coerceAtMost(entry - tick)
                val tp = price2.coerceAtLeast(entry + tick)
                sl to tp
            } else {
                val sl = price3.coerceAtLeast(entry + tick)
                val tp = price2.coerceAtMost(max(tick, entry - tick))
                sl to tp
            }
        }
        return if (isLong) {
            if (price2 >= entry) {
                val tp = max(entry + tick * 2.0, price2)
                val risk = (tp - entry) / 2.0
                (entry - risk) to tp
            } else {
                val sl = price2.coerceAtMost(entry - tick)
                val risk = entry - sl
                sl to (entry + risk * 2.0)
            }
        } else {
            if (price2 <= entry) {
                val tp = min(max(tick, entry - tick * 2.0), price2)
                val risk = (entry - tp) / 2.0
                (entry + risk) to tp
            } else {
                val sl = price2.coerceAtLeast(entry + tick)
                val risk = sl - entry
                sl to max(tick, entry - risk * 2.0)
            }
        }
    }

    fun clampLongShortEntryMove(
        isLong: Boolean,
        newEntry: Double,
        sl: Double,
        tp: Double,
        minTick: Double
    ): Double {
        val tick = max(1e-8, minTick)
        return if (isLong) {
            val lo = sl + tick
            val hi = max(lo, tp - tick)
            newEntry.coerceIn(lo, hi)
        } else {
            val lo = tp + tick
            val hi = max(lo, sl - tick)
            newEntry.coerceIn(lo, hi)
        }
    }

    fun clampLongShortTpMove(
        isLong: Boolean,
        entry: Double,
        newTp: Double,
        minTick: Double
    ): Double {
        val tick = max(1e-8, minTick)
        return if (isLong) {
            newTp.coerceAtLeast(entry + tick)
        } else {
            newTp.coerceAtMost(max(tick, entry - tick))
        }
    }

    fun clampLongShortSlMove(
        isLong: Boolean,
        entry: Double,
        newSl: Double,
        minTick: Double
    ): Double {
        val tick = max(1e-8, minTick)
        return if (isLong) {
            newSl.coerceAtMost(entry - tick)
        } else {
            newSl.coerceAtLeast(entry + tick)
        }
    }

    fun computeChannelDeltaPrice(price1: Double, price2: Double, price3: Double): Double {
        if (price3 != 0.0) return price3 - price1
        val fallbackSpan = max(abs(price2 - price1) * 0.45, abs(price1) * 0.004)
        return -fallbackSpan
    }

    fun computeParallelChannelOffsetPrice3(
        candles: List<Candle>,
        timeframeMs: Long,
        timeMs1: Long,
        price1: Double,
        timeMs2: Long,
        price2: Double,
        rawTimeMs3: Long,
        rawPrice3: Double
    ): Double {
        if (candles.isEmpty()) return rawPrice3
        val b1 = timeToBarFloat(candles, timeMs1, timeframeMs)
        val b2 = timeToBarFloat(candles, timeMs2, timeframeMs)
        val b3 = timeToBarFloat(candles, rawTimeMs3, timeframeMs)
        val db = b2 - b1
        val basePriceAt3 = if (abs(db) > 1e-4f) {
            price1 + (price2 - price1) * ((b3 - b1) / db).toDouble()
        } else {
            price1
        }
        return price1 + (rawPrice3 - basePriceAt3)
    }

    fun computePitchforkBasePoints(
        tool: DrawingToolType,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float
    ): Pair<Offset, Offset> {
        val midHandle = Offset((x2 + x3) * 0.5f, (y2 + y3) * 0.5f)
        val origin = when (tool) {
            DrawingToolType.SCHIFF_PITCHFORK -> Offset((x1 + x2) * 0.5f, (y1 + y2) * 0.5f)
            DrawingToolType.MODIFIED_SCHIFF_PITCHFORK -> Offset(x1, (y1 + y2) * 0.5f)
            DrawingToolType.INSIDE_PITCHFORK -> Offset(
                x1 + (midHandle.x - x1) * 0.25f,
                y1 + (midHandle.y - y1) * 0.25f
            )
            else -> Offset(x1, y1)
        }
        return origin to midHandle
    }

    fun computeAnchoredVolumeProfile(
        candles: List<Candle>,
        startBar: Int,
        endBar: Int,
        numBins: Int = 24
    ): Pair<List<VolumeProfileBin>, Double> {
        if (candles.isEmpty() || numBins <= 0) return emptyList<VolumeProfileBin>() to 0.0
        val loBar = min(startBar, endBar).coerceIn(0, candles.lastIndex)
        val hiBar = max(startBar, endBar).coerceIn(loBar, candles.lastIndex)
        var minLow = Double.POSITIVE_INFINITY
        var maxHigh = Double.NEGATIVE_INFINITY
        for (i in loBar..hiBar) {
            val c = candles[i]
            if (c.low < minLow) minLow = c.low
            if (c.high > maxHigh) maxHigh = c.high
        }
        if (!minLow.isFinite() || !maxHigh.isFinite() || maxHigh <= minLow) {
            return emptyList<VolumeProfileBin>() to (candles[loBar].close)
        }
        val step = (maxHigh - minLow) / numBins.toDouble()
        val totals = DoubleArray(numBins)
        for (i in loBar..hiBar) {
            val c = candles[i]
            val vol = if (c.volume > 0.0) c.volume else 1.0
            val bStart = ((c.low - minLow) / step).toInt().coerceIn(0, numBins - 1)
            val bEnd = ((c.high - minLow) / step).toInt().coerceIn(bStart, numBins - 1)
            val spanBins = (bEnd - bStart + 1).coerceAtLeast(1)
            val share = vol / spanBins.toDouble()
            for (b in bStart..bEnd) {
                totals[b] += share
            }
        }
        var pocIdx = 0
        var maxBinVol = -1.0
        val bins = (0 until numBins).map { idx ->
            val v = totals[idx]
            if (v > maxBinVol) {
                maxBinVol = v
                pocIdx = idx
            }
            VolumeProfileBin(
                priceLow = minLow + idx * step,
                priceHigh = minLow + (idx + 1) * step,
                totalVol = v
            )
        }
        val pocPrice = (bins[pocIdx].priceLow + bins[pocIdx].priceHigh) * 0.5
        return bins to pocPrice
    }

    data class AngleSnapResult(
        val barFloat: Float,
        val price: Double,
        val snapDegrees: Int
    )

    fun snapEndpointAngle45(
        geo: ChartGeometry,
        x1: Float,
        y1: Float,
        rawX2: Float,
        rawY2: Float
    ): AngleSnapResult {
        val dx = rawX2 - x1
        val dy = rawY2 - y1
        val len = hypot(dx, dy)
        if (len < 1e-3f) {
            return AngleSnapResult(
                barFloat = geo.xToBarFloat(rawX2),
                price = geo.mainYToPrice(rawY2),
                snapDegrees = 0
            )
        }
        val rawDeg = Math.toDegrees(atan2((-dy).toDouble(), dx.toDouble()))
        val snappedRaw = (rawDeg / 45.0).roundToInt() * 45
        val snappedRad = Math.toRadians(snappedRaw.toDouble())
        val snappedX = x1 + (len * cos(snappedRad)).toFloat()
        val snappedY = y1 - (len * sin(snappedRad)).toFloat()
        val normalizedDeg = when {
            snappedRaw <= -180 -> snappedRaw + 360
            snappedRaw > 180 -> snappedRaw - 360
            else -> snappedRaw
        }
        return AngleSnapResult(
            barFloat = geo.xToBarFloat(snappedX),
            price = geo.mainYToPrice(snappedY),
            snapDegrees = normalizedDeg
        )
    }

    fun formatDraftMeasurement(
        tool: DrawingToolType,
        timeMs1: Long,
        price1: Double,
        timeMs2: Long,
        price2: Double,
        price3: Double,
        candles: List<Candle>,
        timeframeMs: Long,
        minTick: Double,
        snapAngleDeg: Int? = null,
        vertexCount: Int = 0
    ): String {
        if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val (sl, tp) = computeLongShortTargets(isLong, price1, price2, price3, minTick)
            val tpPct = if (abs(price1) > 1e-12) abs(tp - price1) / price1 * 100.0 else 0.0
            val slPct = if (abs(price1) > 1e-12) abs(price1 - sl) / price1 * 100.0 else 0.0
            val side = if (isLong) "LONG" else "SHORT"
            return "$side ${formatRR(price1, sl, tp)} · TP +${"%.2f".format(Locale.US, tpPct)}% · SL -${"%.2f".format(Locale.US, slPct)}%"
        }
        if (tool.isMultiVertexPattern && vertexCount > 0) {
            val labels = vertexLabelsForTool(tool, tool.requiredPoints)
            val curLbl = labels.getOrNull((vertexCount - 1).coerceAtLeast(0)) ?: "P$vertexCount"
            return "$curLbl (${vertexCount}/${tool.requiredPoints}) · ${PineTechnicalLib.formatPrice(price2, minTick)}"
        }
        if (tool.isVariablePolyline && vertexCount > 0) {
            return "P$vertexCount · ${PineTechnicalLib.formatPrice(price2, minTick)}"
        }
        if (tool.isSinglePoint) {
            return PineTechnicalLib.formatPrice(price1, minTick)
        }
        val diff = price2 - price1
        val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
        val sign = if (diff >= 0.0) "+" else ""
        val barsDelta = if (candles.isNotEmpty()) {
            val b1 = timeToBarFloat(candles, timeMs1, timeframeMs)
            val b2 = timeToBarFloat(candles, timeMs2, timeframeMs)
            abs(b2 - b1).roundToInt()
        } else 0
        val base = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b"
        return if (snapAngleDeg != null) "$base · ${snapAngleDeg}°" else base
    }

    data class LinearRegressionResult(
        val slope: Double,
        val intercept: Double,
        val stdDev: Double,
        val startBar: Int,
        val endBar: Int
    )

    fun computeLinearRegression(candles: List<Candle>, b1: Int, b2: Int): LinearRegressionResult? {
        if (candles.size < 2) return null
        val start = min(b1, b2).coerceIn(0, candles.lastIndex)
        val end = max(b1, b2).coerceIn(0, candles.lastIndex)
        val count = end - start + 1
        if (count < 2) return null
        var sumX = 0.0
        var sumY = 0.0
        var sumXX = 0.0
        var sumXY = 0.0
        for (i in start..end) {
            val x = (i - start).toDouble()
            val y = candles[i].close
            sumX += x
            sumY += y
            sumXX += x * x
            sumXY += x * y
        }
        val n = count.toDouble()
        val denom = n * sumXX - sumX * sumX
        val slope = if (abs(denom) > 1e-12) (n * sumXY - sumX * sumY) / denom else 0.0
        val intercept = (sumY - slope * sumX) / n
        var varSum = 0.0
        for (i in start..end) {
            val pred = intercept + slope * (i - start)
            val err = candles[i].close - pred
            varSum += err * err
        }
        val std = sqrt(varSum / n).coerceAtLeast(abs(intercept) * 0.001)
        return LinearRegressionResult(slope, intercept, std, start, end)
    }

    fun computeAnchoredVwap(candles: List<Candle>, anchorBar: Int): DoubleArray {
        val out = DoubleArray(candles.size) { Double.NaN }
        if (candles.isEmpty()) return out
        val start = anchorBar.coerceIn(0, candles.lastIndex)
        var cumPv = 0.0
        var cumVol = 0.0
        for (i in start..candles.lastIndex) {
            val c = candles[i]
            val typ = (c.high + c.low + c.close) / 3.0
            val vol = if (c.volume > 0.0) c.volume else 1.0
            cumPv += typ * vol
            cumVol += vol
            out[i] = cumPv / cumVol
        }
        return out
    }

    fun computePatternVertices(
        tool: DrawingToolType,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        y3: Float
    ): List<Pair<Offset, String>> {
        val dx = x2 - x1
        val dy = y2 - y1
        return when (tool) {
            DrawingToolType.XABCD_PATTERN,
            DrawingToolType.CYPHER_PATTERN -> listOf(
                Offset(x1, y1) to "X",
                Offset(x1 + dx * 0.28f, y2) to "A",
                Offset(x1 + dx * 0.52f, y1 + dy * 0.38f) to "B",
                Offset(x1 + dx * 0.76f, y1 + dy * 0.86f) to "C",
                Offset(x2, y1 + dy * 0.22f) to "D"
            )
            DrawingToolType.ABCD_PATTERN -> listOf(
                Offset(x1, y1) to "A",
                Offset(x1 + dx * 0.36f, y2) to "B",
                Offset(x1 + dx * 0.64f, y1 + dy * 0.42f) to "C",
                Offset(x2, y1 + dy * 0.96f) to "D"
            )
            DrawingToolType.THREE_DRIVES -> listOf(
                Offset(x1, y1) to "0",
                Offset(x1 + dx * 0.20f, y1 + dy * 0.48f) to "1",
                Offset(x1 + dx * 0.36f, y1 + dy * 0.24f) to "A",
                Offset(x1 + dx * 0.58f, y1 + dy * 0.74f) to "2",
                Offset(x1 + dx * 0.74f, y1 + dy * 0.50f) to "B",
                Offset(x2, y2) to "3"
            )
            DrawingToolType.HEAD_SHOULDERS -> {
                val baseY = max(y1, y2)
                val topY = min(y1, y2)
                val h = max(20f, baseY - topY)
                listOf(
                    Offset(x1, baseY) to "B1",
                    Offset(x1 + dx * 0.18f, baseY - h * 0.58f) to "LS",
                    Offset(x1 + dx * 0.34f, baseY) to "N1",
                    Offset(x1 + dx * 0.50f, topY) to "H",
                    Offset(x1 + dx * 0.66f, baseY) to "N2",
                    Offset(x1 + dx * 0.82f, baseY - h * 0.58f) to "RS",
                    Offset(x2, baseY) to "B2"
                )
            }
            DrawingToolType.ELLIOTT_IMPULSE -> listOf(
                Offset(x1, y1) to "(0)",
                Offset(x1 + dx * 0.20f, y1 + dy * 0.42f) to "(1)",
                Offset(x1 + dx * 0.35f, y1 + dy * 0.18f) to "(2)",
                Offset(x1 + dx * 0.62f, y1 + dy * 0.82f) to "(3)",
                Offset(x1 + dx * 0.78f, y1 + dy * 0.58f) to "(4)",
                Offset(x2, y2) to "(5)"
            )
            DrawingToolType.ELLIOTT_CORRECTION -> listOf(
                Offset(x1, y1) to "(0)",
                Offset(x1 + dx * 0.35f, y1 + dy * 0.75f) to "(A)",
                Offset(x1 + dx * 0.62f, y1 + dy * 0.32f) to "(B)",
                Offset(x2, y2) to "(C)"
            )
            DrawingToolType.ELLIOTT_TRIPLE_COMBO -> listOf(
                Offset(x1, y1) to "(0)",
                Offset(x1 + dx * 0.20f, y1 + dy * 0.44f) to "(W)",
                Offset(x1 + dx * 0.36f, y1 + dy * 0.22f) to "(X)",
                Offset(x1 + dx * 0.60f, y1 + dy * 0.74f) to "(Y)",
                Offset(x1 + dx * 0.78f, y1 + dy * 0.48f) to "(XX)",
                Offset(x2, y2) to "(Z)"
            )
            DrawingToolType.TRIANGLE -> listOf(
                Offset(x1, y1) to "P1",
                Offset(x2, y2) to "P2",
                Offset((x1 + x2) * 0.5f, y3) to "P3"
            )
            else -> emptyList()
        }
    }

    fun nudgeDrawingBy(
        entity: ChartDrawingEntity,
        deltaBars: Int,
        deltaPrice: Double,
        timeframeMs: Long
    ): ChartDrawingEntity {
        val dt = deltaBars.toLong() * max(1_000L, timeframeMs)
        val tool = DrawingToolType.fromName(entity.toolType)
        val nextLabel = if (tool.isFreehand && entity.labelText.startsWith(BRUSH_PREFIX)) {
            shiftBrushPoints(entity.labelText, dt, deltaPrice)
        } else entity.labelText
        val nextPointsJson = if (entity.pointsJson.isNotBlank() && entity.pointsJson != "[]") {
            DrawingJsonCodec.shiftPointsJson(entity.pointsJson, dt, deltaPrice)
        } else entity.pointsJson
        return entity.copy(
            timeMs1 = entity.timeMs1 + dt,
            price1 = entity.price1 + deltaPrice,
            timeMs2 = entity.timeMs2 + dt,
            price2 = entity.price2 + deltaPrice,
            price3 = if (entity.price3 != 0.0) entity.price3 + deltaPrice else 0.0,
            timeMs3 = if (entity.timeMs3 > 0L) entity.timeMs3 + dt else 0L,
            labelText = nextLabel,
            pointsJson = nextPointsJson
        )
    }

    fun timeToBarFloat(candles: List<Candle>, timeMs: Long, timeframeMs: Long): Float {
        if (candles.isEmpty()) return 0f
        val tf = max(1_000L, timeframeMs).toDouble()
        val firstTs = candles.first().openTimeMs
        if (timeMs <= firstTs) {
            return -((firstTs - timeMs) / tf).toFloat()
        }
        val lastIdx = candles.lastIndex
        val lastTs = candles[lastIdx].openTimeMs
        if (timeMs >= lastTs) {
            return lastIdx.toFloat() + ((timeMs - lastTs) / tf).toFloat()
        }
        var lo = 0
        var hi = lastIdx
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val mts = candles[mid].openTimeMs
            if (mts == timeMs) return mid.toFloat()
            if (mts < timeMs) lo = mid + 1 else hi = mid - 1
        }
        val right = lo.coerceIn(1, lastIdx)
        val left = (right - 1).coerceAtLeast(0)
        val t0 = candles[left].openTimeMs
        val t1 = candles[right].openTimeMs
        val span = max(1L, t1 - t0).toDouble()
        val frac = (timeMs - t0) / span
        return (left + frac).toFloat()
    }

    fun barFloatToTime(candles: List<Candle>, barFloat: Float, timeframeMs: Long): Long {
        if (candles.isEmpty()) return System.currentTimeMillis()
        val tf = max(1_000L, timeframeMs)
        val n = candles.size
        if (barFloat <= 0f) {
            return candles.first().openTimeMs + (barFloat * tf).toLong()
        }
        if (barFloat >= (n - 1).toFloat()) {
            return candles.last().openTimeMs + ((barFloat - (n - 1)) * tf).toLong()
        }
        val left = barFloat.toInt().coerceIn(0, n - 2)
        val frac = (barFloat - left).coerceIn(0f, 1f)
        val t0 = candles[left].openTimeMs
        val t1 = candles[left + 1].openTimeMs
        return t0 + ((t1 - t0) * frac).toLong()
    }

    fun snapPriceToNearestOhlcWithTag(candles: List<Candle>, barIdx: Int, rawPrice: Double): Pair<Double, String> {
        if (barIdx !in candles.indices) return rawPrice to ""
        val c = candles[barIdx]
        var best = c.open
        var tag = "O"
        var minDist = abs(c.open - rawPrice)
        val dh = abs(c.high - rawPrice)
        if (dh < minDist) { minDist = dh; best = c.high; tag = "H" }
        val dl = abs(c.low - rawPrice)
        if (dl < minDist) { minDist = dl; best = c.low; tag = "L" }
        val dc = abs(c.close - rawPrice)
        if (dc < minDist) { best = c.close; tag = "C" }
        return best to tag
    }

    fun snapPriceToNearestOhlc(candles: List<Candle>, barIdx: Int, rawPrice: Double): Double =
        snapPriceToNearestOhlcWithTag(candles, barIdx, rawPrice).first

    fun snapPriceWithMagnetMode(
        candles: List<Candle>,
        barIdx: Int,
        rawPrice: Double,
        touchYPx: Float,
        geo: ChartGeometry,
        magnetMode: MagnetMode,
        weakThresholdPx: Float = 26f
    ): Pair<Double, String> {
        if (magnetMode == MagnetMode.OFF || barIdx !in candles.indices) return rawPrice to ""
        val (bestPrice, tag) = snapPriceToNearestOhlcWithTag(candles, barIdx, rawPrice)
        if (magnetMode == MagnetMode.STRONG) return bestPrice to tag
        val bestY = geo.priceToMainY(bestPrice)
        return if (abs(bestY - touchYPx) <= weakThresholdPx) {
            bestPrice to tag
        } else {
            rawPrice to ""
        }
    }

    data class HitResult(
        val drawingId: String,
        val anchorIndex: Int // 0 = whole drawing, 1..N = vertex/anchor handle
    )

    fun evaluateDrawingLinePriceAtTime(
        tool: DrawingToolType,
        timeMs1: Long,
        price1: Double,
        timeMs2: Long,
        price2: Double,
        queryTimeMs: Long
    ): Double? {
        if (!price1.isFinite()) return null
        return when (tool) {
            DrawingToolType.HORIZONTAL_LINE -> price1
            DrawingToolType.HORIZONTAL_RAY -> if (queryTimeMs >= timeMs1) price1 else null
            DrawingToolType.RAY -> {
                if (!price2.isFinite()) return null
                val dt = timeMs2 - timeMs1
                if (dt == 0L) {
                    if (queryTimeMs == timeMs1) price1 else null
                } else {
                    val forward = if (dt > 0L) queryTimeMs >= timeMs1 else queryTimeMs <= timeMs1
                    if (!forward) null
                    else price1 + (price2 - price1) * ((queryTimeMs - timeMs1).toDouble() / dt.toDouble())
                }
            }
            DrawingToolType.EXTENDED_LINE -> {
                if (!price2.isFinite()) return null
                val dt = timeMs2 - timeMs1
                if (dt == 0L) price1
                else price1 + (price2 - price1) * ((queryTimeMs - timeMs1).toDouble() / dt.toDouble())
            }
            DrawingToolType.TREND_LINE,
            DrawingToolType.TREND_ANGLE,
            DrawingToolType.INFO_LINE,
            DrawingToolType.ARROW_LINE,
            DrawingToolType.PARALLEL_CHANNEL,
            DrawingToolType.FIB_CHANNEL,
            DrawingToolType.DISJOINT_CHANNEL,
            DrawingToolType.FLAT_TOP_BOTTOM_CHANNEL,
            DrawingToolType.REGRESSION_CHANNEL -> {
                if (!price2.isFinite()) return null
                val minT = min(timeMs1, timeMs2)
                val maxT = max(timeMs1, timeMs2)
                if (queryTimeMs < minT || queryTimeMs > maxT) return null
                val dt = timeMs2 - timeMs1
                if (dt == 0L) price1
                else price1 + (price2 - price1) * ((queryTimeMs - timeMs1).toDouble() / dt.toDouble())
            }
            else -> null
        }
    }

    private data class PaneHitMapping(
        val top: Float,
        val bottom: Float,
        val priceToY: (Double) -> Float
    )

    private fun resolvePaneHitMapping(
        drawing: ChartDrawingEntity,
        geo: ChartGeometry,
        subpaneSlots: List<SubpaneSlotGeometry>
    ): PaneHitMapping? {
        if (DrawingStyleConfig.fromJson(drawing.styleConfigJson).isHidden) return null
        return if (drawing.paneId == "main") {
            PaneHitMapping(geo.mainTop, geo.mainBottom) { p -> geo.priceToMainY(p) }
        } else {
            val slot = subpaneSlots.firstOrNull { it.scriptId == drawing.paneId } ?: return null
            PaneHitMapping(slot.top, slot.bottom) { p -> slot.valueToY(p) }
        }
    }

    fun hitTestDrawings(
        drawings: List<ChartDrawingEntity>,
        touch: Offset,
        candles: List<Candle>,
        geo: ChartGeometry,
        timeframeMs: Long,
        minTick: Double = 0.01,
        tolerancePx: Float = 44f,
        handleTolerancePx: Float = max(tolerancePx, 52f),
        subpaneSlots: List<SubpaneSlotGeometry> = emptyList()
    ): HitResult? {
        if (candles.isEmpty()) return null

        // Pass 1: Prioritize anchor handles across all drawings (topmost first)
        for (i in drawings.lastIndex downTo 0) {
            val d = drawings[i]
            val tool = DrawingToolType.fromName(d.toolType)
            if (tool == DrawingToolType.NONE || tool.isFreehand) continue
            val pane = resolvePaneHitMapping(d, geo, subpaneSlots) ?: continue
            if (touch.y !in (pane.top - handleTolerancePx)..(pane.bottom + handleTolerancePx)) continue
            val priceToY = pane.priceToY

            if (tool.isMultiVertexPattern || tool.isVariablePolyline) {
                val verts = resolveStoredVertices(d)
                if (verts.isNotEmpty()) {
                    verts.forEachIndexed { idx, (vt, vp) ->
                        val vx = geo.barToX(timeToBarFloat(candles, vt, timeframeMs))
                        val vy = priceToY(vp)
                        if (hypot(touch.x - vx, touch.y - vy) <= handleTolerancePx) {
                            return HitResult(d.id, idx + 1)
                        }
                    }
                    continue
                }
            }

            val x1 = geo.barToX(timeToBarFloat(candles, d.timeMs1, timeframeMs))
            val y1 = priceToY(d.price1)
            val x2 = geo.barToX(timeToBarFloat(candles, d.timeMs2, timeframeMs))
            val y2 = priceToY(d.price2)

            if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
                val isLong = tool == DrawingToolType.LONG_POSITION
                val (slPrice, tpPrice) = computeLongShortTargets(isLong, d.price1, d.price2, d.price3, minTick)
                val ySl = priceToY(slPrice)
                val yTp = priceToY(tpPrice)
                val left = min(x1, x2)
                val right = max(x1, x2).coerceAtLeast(left + 90f)
                val handleX2 = if (x2 >= x1) right else left
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - handleX2, touch.y - yTp) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - handleX2, touch.y - ySl) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool.supportsOffsetParallelChannel) {
                val deltaPrice = computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                val y1b = priceToY(d.price1 + deltaPrice)
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - x1, touch.y - y1b) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool.isPitchforkTool) {
                val useFreeTime3 = d.timeMs3 > 0L && d.price3 != 0.0
                val p3Actual = if (useFreeTime3) d.price3 else d.price1 + computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else x2
                val y3 = priceToY(p3Actual)
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - x3, touch.y - y3) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool.supportsFreeTimeThirdAnchor) {
                val p3Actual = if (d.price3 != 0.0) d.price3 else (d.price1 + d.price2) * 0.5
                val y3 = priceToY(p3Actual)
                val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else (x1 + x2) * 0.5f
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - x3, touch.y - y3) <= handleTolerancePx) return HitResult(d.id, 3)
            } else {
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (!tool.isSinglePoint && hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) {
                    return HitResult(d.id, 2)
                }
            }
        }

        // Pass 2: Body / line proximity
        for (i in drawings.lastIndex downTo 0) {
            val d = drawings[i]
            val tool = DrawingToolType.fromName(d.toolType)
            val pane = resolvePaneHitMapping(d, geo, subpaneSlots) ?: continue
            if (touch.y !in (pane.top - tolerancePx)..(pane.bottom + tolerancePx)) continue
            val priceToY = pane.priceToY

            val b1 = timeToBarFloat(candles, d.timeMs1, timeframeMs)
            val b2 = timeToBarFloat(candles, d.timeMs2, timeframeMs)
            val x1 = geo.barToX(b1)
            val y1 = priceToY(d.price1)
            val x2 = geo.barToX(b2)
            val y2 = priceToY(d.price2)

            if (tool.isMultiVertexPattern || tool.isVariablePolyline) {
                val verts = resolveStoredVertices(d)
                if (verts.size >= 2) {
                    var hitSeg = false
                    var prev: Offset? = null
                    val ptsPx = ArrayList<Offset>(verts.size)
                    for ((vt, vp) in verts) {
                        val cur = Offset(geo.barToX(timeToBarFloat(candles, vt, timeframeMs)), priceToY(vp))
                        ptsPx.add(cur)
                        if (prev != null && pointToSegmentDist(touch, prev, cur) <= tolerancePx) {
                            hitSeg = true
                            break
                        }
                        prev = cur
                    }
                    if (!hitSeg && tool == DrawingToolType.HEAD_SHOULDERS && ptsPx.size >= 5) {
                        val styleCfg = DrawingStyleConfig.fromJson(d.styleConfigJson)
                        if (pointToExtendableSegmentDist(touch, ptsPx[2], ptsPx[4], styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx) {
                            hitSeg = true
                        }
                    }
                    if (hitSeg) return HitResult(d.id, 0)
                    continue
                }
            }

            val styleCfg = DrawingStyleConfig.fromJson(d.styleConfigJson)
            val hit = when {
                tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION -> {
                    val isLong = tool == DrawingToolType.LONG_POSITION
                    val (slPrice, tpPrice) = computeLongShortTargets(isLong, d.price1, d.price2, d.price3, minTick)
                    val ySl = priceToY(slPrice)
                    val yTp = priceToY(tpPrice)
                    val left = min(x1, x2)
                    val right = max(x1, x2).coerceAtLeast(left + 90f)
                    val top = minOf(y1, ySl, yTp) - 14f
                    val bot = maxOf(y1, ySl, yTp) + 14f
                    touch.x in (left - 14f)..(right + 14f) && touch.y in top..bot
                }
                tool.supportsOffsetParallelChannel -> {
                    val deltaPrice = computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                    val y1b = priceToY(d.price1 + deltaPrice)
                    val y2b = if (tool == DrawingToolType.FLAT_TOP_BOTTOM_CHANNEL) y1b else priceToY(d.price2 + deltaPrice)
                    val hitMain = pointToExtendableSegmentDist(touch, Offset(x1, y1), Offset(x2, y2), styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx
                    val hitPar = pointToExtendableSegmentDist(touch, Offset(x1, y1b), Offset(x2, y2b), styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx
                    val inside = touch.x in (min(x1, x2) - 12f)..(max(x1, x2) + 12f) &&
                        touch.y in (minOf(y1, y2, y1b, y2b) - 12f)..(maxOf(y1, y2, y1b, y2b) + 12f)
                    hitMain || hitPar || inside
                }
                tool == DrawingToolType.DISJOINT_CHANNEL -> {
                    val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else x1
                    val p3Actual = if (d.price3 != 0.0) d.price3 else d.price1 + computeChannelDeltaPrice(d.price1, d.price2, 0.0)
                    val y3 = priceToY(p3Actual)
                    val mirroredY2 = y3 - (y2 - y1)
                    val hit1 = pointToExtendableSegmentDist(touch, Offset(x1, y1), Offset(x2, y2), styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx
                    val hit2 = pointToExtendableSegmentDist(touch, Offset(x3, y3), Offset(x2, mirroredY2), styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx
                    val inside = touch.x in (minOf(x1, x2, x3) - 14f)..(maxOf(x1, x2, x3) + 14f) &&
                        touch.y in (minOf(y1, y2, y3, mirroredY2) - 14f)..(maxOf(y1, y2, y3, mirroredY2) + 14f)
                    hit1 || hit2 || inside
                }
                tool.isPitchforkTool -> {
                    val useFreeTime3 = d.timeMs3 > 0L && d.price3 != 0.0
                    val p3Actual = if (useFreeTime3) d.price3 else d.price1 + computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                    val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else x2
                    val y3 = priceToY(p3Actual)
                    val (origin, mid) = computePitchforkBasePoints(tool, x1, y1, x2, y2, x3, y3)
                    val hitBase = pointToSegmentDist(touch, Offset(x2, y2), Offset(x3, y3)) <= tolerancePx
                    val hitMed = pointToExtendableSegmentDist(touch, origin, mid, extendLeft = false, extendRight = true) <= tolerancePx
                    val inside = touch.x in (minOf(x1, x2, x3) - 14f)..(maxOf(x1, x2, x3) + 28f) &&
                        touch.y in (minOf(y1, y2, y3) - 14f)..(maxOf(y1, y2, y3) + 14f)
                    hitBase || hitMed || inside
                }
                tool == DrawingToolType.HORIZONTAL_LINE ->
                    touch.y in pane.top..pane.bottom && abs(touch.y - y1) <= tolerancePx
                tool == DrawingToolType.HORIZONTAL_RAY ->
                    touch.y in pane.top..pane.bottom &&
                        (styleCfg.extendLeft || touch.x >= x1 - tolerancePx) &&
                        abs(touch.y - y1) <= tolerancePx
                tool == DrawingToolType.VERTICAL_LINE ->
                    touch.y in pane.top..pane.bottom && abs(touch.x - x1) <= tolerancePx
                tool == DrawingToolType.ANCHORED_VWAP -> {
                    if (d.paneId != "main") false
                    else {
                        val vwap = computeAnchoredVwap(candles, b1.roundToInt().coerceIn(0, candles.lastIndex))
                        val barT = geo.xToBarIndex(touch.x)
                        if (barT in vwap.indices && vwap[barT].isFinite()) {
                            abs(touch.y - priceToY(vwap[barT])) <= tolerancePx
                        } else abs(touch.x - x1) <= tolerancePx
                    }
                }
                tool == DrawingToolType.CROSS_LINE ->
                    touch.y in pane.top..pane.bottom && (abs(touch.x - x1) <= tolerancePx || abs(touch.y - y1) <= tolerancePx)
                tool == DrawingToolType.PRICE_LABEL ||
                    tool == DrawingToolType.FLAG_MARK ||
                    tool == DrawingToolType.ARROW_UP ||
                    tool == DrawingToolType.ARROW_DOWN ->
                    touch.x in (x1 - 36f)..(x1 + 150f) && abs(touch.y - y1) <= 38f
                tool == DrawingToolType.TEXT_NOTE ||
                    tool == DrawingToolType.ANCHORED_TEXT ||
                    tool == DrawingToolType.STICKER_BULL ||
                    tool == DrawingToolType.STICKER_BEAR ||
                    tool == DrawingToolType.STICKER_ALERT ||
                    tool == DrawingToolType.STICKER_TARGET -> abs(touch.x - x1) <= 95f && abs(touch.y - y1) <= 38f
                tool == DrawingToolType.TREND_LINE ->
                    pointToExtendableSegmentDist(touch, Offset(x1, y1), Offset(x2, y2), styleCfg.extendLeft, styleCfg.extendRight) <= tolerancePx
                tool == DrawingToolType.INFO_LINE ||
                    tool == DrawingToolType.TREND_ANGLE ||
                    tool == DrawingToolType.ARROW_LINE ||
                    tool == DrawingToolType.FORECAST ||
                    tool == DrawingToolType.PRICE_NOTE -> pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                tool == DrawingToolType.RAY ->
                    pointToExtendableSegmentDist(touch, Offset(x1, y1), Offset(x2, y2), styleCfg.extendLeft, extendRight = true) <= tolerancePx
                tool == DrawingToolType.EXTENDED_LINE ->
                    pointToExtendableSegmentDist(touch, Offset(x1, y1), Offset(x2, y2), extendLeft = true, extendRight = true) <= tolerancePx
                tool == DrawingToolType.FIB_CIRCLES -> {
                    val radiusBase = hypot(x2 - x1, y2 - y1).coerceAtLeast(18f)
                    val dCenter = hypot(touch.x - x1, touch.y - y1)
                    val hitDiag = pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                    val hitRing = fibCircleRatios.any { r ->
                        val rad = (radiusBase * r.toFloat()).coerceIn(6f, 2400f)
                        abs(dCenter - rad) <= tolerancePx
                    }
                    hitDiag || dCenter <= tolerancePx || hitRing
                }
                tool == DrawingToolType.FIB_ARCS -> {
                    val radiusBase = hypot(x2 - x1, y2 - y1).coerceAtLeast(24f)
                    val dCenter = hypot(touch.x - x2, touch.y - y2)
                    val hitDiag = pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                    val halfSideOk = if (y1 >= y2) touch.y <= y2 + tolerancePx else touch.y >= y2 - tolerancePx
                    val hitArc = halfSideOk && listOf(0.382, 0.5, 0.618, 1.0).any { r ->
                        val rad = (radiusBase * r.toFloat()).coerceIn(10f, 2400f)
                        abs(dCenter - rad) <= tolerancePx
                    }
                    hitDiag || hitArc
                }
                tool == DrawingToolType.ARC || tool == DrawingToolType.CURVE -> {
                    val ctrl = if (tool == DrawingToolType.ARC) {
                        Offset((x1 + x2) * 0.5f, min(y1, y2) - max(32f, abs(x2 - x1) * 0.38f))
                    } else {
                        Offset(x1 + (x2 - x1) * 0.35f, y2 - (y2 - y1) * 0.15f)
                    }
                    pointToQuadBezierDist(touch, Offset(x1, y1), ctrl, Offset(x2, y2)) <= tolerancePx
                }
                tool == DrawingToolType.FIB_EXTENSION -> {
                    val p3Actual = if (d.price3 != 0.0) d.price3 else (d.price1 + d.price2) * 0.5
                    val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else (x1 + x2) * 0.5f
                    val levels = computeFibExtensionLevels(
                        p1 = d.price1,
                        p2 = d.price2,
                        p3 = p3Actual,
                        customRatios = styleCfg.effectiveFibLevels(isExtension = true)
                    )
                    val topP = levels.maxOf { it.second }
                    val botP = levels.minOf { it.second }
                    val left = minOf(x1, x2, x3) - 14f
                    val right = maxOf(x1, x2, x3) + 50f
                    val top = minOf(y1, y2, priceToY(topP)) - 14f
                    val bot = maxOf(y1, y2, priceToY(botP)) + 14f
                    touch.x in left..right && touch.y in top..bot
                }
                tool.isFreehand -> {
                    val pts = resolveFreehandPoints(d)
                    if (pts.isEmpty()) {
                        pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                    } else {
                        var hitSeg = false
                        var prev: Offset? = null
                        for ((t, p) in pts) {
                            val cur = Offset(geo.barToX(timeToBarFloat(candles, t, timeframeMs)), priceToY(p))
                            if (prev != null && pointToSegmentDist(touch, prev, cur) <= tolerancePx) {
                                hitSeg = true
                                break
                            }
                            prev = cur
                        }
                        hitSeg
                    }
                }
                tool == DrawingToolType.NONE -> false
                else -> {
                    val extraX = if (tool.supportsFreeTimeThirdAnchor && d.timeMs3 > 0L) {
                        geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs))
                    } else x1
                    val extraY = if (tool.supportsFreeTimeThirdAnchor && d.price3 != 0.0) priceToY(d.price3) else y1
                    val left = minOf(x1, x2, extraX) - 18f
                    val right = maxOf(x1, x2, extraX) + 32f
                    val top = minOf(y1, y2, extraY) - 18f
                    val bot = maxOf(y1, y2, extraY) + 18f
                    touch.x in left..right && touch.y in top..bot
                }
            }
            if (hit) return HitResult(d.id, 0)
        }
        return null
    }

    private fun pointToExtendableSegmentDist(
        p: Offset,
        a: Offset,
        b: Offset,
        extendLeft: Boolean,
        extendRight: Boolean
    ): Float {
        if (!extendLeft && !extendRight) return pointToSegmentDist(p, a, b)
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy)
        if (len < 1f) return hypot(p.x - a.x, p.y - a.y)
        val scale = 3000f / len
        val start = if (extendLeft) Offset(a.x - dx * scale, a.y - dy * scale) else a
        val end = if (extendRight) Offset(b.x + dx * scale, b.y + dy * scale) else b
        return pointToSegmentDist(p, start, end)
    }

    private fun pointToQuadBezierDist(p: Offset, p0: Offset, p1: Offset, p2: Offset): Float {
        val steps = 12
        var minDist = Float.MAX_VALUE
        var prev = p0
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val u = 1f - t
            val cur = Offset(
                u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
                u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
            )
            minDist = min(minDist, pointToSegmentDist(p, prev, cur))
            prev = cur
        }
        return minDist
    }

    private fun pointToSegmentDist(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-3f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val px = a.x + t * dx
        val py = a.y + t * dy
        return hypot(p.x - px, p.y - py)
    }

    fun formatRR(entry: Double, sl: Double, tp: Double): String {
        val risk = abs(entry - sl)
        if (risk <= 1e-12) return "1:0.0"
        val reward = abs(tp - entry)
        return "1:${((reward / risk) * 10.0).roundToInt() / 10.0}"
    }

    fun computePositionRiskMetrics(
        isLong: Boolean,
        entry: Double,
        price2: Double,
        price3: Double,
        minTick: Double,
        accountSize: Double,
        riskPercent: Double
    ): PositionRiskMetrics {
        val (slPrice, tpPrice) = computeLongShortTargets(isLong, entry, price2, price3, minTick)
        val safeAcct = accountSize.takeIf { it.isFinite() && it > 0.0 } ?: 10_000.0
        val safeRiskPct = riskPercent.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.01, 100.0) ?: 1.0
        val riskUsd = safeAcct * (safeRiskPct / 100.0)
        val stopDist = abs(entry - slPrice)
        val tpDist = abs(tpPrice - entry)
        val qty = if (stopDist > 1e-12) riskUsd / stopDist else 0.0
        val rewardUsd = qty * tpDist
        val rrRatio = if (stopDist > 1e-12) tpDist / stopDist else 0.0
        val tpPct = if (abs(entry) > 1e-12) tpDist / abs(entry) * 100.0 else 0.0
        val slPct = if (abs(entry) > 1e-12) stopDist / abs(entry) * 100.0 else 0.0
        return PositionRiskMetrics(
            qty = qty,
            riskUsd = riskUsd,
            rewardUsd = rewardUsd,
            rrRatio = rrRatio,
            tpPct = tpPct,
            slPct = slPct
        )
    }

    fun evaluatePositionOutcome(
        isLong: Boolean,
        entryTimeMs: Long,
        endTimeMs: Long,
        slPrice: Double,
        tpPrice: Double,
        candles: List<Candle>
    ): PositionOutcome {
        if (candles.isEmpty()) return PositionOutcome.OPEN
        val startMs = min(entryTimeMs, endTimeMs)
        val maxEndMs = max(entryTimeMs, endTimeMs)
        val scanLimitMs = if (maxEndMs > startMs) maxEndMs else Long.MAX_VALUE
        for (c in candles) {
            if (c.openTimeMs <= startMs) continue
            if (c.openTimeMs > scanLimitMs) break
            if (isLong) {
                if (c.low <= slPrice) return PositionOutcome.SL_HIT
                if (c.high >= tpPrice) return PositionOutcome.TP_HIT
            } else {
                if (c.high >= slPrice) return PositionOutcome.SL_HIT
                if (c.low <= tpPrice) return PositionOutcome.TP_HIT
            }
        }
        return PositionOutcome.OPEN
    }

    fun formatCompactQty(qty: Double): String {
        if (!qty.isFinite() || qty <= 0.0) return "0"
        return when {
            qty >= 1000.0 -> String.format(Locale.US, "%.0f", qty)
            qty >= 10.0 -> String.format(Locale.US, "%.2f", qty)
            qty >= 0.1 -> String.format(Locale.US, "%.3f", qty)
            else -> String.format(Locale.US, "%.4f", qty)
        }
    }

    fun toggleTimeframeScope(currentJson: String, activeTimeframe: Timeframe): String {
        val current = DrawingJsonCodec.decodeTimeframeVisibility(currentJson)
        if (current.isNotEmpty()) return "[]"
        val code = when {
            activeTimeframe.minutes <= 15 -> "LE_15M"
            activeTimeframe.minutes <= 60 -> "LE_1H"
            activeTimeframe.minutes >= 240 -> "GE_4H"
            else -> "GE_1H"
        }
        return DrawingJsonCodec.encodeTimeframeVisibility(listOf(code))
    }

    fun supportsExtendRightQuickToggle(tool: DrawingToolType): Boolean =
        tool == DrawingToolType.TREND_LINE ||
            tool == DrawingToolType.RAY ||
            tool == DrawingToolType.EXTENDED_LINE ||
            tool == DrawingToolType.INFO_LINE ||
            tool == DrawingToolType.TREND_ANGLE ||
            tool == DrawingToolType.ARROW_LINE ||
            tool == DrawingToolType.HORIZONTAL_RAY ||
            tool.isChannelTool ||
            tool == DrawingToolType.FIB_RETRACEMENT ||
            tool == DrawingToolType.FIB_EXTENSION ||
            tool == DrawingToolType.HEAD_SHOULDERS
}
