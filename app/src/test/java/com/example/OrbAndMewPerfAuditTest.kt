package com.example

import com.example.engine.pine.CandleSeriesSnapshot
import com.example.engine.pine.MewNativeEvaluator
import com.example.engine.pine.OrbNativeEvaluator
import com.example.engine.pine.PineTechnicalLib
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin
import kotlin.random.Random

class OrbAndMewPerfAuditTest {

    private fun refPivotLow(source: DoubleArray, lbL: Int, lbR: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n) { Double.NaN }
        if (lbL < 1 || lbR < 1) return out
        for (i in (lbL + lbR) until n) {
            val p = i - lbR
            val center = source[p]
            if (center.isNaN()) continue
            var ok = true
            for (k in (p - lbL) until p) {
                val v = source[k]
                if (v.isNaN() || v < center) { ok = false; break }
            }
            if (ok) {
                for (k in (p + 1)..i) {
                    val v = source[k]
                    if (v.isNaN() || v <= center) { ok = false; break }
                }
            }
            if (ok) out[i] = center
        }
        return out
    }

    private fun refPivotHigh(source: DoubleArray, lbL: Int, lbR: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n) { Double.NaN }
        if (lbL < 1 || lbR < 1) return out
        for (i in (lbL + lbR) until n) {
            val p = i - lbR
            val center = source[p]
            if (center.isNaN()) continue
            var ok = true
            for (k in (p - lbL) until p) {
                val v = source[k]
                if (v.isNaN() || v > center) { ok = false; break }
            }
            if (ok) {
                for (k in (p + 1)..i) {
                    val v = source[k]
                    if (v.isNaN() || v >= center) { ok = false; break }
                }
            }
            if (ok) out[i] = center
        }
        return out
    }

    @Test
    fun pivotDeque_matchesNaiveReferenceWithDuplicatesAndNaNs() {
        val rng = Random(42)
        val arr = DoubleArray(600) { i ->
            when {
                i % 37 == 0 -> Double.NaN
                i % 11 == 0 -> 50.0 // force duplicate ties
                else -> rng.nextInt(0, 100).toDouble()
            }
        }
        val windows = listOf(1 to 1, 5 to 3, 2 to 8, 15 to 10)
        for ((lbL, lbR) in windows) {
            val fastLo = PineTechnicalLib.pivotLow(arr, lbL, lbR)
            val slowLo = refPivotLow(arr, lbL, lbR)
            val fastHi = PineTechnicalLib.pivotHigh(arr, lbL, lbR)
            val slowHi = refPivotHigh(arr, lbL, lbR)
            for (i in arr.indices) {
                assertTrue("pivotLow mismatch at ($lbL,$lbR) idx=$i: fast=${fastLo[i]} slow=${slowLo[i]}",
                    (fastLo[i].isNaN() && slowLo[i].isNaN()) || fastLo[i] == slowLo[i])
                assertTrue("pivotHigh mismatch at ($lbL,$lbR) idx=$i: fast=${fastHi[i]} slow=${slowHi[i]}",
                    (fastHi[i].isNaN() && slowHi[i].isNaN()) || fastHi[i] == slowHi[i])
            }
        }
    }

    @Test
    fun orbAndMew_evaluate5000BarsFastIncludingLargePivotWindow() {
        val n = 5000
        val step = 5L * 60_000L
        val start = 1_780_000_000_000L
        var price = 5000.0
        val candles = List(n) { i ->
            val delta = sin(i / 9.0) * 8.0 + (if (i % 97 == 0) 15.0 else 0.0)
            val o = price
            val c = (o + delta).coerceAtLeast(100.0)
            val h = maxOf(o, c) + 4.0
            val l = minOf(o, c) - 4.0
            price = c
            Candle(start + i * step, o, h, l, c, 1000.0)
        }
        val h1 = List(500) { i ->
            val p = 4950.0 + i * 0.1
            Candle(start - (500 - i) * 3_600_000L, p, p + 5.0, p - 5.0, p + 1.0, 5000.0)
        }
        val series = CandleSeriesSnapshot.fromCandles(candles, previous = null)
        val spMeta = SymbolMeta(ExchangeId.INDICES, "^GSPC", "SP500", "S&P 500", AssetClass.INDEX, "UTC", 0.01)
        val btcMeta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)

        val orbEval = OrbNativeEvaluator()
        val mewEval = MewNativeEvaluator()

        // Warmup JIT
        orbEval.evaluate(candles = candles, h1Candles = h1, symbolMeta = spMeta, timeframe = Timeframe.M5, overridesJson = "{}", series = series)
        mewEval.evaluate(candles = candles, symbolMeta = btcMeta, timeframe = Timeframe.M5, overridesJson = "{}", series = series)

        val t0 = System.nanoTime()
        repeat(5) {
            orbEval.evaluate(candles = candles, h1Candles = h1, symbolMeta = spMeta, timeframe = Timeframe.M5, overridesJson = "{}", series = series)
        }
        val orbAvgMs = (System.nanoTime() - t0) / 5_000_000.0

        val t1 = System.nanoTime()
        repeat(5) {
            mewEval.evaluate(candles = candles, symbolMeta = btcMeta, timeframe = Timeframe.M5, overridesJson = "{}", series = series)
        }
        val mewAvgMs = (System.nanoTime() - t1) / 5_000_000.0

        val t2 = System.nanoTime()
        mewEval.evaluate(candles = candles, symbolMeta = btcMeta, timeframe = Timeframe.M5, overridesJson = """{"lbL":"200","lbR":"100"}""", series = series)
        val mewHeavyMs = (System.nanoTime() - t2) / 1_000_000.0

        println("PERF_AUDIT: Orb(5k)=${"%.2f".format(orbAvgMs)}ms  Mew(5k)=${"%.2f".format(mewAvgMs)}ms  Mew(5k,lbL=200,lbR=100)=${"%.2f".format(mewHeavyMs)}ms")
        assertTrue("Orb too slow: ${orbAvgMs}ms", orbAvgMs < 150.0)
        assertTrue("Mew too slow: ${mewAvgMs}ms", mewAvgMs < 150.0)
        assertTrue("Mew large pivot too slow: ${mewHeavyMs}ms", mewHeavyMs < 250.0)
    }
}
