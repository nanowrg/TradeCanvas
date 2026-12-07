package com.example.ui.chart

import com.example.model.BoxSizingMode
import com.example.model.Candle
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

data class TransformedChartSeries(
    val displayCandles: List<Candle>,
    val sourceBarIndices: IntArray? = null,
    val kagiIsYang: BooleanArray? = null,
    val pnfBoxSize: Double = 0.0
)

object ChartSeriesTransformer {

    fun transform(
        candles: List<Candle>,
        chartType: ChartType,
        boxConfig: ChartBoxConfig = ChartBoxConfig()
    ): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        return when (chartType) {
            ChartType.CANDLES,
            ChartType.HOLLOW_CANDLES,
            ChartType.OHLC_BARS,
            ChartType.HIGH_LOW,
            ChartType.COLUMNS,
            ChartType.LINE,
            ChartType.LINE_MARKERS,
            ChartType.STEP_LINE,
            ChartType.AREA,
            ChartType.HLC_AREA,
            ChartType.BASELINE,
            ChartType.VOLUME_CANDLES -> TransformedChartSeries(candles)
            ChartType.HEIKIN_ASHI -> TransformedChartSeries(computeHeikinAshi(candles))
            ChartType.RENKO -> computeRenko(
                candles = candles,
                brickSizeOverride = resolveBoxSize(candles, boxConfig, atrMultiplier = 1.1, fallbackPct = 0.004),
                atrLength = boxConfig.atrLength
            )
            ChartType.KAGI -> computeKagi(
                candles = candles,
                reversalOverride = resolveKagiReversal(candles, boxConfig)
            )
            ChartType.LINE_BREAK -> computeLineBreak(
                candles = candles,
                lineCount = boxConfig.lineBreakCount
            )
            ChartType.POINT_FIGURE -> computePointAndFigure(
                candles = candles,
                boxSizeOverride = resolveBoxSize(candles, boxConfig, atrMultiplier = 1.0, fallbackPct = 0.004),
                reversalBoxes = boxConfig.reversalAmount
            )
            ChartType.RANGE_BARS -> computeRangeBars(
                candles = candles,
                rangeSizeOverride = resolveBoxSize(candles, boxConfig, atrMultiplier = 1.35, fallbackPct = 0.005)
            )
        }
    }

    private fun resolveBoxSize(
        candles: List<Candle>,
        boxConfig: ChartBoxConfig,
        atrMultiplier: Double,
        fallbackPct: Double
    ): Double? {
        if (boxConfig.sizingMode == BoxSizingMode.FIXED && boxConfig.fixedBoxSize > 0.0) {
            return boxConfig.fixedBoxSize
        }
        return estimateBrickSize(
            candles = candles,
            multiplier = atrMultiplier,
            fallbackPct = fallbackPct,
            atrPeriod = boxConfig.atrLength.coerceIn(2, 200)
        )
    }

    private fun resolveKagiReversal(candles: List<Candle>, boxConfig: ChartBoxConfig): Double {
        if (boxConfig.sizingMode == BoxSizingMode.FIXED && boxConfig.fixedBoxSize > 0.0) {
            return boxConfig.fixedBoxSize
        }
        return estimateBrickSize(
            candles = candles,
            multiplier = max(1.0, boxConfig.reversalAmount * 0.65),
            fallbackPct = 0.008,
            atrPeriod = boxConfig.atrLength.coerceIn(2, 200)
        )
    }

    fun computeHeikinAshi(candles: List<Candle>): List<Candle> {
        if (candles.isEmpty()) return emptyList()
        val out = ArrayList<Candle>(candles.size)
        var prevHaOpen = (candles[0].open + candles[0].close) * 0.5
        var prevHaClose = (candles[0].open + candles[0].high + candles[0].low + candles[0].close) * 0.25
        for (i in candles.indices) {
            val c = candles[i]
            val haClose = (c.open + c.high + c.low + c.close) * 0.25
            val haOpen = if (i == 0) (c.open + c.close) * 0.5 else (prevHaOpen + prevHaClose) * 0.5
            val haHigh = maxOf(c.high, haOpen, haClose)
            val haLow = minOf(c.low, haOpen, haClose)
            out.add(
                Candle(
                    openTimeMs = c.openTimeMs,
                    open = haOpen,
                    high = haHigh,
                    low = haLow,
                    close = haClose,
                    volume = c.volume,
                    isConfirmed = c.isConfirmed
                )
            )
            prevHaOpen = haOpen
            prevHaClose = haClose
        }
        return out
    }

    fun estimateBrickSize(
        candles: List<Candle>,
        multiplier: Double = 1.15,
        fallbackPct: Double = 0.004,
        atrPeriod: Int = 14
    ): Double {
        if (candles.isEmpty()) return 1.0
        val lookback = max(atrPeriod * 4, 80)
        val sampleStart = (candles.size - lookback).coerceAtLeast(1)
        var trSum = 0.0
        var count = 0
        for (i in sampleStart until candles.size) {
            val c = candles[i]
            val prevC = candles[i - 1].close
            val tr = maxOf(
                c.high - c.low,
                abs(c.high - prevC),
                abs(c.low - prevC)
            )
            if (tr.isFinite() && tr > 0.0) {
                trSum += tr
                count++
            }
        }
        val atr = if (count > 0) trSum / count else candles.last().close * fallbackPct
        val lastClose = candles.last().close.coerceAtLeast(1e-8)
        return max(atr * multiplier, lastClose * fallbackPct * 0.35)
    }

    fun computeRenko(
        candles: List<Candle>,
        brickSizeOverride: Double? = null,
        atrLength: Int = 14
    ): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val brickSize = (brickSizeOverride ?: estimateBrickSize(candles, multiplier = 1.1, fallbackPct = 0.004, atrPeriod = atrLength))
            .coerceAtLeast(1e-8)
        val out = ArrayList<Candle>(candles.size)
        val indices = ArrayList<Int>(candles.size)
        val firstClose = candles[0].close
        var boxLow = firstClose
        var boxHigh = firstClose
        var initialized = false
        val maxBricks = 3000

        for (i in candles.indices) {
            val c = candles[i]
            val price = c.close
            if (!initialized) {
                if (price >= boxHigh + brickSize) {
                    val steps = ((price - boxHigh) / brickSize).toInt().coerceIn(1, 20)
                    repeat(steps) {
                        if (out.size >= maxBricks) return@repeat
                        val bOpen = boxHigh
                        val bClose = boxHigh + brickSize
                        out.add(Candle(c.openTimeMs, bOpen, bClose, bOpen, bClose, c.volume, c.isConfirmed))
                        indices.add(i)
                        boxLow = bOpen
                        boxHigh = bClose
                    }
                    initialized = true
                } else if (price <= boxLow - brickSize) {
                    val steps = ((boxLow - price) / brickSize).toInt().coerceIn(1, 20)
                    repeat(steps) {
                        if (out.size >= maxBricks) return@repeat
                        val bOpen = boxLow
                        val bClose = boxLow - brickSize
                        out.add(Candle(c.openTimeMs, bOpen, bOpen, bClose, bClose, c.volume, c.isConfirmed))
                        indices.add(i)
                        boxHigh = bOpen
                        boxLow = bClose
                    }
                    initialized = true
                }
                continue
            }

            if (price >= boxHigh + brickSize) {
                val steps = ((price - boxHigh) / brickSize).toInt().coerceIn(1, 25)
                repeat(steps) {
                    if (out.size >= maxBricks) return@repeat
                    val bOpen = boxHigh
                    val bClose = boxHigh + brickSize
                    out.add(Candle(c.openTimeMs, bOpen, bClose, bOpen, bClose, c.volume, c.isConfirmed))
                    indices.add(i)
                    boxLow = bOpen
                    boxHigh = bClose
                }
            } else if (price <= boxLow - brickSize) {
                val steps = ((boxLow - price) / brickSize).toInt().coerceIn(1, 25)
                repeat(steps) {
                    if (out.size >= maxBricks) return@repeat
                    val bOpen = boxLow
                    val bClose = boxLow - brickSize
                    out.add(Candle(c.openTimeMs, bOpen, bOpen, bClose, bClose, c.volume, c.isConfirmed))
                    indices.add(i)
                    boxHigh = bOpen
                    boxLow = bClose
                }
            }
        }

        if (out.isEmpty()) {
            val c0 = candles.last()
            out.add(c0)
            indices.add(candles.lastIndex)
        }
        return TransformedChartSeries(out, indices.toIntArray())
    }

    fun computeKagi(candles: List<Candle>, reversalOverride: Double? = null): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val reversal = (reversalOverride ?: estimateBrickSize(candles, multiplier = 2.0, fallbackPct = 0.008))
            .coerceAtLeast(1e-8)

        val out = ArrayList<Candle>(candles.size / 2)
        val indices = ArrayList<Int>(candles.size / 2)
        val yangList = ArrayList<Boolean>(candles.size / 2)

        var segStart = candles[0].close
        var segEnd = segStart
        var dir = 0 // 1 = up, -1 = down
        var priorHigh = segStart
        var priorLow = segStart
        var isYang = true

        for (i in 1 until candles.size) {
            val c = candles[i]
            val p = c.close
            if (dir == 0) {
                if (p >= segStart + reversal) {
                    dir = 1
                    segEnd = p
                    isYang = true
                } else if (p <= segStart - reversal) {
                    dir = -1
                    segEnd = p
                    isYang = false
                }
                continue
            }

            if (dir == 1) {
                if (p >= segEnd) {
                    segEnd = p
                    if (segEnd > priorHigh) isYang = true
                } else if (segEnd - p >= reversal) {
                    out.add(
                        Candle(
                            openTimeMs = c.openTimeMs,
                            open = segStart,
                            high = max(segStart, segEnd),
                            low = min(segStart, segEnd),
                            close = segEnd,
                            volume = c.volume,
                            isConfirmed = c.isConfirmed
                        )
                    )
                    indices.add(i)
                    yangList.add(isYang)
                    priorHigh = segEnd
                    segStart = segEnd
                    segEnd = p
                    dir = -1
                    if (segEnd < priorLow) isYang = false
                }
            } else {
                if (p <= segEnd) {
                    segEnd = p
                    if (segEnd < priorLow) isYang = false
                } else if (p - segEnd >= reversal) {
                    out.add(
                        Candle(
                            openTimeMs = c.openTimeMs,
                            open = segStart,
                            high = max(segStart, segEnd),
                            low = min(segStart, segEnd),
                            close = segEnd,
                            volume = c.volume,
                            isConfirmed = c.isConfirmed
                        )
                    )
                    indices.add(i)
                    yangList.add(isYang)
                    priorLow = segEnd
                    segStart = segEnd
                    segEnd = p
                    dir = 1
                    if (segEnd > priorHigh) isYang = true
                }
            }
        }

        val lastC = candles.last()
        if (dir != 0 || out.isEmpty()) {
            out.add(
                Candle(
                    openTimeMs = lastC.openTimeMs,
                    open = segStart,
                    high = max(segStart, segEnd),
                    low = min(segStart, segEnd),
                    close = segEnd,
                    volume = lastC.volume,
                    isConfirmed = lastC.isConfirmed
                )
            )
            indices.add(candles.lastIndex)
            yangList.add(isYang)
        }

        return TransformedChartSeries(
            displayCandles = out,
            sourceBarIndices = indices.toIntArray(),
            kagiIsYang = BooleanArray(yangList.size) { yangList[it] }
        )
    }

    /**
     * N-Line Break (default 3-Line Break).
     * Continues in the active trend direction whenever close breaks the prior line's extreme,
     * and only reverses if close exceeds the high/low envelope of the previous [lineCount] consecutive lines.
     */
    fun computeLineBreak(candles: List<Candle>, lineCount: Int = 3): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val lookbackLines = lineCount.coerceIn(1, 10)
        val out = ArrayList<Candle>(candles.size / 2)
        val indices = ArrayList<Int>(candles.size / 2)

        val first = candles[0]
        var dir = if (first.close >= first.open) 1 else -1
        var curOpen = first.open
        var curClose = first.close
        if (curOpen == curClose) curClose += 1e-8
        out.add(Candle(first.openTimeMs, curOpen, max(curOpen, curClose), min(curOpen, curClose), curClose, first.volume, first.isConfirmed))
        indices.add(0)

        for (i in 1 until candles.size) {
            val c = candles[i]
            val p = c.close
            val lastLine = out.last()
            val lastTop = max(lastLine.open, lastLine.close)
            val lastBot = min(lastLine.open, lastLine.close)

            if (dir == 1) {
                if (p > lastTop) {
                    out.add(Candle(c.openTimeMs, lastTop, p, lastTop, p, c.volume, c.isConfirmed))
                    indices.add(i)
                } else {
                    val startLookback = (out.size - lookbackLines).coerceAtLeast(0)
                    var envLow = Double.POSITIVE_INFINITY
                    for (k in startLookback until out.size) {
                        envLow = min(envLow, min(out[k].open, out[k].close))
                    }
                    if (p < envLow) {
                        dir = -1
                        out.add(Candle(c.openTimeMs, lastBot, lastBot, p, p, c.volume, c.isConfirmed))
                        indices.add(i)
                    }
                }
            } else {
                if (p < lastBot) {
                    out.add(Candle(c.openTimeMs, lastBot, lastBot, p, p, c.volume, c.isConfirmed))
                    indices.add(i)
                } else {
                    val startLookback = (out.size - lookbackLines).coerceAtLeast(0)
                    var envHigh = Double.NEGATIVE_INFINITY
                    for (k in startLookback until out.size) {
                        envHigh = max(envHigh, max(out[k].open, out[k].close))
                    }
                    if (p > envHigh) {
                        dir = 1
                        out.add(Candle(c.openTimeMs, lastTop, p, lastTop, p, c.volume, c.isConfirmed))
                        indices.add(i)
                    }
                }
            }
        }

        return TransformedChartSeries(out, indices.toIntArray())
    }

    /**
     * Point & Figure (X / O columns).
     * Each emitted Candle represents one X (bullish: open < close) or O (bearish: open > close) column,
     * quantized to multiples of [boxSize] with [reversalBoxes] box reversal threshold.
     */
    fun computePointAndFigure(
        candles: List<Candle>,
        boxSizeOverride: Double? = null,
        reversalBoxes: Int = 3
    ): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val boxSize = (boxSizeOverride ?: estimateBrickSize(candles, multiplier = 1.0, fallbackPct = 0.004))
            .coerceAtLeast(1e-8)
        val rev = reversalBoxes.coerceIn(1, 10)
        val revDist = boxSize * rev

        val out = ArrayList<Candle>(candles.size / 2)
        val indices = ArrayList<Int>(candles.size / 2)

        fun quantDown(p: Double): Double = floor(p / boxSize) * boxSize
        fun quantUp(p: Double): Double = floor((p + boxSize * 0.999999) / boxSize) * boxSize

        var dir = 0 // 1 = X column, -1 = O column
        var colLow = quantDown(candles[0].close)
        var colHigh = colLow + boxSize
        var colStartIdx = 0
        var colTime = candles[0].openTimeMs
        var colVol = candles[0].volume

        for (i in 1 until candles.size) {
            val c = candles[i]
            val hi = c.high
            val lo = c.low
            if (dir == 0) {
                if (hi >= colLow + revDist) {
                    dir = 1
                    colHigh = quantDown(hi)
                    colStartIdx = i
                    colTime = c.openTimeMs
                    colVol += c.volume
                } else if (lo <= colHigh - revDist) {
                    dir = -1
                    colLow = quantUp(lo)
                    colStartIdx = i
                    colTime = c.openTimeMs
                    colVol += c.volume
                }
                continue
            }

            if (dir == 1) {
                val nextHigh = quantDown(hi)
                if (nextHigh > colHigh) {
                    colHigh = nextHigh
                    colVol += c.volume
                } else if (colHigh - lo >= revDist) {
                    out.add(Candle(colTime, colLow, colHigh + boxSize, colLow, colHigh, colVol, true))
                    indices.add(colStartIdx)
                    dir = -1
                    colHigh = colHigh - boxSize
                    colLow = min(colHigh - boxSize, quantUp(lo))
                    colStartIdx = i
                    colTime = c.openTimeMs
                    colVol = c.volume
                }
            } else {
                val nextLow = quantUp(lo)
                if (nextLow < colLow) {
                    colLow = nextLow
                    colVol += c.volume
                } else if (hi - colLow >= revDist) {
                    out.add(Candle(colTime, colHigh, colHigh, colLow - boxSize, colLow, colVol, true))
                    indices.add(colStartIdx)
                    dir = 1
                    colLow = colLow + boxSize
                    colHigh = max(colLow + boxSize, quantDown(hi))
                    colStartIdx = i
                    colTime = c.openTimeMs
                    colVol = c.volume
                }
            }
        }

        val lastC = candles.last()
        if (dir == 1) {
            out.add(Candle(colTime, colLow, colHigh + boxSize, colLow, colHigh, colVol, lastC.isConfirmed))
            indices.add(colStartIdx)
        } else if (dir == -1) {
            out.add(Candle(colTime, colHigh, colHigh, colLow - boxSize, colLow, colVol, lastC.isConfirmed))
            indices.add(colStartIdx)
        } else {
            out.add(lastC)
            indices.add(candles.lastIndex)
        }

        return TransformedChartSeries(
            displayCandles = out,
            sourceBarIndices = indices.toIntArray(),
            pnfBoxSize = boxSize
        )
    }

    /**
     * Range Bars: splits price action into bars of fixed or ATR-derived price range [rangeSize].
     */
    fun computeRangeBars(
        candles: List<Candle>,
        rangeSizeOverride: Double? = null
    ): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val rangeSize = (rangeSizeOverride ?: estimateBrickSize(candles, multiplier = 1.35, fallbackPct = 0.005))
            .coerceAtLeast(1e-8)
        val out = ArrayList<Candle>(candles.size)
        val indices = ArrayList<Int>(candles.size)
        val maxBars = 3000

        var barOpen = candles[0].open
        var barHigh = candles[0].high
        var barLow = candles[0].low
        var barTime = candles[0].openTimeMs
        var barVol = candles[0].volume

        for (i in candles.indices) {
            val c = candles[i]
            val pts = listOf(c.open, c.high, c.low, c.close)
            barVol += c.volume
            for (p in pts) {
                val candHigh = max(barHigh, p)
                val candLow = min(barLow, p)
                if (candHigh - candLow >= rangeSize) {
                    val isUp = p >= barOpen
                    val closeEdge = if (isUp) candLow + rangeSize else candHigh - rangeSize
                    out.add(
                        Candle(
                            openTimeMs = barTime,
                            open = barOpen,
                            high = max(candLow, closeEdge).coerceAtLeast(barOpen),
                            low = min(candHigh, closeEdge).coerceAtMost(barOpen),
                            close = closeEdge,
                            volume = barVol,
                            isConfirmed = true
                        )
                    )
                    indices.add(i)
                    if (out.size >= maxBars) {
                        return TransformedChartSeries(out, indices.toIntArray())
                    }
                    barOpen = closeEdge
                    barHigh = max(closeEdge, p)
                    barLow = min(closeEdge, p)
                    barTime = c.openTimeMs
                    barVol = 0.0
                } else {
                    barHigh = candHigh
                    barLow = candLow
                }
            }
        }

        val lastC = candles.last()
        out.add(
            Candle(
                openTimeMs = barTime,
                open = barOpen,
                high = barHigh,
                low = barLow,
                close = lastC.close,
                volume = barVol.coerceAtLeast(lastC.volume),
                isConfirmed = lastC.isConfirmed
            )
        )
        indices.add(candles.lastIndex)

        return TransformedChartSeries(out, indices.toIntArray())
    }
}
