package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlertDao
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.repository.AlertDispatcher
import com.example.data.security.TelegramConfigStore
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PlotSeries
import com.example.model.Candle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TelegramIntegrationUnitTest {

    private class FakeAlertDao : AlertDao {
        private var nextId = 1L
        private val rulesFlow = MutableStateFlow<List<AlertRuleEntity>>(emptyList())
        private val eventsFlow = MutableStateFlow<List<AlertEventEntity>>(emptyList())
        var enabledRulesQueryCount = 0

        override fun observeRules(): Flow<List<AlertRuleEntity>> = rulesFlow.asStateFlow()
        override fun observeEvents(): Flow<List<AlertEventEntity>> = eventsFlow.asStateFlow()
        override suspend fun getEnabledRules(): List<AlertRuleEntity> {
            enabledRulesQueryCount++
            return rulesFlow.value.filter { it.enabled }
        }
        override suspend fun getAllRules(): List<AlertRuleEntity> = rulesFlow.value

        override suspend fun upsertRule(rule: AlertRuleEntity): Long {
            val assignedId = if (rule.id == 0L) nextId++ else rule.id
            val stored = rule.copy(id = assignedId)
            rulesFlow.value = rulesFlow.value.filterNot { it.id == assignedId } + stored
            return assignedId
        }

        override suspend fun deleteRule(id: Long) {
            rulesFlow.value = rulesFlow.value.filterNot { it.id == id }
        }

        override suspend fun insertEvent(event: AlertEventEntity) {
            eventsFlow.value = listOf(event.copy(id = nextId++)) + eventsFlow.value
        }

        override suspend fun clearEvents() {
            eventsFlow.value = emptyList()
        }
    }

    private data class CapturedHttpRequest(
        val url: String,
        val body: String
    )

    private fun mockHttpClient(
        responseCode: Int = 200,
        responseJson: String = """{"ok":true,"result":{"message_id":42}}""",
        captured: MutableList<CapturedHttpRequest> = mutableListOf()
    ): OkHttpClient {
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val buf = Buffer()
            req.body?.writeTo(buf)
            captured += CapturedHttpRequest(
                url = req.url.toString(),
                body = buf.readUtf8()
            )
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(responseCode)
                .message(if (responseCode in 200..299) "OK" else "Error")
                .body(responseJson.toResponseBody("application/json; charset=utf-8".toMediaType()))
                .build()
        }
        return OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()
    }

    @Test
    fun botTokenNormalizationAndUrlConstruction_stripOptionalBotPrefix() {
        assertEquals(
            "123456:ABC_def",
            AlertDispatcher.normalizeBotToken("  bot123456:ABC_def  ")
        )
        assertEquals(
            "https://api.telegram.org/bot123456:ABC_def/sendMessage",
            AlertDispatcher.sendTelegramUrl("bot123456:ABC_def")
        )
    }

    @Test
    fun telegramConfigStore_encryptsTokenAndPersistsChatId() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = TelegramConfigStore(ctx)
        store.clearConfig()

        assertFalse(store.saveConfig("invalid_token", "-100123", true))
        assertTrue(store.saveConfig("bot987654:XYZtoken9999", "  -100555666  ", true))

        val reloaded = TelegramConfigStore(ctx)
        assertTrue(reloaded.state.value.isConfigured)
        assertEquals("987654:XYZtoken9999", reloaded.getBotToken())
        assertEquals("-100555666", reloaded.getChatId())

        val prefs = ctx.getSharedPreferences("tradecanvas_telegram_secure_prefs", Context.MODE_PRIVATE)
        val rawEnc = prefs.getString("telegram_bot_token_enc_v1", "").orEmpty()
        assertTrue(rawEnc.isNotBlank())
        assertFalse(rawEnc.contains("XYZtoken9999"))
        val rawChatEnc = prefs.getString("telegram_chat_id_enc_v1", "").orEmpty()
        assertTrue(rawChatEnc.isNotBlank())
        assertFalse(rawChatEnc.contains("-100555666"))
        assertFalse(prefs.contains("telegram_chat_id_v1"))

        reloaded.clearConfig()
        assertFalse(reloaded.state.value.isConfigured)
        assertFalse(prefs.contains("telegram_chat_id_enc_v1"))
        assertFalse(prefs.contains("telegram_chat_id_v1"))
    }

    @Test
    fun telegramConfigStore_migratesLegacyPlaintextChatId() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences("tradecanvas_telegram_secure_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val initial = TelegramConfigStore(ctx)
        assertTrue(initial.saveConfig("bot123456:TokenMigrate9", "-100111222", true))
        // Simulate legacy installation with plaintext chatId key
        prefs.edit()
            .remove("telegram_chat_id_enc_v1")
            .putString("telegram_chat_id_v1", "-100333444")
            .commit()

        val migrated = TelegramConfigStore(ctx)
        assertEquals("-100333444", migrated.state.value.chatId)
        assertEquals("-100333444", migrated.getChatId())
        assertFalse(prefs.contains("telegram_chat_id_v1"))
        val encChat = prefs.getString("telegram_chat_id_enc_v1", "").orEmpty()
        assertTrue(encChat.isNotBlank())
        assertFalse(encChat.contains("-100333444"))
        migrated.clearConfig()
    }

    @Test
    fun testTelegramConnection_succeedsAndMapsCommonErrorsCleanly() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val captured = mutableListOf<CapturedHttpRequest>()
        val okDispatcher = AlertDispatcher(ctx, FakeAlertDao(), mockHttpClient(200, """{"ok":true}""", captured))

        val okRes = okDispatcher.testTelegramConnection("bot111222:TokenABC", "-100999888")
        assertTrue(okRes.ok)
        assertEquals(1, captured.size)
        assertEquals("https://api.telegram.org/bot111222:TokenABC/sendMessage", captured.first().url)
        val json = JSONObject(captured.first().body)
        assertEquals("-100999888", json.getString("chat_id"))
        assertEquals("HTML", json.getString("parse_mode"))
        assertTrue(json.getString("text").contains("BTC/USDT"))

        val unauthDispatcher = AlertDispatcher(
            ctx,
            FakeAlertDao(),
            mockHttpClient(401, """{"ok":false,"description":"Unauthorized"}""")
        )
        val unauthRes = unauthDispatcher.testTelegramConnection("111222:WrongToken", "-100999888")
        assertFalse(unauthRes.ok)
        assertTrue(unauthRes.message.contains("401"))

        val chatNotFoundDispatcher = AlertDispatcher(
            ctx,
            FakeAlertDao(),
            mockHttpClient(400, """{"ok":false,"description":"Bad Request: chat not found"}""")
        )
        val chatErr = chatNotFoundDispatcher.testTelegramConnection("111222:TokenABC", "0000")
        assertFalse(chatErr.ok)
        assertTrue(chatErr.message.contains("Chat ID", ignoreCase = true))

        val forbiddenDispatcher = AlertDispatcher(
            ctx,
            FakeAlertDao(),
            mockHttpClient(403, """{"ok":false,"description":"Forbidden: bot was blocked"}""")
        )
        assertTrue(forbiddenDispatcher.testTelegramConnection("111222:TokenABC", "-100").message.contains("403"))
    }

    @Test
    fun alertEvaluation_dispatchesFormattedTelegramAlertForPriceAndIndicator() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dao = FakeAlertDao()
        val captured = mutableListOf<CapturedHttpRequest>()
        val dispatcher = AlertDispatcher(ctx, dao, mockHttpClient(200, """{"ok":true}""", captured))

        // 1. Price crossing alert
        dispatcher.addPriceRule("BITGET_FUTURES", "BTCUSDT", "PRICE_ABOVE", 100_000.0)
        val priceEvent = dispatcher.evaluatePriceTick(
            providerId = "BITGET_FUTURES",
            providerShortName = "Bitget",
            symbol = "BTCUSDT",
            prevPrice = 99_900.0,
            currentPrice = 100_120.5,
            webhookUrl = "",
            soundEnabled = false,
            vibrateEnabled = false,
            timeframeLabel = "15m",
            telegramBotToken = "12345:SecretToken",
            telegramChatId = "-100777"
        )
        assertNotNull(priceEvent)
        assertTrue(priceEvent!!.webhookSent)
        assertTrue(priceEvent.webhookStatus.contains("TG OK"))
        assertEquals(1, captured.size)
        val tgPriceText = JSONObject(captured[0].body).getString("text")
        assertTrue(tgPriceText.contains("BTCUSDT"))
        assertTrue(tgPriceText.contains("15m"))
        assertTrue(tgPriceText.contains("100120.5"))
        assertTrue(tgPriceText.contains("PRICE_ABOVE"))

        // 2. Indicator crossing alert
        dispatcher.addIndicatorRule(
            providerId = "INDICES",
            symbol = "GC=F",
            conditionType = "INDICATOR_ABOVE",
            signalName = AlertDispatcher.encodeIndicatorSignal("rsi_1", "RSI(14)"),
            thresholdValue = 70.0
        )
        val candles = listOf(
            Candle(1_700_000_000_000L, 2650.0, 2660.0, 2645.0, 2655.0, 100.0, true),
            Candle(1_700_003_600_000L, 2655.0, 2675.0, 2654.0, 2672.25, 140.0, true)
        )
        val models = listOf(
            IndicatorRenderModel(
                scriptId = "rsi_1",
                scriptTitle = "RSI Custom",
                hasSubpane = true,
                subpanePlots = listOf(
                    PlotSeries(
                        id = "p1",
                        title = "RSI(14)",
                        values = doubleArrayOf(68.0, 72.5),
                        defaultColor = Color(0xFF00E676L)
                    )
                )
            )
        )
        val indEvent = dispatcher.evaluateIndicatorAlerts(
            providerId = "INDICES",
            providerShortName = "Yahoo Free",
            symbol = "GC=F",
            candles = candles,
            indicatorModels = models,
            webhookUrl = "",
            soundEnabled = false,
            vibrateEnabled = false,
            timeframeLabel = "1h",
            telegramBotToken = "12345:SecretToken",
            telegramChatId = "-100777"
        )
        assertNotNull(indEvent)
        assertEquals(2, captured.size)
        val tgIndText = JSONObject(captured[1].body).getString("text")
        assertTrue(tgIndText.contains("GC=F"))
        assertTrue(tgIndText.contains("1h"))
        assertTrue(tgIndText.contains("2672.25"))
        assertTrue(tgIndText.contains("RSI(14)"))
    }

    @Test
    fun alertRulesCache_avoidsRedundantDbReadsAndInvalidatesOnMutation() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dao = FakeAlertDao()
        val dispatcher = AlertDispatcher(ctx, dao, mockHttpClient(200, """{"ok":true}"""))

        // Cold cache: first eval hits DB once
        dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 90_000.0, 90_100.0, "", soundEnabled = false, vibrateEnabled = false)
        assertEquals(1, dao.enabledRulesQueryCount)
        assertFalse(dispatcher.hasEnabledPriceAlerts("BINANCE", "BTCUSDT"))
        assertFalse(dispatcher.hasEnabledIndicatorAlerts("BINANCE", "BTCUSDT"))
        assertFalse(dispatcher.hasEnabledDrawingAlerts("BINANCE", "BTCUSDT"))

        // Repeated ticks skip DB completely
        repeat(5) {
            dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 90_100.0, 90_200.0, "", soundEnabled = false, vibrateEnabled = false)
        }
        assertEquals(1, dao.enabledRulesQueryCount)

        // Adding a price rule invalidates cache -> next tick refreshes from DB
        dispatcher.addPriceRule("BINANCE", "BTCUSDT", "PRICE_ABOVE", 100_000.0)
        assertTrue(dispatcher.hasEnabledPriceAlerts("BINANCE", "BTCUSDT"))
        dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 90_200.0, 90_300.0, "", soundEnabled = false, vibrateEnabled = false)
        assertEquals(2, dao.enabledRulesQueryCount)
        assertTrue(dispatcher.hasEnabledPriceAlerts("BINANCE", "BTCUSDT"))
        assertFalse(dispatcher.hasEnabledIndicatorAlerts("BINANCE", "BTCUSDT"))

        // Subsequent non-crossing ticks hit the warm cache
        dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 90_300.0, 90_400.0, "", soundEnabled = false, vibrateEnabled = false)
        assertEquals(2, dao.enabledRulesQueryCount)

        // Crossing triggers and disables rule -> invalidates cache so next tick refreshes
        val fired = dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 99_900.0, 100_100.0, "", soundEnabled = false, vibrateEnabled = false)
        assertNotNull(fired)
        dispatcher.evaluatePriceTick("BINANCE", "Binance", "BTCUSDT", 100_100.0, 100_200.0, "", soundEnabled = false, vibrateEnabled = false)
        assertEquals(3, dao.enabledRulesQueryCount)
        assertFalse(dispatcher.hasEnabledPriceAlerts("BINANCE", "BTCUSDT"))
    }
}
