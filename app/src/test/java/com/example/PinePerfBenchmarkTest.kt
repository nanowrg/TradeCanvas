package com.example

import com.example.engine.pine.CandleSeriesSnapshot
import com.example.engine.pine.DoubleRingBuffer
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PineTechnicalLib
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

class PinePerfBenchmarkTest {

    @Test
    fun doubleRingBufferSmaMatchesNaiveWithEvictionsAndNaNs() {
        val buf = DoubleRingBuffer(initialCap = 4)
        val len = 4
        val seq = listOf(1.0, 2.0, 3.0, 4.0, 5.0, Double.NaN, 7.0, 8.0, 9.0, 10.0, 11.0, 12.0)
        val hist = mutableListOf<Double>()
        for (v in seq) {
            hist.add(v)
            buf.push(v, maxKeep = len)
            val actual = buf.sma(len)
            val expected = if (hist.size < len) {
                Double.NaN
            } else {
                val win = hist.takeLast(len)
                if (win.any { it.isNaN() }) Double.NaN else win.average()
            }
            if (expected.isNaN()) {
                assertTrue("Expected NaN for ${winOrSize(hist)}", actual.isNaN())
            } else {
                assertEquals(expected, actual, 1e-9)
            }
        }
    }

    private fun winOrSize(hist: List<Double>): String = hist.takeLast(4).toString()

    @Test
    fun mfiSlidingWindowMatchesDirectFormula() {
        val n = 60
        val high = DoubleArray(n) { 105.0 + sin(it * 0.4) * 5.0 }
        val low = DoubleArray(n) { 95.0 + sin(it * 0.4) * 5.0 }
        val close = DoubleArray(n) { 100.0 + sin(it * 0.5) * 4.0 }
        val vol = DoubleArray(n) { 100.0 + (it % 7) * 15.0 }
        val length = 14

        val actual = PineTechnicalLib.mfi(high, low, close, vol, length)
        val tp = DoubleArray(n) { i -> (high[i] + low[i] + close[i]) / 3.0 }
        for (i in length until n) {
            var pSum = 0.0
            var nSum = 0.0
            for (k in (i - length + 1)..i) {
                val mf = tp[k] * vol[k]
                if (tp[k] > tp[k - 1]) pSum += mf
                else if (tp[k] < tp[k - 1]) nSum += mf
            }
            val expected = if (nSum <= 1e-12) 100.0 else 100.0 - (100.0 / (1.0 + pSum / nSum))
            assertTrue("Mismatch at $i: expected=$expected actual=${actual[i]}", abs(expected - actual[i]) < 1e-9)
        }
    }

    @Test
    fun pineBlockRuntimeRespectsCooperativeCancellation() {
        val baseTs = 1_700_000_000_000L
        val candles = List(500) { i ->
            val p = 60_000.0 + sin(i * 0.1) * 100.0
            Candle(baseTs + i * 300_000L, p, p + 10.0, p - 10.0, p + 2.0, 100.0)
        }
        val snap = CandleSeriesSnapshot.fromCandles(candles)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTCUSDT", "BTC Perpetual", AssetClass.CRYPTO, "UTC", 0.1)
        val script = """
            //@version=6
            indicator("Cancel Test", overlay=true)
            sum = 0.0
            for i = 0 to 10
                sum := sum + close[i]
            plot(sum / 11.0, color=color.lime)
        """.trimIndent()

        var checks = 0
        try {
            PineInterpreter().evaluate(
                scriptId = "cancel_test",
                source = script,
                candles = candles,
                symbolMeta = meta,
                timeframe = Timeframe.M5,
                overridesJson = "{}",
                series = snap,
                isCancelled = {
                    checks++
                    checks >= 2
                }
            )
            fail("Expected CancellationException when isCancelled returns true")
        } catch (_: CancellationException) {
            assertTrue(checks >= 2)
        }
    }
}
