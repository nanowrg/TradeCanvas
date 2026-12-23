package com.example.data.cloud

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppPrefs
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.PineScriptEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.security.UrlSecurityValidator
import com.example.i18n.AppLanguage
import com.example.model.BoxSizingMode
import com.example.model.ChartType
import com.example.model.Timeframe
import com.example.ui.chart.DrawingJsonCodec
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.IndicatorTemplate
import com.example.ui.chart.MagnetMode
import com.example.ui.chart.TemplateJsonCodec
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

sealed interface FirestoreErrorUi {
    data class PermissionDenied(val detail: String) : FirestoreErrorUi
    data class NetworkUnavailable(val detail: String) : FirestoreErrorUi
    data class Conflict(val detail: String) : FirestoreErrorUi
    data class Generic(val detail: String) : FirestoreErrorUi
}

object FirestoreSyncModels {

    private val SAFE_ID_REGEX = Regex("[^A-Za-z0-9._-]")

    fun safeDocId(raw: String): String {
        val cleaned = raw.trim().replace(SAFE_ID_REGEX, "_").take(120)
        return cleaned.ifBlank { sha256Short(raw) }
    }

    fun watchlistDocId(exchange: String, symbol: String): String =
        safeDocId("${exchange.uppercase()}__${symbol.uppercase()}").take(128)

