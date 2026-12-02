package com.example.ui.chart

import com.example.model.Candle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ChartViewportState(
    val rightOffsetBars: Float = 8f,    // empty space to the right of the latest bar, or pan shift
    val barSpacingPx: Float = 14f,      // pixels per candle
    val manualPriceScale: Float = 1f,   // 1.0 = auto-fit, >1 = zoomed in, <1 = zoomed out
    val manualPriceOffset: Double = 0.0,
    val lockedMinPrice: Double? = null, // pinned Y-axis bottom while panning/scaling manually
    val lockedMaxPrice: Double? = null, // pinned Y-axis top while panning/scaling manually
    val autoFit: Boolean = true,
    val showSubpane: Boolean = true,
    val subpaneHeightFraction: Float = 0.28f
)

data class SubpaneGroupInput(
    val scriptId: String,
    val title: String,
    val plots: List<Pair<String, DoubleArray>>,
    val weight: Float = 1f
)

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
    val subIsZeroBased: Boolean = false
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
        val span = max(1e-9, maxPrice - minPrice)
        val norm = (price - minPrice) / span
        return mainBottom - (norm.toFloat() * mainHeight)
    }

    fun mainYToPrice(y: Float): Double {
        val span = max(1e-9, maxPrice - minPrice)
        val norm = ((mainBottom - y) / mainHeight).toDouble()
        return minPrice + norm * span
    }

    fun valueToSubY(value: Double): Float {
        val span = max(1e-9, subMaxVal - subMinVal)
        val norm = ((value - subMinVal) / span).coerceIn(0.0, 1.0)
        return subBottom - (norm.toFloat() * subHeight)
    }

    fun rsiToSubY(rsiVal: Double): Float = valueToSubY(rsiVal)

    fun pricePerPx(): Double {
        return max(1e-9, maxPrice - minPrice) / mainHeight.toDouble()
    }

    fun visibleRange(): IntRange {
        if (totalBars <= 0) return 0 until 0
        val leftBar = (rightEdgeBarFloat - plotWidth / barSpacingPx).toInt() - 2
        val rightBar = rightEdgeBarFloat.toInt() + 2
        val start = leftBar.coerceIn(0, totalBars - 1)
        val end = rightBar.coerceIn(0, totalBars - 1)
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
                finalMinPrice = pinnedMin
                finalMaxPrice = pinnedMax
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
                subIsZeroBased = subRange.isZeroBased
            )
        }
    }
}
