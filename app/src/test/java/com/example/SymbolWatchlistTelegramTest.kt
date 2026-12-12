package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import com.example.viewmodel.TerminalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SymbolWatchlistTelegramTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun topBarOpensSymbolSearch_whileBottomNavOpensMultiListWatchlist() {
        composeRule.waitForIdle()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]

        // Wait until seeded groups & Forex symbols finish loading
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroups.value.size >= 4 &&
                vm.watchlist.value.any { it.symbol == "EURUSD=X" }
        }

        // 1. Top ticker selector opens GlobalSymbolSearchSheet (with category filters & Forex)
        composeRule.onNodeWithTag("ticker_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symbol_search_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_manager_sheet").assertDoesNotExist()
        composeRule.onNodeWithTag("symbol_cat_FOREX").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_item_INDICES_EURUSD=X").assertIsDisplayed()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()

        // 2. Bottom bar "Lista de seguimiento" opens exclusive multi-list WatchlistSheet
        composeRule.onNodeWithTag("nav_watchlist").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("watchlist_manager_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("symbol_search_sheet").assertDoesNotExist()
        composeRule.onNodeWithTag("watchlist_group_tab_list_crypto").assertIsDisplayed()
        composeRule.onNodeWithTag("watchlist_group_tab_list_indices").assertIsDisplayed()
        composeRule.onNodeWithTag("new_watchlist_group_button").assertIsDisplayed()
        composeRule.onNodeWithTag("close_watchlist_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun watchlistGroupsCrud_reorderAndTelegramStateRoundTrip() {
        composeRule.waitForIdle()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]

        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroups.value.size >= 4 &&
                vm.watchlistGroupItems.value.isNotEmpty()
        }

        val initialCount = vm.watchlistGroups.value.size
        vm.createWatchlistGroup("Swing Macro", 0xFF8B5CF6L)
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroups.value.size == initialCount + 1
        }

        val created = vm.watchlistGroups.value.firstOrNull { it.name == "Swing Macro" }
        assertNotNull(created)
        val groupId = created!!.id

        vm.renameWatchlistGroup(groupId, "Macro Pro")
        vm.updateWatchlistGroupColor(groupId, 0xFFEC4899L)
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroups.value.any {
                it.id == groupId && it.name == "Macro Pro" && it.colorHex == 0xFFEC4899L
            }
        }

        // Add two symbols and reorder the second up
        vm.addSymbolToWatchlistGroup(groupId, "INDICES", "EURUSD=X", displayNameOverride = "EUR/USD")
        vm.addSymbolToWatchlistGroup(groupId, "INDICES", "GC=F", displayNameOverride = "XAU/USD")
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroupItems.value.count { it.groupId == groupId } == 2
        }

        vm.moveWatchlistGroupItem(groupId, "INDICES", "GC=F", -1)
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            val ordered = vm.watchlistGroupItems.value.filter { it.groupId == groupId }.sortedBy { it.sortOrder }
            ordered.firstOrNull()?.symbol == "GC=F"
        }

        val orderedAfter = vm.watchlistGroupItems.value.filter { it.groupId == groupId }.sortedBy { it.sortOrder }
        assertEquals(listOf("GC=F", "EURUSD=X"), orderedAfter.map { it.symbol })

        // Remove item & delete custom group cleanly
        vm.removeSymbolFromWatchlistGroup(groupId, "INDICES", "GC=F")
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroupItems.value.count { it.groupId == groupId } == 1
        }
        vm.deleteWatchlistGroup(groupId)
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.watchlistGroups.value.none { it.id == groupId }
        }

        // Telegram config save/toggle/clear in ViewModel + visible inside Settings
        assertTrue(vm.saveTelegramConfig("123456:TelegramUnitToken", "-1004242", true))
        assertTrue(vm.uiState.value.telegramConfig.isConfigured)
        vm.setTelegramEnabled(false)
        assertFalse(vm.uiState.value.telegramConfig.enabled)

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_alerts_telegram_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_integration_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        vm.clearTelegramConfig()
        assertFalse(vm.uiState.value.telegramConfig.hasToken)
    }
}
