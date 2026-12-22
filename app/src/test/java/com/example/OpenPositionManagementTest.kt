package com.example

import com.example.data.network.OpenPositionService
import com.example.model.ExchangeId
import com.example.model.OpenTradePosition
import com.example.model.PROVIDER_SIMPLEFX
import com.example.model.computeEstimatedBreakEvenPrice
import com.example.model.estimateLiveRoePct
import com.example.model.estimatePnlAtPrice
import com.example.model.formatPriceForTick
import com.example.model.isPositionManagementSupported
import com.example.model.isSymbolMatchingPosition
import com.example.model.roundCloseSize
import com.example.model.roundToTick
import com.example.model.validateBreakEvenSlMove
import com.example.model.validateCloseSize
import com.example.model.validateStopLossPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenPositionManagementTest {

    @Test
    fun supportedProviders_strictlyBitgetAndSimpleFxOnly() {
        assertTrue(isPositionManagementSupported(ExchangeId.BITGET_FUTURES.id))
        assertTrue(isPositionManagementSupported(PROVIDER_SIMPLEFX))
        assertFalse(isPositionManagementSupported(ExchangeId.BINANCE_SPOT.id))
        assertFalse(isPositionManagementSupported(ExchangeId.BYBIT_LINEAR.id))
        assertFalse(isPositionManagementSupported(ExchangeId.BITUNIX_FUTURES.id))
        assertFalse(isPositionManagementSupported(ExchangeId.OKX_SWAP.id))
        assertFalse(isPositionManagementSupported("OANDA_V20"))
    }

    @Test
    fun symbolMatching_handlesCommonFormats() {
        assertTrue(isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, "BTC/USDT", "BTCUSDT"))
        assertTrue(isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, "ETHUSDT-PERP", "ETHUSDT"))
        assertTrue(isSymbolMatchingPosition(PROVIDER_SIMPLEFX, "EURUSD", "EURUSD.r"))
        assertTrue(isSymbolMatchingPosition(PROVIDER_SIMPLEFX, "EURUSD", "EURUSDm"))
        assertFalse(isSymbolMatchingPosition(PROVIDER_SIMPLEFX, "US30", "US300"))
        assertFalse(isSymbolMatchingPosition(PROVIDER_SIMPLEFX, "ES", "ES1"))
        assertFalse(isSymbolMatchingPosition(PROVIDER_SIMPLEFX, "BTCUSD", "BTCUSDT"))
        assertFalse(isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, "BTCUSDT", "ETHUSDT"))
    }

    @Test
    fun breakEvenAndPnlMath_longAndShort() {
        val longBe = computeEstimatedBreakEvenPrice(
            entryPrice = 100.0,
            isLong = true,
            size = 2.0,
            exchangeBreakEven = null,
            defaultRoundTripFeeRate = 0.0012
        )
        assertEquals(100.12, longBe, 1e-6)

        val shortBe = computeEstimatedBreakEvenPrice(
            entryPrice = 100.0,
            isLong = false,
            size = 2.0,
            exchangeBreakEven = null,
            defaultRoundTripFeeRate = 0.0012
        )
        assertEquals(99.88, shortBe, 1e-6)

        val longPos = OpenTradePosition(
            id = "p1",
            providerId = ExchangeId.BITGET_FUTURES.id,
            symbol = "BTCUSDT",
            isLong = true,
            size = 0.5,
            entryPrice = 60_000.0,
            breakEvenPrice = 60_072.0,
            markPrice = 61_000.0,
            unrealizedPnl = 500.0
        )
        assertEquals(500.0, estimatePnlAtPrice(longPos, 61_000.0), 1e-6)
        assertEquals(250.0, estimatePnlAtPrice(longPos, 61_000.0, 0.25), 1e-6)
        assertEquals(-500.0, estimatePnlAtPrice(longPos, 59_000.0), 1e-6)

        val shortPos = longPos.copy(isLong = false, entryPrice = 60_000.0, breakEvenPrice = 59_928.0, markPrice = 59_000.0)
        assertEquals(500.0, estimatePnlAtPrice(shortPos, 59_000.0), 1e-6)
        assertEquals(-500.0, estimatePnlAtPrice(shortPos, 61_000.0), 1e-6)
    }

    @Test
    fun parseBitgetPositionsAndPartialTpSlOrders() {
        val posJson = """
            {
              "code": "00000",
              "data": [
                {
                  "symbol": "BTCUSDT",
                  "holdSide": "long",
                  "total": "1.0",
                  "openPriceAvg": "60000",
                  "markPrice": "62000",
                  "unrealizedPL": "2000",
                  "liquidationPrice": "52000",
                  "breakEvenPrice": "60065",
                  "leverage": "10",
                  "marginSize": "6000",
                  "marginCoin": "USDT",
                  "marginMode": "crossed",
                  "posMode": "hedge_mode"
                },
                {
                  "symbol": "ETHUSDT",
                  "holdSide": "short",
                  "total": "5.0",
                  "openPriceAvg": "3000",
                  "markPrice": "2950",
                  "unrealizedPL": "250"
                }
              ]
            }
        """.trimIndent()
        val planJson = """
            {
              "code": "00000",
              "data": {
                "entrustedList": [
                  {"orderId": "sl1", "symbol": "BTCUSDT", "holdSide": "long", "planType": "pos_loss", "triggerPrice": "58500", "size": "1.0"},
                  {"orderId": "tp1", "symbol": "BTCUSDT", "holdSide": "long", "planType": "profit_plan", "triggerPrice": "64000", "size": "0.5"},
                  {"orderId": "tp2", "symbol": "BTCUSDT", "holdSide": "long", "planType": "profit_plan", "triggerPrice": "66000", "size": "0.5"}
                ]
              }
            }
        """.trimIndent()

        val parsed = OpenPositionService.parseBitgetPositionsJson(posJson, listOf(planJson), "BTC/USDT")
        assertEquals(1, parsed.size)
        val btc = parsed.first()
        assertTrue(btc.isLong)
        assertEquals(1.0, btc.size, 1e-6)
        assertEquals(60_065.0, btc.breakEvenPrice, 1e-6)
        assertEquals(52_000.0, btc.liquidationPrice ?: 0.0, 1e-6)
        assertNotNull(btc.stopLoss)
        assertEquals(58_500.0, btc.stopLoss!!.triggerPrice, 1e-6)
        assertEquals(2, btc.takeProfits.size)
        assertEquals(50.0, btc.takeProfits[0].sizePctOfPosition ?: 0.0, 1e-6)
        assertEquals(64_000.0, btc.takeProfits[0].triggerPrice, 1e-6)
        assertEquals(66_000.0, btc.takeProfits[1].triggerPrice, 1e-6)
    }

    @Test
    fun buildBitgetPartialCloseBody_neverOpens_hedgeAndOneWay() {
        val hedgeLong = OpenTradePosition(
            id = "BG_BTCUSDT_L",
            providerId = ExchangeId.BITGET_FUTURES.id,
            symbol = "BTCUSDT",
            isLong = true,
            size = 1.0,
            entryPrice = 60_000.0,
            breakEvenPrice = 60_072.0,
            markPrice = 61_000.0,
            unrealizedPnl = 1000.0,
            positionMode = "hedge_mode"
        )
        val hedgeBody = OpenPositionService.buildBitgetPartialCloseBody(hedgeLong, 0.25)
        assertEquals("buy", hedgeBody.getString("side"))
        assertEquals("close", hedgeBody.getString("tradeSide"))
        assertEquals("0.25", hedgeBody.getString("size"))
        assertFalse(hedgeBody.has("reduceOnly"))

        val oneWayLong = hedgeLong.copy(positionMode = "one_way_mode")
        val owBody = OpenPositionService.buildBitgetPartialCloseBody(oneWayLong, 0.5)
        assertEquals("sell", owBody.getString("side"))
        assertEquals("YES", owBody.getString("reduceOnly"))
        assertFalse(owBody.has("tradeSide"))
        assertEquals("0.5", owBody.getString("size"))
    }

    @Test
    fun parseSimpleFxActiveOrdersJson_filtersBySymbolAndParsesSlTp() {
        val raw = """
            {
              "data": {
                "marketOrders": [
                  {
                    "id": 998877,
                    "symbol": "EURUSD",
                    "side": "BUY",
                    "volume": 0.1,
                    "openPrice": 1.0800,
                    "closePrice": 1.0850,
                    "stopLoss": 1.0750,
                    "takeProfit": 1.0950,
                    "profit": 50.0,
                    "swaps": -1.5,
                    "commission": -0.5,
                    "openTime": 1700000000
                  },
                  {
                    "id": 112233,
                    "symbol": "GBPUSD",
                    "side": "SELL",
                    "volume": 0.2,
                    "openPrice": 1.2700,
                    "profit": 10.0
                  }
                ]
              }
            }
        """.trimIndent()

        val list = OpenPositionService.parseSimpleFxActiveOrdersJson(raw, 42L, "DEMO", "EURUSD")
        assertEquals(1, list.size)
        val pos = list.first()
        assertEquals("SFX_998877", pos.id)
        assertTrue(pos.isLong)
        assertEquals(42L, pos.accountLogin)
        assertEquals("DEMO", pos.reality)
        assertEquals(1.0750, pos.stopLoss!!.triggerPrice, 1e-6)
        assertEquals(1.0950, pos.takeProfits.first().triggerPrice, 1e-6)
        assertEquals(48.0, pos.unrealizedPnl, 1e-6)
        assertTrue(pos.breakEvenPrice > pos.entryPrice) // negative swap+comm pushes BE up for LONG
    }

    @Test
    fun validators_rejectInvalidSizesAndPrices() {
        assertNotNull(validateStopLossPrice(0.0))
        assertNotNull(validateStopLossPrice(-10.0))
        assertNotNull(validateStopLossPrice(Double.NaN))
        assertNull(validateStopLossPrice(58_000.0))

        assertNotNull(validateCloseSize(0.0, 1.0))
        assertNotNull(validateCloseSize(-0.5, 1.0))
        assertNotNull(validateCloseSize(1.5, 1.0))
        assertNull(validateCloseSize(0.5, 1.0))
        assertNull(validateCloseSize(1.0, 1.0))

        val longInLoss = OpenTradePosition(
            id = "p",
            providerId = ExchangeId.BITGET_FUTURES.id,
            symbol = "BTCUSDT",
            isLong = true,
            size = 1.0,
            entryPrice = 60_000.0,
            breakEvenPrice = 60_072.0,
            markPrice = 59_500.0,
            unrealizedPnl = -500.0
        )
        assertNotNull(validateBreakEvenSlMove(longInLoss))
        assertNull(validateBreakEvenSlMove(longInLoss.copy(markPrice = 61_000.0)))
    }

    @Test
    fun tickAndSizeRounding_eliminatesFloatingPointDust() {
        assertEquals(60123.5, roundToTick(60123.456789, 0.1), 1e-9)
        assertEquals("60123.5", formatPriceForTick(60123.456789, 0.1))
        assertEquals(1.0843, roundToTick(1.084273, 0.0001), 1e-9)
        assertEquals("1.0843", formatPriceForTick(1.084273, 0.0001))
        assertEquals(0.333333, roundCloseSize(1.0 / 3.0, 6), 1e-9)
        assertEquals(0.1234, roundCloseSize(0.123499, 4), 1e-9)
    }

    @Test
    fun parseBitget_deduplicatesMultiPlanTypeAndInfersHedgeMode() {
        val posJson = """
            {
              "code": "00000",
              "data": [
                {"symbol": "BTCUSDT", "holdSide": "long", "total": "1.0", "openPriceAvg": "60000", "markPrice": "61000"},
                {"symbol": "BTCUSDT", "holdSide": "short", "total": "0.5", "openPriceAvg": "62000", "markPrice": "61000"}
              ]
            }
        """.trimIndent()
        val planA = """{"code":"00000","data":{"entrustedList":[{"orderId":"sl1","symbol":"BTCUSDT","holdSide":"long","planType":"pos_loss","triggerPrice":"58000","size":"1.0"}]}}"""
        val planB = """{"code":"00000","data":{"entrustedList":[{"orderId":"tp1","symbol":"BTCUSDT","holdSide":"long","planType":"profit_plan","triggerPrice":"63000","size":"0.5"},{"orderId":"sl1","symbol":"BTCUSDT","holdSide":"long","planType":"pos_loss","triggerPrice":"58000","size":"1.0"}]}}"""

        val list = OpenPositionService.parseBitgetPositionsJson(posJson, listOf(planA, planB), "BTCUSDT")
        assertEquals(2, list.size)
        val longPos = list.first { it.isLong }
        assertEquals("hedge_mode", longPos.positionMode)
        assertEquals("sl1", longPos.stopLoss?.orderId)
        assertEquals(1, longPos.takeProfits.size)
        assertEquals("tp1", longPos.takeProfits.first().orderId)

        val hedgeFull = OpenPositionService.buildBitgetFullCloseBody(longPos)
        assertEquals("long", hedgeFull.getString("holdSide"))
        val oneWayFull = OpenPositionService.buildBitgetFullCloseBody(longPos.copy(positionMode = "one_way_mode"))
        assertFalse(oneWayFull.has("holdSide"))
    }

    @Test
    fun parseSimpleFx_usesLiveMarkPriceToInferForexContractMultiplier() {
        val raw = """
            {
              "data": {
                "marketOrders": [
                  {
                    "id": 555,
                    "symbol": "EURUSD",
                    "side": "BUY",
                    "volume": 0.1,
                    "openPrice": 1.0800,
                    "profit": 50.0,
                    "swaps": 0.0,
                    "commission": 0.0
                  }
                ]
              }
            }
        """.trimIndent()
        val list = OpenPositionService.parseSimpleFxActiveOrdersJson(raw, 10L, "DEMO", "EURUSD", liveMarkPrice = 1.0850)
        assertEquals(1, list.size)
        val pos = list.first()
        // 0.1 lot * 0.0050 move * 100_000 = 50.0
        assertEquals(100_000.0, pos.contractUnitValue, 1.0)
        assertEquals(100.0, estimatePnlAtPrice(pos, 1.0900), 1.0)
    }

    @Test
    fun estimateLiveRoePct_staysSyncedWithLivePnl() {
        val withMargin = OpenTradePosition(
            id = "m1",
            providerId = ExchangeId.BITGET_FUTURES.id,
            symbol = "BTCUSDT",
            isLong = true,
            size = 1.0,
            entryPrice = 60_000.0,
            breakEvenPrice = 60_060.0,
            markPrice = 59_000.0,
            unrealizedPnl = -1_000.0,
            roePct = 15.0, // stale positive ROE from previous poll
            marginSize = 6_000.0,
            leverage = 10.0
        )
        val roeMargin = estimateLiveRoePct(withMargin, -600.0)!!
        assertEquals(-10.0, roeMargin, 1e-6)

        val levOnly = withMargin.copy(marginSize = null, leverage = 20.0)
        // notional = 60_000, margin = 3_000 -> +300 / 3_000 = +10%
        val roeLev = estimateLiveRoePct(levOnly, 300.0)!!
        assertEquals(10.0, roeLev, 1e-6)
    }

    @Test
    fun validateBreakEvenSlMove_prefersLiveMarkPriceOverStaleMark() {
        val longStaleLoss = OpenTradePosition(
            id = "be1",
            providerId = ExchangeId.BITGET_FUTURES.id,
            symbol = "BTCUSDT",
            isLong = true,
            size = 1.0,
            entryPrice = 60_000.0,
            breakEvenPrice = 60_060.0,
            markPrice = 59_500.0, // stale below BE
            unrealizedPnl = -500.0
        )
        assertNotNull(validateBreakEvenSlMove(longStaleLoss))
        assertNull(validateBreakEvenSlMove(longStaleLoss, liveMarkPrice = 60_500.0))

        val shortStaleWin = longStaleLoss.copy(
            isLong = false,
            breakEvenPrice = 59_940.0,
            markPrice = 59_000.0 // stale below BE (in profit)
        )
        assertNull(validateBreakEvenSlMove(shortStaleWin))
        assertNotNull(validateBreakEvenSlMove(shortStaleWin, liveMarkPrice = 60_100.0))
    }

    @Test
    fun parseBitget_preservesTriggerTypeAndMarginSize() {
        val posJson = """
            {
              "code": "00000",
              "data": [
                {
                  "symbol": "BTCUSDT",
                  "holdSide": "long",
                  "total": "1.0",
                  "openPriceAvg": "60000",
                  "markPrice": "61500",
                  "unrealizedPL": "1500",
                  "marginSize": "3000",
                  "leverage": "20"
                }
              ]
            }
        """.trimIndent()
        val planJson = """
            {
              "code": "00000",
              "data": {
                "entrustedList": [
                  {"orderId": "sl_fp", "symbol": "BTCUSDT", "holdSide": "long", "planType": "pos_loss", "triggerType": "fill_price", "triggerPrice": "59000", "size": "1.0"},
                  {"orderId": "tp_fp", "symbol": "BTCUSDT", "holdSide": "long", "planType": "pos_profit", "triggerType": "fill_price", "triggerPrice": "65000", "size": "1.0"}
                ]
              }
            }
        """.trimIndent()
        val list = OpenPositionService.parseBitgetPositionsJson(posJson, listOf(planJson), "BTCUSDT")
        assertEquals(1, list.size)
        val pos = list.first()
        assertEquals(3000.0, pos.marginSize ?: 0.0, 1e-6)
        assertEquals("fill_price", pos.stopLoss?.triggerType)
        assertEquals("fill_price", pos.takeProfits.first().triggerType)
    }

    @Test
    fun selectSimpleFxAccounts_returnsAllMatchingAccountsAcrossSixAccounts() {
        val accountsJson = """
            {
              "data": [
                {"login": 101, "reality": "DEMO", "currency": "USD"},
                {"login": 102, "reality": "DEMO", "currency": "BTC"},
                {"login": 103, "reality": "DEMO", "currency": "USDT"},
                {"login": 201, "reality": "LIVE", "currency": "USD"},
                {"login": 202, "reality": "REAL", "currency": "EUR"},
                {"login": 203, "reality": "LIVE", "currency": "USDT"}
              ]
            }
        """.trimIndent()

        val demoAccounts = OpenPositionService.selectSimpleFxAccounts(accountsJson, isDemo = true)
        assertEquals(listOf(101L, 102L, 103L), demoAccounts.map { it.login })
        assertEquals("USDT", demoAccounts.last().currency)

        val liveAccounts = OpenPositionService.selectSimpleFxAccounts(accountsJson, isDemo = false)
        assertEquals(listOf(201L, 202L, 203L), liveAccounts.map { it.login })
        assertEquals("EUR", liveAccounts[1].currency)
    }

    @Test
    fun parseSimpleFx_supportsFieldAliasesAndAccountCurrency() {
        val raw = """
            {
              "data": {
                "marketOrders": [
                  {
                    "id": 777,
                    "symbol": "XAUUSD",
                    "side": "SELL",
                    "quantity": 0.5,
                    "openPrice": 2650.0,
                    "currentPrice": 2640.0,
                    "profit": 500.0,
                    "swap": -2.0,
                    "commission": -1.0
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = OpenPositionService.parseSimpleFxActiveOrdersJson(
            rawJson = raw,
            accountLogin = 202L,
            reality = "LIVE",
            chartSymbol = "XAUUSD",
            quoteCurrency = "EUR"
        )
        assertEquals(1, parsed.size)
        val pos = parsed.first()
        assertEquals(202L, pos.accountLogin)
        assertEquals("LIVE", pos.reality)
        assertEquals("EUR", pos.quoteCurrency)
        assertEquals(0.5, pos.size, 1e-6)
        assertEquals(2640.0, pos.markPrice, 1e-6)
        assertEquals(497.0, pos.unrealizedPnl, 1e-6)
    }
}
