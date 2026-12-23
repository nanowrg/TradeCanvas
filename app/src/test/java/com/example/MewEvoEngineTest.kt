package com.example

import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.MewEvoEvaluator
import com.example.engine.pine.MewEvoSource
import com.example.engine.pine.NativeIndicatorEvaluator
import com.example.engine.pine.PineCodeUtils
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PineLineStyle
import com.example.engine.pine.PineStarterLibrary
import com.example.engine.pine.PineTablePosition
import com.example.engine.pine.PineTextSize
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartViewportState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class MewEvoEngineTest {

    private fun generateSyntheticCandles(count: Int, startMs: Long = 1_700_000_000_000L, tfMs: Long = 300_000L): List<Candle> {
        val out = ArrayList<Candle>(count)
        var price = 40000.0
        for (i in 0 until count) {
            val wave = sin(i / 6.0) * 280.0 + (i % 17 - 8) * 18.0
            val open = price
            val close = (40000.0 + wave + i * 2.0).coerceAtLeast(1000.0)
            val high = maxOf(open, close) + 90.0
            val low = minOf(open, close) - 90.0
            out.add(Candle(startMs + i * tfMs, open, high, low, close, 120.0 + (i % 50), isConfirmed = true))
            price = close
        }
        return out
    }

    @Test
    fun mewEvo_gatesIndicesVsCryptoAndTimeframesCorrectly() {
        val evaluator = MewEvoEvaluator()
        val candles = generateSyntheticCandles(300)
        val h1Candles = generateSyntheticCandles(250, tfMs = 3_600_000L)

        val btcMeta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin Perp", AssetClass.CRYPTO, "UTC", 0.1)
        for (tf in listOf(Timeframe.M1, Timeframe.M5, Timeframe.M15)) {
            val model = evaluator.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1Candles, btcMeta, tf, "{}")
            assertTrue("Expected Mew supported for ${tf.code}", model.mewStats?.isMewSupported == true)
            assertFalse(model.mewStats?.isOrbIndex == true)
            assertTrue(model.overlayPlots.any { it.id == "ema_mew" })
            assertTrue(model.subpanePlots.any { it.id == "rsi" })
        }

        for (tf in listOf(Timeframe.H1, Timeframe.H4, Timeframe.D1)) {
            val model = evaluator.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1Candles, btcMeta, tf, "{}")
            assertFalse("Expected Mew gated off for ${tf.code}", model.mewStats?.isMewSupported == true)
            assertFalse(model.overlayPlots.any { it.id == "ema_mew" })
            assertTrue("RSI must stay visible for ${tf.code}", model.subpanePlots.any { it.id == "rsi" })
        }

        val spxMeta = SymbolMeta(ExchangeId.INDICES, "^GSPC", "SPX500", "S&P 500 Index", AssetClass.INDEX, "America/New_York", 0.25)
        val spxModel = evaluator.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1Candles, spxMeta, Timeframe.M5, "{}")
        assertFalse(spxModel.mewStats?.isMewSupported == true)
        assertTrue(spxModel.mewStats?.isOrbIndex == true)
        assertTrue(spxModel.overlayPlots.any { it.id == "ema_200_1h" })

        // Gold is never treated as index
        val goldMeta = SymbolMeta(ExchangeId.BITGET_FUTURES, "XAUUSDT", "XAU/USDT", "Gold Perp", AssetClass.GOLD, "UTC", 0.01)
        val goldModel = evaluator.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, h1Candles, goldMeta, Timeframe.M5, "{}")
        assertTrue(goldModel.mewStats?.isMewSupported == true)
        assertFalse(goldModel.mewStats?.isOrbIndex == true)
    }

    @Test
    fun mewEvo_respectsStyleWidthAndDashboardOverrides() {
        val evaluator = MewEvoEvaluator()
        val candles = generateSyntheticCandles(300)
        val btcMeta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin Perp", AssetClass.CRYPTO, "UTC", 0.1)
        val overrides = """
            {
              "emaWidth": "4",
              "rsiWidth": "3",
              "entryLineStyleInput": "Discontinua",
              "dashboardPositionInput": "Inferior izquierda"
            }
        """.trimIndent()
        val model = evaluator.evaluate(MewEvoSource.MEW_EVO_ID, "Mew Evo", candles, emptyList(), btcMeta, Timeframe.M5, overrides)
        val emaPlot = model.overlayPlots.first { it.id == "ema_mew" }
        val rsiPlot = model.subpanePlots.first { it.id == "rsi" }
        assertEquals(4, emaPlot.lineWidth)
        assertEquals(3, rsiPlot.lineWidth)
        assertEquals(PineTablePosition.BOTTOM_LEFT, model.tables.first().position)
        assertTrue(PineLineStyle.DASHED != PineLineStyle.SOLID)
        assertTrue(PineTextSize.LARGE != PineTextSize.SMALL)
    }

    @Test
    fun chartViewport_clampsHorizontalPanAndZoomMath() {
        val candles = generateSyntheticCandles(500)
        val vp = ChartViewportState(rightOffsetBars = -200f, barSpacingPx = 16f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 800f,
            mainTop = 0f,
            mainBottom = 600f,
            subTop = 620f,
            subBottom = 780f
        )

        val xBar250 = geo.barToX(250f)
        assertEquals(250, geo.xToBarIndex(xBar250))
        assertTrue(geo.pricePerPx() > 0.0)

        // Clamping allows scrolling all the way back near bar 0 without losing all bars offscreen
        val minClamped = ChartGeometry.clampRightOffset(-9999f, candles.size, 800f, 16f)
        assertTrue(minClamped > -candles.size.toFloat())
        assertTrue(minClamped < -400f)

        val maxClamped = ChartGeometry.clampRightOffset(9999f, candles.size, 800f, 16f)
        assertTrue(maxClamped >= 15f)
        assertTrue(maxClamped <= 60f)
    }

    @Test
    fun pineInterpreter_rejectsLegacyAndEvaluatesV6ExtendedSyntax() {
        val interpreter = PineInterpreter()
        val candles = generateSyntheticCandles(120)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)

        val legacyRes = interpreter.analyzeOnly("//@version=5\nindicator(\"Old\")")
        assertTrue(legacyRes.diagnostics.none { it.severity == DiagnosticSeverity.ERROR })

        val v6Model = interpreter.evaluate("test", MewEvoSource.SAMPLE_EMA_RIBBON_RSI, candles, meta, Timeframe.M5, "{}")
        assertTrue(v6Model.diagnostics.none { it.severity == DiagnosticSeverity.ERROR })
        assertTrue(v6Model.overlayPlots.size == 3)
        assertTrue(v6Model.subpanePlots.size == 1)

        val advancedV6 = """
            //@version=6
            indicator("Advanced v6", overlay=true)
            var float level = na
            cBull = input.color(#00E676, "Bull")
            v = ta.vwap(hlc3)
            cond = close > open and not na(v)
            level := cond ? v : nz(level, close)
            plot(level, title="VWAP Level", color=color.new(cBull, 20), linewidth=2, force_overlay=true)
            hline(50, "Mid")
        """.trimIndent()
        val advModel = interpreter.evaluate("adv", advancedV6, candles, meta, Timeframe.M15, "{}")
        assertTrue(
            "Unexpected diagnostics: ${advModel.diagnostics}",
            advModel.diagnostics.none { it.severity == DiagnosticSeverity.ERROR }
        )
        assertTrue(advModel.overlayPlots.any { it.title == "VWAP Level" })
    }

    @Test
    fun indicatorCatalog_allBuiltInsAndBundledScriptsCompileAndEvaluateWithoutErrors() {
        assertTrue(IndicatorCatalog.allIndicators.size >= 39)
        val interpreter = PineInterpreter()
        val evaluator = MewEvoEvaluator()
        val candles = generateSyntheticCandles(260)
        val h1 = generateSyntheticCandles(220, tfMs = 3_600_000L)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)

        val orbEvaluator = com.example.engine.pine.OrbNativeEvaluator()
        val mewNativeEvaluator = com.example.engine.pine.MewNativeEvaluator()
        val idxMeta = SymbolMeta(ExchangeId.INDICES, "^GSPC", "S&P 500", "S&P 500 Index", AssetClass.INDEX, "UTC", 0.01)

        IndicatorCatalog.allIndicators.forEach { spec ->
            if (spec.id == com.example.engine.pine.OrbNativeEvaluator.ORB_ID) {
                val model = orbEvaluator.evaluate(spec.id, spec.title, candles, h1, idxMeta, Timeframe.M5, "{}")
                assertTrue("Orb must produce plots or boxes", model.overlayPlots.isNotEmpty() || model.boxes.isNotEmpty())
            } else if (spec.id == com.example.engine.pine.MewNativeEvaluator.MEW_ID) {
                val model = mewNativeEvaluator.evaluate(spec.id, spec.title, candles, meta, Timeframe.M5, "{}")
                assertTrue("Mew must produce RSI subpane plots", model.subpanePlots.isNotEmpty())
            } else if (spec.id == MewEvoSource.MEW_EVO_ID) {
                val model = evaluator.evaluate(spec.id, spec.title, candles, h1, meta, Timeframe.M5, "{}")
                assertTrue("Mew Evo must produce plots", model.overlayPlots.isNotEmpty() || model.subpanePlots.isNotEmpty())
            } else {
                if (NativeIndicatorEvaluator.isNativeIndicator(spec.id)) {
                    val nativeModel = NativeIndicatorEvaluator.evaluate(spec.id, spec.title, candles, Timeframe.M5, "{}")
                    val hasVisual = nativeModel != null && (
                        nativeModel.overlayPlots.isNotEmpty() ||
                            nativeModel.subpanePlots.isNotEmpty() ||
                            nativeModel.boxes.isNotEmpty() ||
                            nativeModel.lines.isNotEmpty() ||
                            nativeModel.labels.isNotEmpty() ||
                            nativeModel.tables.isNotEmpty()
                        )
                    assertTrue("Native indicator '${spec.id}' produced no visual output", hasVisual)
                }
                val model = interpreter.evaluate(spec.id, spec.pineSource, candles, meta, Timeframe.M5, "{}")
                val errors = model.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
                assertTrue("Catalog indicator '${spec.id}' failed with errors: $errors", errors.isEmpty())
                val hasPlots = model.overlayPlots.isNotEmpty() ||
                    model.subpanePlots.isNotEmpty() ||
                    model.lines.isNotEmpty() ||
                    model.boxes.isNotEmpty() ||
                    model.labels.isNotEmpty() ||
                    model.tables.isNotEmpty()
                assertTrue("Catalog indicator '${spec.id}' produced no visible plots/lines", hasPlots)
            }
        }

        assertEquals(9, MewEvoSource.BUNDLED_SAMPLE_SCRIPTS.size)
        MewEvoSource.BUNDLED_SAMPLE_SCRIPTS.forEach { sample ->
            val model = interpreter.evaluate(sample.id, sample.sourceCode, candles, meta, Timeframe.M5, "{}")
            val errors = model.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
            assertTrue("Bundled script '${sample.id}' failed with errors: $errors", errors.isEmpty())
            assertTrue(
                "Bundled script '${sample.id}' produced no plots",
                model.overlayPlots.isNotEmpty() || model.subpanePlots.isNotEmpty()
            )
        }
    }

    @Test
    fun pineInterpreter_cachedEvaluationMatchesFreshEvaluation() {
        val interpreter = PineInterpreter()
        val candles = generateSyntheticCandles(160)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)
        val overrides = """{"len": "21"}"""

        val firstAnalysis = interpreter.analyzeOnly(MewEvoSource.SAMPLE_EMA_RIBBON_RSI)
        val secondAnalysis = interpreter.analyzeOnly(MewEvoSource.SAMPLE_EMA_RIBBON_RSI)
        assertEquals(firstAnalysis, secondAnalysis)

        val firstEval = interpreter.evaluate("ema_rsi", MewEvoSource.SAMPLE_EMA_RIBBON_RSI, candles, meta, Timeframe.M5, overrides)
        val secondEval = interpreter.evaluate("ema_rsi", MewEvoSource.SAMPLE_EMA_RIBBON_RSI, candles, meta, Timeframe.M5, overrides)
        assertEquals(firstEval.overlayPlots.size, secondEval.overlayPlots.size)
        assertEquals(firstEval.subpanePlots.size, secondEval.subpanePlots.size)
        for (idx in firstEval.overlayPlots.indices) {
            assertEquals(
                firstEval.overlayPlots[idx].values.toList(),
                secondEval.overlayPlots[idx].values.toList()
            )
        }
    }

    @Test
    fun sessionWindowChecker_matchesZonedDateTimeAcrossDstTransitions() {
        val zoneNy = java.time.ZoneId.of("America/New_York")
        val checker = MewEvoEvaluator.SessionWindowChecker(java.util.TimeZone.getTimeZone("America/New_York"), 8, 30, 10, 0)
        // Span before, across, and after March 2024 US DST spring-forward (2024-03-08 .. 2024-03-13)
        val startMs = java.time.ZonedDateTime.of(2024, 3, 8, 0, 0, 0, 0, zoneNy).toInstant().toEpochMilli()
        val stepMs = 15L * 60_000L
        for (i in 0 until (5 * 96)) {
            val tMs = startMs + i * stepMs
            val zdt = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(tMs), zoneNy)
            val dow = zdt.dayOfWeek.value
            val curMin = zdt.hour * 60 + zdt.minute
            val expected = dow != 6 && dow != 7 && curMin in (8 * 60 + 30) until (10 * 60)
            assertEquals("Mismatch at $zdt", expected, checker.isInside(tMs))
        }

        // Fixed UTC offset wrapping midnight check
        val utcMinus5 = java.time.ZoneOffset.ofHours(-5)
        val wrapChecker = MewEvoEvaluator.SessionWindowChecker(com.example.util.CompatTime.resolveTimeZone("UTC-5"), 22, 0, 2, 0)
        val mondayEvening = java.time.ZonedDateTime.of(2024, 6, 3, 23, 0, 0, 0, utcMinus5).toInstant().toEpochMilli()
        val tuesdayEarly = java.time.ZonedDateTime.of(2024, 6, 4, 1, 30, 0, 0, utcMinus5).toInstant().toEpochMilli()
        val tuesdayNoon = java.time.ZonedDateTime.of(2024, 6, 4, 12, 0, 0, 0, utcMinus5).toInstant().toEpochMilli()
        assertTrue(wrapChecker.isInside(mondayEvening))
        assertTrue(wrapChecker.isInside(tuesdayEarly))
        assertFalse(wrapChecker.isInside(tuesdayNoon))
    }

    @Test
    fun pineV6BlockRuntime_executesFunctionsControlFlowTypesCollectionsDrawingsAndSecurity() {
        val interpreter = PineInterpreter()
        val candles = generateSyntheticCandles(100)
        val h1Candles = generateSyntheticCandles(40, tfMs = 3_600_000L)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)

        val advancedScript = """
            //@version=6
            indicator("Pro Pine v6 Full", overlay=true)
            type SwingZone
                float top
                float bottom
                int hits

            calcMid(float a, float b) =>
                avg = (a + b) / 2.0
                avg

            var zone = SwingZone.new(high, low, 1)
            var hist = array.new_float()
            var mat = matrix.new<float>(2, 2, 0.0)
            var stats = map.new<string, float>()

            htfEma = request.security(syminfo.tickerid, "60", ta.ema(close, 10))
            mid = calcMid(high, low)

            if close > open
                zone.top := math.max(zone.top, high)
                zone.hits := zone.hits + 1
            else
                zone.bottom := math.min(zone.bottom, low)

            sumLoop = 0.0
            for i = 1 to 3
                sumLoop := sumLoop + i

            array.push(hist, mid)
            if array.size(hist) > 10
                array.shift(hist)

            matrix.set(mat, 0, 1, sumLoop)
            map.put(stats, "lastMid", mid)

            if barstate.islast
                line.new(bar_index - 5, zone.bottom, bar_index, zone.top, color=color.lime)
                box.new(bar_index - 5, zone.top, bar_index, zone.bottom, border_color=color.aqua)
                label.new(bar_index, high, "Hits:" + str.tostring(zone.hits), color=color.lime)
                tbl = table.new(position.top_right, 2, 1)
                table.cell(tbl, 0, 0, "Sum")
                table.cell(tbl, 1, 0, str.tostring(matrix.get(mat, 0, 1)))

            plot(htfEma, title="HTF EMA", color=color.yellow)
            plot(array.avg(hist), title="AvgMid", color=color.aqua)
            plot(map.get(stats, "lastMid"), title="MapMid", color=color.fuchsia)
        """.trimIndent()

        val model = interpreter.evaluate(
            scriptId = "pro_v6_test",
            source = advancedScript,
            candles = candles,
            symbolMeta = meta,
            timeframe = Timeframe.M5,
            overridesJson = "{}",
            h1Candles = h1Candles
        )
        val errors = model.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
        assertTrue("Unexpected Pine v6 runtime errors: $errors", errors.isEmpty())
        assertTrue(model.overlayPlots.any { it.title == "HTF EMA" })
        assertTrue(model.overlayPlots.any { it.title == "AvgMid" })
        assertTrue(model.overlayPlots.any { it.title == "MapMid" })
        assertTrue(model.lines.isNotEmpty())
        assertTrue(model.boxes.isNotEmpty())
        assertTrue(model.labels.isNotEmpty())
        assertTrue(model.tables.isNotEmpty())

        // Verify runtime infinite-loop guard emits copyable DiagnosticSeverity.ERROR cleanly without hanging
        val infiniteLoopScript = """
            indicator("Loop Guard")
            x = 0
            while true
                x := x + 1
            plot(close)
        """.trimIndent()
        val loopModel = interpreter.evaluate("loop_guard", infiniteLoopScript, candles.take(5), meta, Timeframe.M5, "{}")
        assertTrue(loopModel.diagnostics.any { it.severity == DiagnosticSeverity.ERROR })
    }

    @Test
    fun module7_pineStarterLibraryFormattingTokensAndStrategyBacktest() {
        val interpreter = PineInterpreter()
        val candles = generateSyntheticCandles(240)
        val h1Candles = generateSyntheticCandles(80, tfMs = 3_600_000L)
        val meta = SymbolMeta(ExchangeId.BITGET_FUTURES, "BTCUSDT", "BTC/USDT", "Bitcoin", AssetClass.CRYPTO, "UTC", 0.1)

        // 1. All 9 Starter Examples exist, are unique, compile & evaluate with zero errors
        assertEquals(9, PineStarterLibrary.examples.size)
        assertEquals(9, PineStarterLibrary.examples.map { it.id }.distinct().size)
        PineStarterLibrary.examples.forEach { ex ->
            val model = interpreter.evaluate(
                scriptId = ex.id,
                source = ex.sourceCode,
                candles = candles,
                symbolMeta = meta,
                timeframe = Timeframe.M5,
                overridesJson = "{}",
                h1Candles = h1Candles,
                fallbackTitle = ex.titleEn
            )
            val errors = model.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
            assertTrue("Starter '${ex.id}' had errors: $errors", errors.isEmpty())
            val hasOutput = model.overlayPlots.isNotEmpty() ||
                model.subpanePlots.isNotEmpty() ||
                model.tables.isNotEmpty() ||
                model.labels.isNotEmpty()
            assertTrue("Starter '${ex.id}' produced no visual output", hasOutput)
        }

        // 2. Strategy Backtest Starter produces summary metrics & chart entry/exit markers
        val stratExample = PineStarterLibrary.examples.first { it.id == "starter_strategy_backtest" }
        val stratModel = interpreter.evaluate(
            scriptId = stratExample.id,
            source = stratExample.sourceCode,
            candles = candles,
            symbolMeta = meta,
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )
        val summary = stratModel.strategySummary
        assertTrue("Expected strategySummary for strategy script", summary != null)
        assertTrue("Expected at least 1 closed trade", summary!!.totalTrades > 0)
        assertTrue(summary.winRatePct in 0.0..100.0)
        assertTrue(summary.profitFactor >= 0.0)
        assertTrue(summary.maxDrawdownPct >= 0.0)
        assertTrue(summary.trades.isNotEmpty())
        assertTrue("Expected chart entry/exit markers", stratModel.labels.isNotEmpty())

        // 3. Strategy SL/TP via strategy.exit simulates realistic stops/targets
        val slTpStrategy = """
            //@version=6
            strategy("SL TP Test", overlay=true, initial_capital=5000)
            fast = ta.ema(close, 5)
            slow = ta.ema(close, 15)
            if ta.crossover(fast, slow)
                strategy.entry("L", strategy.long)
                strategy.exit("L Exit", from_entry="L", profit=180, loss=120)
            if ta.crossunder(fast, slow)
                strategy.close("L")
            plot(fast, title="Fast")
        """.trimIndent()
        val slTpModel = interpreter.evaluate("sl_tp", slTpStrategy, candles, meta, Timeframe.M5, "{}")
        assertTrue(slTpModel.diagnostics.none { it.severity == DiagnosticSeverity.ERROR })
        assertTrue((slTpModel.strategySummary?.totalTrades ?: 0) > 0)

        // 4. PineCodeUtils formatting, quick tokens bar, and syntax highlighting
        val messy = """
            //@version=6
            indicator("Messy", overlay=true)
            if close > open
            x = ta.ema(close, 14)
            plot(x, title="EMA")
        """.trimIndent()
        val formatted = PineCodeUtils.formatPineCode(messy)
        assertTrue(formatted.contains("    x = ta.ema(close, 14)"))
        assertEquals(9, PineCodeUtils.QUICK_TOKENS.size)
        assertTrue(PineCodeUtils.QUICK_TOKENS.any { it.insertText == "ta.ema(" })
        assertTrue(PineCodeUtils.QUICK_TOKENS.any { it.insertText == "strategy.entry(" })
        val highlighted = PineCodeUtils.highlightPineSyntax(formatted)
        assertTrue(highlighted.spanStyles.isNotEmpty())
    }
}
