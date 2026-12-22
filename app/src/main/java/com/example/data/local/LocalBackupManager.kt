package com.example.data.local

import com.example.data.security.UrlSecurityValidator
import com.example.i18n.AppLanguage
import com.example.model.ChartType
import com.example.model.Timeframe
import com.example.ui.chart.IndicatorTemplate
import java.util.UUID

data class ParsedBackup(
    val prefs: AppPrefs,
    val pineScripts: List<PineScriptEntity>,
    val watchlist: List<WatchlistEntity>,
    val customProviders: List<CustomProviderEntity>,
    val alertRules: List<AlertRuleEntity>,
    val drawings: List<ChartDrawingEntity>
)

object LocalBackupManager {

    private const val FORMAT_TAG = "degenview_backup_v1"
    private const val TEMPLATES_FORMAT_TAG = "tradecanvas_indicator_templates_v1"
    private const val SYMBOL_DRAWINGS_FORMAT_TAG = "tradecanvas_symbol_drawings_v1"

    fun exportToJson(
        prefs: AppPrefs,
        pineScripts: List<PineScriptEntity>,
        watchlist: List<WatchlistEntity>,
        customProviders: List<CustomProviderEntity>,
        alertRules: List<AlertRuleEntity>,
        drawings: List<ChartDrawingEntity>
    ): String {
        val prefsMap = linkedMapOf<String, Any?>(
            "language" to prefs.language.code,
            "preferRestPolling" to prefs.preferRestPolling,
            "webhookUrl" to prefs.webhookUrl,
            "showGrid" to prefs.showGrid,
            "showVolume" to prefs.showVolume,
            "showCountdown" to prefs.showCountdown,
            "showLegendHud" to prefs.showLegendHud,
            "crosshairMagnet" to prefs.crosshairMagnet,
            "bullCandleColorHex" to prefs.bullCandleColorHex,
            "bearCandleColorHex" to prefs.bearCandleColorHex,
            "historyTargetBars" to prefs.historyTargetBars,
            "alertSoundEnabled" to prefs.alertSoundEnabled,
            "alertVibrateEnabled" to prefs.alertVibrateEnabled,
            "backgroundAlertsEnabled" to prefs.backgroundAlertsEnabled,
            "drawingColorHex" to prefs.drawingColorHex,
            "fullScreenImmersive" to prefs.fullScreenImmersive,
            "isDarkMode" to prefs.isDarkMode,
            "themePresetId" to prefs.themePresetId,
            "accentColorHex" to prefs.accentColorHex,
            "chartBgColorHex" to prefs.chartBgColorHex,
            "chartSurfaceColorHex" to prefs.chartSurfaceColorHex,
            "gridColorHex" to prefs.gridColorHex,
            "subpaneHeightFraction" to prefs.subpaneHeightFraction.toDouble(),
            "chartType" to prefs.chartType.code,
            "hiddenProviderIds" to prefs.hiddenProviderIds.toList(),
            "favoriteDrawingTools" to prefs.favoriteDrawingTools.toList(),
            "favoriteIndicatorIds" to prefs.favoriteIndicatorIds.toList(),
            "hiddenIndicatorIds" to prefs.hiddenIndicatorIds.toList(),
            "subpaneOrder" to prefs.subpaneOrder,
            "favoriteTimeframes" to prefs.favoriteTimeframes.toList(),
            "showWatermark" to prefs.showWatermark,
            "priceScaleMode" to prefs.priceScaleMode,
            "invertPriceAxis" to prefs.invertPriceAxis,
            "hideAllDrawings" to prefs.hideAllDrawings,
            "lockAllDrawings" to prefs.lockAllDrawings,
            "directDrawMode" to prefs.directDrawMode,
            "drawingStrokeWidth" to prefs.drawingStrokeWidth.toDouble(),
            "drawingAngleSnap" to prefs.drawingAngleSnap,
            "showFloatingDrawingRail" to prefs.showFloatingDrawingRail,
            "recentDrawingTools" to prefs.recentDrawingTools.take(6),
            "magnetMode" to prefs.resolvedMagnetMode.code,
            "customDrawingTemplatesJson" to prefs.customDrawingTemplatesJson,
            "customIndicatorTemplatesJson" to prefs.customIndicatorTemplatesJson,
            "chartBoxSizingMode" to prefs.chartBoxSizingMode,
            "chartBoxAtrLength" to prefs.chartBoxAtrLength,
            "chartBoxFixedSize" to prefs.chartBoxFixedSize,
            "chartBoxReversalAmount" to prefs.chartBoxReversalAmount,
            "chartLineBreakCount" to prefs.chartLineBreakCount,
            "multiChartEnabled" to prefs.multiChartEnabled,
            "syncDrawingsBySymbol" to prefs.syncDrawingsBySymbol,
            "secondaryProviderId" to prefs.secondaryProviderId,
            "secondarySymbol" to prefs.secondarySymbol,
            "secondaryTimeframe" to prefs.secondaryTimeframe.code,
            "textColorHex" to prefs.textColorHex,
            "fontFamilyId" to prefs.fontFamilyId,
            "iconPackId" to prefs.iconPackId,
            "autoSaveIntervalMinutes" to prefs.autoSaveIntervalMinutes,
            "floatingRailHorizontal" to prefs.floatingRailHorizontal,
            "floatingRailOffsetX" to prefs.floatingRailOffsetX,
            "floatingRailOffsetY" to prefs.floatingRailOffsetY,
            "posProfitColorHex" to prefs.posProfitColorHex,
            "posLossColorHex" to prefs.posLossColorHex,
            "posEntryColorHex" to prefs.posEntryColorHex,
            "customTimeframes" to prefs.customTimeframes,
            "watchlistShowDescriptions" to prefs.watchlistShowDescriptions,
            "watchlistShowLogos" to prefs.watchlistShowLogos,
            "watchlistShowFlags" to prefs.watchlistShowFlags,
            "watchlistCompactChange" to prefs.watchlistCompactChange,
            "appFontScale" to prefs.appFontScale.coerceIn(0.85f, 1.45f).toDouble(),
            "chartFontScale" to prefs.chartFontScale.coerceIn(0.85f, 1.55f).toDouble()
        )

        val scriptsList = pineScripts.map { s ->
            linkedMapOf<String, Any?>(
                "id" to s.id,
                "title" to s.title,
                "sourceCode" to if (s.isBuiltIn) "" else s.sourceCode,
                "isBuiltIn" to s.isBuiltIn,
                "isActive" to s.isActive,
                "inputOverridesJson" to s.inputOverridesJson,
                "updatedAtMs" to s.updatedAtMs
            )
        }

        val watchlistList = watchlist.map { w ->
            linkedMapOf<String, Any?>(
                "exchange" to w.exchange,
                "symbol" to w.symbol,
                "displayName" to w.displayName,
                "description" to w.description,
                "assetClass" to w.assetClass,
                "timezone" to w.timezone,
                "minTick" to w.minTick,
                "isFavorite" to w.isFavorite,
                "sortOrder" to w.sortOrder
            )
        }

        val customProvidersList = customProviders.map { cp ->
            linkedMapOf<String, Any?>(
                "providerId" to cp.providerId,
                "name" to cp.name,
                "shortName" to cp.shortName,
                "defaultAssetClass" to cp.defaultAssetClass,
                "baseUrl" to cp.baseUrl,
                "candlesPath" to cp.candlesPath,
                "authMode" to cp.authMode,
                "authParamName" to cp.authParamName,
                "tf1m" to cp.tf1m,
                "tf5m" to cp.tf5m,
                "tf15m" to cp.tf15m,
                "tf1h" to cp.tf1h,
                "tf4h" to cp.tf4h,
                "tf1d" to cp.tf1d,
                "dataArrayPath" to cp.dataArrayPath,
                "timestampField" to cp.timestampField,
                "openField" to cp.openField,
                "highField" to cp.highField,
                "lowField" to cp.lowField,
                "closeField" to cp.closeField,
                "volumeField" to cp.volumeField,
                "timestampUnit" to cp.timestampUnit,
                "wsUrl" to cp.wsUrl,
                "createdAtMs" to cp.createdAtMs
            )
        }

        val alertRulesList = alertRules.map { r ->
            linkedMapOf<String, Any?>().apply {
                put("exchange", r.exchange)
                put("symbol", r.symbol)
                put("conditionType", r.conditionType)
                if (r.thresholdPrice != null) put("thresholdPrice", r.thresholdPrice)
                if (r.signalName != null) put("signalName", r.signalName)
                if (!r.customMessage.isNullOrBlank()) put("customMessage", r.customMessage)
                put("enabled", r.enabled)
                put("createdAtMs", r.createdAtMs)
            }
        }

        val drawingsList = drawings.map { d ->
            linkedMapOf<String, Any?>(
                "id" to d.id,
                "exchange" to d.exchange,
                "symbol" to d.symbol,
                "toolType" to d.toolType,
                "timeMs1" to d.timeMs1,
                "price1" to d.price1,
                "timeMs2" to d.timeMs2,
                "price2" to d.price2,
                "colorHex" to d.colorHex,
                "strokeWidth" to d.strokeWidth.toDouble(),
                "lineStyle" to d.lineStyle,
                "labelText" to d.labelText,
                "createdAtMs" to d.createdAtMs,
                "price3" to d.price3,
                "isLocked" to d.isLocked,
                "timeMs3" to d.timeMs3,
                "pointsJson" to d.pointsJson,
                "styleConfigJson" to d.styleConfigJson,
                "paneId" to d.paneId,
                "zOrder" to d.zOrder,
                "timeframeVisibilityJson" to d.timeframeVisibilityJson
            )
        }

        val root = linkedMapOf<String, Any?>(
            "format" to FORMAT_TAG,
            "exportedAtMs" to System.currentTimeMillis(),
            "prefs" to prefsMap,
            "pineScripts" to scriptsList,
            "watchlist" to watchlistList,
            "customProviders" to customProvidersList,
            "alertRules" to alertRulesList,
            "drawings" to drawingsList
        )

        return buildString(1024) {
            writeJsonValue(this, root, indent = 0)
        }
    }

