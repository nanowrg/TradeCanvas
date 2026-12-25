package com.example

import android.content.Context
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.network.ApiErrorCategory
import com.example.data.network.ApiErrorClassifier
import com.example.data.network.ApiRequestException
import com.example.data.network.AuthTestResult
import com.example.data.network.CustomProviderPresetCatalog
import com.example.data.network.DynamicRestExchangeAdapter
import com.example.data.network.IndexAdapter
import com.example.data.network.ProviderCatalog
import com.example.data.network.SymbolCatalogService
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.AssetClass
import com.example.model.ExchangeId
import com.example.model.Timeframe
import com.example.ui.components.BrokerConnectionsSheet
import com.example.ui.theme.DegenViewTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChartPulseUpdateTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rebrand_tradeCanvasStringsAndDegenViewAttributionAreConsistent() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("TradeCanvas", ctx.getString(R.string.app_name))
        assertTrue(ctx.getString(R.string.credits_title).isNotBlank())
        assertTrue(ctx.getString(R.string.credits_body).contains("DegenView"))

        val es = stringsFor(AppLanguage.ES)
        val en = stringsFor(AppLanguage.EN)
        assertTrue(es.aboutLicenseBody.contains("TradeCanvas"))
        assertTrue(en.aboutLicenseBody.contains("TradeCanvas"))
        assertTrue(es.searchActiveApisSub.contains("Binance"))
        assertTrue(es.searchActiveApisSub.contains("Bybit"))
        assertTrue(es.searchActiveApisSub.contains("Yahoo"))
        assertTrue(en.searchActiveApisSub.contains("Indices/Gold"))
    }

    @Test
    fun defaultPublicFeeds_binanceBybitBitgetAndYahooIndicesWorkWithoutKeys() = runBlocking {
        val defaults = ProviderCatalog.DEFAULT_PUBLIC_SEARCH_PROVIDERS
        assertTrue(ExchangeId.BITUNIX_FUTURES.id in defaults)
        assertTrue(ExchangeId.BINANCE_SPOT.id in defaults)
        assertTrue(ExchangeId.BITGET_FUTURES.id in defaults)
        assertTrue("SIMPLEFX" in defaults)
        assertTrue(ExchangeId.INDICES.id in defaults)

        defaults.forEach { pid ->
            assertTrue(
                "Expected $pid enabled by default with empty connections",
                ProviderCatalog.isProviderEnabledForSearch(
                    providerId = pid,
                    apiConnections = emptyList(),
                    customProviders = emptyList(),
                    hiddenProviderIds = emptySet(),
                    activeProviderId = ExchangeId.BITGET_FUTURES.id
                )
            )
        }

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = DegenDatabase.getInstance(ctx)
        DegenDatabase.seedDefaults(db, ctx)
        val wl = db.watchlistDao().getAll()
        val indexSymbols = wl.filter { it.exchange == ExchangeId.INDICES.id }.map { it.symbol }.toSet()
        assertTrue("^GSPC" in indexSymbols)
        assertTrue("^NDX" in indexSymbols)
        assertTrue("^DJI" in indexSymbols)
        assertTrue("GC=F" in indexSymbols)

        val fallbackIndices = SymbolCatalogService.fallbackCatalogFor(ExchangeId.INDICES.id)
        assertTrue(fallbackIndices.any { it.symbol == "GC=F" && it.displayName == "XAU/USD" })
        assertTrue(fallbackIndices.any { it.symbol == "^DJI" && it.displayName == "US30" })
        assertTrue(fallbackIndices.any { it.symbol == "^GSPC" && it.displayName == "SPX" })
        assertTrue(fallbackIndices.any { it.symbol == "^NDX" && it.displayName == "NDX" })

        val us30 = fallbackIndices.first { it.symbol == "^DJI" }
        assertTrue(SymbolCatalogService.matchesMarketQuery("US30", us30.symbol, us30.displayName, us30.description, us30.providerShortName, us30.searchKey))
        val gold = fallbackIndices.first { it.symbol == "GC=F" }
        assertTrue(SymbolCatalogService.matchesMarketQuery("XAU/USD", gold.symbol, gold.displayName, gold.description, gold.providerShortName, gold.searchKey))
        assertTrue(SymbolCatalogService.matchesMarketQuery("ORO", gold.symbol, gold.displayName, gold.description, gold.providerShortName, gold.searchKey))
    }

    @Test
    fun indexAdapter_normalizesAliasesAndParsesYahooChartV8() {
        assertEquals("GC=F", IndexAdapter.normalizeYahooSymbol("XAUUSD"))
        assertEquals("GC=F", IndexAdapter.normalizeYahooSymbol("XAU/USD"))
        assertEquals("GC=F", IndexAdapter.normalizeYahooSymbol("gold"))
        assertEquals("^GSPC", IndexAdapter.normalizeYahooSymbol("SPX"))
        assertEquals("^NDX", IndexAdapter.normalizeYahooSymbol("NAS100"))
        assertEquals("^DJI", IndexAdapter.normalizeYahooSymbol("US30"))

        val yahooJson = """
            {
              "chart": {
                "result": [
                  {
                    "meta": {
                      "symbol": "GC=F",
                      "regularMarketPrice": 2742.5,
                      "chartPreviousClose": 2710.0,
                      "regularMarketDayHigh": 2750.0,
                      "regularMarketDayLow": 2705.0,
                      "regularMarketVolume": 125000
                    },
                    "timestamp": [1730000000, 1730000300],
                    "indicators": {
                      "quote": [
                        {
                          "open": [2715.0, 2730.0],
                          "high": [2735.0, 2750.0],
                          "low": [2710.0, 2728.0],
                          "close": [2730.0, 2742.5],
                          "volume": [1200, 1800]
                        }
                      ]
                    }
                  }
                ],
                "error": null
              }
            }
        """.trimIndent()

        val bars = IndexAdapter.parseYahooChartJson(yahooJson, Timeframe.M5, limit = 50, nowMs = 1_800_000_000_000L)
        assertEquals(2, bars.size)
        assertEquals(2715.0, bars[0].open, 1e-6)
        assertEquals(2742.5, bars[1].close, 1e-6)

        val quote = IndexAdapter.parseYahooQuoteFromChartJson(ExchangeId.INDICES.id, "GC=F", yahooJson, nowMs = 1_800_000_000_000L)
        assertNotNull(quote)
        assertEquals(2742.5, quote!!.lastPrice, 1e-6)
        assertEquals(((2742.5 - 2710.0) / 2710.0) * 100.0, quote.change24hPct, 1e-4)
    }

    @Test
    fun customProviderPresets_detectAll11Brokers() {
        val cases = listOf(
            "Binance" to "https://api.binance.com",
            "Bybit" to "https://api.bybit.com",
            "Bitget" to "https://api.bitget.com",
            "Kraken" to "https://api.kraken.com",
            "Coinbase" to "https://api.exchange.coinbase.com",
            "OANDA" to "https://api-fxpractice.oanda.com",
            "TwelveData" to "https://api.twelvedata.com",
            "AlphaVantage" to "https://www.alphavantage.co",
            "Polygon" to "https://api.polygon.io",
            "Finnhub" to "https://finnhub.io",
            "Yahoo" to "https://query1.finance.yahoo.com"
        )
        cases.forEach { (typed, expectedUrl) ->
            val preset = CustomProviderPresetCatalog.detectProvider(typed)
            assertNotNull("Expected preset for '$typed'", preset)
            assertEquals(expectedUrl, preset!!.baseUrl)
        }
    }

    @Test
    fun dynamicRestAdapter_parsesOandaKrakenAlphaVantageFinnhubYahooAndClassifiesErrors() {
        fun entityFor(presetId: String): CustomProviderEntity {
            val p = CustomProviderPresetCatalog.findById(presetId)!!
            return CustomProviderEntity(
                providerId = "TEST_$presetId",
                name = p.displayName,
                shortName = p.shortName,
                defaultAssetClass = p.assetClass.name,
                baseUrl = p.baseUrl,
                candlesPath = p.candlesPath,
                authMode = p.authMode,
                authParamName = p.authParamName,
                tf1m = p.tf1m,
                tf5m = p.tf5m,
                tf15m = p.tf15m,
                tf1h = p.tf1h,
                tf4h = p.tf4h,
                tf1d = p.tf1d,
                dataArrayPath = p.dataArrayPath,
                timestampField = p.timestampField,
                openField = p.openField,
                highField = p.highField,
                lowField = p.lowField,
                closeField = p.closeField,
                volumeField = p.volumeField,
                timestampUnit = p.timestampUnit,
                wsUrl = "",
                createdAtMs = 1L
            )
        }

        // OANDA nested mid.o/h/l/c + ISO time
        val oandaJson = """
            {"candles":[{"time":"2026-01-10T10:00:00Z","volume":55,"mid":{"o":"2650.1","h":"2655.4","l":"2648.0","c":"2653.8"}}]}
        """.trimIndent()
        val oandaBars = DynamicRestExchangeAdapter.parseCandlesPayload(oandaJson, entityFor("oanda"), 300_000L, Long.MAX_VALUE)
        assertEquals(1, oandaBars.size)
        assertEquals(2650.1, oandaBars[0].open, 1e-6)
        assertEquals(2653.8, oandaBars[0].close, 1e-6)

        // Kraken wildcard result.*
        val krakenJson = """
            {"error":[],"result":{"XXBTZUSD":[[1700000000,"35000.0","35100.0","34900.0","35050.0","35020.0","12.5",40]],"last":1700000000}}
        """.trimIndent()
        val krakenBars = DynamicRestExchangeAdapter.parseCandlesPayload(krakenJson, entityFor("kraken"), 300_000L, Long.MAX_VALUE)
        assertEquals(1, krakenBars.size)
        assertEquals(35050.0, krakenBars[0].close, 1e-6)
        assertEquals(12.5, krakenBars[0].volume, 1e-6)

        // AlphaVantage Time Series* keyed object map
        val avJson = """
            {"Time Series (5min)":{"2026-01-10T10:05:00Z":{"1. open":"590.1","2. high":"591.2","3. low":"589.5","4. close":"590.8","5. volume":"10000"}}}
        """.trimIndent()
        val avBars = DynamicRestExchangeAdapter.parseCandlesPayload(avJson, entityFor("alphavantage"), 300_000L, Long.MAX_VALUE)
        assertEquals(1, avBars.size)
        assertEquals(590.8, avBars[0].close, 1e-6)

        // Finnhub parallel column arrays
        val fhJson = """
            {"s":"ok","t":[1700000000,1700000300],"o":[220.0,221.0],"h":[222.0,223.0],"l":[219.0,220.5],"c":[221.0,222.5],"v":[500,700]}
        """.trimIndent()
        val fhBars = DynamicRestExchangeAdapter.parseCandlesPayload(fhJson, entityFor("finnhub"), 300_000L, Long.MAX_VALUE)
        assertEquals(2, fhBars.size)
        assertEquals(222.5, fhBars[1].close, 1e-6)

        // Yahoo chart.result.0 nested parallel column arrays
        val yfJson = """
            {"chart":{"result":[{"timestamp":[1700000000],"indicators":{"quote":[{"open":[2700.0],"high":[2710.0],"low":[2695.0],"close":[2708.0],"volume":[999]}]}}]}}
        """.trimIndent()
        val yfBars = DynamicRestExchangeAdapter.parseCandlesPayload(yfJson, entityFor("yahoo"), 300_000L, Long.MAX_VALUE)
        assertEquals(1, yfBars.size)
        assertEquals(2708.0, yfBars[0].close, 1e-6)

        // Error classifier checks
        val err401 = ApiErrorClassifier.fromHttp("Polygon", 401, """{"message":"Unknown API Key"}""")
        assertEquals(ApiErrorCategory.INVALID_AUTH, err401.category)
        assertTrue(err401.title.contains("401"))

        val err403 = ApiErrorClassifier.fromHttp("Binance", 403, "")
        assertEquals(ApiErrorCategory.GEO_OR_FORBIDDEN, err403.category)
        assertTrue(err403.title.contains("403"))

        val err429 = ApiErrorClassifier.fromHttp("AlphaV", 429, "", retryAfterSec = 10)
        assertEquals(ApiErrorCategory.RATE_LIMIT, err429.category)

        assertEquals(ApiErrorCategory.TIMEOUT, ApiErrorClassifier.fromThrowable("API", SocketTimeoutException("timeout")).category)
        assertEquals(ApiErrorCategory.DNS_OR_OFFLINE, ApiErrorClassifier.fromThrowable("API", UnknownHostException("api.bad.host")).category)
        assertEquals(ApiErrorCategory.SSL_ERROR, ApiErrorClassifier.fromThrowable("API", SSLException("cert")).category)

        val noDataErr = runCatching {
            DynamicRestExchangeAdapter.parseCandlesPayload("""{"s":"no_data"}""", entityFor("finnhub"), 300_000L)
        }.exceptionOrNull() as ApiRequestException
        assertEquals(ApiErrorCategory.NOT_FOUND, noDataErr.classified.category)
    }

    @Test
    fun brokerConnectionsSheet_autofillsCustomApiAndShowsValidationErrorDialogAndBanner() {
        composeRule.waitForIdle()
        val testResultState = androidx.compose.runtime.mutableStateOf<AuthTestResult?>(null)

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContentView(
                ComposeView(composeRule.activity).apply {
                    setContent {
                        DegenViewTheme {
                            BrokerConnectionsSheet(
                                connections = emptyList(),
                                customProviders = emptyList(),
                                isTestingConnection = false,
                                lastTestResult = testResultState.value,
                                onSaveCredentials = { _, _, _ -> },
                                onTestCredentials = { _, _, _, _ -> },
                                onDeleteCredentials = {},
                                onSaveCustomProvider = { _, _ -> },
                                onDeleteCustomProvider = {},
                                onOpenProviderSymbol = { _, _ -> },
                                onDismiss = {}
                            )
                        }
                    }
                }
            )
        }
        composeRule.waitForIdle()

        // Switch to Custom API Engine tab
        composeRule.onNodeWithTag("brokers_tab_1").performClick()
        composeRule.waitForIdle()

        // Type "Yahoo" -> auto-detects Yahoo Finance preset and fills Base URL
        composeRule.onNodeWithTag("custom_api_name_input").performTextInput("Yahoo")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detected_provider_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("custom_api_baseurl_input").assertTextContains("https://query1.finance.yahoo.com")

        // Type "OANDA" -> auto-detects OANDA and updates Base URL + probe symbol
        composeRule.onNodeWithTag("custom_api_name_input").performTextClearance()
        composeRule.onNodeWithTag("custom_api_name_input").performTextInput("OANDA")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_api_baseurl_input").assertTextContains("https://api-fxpractice.oanda.com")
        composeRule.onNodeWithTag("custom_api_probe_symbol_input").assertTextContains("XAU_USD")

        // Simulate failed connection test -> verifies Dialog + Banner both show exact reason
        composeRule.activity.runOnUiThread {
            testResultState.value = AuthTestResult(
                success = false,
                statusCode = "ERROR",
                message = "Error 401 (OANDA): API Key, Token o firma inválidos",
                accountSummary = "Error 401: API Key inválida",
                errorHint = "Verifica el Bearer Access Token."
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("connection_validation_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("validation_dialog_dismiss_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("connection_validation_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Error 401 (OANDA): API Key, Token o firma inválidos", substring = true).performScrollTo().assertIsDisplayed()
    }
}
