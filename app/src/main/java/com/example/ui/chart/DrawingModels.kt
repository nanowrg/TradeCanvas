package com.example.ui.chart

import androidx.compose.ui.geometry.Offset
import com.example.data.local.ChartDrawingEntity
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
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

enum class DrawingToolType(val isSinglePoint: Boolean) {
    NONE(true),
    // Lines & Rays
    HORIZONTAL_LINE(true),
    HORIZONTAL_RAY(true),
    VERTICAL_LINE(true),
    CROSS_LINE(true),
    TREND_LINE(false),
    RAY(false),
    EXTENDED_LINE(false),
    INFO_LINE(false),
    TREND_ANGLE(false),
    ARROW_LINE(false),
    // Channels, Pitchfork, Fib & Gann
    PARALLEL_CHANNEL(false),
    REGRESSION_CHANNEL(false),
    PITCHFORK(false),
    FIB_RETRACEMENT(false),
    FIB_EXTENSION(false),
    FIB_CHANNEL(false),
    GANN_BOX(false),
    // Patterns & Elliott Waves
    XABCD_PATTERN(false),
    HEAD_SHOULDERS(false),
    ELLIOTT_IMPULSE(false),
    ELLIOTT_CORRECTION(false),
    // Shapes, Brushes & Annotations
    RECTANGLE(false),
    TRIANGLE(false),
    ELLIPSE(false),
    ARC(false),
    CURVE(false),
    BRUSH(false),
    HIGHLIGHTER(false),
    TEXT_NOTE(true),
    PRICE_LABEL(true),
    CALLOUT(false),
    ANCHORED_VWAP(true),
    // Positions, Forecast & Measurement
    LONG_POSITION(true),
    SHORT_POSITION(true),
    PRICE_RANGE(false),
    DATE_RANGE(false),
    DATE_PRICE_RANGE(false),
    FORECAST(false),
    BARS_PATTERN(false);

    val isFreehand: Boolean
        get() = this == BRUSH || this == HIGHLIGHTER

    val usesDefaultLongShortPlacement: Boolean
        get() = this == LONG_POSITION || this == SHORT_POSITION

    val supportsThirdHandle: Boolean
        get() = this == LONG_POSITION ||
            this == SHORT_POSITION ||
            this == PARALLEL_CHANNEL ||
            this == FIB_EXTENSION ||
            this == FIB_CHANNEL ||
            this == PITCHFORK ||
            this == TRIANGLE

    val usesDirectThreePointFlow: Boolean
        get() = this == PARALLEL_CHANNEL ||
            this == FIB_CHANNEL ||
            this == PITCHFORK ||
            this == FIB_EXTENSION ||
            this == TRIANGLE

    val supportsFreeTimeThirdAnchor: Boolean
        get() = this == PITCHFORK ||
            this == FIB_EXTENSION ||
            this == TRIANGLE

    val supportsAngleSnap: Boolean
        get() = this == TREND_LINE ||
            this == RAY ||
            this == EXTENDED_LINE ||
            this == INFO_LINE ||
            this == TREND_ANGLE ||
            this == ARROW_LINE ||
            this == PARALLEL_CHANNEL ||
            this == FIB_CHANNEL ||
            this == FORECAST

    companion object {
        fun fromName(raw: String): DrawingToolType =
            entries.firstOrNull { it.name == raw } ?: NONE

        val allDrawableTools: List<DrawingToolType> =
            entries.filter { it != NONE }

        val lineTools: List<DrawingToolType> = listOf(
            HORIZONTAL_LINE, HORIZONTAL_RAY, VERTICAL_LINE, CROSS_LINE,
            TREND_LINE, RAY, EXTENDED_LINE, INFO_LINE, TREND_ANGLE, ARROW_LINE
        )

        val fibAndChannelTools: List<DrawingToolType> = listOf(
            PARALLEL_CHANNEL, REGRESSION_CHANNEL, PITCHFORK,
            FIB_RETRACEMENT, FIB_EXTENSION, FIB_CHANNEL, GANN_BOX
        )

        val patternAndWaveTools: List<DrawingToolType> = listOf(
            XABCD_PATTERN, HEAD_SHOULDERS, ELLIOTT_IMPULSE, ELLIOTT_CORRECTION
        )

        val shapeAndTextTools: List<DrawingToolType> = listOf(
            RECTANGLE, TRIANGLE, ELLIPSE, ARC, CURVE,
            BRUSH, HIGHLIGHTER, TEXT_NOTE, PRICE_LABEL, CALLOUT, ANCHORED_VWAP
        )

        val measureAndPositionTools: List<DrawingToolType> = listOf(
            LONG_POSITION, SHORT_POSITION, PRICE_RANGE, DATE_RANGE,
            DATE_PRICE_RANGE, FORECAST, BARS_PATTERN
        )
    }
}

