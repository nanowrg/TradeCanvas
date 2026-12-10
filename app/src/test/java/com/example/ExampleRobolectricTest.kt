package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CustomProviderEntity
import com.example.data.network.AlpacaAdapter
import com.example.data.network.CoinbaseAdapter
import com.example.data.network.DynamicRestExchangeAdapter
import com.example.data.network.SymbolCatalogService
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.Timeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `mainActivity launches and renders without crashing`() {
    composeRule.waitForIdle()
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TradeCanvas", appName)
  }

  @Test
  fun `dynamic rest adapter parses object and array klines`() {
    val objectSpec = CustomProviderEntity(
      providerId = "custom_obj",
      name = "Custom Obj",
      shortName = "COBJ",
      defaultAssetClass = "CRYPTO",
      baseUrl = "https://api.example.com",
      candlesPath = "/v1/klines",
      authMode = "NONE",
      authParamName = "",
      tf1m = "1m",
      tf5m = "5m",
      tf15m = "15m",
      tf1h = "1h",
      tf4h = "4h",
      tf1d = "1d",
      dataArrayPath = "result.bars",
      timestampField = "t",
      openField = "o",
      highField = "h",
      lowField = "l",
      closeField = "c",
      volumeField = "v",
      timestampUnit = "SEC",
      wsUrl = "",
      createdAtMs = 1L
    )
    val objectJson = """
      {
        "result": {
          "bars": [
            {"t": 1700000300, "o": "105.0", "h": "110.0", "l": "104.0", "c": "108.5", "v": "45.2"},
            {"t": 1700000000, "o": "100.0", "h": "106.0", "l": "99.0", "c": "105.0", "v": "30.0"}
          ]
        }
      }
    """.trimIndent()
    val parsedObjects = DynamicRestExchangeAdapter.parseCandlesPayload(objectJson, objectSpec, 300_000L, 1_800_000_000_000L)
    assertEquals(2, parsedObjects.size)
    assertEquals(1_700_000_000_000L, parsedObjects[0].openTimeMs)
    assertEquals(108.5, parsedObjects[1].close, 1e-6)
    assertTrue(parsedObjects.all { it.isConfirmed })

    val arraySpec = objectSpec.copy(
      providerId = "custom_arr",
      dataArrayPath = "",
      timestampField = "0",
      openField = "1",
      highField = "2",
      lowField = "3",
      closeField = "4",
      volumeField = "5",
      timestampUnit = "MS"
    )
    val arrayJson = """
      [
        [1700000000000, "50000", "50500", "49800", "50200", "12.5"],
        [1700000300000, "50200", "50800", "50100", "50750", "18.0"]
      ]
    """.trimIndent()
    val parsedArrays = DynamicRestExchangeAdapter.parseCandlesPayload(arrayJson, arraySpec, 300_000L, 1_800_000_000_000L)
    assertEquals(2, parsedArrays.size)
    assertEquals(50000.0, parsedArrays[0].open, 1e-6)
    assertEquals(50750.0, parsedArrays[1].close, 1e-6)
  }

  @Test
  fun coinbaseAndAlpacaAdapters_normalizeParseAndAggregate4h() {
    assertEquals("BTC-USD", CoinbaseAdapter.normalizeProductId("BTCUSD"))
    assertEquals("BTC-USDT", CoinbaseAdapter.normalizeProductId("BTCUSDT"))
    assertEquals("SOL-USD", CoinbaseAdapter.normalizeProductId("SOL/USD"))
    assertEquals("ETH-USD", CoinbaseAdapter.normalizeProductId("ETH"))

    val cbRaw = "[[1700006400, 95.0, 106.0, 100.0, 104.0, 12.5],[1700002800, 92.0, 101.0, 94.0, 100.0, 8.0]]"
    val parsedCb = CoinbaseAdapter.parseCandlesJson(cbRaw, Timeframe.H1.ms, nowMs = 1_800_000_000_000L)
    assertEquals(2, parsedCb.size)
    assertTrue(parsedCb[0].openTimeMs < parsedCb[1].openTimeMs)
    assertEquals(94.0, parsedCb[0].open, 1e-6)
    assertEquals(104.0, parsedCb[1].close, 1e-6)

    val baseBucket = 1_700_006_400_000L - (1_700_006_400_000L % Timeframe.H4.ms)
    val h1Bars = listOf(
      Candle(baseBucket, 100.0, 105.0, 98.0, 102.0, 10.0, true),
      Candle(baseBucket + Timeframe.H1.ms, 102.0, 112.0, 99.0, 109.0, 15.0, true)
    )
    val h4 = CoinbaseAdapter.aggregateTo4hCandles(h1Bars, nowMs = baseBucket + Timeframe.H4.ms + 1000L)
    assertEquals(1, h4.size)
    assertEquals(100.0, h4[0].open, 1e-6)
    assertEquals(112.0, h4[0].high, 1e-6)
    assertEquals(98.0, h4[0].low, 1e-6)
    assertEquals(109.0, h4[0].close, 1e-6)
    assertEquals(25.0, h4[0].volume, 1e-6)

    assertEquals("4Hour", AlpacaAdapter.alpacaTimeframeParam(Timeframe.H4))
    val alpacaStockRaw = """
      {"bars":[{"t":"2026-01-15T14:30:00Z","o":220.5,"h":223.0,"l":219.8,"c":222.4,"v":145000}]}
    """.trimIndent()
    val parsedStock = AlpacaAdapter.parseBarsJson(alpacaStockRaw, "AAPL", Timeframe.M15.ms, nowMs = Long.MAX_VALUE)
    assertEquals(1, parsedStock.size)
    assertEquals(220.5, parsedStock[0].open, 1e-6)
    assertEquals(222.4, parsedStock[0].close, 1e-6)

    val alpacaCryptoRaw = """
      {"bars":{"BTC/USD":[{"t":"2026-01-15T15:00:00Z","o":95000,"h":95500,"l":94800,"c":95200,"v":42.1}]}}
    """.trimIndent()
    val parsedAlpacaCrypto = AlpacaAdapter.parseBarsJson(alpacaCryptoRaw, "BTC/USD", Timeframe.H1.ms, nowMs = Long.MAX_VALUE)
    assertEquals(1, parsedAlpacaCrypto.size)
    assertEquals(95200.0, parsedAlpacaCrypto[0].close, 1e-6)
  }

  @Test
  fun symbolCatalogParsers_parseRealApiPayloads() {
    val bgFutures = """
      {"code":"00000","data":[{"symbol":"BTCUSDT","baseCoin":"BTC","quoteCoin":"USDT","pricePlace":1,"symbolStatus":"normal"},{"symbol":"XAUUSDT","baseCoin":"XAU","quoteCoin":"USDT","pricePlace":2,"symbolStatus":"normal"}]}
    """.trimIndent()
    val resBgF = SymbolCatalogService.parseBitgetFuturesCatalogJson(bgFutures)
    assertEquals(2, resBgF.size)
    assertEquals(AssetClass.CRYPTO, resBgF.first { it.symbol == "BTCUSDT" }.assetClass)
    assertEquals(AssetClass.GOLD, resBgF.first { it.symbol == "XAUUSDT" }.assetClass)

    val bnSpot = """
      {"symbols":[{"symbol":"SOLUSDT","status":"TRADING","isSpotTradingAllowed":true,"baseAsset":"SOL","quoteAsset":"USDT","filters":[{"filterType":"PRICE_FILTER","tickSize":"0.001"}]}]}
    """.trimIndent()
    val resBn = SymbolCatalogService.parseBinanceSpotCatalogJson(bnSpot)
    assertEquals(1, resBn.size)
    assertEquals(0.001, resBn[0].minTick, 1e-6)

    val cbProducts = """
      [{"id":"ETH-USD","base_currency":"ETH","quote_currency":"USD","quote_increment":"0.01","status":"online","trading_disabled":false}]
    """.trimIndent()
    val resCb = SymbolCatalogService.parseCoinbaseCatalogJson(cbProducts)
    assertEquals(1, resCb.size)
    assertEquals("ETH/USD", resCb[0].displayName)

    val alpacaAssets = """
      [{"symbol":"NVDA","name":"NVIDIA Corporation","exchange":"NASDAQ","status":"active","tradable":true},{"symbol":"DEAD","status":"inactive","tradable":false}]
    """.trimIndent()
    val resAlpaca = SymbolCatalogService.parseAlpacaAssetsCatalogJson(alpacaAssets)
    assertEquals(1, resAlpaca.size)
    assertEquals(AssetClass.STOCK, resAlpaca[0].assetClass)
    assertEquals("NVDA", resAlpaca[0].symbol)
  }
}
