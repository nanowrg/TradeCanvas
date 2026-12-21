package com.example.engine.pine

import com.example.model.Candle

/**
 * Immutable-after-construction primitive OHLCV arrays shared across all active indicator
 * evaluators in a single evaluation pass.
 *
 * Thread safety: [fromCandles] never mutates [previous]'s arrays in place (uses copy-on-write
 * only for arrays whose values actually changed), so a snapshot can safely be shared read-only
 * across concurrent `async` indicator evaluations and retained in `PlotSeries.values`.
 */
class CandleSeriesSnapshot(
    val size: Int,
    val firstOpenMs: Long,
    val lastOpenMs: Long,
    val timeMs: LongArray,
    val open: DoubleArray,
    val high: DoubleArray,
    val low: DoubleArray,
    val close: DoubleArray,
    val volume: DoubleArray
) {
    companion object {
        private val EMPTY = CandleSeriesSnapshot(
            size = 0,
            firstOpenMs = 0L,
            lastOpenMs = 0L,
            timeMs = LongArray(0),
            open = DoubleArray(0),
            high = DoubleArray(0),
            low = DoubleArray(0),
            close = DoubleArray(0),
            volume = DoubleArray(0)
        )

        fun fromCandles(
            candles: List<Candle>,
            previous: CandleSeriesSnapshot? = null
        ): CandleSeriesSnapshot {
            val n = candles.size
            if (n == 0) return EMPTY

            val first = candles[0]
            val firstMs = first.openTimeMs
            val last = candles[n - 1]
            val lastMs = last.openTimeMs

            if (previous != null && previous.size > 0 && previous.firstOpenMs == firstMs) {
                // Fast path 1: same candle window, only the active last bar can have mutated.
                if (previous.size == n && previous.lastOpenMs == lastMs) {
                    val lastIdx = n - 1
                    val midIdx = n ushr 1
                    val structureMatches =
                        first.open == previous.open[0] &&
                            first.close == previous.close[0] &&
                            candles[midIdx].openTimeMs == previous.timeMs[midIdx] &&
                            candles[midIdx].close == previous.close[midIdx] &&
                            (n < 2 || (
                                candles[lastIdx - 1].openTimeMs == previous.timeMs[lastIdx - 1] &&
                                    candles[lastIdx - 1].open == previous.open[lastIdx - 1] &&
                                    candles[lastIdx - 1].high == previous.high[lastIdx - 1] &&
                                    candles[lastIdx - 1].low == previous.low[lastIdx - 1] &&
                                    candles[lastIdx - 1].close == previous.close[lastIdx - 1] &&
                                    candles[lastIdx - 1].volume == previous.volume[lastIdx - 1]
                                ))
                    if (structureMatches) {
                        val sameO = last.open == previous.open[lastIdx]
                        val sameH = last.high == previous.high[lastIdx]
                        val sameL = last.low == previous.low[lastIdx]
                        val sameC = last.close == previous.close[lastIdx]
                        val sameV = last.volume == previous.volume[lastIdx]
                        if (sameO && sameH && sameL && sameC && sameV) {
                            return previous
                        }
                        val o = if (sameO) previous.open else previous.open.copyOf().also { it[lastIdx] = last.open }
                        val h = if (sameH) previous.high else previous.high.copyOf().also { it[lastIdx] = last.high }
                        val l = if (sameL) previous.low else previous.low.copyOf().also { it[lastIdx] = last.low }
                        val c = if (sameC) previous.close else previous.close.copyOf().also { it[lastIdx] = last.close }
                        val v = if (sameV) previous.volume else previous.volume.copyOf().also { it[lastIdx] = last.volume }
                        return CandleSeriesSnapshot(n, firstMs, lastMs, previous.timeMs, o, h, l, c, v)
                    }
                }

                // Fast path 2: single new candle appended; finalize previous last bar & append new bar via arraycopy.
                if (n == previous.size + 1) {
                    val prevLastIdx = previous.size - 1
                    val prevLast = candles[prevLastIdx]
                    val midIdx = prevLastIdx ushr 1
                    val structureMatches =
                        prevLast.openTimeMs == previous.lastOpenMs &&
                            first.open == previous.open[0] &&
                            first.close == previous.close[0] &&
                            candles[midIdx].openTimeMs == previous.timeMs[midIdx] &&
                            candles[midIdx].close == previous.close[midIdx]
                    if (structureMatches) {
                        val timeMs = previous.timeMs.copyOf(n).also { it[prevLastIdx + 1] = lastMs }
                        val o = previous.open.copyOf(n).also {
                            it[prevLastIdx] = prevLast.open
                            it[prevLastIdx + 1] = last.open
                        }
                        val h = previous.high.copyOf(n).also {
                            it[prevLastIdx] = prevLast.high
                            it[prevLastIdx + 1] = last.high
                        }
                        val l = previous.low.copyOf(n).also {
                            it[prevLastIdx] = prevLast.low
                            it[prevLastIdx + 1] = last.low
                        }
                        val c = previous.close.copyOf(n).also {
                            it[prevLastIdx] = prevLast.close
                            it[prevLastIdx + 1] = last.close
                        }
                        val v = previous.volume.copyOf(n).also {
                            it[prevLastIdx] = prevLast.volume
                            it[prevLastIdx + 1] = last.volume
                        }
                        return CandleSeriesSnapshot(n, firstMs, lastMs, timeMs, o, h, l, c, v)
                    }
                }
            }

            // Full single-pass extraction into contiguous primitive arrays.
            val timeMs = LongArray(n)
            val open = DoubleArray(n)
            val high = DoubleArray(n)
            val low = DoubleArray(n)
            val close = DoubleArray(n)
            val volume = DoubleArray(n)
            for (i in 0 until n) {
                val c = candles[i]
                timeMs[i] = c.openTimeMs
                open[i] = c.open
                high[i] = c.high
                low[i] = c.low
                close[i] = c.close
                volume[i] = c.volume
            }
            return CandleSeriesSnapshot(n, firstMs, lastMs, timeMs, open, high, low, close, volume)
        }
    }
}
