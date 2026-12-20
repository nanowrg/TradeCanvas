package com.example.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlertRuleEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.PreferencesStore
import com.example.data.network.MarketDataRepository
import com.example.data.network.ProviderCatalog
import com.example.data.repository.AlertDispatcher
import com.example.data.security.TelegramConfigStore
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.NativeIndicatorEvaluator
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PlotStyleOverrides
import com.example.i18n.AppLanguage
import com.example.model.Candle
import com.example.model.Timeframe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

class AlertMonitorStateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPrevPrices(): MutableMap<String, Double> {
        val raw = prefs.getString(KEY_PREV_PRICES, null).orEmpty()
        val result = mutableMapOf<String, Double>()
        if (raw.isBlank()) return result
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optDouble(key, Double.NaN)
                if (value.isFinite() && value > 0.0) {
                    result[key] = value
                }
            }
        }
        return result
    }

    fun savePrevPrices(prices: Map<String, Double>) {
        runCatching {
            val obj = JSONObject()
            for ((k, v) in prices) {
                if (v.isFinite() && v > 0.0) {
                    obj.put(k, v)
                }
            }
            prefs.edit().putString(KEY_PREV_PRICES, obj.toString()).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "degenview_alert_monitor_state"
        private const val KEY_PREV_PRICES = "prev_prices_json"
    }
}