    fun alertRuleDocId(rule: AlertRuleEntity): String {
        val raw = listOf(
            rule.exchange.uppercase(),
            rule.symbol.uppercase(),
            rule.conditionType.uppercase(),
            rule.thresholdPrice?.let { String.format(java.util.Locale.US, "%.8f", it) }.orEmpty(),
            rule.signalName.orEmpty(),
            rule.createdAtMs.toString()
        ).joinToString("|")
        return "rule_${sha256Short(raw)}"
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    fun handleFirestoreError(tag: String, error: Throwable): FirestoreErrorUi {
        if (error is FirebaseFirestoreException) {
            if (BuildConfig.DEBUG) {
                Log.e(tag, "Firestore error [${error.code}]: ${error.message}", error)
            } else {
                Log.e(tag, "Firestore error [${error.code}]")
            }
            return when (error.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    FirestoreErrorUi.PermissionDenied(error.localizedMessage ?: "Permission denied")
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    FirestoreErrorUi.NetworkUnavailable(error.localizedMessage ?: "Network unavailable")
                FirebaseFirestoreException.Code.ABORTED,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                    FirestoreErrorUi.Conflict(error.localizedMessage ?: "Sync conflict")
                else ->
                    FirestoreErrorUi.Generic(error.localizedMessage ?: "Sync failed")
            }
        }
        if (BuildConfig.DEBUG) {
            Log.e(tag, "Unexpected sync error: ${error.message}", error)
        } else {
            Log.e(tag, "Unexpected sync error [${error.javaClass.simpleName}]")
        }
        return FirestoreErrorUi.Generic(error.localizedMessage ?: "Sync failed")
    }

    fun userProfileToCreateMap(uid: String, email: String, displayName: String, syncAtMs: Long): Map<String, Any> =
        hashMapOf(
            "userId" to uid,
            "email" to email.take(200),
            "displayName" to displayName.take(120),
            "lastSyncAtMs" to syncAtMs.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun userProfileToUpdateMap(syncAtMs: Long): Map<String, Any> =
        hashMapOf(
            "lastSyncAtMs" to syncAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun prefsToMap(uid: String, prefs: AppPrefs, updatedAtMs: Long): Map<String, Any> {
        val safeWebhook = prefs.webhookUrl.trim().let { url ->
            if (url.isNotEmpty() && UrlSecurityValidator.validateHttpsEndpoint(url).isValid) url.take(512) else ""
        }
        val drawingTemplatesMaps = TemplateJsonCodec.decodeDrawingTemplates(prefs.customDrawingTemplatesJson)
            .take(100)
            .map { tpl ->
                hashMapOf<String, Any>(
                    "id" to tpl.id,
                    "name" to tpl.name,
                    "toolType" to tpl.toolType,
                    "colorHex" to tpl.colorHex,
                    "strokeWidth" to tpl.strokeWidth.toDouble(),
                    "lineStyle" to tpl.lineStyle,
                    "styleConfig" to styleConfigToMap(tpl.styleConfig)
                )
            }
        val indicatorTemplatesMaps = TemplateJsonCodec.decodeIndicatorTemplates(prefs.customIndicatorTemplatesJson)
            .take(100)
            .map { tpl ->
                hashMapOf<String, Any>(
                    "id" to tpl.id,
                    "name" to tpl.name,
                    "descriptionEs" to tpl.descriptionEs,
                    "descriptionEn" to tpl.descriptionEn,
                    "indicatorIds" to tpl.indicatorIds,
                    "isBuiltIn" to tpl.isBuiltIn
                )
            }
        return hashMapOf(
            "userId" to uid,
            "language" to prefs.language.code,
            "preferRestPolling" to prefs.preferRestPolling,
            "webhookUrl" to safeWebhook,
            "showGrid" to prefs.showGrid,
            "showVolume" to prefs.showVolume,
            "showCountdown" to prefs.showCountdown,
            "showLegendHud" to prefs.showLegendHud,
            "crosshairMagnet" to prefs.crosshairMagnet,
            "bullCandleColorHex" to prefs.bullCandleColorHex,
            "bearCandleColorHex" to prefs.bearCandleColorHex,
            "historyTargetBars" to prefs.historyTargetBars.coerceIn(1000, 25000),
            "alertSoundEnabled" to prefs.alertSoundEnabled,
            "alertVibrateEnabled" to prefs.alertVibrateEnabled,
            "backgroundAlertsEnabled" to prefs.backgroundAlertsEnabled,
            "drawingColorHex" to prefs.drawingColorHex,
            "fullScreenImmersive" to prefs.fullScreenImmersive,
            "isDarkMode" to prefs.isDarkMode,
            "themePresetId" to prefs.themePresetId.take(80).ifBlank { "MONOCHROME" },
            "accentColorHex" to prefs.accentColorHex,
            "chartBgColorHex" to prefs.chartBgColorHex,
            "chartSurfaceColorHex" to prefs.chartSurfaceColorHex,
            "gridColorHex" to prefs.gridColorHex,
            "subpaneHeightFraction" to prefs.subpaneHeightFraction.toDouble(),
            "chartType" to prefs.chartType.code,
            "hiddenProviderIds" to prefs.hiddenProviderIds.toList().take(200),
            "favoriteDrawingTools" to prefs.favoriteDrawingTools.toList().take(100),
            "favoriteIndicatorIds" to prefs.favoriteIndicatorIds.toList().take(200),
            "hiddenIndicatorIds" to prefs.hiddenIndicatorIds.toList().take(200),
            "subpaneOrder" to prefs.subpaneOrder.take(100),
            "favoriteTimeframes" to prefs.favoriteTimeframes.toList().take(20),
            "showWatermark" to prefs.showWatermark,
            "priceScaleMode" to prefs.priceScaleMode.take(32).ifBlank { "LINEAR" },
            "invertPriceAxis" to prefs.invertPriceAxis,
            "hideAllDrawings" to prefs.hideAllDrawings,
            "lockAllDrawings" to prefs.lockAllDrawings,
            "directDrawMode" to prefs.directDrawMode,
            "drawingStrokeWidth" to prefs.drawingStrokeWidth.toDouble(),
            "drawingAngleSnap" to prefs.drawingAngleSnap,
            "showFloatingDrawingRail" to prefs.showFloatingDrawingRail,
            "recentDrawingTools" to prefs.recentDrawingTools.take(6),
            "magnetMode" to prefs.resolvedMagnetMode.code,
            "customDrawingTemplates" to drawingTemplatesMaps,
            "customIndicatorTemplates" to indicatorTemplatesMaps,
            "chartBoxSizingMode" to prefs.chartBoxSizingMode.take(32).ifBlank { "ATR" },
            "chartBoxAtrLength" to prefs.chartBoxAtrLength.coerceIn(2, 200),
            "chartBoxFixedSize" to prefs.chartBoxFixedSize.coerceAtLeast(0.0),
            "chartBoxReversalAmount" to prefs.chartBoxReversalAmount.coerceIn(1, 10),
            "chartLineBreakCount" to prefs.chartLineBreakCount.coerceIn(1, 10),
            "multiChartEnabled" to prefs.multiChartEnabled,
            "syncDrawingsBySymbol" to prefs.syncDrawingsBySymbol,
            "secondaryProviderId" to prefs.secondaryProviderId.take(64).ifBlank { "BITGET_FUTURES" },
            "secondarySymbol" to prefs.secondarySymbol.take(64).ifBlank { "ETHUSDT" },
            "secondaryTimeframe" to prefs.secondaryTimeframe.code,
            "activeWatchlistGroupId" to prefs.activeWatchlistGroupId.take(128),
            "textColorHex" to prefs.textColorHex,
            "fontFamilyId" to prefs.fontFamilyId.take(64).ifBlank { "DEFAULT" },
            "iconPackId" to prefs.iconPackId.take(64).ifBlank { "MATERIAL_EXPRESSIVE" },
            "autoSaveIntervalMinutes" to prefs.autoSaveIntervalMinutes,
            "floatingRailHorizontal" to prefs.floatingRailHorizontal,
            "floatingRailOffsetX" to prefs.floatingRailOffsetX,
            "floatingRailOffsetY" to prefs.floatingRailOffsetY,
            "posProfitColorHex" to prefs.posProfitColorHex,
            "posLossColorHex" to prefs.posLossColorHex,
            "posEntryColorHex" to prefs.posEntryColorHex,
            "customTimeframes" to prefs.customTimeframes.take(30),
            "watchlistShowDescriptions" to prefs.watchlistShowDescriptions,
            "watchlistShowLogos" to prefs.watchlistShowLogos,
            "watchlistShowFlags" to prefs.watchlistShowFlags,
            "watchlistCompactChange" to prefs.watchlistCompactChange,
            "appFontScale" to prefs.appFontScale.coerceIn(0.85f, 1.45f).toDouble(),
            "chartFontScale" to prefs.chartFontScale.coerceIn(0.85f, 1.55f).toDouble(),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun prefsFromDoc(doc: DocumentSnapshot, fallback: AppPrefs): Pair<AppPrefs, Long>? {
        if (!doc.exists()) return null
        val updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        val rawWebhook = doc.getString("webhookUrl").orEmpty().trim()
        val safeWebhook = if (rawWebhook.isNotEmpty() && UrlSecurityValidator.validateHttpsEndpoint(rawWebhook).isValid) {
            rawWebhook
        } else ""

        val drawingTpls = decodeDrawingTemplatesFromMaps(doc.get("customDrawingTemplates") as? List<*>)
        val indicatorTpls = decodeIndicatorTemplatesFromMaps(doc.get("customIndicatorTemplates") as? List<*>)

        val magnetBool = doc.getBoolean("crosshairMagnet") ?: fallback.crosshairMagnet
        val rawMagnet = doc.getString("magnetMode") ?: if (magnetBool) "STRONG" else "OFF"
        val resolvedMagnet = if (!magnetBool) MagnetMode.OFF else MagnetMode.fromCode(rawMagnet)

        val restored = fallback.copy(
            language = AppLanguage.fromCode(doc.getString("language") ?: fallback.language.code),
            preferRestPolling = doc.getBoolean("preferRestPolling") ?: fallback.preferRestPolling,
            webhookUrl = safeWebhook,
            showGrid = doc.getBoolean("showGrid") ?: fallback.showGrid,
            showVolume = doc.getBoolean("showVolume") ?: fallback.showVolume,
            showCountdown = doc.getBoolean("showCountdown") ?: fallback.showCountdown,
            showLegendHud = doc.getBoolean("showLegendHud") ?: fallback.showLegendHud,
            crosshairMagnet = resolvedMagnet.isEnabled,
            bullCandleColorHex = doc.getLong("bullCandleColorHex") ?: fallback.bullCandleColorHex,
            bearCandleColorHex = doc.getLong("bearCandleColorHex") ?: fallback.bearCandleColorHex,
            historyTargetBars = (doc.getLong("historyTargetBars")?.toInt() ?: fallback.historyTargetBars).coerceIn(1000, 25000),
            alertSoundEnabled = doc.getBoolean("alertSoundEnabled") ?: fallback.alertSoundEnabled,
            alertVibrateEnabled = doc.getBoolean("alertVibrateEnabled") ?: fallback.alertVibrateEnabled,
            backgroundAlertsEnabled = doc.getBoolean("backgroundAlertsEnabled") ?: fallback.backgroundAlertsEnabled,
            drawingColorHex = doc.getLong("drawingColorHex") ?: fallback.drawingColorHex,
            fullScreenImmersive = doc.getBoolean("fullScreenImmersive") ?: fallback.fullScreenImmersive,
            isDarkMode = doc.getBoolean("isDarkMode") ?: fallback.isDarkMode,
            themePresetId = doc.getString("themePresetId") ?: fallback.themePresetId,
            accentColorHex = doc.getLong("accentColorHex") ?: fallback.accentColorHex,
            chartBgColorHex = doc.getLong("chartBgColorHex") ?: fallback.chartBgColorHex,
            chartSurfaceColorHex = doc.getLong("chartSurfaceColorHex") ?: fallback.chartSurfaceColorHex,
            gridColorHex = doc.getLong("gridColorHex") ?: fallback.gridColorHex,
            subpaneHeightFraction = (doc.getDouble("subpaneHeightFraction")?.toFloat() ?: fallback.subpaneHeightFraction)
                .coerceIn(0.14f, 0.68f),
            chartType = ChartType.fromCode(doc.getString("chartType") ?: fallback.chartType.code),
            hiddenProviderIds = doc.readStringList("hiddenProviderIds").toSet(),
            favoriteDrawingTools = doc.readStringList("favoriteDrawingTools").toSet().ifEmpty { fallback.favoriteDrawingTools },
            favoriteIndicatorIds = doc.readStringList("favoriteIndicatorIds").toSet(),
            hiddenIndicatorIds = doc.readStringList("hiddenIndicatorIds").toSet(),
            subpaneOrder = doc.readStringList("subpaneOrder"),
            favoriteTimeframes = doc.readStringList("favoriteTimeframes").toSet().ifEmpty { fallback.favoriteTimeframes },
            showWatermark = doc.getBoolean("showWatermark") ?: fallback.showWatermark,
            priceScaleMode = doc.getString("priceScaleMode") ?: fallback.priceScaleMode,
            invertPriceAxis = doc.getBoolean("invertPriceAxis") ?: fallback.invertPriceAxis,
            hideAllDrawings = doc.getBoolean("hideAllDrawings") ?: fallback.hideAllDrawings,
            lockAllDrawings = doc.getBoolean("lockAllDrawings") ?: fallback.lockAllDrawings,
            directDrawMode = doc.getBoolean("directDrawMode") ?: fallback.directDrawMode,
            drawingStrokeWidth = (doc.getDouble("drawingStrokeWidth")?.toFloat() ?: fallback.drawingStrokeWidth)
                .coerceIn(1f, 8f),
            drawingAngleSnap = doc.getBoolean("drawingAngleSnap") ?: fallback.drawingAngleSnap,
            showFloatingDrawingRail = doc.getBoolean("showFloatingDrawingRail") ?: fallback.showFloatingDrawingRail,
            recentDrawingTools = doc.readStringList("recentDrawingTools").take(6),
            magnetMode = resolvedMagnet.code,
            customDrawingTemplatesJson = if (drawingTpls != null) TemplateJsonCodec.encodeDrawingTemplates(drawingTpls) else fallback.customDrawingTemplatesJson,
            customIndicatorTemplatesJson = if (indicatorTpls != null) TemplateJsonCodec.encodeIndicatorTemplates(indicatorTpls) else fallback.customIndicatorTemplatesJson,
            chartBoxSizingMode = BoxSizingMode.fromCode(doc.getString("chartBoxSizingMode") ?: fallback.chartBoxSizingMode).code,
            chartBoxAtrLength = (doc.getLong("chartBoxAtrLength")?.toInt() ?: fallback.chartBoxAtrLength).coerceIn(2, 200),
            chartBoxFixedSize = (doc.getDouble("chartBoxFixedSize") ?: fallback.chartBoxFixedSize).coerceAtLeast(0.0),
            chartBoxReversalAmount = (doc.getLong("chartBoxReversalAmount")?.toInt() ?: fallback.chartBoxReversalAmount).coerceIn(1, 10),
            chartLineBreakCount = (doc.getLong("chartLineBreakCount")?.toInt() ?: fallback.chartLineBreakCount).coerceIn(1, 10),
            multiChartEnabled = doc.getBoolean("multiChartEnabled") ?: fallback.multiChartEnabled,
            syncDrawingsBySymbol = doc.getBoolean("syncDrawingsBySymbol") ?: fallback.syncDrawingsBySymbol,
            secondaryProviderId = doc.getString("secondaryProviderId") ?: fallback.secondaryProviderId,
            secondarySymbol = doc.getString("secondarySymbol") ?: fallback.secondarySymbol,
            secondaryTimeframe = Timeframe.fromCode(doc.getString("secondaryTimeframe") ?: fallback.secondaryTimeframe.code),
            activeWatchlistGroupId = doc.getString("activeWatchlistGroupId") ?: fallback.activeWatchlistGroupId,
            textColorHex = doc.getLong("textColorHex") ?: fallback.textColorHex,
            fontFamilyId = doc.getString("fontFamilyId") ?: fallback.fontFamilyId,
            iconPackId = doc.getString("iconPackId") ?: fallback.iconPackId,
            autoSaveIntervalMinutes = (doc.getLong("autoSaveIntervalMinutes")?.toInt() ?: fallback.autoSaveIntervalMinutes)
                .let { if (it in listOf(0, 1, 5, 15, 30)) it else fallback.autoSaveIntervalMinutes },
            floatingRailHorizontal = doc.getBoolean("floatingRailHorizontal") ?: fallback.floatingRailHorizontal,
            floatingRailOffsetX = doc.getLong("floatingRailOffsetX")?.toInt() ?: fallback.floatingRailOffsetX,
            floatingRailOffsetY = doc.getLong("floatingRailOffsetY")?.toInt() ?: fallback.floatingRailOffsetY,
            posProfitColorHex = doc.getLong("posProfitColorHex") ?: fallback.posProfitColorHex,
            posLossColorHex = doc.getLong("posLossColorHex") ?: fallback.posLossColorHex,
            posEntryColorHex = doc.getLong("posEntryColorHex") ?: fallback.posEntryColorHex,
            customTimeframes = doc.readStringList("customTimeframes").ifEmpty { fallback.customTimeframes },
            watchlistShowDescriptions = doc.getBoolean("watchlistShowDescriptions") ?: fallback.watchlistShowDescriptions,
            watchlistShowLogos = doc.getBoolean("watchlistShowLogos") ?: fallback.watchlistShowLogos,
            watchlistShowFlags = doc.getBoolean("watchlistShowFlags") ?: fallback.watchlistShowFlags,
            watchlistCompactChange = doc.getBoolean("watchlistCompactChange") ?: fallback.watchlistCompactChange,
            appFontScale = (doc.getDouble("appFontScale")?.toFloat() ?: fallback.appFontScale).coerceIn(0.85f, 1.45f),
            chartFontScale = (doc.getDouble("chartFontScale")?.toFloat() ?: fallback.chartFontScale).coerceIn(0.85f, 1.55f)
        )
        return restored to updatedAtMs
    }

    fun watchlistItemToMap(
        uid: String,
        entity: WatchlistEntity,
        deleted: Boolean = false,
        updatedAtMs: Long = System.currentTimeMillis()
    ): Map<String, Any> = hashMapOf(
        "userId" to uid,
        "exchange" to entity.exchange.take(64).ifBlank { "BITGET_FUTURES" },
        "symbol" to entity.symbol.take(64).ifBlank { "BTCUSDT" },
        "displayName" to entity.displayName.take(100),
        "description" to entity.description.take(240),
        "assetClass" to entity.assetClass.take(32).ifBlank { "CRYPTO" },
        "timezone" to entity.timezone.take(64).ifBlank { "UTC" },
        "minTick" to entity.minTick.coerceAtLeast(1e-8),
        "isFavorite" to entity.isFavorite,
        "sortOrder" to entity.sortOrder,
        "deleted" to deleted,
        "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    data class SyncedWatchlistItem(
        val entity: WatchlistEntity,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun watchlistItemFromDoc(doc: DocumentSnapshot): SyncedWatchlistItem? {
        if (!doc.exists()) return null
        val ex = doc.getString("exchange")?.takeIf { it.isNotBlank() } ?: return null
        val sym = doc.getString("symbol")?.takeIf { it.isNotBlank() } ?: return null
        return SyncedWatchlistItem(
            entity = WatchlistEntity(
                exchange = ex,
                symbol = sym,
                displayName = doc.getString("displayName") ?: sym,
                description = doc.getString("description") ?: sym,
                assetClass = doc.getString("assetClass") ?: "CRYPTO",
                timezone = doc.getString("timezone") ?: "UTC",
                minTick = (doc.getDouble("minTick") ?: 0.01).coerceAtLeast(1e-8),
                isFavorite = doc.getBoolean("isFavorite") ?: false,
                sortOrder = doc.getLong("sortOrder")?.toInt() ?: 100
            ),
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        )
    }

    fun watchlistGroupToMap(
        uid: String,
        group: WatchlistGroupEntity,
        items: List<WatchlistGroupItemEntity>,
        deleted: Boolean = false,
        updatedAtMs: Long = System.currentTimeMillis()
    ): Map<String, Any> = hashMapOf(
        "userId" to uid,
        "name" to group.name.take(80).ifBlank { "List" },
        "colorHex" to group.colorHex,
        "sortOrder" to group.sortOrder,
        "items" to items.take(250).map { item ->
            hashMapOf<String, Any>(
                "exchange" to item.exchange.take(64),
                "symbol" to item.symbol.take(64),
                "sortOrder" to item.sortOrder,
                "sectionName" to item.sectionName.take(48),
                "flagColorHex" to item.flagColorHex
            )
        },
        "deleted" to deleted,
        "createdAtMs" to group.createdAtMs.coerceAtLeast(0L),
        "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    data class SyncedWatchlistGroup(
        val group: WatchlistGroupEntity,
        val items: List<WatchlistGroupItemEntity>,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun watchlistGroupFromDoc(doc: DocumentSnapshot): SyncedWatchlistGroup? {
        if (!doc.exists()) return null
        val id = doc.id
        val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return null
        val group = WatchlistGroupEntity(
            id = id,
            name = name,
            colorHex = doc.getLong("colorHex") ?: 0xFF00E676L,
            sortOrder = doc.getLong("sortOrder")?.toInt() ?: 0,
            createdAtMs = doc.getLong("createdAtMs") ?: 0L
        )
        val rawItems = doc.get("items") as? List<*> ?: emptyList<Any?>()
        val parsedItems = rawItems.mapIndexedNotNull { idx, elem ->
            val m = elem as? Map<*, *> ?: return@mapIndexedNotNull null
            val ex = m["exchange"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val sym = m["symbol"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val order = (m["sortOrder"] as? Number)?.toInt() ?: idx
            val sec = m["sectionName"]?.toString().orEmpty().take(48)
            val flag = (m["flagColorHex"] as? Number)?.toLong() ?: 0L
            WatchlistGroupItemEntity(
                groupId = id,
                exchange = ex,
                symbol = sym,
                sortOrder = order,
                sectionName = sec,
                flagColorHex = flag
            )
        }
        return SyncedWatchlistGroup(
            group = group,
            items = parsedItems,
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        )
    }

    fun drawingToMap(
        uid: String,
        entity: ChartDrawingEntity,
        deleted: Boolean = false,
        updatedAtMs: Long = System.currentTimeMillis()
    ): Map<String, Any> {
        val points = DrawingJsonCodec.decodePointsJson(entity.pointsJson)
            .take(500)
            .map { (t, p) -> hashMapOf<String, Any>("t" to t, "p" to p) }
        val tfVis = DrawingJsonCodec.decodeTimeframeVisibility(entity.timeframeVisibilityJson)
            .take(20)
        val styleCfg = styleConfigToMap(DrawingStyleConfig.fromJson(entity.styleConfigJson))

        return hashMapOf(
            "userId" to uid,
            "exchange" to entity.exchange.take(64).ifBlank { "BITGET_FUTURES" },
            "symbol" to entity.symbol.take(64).ifBlank { "BTCUSDT" },
            "toolType" to entity.toolType.take(48).ifBlank { "TREND_LINE" },
            "timeMs1" to entity.timeMs1,
            "price1" to entity.price1,
            "timeMs2" to entity.timeMs2,
            "price2" to entity.price2,
            "timeMs3" to entity.timeMs3,
            "price3" to entity.price3,
            "colorHex" to entity.colorHex,
            "strokeWidth" to entity.strokeWidth.toDouble(),
            "lineStyle" to entity.lineStyle.take(32).ifBlank { "SOLID" },
            "labelText" to entity.labelText.take(1000),
            "isLocked" to entity.isLocked,
            "paneId" to entity.paneId.take(64).ifBlank { "main" },
            "zOrder" to entity.zOrder,
            "points" to points,
            "styleConfig" to styleCfg,
            "timeframeVisibility" to tfVis,
            "deleted" to deleted,
            "createdAtMs" to entity.createdAtMs.coerceAtLeast(0L),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    data class SyncedDrawing(
        val entity: ChartDrawingEntity,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun drawingFromDoc(doc: DocumentSnapshot): SyncedDrawing? {
        if (!doc.exists()) return null
        val ex = doc.getString("exchange")?.takeIf { it.isNotBlank() } ?: return null
        val sym = doc.getString("symbol")?.takeIf { it.isNotBlank() } ?: return null
        val tool = doc.getString("toolType")?.takeIf { it.isNotBlank() } ?: return null

        val rawPoints = doc.get("points") as? List<*> ?: emptyList<Any?>()
        val points = rawPoints.mapNotNull { elem ->
            val m = elem as? Map<*, *> ?: return@mapNotNull null
            val t = (m["t"] as? Number)?.toLong() ?: return@mapNotNull null
            val p = (m["p"] as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: return@mapNotNull null
            t to p
        }
        val tfVis = doc.readStringList("timeframeVisibility")
        val styleCfg = styleConfigFromMap(doc.get("styleConfig") as? Map<*, *>)

        return SyncedDrawing(
            entity = ChartDrawingEntity(
                id = doc.id,
                exchange = ex,
                symbol = sym,
                toolType = tool,
                timeMs1 = doc.getLong("timeMs1") ?: 0L,
                price1 = doc.getDouble("price1") ?: 0.0,
                timeMs2 = doc.getLong("timeMs2") ?: 0L,
                price2 = doc.getDouble("price2") ?: 0.0,
                colorHex = doc.getLong("colorHex") ?: 0xFFCCFF00L,
                strokeWidth = (doc.getDouble("strokeWidth")?.toFloat() ?: 2.5f).coerceIn(1f, 8f),
                lineStyle = doc.getString("lineStyle") ?: "SOLID",
                labelText = doc.getString("labelText") ?: "",
                createdAtMs = doc.getLong("createdAtMs") ?: 0L,
                price3 = doc.getDouble("price3") ?: 0.0,
                isLocked = doc.getBoolean("isLocked") ?: false,
                timeMs3 = doc.getLong("timeMs3") ?: 0L,
                pointsJson = DrawingJsonCodec.encodePointsJson(points),
                styleConfigJson = styleCfg.toJson(),
                paneId = doc.getString("paneId") ?: "main",
                zOrder = doc.getLong("zOrder")?.toInt() ?: 0,
                timeframeVisibilityJson = DrawingJsonCodec.encodeTimeframeVisibility(tfVis)
            ),
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        )
    }

    fun pineScriptToMap(
        uid: String,
        entity: PineScriptEntity,
        deleted: Boolean = false,
        updatedAtMs: Long = entity.updatedAtMs.coerceAtLeast(System.currentTimeMillis())
    ): Map<String, Any> {
        val overridesMap = jsonObjectToMap(entity.inputOverridesJson)
        val src = if (entity.isBuiltIn) "" else entity.sourceCode.take(120_000)
        return hashMapOf(
            "userId" to uid,
            "title" to entity.title.take(120).ifBlank { "Pine Script" },
            "sourceCode" to src,
            "isBuiltIn" to entity.isBuiltIn,
            "isActive" to entity.isActive,
            "inputOverrides" to overridesMap,
            "deleted" to deleted,
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    data class SyncedPineScript(
        val entity: PineScriptEntity,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun pineScriptFromDoc(doc: DocumentSnapshot): SyncedPineScript? {
        if (!doc.exists()) return null
        val title = doc.getString("title")?.takeIf { it.isNotBlank() } ?: return null
        val overridesMap = doc.get("inputOverrides") as? Map<*, *> ?: emptyMap<String, Any>()
        val updatedMs = doc.getLong("updatedAtMs") ?: 0L
        return SyncedPineScript(
            entity = PineScriptEntity(
                id = doc.id,
                title = title,
                sourceCode = doc.getString("sourceCode").orEmpty(),
                isBuiltIn = doc.getBoolean("isBuiltIn") ?: false,
                isActive = doc.getBoolean("isActive") ?: false,
                inputOverridesJson = JSONObject(overridesMap).toString(),
                updatedAtMs = updatedMs
            ),
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = updatedMs
        )
    }

    fun alertRuleToMap(
        uid: String,
        entity: AlertRuleEntity,
        deleted: Boolean = false,
        updatedAtMs: Long = System.currentTimeMillis()
    ): Map<String, Any> = HashMap<String, Any>().apply {
        put("userId", uid)
        put("exchange", entity.exchange.take(64).ifBlank { "BITGET_FUTURES" })
        put("symbol", entity.symbol.take(64).ifBlank { "BTCUSDT" })
        put("conditionType", entity.conditionType.take(48).ifBlank { "PRICE_ABOVE" })
        entity.thresholdPrice?.let { put("thresholdPrice", it) }
        entity.signalName?.takeIf { it.isNotBlank() }?.let { put("signalName", it.take(200)) }
        entity.customMessage?.trim()?.takeIf { it.isNotEmpty() }?.let { put("customMessage", it.take(300)) }
        put("enabled", entity.enabled)
        put("deleted", deleted)
        put("createdAtMs", entity.createdAtMs.coerceAtLeast(0L))
        put("updatedAtMs", updatedAtMs.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }

    data class SyncedAlertRule(
        val docId: String,
        val entity: AlertRuleEntity,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun alertRuleFromDoc(doc: DocumentSnapshot): SyncedAlertRule? {
        if (!doc.exists()) return null
        val ex = doc.getString("exchange")?.takeIf { it.isNotBlank() } ?: return null
        val sym = doc.getString("symbol")?.takeIf { it.isNotBlank() } ?: return null
        val cond = doc.getString("conditionType")?.takeIf { it.isNotBlank() } ?: return null
        return SyncedAlertRule(
            docId = doc.id,
            entity = AlertRuleEntity(
                exchange = ex,
                symbol = sym,
                conditionType = cond,
                thresholdPrice = doc.getDouble("thresholdPrice"),
                signalName = doc.getString("signalName"),
                enabled = doc.getBoolean("enabled") ?: true,
                lastTriggeredAtMs = null,
                createdAtMs = doc.getLong("createdAtMs") ?: 0L,
                customMessage = doc.getString("customMessage")
            ),
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        )
    }

    fun customProviderToMap(
        uid: String,
        entity: CustomProviderEntity,
        deleted: Boolean = false,
        updatedAtMs: Long = System.currentTimeMillis()
    ): Map<String, Any>? {
        if (!UrlSecurityValidator.validateHttpsEndpoint(entity.baseUrl).isValid) return null
        val safeWs = entity.wsUrl.trim().let { ws ->
            if (ws.isBlank()) ""
            else if (UrlSecurityValidator.validateHttpsEndpoint(ws, allowWss = true).isValid) ws.take(512)
            else return null
        }
        return hashMapOf(
            "userId" to uid,
            "name" to entity.name.take(100).ifBlank { entity.providerId },
            "shortName" to entity.shortName.take(24).ifBlank { "CUST" },
            "defaultAssetClass" to entity.defaultAssetClass.take(32).ifBlank { "CRYPTO" },
            "baseUrl" to entity.baseUrl.take(512),
            "candlesPath" to entity.candlesPath.take(256),
            "authMode" to entity.authMode.take(32).ifBlank { "NONE" },
            "authParamName" to entity.authParamName.take(64),
            "tf1m" to entity.tf1m.take(24),
            "tf5m" to entity.tf5m.take(24),
            "tf15m" to entity.tf15m.take(24),
            "tf1h" to entity.tf1h.take(24),
            "tf4h" to entity.tf4h.take(24),
            "tf1d" to entity.tf1d.take(24),
            "dataArrayPath" to entity.dataArrayPath.take(128),
            "timestampField" to entity.timestampField.take(64),
            "openField" to entity.openField.take(64),
            "highField" to entity.highField.take(64),
            "lowField" to entity.lowField.take(64),
            "closeField" to entity.closeField.take(64),
            "volumeField" to entity.volumeField.take(64),
            "timestampUnit" to entity.timestampUnit.take(16).ifBlank { "MS" },
            "wsUrl" to safeWs,
            "deleted" to deleted,
            "createdAtMs" to entity.createdAtMs.coerceAtLeast(0L),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    data class SyncedCustomProvider(
        val entity: CustomProviderEntity,
        val deleted: Boolean,
        val updatedAtMs: Long
    )

    fun customProviderFromDoc(doc: DocumentSnapshot): SyncedCustomProvider? {
        if (!doc.exists()) return null
        val baseUrl = doc.getString("baseUrl")?.takeIf {
            UrlSecurityValidator.validateHttpsEndpoint(it).isValid
        } ?: return null
        val wsUrl = doc.getString("wsUrl").orEmpty().trim()
        if (wsUrl.isNotBlank() && !UrlSecurityValidator.validateHttpsEndpoint(wsUrl, allowWss = true).isValid) {
            return null
        }
        return SyncedCustomProvider(
            entity = CustomProviderEntity(
                providerId = doc.id,
                name = doc.getString("name") ?: doc.id,
                shortName = doc.getString("shortName") ?: doc.id.take(8),
                defaultAssetClass = doc.getString("defaultAssetClass") ?: "CRYPTO",
                baseUrl = baseUrl,
                candlesPath = doc.getString("candlesPath").orEmpty(),
                authMode = doc.getString("authMode") ?: "NONE",
                authParamName = doc.getString("authParamName").orEmpty(),
                tf1m = doc.getString("tf1m") ?: "1m",
                tf5m = doc.getString("tf5m") ?: "5m",
                tf15m = doc.getString("tf15m") ?: "15m",
                tf1h = doc.getString("tf1h") ?: "1h",
                tf4h = doc.getString("tf4h") ?: "4h",
                tf1d = doc.getString("tf1d") ?: "1d",
                dataArrayPath = doc.getString("dataArrayPath").orEmpty(),
                timestampField = doc.getString("timestampField") ?: "0",
                openField = doc.getString("openField") ?: "1",
                highField = doc.getString("highField") ?: "2",
                lowField = doc.getString("lowField") ?: "3",
                closeField = doc.getString("closeField") ?: "4",
                volumeField = doc.getString("volumeField") ?: "5",
                timestampUnit = doc.getString("timestampUnit") ?: "MS",
                wsUrl = wsUrl,
                createdAtMs = doc.getLong("createdAtMs") ?: 0L
            ),
            deleted = doc.getBoolean("deleted") ?: false,
            updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
        )
    }

    private fun styleConfigToMap(cfg: DrawingStyleConfig): Map<String, Any> =
        jsonObjectToMap(cfg.toJson())

    private fun styleConfigFromMap(map: Map<*, *>?): DrawingStyleConfig {
        if (map == null || map.isEmpty()) return DrawingStyleConfig()
        val json = runCatching { JSONObject(map).toString() }.getOrDefault("{}")
        return DrawingStyleConfig.fromJson(json)
    }

    private fun jsonObjectToMap(rawJson: String): Map<String, Any> = runCatching {
        val obj = JSONObject(rawJson.ifBlank { "{}" })
        obj.toKotlinMap()
    }.getOrDefault(emptyMap())

    private fun JSONObject.toKotlinMap(): Map<String, Any> {
        val out = HashMap<String, Any>()
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = opt(k) ?: continue
            if (v === JSONObject.NULL) continue
            when (v) {
                is JSONObject -> out[k] = v.toKotlinMap()
                is JSONArray -> out[k] = v.toKotlinList()
                is Boolean, is Number, is String -> out[k] = v
            }
        }
        return out
    }

    private fun JSONArray.toKotlinList(): List<Any> {
        val out = ArrayList<Any>(length())
        for (i in 0 until length()) {
            val v = opt(i) ?: continue
            if (v === JSONObject.NULL) continue
            when (v) {
                is JSONObject -> out.add(v.toKotlinMap())
                is JSONArray -> out.add(v.toKotlinList())
                is Boolean, is Number, is String -> out.add(v)
            }
        }
        return out
    }

    private fun DocumentSnapshot.readStringList(field: String): List<String> {
        val raw = get(field) as? List<*> ?: return emptyList()
        return raw.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
    }

    private fun decodeDrawingTemplatesFromMaps(list: List<*>?): List<com.example.ui.chart.DrawingTemplate>? {
        if (list == null) return null
        return list.mapNotNull { elem ->
            val m = elem as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = m["name"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val toolType = m["toolType"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            com.example.ui.chart.DrawingTemplate(
                id = id,
                name = name,
                toolType = toolType,
                colorHex = (m["colorHex"] as? Number)?.toLong() ?: 0xFFCCFF00L,
                strokeWidth = (m["strokeWidth"] as? Number)?.toFloat() ?: 2.5f,
                lineStyle = m["lineStyle"]?.toString() ?: "SOLID",
                styleConfig = (m["styleConfig"] as? Map<*, *>)?.let { styleConfigFromMap(it) }
                    ?: DrawingStyleConfig(extendRight = m["extendRight"] as? Boolean ?: false)
            )
        }
    }

    private fun decodeIndicatorTemplatesFromMaps(list: List<*>?): List<IndicatorTemplate>? {
        if (list == null) return null
        return list.mapNotNull { elem ->
            val m = elem as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = m["name"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val ids = (m["indicatorIds"] as? List<*>)?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList()
            IndicatorTemplate(
                id = id,
                name = name,
                descriptionEs = m["descriptionEs"]?.toString().orEmpty(),
                descriptionEn = m["descriptionEn"]?.toString().orEmpty(),
                indicatorIds = ids,
                isBuiltIn = m["isBuiltIn"] as? Boolean ?: false
            )
        }
    }
}
