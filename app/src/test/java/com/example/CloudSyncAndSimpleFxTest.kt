package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import com.example.data.cloud.CloudSyncMetadataStore
import com.example.data.cloud.FirestoreSyncModels
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppPrefs
import com.example.data.local.CandleEntity
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.PineScriptEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.MarketDataRepository
import com.example.data.network.ProviderCatalog
import com.example.data.network.SimpleFxAdapter
import com.example.data.network.SymbolCatalogService
import com.example.model.AssetClass
import com.example.model.Timeframe
import com.example.ui.chart.DrawingJsonCodec
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingTemplate
import com.example.ui.chart.IndicatorTemplate
import com.example.ui.chart.TemplateJsonCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class CloudSyncAndSimpleFxTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun simpleFx_aliasesAndCandidates_mapLegacyIndicesToValidSymbols() {
        assertEquals("US500", SimpleFxAdapter.resolveCanonicalSymbol("SPX500"))
        assertEquals("US500", SimpleFxAdapter.resolveCanonicalSymbol("^GSPC"))
        assertEquals("US100", SimpleFxAdapter.resolveCanonicalSymbol("NDX100"))
        assertEquals("US100", SimpleFxAdapter.resolveCanonicalSymbol("nas100"))
        assertEquals("DE40", SimpleFxAdapter.resolveCanonicalSymbol("GER40"))
        assertEquals("US30", SimpleFxAdapter.resolveCanonicalSymbol("^DJI"))
        assertEquals("UK100", SimpleFxAdapter.resolveCanonicalSymbol("^FTSE"))
        assertEquals("XAUUSD", SimpleFxAdapter.resolveCanonicalSymbol("XAU/USD"))
        assertEquals("BTCUSD", SimpleFxAdapter.resolveCanonicalSymbol("BTC-USD"))

        val candidates = SimpleFxAdapter.candidateSymbols("SPX500")
        assertEquals("US500", candidates.first())
        assertTrue(candidates.contains("SPX500"))
    }

    @Test
    fun simpleFx_parseCandlesResponseJson_handlesObjectNestedAndTuplePayloads() {
        val nowMs = 1_760_000_000_000L

        val dataArrayPayload = """
            {
              "data": [
                {"time": 1759999200, "open": "5800.5", "high": 5810.0, "low": "5798.0", "close": 5805.25, "volume": "120.5"},
                {"t": 1759999500, "o": 5805.25, "h": 5815.0, "l": 5804.0, "c": 5812.0, "v": 88}
              ]
            }
        """.trimIndent()
        val parsedObj = SimpleFxAdapter.parseCandlesResponseJson(dataArrayPayload, Timeframe.M5, nowMs)
        assertEquals(2, parsedObj.size)
        assertEquals(1_759_999_200_000L, parsedObj[0].openTimeMs)
        assertEquals(5800.5, parsedObj[0].open, 1e-6)
        assertEquals(5812.0, parsedObj[1].close, 1e-6)
        assertEquals(88.0, parsedObj[1].volume, 1e-6)

        val nestedIsoPayload = """
            {
              "data": {
                "candles": [
                  {"time": "2025-10-08T12:00:00Z", "open": 100.0, "high": 102.0, "low": 99.5, "close": 101.2},
                  {"time": "2025-10-08T12:00:00Z", "open": 100.0, "high": 103.0, "low": 99.5, "close": 102.5}
                ]
              }
            }
        """.trimIndent()
        val parsedNested = SimpleFxAdapter.parseCandlesResponseJson(nestedIsoPayload, Timeframe.M15, nowMs)
        assertEquals(1, parsedNested.size)
        assertEquals(102.5, parsedNested[0].close, 1e-6)

        val tuplePayload = """
            [[1759999200, "2650.1", "2655.0", "2648.0", "2653.4", "12.0"]]
        """.trimIndent()
        val parsedTuple = SimpleFxAdapter.parseCandlesResponseJson(tuplePayload, Timeframe.M5, nowMs)
        assertEquals(1, parsedTuple.size)
        assertEquals(2653.4, parsedTuple[0].close, 1e-6)
    }

    @Test
    fun simpleFx_catalogParsingAndDatabaseSeedMigration_useValidSymbols() = runBlocking {
        assertTrue(SymbolCatalogService.SUPPORTED_CATALOG_PROVIDERS.contains("SIMPLEFX"))
        val simpleFxProvider = ProviderCatalog.builtInProviders.first { it.providerId == "SIMPLEFX" }
        assertTrue(simpleFxProvider.sampleSymbols.contains("US500"))
        assertTrue(simpleFxProvider.sampleSymbols.contains("US100"))
        assertTrue(simpleFxProvider.sampleSymbols.contains("DE40"))
        assertFalse(simpleFxProvider.sampleSymbols.contains("SPX500"))

        val rawCatalog = """
            {
              "US500": {"symbol": "US500", "group": "Indices", "description": "S&P 500 Index", "digits": 2, "enabled": true},
              "XAUUSD": {"symbol": "XAUUSD", "group": "Precious Metals", "description": "Gold Spot", "digits": 2, "enabled": true},
              "DISABLED1": {"symbol": "DISABLED1", "enabled": false}
            }
        """.trimIndent()
        val parsed = SymbolCatalogService.parseSimpleFxCatalogJson(rawCatalog)
        assertEquals(2, parsed.size)
        val us500 = parsed.first { it.symbol == "US500" }
        assertEquals(AssetClass.INDEX, us500.assetClass)
        assertTrue(
            SymbolCatalogService.matchesMarketQuery(
                query = "SPX500",
                symbol = us500.symbol,
                displayName = us500.displayName,
                description = us500.description,
                providerShortName = us500.providerShortName,
                extraSearchKey = us500.searchKey
            )
        )

        val fallback = SymbolCatalogService.fallbackCatalogFor("SIMPLEFX")
        assertTrue(fallback.any { it.symbol == "US500" })
        assertTrue(fallback.any { it.symbol == "US100" })
        assertTrue(fallback.any { it.symbol == "DE40" })

        val ctx = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(ctx, DegenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            // Pre-insert broken legacy symbols and verify seedDefaults removes them and seeds valid ones
            db.watchlistDao().upsert(
                WatchlistEntity("SIMPLEFX", "SPX500", "SPX500", "Broken", "INDEX", "UTC", 0.1, false, 90)
            )
            db.watchlistDao().upsert(
                WatchlistEntity("SIMPLEFX", "NDX100", "NDX100", "Broken", "INDEX", "UTC", 0.1, false, 91)
            )
            db.watchlistDao().upsert(
                WatchlistEntity("SIMPLEFX", "GER40", "GER40", "Broken", "INDEX", "UTC", 0.1, false, 92)
            )
            DegenDatabase.seedDefaults(db, ctx)

            val simpleFxRows = db.watchlistDao().getAll().filter { it.exchange == "SIMPLEFX" }
            assertFalse(simpleFxRows.any { it.symbol in setOf("SPX500", "NDX100", "GER40") })
            assertTrue(simpleFxRows.any { it.symbol == "US500" })
            assertTrue(simpleFxRows.any { it.symbol == "US100" })
            assertTrue(simpleFxRows.any { it.symbol == "DE40" })

            // Verify CandleDao cache round-trip through MarketDataRepository
            db.candleDao().upsertCandles(
                listOf(
                    CandleEntity(
                        exchange = "SIMPLEFX",
                        symbol = "US500",
                        timeframe = Timeframe.M5.code,
                        openTimeMs = 1_760_000_000_000L,
                        open = 5800.0,
                        high = 5810.0,
                        low = 5795.0,
                        close = 5808.0,
                        volume = 42.0,
                        isConfirmed = true
                    )
                )
            )
            val repo = MarketDataRepository(db.candleDao(), db.apiConnectionDao(), db.customProviderDao())
            val cached = repo.getCachedCandles("SIMPLEFX", "US500", Timeframe.M5)
            assertEquals(1, cached.size)
            assertEquals(5808.0, cached.first().close, 1e-6)
        } finally {
            db.close()
        }
    }

    @Test
    fun firestoreSyncModels_matchesRulesSchemaAndSanitizesUrls() {
        val uid = "user_sync_123"
        val prefs = AppPrefs(
            webhookUrl = "http://insecure.example.com/hook",
            themePresetId = "DRACULA",
            customDrawingTemplatesJson = TemplateJsonCodec.encodeDrawingTemplates(
                listOf(
                    DrawingTemplate(
                        id = "tpl_1",
                        name = "Long Setup",
                        toolType = "LONG_POSITION",
                        styleConfig = DrawingStyleConfig(
                            extendRight = true,
                            showPosRatio = true,
                            showPosTargets = false,
                            posProfitColorHex = 0xFF00E676L
                        )
                    )
                )
            ),
            customIndicatorTemplatesJson = TemplateJsonCodec.encodeIndicatorTemplates(
                listOf(
                    IndicatorTemplate(
                        id = "ind_1",
                        name = "EMA + RSI",
                        indicatorIds = listOf("cat_ema_ribbon", "cat_rsi")
                    )
                )
            )
        )

        val prefsMap = FirestoreSyncModels.prefsToMap(uid, prefs, 1_760_000_123_000L)
        assertEquals(74, prefsMap.size)
        assertEquals("", prefsMap["webhookUrl"])
        assertEquals("DRACULA", prefsMap["themePresetId"])
        assertEquals(1, (prefsMap["customDrawingTemplates"] as List<*>).size)
        assertEquals(1, (prefsMap["customIndicatorTemplates"] as List<*>).size)
        assertTrue(prefsMap.containsKey("customTimeframes"))
        assertTrue(prefsMap["watchlistShowDescriptions"] is Boolean)
        assertTrue(prefsMap["watchlistShowLogos"] is Boolean)
        assertTrue(prefsMap["watchlistShowFlags"] is Boolean)
        assertTrue(prefsMap["watchlistCompactChange"] is Boolean)
        assertTrue(prefsMap["appFontScale"] is Double)
        assertTrue(prefsMap["chartFontScale"] is Double)

        val drawing = ChartDrawingEntity(
            id = "d_1",
            exchange = "SIMPLEFX",
            symbol = "US500",
            toolType = "TREND_LINE",
            timeMs1 = 1_760_000_000_000L,
            price1 = 5800.0,
            timeMs2 = 1_760_000_300_000L,
            price2 = 5820.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "Trend",
            createdAtMs = 1_760_000_000_000L,
            pointsJson = DrawingJsonCodec.encodePointsJson(listOf(1_760_000_000_000L to 5800.0)),
            styleConfigJson = DrawingStyleConfig(extendRight = true, showPosQty = false).toJson(),
            timeframeVisibilityJson = DrawingJsonCodec.encodeTimeframeVisibility(listOf("5m", "15m"))
        )
        val drawingMap = FirestoreSyncModels.drawingToMap(uid, drawing, deleted = false, updatedAtMs = 1_760_000_500_000L)
        assertEquals(24, drawingMap.size)
        assertEquals(listOf("5m", "15m"), drawingMap["timeframeVisibility"])

        val alertWithoutThreshold = AlertRuleEntity(
            exchange = "SIMPLEFX",
            symbol = "US500",
            conditionType = "SCRIPT_SIGNAL",
            thresholdPrice = null,
            signalName = "BUY",
            enabled = true,
            lastTriggeredAtMs = null,
            createdAtMs = 1_760_000_000_000L
        )
        val alertMap = FirestoreSyncModels.alertRuleToMap(uid, alertWithoutThreshold, updatedAtMs = 1_760_000_500_000L)
        assertFalse(alertMap.containsKey("thresholdPrice"))
        assertEquals("BUY", alertMap["signalName"])

        val insecureProvider = CustomProviderEntity(
            providerId = "bad_prov",
            name = "Bad",
            shortName = "BAD",
            defaultAssetClass = "CRYPTO",
            baseUrl = "http://not-https.example.com",
            candlesPath = "/candles",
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
            createdAtMs = 1_760_000_000_000L
        )
        assertNull(FirestoreSyncModels.customProviderToMap(uid, insecureProvider))

        val secureProvider = insecureProvider.copy(
            providerId = "good_prov",
            baseUrl = "https://feed.example.com",
            wsUrl = "wss://stream.example.com/ws"
        )
        val provMap = FirestoreSyncModels.customProviderToMap(uid, secureProvider)
        assertNotNull(provMap)
        assertEquals(27, provMap!!.size)

        val ctx = RuntimeEnvironment.getApplication()
        val metaStore = CloudSyncMetadataStore(ctx)
        metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, "d_test", 1000L)
        assertEquals(1000L, metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, "d_test"))
        metaStore.markDeleted(CloudSyncMetadataStore.COL_DRAWINGS, "d_test", 2000L)
        assertEquals(2000L, metaStore.getDeletedAt(CloudSyncMetadataStore.COL_DRAWINGS, "d_test"))

        val scriptMap = FirestoreSyncModels.pineScriptToMap(
            uid,
            PineScriptEntity("custom_1", "My EMA", "plot(close)", isBuiltIn = false, isActive = true, inputOverridesJson = "{}", updatedAtMs = 1_760_000_000_000L)
        )
        assertEquals(9, scriptMap.size)

        val groupMap = FirestoreSyncModels.watchlistGroupToMap(
            uid,
            WatchlistGroupEntity("g1", "Indices", 0xFF2962FFL, 1, 1000L),
            listOf(WatchlistGroupItemEntity("g1", "SIMPLEFX", "US500", 0))
        )
        assertEquals(9, groupMap.size)
    }

    @Test
    fun settingsUi_displaysCloudSyncShortcutAndTab4SignInCard() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()

        // Tab 0 shows Google Account card with avatar/sign-in button
        composeRule.onNodeWithTag("google_account_header_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("google_account_avatar", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("general_google_signin_btn").performScrollTo().assertIsDisplayed()

        // Tab 5 (Varios) shows full Cloud Sync controls
        composeRule.onNodeWithTag("settings_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cloud_sync_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cloud_sync_status_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cloud_sync_google_signin_btn").performScrollTo().assertIsDisplayed()
    }
}
