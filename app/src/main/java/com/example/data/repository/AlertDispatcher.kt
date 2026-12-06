package com.example.data.repository

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AlertDao
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ChartDrawingEntity
import com.example.data.network.NetworkClient
import com.example.data.security.UrlSecurityValidator
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineAlertTrigger
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingToolType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

class AlertDispatcher(
    private val context: Context,
    private val alertDao: AlertDao
) {
    val rules: Flow<List<AlertRuleEntity>> = alertDao.observeRules()
    val events: Flow<List<AlertEventEntity>> = alertDao.observeEvents()

    private val channelId = "degenview_alerts"
    private val firedScriptSignals = mutableSetOf<String>()

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                channelId,
                "TradeCanvas Signals & Price Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            mgr?.createNotificationChannel(channel)
        }
    }

    suspend fun addPriceRule(
        providerId: String,
        symbol: String,
        conditionType: String,
        thresholdPrice: Double
    ) = withContext(Dispatchers.IO) {
        alertDao.upsertRule(
            AlertRuleEntity(
                exchange = providerId,
                symbol = symbol,
                conditionType = conditionType,
                thresholdPrice = thresholdPrice,
                signalName = null,
                enabled = true,
                lastTriggeredAtMs = null,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addIndicatorRule(
        providerId: String,
        symbol: String,
        conditionType: String,
        signalName: String,
        thresholdValue: Double?
    ) = withContext(Dispatchers.IO) {
        alertDao.upsertRule(
            AlertRuleEntity(
                exchange = providerId,
                symbol = symbol,
                conditionType = conditionType,
                thresholdPrice = thresholdValue,
                signalName = signalName,
                enabled = true,
                lastTriggeredAtMs = null,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addDrawingRule(
        providerId: String,
        symbol: String,
        conditionType: String = "DRAWING_CROSS",
        drawing: ChartDrawingEntity
    ) = withContext(Dispatchers.IO) {
        alertDao.upsertRule(
            AlertRuleEntity(
                exchange = providerId,
                symbol = symbol,
                conditionType = conditionType,
                thresholdPrice = drawing.price1,
                signalName = encodeDrawingSignal(drawing),
                enabled = true,
                lastTriggeredAtMs = null,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleRule(rule: AlertRuleEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        alertDao.upsertRule(rule.copy(enabled = enabled))
    }

    suspend fun deleteRule(id: Long) = withContext(Dispatchers.IO) {
        alertDao.deleteRule(id)
    }

    suspend fun clearEvents() = withContext(Dispatchers.IO) {
        alertDao.clearEvents()
    }

    suspend fun evaluatePriceTick(
        providerId: String,
        providerShortName: String,
        symbol: String,
        prevPrice: Double?,
        currentPrice: Double,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (prevPrice == null || prevPrice <= 0.0 || currentPrice <= 0.0) return@withContext null
        val enabled = alertDao.getEnabledRules()
            .filter {
                it.exchange == providerId &&
                    it.symbol.equals(symbol, ignoreCase = true) &&
                    !isIndicatorCondition(it.conditionType) &&
                    !isDrawingCondition(it.conditionType)
            }
        var latestEvent: AlertEventEntity? = null
        val now = System.currentTimeMillis()

        for (rule in enabled) {
            val threshold = rule.thresholdPrice ?: continue
            if (evaluatePriceCrossing(rule.conditionType, prevPrice, currentPrice, threshold)) {
                val title = "$symbol Price Alert"
                val msg = "${rule.conditionType} $threshold (Last: $currentPrice)"
                latestEvent = dispatchAlert(symbol, providerShortName, title, msg, webhookUrl, soundEnabled, vibrateEnabled)
                alertDao.upsertRule(rule.copy(enabled = false, lastTriggeredAtMs = now))
            }
        }
        latestEvent
    }

    suspend fun evaluateIndicatorAlerts(
        providerId: String,
        providerShortName: String,
        symbol: String,
        candles: List<Candle>,
        indicatorModels: List<IndicatorRenderModel>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (candles.size < 2) return@withContext null
        val enabled = alertDao.getEnabledRules()
            .filter {
                it.exchange == providerId &&
                    it.symbol.equals(symbol, ignoreCase = true) &&
                    isIndicatorCondition(it.conditionType)
            }
        if (enabled.isEmpty()) return@withContext null

        val prevClose = candles[candles.lastIndex - 1].close
        val curClose = candles.last().close
        var latestEvent: AlertEventEntity? = null
        val now = System.currentTimeMillis()

        for (rule in enabled) {
            val (scriptId, plotTitle) = parseIndicatorSignal(rule.signalName)
            if (plotTitle.isBlank()) continue
            val pair = resolveIndicatorPair(scriptId, plotTitle, indicatorModels, candles) ?: continue
            val (prevInd, curInd) = pair
            val crossed = evaluateIndicatorCrossing(
                conditionType = rule.conditionType,
                prevInd = prevInd,
                curInd = curInd,
                prevClose = prevClose,
                curClose = curClose,
                threshold = rule.thresholdPrice
            )
            if (crossed) {
                val thresholdText = rule.thresholdPrice?.let { String.format(Locale.US, "%.2f", it) } ?: "Price"
                val title = "$symbol • $plotTitle Alert"
                val msg = "${rule.conditionType} ($thresholdText) | Now: ${String.format(Locale.US, "%.2f", curInd)}"
                latestEvent = dispatchAlert(symbol, providerShortName, title, msg, webhookUrl, soundEnabled, vibrateEnabled)
                alertDao.upsertRule(rule.copy(enabled = false, lastTriggeredAtMs = now))
            }
        }
        latestEvent
    }

    suspend fun evaluateDrawingAlerts(
        providerId: String,
        providerShortName: String,
        symbol: String,
        candles: List<Candle>,
        drawings: List<ChartDrawingEntity>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (candles.size < 2) return@withContext null
        val enabled = alertDao.getEnabledRules()
            .filter {
                it.exchange == providerId &&
                    it.symbol.equals(symbol, ignoreCase = true) &&
                    isDrawingCondition(it.conditionType)
            }
        if (enabled.isEmpty()) return@withContext null

        val prevBar = candles[candles.lastIndex - 1]
        val curBar = candles.last()
        var latestEvent: AlertEventEntity? = null
        val now = System.currentTimeMillis()

        for (rule in enabled) {
            val spec = parseDrawingSignal(rule.signalName) ?: continue
            val liveDrawing = drawings.firstOrNull { it.id == spec.drawingId }
            if (liveDrawing != null && liveDrawing.paneId != "main") continue

            val tool = DrawingToolType.fromName(liveDrawing?.toolType ?: spec.toolType)
            val t1 = liveDrawing?.timeMs1 ?: spec.timeMs1
            val p1 = liveDrawing?.price1 ?: spec.price1
            val t2 = liveDrawing?.timeMs2 ?: spec.timeMs2
            val p2 = liveDrawing?.price2 ?: spec.price2

            val prevLinePrice = DrawingMath.evaluateDrawingLinePriceAtTime(tool, t1, p1, t2, p2, prevBar.openTimeMs) ?: continue
            val curLinePrice = DrawingMath.evaluateDrawingLinePriceAtTime(tool, t1, p1, t2, p2, curBar.openTimeMs) ?: continue

            val crossed = when (rule.conditionType) {
                "DRAWING_ABOVE" -> prevBar.close < prevLinePrice && curBar.close >= curLinePrice
                "DRAWING_BELOW" -> prevBar.close > prevLinePrice && curBar.close <= curLinePrice
                "DRAWING_CROSS" -> (prevBar.close < prevLinePrice && curBar.close >= curLinePrice) ||
                    (prevBar.close > prevLinePrice && curBar.close <= curLinePrice)
                else -> false
            }
            if (crossed) {
                val title = "$symbol • ${tool.name} Alert"
                val msg = "${rule.conditionType} @ ${String.format(Locale.US, "%.4f", curLinePrice)} (Close: ${curBar.close})"
                latestEvent = dispatchAlert(symbol, providerShortName, title, msg, webhookUrl, soundEnabled, vibrateEnabled)
                alertDao.upsertRule(
                    rule.copy(
                        thresholdPrice = curLinePrice,
                        enabled = false,
                        lastTriggeredAtMs = now
                    )
                )
            }
        }
        latestEvent
    }

    suspend fun evaluateScriptTriggers(
        providerId: String,
        providerShortName: String,
        symbol: String,
        triggers: List<PineAlertTrigger>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        var latest: AlertEventEntity? = null
        for (tr in triggers) {
            val key = "$providerId|$symbol|${tr.title}|${tr.barTimeMs}"
            if (firedScriptSignals.add(key)) {
                latest = dispatchAlert(symbol, providerShortName, tr.title, tr.message, webhookUrl, soundEnabled, vibrateEnabled)
            }
        }
        latest
    }

    suspend fun testWebhook(webhookUrl: String): String = withContext(Dispatchers.IO) {
        sendWebhook(
            webhookUrl = webhookUrl,
            symbol = "BTCUSDT",
            exchange = "Bitget",
            title = "TradeCanvas Test Alert",
            message = "Webhook connection verified from TradeCanvas Android."
        )
    }

    private suspend fun dispatchAlert(
        symbol: String,
        exchangeName: String,
        title: String,
        message: String,
        webhookUrl: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ): AlertEventEntity {
        sendLocalNotification(title, "$symbol ($exchangeName): $message", soundEnabled, vibrateEnabled)
        val webhookStatus = if (webhookUrl.isNotBlank()) {
            sendWebhook(webhookUrl, symbol, exchangeName, title, message)
        } else {
            "NONE"
        }
        val ev = AlertEventEntity(
            symbol = symbol,
            exchange = exchangeName,
            title = title,
            message = message,
            webhookSent = webhookUrl.isNotBlank() && webhookStatus.startsWith("OK"),
            webhookStatus = webhookStatus,
            triggeredAtMs = System.currentTimeMillis()
        )
        alertDao.insertEvent(ev)
        return ev
    }

    private fun sendLocalNotification(
        title: String,
        body: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        if (!soundEnabled && !vibrateEnabled) {
            builder.setSilent(true)
        }
        NotificationManagerCompat.from(context)
            .notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), builder.build())
    }

    private fun sendWebhook(
        webhookUrl: String,
        symbol: String,
        exchange: String,
        title: String,
        message: String
    ): String {
        val url = webhookUrl.trim()
        val check = UrlSecurityValidator.validateHttpsEndpoint(url)
        if (!check.isValid) {
            return "ERR: ${check.errorMessage}"
        }
        return runCatching {
            val payload = JSONObject().apply {
                put("source", "TradeCanvas Android")
                put("symbol", symbol)
                put("exchange", exchange)
                put("title", title)
                put("message", message)
                put("text", "[$exchange • $symbol] $title: $message")
                put("timestamp", System.currentTimeMillis())
            }
            val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder().url(url).post(body).build()
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "OK (${resp.code})" else "HTTP ${resp.code}"
            }
        }.getOrElse { "ERR: ${it.message ?: "Failed"}" }
    }

    companion object {
        const val BUILTIN_RSI_SCRIPT_ID = "builtin_rsi_14"
        const val BUILTIN_RSI_PLOT_TITLE = "RSI(14)"

        fun encodeIndicatorSignal(scriptId: String, plotTitle: String): String =
            "$scriptId::$plotTitle"

        fun parseIndicatorSignal(signalName: String?): Pair<String, String> {
            val raw = signalName?.trim().orEmpty()
            if (raw.isEmpty()) return "" to ""
            val sep = raw.indexOf("::")
            return if (sep > 0) {
                raw.substring(0, sep) to raw.substring(sep + 2)
            } else {
                "" to raw
            }
        }

        data class DrawingSignalSpec(
            val drawingId: String,
            val toolType: String,
            val timeMs1: Long,
            val price1: Double,
            val timeMs2: Long,
            val price2: Double
        )

        fun encodeDrawingSignal(drawing: ChartDrawingEntity): String =
            "DRAWING::${drawing.id}::${drawing.toolType}::${drawing.timeMs1}::${drawing.price1}::${drawing.timeMs2}::${drawing.price2}"

        fun parseDrawingSignal(signalName: String?): DrawingSignalSpec? {
            val raw = signalName?.trim().orEmpty()
            if (!raw.startsWith("DRAWING::")) return null
            val parts = raw.split("::")
            if (parts.size < 7) return null
            val drawingId = parts[1].takeIf { it.isNotBlank() } ?: return null
            val toolType = parts[2].takeIf { it.isNotBlank() } ?: return null
            val t1 = parts[3].toLongOrNull() ?: return null
            val p1 = parts[4].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
            val t2 = parts[5].toLongOrNull() ?: return null
            val p2 = parts[6].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
            return DrawingSignalSpec(drawingId, toolType, t1, p1, t2, p2)
        }

        fun isDrawingCondition(conditionType: String): Boolean =
            conditionType.startsWith("DRAWING_")

        fun isIndicatorCondition(conditionType: String): Boolean =
            conditionType.startsWith("INDICATOR_") || conditionType.startsWith("PRICE_CROSS_IND_")

        fun isPriceCrossIndicatorCondition(conditionType: String): Boolean =
            conditionType == "PRICE_CROSS_IND_ABOVE" || conditionType == "PRICE_CROSS_IND_BELOW"

        fun evaluatePriceCrossing(
            conditionType: String,
            prevPrice: Double,
            currentPrice: Double,
            threshold: Double
        ): Boolean = when (conditionType) {
            "PRICE_ABOVE" -> prevPrice < threshold && currentPrice >= threshold
            "PRICE_BELOW" -> prevPrice > threshold && currentPrice <= threshold
            "PRICE_CROSS" -> (prevPrice < threshold && currentPrice >= threshold) ||
                (prevPrice > threshold && currentPrice <= threshold)
            else -> false
        }

        fun evaluateIndicatorCrossing(
            conditionType: String,
            prevInd: Double,
            curInd: Double,
            prevClose: Double,
            curClose: Double,
            threshold: Double?
        ): Boolean {
            if (!prevInd.isFinite() || !curInd.isFinite()) return false
            return when (conditionType) {
                "INDICATOR_ABOVE" -> threshold != null && prevInd < threshold && curInd >= threshold
                "INDICATOR_BELOW" -> threshold != null && prevInd > threshold && curInd <= threshold
                "INDICATOR_CROSS" -> threshold != null && (
                    (prevInd < threshold && curInd >= threshold) ||
                        (prevInd > threshold && curInd <= threshold)
                    )
                "PRICE_CROSS_IND_ABOVE" -> prevClose < prevInd && curClose >= curInd
                "PRICE_CROSS_IND_BELOW" -> prevClose > prevInd && curClose <= curInd
                else -> false
            }
        }

        fun resolveIndicatorPair(
            scriptId: String,
            plotTitle: String,
            models: List<IndicatorRenderModel>,
            candles: List<Candle>
        ): Pair<Double, Double>? {
            val preferredModels = if (scriptId.isNotBlank()) {
                models.filter { it.scriptId == scriptId } + models.filter { it.scriptId != scriptId }
            } else {
                models
            }
            for (model in preferredModels) {
                val match = (model.overlayPlots + model.subpanePlots).firstOrNull { p ->
                    p.title.equals(plotTitle, ignoreCase = true) ||
                        p.id.equals(plotTitle, ignoreCase = true)
                }
                if (match != null && match.values.size >= 2) {
                    val prev = match.values[match.values.lastIndex - 1]
                    val cur = match.values[match.values.lastIndex]
                    if (prev.isFinite() && cur.isFinite()) {
                        return prev to cur
                    }
                }
            }
            if ((scriptId == BUILTIN_RSI_SCRIPT_ID || plotTitle.contains("RSI", ignoreCase = true)) && candles.size >= 16) {
                val slice = if (candles.size > 120) candles.subList(candles.size - 120, candles.size) else candles
                val closes = DoubleArray(slice.size) { slice[it].close }
                val rsiVals = PineTechnicalLib.rsi(closes, 14)
                if (rsiVals.size >= 2) {
                    val prev = rsiVals[rsiVals.lastIndex - 1]
                    val cur = rsiVals[rsiVals.lastIndex]
                    if (prev.isFinite() && cur.isFinite()) return prev to cur
                }
            }
            return null
        }
    }
}
