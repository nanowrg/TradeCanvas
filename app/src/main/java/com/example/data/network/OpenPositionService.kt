package com.example.data.network

import com.example.model.ExchangeId
import com.example.model.OpenTradePosition
import com.example.model.OpenTradeSlOrder
import com.example.model.OpenTradeTpOrder
import com.example.model.PROVIDER_SIMPLEFX
import com.example.model.TradeActionResult
import com.example.model.computeEstimatedBreakEvenPrice
import com.example.model.estimatePnlAtPrice
import com.example.model.formatPriceForTick
import com.example.model.formatTradePricePlain
import com.example.model.inferContractUnitValue
import com.example.model.isSymbolMatchingPosition
import com.example.model.roundCloseSize
import com.example.model.roundToTick
import com.example.model.validateCloseSize
import com.example.model.validateStopLossPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Manages OPEN positions ONLY for Bitget Futures (v2) and SimpleFX (v3).
 *
 * Security & safety invariants:
 * - Strictly NO order-opening endpoints exist in this service.
 * - Never logs API keys, secrets, passphrases, Bearer tokens, or auth headers.
 * - SimpleFX Bearer token is cached strictly in memory keyed by a SHA-256 credential digest.
 * - Validates all user-supplied prices and sizes before issuing exchange requests.
 */
object OpenPositionService {

    private const val BITGET_BASE = "https://api.bitget.com"
    private const val BITGET_PRODUCT_TYPE = "USDT-FUTURES"
    private const val SIMPLEFX_BASE = "https://rest.simplefx.com"
    private const val SIMPLEFX_TOKEN_TTL_MS = 10 * 60 * 1000L
    private const val BITGET_ROUND_TRIP_TAKER_FEE = 0.0012 // 0.06% x 2

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val sfxLock = Any()
    private val unsupportedBitgetPlanTypes = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var sfxToken: String? = null

    @Volatile
    private var sfxTokenDigest: String = ""

    @Volatile
    private var sfxTokenAtMs: Long = 0L

    internal data class SimpleFxAccountRef(
        val login: Long,
        val reality: String,
        val currency: String = "USD"
    )

    @Volatile
    private var sfxAccountsCache: Pair<String, List<SimpleFxAccountRef>>? = null // digest -> all matching accounts

