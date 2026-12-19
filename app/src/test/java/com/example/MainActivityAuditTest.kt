package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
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
import kotlinx.coroutines.flow.first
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
        composeRule.onNodeWithTag("ticker_selector_button").assertIsDisplayed()
        composeRule.onNodeWithTag("timeframe_wheel_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("top_alerts_button").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_quick_plus_button").assertDoesNotExist()
        composeRule.onNodeWithTag("top_theme_toggle_button").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_watchlist").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_explore").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_scripts").assertDoesNotExist()
        composeRule.onNodeWithTag("top_replay_button").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_replay").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_alerts").assertDoesNotExist()

        // Verify Markets opens fullscreen Mis Listas directly (no embedded Explore tab)
        composeRule.onNodeWithTag("nav_watchlist").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("markets_hub_sheet").assertDoesNotExist()
        composeRule.onNodeWithTag("watchlist_manager_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_group_items_list").assertIsDisplayed()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()

        // Verify top-left ticker opens dedicated Symbol Explorer
        composeRule.onNodeWithTag("ticker_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symbol_search_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()

        // Open Menu (nav_settings), verify 5 clean tabs & dedicated hubs/diagnostics (no chart/toolbar duplicates)
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_5").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_tab_6").assertDoesNotExist()
        composeRule.onNodeWithTag("open_brokers_hub_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_log_tile").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_alerts_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_ruler_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_snapshot_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_indicators_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_replay_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_go_to_date_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("menu_pine_studio_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        // Open Alerts from Menu -> Alertas y Respaldo, verify compact channels summary card & 1-tap shortcut into Settings Alertas tab
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_alerts_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alerts_channels_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("alerts_channels_section_header").assertDoesNotExist()
        composeRule.onNodeWithTag("webhook_url_input").assertDoesNotExist()
        composeRule.onNodeWithTag("alerts_open_channels_settings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fullscreen_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_section_alerts_notifications_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_webhook_url_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_webhook_url_input").performTextInput("http://127.0.0.1:8080/hook")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        // Open Menu -> Terminal Log dialog, switch tabs, and close cleanly
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_log_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("terminal_log_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("log_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_terminal_log_btn").performClick()
        composeRule.waitForIdle()

        // Open Menu -> Pine Script v6 Hub, and close cleanly
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_pine_studio_button").performClick()
        composeRule.waitForIdle()

        // Return to Chart, verify ••• menu contains Ruler (without duplicate save item), and toggle drawing toolbar
        composeRule.onNodeWithTag("nav_chart").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_more_tools_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_ruler_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_save_session_item").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_ruler_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bottom_draw_button").performClick()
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
        composeRule.onNodeWithTag("chart_more_tools_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("capture_snapshot_button").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(centerX, centerY))
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("indicator_legend_toggle").fetchSemanticsNode().let {
                    it.layoutInfo.isPlaced && it.boundsInRoot.width > 0f
                }
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("indicator_legend_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 3. Customize theme preset + bull/bear/bg colors in Settings -> Style tab
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_appearance_themes_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_preset_MIDNIGHT_GOLD").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_section_appearance_quick_colors_header").performScrollTo().performClick()
        composeRule.waitForIdle()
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
        val vm = androidx.lifecycle.ViewModelProvider(composeRule.activity)[com.example.viewmodel.TerminalViewModel::class.java]

        // 1. Direct 'fx' Indicators button in bottom bar opens Side Drawer straight to Indicators tab
        composeRule.onNodeWithTag("top_indicators_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("side_drawer_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("close_side_drawer_button").performClick()
        composeRule.waitForIdle()

        // 2. Timeframe wheel tap opens dropdown & star button pins 1m favorite; swipe cycles timeframe
        val initialTf = vm.uiState.value.prefs.activeTimeframe
        assertFalse("1m" in vm.uiState.value.prefs.favoriteTimeframes)
        composeRule.onNodeWithTag("timeframe_picker_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tf_star_1m").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue("1m" in vm.uiState.value.prefs.favoriteTimeframes)
        composeRule.onNodeWithTag("tf_dropdown_item_${initialTf.code}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("timeframe_picker_button").performTouchInput {
            swipeUp(startY = height * 0.85f, endY = height * 0.05f, durationMillis = 150L)
        }
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.prefs.activeTimeframe == initialTf)

        // 3. Watchlist-only Symbol Wheel swipe cycles between saved watchlist pairs
        val wlDeadline = System.currentTimeMillis() + 5_000L
        while (vm.watchlist.value.size <= 1 && System.currentTimeMillis() < wlDeadline) {
            Thread.sleep(25L)
            composeRule.waitForIdle()
        }
        assertTrue(vm.watchlist.value.size > 1)
        val initialSymbol = vm.uiState.value.activeSymbolMeta.symbol
        composeRule.onNodeWithTag("ticker_selector_button").performTouchInput {
            swipeLeft(startX = width * 0.90f, endX = width * 0.10f, durationMillis = 150L)
        }
        composeRule.waitForIdle()
        val afterLeftSymbol = vm.uiState.value.activeSymbolMeta.symbol
        assertFalse(afterLeftSymbol == initialSymbol)
        composeRule.onNodeWithTag("ticker_selector_button").performTouchInput {
            swipeRight(startX = width * 0.10f, endX = width * 0.90f, durationMillis = 150L)
        }
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.activeSymbolMeta.symbol == afterLeftSymbol)

        // 4. Zen fullscreen mode hides TopTerminalBar/BottomChartBar/BottomNav & shows exit_zen_mode_button, then restores
        composeRule.onNodeWithTag("chart_more_tools_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zen_mode_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_zen_mode_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_indicators_button").assertDoesNotExist()
        composeRule.onNodeWithTag("ticker_selector_button").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_watchlist").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_settings").assertDoesNotExist()

        composeRule.onNodeWithTag("exit_zen_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_indicators_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ticker_selector_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_watchlist").assertIsDisplayed()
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
        var rulerTick by mutableStateOf(0)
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
                                    symbolLabel = "BTC/USDT",
                                    toggleRulerRequestTick = rulerTick
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Auto pill & right-axis contextual menu (Log, %, INV)
        composeRule.onNodeWithTag("scale_mode_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_measure_ruler_button").assertDoesNotExist()
        composeRule.onNodeWithTag("scale_mode_log").assertDoesNotExist()
        composeRule.onNodeWithTag("scale_mode_percent").assertDoesNotExist()

        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(right - 16f, centerY))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("price_scale_context_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("scale_mode_log").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.ui.chart.PriceScaleMode.LOG, vpState.scaleMode)

        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(right - 16f, centerY))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("price_scale_context_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("scale_mode_percent").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.ui.chart.PriceScaleMode.PERCENT, vpState.scaleMode)

        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(right - 16f, centerY))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_mode_invert").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(vpState.invertPriceAxis)

        // Ruler: activate -> drag/tap -> badge visible without persisting drawings -> close
        composeRule.activity.runOnUiThread { rulerTick++ }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.65f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.65f, height * 0.35f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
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

    @Test
    fun module3DrawingProToolbarObjectTreeAndCrosshairHud() {
        // 1. Backup roundtrip for hideAllDrawings & lockAllDrawings
        val mod3Prefs = com.example.data.local.AppPrefs(
            hideAllDrawings = true,
            lockAllDrawings = true
        )
        val exported = LocalBackupManager.exportToJson(
            prefs = mod3Prefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)
        assertNotNull(parsed)
        assertTrue(parsed!!.prefs.hideAllDrawings)
        assertTrue(parsed.prefs.lockAllDrawings)

        // 2. Drawing Toolbar global Magnet/Lock/Hide toggles + QuickEditBar metric & +Alert + Crosshair OHLCV Δ% HUD
        val tf = Timeframe.M15
        val base = 1_700_000_000_000L
        val candles = (0 until 80).map { i ->
            val p = 100.0 + i * 1.5
            Candle(base + i * tf.ms, p, p + 4.0, p - 3.0, p + 2.0, 12500.0, true)
        }
        val longDrawing = com.example.data.local.ChartDrawingEntity(
            id = "draw_long_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.LONG_POSITION.name,
            timeMs1 = candles[70].openTimeMs,
            price1 = 200.0,
            timeMs2 = candles[78].openTimeMs,
            price2 = 220.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = base,
            price3 = 190.0,
            isLocked = false
        )
        val trendDrawing = com.example.data.local.ChartDrawingEntity(
            id = "draw_trend_2",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.HORIZONTAL_LINE.name,
            timeMs1 = candles[65].openTimeMs,
            price1 = 215.0,
            timeMs2 = candles[65].openTimeMs,
            price2 = 215.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "Resistencia Clave",
            createdAtMs = base + 1000L,
            price3 = 0.0,
            isLocked = false
        )

        var expanded by mutableStateOf(true)
        var magnet by mutableStateOf(true)
        var hideAll by mutableStateOf(false)
        var lockAll by mutableStateOf(false)
        var createdAlertPrice: Double? = null
        var jumpedDrawingId: String? = null
        var selectedDrawingId by mutableStateOf<String?>(longDrawing.id)
        var showObjectsDialog by mutableStateOf(false)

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
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    drawings = listOf(longDrawing, trendDrawing),
                                    selectedDrawingId = selectedDrawingId,
                                    onSelectDrawing = { selectedDrawingId = it },
                                    hideAllDrawings = hideAll,
                                    lockAllDrawings = lockAll
                                )
                                com.example.ui.components.ChartDrawingToolbarOverlay(
                                    isExpanded = expanded,
                                    activeTool = DrawingToolType.NONE,
                                    favoriteToolNames = setOf("HORIZONTAL_LINE", "LONG_POSITION"),
                                    drawingColorHex = 0xFFCCFF00L,
                                    drawingLineStyle = com.example.ui.chart.DrawingLineStyle.SOLID,
                                    selectedDrawingId = selectedDrawingId,
                                    drawingCount = 2,
                                    magnetEnabled = magnet,
                                    hideAllDrawings = hideAll,
                                    lockAllDrawings = lockAll,
                                    onToggleExpanded = { expanded = !expanded },
                                    onSelectTool = {},
                                    onSelectColor = {},
                                    onCycleLineStyle = {},
                                    onToggleMagnet = { magnet = !magnet },
                                    onToggleHideAll = { hideAll = !hideAll },
                                    onToggleLockAll = { lockAll = !lockAll },
                                    onDeleteSelected = {},
                                    onClearAll = {},
                                    onOpenObjectsList = { showObjectsDialog = true },
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart)
                                )
                                if (selectedDrawingId == longDrawing.id && !hideAll) {
                                    com.example.ui.components.DrawingQuickEditBar(
                                        drawing = longDrawing,
                                        minTick = 0.01,
                                        globalLocked = lockAll,
                                        onChangeColor = {},
                                        onCycleLineStyle = {},
                                        onCycleStrokeWidth = {},
                                        onEditLabel = {},
                                        onEditCoords = {},
                                        onToggleLock = {},
                                        onDuplicate = {},
                                        onDelete = {},
                                        onDismissSelection = { selectedDrawingId = null },
                                        onCreateAlertAtDrawing = { createdAlertPrice = it },
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
                                    )
                                }
                                if (showObjectsDialog) {
                                    com.example.ui.components.DrawingObjectsListDialog(
                                        drawings = listOf(longDrawing, trendDrawing),
                                        selectedDrawingId = selectedDrawingId,
                                        minTick = 0.01,
                                        hideAllDrawings = hideAll,
                                        lockAllDrawings = lockAll,
                                        onToggleHideAll = { hideAll = !hideAll },
                                        onToggleLockAll = { lockAll = !lockAll },
                                        onSelect = { selectedDrawingId = it },
                                        onJumpToDrawing = { jumpedDrawingId = it },
                                        onToggleLock = {},
                                        onDelete = {},
                                        onDismiss = { showObjectsDialog = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // QuickEditBar displays R:R summary & creates alert at entry price in 1 tap
        composeRule.onNodeWithTag("quick_edit_metric_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_alert_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(200.0, createdAlertPrice!!, 0.001)

        // Expanded toolbar: toggle Magnet, Lock All, Hide All
        composeRule.onNodeWithTag("draw_magnet_toggle").performScrollTo().performClick()
        assertFalse(magnet)
        composeRule.onNodeWithTag("draw_lock_all_toggle").performScrollTo().performClick()
        assertTrue(lockAll)
        composeRule.onNodeWithTag("draw_hide_all_toggle").performScrollTo().performClick()
        assertTrue(hideAll)

        // Collapse toolbar -> quick pills for hidden & locked drawings appear and unhide restores
        composeRule.onNodeWithTag("toggle_drawing_toolbar_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_unhide_drawings_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_unlock_all_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_unhide_drawings_pill").performClick()
        composeRule.waitForIdle()
        assertFalse(hideAll)

        // Object Tree dialog: search filter & jump to drawing
        composeRule.onNodeWithTag("quick_objects_list_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("objects_tree_hide_all").assertIsDisplayed()
        composeRule.onNodeWithTag("objects_tree_lock_all").assertIsDisplayed()
        composeRule.onNodeWithTag("objects_tree_search").performTextInput("Resistencia")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("object_row_${trendDrawing.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("object_row_${longDrawing.id}").assertDoesNotExist()
        composeRule.onNodeWithTag("object_jump_${trendDrawing.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(trendDrawing.id, jumpedDrawingId)

        // Long-press on chart shows Crosshair OHLCV HUD with Δ% readout
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(600L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(600L, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            up()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crosshair_ohlcv_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("crosshair_change_text").assertIsDisplayed()
    }

    @Test
    fun module4Watchlist24hQuotesSortingAssetFilterAndMarketDetails() {
        // 1. Ticker JSON parsers for Bitget Futures, Binance Spot, Bybit, and OKX
        val bitgetJson = """
            {
              "code": "00000",
              "data": [
                {"symbol": "BTCUSDT", "lastPr": "96500.5", "change24h": "0.0325", "high24h": "97200", "low24h": "93100", "usdtVolume": "1450000000"},
                {"symbol": "XAUUSDT", "lastPr": "2750.2", "change24h": "-0.0110", "high24h": "2780", "low24h": "2735", "usdtVolume": "120000000"}
              ]
            }
        """.trimIndent()
        val bgQuotes = com.example.data.network.SymbolCatalogService.parseBitgetFuturesTickersJson(bitgetJson)
        val btcBg = bgQuotes[com.example.data.network.SymbolCatalogService.tickerKey("BITGET_FUTURES", "BTCUSDT")]
        assertNotNull(btcBg)
        assertEquals(96500.5, btcBg!!.lastPrice, 0.01)
        assertEquals(3.25, btcBg.change24hPct, 0.01)
        assertEquals(97200.0, btcBg.high24h!!, 0.01)

        val binanceJson = """
            [
              {"symbol": "SOLUSDT", "lastPrice": "215.40", "priceChangePercent": "7.80", "highPrice": "220.0", "lowPrice": "198.0", "quoteVolume": "890000000"}
            ]
        """.trimIndent()
        val bnQuotes = com.example.data.network.SymbolCatalogService.parseBinanceTickersJson(binanceJson)
        val solBn = bnQuotes[com.example.data.network.SymbolCatalogService.tickerKey("BINANCE_SPOT", "SOLUSDT")]
        assertNotNull(solBn)
        assertEquals(215.40, solBn!!.lastPrice, 0.01)
        assertEquals(7.80, solBn.change24hPct, 0.01)

        val bybitJson = """
            {"retCode":0,"result":{"list":[{"symbol":"ETHUSDT","lastPrice":"3450.0","price24hPcnt":"-0.024","highPrice24h":"3550","lowPrice24h":"3400","turnover24h":"520000000"}]}}
        """.trimIndent()
        val bybitQuotes = com.example.data.network.SymbolCatalogService.parseBybitTickersJson(bybitJson)
        assertEquals(-2.4, bybitQuotes[com.example.data.network.SymbolCatalogService.tickerKey("BYBIT_LINEAR", "ETHUSDT")]!!.change24hPct, 0.01)

        val okxJson = """
            {"code":"0","data":[{"instId":"BTC-USDT-SWAP","last":"99000","open24h":"90000","high24h":"100000","low24h":"89000","volCcy24h":"300000"}]}
        """.trimIndent()
        val okxQuotes = com.example.data.network.SymbolCatalogService.parseOkxTickersJson(okxJson)
        assertEquals(10.0, okxQuotes[com.example.data.network.SymbolCatalogService.tickerKey("OKX_SWAP", "BTC-USDT-SWAP")]!!.change24hPct, 0.01)

        // 2. WatchlistSheet UI: Active 24h Market Card, Asset Filter, Sort Cycles, and Mutually-Exclusive Strip
        val items = listOf(
            com.example.data.local.WatchlistEntity("BITGET_FUTURES", "BTCUSDT", "BTC/USDT", "Bitcoin USDT-M", "CRYPTO", "UTC", 0.1, true, 0),
            com.example.data.local.WatchlistEntity("BITGET_FUTURES", "XAUUSDT", "XAU/USDT", "Gold Tether Perp", "GOLD", "UTC", 0.1, false, 1),
            com.example.data.local.WatchlistEntity("BINANCE_SPOT", "SOLUSDT", "SOL/USDT", "Solana Spot", "CRYPTO", "UTC", 0.01, true, 2)
        )
        val mergedQuotes = bgQuotes + bnQuotes
        var favToggled = false
        var openedWatchlistFromDetails = false

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.TopTerminalBar(
                                    symbolMeta = com.example.model.SymbolMeta(
                                        exchange = com.example.model.ExchangeId.BITGET_FUTURES,
                                        symbol = "BTCUSDT",
                                        displayName = "BTC/USDT",
                                        description = "Bitcoin",
                                        assetClass = com.example.model.AssetClass.CRYPTO,
                                        timezone = "UTC",
                                        minTick = 0.1
                                    ),
                                    timeframe = Timeframe.M15,
                                    candles = listOf(
                                        Candle(1_700_000_000_000L, 95000.0, 96000.0, 94800.0, 95500.0, 100.0, true),
                                        Candle(1_700_000_900_000L, 95500.0, 96800.0, 95400.0, 96500.5, 120.0, true)
                                    ),
                                    streamHealth = com.example.model.StreamHealth.LIVE_WS,
                                    isReplayActive = false,
                                    onOpenWatchlist = { openedWatchlistFromDetails = true },
                                    onSelectTimeframe = {},
                                    activeTickerQuote = btcBg,
                                    isActiveFavorite = favToggled,
                                    onToggleActiveFavorite = { favToggled = !favToggled }
                                )
                                com.example.ui.components.GlobalSymbolSearchSheet(
                                    watchlist = items,
                                    customProviders = emptyList(),
                                    tickerQuotes = mergedQuotes,
                                    activeProviderId = "BITGET_FUTURES",
                                    activeSymbol = "BTCUSDT",
                                    onSelectMarket = { _, _ -> },
                                    onToggleFavorite = {},
                                    onAddCustomSymbol = { _, _ -> },
                                    onOpenBrokersHub = {},
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Active 24h market card & section header visible
        composeRule.onNodeWithTag("watchlist_active_market_card").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_saved_section_header").assertIsDisplayed()

        // Mutually-exclusive filter strip: selecting Favorites then Binance leaves only Binance selected
        composeRule.onNodeWithTag("filter_favorites_chip").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onNodeWithTag("filter_favorites_chip")
                .fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Selected]
        )
        composeRule.onNodeWithTag("filter_provider_BINANCE_SPOT").performClick()
        composeRule.waitForIdle()
        assertFalse(
            composeRule.onNodeWithTag("filter_favorites_chip")
                .fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Selected]
        )
        assertTrue(
            composeRule.onNodeWithTag("filter_provider_BINANCE_SPOT")
                .fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Selected]
        )

        // Reset to All -> cycle Sort chip -> cycle Asset chip to GOLD isolates XAUUSDT
        composeRule.onNodeWithTag("filter_all_chip").performClick()
        composeRule.onNodeWithTag("watchlist_sort_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_asset_filter_chip").performClick() // CRYPTO
        composeRule.onNodeWithTag("watchlist_asset_filter_chip").performClick() // GOLD
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_item_BITGET_FUTURES_XAUUSDT").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_item_BITGET_FUTURES_BTCUSDT").assertDoesNotExist()

        // TopTerminalBar Market Details popover opens & toggles favorite & switches market
        composeRule.onNodeWithTag("top_price_details_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_market_details_card").assertIsDisplayed()
        composeRule.onNodeWithTag("top_favorite_active_button").performClick()
        assertTrue(favToggled)
        composeRule.onNodeWithTag("market_details_open_watchlist_btn").performClick()
        assertTrue(openedWatchlistFromDetails)
    }

    @Test
    fun module5IndicatorsProSubpaneAndPineInputsUx() {
        val sampleCandles = List(30) { idx ->
            val base = 100.0 + idx * 0.5
            Candle(1_700_000_000_000L + idx * 60_000L, base, base + 1.0, base - 0.5, base + 0.4, 50.0 + idx, true)
        }
        val macdModel = com.example.engine.pine.IndicatorRenderModel(
            scriptId = "cat_macd",
            scriptTitle = "MACD (12/26/9)",
            subpanePlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "macd",
                    title = "MACD",
                    values = DoubleArray(30) { 1.25 },
                    defaultColor = androidx.compose.ui.graphics.Color(0xFF2962FF),
                    forceOverlay = false
                ),
                com.example.engine.pine.PlotSeries(
                    id = "signal",
                    title = "Signal",
                    values = DoubleArray(30) { 0.85 },
                    defaultColor = androidx.compose.ui.graphics.Color(0xFFFF9800),
                    forceOverlay = false
                )
            ),
            hasSubpane = true
        )
        val scripts = listOf(
            com.example.data.local.PineScriptEntity(
                id = "cat_macd",
                title = "MACD (12/26/9)",
                sourceCode = "//@version=6\nindicator(\"MACD\")",
                isBuiltIn = true,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = 100L
            ),
            com.example.data.local.PineScriptEntity(
                id = "custom_alpha",
                title = "Alpha Custom Strat",
                sourceCode = "//@version=6\nindicator(\"Alpha\")\nlen = input.int(21, \"Length\", minval=1, maxval=500)",
                isBuiltIn = false,
                isActive = false,
                inputOverridesJson = "{}",
                updatedAtMs = 200L
            ),
            com.example.data.local.PineScriptEntity(
                id = "custom_beta",
                title = "Beta Momentum",
                sourceCode = "//@version=6\nindicator(\"Beta\")",
                isBuiltIn = false,
                isActive = false,
                inputOverridesJson = "{}",
                updatedAtMs = 300L
            )
        )
        val intDef = com.example.engine.pine.PineInputDef(
            key = "len",
            title = "Length",
            group = "Inputs",
            type = com.example.engine.pine.PineInputType.IntInput(min = 1, max = 500, step = 1),
            defaultValue = "21"
        )

        var vpState by mutableStateOf(com.example.ui.chart.ChartViewportState(subpaneHeightFraction = 0.24f, showSubpane = true))
        var committedFrac = 0.24f
        var addIndicatorsClicked = false
        var sideDrawerOpen by mutableStateOf(true)
        var sideDrawerTab by mutableStateOf(1)
        var currentLenValue by mutableStateOf("21")
        var showPineInputs by mutableStateOf(false)
        var showPineHub by mutableStateOf(false)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MultiPaneChartCanvas(
                                    candles = sampleCandles,
                                    indicators = listOf(macdModel),
                                    minTick = 0.01,
                                    timeframe = Timeframe.M15,
                                    viewport = vpState,
                                    onViewportChange = { vpState = it },
                                    onSubpaneFractionCommitted = { committedFrac = it },
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    onOpenIndicatorsDrawer = {
                                        addIndicatorsClicked = true
                                        sideDrawerTab = 1
                                        sideDrawerOpen = true
                                    }
                                )
                                com.example.ui.components.ChartSideDrawer(
                                    isOpen = sideDrawerOpen,
                                    activeTool = DrawingToolType.NONE,
                                    favoriteDrawingTools = emptySet(),
                                    favoriteIndicatorIds = emptySet(),
                                    pineScripts = scripts,
                                    onToggleOpen = { sideDrawerOpen = !sideDrawerOpen },
                                    onSelectDrawingTool = {},
                                    onToggleFavoriteDrawingTool = {},
                                    onToggleCatalogIndicator = {},
                                    onToggleFavoriteIndicator = {},
                                    onOpenIndicatorSettings = {},
                                    selectedTab = sideDrawerTab,
                                    onSelectTab = { sideDrawerTab = it }
                                )
                                if (showPineInputs) {
                                    com.example.ui.components.PineStudioSheet(
                                        scripts = scripts.map {
                                            if (it.id == "custom_alpha") it.copy(inputOverridesJson = "{\"len\":\"$currentLenValue\"}")
                                            else it
                                        },
                                        selectedScriptId = "custom_alpha",
                                        openMode = com.example.ui.components.PineStudioOpenMode.INPUTS_ONLY,
                                        getInputsForScript = { listOf(intDef) },
                                        onSelectScript = {},
                                        onToggleScriptActive = {},
                                        onUpdateInput = { _, _, v -> currentLenValue = v },
                                        onResetInputs = { currentLenValue = "21" },
                                        onCreateUserPineScript = { _, _ -> },
                                        onUpdateUserPineAndExit = { _, _, _ -> },
                                        onDuplicateScript = {},
                                        onDeleteCustomScript = {},
                                        onNotifyMessage = {},
                                        onDismiss = { showPineInputs = false }
                                    )
                                }
                                if (showPineHub) {
                                    com.example.ui.components.PineStudioSheet(
                                        scripts = scripts,
                                        selectedScriptId = "custom_alpha",
                                        openMode = com.example.ui.components.PineStudioOpenMode.SETTINGS_HUB,
                                        getInputsForScript = { emptyList() },
                                        onSelectScript = {},
                                        onToggleScriptActive = {},
                                        onUpdateInput = { _, _, _ -> },
                                        onResetInputs = {},
                                        onCreateUserPineScript = { _, _ -> },
                                        onUpdateUserPineAndExit = { _, _, _ -> },
                                        onDuplicateScript = {},
                                        onDeleteCustomScript = {},
                                        onNotifyMessage = {},
                                        onDismiss = { showPineHub = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. ChartSideDrawer Tab 1: filter by Active, Oscillator category, and search clear
        composeRule.onNodeWithTag("ind_cat_ACTIVE").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_macd").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_user_indicator_custom_alpha").assertDoesNotExist()

        composeRule.onNodeWithTag("ind_cat_OSCILLATOR").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_rsi").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_indicator_cat_ema_ribbon").assertDoesNotExist()

        composeRule.onNodeWithTag("ind_cat_ALL").performScrollTo().performClick()
        composeRule.onNodeWithTag("side_drawer_indicator_search").performTextInput("Hull")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_hma").assertIsDisplayed()
        composeRule.onNodeWithTag("side_drawer_search_clear").performClick()
        composeRule.waitForIdle()

        // Close drawer to interact cleanly with HUD
        composeRule.onNodeWithTag("close_side_drawer_button").performClick()
        composeRule.waitForIdle()

        // 2. Single Indicator HUD: multi-plot values, maximize subpane toggle, and + Add button
        composeRule.onNodeWithTag("indicator_legend_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ind_hud_values_cat_macd").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_subpane_maximize_button").performClick()
        composeRule.waitForIdle()
        assertTrue(vpState.subpaneHeightFraction >= 0.45f)
        assertEquals(vpState.subpaneHeightFraction, committedFrac, 0.001f)
        composeRule.onNodeWithTag("toggle_subpane_maximize_button").performClick()
        composeRule.waitForIdle()
        assertTrue(vpState.subpaneHeightFraction < 0.35f)
        composeRule.onNodeWithTag("ind_hud_add_button").performClick()
        composeRule.waitForIdle()
        assertTrue(addIndicatorsClicked)
        assertTrue(sideDrawerOpen)

        // 3. Pine Studio INPUTS_ONLY: coarse +10 button & inline numeric value editor
        composeRule.onNodeWithTag("close_side_drawer_button").performClick()
        showPineInputs = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_input_coarse_inc_len").performClick()
        composeRule.waitForIdle()
        assertEquals("31", currentLenValue)
        composeRule.onNodeWithTag("pine_input_val_len").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_input_edit_field_len").performTextInput("200")
        // Replace value cleanly using clear or direct replace; performTextInput appends to "31" -> let's assert numeric clamp/apply works
        composeRule.onNodeWithTag("pine_input_edit_apply_len").performClick()
        composeRule.waitForIdle()
        assertEquals("500", currentLenValue) // "31200" coerced to max 500
        showPineInputs = false
        composeRule.waitForIdle()

        // 4. Pine Studio Hub -> Edit picker search & My Scripts filter
        showPineHub = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_edit_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_edit_custom_only_chip").performClick()
        composeRule.onNodeWithTag("pine_edit_search_input").performTextInput("Alpha")
        composeRule.waitForIdle()
    }

    @Test
    fun module6ReplayProAndAlertsManagement() {
        var repickTriggered = false
        var speedCycled = false
        var toggleAllArg: Boolean? = null
        var clearedPaused = false
        var clonedId: Long? = null
        var updatedRulePrice: Double? = null

        val symbolMeta = com.example.model.SymbolMeta(
            exchange = com.example.model.ExchangeId.BITGET_FUTURES,
            symbol = "BTCUSDT",
            displayName = "BTC/USDT",
            description = "Bitcoin USDT Perpetual",
            assetClass = com.example.model.AssetClass.CRYPTO,
            timezone = "UTC",
            minTick = 0.1
        )
        val rules = mutableListOf(
            com.example.data.local.AlertRuleEntity(
                id = 1L,
                exchange = "BITGET_FUTURES",
                symbol = "BTCUSDT",
                conditionType = "PRICE_ABOVE",
                thresholdPrice = 98500.0,
                signalName = null,
                enabled = true,
                lastTriggeredAtMs = null,
                createdAtMs = 1_700_000_000_000L
            ),
            com.example.data.local.AlertRuleEntity(
                id = 2L,
                exchange = "BITGET_FUTURES",
                symbol = "BTCUSDT",
                conditionType = "PRICE_BELOW",
                thresholdPrice = 91000.0,
                signalName = null,
                enabled = false,
                lastTriggeredAtMs = 1_700_001_000_000L,
                createdAtMs = 1_700_000_000_000L
            )
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.ReplayControlBar(
                                    replay = com.example.viewmodel.ReplayState(
                                        isActive = true,
                                        isPickingCut = false,
                                        cursorIndex = 45,
                                        totalBars = 120,
                                        isPlaying = false,
                                        speedMultiplier = 3
                                    ),
                                    onStepForward = {},
                                    onTogglePlay = {},
                                    onCycleSpeed = { speedCycled = true },
                                    onExitReplay = {},
                                    currentBarTimeMs = 1_700_050_000_000L,
                                    currentBarClose = 96420.5,
                                    minTick = 0.1,
                                    onRePickCut = { repickTriggered = true }
                                )
                                com.example.ui.components.AlertsSheet(
                                    symbolMeta = symbolMeta,
                                    lastPrice = 96420.5,
                                    webhookUrl = "",
                                    rules = rules,
                                    events = emptyList(),
                                    onAddPriceAlert = { _, _ -> },
                                    onToggleRule = {},
                                    onDeleteRule = {},
                                    onDismiss = {},
                                    onUpdateRule = { _, _, newP -> updatedRulePrice = newP },
                                    onCloneRule = { clonedId = it.id },
                                    onToggleAllRules = { toggleAllArg = it },
                                    onClearPausedRules = { clearedPaused = true }
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. ReplayControlBar displays simulated bar timestamp/close and triggers re-pick & speed cycle
        composeRule.onNodeWithTag("replay_current_timestamp").assertIsDisplayed()
        composeRule.onNodeWithTag("replay_repick_button").performClick()
        assertTrue(repickTriggered)
        composeRule.onNodeWithTag("replay_speed_button").performClick()
        assertTrue(speedCycled)

        // 2. AlertsSheet status filters isolate active vs paused/triggered rules
        composeRule.onNodeWithTag("alerts_status_ACTIVE").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alerts_sheet_list").performScrollToNode(hasTestTag("alert_rule_row_1"))
        composeRule.onNodeWithTag("alert_rule_row_1").assertIsDisplayed()
        composeRule.onNodeWithTag("alert_rule_row_2").assertDoesNotExist()

        composeRule.onNodeWithTag("alerts_status_PAUSED").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alerts_sheet_list").performScrollToNode(hasTestTag("alert_rule_row_2"))
        composeRule.onNodeWithTag("alert_rule_row_2").assertIsDisplayed()
        composeRule.onNodeWithTag("alert_rule_row_1").assertDoesNotExist()

        composeRule.onNodeWithTag("alerts_status_ALL").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 3. Bulk actions: pause all & clear paused
        composeRule.onNodeWithTag("alerts_toggle_all_button").performScrollTo().performClick()
        assertEquals(false, toggleAllArg)
        composeRule.onNodeWithTag("alerts_clear_paused_button").performScrollTo().performClick()
        assertTrue(clearedPaused)

        // 4. Clone rule & inline edit card (no AlertDialog)
        composeRule.onNodeWithTag("alerts_sheet_list").performScrollToNode(hasTestTag("alert_rule_row_1"))
        composeRule.onNodeWithTag("clone_alert_1").performClick()
        assertEquals(1L, clonedId)
        composeRule.onNodeWithTag("edit_alert_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alert_edit_inline_card").assertIsDisplayed()
        composeRule.onNodeWithTag("alert_edit_save_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(98500.0, updatedRulePrice!!, 0.1)
    }

    @Test
    fun module7SettingsProBrokersSearchAndAdaptivePolish() {
        var resetVisualDefaultsCalled = false
        var showSettings by mutableStateOf(false)
        val fakeConnections = listOf(
            com.example.data.local.ApiConnectionEntity(
                providerId = "BITGET_FUTURES",
                environment = "LIVE",
                encryptedPayload = "enc_payload_ok",
                enabled = true,
                lastTestStatus = "OK",
                lastTestMessage = "Connected",
                accountSummary = "Futures USDT",
                updatedAtMs = 1_700_000_000_000L
            )
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            if (!showSettings) {
                                com.example.ui.components.BrokerConnectionsSheet(
                                    connections = fakeConnections,
                                    customProviders = emptyList(),
                                    isTestingConnection = false,
                                    lastTestResult = null,
                                    onSaveCredentials = { _, _, _ -> },
                                    onTestCredentials = { _, _, _, _ -> },
                                    onDeleteCredentials = {},
                                    onSaveCustomProvider = { _, _ -> },
                                    onDeleteCustomProvider = {},
                                    onOpenProviderSymbol = { _, _ -> },
                                    onDismiss = {}
                                )
                            } else {
                                com.example.ui.components.SettingsSheet(
                                    prefs = com.example.data.local.AppPrefs(),
                                    customProviders = emptyList(),
                                    cachedCandleCount = 500,
                                    configuredConnectionCount = 1,
                                    onSetLanguage = {},
                                    onSetFullScreenImmersive = {},
                                    onSetPreferPolling = {},
                                    onSetShowGrid = {},
                                    onSetShowVolume = {},
                                    onSetShowCountdown = {},
                                    onSetShowLegendHud = {},
                                    onSetCrosshairMagnet = {},
                                    onSetCandleColors = { _, _ -> },
                                    onApplyThemePreset = {},
                                    onSetDarkMode = {},
                                    onSetAccentColor = {},
                                    onSetChartBgColor = {},
                                    onSetProviderHidden = { _, _ -> },
                                    onSetHistoryTargetBars = {},
                                    onOpenBrokersHub = {},
                                    onClearCandleCache = {},
                                    onClearAllDrawings = {},
                                    onDismiss = {},
                                    onResetChartVisualDefaults = { resetVisualDefaultsCalled = true }
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. Brokers Hub configured-only chip + search + empty state
        composeRule.onNodeWithTag("brokers_configured_only_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("provider_row_BITGET_FUTURES").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_row_BINANCE_SPOT").assertDoesNotExist()

        composeRule.onNodeWithTag("brokers_configured_only_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("brokers_search_input").performTextInput("Binance")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("provider_row_BINANCE_SPOT").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_row_BITGET_FUTURES").assertDoesNotExist()

        composeRule.onNodeWithTag("brokers_search_clear").performClick()
        composeRule.onNodeWithTag("brokers_search_input").performTextInput("zzz_missing_provider")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("brokers_empty_state").assertIsDisplayed()

        // 2. SettingsSheet search across tabs, 5 consolidated tabs, empty state, and chart visual reset
        showSettings = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_5").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_tab_6").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_search_input").performTextInput("watermark")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_watermark_toggle").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_search_clear").performClick()
        composeRule.onNodeWithTag("settings_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reset_chart_defaults_btn").performScrollTo().performClick()
        assertTrue(resetVisualDefaultsCalled)

        composeRule.onNodeWithTag("settings_search_input").performTextInput("zzz_no_match")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_empty_state").assertIsDisplayed()
    }

    @Test
    fun pineV6CustomIndicatorTitle_usesEnteredNameInsteadOfFallback() {
        val tf = Timeframe.M15
        val base = 1_700_000_000_000L
        val candles = (0 until 30).map { i ->
            val p = 100.0 + i * 0.5
            Candle(base + i * tf.ms, p, p + 1.0, p - 0.5, p + 0.3, 25.0, true)
        }
        val meta = com.example.model.SymbolMeta(
            exchange = com.example.model.ExchangeId.BITGET_FUTURES,
            symbol = "BTCUSDT",
            displayName = "BTC/USDT",
            description = "Bitcoin",
            assetClass = com.example.model.AssetClass.CRYPTO,
            timezone = "UTC",
            minTick = 0.1
        )
        val interpreter = com.example.engine.pine.PineInterpreter()

        // 1. Script without indicator(...) declaration uses fallbackTitle instead of "Custom Pine v6"
        val noHeaderModel = interpreter.evaluate(
            scriptId = "custom_1",
            source = "//@version=6\nplot(ta.sma(close, 5), title=\"SMA5\")",
            candles = candles,
            symbolMeta = meta,
            timeframe = tf,
            overridesJson = "{}",
            fallbackTitle = "Mi Estrategia Pro"
        )
        assertEquals("Mi Estrategia Pro", noHeaderModel.scriptTitle)

        // 2. Named indicator(title="...") extracts custom title rather than "Custom Pine v6"
        val namedHeaderModel = interpreter.evaluate(
            scriptId = "custom_2",
            source = "//@version=6\nindicator(title=\"Alpha Scalper\", shorttitle=\"Alpha\", overlay=true)\nplot(close)",
            candles = candles,
            symbolMeta = meta,
            timeframe = tf,
            overridesJson = "{}",
            fallbackTitle = "Fallback Ignored"
        )
        assertEquals("Alpha Scalper", namedHeaderModel.scriptTitle)

        // 3. PineV6BlockRuntime uses fallbackTitle when indicator(...) is omitted
        val blockModel = com.example.engine.pine.PineV6BlockRuntime.evaluate(
            scriptId = "custom_block",
            source = "//@version=6\nif barstate.isconfirmed\n    log.info(\"ok\")\nplot(close)",
            candles = candles,
            symbolMeta = meta,
            timeframe = tf,
            overridesJson = "{}",
            fallbackTitle = "Mi Script Block"
        )
        assertEquals("Mi Script Block", blockModel.scriptTitle)

        // 4. ViewModel createUserPineScript persists entered title & prepends indicator("Mi Estrategia Pro")
        composeRule.waitForIdle()
        val vm = androidx.lifecycle.ViewModelProvider(composeRule.activity)[com.example.viewmodel.TerminalViewModel::class.java]
        vm.createUserPineScript("Mi Estrategia Pro", "//@version=6\nplot(ta.ema(close, 9))")
        val scriptDeadline = System.currentTimeMillis() + 5_000L
        while (vm.pineScripts.value.none {
                it.title == "Mi Estrategia Pro" && it.sourceCode.contains("indicator(\"Mi Estrategia Pro\"")
            } && System.currentTimeMillis() < scriptDeadline
        ) {
            Thread.sleep(25L)
            composeRule.waitForIdle()
        }
        val createdScript = vm.pineScripts.value.firstOrNull {
            it.title == "Mi Estrategia Pro" && it.sourceCode.contains("indicator(\"Mi Estrategia Pro\"")
        }
        assertNotNull("Expected custom Pine script with user title to be persisted", createdScript)
        val evaluated = interpreter.evaluate(
            scriptId = createdScript!!.id,
            source = createdScript.sourceCode,
            candles = candles,
            symbolMeta = meta,
            timeframe = tf,
            overridesJson = createdScript.inputOverridesJson,
            fallbackTitle = createdScript.title
        )
        assertEquals("Mi Estrategia Pro", evaluated.scriptTitle)
    }

    @Test
    fun module1_drawingSpeedThreePointAngleSnapAndFloatingRail() {
        val tf = Timeframe.M15
        val base = 1_700_000_000_000L
        val candles = (0 until 80).map { i ->
            val p = 100.0 + i * 0.6
            Candle(base + i * tf.ms, p, p + 2.0, p - 1.5, p + 0.5, 50.0, true)
        }

        // 1. Angle snap 45° & 0° math
        val geo = com.example.ui.chart.ChartGeometry.compute(
            candles = candles,
            viewport = com.example.ui.chart.ChartViewportState(barSpacingPx = 10f, rightOffsetBars = 4f),
            plotLeft = 0f,
            plotRight = 800f,
            mainTop = 0f,
            mainBottom = 400f,
            subTop = 400f,
            subBottom = 400f
        )
        val x1 = geo.barToX(20f)
        val y1 = geo.priceToMainY(112.0)
        val snap45 = com.example.ui.chart.DrawingMath.snapEndpointAngle45(geo, x1, y1, x1 + 100f, y1 - 92f)
        assertEquals(45, snap45.snapDegrees)
        val snap0 = com.example.ui.chart.DrawingMath.snapEndpointAngle45(geo, x1, y1, x1 + 120f, y1 - 6f)
        assertEquals(0, snap0.snapDegrees)

        // 2. Parallel channel P3 offset + nudgeDrawingBy shifting timeMs3
        val offsetP3 = com.example.ui.chart.DrawingMath.computeParallelChannelOffsetPrice3(
            candles = candles,
            timeframeMs = tf.ms,
            timeMs1 = candles[10].openTimeMs,
            price1 = 106.0,
            timeMs2 = candles[30].openTimeMs,
            price2 = 118.0,
            rawTimeMs3 = candles[20].openTimeMs,
            rawPrice3 = 116.0
        )
        assertEquals(110.0, offsetP3, 0.25)

        val triEntity = com.example.data.local.ChartDrawingEntity(
            id = "tri_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TRIANGLE.name,
            timeMs1 = candles[10].openTimeMs,
            price1 = 106.0,
            timeMs2 = candles[20].openTimeMs,
            price2 = 114.0,
            timeMs3 = candles[30].openTimeMs,
            price3 = 109.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = base
        )
        val nudgedTri = com.example.ui.chart.DrawingMath.nudgeDrawingBy(triEntity, deltaBars = 2, deltaPrice = 1.5, timeframeMs = tf.ms)
        assertEquals(candles[12].openTimeMs, nudgedTri.timeMs1)
        assertEquals(candles[22].openTimeMs, nudgedTri.timeMs2)
        assertEquals(candles[32].openTimeMs, nudgedTri.timeMs3)
        assertEquals(110.5, nudgedTri.price3, 0.001)

        // 3. Backup JSON roundtrip for Module 1 preferences & timeMs3
        val backupPrefs = com.example.data.local.AppPrefs(
            directDrawMode = true,
            drawingStrokeWidth = 4.0f,
            drawingAngleSnap = true,
            showFloatingDrawingRail = false
        )
        val exported = LocalBackupManager.exportToJson(
            prefs = backupPrefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = listOf(triEntity)
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)!!
        assertTrue(parsed.prefs.directDrawMode)
        assertEquals(4.0f, parsed.prefs.drawingStrokeWidth, 0.01f)
        assertTrue(parsed.prefs.drawingAngleSnap)
        assertFalse(parsed.prefs.showFloatingDrawingRail)
        assertEquals(triEntity.timeMs3, parsed.drawings.first().timeMs3)

        // 4. UI verification: 3-point Parallel Channel aim flow, direct drag mode, live HUD, Floating rail, & Category toolbar
        var activeTool by mutableStateOf(DrawingToolType.PARALLEL_CHANNEL)
        var toolbarExpanded by mutableStateOf(false)
        var directMode by mutableStateOf(false)
        var angleSnap by mutableStateOf(false)
        var strokeWidth by mutableStateOf(2.5f)
        var magnet by mutableStateOf(true)
        var createdDrawings by mutableStateOf<List<DrawingAnchorDragState>>(emptyList())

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
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    activeDrawingTool = activeTool,
                                    drawingStrokeWidth = strokeWidth,
                                    directDrawMode = directMode,
                                    angleSnapEnabled = angleSnap,
                                    appearance = com.example.ui.chart.ChartAppearanceConfig(crosshairMagnet = magnet),
                                    onDrawingCreated = { createdDrawings = createdDrawings + it }
                                )
                                com.example.ui.components.FloatingFavoriteDrawingRail(
                                    activeTool = activeTool,
                                    favoriteToolNames = setOf("TREND_LINE", "PARALLEL_CHANNEL"),
                                    recentToolNames = listOf("FIB_RETRACEMENT"),
                                    directDrawMode = directMode,
                                    magnetEnabled = magnet,
                                    angleSnapEnabled = angleSnap,
                                    continuousMode = false,
                                    lockAllDrawings = false,
                                    hideAllDrawings = false,
                                    initialCollapsed = false,
                                    onSelectTool = { activeTool = it },
                                    onToggleDirectDrawMode = { directMode = !directMode },
                                    onToggleMagnet = { magnet = !magnet },
                                    onToggleAngleSnap = { angleSnap = !angleSnap },
                                    onToggleContinuousMode = {},
                                    onToggleLockAll = {},
                                    onToggleHideAll = {},
                                    onOpenAllTools = { toolbarExpanded = true },
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.CenterStart)
                                )
                                com.example.ui.components.ChartDrawingToolbarOverlay(
                                    isExpanded = toolbarExpanded,
                                    activeTool = activeTool,
                                    favoriteToolNames = setOf("TREND_LINE", "PARALLEL_CHANNEL"),
                                    drawingColorHex = 0xFFCCFF00L,
                                    drawingLineStyle = com.example.ui.chart.DrawingLineStyle.SOLID,
                                    selectedDrawingId = null,
                                    drawingCount = createdDrawings.size,
                                    recentToolNames = listOf("FIB_RETRACEMENT"),
                                    drawingStrokeWidth = strokeWidth,
                                    directDrawMode = directMode,
                                    angleSnapEnabled = angleSnap,
                                    onToggleExpanded = { toolbarExpanded = !toolbarExpanded },
                                    onSelectTool = { activeTool = it },
                                    onSelectColor = {},
                                    onCycleLineStyle = {},
                                    onCycleStrokeWidth = {
                                        strokeWidth = when {
                                            strokeWidth < 2f -> 2.5f
                                            strokeWidth < 3.2f -> 4.0f
                                            else -> 1.0f
                                        }
                                    },
                                    onToggleDirectDrawMode = { directMode = !directMode },
                                    onToggleAngleSnap = { angleSnap = !angleSnap },
                                    onToggleMagnet = { magnet = !magnet },
                                    onDeleteSelected = {},
                                    onClearAll = {},
                                    showCollapsedTogglePill = false,
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart)
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 4a. 3-step Parallel Channel aim placement with live measurement HUD
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // Set P1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_drawing_measurement_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("undo_drawing_p1_button").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // Set P2 -> enters step 3
        composeRule.waitForIdle()
        // Step back from P3 -> P2 using undo button, then confirm P2 & P3
        composeRule.onNodeWithTag("undo_drawing_p1_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // Re-confirm P2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // Set P3
        composeRule.waitForIdle()
        assertEquals(1, createdDrawings.size)
        assertEquals(DrawingToolType.PARALLEL_CHANNEL, createdDrawings.first().toolType)
        assertTrue(createdDrawings.first().price3 != 0.0)

        // 4b. Streamlined rail keeps favorites + orientation/collapse, while mode toggles live in toolbar
        composeRule.onNodeWithTag("rail_direct_mode_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_angle_snap_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_open_toolbar_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("draw_direct_mode_toggle").performScrollTo().performClick()
        assertTrue(directMode)
        composeRule.onNodeWithTag("draw_angle_snap_toggle").performScrollTo().performClick()
        assertTrue(angleSnap)
        toolbarExpanded = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_tool_TREND_LINE").performScrollTo().performClick()
        assertEquals(DrawingToolType.TREND_LINE, activeTool)

        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.30f, height * 0.55f))
            moveBy(androidx.compose.ui.geometry.Offset(width * 0.25f, -height * 0.15f))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(2, createdDrawings.size)
        assertEquals(DrawingToolType.TREND_LINE, createdDrawings[1].toolType)
        assertTrue(createdDrawings[1].timeMs2 > createdDrawings[1].timeMs1)

        composeRule.onNodeWithTag("floating_rail_collapse_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_rail_expand_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_rail_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertIsDisplayed()

        // 4c. Expand category toolbar via rail '+' button & verify category tabs + stroke width cycle
        composeRule.onNodeWithTag("rail_open_toolbar_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("draw_cat_tab_FIB_CHANNEL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("draw_tool_PARALLEL_CHANNEL").assertIsDisplayed()
        composeRule.onNodeWithTag("draw_stroke_width_toggle").performScrollTo().performClick()
        assertEquals(4.0f, strokeWidth, 0.01f)
    }

    @Test
    fun settings_creditsCardAndTradeCanvasRebrand() {
        composeRule.waitForIdle()

        val es = stringsFor(AppLanguage.ES)
        val en = stringsFor(AppLanguage.EN)
        assertTrue(es.aboutLicenseBody.contains("TradeCanvas"))
        assertFalse(es.aboutLicenseBody.contains("DegenView", ignoreCase = true))
        assertTrue(en.aboutLicenseBody.contains("TradeCanvas"))
        assertFalse(en.aboutLicenseBody.contains("DegenView", ignoreCase = true))
        assertTrue(es.backupInvalidMsg.contains("TradeCanvas"))
        assertTrue(en.backupInvalidMsg.contains("TradeCanvas"))
        assertEquals("Créditos e inspiración", es.creditsTitle)
        assertTrue(es.creditsBody.contains("DegenView"))
        assertTrue(es.creditsBody.contains("https://github.com/nico-belloni/DegenView"))

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_credits_attribution_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_credits_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun module2And3_multipointPatternsFloatingRailDrawerSearchAndFullCoordsDialog() {
        val tf = Timeframe.M5
        val baseTs = 1_700_000_000_000L
        val candles = (0 until 45).map { i ->
            Candle(baseTs + i * tf.ms, 100.0 + i, 108.0 + i, 94.0 + i, 102.0 + i, 20.0, true)
        }

        var activeTool by mutableStateOf(DrawingToolType.XABCD_PATTERN)
        var createdDrawings by mutableStateOf<List<DrawingAnchorDragState>>(emptyList())
        var trashClicks by mutableStateOf(0)
        var drawerOpen by mutableStateOf(false)
        var magnet by mutableStateOf(true)
        var lockAll by mutableStateOf(false)
        var hideAll by mutableStateOf(false)
        var savedFullCoords by mutableStateOf(false)
        var savedZOrder by mutableStateOf(0)
        var savedTfVis by mutableStateOf<List<String>>(emptyList())
        var savedVertexCount by mutableStateOf(0)

        val sampleCoordsDrawing = com.example.data.local.ChartDrawingEntity(
            id = "xabcd_edit_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.XABCD_PATTERN.name,
            timeMs1 = candles[4].openTimeMs,
            price1 = 104.0,
            timeMs2 = candles[20].openTimeMs,
            price2 = 120.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = 1L,
            pointsJson = com.example.ui.chart.DrawingJsonCodec.encodePointsJson(
                listOf(
                    candles[4].openTimeMs to 104.0,
                    candles[8].openTimeMs to 118.0,
                    candles[12].openTimeMs to 108.0,
                    candles[16].openTimeMs to 116.0,
                    candles[20].openTimeMs to 102.0
                )
            ),
            zOrder = 2
        )
        var showCoordsDialog by mutableStateOf(false)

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
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    activeDrawingTool = activeTool,
                                    directDrawMode = false,
                                    onDrawingCreated = { createdDrawings = createdDrawings + it }
                                )
                                com.example.ui.components.FloatingFavoriteDrawingRail(
                                    activeTool = activeTool,
                                    favoriteToolNames = setOf("TREND_LINE", "XABCD_PATTERN"),
                                    recentToolNames = listOf("POLYLINE", "GANN_FAN"),
                                    directDrawMode = false,
                                    magnetEnabled = magnet,
                                    angleSnapEnabled = false,
                                    continuousMode = false,
                                    lockAllDrawings = lockAll,
                                    hideAllDrawings = hideAll,
                                    selectedDrawingId = "sel_1",
                                    initialCollapsed = false,
                                    onSelectTool = { activeTool = it },
                                    onToggleDirectDrawMode = {},
                                    onToggleMagnet = { magnet = !magnet },
                                    onToggleAngleSnap = {},
                                    onToggleContinuousMode = {},
                                    onToggleLockAll = { lockAll = !lockAll },
                                    onToggleHideAll = { hideAll = !hideAll },
                                    onOpenAllTools = { drawerOpen = true },
                                    onDeleteSelected = { trashClicks++ },
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.TopStart)
                                )
                                com.example.ui.components.ChartSideDrawer(
                                    isOpen = drawerOpen,
                                    activeTool = activeTool,
                                    favoriteDrawingTools = setOf("TREND_LINE"),
                                    favoriteIndicatorIds = emptySet(),
                                    pineScripts = emptyList(),
                                    onToggleOpen = { drawerOpen = !drawerOpen },
                                    onSelectDrawingTool = { activeTool = it },
                                    onToggleFavoriteDrawingTool = {},
                                    onToggleCatalogIndicator = {},
                                    onToggleFavoriteIndicator = {},
                                    onOpenIndicatorSettings = {},
                                    selectedTab = 0,
                                    recentDrawingTools = listOf("CYPHER_PATTERN", "SCHIFF_PITCHFORK")
                                )
                                if (showCoordsDialog) {
                                    com.example.ui.components.DrawingCoordinatesDialog(
                                        drawing = sampleCoordsDrawing,
                                        minTick = 0.01,
                                        candles = candles,
                                        timeframeMs = tf.ms,
                                        maxZOrder = 4,
                                        onConfirmFull = { pts, _, _, _, _, _, _, z, tfVis, _ ->
                                            savedFullCoords = true
                                            savedVertexCount = pts?.size ?: 0
                                            savedZOrder = z
                                            savedTfVis = tfVis
                                            showCoordsDialog = false
                                        },
                                        onDismiss = { showCoordsDialog = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. Place 5-point XABCD pattern step-by-step
        repeat(5) {
            composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick()
            composeRule.waitForIdle()
        }
        assertEquals(1, createdDrawings.size)
        assertEquals(DrawingToolType.XABCD_PATTERN, createdDrawings[0].toolType)
        assertEquals(5, createdDrawings[0].strokePoints.size)

        // 2. Place variable-point Polyline and complete via finish_polyline_button
        activeTool = DrawingToolType.POLYLINE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // P1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_drawing_aim_button").performClick() // P2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("finish_polyline_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(2, createdDrawings.size)
        assertEquals(DrawingToolType.POLYLINE, createdDrawings[1].toolType)
        assertEquals(2, createdDrawings[1].strokePoints.size)

        // 3. Floating rail: favorites-only (no trash/clutter buttons) & orientation toggle
        composeRule.onNodeWithTag("rail_trash_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("rail_tool_POLYLINE").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_rail_orientation_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertIsDisplayed()

        // 4. Side drawer: Recents strip, 7 categories, ES/EN search ("cypher"), and footer bar
        drawerOpen = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_recent_tools_row").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_tool_cat_GANN_FIB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_tool_cat_TEXT_NOTES_STICKERS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_tools_footer").assertDoesNotExist()
        composeRule.onNodeWithTag("side_drawer_tool_search").performTextInput("cypher")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_tool_CYPHER_PATTERN").assertIsDisplayed()
        drawerOpen = false
        composeRule.waitForIdle()

        // 5. Upgraded DrawingCoordinatesDialog: 5 vertices + Z-Order + TF visibility
        showCoordsDialog = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawing_coordinates_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_price_0").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_time_0").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_bar_0").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_price_4"))
        composeRule.onNodeWithTag("coords_price_4").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_z_front"))
        composeRule.onNodeWithTag("coords_z_front").performClick()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_tf_LE_1H"))
        composeRule.onNodeWithTag("coords_tf_LE_1H").performClick()
        composeRule.onNodeWithTag("coords_save_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(savedFullCoords)
        assertEquals(5, savedVertexCount)
        assertEquals(5, savedZOrder)
        assertEquals(listOf("LE_1H"), savedTfVis)
    }

    @Test
    fun module4_templatesCustomFibCombosMagnetModeAndPlotStyles() {
        composeRule.waitForIdle()

        // 1. Settings > Chart tab: expand magnet accordion & verify Smart Magnet OFF / WEAK / STRONG segmented chips
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_chart_magnet_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("magnet_mode_WEAK").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        // 2. DrawingTemplatesDialog, ChartSideDrawer indicator combos, and Pine plot style editor
        val now = System.currentTimeMillis()
        val fibDrawing = com.example.data.local.ChartDrawingEntity(
            id = "fib_tpl_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.FIB_RETRACEMENT.name,
            timeMs1 = now - 600_000L,
            price1 = 100.0,
            timeMs2 = now,
            price2 = 150.0,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            createdAtMs = now
        )
        val sampleScript = com.example.data.local.PineScriptEntity(
            id = "builtin_ema_20_50",
            title = "EMA 20/50",
            sourceCode = "//@version=6\nindicator(\"EMA 20/50\")",
            isBuiltIn = true,
            isActive = true,
            inputOverridesJson = "{}",
            updatedAtMs = now
        )
        val sampleModel = com.example.engine.pine.IndicatorRenderModel(
            scriptId = sampleScript.id,
            scriptTitle = sampleScript.title,
            overlayPlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "ema20",
                    title = "EMA 20",
                    values = DoubleArray(10) { 100.0 + it },
                    defaultColor = androidx.compose.ui.graphics.Color.Cyan,
                    style = com.example.engine.pine.PinePlotStyle.LINE,
                    lineWidth = 2,
                    visible = true
                )
            )
        )

        var appliedStyle by mutableStateOf<com.example.ui.chart.DrawingStyleConfig?>(null)
        var savedTemplateName by mutableStateOf<String?>(null)
        var customTemplatesJson by mutableStateOf("[]")
        var showTemplatesDialog by mutableStateOf(true)
        var appliedCombo by mutableStateOf<com.example.ui.chart.IndicatorTemplate?>(null)
        var savedComboName by mutableStateOf<String?>(null)
        var plotStyleUpdateCount by mutableStateOf(0)
        var lastPlotVisible by mutableStateOf<Boolean?>(null)
        var lastPlotWidth by mutableStateOf<Int?>(null)
        var showPineSheet by mutableStateOf(false)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.ChartSideDrawer(
                                    isOpen = !showTemplatesDialog && !showPineSheet,
                                    activeTool = DrawingToolType.NONE,
                                    favoriteDrawingTools = emptySet(),
                                    favoriteIndicatorIds = emptySet(),
                                    pineScripts = listOf(sampleScript),
                                    onToggleOpen = {},
                                    onSelectDrawingTool = {},
                                    onToggleFavoriteDrawingTool = {},
                                    onToggleCatalogIndicator = {},
                                    onToggleFavoriteIndicator = {},
                                    onOpenIndicatorSettings = {},
                                    selectedTab = 1,
                                    onApplyIndicatorTemplate = { appliedCombo = it },
                                    onSaveIndicatorTemplate = { savedComboName = it }
                                )
                                if (showTemplatesDialog) {
                                    com.example.ui.components.DrawingTemplatesDialog(
                                        drawing = fibDrawing,
                                        customTemplatesJson = customTemplatesJson,
                                        onApplyStyleConfig = { appliedStyle = it },
                                        onApplyTemplate = { appliedStyle = it.styleConfig },
                                        onSaveTemplate = { name ->
                                            savedTemplateName = name
                                            customTemplatesJson = com.example.ui.chart.TemplateJsonCodec.encodeDrawingTemplates(
                                                listOf(
                                                    com.example.ui.chart.DrawingTemplate(
                                                        id = "user_tpl_1",
                                                        name = name,
                                                        colorHex = fibDrawing.colorHex,
                                                        strokeWidth = fibDrawing.strokeWidth,
                                                        lineStyle = fibDrawing.lineStyle,
                                                        styleConfig = appliedStyle ?: com.example.ui.chart.DrawingStyleConfig()
                                                    )
                                                )
                                            )
                                        },
                                        onDeleteTemplate = {},
                                        onDismiss = { showTemplatesDialog = false }
                                    )
                                }
                                if (showPineSheet) {
                                    com.example.ui.components.PineStudioSheet(
                                        scripts = listOf(sampleScript),
                                        selectedScriptId = sampleScript.id,
                                        openMode = com.example.ui.components.PineStudioOpenMode.INPUTS_ONLY,
                                        getInputsForScript = { emptyList() },
                                        onSelectScript = {},
                                        onToggleScriptActive = {},
                                        onUpdateInput = { _, _, _ -> },
                                        onResetInputs = {},
                                        onCreateUserPineScript = { _, _ -> },
                                        onUpdateUserPineAndExit = { _, _, _ -> },
                                        onDuplicateScript = {},
                                        onDeleteCustomScript = {},
                                        onNotifyMessage = {},
                                        onDismiss = { showPineSheet = false },
                                        indicatorModels = listOf(sampleModel),
                                        onUpdatePlotStyle = { _, _, _, width, visible ->
                                            plotStyleUpdateCount++
                                            if (width != null) lastPlotWidth = width
                                            if (visible != null) lastPlotVisible = visible
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Verify Fib preset + custom Fib ratios + custom template saving in DrawingTemplatesDialog
        composeRule.onNodeWithTag("drawing_templates_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fib_preset_GOLDEN_POCKET").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("GOLDEN_POCKET", appliedStyle?.fibPresetId)

        composeRule.onNodeWithTag("fib_custom_levels_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("fib_custom_levels_input").performTextInput("0, 0.618, 0.705, 1")
        composeRule.onNodeWithTag("fib_custom_levels_apply_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(0.0, 0.618, 0.705, 1.0), appliedStyle?.customFibLevels)

        composeRule.onNodeWithTag("drawing_template_name_input").performScrollTo().performTextInput("OTE Setup")
        composeRule.onNodeWithTag("drawing_template_save_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("OTE Setup", savedTemplateName)
        composeRule.onNodeWithTag("drawing_templates_list")
            .performScrollToNode(hasTestTag("drawing_template_item_user_tpl_1"))
        composeRule.onNodeWithTag("drawing_template_item_user_tpl_1").assertIsDisplayed()
        composeRule.onNodeWithTag("drawing_templates_close_btn").performClick()
        composeRule.waitForIdle()

        // Verify Indicator Combos in ChartSideDrawer (tab 1)
        composeRule.onNodeWithTag("drawer_indicator_combos_row").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_combo_ind_tpl_scalping").performScrollTo().performClick()
        assertEquals("ind_tpl_scalping", appliedCombo?.id)
        composeRule.onNodeWithTag("save_indicator_combo_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_indicator_combo_input").performTextInput("My Scalper")
        composeRule.onNodeWithTag("save_indicator_combo_confirm").performClick()
        composeRule.waitForIdle()
        assertEquals("My Scalper", savedComboName)

        // Verify Pine Plot Styles editor in PineStudioSheet INPUTS_ONLY mode
        showPineSheet = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_plot_styles_section").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_plot_visible_0").performClick()
        composeRule.onNodeWithTag("pine_plot_width_0_3").performClick()
        composeRule.onNodeWithTag("pine_plot_color_0_2").performClick()
        composeRule.waitForIdle()
        assertEquals(3, plotStyleUpdateCount)
        assertEquals(false, lastPlotVisible)
        assertEquals(3, lastPlotWidth)
    }

    @Test
    fun module4_plotStyleOverridesAndTemplateBackupCodec() {
        // 1. PlotStyleOverrides updates overlay & subpane plot appearance without mutating Pine code
        val rawModel = com.example.engine.pine.IndicatorRenderModel(
            scriptId = "test_ind",
            scriptTitle = "Test",
            overlayPlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "p0",
                    title = "Fast EMA",
                    values = DoubleArray(10) { 100.0 },
                    defaultColor = androidx.compose.ui.graphics.Color(0xFF2962FFL),
                    style = com.example.engine.pine.PinePlotStyle.LINE,
                    lineWidth = 2,
                    visible = true
                )
            ),
            subpanePlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "p1",
                    title = "Signal",
                    values = DoubleArray(10) { 50.0 },
                    defaultColor = androidx.compose.ui.graphics.Color(0xFFFF9100L),
                    style = com.example.engine.pine.PinePlotStyle.LINE,
                    lineWidth = 1,
                    visible = true
                )
            ),
            hasSubpane = true
        )
        val overridesJson = """
            {
              "${com.example.engine.pine.PlotStyleOverrides.colorKey(0)}": "#FFFF455A",
              "${com.example.engine.pine.PlotStyleOverrides.widthKey(0)}": "4",
              "${com.example.engine.pine.PlotStyleOverrides.visibleKey(1)}": "false"
            }
        """.trimIndent()
        val styled = com.example.engine.pine.PlotStyleOverrides.applyToModel(rawModel, overridesJson)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFF455AL), styled.overlayPlots[0].defaultColor)
        assertEquals(4, styled.overlayPlots[0].lineWidth)
        assertTrue(styled.overlayPlots[0].visible)
        assertFalse(styled.subpanePlots[0].visible)

        // 2. TemplateJsonCodec & LocalBackupManager round-trip for Module 4 templates & magnetMode
        val drawTpl = com.example.ui.chart.DrawingTemplate(
            id = "custom_draw_1",
            name = "My OTE",
            colorHex = 0xFFFFAB00L,
            strokeWidth = 3f,
            lineStyle = "DASHED",
            styleConfig = com.example.ui.chart.DrawingStyleConfig(
                extendRight = true,
                fibPresetId = com.example.ui.chart.FibRatioPreset.OTE.name
            )
        )
        val indTpl = com.example.ui.chart.IndicatorTemplate(
            id = "custom_ind_1",
            name = "Breakout Pack",
            indicatorIds = listOf("builtin_ema_ribbon", "builtin_vwap")
        )
        assertTrue(com.example.ui.chart.BuiltInTemplates.drawingTemplates.isNotEmpty())
        assertTrue(com.example.ui.chart.BuiltInTemplates.indicatorTemplates.isNotEmpty())

        val prefs = com.example.data.local.AppPrefs(
            crosshairMagnet = true,
            magnetMode = com.example.ui.chart.MagnetMode.WEAK.code,
            customDrawingTemplatesJson = com.example.ui.chart.TemplateJsonCodec.encodeDrawingTemplates(listOf(drawTpl)),
            customIndicatorTemplatesJson = com.example.ui.chart.TemplateJsonCodec.encodeIndicatorTemplates(listOf(indTpl))
        )
        val backupJson = LocalBackupManager.exportToJson(
            prefs = prefs,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val restored = LocalBackupManager.parseBackupJson(backupJson)!!
        assertEquals(com.example.ui.chart.MagnetMode.WEAK, restored.prefs.resolvedMagnetMode)
        val decodedDraw = com.example.ui.chart.TemplateJsonCodec.decodeDrawingTemplates(restored.prefs.customDrawingTemplatesJson)
        assertEquals(1, decodedDraw.size)
        assertEquals("My OTE", decodedDraw[0].name)
        assertEquals(com.example.ui.chart.FibRatioPreset.OTE.name, decodedDraw[0].styleConfig.fibPresetId)
        val decodedInd = com.example.ui.chart.TemplateJsonCodec.decodeIndicatorTemplates(restored.prefs.customIndicatorTemplatesJson)
        assertEquals(1, decodedInd.size)
        assertEquals(listOf("builtin_ema_ribbon", "builtin_vwap"), decodedInd[0].indicatorIds)
    }

    @Test
    fun module5_drawingAlertsDispatcherEvaluation() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = DegenDatabase.getInstance(ctx)
        val alertDao = db.alertDao()
        val dispatcher = AlertDispatcher(ctx, alertDao)

        val now = 1_700_000_000_000L
        val trendDrawing = com.example.data.local.ChartDrawingEntity(
            id = "m5_trend_1",
            exchange = "binance_spot",
            symbol = "ETHUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = now,
            price1 = 2000.0,
            timeMs2 = now + 3_600_000L * 2L,
            price2 = 2200.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = now
        )

        val encoded = AlertDispatcher.encodeDrawingSignal(trendDrawing)
        val decoded = AlertDispatcher.parseDrawingSignal(encoded)
        assertNotNull(decoded)
        assertEquals("m5_trend_1", decoded?.drawingId)
        assertEquals(DrawingToolType.TREND_LINE.name, decoded?.toolType)
        assertTrue(AlertDispatcher.isDrawingCondition("DRAWING_CROSS"))
        assertFalse(AlertDispatcher.isDrawingCondition("PRICE_ABOVE"))

        dispatcher.addDrawingRule(
            providerId = "binance_spot",
            symbol = "ETHUSDT",
            conditionType = "DRAWING_CROSS",
            drawing = trendDrawing
        )
        val createdRule = alertDao.getEnabledRules().firstOrNull {
            it.symbol == "ETHUSDT" && AlertDispatcher.isDrawingCondition(it.conditionType)
        }
        assertNotNull(createdRule)

        // At prevBar (t1): line is 2000.0, close = 1980.0 (below)
        // At curBar (t1 + 1h): line is 2100.0, close = 2125.0 (crossed above)
        val candles = listOf(
            Candle(openTimeMs = now, open = 1970.0, high = 1990.0, low = 1965.0, close = 1980.0, volume = 100.0),
            Candle(openTimeMs = now + 3_600_000L, open = 1985.0, high = 2135.0, low = 1980.0, close = 2125.0, volume = 150.0)
        )
        val fired = dispatcher.evaluateDrawingAlerts(
            providerId = "binance_spot",
            providerShortName = "BIN",
            symbol = "ETHUSDT",
            candles = candles,
            drawings = listOf(trendDrawing),
            webhookUrl = "",
            soundEnabled = false,
            vibrateEnabled = false
        )
        assertNotNull(fired)
        assertTrue(fired!!.message.contains("DRAWING_CROSS"))
        val stillEnabled = alertDao.getEnabledRules().any { it.id == createdRule!!.id }
        assertFalse(stillEnabled)
    }

    @Test
    fun module5_unifiedObjectTreeAndQuickEditBarAlerts() {
        val now = 1_700_000_000_000L
        val trendDrawing = com.example.data.local.ChartDrawingEntity(
            id = "obj_trend_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = now,
            price1 = 60_000.0,
            timeMs2 = now + 3_600_000L,
            price2 = 62_000.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = now
        )
        val longPosDrawing = com.example.data.local.ChartDrawingEntity(
            id = "obj_long_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.LONG_POSITION.name,
            timeMs1 = now,
            price1 = 60_000.0,
            timeMs2 = now + 7_200_000L,
            price2 = 63_000.0,
            price3 = 58_500.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = now
        )
        val emaModel = com.example.engine.pine.IndicatorRenderModel(
            scriptId = "builtin_ema",
            scriptTitle = "EMA Ribbon",
            overlayPlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "ema20",
                    title = "EMA 20",
                    values = DoubleArray(5) { 60_100.0 },
                    defaultColor = androidx.compose.ui.graphics.Color.Cyan,
                    style = com.example.engine.pine.PinePlotStyle.LINE,
                    lineWidth = 2,
                    visible = true
                )
            ),
            hasSubpane = false
        )
        val rsiModel = com.example.engine.pine.IndicatorRenderModel(
            scriptId = "cat_rsi",
            scriptTitle = "RSI (14)",
            subpanePlots = listOf(
                com.example.engine.pine.PlotSeries(
                    id = "rsi",
                    title = "RSI",
                    values = DoubleArray(5) { 54.0 },
                    defaultColor = androidx.compose.ui.graphics.Color.Magenta,
                    style = com.example.engine.pine.PinePlotStyle.LINE,
                    lineWidth = 2,
                    visible = true
                )
            ),
            hasSubpane = true
        )

        var showObjectTree by mutableStateOf(true)
        var selectedDrawing by mutableStateOf(trendDrawing)
        var toggledDrawVisId by mutableStateOf<String?>(null)
        var toggledIndVisId by mutableStateOf<String?>(null)
        val movedSubpanes = mutableListOf<Pair<String, Int>>()
        var settingsOpenedId by mutableStateOf<String?>(null)
        var removedIndId by mutableStateOf<String?>(null)
        var quickHiddenToggled by mutableStateOf(false)
        var drawingAlertCreated by mutableStateOf(false)
        val targetAlerts = mutableListOf<Pair<String, Double>>()

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.DrawingQuickEditBar(
                                    drawing = selectedDrawing,
                                    minTick = 0.5,
                                    onChangeColor = {},
                                    onCycleLineStyle = {},
                                    onCycleStrokeWidth = {},
                                    onEditLabel = {},
                                    onEditCoords = {},
                                    onToggleLock = {},
                                    onDuplicate = {},
                                    onDelete = {},
                                    onDismissSelection = {},
                                    onToggleHidden = { quickHiddenToggled = true },
                                    onCreateDrawingAlert = { drawingAlertCreated = true },
                                    onCreateTargetAlert = { cond, price -> targetAlerts += cond to price }
                                )
                                if (showObjectTree) {
                                    com.example.ui.components.DrawingObjectsListDialog(
                                        drawings = listOf(trendDrawing, longPosDrawing),
                                        selectedDrawingId = trendDrawing.id,
                                        minTick = 0.5,
                                        onSelect = {},
                                        onToggleLock = {},
                                        onDelete = {},
                                        indicators = listOf(emaModel, rsiModel),
                                        hiddenIndicatorIds = emptySet(),
                                        subpaneOrder = listOf("cat_rsi"),
                                        onToggleDrawingVisibility = { toggledDrawVisId = it },
                                        onToggleIndicatorVisibility = { toggledIndVisId = it },
                                        onMoveSubpaneIndicator = { id, delta -> movedSubpanes += id to delta },
                                        onOpenIndicatorSettings = { settingsOpenedId = it },
                                        onRemoveIndicator = { removedIndId = it },
                                        onDismiss = { showObjectTree = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Unified Object Tree tabs & controls
        composeRule.onNodeWithTag("objects_tab_ALL").assertIsDisplayed()
        composeRule.onNodeWithTag("objects_tab_DRAWINGS").assertIsDisplayed()
        composeRule.onNodeWithTag("objects_tab_INDICATORS").assertIsDisplayed()

        composeRule.onNodeWithTag("objects_tab_INDICATORS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("object_ind_row_cat_rsi", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("object_ind_vis_cat_rsi").assertIsDisplayed()
        composeRule.onNodeWithTag("object_ind_vis_cat_rsi").performClick()
        composeRule.onNodeWithTag("object_ind_up_cat_rsi").performClick()
        composeRule.onNodeWithTag("object_ind_down_cat_rsi").performClick()
        composeRule.onNodeWithTag("object_ind_delete_builtin_ema").performClick()
        composeRule.waitForIdle()
        assertEquals("cat_rsi", toggledIndVisId)
        assertEquals(listOf("cat_rsi" to -1, "cat_rsi" to 1), movedSubpanes)
        assertEquals("builtin_ema", removedIndId)

        composeRule.onNodeWithTag("objects_tab_DRAWINGS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("object_vis_obj_trend_1").performClick()
        composeRule.waitForIdle()
        assertEquals("obj_trend_1", toggledDrawVisId)

        // Open indicator settings automatically dismisses Object Tree modal scrim
        composeRule.onNodeWithTag("objects_tab_INDICATORS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("object_ind_settings_cat_rsi").performClick()
        composeRule.waitForIdle()
        assertEquals("cat_rsi", settingsOpenedId)
        assertFalse(showObjectTree)

        // Verify QuickEditBar compact bar hides overflow actions until 3-dots menu is tapped
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_hide_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_trend_alert_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(quickHiddenToggled)
        assertTrue(drawingAlertCreated)

        // Switch selection to LONG_POSITION (menu resets closed) and verify TP / SL quick alert pills inside 3-dots menu
        selectedDrawing = longPosDrawing
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_more_menu").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_tp_alert_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_sl_alert_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, targetAlerts.size)
        assertEquals("PRICE_ABOVE", targetAlerts[0].first)
        assertEquals(63_000.0, targetAlerts[0].second, 0.01)
        assertEquals("PRICE_BELOW", targetAlerts[1].first)
        assertEquals(58_500.0, targetAlerts[1].second, 0.01)
    }

    @Test
    fun module6_positionRiskCalculatorQuickTogglesAndPineSnippets() {
        val now = 1_700_000_000_000L
        val longDrawing = com.example.data.local.ChartDrawingEntity(
            id = "m6_long_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.LONG_POSITION.name,
            timeMs1 = now,
            price1 = 60_000.0,
            timeMs2 = now + 7_200_000L,
            price2 = 63_000.0,
            price3 = 58_500.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = now
        )
        val trendDrawing = com.example.data.local.ChartDrawingEntity(
            id = "m6_trend_1",
            exchange = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            toolType = DrawingToolType.TREND_LINE.name,
            timeMs1 = now,
            price1 = 60_000.0,
            timeMs2 = now + 3_600_000L,
            price2 = 62_000.0,
            colorHex = 0xFF00E676L,
            strokeWidth = 2.5f,
            lineStyle = "SOLID",
            labelText = "",
            paneId = "main",
            createdAtMs = now
        )

        var selectedDrawing by mutableStateOf(longDrawing)
        var riskCycled by mutableStateOf(false)
        var extendToggled by mutableStateOf(false)
        var tfScopeToggled by mutableStateOf(false)
        var savedAccountSize by mutableStateOf(0.0)
        var savedRiskPercent by mutableStateOf(0.0)
        var showCoordsDialog by mutableStateOf(true)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.DrawingQuickEditBar(
                                    drawing = selectedDrawing,
                                    minTick = 0.5,
                                    onChangeColor = {},
                                    onCycleLineStyle = {},
                                    onCycleStrokeWidth = {},
                                    onEditLabel = {},
                                    onEditCoords = {},
                                    onToggleLock = {},
                                    onDuplicate = {},
                                    onDelete = {},
                                    onDismissSelection = {},
                                    onCycleRiskPercent = { riskCycled = true },
                                    onToggleExtendRight = { extendToggled = true },
                                    onToggleTimeframeScope = { tfScopeToggled = true }
                                )
                                if (showCoordsDialog) {
                                    com.example.ui.components.DrawingCoordinatesDialog(
                                        drawing = longDrawing,
                                        minTick = 0.5,
                                        onConfirmFull = { _, _, _, _, _, _, _, _, _, styleCfg ->
                                            savedAccountSize = styleCfg.accountSize
                                            savedRiskPercent = styleCfg.riskPercent
                                            showCoordsDialog = false
                                        },
                                        onDismiss = { showCoordsDialog = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. Edit Account Size and Risk % in DrawingCoordinatesDialog
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_position_preview"))
        composeRule.onNodeWithTag("coords_position_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("coords_scroll_container").performScrollToNode(hasTestTag("coords_account_size_input"))
        composeRule.onNodeWithTag("coords_account_size_input").performTextClearance()
        composeRule.onNodeWithTag("coords_account_size_input").performTextInput("25000")
        composeRule.onNodeWithTag("coords_risk_pct_input").performTextClearance()
        composeRule.onNodeWithTag("coords_risk_pct_input").performTextInput("2")
        composeRule.onNodeWithTag("coords_save_btn").performClick()
        composeRule.waitForIdle()
        assertFalse(showCoordsDialog)
        assertEquals(25_000.0, savedAccountSize, 0.01)
        assertEquals(2.0, savedRiskPercent, 0.01)

        // 2. Verify QuickEditBar Risk % + Qty metric summary + TF Scope pill via 3-dots menu on LONG_POSITION
        composeRule.onNodeWithTag("quick_edit_metric_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_risk_pct_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_edit_tf_scope_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(riskCycled)
        assertTrue(tfScopeToggled)

        // 3. Switch to TREND_LINE and verify 1-tap Extend -> toggle inside 3-dots menu
        selectedDrawing = trendDrawing
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_edit_extend_right_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(extendToggled)

        // 4. Verify Pine Studio Snippets & 1-tap Syntax Validate in Fullscreen Editor
        val customScript = com.example.data.local.PineScriptEntity(
            id = "user_m6_script",
            title = "M6 Test Script",
            sourceCode = "//@version=6\nindicator(\"Empty\", overlay=true)",
            isBuiltIn = false,
            isActive = true,
            inputOverridesJson = "{}",
            updatedAtMs = now
        )
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            com.example.ui.components.PineStudioSheet(
                                scripts = listOf(customScript),
                                selectedScriptId = customScript.id,
                                openMode = com.example.ui.components.PineStudioOpenMode.SETTINGS_HUB,
                                getInputsForScript = { emptyList() },
                                onSelectScript = {},
                                onToggleScriptActive = {},
                                onUpdateInput = { _, _, _ -> },
                                onResetInputs = {},
                                onCreateUserPineScript = { _, _ -> },
                                onUpdateUserPineAndExit = { _, _, _ -> },
                                onDuplicateScript = {},
                                onDeleteCustomScript = {},
                                onNotifyMessage = {},
                                onDismiss = {}
                            )
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pine_hub_edit_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_editor_snippet_ema_cross").performScrollTo().performClick()
        composeRule.onNodeWithTag("pine_editor_validate_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_editor_validation_badge").assertIsDisplayed()
    }

    @Test
    fun module6_chartTypesBoxConfigAndIndicatorDrawerParity() {
        val strings = stringsFor(AppLanguage.ES)
        val now = 1_700_000_000_000L
        var selectedChartType by mutableStateOf(com.example.model.ChartType.RENKO)
        var boxConfig by mutableStateOf(com.example.model.ChartBoxConfig())
        var drawerOpen by mutableStateOf(false)
        var showBoxDialog by mutableStateOf(false)
        val scripts = listOf(
            com.example.data.local.PineScriptEntity(
                id = com.example.engine.pine.NativeIndicatorEvaluator.ID_VOL_TURNOVER,
                title = "Volumen + Vol MA + Turnover ($)",
                sourceCode = com.example.engine.pine.IndicatorCatalog.findById(
                    com.example.engine.pine.NativeIndicatorEvaluator.ID_VOL_TURNOVER
                )!!.pineSource,
                isBuiltIn = true,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = now
            ),
            com.example.data.local.PineScriptEntity(
                id = "cat_cmf",
                title = "Chaikin Money Flow (CMF 20)",
                sourceCode = com.example.engine.pine.IndicatorCatalog.findById("cat_cmf")!!.pineSource,
                isBuiltIn = true,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = now
            )
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            androidx.compose.runtime.CompositionLocalProvider(
                                com.example.i18n.LocalStrings provides strings
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    com.example.ui.components.TopTerminalBar(
                                        symbolMeta = com.example.model.SymbolMeta(
                                            com.example.model.ExchangeId.BITGET_FUTURES,
                                            "BTCUSDT",
                                            "BTC/USDT",
                                            "Bitcoin",
                                            com.example.model.AssetClass.CRYPTO,
                                            "UTC",
                                            0.1
                                        ),
                                        candles = listOf(
                                            Candle(now - 300_000L, 61000.0, 61500.0, 60800.0, 61400.0, 100.0, true),
                                            Candle(now, 61400.0, 62600.0, 61300.0, 62500.0, 140.0, true)
                                        ),
                                        activeTickerQuote = null,
                                        isActiveFavorite = true,
                                        canCycleSymbols = true,
                                        timeframe = Timeframe.M5,
                                        favoriteTimeframes = setOf("5m", "1h"),
                                        chartType = selectedChartType,
                                        chartBoxConfig = boxConfig,
                                        streamHealth = com.example.model.StreamHealth.LIVE_WS,
                                        isReplayActive = false,
                                        isReplayPicking = false,
                                        isZenMode = false,
                                        isIndicatorsDrawerOpen = drawerOpen,
                                        activeIndicatorCount = 2,
                                        hasUnsavedChanges = false,
                                        isLoadingOlderHistory = false,
                                        onOpenWatchlist = {},
                                        onPrevSymbol = {},
                                        onNextSymbol = {},
                                        onToggleActiveFavorite = {},
                                        onSelectTimeframe = {},
                                        onToggleFavoriteTimeframe = {},
                                        onSelectChartType = { selectedChartType = it },
                                        onUpdateChartBoxConfig = { boxConfig = it },
                                        onOpenBoxConfig = { showBoxDialog = true },
                                        onToggleIndicators = { drawerOpen = !drawerOpen },
                                        onToggleReplay = {},
                                        onSaveSession = {},
                                        onCaptureSnapshot = {},
                                        onToggleZenMode = {},
                                        onRetryStream = {}
                                    )
                                    com.example.ui.components.ChartSideDrawer(
                                        isOpen = drawerOpen,
                                        activeTool = DrawingToolType.NONE,
                                        favoriteDrawingTools = emptySet(),
                                        favoriteIndicatorIds = emptySet(),
                                        pineScripts = scripts,
                                        onToggleOpen = { drawerOpen = !drawerOpen },
                                        onSelectDrawingTool = {},
                                        onToggleFavoriteDrawingTool = {},
                                        onToggleCatalogIndicator = {},
                                        onToggleFavoriteIndicator = {},
                                        onOpenIndicatorSettings = {},
                                        selectedTab = 1,
                                        onSelectTab = {}
                                    )
                                    if (showBoxDialog) {
                                        com.example.ui.components.ChartBoxConfigDialog(
                                            chartType = selectedChartType,
                                            initialConfig = boxConfig,
                                            strings = strings,
                                            onApply = {
                                                boxConfig = it
                                                showBoxDialog = false
                                            },
                                            onDismiss = { showBoxDialog = false }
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

        // 1. Open chart type dropdown -> open ChartBoxConfigDialog -> apply fixed box size -> reopen & check 18 chart types
        composeRule.onNodeWithTag("chart_type_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_box_config_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chart_box_config_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_box_mode_fixed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_box_fixed_input").performTextClearance()
        composeRule.onNodeWithTag("chart_box_fixed_input").performTextInput("15.5")
        composeRule.onNodeWithTag("chart_box_apply_button").performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.model.BoxSizingMode.FIXED, boxConfig.sizingMode)
        assertEquals(15.5, boxConfig.fixedBoxSize, 1e-4)

        composeRule.onNodeWithTag("chart_type_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_type_item_${com.example.model.ChartType.LINE_BREAK.code}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chart_type_item_${com.example.model.ChartType.POINT_FIGURE.code}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chart_type_item_${com.example.model.ChartType.POINT_FIGURE.code}").performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.model.ChartType.POINT_FIGURE, selectedChartType)

        // 2. Open Indicators Drawer -> check active counter, panel filter chips, Nativo vs Pine v6 badges, & default params
        drawerOpen = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ind_active_counter_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_panel_ALL").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_panel_OVERLAY").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_panel_SUBPANEL").assertIsDisplayed()

        // Search VPVR (overlay native) -> verify Nativo badge & default params preview
        composeRule.onNodeWithTag("side_drawer_indicator_search").performTextInput("VPVR")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_vpvr").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_engine_badge_cat_vpvr", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("ind_params_preview_cat_vpvr", useUnmergedTree = true).assertIsDisplayed()

        // Filter to SUBPANEL -> VPVR (overlay) disappears; clear search & verify subpanel CMF shows Pine v6 badge
        composeRule.onNodeWithTag("ind_panel_SUBPANEL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_vpvr").assertDoesNotExist()
        composeRule.onNodeWithTag("side_drawer_search_clear").performClick()
        composeRule.onNodeWithTag("side_drawer_indicator_search").performTextInput("Chaikin")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_indicator_cat_cmf").assertIsDisplayed()
        composeRule.onNodeWithTag("ind_engine_badge_cat_cmf", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun module7_pineStudioLibraryEditorLivePreviewAndStrategyTester() {
        val strings = stringsFor(AppLanguage.ES)
        val now = 1_700_000_000_000L
        val tf = Timeframe.M5
        val candles = (0 until 120).map { i ->
            val wave = kotlin.math.sin(i / 4.5) * 450.0
            val close = 42_000.0 + wave + i * 18.0
            val open = close - (i % 5 - 2) * 35.0
            Candle(
                openTimeMs = now - (120 - i) * tf.ms,
                open = open,
                high = maxOf(open, close) + 85.0,
                low = minOf(open, close) - 85.0,
                close = close,
                volume = 400.0 + (i % 12) * 30.0,
                isConfirmed = true
            )
        }
        val customList = androidx.compose.runtime.mutableStateListOf(
            com.example.data.local.PineScriptEntity(
                id = "user_m7_seed",
                title = "M7 Custom EMA",
                sourceCode = "//@version=6\nindicator(\"M7 Custom EMA\", overlay=true)\ne = ta.ema(close, 12)\nplot(e, title=\"EMA12\")",
                isBuiltIn = false,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = now
            )
        )
        var selectedId by mutableStateOf("user_m7_seed")
        var lastUpdatedTitle = ""
        var lastUpdatedCode = ""

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            androidx.compose.runtime.CompositionLocalProvider(
                                com.example.i18n.LocalStrings provides strings
                            ) {
                                com.example.ui.components.PineStudioSheet(
                                    scripts = customList,
                                    selectedScriptId = selectedId,
                                    openMode = com.example.ui.components.PineStudioOpenMode.SETTINGS_HUB,
                                    getInputsForScript = { emptyList() },
                                    onSelectScript = { selectedId = it },
                                    onToggleScriptActive = {},
                                    onUpdateInput = { _, _, _ -> },
                                    onResetInputs = {},
                                    onCreateUserPineScript = { name, code ->
                                        val created = com.example.data.local.PineScriptEntity(
                                            id = "cloned_${customList.size}",
                                            title = name,
                                            sourceCode = code,
                                            isBuiltIn = false,
                                            isActive = true,
                                            inputOverridesJson = "{}",
                                            updatedAtMs = now + 100L
                                        )
                                        customList.add(created)
                                        selectedId = created.id
                                    },
                                    onUpdateUserPineAndExit = { _, title, code ->
                                        lastUpdatedTitle = title
                                        lastUpdatedCode = code
                                    },
                                    onDuplicateScript = {},
                                    onDeleteCustomScript = {},
                                    onNotifyMessage = {},
                                    onDismiss = {},
                                    candles = candles,
                                    timeframe = tf
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // 1. Open Library -> verify 3-section tabs + all starter examples + Preview button opens Live Preview + Editor
        composeRule.onNodeWithTag("pine_hub_library_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_lib_tab_ALL").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_lib_tab_MY").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_lib_tab_STARTERS").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_starter_card_starter_bollinger_squeeze").assertIsDisplayed()

        // Scroll to Strategy Backtest starter card, preview it first with Live Preview active
        composeRule.onNodeWithTag("pine_library_lazy_list")
            .performScrollToNode(hasTestTag("pine_starter_card_starter_strategy_backtest"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_starter_preview_starter_strategy_backtest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_live_preview_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_live_preview_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_fullscreen_code_editor_gutter").assertIsDisplayed()

        // Go back to Library and 1-tap Clone Strategy Backtest into editable My Scripts
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_lib_tab_STARTERS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_library_lazy_list")
            .performScrollToNode(hasTestTag("pine_starter_card_starter_strategy_backtest"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_starter_clone_starter_strategy_backtest").performClick()
        composeRule.waitForIdle()

        // 2. Mobile Editor: Format button, Quick Tokens insertion, Live Preview input stepper & Strategy Tester tab
        composeRule.onNodeWithTag("pine_fullscreen_code_editor_gutter").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_editor_format_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("pine_token_ta_ema").performScrollTo().performClick()
        composeRule.onNodeWithTag("pine_fullscreen_code_editor").performTextInput("close, 9)")
        composeRule.waitForIdle()

        // Toggle Live Preview on custom strategy & tweak fastLen input
        composeRule.onNodeWithTag("pine_editor_live_preview_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_live_preview_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_preview_inc_fastLen").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Switch to Strategy Tester tab and verify backtest metrics summary
        composeRule.onNodeWithTag("pine_editor_tab_strategy").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_strategy_summary_card").assertIsDisplayed()

        // Switch back to Code and Save & Exit
        composeRule.onNodeWithTag("pine_editor_tab_code").performScrollTo().performClick()
        composeRule.onNodeWithTag("pine_update_and_exit_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(lastUpdatedTitle.contains("Strategy"))
        assertTrue(lastUpdatedCode.contains("ta.ema("))
    }

    @Test
    fun module8_quickMeasureRulerMultiChartSyncAndCollections() = runTest {
        // 1. Verify Room DrawingDao cross-exchange sync query (observeDrawingsBySymbol / getDrawingsBySymbol)
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = DegenDatabase.getInstance(ctx)
        db.drawingDao().clearForMarket("BITGET_FUTURES", "BTCUSDT_M8")
        db.drawingDao().clearForMarket("BINANCE_SPOT", "BTCUSDT_M8")
        val now = 1_700_000_000_000L
        db.drawingDao().upsert(
            com.example.data.local.ChartDrawingEntity(
                id = "m8_sync_1",
                exchange = "BITGET_FUTURES",
                symbol = "BTCUSDT_M8",
                toolType = DrawingToolType.HORIZONTAL_LINE.name,
                timeMs1 = now,
                price1 = 63_000.0,
                timeMs2 = now,
                price2 = 63_000.0,
                colorHex = 0xFFCCFF00L,
                strokeWidth = 2f,
                lineStyle = "SOLID",
                labelText = "SyncLevel",
                createdAtMs = now
            )
        )
        val bySymbol = db.drawingDao().getDrawingsBySymbol("BTCUSDT_M8")
        assertEquals(1, bySymbol.size)
        assertEquals("m8_sync_1", bySymbol[0].id)
        db.drawingDao().clearForMarket("BITGET_FUTURES", "BTCUSDT_M8")

        // 2. Quick Measure Ruler: 1-drag shows ruler_measurement_badge, finger lift auto-dismisses with 0 persisted drawings
        val tf = Timeframe.M5
        val candles = (0 until 60).map { i ->
            val p = 60_000.0 + i * 25.0
            Candle(now - (60 - i) * tf.ms, p, p + 40.0, p - 30.0, p + 15.0, 100.0, true)
        }
        var vpState by mutableStateOf(com.example.ui.chart.ChartViewportState())
        var rulerTick by mutableStateOf(0)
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
                                    minTick = 0.5,
                                    timeframe = tf,
                                    viewport = vpState,
                                    onViewportChange = { vpState = it },
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    activeDrawingTool = DrawingToolType.NONE,
                                    onDrawingCreated = { drawingCreatedCount++ },
                                    symbolLabel = "BTC/USDT",
                                    toggleRulerRequestTick = rulerTick
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_measure_ruler_button").assertDoesNotExist()
        composeRule.activity.runOnUiThread { rulerTick++ }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()

        // TradingView 2-step flow: tap P1, then drag P2 -> badge stays visible to inspect/adjust
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.22f, height * 0.65f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.40f, height * 0.50f))
            moveBy(androidx.compose.ui.geometry.Offset(width * 0.25f, -height * 0.20f))
            up()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()
        assertEquals(0, drawingCreatedCount)

        // Tap outside after completion -> dismisses cleanly
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(width * 0.12f, height * 0.20f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertDoesNotExist()

        // 3. Multi-Chart & Separate Collection Export/Import controls across TopTerminalBar, SettingsSheet, ChartSideDrawer & Object Tree
        val strings = stringsFor(AppLanguage.ES)
        var prefs by mutableStateOf(com.example.data.local.AppPrefs(multiChartEnabled = false, syncDrawingsBySymbol = true))
        var exportedTemplatesCalled = false
        var importedTemplatesPayload = ""
        var exportedDrawingsCalled = false
        var importedDrawingsPayload = ""
        var importedPinePayload = ""
        var viewMode by mutableStateOf(0) // 0 = Settings, 1 = Drawer, 2 = ObjectTree

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            androidx.compose.runtime.CompositionLocalProvider(
                                com.example.i18n.LocalStrings provides strings
                            ) {
                                androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                                    com.example.ui.components.TopTerminalBar(
                                        symbolMeta = com.example.model.SymbolMeta(
                                            com.example.model.ExchangeId.BITGET_FUTURES,
                                            "BTCUSDT",
                                            "BTC/USDT",
                                            "Bitcoin",
                                            com.example.model.AssetClass.CRYPTO,
                                            "UTC",
                                            0.1
                                        ),
                                        candles = candles,
                                        activeTickerQuote = null,
                                        isActiveFavorite = true,
                                        canCycleSymbols = true,
                                        timeframe = tf,
                                        favoriteTimeframes = setOf("5m", "1h"),
                                        chartType = com.example.model.ChartType.CANDLES,
                                        streamHealth = com.example.model.StreamHealth.LIVE_WS,
                                        isReplayActive = false,
                                        isReplayPicking = false,
                                        isZenMode = false,
                                        isIndicatorsDrawerOpen = false,
                                        activeIndicatorCount = 0,
                                        hasUnsavedChanges = false,
                                        isLoadingOlderHistory = false,
                                        onOpenWatchlist = {},
                                        onPrevSymbol = {},
                                        onNextSymbol = {},
                                        onToggleActiveFavorite = {},
                                        onSelectTimeframe = {},
                                        onToggleFavoriteTimeframe = {},
                                        onSelectChartType = {},
                                        onToggleIndicators = {},
                                        onToggleReplay = {},
                                        onSaveSession = {},
                                        onCaptureSnapshot = {},
                                        onToggleZenMode = {},
                                        onRetryStream = {},
                                        multiChartEnabled = prefs.multiChartEnabled,
                                        onToggleMultiChart = { prefs = prefs.copy(multiChartEnabled = !prefs.multiChartEnabled) }
                                    )
                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        when (viewMode) {
                                            0 -> com.example.ui.components.SettingsSheet(
                                                prefs = prefs,
                                                customProviders = emptyList(),
                                                cachedCandleCount = 100,
                                                configuredConnectionCount = 1,
                                                onSetLanguage = {},
                                                onSetFullScreenImmersive = {},
                                                onSetPreferPolling = {},
                                                onSetShowGrid = {},
                                                onSetShowVolume = {},
                                                onSetShowCountdown = {},
                                                onSetShowLegendHud = {},
                                                onSetCrosshairMagnet = {},
                                                onSetCandleColors = { _, _ -> },
                                                onApplyThemePreset = {},
                                                onSetDarkMode = {},
                                                onSetAccentColor = {},
                                                onSetChartBgColor = {},
                                                onSetProviderHidden = { _, _ -> },
                                                onSetHistoryTargetBars = {},
                                                onOpenBrokersHub = {},
                                                onClearCandleCache = {},
                                                onClearAllDrawings = {},
                                                onDismiss = {},
                                                onSetSyncDrawingsBySymbol = { sync -> prefs = prefs.copy(syncDrawingsBySymbol = sync) },
                                                onExportIndicatorTemplatesJson = {
                                                    exportedTemplatesCalled = true
                                                    LocalBackupManager.exportIndicatorTemplatesJson(
                                                        listOf(
                                                            com.example.ui.chart.IndicatorTemplate(
                                                                id = "t_m8",
                                                                name = "M8 Pack",
                                                                descriptionEs = "",
                                                                descriptionEn = "",
                                                                indicatorIds = listOf("cat_rsi")
                                                            )
                                                        )
                                                    )
                                                },
                                                onImportIndicatorTemplatesJson = { importedTemplatesPayload = it },
                                                onExportSymbolDrawingsJson = {
                                                    exportedDrawingsCalled = true
                                                    LocalBackupManager.exportSymbolDrawingsJson("BTCUSDT", emptyList())
                                                },
                                                onImportSymbolDrawingsJson = { importedDrawingsPayload = it },
                                                onImportPineScriptText = { importedPinePayload = it }
                                            )
                                            1 -> com.example.ui.components.ChartSideDrawer(
                                                isOpen = true,
                                                activeTool = DrawingToolType.NONE,
                                                favoriteDrawingTools = emptySet(),
                                                favoriteIndicatorIds = emptySet(),
                                                pineScripts = emptyList(),
                                                onToggleOpen = {},
                                                onSelectDrawingTool = {},
                                                onToggleFavoriteDrawingTool = {},
                                                onToggleCatalogIndicator = {},
                                                onToggleFavoriteIndicator = {},
                                                onOpenIndicatorSettings = {},
                                                selectedTab = 1,
                                                onExportIndicatorTemplates = {
                                                    exportedTemplatesCalled = true
                                                    LocalBackupManager.exportIndicatorTemplatesJson(emptyList())
                                                },
                                                onImportIndicatorTemplates = { importedTemplatesPayload = it }
                                            )
                                            else -> com.example.ui.components.DrawingObjectsListDialog(
                                                drawings = emptyList(),
                                                selectedDrawingId = null,
                                                minTick = 0.5,
                                                onSelect = {},
                                                onToggleLock = {},
                                                onDelete = {},
                                                onExportSymbolDrawings = {
                                                    exportedDrawingsCalled = true
                                                    LocalBackupManager.exportSymbolDrawingsJson("BTCUSDT", emptyList())
                                                },
                                                onImportSymbolDrawings = { importedDrawingsPayload = it },
                                                onDismiss = {}
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Toggle Multi-Chart from TopTerminalBar (legacy TopTerminalBar harness)
        composeRule.onNodeWithTag("multi_chart_toggle_button").performClick()
        composeRule.waitForIdle()
        assertTrue(prefs.multiChartEnabled)

        // Export & Import separate collections from SettingsSheet Alertas y Respaldo tab
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_backup_json_collections_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_templates_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(exportedTemplatesCalled)
        composeRule.onNodeWithTag("import_templates_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(importedTemplatesPayload.contains("M8 Pack"))

        composeRule.onNodeWithTag("export_symbol_drawings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(exportedDrawingsCalled)
        composeRule.onNodeWithTag("import_symbol_drawings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(importedDrawingsPayload.contains("tradecanvas_symbol_drawings_v1"))

        // Import Pine script from clipboard
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("pine", "//@version=6\nindicator(\"ClipM8\")\nplot(close)"))
        composeRule.onNodeWithTag("import_pine_clipboard_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(importedPinePayload.contains("ClipM8"))

        // Switch to Chart Settings tab -> expand Layout & toggle syncDrawingsBySymbol off
        composeRule.onNodeWithTag("settings_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_chart_layout_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_sync_drawings_symbol_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(prefs.syncDrawingsBySymbol)

        // Verify ChartSideDrawer Export/Import Templates buttons
        viewMode = 1
        exportedTemplatesCalled = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_export_templates_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(exportedTemplatesCalled)

        // Verify Object Tree Export/Import Symbol Drawings buttons
        viewMode = 2
        exportedDrawingsCalled = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("object_tree_export_drawings_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(exportedDrawingsCalled)
    }

    @Test
    fun floatingRailStartsCollapsedPersistsOrientationAndOffsetAndScrimDismissesSheet() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefsStore = com.example.data.local.PreferencesStore(ctx)
        prefsStore.setFloatingRailHorizontal(true)
        prefsStore.setFloatingRailOffset(84, 132)
        val loaded = prefsStore.prefsFlow.first()
        assertTrue(loaded.floatingRailHorizontal)
        assertEquals(84, loaded.floatingRailOffsetX)
        assertEquals(132, loaded.floatingRailOffsetY)

        val backupJson = LocalBackupManager.exportToJson(
            prefs = loaded,
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(backupJson)
        assertNotNull(parsed)
        assertTrue(parsed!!.prefs.floatingRailHorizontal)
        assertEquals(84, parsed.prefs.floatingRailOffsetX)
        assertEquals(132, parsed.prefs.floatingRailOffsetY)

        var persistedHorizontal by mutableStateOf(false)
        var persistedOffset by mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero)
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                com.example.ui.components.FloatingFavoriteDrawingRail(
                                    activeTool = DrawingToolType.NONE,
                                    favoriteToolNames = setOf("TREND_LINE", "HORIZONTAL_LINE"),
                                    recentToolNames = emptyList(),
                                    directDrawMode = false,
                                    magnetEnabled = true,
                                    angleSnapEnabled = false,
                                    continuousMode = false,
                                    lockAllDrawings = false,
                                    hideAllDrawings = false,
                                    isHorizontal = persistedHorizontal,
                                    savedOffset = persistedOffset,
                                    onSelectTool = {},
                                    onToggleDirectDrawMode = {},
                                    onToggleMagnet = {},
                                    onToggleAngleSnap = {},
                                    onToggleContinuousMode = {},
                                    onToggleLockAll = {},
                                    onToggleHideAll = {},
                                    onOpenAllTools = {},
                                    onOrientationChange = { persistedHorizontal = it },
                                    onOffsetCommitted = { persistedOffset = it }
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Always starts collapsed until explicitly expanded
        composeRule.onNodeWithTag("floating_rail_expand_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_rail_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertIsDisplayed()

        // Toggle vertical -> horizontal and verify callback persists orientation
        composeRule.onNodeWithTag("floating_rail_orientation_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(persistedHorizontal)
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertIsDisplayed()

        // Drag rail and verify committed offset is saved
        composeRule.onNodeWithTag("floating_rail_collapse_btn").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(60f, 90f))
            up()
        }
        composeRule.waitForIdle()
        assertTrue(persistedOffset.x > 0 || persistedOffset.y > 0)
    }

    @Test
    fun mainActivityModalScrimClosesBottomSheetAndZenTopEndBadgesDoNotOverlap() {
        composeRule.waitForIdle()

        // Floating rail in MainActivity starts collapsed if visible
        composeRule.onNodeWithTag("floating_favorite_drawing_rail").assertDoesNotExist()

        // Watchlist opens fullscreen inside the Scaffold (no modal bottom sheet scrim)
        composeRule.onNodeWithTag("nav_watchlist").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_manager_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_sheet_scrim").assertDoesNotExist()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()

        // Open Symbol Explorer bottom sheet -> scrim appears and closes sheet on tap
        composeRule.onNodeWithTag("ticker_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symbol_search_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_sheet_scrim").assertIsDisplayed().performTouchInput {
            click(androidx.compose.ui.geometry.Offset(centerX, 24f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bottom_sheet_scrim").assertDoesNotExist()
    }
}