enum class DrawingLineStyle {
    SOLID,
    DASHED,
    DOTTED;

    companion object {
        fun fromName(raw: String): DrawingLineStyle =
            entries.firstOrNull { it.name == raw } ?: SOLID
    }
}

data class DrawingAnchorDragState(
    val toolType: DrawingToolType,
    val timeMs1: Long,
    val price1: Double,
    val timeMs2: Long,
    val price2: Double,
    val price3: Double = 0.0,
    val strokePoints: List<Pair<Long, Double>> = emptyList(),
    val timeMs3: Long = 0L
)

data class ChartAppearanceConfig(
    val showGrid: Boolean = true,
    val showVolume: Boolean = true,
    val showCountdown: Boolean = true,
    val showLegendHud: Boolean = true,
    val crosshairMagnet: Boolean = true,
    val showWatermark: Boolean = true,
    val bullColorHex: Long = 0xFF00E676L,
    val bearColorHex: Long = 0xFFFF3B69L,
    val bgColorHex: Long = 0xFF131722L,
    val surfaceColorHex: Long = 0xFF1E222DL,
    val gridColorHex: Long = 0xFF1B202EL,
    val borderColorHex: Long = 0xFF333A4DL,
    val accentColorHex: Long = 0xFFCCFF00L,
    val textPrimaryHex: Long = 0xFFE8ECF4L,
    val textSecondaryHex: Long = 0xFF9BA4B8L
)

object DrawingColors {
    val palette: List<Long> = listOf(
        0xFFCCFF00L, // Neon Lime
        0xFF2962FFL, // Electric Blue
        0xFF00E676L, // Bull Green
        0xFFFF3B69L, // Bear Red
        0xFFFF9800L, // Warn Orange
        0xFFFACC15L, // Gold Yellow
        0xFFA855F7L, // Cyber Violet
        0xFFE8ECF4L  // Crisp White
    )
}

object DrawingMath {

    private const val BRUSH_PREFIX = "BRUSH:"

