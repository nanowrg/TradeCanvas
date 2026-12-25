package com.example

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.data.local.AppPrefs
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.LocalBackupManager
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartViewportState
import com.example.ui.chart.DrawingColors
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.MultiPaneChartCanvas
import com.example.ui.chart.computeLaserStrokeAlpha
import com.example.ui.components.BottomChartWheelBar
import com.example.ui.components.ColorSwatchesWithManualPicker
import com.example.ui.components.DrawingCoordinatesDialog
import com.example.ui.components.DrawingPlacementBanner
import com.example.ui.components.DrawingQuickEditBar
import com.example.ui.components.DrawingTemplatesDialog
import com.example.ui.components.FloatingFavoriteDrawingRail
import com.example.ui.components.SettingsSheet
import com.example.ui.components.WatchlistSheet
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.DegenThemePresets
import com.example.ui.theme.DegenViewTheme
import com.example.ui.theme.ThemePresetCategory
import com.example.viewmodel.TerminalViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

        composeRule.onNodeWithTag("watchlist_group_items_list").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_group_row_BITGET_FUTURES_BTCUSDT_BG").assertIsDisplayed()
        composeRule.onNodeWithText("BTC/USDT").assertIsDisplayed()
        composeRule.onNodeWithText("+2.84%", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("-1.42%", substring = true).assertIsDisplayed()
    }

    @Test
    fun laserStrokeTimingHelper_fullOpacityFor7sThenFadesOver3sTo10s() {
        val liftedAt = 100_000L
        assertEquals(1f, computeLaserStrokeAlpha(null, liftedAt), 1e-4f)
        assertEquals(1f, computeLaserStrokeAlpha(liftedAt, liftedAt), 1e-4f)
        assertEquals(1f, computeLaserStrokeAlpha(liftedAt, liftedAt + 6_999L), 1e-4f)
        assertEquals(1f, computeLaserStrokeAlpha(liftedAt, liftedAt + 7_000L), 1e-4f)
        assertEquals(0.5f, computeLaserStrokeAlpha(liftedAt, liftedAt + 8_500L), 1e-3f)
        assertEquals(0f, computeLaserStrokeAlpha(liftedAt, liftedAt + 10_000L), 1e-4f)
        assertEquals(0f, computeLaserStrokeAlpha(liftedAt, liftedAt + 15_000L), 1e-4f)
    }

    @Test
    fun laserAnchorProjection_followsChartPanAndZoom() {
        val base = 1_700_000_000_000L
        val candles = (0 until 60).map { i ->
            val p = 90_000.0 + i * 100.0
            Candle(base + i * Timeframe.M15.ms, p, p + 50.0, p - 50.0, p + 20.0, 100.0, true)
        }
        val anchor = com.example.ui.chart.LaserAnchorPoint(
            timeMs = candles[40].openTimeMs,
            price = candles[40].close
        )
        val vpInitial = ChartViewportState(barSpacingPx = 14f, rightOffsetBars = 2f)
        val geoInitial = com.example.ui.chart.ChartGeometry.compute(
            candles = candles, viewport = vpInitial,
            plotLeft = 0f, plotRight = 400f, mainTop = 0f, mainBottom = 600f, subTop = 620f, subBottom = 800f
        )
        val pInitial = com.example.ui.chart.projectLaserAnchorToScreen(
            anchor = anchor, candles = candles, timeframeMs = Timeframe.M15.ms,
            geo = geoInitial, valueToY = { geoInitial.priceToMainY(it) }
        )

        val vpPanned = vpInitial.copy(rightOffsetBars = 8f, autoFit = false, lockedMinPrice = 88_000.0, lockedMaxPrice = 96_000.0)
        val geoPanned = com.example.ui.chart.ChartGeometry.compute(
            candles = candles, viewport = vpPanned,
            plotLeft = 0f, plotRight = 400f, mainTop = 0f, mainBottom = 600f, subTop = 620f, subBottom = 800f
        )
        val pPanned = com.example.ui.chart.projectLaserAnchorToScreen(
            anchor = anchor, candles = candles, timeframeMs = Timeframe.M15.ms,
            geo = geoPanned, valueToY = { geoPanned.priceToMainY(it) }
        )
        assertEquals(geoPanned.barToX(40f), pPanned.x, 0.5f)
        assertEquals(geoPanned.priceToMainY(candles[40].close), pPanned.y, 0.5f)
        assertNotEquals(pInitial.x, pPanned.x)

        val vpZoomed = vpPanned.copy(barSpacingPx = 22f)
        val geoZoomed = com.example.ui.chart.ChartGeometry.compute(
            candles = candles, viewport = vpZoomed,
            plotLeft = 0f, plotRight = 400f, mainTop = 0f, mainBottom = 600f, subTop = 620f, subBottom = 800f
        )
        val pZoomed = com.example.ui.chart.projectLaserAnchorToScreen(
            anchor = anchor, candles = candles, timeframeMs = Timeframe.M15.ms,
            geo = geoZoomed, valueToY = { geoZoomed.priceToMainY(it) }
        )
        assertEquals(geoZoomed.barToX(40f), pZoomed.x, 0.5f)
        assertNotEquals(pPanned.x, pZoomed.x)
    }

    @Test
    fun laserPointerOpensFromMenuDrawsScreenFixedStaysActiveOnTwoFingerPinch() {
        val base = 1_700_000_000_000L
        val candles = (0 until 60).map { i ->
            val p = 90_000.0 + i * 120.0
            Candle(base + i * Timeframe.M15.ms, p, p + 80.0, p - 60.0, p + 30.0, 100.0, true)
        }
        var vpState by mutableStateOf(ChartViewportState())
        var toggleLaserTick by mutableIntStateOf(0)
        var isLaserActive by mutableStateOf(false)
        var createdDrawingsCount = 0

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        MultiPaneChartCanvas(
                                            candles = candles,
                                            indicators = emptyList(),
                                            minTick = 0.5,
                                            timeframe = Timeframe.M15,
                                            viewport = vpState,
                                            onViewportChange = { vpState = it },
                                            isReplayPickingCut = false,
                                            onReplayBarPicked = {},
                                            activeDrawingTool = DrawingToolType.NONE,
                                            onDrawingCreated = { createdDrawingsCount++ },
                                            symbolLabel = "BTC/USDT",
                                            toggleLaserRequestTick = toggleLaserTick,
                                            onLaserActiveChanged = { isLaserActive = it }
                                        )
                                    }
                                    BottomChartWheelBar(
                                        watchlist = emptyList(),
                                        activeProviderId = "BINANCE",
                                        activeSymbol = "BTCUSDT",
                                        activeDisplayName = "BTC/USDT",
                                        activeTimeframe = Timeframe.M15,
                                        favoriteTimeframes = setOf("M15"),
                                        onSelectMarket = { _, _ -> },
                                        onOpenWatchlist = {},
                                        onSelectTimeframe = {},
                                        onToggleFavoriteTimeframe = {},
                                        isDrawingModeActive = false,
                                        onToggleDrawings = {},
                                        activeIndicatorCount = 0,
                                        isIndicatorsDrawerOpen = false,
                                        onToggleIndicators = {},
                                        canUndoDrawing = false,
                                        canRedoDrawing = false,
                                        onUndoDrawing = {},
                                        onRedoDrawing = {},
                                        hasUnsavedChanges = false,
                                        onSaveSession = {},
                                        isZenMode = false,
                                        onToggleZenMode = {},
                                        onCaptureSnapshot = {},
                                        isLaserActive = isLaserActive,
                                        onToggleLaser = { toggleLaserTick++ }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("laser_pointer_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_more_tools_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_laser_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(isLaserActive)
        composeRule.onNodeWithTag("laser_pointer_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("laser_pill_drag_handle").assertIsDisplayed()

        // 1 finger draws ephemeral screen-fixed stroke without persisting to Room/DB
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(Offset(width * 0.25f, centerY))
            moveTo(Offset(width * 0.45f, centerY - 50f))
            moveTo(Offset(width * 0.60f, centerY + 30f))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0, createdDrawingsCount)
        assertTrue(isLaserActive)
        composeRule.onNodeWithTag("laser_clear_strokes_button").assertIsDisplayed()

        // 2 fingers pinch/zoom chart without deactivating laser pointer
        val spacingBeforePinch = vpState.barSpacingPx
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            pinch(
                start0 = Offset(width * 0.35f, centerY),
                end0 = Offset(width * 0.20f, centerY),
                start1 = Offset(width * 0.45f, centerY),
                end1 = Offset(width * 0.65f, centerY)
            )
        }
        composeRule.waitForIdle()
        assertNotEquals(spacingBeforePinch, vpState.barSpacingPx)
        assertTrue("Laser pointer must stay active after 2-finger pinch/zoom", isLaserActive)
        assertEquals(0, createdDrawingsCount)

        // Manual clear & manual close
        composeRule.onNodeWithTag("laser_clear_strokes_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("laser_clear_strokes_button").assertDoesNotExist()
        assertTrue(isLaserActive)

        composeRule.onNodeWithTag("laser_close_button").performClick()
        composeRule.waitForIdle()
        assertFalse(isLaserActive)
        composeRule.onNodeWithTag("laser_pointer_badge").assertDoesNotExist()
    }

    @Test
    fun brushToolStaysActiveAfterStrokeAndAllowsTwoFingerPanZoom() {
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        val base = 1_700_000_000_000L
        val candles = (0 until 60).map { i ->
            val p = 90_000.0 + i * 120.0
            Candle(base + i * Timeframe.M15.ms, p, p + 80.0, p - 60.0, p + 30.0, 100.0, true)
        }
        var vpState by mutableStateOf(ChartViewportState())

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        val drawings by vm.currentDrawings.collectAsStateWithLifecycle()
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    MultiPaneChartCanvas(
                                        candles = candles,
                                        indicators = emptyList(),
                                        minTick = 0.5,
                                        timeframe = Timeframe.M15,
                                        viewport = vpState,
                                        onViewportChange = { vpState = it },
                                        isReplayPickingCut = false,
                                        onReplayBarPicked = {},
                                        drawings = drawings,
                                        activeDrawingTool = uiState.activeDrawingTool,
                                        onDrawingCreated = { vm.onDrawingCreated(it) },
                                        symbolLabel = "BTC/USDT"
                                    )
                                    if (uiState.activeDrawingTool != DrawingToolType.NONE) {
                                        DrawingPlacementBanner(
                                            activeTool = uiState.activeDrawingTool,
                                            magnetEnabled = false,
                                            continuousMode = uiState.continuousDrawingMode,
                                            draftStep = 1,
                                            onToggleMagnet = {},
                                            onToggleContinuous = { vm.toggleContinuousDrawingMode() },
                                            onCancel = { vm.setDrawingTool(DrawingToolType.NONE) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()
        val initialCount = vm.currentDrawings.value.size

        composeRule.activity.runOnUiThread {
            vm.setDrawingTool(DrawingToolType.BRUSH)
        }
        composeRule.waitForIdle()
        assertEquals(DrawingToolType.BRUSH, vm.uiState.value.activeDrawingTool)

        // Stroke 1 stays active in BRUSH mode after completion
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(Offset(width * 0.20f, centerY))
            moveTo(Offset(width * 0.38f, centerY - 40f))
            moveTo(Offset(width * 0.52f, centerY - 10f))
            up()
        }
        val d1 = System.currentTimeMillis() + 5_000L
        while (vm.currentDrawings.value.size < initialCount + 1 && System.currentTimeMillis() < d1) {
            Thread.sleep(25L)
            composeRule.waitForIdle()
        }
        assertTrue("Expected Brush stroke 1 to persist to Room DB", vm.currentDrawings.value.size >= initialCount + 1)
        assertEquals(DrawingToolType.BRUSH, vm.uiState.value.activeDrawingTool)

        // Stroke 2 without re-selecting BRUSH
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(Offset(width * 0.30f, centerY + 30f))
            moveTo(Offset(width * 0.48f, centerY + 60f))
            moveTo(Offset(width * 0.62f, centerY + 15f))
            up()
        }
        val d2 = System.currentTimeMillis() + 5_000L
        while (vm.currentDrawings.value.size < initialCount + 2 && System.currentTimeMillis() < d2) {
            Thread.sleep(25L)
            composeRule.waitForIdle()
        }
        assertTrue("Expected Brush stroke 2 to persist without re-selecting tool", vm.currentDrawings.value.size >= initialCount + 2)
        assertEquals(DrawingToolType.BRUSH, vm.uiState.value.activeDrawingTool)

        // 2-finger pinch-zoom navigates chart cleanly without saving a spurious brush stroke
        val spacingBefore = vpState.barSpacingPx
        val countBeforePinch = vm.currentDrawings.value.size
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            pinch(
                start0 = Offset(width * 0.35f, centerY),
                end0 = Offset(width * 0.20f, centerY),
                start1 = Offset(width * 0.45f, centerY),
                end1 = Offset(width * 0.65f, centerY)
            )
        }
        Thread.sleep(50L)
        composeRule.waitForIdle()
        assertNotEquals(spacingBefore, vpState.barSpacingPx)
        assertEquals(countBeforePinch, vm.currentDrawings.value.size)
        assertEquals(DrawingToolType.BRUSH, vm.uiState.value.activeDrawingTool)

        // Manual cancel deactivates BRUSH
        composeRule.onNodeWithTag("banner_cancel_drawing_button").performClick()
        composeRule.waitForIdle()
        assertEquals(DrawingToolType.NONE, vm.uiState.value.activeDrawingTool)
    }

    @Test
    fun drawingMathHitTestingAndLongShortNonInversionFixes() {
        val base = 1_700_000_000_000L
        val candles = (0 until 60).map { i ->
            val p = 100.0 + i * 2.0
            Candle(base + i * Timeframe.M15.ms, p, p + 4.0, p - 4.0, p + 1.0, 50.0, true)
        }
        val geo = ChartGeometry.compute(
            candles = candles,
            viewport = ChartViewportState(barSpacingPx = 14f, rightOffsetBars = 4f),
            plotLeft = 0f,
            plotRight = 900f,
            mainTop = 0f,
            mainBottom = 700f,
            subTop = 700f,
            subBottom = 700f
        )

        // 1. DISJOINT_CHANNEL second sloped line hit-testing
        val x1 = geo.barToX(10f)
        val x2 = geo.barToX(30f)
        val x3 = geo.barToX(15f)
        val y1 = geo.priceToMainY(120.0)
        val y2 = geo.priceToMainY(160.0)
        val y3 = geo.priceToMainY(105.0)
        val mirroredY2 = y3 - (y2 - y1)
        val midSecondLine = Offset((x3 + x2) * 0.5f, (y3 + mirroredY2) * 0.5f)
        val disjoint = ChartDrawingEntity(
            id = "disjoint_1",
            exchange = "BINANCE",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.DISJOINT_CHANNEL.name,
            timeMs1 = candles[10].openTimeMs,
            price1 = 120.0,
            timeMs2 = candles[30].openTimeMs,
            price2 = 160.0,
            timeMs3 = candles[15].openTimeMs,
            price3 = 105.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 1L
        )
        assertEquals(
            "disjoint_1",
            DrawingMath.hitTestDrawings(listOf(disjoint), midSecondLine, candles, geo, Timeframe.M15.ms)?.drawingId
        )

        // 2. Extended TREND_LINE hit-testing beyond P2 when extendRight = true
        val extendedTrend = ChartDrawingEntity(
            id = "trend_ext",
            exchange = "BINANCE",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = candles[10].openTimeMs,
            price1 = 120.0,
            timeMs2 = candles[20].openTimeMs,
            price2 = 140.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 2L,
            styleConfigJson = DrawingStyleConfig(extendRight = true).toJson()
        )
        val extPt = Offset(geo.barToX(35f), geo.priceToMainY(170.0))
        assertEquals(
            "trend_ext",
            DrawingMath.hitTestDrawings(listOf(extendedTrend), extPt, candles, geo, Timeframe.M15.ms)?.drawingId
        )

        // 3. FIB_CIRCLES ring hit-testing on left side of x1
        val fibCircle = ChartDrawingEntity(
            id = "fib_circle_1",
            exchange = "BINANCE",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.FIB_CIRCLES.name,
            timeMs1 = candles[25].openTimeMs,
            price1 = 150.0,
            timeMs2 = candles[30].openTimeMs,
            price2 = 150.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 3L
        )
        val rBase = kotlin.math.hypot(geo.barToX(30f) - geo.barToX(25f), 0f).coerceAtLeast(18f)
        val leftRingPt = Offset(geo.barToX(25f) - rBase, geo.priceToMainY(150.0))
        assertEquals(
            "fib_circle_1",
            DrawingMath.hitTestDrawings(listOf(fibCircle), leftRingPt, candles, geo, Timeframe.M15.ms)?.drawingId
        )

        // 4. PRICE_LABEL hit-testing on right side of pill
        val priceLabel = ChartDrawingEntity(
            id = "price_lbl_1",
            exchange = "BINANCE",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.PRICE_LABEL.name,
            timeMs1 = candles[20].openTimeMs,
            price1 = 150.0,
            timeMs2 = candles[20].openTimeMs,
            price2 = 150.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2f,
            lineStyle = "SOLID",
            labelText = "Target",
            createdAtMs = 4L
        )
        val rightPillPt = Offset(geo.barToX(20f) + 115f, geo.priceToMainY(150.0))
        assertEquals(
            "price_lbl_1",
            DrawingMath.hitTestDrawings(listOf(priceLabel), rightPillPt, candles, geo, Timeframe.M15.ms)?.drawingId
        )

        // 5. Long/Short non-inversion targets & drag clamping
        val (longSl, longTp) = DrawingMath.computeLongShortTargets(
            isLong = true,
            entry = 100.0,
            price2 = 90.0, // invalid TP below entry
            price3 = 110.0, // invalid SL above entry
            minTick = 0.5
        )
        assertTrue(longSl < 100.0)
        assertTrue(longTp > 100.0)
        assertTrue(DrawingMath.clampLongShortTpMove(isLong = true, entry = 100.0, newTp = 80.0, minTick = 0.5) >= 100.5)
        assertTrue(DrawingMath.clampLongShortSlMove(isLong = false, entry = 100.0, newSl = 85.0, minTick = 0.5) >= 100.5)
        assertEquals(108.0, DrawingMath.clampLongShortEntryMove(isLong = true, newEntry = 115.0, sl = 92.0, tp = 108.5, minTick = 0.5), 1e-6)
    }

    @Test
    fun longShortPositionStatsVisibilityTogglesAndBrushHidesCoords() {
        val cfg = DrawingStyleConfig(
            showPosRatio = true,
            showPosSideOutcome = false,
            showPosQty = false,
            showPosTargets = false
        )
        assertTrue(cfg.isPositionRatioOnly)
        val parsed = DrawingStyleConfig.fromJson(cfg.toJson())
        assertTrue(parsed.showPosRatio)
        assertFalse(parsed.showPosSideOutcome)
        assertFalse(parsed.showPosQty)
        assertFalse(parsed.showPosTargets)
        // Legacy JSON defaults all 4 stats flags to true
        val legacyParsed = DrawingStyleConfig.fromJson("{\"showLabels\":true}")
        assertTrue(legacyParsed.showPosRatio && legacyParsed.showPosSideOutcome && legacyParsed.showPosQty && legacyParsed.showPosTargets)

        val base = 1_700_000_000_000L
        val candles = (0 until 30).map { i ->
            Candle(base + i * Timeframe.M15.ms, 100.0 + i, 102.0 + i, 98.0 + i, 101.0 + i, 10.0, true)
        }
        var longEntity by mutableStateOf(
            ChartDrawingEntity(
                id = "pos_1",
                exchange = "BINANCE",
                symbol = "BTCUSDT",
                toolType = DrawingToolType.LONG_POSITION.name,
                timeMs1 = candles[5].openTimeMs,
                price1 = 100.0,
                timeMs2 = candles[18].openTimeMs,
                price2 = 120.0,
                price3 = 90.0,
                colorHex = 0xFFCCFF00L,
                strokeWidth = 2f,
                lineStyle = "SOLID",
                labelText = "",
                createdAtMs = 1L
            )
        )
        val brushEntity = longEntity.copy(
            id = "brush_1",
            toolType = DrawingToolType.BRUSH.name
        )
        var showQuickBar by mutableStateOf(true)
        var showCoordsDialog by mutableStateOf(false)
        var currentEntity by mutableStateOf(longEntity)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (showQuickBar) {
                                        DrawingQuickEditBar(
                                            drawing = currentEntity,
                                            minTick = 0.5,
                                            onChangeColor = {},
                                            onCycleLineStyle = {},
                                            onCycleStrokeWidth = {},
                                            onEditLabel = {},
                                            onEditCoords = { showCoordsDialog = true },
                                            onToggleLock = {},
                                            onDuplicate = {},
                                            onDelete = {},
                                            onDismissSelection = {},
                                            onUpdateStyleConfig = { next ->
                                                currentEntity = currentEntity.copy(styleConfigJson = next.toJson())
                                                longEntity = currentEntity
                                            }
                                        )
                                    }
                                    if (showCoordsDialog) {
                                        DrawingCoordinatesDialog(
                                            drawing = longEntity,
                                            minTick = 0.5,
                                            candles = candles,
                                            timeframeMs = Timeframe.M15.ms,
                                            maxZOrder = 1,
                                            onConfirmFull = { _, t1, p1, t2, p2, t3, p3, z, tfVis, stCfg ->
                                                longEntity = longEntity.copy(
                                                    timeMs1 = t1,
                                                    price1 = p1,
                                                    timeMs2 = t2,
                                                    price2 = p2,
                                                    timeMs3 = t3,
                                                    price3 = p3,
                                                    zOrder = z,
                                                    styleConfigJson = stCfg.toJson()
                                                )
                                                showCoordsDialog = false
                                            },
                                            onDismiss = { showCoordsDialog = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Default shows minimalist pill (name + color swatch) and hides secondary popovers
        composeRule.onNodeWithTag("quick_edit_compact_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_coords_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_pos_ratio_only").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(DrawingStyleConfig.fromJson(longEntity.styleConfigJson).isPositionRatioOnly)
        composeRule.onNodeWithText("R:R 1:2.0").assertIsDisplayed()

        // Open coords dialog and re-enable TP/SL stats + save
        composeRule.onNodeWithTag("quick_edit_coords_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_pos_all"))
        composeRule.onNodeWithTag("coords_pos_all").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coords_save_btn").performClick()
        composeRule.waitForIdle()
        val restored = DrawingStyleConfig.fromJson(longEntity.styleConfigJson)
        assertTrue(restored.showPosRatio && restored.showPosSideOutcome && restored.showPosQty && restored.showPosTargets)

        // BRUSH hides coords button (meaningless 2-vertex edit on multi-point stroke)
        composeRule.activity.runOnUiThread {
            currentEntity = brushEntity
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_coords_button").assertDoesNotExist()
    }

    @Test
    fun floatingFavoriteRailShowsOnlyFavoritesWithoutClutterControls() {
        var selectedTool by mutableStateOf(DrawingToolType.NONE)
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    FloatingFavoriteDrawingRail(
                                        activeTool = selectedTool,
                                        favoriteToolNames = setOf("TREND_LINE", "LONG_POSITION"),
                                        recentToolNames = listOf("XABCD_PATTERN", "POLYLINE"),
                                        initialCollapsed = false,
                                        onSelectTool = { selectedTool = it },
                                        onOpenAllTools = {}
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rail_tool_NONE").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_tool_TREND_LINE").assertIsDisplayed().performClick()
        assertEquals(DrawingToolType.TREND_LINE, selectedTool)
        composeRule.onNodeWithTag("rail_tool_LONG_POSITION").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_open_toolbar_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_rail_orientation_btn").assertIsDisplayed()

        // Recent non-favorite tools and redundant mode toggles are absent
        composeRule.onNodeWithTag("rail_tool_XABCD_PATTERN").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_tool_POLYLINE").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_direct_mode_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_magnet_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_angle_snap_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_continuous_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_lock_all_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_hide_all_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_trash_btn").assertDoesNotExist()
    }

    @Test
    fun longShortPositionColorsAreThemeIndependentAcrossStyleQuickEditCoordsAndTemplates() {
        // 1. Style JSON roundtrip + withPositionColorsFromPrefs + backup persistence
        val styled = DrawingStyleConfig(
            posProfitColorHex = 0xFF00E676L,
            posLossColorHex = 0xFFFF3B69L,
            posEntryColorHex = 0xFF2962FFL
        )
        val parsedStyle = DrawingStyleConfig.fromJson(styled.toJson())
        assertEquals(0xFF00E676L, parsedStyle.posProfitColorHex)
        assertEquals(0xFFFF3B69L, parsedStyle.posLossColorHex)
        assertEquals(0xFF2962FFL, parsedStyle.posEntryColorHex)

        val inherited = DrawingStyleConfig().withPositionColorsFromPrefs(
            profitHex = 0xFF22D3EEL,
            lossHex = 0xFFF59E0BL,
            entryHex = 0xFFA855F7L
        )
        assertEquals(0xFF22D3EEL, inherited.posProfitColorHex)
        assertEquals(0xFFF59E0BL, inherited.posLossColorHex)
        assertEquals(0xFFA855F7L, inherited.posEntryColorHex)

        val backupJson = LocalBackupManager.exportToJson(
            prefs = AppPrefs(
                themePresetId = "MONOCHROME",
                posProfitColorHex = 0xFF00E676L,
                posLossColorHex = 0xFFFF3B69L,
                posEntryColorHex = 0xFF2962FFL
            ),
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val restored = LocalBackupManager.parseBackupJson(backupJson, AppPrefs())
        assertTrue(restored != null)
        assertEquals(0xFF00E676L, restored!!.prefs.posProfitColorHex)
        assertEquals(0xFFFF3B69L, restored.prefs.posLossColorHex)
        assertEquals(0xFF2962FFL, restored.prefs.posEntryColorHex)

        // 2. UI flow under Monochrome theme for SHORT_POSITION & LONG_POSITION
        val base = 1_700_000_000_000L
        val candles = (0 until 20).map { i ->
            Candle(base + i * Timeframe.M15.ms, 100.0 + i, 102.0 + i, 98.0 + i, 101.0 + i, 10.0, true)
        }
        var shortEntity by mutableStateOf(
            ChartDrawingEntity(
                id = "short_color_1",
                exchange = "BINANCE",
                symbol = "BTCUSDT",
                toolType = DrawingToolType.SHORT_POSITION.name,
                timeMs1 = candles[4].openTimeMs,
                price1 = 110.0,
                timeMs2 = candles[14].openTimeMs,
                price2 = 95.0,
                price3 = 116.0,
                colorHex = 0xFFF4F4F6L,
                strokeWidth = 2f,
                lineStyle = "SOLID",
                labelText = "",
                createdAtMs = 1L
            )
        )
        var showCoordsDialog by mutableStateOf(false)
        var showTemplatesDialog by mutableStateOf(false)
        var savedDefaults by mutableStateOf<Triple<Long, Long, Long>?>(null)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    DrawingQuickEditBar(
                                        drawing = shortEntity,
                                        minTick = 0.5,
                                        onChangeColor = {},
                                        onCycleLineStyle = {},
                                        onCycleStrokeWidth = {},
                                        onEditLabel = {},
                                        onEditCoords = { showCoordsDialog = true },
                                        onToggleLock = {},
                                        onDuplicate = {},
                                        onDelete = {},
                                        onDismissSelection = {},
                                        onOpenTemplates = { showTemplatesDialog = true },
                                        onUpdateStyleConfig = { next ->
                                            shortEntity = shortEntity.copy(styleConfigJson = next.toJson())
                                        },
                                        onSaveDefaultPosColors = { p, l, e ->
                                            savedDefaults = Triple(p, l, e)
                                        }
                                    )
                                    if (showCoordsDialog) {
                                        DrawingCoordinatesDialog(
                                            drawing = shortEntity,
                                            minTick = 0.5,
                                            candles = candles,
                                            timeframeMs = Timeframe.M15.ms,
                                            maxZOrder = 1,
                                            onConfirmFull = { _, t1, p1, t2, p2, t3, p3, z, _, stCfg ->
                                                shortEntity = shortEntity.copy(
                                                    timeMs1 = t1,
                                                    price1 = p1,
                                                    timeMs2 = t2,
                                                    price2 = p2,
                                                    timeMs3 = t3,
                                                    price3 = p3,
                                                    zOrder = z,
                                                    styleConfigJson = stCfg.toJson()
                                                )
                                                showCoordsDialog = false
                                            },
                                            onDismiss = { showCoordsDialog = false }
                                        )
                                    }
                                    if (showTemplatesDialog) {
                                        DrawingTemplatesDialog(
                                            drawing = shortEntity,
                                            onApplyStyleConfig = { next ->
                                                shortEntity = shortEntity.copy(styleConfigJson = next.toJson())
                                            },
                                            onApplyTemplate = {},
                                            onSaveTemplate = {},
                                            onDeleteTemplate = {},
                                            onDismiss = { showTemplatesDialog = false },
                                            onSaveDefaultPosColors = { p, l, e ->
                                                savedDefaults = Triple(p, l, e)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Open Color & Style popover -> 1-tap Classic preset applies green/red/blue regardless of Monochrome theme
        composeRule.onNodeWithTag("quick_edit_color_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_color_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_pos_color_preset_classic").performScrollTo().performClick()
        composeRule.waitForIdle()
        var cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertEquals(DrawingColors.CLASSIC_POS_PROFIT_HEX, cfg.posProfitColorHex)
        assertEquals(DrawingColors.CLASSIC_POS_LOSS_HEX, cfg.posLossColorHex)
        assertEquals(DrawingColors.CLASSIC_POS_ENTRY_HEX, cfg.posEntryColorHex)

        // Pick a custom swatch for Loss (SL) and manual HEX for Entry
        composeRule.onNodeWithTag("quick_edit_pos_color_target_loss").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_pos_color_swatch_6").performScrollTo().performClick()
        composeRule.waitForIdle()
        cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertEquals(DrawingColors.palette[6], cfg.posLossColorHex)
        assertEquals(DrawingColors.CLASSIC_POS_PROFIT_HEX, cfg.posProfitColorHex)

        composeRule.onNodeWithTag("quick_edit_pos_color_target_entry").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_pos_color_manual_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_pos_color_manual_hex_input").performTextReplacement("#00BCD4")
        composeRule.waitForIdle()
        cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertEquals(0xFF00BCD4L, cfg.posEntryColorHex)

        // Save as default for future Long/Short drawings
        composeRule.onNodeWithTag("quick_edit_pos_color_save_default").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(
            Triple(DrawingColors.CLASSIC_POS_PROFIT_HEX, DrawingColors.palette[6], 0xFF00BCD4L),
            savedDefaults
        )

        // Reset to theme clears overrides
        composeRule.onNodeWithTag("quick_edit_pos_color_preset_theme").performScrollTo().performClick()
        composeRule.waitForIdle()
        cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertNull(cfg.posProfitColorHex)
        assertNull(cfg.posLossColorHex)
        assertNull(cfg.posEntryColorHex)

        // Coords dialog also edits position colors (open More popover from minimalist pill)
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_coords_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_pos_color_preset_classic"))
        composeRule.onNodeWithTag("coords_pos_color_preset_classic").performScrollTo().performClick()
        composeRule.onNodeWithTag("coords_save_btn").performClick()
        composeRule.waitForIdle()
        cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertEquals(DrawingColors.CLASSIC_POS_PROFIT_HEX, cfg.posProfitColorHex)

        // Templates dialog also allows resetting/customizing position colors
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_templates_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawing_templates_list").performScrollToNode(hasTestTag("tpl_pos_color_preset_theme"))
        composeRule.onNodeWithTag("tpl_pos_color_preset_theme").performScrollTo().performClick()
        composeRule.waitForIdle()
        cfg = DrawingStyleConfig.fromJson(shortEntity.styleConfigJson)
        assertNull(cfg.posProfitColorHex)
    }

    @Test
    fun allProposedThemePresetsRegisteredWithDistinctContrastAndCategories() {
        val presets = DegenThemePresets.presets
        assertEquals(listOf("MONOCHROME", "MONOCHROME_LIGHT"), presets.map { it.id })

        val monoDark = presets.first { it.id == "MONOCHROME" }
        assertTrue(monoDark.isDark)

        val monoLight = presets.first { it.id == "MONOCHROME_LIGHT" }
        assertFalse(monoLight.isDark)

        presets.forEach { spec ->
            assertNotEquals("${spec.id} bg and accent must differ", spec.bgHex, spec.accentHex)
            assertNotEquals("${spec.id} bull and bear must differ", spec.bullHex, spec.bearHex)
            val resolved = DegenPalette.fromConfig(
                isDarkMode = spec.isDark,
                accentHex = spec.accentHex,
                bgHex = spec.bgHex,
                surfaceHex = spec.surfaceHex,
                gridHex = spec.gridHex,
                bullHex = spec.bullHex,
                bearHex = spec.bearHex
            )
            assertEquals("${spec.id} isDark mismatch", spec.isDark, resolved.isDark)
            assertTrue("${spec.id} should be monochrome", resolved.isMonochrome)
        }
    }

    @Test
    fun visualThemePaletteBrowserFiltersAndAppliesMonochromeModes() {
        var prefs by mutableStateOf(AppPrefs(themePresetId = "MONOCHROME"))

        composeRule.setContent {
            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                DegenViewTheme(
                    isDarkMode = prefs.isDarkMode,
                    accentHex = prefs.accentColorHex,
                    chartBgHex = prefs.chartBgColorHex,
                    chartSurfaceHex = prefs.chartSurfaceColorHex,
                    gridHex = prefs.gridColorHex,
                    bullHex = prefs.bullCandleColorHex,
                    bearHex = prefs.bearCandleColorHex
                ) {
                    SettingsSheet(
                        prefs = prefs,
                        customProviders = emptyList(),
                        cachedCandleCount = 0,
                        configuredConnectionCount = 0,
                        onSetLanguage = {},
                        onSetFullScreenImmersive = {},
                        onSetPreferPolling = {},
                        onSetShowGrid = {},
                        onSetShowVolume = {},
                        onSetShowCountdown = {},
                        onSetShowLegendHud = {},
                        onSetCrosshairMagnet = {},
                        onSetCandleColors = { _, _ -> },
                        onApplyThemePreset = { preset ->
                            prefs = prefs.copy(
                                themePresetId = preset.id,
                                isDarkMode = preset.isDark,
                                accentColorHex = preset.accentHex,
                                chartBgColorHex = preset.bgHex,
                                chartSurfaceColorHex = preset.surfaceHex,
                                gridColorHex = preset.gridHex,
                                bullCandleColorHex = preset.bullHex,
                                bearCandleColorHex = preset.bearHex
                            )
                        },
                        onSetDarkMode = {},
                        onSetAccentColor = {},
                        onSetChartBgColor = {},
                        onSetProviderHidden = { _, _ -> },
                        onSetHistoryTargetBars = {},
                        onOpenBrokersHub = {},
                        onClearCandleCache = {},
                        onClearAllDrawings = {},
                        onDismiss = {},
                        initialTab = 2
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Open Themes & Palettes accordion
        composeRule.onNodeWithTag("settings_section_appearance_themes_header").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Active live visual preview banner is displayed
        composeRule.onNodeWithTag("active_palette_preview_card").performScrollTo().assertIsDisplayed()

        // Filter to Light theme -> MONOCHROME_LIGHT appears and applies on click
        composeRule.onNodeWithTag("theme_filter_LIGHT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_preset_MONOCHROME_LIGHT").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("MONOCHROME_LIGHT", prefs.themePresetId)
        assertFalse(prefs.isDarkMode)

        // Filter to Dark theme -> MONOCHROME appears and applies on click
        composeRule.onNodeWithTag("theme_filter_DARK").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_preset_MONOCHROME").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("MONOCHROME", prefs.themePresetId)
        assertTrue(prefs.isDarkMode)
    }

    @Test
    fun compactQuickEditBarHidesSecondaryMenusUntilMoreOrColorTappedForAllDrawings() {
        val trend = ChartDrawingEntity(
            id = "compact_trend_1",
            exchange = "BINANCE",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = 1_700_000_000_000L,
            price1 = 60_000.0,
            timeMs2 = 1_700_003_600_000L,
            price2 = 61_500.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = 1L
        )
        val fib = trend.copy(
            id = "compact_fib_1",
            toolType = DrawingToolType.FIB_RETRACEMENT.name
        )
        var current by mutableStateOf(trend)
        var styleCycled = 0
        var strokeCycled = 0
        var duplicated = false
        var nudgedDelta: Pair<Int, Int>? = null
        var primaryHeightPx = 0

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.ES)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    DrawingQuickEditBar(
                                        drawing = current,
                                        minTick = 0.5,
                                        onChangeColor = { current = current.copy(colorHex = it) },
                                        onCycleLineStyle = { styleCycled++ },
                                        onCycleStrokeWidth = { strokeCycled++ },
                                        onEditLabel = {},
                                        onEditCoords = {},
                                        onToggleLock = {},
                                        onDuplicate = { duplicated = true },
                                        onDelete = {},
                                        onDismissSelection = {},
                                        onNudge = { dB, dT -> nudgedDelta = dB to dT },
                                        onPrimaryBarHeightChanged = { primaryHeightPx = it }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Slim compact single row is shown; popovers start closed
        composeRule.onNodeWithTag("quick_edit_compact_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_color_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_more_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        assertTrue("Primary compact bar height should be reported", primaryHeightPx > 0)
        val compactOnlyHeight = primaryHeightPx

        // Tapping Color opens Color & Style popover without inflating primary bar height
        composeRule.onNodeWithTag("quick_edit_color_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        assertEquals(compactOnlyHeight, primaryHeightPx)
        composeRule.onNodeWithTag("quick_edit_style_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_stroke_button").performScrollTo().performClick()
        assertEquals(1, styleCycled)
        assertEquals(1, strokeCycled)

        // Tapping 3-dots opens More menu and closes Color popover
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertDoesNotExist()
        assertEquals(compactOnlyHeight, primaryHeightPx)

        composeRule.onNodeWithTag("quick_edit_duplicate_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("nudge_1_0").performScrollTo().performClick()
        assertTrue(duplicated)
        assertEquals(1 to 0, nudgedDelta)

        // Switching to another drawing type (FIB_RETRACEMENT) closes popovers cleanly
        composeRule.activity.runOnUiThread { current = fib }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_color_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_hide_button").performScrollTo().assertIsDisplayed()
    }
}