    fun parseBackupJson(rawJson: String, fallbackPrefs: AppPrefs = AppPrefs()): ParsedBackup? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val root = PureJsonParser(trimmed).parseObject() ?: return null
            if (root.optString("format") != FORMAT_TAG) return null

            val pObj = root.optMap("prefs")
            val prefs = if (pObj != null) {
                val rawWebhook = pObj.optString("webhookUrl", fallbackPrefs.webhookUrl).trim()
                val safeWebhook = if (rawWebhook.isNotBlank() && UrlSecurityValidator.validateHttpsEndpoint(rawWebhook).isValid) {
                    rawWebhook
                } else {
                    ""
                }
                fallbackPrefs.copy(
                    language = AppLanguage.fromCode(pObj.optString("language", fallbackPrefs.language.code)),
                    preferRestPolling = pObj.optBoolean("preferRestPolling", fallbackPrefs.preferRestPolling),
                    webhookUrl = safeWebhook,
                    showGrid = pObj.optBoolean("showGrid", fallbackPrefs.showGrid),
                    showVolume = pObj.optBoolean("showVolume", fallbackPrefs.showVolume),
                    showCountdown = pObj.optBoolean("showCountdown", fallbackPrefs.showCountdown),
                    showLegendHud = pObj.optBoolean("showLegendHud", fallbackPrefs.showLegendHud),
                    crosshairMagnet = pObj.optBoolean("crosshairMagnet", fallbackPrefs.crosshairMagnet),
                    bullCandleColorHex = pObj.optLong("bullCandleColorHex", fallbackPrefs.bullCandleColorHex),
                    bearCandleColorHex = pObj.optLong("bearCandleColorHex", fallbackPrefs.bearCandleColorHex),
                    historyTargetBars = pObj.optInt("historyTargetBars", fallbackPrefs.historyTargetBars).coerceIn(1000, 25000),
                    alertSoundEnabled = pObj.optBoolean("alertSoundEnabled", fallbackPrefs.alertSoundEnabled),
                    alertVibrateEnabled = pObj.optBoolean("alertVibrateEnabled", fallbackPrefs.alertVibrateEnabled),
                    backgroundAlertsEnabled = pObj.optBoolean("backgroundAlertsEnabled", fallbackPrefs.backgroundAlertsEnabled),
                    drawingColorHex = pObj.optLong("drawingColorHex", fallbackPrefs.drawingColorHex),
                    fullScreenImmersive = pObj.optBoolean("fullScreenImmersive", fallbackPrefs.fullScreenImmersive),
                    isDarkMode = pObj.optBoolean("isDarkMode", fallbackPrefs.isDarkMode),
                    themePresetId = pObj.optString("themePresetId", fallbackPrefs.themePresetId),
                    accentColorHex = pObj.optLong("accentColorHex", fallbackPrefs.accentColorHex),
                    chartBgColorHex = pObj.optLong("chartBgColorHex", fallbackPrefs.chartBgColorHex),
                    chartSurfaceColorHex = pObj.optLong("chartSurfaceColorHex", fallbackPrefs.chartSurfaceColorHex),
                    gridColorHex = pObj.optLong("gridColorHex", fallbackPrefs.gridColorHex),
                    subpaneHeightFraction = pObj.optDouble("subpaneHeightFraction", fallbackPrefs.subpaneHeightFraction.toDouble())
                        .toFloat()
                        .coerceIn(0.14f, 0.68f),
                    chartType = ChartType.fromCode(pObj.optString("chartType", fallbackPrefs.chartType.code)),
                    hiddenProviderIds = pObj.optStringSet("hiddenProviderIds") ?: fallbackPrefs.hiddenProviderIds,
                    favoriteDrawingTools = pObj.optStringSet("favoriteDrawingTools")
                        ?.takeIf { it.isNotEmpty() } ?: fallbackPrefs.favoriteDrawingTools,
                    favoriteIndicatorIds = pObj.optStringSet("favoriteIndicatorIds") ?: fallbackPrefs.favoriteIndicatorIds,
                    hiddenIndicatorIds = pObj.optStringSet("hiddenIndicatorIds") ?: fallbackPrefs.hiddenIndicatorIds,
                    subpaneOrder = pObj.optStringList("subpaneOrder") ?: fallbackPrefs.subpaneOrder,
                    favoriteTimeframes = pObj.optStringSet("favoriteTimeframes")
                        ?.takeIf { it.isNotEmpty() } ?: fallbackPrefs.favoriteTimeframes,
                    showWatermark = pObj.optBoolean("showWatermark", fallbackPrefs.showWatermark),
                    priceScaleMode = pObj.optString("priceScaleMode", fallbackPrefs.priceScaleMode),
                    invertPriceAxis = pObj.optBoolean("invertPriceAxis", fallbackPrefs.invertPriceAxis),
                    hideAllDrawings = pObj.optBoolean("hideAllDrawings", fallbackPrefs.hideAllDrawings),
                    lockAllDrawings = pObj.optBoolean("lockAllDrawings", fallbackPrefs.lockAllDrawings),
                    directDrawMode = pObj.optBoolean("directDrawMode", fallbackPrefs.directDrawMode),
                    drawingStrokeWidth = pObj.optDouble("drawingStrokeWidth", fallbackPrefs.drawingStrokeWidth.toDouble())
                        .toFloat()
                        .coerceIn(1f, 8f),
                    drawingAngleSnap = pObj.optBoolean("drawingAngleSnap", fallbackPrefs.drawingAngleSnap),
                    showFloatingDrawingRail = pObj.optBoolean("showFloatingDrawingRail", fallbackPrefs.showFloatingDrawingRail),
                    recentDrawingTools = pObj.optStringList("recentDrawingTools")?.take(6) ?: fallbackPrefs.recentDrawingTools,
                    magnetMode = run {
                        val magnetBool = pObj.optBoolean("crosshairMagnet", fallbackPrefs.crosshairMagnet)
                        val rawMode = pObj.optString("magnetMode", if (magnetBool) "STRONG" else "OFF")
                        if (!magnetBool) "OFF" else com.example.ui.chart.MagnetMode.fromCode(rawMode).code
                    },
                    customDrawingTemplatesJson = pObj.optString("customDrawingTemplatesJson", fallbackPrefs.customDrawingTemplatesJson),
                    customIndicatorTemplatesJson = pObj.optString("customIndicatorTemplatesJson", fallbackPrefs.customIndicatorTemplatesJson),
                    chartBoxSizingMode = com.example.model.BoxSizingMode.fromCode(
                        pObj.optString("chartBoxSizingMode", fallbackPrefs.chartBoxSizingMode)
                    ).code,
                    chartBoxAtrLength = pObj.optInt("chartBoxAtrLength", fallbackPrefs.chartBoxAtrLength).coerceIn(2, 200),
                    chartBoxFixedSize = pObj.optDouble("chartBoxFixedSize", fallbackPrefs.chartBoxFixedSize).coerceAtLeast(0.0),
                    chartBoxReversalAmount = pObj.optInt("chartBoxReversalAmount", fallbackPrefs.chartBoxReversalAmount).coerceIn(1, 10),
                    chartLineBreakCount = pObj.optInt("chartLineBreakCount", fallbackPrefs.chartLineBreakCount).coerceIn(1, 10),
                    multiChartEnabled = pObj.optBoolean("multiChartEnabled", fallbackPrefs.multiChartEnabled),
                    syncDrawingsBySymbol = pObj.optBoolean("syncDrawingsBySymbol", fallbackPrefs.syncDrawingsBySymbol),
                    secondaryProviderId = pObj.optString("secondaryProviderId", fallbackPrefs.secondaryProviderId),
                    secondarySymbol = pObj.optString("secondarySymbol", fallbackPrefs.secondarySymbol),
                    secondaryTimeframe = Timeframe.fromCode(pObj.optString("secondaryTimeframe", fallbackPrefs.secondaryTimeframe.code)),
                    textColorHex = pObj.optLong("textColorHex", fallbackPrefs.textColorHex),
                    fontFamilyId = pObj.optString("fontFamilyId", fallbackPrefs.fontFamilyId),
                    iconPackId = pObj.optString("iconPackId", fallbackPrefs.iconPackId),
                    autoSaveIntervalMinutes = pObj.optInt("autoSaveIntervalMinutes", fallbackPrefs.autoSaveIntervalMinutes).let {
                        if (it in listOf(0, 1, 5, 15, 30)) it else fallbackPrefs.autoSaveIntervalMinutes
                    },
                    floatingRailHorizontal = pObj.optBoolean("floatingRailHorizontal", fallbackPrefs.floatingRailHorizontal),
                    floatingRailOffsetX = pObj.optInt("floatingRailOffsetX", fallbackPrefs.floatingRailOffsetX),
                    floatingRailOffsetY = pObj.optInt("floatingRailOffsetY", fallbackPrefs.floatingRailOffsetY),
                    posProfitColorHex = pObj.optLong("posProfitColorHex", fallbackPrefs.posProfitColorHex),
                    posLossColorHex = pObj.optLong("posLossColorHex", fallbackPrefs.posLossColorHex),
                    posEntryColorHex = pObj.optLong("posEntryColorHex", fallbackPrefs.posEntryColorHex),
                    customTimeframes = pObj.optStringList("customTimeframes") ?: fallbackPrefs.customTimeframes,
                    watchlistShowDescriptions = pObj.optBoolean("watchlistShowDescriptions", fallbackPrefs.watchlistShowDescriptions),
                    watchlistShowLogos = pObj.optBoolean("watchlistShowLogos", fallbackPrefs.watchlistShowLogos),
                    watchlistShowFlags = pObj.optBoolean("watchlistShowFlags", fallbackPrefs.watchlistShowFlags),
                    watchlistCompactChange = pObj.optBoolean("watchlistCompactChange", fallbackPrefs.watchlistCompactChange),
                    appFontScale = pObj.optDouble("appFontScale", fallbackPrefs.appFontScale.toDouble()).toFloat().coerceIn(0.85f, 1.45f),
                    chartFontScale = pObj.optDouble("chartFontScale", fallbackPrefs.chartFontScale.toDouble()).toFloat().coerceIn(0.85f, 1.55f)
                )
            } else fallbackPrefs

