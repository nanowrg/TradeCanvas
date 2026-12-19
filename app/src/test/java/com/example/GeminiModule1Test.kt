package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.PineScriptEntity
import com.example.data.network.MarketTickerQuote
import com.example.data.repository.ChartContextSerializer
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiResult
import com.example.data.repository.GeminiRole
import com.example.data.security.GeminiKeyStore
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PlotSeries
import com.example.i18n.AppLanguage
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ChartType
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.chart.DrawingToolType
import com.example.viewmodel.TerminalViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class GeminiModule1Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun geminiKeyStore_encryptsPersistsAndReactsToSaveAndDelete() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GeminiKeyStore(context)
        store.deleteApiKey()
        assertFalse(store.hasActiveGeminiKey.value)
        assertEquals("", store.getApiKey())

        // Too short key is rejected
        assertFalse(store.saveApiKey("short_key"))
        assertFalse(store.hasActiveGeminiKey.value)

        val sampleKey = "AIzaSyMockUnitKey1234567890"
        assertTrue(store.saveApiKey("  $sampleKey  "))
        assertTrue(store.hasActiveGeminiKey.value)
        assertEquals(sampleKey, store.getApiKey())
        assertEquals("AIza••••••••7890", store.maskedKeyPreview.value)

        // Verify stored SharedPreferences value is encrypted and never plaintext
        val rawPrefs = context.getSharedPreferences("tradecanvas_ai_secure_prefs", Context.MODE_PRIVATE)
        val rawStored = rawPrefs.getString("gemini_api_key_enc_v1", "").orEmpty()
        assertTrue(rawStored.isNotBlank())
        assertFalse(rawStored.contains(sampleKey))

        // Reload in a fresh store instance
        val reloaded = GeminiKeyStore(context)
        assertTrue(reloaded.hasActiveGeminiKey.value)
        assertEquals(sampleKey, reloaded.getApiKey())

        reloaded.deleteApiKey()
        assertFalse(reloaded.hasActiveGeminiKey.value)
        assertEquals("", reloaded.getApiKey())
    }

    @Test
    fun geminiRepository_sendsHeaderPayloadAndMapsResponsesAndErrors() = runTest {
        var capturedUrl = ""
        var capturedHeaderKey: String? = null
        var capturedBodyJson: JSONObject? = null
        var nextStatusCode = 200
        var nextBody = """{"candidates":[{"content":{"parts":[{"text":"Sesgo alcista sobre soporte 64,200"}]}}]}"""
        var throwIo = false

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                if (throwIo) throw IOException("simulated offline")
                val req = chain.request()
                capturedUrl = req.url.toString()
                capturedHeaderKey = req.header("x-goog-api-key")
                val buf = Buffer()
                req.body?.writeTo(buf)
                capturedBodyJson = JSONObject(buf.readUtf8())
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(nextStatusCode)
                    .message(if (nextStatusCode == 200) "OK" else "ERR")
                    .body(nextBody.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val repo = GeminiRepository(httpClient = fakeClient)
        val okRes = repo.generateContent(
            apiKey = "AIzaSyRepoTestKey12345678",
            systemPrompt = "SYSTEM_CHART_SNAPSHOT",
            conversation = listOf(GeminiChatTurn(role = GeminiRole.USER, text = "¿Cómo ves el precio?"))
        )
        assertTrue(okRes is GeminiResult.Success)
        assertEquals("Sesgo alcista sobre soporte 64,200", (okRes as GeminiResult.Success).text)
        assertFalse("API key must never appear in URL query string", capturedUrl.contains("AIzaSyRepoTestKey"))
        assertEquals("AIzaSyRepoTestKey12345678", capturedHeaderKey)
        val bodyJson = capturedBodyJson!!
        assertEquals(
            "SYSTEM_CHART_SNAPSHOT",
            bodyJson.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")
        )
        assertEquals(
            "user",
            bodyJson.getJSONArray("contents").getJSONObject(0).getString("role")
        )

        // 429 RESOURCE_EXHAUSTED
        nextStatusCode = 429
        nextBody = """{"error":{"code":429,"message":"Quota exceeded","status":"RESOURCE_EXHAUSTED"}}"""
        val quotaRes = repo.generateContent(
            apiKey = "AIzaSyRepoTestKey12345678",
            systemPrompt = "SYS",
            conversation = listOf(GeminiChatTurn(role = GeminiRole.USER, text = "ping"))
        )
        assertTrue(quotaRes is GeminiResult.QuotaExceeded)

        // 401 Invalid Key
        nextStatusCode = 401
        nextBody = """{"error":{"code":401,"message":"API_KEY_INVALID","status":"UNAUTHENTICATED"}}"""
        val invalidRes = repo.generateContent(
            apiKey = "AIzaSyRepoTestKey12345678",
            systemPrompt = "SYS",
            conversation = listOf(GeminiChatTurn(role = GeminiRole.USER, text = "ping"))
        )
        assertTrue(invalidRes is GeminiResult.InvalidApiKey)

        // IOException -> NetworkError
        throwIo = true
        val netRes = repo.generateContent(
            apiKey = "AIzaSyRepoTestKey12345678",
            systemPrompt = "SYS",
            conversation = listOf(GeminiChatTurn(role = GeminiRole.USER, text = "ping"))
        )
        assertTrue(netRes is GeminiResult.NetworkError)
    }

    @Test
    fun chartContextSerializer_includesOhlcvIndicatorsDrawingsAndCustomScripts() {
        val meta = SymbolMeta(
            exchange = ExchangeId.BITGET_FUTURES,
            symbol = "BTCUSDT",
            displayName = "BTC/USDT",
            description = "Bitcoin Futures",
            assetClass = AssetClass.CRYPTO,
            timezone = "UTC",
            minTick = 0.1
        )
        val candles = listOf(
            Candle(1_700_000_000_000L, 64000.0, 64300.0, 63900.0, 64200.0, 125.0),
            Candle(1_700_000_900_000L, 64200.0, 64650.0, 64100.0, 64580.0, 210.5)
        )
        val indicators = listOf(
            IndicatorRenderModel(
                scriptId = "builtin_rsi",
                scriptTitle = "RSI (14)",
                overlayPlots = emptyList(),
                subpanePlots = listOf(
                    PlotSeries(
                        id = "rsi",
                        title = "RSI",
                        values = doubleArrayOf(52.4, 61.8),
                        defaultColor = Color(0xFF00E676)
                    )
                )
            )
        )
        val drawings = listOf(
            ChartDrawingEntity(
                id = "draw_1",
                exchange = "bitget_futures",
                symbol = "BTCUSDT",
                toolType = DrawingToolType.HORIZONTAL_LINE.name,
                timeMs1 = 1_700_000_000_000L,
                price1 = 63850.0,
                timeMs2 = 1_700_000_900_000L,
                price2 = 63850.0,
                colorHex = 0xFF00E676L,
                strokeWidth = 2f,
                lineStyle = "SOLID",
                labelText = "Soporte H4",
                createdAtMs = 1_700_000_000_000L
            )
        )
        val customScripts = listOf(
            PineScriptEntity(
                id = "custom_1",
                title = "Mi Estrategia ORB",
                sourceCode = "//@version=6\nindicator(\"ORB\")\nplot(close)",
                isBuiltIn = false,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = 1_700_000_000_000L
            )
        )

        val prompt = ChartContextSerializer.buildAnalystSystemPrompt(
            language = AppLanguage.ES,
            symbolMeta = meta,
            timeframe = Timeframe.M15,
            chartType = ChartType.CANDLES,
            candles = candles,
            tickerQuote = MarketTickerQuote(
                providerId = "bitget_futures",
                symbol = "BTCUSDT",
                lastPrice = 64580.0,
                change24hPct = 2.45
            ),
            indicatorModels = indicators,
            hiddenIndicatorIds = emptySet(),
            drawings = drawings,
            hideAllDrawings = false,
            pineScripts = customScripts
        )

        assertTrue(prompt.contains("BTC/USDT (BTCUSDT)"))
        assertTrue(prompt.contains("64580.0"))
        assertTrue(prompt.contains("RSI (14)"))
        assertTrue(prompt.contains("61.8"))
        assertTrue(prompt.contains("HORIZONTAL_LINE"))
        assertTrue(prompt.contains("Soporte H4"))
        assertTrue(prompt.contains("Mi Estrategia ORB"))
    }

    @Test
    fun uiFlow_hidesAiWhenKeyInactive_enablesChartAnalystWhenSaved_andInjectsLiveContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        vm.deleteGeminiApiKey()
        GeminiKeyStore(context).deleteApiKey()
        composeRule.waitForIdle()

        // Rule: AI entry points are completely hidden when hasActiveGeminiKey == false
        composeRule.onNodeWithTag("ai_chart_analyst_button").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_ai_analyst_sheet").assertDoesNotExist()

        // Open Settings -> Data tab -> expand Gemini AI -> check Inactive status -> save valid Gemini API Key
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_data_gemini_ai_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_gemini_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_status_badge").assertTextContains("Inactiva")

        val testKey = "AIzaSyModule1IntegrationKey9999"
        composeRule.onNodeWithTag("gemini_api_key_input").performScrollTo().performTextInput(testKey)
        composeRule.onNodeWithTag("save_gemini_key_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_status_badge").assertTextContains("Activa")

        // Close Settings and verify AI sparkle button now appears inside bottom 3-dots menu
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_more_tools_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_chart_analyst_button").assertIsDisplayed()

        // Inject mock HTTP client into VM's unified GeminiRepository
        var capturedSystemPrompt = ""
        val interceptorHit = java.util.concurrent.atomic.AtomicBoolean(false)
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                interceptorHit.set(true)
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                val body = JSONObject(buf.readUtf8())
                capturedSystemPrompt = body.getJSONObject("systemInstruction")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """{"candidates":[{"content":{"parts":[{"text":"Confluencia alcista detectada en tu gráfico actual."}]}}]}"""
                            .toResponseBody("application/json".toMediaType())
                    )
                    .build()
            })
            .build()
        vm.geminiRepository = GeminiRepository(httpClient = mockHttp)

        // Open floating translucent Chart Analyst overlay and send a prompt
        composeRule.onNodeWithTag("ai_chart_analyst_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_ai_analyst_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_analyst_prompt_input").performTextInput("Analiza el gráfico")
        composeRule.onNodeWithTag("ai_analyst_send_button").performClick()
        val deadline = System.currentTimeMillis() + 5_000L
        while (!vm.uiState.value.aiAnalystMessages.any { it.role == GeminiRole.MODEL } &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(25L)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()
        }
        val stAfterSend = vm.uiState.value
        assertTrue(
            "Expected MODEL reply (interceptorHit=${interceptorHit.get()}, loading=${stAfterSend.isAiAnalystLoading}, err=${stAfterSend.aiAnalystError}, msgs=${stAfterSend.aiAnalystMessages.map { it.role to it.text }})",
            stAfterSend.aiAnalystMessages.any { it.role == GeminiRole.MODEL }
        )
        composeRule.waitForIdle()

        assertTrue(capturedSystemPrompt.contains("=== VISIBLE SCREEN CHART SNAPSHOT (READ-ONLY) ==="))
        composeRule.onNodeWithText("Confluencia alcista detectada en tu gráfico actual.").assertIsDisplayed()

        // Deleting API key immediately hides AI sheet & TopTerminalBar icon
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_data_gemini_ai_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_gemini_key_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_status_badge").assertTextContains("Inactiva")
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chart_more_tools_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_chart_analyst_button").assertDoesNotExist()
        composeRule.onNodeWithTag("chart_ai_analyst_sheet").assertDoesNotExist()
    }
}
