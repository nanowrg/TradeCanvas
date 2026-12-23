package com.example

import androidx.compose.ui.graphics.Color
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.MewNativeEvaluator
import com.example.engine.pine.OrbNativeEvaluator
import com.example.engine.pine.PineInputType
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class MewNativeEvaluatorTest {

    private fun meta(
        symbol: String,
        assetClass: AssetClass = AssetClass.CRYPTO,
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

    private fun waveCandles(count: Int = 360, tfMs: Long = 5L * 60_000L): List<Candle> {
        val baseTime = 1_780_000_000_000L
        var price = 100.0
        return (0 until count).map { i ->
            // Create clear oscillations that push RSI into OB/OS and trigger divergences + EMA crosses
            val phase = i / 8.0
            val delta = sin(phase) * 2.5 - (if (i in 120..160) 0.12 else 0.0) + (if (i in 220..260) 0.12 else 0.0)
            val o = price
            val c = (o + delta).coerceAtLeast(10.0)
            val h = maxOf(o, c) + 1.2
            val l = minOf(o, c) - 1.2
            price = c
            Candle(baseTime + i * tfMs, o, h, l, c, 1000.0)
        }
    }

    @Test
    fun isExcludedIndex_treatsCryptoAndGoldAsNonIndexAndExcludesIndices() {
        assertFalse(MewNativeEvaluator.isExcludedIndex(meta("BTCUSDT", AssetClass.CRYPTO)))
        assertFalse(MewNativeEvaluator.isExcludedIndex(meta("XAUUSD", AssetClass.FOREX, "Gold Spot")))
        assertFalse(MewNativeEvaluator.isExcludedIndex(meta("GOLD", AssetClass.FOREX, "Gold")))
        assertFalse(MewNativeEvaluator.isExcludedIndex(meta("ORO", AssetClass.FOREX, "Oro")))
        assertFalse(MewNativeEvaluator.isExcludedIndex(meta("SPX", AssetClass.CRYPTO))) // crypto always non-index

        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("^GSPC", AssetClass.INDEX)))
        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("^NDX", AssetClass.INDEX)))
        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("^GDAXI", AssetClass.INDEX)))
        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("NI225", AssetClass.INDEX)))
        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("FTSE", AssetClass.INDEX)))
        assertTrue(MewNativeEvaluator.isExcludedIndex(meta("HSI", AssetClass.INDEX)))
    }

    @Test
    fun evaluate_respectsAssetAndTimeframeGating() {
        val evaluator = MewNativeEvaluator()
        val bars = waveCandles(240)

        // Crypto on 5m: full Mew supported (EMA + Entry/SL/TP1 + RSI)
        val btc5m = evaluator.evaluate(
            candles = bars,
            symbolMeta = meta("BTCUSDT", AssetClass.CRYPTO),
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )
        assertEquals(true, btc5m.mewStats?.isMewSupported)
        assertTrue("Expected EMA Mew overlay plot on 5m crypto", btc5m.overlayPlots.any { it.id == "mew_ema" })
        assertTrue("Expected RSI subpane plots", btc5m.subpanePlots.any { it.id == "mew_rsi" })
        assertTrue("Expected RSI levels", btc5m.subpanePlots.size == 4)

        // Crypto on 1h: divergences + RSI only (no EMA)
        val btc1h = evaluator.evaluate(
            candles = bars,
            symbolMeta = meta("BTCUSDT", AssetClass.CRYPTO),
            timeframe = Timeframe.H1,
            overridesJson = "{}"
        )
        assertEquals(false, btc1h.mewStats?.isMewSupported)
        assertTrue("Expected no EMA Mew plot on 1h", btc1h.overlayPlots.none { it.id == "mew_ema" })
        assertTrue("Expected RSI still visible on 1h", btc1h.subpanePlots.any { it.id == "mew_rsi" })

        // Index (^GSPC) on 5m: RSI only, no Mew EMA, no divergence lines
        val spx5m = evaluator.evaluate(
            candles = bars,
            symbolMeta = meta("^GSPC", AssetClass.INDEX),
            timeframe = Timeframe.M5,
            overridesJson = "{}"
        )
        assertEquals(false, spx5m.mewStats?.isMewSupported)
        assertTrue("Expected no EMA on index", spx5m.overlayPlots.none { it.id == "mew_ema" })
        assertTrue("Expected no divergence lines on index", spx5m.lines.none { !it.forceOverlay })
        assertTrue("Expected RSI still visible on index", spx5m.subpanePlots.any { it.id == "mew_rsi" })
    }

    @Test
    fun evaluate_respectsCustomInputsColorsAndNativeOverlayToggle() {
        val evaluator = MewNativeEvaluator()
        val bars = waveCandles(360)
        val btc = meta("BTCUSDT", AssetClass.CRYPTO)

        val customJson = """
            {
              "emaLength5m": "21",
              "emaColor": "#FFFF9800",
              "emaWidth": "4",
              "enableRsiTint": "true",
              "rsiTintTransp": "20",
              "rsiOB": "65.0",
              "rsiMid": "50.0",
              "rsiOS": "35.0",
              "showRsiLevels": "true",
              "tp1R": "3.0",
              "maxDivLines": "5",
              "enableNativeOverlay": "true",
              "showTradeBoxes": "true",
              "showTradeLines": "true",
              "priceLabelPosition": "Derecha"
            }
        """.trimIndent()

        val model = evaluator.evaluate(
            candles = bars,
            symbolMeta = btc,
            timeframe = Timeframe.M5,
            overridesJson = customJson
        )

        val emaPlot = model.overlayPlots.firstOrNull { it.id == "mew_ema" }
        assertNotNull("Expected EMA plot", emaPlot)
        assertEquals(Color(0xFFFF9800L), emaPlot?.defaultColor)
        assertEquals(4, emaPlot?.lineWidth)

        val rsiPlot = model.subpanePlots.firstOrNull { it.id == "mew_rsi" }
        assertNotNull("Expected RSI plot", rsiPlot)
        assertNotNull("Expected per-bar tint colors when enableRsiTint=true", rsiPlot?.colors)

        val obPlot = model.subpanePlots.firstOrNull { it.id == "mew_rsi_ob" }
        assertEquals(65.0, obPlot?.values?.first() ?: Double.NaN, 1e-6)

        val tp1Plot = model.overlayPlots.firstOrNull { it.id == "mew_tp1" }
        assertTrue("Expected TP1 title reflecting 3R", tp1Plot?.title?.contains("3R") == true)

        val divLineCount = model.lines.count { !it.forceOverlay }
        assertTrue("Expected divergence lines capped at 5, got $divLineCount", divLineCount <= 5)
    }

    @Test
    fun catalogAndInputDefs_includeBothOrbAndMewWithAllEditableInputs() {
        val ids = IndicatorCatalog.allIndicators.map { it.id }
        assertTrue("Expected Orb in catalog", ids.contains(OrbNativeEvaluator.ORB_ID))
        assertTrue("Expected Mew in catalog", ids.contains(MewNativeEvaluator.MEW_ID))
        assertFalse("Mew Evo must not be in catalog", ids.contains("builtin_mew_evo_v4"))

        val colorInputs = MewNativeEvaluator.INPUT_DEFS.filter { it.type is PineInputType.ColorInput }
        val optionsInputs = MewNativeEvaluator.INPUT_DEFS.filter { it.type is PineInputType.StringOptionsInput }
        assertTrue("Expected all Mew color inputs editable", colorInputs.size >= 25)
        assertEquals(6, optionsInputs.size)
        assertEquals(85, MewNativeEvaluator.INPUT_DEFS.size)
    }
}
