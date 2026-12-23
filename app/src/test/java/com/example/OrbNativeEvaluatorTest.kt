package com.example

import androidx.compose.ui.graphics.Color
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.OrbNativeEvaluator
import com.example.engine.pine.PineInputType
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.chart.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime

class OrbNativeEvaluatorTest {

    private fun meta(
        symbol: String,
        assetClass: AssetClass = AssetClass.INDEX,
        description: String = ""
    ) = SymbolMeta(
        exchange = if (assetClass == AssetClass.INDEX) ExchangeId.INDICES else ExchangeId.BITGET_FUTURES,
        symbol = symbol,
        displayName = symbol,
        description = description,
        assetClass = assetClass,
        timezone = "UTC",
        minTick = 0.01
    )

    private fun utcMs(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun detectIndex_matchesGlobalIndicesAndExcludesGoldAndVix() {
        val sp = OrbNativeEvaluator.detectIndex(meta("^GSPC"))
        assertTrue(sp.isMatched)
        assertFalse(sp.isExcluded)
        assertEquals("SP NY", sp.sessionLabel)
        assertEquals(9, sp.openH)
        assertEquals(30, sp.openM)

        val ndx = OrbNativeEvaluator.detectIndex(meta("^NDX"))
        assertTrue(ndx.isMatched)
        assertEquals("NQ NY", ndx.sessionLabel)

        val dax = OrbNativeEvaluator.detectIndex(meta("^GDAXI"))
        assertTrue(dax.isMatched)
        assertEquals("DAX BER", dax.sessionLabel)

        val ftse = OrbNativeEvaluator.detectIndex(meta("^FTSE"))
        assertTrue(ftse.isMatched)
        assertEquals("FTSE LON", ftse.sessionLabel)

        val ni225 = OrbNativeEvaluator.detectIndex(meta("NI225"))
        assertTrue(ni225.isMatched)
        assertEquals("JP225 TKY", ni225.sessionLabel)

        val hsi = OrbNativeEvaluator.detectIndex(meta("HSI"))
        assertTrue(hsi.isMatched)
        assertEquals("HSI HK", hsi.sessionLabel)

        val asx = OrbNativeEvaluator.detectIndex(meta("AXJO"))
        assertTrue(asx.isMatched)
        assertEquals("ASX SYD", asx.sessionLabel)

        val gold = OrbNativeEvaluator.detectIndex(meta("XAUUSDT", assetClass = AssetClass.CRYPTO, description = "Gold Perpetual"))
        assertTrue(gold.isExcluded)

        val vix = OrbNativeEvaluator.detectIndex(meta("^VIX", assetClass = AssetClass.INDEX, description = "CBOE Volatility Index"))
        assertTrue(vix.isExcluded)

        val btc = OrbNativeEvaluator.detectIndex(meta("BTCUSDT", assetClass = AssetClass.CRYPTO))
        assertFalse(btc.isMatched)
        assertFalse(btc.isExcluded)
    }

    @Test
    fun dstHelpers_andCivilFromDays_handleBoundaryDates() {
        // 2026-03-08 is the 2nd Sunday of March (US DST starts at 07:00 UTC)
        val march8Days = utcMs(2026, 3, 8, 12, 0) / 86_400_000L
        val cal = OrbNativeEvaluator.civilFromDays(march8Days)
        assertEquals(2026, cal[0])
        assertEquals(3, cal[1])
        assertEquals(8, cal[2])
        assertEquals(0, cal[3]) // Sunday

        assertFalse(OrbNativeEvaluator.isUsDst(3, 8, 0, 6))
        assertTrue(OrbNativeEvaluator.isUsDst(3, 8, 0, 7))
        // 2026-11-01 is the 1st Sunday of November (US DST ends at 06:00 UTC)
        assertTrue(OrbNativeEvaluator.isUsDst(11, 1, 0, 5))
        assertFalse(OrbNativeEvaluator.isUsDst(11, 1, 0, 6))

        // EU DST starts last Sunday of March (2026-03-29) at 01:00 UTC
        assertFalse(OrbNativeEvaluator.isEuDst(3, 29, 0, 0))
        assertTrue(OrbNativeEvaluator.isEuDst(3, 29, 0, 1))
        // EU DST ends last Sunday of October (2026-10-25) at 01:00 UTC
        assertTrue(OrbNativeEvaluator.isEuDst(10, 25, 0, 0))
        assertFalse(OrbNativeEvaluator.isEuDst(10, 25, 0, 1))

        // AU DST (Southern hemisphere): active Nov..Mar, ends 1st Sunday of April
        assertTrue(OrbNativeEvaluator.isAuDst(1, 15, 4))
        assertFalse(OrbNativeEvaluator.isAuDst(6, 15, 1))
        assertTrue(OrbNativeEvaluator.isAuDst(10, 4, 0))
        assertFalse(OrbNativeEvaluator.isAuDst(4, 5, 0))
    }

    @Test
    fun evaluate_runsFullLongBreakoutWinLifecycleWithEma200H1AndAlerts() {
        val evaluator = OrbNativeEvaluator()
        val symbol = meta("^GSPC")

        // Use 2026-06-15 (EDT = UTC-4). SP NY open 09:30 EDT = 13:30 UTC; ORB 09:30-10:00 EDT = 13:30-14:00 UTC.
        val bars = mutableListOf<Candle>()
        val start = utcMs(2026, 6, 15, 12, 0)
        val step = 5L * 60_000L
        var i = 0
        // Pre-open flat bars (18 bars -> 12:00..13:25 UTC)
        repeat(18) {
            bars += Candle(start + i * step, 5000.0, 5002.0, 4998.0, 5000.0, 100.0)
            i++
        }
        // ORB window 13:30..13:55 UTC (6 bars), range [4985, 5005] -> box height = 20 (0.40% amp, inside [0.25%, 0.90%])
        val orbPrices = listOf(4995.0, 5002.0, 4988.0, 5004.0, 4986.0, 5000.0)
        orbPrices.forEach { c ->
            bars += Candle(start + i * step, 4995.0, 5005.0, 4985.0, c, 200.0)
            i++
        }
        // 14:00 UTC breakout candle closing above 5005 (target = 5005+20 = 5025, stop = 4985)
        bars += Candle(start + i * step, 5002.0, 5012.0, 5001.0, 5010.0, 500.0)
        i++
        // 14:05 UTC continuation hitting 1:1 target 5025
        bars += Candle(start + i * step, 5010.0, 5028.0, 5009.0, 5026.0, 600.0)
        i++

        // 220 synthetic 1H bars leading up to the session so EMA 200 1H is non-NaN
        val h1Start = utcMs(2026, 6, 1, 0, 0)
        val h1Bars = (0 until 220).map { idx ->
            val t = h1Start + idx * 3_600_000L
            Candle(t, 4980.0 + idx * 0.1, 4982.0 + idx * 0.1, 4978.0 + idx * 0.1, 4981.0 + idx * 0.1, 1000.0)
        }

        val model = evaluator.evaluate(
            scriptId = OrbNativeEvaluator.ORB_ID,
            scriptTitle = OrbNativeEvaluator.ORB_TITLE,
            candles = bars,
            h1Candles = h1Bars,
            symbolMeta = symbol,
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )

        assertTrue("Expected ORB box", model.boxes.isNotEmpty())
        assertTrue("Expected 4 active extension lines before timeout", model.lines.size == 4)
        assertTrue("Expected WIN label", model.labels.any { it.text.contains("WIN", ignoreCase = true) })
        assertTrue("Expected LONG breakout alert", model.alertTriggers.any { it.title.contains("LONG breakout") })
        assertEquals(1, model.mewStats?.winCount)
        assertEquals(0, model.mewStats?.loseCount)
        assertEquals(true, model.mewStats?.isOrbIndex)
        assertNotNull("Expected EMA 200 1H value", model.mewStats?.latestEma200H1Value)
        assertEquals(1, model.overlayPlots.size)

        // Extend bars past 120 minutes after ORB end (14:00 + 125m = 16:05 UTC) and confirm extension lines clear
        val lastBarTime = bars.last().openTimeMs
        val extraBars = (1..26).map { k ->
            val t = lastBarTime + k * step
            Candle(t, 5020.0, 5021.0, 5019.0, 5020.0, 100.0)
        }
        val afterTimeout = evaluator.evaluate(
            scriptId = OrbNativeEvaluator.ORB_ID,
            scriptTitle = OrbNativeEvaluator.ORB_TITLE,
            candles = bars + extraBars,
            h1Candles = h1Bars,
            symbolMeta = symbol,
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )
        assertTrue(
            "Expected extension lines cleared after 120m timeout, got ${afterTimeout.lines.size}",
            afterTimeout.lines.isEmpty()
        )
    }

    @Test
    fun evaluate_respectsCustomColorWindowAndForceShowOverrides() {
        val evaluator = OrbNativeEvaluator()
        val btc = meta("BTCUSDT", assetClass = AssetClass.CRYPTO)

        // Default: BTCUSDT is disabled
        val start = utcMs(2026, 6, 15, 13, 0)
        val step = 5L * 60_000L
        val bars = (0 until 30).map { i ->
            val inWindow = i in 6..11
            val h = if (inWindow) 105.0 else 101.0
            val l = if (inWindow) 95.0 else 99.0
            val c = if (i == 12) 108.0 else 100.0
            Candle(start + i * step, 100.0, h, l, c, 100.0)
        }

        val disabled = evaluator.evaluate(
            scriptId = OrbNativeEvaluator.ORB_ID,
            scriptTitle = OrbNativeEvaluator.ORB_TITLE,
            candles = bars,
            h1Candles = emptyList(),
            symbolMeta = btc,
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )
        assertEquals(false, disabled.mewStats?.isOrbIndex)
        assertTrue(disabled.boxes.isEmpty())

        // Forced with manual UTC window (13:30-14:00), custom colors, width 4, EMA 200 off
        val overrides = """
            {
              "forceShow": "true",
              "useAutoSession": "false",
              "hStart": "13",
              "mStart": "30",
              "hEnd": "14",
              "mEnd": "0",
              "tzOffsetManual": "0",
              "boxWidth": "4",
              "longBorder": "#FF00E676",
              "longBg": "#4000E676",
              "showEma200": "false"
            }
        """.trimIndent()

        val forced = evaluator.evaluate(
            scriptId = OrbNativeEvaluator.ORB_ID,
            scriptTitle = OrbNativeEvaluator.ORB_TITLE,
            candles = bars,
            h1Candles = emptyList(),
            symbolMeta = btc,
            timeframe = Timeframe.M5,
            overridesJson = overrides
        )
        assertEquals(true, forced.mewStats?.isOrbIndex)
        assertTrue("Expected ORB box when forceShow=true", forced.boxes.isNotEmpty())
        assertEquals(4, forced.boxes.last().borderWidth)
        assertEquals(Color(0xFF00E676L), forced.boxes.last().borderColor)
        assertTrue("Expected EMA 200 hidden when showEma200=false", forced.overlayPlots.isEmpty())
    }

    @Test
    fun orbMetadata_replacesMewEvoInCatalogAndTemplatesAndExposesColorInputs() {
        val colorInputs = OrbNativeEvaluator.INPUT_DEFS.filter { it.type is PineInputType.ColorInput }
        assertTrue("Expected editable ColorInput entries", colorInputs.size >= 15)
        assertEquals(29, OrbNativeEvaluator.INPUT_DEFS.size)

        val catalogEntry = IndicatorCatalog.allIndicators.firstOrNull { it.id == OrbNativeEvaluator.ORB_ID }
        assertNotNull("Expected Orb in IndicatorCatalog", catalogEntry)
        assertEquals("Orb", catalogEntry?.title)
        assertTrue(IndicatorCatalog.allIndicators.none { it.id == "builtin_mew_evo_v4" })

        val proTpl = BuiltInTemplates.indicatorTemplates.firstOrNull { it.id == "ind_tpl_mew_pro" }
        assertNotNull(proTpl)
        assertTrue(proTpl!!.indicatorIds.contains(OrbNativeEvaluator.ORB_ID))
        assertFalse(proTpl.indicatorIds.contains("builtin_mew_evo_v4"))
    }
}
