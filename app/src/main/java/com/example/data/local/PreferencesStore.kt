package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.i18n.AppLanguage
import com.example.model.BoxSizingMode
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import com.example.model.ExchangeId
import com.example.model.Timeframe
import com.example.model.TimeframeSpec
import com.example.model.parseCustomTimeframe
import com.example.model.resolveTimeframeSpec
import com.example.ui.chart.MagnetMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap

private val dataStoreCache = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getOrCreateDataStore(context: Context): DataStore<Preferences> {
    val appCtx = context.applicationContext
    val key = appCtx.filesDir.absolutePath
    return dataStoreCache[key] ?: synchronized(dataStoreCache) {
        dataStoreCache.getOrPut(key) {
            PreferenceDataStoreFactory.create(
                produceFile = { appCtx.preferencesDataStoreFile("degenview_prefs") }
            )
        }
    }
}

private val Context.dataStore: DataStore<Preferences>
    get() = getOrCreateDataStore(this)

val DEFAULT_FAVORITE_DRAWING_TOOLS: Set<String> = setOf(
    "HORIZONTAL_LINE",
    "TREND_LINE",
    "FIB_RETRACEMENT",
    "RECTANGLE",
    "LONG_POSITION",
    "SHORT_POSITION",
    "TEXT_NOTE"
)

val DEFAULT_FAVORITE_INDICATORS: Set<String> = setOf(
    "builtin_orb_v1",
    "builtin_mew_v1",
    "cat_ema_ribbon",
    "cat_rsi",
    "cat_macd"
)

val DEFAULT_FAVORITE_TIMEFRAMES: Set<String> = setOf(
    "5m",
    "15m",
    "1h",
    "4h",
    "1d"
)

data class AppPrefs(
    val language: AppLanguage = AppLanguage.ES,
    val activeProviderId: String = ExchangeId.BITGET_FUTURES.id,
    val activeSymbol: String = "BTCUSDT",
    val activeTimeframe: Timeframe = Timeframe.M5,
    val preferRestPolling: Boolean = false,
    val webhookUrl: String = "",
    // Chart appearance & terminal settings
    val showGrid: Boolean = true,
    val showVolume: Boolean = true,
    val showCountdown: Boolean = true,
    val showLegendHud: Boolean = true,
    val crosshairMagnet: Boolean = true,
    val bullCandleColorHex: Long = 0xFFF4F4F6L,
    val bearCandleColorHex: Long = 0xFF7D818EL,
    val historyTargetBars: Int = 5000,
    val alertSoundEnabled: Boolean = true,
    val alertVibrateEnabled: Boolean = true,
    val backgroundAlertsEnabled: Boolean = true,
    val drawingColorHex: Long = 0xFFF4F4F6L,
    // Immersive full-screen & theme customization
    val fullScreenImmersive: Boolean = true,
    val isDarkMode: Boolean = true,
    val themePresetId: String = "MONOCHROME",
    val accentColorHex: Long = 0xFFF4F4F6L,
    val chartBgColorHex: Long = 0xFF0A0A0CL,
    val chartSurfaceColorHex: Long = 0xFF131317L,
    val gridColorHex: Long = 0xFF1D1D24L,
    // Subpane height ratio (0.14..0.62)
    val subpaneHeightFraction: Float = 0.28f,
    val chartType: ChartType = ChartType.CANDLES,
    // Provider visibility & favorites
    val hiddenProviderIds: Set<String> = emptySet(),
    val favoriteDrawingTools: Set<String> = DEFAULT_FAVORITE_DRAWING_TOOLS,
    val favoriteIndicatorIds: Set<String> = DEFAULT_FAVORITE_INDICATORS,
    // Indicator legend visibility & subpane order persistence
    val hiddenIndicatorIds: Set<String> = emptySet(),
    val subpaneOrder: List<String> = emptyList(),
    val favoriteTimeframes: Set<String> = DEFAULT_FAVORITE_TIMEFRAMES,
    // Module 2 (UI Overhaul): Watermark & Y-axis scale preferences
    val showWatermark: Boolean = true,
    val priceScaleMode: String = "LINEAR",
    val invertPriceAxis: Boolean = false,
    // Module 3 (UI Overhaul): Global Drawing visibility & lock
    val hideAllDrawings: Boolean = false,
    val lockAllDrawings: Boolean = false,
    // Module 1 (Drawing Utility & Speed): Direct drag, default width, 45-deg snap, floating rail
    val directDrawMode: Boolean = false,
    val drawingStrokeWidth: Float = 2.5f,
    val drawingAngleSnap: Boolean = false,
    val showFloatingDrawingRail: Boolean = true,
    // Module 3: Last 6 used drawing tools
    val recentDrawingTools: List<String> = emptyList(),
    // Module 4: Smart magnet mode & custom templates
    val magnetMode: String = "STRONG",
    val customDrawingTemplatesJson: String = "[]",
    val customIndicatorTemplatesJson: String = "[]",
    // Module 6: Configurable chart box / ATR sizing for Renko, Kagi, Line Break, P&F, Range Bars
    val chartBoxSizingMode: String = "ATR",
    val chartBoxAtrLength: Int = 14,
    val chartBoxFixedSize: Double = 0.0,
    val chartBoxReversalAmount: Int = 3,
    val chartLineBreakCount: Int = 3,
    // Module 8: Multi-Chart split mode & cross-panel drawing synchronization by symbol
    val multiChartEnabled: Boolean = false,
    val syncDrawingsBySymbol: Boolean = true,
    val secondaryProviderId: String = ExchangeId.BITGET_FUTURES.id,
    val secondarySymbol: String = "ETHUSDT",
    val secondaryTimeframe: Timeframe = Timeframe.H1,
    val activeWatchlistGroupId: String = "list_crypto",
    // Custom Palette, Typography, Icon Pack & Configurable Autosave
    val textColorHex: Long = 0L,
    val fontFamilyId: String = "DEFAULT",
    val iconPackId: String = "MATERIAL_EXPRESSIVE",
    val autoSaveIntervalMinutes: Int = 15,
    val lastAutoSavedAtMs: Long = 0L,
    val floatingRailHorizontal: Boolean = false,
    val floatingRailOffsetX: Int = 0,
    val floatingRailOffsetY: Int = 0,
    val posProfitColorHex: Long = 0L,
    val posLossColorHex: Long = 0L,
    val posEntryColorHex: Long = 0L,
    // Custom timeframes & Watchlist fullscreen view settings
    val customTimeframes: List<String> = emptyList(),
    val activeCustomTimeframeCode: String? = null,
    val watchlistShowDescriptions: Boolean = true,
    val watchlistShowLogos: Boolean = true,
    val watchlistShowFlags: Boolean = true,
    val watchlistCompactChange: Boolean = true,
    val watchlistCollapsedSections: Set<String> = emptySet(),
    val appFontScale: Float = 1.0f,
    val chartFontScale: Float = 1.0f,
    val savedCustomPalettesJson: String = "[]"
) {
    val effectiveTimeframeSpec: TimeframeSpec
        get() = resolveTimeframeSpec(activeCustomTimeframeCode ?: activeTimeframe.code)

    val resolvedMagnetMode: MagnetMode
        get() = if (!crosshairMagnet) MagnetMode.OFF else MagnetMode.fromCode(magnetMode)

    val activeExchange: ExchangeId
        get() = ExchangeId.fromId(activeProviderId)

    val chartBoxConfig: ChartBoxConfig
        get() = ChartBoxConfig(
            sizingMode = BoxSizingMode.fromCode(chartBoxSizingMode),
            atrLength = chartBoxAtrLength.coerceIn(2, 200),
            fixedBoxSize = chartBoxFixedSize.coerceAtLeast(0.0),
            reversalAmount = chartBoxReversalAmount.coerceIn(1, 10),
            lineBreakCount = chartLineBreakCount.coerceIn(1, 10)
        )
}

