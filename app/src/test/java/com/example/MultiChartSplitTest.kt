package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.PreferencesStore
import com.example.viewmodel.TerminalViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MultiChartSplitTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun multiChart_selectTopAndBottomPairsIndependently_andSwap() {
        composeRule.waitForIdle()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        val initialProvider = vm.uiState.value.prefs.activeProviderId
        val initialPrimary = vm.uiState.value.activeSymbolMeta.symbol
        val initialTf = vm.uiState.value.prefs.activeTimeframe
        val initialSecProvider = vm.uiState.value.prefs.secondaryProviderId
        val initialSecSymbol = vm.uiState.value.prefs.secondarySymbol
        val initialSecTf = vm.uiState.value.prefs.secondaryTimeframe

        try {
            // Enable Multi-Chart mode from bottom toolbar More Tools menu
            composeRule.onNodeWithTag("chart_more_tools_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("multi_chart_toggle_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("multi_chart_control_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("multi_chart_primary_symbol_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("multi_chart_secondary_symbol_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("multi_chart_swap_panes_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("secondary_multi_chart_container").assertIsDisplayed()

            // 1. Choose a pair specifically for the BOTTOM pane (Panel 2)
            composeRule.onNodeWithTag("multi_chart_secondary_symbol_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("watchlist_pane_target_row").assertIsDisplayed()
            composeRule.onNodeWithTag("watchlist_target_secondary_chip").assertIsDisplayed()

            composeRule.onNodeWithTag("watchlist_search_input").performTextInput("TCBOT1USDT")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("inline_add_custom_symbol_button").performClick()
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()

            assertEquals("TCBOT1USDT", vm.uiState.value.secondarySymbolMeta.symbol)
            assertEquals(initialPrimary, vm.uiState.value.activeSymbolMeta.symbol)

            // 2. Choose a different pair specifically for the TOP pane (Panel 1)
            composeRule.onNodeWithTag("multi_chart_primary_symbol_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("watchlist_target_primary_chip").assertIsDisplayed()

            composeRule.onNodeWithTag("watchlist_search_input").performTextInput("TCBOT2USDT")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("inline_add_custom_symbol_button").performClick()
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()

            assertEquals("TCBOT2USDT", vm.uiState.value.activeSymbolMeta.symbol)
            assertEquals("TCBOT1USDT", vm.uiState.value.secondarySymbolMeta.symbol)

            // 3. Also verify switching target pane directly inside WatchlistSheet (Abajo -> TCBOT3USDT)
            composeRule.onNodeWithTag("multi_chart_primary_symbol_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("watchlist_target_secondary_chip").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("watchlist_search_input").performTextInput("TCBOT3USDT")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("inline_add_custom_symbol_button").performClick()
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()

            assertEquals("TCBOT2USDT", vm.uiState.value.activeSymbolMeta.symbol)
            assertEquals("TCBOT3USDT", vm.uiState.value.secondarySymbolMeta.symbol)

            // 4. Swap top and bottom panes with a single tap
            composeRule.onNodeWithTag("multi_chart_swap_panes_btn").performClick()
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()

            assertEquals("TCBOT3USDT", vm.uiState.value.activeSymbolMeta.symbol)
            assertEquals("TCBOT2USDT", vm.uiState.value.secondarySymbolMeta.symbol)
        } finally {
            vm.setMultiChartEnabled(false)
            vm.selectMarket(initialProvider, initialPrimary)
            vm.selectTimeframe(initialTf)
            vm.selectSecondaryMarket(initialSecProvider, initialSecSymbol)
            vm.selectSecondaryTimeframe(initialSecTf)
            val store = PreferencesStore(composeRule.activity.applicationContext)
            runBlocking {
                store.setMultiChartEnabled(false)
                store.setActiveMarket(initialProvider, initialPrimary)
                store.setTimeframe(initialTf)
                store.setSecondaryMarket(initialSecProvider, initialSecSymbol)
                store.setSecondaryTimeframe(initialSecTf)
            }
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("secondary_multi_chart_container").assertDoesNotExist()
        }
    }
}
