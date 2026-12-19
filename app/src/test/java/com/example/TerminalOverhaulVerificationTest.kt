package com.example

import com.example.data.network.MarketDataRepository
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.model.allKnownTimeframeSpecs
import com.example.model.parseCustomTimeframe
import com.example.model.resolveTimeframeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalOverhaulVerificationTest {

    @Test
    fun parseCustomTimeframe_validatesNormalizesAndRejectsInvalidValues() {
        val m7 = parseCustomTimeframe("7m")
        assertNotNull(m7)
        assertEquals("7m", m7!!.code)
        assertEquals(7, m7.minutes)
        assertEquals(7L * 60_000L, m7.ms)
        assertTrue(m7.isCustom)

        val h3 = parseCustomTimeframe(" 3H ")
        assertNotNull(h3)
        assertEquals("3h", h3!!.code)
        assertEquals("3h", h3.label)
        assertEquals(180, h3.minutes)
        assertTrue(h3.isCustom)

        val d2 = parseCustomTimeframe("2d")
        assertNotNull(d2)
        assertEquals("2d", d2!!.code)
        assertEquals("2D", d2.label)
        assertEquals(2880, d2.minutes)
        assertTrue(d2.isCustom)

        // Built-in timeframe resolves to non-custom spec
        val builtIn15m = parseCustomTimeframe("15m")
        assertNotNull(builtIn15m)
        assertFalse(builtIn15m!!.isCustom)

        assertNull(parseCustomTimeframe(""))
        assertNull(parseCustomTimeframe("0m"))
        assertNull(parseCustomTimeframe("9999m"))
        assertNull(parseCustomTimeframe("10y"))
        assertNull(parseCustomTimeframe("abc"))
    }

    @Test
    fun allKnownTimeframeSpecs_mergesAndSortsBuiltInAndCustomTimeframes() {
        val specs = allKnownTimeframeSpecs(listOf("7m", "15m", "3h", "7m", "bad"))
        val codes = specs.map { it.code }
        assertTrue(codes.contains("7m"))
        assertTrue(codes.contains("3h"))
        assertEquals(1, codes.count { it == "7m" })
        assertEquals(1, codes.count { it == "15m" })
        assertEquals(specs.map { it.minutes }.sorted(), specs.map { it.minutes })
        assertEquals("7m", resolveTimeframeSpec("7m").code)
        assertEquals(Timeframe.M5.code, resolveTimeframeSpec("invalid").code)
    }

    @Test
    fun resampleCandles_aggregatesOhlcvForCustomInterval() {
        val baseMs = 60_000L
        val targetMs = 3L * 60_000L
        val t0 = 1_700_000_040_000L - (1_700_000_040_000L % targetMs)
        val input = listOf(
            Candle(t0, 100.0, 105.0, 99.0, 103.0, 10.0, true),
            Candle(t0 + baseMs, 103.0, 109.0, 101.0, 104.0, 20.0, true),
            Candle(t0 + 2 * baseMs, 104.0, 106.0, 97.0, 98.0, 15.0, true)
        )

        val out = MarketDataRepository.resampleCandles(
            baseCandles = input,
            targetMs = targetMs,
            baseMs = baseMs,
            nowMs = t0 + targetMs + 1_000L
        )
        assertEquals(1, out.size)
        val bar = out.first()
        assertEquals(t0, bar.openTimeMs)
        assertEquals(100.0, bar.open, 1e-6)
        assertEquals(109.0, bar.high, 1e-6)
        assertEquals(97.0, bar.low, 1e-6)
        assertEquals(98.0, bar.close, 1e-6)
        assertEquals(45.0, bar.volume, 1e-6)
        assertTrue(bar.isConfirmed)
    }
}