    suspend fun fetchOpenPositions(
        providerId: String,
        chartSymbol: String,
        creds: Map<String, String>,
        isDemo: Boolean,
        liveMarkPrice: Double? = null
    ): Result<List<OpenTradePosition>> = withContext(Dispatchers.IO) {
        runCatching {
            when {
                providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true) -> {
                    fetchBitgetPositions(chartSymbol, creds, isDemo)
                }
                providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true) -> {
                    fetchSimpleFxPositions(chartSymbol, creds, isDemo, liveMarkPrice)
                }
                else -> emptyList()
            }
        }
    }

    /**
     * Closes an open position partially or completely. Never opens a new position.
     */
    suspend fun closePosition(
        pos: OpenTradePosition,
        closeSize: Double,
        isFullClose: Boolean,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult = withContext(Dispatchers.IO) {
        val effectiveSize = if (isFullClose) pos.size else roundCloseSize(closeSize).coerceAtMost(pos.size)
        validateCloseSize(effectiveSize, pos.size)?.let { return@withContext TradeActionResult.Error(it) }

        try {
            when {
                pos.providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true) -> {
                    closeBitgetPosition(pos, effectiveSize, isFullClose, creds, isDemo)
                }
                pos.providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true) -> {
                    closeSimpleFxPosition(pos, effectiveSize, isFullClose, creds, isDemo)
                }
                else -> TradeActionResult.Error("Este proveedor no admite gestión de posiciones.")
            }
        } catch (e: Exception) {
            TradeActionResult.Error(friendlyNetworkError(e))
        }
    }

    suspend fun updateStopLoss(
        pos: OpenTradePosition,
        newSlPrice: Double,
        creds: Map<String, String>,
        isDemo: Boolean,
        minTick: Double = 0.0
    ): TradeActionResult = withContext(Dispatchers.IO) {
        val roundedPrice = roundToTick(newSlPrice, minTick)
        validateStopLossPrice(roundedPrice)?.let { return@withContext TradeActionResult.Error(it) }
        try {
            when {
                pos.providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true) -> {
                    updateBitgetStopLoss(pos, roundedPrice, minTick, creds, isDemo)
                }
                pos.providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true) -> {
                    val existingTp = pos.takeProfits.firstOrNull()?.triggerPrice?.let { roundToTick(it, minTick) }
                    updateSimpleFxSlTp(
                        pos = pos,
                        newStopLoss = roundedPrice,
                        newTakeProfit = existingTp,
                        minTick = minTick,
                        creds = creds,
                        isDemo = isDemo
                    )
                }
                else -> TradeActionResult.Error("Este proveedor no admite modificar Stop Loss.")
            }
        } catch (e: Exception) {
            TradeActionResult.Error(friendlyNetworkError(e))
        }
    }

    suspend fun updateTakeProfit(
        pos: OpenTradePosition,
        tpOrderId: String,
        newTpPrice: Double,
        creds: Map<String, String>,
        isDemo: Boolean,
        minTick: Double = 0.0
    ): TradeActionResult = withContext(Dispatchers.IO) {
        val roundedPrice = roundToTick(newTpPrice, minTick)
        if (!roundedPrice.isFinite() || roundedPrice <= 0.0) {
            return@withContext TradeActionResult.Error("El precio de Take Profit debe ser mayor que 0.")
        }
        try {
            when {
                pos.providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true) -> {
                    updateBitgetTakeProfit(pos, tpOrderId, roundedPrice, minTick, creds, isDemo)
                }
                pos.providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true) -> {
                    val existingSl = pos.stopLoss?.triggerPrice?.let { roundToTick(it, minTick) }
                    updateSimpleFxSlTp(
                        pos = pos,
                        newStopLoss = existingSl,
                        newTakeProfit = roundedPrice,
                        minTick = minTick,
                        creds = creds,
                        isDemo = isDemo
                    )
                }
                else -> TradeActionResult.Error("Este proveedor no admite modificar Take Profit.")
            }
        } catch (e: Exception) {
            TradeActionResult.Error(friendlyNetworkError(e))
        }
    }

    // -------------------------------------------------------------------------
    // Bitget Futures v2
    // -------------------------------------------------------------------------

    private fun bitgetCredentials(creds: Map<String, String>): Triple<String, String, String>? {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        val pass = creds["passphrase"].orEmpty().trim()
        if (key.isEmpty() || secret.isEmpty() || pass.isEmpty()) return null
        return Triple(key, secret, pass)
    }

    private fun executeBitgetSigned(
        method: String,
        pathWithQuery: String,
        bodyJson: String,
        creds: Map<String, String>,
        isDemo: Boolean
    ): Pair<Int, String> {
        val (apiKey, apiSecret, passphrase) = bitgetCredentials(creds)
            ?: throw IllegalStateException("Faltan credenciales de Bitget.")
        val ts = System.currentTimeMillis().toString()
        val signPayload = ts + method.uppercase() + pathWithQuery + bodyJson
        val sign = CryptoSigner.hmacSha256Base64(apiSecret, signPayload)

        val builder = Request.Builder()
            .url(BITGET_BASE + pathWithQuery)
            .header("ACCESS-KEY", apiKey)
            .header("ACCESS-SIGN", sign)
            .header("ACCESS-TIMESTAMP", ts)
            .header("ACCESS-PASSPHRASE", passphrase)
            .header("Content-Type", "application/json")
            .header("locale", "en-US")

        if (isDemo) {
            builder.header("paptrading", "1")
        }

        if (method.equals("POST", ignoreCase = true)) {
            builder.post(bodyJson.toRequestBody(JSON_MEDIA))
        } else {
            builder.get()
        }

        return NetworkClient.httpClient.newCall(builder.build()).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty()
        }
    }

    private suspend fun fetchBitgetPositions(
        chartSymbol: String,
        creds: Map<String, String>,
        isDemo: Boolean
    ): List<OpenTradePosition> {
        if (bitgetCredentials(creds) == null) return emptyList()

        val posPath = "/api/v2/mix/position/all-position?productType=$BITGET_PRODUCT_TYPE&marginCoin=USDT"
        val (posCode, posRaw) = executeBitgetSigned("GET", posPath, "", creds, isDemo)
        if (posCode !in 200..299) {
            throw IllegalStateException(extractBitgetError(posCode, posRaw))
        }

        val matchingSymbol = findFirstBitgetMatchingSymbol(posRaw, chartSymbol) ?: return emptyList()
        val encodedSym = URLEncoder.encode(matchingSymbol, "UTF-8")

        // Fetch position-level and partial TP/SL pending plan orders in parallel (~1 RTT instead of 5 sequential)
        val activePlanTypes = listOf("profit_loss", "pos_profit", "pos_loss", "profit_plan", "loss_plan")
            .filterNot { unsupportedBitgetPlanTypes.contains(it) }
        val planPayloads = coroutineScope {
            activePlanTypes.map { planType ->
                async(Dispatchers.IO) {
                    val planPath = "/api/v2/mix/order/orders-plan-pending?productType=$BITGET_PRODUCT_TYPE&planType=$planType&symbol=$encodedSym"
                    val res = runCatching { executeBitgetSigned("GET", planPath, "", creds, isDemo) }.getOrNull()
                        ?: return@async null
                    val (pCode, pRaw) = res
                    if (pCode in 200..299 && pRaw.isNotBlank()) {
                        if (pRaw.contains("\"400172\"")) {
                            unsupportedBitgetPlanTypes.add(planType)
                            return@async null
                        }
                        pRaw
                    } else {
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }

        val parsed = parseBitgetPositionsJson(posRaw, planPayloads, chartSymbol)
        // If any returned row omitted posMode, resolve account-level posMode once from Bitget
        if (parsed.any { it.positionMode.isBlank() }) {
            val accountPosMode = fetchBitgetAccountPosMode(matchingSymbol, creds, isDemo)
            if (accountPosMode != null) {
                return parsed.map { if (it.positionMode.isBlank()) it.copy(positionMode = accountPosMode) else it }
            }
            return parsed.map { if (it.positionMode.isBlank()) it.copy(positionMode = "one_way_mode") else it }
        }
        return parsed
    }

    private fun fetchBitgetAccountPosMode(
        symbol: String,
        creds: Map<String, String>,
        isDemo: Boolean
    ): String? = runCatching {
        val encoded = URLEncoder.encode(symbol, "UTF-8")
        val path = "/api/v2/mix/account/account?productType=$BITGET_PRODUCT_TYPE&marginCoin=USDT&symbol=$encoded"
        val (code, raw) = executeBitgetSigned("GET", path, "", creds, isDemo)
        if (code !in 200..299 || !isBitgetOk(raw)) return@runCatching null
        JSONObject(raw).optJSONObject("data")?.optString("posMode")?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun findFirstBitgetMatchingSymbol(posRaw: String, chartSymbol: String): String? = runCatching {
        val arr = JSONObject(posRaw).optJSONArray("data") ?: return@runCatching null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val total = obj.optString("total").toDoubleOrNull() ?: 0.0
            if (total <= 0.0) continue
            val sym = obj.optString("symbol")
            if (isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, chartSymbol, sym)) {
                return@runCatching sym
            }
        }
        null
    }.getOrNull()

    private fun closeBitgetPosition(
        pos: OpenTradePosition,
        closeSize: Double,
        isFullClose: Boolean,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult {
        return if (isFullClose) {
            val body = buildBitgetFullCloseBody(pos).toString()
            val (code, raw) = executeBitgetSigned("POST", "/api/v2/mix/order/close-positions", body, creds, isDemo)
            if (code in 200..299 && isBitgetOk(raw)) {
                TradeActionResult.Success("Posición ${pos.symbol} cerrada correctamente.")
            } else {
                TradeActionResult.Error(extractBitgetError(code, raw))
            }
        } else {
            val body = buildBitgetPartialCloseBody(pos, closeSize).toString()
            val (code, raw) = executeBitgetSigned("POST", "/api/v2/mix/order/place-order", body, creds, isDemo)
            if (code in 200..299 && isBitgetOk(raw)) {
                TradeActionResult.Success("Cierre parcial ejecutado en ${pos.symbol}.")
            } else {
                TradeActionResult.Error(extractBitgetError(code, raw))
            }
        }
    }

    private fun updateBitgetStopLoss(
        pos: OpenTradePosition,
        newSlPrice: Double,
        minTick: Double,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult {
        val priceStr = formatPriceForTick(newSlPrice, minTick)
        val existingSl = pos.stopLoss
        val path: String
        val body: String

        if (!existingSl?.orderId.isNullOrBlank()) {
            val triggerType = existingSl.triggerType.ifBlank { "mark_price" }
            val sizeParam = if (existingSl.isFullPosition || existingSl.size <= 0.0) {
                "0"
            } else {
                formatTradePricePlain(roundCloseSize(existingSl.size))
            }
            path = "/api/v2/mix/order/modify-tpsl-order"
            body = JSONObject()
                .put("symbol", pos.symbol)
                .put("productType", BITGET_PRODUCT_TYPE)
                .put("marginCoin", pos.marginCoin.ifBlank { "USDT" })
                .put("orderId", existingSl.orderId)
                .put("planType", existingSl.planType.ifBlank { "pos_loss" })
                .put("triggerPrice", priceStr)
                .put("triggerType", triggerType)
                .put("size", sizeParam)
                .toString()
        } else {
            path = "/api/v2/mix/order/place-tpsl-order"
            body = JSONObject()
                .put("symbol", pos.symbol)
                .put("productType", BITGET_PRODUCT_TYPE)
                .put("marginCoin", pos.marginCoin.ifBlank { "USDT" })
                .put("planType", "pos_loss")
                .put("triggerPrice", priceStr)
                .put("triggerType", "mark_price")
                .put("holdSide", if (pos.isLong) "long" else "short")
                .toString()
        }

        val (code, raw) = executeBitgetSigned("POST", path, body, creds, isDemo)
        return if (code in 200..299 && isBitgetOk(raw)) {
            TradeActionResult.Success("Stop Loss actualizado a $priceStr.")
        } else {
            TradeActionResult.Error(extractBitgetError(code, raw))
        }
    }

    private fun updateBitgetTakeProfit(
        pos: OpenTradePosition,
        tpOrderId: String,
        newTpPrice: Double,
        minTick: Double,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult {
        val existingTp = pos.takeProfits.firstOrNull { it.orderId == tpOrderId }
            ?: return TradeActionResult.Error("No se encontró la orden de Take Profit.")
        val priceStr = formatPriceForTick(newTpPrice, minTick)
        val path: String
        val body: String

        if (existingTp.orderId.isNotBlank()) {
            val triggerType = existingTp.triggerType.ifBlank { "mark_price" }
            val sizeParam = if (existingTp.isFullPosition || existingTp.size <= 0.0) {
                "0"
            } else {
                formatTradePricePlain(roundCloseSize(existingTp.size))
            }
            path = "/api/v2/mix/order/modify-tpsl-order"
            body = JSONObject()
                .put("symbol", pos.symbol)
                .put("productType", BITGET_PRODUCT_TYPE)
                .put("marginCoin", pos.marginCoin.ifBlank { "USDT" })
                .put("orderId", existingTp.orderId)
                .put("planType", existingTp.planType.ifBlank { "pos_profit" })
                .put("triggerPrice", priceStr)
                .put("triggerType", triggerType)
                .put("size", sizeParam)
                .toString()
        } else {
            // Preset TP fallback without an entrusted orderId -> place position-level TP order
            path = "/api/v2/mix/order/place-tpsl-order"
            body = JSONObject()
                .put("symbol", pos.symbol)
                .put("productType", BITGET_PRODUCT_TYPE)
                .put("marginCoin", pos.marginCoin.ifBlank { "USDT" })
                .put("planType", "pos_profit")
                .put("triggerPrice", priceStr)
                .put("triggerType", "mark_price")
                .put("holdSide", if (pos.isLong) "long" else "short")
                .toString()
        }

        val (code, raw) = executeBitgetSigned("POST", path, body, creds, isDemo)
        return if (code in 200..299 && isBitgetOk(raw)) {
            TradeActionResult.Success("Take Profit actualizado a $priceStr.")
        } else {
            TradeActionResult.Error(extractBitgetError(code, raw))
        }
    }

    private fun isBitgetOk(raw: String): Boolean = runCatching {
        val obj = JSONObject(raw)
        obj.optString("code") == "00000"
    }.getOrDefault(false)

    private fun extractBitgetError(httpCode: Int, raw: String): String {
        val parsed = runCatching {
            val obj = JSONObject(raw)
            val msg = obj.optString("msg").ifBlank { obj.optString("message") }
            val code = obj.optString("code")
            if (msg.isNotBlank()) "Bitget ($code): $msg" else null
        }.getOrNull()
        return parsed ?: ApiErrorClassifier.fromHttp("Bitget", httpCode, raw).message
    }

    internal fun buildBitgetFullCloseBody(pos: OpenTradePosition): JSONObject {
        val isHedge = pos.positionMode.equals("hedge_mode", ignoreCase = true) ||
            pos.positionMode.equals("double_hold", ignoreCase = true)
        val json = JSONObject()
            .put("symbol", pos.symbol)
            .put("productType", BITGET_PRODUCT_TYPE)
        if (isHedge) {
            json.put("holdSide", if (pos.isLong) "long" else "short")
        }
        return json
    }

    /**
     * Pure builder for Bitget v2 market reduce-only / close partial orders.
     * NEVER emits `tradeSide: "open"` or omits `reduceOnly` in one-way mode.
     */
    internal fun buildBitgetPartialCloseBody(
        pos: OpenTradePosition,
        closeSize: Double
    ): JSONObject {
        val isHedge = pos.positionMode.equals("hedge_mode", ignoreCase = true) ||
            pos.positionMode.equals("double_hold", ignoreCase = true)
        val sizeStr = BigDecimal.valueOf(closeSize)
            .setScale(8, RoundingMode.DOWN)
            .stripTrailingZeros()
            .toPlainString()

        val json = JSONObject()
            .put("symbol", pos.symbol)
            .put("productType", BITGET_PRODUCT_TYPE)
            .put("marginMode", pos.marginMode.ifBlank { "crossed" })
            .put("marginCoin", pos.marginCoin.ifBlank { "USDT" })
            .put("size", sizeStr)
            .put("orderType", "market")

        if (isHedge) {
            // Bitget v2 Hedge Mode: close long -> side="buy", tradeSide="close"; close short -> side="sell", tradeSide="close"
            json.put("side", if (pos.isLong) "buy" else "sell")
            json.put("tradeSide", "close")
        } else {
            // Bitget v2 One-Way Mode: opposite side + reduceOnly="YES", omit tradeSide
            json.put("side", if (pos.isLong) "sell" else "buy")
            json.put("reduceOnly", "YES")
        }
        return json
    }

    /**
     * Pure parser for Bitget v2 open positions + pending TP/SL plan orders.
     */
    internal fun parseBitgetPositionsJson(
        positionsRaw: String,
        planRaws: List<String>,
        chartSymbol: String
    ): List<OpenTradePosition> {
        val root = runCatching { JSONObject(positionsRaw) }.getOrNull() ?: return emptyList()
        if (root.optString("code").isNotEmpty() && root.optString("code") != "00000") {
            throw IllegalStateException(extractBitgetError(200, positionsRaw))
        }
        val dataArr = root.optJSONArray("data") ?: return emptyList()

        // Deduplicate pending TP/SL plan orders by orderId
        val planById = LinkedHashMap<String, JSONObject>()
        for (raw in planRaws) {
            val pRoot = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            val entrusted = pRoot.optJSONObject("data")?.optJSONArray("entrustedList")
                ?: pRoot.optJSONArray("data")
                ?: continue
            for (j in 0 until entrusted.length()) {
                val pObj = entrusted.optJSONObject(j) ?: continue
                val oid = pObj.optString("orderId")
                if (oid.isNotBlank()) {
                    planById[oid] = pObj
                }
            }
        }

        val results = mutableListOf<OpenTradePosition>()
        for (i in 0 until dataArr.length()) {
            val obj = dataArr.optJSONObject(i) ?: continue
            val size = obj.optString("total").toDoubleOrNull() ?: continue
            if (size <= 0.0 || !size.isFinite()) continue
            val sym = obj.optString("symbol")
            if (!isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, chartSymbol, sym)) continue

            val holdSide = obj.optString("holdSide").lowercase()
            val isLong = holdSide != "short"
            val entry = obj.optString("openPriceAvg").toDoubleOrNull()
                ?: obj.optString("averageOpenPrice").toDoubleOrNull()
                ?: continue
            if (entry <= 0.0 || !entry.isFinite()) continue
            val mark = obj.optString("markPrice").toDoubleOrNull()?.takeIf { it > 0.0 } ?: entry
            val unrealized = obj.optString("unrealizedPL").toDoubleOrNull()
                ?: obj.optString("unrealizedPnl").toDoubleOrNull()
                ?: ((if (isLong) mark - entry else entry - mark) * size)
            val liq = obj.optString("liquidationPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
            val leverage = obj.optString("leverage").toDoubleOrNull()?.takeIf { it > 0.0 }
            val marginSize = obj.optString("marginSize").toDoubleOrNull()?.takeIf { it > 0.0 }
            val roePct = if (marginSize != null && marginSize > 0.0) (unrealized / marginSize) * 100.0 else null
            val rawBe = obj.optString("breakEvenPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
            val be = computeEstimatedBreakEvenPrice(
                entryPrice = entry,
                isLong = isLong,
                size = size,
                exchangeBreakEven = rawBe,
                defaultRoundTripFeeRate = BITGET_ROUND_TRIP_TAKER_FEE
            )
            val marginCoin = obj.optString("marginCoin").ifBlank { "USDT" }
            val marginMode = obj.optString("marginMode").ifBlank { "crossed" }
            // Keep blank when omitted so fetchBitgetPositions can infer from dual sides or account API
            val rawPosMode = obj.optString("posMode").trim()
            val hasBothSidesForSym = run {
                var sawLong = false
                var sawShort = false
                for (k in 0 until dataArr.length()) {
                    val other = dataArr.optJSONObject(k) ?: continue
                    val oTot = other.optString("total").toDoubleOrNull() ?: 0.0
                    if (oTot <= 0.0) continue
                    if (!isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, sym, other.optString("symbol"))) continue
                    if (other.optString("holdSide").equals("short", ignoreCase = true)) sawShort = true else sawLong = true
                }
                sawLong && sawShort
            }
            val posMode = when {
                rawPosMode.isNotBlank() -> rawPosMode
                hasBothSidesForSym -> "hedge_mode"
                else -> ""
            }

            // Attach matching SL/TP plan orders
            var slOrder: OpenTradeSlOrder? = null
            val tpOrders = mutableListOf<OpenTradeTpOrder>()

            for (pObj in planById.values) {
                val pSym = pObj.optString("symbol")
                if (!isSymbolMatchingPosition(ExchangeId.BITGET_FUTURES.id, sym, pSym)) continue
                val pHold = pObj.optString("holdSide").lowercase()
                if (pHold.isNotEmpty() && pHold != (if (isLong) "long" else "short")) continue

                val triggerPrice = pObj.optString("triggerPrice").toDoubleOrNull() ?: continue
                if (triggerPrice <= 0.0 || !triggerPrice.isFinite()) continue
                val planType = pObj.optString("planType").lowercase()
                val triggerType = pObj.optString("triggerType").ifBlank { "mark_price" }
                val orderId = pObj.optString("orderId")
                val rawPlanSize = pObj.optString("size").toDoubleOrNull() ?: 0.0
                val isFull = planType == "pos_loss" || planType == "pos_profit" ||
                    rawPlanSize <= 0.0 || abs(rawPlanSize - size) <= size * 0.001
                val effectiveSize = if (isFull) size else rawPlanSize.coerceAtMost(size)
                val estPnl = ((if (isLong) triggerPrice - entry else entry - triggerPrice) * effectiveSize)

                when {
                    planType.contains("loss") -> {
                        if (slOrder == null || isFull) {
                            slOrder = OpenTradeSlOrder(
                                orderId = orderId.ifBlank { null },
                                triggerPrice = triggerPrice,
                                size = effectiveSize,
                                isFullPosition = isFull,
                                planType = planType.ifBlank { "pos_loss" },
                                triggerType = triggerType,
                                estimatedPnl = estPnl
                            )
                        }
                    }
                    planType.contains("profit") -> {
                        val pct = if (isFull) 100.0 else ((effectiveSize / size) * 100.0).coerceIn(0.0, 100.0)
                        tpOrders.add(
                            OpenTradeTpOrder(
                                orderId = orderId,
                                triggerPrice = triggerPrice,
                                size = effectiveSize,
                                isFullPosition = isFull,
                                planType = planType.ifBlank { "pos_profit" },
                                triggerType = triggerType,
                                sizePctOfPosition = pct,
                                estimatedPnl = estPnl
                            )
                        )
                    }
                }
            }

            // Fallback to preset SL/TP fields on the position object if plan query had none
            if (slOrder == null) {
                val presetSl = obj.optString("stopLoss").toDoubleOrNull()?.takeIf { it > 0.0 }
                if (presetSl != null) {
                    slOrder = OpenTradeSlOrder(
                        orderId = null,
                        triggerPrice = presetSl,
                        size = size,
                        isFullPosition = true,
                        planType = "pos_loss",
                        estimatedPnl = ((if (isLong) presetSl - entry else entry - presetSl) * size)
                    )
                }
            }
            if (tpOrders.isEmpty()) {
                val presetTp = obj.optString("takeProfit").toDoubleOrNull()?.takeIf { it > 0.0 }
                if (presetTp != null) {
                    tpOrders.add(
                        OpenTradeTpOrder(
                            orderId = "",
                            triggerPrice = presetTp,
                            size = size,
                            isFullPosition = true,
                            planType = "pos_profit",
                            sizePctOfPosition = 100.0,
                            estimatedPnl = ((if (isLong) presetTp - entry else entry - presetTp) * size)
                        )
                    )
                }
            }

            val sortedTps = if (isLong) {
                tpOrders.sortedBy { it.triggerPrice }
            } else {
                tpOrders.sortedByDescending { it.triggerPrice }
            }

            val openedAt = obj.optString("cTime").toLongOrNull() ?: obj.optString("uTime").toLongOrNull()

            results.add(
                OpenTradePosition(
                    id = "BG_${sym}_${if (isLong) "L" else "S"}",
                    providerId = ExchangeId.BITGET_FUTURES.id,
                    symbol = sym,
                    isLong = isLong,
                    size = size,
                    entryPrice = entry,
                    breakEvenPrice = be,
                    markPrice = mark,
                    unrealizedPnl = unrealized,
                    roePct = roePct,
                    marginSize = marginSize,
                    leverage = leverage,
                    liquidationPrice = liq,
                    stopLoss = slOrder,
                    takeProfits = sortedTps,
                    marginCoin = marginCoin,
                    marginMode = marginMode,
                    positionMode = posMode,
                    openedAtMs = openedAt,
                    quoteCurrency = marginCoin,
                    contractUnitValue = 1.0
                )
            )
        }
        return results
    }

    // -------------------------------------------------------------------------
    // SimpleFX REST API v3
    // -------------------------------------------------------------------------

    private fun simpleFxDigest(clientId: String, clientSecret: String, isDemo: Boolean): String {
        return CryptoSigner.sha256Hex("$clientId|$clientSecret|${if (isDemo) "DEMO" else "LIVE"}")
    }

    private fun getSimpleFxToken(
        creds: Map<String, String>,
        isDemo: Boolean,
        forceRefresh: Boolean = false
    ): String? {
        val clientId = creds["clientId"].orEmpty().trim()
        val clientSecret = creds["clientSecret"].orEmpty().trim()
        if (clientId.isEmpty() || clientSecret.isEmpty()) return null
        val digest = simpleFxDigest(clientId, clientSecret, isDemo)
        synchronized(sfxLock) {
            val now = System.currentTimeMillis()
            if (!forceRefresh && sfxToken != null && sfxTokenDigest == digest && (now - sfxTokenAtMs) < SIMPLEFX_TOKEN_TTL_MS) {
                return sfxToken
            }
            val body = JSONObject()
                .put("clientId", clientId)
                .put("clientSecret", clientSecret)
                .toString()
                .toRequestBody(JSON_MEDIA)
            val req = Request.Builder()
                .url("$SIMPLEFX_BASE/api/v3/auth/key")
                .post(body)
                .build()
            val token = NetworkClient.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Error de autenticación en SimpleFX (HTTP ${resp.code}).")
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                root.optJSONObject("data")?.optString("token")?.takeIf { it.isNotBlank() }
                    ?: root.optString("token").takeIf { it.isNotBlank() }
            }
            if (token != null) {
                sfxToken = token
                sfxTokenDigest = digest
                sfxTokenAtMs = System.currentTimeMillis()
            }
            return token
        }
    }

    internal fun selectSimpleFxAccounts(
        rawJson: String,
        isDemo: Boolean
    ): List<SimpleFxAccountRef> {
        val arr = runCatching {
            val root = JSONObject(rawJson)
            root.optJSONArray("data") ?: root.optJSONArray("accounts") ?: JSONArray()
        }.getOrElse {
            runCatching { JSONArray(rawJson) }.getOrElse { JSONArray() }
        }
        val targetReality = if (isDemo) "DEMO" else "LIVE"
        val all = mutableListOf<SimpleFxAccountRef>()
        for (i in 0 until arr.length()) {
            val acc = arr.optJSONObject(i) ?: continue
            val login = acc.optLong("login", -1L).takeIf { it > 0L }
                ?: acc.optLong("account", -1L).takeIf { it > 0L }
                ?: continue
            val reality = acc.optString("reality").trim().ifBlank { targetReality }
            val currency = acc.optString("currency").trim().uppercase().ifBlank { "USD" }
            all.add(SimpleFxAccountRef(login = login, reality = reality, currency = currency))
        }
        if (all.isEmpty()) return emptyList()
        val matching = all.filter { acc ->
            if (isDemo) {
                acc.reality.equals("DEMO", ignoreCase = true)
            } else {
                acc.reality.equals("LIVE", ignoreCase = true) || acc.reality.equals("REAL", ignoreCase = true)
            }
        }
        // Return ALL matching accounts (so trades on accounts #2..#6 are never missed);
        // fall back to all returned accounts only if none matched the expected reality label.
        return matching.ifEmpty { all }
    }

    private fun resolveSimpleFxAccounts(
        token: String,
        digest: String,
        isDemo: Boolean
    ): List<SimpleFxAccountRef> {
        synchronized(sfxLock) {
            val cached = sfxAccountsCache
            if (cached != null && cached.first == digest) {
                return cached.second
            }
            val req = Request.Builder()
                .url("$SIMPLEFX_BASE/api/v3/accounts")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()
            val raw = NetworkClient.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("No se pudieron cargar las cuentas de SimpleFX (HTTP ${resp.code}).")
                resp.body?.string().orEmpty()
            }
            val targetReality = if (isDemo) "DEMO" else "LIVE"
            val resolved = selectSimpleFxAccounts(raw, isDemo)
            if (resolved.isEmpty()) {
                throw IllegalStateException("No se encontró ninguna cuenta $targetReality en SimpleFX.")
            }
            sfxAccountsCache = digest to resolved
            return resolved
        }
    }

    private fun fetchSimpleFxAccountOrders(
        token: String,
        acc: SimpleFxAccountRef
    ): Pair<Int, String> {
        val body = JSONObject()
            .put("login", acc.login)
            .put("reality", acc.reality)
            .toString()
            .toRequestBody(JSON_MEDIA)
        val req = Request.Builder()
            .url("$SIMPLEFX_BASE/api/v3/trading/orders/active")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(body)
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty()
        }
    }

    private suspend fun fetchSimpleFxPositions(
        chartSymbol: String,
        creds: Map<String, String>,
        isDemo: Boolean,
        liveMarkPrice: Double? = null
    ): List<OpenTradePosition> {
        val clientId = creds["clientId"].orEmpty().trim()
        val clientSecret = creds["clientSecret"].orEmpty().trim()
        if (clientId.isEmpty() || clientSecret.isEmpty()) return emptyList()
        val digest = simpleFxDigest(clientId, clientSecret, isDemo)

        var token = getSimpleFxToken(creds, isDemo) ?: return emptyList()
        var accounts = resolveSimpleFxAccounts(token, digest, isDemo)

        suspend fun queryAll(activeToken: String, list: List<SimpleFxAccountRef>): List<Triple<SimpleFxAccountRef, Int, String>> =
            coroutineScope {
                list.map { acc ->
                    async(Dispatchers.IO) {
                        val (code, raw) = runCatching { fetchSimpleFxAccountOrders(activeToken, acc) }
                            .getOrElse { ex -> -1 to (ex.message ?: "Error de red") }
                        Triple(acc, code, raw)
                    }
                }.awaitAll()
            }

        var responses = queryAll(token, accounts)
        if (responses.isNotEmpty() && responses.all { it.second == 401 || it.second == 403 }) {
            synchronized(sfxLock) {
                sfxToken = null
                sfxAccountsCache = null
            }
            token = getSimpleFxToken(creds, isDemo, forceRefresh = true) ?: return emptyList()
            accounts = resolveSimpleFxAccounts(token, digest, isDemo)
            responses = queryAll(token, accounts)
        }

        val combined = mutableListOf<OpenTradePosition>()
        var successCount = 0
        var lastErrorMsg: String? = null
        for ((acc, code, raw) in responses) {
            if (code in 200..299) {
                successCount++
                combined.addAll(
                    parseSimpleFxActiveOrdersJson(
                        rawJson = raw,
                        accountLogin = acc.login,
                        reality = acc.reality,
                        chartSymbol = chartSymbol,
                        liveMarkPrice = liveMarkPrice,
                        quoteCurrency = acc.currency
                    )
                )
            } else {
                lastErrorMsg = if (code > 0) {
                    extractSimpleFxError(code, raw)
                } else {
                    raw.ifBlank { "Error al consultar órdenes activas de SimpleFX." }
                }
            }
        }
        if (successCount == 0 && lastErrorMsg != null) {
            throw IllegalStateException(lastErrorMsg)
        }
        return combined.distinctBy { "${it.accountLogin}_${it.id}" }
    }

    private fun updateSimpleFxSlTp(
        pos: OpenTradePosition,
        newStopLoss: Double?,
        newTakeProfit: Double?,
        minTick: Double,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult {
        val login = pos.accountLogin ?: return TradeActionResult.Error("Falta el ID de cuenta de SimpleFX.")
        val reality = pos.reality ?: if (isDemo) "DEMO" else "LIVE"
        val orderId = pos.id.removePrefix("SFX_").toLongOrNull()
            ?: return TradeActionResult.Error("ID de orden de SimpleFX inválido.")

        val payload = JSONObject()
            .put("Login", login)
            .put("Reality", reality)
            .put("Id", orderId)
        if (newStopLoss != null && newStopLoss > 0.0 && newStopLoss.isFinite()) {
            payload.put("StopLoss", roundToTick(newStopLoss, minTick))
        }
        if (newTakeProfit != null && newTakeProfit > 0.0 && newTakeProfit.isFinite()) {
            payload.put("TakeProfit", roundToTick(newTakeProfit, minTick))
        }

        fun executeOnce(token: String): Pair<Int, String> {
            val req = Request.Builder()
                .url("$SIMPLEFX_BASE/api/v3/trading/orders/market")
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .put(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            return NetworkClient.httpClient.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        var token = getSimpleFxToken(creds, isDemo) ?: return TradeActionResult.Error("Faltan credenciales de SimpleFX.")
        var (code, raw) = executeOnce(token)
        if (code == 401 || code == 403) {
            sfxToken = null
            token = getSimpleFxToken(creds, isDemo, forceRefresh = true) ?: return TradeActionResult.Error("Sesión de SimpleFX expirada.")
            val retry = executeOnce(token)
            code = retry.first
            raw = retry.second
        }
        return if (code in 200..299) {
            TradeActionResult.Success("Nivel actualizado en SimpleFX.")
        } else {
            TradeActionResult.Error(extractSimpleFxError(code, raw))
        }
    }

    private fun closeSimpleFxPosition(
        pos: OpenTradePosition,
        closeSize: Double,
        isFullClose: Boolean,
        creds: Map<String, String>,
        isDemo: Boolean
    ): TradeActionResult {
        val login = pos.accountLogin ?: return TradeActionResult.Error("Falta el ID de cuenta de SimpleFX.")
        val reality = pos.reality ?: if (isDemo) "DEMO" else "LIVE"
        val orderId = pos.id.removePrefix("SFX_").toLongOrNull()
            ?: return TradeActionResult.Error("ID de orden de SimpleFX inválido.")

        val payload = JSONObject()
            .put("Login", login)
            .put("Reality", reality)
            .put("Id", orderId)
            .put("Volume", closeSize)

        fun executeOnce(token: String): Pair<Int, String> {
            val req = Request.Builder()
                .url("$SIMPLEFX_BASE/api/v3/trading/orders/market")
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .delete(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            return NetworkClient.httpClient.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        var token = getSimpleFxToken(creds, isDemo) ?: return TradeActionResult.Error("Faltan credenciales de SimpleFX.")
        var (code, raw) = executeOnce(token)
        if (code == 401 || code == 403) {
            sfxToken = null
            token = getSimpleFxToken(creds, isDemo, forceRefresh = true) ?: return TradeActionResult.Error("Sesión de SimpleFX expirada.")
            val retry = executeOnce(token)
            code = retry.first
            raw = retry.second
        }
        return if (code in 200..299) {
            val label = if (isFullClose) "Posición ${pos.symbol} cerrada en SimpleFX." else "Cierre parcial ejecutado en SimpleFX."
            TradeActionResult.Success(label)
        } else {
            TradeActionResult.Error(extractSimpleFxError(code, raw))
        }
    }

    private fun extractSimpleFxError(httpCode: Int, raw: String): String {
        val parsed = runCatching {
            val obj = JSONObject(raw)
            obj.optString("message").ifBlank { obj.optString("error") }.takeIf { it.isNotBlank() }
        }.getOrNull()
        return if (parsed != null) "SimpleFX: $parsed" else ApiErrorClassifier.fromHttp("SimpleFX", httpCode, raw).message
    }

    /**
     * Pure parser for SimpleFX v3 `POST /api/v3/trading/orders/active`.
     */
    internal fun parseSimpleFxActiveOrdersJson(
        rawJson: String,
        accountLogin: Long,
        reality: String,
        chartSymbol: String,
        liveMarkPrice: Double? = null,
        quoteCurrency: String = "USD"
    ): List<OpenTradePosition> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val data = root.optJSONObject("data") ?: root
        val marketOrders = data.optJSONArray("marketOrders")
            ?: data.optJSONArray("MarketOrders")
            ?: data.optJSONArray("orders")
            ?: return emptyList()

        val results = mutableListOf<OpenTradePosition>()
        for (i in 0 until marketOrders.length()) {
            val obj = marketOrders.optJSONObject(i) ?: continue
            val sym = obj.optString("symbol").trim()
            if (!isSymbolMatchingPosition(PROVIDER_SIMPLEFX, chartSymbol, sym)) continue

            val id = obj.optLong("id", -1L)
            if (id <= 0L) continue
            val volume = obj.optDouble("volume", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: obj.optDouble("quantity", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: obj.optDouble("size", 0.0)
            if (!volume.isFinite() || volume <= 0.0) continue
            val sideStr = obj.optString("side").ifBlank { obj.optString("direction") }.uppercase()
            val isLong = sideStr != "SELL"
            val openPrice = obj.optDouble("openPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: obj.optDouble("price", 0.0)
            if (!openPrice.isFinite() || openPrice <= 0.0) continue

            val profit = obj.optDouble("profit", 0.0).takeIf { it.isFinite() } ?: 0.0
            val swaps = obj.optDouble("swaps", Double.NaN).takeIf { it.isFinite() }
                ?: obj.optDouble("swap", 0.0).takeIf { it.isFinite() } ?: 0.0
            val commission = obj.optDouble("commission", 0.0).takeIf { it.isFinite() } ?: 0.0
            val totalFees = swaps + commission
            val markPrice = obj.optDouble("closePrice", Double.NaN)
                .takeIf { it.isFinite() && it > 0.0 }
                ?: obj.optDouble("currentPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: liveMarkPrice?.takeIf { it.isFinite() && it > 0.0 }
                ?: openPrice
            val unitMult = inferContractUnitValue(
                isLong = isLong,
                entryPrice = openPrice,
                markPrice = markPrice,
                size = volume,
                reportedProfitMinusFees = profit
            )
            val be = computeEstimatedBreakEvenPrice(
                entryPrice = openPrice,
                isLong = isLong,
                size = volume,
                exchangeBreakEven = null,
                swapAndFees = totalFees,
                contractUnitValue = unitMult
            )
            val slPrice = obj.optDouble("stopLoss", 0.0).takeIf { it.isFinite() && it > 0.0 }
            val tpPrice = obj.optDouble("takeProfit", 0.0).takeIf { it.isFinite() && it > 0.0 }
            val openTimeMs = obj.optLong("openTime", 0L).takeIf { it > 0L }?.let {
                if (it < 10_000_000_000L) it * 1000L else it
            }

            val slOrder = slPrice?.let {
                OpenTradeSlOrder(
                    orderId = "SFX_SL_$id",
                    triggerPrice = it,
                    size = volume,
                    isFullPosition = true,
                    planType = "stop_loss",
                    estimatedPnl = estimatePnlAtPrice(
                        OpenTradePosition(
                            id = "SFX_$id",
                            providerId = PROVIDER_SIMPLEFX,
                            symbol = sym,
                            isLong = isLong,
                            size = volume,
                            entryPrice = openPrice,
                            breakEvenPrice = be,
                            markPrice = markPrice,
                            unrealizedPnl = profit + totalFees,
                            quoteCurrency = quoteCurrency,
                            contractUnitValue = unitMult
                        ),
                        it,
                        volume
                    )
                )
            }
            val tpOrders = tpPrice?.let {
                listOf(
                    OpenTradeTpOrder(
                        orderId = "SFX_TP_$id",
                        triggerPrice = it,
                        size = volume,
                        isFullPosition = true,
                        planType = "take_profit",
                        sizePctOfPosition = 100.0,
                        estimatedPnl = estimatePnlAtPrice(
                            OpenTradePosition(
                                id = "SFX_$id",
                                providerId = PROVIDER_SIMPLEFX,
                                symbol = sym,
                                isLong = isLong,
                                size = volume,
                                entryPrice = openPrice,
                                breakEvenPrice = be,
                                markPrice = markPrice,
                                unrealizedPnl = profit + totalFees,
                                quoteCurrency = quoteCurrency,
                                contractUnitValue = unitMult
                            ),
                            it,
                            volume
                        )
                    )
                )
            } ?: emptyList()

            val leverage = obj.optDouble("leverage", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
            results.add(
                OpenTradePosition(
                    id = "SFX_$id",
                    providerId = PROVIDER_SIMPLEFX,
                    symbol = sym,
                    isLong = isLong,
                    size = volume,
                    entryPrice = openPrice,
                    breakEvenPrice = be,
                    markPrice = markPrice,
                    unrealizedPnl = profit + totalFees,
                    leverage = leverage,
                    stopLoss = slOrder,
                    takeProfits = tpOrders,
                    accountLogin = accountLogin,
                    reality = reality,
                    swapAndFees = totalFees,
                    openedAtMs = openTimeMs,
                    quoteCurrency = quoteCurrency,
                    contractUnitValue = unitMult
                )
            )
        }
        return results
    }

    private fun friendlyNetworkError(e: Exception): String {
        val msg = e.message.orEmpty()
        return if (msg.isNotBlank() && !msg.contains("Bearer", ignoreCase = true) && !msg.contains("secret", ignoreCase = true)) {
            msg
        } else {
            "No se pudo completar la operación con el exchange."
        }
    }
}