class BackgroundAlertEvaluator(
    private val context: Context,
    private val db: DegenDatabase,
    private val marketRepo: MarketDataRepository,
    private val alertDispatcher: AlertDispatcher,
    private val prefsStore: PreferencesStore,
    private val telegramStore: TelegramConfigStore
) {
    private val pineInterpreter = PineInterpreter()

    suspend fun runCheckPass(prevPrices: MutableMap<String, Double>): Int {
        val prefs = prefsStore.prefsFlow.first()
        if (!prefs.backgroundAlertsEnabled) return 0

        val enabledRules = db.alertDao().getEnabledRules()
        if (enabledRules.isEmpty()) return 0

        val customProviders = db.customProviderDao().getAll()
        val watchlistMeta = db.watchlistDao().getAll()
            .associateBy { "${it.exchange}|${it.symbol.uppercase()}" }
        val tgState = telegramStore.state.value
        val tgToken = if (tgState.isConfigured && tgState.enabled) telegramStore.getBotToken() else ""
        val tgChatId = if (tgState.isConfigured && tgState.enabled) telegramStore.getChatId() else ""

        val needsScripts = enabledRules.any { AlertDispatcher.isIndicatorCondition(it.conditionType) }
        val allScripts = if (needsScripts) db.pineScriptDao().getAll() else emptyList()

        val grouped = enabledRules.groupBy { it.exchange to it.symbol.uppercase() }
        var firedCount = 0

        for ((marketKey, rulesForMarket) in grouped) {
            val providerId = marketKey.first
            val symbol = rulesForMarket.first().symbol
            val isActiveMarket = providerId == prefs.activeProviderId &&
                symbol.equals(prefs.activeSymbol, ignoreCase = true)
            val tfSpec = if (isActiveMarket) {
                prefs.effectiveTimeframeSpec
            } else {
                Timeframe.M5.toSpec()
            }
            val candles = runCatching {
                marketRepo.fetchLatestCandlesSnapshot(providerId, symbol, tfSpec.code, tfSpec.ms, limit = 120)
            }.getOrDefault(emptyList())
            if (candles.isEmpty()) continue

            val lastBar = candles.last()
            val curPrice = lastBar.close
            val prevKey = "$providerId|${symbol.uppercase()}"
            val prevPrice = prevPrices[prevKey]
                ?: candles.getOrNull(candles.lastIndex - 1)?.close
                ?: lastBar.open
            prevPrices[prevKey] = curPrice

            val shortName = ProviderCatalog.shortNameFor(providerId, customProviders)

            val priceEvent = alertDispatcher.evaluatePriceTick(
                providerId = providerId,
                providerShortName = shortName,
                symbol = symbol,
                prevPrice = prevPrice,
                currentPrice = curPrice,
                webhookUrl = prefs.webhookUrl,
                soundEnabled = prefs.alertSoundEnabled,
                vibrateEnabled = prefs.alertVibrateEnabled,
                timeframeLabel = tfSpec.label,
                telegramBotToken = tgToken,
                telegramChatId = tgChatId
            )
            if (priceEvent != null) firedCount++

            if (rulesForMarket.any { AlertDispatcher.isDrawingCondition(it.conditionType) }) {
                val drawings = db.drawingDao().getDrawingsBySymbol(symbol)
                val drawEvent = alertDispatcher.evaluateDrawingAlerts(
                    providerId = providerId,
                    providerShortName = shortName,
                    symbol = symbol,
                    candles = candles,
                    drawings = drawings,
                    webhookUrl = prefs.webhookUrl,
                    soundEnabled = prefs.alertSoundEnabled,
                    vibrateEnabled = prefs.alertVibrateEnabled,
                    timeframeLabel = tfSpec.label,
                    telegramBotToken = tgToken,
                    telegramChatId = tgChatId
                )
                if (drawEvent != null) firedCount++
            }

            val indRules = rulesForMarket.filter { AlertDispatcher.isIndicatorCondition(it.conditionType) }
            if (indRules.isNotEmpty() && candles.size >= 2) {
                val wl = watchlistMeta["$providerId|${symbol.uppercase()}"]
                val exEnum = com.example.model.ExchangeId.fromId(providerId)
                val assetClass = wl?.assetClass
                    ?.let { runCatching { com.example.model.AssetClass.valueOf(it) }.getOrNull() }
                    ?: com.example.model.AssetClass.CRYPTO
                val meta = com.example.model.SymbolMeta(
                    exchange = exEnum,
                    symbol = wl?.symbol ?: symbol,
                    displayName = wl?.displayName ?: symbol,
                    description = wl?.description ?: "$symbol ($shortName)",
                    assetClass = assetClass,
                    timezone = wl?.timezone ?: "UTC",
                    minTick = wl?.minTick ?: 0.01,
                    isFavorite = wl?.isFavorite ?: false,
                    providerId = providerId,
                    providerShortName = shortName
                )
                val models = evaluateIndicatorModelsForRules(
                    indRules = indRules,
                    scripts = allScripts,
                    candles = candles,
                    meta = meta,
                    tf = Timeframe.fromCode(tfSpec.code)
                )
                val indEvent = alertDispatcher.evaluateIndicatorAlerts(
                    providerId = providerId,
                    providerShortName = shortName,
                    symbol = symbol,
                    candles = candles,
                    indicatorModels = models,
                    webhookUrl = prefs.webhookUrl,
                    soundEnabled = prefs.alertSoundEnabled,
                    vibrateEnabled = prefs.alertVibrateEnabled,
                    timeframeLabel = tfSpec.label,
                    telegramBotToken = tgToken,
                    telegramChatId = tgChatId
                )
                if (indEvent != null) firedCount++
            }
        }
        return firedCount
    }

    private fun evaluateIndicatorModelsForRules(
        indRules: List<AlertRuleEntity>,
        scripts: List<com.example.data.local.PineScriptEntity>,
        candles: List<Candle>,
        meta: com.example.model.SymbolMeta,
        tf: Timeframe
    ): List<IndicatorRenderModel> {
        val targetScriptIds = indRules.map { AlertDispatcher.parseIndicatorSignal(it.signalName).first }
            .filter { it.isNotBlank() && it != AlertDispatcher.BUILTIN_RSI_SCRIPT_ID }
            .toSet()
        if (targetScriptIds.isEmpty()) return emptyList()
        return scripts.filter { it.id in targetScriptIds }.map { script ->
            val raw = NativeIndicatorEvaluator.evaluate(
                scriptId = script.id,
                scriptTitle = script.title,
                candles = candles,
                timeframe = tf,
                overridesJson = script.inputOverridesJson
            ) ?: pineInterpreter.evaluate(
                scriptId = script.id,
                source = script.sourceCode,
                candles = candles,
                symbolMeta = meta,
                timeframe = tf,
                overridesJson = script.inputOverridesJson,
                h1Candles = emptyList(),
                fallbackTitle = script.title
            )
            PlotStyleOverrides.applyToModel(raw, script.inputOverridesJson)
        }
    }

    companion object {
        internal suspend fun executePassAndPersistState(context: Context): Int {
            val db = DegenDatabase.getInstance(context)
            val prefsStore = PreferencesStore(context)
            val prefs = prefsStore.prefsFlow.first()
            if (!prefs.backgroundAlertsEnabled) return -1
            val enabledRules = db.alertDao().getEnabledRules()
            if (enabledRules.isEmpty()) return -1

            val stateStore = AlertMonitorStateStore(context)
            val prevPrices = stateStore.loadPrevPrices()
            val marketRepo = MarketDataRepository(
                candleDao = db.candleDao(),
                apiConnectionDao = db.apiConnectionDao(),
                customProviderDao = db.customProviderDao()
            )
            val alertDispatcher = AlertDispatcher(context, db.alertDao())
            val telegramStore = TelegramConfigStore(context)
            val evaluator = BackgroundAlertEvaluator(
                context = context,
                db = db,
                marketRepo = marketRepo,
                alertDispatcher = alertDispatcher,
                prefsStore = prefsStore,
                telegramStore = telegramStore
            )
            val fired = evaluator.runCheckPass(prevPrices)
            stateStore.savePrevPrices(prevPrices)
            return fired
        }
    }
}

class AlertMonitorForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureMonitorChannel()
        val notification = buildOngoingNotification(enabledCount = 1, isSpanish = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                val db = DegenDatabase.getInstance(applicationContext)
                val prefsStore = PreferencesStore(applicationContext)
                val stateStore = AlertMonitorStateStore(applicationContext)
                val prevPrices = stateStore.loadPrevPrices()
                val marketRepo = MarketDataRepository(
                    candleDao = db.candleDao(),
                    apiConnectionDao = db.apiConnectionDao(),
                    customProviderDao = db.customProviderDao()
                )
                val alertDispatcher = AlertDispatcher(applicationContext, db.alertDao())
                val telegramStore = TelegramConfigStore(applicationContext)
                val evaluator = BackgroundAlertEvaluator(
                    context = applicationContext,
                    db = db,
                    marketRepo = marketRepo,
                    alertDispatcher = alertDispatcher,
                    prefsStore = prefsStore,
                    telegramStore = telegramStore
                )

                var lastCount = -1
                while (isActive) {
                    val prefs = prefsStore.prefsFlow.first()
                    val enabled = db.alertDao().getEnabledRules()
                    if (!prefs.backgroundAlertsEnabled || enabled.isEmpty()) {
                        break
                    }
                    if (enabled.size != lastCount) {
                        lastCount = enabled.size
                        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                        mgr?.notify(
                            NOTIFICATION_ID,
                            buildOngoingNotification(
                                enabledCount = enabled.size,
                                isSpanish = prefs.language == AppLanguage.ES
                            )
                        )
                    }
                    runCatching {
                        withPartialWakeLock(applicationContext, "TradeCanvas:AlertPoll") {
                            evaluator.runCheckPass(prevPrices)
                            stateStore.savePrevPrices(prevPrices)
                        }
                    }
                    delay(POLL_INTERVAL_MS)
                }
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ dataSync FGS time limit: seamlessly hand off to Job + Alarm fallback.
        AlertBackgroundScheduler.scheduleAlarmFallback(applicationContext, 20_000L)
        AlertBackgroundScheduler.ensureJobScheduled(applicationContext)
        stopForegroundCompat()
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep background monitoring alive even if the user swipes TradeCanvas from Recents.
        AlertBackgroundScheduler.scheduleAlarmFallback(applicationContext, 15_000L)
        AlertBackgroundScheduler.ensureJobScheduled(applicationContext)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun ensureMonitorChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val ch = NotificationChannel(
                MONITOR_CHANNEL_ID,
                "Monitoreo de alertas en segundo plano",
                NotificationManager.IMPORTANCE_LOW
            )
            ch.setShowBadge(false)
            mgr?.createNotificationChannel(ch)
        }
    }

    private fun buildOngoingNotification(enabledCount: Int, isSpanish: Boolean): android.app.Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            101,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isSpanish) "Monitoreo de alertas activo" else "Background alert monitor active"
        val text = if (isSpanish) {
            "Vigilando $enabledCount alerta${if (enabledCount == 1) "" else "s"} manuales en 2º plano"
        } else {
            "Watching $enabledCount active manual alert${if (enabledCount == 1) "" else "s"}"
        }
        return NotificationCompat.Builder(this, MONITOR_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()
    }

    companion object {
        const val MONITOR_CHANNEL_ID = "degenview_bg_monitor"
        const val NOTIFICATION_ID = 4091
        private const val POLL_INTERVAL_MS = 12_000L
    }
}

