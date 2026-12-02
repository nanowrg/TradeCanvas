package com.example.ui.chart

import com.example.model.Candle
import com.example.model.ChartType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TransformedChartSeries(
    val displayCandles: List<Candle>,
    val sourceBarIndices: IntArray? = null,
    val kagiIsYang: BooleanArray? = null
)

object ChartSeriesTransformer {

    fun transform(candles: List<Candle>, chartType: ChartType): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        return when (chartType) {
            ChartType.CANDLES,
            ChartType.HOLLOW_CANDLES,
            ChartType.OHLC_BARS,
            ChartType.LINE,
            ChartType.AREA,
            ChartType.BASELINE -> TransformedChartSeries(candles)
            ChartType.HEIKIN_ASHI -> TransformedChartSeries(computeHeikinAshi(candles))
            ChartType.RENKO -> computeRenko(candles)
            ChartType.KAGI -> computeKagi(candles)
        }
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

    fun estimateBrickSize(candles: List<Candle>, multiplier: Double = 1.15, fallbackPct: Double = 0.004): Double {
        if (candles.isEmpty()) return 1.0
        val sampleStart = (candles.size - 120).coerceAtLeast(1)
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

    fun computeRenko(candles: List<Candle>, brickSizeOverride: Double? = null): TransformedChartSeries {
        if (candles.isEmpty()) return TransformedChartSeries(emptyList())
        val brickSize = (brickSizeOverride ?: estimateBrickSize(candles, multiplier = 1.1, fallbackPct = 0.004))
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
            // Flat market fallback so chart still renders something valid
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
                    // Emit current up vertical line before turning down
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
                    // Emit current down vertical line before turning up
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

        // Flush final active vertical column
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
}