data class CloudSyncLocalState(
    val prefsUpdatedAtMs: Long = 0L,
    val autoSyncEnabled: Boolean = true,
    val lastSyncedAtMs: Long = 0L,
    val explicitSignOut: Boolean = false
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val EXCHANGE = stringPreferencesKey("active_exchange")
        val SYMBOL = stringPreferencesKey("active_symbol")
        val TIMEFRAME = stringPreferencesKey("active_timeframe")
        val PREFER_REST_POLLING = booleanPreferencesKey("prefer_rest_polling")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SHOW_VOLUME = booleanPreferencesKey("show_volume")
        val SHOW_COUNTDOWN = booleanPreferencesKey("show_countdown")
        val SHOW_LEGEND_HUD = booleanPreferencesKey("show_legend_hud")
        val CROSSHAIR_MAGNET = booleanPreferencesKey("crosshair_magnet")
        val BULL_COLOR = longPreferencesKey("bull_candle_color")
        val BEAR_COLOR = longPreferencesKey("bear_candle_color")
        val HISTORY_TARGET_BARS = intPreferencesKey("history_target_bars")
        val ALERT_SOUND = booleanPreferencesKey("alert_sound")
        val ALERT_VIBRATE = booleanPreferencesKey("alert_vibrate")
        val BACKGROUND_ALERTS_ENABLED = booleanPreferencesKey("background_alerts_enabled")
        val DRAWING_COLOR = longPreferencesKey("drawing_color")

        val FULL_SCREEN_IMMERSIVE = booleanPreferencesKey("full_screen_immersive")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val CHART_BG_COLOR = longPreferencesKey("chart_bg_color")
        val CHART_SURFACE_COLOR = longPreferencesKey("chart_surface_color")
        val GRID_COLOR = longPreferencesKey("grid_color")
        val SUBPANE_HEIGHT_FRACTION = floatPreferencesKey("subpane_height_fraction")
        val CHART_TYPE = stringPreferencesKey("chart_type")
        val HIDDEN_PROVIDER_IDS = stringSetPreferencesKey("hidden_provider_ids")
        val FAVORITE_DRAWING_TOOLS = stringSetPreferencesKey("favorite_drawing_tools")
        val FAVORITE_INDICATOR_IDS = stringSetPreferencesKey("favorite_indicator_ids")
        val HIDDEN_INDICATOR_IDS = stringSetPreferencesKey("hidden_indicator_ids")
        val SUBPANE_ORDER = stringPreferencesKey("subpane_order")
        val FAVORITE_TIMEFRAMES = stringSetPreferencesKey("favorite_timeframes")
        val SHOW_WATERMARK = booleanPreferencesKey("show_watermark")
        val PRICE_SCALE_MODE = stringPreferencesKey("price_scale_mode")
        val INVERT_PRICE_AXIS = booleanPreferencesKey("invert_price_axis")
        val HIDE_ALL_DRAWINGS = booleanPreferencesKey("hide_all_drawings")
        val LOCK_ALL_DRAWINGS = booleanPreferencesKey("lock_all_drawings")
        val DIRECT_DRAW_MODE = booleanPreferencesKey("direct_draw_mode")
        val DRAWING_STROKE_WIDTH = floatPreferencesKey("drawing_stroke_width")
        val DRAWING_ANGLE_SNAP = booleanPreferencesKey("drawing_angle_snap")
        val SHOW_FLOATING_DRAWING_RAIL = booleanPreferencesKey("show_floating_drawing_rail")
        val RECENT_DRAWING_TOOLS = stringPreferencesKey("recent_drawing_tools")
        val MAGNET_MODE = stringPreferencesKey("magnet_mode")
        val CUSTOM_DRAWING_TEMPLATES = stringPreferencesKey("custom_drawing_templates")
        val CUSTOM_INDICATOR_TEMPLATES = stringPreferencesKey("custom_indicator_templates")
        val CHART_BOX_SIZING_MODE = stringPreferencesKey("chart_box_sizing_mode")
        val CHART_BOX_ATR_LENGTH = intPreferencesKey("chart_box_atr_length")
        val CHART_BOX_FIXED_SIZE = doublePreferencesKey("chart_box_fixed_size")
        val CHART_BOX_REVERSAL_AMOUNT = intPreferencesKey("chart_box_reversal_amount")
        val CHART_LINE_BREAK_COUNT = intPreferencesKey("chart_line_break_count")
        val MULTI_CHART_ENABLED = booleanPreferencesKey("multi_chart_enabled")
        val SYNC_DRAWINGS_BY_SYMBOL = booleanPreferencesKey("sync_drawings_by_symbol")
        val SECONDARY_PROVIDER_ID = stringPreferencesKey("secondary_provider_id")
        val SECONDARY_SYMBOL = stringPreferencesKey("secondary_symbol")
        val SECONDARY_TIMEFRAME = stringPreferencesKey("secondary_timeframe")
        val ACTIVE_WATCHLIST_GROUP_ID = stringPreferencesKey("active_watchlist_group_id")
        val TEXT_COLOR = longPreferencesKey("text_color")
        val FONT_FAMILY_ID = stringPreferencesKey("font_family_id")
        val ICON_PACK_ID = stringPreferencesKey("icon_pack_id")
        val AUTO_SAVE_INTERVAL_MINUTES = intPreferencesKey("auto_save_interval_minutes")
        val LAST_AUTO_SAVED_AT_MS = longPreferencesKey("last_auto_saved_at_ms")
        val FLOATING_RAIL_HORIZONTAL = booleanPreferencesKey("floating_rail_horizontal")
        val FLOATING_RAIL_OFFSET_X = intPreferencesKey("floating_rail_offset_x")
        val FLOATING_RAIL_OFFSET_Y = intPreferencesKey("floating_rail_offset_y")
        val POS_PROFIT_COLOR = longPreferencesKey("pos_profit_color")
        val POS_LOSS_COLOR = longPreferencesKey("pos_loss_color")
        val POS_ENTRY_COLOR = longPreferencesKey("pos_entry_color")
        val CUSTOM_TIMEFRAMES = stringPreferencesKey("custom_timeframes")
        val ACTIVE_CUSTOM_TIMEFRAME = stringPreferencesKey("active_custom_timeframe")
        val WATCHLIST_SHOW_DESCRIPTIONS = booleanPreferencesKey("watchlist_show_descriptions")
        val WATCHLIST_SHOW_LOGOS = booleanPreferencesKey("watchlist_show_logos")
        val WATCHLIST_SHOW_FLAGS = booleanPreferencesKey("watchlist_show_flags")
        val WATCHLIST_COMPACT_CHANGE = booleanPreferencesKey("watchlist_compact_change")
        val WATCHLIST_COLLAPSED_SECTIONS = stringSetPreferencesKey("watchlist_collapsed_sections")
        val APP_FONT_SCALE = floatPreferencesKey("app_font_scale")
        val CHART_FONT_SCALE = floatPreferencesKey("chart_font_scale")
        val SAVED_CUSTOM_PALETTES = stringPreferencesKey("saved_custom_palettes")
        // Local-only cloud sync bookkeeping (never included in Firestore preferences doc)
        val CLOUD_PREFS_UPDATED_AT_MS = longPreferencesKey("cloud_prefs_updated_at_ms")
        val CLOUD_AUTO_SYNC_ENABLED = booleanPreferencesKey("cloud_auto_sync_enabled")
        val CLOUD_LAST_SYNCED_AT_MS = longPreferencesKey("cloud_last_synced_at_ms")
        val CLOUD_EXPLICIT_SIGN_OUT = booleanPreferencesKey("cloud_explicit_sign_out")
    }

    val cloudSyncLocalFlow: Flow<CloudSyncLocalState> = context.dataStore.data.map { p ->
        CloudSyncLocalState(
            prefsUpdatedAtMs = p[Keys.CLOUD_PREFS_UPDATED_AT_MS] ?: 0L,
            autoSyncEnabled = p[Keys.CLOUD_AUTO_SYNC_ENABLED] ?: true,
            lastSyncedAtMs = p[Keys.CLOUD_LAST_SYNCED_AT_MS] ?: 0L,
            explicitSignOut = p[Keys.CLOUD_EXPLICIT_SIGN_OUT] ?: false
        )
    }

    private suspend inline fun editSynced(
        crossinline block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ) {
        context.dataStore.edit { prefs ->
            block(prefs)
            prefs[Keys.CLOUD_PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    val prefsFlow: Flow<AppPrefs> = context.dataStore.data.map { p ->
        val isDark = p[Keys.IS_DARK_MODE] ?: true
        val rawProvider = p[Keys.EXCHANGE] ?: ExchangeId.BITGET_FUTURES.id
        val normalizedProvider = when (rawProvider) {
            "BITGET_SPOT" -> ExchangeId.BITGET_FUTURES.id
            "BINANCE_FUTURES" -> ExchangeId.BINANCE_SPOT.id
            else -> rawProvider
        }
        val legacyMagnet = p[Keys.CROSSHAIR_MAGNET] ?: true
        val rawMagnetMode = p[Keys.MAGNET_MODE] ?: if (legacyMagnet) "STRONG" else "OFF"
        val resolvedMode = if (!legacyMagnet) MagnetMode.OFF else MagnetMode.fromCode(rawMagnetMode)
        AppPrefs(
            language = AppLanguage.fromCode(p[Keys.LANGUAGE] ?: AppLanguage.ES.code),
            activeProviderId = normalizedProvider,
            activeSymbol = p[Keys.SYMBOL] ?: "BTCUSDT",
            activeTimeframe = Timeframe.fromCode(p[Keys.TIMEFRAME] ?: Timeframe.M5.code),
            preferRestPolling = p[Keys.PREFER_REST_POLLING] ?: false,
            webhookUrl = p[Keys.WEBHOOK_URL] ?: "",
            showGrid = p[Keys.SHOW_GRID] ?: true,
            showVolume = p[Keys.SHOW_VOLUME] ?: true,
            showCountdown = p[Keys.SHOW_COUNTDOWN] ?: true,
            showLegendHud = p[Keys.SHOW_LEGEND_HUD] ?: true,
            crosshairMagnet = resolvedMode.isEnabled,
            bullCandleColorHex = p[Keys.BULL_COLOR] ?: 0xFFF4F4F6L,
            bearCandleColorHex = p[Keys.BEAR_COLOR] ?: 0xFF7D818EL,
            historyTargetBars = (p[Keys.HISTORY_TARGET_BARS] ?: 5000).coerceIn(1000, 25000),
            alertSoundEnabled = p[Keys.ALERT_SOUND] ?: true,
            alertVibrateEnabled = p[Keys.ALERT_VIBRATE] ?: true,
            backgroundAlertsEnabled = p[Keys.BACKGROUND_ALERTS_ENABLED] ?: true,
            drawingColorHex = p[Keys.DRAWING_COLOR] ?: 0xFFF4F4F6L,
            fullScreenImmersive = p[Keys.FULL_SCREEN_IMMERSIVE] ?: true,
            isDarkMode = isDark,
            themePresetId = p[Keys.THEME_PRESET_ID] ?: "MONOCHROME",
            accentColorHex = p[Keys.ACCENT_COLOR] ?: if (isDark) 0xFFF4F4F6L else 0xFF18181BL,
            chartBgColorHex = p[Keys.CHART_BG_COLOR] ?: if (isDark) 0xFF0A0A0CL else 0xFFF4F4F6L,
            chartSurfaceColorHex = p[Keys.CHART_SURFACE_COLOR] ?: if (isDark) 0xFF131317L else 0xFFFFFFFFL,
            gridColorHex = p[Keys.GRID_COLOR] ?: if (isDark) 0xFF1D1D24L else 0xFFE2E4ECL,
            subpaneHeightFraction = (p[Keys.SUBPANE_HEIGHT_FRACTION] ?: 0.28f).coerceIn(0.14f, 0.68f),
            chartType = ChartType.fromCode(p[Keys.CHART_TYPE] ?: ChartType.CANDLES.code),
            hiddenProviderIds = p[Keys.HIDDEN_PROVIDER_IDS] ?: emptySet(),
            favoriteDrawingTools = p[Keys.FAVORITE_DRAWING_TOOLS] ?: DEFAULT_FAVORITE_DRAWING_TOOLS,
            favoriteIndicatorIds = p[Keys.FAVORITE_INDICATOR_IDS] ?: DEFAULT_FAVORITE_INDICATORS,
            hiddenIndicatorIds = p[Keys.HIDDEN_INDICATOR_IDS] ?: emptySet(),
            subpaneOrder = p[Keys.SUBPANE_ORDER]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            favoriteTimeframes = (p[Keys.FAVORITE_TIMEFRAMES] ?: DEFAULT_FAVORITE_TIMEFRAMES)
                .ifEmpty { setOf(Timeframe.M5.code) },
            showWatermark = p[Keys.SHOW_WATERMARK] ?: true,
            priceScaleMode = p[Keys.PRICE_SCALE_MODE] ?: "LINEAR",
            invertPriceAxis = p[Keys.INVERT_PRICE_AXIS] ?: false,
            hideAllDrawings = p[Keys.HIDE_ALL_DRAWINGS] ?: false,
            lockAllDrawings = p[Keys.LOCK_ALL_DRAWINGS] ?: false,
            directDrawMode = p[Keys.DIRECT_DRAW_MODE] ?: false,
            drawingStrokeWidth = (p[Keys.DRAWING_STROKE_WIDTH] ?: 2.5f).coerceIn(1f, 8f),
            drawingAngleSnap = p[Keys.DRAWING_ANGLE_SNAP] ?: false,
            showFloatingDrawingRail = p[Keys.SHOW_FLOATING_DRAWING_RAIL] ?: true,
            recentDrawingTools = p[Keys.RECENT_DRAWING_TOOLS]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.take(6)
                ?: emptyList(),
            magnetMode = resolvedMode.code,
            customDrawingTemplatesJson = p[Keys.CUSTOM_DRAWING_TEMPLATES] ?: "[]",
            customIndicatorTemplatesJson = p[Keys.CUSTOM_INDICATOR_TEMPLATES] ?: "[]",
            chartBoxSizingMode = BoxSizingMode.fromCode(p[Keys.CHART_BOX_SIZING_MODE] ?: "ATR").code,
            chartBoxAtrLength = (p[Keys.CHART_BOX_ATR_LENGTH] ?: 14).coerceIn(2, 200),
            chartBoxFixedSize = (p[Keys.CHART_BOX_FIXED_SIZE] ?: 0.0).coerceAtLeast(0.0),
            chartBoxReversalAmount = (p[Keys.CHART_BOX_REVERSAL_AMOUNT] ?: 3).coerceIn(1, 10),
            chartLineBreakCount = (p[Keys.CHART_LINE_BREAK_COUNT] ?: 3).coerceIn(1, 10),
            multiChartEnabled = p[Keys.MULTI_CHART_ENABLED] ?: false,
            syncDrawingsBySymbol = p[Keys.SYNC_DRAWINGS_BY_SYMBOL] ?: true,
            secondaryProviderId = p[Keys.SECONDARY_PROVIDER_ID] ?: normalizedProvider,
            secondarySymbol = p[Keys.SECONDARY_SYMBOL] ?: "ETHUSDT",
            secondaryTimeframe = Timeframe.fromCode(p[Keys.SECONDARY_TIMEFRAME] ?: Timeframe.H1.code),
            activeWatchlistGroupId = p[Keys.ACTIVE_WATCHLIST_GROUP_ID] ?: "list_crypto",
            textColorHex = p[Keys.TEXT_COLOR] ?: 0L,
            fontFamilyId = p[Keys.FONT_FAMILY_ID] ?: "DEFAULT",
            iconPackId = p[Keys.ICON_PACK_ID] ?: "MATERIAL_EXPRESSIVE",
            autoSaveIntervalMinutes = (p[Keys.AUTO_SAVE_INTERVAL_MINUTES] ?: 15).let {
                if (it in listOf(0, 1, 5, 15, 30)) it else 15
            },
            lastAutoSavedAtMs = p[Keys.LAST_AUTO_SAVED_AT_MS] ?: 0L,
            floatingRailHorizontal = p[Keys.FLOATING_RAIL_HORIZONTAL] ?: false,
            floatingRailOffsetX = p[Keys.FLOATING_RAIL_OFFSET_X] ?: 0,
            floatingRailOffsetY = p[Keys.FLOATING_RAIL_OFFSET_Y] ?: 0,
            posProfitColorHex = p[Keys.POS_PROFIT_COLOR] ?: 0L,
            posLossColorHex = p[Keys.POS_LOSS_COLOR] ?: 0L,
            posEntryColorHex = p[Keys.POS_ENTRY_COLOR] ?: 0L,
            customTimeframes = p[Keys.CUSTOM_TIMEFRAMES]
                ?.split("|")
                ?.mapNotNull { parseCustomTimeframe(it)?.code }
                ?.distinct()
                ?: emptyList(),
            activeCustomTimeframeCode = p[Keys.ACTIVE_CUSTOM_TIMEFRAME]
                ?.takeIf { it.isNotBlank() }
                ?.let { parseCustomTimeframe(it)?.takeIf { spec -> spec.isCustom }?.code },
            watchlistShowDescriptions = p[Keys.WATCHLIST_SHOW_DESCRIPTIONS] ?: true,
            watchlistShowLogos = p[Keys.WATCHLIST_SHOW_LOGOS] ?: true,
            watchlistShowFlags = p[Keys.WATCHLIST_SHOW_FLAGS] ?: true,
            watchlistCompactChange = p[Keys.WATCHLIST_COMPACT_CHANGE] ?: true,
            watchlistCollapsedSections = p[Keys.WATCHLIST_COLLAPSED_SECTIONS] ?: emptySet(),
            appFontScale = (p[Keys.APP_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.45f),
            chartFontScale = (p[Keys.CHART_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.55f),
            savedCustomPalettesJson = p[Keys.SAVED_CUSTOM_PALETTES] ?: "[]"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        editSynced { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setActiveMarket(providerId: String, symbol: String) {
        context.dataStore.edit {
            it[Keys.EXCHANGE] = providerId
            it[Keys.SYMBOL] = symbol
        }
    }

    suspend fun setTimeframe(timeframe: Timeframe) {
        context.dataStore.edit {
            it[Keys.TIMEFRAME] = timeframe.code
            it.remove(Keys.ACTIVE_CUSTOM_TIMEFRAME)
        }
    }

    suspend fun setTimeframeCode(rawCode: String) {
        val spec = resolveTimeframeSpec(rawCode)
        val builtIn = Timeframe.findByCodeOrNull(spec.code)
        context.dataStore.edit {
            if (builtIn != null && !spec.isCustom) {
                it[Keys.TIMEFRAME] = builtIn.code
                it.remove(Keys.ACTIVE_CUSTOM_TIMEFRAME)
            } else {
                val baseTf = com.example.data.network.MarketDataRepository.resolveBaseTimeframeFor(spec.minutes)
                it[Keys.TIMEFRAME] = baseTf.code
                it[Keys.ACTIVE_CUSTOM_TIMEFRAME] = spec.code
            }
        }
    }

    suspend fun addCustomTimeframe(rawCode: String): TimeframeSpec? {
        val spec = parseCustomTimeframe(rawCode) ?: return null
        if (spec.isCustom) {
            editSynced { prefs ->
                val current = prefs[Keys.CUSTOM_TIMEFRAMES]
                    ?.split("|")
                    ?.mapNotNull { parseCustomTimeframe(it)?.takeIf { s -> s.isCustom }?.code }
                    ?.toMutableSet()
                    ?: linkedSetOf()
                current.add(spec.code)
                prefs[Keys.CUSTOM_TIMEFRAMES] = current.joinToString("|")
            }
        }
        return spec
    }

    suspend fun removeCustomTimeframe(code: String) {
        val clean = code.trim()
        editSynced { prefs ->
            val current = prefs[Keys.CUSTOM_TIMEFRAMES]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            prefs[Keys.CUSTOM_TIMEFRAMES] = current.joinToString("|")
            if (prefs[Keys.ACTIVE_CUSTOM_TIMEFRAME]?.equals(clean, ignoreCase = true) == true) {
                prefs.remove(Keys.ACTIVE_CUSTOM_TIMEFRAME)
            }
            val favs = (prefs[Keys.FAVORITE_TIMEFRAMES] ?: DEFAULT_FAVORITE_TIMEFRAMES)
                .filterNot { it.equals(clean, ignoreCase = true) }
                .toSet()
            if (favs.isNotEmpty()) {
                prefs[Keys.FAVORITE_TIMEFRAMES] = favs
            }
        }
    }

    suspend fun setWatchlistShowDescriptions(show: Boolean) {
        editSynced { it[Keys.WATCHLIST_SHOW_DESCRIPTIONS] = show }
    }

    suspend fun setWatchlistShowLogos(show: Boolean) {
        editSynced { it[Keys.WATCHLIST_SHOW_LOGOS] = show }
    }

    suspend fun setWatchlistShowFlags(show: Boolean) {
        editSynced { it[Keys.WATCHLIST_SHOW_FLAGS] = show }
    }

    suspend fun setWatchlistCompactChange(compact: Boolean) {
        editSynced { it[Keys.WATCHLIST_COMPACT_CHANGE] = compact }
    }

    suspend fun toggleWatchlistSectionCollapsed(sectionKey: String) {
        editSynced { prefs ->
            val current = (prefs[Keys.WATCHLIST_COLLAPSED_SECTIONS] ?: emptySet()).toMutableSet()
            if (!current.add(sectionKey)) current.remove(sectionKey)
            prefs[Keys.WATCHLIST_COLLAPSED_SECTIONS] = current
        }
    }

    suspend fun setPreferRestPolling(prefer: Boolean) {
        editSynced { it[Keys.PREFER_REST_POLLING] = prefer }
    }

    suspend fun setWebhookUrl(url: String) {
        editSynced { it[Keys.WEBHOOK_URL] = url.trim() }
    }

    suspend fun setShowGrid(show: Boolean) {
        editSynced { it[Keys.SHOW_GRID] = show }
    }

    suspend fun setShowVolume(show: Boolean) {
        editSynced { it[Keys.SHOW_VOLUME] = show }
    }

    suspend fun setShowCountdown(show: Boolean) {
        editSynced { it[Keys.SHOW_COUNTDOWN] = show }
    }

    suspend fun setShowLegendHud(show: Boolean) {
        editSynced { it[Keys.SHOW_LEGEND_HUD] = show }
    }

    suspend fun setCrosshairMagnet(magnet: Boolean) {
        editSynced {
            it[Keys.CROSSHAIR_MAGNET] = magnet
            if (!magnet) {
                it[Keys.MAGNET_MODE] = MagnetMode.OFF.code
            } else if (it[Keys.MAGNET_MODE].isNullOrBlank() || it[Keys.MAGNET_MODE] == MagnetMode.OFF.code) {
                it[Keys.MAGNET_MODE] = MagnetMode.STRONG.code
            }
        }
    }

    suspend fun setMagnetMode(mode: MagnetMode) {
        editSynced {
            it[Keys.MAGNET_MODE] = mode.code
            it[Keys.CROSSHAIR_MAGNET] = mode.isEnabled
        }
    }

    suspend fun setCustomDrawingTemplatesJson(json: String) {
        editSynced { it[Keys.CUSTOM_DRAWING_TEMPLATES] = json.ifBlank { "[]" } }
    }

    suspend fun setCustomIndicatorTemplatesJson(json: String) {
        editSynced { it[Keys.CUSTOM_INDICATOR_TEMPLATES] = json.ifBlank { "[]" } }
    }

    suspend fun setSavedCustomPalettesJson(json: String) {
        editSynced { it[Keys.SAVED_CUSTOM_PALETTES] = json.ifBlank { "[]" } }
    }

    suspend fun setShowWatermark(show: Boolean) {
        editSynced { it[Keys.SHOW_WATERMARK] = show }
    }

    suspend fun setPriceScaleMode(mode: String) {
        editSynced { it[Keys.PRICE_SCALE_MODE] = mode }
    }

    suspend fun setInvertPriceAxis(inverted: Boolean) {
        editSynced { it[Keys.INVERT_PRICE_AXIS] = inverted }
    }

    suspend fun setHideAllDrawings(hidden: Boolean) {
        editSynced { it[Keys.HIDE_ALL_DRAWINGS] = hidden }
    }

    suspend fun setLockAllDrawings(locked: Boolean) {
        editSynced { it[Keys.LOCK_ALL_DRAWINGS] = locked }
    }

    suspend fun setDirectDrawMode(enabled: Boolean) {
        editSynced { it[Keys.DIRECT_DRAW_MODE] = enabled }
    }

    suspend fun setDrawingStrokeWidth(width: Float) {
        editSynced { it[Keys.DRAWING_STROKE_WIDTH] = width.coerceIn(1f, 8f) }
    }

    suspend fun setDrawingAngleSnap(enabled: Boolean) {
        editSynced { it[Keys.DRAWING_ANGLE_SNAP] = enabled }
    }

    suspend fun setShowFloatingDrawingRail(show: Boolean) {
        editSynced { it[Keys.SHOW_FLOATING_DRAWING_RAIL] = show }
    }

    suspend fun setFloatingRailHorizontal(horizontal: Boolean) {
        editSynced { it[Keys.FLOATING_RAIL_HORIZONTAL] = horizontal }
    }

    suspend fun setFloatingRailOffset(offsetX: Int, offsetY: Int) {
        editSynced {
            it[Keys.FLOATING_RAIL_OFFSET_X] = offsetX
            it[Keys.FLOATING_RAIL_OFFSET_Y] = offsetY
        }
    }

    suspend fun recordRecentDrawingTool(toolName: String) {
        val clean = toolName.trim()
        if (clean.isEmpty() || clean == "NONE") return
        editSynced { prefs ->
            val current = prefs[Keys.RECENT_DRAWING_TOOLS]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val updated = (listOf(clean) + current.filter { it != clean }).take(6)
            prefs[Keys.RECENT_DRAWING_TOOLS] = updated.joinToString("|")
        }
    }

    suspend fun setCandleColors(bullHex: Long, bearHex: Long) {
        editSynced {
            it[Keys.BULL_COLOR] = bullHex
            it[Keys.BEAR_COLOR] = bearHex
        }
    }

    suspend fun setBullCandleColor(bullHex: Long) {
        editSynced { it[Keys.BULL_COLOR] = bullHex }
    }

    suspend fun setBearCandleColor(bearHex: Long) {
        editSynced { it[Keys.BEAR_COLOR] = bearHex }
    }

    suspend fun setHiddenIndicatorIds(ids: Set<String>) {
        editSynced { it[Keys.HIDDEN_INDICATOR_IDS] = ids }
    }

    suspend fun setSubpaneOrder(order: List<String>) {
        editSynced { it[Keys.SUBPANE_ORDER] = order.joinToString("|") }
    }

    suspend fun saveSessionState(
        hiddenIndicatorIds: Set<String>,
        subpaneOrder: List<String>,
        subpaneHeightFraction: Float,
        currentPrefs: AppPrefs
    ) {
        context.dataStore.edit {
            it[Keys.EXCHANGE] = currentPrefs.activeProviderId
            it[Keys.SYMBOL] = currentPrefs.activeSymbol
            it[Keys.TIMEFRAME] = currentPrefs.activeTimeframe.code
            it[Keys.CHART_TYPE] = currentPrefs.chartType.code
            it[Keys.SHOW_GRID] = currentPrefs.showGrid
            it[Keys.SHOW_VOLUME] = currentPrefs.showVolume
            it[Keys.SHOW_COUNTDOWN] = currentPrefs.showCountdown
            it[Keys.SHOW_LEGEND_HUD] = currentPrefs.showLegendHud
            it[Keys.CROSSHAIR_MAGNET] = currentPrefs.crosshairMagnet
            it[Keys.BULL_COLOR] = currentPrefs.bullCandleColorHex
            it[Keys.BEAR_COLOR] = currentPrefs.bearCandleColorHex
            it[Keys.DRAWING_COLOR] = currentPrefs.drawingColorHex
            it[Keys.IS_DARK_MODE] = currentPrefs.isDarkMode
            it[Keys.THEME_PRESET_ID] = currentPrefs.themePresetId
            it[Keys.ACCENT_COLOR] = currentPrefs.accentColorHex
            it[Keys.CHART_BG_COLOR] = currentPrefs.chartBgColorHex
            it[Keys.CHART_SURFACE_COLOR] = currentPrefs.chartSurfaceColorHex
            it[Keys.GRID_COLOR] = currentPrefs.gridColorHex
            it[Keys.SUBPANE_HEIGHT_FRACTION] = subpaneHeightFraction.coerceIn(0.14f, 0.68f)
            it[Keys.HIDDEN_INDICATOR_IDS] = hiddenIndicatorIds
            it[Keys.SUBPANE_ORDER] = subpaneOrder.joinToString("|")
            if (currentPrefs.favoriteTimeframes.isNotEmpty()) {
                it[Keys.FAVORITE_TIMEFRAMES] = currentPrefs.favoriteTimeframes
            }
            it[Keys.SHOW_WATERMARK] = currentPrefs.showWatermark
            it[Keys.PRICE_SCALE_MODE] = currentPrefs.priceScaleMode
            it[Keys.INVERT_PRICE_AXIS] = currentPrefs.invertPriceAxis
            it[Keys.HIDE_ALL_DRAWINGS] = currentPrefs.hideAllDrawings
            it[Keys.LOCK_ALL_DRAWINGS] = currentPrefs.lockAllDrawings
            it[Keys.DIRECT_DRAW_MODE] = currentPrefs.directDrawMode
            it[Keys.DRAWING_STROKE_WIDTH] = currentPrefs.drawingStrokeWidth.coerceIn(1f, 8f)
            it[Keys.DRAWING_ANGLE_SNAP] = currentPrefs.drawingAngleSnap
            it[Keys.SHOW_FLOATING_DRAWING_RAIL] = currentPrefs.showFloatingDrawingRail
            it[Keys.RECENT_DRAWING_TOOLS] = currentPrefs.recentDrawingTools.take(6).joinToString("|")
            it[Keys.MAGNET_MODE] = currentPrefs.resolvedMagnetMode.code
            it[Keys.CUSTOM_DRAWING_TEMPLATES] = currentPrefs.customDrawingTemplatesJson
            it[Keys.CUSTOM_INDICATOR_TEMPLATES] = currentPrefs.customIndicatorTemplatesJson
            it[Keys.CHART_BOX_SIZING_MODE] = currentPrefs.chartBoxSizingMode
            it[Keys.CHART_BOX_ATR_LENGTH] = currentPrefs.chartBoxAtrLength.coerceIn(2, 200)
            it[Keys.CHART_BOX_FIXED_SIZE] = currentPrefs.chartBoxFixedSize.coerceAtLeast(0.0)
            it[Keys.CHART_BOX_REVERSAL_AMOUNT] = currentPrefs.chartBoxReversalAmount.coerceIn(1, 10)
            it[Keys.CHART_LINE_BREAK_COUNT] = currentPrefs.chartLineBreakCount.coerceIn(1, 10)
            it[Keys.MULTI_CHART_ENABLED] = currentPrefs.multiChartEnabled
            it[Keys.SYNC_DRAWINGS_BY_SYMBOL] = currentPrefs.syncDrawingsBySymbol
            it[Keys.SECONDARY_PROVIDER_ID] = currentPrefs.secondaryProviderId
            it[Keys.SECONDARY_SYMBOL] = currentPrefs.secondarySymbol
            it[Keys.SECONDARY_TIMEFRAME] = currentPrefs.secondaryTimeframe.code
            it[Keys.ACTIVE_WATCHLIST_GROUP_ID] = currentPrefs.activeWatchlistGroupId
            it[Keys.TEXT_COLOR] = currentPrefs.textColorHex
            it[Keys.FONT_FAMILY_ID] = currentPrefs.fontFamilyId
            it[Keys.ICON_PACK_ID] = currentPrefs.iconPackId
            it[Keys.AUTO_SAVE_INTERVAL_MINUTES] = currentPrefs.autoSaveIntervalMinutes
            if (currentPrefs.lastAutoSavedAtMs > 0L) {
                it[Keys.LAST_AUTO_SAVED_AT_MS] = currentPrefs.lastAutoSavedAtMs
            }
            it[Keys.FLOATING_RAIL_HORIZONTAL] = currentPrefs.floatingRailHorizontal
            it[Keys.FLOATING_RAIL_OFFSET_X] = currentPrefs.floatingRailOffsetX
            it[Keys.FLOATING_RAIL_OFFSET_Y] = currentPrefs.floatingRailOffsetY
            it[Keys.POS_PROFIT_COLOR] = currentPrefs.posProfitColorHex
            it[Keys.POS_LOSS_COLOR] = currentPrefs.posLossColorHex
            it[Keys.POS_ENTRY_COLOR] = currentPrefs.posEntryColorHex
            it[Keys.BACKGROUND_ALERTS_ENABLED] = currentPrefs.backgroundAlertsEnabled
            it[Keys.CUSTOM_TIMEFRAMES] = currentPrefs.customTimeframes.joinToString("|")
            if (currentPrefs.activeCustomTimeframeCode.isNullOrBlank()) {
                it.remove(Keys.ACTIVE_CUSTOM_TIMEFRAME)
            } else {
                it[Keys.ACTIVE_CUSTOM_TIMEFRAME] = currentPrefs.activeCustomTimeframeCode
            }
            it[Keys.WATCHLIST_SHOW_DESCRIPTIONS] = currentPrefs.watchlistShowDescriptions
            it[Keys.WATCHLIST_SHOW_LOGOS] = currentPrefs.watchlistShowLogos
            it[Keys.WATCHLIST_SHOW_FLAGS] = currentPrefs.watchlistShowFlags
            it[Keys.WATCHLIST_COMPACT_CHANGE] = currentPrefs.watchlistCompactChange
            it[Keys.WATCHLIST_COLLAPSED_SECTIONS] = currentPrefs.watchlistCollapsedSections
            it[Keys.APP_FONT_SCALE] = currentPrefs.appFontScale.coerceIn(0.85f, 1.45f)
            it[Keys.CHART_FONT_SCALE] = currentPrefs.chartFontScale.coerceIn(0.85f, 1.55f)
        }
    }

    suspend fun setHistoryTargetBars(bars: Int) {
        editSynced { it[Keys.HISTORY_TARGET_BARS] = bars.coerceIn(1000, 25000) }
    }

    suspend fun setAlertSoundEnabled(enabled: Boolean) {
        editSynced { it[Keys.ALERT_SOUND] = enabled }
    }

    suspend fun setAlertVibrateEnabled(enabled: Boolean) {
        editSynced { it[Keys.ALERT_VIBRATE] = enabled }
    }

    suspend fun setBackgroundAlertsEnabled(enabled: Boolean) {
        editSynced { it[Keys.BACKGROUND_ALERTS_ENABLED] = enabled }
    }

    suspend fun setDrawingColor(colorHex: Long) {
        editSynced { it[Keys.DRAWING_COLOR] = colorHex }
    }

    suspend fun setPositionColors(profitHex: Long, lossHex: Long, entryHex: Long) {
        editSynced {
            it[Keys.POS_PROFIT_COLOR] = profitHex.coerceAtLeast(0L)
            it[Keys.POS_LOSS_COLOR] = lossHex.coerceAtLeast(0L)
            it[Keys.POS_ENTRY_COLOR] = entryHex.coerceAtLeast(0L)
        }
    }

    suspend fun setFullScreenImmersive(enabled: Boolean) {
        editSynced { it[Keys.FULL_SCREEN_IMMERSIVE] = enabled }
    }

    suspend fun applyThemePreset(
        presetId: String,
        isDarkMode: Boolean,
        accentHex: Long,
        bgHex: Long,
        surfaceHex: Long,
        gridHex: Long,
        bullHex: Long? = null,
        bearHex: Long? = null
    ) {
        editSynced {
            it[Keys.THEME_PRESET_ID] = presetId
            it[Keys.IS_DARK_MODE] = isDarkMode
            it[Keys.ACCENT_COLOR] = accentHex
            it[Keys.CHART_BG_COLOR] = bgHex
            it[Keys.CHART_SURFACE_COLOR] = surfaceHex
            it[Keys.GRID_COLOR] = gridHex
            it[Keys.TEXT_COLOR] = 0L
            if (bullHex != null) it[Keys.BULL_COLOR] = bullHex
            if (bearHex != null) it[Keys.BEAR_COLOR] = bearHex
        }
    }

    suspend fun setCustomThemeColors(
        isDarkMode: Boolean? = null,
        accentHex: Long? = null,
        bgHex: Long? = null,
        surfaceHex: Long? = null,
        gridHex: Long? = null,
        bullHex: Long? = null,
        bearHex: Long? = null,
        textHex: Long? = null
    ) {
        editSynced {
            it[Keys.THEME_PRESET_ID] = "CUSTOM"
            if (isDarkMode != null) it[Keys.IS_DARK_MODE] = isDarkMode
            if (accentHex != null) it[Keys.ACCENT_COLOR] = accentHex
            if (bgHex != null) it[Keys.CHART_BG_COLOR] = bgHex
            if (surfaceHex != null) it[Keys.CHART_SURFACE_COLOR] = surfaceHex
            if (gridHex != null) it[Keys.GRID_COLOR] = gridHex
            if (bullHex != null) it[Keys.BULL_COLOR] = bullHex
            if (bearHex != null) it[Keys.BEAR_COLOR] = bearHex
            if (textHex != null) it[Keys.TEXT_COLOR] = textHex
        }
    }

    suspend fun setFontFamilyId(fontId: String) {
        editSynced { it[Keys.FONT_FAMILY_ID] = fontId }
    }

    suspend fun setAppFontScale(scale: Float) {
        editSynced { it[Keys.APP_FONT_SCALE] = scale.coerceIn(0.85f, 1.45f) }
    }

    suspend fun setChartFontScale(scale: Float) {
        editSynced { it[Keys.CHART_FONT_SCALE] = scale.coerceIn(0.85f, 1.55f) }
    }

    suspend fun setIconPackId(packId: String) {
        editSynced { it[Keys.ICON_PACK_ID] = packId }
    }

    suspend fun setAutoSaveIntervalMinutes(minutes: Int) {
        val safe = if (minutes in listOf(0, 1, 5, 15, 30)) minutes else 15
        editSynced { it[Keys.AUTO_SAVE_INTERVAL_MINUTES] = safe }
    }

    suspend fun setLastAutoSavedAtMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_AUTO_SAVED_AT_MS] = timestampMs }
    }

    suspend fun resetChartVisualDefaults(
        presetId: String,
        isDarkMode: Boolean,
        accentHex: Long,
        bgHex: Long,
        surfaceHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long
    ) {
        editSynced {
            it[Keys.THEME_PRESET_ID] = presetId
            it[Keys.IS_DARK_MODE] = isDarkMode
            it[Keys.ACCENT_COLOR] = accentHex
            it[Keys.CHART_BG_COLOR] = bgHex
            it[Keys.CHART_SURFACE_COLOR] = surfaceHex
            it[Keys.GRID_COLOR] = gridHex
            it[Keys.TEXT_COLOR] = 0L
            it[Keys.BULL_COLOR] = bullHex
            it[Keys.BEAR_COLOR] = bearHex
            it[Keys.SHOW_GRID] = true
            it[Keys.SHOW_VOLUME] = true
            it[Keys.SHOW_COUNTDOWN] = true
            it[Keys.SHOW_LEGEND_HUD] = true
            it[Keys.SHOW_WATERMARK] = true
            it[Keys.CROSSHAIR_MAGNET] = true
            it[Keys.MAGNET_MODE] = MagnetMode.STRONG.code
            it[Keys.CHART_FONT_SCALE] = 1.0f
        }
    }

    suspend fun setSubpaneHeightFraction(fraction: Float) {
        editSynced { it[Keys.SUBPANE_HEIGHT_FRACTION] = fraction.coerceIn(0.14f, 0.68f) }
    }

    suspend fun setChartType(chartType: ChartType) {
        editSynced { it[Keys.CHART_TYPE] = chartType.code }
    }

    suspend fun setChartBoxConfig(config: ChartBoxConfig) {
        editSynced {
            it[Keys.CHART_BOX_SIZING_MODE] = config.sizingMode.code
            it[Keys.CHART_BOX_ATR_LENGTH] = config.atrLength.coerceIn(2, 200)
            it[Keys.CHART_BOX_FIXED_SIZE] = config.fixedBoxSize.coerceAtLeast(0.0)
            it[Keys.CHART_BOX_REVERSAL_AMOUNT] = config.reversalAmount.coerceIn(1, 10)
            it[Keys.CHART_LINE_BREAK_COUNT] = config.lineBreakCount.coerceIn(1, 10)
        }
    }

    suspend fun setMultiChartEnabled(enabled: Boolean) {
        editSynced { it[Keys.MULTI_CHART_ENABLED] = enabled }
    }

    suspend fun setSyncDrawingsBySymbol(enabled: Boolean) {
        editSynced { it[Keys.SYNC_DRAWINGS_BY_SYMBOL] = enabled }
    }

    suspend fun setSecondaryMarket(providerId: String, symbol: String) {
        editSynced {
            it[Keys.SECONDARY_PROVIDER_ID] = providerId
            it[Keys.SECONDARY_SYMBOL] = symbol
        }
    }

    suspend fun setSecondaryTimeframe(tf: Timeframe) {
        editSynced { it[Keys.SECONDARY_TIMEFRAME] = tf.code }
    }

    suspend fun swapPrimaryAndSecondaryMarkets(
        newPrimaryProvider: String,
        newPrimarySymbol: String,
        newPrimaryTimeframe: Timeframe,
        newSecondaryProvider: String,
        newSecondarySymbol: String,
        newSecondaryTimeframe: Timeframe
    ) {
        editSynced {
            it[Keys.EXCHANGE] = newPrimaryProvider
            it[Keys.SYMBOL] = newPrimarySymbol
            it[Keys.TIMEFRAME] = newPrimaryTimeframe.code
            it[Keys.SECONDARY_PROVIDER_ID] = newSecondaryProvider
            it[Keys.SECONDARY_SYMBOL] = newSecondarySymbol
            it[Keys.SECONDARY_TIMEFRAME] = newSecondaryTimeframe.code
        }
    }

    suspend fun setProviderHidden(providerId: String, hidden: Boolean) {
        editSynced { prefs ->
            val current = prefs[Keys.HIDDEN_PROVIDER_IDS]?.toMutableSet() ?: mutableSetOf()
            if (hidden) current.add(providerId) else current.remove(providerId)
            prefs[Keys.HIDDEN_PROVIDER_IDS] = current
        }
    }

    suspend fun toggleFavoriteDrawingTool(toolName: String) {
        editSynced { prefs ->
            val current = (prefs[Keys.FAVORITE_DRAWING_TOOLS] ?: DEFAULT_FAVORITE_DRAWING_TOOLS).toMutableSet()
            if (!current.add(toolName) && current.size > 1) {
                current.remove(toolName)
            }
            prefs[Keys.FAVORITE_DRAWING_TOOLS] = current
        }
    }

    suspend fun toggleFavoriteIndicator(indicatorId: String) {
        editSynced { prefs ->
            val current = (prefs[Keys.FAVORITE_INDICATOR_IDS] ?: DEFAULT_FAVORITE_INDICATORS).toMutableSet()
            if (!current.add(indicatorId)) current.remove(indicatorId)
            prefs[Keys.FAVORITE_INDICATOR_IDS] = current
        }
    }

    suspend fun toggleFavoriteTimeframe(tfCode: String) {
        editSynced { prefs ->
            val current = (prefs[Keys.FAVORITE_TIMEFRAMES] ?: DEFAULT_FAVORITE_TIMEFRAMES).toMutableSet()
            if (!current.add(tfCode) && current.size > 1) {
                current.remove(tfCode)
            }
            prefs[Keys.FAVORITE_TIMEFRAMES] = current
        }
    }

    suspend fun restoreFromBackup(restored: AppPrefs) {
        editSynced {
            it[Keys.LANGUAGE] = restored.language.code
            it[Keys.PREFER_REST_POLLING] = restored.preferRestPolling
            it[Keys.WEBHOOK_URL] = restored.webhookUrl.trim()
            it[Keys.SHOW_GRID] = restored.showGrid
            it[Keys.SHOW_VOLUME] = restored.showVolume
            it[Keys.SHOW_COUNTDOWN] = restored.showCountdown
            it[Keys.SHOW_LEGEND_HUD] = restored.showLegendHud
            it[Keys.CROSSHAIR_MAGNET] = restored.crosshairMagnet
            it[Keys.BULL_COLOR] = restored.bullCandleColorHex
            it[Keys.BEAR_COLOR] = restored.bearCandleColorHex
            it[Keys.HISTORY_TARGET_BARS] = restored.historyTargetBars.coerceIn(1000, 25000)
            it[Keys.ALERT_SOUND] = restored.alertSoundEnabled
            it[Keys.ALERT_VIBRATE] = restored.alertVibrateEnabled
            it[Keys.BACKGROUND_ALERTS_ENABLED] = restored.backgroundAlertsEnabled
            it[Keys.DRAWING_COLOR] = restored.drawingColorHex
            it[Keys.FULL_SCREEN_IMMERSIVE] = restored.fullScreenImmersive
            it[Keys.IS_DARK_MODE] = restored.isDarkMode
            it[Keys.THEME_PRESET_ID] = restored.themePresetId
            it[Keys.ACCENT_COLOR] = restored.accentColorHex
            it[Keys.CHART_BG_COLOR] = restored.chartBgColorHex
            it[Keys.CHART_SURFACE_COLOR] = restored.chartSurfaceColorHex
            it[Keys.GRID_COLOR] = restored.gridColorHex
            it[Keys.SUBPANE_HEIGHT_FRACTION] = restored.subpaneHeightFraction.coerceIn(0.14f, 0.68f)
            it[Keys.CHART_TYPE] = restored.chartType.code
            it[Keys.HIDDEN_PROVIDER_IDS] = restored.hiddenProviderIds
            if (restored.favoriteDrawingTools.isNotEmpty()) {
                it[Keys.FAVORITE_DRAWING_TOOLS] = restored.favoriteDrawingTools
            }
            it[Keys.FAVORITE_INDICATOR_IDS] = restored.favoriteIndicatorIds
            it[Keys.HIDDEN_INDICATOR_IDS] = restored.hiddenIndicatorIds
            it[Keys.SUBPANE_ORDER] = restored.subpaneOrder.joinToString("|")
            if (restored.favoriteTimeframes.isNotEmpty()) {
                it[Keys.FAVORITE_TIMEFRAMES] = restored.favoriteTimeframes
            }
            it[Keys.SHOW_WATERMARK] = restored.showWatermark
            it[Keys.PRICE_SCALE_MODE] = restored.priceScaleMode
            it[Keys.INVERT_PRICE_AXIS] = restored.invertPriceAxis
            it[Keys.HIDE_ALL_DRAWINGS] = restored.hideAllDrawings
            it[Keys.LOCK_ALL_DRAWINGS] = restored.lockAllDrawings
            it[Keys.DIRECT_DRAW_MODE] = restored.directDrawMode
            it[Keys.DRAWING_STROKE_WIDTH] = restored.drawingStrokeWidth.coerceIn(1f, 8f)
            it[Keys.DRAWING_ANGLE_SNAP] = restored.drawingAngleSnap
            it[Keys.SHOW_FLOATING_DRAWING_RAIL] = restored.showFloatingDrawingRail
            it[Keys.RECENT_DRAWING_TOOLS] = restored.recentDrawingTools.take(6).joinToString("|")
            it[Keys.MAGNET_MODE] = restored.resolvedMagnetMode.code
            it[Keys.CUSTOM_DRAWING_TEMPLATES] = restored.customDrawingTemplatesJson
            it[Keys.CUSTOM_INDICATOR_TEMPLATES] = restored.customIndicatorTemplatesJson
            it[Keys.CHART_BOX_SIZING_MODE] = restored.chartBoxSizingMode
            it[Keys.CHART_BOX_ATR_LENGTH] = restored.chartBoxAtrLength.coerceIn(2, 200)
            it[Keys.CHART_BOX_FIXED_SIZE] = restored.chartBoxFixedSize.coerceAtLeast(0.0)
            it[Keys.CHART_BOX_REVERSAL_AMOUNT] = restored.chartBoxReversalAmount.coerceIn(1, 10)
            it[Keys.CHART_LINE_BREAK_COUNT] = restored.chartLineBreakCount.coerceIn(1, 10)
            it[Keys.MULTI_CHART_ENABLED] = restored.multiChartEnabled
            it[Keys.SYNC_DRAWINGS_BY_SYMBOL] = restored.syncDrawingsBySymbol
            it[Keys.SECONDARY_PROVIDER_ID] = restored.secondaryProviderId
            it[Keys.SECONDARY_SYMBOL] = restored.secondarySymbol
            it[Keys.SECONDARY_TIMEFRAME] = restored.secondaryTimeframe.code
            it[Keys.ACTIVE_WATCHLIST_GROUP_ID] = restored.activeWatchlistGroupId
            it[Keys.TEXT_COLOR] = restored.textColorHex
            it[Keys.FONT_FAMILY_ID] = restored.fontFamilyId
            it[Keys.ICON_PACK_ID] = restored.iconPackId
            it[Keys.AUTO_SAVE_INTERVAL_MINUTES] = restored.autoSaveIntervalMinutes
            it[Keys.FLOATING_RAIL_HORIZONTAL] = restored.floatingRailHorizontal
            it[Keys.FLOATING_RAIL_OFFSET_X] = restored.floatingRailOffsetX
            it[Keys.FLOATING_RAIL_OFFSET_Y] = restored.floatingRailOffsetY
            it[Keys.POS_PROFIT_COLOR] = restored.posProfitColorHex
            it[Keys.POS_LOSS_COLOR] = restored.posLossColorHex
            it[Keys.POS_ENTRY_COLOR] = restored.posEntryColorHex
            it[Keys.CUSTOM_TIMEFRAMES] = restored.customTimeframes.joinToString("|")
            it[Keys.WATCHLIST_SHOW_DESCRIPTIONS] = restored.watchlistShowDescriptions
            it[Keys.WATCHLIST_SHOW_LOGOS] = restored.watchlistShowLogos
            it[Keys.WATCHLIST_SHOW_FLAGS] = restored.watchlistShowFlags
            it[Keys.WATCHLIST_COMPACT_CHANGE] = restored.watchlistCompactChange
            it[Keys.WATCHLIST_COLLAPSED_SECTIONS] = restored.watchlistCollapsedSections
            it[Keys.APP_FONT_SCALE] = restored.appFontScale.coerceIn(0.85f, 1.45f)
            it[Keys.CHART_FONT_SCALE] = restored.chartFontScale.coerceIn(0.85f, 1.55f)
        }
    }

    suspend fun restoreFromCloud(restored: AppPrefs, cloudUpdatedAtMs: Long) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = restored.language.code
            it[Keys.PREFER_REST_POLLING] = restored.preferRestPolling
            it[Keys.WEBHOOK_URL] = restored.webhookUrl.trim()
            it[Keys.SHOW_GRID] = restored.showGrid
            it[Keys.SHOW_VOLUME] = restored.showVolume
            it[Keys.SHOW_COUNTDOWN] = restored.showCountdown
            it[Keys.SHOW_LEGEND_HUD] = restored.showLegendHud
            it[Keys.CROSSHAIR_MAGNET] = restored.crosshairMagnet
            it[Keys.BULL_COLOR] = restored.bullCandleColorHex
            it[Keys.BEAR_COLOR] = restored.bearCandleColorHex
            it[Keys.HISTORY_TARGET_BARS] = restored.historyTargetBars.coerceIn(1000, 25000)
            it[Keys.ALERT_SOUND] = restored.alertSoundEnabled
            it[Keys.ALERT_VIBRATE] = restored.alertVibrateEnabled
            it[Keys.BACKGROUND_ALERTS_ENABLED] = restored.backgroundAlertsEnabled
            it[Keys.DRAWING_COLOR] = restored.drawingColorHex
            it[Keys.FULL_SCREEN_IMMERSIVE] = restored.fullScreenImmersive
            it[Keys.IS_DARK_MODE] = restored.isDarkMode
            it[Keys.THEME_PRESET_ID] = restored.themePresetId
            it[Keys.ACCENT_COLOR] = restored.accentColorHex
            it[Keys.CHART_BG_COLOR] = restored.chartBgColorHex
            it[Keys.CHART_SURFACE_COLOR] = restored.chartSurfaceColorHex
            it[Keys.GRID_COLOR] = restored.gridColorHex
            it[Keys.SUBPANE_HEIGHT_FRACTION] = restored.subpaneHeightFraction.coerceIn(0.14f, 0.68f)
            it[Keys.CHART_TYPE] = restored.chartType.code
            it[Keys.HIDDEN_PROVIDER_IDS] = restored.hiddenProviderIds
            if (restored.favoriteDrawingTools.isNotEmpty()) {
                it[Keys.FAVORITE_DRAWING_TOOLS] = restored.favoriteDrawingTools
            }
            it[Keys.FAVORITE_INDICATOR_IDS] = restored.favoriteIndicatorIds
            it[Keys.HIDDEN_INDICATOR_IDS] = restored.hiddenIndicatorIds
            it[Keys.SUBPANE_ORDER] = restored.subpaneOrder.joinToString("|")
            if (restored.favoriteTimeframes.isNotEmpty()) {
                it[Keys.FAVORITE_TIMEFRAMES] = restored.favoriteTimeframes
            }
            it[Keys.SHOW_WATERMARK] = restored.showWatermark
            it[Keys.PRICE_SCALE_MODE] = restored.priceScaleMode
            it[Keys.INVERT_PRICE_AXIS] = restored.invertPriceAxis
            it[Keys.HIDE_ALL_DRAWINGS] = restored.hideAllDrawings
            it[Keys.LOCK_ALL_DRAWINGS] = restored.lockAllDrawings
            it[Keys.DIRECT_DRAW_MODE] = restored.directDrawMode
            it[Keys.DRAWING_STROKE_WIDTH] = restored.drawingStrokeWidth.coerceIn(1f, 8f)
            it[Keys.DRAWING_ANGLE_SNAP] = restored.drawingAngleSnap
            it[Keys.SHOW_FLOATING_DRAWING_RAIL] = restored.showFloatingDrawingRail
            it[Keys.RECENT_DRAWING_TOOLS] = restored.recentDrawingTools.take(6).joinToString("|")
            it[Keys.MAGNET_MODE] = restored.resolvedMagnetMode.code
            it[Keys.CUSTOM_DRAWING_TEMPLATES] = restored.customDrawingTemplatesJson
            it[Keys.CUSTOM_INDICATOR_TEMPLATES] = restored.customIndicatorTemplatesJson
            it[Keys.CHART_BOX_SIZING_MODE] = restored.chartBoxSizingMode
            it[Keys.CHART_BOX_ATR_LENGTH] = restored.chartBoxAtrLength.coerceIn(2, 200)
            it[Keys.CHART_BOX_FIXED_SIZE] = restored.chartBoxFixedSize.coerceAtLeast(0.0)
            it[Keys.CHART_BOX_REVERSAL_AMOUNT] = restored.chartBoxReversalAmount.coerceIn(1, 10)
            it[Keys.CHART_LINE_BREAK_COUNT] = restored.chartLineBreakCount.coerceIn(1, 10)
            it[Keys.MULTI_CHART_ENABLED] = restored.multiChartEnabled
            it[Keys.SYNC_DRAWINGS_BY_SYMBOL] = restored.syncDrawingsBySymbol
            it[Keys.SECONDARY_PROVIDER_ID] = restored.secondaryProviderId
            it[Keys.SECONDARY_SYMBOL] = restored.secondarySymbol
            it[Keys.SECONDARY_TIMEFRAME] = restored.secondaryTimeframe.code
            it[Keys.ACTIVE_WATCHLIST_GROUP_ID] = restored.activeWatchlistGroupId
            it[Keys.TEXT_COLOR] = restored.textColorHex
            it[Keys.FONT_FAMILY_ID] = restored.fontFamilyId
            it[Keys.ICON_PACK_ID] = restored.iconPackId
            it[Keys.AUTO_SAVE_INTERVAL_MINUTES] = restored.autoSaveIntervalMinutes
            it[Keys.FLOATING_RAIL_HORIZONTAL] = restored.floatingRailHorizontal
            it[Keys.FLOATING_RAIL_OFFSET_X] = restored.floatingRailOffsetX
            it[Keys.FLOATING_RAIL_OFFSET_Y] = restored.floatingRailOffsetY
            it[Keys.POS_PROFIT_COLOR] = restored.posProfitColorHex
            it[Keys.POS_LOSS_COLOR] = restored.posLossColorHex
            it[Keys.POS_ENTRY_COLOR] = restored.posEntryColorHex
            it[Keys.CUSTOM_TIMEFRAMES] = restored.customTimeframes.joinToString("|")
            it[Keys.WATCHLIST_SHOW_DESCRIPTIONS] = restored.watchlistShowDescriptions
            it[Keys.WATCHLIST_SHOW_LOGOS] = restored.watchlistShowLogos
            it[Keys.WATCHLIST_SHOW_FLAGS] = restored.watchlistShowFlags
            it[Keys.WATCHLIST_COMPACT_CHANGE] = restored.watchlistCompactChange
            it[Keys.WATCHLIST_COLLAPSED_SECTIONS] = restored.watchlistCollapsedSections
            it[Keys.APP_FONT_SCALE] = restored.appFontScale.coerceIn(0.85f, 1.45f)
            it[Keys.CHART_FONT_SCALE] = restored.chartFontScale.coerceIn(0.85f, 1.55f)
            it[Keys.CLOUD_PREFS_UPDATED_AT_MS] = cloudUpdatedAtMs.coerceAtLeast(0L)
        }
    }

    suspend fun setCloudAutoSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CLOUD_AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun setCloudLastSyncedAtMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.CLOUD_LAST_SYNCED_AT_MS] = timestampMs.coerceAtLeast(0L) }
    }

    suspend fun setCloudExplicitSignOut(signedOut: Boolean) {
        context.dataStore.edit { it[Keys.CLOUD_EXPLICIT_SIGN_OUT] = signedOut }
    }

    suspend fun bumpCloudPrefsUpdatedAtMs(timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.CLOUD_PREFS_UPDATED_AT_MS] = timestampMs }
    }

    suspend fun setActiveWatchlistGroupId(groupId: String) {
        editSynced { it[Keys.ACTIVE_WATCHLIST_GROUP_ID] = groupId }
    }
}
