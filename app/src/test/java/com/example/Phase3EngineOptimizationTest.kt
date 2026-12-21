package com.example

import com.example.engine.pine.CandleSeriesSnapshot
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.MewEvoEvaluator
import com.example.engine.pine.MewEvoSource
import com.example.engine.pine.NativeIndicatorEvaluator
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PineTechnicalLib
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class Phase3EngineOptimizationTest {

    private fun sampleCandles(count: Int, tfMs: Long = 300_000L): List<Candle> {
        val out = ArrayList<Candle>(count)
        var price = 50_000.0
        val start = 1_700_000_000_000L
        for (i in 0 until count) {
            val delta = sin(i / 5.0) * 180.0 + ((i * 7) % 19 - 9) * 14.0
            val open = price
            val close = (price + delta).coerceAtLeast(500.0)
            val high = maxOf(open, close) + 60.0 + (i % 7) * 9.0
            val low = minOf(open, close) - 60.0 - (i % 5) * 11.0
            out.add(Candle(start + i * tfMs, open, high, low, close, 100.0 + (i % 43) * 5.0, isConfirmed = true))
            price = close
        }
        return out
    }

    private fun referenceRsi(close: DoubleArray, length: Int): DoubleArray {
        val n = close.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n <= length) return out
        val gains = DoubleArray(n) { Double.NaN }
        val losses = DoubleArray(n) { Double.NaN }
        for (i in 1 until n) {
            val diff = close[i] - close[i - 1]
            if (!diff.isNaN()) {
                gains[i] = max(diff, 0.0)
                losses[i] = max(-diff, 0.0)
            }
        }
        val avgGain = PineTechnicalLib.rma(gains, length)
        val avgLoss = PineTechnicalLib.rma(losses, length)
        for (i in 0 until n) {
            val g = avgGain[i]
            val l = avgLoss[i]
            if (!g.isNaN() && !l.isNaN()) {
                out[i] = when {
                    l == 0.0 -> 100.0
                    g == 0.0 -> 0.0
                    else -> 100.0 - (100.0 / (1.0 + g / l))
                }
            }
        }
        return out
    }

    private fun referenceAtr(high: DoubleArray, low: DoubleArray, close: DoubleArray, length: Int): DoubleArray {
        val n = close.size
        val tr = DoubleArray(n) { Double.NaN }
        for (i in 0 until n) {
            tr[i] = if (i == 0) {
                high[i] - low[i]
            } else {
                max(high[i] - low[i], max(abs(high[i] - close[i - 1]), abs(low[i] - close[i - 1])))
            }
        }
        return PineTechnicalLib.rma(tr, length)
    }

    private fun referenceHighest(source: DoubleArray, length: Int): DoubleArray {
        val out = DoubleArray(source.size) { Double.NaN }
        if (length <= 0) return out
        for (i in source.indices) {
            if (i < length - 1) continue
            var m = Double.NEGATIVE_INFINITY
            var valid = true
            for (k in (i - length + 1)..i) {
                if (source[k].isNaN()) {
                    valid = false
                    break
                }
                m = max(m, source[k])
            }
            if (valid) out[i] = m
        }
        return out
    }

    private fun referenceLowest(source: DoubleArray, length: Int): DoubleArray {
        val out = DoubleArray(source.size) { Double.NaN }
        if (length <= 0) return out
        for (i in source.indices) {
            if (i < length - 1) continue
            var m = Double.POSITIVE_INFINITY
            var valid = true
            for (k in (i - length + 1)..i) {
                if (source[k].isNaN()) {
                    valid = false
                    break
                }
                m = min(m, source[k])
            }
            if (valid) out[i] = m
        }
        return out
    }

    private fun assertDoubleArraysBitEqual(expected: DoubleArray, actual: DoubleArray) {
        assertEquals("Array length mismatch", expected.size, actual.size)
        for (i in expected.indices) {
            val e = expected[i]
            val a = actual[i]
            if (e.isNaN()) {
                assertEquals("Expected NaN at $i", true, a.isNaN())
            } else {
                assertEquals("Mismatch at $i", e, a, 1e-12)
            }
        }
    }

    @Test
    fun optimizedTechnicalLib_matchesReferenceFormulasExactly() {
        val candles = sampleCandles(180)
        val snap = CandleSeriesSnapshot.fromCandles(candles)
        val closeWithNans = snap.close.copyOf().also {
            it[10] = Double.NaN
            it[45] = Double.NaN
            it[46] = Double.NaN
        }
        val highWithNans = snap.high.copyOf().also { it[22] = Double.NaN }
        val lowWithNans = snap.low.copyOf().also { it[22] = Double.NaN }

        // RSI: normal, NaN-injected, monotonic up, monotonic down, flat, short
        assertDoubleArraysBitEqual(referenceRsi(snap.close, 14), PineTechnicalLib.rsi(snap.close, 14))
        assertDoubleArraysBitEqual(referenceRsi(closeWithNans, 14), PineTechnicalLib.rsi(closeWithNans, 14))
        val up = DoubleArray(40) { 100.0 + it }
        val down = DoubleArray(40) { 200.0 - it }
        val flat = DoubleArray(40) { 150.0 }
        assertDoubleArraysBitEqual(referenceRsi(up, 14), PineTechnicalLib.rsi(up, 14))
        assertDoubleArraysBitEqual(referenceRsi(down, 14), PineTechnicalLib.rsi(down, 14))
        assertDoubleArraysBitEqual(referenceRsi(flat, 14), PineTechnicalLib.rsi(flat, 14))
        assertDoubleArraysBitEqual(referenceRsi(DoubleArray(5) { it.toDouble() }, 14), PineTechnicalLib.rsi(DoubleArray(5) { it.toDouble() }, 14))

        // ATR: normal & NaN-injected
        assertDoubleArraysBitEqual(referenceAtr(snap.high, snap.low, snap.close, 14), PineTechnicalLib.atr(snap.high, snap.low, snap.close, 14))
        assertDoubleArraysBitEqual(referenceAtr(highWithNans, lowWithNans, closeWithNans, 14), PineTechnicalLib.atr(highWithNans, lowWithNans, closeWithNans, 14))

        // Highest & Lowest monotonic deque vs sliding window (including NaN resets & len=1)
        for (len in listOf(1, 5, 20, 52)) {
            assertDoubleArraysBitEqual(referenceHighest(snap.high, len), PineTechnicalLib.highest(snap.high, len))
            assertDoubleArraysBitEqual(referenceLowest(snap.low, len), PineTechnicalLib.lowest(snap.low, len))
            assertDoubleArraysBitEqual(referenceHighest(closeWithNans, len), PineTechnicalLib.highest(closeWithNans, len))
            assertDoubleArraysBitEqual(referenceLowest(closeWithNans, len), PineTechnicalLib.lowest(closeWithNans, len))
        }

        // HMA
        val half = PineTechnicalLib.wma(snap.close, 8)
        val full = PineTechnicalLib.wma(snap.close, 16)
        val diff = DoubleArray(snap.size) { i -> if (half[i].isNaN() || full[i].isNaN()) Double.NaN else 2.0 * half[i] - full[i] }
        val refHma = PineTechnicalLib.wma(diff, sqrt(16.0).roundToInt())
        assertDoubleArraysBitEqual(refHma, PineTechnicalLib.hma(snap.close, 16))

        // MACD
        val fast = PineTechnicalLib.ema(snap.close, 12)
        val slow = PineTechnicalLib.ema(snap.close, 26)
        val refMacd = DoubleArray(snap.size) { i -> if (fast[i].isNaN() || slow[i].isNaN()) Double.NaN else fast[i] - slow[i] }
        val refSig = PineTechnicalLib.ema(refMacd, 9)
        val refHist = DoubleArray(snap.size) { i -> if (refMacd[i].isNaN() || refSig[i].isNaN()) Double.NaN else refMacd[i] - refSig[i] }
        val (m, s, h) = PineTechnicalLib.macd(snap.close, 12, 26, 9)
        assertDoubleArraysBitEqual(refMacd, m)
        assertDoubleArraysBitEqual(refSig, s)
        assertDoubleArraysBitEqual(refHist, h)

        // CMF ring buffer
        val refCmf = DoubleArray(snap.size) { Double.NaN }
        for (i in 19 until snap.size) {
            var sm = 0.0
            var sv = 0.0
            for (k in (i - 19)..i) {
                val r = snap.high[k] - snap.low[k]
                val mfm = if (r > 1e-12) ((snap.close[k] - snap.low[k]) - (snap.high[k] - snap.close[k])) / r else 0.0
                val v = if (snap.volume[k].isNaN() || snap.volume[k] < 0.0) 0.0 else snap.volume[k]
                sm += mfm * v
                sv += v
            }
            refCmf[i] = if (sv > 1e-12) (sm / sv).coerceIn(-1.0, 1.0) else 0.0
        }
        assertDoubleArraysBitEqual(refCmf, PineTechnicalLib.cmf(snap.high, snap.low, snap.close, snap.volume, 20))
    }

    @Test
    fun candleSeriesSnapshot_copyOnWriteAndAppendFastPathsPreserveIntegrity() {
        val base = sampleCandles(100)
        val snap1 = CandleSeriesSnapshot.fromCandles(base)
        assertEquals(100, snap1.size)
        for (i in base.indices) {
            assertEquals(base[i].openTimeMs, snap1.timeMs[i])
            assertEquals(base[i].open, snap1.open[i], 0.0)
            assertEquals(base[i].high, snap1.high[i], 0.0)
            assertEquals(base[i].low, snap1.low[i], 0.0)
            assertEquals(base[i].close, snap1.close[i], 0.0)
            assertEquals(base[i].volume, snap1.volume[i], 0.0)
        }

        // Identical list returns exact same snapshot instance
        val snapSame = CandleSeriesSnapshot.fromCandles(base, snap1)
        assertSame(snap1, snapSame)

        // Updating only last bar close & high reuses timeMs/open/low/volume arrays and never mutates snap1
        val last = base.last()
        val oldClose = last.close
        val updatedList = base.dropLast(1) + last.copy(high = last.high + 25.0, close = last.close + 15.0)
        val snap2 = CandleSeriesSnapshot.fromCandles(updatedList, snap1)
        assertNotSame(snap1, snap2)
        assertSame(snap1.timeMs, snap2.timeMs)
        assertSame(snap1.open, snap2.open)
        assertSame(snap1.low, snap2.low)
        assertSame(snap1.volume, snap2.volume)
        assertEquals(oldClose, snap1.close.last(), 0.0)
        assertEquals(oldClose + 15.0, snap2.close.last(), 0.0)

        // Appending one new bar preserves all historical values
        val nextBar = Candle(last.openTimeMs + 300_000L, oldClose + 15.0, oldClose + 40.0, oldClose, oldClose + 20.0, 222.0, false)
        val appendedList = updatedList + nextBar
        val snap3 = CandleSeriesSnapshot.fromCandles(appendedList, snap2)
        assertEquals(101, snap3.size)
        assertEquals(nextBar.openTimeMs, snap3.timeMs[100])
        assertEquals(nextBar.close, snap3.close[100], 0.0)
        assertEquals(snap2.close[99], snap3.close[99], 0.0)
        assertEquals(snap2.close[0], snap3.close[0], 0.0)

        // Mutating a mid candle forces clean rebuild
        val patchedList = base.toMutableList()
        patchedList[50] = patchedList[50].copy(close = patchedList[50].close + 999.0)
        val snap4 = CandleSeriesSnapshot.fromCandles(patchedList, snap1)
        assertNotSame(snap1.close, snap4.close)
        assertEquals(patchedList[50].close, snap4.close[50], 0.0)
    }

    @Test
    fun evaluators_produceIdenticalOutputWithSharedSeriesSnapshot() {
        val candles = sampleCandles(240)
        val h1 = sampleCandles(160, tfMs = 3_600_000L)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)
        val shared = CandleSeriesSnapshot.fromCandles(candles)

        // Mew Evo equivalence
        val mew = MewEvoEvaluator()
        val mewA = mew.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1, meta, Timeframe.M5, "{}", series = null)
        val mewB = mew.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1, meta, Timeframe.M5, "{}", series = shared)
        assertEquals(mewA.overlayPlots.size, mewB.overlayPlots.size)
        assertEquals(mewA.subpanePlots.size, mewB.subpanePlots.size)
        mewA.overlayPlots.indices.forEach { i -> assertDoubleArraysBitEqual(mewA.overlayPlots[i].values, mewB.overlayPlots[i].values) }
        mewA.subpanePlots.indices.forEach { i -> assertDoubleArraysBitEqual(mewA.subpanePlots[i].values, mewB.subpanePlots[i].values) }
        assertEquals(mewA.lines.size, mewB.lines.size)
        assertEquals(mewA.boxes.size, mewB.boxes.size)
        assertEquals(mewA.labels.size, mewB.labels.size)

        // All 11 Native indicators equivalence
        IndicatorCatalog.allIndicators
            .filter { NativeIndicatorEvaluator.isNativeIndicator(it.id) }
            .forEach { spec ->
                val a = NativeIndicatorEvaluator.evaluate(spec.id, spec.title, candles, Timeframe.M5, "{}", series = null)!!
                val b = NativeIndicatorEvaluator.evaluate(spec.id, spec.title, candles, Timeframe.M5, "{}", series = shared)!!
                assertEquals(spec.id, a.scriptTitle, b.scriptTitle)
                assertEquals(a.overlayPlots.size, b.overlayPlots.size)
                assertEquals(a.subpanePlots.size, b.subpanePlots.size)
                a.overlayPlots.indices.forEach { i -> assertDoubleArraysBitEqual(a.overlayPlots[i].values, b.overlayPlots[i].values) }
                a.subpanePlots.indices.forEach { i -> assertDoubleArraysBitEqual(a.subpanePlots[i].values, b.subpanePlots[i].values) }
                assertEquals(a.boxes.size, b.boxes.size)
                assertEquals(a.lines.size, b.lines.size)
                assertEquals(a.labels.size, b.labels.size)
                assertEquals(a.tables.size, b.tables.size)
            }

        // PineInterpreter + BlockRuntime equivalence
        val interpreter = PineInterpreter()
        val pA = interpreter.evaluate("ema_rsi", MewEvoSource.SAMPLE_EMA_RIBBON_RSI, candles, meta, Timeframe.M5, "{}", series = null)
        val pB = interpreter.evaluate("ema_rsi", MewEvoSource.SAMPLE_EMA_RIBBON_RSI, candles, meta, Timeframe.M5, "{}", series = shared)
        assertEquals(pA.overlayPlots.size, pB.overlayPlots.size)
        pA.overlayPlots.indices.forEach { i -> assertDoubleArraysBitEqual(pA.overlayPlots[i].values, pB.overlayPlots[i].values) }
        assertArrayEquals(pA.subpanePlots[0].values, pB.subpanePlots[0].values, 1e-12)
    }
}