class AlertMonitorJobService : JobService() {
    private val jobScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        jobScope.launch {
            val result = runCatching {
                withPartialWakeLock(applicationContext, "TradeCanvas:AlertJob") {
                    BackgroundAlertEvaluator.executePassAndPersistState(applicationContext)
                }
            }.getOrDefault(-1)
            if (result >= 0) {
                AlertBackgroundScheduler.scheduleAlarmFallback(applicationContext, 60_000L)
            } else {
                AlertBackgroundScheduler.cancelAll(applicationContext)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        jobScope.cancel()
        return true
    }
}

class AlertAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val res = runCatching {
                    withPartialWakeLock(appContext, "TradeCanvas:AlertAlarm") {
                        BackgroundAlertEvaluator.executePassAndPersistState(appContext)
                    }
                }.getOrDefault(-1)
                if (res >= 0) {
                    AlertBackgroundScheduler.scheduleAlarmFallback(appContext, 60_000L)
                    AlertBackgroundScheduler.ensureJobScheduled(appContext)
                } else {
                    AlertBackgroundScheduler.cancelAll(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class AlertBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = DegenDatabase.getInstance(appContext)
                val prefs = PreferencesStore(appContext).prefsFlow.first()
                val enabled = db.alertDao().getEnabledRules()
                AlertBackgroundScheduler.syncMonitoringState(
                    context = appContext,
                    isAppInForeground = false,
                    backgroundAlertsEnabled = prefs.backgroundAlertsEnabled,
                    enabledRulesCount = enabled.size
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

private inline fun <T> withPartialWakeLock(context: Context, tag: String, block: () -> T): T {
    val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }.getOrNull()
    val wl = runCatching {
        pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, tag)?.apply {
            setReferenceCounted(false)
            acquire(20_000L)
        }
    }.getOrNull()
    return try {
        block()
    } finally {
        runCatching {
            if (wl?.isHeld == true) wl.release()
        }
    }
}

object AlertBackgroundScheduler {
    private const val JOB_ID = 7041
    private const val ALARM_REQUEST_CODE = 7042

    fun syncMonitoringState(
        context: Context,
        isAppInForeground: Boolean,
        backgroundAlertsEnabled: Boolean,
        enabledRulesCount: Int
    ) {
        val shouldMonitor = backgroundAlertsEnabled && enabledRulesCount > 0
        if (shouldMonitor) {
            ensureJobScheduled(context)
            scheduleAlarmFallback(context, 45_000L)
            // Start ForegroundService strictly while in foreground (API 31+ requirement),
            // and KEEP it running after background transition — never stopService on ON_STOP.
            if (isAppInForeground) {
                val serviceIntent = Intent(context, AlertMonitorForegroundService::class.java)
                runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
            }
        } else {
            cancelAll(context)
        }
    }

    fun ensureJobScheduled(context: Context) {
        val jobScheduler = runCatching {
            context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
        }.getOrNull() ?: return
        val component = ComponentName(context, AlertMonitorJobService::class.java)
        val alreadyScheduled = runCatching {
            jobScheduler.allPendingJobs.any { it.id == JOB_ID }
        }.getOrDefault(false)
        if (!alreadyScheduled) {
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build()
            runCatching { jobScheduler.schedule(info) }
        }
    }

    fun scheduleAlarmFallback(context: Context, delayMs: Long = 60_000L) {
        val alarmManager = runCatching {
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        }.getOrNull() ?: return
        val pi = alarmPendingIntent(context)
        val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(15_000L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAll(context: Context) {
        val jobScheduler = runCatching {
            context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
        }.getOrNull()
        runCatching { jobScheduler?.cancel(JOB_ID) }

        val alarmManager = runCatching {
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        }.getOrNull()
        runCatching { alarmManager?.cancel(alarmPendingIntent(context)) }

        val serviceIntent = Intent(context, AlertMonitorForegroundService::class.java)
        runCatching { context.stopService(serviceIntent) }
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, AlertAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context.applicationContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
