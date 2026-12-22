package com.example.data.repository

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class TelegramTestResult(
    val ok: Boolean,
    val message: String,
    val httpCode: Int? = null
)

class AlertDispatcher(
    private val context: Context,
    private val alertDao: AlertDao,
    private val httpClientOverride: OkHttpClient? = null
) {
    private val rulesClient: OkHttpClient
        get() = httpClientOverride ?: NetworkClient.httpClient

    val rules: Flow<List<AlertRuleEntity>> = alertDao.observeRules()
    val events: Flow<List<AlertEventEntity>> = alertDao.observeEvents()

    private class EnabledRulesSnapshot(
        val version: Long,
        val priceRulesByMarket: Map<String, List<AlertRuleEntity>>,
        val indicatorRulesByMarket: Map<String, List<AlertRuleEntity>>,
        val drawingRulesByMarket: Map<String, List<AlertRuleEntity>>
    )

    private val channelId = "degenview_alerts"
    private val firedScriptSignals = mutableSetOf<String>()
    @Volatile
    private var rulesSnapshot: EnabledRulesSnapshot? = null

    init {
        ensureNotificationChannel()
    }

    private fun marketKey(providerId: String, symbol: String): String =
        "${providerId}_${symbol.uppercase(Locale.US)}"

    private fun currentFreshSnapshot(): EnabledRulesSnapshot? {
        val snap = rulesSnapshot ?: return null
        return if (snap.version == rulesVersion.get()) snap else null
    }

    fun hasEnabledPriceAlerts(providerId: String, symbol: String): Boolean {
        val snap = currentFreshSnapshot() ?: return true
        return !snap.priceRulesByMarket[marketKey(providerId, symbol)].isNullOrEmpty()
    }

    fun hasEnabledIndicatorAlerts(providerId: String, symbol: String): Boolean {
        val snap = currentFreshSnapshot() ?: return true
        return !snap.indicatorRulesByMarket[marketKey(providerId, symbol)].isNullOrEmpty()
    }

    fun hasEnabledDrawingAlerts(providerId: String, symbol: String): Boolean {
        val snap = currentFreshSnapshot() ?: return true
        return !snap.drawingRulesByMarket[marketKey(providerId, symbol)].isNullOrEmpty()
    }

    fun invalidateRulesCache() {
        rulesSnapshot = null
        markRulesMutated()
    }

    private suspend fun getEnabledSnapshotLocked(): EnabledRulesSnapshot {
        val currentVer = rulesVersion.get()
        val existing = rulesSnapshot
        if (existing != null && existing.version == currentVer) return existing

        val allEnabled = alertDao.getEnabledRules()
        val priceMap = HashMap<String, MutableList<AlertRuleEntity>>()
        val indMap = HashMap<String, MutableList<AlertRuleEntity>>()
        val drawMap = HashMap<String, MutableList<AlertRuleEntity>>()
        for (rule in allEnabled) {
            val key = marketKey(rule.exchange, rule.symbol)
            when {
                isIndicatorCondition(rule.conditionType) -> indMap.getOrPut(key) { mutableListOf() }.add(rule)
                isDrawingCondition(rule.conditionType) -> drawMap.getOrPut(key) { mutableListOf() }.add(rule)
                else -> priceMap.getOrPut(key) { mutableListOf() }.add(rule)
            }
        }
        return EnabledRulesSnapshot(
            version = currentVer,
            priceRulesByMarket = priceMap,
            indicatorRulesByMarket = indMap,
            drawingRulesByMarket = drawMap
        ).also { rulesSnapshot = it }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                channelId,
                "TradeCanvas Signals & Price Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            mgr?.createNotificationChannel(channel)
        }
    }

    suspend fun addPriceRule(
        providerId: String,
        symbol: String,
        conditionType: String,
        thresholdPrice: Double,
        customMessage: String? = null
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
                createdAtMs = System.currentTimeMillis(),
                customMessage = customMessage?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        markRulesMutated()
    }

    suspend fun addIndicatorRule(
        providerId: String,
        symbol: String,
        conditionType: String,
        signalName: String,
        thresholdValue: Double?,
        customMessage: String? = null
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
                createdAtMs = System.currentTimeMillis(),
                customMessage = customMessage?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        markRulesMutated()
    }

    suspend fun addDrawingRule(
        providerId: String,
        symbol: String,
        conditionType: String = "DRAWING_CROSS",
        drawing: ChartDrawingEntity,
        customMessage: String? = null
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
                createdAtMs = System.currentTimeMillis(),
                customMessage = customMessage?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        markRulesMutated()
    }

    suspend fun toggleRule(rule: AlertRuleEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        alertDao.upsertRule(rule.copy(enabled = enabled))
        markRulesMutated()
    }

    suspend fun deleteRule(id: Long) = withContext(Dispatchers.IO) {
        alertDao.deleteRule(id)
        markRulesMutated()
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
        vibrateEnabled: Boolean = true,
        timeframeLabel: String = "5m",
        telegramBotToken: String = "",
        telegramChatId: String = "",
        telegramApiBaseUrl: String = TELEGRAM_API_BASE
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (prevPrice == null || !prevPrice.isFinite() || !currentPrice.isFinite() || prevPrice <= 0.0 || currentPrice <= 0.0) return@withContext null
        if (!hasEnabledPriceAlerts(providerId, symbol)) return@withContext null
        evalMutex.withLock {
            val enabled = getEnabledSnapshotLocked().priceRulesByMarket[marketKey(providerId, symbol)].orEmpty()
            if (enabled.isEmpty()) return@withLock null
            var latestEvent: AlertEventEntity? = null
            val now = System.currentTimeMillis()

            for (rule in enabled) {
                val threshold = rule.thresholdPrice ?: continue
                if (evaluatePriceCrossing(rule.conditionType, prevPrice, currentPrice, threshold)) {
                    val title = "$symbol Price Alert"
                    val conditionDesc = "${rule.conditionType} ${String.format(Locale.US, "%.4f", threshold).trimEnd('0').trimEnd('.')}"
                    val customMsg = rule.customMessage?.trim()?.takeIf { it.isNotEmpty() }
                    val msg = customMsg ?: "$conditionDesc (Last: $currentPrice)"
                    val telegramCond = if (customMsg != null) "$customMsg ($conditionDesc)" else conditionDesc
                    latestEvent = dispatchAlert(
                        symbol = symbol,
                        exchangeName = providerShortName,
                        title = title,
                        message = msg,
                        webhookUrl = webhookUrl,
                        soundEnabled = soundEnabled,
                        vibrateEnabled = vibrateEnabled,
                        timeframeLabel = timeframeLabel,
                        triggerPrice = currentPrice,
                        conditionDesc = telegramCond,
                        telegramBotToken = telegramBotToken,
                        telegramChatId = telegramChatId,
                        telegramApiBaseUrl = telegramApiBaseUrl
                    )
                    alertDao.upsertRule(rule.copy(enabled = false, lastTriggeredAtMs = now))
                    markRulesMutated()
                }
            }
            latestEvent
        }
    }

    suspend fun evaluateIndicatorAlerts(
        providerId: String,
        providerShortName: String,
        symbol: String,
        candles: List<Candle>,
        indicatorModels: List<IndicatorRenderModel>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeframeLabel: String = "5m",
        telegramBotToken: String = "",
        telegramChatId: String = "",
        telegramApiBaseUrl: String = TELEGRAM_API_BASE
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (candles.size < 2) return@withContext null
        if (!hasEnabledIndicatorAlerts(providerId, symbol)) return@withContext null
        evalMutex.withLock {
            val enabled = getEnabledSnapshotLocked().indicatorRulesByMarket[marketKey(providerId, symbol)].orEmpty()
            if (enabled.isEmpty()) return@withLock null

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
                    val conditionDesc = "$plotTitle ${rule.conditionType} ($thresholdText) -> ${String.format(Locale.US, "%.2f", curInd)}"
                    val customMsg = rule.customMessage?.trim()?.takeIf { it.isNotEmpty() }
                    val msg = customMsg ?: "${rule.conditionType} ($thresholdText) | Now: ${String.format(Locale.US, "%.2f", curInd)}"
                    val telegramCond = if (customMsg != null) "$customMsg ($conditionDesc)" else conditionDesc
                    latestEvent = dispatchAlert(
                        symbol = symbol,
                        exchangeName = providerShortName,
                        title = title,
                        message = msg,
                        webhookUrl = webhookUrl,
                        soundEnabled = soundEnabled,
                        vibrateEnabled = vibrateEnabled,
                        timeframeLabel = timeframeLabel,
                        triggerPrice = curClose,
                        conditionDesc = telegramCond,
                        telegramBotToken = telegramBotToken,
                        telegramChatId = telegramChatId,
                        telegramApiBaseUrl = telegramApiBaseUrl
                    )
                    alertDao.upsertRule(rule.copy(enabled = false, lastTriggeredAtMs = now))
                    markRulesMutated()
                }
            }
            latestEvent
        }
    }

    suspend fun evaluateDrawingAlerts(
        providerId: String,
        providerShortName: String,
        symbol: String,
        candles: List<Candle>,
        drawings: List<ChartDrawingEntity>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeframeLabel: String = "5m",
        telegramBotToken: String = "",
        telegramChatId: String = "",
        telegramApiBaseUrl: String = TELEGRAM_API_BASE
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        if (candles.size < 2) return@withContext null
        if (!hasEnabledDrawingAlerts(providerId, symbol)) return@withContext null
        evalMutex.withLock {
            val enabled = getEnabledSnapshotLocked().drawingRulesByMarket[marketKey(providerId, symbol)].orEmpty()
            if (enabled.isEmpty()) return@withLock null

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
                    val conditionDesc = "${tool.name} ${rule.conditionType} @ ${String.format(Locale.US, "%.4f", curLinePrice)}"
                    val customMsg = rule.customMessage?.trim()?.takeIf { it.isNotEmpty() }
                    val msg = customMsg ?: "${rule.conditionType} @ ${String.format(Locale.US, "%.4f", curLinePrice)} (Close: ${curBar.close})"
                    val telegramCond = if (customMsg != null) "$customMsg ($conditionDesc)" else conditionDesc
                    latestEvent = dispatchAlert(
                        symbol = symbol,
                        exchangeName = providerShortName,
                        title = title,
                        message = msg,
                        webhookUrl = webhookUrl,
                        soundEnabled = soundEnabled,
                        vibrateEnabled = vibrateEnabled,
                        timeframeLabel = timeframeLabel,
                        triggerPrice = curBar.close,
                        conditionDesc = telegramCond,
                        telegramBotToken = telegramBotToken,
                        telegramChatId = telegramChatId,
                        telegramApiBaseUrl = telegramApiBaseUrl
                    )
                    alertDao.upsertRule(
                        rule.copy(
                            thresholdPrice = curLinePrice,
                            enabled = false,
                            lastTriggeredAtMs = now
                        )
                    )
                    markRulesMutated()
                }
            }
            latestEvent
        }
    }

    suspend fun evaluateScriptTriggers(
        providerId: String,
        providerShortName: String,
        symbol: String,
        triggers: List<PineAlertTrigger>,
        webhookUrl: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeframeLabel: String = "5m",
        telegramBotToken: String = "",
        telegramChatId: String = "",
        telegramApiBaseUrl: String = TELEGRAM_API_BASE
    ): AlertEventEntity? = withContext(Dispatchers.IO) {
        var latest: AlertEventEntity? = null
        for (tr in triggers) {
            val key = "$providerId|$symbol|${tr.title}|${tr.barTimeMs}"
            if (firedScriptSignals.add(key)) {
                latest = dispatchAlert(
                    symbol = symbol,
                    exchangeName = providerShortName,
                    title = tr.title,
                    message = tr.message,
                    webhookUrl = webhookUrl,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    timeframeLabel = timeframeLabel,
                    triggerPrice = null,
                    conditionDesc = "${tr.title}: ${tr.message}",
                    telegramBotToken = telegramBotToken,
                    telegramChatId = telegramChatId,
                    telegramApiBaseUrl = telegramApiBaseUrl
                )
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

    suspend fun testTelegramConnection(
        botToken: String,
        chatId: String,
        baseUrl: String = TELEGRAM_API_BASE
    ): TelegramTestResult = withContext(Dispatchers.IO) {
        val cleanToken = normalizeBotToken(botToken)
        val cleanChatId = chatId.trim()
        if (cleanToken.isBlank() || !cleanToken.contains(':')) {
            return@withContext TelegramTestResult(false, "Token inválido: debe tener formato 123456:ABC...")
        }
        if (cleanChatId.isBlank()) {
            return@withContext TelegramTestResult(false, "Chat ID vacío: ingresa un ID numérico o @canal")
        }
        val testHtml = formatTelegramAlertHtml(
            symbol = "BTC/USDT",
            exchange = "TradeCanvas",
            timeframe = "15m",
            triggerPrice = "Prueba de conexión",
            condition = "✅ Bot conectado correctamente con TradeCanvas",
            isTest = true
        )
        sendTelegramHtml(
            botToken = cleanToken,
            chatId = cleanChatId,
            htmlMessage = testHtml,
            baseUrl = baseUrl
        )
    }

    private suspend fun dispatchAlert(
        symbol: String,
        exchangeName: String,
        title: String,
        message: String,
        webhookUrl: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        timeframeLabel: String = "5m",
        triggerPrice: Double? = null,
        conditionDesc: String = message,
        telegramBotToken: String = "",
        telegramChatId: String = "",
        telegramApiBaseUrl: String = TELEGRAM_API_BASE
    ): AlertEventEntity {
        sendLocalNotification(title, "$symbol ($exchangeName): $message", soundEnabled, vibrateEnabled)
        val webhookStatus = if (webhookUrl.isNotBlank()) {
            sendWebhook(webhookUrl, symbol, exchangeName, title, message)
        } else {
            "NONE"
        }
        val hasTelegram = telegramBotToken.isNotBlank() && telegramChatId.isNotBlank()
        val telegramResult = if (hasTelegram) {
            val priceText = triggerPrice?.let {
                String.format(Locale.US, "%.6f", it).trimEnd('0').trimEnd('.')
            } ?: "—"
            val html = formatTelegramAlertHtml(
                symbol = symbol,
                exchange = exchangeName,
                timeframe = timeframeLabel,
                triggerPrice = priceText,
                condition = conditionDesc,
                isTest = false
            )
            sendTelegramHtml(
                botToken = telegramBotToken,
                chatId = telegramChatId,
                htmlMessage = html,
                baseUrl = telegramApiBaseUrl
            )
        } else {
            null
        }
        val combinedStatus = when {
            webhookStatus != "NONE" && telegramResult != null -> "$webhookStatus | TG: ${if (telegramResult.ok) "OK" else "ERR"}"
            telegramResult != null -> if (telegramResult.ok) "TG OK" else "TG ERR: ${telegramResult.message}"
            else -> webhookStatus
        }
        val ev = AlertEventEntity(
            symbol = symbol,
            exchange = exchangeName,
            title = title,
            message = message,
            webhookSent = (webhookUrl.isNotBlank() && webhookStatus.startsWith("OK")) ||
                (telegramResult?.ok == true),
            webhookStatus = combinedStatus,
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
        val launchIntent = Intent(context, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
        if (!soundEnabled && !vibrateEnabled) {
            builder.setSilent(true)
        } else {
            var defaults = 0
            if (soundEnabled) defaults = defaults or NotificationCompat.DEFAULT_SOUND
            if (vibrateEnabled) defaults = defaults or NotificationCompat.DEFAULT_VIBRATE
            if (defaults != 0) builder.setDefaults(defaults)
        }
        val notifId = ((System.currentTimeMillis() and 0x0FFFFFFF).toInt()) + 10_000
        NotificationManagerCompat.from(context).notify(notifId, builder.build())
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
            rulesClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "OK (${resp.code})" else "HTTP ${resp.code}"
            }
        }.getOrElse { "ERR: ${it.message ?: "Failed"}" }
    }

    fun sendTelegramHtml(
        botToken: String,
        chatId: String,
        htmlMessage: String,
        baseUrl: String = TELEGRAM_API_BASE
    ): TelegramTestResult {
        val cleanToken = normalizeBotToken(botToken)
        val cleanChatId = chatId.trim()
        if (cleanToken.isBlank() || cleanChatId.isBlank()) {
            return TelegramTestResult(false, "Falta Bot Token o Chat ID")
        }
        val endpoint = sendTelegramUrl(cleanToken, baseUrl)
        val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(endpoint)
        if (!urlCheck.isValid) {
            return TelegramTestResult(false, urlCheck.errorMessage)
        }
        return runCatching {
            val payload = JSONObject().apply {
                put("chat_id", cleanChatId)
                put("text", htmlMessage)
                put("parse_mode", "HTML")
                put("disable_web_page_preview", true)
            }
            val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .post(body)
                .build()
            rulesClient.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                val okFlag = parsed?.optBoolean("ok", resp.isSuccessful) ?: resp.isSuccessful
                val desc = parsed?.optString("description").orEmpty()
                if (resp.isSuccessful && okFlag) {
                    TelegramTestResult(true, "Mensaje enviado correctamente a Telegram", resp.code)
                } else {
                    val reason = when (resp.code) {
                        401, 404 -> "Bot Token inválido o no encontrado (${resp.code})"
                        400 -> if (desc.contains("chat not found", ignoreCase = true)) {
                            "Chat ID no encontrado: inicia chat con el bot (/start) o verifica el ID"
                        } else {
                            "Error 400: ${desc.ifBlank { "Solicitud inválida" }}"
                        }
                        403 -> "Permisos denegados (403): el bot fue bloqueado o no es miembro/admin del chat"
                        429 -> "Límite de mensajes de Telegram excedido (429). Intenta más tarde."
                        else -> "Error HTTP ${resp.code}${if (desc.isNotBlank()) ": $desc" else ""}"
                    }
                    TelegramTestResult(false, reason, resp.code)
                }
            }
        }.getOrElse { err ->
            TelegramTestResult(false, "Error de red: ${err.message ?: "Sin conexión"}", null)
        }
    }

    companion object {
        private val evalMutex = Mutex()
        private val rulesVersion = AtomicLong(0L)
        const val TELEGRAM_API_BASE = "https://api.telegram.org"
        const val BUILTIN_RSI_SCRIPT_ID = "builtin_rsi_14"
        const val BUILTIN_RSI_PLOT_TITLE = "RSI(14)"

        fun markRulesMutated() {
            rulesVersion.incrementAndGet()
        }

        fun normalizeBotToken(raw: String): String {
            val t = raw.trim()
            return if (t.startsWith("bot", ignoreCase = true) && t.contains(':')) {
                t.substring(3).trim()
            } else {
                t
            }
        }

        fun sendTelegramUrl(botToken: String, baseUrl: String = TELEGRAM_API_BASE): String {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val cleanToken = normalizeBotToken(botToken)
            return "$cleanBase/bot$cleanToken/sendMessage"
        }

        fun escapeHtml(text: String): String =
            text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")

        fun formatTelegramAlertHtml(
            symbol: String,
            exchange: String,
            timeframe: String,
            triggerPrice: String,
            condition: String,
            isTest: Boolean = false
        ): String {
            val header = if (isTest) "🧪 <b>TradeCanvas · Prueba de Telegram</b>" else "🔔 <b>TradeCanvas · Alerta Disparada</b>"
            return buildString {
                appendLine(header)
                appendLine("• <b>Activo:</b> ${escapeHtml(symbol)} (${escapeHtml(exchange)})")
                appendLine("• <b>Temporalidad:</b> ${escapeHtml(timeframe)}")
                appendLine("• <b>Precio de disparo:</b> ${escapeHtml(triggerPrice)}")
                append("• <b>Condición:</b> ${escapeHtml(condition)}")
            }
        }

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
