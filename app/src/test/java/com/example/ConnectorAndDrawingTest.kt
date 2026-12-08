package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.AppPrefs
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.PineScriptEntity
import com.example.data.local.WatchlistEntity
import com.example.data.network.CryptoSigner
import com.example.data.network.ProviderCatalog
import com.example.data.network.SymbolCatalogService
import com.example.data.repository.AlertDispatcher
import com.example.data.security.UrlSecurityValidator
import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.MewEvoSource
import com.example.engine.pine.NativeIndicatorEvaluator
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PinePlotStyle
import com.example.engine.pine.PineTechnicalLib
import com.example.engine.pine.PineV6Snippets
import com.example.engine.pine.PlotSeries
import com.example.i18n.AppLanguage
import com.example.model.BoxSizingMode
import com.example.model.Candle
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import com.example.model.ExchangeId
import com.example.model.Timeframe
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartSeriesTransformer
import com.example.ui.chart.ChartViewportState
import com.example.ui.chart.DrawingJsonCodec
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.FibRatioPreset
import com.example.ui.chart.MagnetMode
import com.example.ui.chart.PositionOutcome
import com.example.ui.chart.SubpaneGroupInput
import com.example.ui.chart.SubpaneSlotGeometry
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectorAndDrawingTest {

    @Test
    fun cryptoSigner_computesHmacAndBitunixDoubleSha256Correctly() {
        // Known SHA-256 of "abc"
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            CryptoSigner.sha256Hex("abc")
        )
        // RFC 4231 Test Case 2
        assertEquals(
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843",
            CryptoSigner.hmacSha256Hex("Jefe", "what do ya want for nothing?")
        )
        assertTrue(CryptoSigner.hmacSha256Base64("secret", "payload").isNotBlank())

        // Bitunix double-SHA256 verification against manual formula
        val expectedDigest = CryptoSigner.sha256Hex("nonce11700000000000myKeya1b2{\"k\":\"v\"}")
        val expectedSign = CryptoSigner.sha256Hex("${expectedDigest}mySecret")
        val actualSign = CryptoSigner.bitunixDoubleSha256Sign(
            nonce = "nonce1",
            timestampMs = "1700000000000",
            apiKey = "myKey",
            secretKey = "mySecret",
            queryParams = mapOf("b" to "2", "a" to "1"),
            body = "{\"k\":\"v\"}"
        )
        assertEquals(expectedSign, actualSign)
    }

    @Test
    fun urlSecurityValidator_enforcesHttpsAndBlocksSsrfHosts() {
        assertTrue(UrlSecurityValidator.validateHttpsEndpoint("https://api.binance.com/api/v3/klines").isValid)
        assertTrue(UrlSecurityValidator.validateHttpsEndpoint("https://candles-core.simplefx.com/api/v1/candles").isValid)
        assertTrue(UrlSecurityValidator.validateHttpsEndpoint("wss://ws.kraken.com/v2", allowWss = true).isValid)

        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("http://api.binance.com/api/v3/klines").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://127.0.0.1/api").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://169.254.169.254/latest/meta-data").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://192.168.1.10/candles").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://10.0.0.5/candles").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://172.16.5.4/candles").isValid)
        assertFalse(UrlSecurityValidator.validateHttpsEndpoint("https://localhost:8080/candles").isValid)
    }

    @Test
    fun drawingMath_handlesTimeInterpolationFibOhlcSnapAndRr() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 10).map { i ->
            Candle(
                openTimeMs = base + i * tf,
                open = 100.0 + i,
                high = 105.0 + i,
                low = 95.0 + i,
                close = 102.0 + i,
                volume = 10.0,
                isConfirmed = true
            )
        }

        // Exact bar timestamp
        assertEquals(4f, DrawingMath.timeToBarFloat(candles, base + 4 * tf, tf), 1e-4f)
        // Midpoint interpolation
        assertEquals(4.5f, DrawingMath.timeToBarFloat(candles, base + 4 * tf + tf / 2, tf), 1e-4f)
        // Right-edge future extrapolation
        assertEquals(11f, DrawingMath.timeToBarFloat(candles, base + 11 * tf, tf), 1e-4f)

        // Roundtrip barFloatToTime
        val rt = DrawingMath.barFloatToTime(candles, 11.5f, tf)
        assertEquals(base + (11.5 * tf).toLong(), rt)

        // Fibonacci levels
        val fibs = DrawingMath.computeFibLevels(p1 = 100.0, p2 = 200.0)
        assertEquals(7, fibs.size)
        assertEquals(200.0, fibs.first { it.first == 0.0 }.second, 1e-6)
        assertEquals(150.0, fibs.first { it.first == 0.5 }.second, 1e-6)
        assertEquals(100.0, fibs.first { it.first == 1.0 }.second, 1e-6)

        // OHLC magnet snap
        val snapped = DrawingMath.snapPriceToNearestOhlc(candles, 0, 104.8)
        assertEquals(105.0, snapped, 1e-6)

        // Risk/Reward formatting
        assertEquals("1:2.5", DrawingMath.formatRR(entry = 100.0, sl = 90.0, tp = 125.0))
    }

    @Test
    fun drawingMath_hitTestsNewDrawingToolsAccurately() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 20).map { i ->
            Candle(base + i * tf, 100.0 + i, 106.0 + i, 94.0 + i, 101.0 + i, 20.0, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 20f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 500f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 420f,
            subBottom = 520f
        )

        fun entity(id: String, tool: DrawingToolType, b1: Int, p1: Double, b2: Int = b1, p2: Double = p1) =
            ChartDrawingEntity(
                id = id,
                exchange = "BITGET_FUTURES",
                symbol = "BTCUSDT",
                toolType = tool.name,
                timeMs1 = candles[b1].openTimeMs,
                price1 = p1,
                timeMs2 = candles[b2].openTimeMs,
                price2 = p2,
                colorHex = 0xFFCCFF00L,
                strokeWidth = 2.5f,
                lineStyle = "SOLID",
                labelText = "",
                createdAtMs = 1L
            )

        assertEquals(71, DrawingToolType.allDrawableTools.size)

        val hRay = entity("hray", DrawingToolType.HORIZONTAL_RAY, 8, 105.0)
        val yRay = geo.priceToMainY(105.0)
        val xLeftOfRay = geo.barToX(2f)
        val xRightOfRay = geo.barToX(14f)
        assertNull(DrawingMath.hitTestDrawings(listOf(hRay), Offset(xLeftOfRay, yRay), candles, geo, tf))
        assertNotNull(DrawingMath.hitTestDrawings(listOf(hRay), Offset(xRightOfRay, yRay), candles, geo, tf))

        val vLine = entity("vline", DrawingToolType.VERTICAL_LINE, 10, 105.0)
        val xV = geo.barToX(10f)
        assertNotNull(DrawingMath.hitTestDrawings(listOf(vLine), Offset(xV, 350f), candles, geo, tf))

        val extLine = entity("ext", DrawingToolType.EXTENDED_LINE, 8, 102.0, 12, 110.0)
        val x14 = geo.barToX(14f)
        val y14 = geo.priceToMainY(114.0)
        assertNotNull(DrawingMath.hitTestDrawings(listOf(extLine), Offset(x14, y14), candles, geo, tf))

        val arrow = entity("arr", DrawingToolType.ARROW_LINE, 5, 100.0, 10, 110.0)
        val xMid = geo.barToX(7.5f)
        val yMid = geo.priceToMainY(105.0)
        assertNotNull(DrawingMath.hitTestDrawings(listOf(arrow), Offset(xMid, yMid), candles, geo, tf))

        val pRange = entity("prange", DrawingToolType.PRICE_RANGE, 4, 100.0, 9, 112.0)
        val xBox = geo.barToX(6.5f)
        val yBox = geo.priceToMainY(106.0)
        assertNotNull(DrawingMath.hitTestDrawings(listOf(pRange), Offset(xBox, yBox), candles, geo, tf))
    }

    @Test
    fun drawingMath_computesLongShortTargetsChannelDeltaAnd3PointHitTests() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 24).map { i ->
            Candle(base + i * tf, 100.0 + i, 110.0 + i, 90.0 + i, 102.0 + i, 20.0, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 20f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 540f,
            mainTop = 0f,
            mainBottom = 420f,
            subTop = 440f,
            subBottom = 540f
        )

        // Auto 1:2 Long when price3 == 0.0 and price2 > entry
        val (autoLongSl, autoLongTp) = DrawingMath.computeLongShortTargets(
            isLong = true,
            entry = 100.0,
            price2 = 120.0,
            price3 = 0.0,
            minTick = 0.01
        )
        assertEquals(90.0, autoLongSl, 1e-6)
        assertEquals(120.0, autoLongTp, 1e-6)

        // Auto 1:2 Short when price3 == 0.0 and price2 < entry
        val (autoShortSl, autoShortTp) = DrawingMath.computeLongShortTargets(
            isLong = false,
            entry = 100.0,
            price2 = 80.0,
            price3 = 0.0,
            minTick = 0.01
        )
        assertEquals(110.0, autoShortSl, 1e-6)
        assertEquals(80.0, autoShortTp, 1e-6)

        // Independent 3-point targets when price3 != 0.0
        val (indSl, indTp) = DrawingMath.computeLongShortTargets(
            isLong = true,
            entry = 100.0,
            price2 = 135.0,
            price3 = 94.0,
            minTick = 0.01
        )
        assertEquals(94.0, indSl, 1e-6)
        assertEquals(135.0, indTp, 1e-6)

        // Channel delta calculation (explicit vs fallback)
        assertEquals(-8.0, DrawingMath.computeChannelDeltaPrice(100.0, 112.0, 92.0), 1e-6)
        assertTrue(DrawingMath.computeChannelDeltaPrice(100.0, 112.0, 0.0) < 0.0)

        // 3-point & body hit-testing on LONG_POSITION
        val longDraw = ChartDrawingEntity(
            id = "long1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.LONG_POSITION.name,
            timeMs1 = candles[4].openTimeMs,
            price1 = 104.0,
            timeMs2 = candles[14].openTimeMs,
            price2 = 118.0,
            price3 = 96.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 1L
        )
        val lx1 = geo.barToX(4f)
        val lx2 = maxOf(geo.barToX(14f), lx1 + 90f)
        assertEquals(1, DrawingMath.hitTestDrawings(listOf(longDraw), Offset(lx1, geo.priceToMainY(104.0)), candles, geo, tf)?.anchorIndex)
        assertEquals(2, DrawingMath.hitTestDrawings(listOf(longDraw), Offset(lx2, geo.priceToMainY(118.0)), candles, geo, tf)?.anchorIndex)
        assertEquals(3, DrawingMath.hitTestDrawings(listOf(longDraw), Offset(lx2, geo.priceToMainY(96.0)), candles, geo, tf)?.anchorIndex)
        val bodyHit = DrawingMath.hitTestDrawings(
            listOf(longDraw),
            Offset((lx1 + lx2) * 0.5f, geo.priceToMainY(110.0)),
            candles,
            geo,
            tf
        )
        assertEquals(0, bodyHit?.anchorIndex)

        // 3-point & body hit-testing on PARALLEL_CHANNEL
        val chanDraw = ChartDrawingEntity(
            id = "chan1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.PARALLEL_CHANNEL.name,
            timeMs1 = candles[4].openTimeMs,
            price1 = 102.0,
            timeMs2 = candles[12].openTimeMs,
            price2 = 114.0,
            price3 = 94.0,
            colorHex = 0xFF2962FFL,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 2L
        )
        val cx1 = geo.barToX(4f)
        val cx2 = geo.barToX(12f)
        assertEquals(1, DrawingMath.hitTestDrawings(listOf(chanDraw), Offset(cx1, geo.priceToMainY(102.0)), candles, geo, tf)?.anchorIndex)
        assertEquals(2, DrawingMath.hitTestDrawings(listOf(chanDraw), Offset(cx2, geo.priceToMainY(114.0)), candles, geo, tf)?.anchorIndex)
        assertEquals(3, DrawingMath.hitTestDrawings(listOf(chanDraw), Offset(cx1, geo.priceToMainY(94.0)), candles, geo, tf)?.anchorIndex)
        assertEquals(0, DrawingMath.hitTestDrawings(listOf(chanDraw), Offset((cx1 + cx2) * 0.5f, geo.priceToMainY(104.0)), candles, geo, tf)?.anchorIndex)
    }

    @Test
    fun chartGeometry_computesIndependentMultiSubpaneSlots() {
        val rsiValues = DoubleArray(30) { i -> 25.0 + (i % 10) * 5.5 } // within 25..74.5 -> 0..100 RSI scale
        val macdValues = DoubleArray(30) { i -> (i - 15) * 2.5 }       // -37.5..35.0 signed dynamic scale
        val groups = listOf(
            SubpaneGroupInput(
                scriptId = "rsi_14",
                title = "RSI(14)",
                plots = listOf("RSI" to rsiValues)
            ),
            SubpaneGroupInput(
                scriptId = "macd",
                title = "MACD",
                plots = listOf("MACD" to macdValues)
            )
        )
        val slots = ChartGeometry.computeSubpaneSlots(
            totalBars = 30,
            leftIdx = 0,
            rightIdx = 29,
            subTop = 300f,
            subBottom = 600f,
            groups = groups,
            gapPx = 8f
        )
        assertEquals(2, slots.size)
        val rsiSlot = slots[0]
        val macdSlot = slots[1]

        // Non-overlapping vertical stack
        assertTrue(rsiSlot.bottom < macdSlot.top)
        assertEquals(300f, rsiSlot.top, 0.5f)
        assertEquals(600f, macdSlot.bottom, 0.5f)

        // Independent Y-scales
        assertEquals(0.0, rsiSlot.minVal, 1e-6)
        assertEquals(100.0, rsiSlot.maxVal, 1e-6)
        assertTrue(macdSlot.minVal < 0.0)
        assertTrue(macdSlot.maxVal > 0.0)
        assertTrue(macdSlot.isZeroBased)

        // valueToY maps correctly inside each slot's own vertical band
        val rsiZeroY = rsiSlot.valueToY(0.0)
        val rsiHundredY = rsiSlot.valueToY(100.0)
        assertEquals(rsiSlot.bottom, rsiZeroY, 0.5f)
        assertEquals(rsiSlot.top, rsiHundredY, 0.5f)

        val macdZeroY = macdSlot.valueToY(0.0)
        assertTrue(macdZeroY in (macdSlot.top + 10f)..(macdSlot.bottom - 10f))
    }

    @Test
    fun chartGeometry_computesLightweightSubpaneUiBands() {
        val groups = listOf(
            SubpaneGroupInput("rsi_14", "RSI(14)", emptyList()),
            SubpaneGroupInput("macd", "MACD", emptyList()),
            SubpaneGroupInput("atr_14", "ATR(14)", emptyList())
        )
        val bands = ChartGeometry.computeSubpaneUiBands(
            subTop = 300f,
            subBottom = 616f,
            groups = groups,
            gapPx = 8f
        )
        assertEquals(3, bands.size)
        assertEquals("rsi_14", bands[0].scriptId)
        assertEquals("macd", bands[1].scriptId)
        assertEquals("atr_14", bands[2].scriptId)
        assertEquals(300f, bands[0].top, 0.5f)
        assertTrue(bands[0].bottom < bands[1].top)
        assertTrue(bands[1].bottom < bands[2].top)
        assertEquals(616f, bands[2].bottom, 0.5f)
        // Equal heights
        assertEquals(bands[0].bottom - bands[0].top, bands[1].bottom - bands[1].top, 0.5f)
        assertEquals(bands[1].bottom - bands[1].top, bands[2].bottom - bands[2].top, 0.5f)
    }

    @Test
    fun localBackupManager_roundTripsDataAndRejectsUnsafeUrlsOrInvalidJson() {
        val prefs = AppPrefs(
            language = AppLanguage.ES,
            preferRestPolling = true,
            webhookUrl = "https://hooks.example.com/alert",
            historyTargetBars = 10000,
            fullScreenImmersive = true,
            isDarkMode = false,
            themePresetId = "light_pro",
            accentColorHex = 0xFF2962FFL,
            subpaneHeightFraction = 0.42f,
            chartType = ChartType.RENKO,
            hiddenProviderIds = setOf("COINBASE"),
            favoriteDrawingTools = setOf("TREND_LINE", "FIB_RETRACEMENT"),
            favoriteIndicatorIds = setOf("rsi_14", "mew_evo_v6")
        )
        val scripts = listOf(
            PineScriptEntity("mew_evo_v6", "Mew Evo", "built-in-ignored", isBuiltIn = true, isActive = true, inputOverridesJson = "{\"len\":14}", updatedAtMs = 10L),
            PineScriptEntity("custom_1", "My EMA", "//@version=6\nplot(ta.ema(close, 21))", isBuiltIn = false, isActive = true, inputOverridesJson = "{}", updatedAtMs = 20L)
        )
        val watchlist = listOf(
            WatchlistEntity("BITGET_FUTURES", "BTCUSDT", "BTC/USDT", "Perp", "CRYPTO", "UTC", 0.1, isFavorite = true, sortOrder = 1)
        )
        val providers = listOf(
            CustomProviderEntity(
                providerId = "CUSTOM_VALID",
                name = "Valid HTTPS",
                shortName = "VALID",
                defaultAssetClass = "CRYPTO",
                baseUrl = "https://api.kraken.com",
                candlesPath = "/0/public/OHLC",
                authMode = "NONE",
                authParamName = "",
                tf1m = "1",
                tf5m = "5",
                tf15m = "15",
                tf1h = "60",
                tf4h = "240",
                tf1d = "1440",
                dataArrayPath = "result",
                timestampField = "0",
                openField = "1",
                highField = "2",
                lowField = "3",
                closeField = "4",
                volumeField = "6",
                timestampUnit = "S",
                wsUrl = "",
                createdAtMs = 30L
            ),
            CustomProviderEntity(
                providerId = "CUSTOM_SSRF",
                name = "Blocked Localhost",
                shortName = "BAD",
                defaultAssetClass = "CRYPTO",
                baseUrl = "https://127.0.0.1/candles",
                candlesPath = "/ohlc",
                authMode = "NONE",
                authParamName = "",
                tf1m = "1m",
                tf5m = "5m",
                tf15m = "15m",
                tf1h = "1h",
                tf4h = "4h",
                tf1d = "1d",
                dataArrayPath = "data",
                timestampField = "0",
                openField = "1",
                highField = "2",
                lowField = "3",
                closeField = "4",
                volumeField = "5",
                timestampUnit = "MS",
                wsUrl = "",
                createdAtMs = 31L
            )
        )
        val rules = listOf(
            AlertRuleEntity(1L, "BITGET_FUTURES", "BTCUSDT", "PRICE_ABOVE", 105000.0, null, true, null, 40L)
        )
        val drawings = listOf(
            ChartDrawingEntity("d1", "BITGET_FUTURES", "BTCUSDT", "TREND_LINE", 1000L, 95000.0, 2000L, 99000.0, 0xFFCCFF00L, 2.5f, "SOLID", "Support", 50L, 0.0, true)
        )

        val json = LocalBackupManager.exportToJson(prefs, scripts, watchlist, providers, rules, drawings)
        val parsed = LocalBackupManager.parseBackupJson(json)
        assertNotNull(parsed)
        parsed!!
        assertEquals(AppLanguage.ES, parsed.prefs.language)
        assertEquals(10000, parsed.prefs.historyTargetBars)
        assertEquals(0.42f, parsed.prefs.subpaneHeightFraction, 1e-4f)
        assertEquals(ChartType.RENKO, parsed.prefs.chartType)
        assertEquals(setOf("COINBASE"), parsed.prefs.hiddenProviderIds)
        assertEquals(2, parsed.pineScripts.size)
        assertEquals("", parsed.pineScripts.first { it.isBuiltIn }.sourceCode)
        assertEquals("//@version=6\nplot(ta.ema(close, 21))", parsed.pineScripts.first { !it.isBuiltIn }.sourceCode)
        assertEquals(1, parsed.watchlist.size)
        // SSRF localhost custom provider must be filtered out while valid HTTPS survives
        assertEquals(1, parsed.customProviders.size)
        assertEquals("CUSTOM_VALID", parsed.customProviders[0].providerId)
        assertEquals(1, parsed.alertRules.size)
        assertEquals(105000.0, parsed.alertRules[0].thresholdPrice!!, 1e-6)
        assertEquals(1, parsed.drawings.size)
        assertTrue(parsed.drawings[0].isLocked)

        // Invalid / unrelated JSON must return null
        assertNull(LocalBackupManager.parseBackupJson("not json"))
        assertNull(LocalBackupManager.parseBackupJson("{\"format\":\"other\"}"))
    }

    @Test
    fun providerCatalog_filtersSearchByConfiguredOrDefaultPublicApis() {
        val emptyConns = emptyList<ApiConnectionEntity>()
        val noCustoms = emptyList<CustomProviderEntity>()
        val activeDefault = ExchangeId.BITGET_FUTURES.id
        assertTrue(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.BITGET_FUTURES.id, emptyConns, noCustoms, emptySet(), activeDefault))
        assertTrue(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.BINANCE_SPOT.id, emptyConns, noCustoms, emptySet(), activeDefault))

        val builtInIds = ProviderCatalog.builtInProviders.map { it.providerId }.toSet()
        assertTrue(ExchangeId.BITGET_FUTURES.id in builtInIds)
        assertTrue(ExchangeId.BINANCE_SPOT.id in builtInIds)
        assertFalse("BITGET_SPOT" in builtInIds)
        assertFalse("BINANCE_FUTURES" in builtInIds)

        // Other exchanges stay hidden in main search until enabled/configured in Settings > Brokers
        assertFalse(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.ALPACA.id, emptyConns, noCustoms, emptySet(), activeDefault))
        assertFalse(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.COINBASE.id, emptyConns, noCustoms, emptySet(), activeDefault))
        assertFalse(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.BITUNIX_FUTURES.id, emptyConns, noCustoms, emptySet(), activeDefault))

        // Enabling ALPACA and COINBASE makes them searchable, unless explicitly hidden
        val conns = listOf(
            ApiConnectionEntity(ExchangeId.ALPACA.id, "enc_alpaca", "PAPER", true, "OK", "OK", "", 10L),
            ApiConnectionEntity(ExchangeId.COINBASE.id, "enc_cb", "LIVE", true, "PUBLIC", "", "", 11L)
        )
        assertTrue(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.ALPACA.id, conns, noCustoms, emptySet(), activeDefault))
        assertTrue(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.COINBASE.id, conns, noCustoms, emptySet(), activeDefault))
        assertFalse(ProviderCatalog.isProviderEnabledForSearch(ExchangeId.ALPACA.id, conns, noCustoms, setOf(ExchangeId.ALPACA.id), activeDefault))

        // Prefix and full coin name query matching ("bt" and "bitcoin")
        assertTrue(SymbolCatalogService.matchesMarketQuery("bt", "BTCUSDT", "BTC/USDT", "Bitget Fut", "BG-FUT"))
        assertTrue(SymbolCatalogService.matchesMarketQuery("bitcoin", "BTCUSDT", "BTC/USDT", "Bitget Fut", "BG-FUT"))
        assertFalse(SymbolCatalogService.matchesMarketQuery("bitcoin", "ETHUSDT", "ETH/USDT", "Binance", "BN-SPOT"))
    }

    @Test
    fun chartSeriesTransformer_computesHeikinAshiRenkoAndKagi() {
        val base = 1_700_000_000_000L
        val tf = Timeframe.H1.ms
        val candles = (0 until 20).map { i ->
            val p = 100.0 + i * 2.5
            Candle(base + i * tf, p - 1.0, p + 2.0, p - 2.0, p, 100.0 + i, true)
        }

        val ha = ChartSeriesTransformer.transform(candles, ChartType.HEIKIN_ASHI)
        assertEquals(candles.size, ha.displayCandles.size)
        assertNull(ha.sourceBarIndices)
        val c0 = candles[0]
        assertEquals((c0.open + c0.high + c0.low + c0.close) * 0.25, ha.displayCandles[0].close, 1e-6)

        val renko = ChartSeriesTransformer.computeRenko(candles, brickSizeOverride = 2.5)
        assertTrue(renko.displayCandles.isNotEmpty())
        assertEquals(renko.displayCandles.size, renko.sourceBarIndices!!.size)
        // Bullish monotonic trend produces green bricks with step == 2.5
        assertEquals(2.5, renko.displayCandles[0].close - renko.displayCandles[0].open, 1e-4)

        // Trend reversal breaking prior waist (100.0) so Kagi transitions from Yang (thick) to Yin (thin)
        val mixed = candles + (0 until 20).map { i ->
            val p = candles.last().close - (i + 1) * 3.0
            Candle(base + (20 + i) * tf, p + 1.0, p + 2.0, p - 2.0, p, 90.0, true)
        }
        val kagi = ChartSeriesTransformer.computeKagi(mixed, reversalOverride = 4.0)
        val yangFlags = kagi.kagiIsYang!!
        assertTrue(kagi.displayCandles.size >= 2)
        assertEquals(kagi.displayCandles.size, kagi.sourceBarIndices!!.size)
        assertEquals(kagi.displayCandles.size, yangFlags.size)
        assertTrue(yangFlags[0])
        assertFalse(yangFlags.last())
    }

    @Test
    fun drawingMath_supportsBrushFibExtEllipseDatePriceRangeAndNudge() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 24).map { i ->
            Candle(base + i * tf, 100.0 + i, 110.0 + i, 90.0 + i, 102.0 + i, 20.0, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 20f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 540f,
            mainTop = 0f,
            mainBottom = 420f,
            subTop = 440f,
            subBottom = 540f
        )

        // Brush encode/decode & shift round-trip
        val pts = listOf(
            candles[4].openTimeMs to 105.0,
            candles[6].openTimeMs to 111.0,
            candles[8].openTimeMs to 108.0
        )
        val encoded = DrawingMath.encodeBrushPoints(pts)
        val decoded = DrawingMath.decodeBrushPoints(encoded)
        assertEquals(3, decoded.size)
        assertEquals(111.0, decoded[1].second, 1e-4)

        val brushDraw = ChartDrawingEntity(
            id = "brush_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.BRUSH.name,
            timeMs1 = pts.first().first,
            price1 = pts.first().second,
            timeMs2 = pts.last().first,
            price2 = pts.last().second,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = encoded,
            createdAtMs = 1L
        )
        val nudgedBrush = DrawingMath.nudgeDrawingBy(brushDraw, deltaBars = 2, deltaPrice = 5.0, timeframeMs = tf)
        val nudgedPts = DrawingMath.decodeBrushPoints(nudgedBrush.labelText)
        assertEquals(candles[4].openTimeMs + 2 * tf, nudgedPts.first().first)
        assertEquals(110.0, nudgedPts.first().second, 1e-4)

        // Fib Extension levels (impulse 100 -> 140 from C = 120 => 1.618 ext = 120 + 40 * 1.618 = 184.72)
        val extLevels = DrawingMath.computeFibExtensionLevels(100.0, 140.0, 120.0)
        assertEquals(184.72, extLevels.first { it.first == 1.618 }.second, 1e-4)

        // Snap with OHLC badge tag
        val (snappedP, snapTag) = DrawingMath.snapPriceToNearestOhlcWithTag(candles, 0, 109.7)
        assertEquals(110.0, snappedP, 1e-6)
        assertEquals("H", snapTag)

        // Hit tests for ELLIPSE, DATE_PRICE_RANGE, FIB_EXTENSION, BRUSH
        val ellipseDraw = ChartDrawingEntity(
            id = "ell_1", exchange = "BITGET_FUTURES", symbol = "BTCUSDT", toolType = DrawingToolType.ELLIPSE.name,
            timeMs1 = candles[4].openTimeMs, price1 = 100.0, timeMs2 = candles[12].openTimeMs, price2 = 120.0,
            colorHex = 0xFFCCFF00L, strokeWidth = 2.5f, lineStyle = "SOLID", labelText = "", createdAtMs = 2L
        )
        val ellRimOffset = Offset(geo.barToX(8f), geo.priceToMainY(120.0))
        assertNotNull(DrawingMath.hitTestDrawings(listOf(ellipseDraw), ellRimOffset, candles, geo, tf))

        val datePriceDraw = ChartDrawingEntity(
            id = "dpr_1", exchange = "BITGET_FUTURES", symbol = "BTCUSDT", toolType = DrawingToolType.DATE_PRICE_RANGE.name,
            timeMs1 = candles[5].openTimeMs, price1 = 102.0, timeMs2 = candles[11].openTimeMs, price2 = 114.0,
            colorHex = 0xFF2962FFL, strokeWidth = 2.5f, lineStyle = "SOLID", labelText = "", createdAtMs = 3L
        )
        assertNotNull(DrawingMath.hitTestDrawings(listOf(datePriceDraw), Offset(geo.barToX(8f), geo.priceToMainY(108.0)), candles, geo, tf))

        val brushMid = Offset(geo.barToX(6f), geo.priceToMainY(111.0))
        assertNotNull(DrawingMath.hitTestDrawings(listOf(brushDraw), brushMid, candles, geo, tf))

        // Handle priority: even when ELLIPSE body overlaps TREND_LINE anchor 1, handle hit wins over body hit
        val trendOverlapped = ChartDrawingEntity(
            id = "tr_1", exchange = "BITGET_FUTURES", symbol = "BTCUSDT", toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = candles[8].openTimeMs, price1 = 110.0, timeMs2 = candles[15].openTimeMs, price2 = 116.0,
            colorHex = 0xFFCCFF00L, strokeWidth = 2.5f, lineStyle = "SOLID", labelText = "", createdAtMs = 4L
        )
        val hitPriority = DrawingMath.hitTestDrawings(
            listOf(trendOverlapped, ellipseDraw),
            Offset(geo.barToX(8f), geo.priceToMainY(110.0)),
            candles,
            geo,
            tf
        )
        assertEquals("tr_1", hitPriority?.drawingId)
        assertEquals(1, hitPriority?.anchorIndex)
    }

    @Test
    fun alertDispatcher_andSubpaneInverseMapping_workAccurately() {
        // 1. SubpaneSlotGeometry yToValue <-> valueToY roundtrip
        val slot = SubpaneSlotGeometry(
            scriptId = "rsi_ind",
            title = "RSI",
            top = 400f,
            bottom = 600f,
            minVal = 0.0,
            maxVal = 100.0,
            isZeroBased = false
        )
        val y70 = slot.valueToY(70.0)
        assertEquals(70.0, slot.yToValue(y70), 1e-4)
        assertEquals(100.0, slot.yToValue(380f), 1e-4) // clamped upper
        assertEquals(0.0, slot.yToValue(620f), 1e-4) // clamped lower

        // 2. Signal encoding & parsing
        val encoded = AlertDispatcher.encodeIndicatorSignal("custom_rsi", "RSI")
        assertEquals("custom_rsi::RSI", encoded)
        assertEquals("custom_rsi" to "RSI", AlertDispatcher.parseIndicatorSignal(encoded))
        assertEquals("" to "EMA200", AlertDispatcher.parseIndicatorSignal("EMA200"))

        // 3. Bidirectional PRICE_CROSS + directional ABOVE/BELOW
        assertTrue(AlertDispatcher.evaluatePriceCrossing("PRICE_CROSS", prevPrice = 99.0, currentPrice = 101.0, threshold = 100.0))
        assertTrue(AlertDispatcher.evaluatePriceCrossing("PRICE_CROSS", prevPrice = 101.0, currentPrice = 99.0, threshold = 100.0))
        assertFalse(AlertDispatcher.evaluatePriceCrossing("PRICE_CROSS", prevPrice = 101.0, currentPrice = 103.0, threshold = 100.0))
        assertTrue(AlertDispatcher.evaluatePriceCrossing("PRICE_ABOVE", prevPrice = 99.0, currentPrice = 100.0, threshold = 100.0))
        assertTrue(AlertDispatcher.evaluatePriceCrossing("PRICE_BELOW", prevPrice = 101.0, currentPrice = 100.0, threshold = 100.0))

        // 4. Indicator value crossings (e.g., RSI 70/30)
        assertTrue(
            AlertDispatcher.evaluateIndicatorCrossing(
                conditionType = "INDICATOR_ABOVE",
                prevInd = 68.5,
                curInd = 71.2,
                prevClose = 100.0,
                curClose = 102.0,
                threshold = 70.0
            )
        )
        assertTrue(
            AlertDispatcher.evaluateIndicatorCrossing(
                conditionType = "INDICATOR_BELOW",
                prevInd = 31.0,
                curInd = 28.4,
                prevClose = 100.0,
                curClose = 98.0,
                threshold = 30.0
            )
        )
        assertTrue(
            AlertDispatcher.evaluateIndicatorCrossing(
                conditionType = "INDICATOR_CROSS",
                prevInd = 51.0,
                curInd = 49.0,
                prevClose = 100.0,
                curClose = 99.0,
                threshold = 50.0
            )
        )

        // 5. Price crossing overlay indicator (e.g., Close crossing EMA)
        assertTrue(
            AlertDispatcher.evaluateIndicatorCrossing(
                conditionType = "PRICE_CROSS_IND_ABOVE",
                prevInd = 105.0,
                curInd = 105.5,
                prevClose = 104.0,
                curClose = 106.0,
                threshold = null
            )
        )
        assertTrue(
            AlertDispatcher.evaluateIndicatorCrossing(
                conditionType = "PRICE_CROSS_IND_BELOW",
                prevInd = 105.0,
                curInd = 104.8,
                prevClose = 106.0,
                curClose = 104.0,
                threshold = null
            )
        )

        // 6. resolveIndicatorPair finds exact script/plot match and falls back to built-in RSI(14)
        val candles = (0 until 25).map { i ->
            Candle(1_700_000_000_000L + i * 60_000L, 100.0 + i, 102.0 + i, 99.0 + i, 101.0 + i, 10.0, true)
        }
        val model = IndicatorRenderModel(
            scriptId = "my_script",
            scriptTitle = "My Osc",
            hasSubpane = true,
            subpanePlots = listOf(
                PlotSeries(
                    id = "rsi",
                    title = "RSI",
                    values = DoubleArray(25) { 40.0 + it },
                    defaultColor = Color.Cyan,
                    style = PinePlotStyle.LINE,
                    forceOverlay = false
                )
            )
        )
        val pair = AlertDispatcher.resolveIndicatorPair("my_script", "RSI", listOf(model), candles)
        assertNotNull(pair)
        assertEquals(63.0, pair!!.first, 1e-6)
        assertEquals(64.0, pair.second, 1e-6)

        val builtinRsiPair = AlertDispatcher.resolveIndicatorPair(
            AlertDispatcher.BUILTIN_RSI_SCRIPT_ID,
            AlertDispatcher.BUILTIN_RSI_PLOT_TITLE,
            emptyList(),
            candles
        )
        assertNotNull(builtinRsiPair)
        assertTrue(builtinRsiPair!!.second in 0.0..100.0)
    }

    @Test
    fun drawingMath_computesDefaultAtrLongShortAndFreehandFlags() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 40).map { i ->
            Candle(base + i * tf, 100.0 + i, 106.0 + i, 94.0 + i, 101.0 + i, 25.0, true)
        }
        val entry = 120.0
        val t1 = candles[20].openTimeMs

        val (longTp, longSl, longT2) = DrawingMath.computeDefaultLongShortPlacement(
            isLong = true,
            entryPrice = entry,
            timeMs1 = t1,
            candles = candles,
            barIdx = 20,
            timeframeMs = tf,
            minTick = 0.01
        )
        assertTrue(longTp > entry)
        assertTrue(longSl < entry)
        assertEquals(2.0, (longTp - entry) / (entry - longSl), 1e-4)
        assertTrue(longT2 > t1)

        val (shortTp, shortSl, shortT2) = DrawingMath.computeDefaultLongShortPlacement(
            isLong = false,
            entryPrice = entry,
            timeMs1 = t1,
            candles = candles,
            barIdx = 20,
            timeframeMs = tf,
            minTick = 0.01
        )
        assertTrue(shortTp < entry)
        assertTrue(shortSl > entry)
        assertEquals(2.0, (entry - shortTp) / (shortSl - entry), 1e-4)
        assertTrue(shortT2 > t1)

        assertTrue(DrawingToolType.BRUSH.isFreehand)
        assertTrue(DrawingToolType.HIGHLIGHTER.isFreehand)
        assertFalse(DrawingToolType.LONG_POSITION.isFreehand)
        assertTrue(DrawingToolType.LONG_POSITION.usesDefaultLongShortPlacement)
        assertTrue(DrawingToolType.SHORT_POSITION.usesDefaultLongShortPlacement)
    }

    @Test
    fun chartGeometry_lockedPriceRangePreventsHorizontalPanVerticalJump() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        // Left half of history sits around ~20, right half sits around ~120
        val candles = (0 until 100).map { i ->
            val p = if (i < 50) 20.0 + (i % 5) else 120.0 + (i % 5)
            Candle(base + i * tf, p, p + 4.0, p - 4.0, p + 1.0, 10.0, true)
        }
        val initialVp = ChartViewportState(rightOffsetBars = 5f, barSpacingPx = 16f, autoFit = true)
        val initialGeo = ChartGeometry.compute(
            candles = candles,
            viewport = initialVp,
            plotLeft = 0f,
            plotRight = 400f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 400f,
            subBottom = 400f
        )

        // Panning left with locked Y range keeps exact minPrice/maxPrice with zero sudden jump
        val pannedLockedVp = initialVp.copy(
            rightOffsetBars = -60f,
            autoFit = false,
            lockedMinPrice = initialGeo.minPrice,
            lockedMaxPrice = initialGeo.maxPrice
        )
        val pannedGeo = ChartGeometry.compute(
            candles = candles,
            viewport = pannedLockedVp,
            plotLeft = 0f,
            plotRight = 400f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 400f,
            subBottom = 400f
        )
        assertEquals(initialGeo.minPrice, pannedGeo.minPrice, 1e-9)
        assertEquals(initialGeo.maxPrice, pannedGeo.maxPrice, 1e-9)
    }

    @Test
    fun module2And3_multipointCodecHitTestTfVisibilityAndBackup() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 30).map { i ->
            Candle(base + i * tf, 100.0 + i, 108.0 + i, 92.0 + i, 101.0 + i, 25.0 + i, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 18f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 580f,
            mainTop = 0f,
            mainBottom = 420f,
            subTop = 440f,
            subBottom = 540f
        )

        // 1. DrawingJsonCodec points round-trip & shift
        val xabcdPts = listOf(
            candles[2].openTimeMs to 100.0,
            candles[6].openTimeMs to 118.0,
            candles[10].openTimeMs to 106.0,
            candles[14].openTimeMs to 116.0,
            candles[18].openTimeMs to 102.0
        )
        val ptsJson = DrawingJsonCodec.encodePointsJson(xabcdPts)
        val decodedPts = DrawingJsonCodec.decodePointsJson(ptsJson)
        assertEquals(5, decodedPts.size)
        assertEquals(118.0, decodedPts[1].second, 1e-4)
        val shiftedJson = DrawingJsonCodec.shiftPointsJson(ptsJson, tf * 2L, 5.0)
        val shiftedPts = DrawingJsonCodec.decodePointsJson(shiftedJson)
        assertEquals(candles[4].openTimeMs, shiftedPts[0].first)
        assertEquals(105.0, shiftedPts[0].second, 1e-4)

        // 2. DrawingStyleConfig JSON round-trip
        val cfg = DrawingStyleConfig(
            fillAlpha = 0.32f,
            extendLeft = true,
            extendRight = true,
            showMidline = false,
            showLabels = false
        )
        val parsedCfg = DrawingStyleConfig.fromJson(cfg.toJson())
        assertEquals(0.32f, parsedCfg.fillAlpha, 1e-3f)
        assertTrue(parsedCfg.extendLeft)
        assertTrue(parsedCfg.extendRight)
        assertFalse(parsedCfg.showMidline)
        assertFalse(parsedCfg.showLabels)

        // 3. Timeframe visibility filter
        val tfJson = DrawingJsonCodec.encodeTimeframeVisibility(listOf("LE_1H", "4h"))
        assertTrue(DrawingMath.isVisibleOnTimeframe(tfJson, Timeframe.M5))
        assertTrue(DrawingMath.isVisibleOnTimeframe(tfJson, Timeframe.H1))
        assertTrue(DrawingMath.isVisibleOnTimeframe(tfJson, Timeframe.H4))
        assertFalse(DrawingMath.isVisibleOnTimeframe(tfJson, Timeframe.D1))
        assertTrue(DrawingMath.isVisibleOnTimeframe("[]", Timeframe.D1))

        // 4. 5-point XABCD per-vertex hit testing (anchors 1..5 & segment body 0)
        val xabcdEntity = ChartDrawingEntity(
            id = "xabcd_real",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.XABCD_PATTERN.name,
            timeMs1 = xabcdPts.first().first,
            price1 = xabcdPts.first().second,
            timeMs2 = xabcdPts.last().first,
            price2 = xabcdPts.last().second,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 10L,
            pointsJson = ptsJson,
            styleConfigJson = cfg.toJson(),
            paneId = "main",
            zOrder = 5,
            timeframeVisibilityJson = tfJson
        )
        val hitVertex3 = DrawingMath.hitTestDrawings(
            listOf(xabcdEntity),
            Offset(geo.barToX(10f), geo.priceToMainY(106.0)),
            candles,
            geo,
            tf
        )
        assertEquals("xabcd_real", hitVertex3?.drawingId)
        assertEquals(3, hitVertex3?.anchorIndex)

        val hitVertex5 = DrawingMath.hitTestDrawings(
            listOf(xabcdEntity),
            Offset(geo.barToX(18f), geo.priceToMainY(102.0)),
            candles,
            geo,
            tf
        )
        assertEquals(5, hitVertex5?.anchorIndex)

        // Segment midpoint between A (bar 6, 118) and B (bar 10, 106) -> bar 8, price 112
        val hitSeg = DrawingMath.hitTestDrawings(
            listOf(xabcdEntity),
            Offset(geo.barToX(8f), geo.priceToMainY(112.0)),
            candles,
            geo,
            tf
        )
        assertEquals(0, hitSeg?.anchorIndex)

        // 5. Uncapped freehand stroke > 200 pts resolved from pointsJson
        val longStroke = (0 until 220).map { idx ->
            val t = base + (idx.toLong() * tf) / 10L
            t to (100.0 + (idx % 12))
        }
        val brushEntity = ChartDrawingEntity(
            id = "brush_uncapped",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.BRUSH.name,
            timeMs1 = longStroke.first().first,
            price1 = longStroke.first().second,
            timeMs2 = longStroke.last().first,
            price2 = longStroke.last().second,
            colorHex = 0xFF2962FFL,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 11L,
            pointsJson = DrawingJsonCodec.encodePointsJson(longStroke)
        )
        assertEquals(220, DrawingMath.resolveFreehandPoints(brushEntity).size)

        // 6. Anchored Volume Profile bins + POC calculation
        val (bins, poc) = DrawingMath.computeAnchoredVolumeProfile(candles, startBar = 5, endBar = 20, numBins = 12)
        assertEquals(12, bins.size)
        assertTrue(poc > 90.0 && poc < 140.0)

        // 7. LocalBackupManager round-trip for recentDrawingTools + 5 new drawing fields
        val prefs = AppPrefs(
            recentDrawingTools = listOf("XABCD_PATTERN", "POLYLINE", "SCHIFF_PITCHFORK")
        )
        val backupJson = LocalBackupManager.exportToJson(
            prefs = prefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = listOf(xabcdEntity)
        )
        val parsed = LocalBackupManager.parseBackupJson(backupJson)!!
        assertEquals(listOf("XABCD_PATTERN", "POLYLINE", "SCHIFF_PITCHFORK"), parsed.prefs.recentDrawingTools)
        val restored = parsed.drawings.first()
        assertEquals(ptsJson, restored.pointsJson)
        assertEquals(5, restored.zOrder)
        assertEquals("main", restored.paneId)
        assertEquals(tfJson, restored.timeframeVisibilityJson)
        assertEquals(0.32f, DrawingStyleConfig.fromJson(restored.styleConfigJson).fillAlpha, 1e-3f)
    }

    @Test
    fun module4_fibPresetsSmartMagnetTemplatesAndPlotOverrides() {
        // 1. Custom Fib presets & comma-separated parsing + JSON round-trip
        val parsedCustom = FibRatioPreset.parseCustomLevels("0, 0.382, 0.65, 1.0, abc")
        assertEquals(listOf(0.0, 0.382, 0.65, 1.0), parsedCustom)

        val fibCfg = DrawingStyleConfig(
            fibPresetId = FibRatioPreset.GOLDEN_POCKET.name,
            customFibLevels = emptyList()
        )
        assertEquals(FibRatioPreset.GOLDEN_POCKET.retracementLevels, fibCfg.effectiveFibLevels(isExtension = false))
        val decodedFibCfg = DrawingStyleConfig.fromJson(fibCfg.toJson())
        assertEquals(FibRatioPreset.GOLDEN_POCKET.name, decodedFibCfg.fibPresetId)

        val customFibCfg = DrawingStyleConfig(customFibLevels = listOf(0.0, 0.618, 0.705, 1.0))
        val customLevels = DrawingMath.computeFibLevels(100.0, 200.0, customFibCfg.effectiveFibLevels(false))
        assertEquals(4, customLevels.size)
        assertEquals(129.5, customLevels.first { it.first == 0.705 }.second, 1e-4)

        val extCustom = DrawingMath.computeFibExtensionLevels(100.0, 150.0, 120.0, listOf(0.0, 1.272, 1.618))
        assertEquals(183.6, extCustom.first { it.first == 1.272 }.second, 1e-4)

        // 2. Smart Magnet OFF / WEAK (distance threshold) / STRONG
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 12).map { i ->
            Candle(base + i * tf, 100.0, 110.0, 90.0, 102.0, 20.0, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 20f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 400f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 400f,
            subBottom = 400f
        )
        val farPrice = 106.0 // nearest OHLC is 110.0 (high) or 102.0 (close), several px away (>26px)
        val farY = geo.priceToMainY(farPrice)
        val closePrice = 109.7
        val closeY = geo.priceToMainY(closePrice)

        val offRes = DrawingMath.snapPriceWithMagnetMode(candles, 5, closePrice, closeY, geo, MagnetMode.OFF)
        assertEquals(closePrice, offRes.first, 1e-6)
        assertEquals("", offRes.second)

        val strongFar = DrawingMath.snapPriceWithMagnetMode(candles, 5, farPrice, farY, geo, MagnetMode.STRONG)
        assertTrue(strongFar.second.isNotEmpty())

        val weakFar = DrawingMath.snapPriceWithMagnetMode(candles, 5, farPrice, farY, geo, MagnetMode.WEAK, weakThresholdPx = 26f)
        assertEquals(farPrice, weakFar.first, 1e-6)
        assertEquals("", weakFar.second)

        val weakNear = DrawingMath.snapPriceWithMagnetMode(candles, 5, closePrice, closeY, geo, MagnetMode.WEAK, weakThresholdPx = 26f)
        assertEquals(110.0, weakNear.first, 1e-6)
        assertEquals("H", weakNear.second)
    }

    @Test
    fun module5_subpaneHitTestingHiddenStateAndLinePriceEval() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 20).map { i ->
            Candle(base + i * tf, 100.0 + i, 105.0 + i, 95.0 + i, 102.0 + i, 20.0, true)
        }
        val vp = ChartViewportState(rightOffsetBars = 2f, barSpacingPx = 20f, autoFit = true)
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = vp,
            plotLeft = 0f,
            plotRight = 500f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 430f,
            subBottom = 550f
        )

        // 1. DrawingStyleConfig.isHidden JSON round-trip
        val hiddenCfg = DrawingStyleConfig(isHidden = true, fillAlpha = 0.25f)
        val decodedHidden = DrawingStyleConfig.fromJson(hiddenCfg.toJson())
        assertTrue(decodedHidden.isHidden)
        assertEquals(0.25f, decodedHidden.fillAlpha, 1e-3f)

        // 2. Dynamic line price evaluation across tools & time extrapolation
        val t0 = candles[2].openTimeMs
        val t2 = candles[4].openTimeMs
        val t4 = candles[6].openTimeMs
        val t6 = candles[8].openTimeMs
        val tBefore = candles[1].openTimeMs
        assertEquals(120.0, DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.TREND_LINE, t0, 100.0, t4, 140.0, t2)!!, 1e-6)
        assertNull(DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.TREND_LINE, t0, 100.0, t4, 140.0, t6))
        assertEquals(160.0, DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.RAY, t0, 100.0, t4, 140.0, t6)!!, 1e-6)
        assertNull(DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.RAY, t0, 100.0, t4, 140.0, tBefore))
        assertEquals(90.0, DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.EXTENDED_LINE, t0, 100.0, t4, 140.0, tBefore)!!, 1e-6)
        assertEquals(100.0, DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.HORIZONTAL_LINE, t0, 100.0, t0, 100.0, tBefore)!!, 1e-6)
        assertNull(DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.HORIZONTAL_RAY, t0, 100.0, t0, 100.0, tBefore))
        assertEquals(100.0, DrawingMath.evaluateDrawingLinePriceAtTime(DrawingToolType.HORIZONTAL_RAY, t0, 100.0, t0, 100.0, t6)!!, 1e-6)

        // 3. Hidden drawings are skipped & subpane drawings map via SubpaneSlotGeometry
        val slot = SubpaneSlotGeometry(
            scriptId = "cat_rsi",
            title = "RSI",
            top = 430f,
            bottom = 550f,
            minVal = 0.0,
            maxVal = 100.0,
            isZeroBased = false
        )
        val subDrawing = ChartDrawingEntity(
            id = "sub_line_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.HORIZONTAL_LINE.name,
            timeMs1 = candles[4].openTimeMs,
            price1 = 70.0,
            timeMs2 = candles[12].openTimeMs,
            price2 = 70.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 1L,
            paneId = "cat_rsi"
        )
        val subTouchY = slot.valueToY(70.0)
        val subTouchX = geo.barToX(8f)
        assertNull(DrawingMath.hitTestDrawings(listOf(subDrawing), Offset(subTouchX, subTouchY), candles, geo, tf))
        val subHit = DrawingMath.hitTestDrawings(
            drawings = listOf(subDrawing),
            touch = Offset(subTouchX, subTouchY),
            candles = candles,
            geo = geo,
            timeframeMs = tf,
            subpaneSlots = listOf(slot)
        )
        assertEquals("sub_line_1", subHit?.drawingId)

        val hiddenDrawing = subDrawing.copy(id = "sub_hidden", styleConfigJson = hiddenCfg.toJson())
        assertNull(
            DrawingMath.hitTestDrawings(
                drawings = listOf(hiddenDrawing),
                touch = Offset(subTouchX, subTouchY),
                candles = candles,
                geo = geo,
                timeframeMs = tf,
                subpaneSlots = listOf(slot)
            )
        )
    }

    @Test
    fun module6_riskCalculatorOutcomesTogglesAndPineSnippets() {
        // 1. DrawingStyleConfig accountSize & riskPercent JSON round-trip
        val cfg = DrawingStyleConfig(accountSize = 25_000.0, riskPercent = 2.5, extendRight = true)
        val decoded = DrawingStyleConfig.fromJson(cfg.toJson())
        assertEquals(25_000.0, decoded.accountSize, 1e-6)
        assertEquals(2.5, decoded.riskPercent, 1e-6)
        assertTrue(decoded.extendRight)

        // 2. Position size & Risk/Reward math (Long & Short) + compact qty formatting
        val longRisk = DrawingMath.computePositionRiskMetrics(
            isLong = true,
            entry = 60_000.0,
            price2 = 63_000.0,
            price3 = 58_500.0,
            minTick = 0.5,
            accountSize = 20_000.0,
            riskPercent = 1.5
        )
        // riskUsd = 20000 * 0.015 = 300; stopDist = 1500 => qty = 0.2; rewardUsd = 0.2 * 3000 = 600
        assertEquals(300.0, longRisk.riskUsd, 1e-6)
        assertEquals(0.2, longRisk.qty, 1e-6)
        assertEquals(600.0, longRisk.rewardUsd, 1e-6)
        assertEquals(2.0, longRisk.rrRatio, 1e-6)
        assertEquals(5.0, longRisk.tpPct, 1e-4)
        assertEquals(2.5, longRisk.slPct, 1e-4)
        assertEquals("0.200", DrawingMath.formatCompactQty(longRisk.qty))
        assertEquals("1250", DrawingMath.formatCompactQty(1250.4))
        assertEquals("15.50", DrawingMath.formatCompactQty(15.5))

        // 3. Replay / live trade outcome evaluation (TP_HIT, SL_HIT, OPEN) for Long & Short
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val replayCandles = listOf(
            Candle(base + 0 * tf, 60_000.0, 60_200.0, 59_800.0, 60_050.0, 10.0, true),
            Candle(base + 1 * tf, 60_050.0, 61_000.0, 59_900.0, 60_800.0, 10.0, true),
            Candle(base + 2 * tf, 60_800.0, 63_200.0, 60_500.0, 63_050.0, 10.0, true), // Long TP hit
            Candle(base + 3 * tf, 63_050.0, 63_100.0, 58_200.0, 58_400.0, 10.0, true)  // Short TP / Long SL later
        )
        assertEquals(
            PositionOutcome.OPEN,
            DrawingMath.evaluatePositionOutcome(true, base, base + 1 * tf, 58_500.0, 63_000.0, replayCandles)
        )
        assertEquals(
            PositionOutcome.TP_HIT,
            DrawingMath.evaluatePositionOutcome(true, base, base + 3 * tf, 58_500.0, 63_000.0, replayCandles)
        )
        assertEquals(
            PositionOutcome.SL_HIT,
            DrawingMath.evaluatePositionOutcome(false, base, base + 3 * tf, 62_500.0, 57_000.0, replayCandles)
        )
        assertEquals(
            PositionOutcome.TP_HIT,
            DrawingMath.evaluatePositionOutcome(false, base + 2 * tf, base + 3 * tf, 64_000.0, 58_500.0, replayCandles)
        )

        // 4. Quick Timeframe Scope & Extend Right toggles
        assertEquals("[\"LE_15M\"]", DrawingMath.toggleTimeframeScope("[]", Timeframe.M5))
        assertEquals("[\"LE_1H\"]", DrawingMath.toggleTimeframeScope("[]", Timeframe.H1))
        assertEquals("[\"GE_4H\"]", DrawingMath.toggleTimeframeScope("[]", Timeframe.H4))
        assertEquals("[]", DrawingMath.toggleTimeframeScope("[\"LE_15M\"]", Timeframe.M5))
        assertTrue(DrawingMath.supportsExtendRightQuickToggle(DrawingToolType.TREND_LINE))
        assertTrue(DrawingMath.supportsExtendRightQuickToggle(DrawingToolType.FIB_RETRACEMENT))
        assertFalse(DrawingMath.supportsExtendRightQuickToggle(DrawingToolType.BRUSH))

        // 5. All 9 Pine v6 snippets compile cleanly without syntax errors
        val interpreter = PineInterpreter()
        assertEquals(9, PineV6Snippets.snippets.size)
        PineV6Snippets.snippets.forEach { snippet ->
            val analysis = interpreter.analyzeOnly(snippet.source)
            val errors = analysis.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
            assertTrue("Snippet ${snippet.id} had errors: $errors", errors.isEmpty())
        }
    }

    @Test
    fun module6_chartTypesBoxConfigNativeIndicatorsAndBundledParity() {
        val tf = 300_000L
        val base = 1_700_000_000_000L
        val candles = (0 until 180).map { i ->
            val wave = kotlin.math.sin(i / 5.0) * 45.0 + (i % 11 - 5) * 4.0
            val open = 1000.0 + i * 1.4 + wave
            val close = open + ((i % 7) - 3) * 5.5
            val high = maxOf(open, close) + 8.0 + (i % 4)
            val low = minOf(open, close) - 8.0 - (i % 3)
            val vol = if (i % 25 == 0) 800.0 else 120.0 + (i % 20) * 5.0
            Candle(base + i * tf, open, high, low, close, vol, true)
        }

        // 1. All 18 chart types transform cleanly without crashes
        assertEquals(18, ChartType.entries.size)
        val atrBoxCfg = ChartBoxConfig(sizingMode = BoxSizingMode.ATR, atrLength = 14, reversalAmount = 3, lineBreakCount = 3)
        ChartType.entries.forEach { ct ->
            val series = ChartSeriesTransformer.transform(candles, ct, atrBoxCfg)
            assertTrue("ChartType ${ct.code} produced empty series", series.displayCandles.isNotEmpty())
        }

        // 2. Configurable BoxSizingMode (FIXED vs ATR) affects Renko, Kagi, 3-LB, P&F, Range
        val fixedSmall = ChartBoxConfig(sizingMode = BoxSizingMode.FIXED, fixedBoxSize = 4.0, reversalAmount = 2, lineBreakCount = 2)
        val fixedLarge = ChartBoxConfig(sizingMode = BoxSizingMode.FIXED, fixedBoxSize = 25.0, reversalAmount = 3, lineBreakCount = 4)
        val renkoSmall = ChartSeriesTransformer.transform(candles, ChartType.RENKO, fixedSmall)
        val renkoLarge = ChartSeriesTransformer.transform(candles, ChartType.RENKO, fixedLarge)
        assertTrue(renkoSmall.displayCandles.size > renkoLarge.displayCandles.size)

        val pfSmall = ChartSeriesTransformer.transform(candles, ChartType.POINT_FIGURE, fixedSmall)
        assertTrue(pfSmall.displayCandles.isNotEmpty())
        assertEquals(4.0, pfSmall.pnfBoxSize, 1e-6)
        val lbSeries = ChartSeriesTransformer.transform(candles, ChartType.LINE_BREAK, fixedSmall)
        assertTrue(lbSeries.displayCandles.isNotEmpty())
        val rangeSeries = ChartSeriesTransformer.transform(candles, ChartType.RANGE_BARS, fixedSmall)
        assertTrue(rangeSeries.displayCandles.isNotEmpty())

        // 3. LocalBackupManager round-trips ChartBoxConfig
        val backupJson = LocalBackupManager.exportToJson(
            prefs = AppPrefs(
                chartType = ChartType.POINT_FIGURE,
                chartBoxSizingMode = fixedSmall.sizingMode.code,
                chartBoxAtrLength = fixedSmall.atrLength,
                chartBoxFixedSize = fixedSmall.fixedBoxSize,
                chartBoxReversalAmount = fixedSmall.reversalAmount,
                chartLineBreakCount = fixedSmall.lineBreakCount
            ),
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsedBackup = LocalBackupManager.parseBackupJson(backupJson)
        assertNotNull(parsedBackup)
        assertEquals(ChartType.POINT_FIGURE, parsedBackup!!.prefs.chartType)
        assertEquals(BoxSizingMode.FIXED, parsedBackup.prefs.chartBoxConfig.sizingMode)
        assertEquals(4.0, parsedBackup.prefs.chartBoxConfig.fixedBoxSize, 1e-6)
        assertEquals(2, parsedBackup.prefs.chartBoxConfig.reversalAmount)
        assertEquals(2, parsedBackup.prefs.chartBoxConfig.lineBreakCount)

        // 4. PineTechnicalLib new functions: cmf, adl, awesomeOscillator, camarillaPivotPoints, bollingerSqueeze
        val high = DoubleArray(candles.size) { candles[it].high }
        val low = DoubleArray(candles.size) { candles[it].low }
        val close = DoubleArray(candles.size) { candles[it].close }
        val vol = DoubleArray(candles.size) { candles[it].volume }
        val times = LongArray(candles.size) { candles[it].openTimeMs }

        val cmf = PineTechnicalLib.cmf(high, low, close, vol, 20)
        assertTrue(cmf.last() in -1.0..1.0)
        val adl = PineTechnicalLib.adl(high, low, close, vol)
        assertFalse(adl.last().isNaN())
        val ao = PineTechnicalLib.awesomeOscillator(high, low, 5, 34)
        assertFalse(ao.last().isNaN())
        val cam = PineTechnicalLib.camarillaPivotPoints(high, low, close, times)
        assertEquals(5, cam.size)
        val (sqzMom, sqzOn) = PineTechnicalLib.bollingerSqueeze(high, low, close, 20, 2.0, 20, 1.5)
        assertEquals(candles.size, sqzMom.size)
        assertEquals(candles.size, sqzOn.size)
        assertFalse(sqzMom.last().isNaN())

        // 5. All 11 NativeIndicatorEvaluator indicators produce rich visual outputs
        val nativeIds = listOf(
            NativeIndicatorEvaluator.ID_VOL_TURNOVER,
            NativeIndicatorEvaluator.ID_TREND_FLIPS,
            NativeIndicatorEvaluator.ID_VPVR,
            NativeIndicatorEvaluator.ID_VOL_SPIKE,
            NativeIndicatorEvaluator.ID_WILLIAMS_FRACTALS,
            NativeIndicatorEvaluator.ID_FVG,
            NativeIndicatorEvaluator.ID_SMC_OB,
            NativeIndicatorEvaluator.ID_LIQ_SWEEP,
            NativeIndicatorEvaluator.ID_BB_SQUEEZE,
            NativeIndicatorEvaluator.ID_HTF_EMA,
            NativeIndicatorEvaluator.ID_STATS_TABLE
        )
        nativeIds.forEach { id ->
            val model = NativeIndicatorEvaluator.evaluate(id, id, candles, Timeframe.M5, "{}")
            assertNotNull("Expected non-null render model for $id", model)
            val m = model!!
            val hasOutput = m.overlayPlots.isNotEmpty() ||
                m.subpanePlots.isNotEmpty() ||
                m.boxes.isNotEmpty() ||
                m.lines.isNotEmpty() ||
                m.labels.isNotEmpty() ||
                m.tables.isNotEmpty()
            assertTrue("Native indicator $id produced empty model", hasOutput)
        }
        val statsModel = NativeIndicatorEvaluator.evaluate(NativeIndicatorEvaluator.ID_STATS_TABLE, "Stats", candles, Timeframe.M5, "{}")!!
        assertEquals(1, statsModel.tables.size)

        // 6. All 9 Bundled sample scripts in MewEvoSource are distinct and valid
        assertEquals(9, MewEvoSource.BUNDLED_SAMPLE_SCRIPTS.size)
        assertEquals(9, MewEvoSource.BUNDLED_SAMPLE_SCRIPTS.map { it.id }.distinct().size)
    }

    @Test
    fun module8_separateCollectionsCodecsAndMultiChartPrefsRoundTrip() {
        // 1. Indicator Templates JSON export/import + legacy scriptIds fallback + format guard
        val templates = listOf(
            com.example.ui.chart.IndicatorTemplate(
                id = "tpl_scalp",
                name = "Scalp Combo",
                descriptionEs = "EMA + RSI",
                descriptionEn = "EMA + RSI",
                indicatorIds = listOf("cat_ema_ribbon", "cat_rsi"),
                isBuiltIn = false
            )
        )
        val exportedTplJson = LocalBackupManager.exportIndicatorTemplatesJson(templates)
        val importedTemplates = LocalBackupManager.parseIndicatorTemplatesImport(exportedTplJson)
        assertNotNull(importedTemplates)
        assertEquals(1, importedTemplates!!.size)
        assertEquals("Scalp Combo", importedTemplates[0].name)
        assertEquals(listOf("cat_ema_ribbon", "cat_rsi"), importedTemplates[0].indicatorIds)

        val legacyTplJson = """[{"name":"Legacy Pack","scriptIds":["cat_macd","cat_atr"]}]"""
        val importedLegacy = LocalBackupManager.parseIndicatorTemplatesImport(legacyTplJson)
        assertNotNull(importedLegacy)
        assertEquals(listOf("cat_macd", "cat_atr"), importedLegacy!![0].indicatorIds)
        assertNull(LocalBackupManager.parseIndicatorTemplatesImport("""{"format":"wrong_tag","templates":[]}"""))

        // 2. Individual .pine script export/import + v6 normalization + JSON guard
        val exportedPine = LocalBackupManager.exportPineScriptText(
            title = "My Trend",
            sourceCode = "plot(ta.ema(close, 20), title=\"EMA20\")"
        )
        assertTrue(exportedPine.startsWith("//@version=6"))
        assertTrue(exportedPine.contains("indicator(\"My Trend\", overlay=true)"))
        val parsedPine = LocalBackupManager.parsePineScriptImport(
            rawText = "//@version=5\nstrategy(\"Breakout Strategy\", overlay=true)\nplot(close)",
            fallbackTitle = "Fallback"
        )
        assertNotNull(parsedPine)
        assertEquals("Breakout Strategy", parsedPine!!.first)
        assertTrue(parsedPine.second.startsWith("//@version=6"))
        assertNull(LocalBackupManager.parsePineScriptImport("""{"format":"degenview_backup_v1"}"""))
        assertNull(LocalBackupManager.parsePineScriptImport("   "))

        // 3. Symbol Drawings JSON export/import + target exchange/symbol rebinding
        val d1 = ChartDrawingEntity(
            id = "sym_drw_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = 1_700_000_000_000L,
            price1 = 62_000.0,
            timeMs2 = 1_700_003_600_000L,
            price2 = 64_500.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 3f,
            lineStyle = "DASHED",
            labelText = "Breakout",
            createdAtMs = 1_700_000_000_000L,
            paneId = "main",
            zOrder = 4
        )
        val exportedDrawingsJson = LocalBackupManager.exportSymbolDrawingsJson("BTCUSDT", listOf(d1))
        val reboundDrawings = LocalBackupManager.parseSymbolDrawingsImport(
            rawJson = exportedDrawingsJson,
            targetExchange = "BINANCE_SPOT",
            targetSymbol = "BTCUSDT"
        )
        assertNotNull(reboundDrawings)
        assertEquals(1, reboundDrawings!!.size)
        assertEquals("BINANCE_SPOT", reboundDrawings[0].exchange)
        assertEquals("BTCUSDT", reboundDrawings[0].symbol)
        assertEquals(DrawingToolType.TREND_LINE.name, reboundDrawings[0].toolType)
        assertEquals(64_500.0, reboundDrawings[0].price2, 1e-6)
        assertEquals(4, reboundDrawings[0].zOrder)
        assertNull(LocalBackupManager.parseSymbolDrawingsImport("not json", "BINANCE_SPOT", "BTCUSDT"))

        // 4. Full backup Multi-Chart & Sync-by-Symbol AppPrefs round-trip
        val multiPrefs = AppPrefs(
            multiChartEnabled = true,
            syncDrawingsBySymbol = false,
            secondaryProviderId = "BINANCE_SPOT",
            secondarySymbol = "ETHUSDT",
            secondaryTimeframe = Timeframe.H1
        )
        val fullJson = LocalBackupManager.exportToJson(
            prefs = multiPrefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsedFull = LocalBackupManager.parseBackupJson(fullJson)
        assertNotNull(parsedFull)
        assertTrue(parsedFull!!.prefs.multiChartEnabled)
        assertFalse(parsedFull.prefs.syncDrawingsBySymbol)
        assertEquals("BINANCE_SPOT", parsedFull.prefs.secondaryProviderId)
        assertEquals("ETHUSDT", parsedFull.prefs.secondarySymbol)
        assertEquals(Timeframe.H1, parsedFull.prefs.secondaryTimeframe)
    }
}
