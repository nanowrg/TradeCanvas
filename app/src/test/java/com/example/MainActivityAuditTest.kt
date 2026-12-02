package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DegenDatabase
import com.example.data.local.LocalBackupManager
import com.example.data.repository.AlertDispatcher
import com.example.data.security.UrlSecurityValidator
import com.example.engine.pine.MewEvoEvaluator
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.util.CompatBase64
import com.example.util.CompatTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.ui.chart.DrawingAnchorDragState
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.MultiPaneChartCanvas
import com.example.ui.theme.DegenViewTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MainActivityAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesAndNavigatesCoreSheetsWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("top_replay_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_alerts_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_replay").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_alerts").assertDoesNotExist()

        // Verify Watchlist / Markets sheet opens and closes cleanly
        composeRule.onNodeWithTag("ticker_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()

        // Open Alerts from TopTerminalBar next to Snapshot, test webhook validation, and close cleanly
        composeRule.onNodeWithTag("top_alerts_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("webhook_url_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("webhook_url_input").performTextInput("http://127.0.0.1:8080/hook")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_alerts_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings tab, verify Alerts sub-tab was removed, open Pine Script v6 Hub, and close cleanly
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_2").assertDoesNotExist()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_pine_studio_button").performClick()
        composeRule.waitForIdle()

        // Return to Chart and toggle drawing toolbar
        composeRule.onNodeWithTag("multi_pane_chart_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_drawing_toolbar_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("draw_tool_NONE").assertIsDisplayed()
        composeRule.onNodeWithTag("draw_undo_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun securityAudit_blocksSsrfCleartextAndSanitizesBackup() = runTest {
        val blockedUrls = listOf(
            "http://hooks.slack.com/services/a/b/c",
            "https://localhost/webhook",
            "https://127.0.0.1/hook",
            "https://169.254.169.254/latest/meta-data/",
            "https://192.168.1.50/internal",
            "https://10.0.0.5/api",
            "https://[::1]/hook",
            "https://[::ffff:127.0.0.1]/hook"
        )
        for (url in blockedUrls) {
            val res = UrlSecurityValidator.validateHttpsEndpoint(url)
            assertFalse("Expected URL to be blocked: $url", res.isValid)
        }
        assertTrue(UrlSecurityValidator.validateHttpsEndpoint("https://api.telegram.org/bot123/sendMessage").isValid)

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dispatcher = AlertDispatcher(ctx, DegenDatabase.getInstance(ctx).alertDao())
        val errStatus = dispatcher.testWebhook("http://169.254.169.254/latest/meta-data")
        assertTrue("Expected SSRF webhook test to fail early, got: $errStatus", errStatus.startsWith("ERR:"))

        val maliciousBackup = """
            {
              "format": "degenview_backup_v1",
              "prefs": {
                "language": "es",
                "webhookUrl": "http://127.0.0.1:9000/ssrf"
              }
            }
        """.trimIndent()
        val parsedMalicious = LocalBackupManager.parseBackupJson(maliciousBackup)
        assertNotNull(parsedMalicious)
        assertEquals("", parsedMalicious!!.prefs.webhookUrl)

        val validBackup = """
            {
              "format": "degenview_backup_v1",
              "prefs": {
                "language": "en",
                "webhookUrl": "https://hooks.example.com/alerts"
              }
            }
        """.trimIndent()
        val parsedValid = LocalBackupManager.parseBackupJson(validBackup)
        assertNotNull(parsedValid)
        assertEquals("https://hooks.example.com/alerts", parsedValid!!.prefs.webhookUrl)
        assertEquals(AppLanguage.EN, parsedValid.prefs.language)
    }

    @Test
    fun api24Compat_base64IsoTimeStringsAndDstSessionWindow_workReliably() {
        // I18n sealed interface sanity
        assertEquals("WS VIVO", stringsFor(AppLanguage.ES).liveWs)
        assertEquals("WS LIVE", stringsFor(AppLanguage.EN).liveWs)

        // Base64 roundtrip + invalid rejection
        val raw = byteArrayOf(0, 1, 2, -128, -1, 42, 99, 127)
        val encoded = CompatBase64.encodeToString(raw)
        assertArrayEquals(raw, CompatBase64.decode(encoded))
        assertEquals("aGVsbG8=", CompatBase64.encodeToString("hello".toByteArray()))
        assertEquals("hello", String(CompatBase64.decode("aGVsbG8=")))
        val malformedFailed = runCatching { CompatBase64.decode("not!valid*base64") }.isFailure
        assertTrue(malformedFailed)

        // ISO-8601 format & parse
        val sampleMs = 1_768_487_400_000L // 2026-01-15T14:30:00Z
        assertEquals("2026-01-15T14:30:00Z", CompatTime.formatIsoUtc(sampleMs))
        assertEquals(sampleMs, CompatTime.parseIsoToEpochMs("2026-01-15T14:30:00Z"))
        assertEquals(sampleMs + 123L, CompatTime.parseIsoToEpochMs("2026-01-15T14:30:00.123456Z"))
        assertEquals(sampleMs, CompatTime.parseIsoToEpochMs("2026-01-15 14:30:00"))
        assertEquals(sampleMs - 14 * 3600_000L - 1800_000L, CompatTime.parseIsoToEpochMs("2026-01-15"))
        assertEquals(sampleMs, CompatTime.parseIsoToEpochMs("2026-01-15T16:30:00+02:00"))

        // DST-aware SessionWindowChecker (NY 08:30-10:00 in winter EST UTC-5 = 13:30-15:00 UTC; summer EDT UTC-4 = 12:30-14:00 UTC)
        val nyChecker = MewEvoEvaluator.SessionWindowChecker(
            timeZone = CompatTime.resolveTimeZone("America/New_York"),
            sH = 8, sM = 30, eH = 10, eM = 0
        )
        // Thursday 2026-01-15T14:00:00Z -> 09:00 EST (inside)
        assertTrue(nyChecker.isInside(CompatTime.parseIsoToEpochMs("2026-01-15T14:00:00Z")!!))
        // Thursday 2026-07-16T13:00:00Z -> 09:00 EDT (inside)
        assertTrue(nyChecker.isInside(CompatTime.parseIsoToEpochMs("2026-07-16T13:00:00Z")!!))
        // Saturday 2026-01-17T14:00:00Z -> weekend (outside)
        assertFalse(nyChecker.isInside(CompatTime.parseIsoToEpochMs("2026-01-17T14:00:00Z")!!))
    }

    @Test
    fun chartCanvas_supportsMovableAimLongPlacementAndInteractiveReplayCut() {
        val tf = Timeframe.M15
        val base = 1_700_000_000_000L
        val candles = (0 until 60).map { i ->
            Candle(base + i * tf.ms, 100.0 + i, 105.0 + i, 95.0 + i, 102.0 + i, 10.0, true)
        }
        var createdDrawing: DrawingAnchorDragState? = null
        var pickedReplayIdx: Int? = null
        var activeTool by androidx.compose.runtime.mutableStateOf(DrawingToolType.LONG_POSITION)
        var replayPicking by androidx.compose.runtime.mutableStateOf(false)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MultiPaneChartCanvas(
                                    candles = candles,
                                    indicators = emptyList(),
                                    minTick = 0.01,
                                    timeframe = tf,
                                    onViewportChange = {},
                                    isReplayPickingCut = replayPicking,
                                    onReplayBarPicked = { pickedReplayIdx = it },
                                    activeDrawingTool = activeTool,
                                    onDrawingCreated = { createdDrawing = it }
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawing_aim_confirm_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick()
        composeRule.waitForIdle()
        val created = requireNotNull(createdDrawing)
        assertEquals(DrawingToolType.LONG_POSITION, created.toolType)
        assertTrue(created.price2 > created.price1)
        assertTrue(created.price3 < created.price1)

        activeTool = DrawingToolType.NONE
        replayPicking = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("replay_cut_confirm_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("replay_pick_minus10").performClick()
        composeRule.onNodeWithTag("confirm_replay_cut_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNotNull(pickedReplayIdx)

        // Long-press on chart triggers crosshair with a single '+' alert button (no duplicate HUD button)
        replayPicking = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(600L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(600L, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            up()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_plus_alert_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crosshair_quick_alert_button").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_plus_alert_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("on_chart_alert_config_card").assertIsDisplayed()
    }

    @Test
    fun module5_themesCandlesSingleHudAndLocalSessionSave() {
        // 1. 12 default themes + roundtrip persistence of bull/bear/hidden/order
        assertTrue(com.example.ui.theme.DegenThemePresets.presets.size >= 12)
        val roundtripPrefs = com.example.data.local.AppPrefs(
            themePresetId = "MIDNIGHT_GOLD",
            bullCandleColorHex = 0xFF22D3EEL,
            bearCandleColorHex = 0xFFFB7185L,
            chartBgColorHex = 0xFF0B0E14L,
            hiddenIndicatorIds = setOf("rsi_14"),
            subpaneOrder = listOf("macd_12_26_9", "rsi_14")
        )
        val exported = LocalBackupManager.exportToJson(
            prefs = roundtripPrefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)
        assertNotNull(parsed)
        assertEquals(0xFF22D3EEL, parsed!!.prefs.bullCandleColorHex)
        assertEquals(0xFFFB7185L, parsed.prefs.bearCandleColorHex)
        assertEquals(0xFF0B0E14L, parsed.prefs.chartBgColorHex)
        assertEquals(setOf("rsi_14"), parsed.prefs.hiddenIndicatorIds)
        assertEquals(listOf("macd_12_26_9", "rsi_14"), parsed.prefs.subpaneOrder)

        // 2. Single indicator HUD on chart tab & no duplicate save button initially
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_session_button").assertDoesNotExist()
        composeRule.onNodeWithTag("capture_snapshot_button").assertIsDisplayed()
        composeRule.onNodeWithTag("indicator_legend_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 3. Customize theme preset + bull/bear/bg colors in Settings -> Chart
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_preset_MIDNIGHT_GOLD").performScrollTo().performClick()
        composeRule.onNodeWithTag("chart_bg_swatch_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_candle_theme_card").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bull_color_swatch_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("bear_color_swatch_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        // 4. Unsaved changes show save_session_button next to Snapshot; clicking saves local session file
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onNodeWithTag("save_session_button").fetchSemanticsNode().let {
                it.layoutInfo.isPlaced && it.boundsInRoot.width > 0f
            }
        }
        val vm = androidx.lifecycle.ViewModelProvider(composeRule.activity)[com.example.viewmodel.TerminalViewModel::class.java]
        val sessionFile = java.io.File(
            vm.getApplication<android.app.Application>().filesDir,
            "degenview_local_session.json"
        )
        sessionFile.delete()
        composeRule.onNodeWithTag("save_session_button").assertIsDisplayed().performClick()
        val deadline = System.currentTimeMillis() + 5_000L
        while (!sessionFile.exists() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L)
            composeRule.waitForIdle()
        }
        composeRule.waitForIdle()
        assertTrue("Expected degenview_local_session.json to be written", sessionFile.exists())
        val savedSession = LocalBackupManager.parseBackupJson(sessionFile.readText())
        assertNotNull(savedSession)
        val midnightGold = com.example.ui.theme.DegenThemePresets.presets.first { it.id == "MIDNIGHT_GOLD" }
        val bgSwatches = com.example.ui.theme.DegenThemePresets.chartBgDarkSwatches +
            com.example.ui.theme.DegenThemePresets.chartBgLightSwatches
        assertEquals("CUSTOM", savedSession!!.prefs.themePresetId)
        assertEquals(midnightGold.accentHex, savedSession.prefs.accentColorHex)
        assertEquals(com.example.ui.theme.DegenThemePresets.bullCandleSwatches[2], savedSession.prefs.bullCandleColorHex)
        assertEquals(com.example.ui.theme.DegenThemePresets.bearCandleSwatches[3], savedSession.prefs.bearCandleColorHex)
        assertEquals(bgSwatches[1], savedSession.prefs.chartBgColorHex)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching { composeRule.onNodeWithTag("save_session_button").assertDoesNotExist(); true }.getOrDefault(false)
        }
    }

    @Test
    fun module1UiOverhaul_fxZenFavoriteTimeframesAndSymbolCycle() {
        composeRule.waitForIdle()

        // 1. Direct 'fx' Indicators button opens Side Drawer straight to Indicators tab
        composeRule.onNodeWithTag("top_indicators_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("side_drawer_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("close_side_drawer_button").performClick()
        composeRule.waitForIdle()

        // 2. Favorite timeframes pinning: 1m unpinned initially, pin it via picker star
        composeRule.onNodeWithTag("tf_chip_1m").assertDoesNotExist()
        composeRule.onNodeWithTag("timeframe_picker_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tf_star_1m").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tf_chip_1m").assertIsDisplayed()

        // 3. Symbol cycling prev/next when watchlist has multiple items
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeRule.onNodeWithTag("next_symbol_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("next_symbol_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prev_symbol_button").performClick()
        composeRule.waitForIdle()

        // 4. Zen fullscreen mode hides TopTerminalBar & shows exit_zen_mode_button, then restores
        composeRule.onNodeWithTag("zen_mode_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_zen_mode_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_indicators_button").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_settings").assertDoesNotExist()

        composeRule.onNodeWithTag("exit_zen_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_indicators_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        // 5. favoriteTimeframes backup roundtrip
        val prefs = com.example.data.local.AppPrefs(favoriteTimeframes = setOf("1m", "15m", "4h"))
        val exported = LocalBackupManager.exportToJson(
            prefs = prefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)
        assertNotNull(parsed)
        assertEquals(setOf("1m", "15m", "4h"), parsed!!.prefs.favoriteTimeframes)
    }

    @Test
    fun module2ChartProTools_scalesAxisGesturesRulerGoToDateAndWatermark() {
        val tf = Timeframe.M15
        val base = 1_700_000_000_000L
        val candles = (0 until 120).map { i ->
            val p = 100.0 + i * 2.0
            Candle(base + i * tf.ms, p, p + 4.0, p - 3.0, p + 1.0, 10.0, true)
        }

        // 1. ChartGeometry LOG, PERCENT, and INVERTED math roundtrip
        val logGeo = com.example.ui.chart.ChartGeometry.compute(
            candles = candles,
            viewport = com.example.ui.chart.ChartViewportState(
                scaleMode = com.example.ui.chart.PriceScaleMode.LOG,
                invertPriceAxis = false
            ),
            plotLeft = 0f,
            plotRight = 700f,
            mainTop = 10f,
            mainBottom = 510f,
            subTop = 510f,
            subBottom = 510f
        )
        val y200Log = logGeo.priceToMainY(200.0)
        assertEquals(200.0, logGeo.mainYToPrice(y200Log), 1e-3)

        val invPctGeo = com.example.ui.chart.ChartGeometry.compute(
            candles = candles,
            viewport = com.example.ui.chart.ChartViewportState(
                scaleMode = com.example.ui.chart.PriceScaleMode.PERCENT,
                invertPriceAxis = true
            ),
            plotLeft = 0f,
            plotRight = 700f,
            mainTop = 10f,
            mainBottom = 510f,
            subTop = 510f,
            subBottom = 510f
        )
        assertTrue(invPctGeo.priceToMainY(150.0) < invPctGeo.priceToMainY(300.0))
        val pctLabel = invPctGeo.formatAxisPrice(invPctGeo.percentBasePrice * 1.1, 0.01)
        assertTrue("Expected positive percent string, got $pctLabel", pctLabel.startsWith("+10.00%"))

        // 2. Backup roundtrip for showWatermark, priceScaleMode, invertPriceAxis
        val mod2Prefs = com.example.data.local.AppPrefs(
            showWatermark = false,
            priceScaleMode = "LOG",
            invertPriceAxis = true
        )
        val exported = LocalBackupManager.exportToJson(
            prefs = mod2Prefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)
        assertNotNull(parsed)
        assertFalse(parsed!!.prefs.showWatermark)
        assertEquals("LOG", parsed.prefs.priceScaleMode)
        assertTrue(parsed.prefs.invertPriceAxis)

        // 3. Standalone MultiPaneChartCanvas: Scale pills, Ruler, Go-to-Date & Double-tap Axis Resets
        var vpState by mutableStateOf(com.example.ui.chart.ChartViewportState())
        var drawingCreatedCount = 0
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MultiPaneChartCanvas(
                                    candles = candles,
                                    indicators = emptyList(),
                                    minTick = 0.01,
                                    timeframe = tf,
                                    viewport = vpState,
                                    onViewportChange = { vpState = it },
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    activeDrawingTool = DrawingToolType.NONE,
                                    onDrawingCreated = { drawingCreatedCount++ },
                                    symbolLabel = "BTC/USDT"
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Scale pills: LOG, %, INV
        composeRule.onNodeWithTag("scale_mode_log").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.ui.chart.PriceScaleMode.LOG, vpState.scaleMode)

        composeRule.onNodeWithTag("scale_mode_percent").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.ui.chart.PriceScaleMode.PERCENT, vpState.scaleMode)

        composeRule.onNodeWithTag("scale_mode_invert").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(vpState.invertPriceAxis)

        // Ruler: activate -> drag/tap -> badge visible without persisting drawings -> close
        composeRule.onNodeWithTag("chart_ruler_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.65f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.65f, height * 0.35f))
        }
        composeRule.waitForIdle()
        assertEquals(0, drawingCreatedCount)
        composeRule.onNodeWithTag("ruler_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertDoesNotExist()

        // Go to Date dialog: preset start + Apply shifts rightOffsetBars left
        composeRule.onNodeWithTag("go_to_date_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("go_to_date_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("go_to_date_preset_start").performClick()
        composeRule.onNodeWithTag("go_to_date_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("go_to_date_dialog").assertDoesNotExist()
        assertTrue("Expected jump to earlier date to shift rightOffsetBars negative, got ${vpState.rightOffsetBars}", vpState.rightOffsetBars < -5f)

        // Double-tap Y-axis resets autoFit=true without resetting rightOffsetBars
        val savedRightOffset = -24f
        vpState = vpState.copy(autoFit = false, rightOffsetBars = savedRightOffset, barSpacingPx = 22f)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            doubleClick(androidx.compose.ui.geometry.Offset(right - 12f, centerY))
        }
        composeRule.waitForIdle()
        assertTrue(vpState.autoFit)
        assertEquals(savedRightOffset, vpState.rightOffsetBars, 0.01f)

        // Double-tap X-axis resets barSpacingPx=14f & rightOffsetBars=8f while leaving autoFit=false untouched
        vpState = vpState.copy(autoFit = false, barSpacingPx = 26f, rightOffsetBars = -20f)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            doubleClick(androidx.compose.ui.geometry.Offset(centerX, bottom - 6f))
        }
        composeRule.waitForIdle()
        assertFalse(vpState.autoFit)
        assertEquals(14f, vpState.barSpacingPx, 0.01f)
        assertEquals(8f, vpState.rightOffsetBars, 0.01f)
    }
}
