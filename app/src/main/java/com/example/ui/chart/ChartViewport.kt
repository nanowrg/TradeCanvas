package com.example.ui.chart

import androidx.compose.runtime.Immutable
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class PriceScaleMode(val code: String) {
    LINEAR("LINEAR"),
    LOG("LOG"),
    PERCENT("PERCENT");

    companion object {
        fun fromCode(raw: String): PriceScaleMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: LINEAR
    }
}

@Immutable
data class ChartViewportState(
    val rightOffsetBars: Float = 8f,    // empty space to the right of the latest bar, or pan shift
    val barSpacingPx: Float = 14f,      // pixels per candle
    val manualPriceScale: Float = 1f,   // 1.0 = auto-fit, >1 = zoomed in, <1 = zoomed out
    val manualPriceOffset: Double = 0.0,
    val lockedMinPrice: Double? = null, // pinned Y-axis bottom while panning/scaling manually
    val lockedMaxPrice: Double? = null, // pinned Y-axis top while panning/scaling manually
    val autoFit: Boolean = true,
    val showSubpane: Boolean = true,
    val subpaneHeightFraction: Float = 0.28f,
    val scaleMode: PriceScaleMode = PriceScaleMode.LINEAR,
    val invertPriceAxis: Boolean = false
)

data class SubpaneGroupInput(
    val scriptId: String,
    val title: String,
    val plots: List<Pair<String, DoubleArray>>,
    val weight: Float = 1f
)

@Immutable
data class SubpaneSlotGeometry(
    val scriptId: String,
    val title: String,
    val top: Float,
    val bottom: Float,
    val minVal: Double,
    val maxVal: Double,
    val isZeroBased: Boolean
) {
    val height: Float get() = max(1f, bottom - top)

    fun valueToY(value: Double): Float {
        val span = max(1e-9, maxVal - minVal)
        val norm = ((value - minVal) / span).coerceIn(0.0, 1.0)
        return bottom - (norm.toFloat() * height)
    }

    fun yToValue(y: Float): Double {
        val span = max(1e-9, maxVal - minVal)
        val norm = ((bottom - y) / height).toDouble().coerceIn(0.0, 1.0)
        return minVal + norm * span
    }
}

data class SubpaneUiBand(
    val scriptId: String,
    val title: String,
    val top: Float,
    val bottom: Float
)

