package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppPrefs
import com.example.data.local.LocalBackupManager
import com.example.data.local.PreferencesStore
import com.example.ui.components.CustomPaletteEditor
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppIconPack
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.DegenViewTheme
import com.example.ui.theme.IconPackStyle
import com.example.ui.theme.deriveGridHexFromBg
import com.example.ui.theme.deriveSurfaceHexFromBg
import com.example.ui.theme.typographyFor
import com.example.viewmodel.TerminalViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsOverhaulTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun colorPaletteDerivation_synchronizesSurfacesAndContrast() {
        val customDarkBg = 0xFF191229L
        val derivedSurface = deriveSurfaceHexFromBg(customDarkBg)
        val derivedGrid = deriveGridHexFromBg(customDarkBg)
        assertNotEquals(customDarkBg, derivedSurface)
        assertNotEquals(customDarkBg, derivedGrid)

        val darkPalette = DegenPalette.fromConfig(
            isDarkMode = true,
            accentHex = 0xFFCCFF00L,
            bgHex = customDarkBg,
            surfaceHex = derivedSurface,
            gridHex = derivedGrid,
            bullHex = 0xFF00E676L,
            bearHex = 0xFFFF3B69L,
            textPrimaryHex = 0L
        )
        assertTrue(darkPalette.isDark)
        assertNotEquals(darkPalette.bgVoid, darkPalette.surface)
        assertNotEquals(darkPalette.surface, darkPalette.card)
        assertNotEquals(darkPalette.card, darkPalette.border)

        val overriddenTextHex = 0xFFFFE082L
        val customTextPalette = DegenPalette.fromConfig(
            isDarkMode = true,
            accentHex = 0xFF38BDF8L,
            bgHex = customDarkBg,
            surfaceHex = derivedSurface,
            gridHex = derivedGrid,
            bullHex = 0xFF10B981L,
            bearHex = 0xFFEF4444L,
            textPrimaryHex = overriddenTextHex
        )
        assertEquals(androidx.compose.ui.graphics.Color(overriddenTextHex), customTextPalette.textPrimary)

        val lightPalette = DegenPalette.fromConfig(
            isDarkMode = false,
            accentHex = 0xFF2962FFL,
            bgHex = 0xFFF4F6FAL,
            surfaceHex = deriveSurfaceHexFromBg(0xFFF4F6FAL),
            gridHex = deriveGridHexFromBg(0xFFF4F6FAL),
            bullHex = 0xFF089981L,
            bearHex = 0xFFF23645L,
            textPrimaryHex = 0L
        )
        assertFalse(lightPalette.isDark)
    }

    @Test
    fun typographyAndIconPacks_coverAllConfiguredOptions() {
        assertTrue(AppFontOption.entries.size >= 13)
        AppFontOption.entries.forEach { opt ->
            val typo = typographyFor(opt.id)
            assertNotNull(typo.bodyMedium.fontFamily)
            assertNotNull(typo.titleLarge.fontFamily)
            assertNotNull(typo.labelMedium.fontFamily)
        }

        assertEquals(8, IconPackStyle.entries.size)
        IconPackStyle.entries.forEach { style ->
            val pack = AppIconPack.fromStyle(style)
            assertEquals(style, pack.style)
            assertNotNull(pack.navWatchlistSelected)
            assertNotNull(pack.navChartSelected)
            assertNotNull(pack.navMenuSelected)
            assertNotNull(pack.back)
            assertNotNull(pack.drawTool)
            assertNotNull(pack.alerts)
            assertNotNull(pack.settings)
        }
    }

    @Test
    fun backupAndPreferencesStore_roundTripCustomizationAndAutosaveFields() = runBlocking {
        val ctx = RuntimeEnvironment.getApplication()
        val store = PreferencesStore(ctx)

        val initial = store.prefsFlow.first()
        assertEquals(15, initial.autoSaveIntervalMinutes)

        store.setFontFamilyId("JETBRAINS_MONO")
        store.setIconPackId("SOFT_CHIC")
        store.setAutoSaveIntervalMinutes(5)
        store.setCustomThemeColors(
            isDarkMode = true,
            accentHex = 0xFF38BDF8L,
            bgHex = 0xFF101828L,
            surfaceHex = deriveSurfaceHexFromBg(0xFF101828L),
            gridHex = deriveGridHexFromBg(0xFF101828L),
            bullHex = 0xFF00E676L,
            bearHex = 0xFFFF3B69L,
            textHex = 0xFFE2E8F0L
        )

        val updated = store.prefsFlow.first()
        assertEquals("JETBRAINS_MONO", updated.fontFamilyId)
        assertEquals("SOFT_CHIC", updated.iconPackId)
        assertEquals(5, updated.autoSaveIntervalMinutes)
        assertEquals(0xFFE2E8F0L, updated.textColorHex)

        val exported = LocalBackupManager.exportToJson(
            prefs = AppPrefs(
                accentColorHex = 0xFF38BDF8L,
                chartBgColorHex = 0xFF101828L,
                textColorHex = 0xFFE2E8F0L,
                fontFamilyId = "NOTHING_DOT",
                iconPackId = "IOS_STYLE",
                autoSaveIntervalMinutes = 30
            ),
            pineScripts = emptyList(),
            watchlist = emptyList(),
            customProviders = emptyList(),
            alertRules = emptyList(),
            drawings = emptyList()
        )
        val parsed = LocalBackupManager.parseBackupJson(exported)
        assertNotNull(parsed)
        assertEquals("NOTHING_DOT", parsed!!.prefs.fontFamilyId)
        assertEquals("IOS_STYLE", parsed.prefs.iconPackId)
        assertEquals(30, parsed.prefs.autoSaveIntervalMinutes)
        assertEquals(0xFFE2E8F0L, parsed.prefs.textColorHex)
    }

    @Test
    fun fullScreenSettings_sectionsCustomizationAndManualAutosaveWork() {
        composeRule.waitForIdle()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]

        // Open full-screen Settings
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fullscreen_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("close_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_4").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_5").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_6").assertDoesNotExist()
        // No duplicate Pine Studio tile in quick grid alongside open_pine_manager_from_settings
        composeRule.onNodeWithTag("menu_pine_studio_tile").assertDoesNotExist()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").assertIsDisplayed()

        // Navigate to Style tab -> verify collapsed-by-default & expand/collapse toggle
        composeRule.onNodeWithTag("settings_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_appearance_custom_palette").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_palette_editor").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_section_appearance_custom_palette_header").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Apply custom palette from editor
        composeRule.onNodeWithTag("custom_palette_editor").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("palette_apply_btn").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.prefs.themePresetId == "CUSTOM"
        }

        // Expand & switch Icon Pack and Font Family
        composeRule.onNodeWithTag("settings_section_typography_icon_packs_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("icon_pack_option_IOS_STYLE").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.prefs.iconPackId == "IOS_STYLE"
        }

        composeRule.onNodeWithTag("settings_section_typography_fonts_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("font_selector_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("font_option_OUTFIT").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.prefs.fontFamilyId == "OUTFIT"
        }

        // Navigate to General tab (Tab 0) -> expand Autosave section, select 1 min, and trigger manual save
        composeRule.onNodeWithTag("settings_tab_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("autosave_interval_1").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_section_backup_autosave_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("autosave_interval_1").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.prefs.autoSaveIntervalMinutes == 1
        }
        composeRule.onNodeWithTag("autosave_manual_save_btn").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.prefs.lastAutoSavedAtMs > 0L && !vm.uiState.value.hasUnsavedSessionChanges
        }

        // Verify search filters across tabs and auto-expands matching section
        composeRule.onNodeWithTag("settings_search_input").performTextInput("Telegram")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_alerts_telegram").performScrollTo().assertIsDisplayed()

        // Close full-screen settings
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fullscreen_settings_screen").assertDoesNotExist()
    }

    @Test
    fun customPaletteEditor_syncsHexAndHslWhenPrefsChangeExternally() {
        var prefsState by mutableStateOf(AppPrefs(chartBgColorHex = 0xFF0B0E14L))

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                androidx.compose.ui.platform.ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            CustomPaletteEditor(
                                prefs = prefsState,
                                onApplyCustomPalette = { _, _, _, _, _, _ -> }
                            )
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("palette_hex_input").assertTextContains("#0B0E14")
        prefsState = prefsState.copy(chartBgColorHex = 0xFF223344L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("palette_hex_input").assertTextContains("#223344")
    }
}