            val scripts = buildList {
                val arr = root.optList("pineScripts") ?: return@buildList
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        PineScriptEntity(
                            id = id,
                            title = o.optString("title", "Pine v6"),
                            sourceCode = o.optString("sourceCode", ""),
                            isBuiltIn = o.optBoolean("isBuiltIn", false),
                            isActive = o.optBoolean("isActive", false),
                            inputOverridesJson = o.optString("inputOverridesJson", "{}"),
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val watchlist = buildList {
                val arr = root.optList("watchlist") ?: return@buildList
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val ex = o.optString("exchange").takeIf { it.isNotBlank() } ?: continue
                    val sym = o.optString("symbol").takeIf { it.isNotBlank() } ?: continue
                    add(
                        WatchlistEntity(
                            exchange = ex,
                            symbol = sym,
                            displayName = o.optString("displayName", sym),
                            description = o.optString("description", sym),
                            assetClass = o.optString("assetClass", "CRYPTO"),
                            timezone = o.optString("timezone", "UTC"),
                            minTick = o.optDouble("minTick", 0.01).coerceAtLeast(1e-8),
                            isFavorite = o.optBoolean("isFavorite", false),
                            sortOrder = o.optInt("sortOrder", 100)
                        )
                    )
                }
            }

            val customProviders = buildList {
                val arr = root.optList("customProviders") ?: return@buildList
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val id = o.optString("providerId").takeIf { it.isNotBlank() } ?: continue
                    val baseUrl = o.optString("baseUrl")
                    if (!UrlSecurityValidator.validateHttpsEndpoint(baseUrl).isValid) continue
                    val wsUrl = o.optString("wsUrl", "")
                    if (wsUrl.isNotBlank() && !UrlSecurityValidator.validateHttpsEndpoint(wsUrl, allowWss = true).isValid) continue
                    add(
                        CustomProviderEntity(
                            providerId = id,
                            name = o.optString("name", id),
                            shortName = o.optString("shortName", id.take(8)),
                            defaultAssetClass = o.optString("defaultAssetClass", "CRYPTO"),
                            baseUrl = baseUrl,
                            candlesPath = o.optString("candlesPath", ""),
                            authMode = o.optString("authMode", "NONE"),
                            authParamName = o.optString("authParamName", ""),
                            tf1m = o.optString("tf1m", "1m"),
                            tf5m = o.optString("tf5m", "5m"),
                            tf15m = o.optString("tf15m", "15m"),
                            tf1h = o.optString("tf1h", "1h"),
                            tf4h = o.optString("tf4h", "4h"),
                            tf1d = o.optString("tf1d", "1d"),
                            dataArrayPath = o.optString("dataArrayPath", ""),
                            timestampField = o.optString("timestampField", "0"),
                            openField = o.optString("openField", "1"),
                            highField = o.optString("highField", "2"),
                            lowField = o.optString("lowField", "3"),
                            closeField = o.optString("closeField", "4"),
                            volumeField = o.optString("volumeField", "5"),
                            timestampUnit = o.optString("timestampUnit", "MS"),
                            wsUrl = wsUrl,
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val alertRules = buildList {
                val arr = root.optList("alertRules") ?: return@buildList
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val ex = o.optString("exchange").takeIf { it.isNotBlank() } ?: continue
                    val sym = o.optString("symbol").takeIf { it.isNotBlank() } ?: continue
                    val cond = o.optString("conditionType").takeIf { it.isNotBlank() } ?: continue
                    add(
                        AlertRuleEntity(
                            exchange = ex,
                            symbol = sym,
                            conditionType = cond,
                            thresholdPrice = o.optDoubleNullable("thresholdPrice"),
                            signalName = o.optStringNullable("signalName"),
                            enabled = o.optBoolean("enabled", true),
                            lastTriggeredAtMs = null,
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            customMessage = o.optStringNullable("customMessage")
                        )
                    )
                }
            }

            val drawings = buildList {
                val arr = root.optList("drawings") ?: return@buildList
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        ChartDrawingEntity(
                            id = id,
                            exchange = o.optString("exchange"),
                            symbol = o.optString("symbol"),
                            toolType = o.optString("toolType"),
                            timeMs1 = o.optLong("timeMs1"),
                            price1 = o.optDouble("price1"),
                            timeMs2 = o.optLong("timeMs2"),
                            price2 = o.optDouble("price2"),
                            colorHex = o.optLong("colorHex", 0xFFCCFF00L),
                            strokeWidth = o.optDouble("strokeWidth", 2.5).toFloat().coerceIn(1f, 8f),
                            lineStyle = o.optString("lineStyle", "SOLID"),
                            labelText = o.optString("labelText", ""),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            price3 = o.optDouble("price3", 0.0),
                            isLocked = o.optBoolean("isLocked", false),
                            timeMs3 = o.optLong("timeMs3", 0L),
                            pointsJson = o.optString("pointsJson", "[]"),
                            styleConfigJson = o.optString("styleConfigJson", "{}"),
                            paneId = o.optString("paneId", "main"),
                            zOrder = o.optInt("zOrder", 0),
                            timeframeVisibilityJson = o.optString("timeframeVisibilityJson", "[]")
                        )
                    )
                }
            }

            ParsedBackup(
                prefs = prefs,
                pineScripts = scripts,
                watchlist = watchlist,
                customProviders = customProviders,
                alertRules = alertRules,
                drawings = drawings
            )
        }.getOrNull()
    }

    // ── Module 8: Separate Collection Export / Import Codecs ─────────────────

    fun exportIndicatorTemplatesJson(templates: List<IndicatorTemplate>): String {
        val list = templates.map { t ->
            linkedMapOf<String, Any?>(
                "id" to t.id,
                "name" to t.name,
                "descriptionEs" to t.descriptionEs,
                "descriptionEn" to t.descriptionEn,
                "indicatorIds" to t.indicatorIds,
                "isBuiltIn" to t.isBuiltIn
            )
        }
        val root = linkedMapOf<String, Any?>(
            "format" to TEMPLATES_FORMAT_TAG,
            "exportedAtMs" to System.currentTimeMillis(),
            "templates" to list
        )
        return buildString(256) { writeJsonValue(this, root, indent = 0) }
    }

    fun parseIndicatorTemplatesImport(rawJson: String): List<IndicatorTemplate>? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val arrList: List<Any?> = when {
                trimmed.startsWith("{") -> {
                    val root = PureJsonParser(trimmed).parseObject() ?: return null
                    val fmt = root.optString("format", "")
                    if (fmt.isNotBlank() && fmt != TEMPLATES_FORMAT_TAG) return null
                    root.optList("templates") ?: return null
                }
                trimmed.startsWith("[") -> {
                    val wrapped = """{"templates":$trimmed}"""
                    val root = PureJsonParser(wrapped).parseObject() ?: return null
                    root.optList("templates") ?: return null
                }
                else -> return null
            }
            val parsed = buildList {
                for (item in arrList) {
                    val o = item.asStringMap() ?: continue
                    val name = o.optString("name").trim().ifBlank { continue }
                    val id = o.optString("id").trim().ifBlank { "tpl_${UUID.randomUUID()}" }
                    val indicatorIds = o.optStringList("indicatorIds")
                        ?: o.optStringList("scriptIds")
                        ?: emptyList()
                    add(
                        IndicatorTemplate(
                            id = id,
                            name = name,
                            descriptionEs = o.optString("descriptionEs", ""),
                            descriptionEn = o.optString("descriptionEn", ""),
                            indicatorIds = indicatorIds,
                            isBuiltIn = false
                        )
                    )
                }
            }
            parsed.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun exportPineScriptText(title: String, sourceCode: String): String {
        val cleanTitle = title.trim().ifBlank { "TradeCanvas Script" }
        val trimmed = sourceCode.replace("\r\n", "\n").trim()
        val versionRegex = Regex("""^\s*//@version=\d+""", RegexOption.MULTILINE)
        val hasDecl = Regex("""^\s*(indicator|strategy)\s*\(""", RegexOption.MULTILINE).containsMatchIn(trimmed)
        return when {
            trimmed.isEmpty() -> "//@version=6\nindicator(\"$cleanTitle\", overlay=true)\nplot(close, title=\"Close\")\n"
            versionRegex.containsMatchIn(trimmed) && hasDecl -> "$trimmed\n"
            versionRegex.containsMatchIn(trimmed) -> {
                val normalized = versionRegex.replaceFirst(trimmed, "//@version=6")
                "$normalized\n"
            }
            hasDecl -> "//@version=6\n$trimmed\n"
            else -> "//@version=6\nindicator(\"$cleanTitle\", overlay=true)\n$trimmed\n"
        }
    }

    fun parsePineScriptImport(rawText: String, fallbackTitle: String = "Imported Pine"): Pair<String, String>? {
        val trimmed = rawText.replace("\r\n", "\n").trim()
        if (trimmed.isBlank()) return null
        // Reject raw JSON objects accidentally pasted instead of .pine text
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) return null
        val versionRegex = Regex("""^\s*//@version=\d+""", RegexOption.MULTILINE)
        val declRegex = Regex("""^\s*(?:indicator|strategy)\s*\(\s*["']([^"']+)["']""", RegexOption.MULTILINE)
        val extractedTitle = declRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val normalizedCode = when {
            versionRegex.containsMatchIn(trimmed) -> versionRegex.replaceFirst(trimmed, "//@version=6")
            declRegex.containsMatchIn(trimmed) -> "//@version=6\n$trimmed"
            else -> "//@version=6\nindicator(\"$extractedTitle\", overlay=true)\n$trimmed"
        }
        return extractedTitle to normalizedCode
    }

    fun exportSymbolDrawingsJson(symbol: String, drawings: List<ChartDrawingEntity>): String {
        val list = drawings.map { d ->
            linkedMapOf<String, Any?>(
                "id" to d.id,
                "exchange" to d.exchange,
                "symbol" to d.symbol,
                "toolType" to d.toolType,
                "timeMs1" to d.timeMs1,
                "price1" to d.price1,
                "timeMs2" to d.timeMs2,
                "price2" to d.price2,
                "colorHex" to d.colorHex,
                "strokeWidth" to d.strokeWidth.toDouble(),
                "lineStyle" to d.lineStyle,
                "labelText" to d.labelText,
                "createdAtMs" to d.createdAtMs,
                "price3" to d.price3,
                "isLocked" to d.isLocked,
                "timeMs3" to d.timeMs3,
                "pointsJson" to d.pointsJson,
                "styleConfigJson" to d.styleConfigJson,
                "paneId" to d.paneId,
                "zOrder" to d.zOrder,
                "timeframeVisibilityJson" to d.timeframeVisibilityJson
            )
        }
        val root = linkedMapOf<String, Any?>(
            "format" to SYMBOL_DRAWINGS_FORMAT_TAG,
            "symbol" to symbol,
            "exportedAtMs" to System.currentTimeMillis(),
            "drawings" to list
        )
        return buildString(512) { writeJsonValue(this, root, indent = 0) }
    }

    fun parseSymbolDrawingsImport(
        rawJson: String,
        targetExchange: String,
        targetSymbol: String
    ): List<ChartDrawingEntity>? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val root = PureJsonParser(trimmed).parseObject() ?: return null
            val fmt = root.optString("format", "")
            if (fmt != SYMBOL_DRAWINGS_FORMAT_TAG && fmt != FORMAT_TAG) return null
            val arr = root.optList("drawings") ?: return null
            buildList {
                for (item in arr) {
                    val o = item.asStringMap() ?: continue
                    val toolType = o.optString("toolType").trim().ifBlank { continue }
                    add(
                        ChartDrawingEntity(
                            id = o.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                            exchange = targetExchange,
                            symbol = targetSymbol,
                            toolType = toolType,
                            timeMs1 = o.optLong("timeMs1"),
                            price1 = o.optDouble("price1"),
                            timeMs2 = o.optLong("timeMs2"),
                            price2 = o.optDouble("price2"),
                            colorHex = o.optLong("colorHex", 0xFFCCFF00L),
                            strokeWidth = o.optDouble("strokeWidth", 2.5).toFloat().coerceIn(1f, 8f),
                            lineStyle = o.optString("lineStyle", "SOLID"),
                            labelText = o.optString("labelText", ""),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            price3 = o.optDouble("price3", 0.0),
                            isLocked = o.optBoolean("isLocked", false),
                            timeMs3 = o.optLong("timeMs3", 0L),
                            pointsJson = o.optString("pointsJson", "[]"),
                            styleConfigJson = o.optString("styleConfigJson", "{}"),
                            paneId = o.optString("paneId", "main"),
                            zOrder = o.optInt("zOrder", 0),
                            timeframeVisibilityJson = o.optString("timeframeVisibilityJson", "[]")
                        )
                    )
                }
            }
        }.getOrNull()
    }

    private fun writeJsonValue(sb: StringBuilder, value: Any?, indent: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Number -> {
                val d = value.toDouble()
                if (d.isNaN() || d.isInfinite()) sb.append("0") else sb.append(value.toString())
            }
            is String -> writeEscapedString(sb, value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append("{\n")
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(",\n")
                    first = false
                    repeat(indent + 2) { sb.append(' ') }
                    writeEscapedString(sb, k.toString())
                    sb.append(": ")
                    writeJsonValue(sb, v, indent + 2)
                }
                sb.append('\n')
                repeat(indent) { sb.append(' ') }
                sb.append('}')
            }
            is Iterable<*> -> {
                val list = value.toList()
                if (list.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                list.forEachIndexed { idx, elem ->
                    if (idx > 0) sb.append(",\n")
                    repeat(indent + 2) { sb.append(' ') }
                    writeJsonValue(sb, elem, indent + 2)
                }
                sb.append('\n')
                repeat(indent) { sb.append(' ') }
                sb.append(']')
            }
            else -> writeEscapedString(sb, value.toString())
        }
    }

    private fun writeEscapedString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u%04x".format(ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }
}

