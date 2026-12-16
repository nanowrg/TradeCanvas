package com.example

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.data.local.AlertRuleEntity
import com.example.data.local.CandleEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.MarketDataRepository
import com.example.data.network.MarketTickerQuote
import com.example.data.repository.AlertDispatcher
import com.example.data.security.TelegramConfigStore
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.service.BackgroundAlertEvaluator
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartViewportState
import com.example.ui.components.ColorSwatchesWithManualPicker
import com.example.ui.components.WatchlistSheet
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.DegenThemePresets
import com.example.ui.theme.DegenViewTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class TerminalAuditImprovementsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun priceAxisTickDensityProducesManyDistinctReadableLevels() {
        val base = 1_700_000_000_000L
        val candles = (0 until 80).map { i ->
            val p = 90_000.0 + i * 180.0
            Candle(base + i * Timeframe.M15.ms, p, p + 90.0, p - 70.0, p + 40.0, 120.0, true)
        }
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = ChartViewportState(),
            plotLeft = 0f,
            plotRight = 900f,
            mainTop = 0f,
            mainBottom = 700f,
            subTop = 700f,
            subBottom = 700f
        )
        val ticks = geo.computeNicePriceTicks(minGapPx = 26f)
        assertTrue("Expected at least 10 readable right-axis ticks, got ${ticks.size}", ticks.size >= 10)
        val labels = ticks.map { geo.formatAxisPrice(it, 0.5) }.distinct()
        assertEquals("Expected all right-axis formatted labels to be unique", ticks.size, labels.size)
    }

    @Test
    fun monochromeThemeIsPrimaryAndLuminanceAware() {
        val primary = DegenThemePresets.presets.first()
        assertEquals("MONOCHROME", primary.id)

        val monoDark = DegenPalette.fromConfig(
            isDarkMode = true,
            accentHex = primary.accentHex,
            bgHex = primary.bgHex,
            surfaceHex = primary.surfaceHex,
            gridHex = primary.gridHex,
            bullHex = primary.bullHex,
            bearHex = primary.bearHex
        )
        assertTrue(monoDark.isMonochrome)
        assertTrue(monoDark.isDark)
        // Bright monochrome #F4F4F6 accent & bull badges require dark foreground text for contrast
        assertEquals(Color(0xFF0D1117), monoDark.onAccent)
        assertEquals(Color(0xFF0D1117), monoDark.onBull)
        // Muted neutral dark-gray bear pill gets bright white foreground
        assertEquals(Color.White, monoDark.onBear)

        val monoLight = DegenPalette.fromConfig(
            isDarkMode = false,
            accentHex = 0xFF18181BL,
            bgHex = 0xFFF4F4F6L,
            surfaceHex = 0xFFFFFFFFL,
            gridHex = 0xFFE2E2E8L,
            bullHex = 0xFF18181BL,
            bearHex = 0xFF71717AL
        )
        assertTrue(monoLight.isMonochrome)
        assertFalse(monoLight.isDark)
        assertEquals(Color.White, monoLight.onAccent)
        assertEquals(Color.White, monoLight.onBull)
    }

    @Test
    fun backgroundAlertEvaluatorEvaluatesCachedCandlesAndFiresOneShotRule() = runBlocking {
        val ctx = RuntimeEnvironment.getApplication()
        val db = DegenDatabase.getInstance(ctx)
        val prefsStore = PreferencesStore(ctx)
        prefsStore.setBackgroundAlertsEnabled(true)

        val providerId = "TEST_BG_PROVIDER"
        val symbol = "BGUSDT"
        db.customProviderDao().upsert(
            CustomProviderEntity(
                providerId = providerId,
                name = "Test BG",
                shortName = "TBG",
                defaultAssetClass = "CRYPTO",
                baseUrl = "http://127.0.0.1:1",
                candlesPath = "/candles",
                authMode = "NONE",
                authParamName = "",
                tf1m = "1m",
                tf5m = "5m",
                tf15m = "15m",
                tf1h = "1h",
                tf4h = "4h",
                tf1d = "1d",
                dataArrayPath = "",
                timestampField = "t",
                openField = "o",
                highField = "h",
                lowField = "l",
                closeField = "c",
                volumeField = "v",
                timestampUnit = "MS",
                wsUrl = "",
                createdAtMs = 1_700_000_000_000L
            )
        )
        db.alertDao().clearEvents()
        db.alertDao().getAllRules().forEach { db.alertDao().deleteRule(it.id) }

        val now = 1_700_000_000_000L
        db.candleDao().upsertCandles(
            listOf(
                CandleEntity(providerId, symbol, "5m", now - 300_000L, 89_800.0, 90_100.0, 89_700.0, 90_000.0, 10.0, true),
                CandleEntity(providerId, symbol, "5m", now, 90_000.0, 91_600.0, 89_900.0, 91_500.0, 12.0, true)
            )
        )
        db.alertDao().upsertRule(
            AlertRuleEntity(
                exchange = providerId,
                symbol = symbol,
                conditionType = "PRICE_ABOVE",
                thresholdPrice = 90_500.0,
                signalName = null,
                enabled = true,
                lastTriggeredAtMs = null,
                createdAtMs = now
            )
        )

        val marketRepo = MarketDataRepository(
            candleDao = db.candleDao(),
            apiConnectionDao = db.apiConnectionDao(),
            customProviderDao = db.customProviderDao()
        )
        val evaluator = BackgroundAlertEvaluator(
            context = ctx,
            db = db,
            marketRepo = marketRepo,
            alertDispatcher = AlertDispatcher(ctx, db.alertDao()),
            prefsStore = prefsStore,
            telegramStore = TelegramConfigStore(ctx)
        )

        val fired = evaluator.runCheckPass(mutableMapOf())
        assertEquals(1, fired)
        val events = db.alertDao().observeEvents().first()
        assertTrue(events.any { it.symbol == symbol })
        val rulesAfter = db.alertDao().getAllRules().filter { it.symbol == symbol }
        assertTrue(rulesAfter.isNotEmpty())
        assertFalse("One-shot price alert rule should disable after background trigger", rulesAfter.first().enabled)

        // Cleanup test fixtures
        rulesAfter.forEach { db.alertDao().deleteRule(it.id) }
        db.alertDao().clearEvents()
        db.customProviderDao().deleteById(providerId)
    }

    @Test
    fun manualColorPickerExpandsSelectsMonoDotAndParsesHex() {
        var selectedHex by mutableLongStateOf(0xFFF4F4F6L)
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    ColorSwatchesWithManualPicker(
                                        swatches = DegenThemePresets.accentSwatches,
                                        selectedHex = selectedHex,
                                        testTagPrefix = "test_accent",
                                        onColorSelected = { selectedHex = it }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("test_accent_manual_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("test_accent_manual_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("test_accent_manual_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("test_accent_manual_wheel").assertIsDisplayed()
        composeRule.onNodeWithTag("test_accent_manual_lightness").assertIsDisplayed()
        composeRule.onNodeWithTag("test_accent_manual_saturation").assertIsDisplayed()

        composeRule.onNodeWithTag("test_accent_mono_2").performClick()
        composeRule.waitForIdle()
        assertEquals(0xFF7D818EL, selectedHex)

        composeRule.onNodeWithTag("test_accent_manual_hex_input").performTextReplacement("#38BDF8")
        composeRule.waitForIdle()
        assertEquals(0xFF38BDF8L, selectedHex)
    }

    @Test
    fun tradingViewStyleWatchlistRendersHeaderMonogramsAndBadgesInMonochrome() {
        val strings = stringsFor(AppLanguage.ES)
        val group = WatchlistGroupEntity(
            id = "grp_main",
            name = "Principal",
            colorHex = 0xFFF4F4F6L,
            sortOrder = 0,
            createdAtMs = 1L
        )
        val items = listOf(
            WatchlistGroupItemEntity("grp_main", "BITGET_FUTURES", "BTCUSDT_BG", 0),
            WatchlistGroupItemEntity("grp_main", "BINANCE_SPOT", "ETHUSDT", 1)
        )
        val metas = listOf(
            WatchlistEntity("BITGET_FUTURES", "BTCUSDT_BG", "BTC/USDT", "Bitcoin Perp", "CRYPTO", "UTC", 0.1, true, 0),
            WatchlistEntity("BINANCE_SPOT", "ETHUSDT", "ETH/USDT", "Ethereum Spot", "CRYPTO", "UTC", 0.01, false, 1)
        )
        val quotes = mapOf(
            "BITGET_FUTURES|BTCUSDT_BG" to MarketTickerQuote(
                providerId = "BITGET_FUTURES",
                symbol = "BTCUSDT_BG",
                lastPrice = 92450.5,
                change24hPct = 2.84,
                priceChange24h = 2550.2
            ),
            "BINANCE_SPOT|ETHUSDT" to MarketTickerQuote(
                providerId = "BINANCE_SPOT",
                symbol = "ETHUSDT",
                lastPrice = 3180.25,
                change24hPct = -1.42,
                priceChange24h = -45.8
            )
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides strings) {
                                WatchlistSheet(
                                    watchlist = metas,
                                    watchlistGroups = listOf(group),
                                    watchlistGroupItems = items,
                                    activeGroupId = "grp_main",
                                    customProviders = emptyList(),
                                    tickerQuotes = quotes,
                                    activeProviderId = "BITGET_FUTURES",
                                    activeSymbol = "BTCUSDT_BG",
                                    onSelectGroup = {},
                                    onCreateGroup = { _, _ -> },
                                    onRenameGroup = { _, _ -> },
                                    onUpdateGroupColor = { _, _ -> },
                                    onDeleteGroup = {},
                                    onMoveItem = { _, _, _, _ -> },
                                    onRemoveFromGroup = { _, _, _ -> },
                                    onSelectMarket = { _, _ -> },
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("watchlist_columns_header").assertIsDisplayed()
        composeRule.onNodeWithText("BTC/USDT").assertIsDisplayed()
        composeRule.onNodeWithText("+2.84%").assertIsDisplayed()
        composeRule.onNodeWithText("-1.42%").assertIsDisplayed()
    }
}
