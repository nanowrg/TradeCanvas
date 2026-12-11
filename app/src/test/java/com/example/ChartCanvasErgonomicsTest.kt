package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartViewportState
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.MultiPaneChartCanvas
import com.example.ui.chart.PriceScaleMode
import com.example.ui.components.BottomChartWheelBar
import com.example.ui.components.ChartSideDrawer
import com.example.ui.theme.DegenViewTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ChartCanvasErgonomicsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun sampleCandles(count: Int = 60, tf: Timeframe = Timeframe.M15): List<Candle> {
        val now = 1_765_000_000_000L
        return (0 until count).map { i ->
            val base = 95_000.0 + i * 35.0
            Candle(
                now - (count - i) * tf.ms,
                base,
                base + 55.0,
                base - 45.0,
                base + 20.0,
                120.0 + i,
                true
            )
        }
    }

    @Test
    fun bottomBarRemovesMoreButtonAndRightScaleControlsWork() {
        val candles = sampleCandles()
        var vpState by mutableStateOf(ChartViewportState())

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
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
                                        symbolLabel = "BTC/USDT"
                                    )
                                }
                                BottomChartWheelBar(
                                    watchlist = emptyList(),
                                    activeProviderId = "BINANCE",
                                    activeSymbol = "BTCUSDT",
                                    activeDisplayName = "BTC/USDT",
                                    activeTimeframe = Timeframe.M15,
                                    favoriteTimeframes = setOf("M15", "H1"),
                                    onSelectMarket = { _, _ -> },
                                    onOpenWatchlist = {},
                                    onSelectTimeframe = {},
                                    onToggleFavoriteTimeframe = {},
                                    isDrawingModeActive = false,
                                    onToggleDrawings = {},
                                    activeIndicatorCount = 2,
                                    isIndicatorsDrawerOpen = false,
                                    onToggleIndicators = {},
                                    onOpenMenu = {},
                                    canUndoDrawing = false,
                                    canRedoDrawing = false,
                                    onUndoDrawing = {},
                                    onRedoDrawing = {},
                                    hasUnsavedChanges = false,
                                    onSaveSession = {},
                                    isZenMode = false,
                                    onToggleZenMode = {},
                                    onCaptureSnapshot = {}
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Duplicate 3-dots button next to Indicators was removed
        composeRule.onNodeWithTag("top_indicators_button").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_more_menu_button").assertDoesNotExist()

        // Only compact A and L corner buttons are shown on the price scale; % and INV are in the scale context menu
        composeRule.onNodeWithTag("scale_mode_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("scale_mode_log").assertIsDisplayed()
        composeRule.onNodeWithTag("scale_mode_percent").assertDoesNotExist()
        composeRule.onNodeWithTag("scale_mode_invert").assertDoesNotExist()

        // Toggle A (Auto) off and back on
        composeRule.onNodeWithTag("scale_mode_auto").performClick()
        composeRule.waitForIdle()
        assertEquals(false, vpState.autoFit)
        composeRule.onNodeWithTag("scale_mode_auto").performClick()
        composeRule.waitForIdle()
        assertEquals(true, vpState.autoFit)

        // Tap right price axis to open contextual menu and toggle % and Invert
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(Offset(right - 16f, centerY))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("price_scale_context_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("scale_mode_percent").performClick()
        composeRule.waitForIdle()
        assertEquals(PriceScaleMode.PERCENT, vpState.scaleMode)

        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(Offset(right - 16f, centerY))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_mode_invert").performClick()
        composeRule.waitForIdle()
        assertTrue(vpState.invertPriceAxis)
    }

    @Test
    fun rulerAllowsTapP1ThenDragP2AndDismissOnOutsideTap() {
        val candles = sampleCandles()
        var vpState by mutableStateOf(ChartViewportState())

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
                                    timeframe = Timeframe.M15,
                                    viewport = vpState,
                                    onViewportChange = { vpState = it },
                                    isReplayPickingCut = false,
                                    onReplayBarPicked = {},
                                    activeDrawingTool = DrawingToolType.NONE,
                                    symbolLabel = "BTC/USDT"
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Activate ruler
        composeRule.onNodeWithTag("chart_ruler_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("ruler_magnet_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Tap P1 on the left side, wait past doubleTapTimeout, then drag P2 on the right side without overwriting P1
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(Offset(width * 0.20f, height * 0.65f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            down(Offset(width * 0.45f, height * 0.50f))
            moveBy(Offset(width * 0.25f, -height * 0.20f))
            up()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertIsDisplayed()

        // Tap outside / canvas when complete dismisses the ruler cleanly
        composeRule.onNodeWithTag("multi_pane_chart_canvas").performTouchInput {
            click(Offset(width * 0.12f, height * 0.20f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ruler_measurement_badge").assertDoesNotExist()
    }

    @Test
    fun sideDrawerSlidesWithoutCrashAndSwitchesTabs() {
        var drawerOpen by mutableStateOf(false)
        var drawerTab by mutableIntStateOf(0)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChartSideDrawer(
                                    isOpen = drawerOpen,
                                    activeTool = DrawingToolType.NONE,
                                    favoriteDrawingTools = emptySet(),
                                    favoriteIndicatorIds = emptySet(),
                                    pineScripts = emptyList(),
                                    onToggleOpen = { drawerOpen = !drawerOpen },
                                    onSelectDrawingTool = {},
                                    onToggleFavoriteDrawingTool = {},
                                    onToggleCatalogIndicator = {},
                                    onToggleFavoriteIndicator = {},
                                    onOpenIndicatorSettings = {},
                                    selectedTab = drawerTab,
                                    onSelectTab = { drawerTab = it },
                                    showEdgeToggleTab = true
                                )
                            }
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("toggle_side_drawer_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(drawerOpen)
        composeRule.onNodeWithTag("side_drawer_tab_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, drawerTab)
        composeRule.onNodeWithTag("toggle_side_drawer_button").performClick()
        composeRule.waitForIdle()
        assertEquals(false, drawerOpen)
    }

    @Test
    fun chartGeometryNiceTicksAndAdaptiveFormattingAreReadable() {
        val candles = sampleCandles(40)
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
        val ticks = geo.computeNicePriceTicks(minGapPx = 44f)
        assertTrue("Expected at least 3 nice price ticks", ticks.size >= 3)
        val formatted = ticks.map { geo.formatAxisPrice(it, 0.5) }.distinct()
        assertEquals(ticks.size, formatted.size)
    }
}