    val fibRatios: List<Double> = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0)
    val fibExtRatios: List<Double> = listOf(0.0, 0.382, 0.618, 1.0, 1.272, 1.618, 2.618)

    fun extractDisplayLabel(raw: String): String =
        if (raw.startsWith(BRUSH_PREFIX)) "" else raw

    fun computeFibLevels(p1: Double, p2: Double): List<Pair<Double, Double>> {
        val diff = p2 - p1
        return fibRatios.map { r -> r to (p2 - diff * r) }
    }

    fun computeFibExtensionLevels(p1: Double, p2: Double, p3: Double): List<Pair<Double, Double>> {
        val origin = if (p3 != 0.0) p3 else (p1 + p2) * 0.5
        val impulse = p2 - p1
        return fibExtRatios.map { r -> r to (origin + impulse * r) }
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

    fun shiftBrushPoints(raw: String, deltaTimeMs: Long, deltaPrice: Double): String {
        val pts = decodeBrushPoints(raw)
        if (pts.isEmpty()) return raw
        return encodeBrushPoints(pts.map { (t, p) -> (t + deltaTimeMs) to (p + deltaPrice) })
    }

    /**
     * Computes an intuitive 1:2 R:R default Long/Short position centered on [entryPrice],
     * scaled to visible ATR around [barIdx] so 1-tap or crosshair placement produces an immediately usable box.
     */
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

    /**
     * Returns `(slPrice, tpPrice)` for LONG_POSITION / SHORT_POSITION.
     */
    fun computeLongShortTargets(
        isLong: Boolean,
        entry: Double,
        price2: Double,
        price3: Double,
        minTick: Double
    ): Pair<Double, Double> {
        val tick = max(1e-8, minTick)
        if (price3 != 0.0) {
            return price3 to price2
        }
        return if (isLong) {
            if (price2 >= entry) {
                val tp = max(entry + tick * 2.0, price2)
                val risk = (tp - entry) / 2.0
                (entry - risk) to tp
            } else {
                val sl = price2
                val risk = entry - sl
                sl to (entry + risk * 2.0)
            }
        } else {
            if (price2 <= entry) {
                val tp = min(entry - tick * 2.0, price2)
                val risk = (entry - tp) / 2.0
                (entry + risk) to tp
            } else {
                val sl = price2
                val risk = sl - entry
                sl to (entry - risk * 2.0)
            }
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
        snapAngleDeg: Int? = null
    ): String {
        if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val (sl, tp) = computeLongShortTargets(isLong, price1, price2, price3, minTick)
            val tpPct = if (abs(price1) > 1e-12) abs(tp - price1) / price1 * 100.0 else 0.0
            val slPct = if (abs(price1) > 1e-12) abs(price1 - sl) / price1 * 100.0 else 0.0
            val side = if (isLong) "LONG" else "SHORT"
            return "$side ${formatRR(price1, sl, tp)} · TP +${"%.2f".format(Locale.US, tpPct)}% · SL -${"%.2f".format(Locale.US, slPct)}%"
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
            DrawingToolType.XABCD_PATTERN -> listOf(
                Offset(x1, y1) to "X",
                Offset(x1 + dx * 0.28f, y2) to "A",
                Offset(x1 + dx * 0.52f, y1 + dy * 0.38f) to "B",
                Offset(x1 + dx * 0.76f, y1 + dy * 0.86f) to "C",
                Offset(x2, y1 + dy * 0.22f) to "D"
            )
            DrawingToolType.HEAD_SHOULDERS -> {
                val baseY = max(y1, y2)
                val topY = min(y1, y2)
                val h = max(20f, baseY - topY)
                listOf(
                    Offset(x1, baseY) to "",
                    Offset(x1 + dx * 0.18f, baseY - h * 0.58f) to "LS",
                    Offset(x1 + dx * 0.34f, baseY) to "N1",
                    Offset(x1 + dx * 0.50f, topY) to "H",
                    Offset(x1 + dx * 0.66f, baseY) to "N2",
                    Offset(x1 + dx * 0.82f, baseY - h * 0.58f) to "RS",
                    Offset(x2, baseY) to ""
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
        val nextLabel = if (tool.isFreehand) {
            shiftBrushPoints(entity.labelText, dt, deltaPrice)
        } else entity.labelText
        return entity.copy(
            timeMs1 = entity.timeMs1 + dt,
            price1 = entity.price1 + deltaPrice,
            timeMs2 = entity.timeMs2 + dt,
            price2 = entity.price2 + deltaPrice,
            price3 = if (entity.price3 != 0.0) entity.price3 + deltaPrice else 0.0,
            timeMs3 = if (entity.timeMs3 > 0L) entity.timeMs3 + dt else 0L,
            labelText = nextLabel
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

    data class HitResult(
        val drawingId: String,
        val anchorIndex: Int // 0 = whole drawing, 1 = p1, 2 = p2/TP, 3 = p3/SL/channel
    )

    fun hitTestDrawings(
        drawings: List<ChartDrawingEntity>,
        touch: Offset,
        candles: List<Candle>,
        geo: ChartGeometry,
        timeframeMs: Long,
        minTick: Double = 0.01,
        tolerancePx: Float = 44f,
        handleTolerancePx: Float = max(tolerancePx, 52f)
    ): HitResult? {
        if (candles.isEmpty()) return null

        // Pass 1: Prioritize anchor handles across all drawings (topmost first)
        for (i in drawings.lastIndex downTo 0) {
            val d = drawings[i]
            val tool = DrawingToolType.fromName(d.toolType)
            if (tool == DrawingToolType.NONE || tool.isFreehand) continue
            val x1 = geo.barToX(timeToBarFloat(candles, d.timeMs1, timeframeMs))
            val y1 = geo.priceToMainY(d.price1)
            val x2 = geo.barToX(timeToBarFloat(candles, d.timeMs2, timeframeMs))
            val y2 = geo.priceToMainY(d.price2)

            if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
                val isLong = tool == DrawingToolType.LONG_POSITION
                val (slPrice, tpPrice) = computeLongShortTargets(isLong, d.price1, d.price2, d.price3, minTick)
                val ySl = geo.priceToMainY(slPrice)
                val yTp = geo.priceToMainY(tpPrice)
                val left = min(x1, x2)
                val right = max(x1, x2).coerceAtLeast(left + 90f)
                val handleX2 = if (x2 >= x1) right else left
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - handleX2, touch.y - yTp) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - handleX2, touch.y - ySl) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool == DrawingToolType.PARALLEL_CHANNEL || tool == DrawingToolType.FIB_CHANNEL) {
                val deltaPrice = computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                val y1b = geo.priceToMainY(d.price1 + deltaPrice)
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - x1, touch.y - y1b) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool == DrawingToolType.PITCHFORK) {
                val useFreeTime3 = d.timeMs3 > 0L && d.price3 != 0.0
                val p3Actual = if (useFreeTime3) d.price3 else d.price1 + computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else x2
                val y3 = geo.priceToMainY(p3Actual)
                if (hypot(touch.x - x1, touch.y - y1) <= handleTolerancePx) return HitResult(d.id, 1)
                if (hypot(touch.x - x2, touch.y - y2) <= handleTolerancePx) return HitResult(d.id, 2)
                if (hypot(touch.x - x3, touch.y - y3) <= handleTolerancePx) return HitResult(d.id, 3)
            } else if (tool == DrawingToolType.FIB_EXTENSION || tool == DrawingToolType.TRIANGLE) {
                val p3Actual = if (d.price3 != 0.0) d.price3 else (d.price1 + d.price2) * 0.5
                val y3 = geo.priceToMainY(p3Actual)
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
            val b1 = timeToBarFloat(candles, d.timeMs1, timeframeMs)
            val b2 = timeToBarFloat(candles, d.timeMs2, timeframeMs)
            val x1 = geo.barToX(b1)
            val y1 = geo.priceToMainY(d.price1)
            val x2 = geo.barToX(b2)
            val y2 = geo.priceToMainY(d.price2)

            val hit = when (tool) {
                DrawingToolType.LONG_POSITION, DrawingToolType.SHORT_POSITION -> {
                    val isLong = tool == DrawingToolType.LONG_POSITION
                    val (slPrice, tpPrice) = computeLongShortTargets(isLong, d.price1, d.price2, d.price3, minTick)
                    val ySl = geo.priceToMainY(slPrice)
                    val yTp = geo.priceToMainY(tpPrice)
                    val left = min(x1, x2)
                    val right = max(x1, x2).coerceAtLeast(left + 90f)
                    val top = minOf(y1, ySl, yTp) - 14f
                    val bot = maxOf(y1, ySl, yTp) + 14f
                    touch.x in (left - 14f)..(right + 14f) && touch.y in top..bot
                }
                DrawingToolType.PARALLEL_CHANNEL, DrawingToolType.FIB_CHANNEL -> {
                    val deltaPrice = computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                    val y1b = geo.priceToMainY(d.price1 + deltaPrice)
                    val y2b = geo.priceToMainY(d.price2 + deltaPrice)
                    val hitMain = pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                    val hitPar = pointToSegmentDist(touch, Offset(x1, y1b), Offset(x2, y2b)) <= tolerancePx
                    val inside = touch.x in (min(x1, x2) - 12f)..(max(x1, x2) + 12f) &&
                        touch.y in (minOf(y1, y2, y1b, y2b) - 12f)..(maxOf(y1, y2, y1b, y2b) + 12f)
                    hitMain || hitPar || inside
                }
                DrawingToolType.PITCHFORK -> {
                    val useFreeTime3 = d.timeMs3 > 0L && d.price3 != 0.0
                    val p3Actual = if (useFreeTime3) d.price3 else d.price1 + computeChannelDeltaPrice(d.price1, d.price2, d.price3)
                    val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else x2
                    val y3 = geo.priceToMainY(p3Actual)
                    val mid = Offset((x2 + x3) * 0.5f, (y2 + y3) * 0.5f)
                    val hitBase = pointToSegmentDist(touch, Offset(x2, y2), Offset(x3, y3)) <= tolerancePx
                    val hitMed = pointToSegmentDist(touch, Offset(x1, y1), mid) <= tolerancePx
                    val inside = touch.x in (minOf(x1, x2, x3) - 14f)..(maxOf(x1, x2, x3) + 28f) &&
                        touch.y in (minOf(y1, y2, y3) - 14f)..(maxOf(y1, y2, y3) + 14f)
                    hitBase || hitMed || inside
                }
                DrawingToolType.HORIZONTAL_LINE -> abs(touch.y - y1) <= tolerancePx
                DrawingToolType.HORIZONTAL_RAY -> touch.x >= x1 - tolerancePx && abs(touch.y - y1) <= tolerancePx
                DrawingToolType.VERTICAL_LINE -> abs(touch.x - x1) <= tolerancePx
                DrawingToolType.ANCHORED_VWAP -> {
                    val vwap = computeAnchoredVwap(candles, b1.roundToInt().coerceIn(0, candles.lastIndex))
                    val barT = geo.xToBarIndex(touch.x)
                    if (barT in vwap.indices && vwap[barT].isFinite()) {
                        abs(touch.y - geo.priceToMainY(vwap[barT])) <= tolerancePx
                    } else abs(touch.x - x1) <= tolerancePx
                }
                DrawingToolType.CROSS_LINE -> abs(touch.x - x1) <= tolerancePx || abs(touch.y - y1) <= tolerancePx
                DrawingToolType.TEXT_NOTE, DrawingToolType.PRICE_LABEL -> abs(touch.x - x1) <= 95f && abs(touch.y - y1) <= 34f
                DrawingToolType.TREND_LINE,
                DrawingToolType.INFO_LINE,
                DrawingToolType.TREND_ANGLE,
                DrawingToolType.ARROW_LINE,
                DrawingToolType.FORECAST -> pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                DrawingToolType.RAY -> {
                    val dx = x2 - x1
                    val dy = y2 - y1
                    val len = hypot(dx, dy)
                    if (len < 1f) hypot(touch.x - x1, touch.y - y1) <= tolerancePx
                    else {
                        val scale = 3000f / len
                        pointToSegmentDist(touch, Offset(x1, y1), Offset(x1 + dx * scale, y1 + dy * scale)) <= tolerancePx
                    }
                }
                DrawingToolType.EXTENDED_LINE -> {
                    val dx = x2 - x1
                    val dy = y2 - y1
                    val len = hypot(dx, dy)
                    if (len < 1f) hypot(touch.x - x1, touch.y - y1) <= tolerancePx
                    else {
                        val scale = 3000f / len
                        pointToSegmentDist(
                            touch,
                            Offset(x1 - dx * scale, y1 - dy * scale),
                            Offset(x1 + dx * scale, y1 + dy * scale)
                        ) <= tolerancePx
                    }
                }
                DrawingToolType.RECTANGLE,
                DrawingToolType.TRIANGLE,
                DrawingToolType.ELLIPSE,
                DrawingToolType.ARC,
                DrawingToolType.CURVE,
                DrawingToolType.CALLOUT,
                DrawingToolType.PRICE_RANGE,
                DrawingToolType.DATE_RANGE,
                DrawingToolType.DATE_PRICE_RANGE,
                DrawingToolType.FIB_RETRACEMENT,
                DrawingToolType.GANN_BOX,
                DrawingToolType.REGRESSION_CHANNEL,
                DrawingToolType.XABCD_PATTERN,
                DrawingToolType.HEAD_SHOULDERS,
                DrawingToolType.ELLIOTT_IMPULSE,
                DrawingToolType.ELLIOTT_CORRECTION,
                DrawingToolType.BARS_PATTERN -> {
                    val extraX = if (tool == DrawingToolType.TRIANGLE && d.timeMs3 > 0L) {
                        geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs))
                    } else x1
                    val extraY = if (tool == DrawingToolType.TRIANGLE && d.price3 != 0.0) geo.priceToMainY(d.price3) else y1
                    val left = minOf(x1, x2, extraX) - 16f
                    val right = maxOf(x1, x2, extraX) + 28f
                    val top = minOf(y1, y2, extraY) - 16f
                    val bot = maxOf(y1, y2, extraY) + 16f
                    touch.x in left..right && touch.y in top..bot
                }
                DrawingToolType.FIB_EXTENSION -> {
                    val p3Actual = if (d.price3 != 0.0) d.price3 else (d.price1 + d.price2) * 0.5
                    val x3 = if (d.timeMs3 > 0L) geo.barToX(timeToBarFloat(candles, d.timeMs3, timeframeMs)) else (x1 + x2) * 0.5f
                    val levels = computeFibExtensionLevels(d.price1, d.price2, p3Actual)
                    val topP = levels.maxOf { it.second }
                    val botP = levels.minOf { it.second }
                    val left = minOf(x1, x2, x3) - 14f
                    val right = maxOf(x1, x2, x3) + 50f
                    val top = minOf(y1, y2, geo.priceToMainY(topP)) - 14f
                    val bot = maxOf(y1, y2, geo.priceToMainY(botP)) + 14f
                    touch.x in left..right && touch.y in top..bot
                }
                DrawingToolType.BRUSH, DrawingToolType.HIGHLIGHTER -> {
                    val pts = decodeBrushPoints(d.labelText)
                    if (pts.isEmpty()) {
                        pointToSegmentDist(touch, Offset(x1, y1), Offset(x2, y2)) <= tolerancePx
                    } else {
                        var hitSeg = false
                        var prev: Offset? = null
                        for ((t, p) in pts) {
                            val cur = Offset(geo.barToX(timeToBarFloat(candles, t, timeframeMs)), geo.priceToMainY(p))
                            if (prev != null && pointToSegmentDist(touch, prev, cur) <= tolerancePx) {
                                hitSeg = true
                                break
                            }
                            prev = cur
                        }
                        hitSeg
                    }
                }
                DrawingToolType.NONE -> false
            }
            if (hit) return HitResult(d.id, 0)
        }
        return null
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
}