class ChartGeometry(
    val totalBars: Int,
    val plotLeft: Float,
    val plotRight: Float,
    val mainTop: Float,
    val mainBottom: Float,
    val subTop: Float,
    val subBottom: Float,
    val barSpacingPx: Float,
    val rightEdgeBarFloat: Float, // index (can be > totalBars-1 when scrolled right) at plotRight
    val minPrice: Double,
    val maxPrice: Double,
    val subMinVal: Double = 0.0,
    val subMaxVal: Double = 100.0,
    val subIsZeroBased: Boolean = false,
    val scaleMode: PriceScaleMode = PriceScaleMode.LINEAR,
    val isInverted: Boolean = false,
    val percentBasePrice: Double = 1.0
) {
    val plotWidth: Float get() = max(1f, plotRight - plotLeft)
    val mainHeight: Float get() = max(1f, mainBottom - mainTop)
    val subHeight: Float get() = max(1f, subBottom - subTop)

    fun barToX(barIndex: Float): Float {
        return plotRight - (rightEdgeBarFloat - barIndex) * barSpacingPx
    }

    fun xToBarIndex(x: Float): Int {
        val raw = rightEdgeBarFloat - (plotRight - x) / barSpacingPx
        return raw.roundToInt().coerceIn(0, max(0, totalBars - 1))
    }

    fun xToBarFloat(x: Float): Float {
        return rightEdgeBarFloat - (plotRight - x) / barSpacingPx
    }

    fun priceToMainY(price: Double): Float {
        val norm = if (scaleMode == PriceScaleMode.LOG && minPrice > 0.0 && maxPrice > minPrice) {
            val logMin = ln(minPrice)
            val logMax = ln(maxPrice)
            val logSpan = max(1e-9, logMax - logMin)
            (ln(max(1e-9, price)) - logMin) / logSpan
        } else {
            val span = max(1e-9, maxPrice - minPrice)
            (price - minPrice) / span
        }
        return if (isInverted) {
            mainTop + (norm.toFloat() * mainHeight)
        } else {
            mainBottom - (norm.toFloat() * mainHeight)
        }
    }

    fun mainYToPrice(y: Float): Double {
        val norm = if (isInverted) {
            ((y - mainTop) / mainHeight).toDouble()
        } else {
            ((mainBottom - y) / mainHeight).toDouble()
        }
        return if (scaleMode == PriceScaleMode.LOG && minPrice > 0.0 && maxPrice > minPrice) {
            val logMin = ln(minPrice)
            val logMax = ln(maxPrice)
            exp(logMin + norm * (logMax - logMin))
        } else {
            val span = max(1e-9, maxPrice - minPrice)
            minPrice + norm * span
        }
    }

    fun priceToPercent(price: Double): Double {
        return if (abs(percentBasePrice) > 1e-12) ((price - percentBasePrice) / percentBasePrice) * 100.0 else 0.0
    }

    fun formatAxisPrice(price: Double, minTick: Double): String {
        if (price.isNaN() || price.isInfinite()) return "—"
        if (scaleMode == PriceScaleMode.PERCENT) {
            val pct = priceToPercent(price)
            val sign = if (pct > 0.0005) "+" else ""
            val absPct = abs(pct)
            val dec = if (absPct >= 100.0) 1 else 2
            return "$sign${"%.${dec}f".format(Locale.US, pct)}%"
        }
        val tickDecimals = when {
            minTick >= 1.0 -> 0
            minTick >= 0.1 -> 1
            minTick >= 0.01 -> 2
            minTick >= 0.001 -> 3
            minTick >= 0.0001 -> 4
            minTick >= 0.00001 -> 5
            else -> 6
        }
        val visibleSpan = abs(maxPrice - minPrice).coerceAtLeast(1e-12)
        val approxStep = visibleSpan / 14.0
        val stepDecimals = if (approxStep > 0.0) {
            (-floor(log10(approxStep))).toInt().coerceIn(0, 6)
        } else 2
        val absPrice = abs(price)
        val magCap = when {
            absPrice >= 100_000.0 -> 1
            absPrice >= 10_000.0 -> 2
            absPrice >= 1_000.0 -> 3
            absPrice >= 1.0 -> 5
            else -> 6
        }
        val decimals = max(tickDecimals, stepDecimals).coerceAtMost(max(tickDecimals, magCap))
        return "%.${decimals}f".format(Locale.US, price)
    }

    fun computeNicePriceTicks(minGapPx: Float = 26f): List<Double> {
        if (mainHeight <= 8f || maxPrice <= minPrice) return emptyList()
        val maxTicks = (mainHeight / minGapPx.coerceAtLeast(18f)).toInt().coerceIn(5, 22)
        if (scaleMode == PriceScaleMode.PERCENT && abs(percentBasePrice) > 1e-12) {
            val pMin = priceToPercent(minPrice)
            val pMax = priceToPercent(maxPrice)
            val span = abs(pMax - pMin)
            if (span <= 1e-9) return emptyList()
            val roughStep = span / maxTicks.toDouble()
            val step = niceStep(roughStep)
            val firstPct = ceil(min(pMin, pMax) / step) * step
            val lastPct = floor(max(pMin, pMax) / step) * step
            if (lastPct < firstPct) return emptyList()
            val ticks = ArrayList<Double>(maxTicks + 2)
            var p = firstPct
            var guard = 0
            while (p <= lastPct + step * 1e-4 && guard < 48) {
                ticks.add(percentBasePrice * (1.0 + p / 100.0))
                p += step
                guard++
            }
            return ticks
        }
        if (scaleMode == PriceScaleMode.LOG && minPrice > 0.0) {
            val loExp = floor(log10(minPrice)).toInt()
            val hiExp = ceil(log10(maxPrice)).toInt()
            val candidates = ArrayList<Double>(48)
            val multipliers = doubleArrayOf(1.0, 1.25, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 7.5, 8.5)
            val spanExp = (hiExp - loExp).coerceAtMost(8)
            for (e in loExp..(loExp + spanExp)) {
                val base = 10.0.pow(e.toDouble())
                for (m in multipliers) {
                    val v = m * base
                    if (v in minPrice..maxPrice) candidates.add(v)
                }
            }
            if (candidates.size >= 3) {
                val stride = max(1, candidates.size / maxTicks)
                return candidates.filterIndexed { index, _ -> index % stride == 0 }
            }
        }
        val span = maxPrice - minPrice
        val step = niceStep(span / maxTicks.toDouble())
        val firstTick = ceil(minPrice / step) * step
        val lastTick = floor(maxPrice / step) * step
        if (lastTick < firstTick) return emptyList()
        val ticks = ArrayList<Double>(maxTicks + 2)
        var v = firstTick
        var guard = 0
        while (v <= lastTick + step * 1e-4 && guard < 48) {
            ticks.add(v)
            v += step
            guard++
        }
        return ticks
    }

    private fun niceStep(roughStep: Double): Double {
        if (!roughStep.isFinite() || roughStep <= 0.0) return 1.0
        val exp10 = floor(log10(roughStep))
        val pow10 = 10.0.pow(exp10)
        val frac = roughStep / pow10
        val niceFrac = when {
            frac <= 1.15 -> 1.0
            frac <= 1.65 -> 1.5
            frac <= 2.2 -> 2.0
            frac <= 2.75 -> 2.5
            frac <= 3.5 -> 3.0
            frac <= 4.5 -> 4.0
            frac <= 5.8 -> 5.0
            frac <= 8.0 -> 7.5
            else -> 10.0
        }
        return niceFrac * pow10
    }

    fun valueToSubY(value: Double): Float {
        val span = max(1e-9, subMaxVal - subMinVal)
        val norm = ((value - subMinVal) / span).coerceIn(0.0, 1.0)
        return subBottom - (norm.toFloat() * subHeight)
    }

    fun rsiToSubY(rsiVal: Double): Float = valueToSubY(rsiVal)

    fun pricePerPx(): Double {
        return if (scaleMode == PriceScaleMode.LOG && minPrice > 0.0 && maxPrice > minPrice) {
            val midY = (mainTop + mainBottom) * 0.5f
            max(1e-9, abs(mainYToPrice(midY - 1f) - mainYToPrice(midY)))
        } else {
            max(1e-9, maxPrice - minPrice) / mainHeight.toDouble()
        }
    }

    fun visibleRange(): IntRange {
        if (totalBars <= 0) return 0 until 0
        val leftBar = (rightEdgeBarFloat - plotWidth / barSpacingPx).toInt() - 2
        val rightBar = rightEdgeBarFloat.toInt() + 2
        val start = leftBar.coerceIn(0, totalBars - 1)
        val end = rightBar.coerceIn(0, totalBars - 1)
        return start..end
    }

    fun strictVisibleRange(): IntRange {
        if (totalBars <= 0) return 0 until 0
        val leftBar = ceil((rightEdgeBarFloat - plotWidth / barSpacingPx).toDouble()).toInt()
        val rightBar = floor(rightEdgeBarFloat.toDouble()).toInt()
        val start = leftBar.coerceIn(0, totalBars - 1)
        val end = rightBar.coerceIn(start, totalBars - 1)
        return start..end
    }

    companion object {
        fun clampRightOffset(
            rightOffset: Float,
            totalBars: Int,
            plotWidth: Float,
            barSpacingPx: Float
        ): Float {
            if (totalBars <= 0) return 8f
            val spacing = barSpacingPx.coerceIn(3f, 64f)
            val visibleBars = max(1f, plotWidth / spacing)
            val keepVisibleBars = min(totalBars.toFloat(), max(3f, visibleBars * 0.25f))
            val minOffset = -(totalBars.toFloat() - keepVisibleBars).coerceAtLeast(0f)
            val maxOffset = max(15f, visibleBars * 0.85f)
            return rightOffset.coerceIn(minOffset, maxOffset)
        }

        private data class SubRangeResult(
            val minVal: Double,
            val maxVal: Double,
            val isZeroBased: Boolean
        )

        private fun computeSubRange(
            subpaneValues: List<Pair<String, DoubleArray>>,
            totalBars: Int,
            leftIdx: Int,
            rightIdx: Int
        ): SubRangeResult {
            var sLo = Double.POSITIVE_INFINITY
            var sHi = Double.NEGATIVE_INFINITY
            var hasZeroBounded100 = false
            var hasWillR = false
            for ((title, arr) in subpaneValues) {
                val lowerTitle = title.lowercase()
                if (lowerTitle.contains("rsi") || lowerTitle.contains("stoch") || lowerTitle.contains("mfi") || lowerTitle.contains("%k") || lowerTitle.contains("%d")) {
                    hasZeroBounded100 = true
                } else if (lowerTitle.contains("willr") || lowerTitle.contains("%r")) {
                    hasWillR = true
                }
                if (arr.isNotEmpty() && totalBars > 0) {
                    val sStart = leftIdx.coerceIn(0, arr.lastIndex)
                    val sEnd = rightIdx.coerceIn(0, arr.lastIndex)
                    for (i in sStart..sEnd) {
                        val v = arr[i]
                        if (!v.isNaN() && v.isFinite()) {
                            sLo = min(sLo, v)
                            sHi = max(sHi, v)
                        }
                    }
                }
            }

            return when {
                subpaneValues.isEmpty() || (hasZeroBounded100 && sLo >= -0.5 && sHi <= 100.5) -> {
                    SubRangeResult(0.0, 100.0, false)
                }
                hasWillR && sLo >= -100.5 && sHi <= 0.5 -> {
                    SubRangeResult(-100.0, 0.0, false)
                }
                sLo.isFinite() && sHi.isFinite() -> {
                    val span = max(1e-6, sHi - sLo)
                    val minV = sLo - span * 0.12
                    val maxV = sHi + span * 0.12
                    val zb = (minV < 0.0 && maxV > 0.0) || minV >= 0.0
                    SubRangeResult(minV, maxV, zb)
                }
                else -> {
                    SubRangeResult(0.0, 100.0, false)
                }
            }
        }

        fun computeSubpaneSlots(
            totalBars: Int,
            leftIdx: Int,
            rightIdx: Int,
            subTop: Float,
            subBottom: Float,
            groups: List<SubpaneGroupInput>,
            gapPx: Float = 8f
        ): List<SubpaneSlotGeometry> {
            if (groups.isEmpty() || subBottom <= subTop + 8f) return emptyList()
            val capped = if (groups.size <= 3) groups else groups.subList(0, 3)
            val totalGap = gapPx * (capped.size - 1).coerceAtLeast(0)
            val availH = max(24f, (subBottom - subTop) - totalGap)
            val totalWeight = capped.sumOf { max(0.25f, it.weight).toDouble() }.toFloat().coerceAtLeast(0.25f)

            val slots = ArrayList<SubpaneSlotGeometry>(capped.size)
            var cursorY = subTop
            for (i in capped.indices) {
                val grp = capped[i]
                val h = availH * (max(0.25f, grp.weight) / totalWeight)
                val top = cursorY
                val bot = if (i == capped.lastIndex) subBottom else (cursorY + h)
                val range = computeSubRange(grp.plots, totalBars, leftIdx, rightIdx)
                slots.add(
                    SubpaneSlotGeometry(
                        scriptId = grp.scriptId,
                        title = grp.title,
                        top = top,
                        bottom = max(top + 16f, bot),
                        minVal = range.minVal,
                        maxVal = range.maxVal,
                        isZeroBased = range.isZeroBased
                    )
                )
                cursorY = bot + gapPx
            }
            return slots
        }

        fun computeSubpaneUiBands(
            subTop: Float,
            subBottom: Float,
            groups: List<SubpaneGroupInput>,
            gapPx: Float = 8f
        ): List<SubpaneUiBand> {
            if (groups.isEmpty() || subBottom <= subTop + 8f) return emptyList()
            val capped = if (groups.size <= 3) groups else groups.subList(0, 3)
            val totalGap = gapPx * (capped.size - 1).coerceAtLeast(0)
            val availH = max(24f, (subBottom - subTop) - totalGap)
            val totalWeight = capped.sumOf { max(0.25f, it.weight).toDouble() }.toFloat().coerceAtLeast(0.25f)

            val bands = ArrayList<SubpaneUiBand>(capped.size)
            var cursorY = subTop
            for (i in capped.indices) {
                val grp = capped[i]
                val h = availH * (max(0.25f, grp.weight) / totalWeight)
                val top = cursorY
                val bot = if (i == capped.lastIndex) subBottom else (cursorY + h)
                bands.add(
                    SubpaneUiBand(
                        scriptId = grp.scriptId,
                        title = grp.title,
                        top = top,
                        bottom = max(top + 16f, bot)
                    )
                )
                cursorY = bot + gapPx
            }
            return bands
        }

        fun compute(
            candles: List<Candle>,
            viewport: ChartViewportState,
            plotLeft: Float,
            plotRight: Float,
            mainTop: Float,
            mainBottom: Float,
            subTop: Float,
            subBottom: Float,
            extraPricesInView: List<Double> = emptyList(),
            subpaneValues: List<Pair<String, DoubleArray>> = emptyList()
        ): ChartGeometry {
            val n = candles.size
            val spacing = viewport.barSpacingPx.coerceIn(3f, 64f)
            val rightEdgeBar = (n - 1).toFloat() + viewport.rightOffsetBars

            val plotW = max(1f, plotRight - plotLeft)
            val leftIdx = ((rightEdgeBar - plotW / spacing).toInt() - 1).coerceIn(0, max(0, n - 1))
            val rightIdx = (rightEdgeBar.toInt() + 1).coerceIn(0, max(0, n - 1))

            val visFirstIdx = ((rightEdgeBar - plotW / spacing).toInt()).coerceIn(0, max(0, n - 1))
            val percentBase = if (n > 0) {
                candles[visFirstIdx].open.takeIf { it > 0.0 }
                    ?: candles[visFirstIdx].close.takeIf { it > 0.0 }
                    ?: 1.0
            } else 1.0

            val finalMinPrice: Double
            val finalMaxPrice: Double
            val pinnedMin = viewport.lockedMinPrice
            val pinnedMax = viewport.lockedMaxPrice
            if (!viewport.autoFit &&
                pinnedMin != null &&
                pinnedMax != null &&
                pinnedMin.isFinite() &&
                pinnedMax.isFinite() &&
                pinnedMax > pinnedMin
            ) {
                if (viewport.scaleMode == PriceScaleMode.LOG && pinnedMin <= 0.0) {
                    val safeMin = 1e-6
                    finalMinPrice = safeMin
                    finalMaxPrice = max(safeMin * 1.0001, pinnedMax)
                } else {
                    finalMinPrice = pinnedMin
                    finalMaxPrice = pinnedMax
                }
            } else {
                var lo = Double.POSITIVE_INFINITY
                var hi = Double.NEGATIVE_INFINITY
                if (n > 0) {
                    for (i in leftIdx..rightIdx) {
                        val c = candles[i]
                        lo = min(lo, c.low)
                        hi = max(hi, c.high)
                    }
                }
                for (p in extraPricesInView) {
                    if (!p.isNaN() && p.isFinite()) {
                        lo = min(lo, p)
                        hi = max(hi, p)
                    }
                }
                if (!lo.isFinite() || !hi.isFinite() || lo >= hi) {
                    lo = if (n > 0) candles.last().low * 0.99 else 0.0
                    hi = if (n > 0) candles.last().high * 1.01 else 100.0
                }

                if (viewport.scaleMode == PriceScaleMode.LOG) {
                    val safeLo = max(1e-9, lo)
                    val safeHi = max(safeLo * 1.0001, hi)
                    val logLo = ln(safeLo)
                    val logHi = ln(safeHi)
                    val logSpan = max(1e-6, logHi - logLo)
                    val paddedLogLo = logLo - logSpan * 0.08
                    val paddedLogHi = logHi + logSpan * 0.08
                    val priceScale = if (viewport.autoFit) 1f else viewport.manualPriceScale.coerceIn(0.2f, 5f)
                    val logMid = (paddedLogLo + paddedLogHi) * 0.5
                    val logHalf = ((paddedLogHi - paddedLogLo) * 0.5) / priceScale
                    finalMinPrice = exp(logMid - logHalf)
                    finalMaxPrice = exp(logMid + logHalf)
                } else {
                    val rawSpan = max(1e-8, hi - lo)
                    val paddedLo = lo - rawSpan * 0.08
                    val paddedHi = hi + rawSpan * 0.08
                    val priceOffset = if (viewport.autoFit) 0.0 else viewport.manualPriceOffset
                    val priceScale = if (viewport.autoFit) 1f else viewport.manualPriceScale.coerceIn(0.2f, 5f)
                    val mid = (paddedLo + paddedHi) / 2.0 + priceOffset
                    val halfSpan = ((paddedHi - paddedLo) / 2.0) / priceScale
                    finalMinPrice = mid - halfSpan
                    finalMaxPrice = mid + halfSpan
                }
            }

            val subRange = computeSubRange(subpaneValues, n, leftIdx, rightIdx)

            return ChartGeometry(
                totalBars = n,
                plotLeft = plotLeft,
                plotRight = plotRight,
                mainTop = mainTop,
                mainBottom = mainBottom,
                subTop = subTop,
                subBottom = subBottom,
                barSpacingPx = spacing,
                rightEdgeBarFloat = rightEdgeBar,
                minPrice = finalMinPrice,
                maxPrice = finalMaxPrice,
                subMinVal = subRange.minVal,
                subMaxVal = subRange.maxVal,
                subIsZeroBased = subRange.isZeroBased,
                scaleMode = viewport.scaleMode,
                isInverted = viewport.invertPriceAxis,
                percentBasePrice = percentBase
            )
        }
    }
}