private class PureJsonParser(private val src: String) {
    private var idx = 0

    fun parseObject(): Map<String, Any?>? {
        skipWs()
        val parsed = parseValue()
        skipWs()
        if (idx != src.length) return null
        return parsed.asStringMap()
    }

    private fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) throw IllegalArgumentException("Unexpected EOF")
        return when (val ch = src[idx]) {
            '{' -> parseObj()
            '[' -> parseArr()
            '"' -> parseStr()
            't' -> {
                expectLiteral("true")
                true
            }
            'f' -> {
                expectLiteral("false")
                false
            }
            'n' -> {
                expectLiteral("null")
                null
            }
            '-', in '0'..'9' -> parseNum()
            else -> throw IllegalArgumentException("Unexpected char: $ch")
        }
    }

    private fun parseObj(): Map<String, Any?> {
        idx++ // '{'
        skipWs()
        val map = LinkedHashMap<String, Any?>()
        if (peek() == '}') {
            idx++
            return map
        }
        while (true) {
            skipWs()
            if (peek() != '"') throw IllegalArgumentException("Expected key")
            val key = parseStr()
            skipWs()
            if (peek() != ':') throw IllegalArgumentException("Expected ':'")
            idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            when (peek()) {
                ',' -> idx++
                '}' -> {
                    idx++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}'")
            }
        }
    }

    private fun parseArr(): List<Any?> {
        idx++ // '['
        skipWs()
        val list = ArrayList<Any?>()
        if (peek() == ']') {
            idx++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> idx++
                ']' -> {
                    idx++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']'")
            }
        }
    }

    private fun parseStr(): String {
        idx++ // '"'
        val sb = StringBuilder()
        while (idx < src.length) {
            val ch = src[idx++]
            if (ch == '"') return sb.toString()
            if (ch == '\\') {
                if (idx >= src.length) throw IllegalArgumentException("Unterminated escape")
                when (val esc = src[idx++]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (idx + 4 > src.length) throw IllegalArgumentException("Bad unicode")
                        val code = src.substring(idx, idx + 4).toInt(16)
                        sb.append(code.toChar())
                        idx += 4
                    }
                    else -> throw IllegalArgumentException("Bad escape: $esc")
                }
            } else {
                sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNum(): Number {
        val start = idx
        if (src[idx] == '-') idx++
        while (idx < src.length && src[idx] in '0'..'9') idx++
        var isFloat = false
        if (idx < src.length && src[idx] == '.') {
            isFloat = true
            idx++
            while (idx < src.length && src[idx] in '0'..'9') idx++
        }
        if (idx < src.length && (src[idx] == 'e' || src[idx] == 'E')) {
            isFloat = true
            idx++
            if (idx < src.length && (src[idx] == '+' || src[idx] == '-')) idx++
            while (idx < src.length && src[idx] in '0'..'9') idx++
        }
        val raw = src.substring(start, idx)
        return if (isFloat) {
            raw.toDouble()
        } else {
            raw.toLongOrNull() ?: raw.toDouble()
        }
    }

    private fun expectLiteral(lit: String) {
        if (!src.startsWith(lit, idx)) throw IllegalArgumentException("Expected $lit")
        idx += lit.length
    }

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    private fun peek(): Char {
        if (idx >= src.length) throw IllegalArgumentException("Unexpected EOF")
        return src[idx]
    }
}

private fun Any?.asStringMap(): Map<String, Any?>? {
    @Suppress("UNCHECKED_CAST")
    return this as? Map<String, Any?>
}

private fun Map<String, Any?>.optMap(key: String): Map<String, Any?>? = this[key].asStringMap()

private fun Map<String, Any?>.optList(key: String): List<Any?>? = this[key] as? List<*>

private fun Map<String, Any?>.optString(key: String, default: String = ""): String =
    when (val v = this[key]) {
        null -> default
        is String -> v
        else -> v.toString()
    }

private fun Map<String, Any?>.optStringNullable(key: String): String? =
    when (val v = this[key]) {
        null -> null
        is String -> v
        else -> v.toString()
    }

private fun Map<String, Any?>.optBoolean(key: String, default: Boolean = false): Boolean =
    when (val v = this[key]) {
        is Boolean -> v
        is String -> v.toBooleanStrictOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.optInt(key: String, default: Int = 0): Int =
    when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.optLong(key: String, default: Long = 0L): Long =
    when (val v = this[key]) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.optDouble(key: String, default: Double = 0.0): Double =
    when (val v = this[key]) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.optDoubleNullable(key: String): Double? =
    when (val v = this[key]) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull()
        else -> null
    }

private fun Map<String, Any?>.optStringSet(key: String): Set<String>? {
    val arr = this[key] as? List<*> ?: return null
    val set = LinkedHashSet<String>(arr.size)
    for (item in arr) {
        val s = item?.toString().orEmpty()
        if (s.isNotBlank()) set.add(s)
    }
    return set
}

private fun Map<String, Any?>.optStringList(key: String): List<String>? {
    val arr = this[key] as? List<*> ?: return null
    val list = ArrayList<String>(arr.size)
    for (item in arr) {
        val s = item?.toString().orEmpty()
        if (s.isNotBlank()) list.add(s)
    }
    return list
}
