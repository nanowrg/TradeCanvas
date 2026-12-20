package com.example.data.network

import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import com.example.util.CompatTime
import java.net.URLEncoder

/**
 * SimpleFX Public Candles & Live Quotes WebSocket + optional API v3 Bearer authentication.
 * Candles: https://candles-core.simplefx.com/api/v3/candles?symbol=&cPeriod=&timeFrom=&timeTo=
 * Quotes WS: wss://web-quotes-core.simplefx.com/websocket/quotes
 */
class SimpleFxAdapter(
    private val credsProvider: () -> Map<String, String>,
    private val isDemoProvider: () -> Boolean
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = "SIMPLEFX"

    private val resolvedSymbols = java.util.concurrent.ConcurrentHashMap<String, String>()

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedTokenCredsKey: String = ""

    @Volatile
    private var cachedTokenAtMs: Long = 0L

    private fun cPeriodSeconds(tf: Timeframe): Long = when (tf) {
        Timeframe.M1 -> 60L
        Timeframe.M5 -> 300L
        Timeframe.M15 -> 900L
        Timeframe.H1 -> 3600L
        Timeframe.H4 -> 14400L
        Timeframe.D1 -> 86400L
        else -> tf.minutes.toLong() * 60L
    }

    private fun fetchBearerTokenOrNull(forceRefresh: Boolean = false): String? {
        val creds = credsProvider()
        val clientId = creds["clientId"].orEmpty().trim()
        val clientSecret = creds["clientSecret"].orEmpty().trim()
        if (clientId.isBlank() || clientSecret.isBlank()) return null
        val key = "$clientId|$clientSecret"
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedToken != null && cachedTokenCredsKey == key && (now - cachedTokenAtMs) < TOKEN_TTL_MS) {
            return cachedToken
        }
        val token = runCatching {
            val bodyJson = JSONObject()
                .put("clientId", clientId)
                .put("clientSecret", clientSecret)
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://rest.simplefx.com/api/v3/auth/key")
                .post(bodyJson)
                .build()
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val root = JSONObject(resp.body?.string().orEmpty())
                root.optJSONObject("data")?.optString("token")?.takeIf { it.isNotBlank() }
                    ?: root.optString("token").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
        if (token != null) {
            cachedToken = token
            cachedTokenCredsKey = key
            cachedTokenAtMs = now
        }
        return token
    }

    private class InvalidSymbolHttpException(val code: Int, message: String) : IllegalStateException(message)

    private fun fetchCandlesWindow(
        canonicalSymbol: String,
        timeframe: Timeframe,
        periodSec: Long,
        timeFromSec: Long,
        timeToSec: Long
    ): List<Candle> {
        val encodedSym = URLEncoder.encode(canonicalSymbol, "UTF-8")
        val url = "https://candles-core.simplefx.com/api/v3/candles" +
            "?symbol=$encodedSym&cPeriod=$periodSec&timeFrom=$timeFromSec&timeTo=$timeToSec"

        fun executeOnce(token: String?): Pair<Int, String> {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
            if (!token.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            return NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        val initialToken = fetchBearerTokenOrNull()
        var (code, rawText) = executeOnce(initialToken)
        if ((code == 401 || code == 403) && initialToken != null) {
            // Public SimpleFX candles work without Bearer auth; fall back if saved credentials expired or are demo-only.
            cachedToken = null
            val retry = executeOnce(null)
            code = retry.first
            rawText = retry.second
        }
        if (code == 400 || code == 404 || code == 422) {
            throw InvalidSymbolHttpException(code, "SimpleFX HTTP $code ($canonicalSymbol)")
        }
        if (code !in 200..299) {
            throw IllegalStateException("SimpleFX HTTP $code")
        }
        return parseCandlesResponseJson(rawText, timeframe)
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val cleanInput = symbol.uppercase().trim()
        val cached = resolvedSymbols[cleanInput]
        val candidates = if (cached != null) listOf(cached) else candidateSymbols(cleanInput)
        val periodSec = cPeriodSeconds(timeframe)
        val effectiveEndSec = (endTimeMs ?: System.currentTimeMillis()) / 1000L
        val totalBars = limit.coerceIn(20, 2000)

        var lastError: Throwable? = null
        for (cand in candidates) {
            try {
                val merged = java.util.TreeMap<Long, Candle>()
                var remaining = totalBars
                var sliceEndSec = effectiveEndSec
                var sliceIdx = 0
                while (remaining > 0 && sliceIdx < 4) {
                    val sliceBars = remaining.coerceAtMost(MAX_BARS_PER_REQUEST)
                    val sliceFromSec = (sliceEndSec - (periodSec * sliceBars)).coerceAtLeast(0L)
                    val slice = fetchCandlesWindow(cand, timeframe, periodSec, sliceFromSec, sliceEndSec)
                    for (bar in slice) {
                        merged[bar.openTimeMs] = bar
                    }
                    remaining -= sliceBars
                    if (remaining <= 0) break
                    val oldestSec = slice.firstOrNull()?.openTimeMs?.div(1000L)
                    val nextEndSec = if (oldestSec != null && oldestSec > 0L) oldestSec - 1L else sliceFromSec - 1L
                    if (nextEndSec <= 0L || nextEndSec >= sliceEndSec) break
                    sliceEndSec = nextEndSec
                    sliceIdx++
                }
                resolvedSymbols[cleanInput] = cand
                return@withContext merged.values.toList()
            } catch (e: InvalidSymbolHttpException) {
                lastError = e
            }
        }
        if (lastError != null) throw lastError
        emptyList()
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val cleanInput = symbol.uppercase().trim()
        val canonicalSymbol = resolvedSymbols[cleanInput] ?: candidateSymbols(cleanInput).first()
        val req = Request.Builder().url("wss://web-quotes-core.simplefx.com/websocket/quotes").build()
        var currentBucketStart = -1L
        var barOpen = Double.NaN
        var barHigh = Double.NaN
        var barLow = Double.NaN

        val ws = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val sub = JSONObject()
                    .put("p", "/subscribe/addList")
                    .put("i", 1)
                    .put("d", JSONArray().put(canonicalSymbol))
                webSocket.send(sub.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val root = JSONObject(text)
                    val path = root.optString("p")
                    if (path == "/quotes/subscribed" || path == "/lastprices/list") {
                        val arr = root.optJSONArray("d") ?: return
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val s = item.optString("s")
                            if (!s.equals(canonicalSymbol, ignoreCase = true) && !s.equals(cleanInput, ignoreCase = true)) {
                                continue
                            }
                            val bid = (optFiniteDouble(item, "b", "a")
                                ?: optFiniteDouble(item, "bid", "ask")
                                ?: optFiniteDouble(item, "p", "c"))
                                ?.takeIf { it.isFinite() && it > 0.0 }
                                ?: continue
                            val tsMs = optEpochMs(item, "t", "time") ?: System.currentTimeMillis()
                            val bucket = MarketDataRepository.alignBucketStartMs(tsMs, timeframe.ms)
                            if (bucket < currentBucketStart) {
                                continue
                            } else if (bucket != currentBucketStart) {
                                currentBucketStart = bucket
                                barOpen = bid
                                barHigh = bid
                                barLow = bid
                            } else {
                                if (bid > barHigh) barHigh = bid
                                if (bid < barLow) barLow = bid
                            }
                            trySend(
                                Candle(
                                    openTimeMs = bucket,
                                    open = barOpen,
                                    high = barHigh,
                                    low = barLow,
                                    close = bid,
                                    volume = 0.0,
                                    isConfirmed = false
                                )
                            )
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }
        })
        awaitClose { ws.close(1000, "closed") }
    }

    companion object {
        private const val MAX_BARS_PER_REQUEST = 500
        private const val TOKEN_TTL_MS = 10 * 60 * 1000L

        private val SYMBOL_ALIASES: Map<String, String> = mapOf(
            "SPX500" to "US500",
            "SPX" to "US500",
            "SP500" to "US500",
            "^GSPC" to "US500",
            "US500USD" to "US500",
            "NDX100" to "US100",
            "NAS100" to "US100",
            "NDX" to "US100",
            "^NDX" to "US100",
            "US100USD" to "US100",
            "GER40" to "DE40",
            "DAX40" to "DE40",
            "DAX" to "DE40",
            "GER30" to "DE40",
            "^GDAXI" to "DE40",
            "^DJI" to "US30",
            "DJI" to "US30",
            "WS30" to "US30",
            "DOW30" to "US30",
            "FTSE100" to "UK100",
            "^FTSE" to "UK100",
            "RUT" to "US2000",
            "^RUT" to "US2000",
            "RUSSELL2000" to "US2000",
            "XAU/USD" to "XAUUSD",
            "GC=F" to "XAUUSD",
            "GOLD" to "XAUUSD",
            "XAUUSD=X" to "XAUUSD",
            "XAG/USD" to "XAGUSD",
            "SILVER" to "XAGUSD",
            "BTC/USD" to "BTCUSD",
            "BTC-USD" to "BTCUSD",
            "BTCUSDT" to "BTCUSD",
            "ETH/USD" to "ETHUSD",
            "ETH-USD" to "ETHUSD",
            "ETHUSDT" to "ETHUSD",
            "SOL/USD" to "SOLUSD",
            "SOL-USD" to "SOLUSD",
            "SOLUSDT" to "SOLUSD",
            "EUR/USD" to "EURUSD",
            "EURUSD=X" to "EURUSD",
            "GBP/USD" to "GBPUSD",
            "GBPUSD=X" to "GBPUSD",
            "USD/JPY" to "USDJPY",
            "USDJPY=X" to "USDJPY",
            "AUD/USD" to "AUDUSD",
            "AUDUSD=X" to "AUDUSD",
            "USD/CAD" to "USDCAD",
            "USDCAD=X" to "USDCAD",
            "USD/CHF" to "USDCHF",
            "USDCHF=X" to "USDCHF"
        )

        fun resolveCanonicalSymbol(rawSymbol: String): String =
            candidateSymbols(rawSymbol).firstOrNull().orEmpty()

        fun candidateSymbols(rawSymbol: String): List<String> {
            val clean = rawSymbol.uppercase().trim()
            if (clean.isBlank()) return emptyList()
            val out = LinkedHashSet<String>(4)
            SYMBOL_ALIASES[clean]?.let { out.add(it) }
            val compact = clean.replace("/", "").replace("-", "").removeSuffix("=X")
            SYMBOL_ALIASES[compact]?.let { out.add(it) }
            if (compact.isNotBlank()) out.add(compact)
            out.add(clean)
            if (compact.endsWith("USDT") && compact.length > 4) {
                out.add(compact.removeSuffix("T"))
            }
            return out.toList()
        }

        private fun optFiniteDouble(obj: JSONObject, key1: String, key2: String? = null): Double? {
            val keys = if (key2 != null) listOf(key1, key2) else listOf(key1)
            for (k in keys) {
                if (!obj.has(k) || obj.isNull(k)) continue
                val strVal = obj.optString(k, "").trim()
                if (strVal.isNotEmpty()) {
                    val parsed = strVal.toDoubleOrNull()
                    if (parsed != null && parsed.isFinite()) return parsed
                }
                val numVal = obj.optDouble(k, Double.NaN)
                if (numVal.isFinite()) return numVal
            }
            return null
        }

        private fun optEpochMs(obj: JSONObject, key1: String, key2: String? = null, key3: String? = null): Long? {
            val keys = listOfNotNull(key1, key2, key3)
            for (k in keys) {
                if (!obj.has(k) || obj.isNull(k)) continue
                val rawLong = obj.optLong(k, -1L)
                if (rawLong > 0L) {
                    return if (rawLong in 1L..9_999_999_999L) rawLong * 1000L else rawLong
                }
                val rawStr = obj.optString(k, "").trim()
                if (rawStr.isNotEmpty()) {
                    parseIsoOrEpochMs(rawStr)?.let { return it }
                }
            }
            return null
        }

        private fun extractCandlesArray(rawText: String): JSONArray? {
            val trimmed = rawText.trim()
            if (trimmed.isBlank()) return null
            if (trimmed.startsWith("[")) return JSONArray(trimmed)
            if (!trimmed.startsWith("{")) return null
            val root = JSONObject(trimmed)
            root.optJSONArray("data")?.let { return it }
            root.optJSONArray("candles")?.let { return it }
            root.optJSONArray("result")?.let { return it }
            root.optJSONArray("bars")?.let { return it }
            root.optJSONObject("data")?.let { dataObj ->
                dataObj.optJSONArray("candles")?.let { return it }
                dataObj.optJSONArray("bars")?.let { return it }
                dataObj.optJSONArray("items")?.let { return it }
            }
            root.optJSONObject("result")?.let { resObj ->
                resObj.optJSONArray("candles")?.let { return it }
                resObj.optJSONArray("data")?.let { return it }
            }
            return null
        }

        fun parseCandlesResponseJson(
            rawText: String,
            timeframe: Timeframe,
            nowMs: Long = System.currentTimeMillis()
        ): List<Candle> {
            val arr = extractCandlesArray(rawText) ?: return emptyList()
            val merged = java.util.TreeMap<Long, Candle>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                if (obj != null) {
                    val tsMs = optEpochMs(obj, "time", "t", "timestamp") ?: continue
                    val o = optFiniteDouble(obj, "open", "o") ?: continue
                    val h = optFiniteDouble(obj, "high", "h") ?: continue
                    val l = optFiniteDouble(obj, "low", "l") ?: continue
                    val c = optFiniteDouble(obj, "close", "c") ?: continue
                    val v = optFiniteDouble(obj, "volume", "v") ?: 0.0
                    MarketDataRepository.normalizeCandle(
                        Candle(
                            openTimeMs = tsMs,
                            open = o,
                            high = h,
                            low = l,
                            close = c,
                            volume = v,
                            isConfirmed = tsMs + timeframe.ms <= nowMs
                        )
                    )?.let { merged[tsMs] = it }
                } else {
                    val row = arr.optJSONArray(i) ?: continue
                    if (row.length() < 5) continue
                    val tsMs = parseIsoOrEpochMs(row.optString(0, ""))
                        ?: row.optLong(0, 0L).takeIf { it > 0L }?.let {
                            if (it in 1L..9_999_999_999L) it * 1000L else it
                        }
                        ?: continue
                    val o = row.optString(1).toDoubleOrNull() ?: row.optDouble(1, Double.NaN)
                    val h = row.optString(2).toDoubleOrNull() ?: row.optDouble(2, Double.NaN)
                    val l = row.optString(3).toDoubleOrNull() ?: row.optDouble(3, Double.NaN)
                    val c = row.optString(4).toDoubleOrNull() ?: row.optDouble(4, Double.NaN)
                    val v = if (row.length() > 5) {
                        row.optString(5).toDoubleOrNull() ?: row.optDouble(5, 0.0).let { if (it.isFinite()) it else 0.0 }
                    } else 0.0
                    MarketDataRepository.normalizeCandle(
                        Candle(
                            openTimeMs = tsMs,
                            open = o,
                            high = h,
                            low = l,
                            close = c,
                            volume = v,
                            isConfirmed = tsMs + timeframe.ms <= nowMs
                        )
                    )?.let { merged[tsMs] = it }
                }
            }
            return merged.values.toList()
        }
    }
}

/**
 * OANDA v20 Practice / Live REST Candles (requires free Practice or Live Personal Access Token).
 */
class OandaAdapter(
    private val credsProvider: () -> Map<String, String>,
    private val isDemoProvider: () -> Boolean
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = "OANDA_V20"

    private fun granularity(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "M1"
        Timeframe.M2 -> "M2"
        Timeframe.M5 -> "M5"
        Timeframe.M10 -> "M10"
        Timeframe.M15 -> "M15"
        Timeframe.M30 -> "M30"
        Timeframe.H1 -> "H1"
        Timeframe.H2 -> "H2"
        Timeframe.H4 -> "H4"
        Timeframe.H6 -> "H6"
        Timeframe.H8 -> "H8"
        Timeframe.H12 -> "H12"
        Timeframe.D1 -> "D"
        Timeframe.W1 -> "W"
        else -> "M5"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val token = credsProvider()["apiKey"].orEmpty().trim()
        if (token.isBlank()) {
            throw IllegalStateException("OANDA requiere Personal Access Token en Ajustes > Brokers y APIs")
        }
        val host = if (isDemoProvider()) "api-fxpractice.oanda.com" else "api-fxtrade.oanda.com"
        val inst = URLEncoder.encode(symbol.uppercase().trim(), "UTF-8")
        val count = limit.coerceIn(1, 2000)
        val url = StringBuilder("https://$host/v3/instruments/$inst/candles")
            .append("?granularity=").append(granularity(timeframe))
            .append("&price=M")
        if (endTimeMs != null) {
            url.append("&to=").append(URLEncoder.encode(CompatTime.formatIsoUtc(endTimeMs), "UTF-8"))
            url.append("&count=").append(count)
        } else {
            url.append("&count=").append(count)
        }
        val req = Request.Builder()
            .url(url.toString())
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("OANDA HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONArray("candles") ?: return@withContext emptyList()
            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ts = parseIsoOrEpochMs(obj.optString("time")) ?: continue
                val mid = obj.optJSONObject("mid") ?: continue
                val o = mid.optString("o").toDoubleOrNull() ?: continue
                val h = mid.optString("h").toDoubleOrNull() ?: continue
                val l = mid.optString("l").toDoubleOrNull() ?: continue
                val c = mid.optString("c").toDoubleOrNull() ?: continue
                val v = obj.optDouble("volume", 0.0)
                val complete = obj.optBoolean("complete", true)
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = complete))
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("OANDA uses REST polling")
}

class KrakenAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BITGET_FUTURES
    override val providerId: String = "KRAKEN"

    private fun intervalMin(tf: Timeframe): Int = tf.minutes

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val pair = URLEncoder.encode(symbol.uppercase().trim(), "UTF-8")
        val iv = intervalMin(timeframe)
        val url = "https://api.kraken.com/0/public/OHLC?pair=$pair&interval=$iv"
        val req = Request.Builder().url(url).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Kraken HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val errs = root.optJSONArray("error")
            if (errs != null && errs.length() > 0) {
                throw IllegalStateException("Kraken API ${errs.optString(0)}")
            }
            val result = root.optJSONObject("result") ?: return@withContext emptyList()
            val keys = result.keys()
            var dataArr: JSONArray? = null
            while (keys.hasNext()) {
                val k = keys.next()
                if (k != "last") {
                    dataArr = result.optJSONArray(k)
                    if (dataArr != null) break
                }
            }
            if (dataArr == null) return@withContext emptyList()
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(dataArr.length())
            for (i in 0 until dataArr.length()) {
                val row = dataArr.optJSONArray(i) ?: continue
                if (row.length() < 7) continue
                val tsMs = row.optLong(0, 0L) * 1000L
                if (tsMs <= 0L) continue
                if (endTimeMs != null && tsMs > endTimeMs) continue
                val o = row.optString(1).toDoubleOrNull() ?: continue
                val h = row.optString(2).toDoubleOrNull() ?: continue
                val l = row.optString(3).toDoubleOrNull() ?: continue
                val c = row.optString(4).toDoubleOrNull() ?: continue
                val v = row.optString(6).toDoubleOrNull() ?: 0.0
                out.add(Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframe.ms <= nowMs))
            }
            out.sortBy { it.openTimeMs }
            if (out.size > limit) out.takeLast(limit) else out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val wsSymbol = symbol.uppercase().trim().let {
            when {
                it.contains("/") -> it
                it.startsWith("XBT") -> "BTC/USD"
                it.endsWith("USD") && it.length > 3 -> "${it.dropLast(3)}/USD"
                else -> it
            }
        }
        val req = Request.Builder().url("wss://ws.kraken.com/v2").build()
        val ws = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val sub = JSONObject().apply {
                    put("method", "subscribe")
                    put(
                        "params",
                        JSONObject().apply {
                            put("channel", "ohlc")
                            put("symbol", JSONArray().put(wsSymbol))
                            put("interval", intervalMin(timeframe))
                        }
                    )
                }
                webSocket.send(sub.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val obj = JSONObject(text)
                    if (obj.optString("channel") != "ohlc") return
                    val data = obj.optJSONArray("data") ?: return
                    for (i in 0 until data.length()) {
                        val row = data.optJSONObject(i) ?: continue
                        val ts = parseIsoOrEpochMs(row.optString("interval_begin")) ?: continue
                        val o = row.optDouble("open", Double.NaN)
                        val h = row.optDouble("high", Double.NaN)
                        val l = row.optDouble("low", Double.NaN)
                        val c = row.optDouble("close", Double.NaN)
                        val v = row.optDouble("volume", 0.0)
                        if (!o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN()) {
                            trySend(Candle(ts, o, h, l, c, v, isConfirmed = false))
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = close(t).let {}
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = close().let {}
        })
        awaitClose { ws.close(1000, "closed") }
    }
}

class KuCoinAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BITGET_FUTURES
    override val providerId: String = "KUCOIN"

    private fun intervalStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1min"
        Timeframe.M3 -> "3min"
        Timeframe.M5 -> "5min"
        Timeframe.M15 -> "15min"
        Timeframe.M30 -> "30min"
        Timeframe.H1 -> "1hour"
        Timeframe.H2 -> "2hour"
        Timeframe.H4 -> "4hour"
        Timeframe.H6 -> "6hour"
        Timeframe.H8 -> "8hour"
        Timeframe.H12 -> "12hour"
        Timeframe.D1 -> "1day"
        Timeframe.W1 -> "1week"
        else -> "5min"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val clean = symbol.uppercase().trim().let { if (it.contains("-")) it else it.replace("USDT", "-USDT") }
        val url = StringBuilder("https://api.kucoin.com/api/v1/market/candles")
            .append("?type=").append(intervalStr(timeframe))
            .append("&symbol=").append(URLEncoder.encode(clean, "UTF-8"))
        if (endTimeMs != null) {
            val endSec = endTimeMs / 1000L
            val startSec = endSec - (timeframe.ms / 1000L) * limit.coerceIn(1, 1500)
            url.append("&startAt=").append(startSec).append("&endAt=").append(endSec)
        }
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("KuCoin HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optString("code") != "200000") {
                throw IllegalStateException("KuCoin API ${root.optString("msg")}")
            }
            val data = root.optJSONArray("data") ?: return@withContext emptyList()
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(data.length())
            for (i in 0 until data.length()) {
                val row = data.optJSONArray(i) ?: continue
                if (row.length() < 6) continue
                val ts = (row.optString(0).toLongOrNull() ?: continue) * 1000L
                val o = row.optString(1).toDoubleOrNull() ?: continue
                val c = row.optString(2).toDoubleOrNull() ?: continue
                val h = row.optString(3).toDoubleOrNull() ?: continue
                val l = row.optString(4).toDoubleOrNull() ?: continue
                val v = row.optString(5).toDoubleOrNull() ?: 0.0
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
            }
            out.sortBy { it.openTimeMs }
            if (out.size > limit) out.takeLast(limit) else out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("KuCoin uses REST polling")
}

class MexcAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BINANCE_SPOT
    override val providerId: String = "MEXC"

    private fun intervalStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1m"
        Timeframe.M5 -> "5m"
        Timeframe.M15 -> "15m"
        Timeframe.M30 -> "30m"
        Timeframe.H1 -> "60m"
        Timeframe.H4 -> "4h"
        Timeframe.H8 -> "8h"
        Timeframe.D1 -> "1d"
        Timeframe.W1 -> "1W"
        else -> "1m"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H4, Timeframe.H8, Timeframe.D1, Timeframe.W1
    )

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (timeframe !in nativeTimeframes) {
            val baseTf = MarketDataRepository.resolveBaseTimeframeFor(timeframe.minutes)
            val ratio = (timeframe.minutes / baseTf.minutes).coerceAtLeast(1)
            val baseBars = fetchCandlesPage(
                symbol = symbol,
                timeframe = baseTf,
                limit = (limit * ratio).coerceIn(limit, 1000),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val clean = symbol.uppercase().trim()
        val url = StringBuilder("https://api.mexc.com/api/v3/klines")
            .append("?symbol=").append(clean)
            .append("&interval=").append(intervalStr(timeframe))
            .append("&limit=").append(limit.coerceIn(1, 1000))
        if (endTimeMs != null) url.append("&endTime=").append(endTimeMs)
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("MEXC HTTP ${resp.code}")
            val arr = JSONArray(resp.body?.string().orEmpty())
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val row = arr.optJSONArray(i) ?: continue
                if (row.length() < 6) continue
                val ts = row.optLong(0, 0L)
                if (ts <= 0L) continue
                val o = row.optString(1).toDoubleOrNull() ?: continue
                val h = row.optString(2).toDoubleOrNull() ?: continue
                val l = row.optString(3).toDoubleOrNull() ?: continue
                val c = row.optString(4).toDoubleOrNull() ?: continue
                val v = row.optString(5).toDoubleOrNull() ?: 0.0
                MarketDataRepository.normalizeCandle(
                    Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs)
                )?.let { out.add(it) }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("MEXC uses REST polling")
}

class GateIoAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BITGET_FUTURES
    override val providerId: String = "GATE_IO"

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val pair = symbol.uppercase().trim().let {
            if (it.contains("_")) it else it.replace("USDT", "_USDT").replace("-", "_")
        }
        val url = StringBuilder("https://api.gateio.ws/api/v4/spot/candlesticks")
            .append("?currency_pair=").append(URLEncoder.encode(pair, "UTF-8"))
            .append("&interval=").append(timeframe.code)
            .append("&limit=").append(limit.coerceIn(1, 1000))
        if (endTimeMs != null) {
            url.append("&to=").append(endTimeMs / 1000L)
        }
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Gate.io HTTP ${resp.code}")
            val arr = JSONArray(resp.body?.string().orEmpty())
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val row = arr.optJSONArray(i) ?: continue
                if (row.length() < 6) continue
                // [timestamp_sec, quote_vol, close, high, low, open, base_vol]
                val ts = (row.optString(0).toLongOrNull() ?: continue) * 1000L
                val c = row.optString(2).toDoubleOrNull() ?: continue
                val h = row.optString(3).toDoubleOrNull() ?: continue
                val l = row.optString(4).toDoubleOrNull() ?: continue
                val o = row.optString(5).toDoubleOrNull() ?: continue
                val v = row.optString(6).toDoubleOrNull() ?: row.optString(1).toDoubleOrNull() ?: 0.0
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Gate.io uses REST polling")
}

class BingXAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BITUNIX_FUTURES
    override val providerId: String = "BINGX"

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val clean = symbol.uppercase().trim().let {
            if (it.contains("-")) it else it.replace("USDT", "-USDT")
        }
        val url = StringBuilder("https://open-api.bingx.com/openApi/swap/v2/quote/klines")
            .append("?symbol=").append(URLEncoder.encode(clean, "UTF-8"))
            .append("&interval=").append(timeframe.code)
            .append("&limit=").append(limit.coerceIn(1, 1440))
        if (endTimeMs != null) url.append("&endTime=").append(endTimeMs)
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("BingX HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optInt("code", -1) != 0) throw IllegalStateException("BingX API ${root.optString("msg")}")
            val data = root.optJSONArray("data") ?: return@withContext emptyList()
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(data.length())
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val ts = obj.optLong("time", 0L)
                if (ts <= 0L) continue
                val o = obj.optString("open").toDoubleOrNull() ?: obj.optDouble("open", Double.NaN)
                val h = obj.optString("high").toDoubleOrNull() ?: obj.optDouble("high", Double.NaN)
                val l = obj.optString("low").toDoubleOrNull() ?: obj.optDouble("low", Double.NaN)
                val c = obj.optString("close").toDoubleOrNull() ?: obj.optDouble("close", Double.NaN)
                val v = obj.optString("volume").toDoubleOrNull() ?: obj.optDouble("volume", 0.0)
                if (!o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN()) {
                    out.add(Candle(ts, o, h, l, c, if (v.isNaN()) 0.0 else v, isConfirmed = ts + timeframe.ms <= nowMs))
                }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("BingX uses REST polling")
}

class TwelveDataAdapter(
    private val credsProvider: () -> Map<String, String>
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = "TWELVE_DATA"

    private fun intervalStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1min"
        Timeframe.M5 -> "5min"
        Timeframe.M15 -> "15min"
        Timeframe.M30 -> "30min"
        Timeframe.H1 -> "1h"
        Timeframe.H2 -> "2h"
        Timeframe.H4 -> "4h"
        Timeframe.H8 -> "8h"
        Timeframe.D1 -> "1day"
        Timeframe.W1 -> "1week"
        else -> "1min"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H2, Timeframe.H4, Timeframe.H8,
        Timeframe.D1, Timeframe.W1
    )

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (timeframe !in nativeTimeframes) {
            val baseTf = MarketDataRepository.resolveBaseTimeframeFor(timeframe.minutes)
            val ratio = (timeframe.minutes / baseTf.minutes).coerceAtLeast(1)
            val baseBars = fetchCandlesPage(
                symbol = symbol,
                timeframe = baseTf,
                limit = (limit * ratio).coerceIn(limit, 5000),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val key = credsProvider()["apiKey"].orEmpty().trim()
        if (key.isBlank()) {
            throw IllegalStateException("Twelve Data requiere API Key gratuita en Ajustes > Brokers y APIs")
        }
        val sym = URLEncoder.encode(symbol.trim(), "UTF-8")
        val url = "https://api.twelvedata.com/time_series?symbol=$sym&interval=${intervalStr(timeframe)}&outputsize=${limit.coerceIn(10, 5000)}&apikey=${URLEncoder.encode(key, "UTF-8")}"
        val req = Request.Builder().url(url).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("TwelveData HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optString("status") == "error") {
                throw IllegalStateException("TwelveData: ${root.optString("message")}")
            }
            val values = root.optJSONArray("values") ?: return@withContext emptyList()
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(values.length())
            for (i in 0 until values.length()) {
                val obj = values.optJSONObject(i) ?: continue
                val ts = parseIsoOrEpochMs(obj.optString("datetime")) ?: continue
                val o = obj.optString("open").toDoubleOrNull() ?: continue
                val h = obj.optString("high").toDoubleOrNull() ?: continue
                val l = obj.optString("low").toDoubleOrNull() ?: continue
                val c = obj.optString("close").toDoubleOrNull() ?: continue
                val v = obj.optString("volume").toDoubleOrNull() ?: 0.0
                if (endTimeMs == null || ts <= endTimeMs) {
                    MarketDataRepository.normalizeCandle(
                        Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs)
                    )?.let { out.add(it) }
                }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Twelve Data uses REST polling")
}

class FinnhubAdapter(
    private val credsProvider: () -> Map<String, String>
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = "FINNHUB"

    private fun resolutionStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1"
        Timeframe.M5 -> "5"
        Timeframe.M15 -> "15"
        Timeframe.M30 -> "30"
        Timeframe.H1 -> "60"
        Timeframe.H4 -> "240"
        Timeframe.D1 -> "D"
        Timeframe.W1 -> "W"
        else -> "1"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H4, Timeframe.D1, Timeframe.W1
    )

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (timeframe !in nativeTimeframes) {
            val baseTf = MarketDataRepository.resolveBaseTimeframeFor(timeframe.minutes)
            val ratio = (timeframe.minutes / baseTf.minutes).coerceAtLeast(1)
            val baseBars = fetchCandlesPage(
                symbol = symbol,
                timeframe = baseTf,
                limit = (limit * ratio).coerceIn(limit, 1500),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val token = credsProvider()["apiKey"].orEmpty().trim()
        if (token.isBlank()) {
            throw IllegalStateException("Finnhub requiere Token gratuito en Ajustes > Brokers y APIs")
        }
        val clean = symbol.uppercase().trim()
        val path = when {
            clean.contains("BINANCE:") || clean.contains("COINBASE:") || clean.contains("KRAKEN:") -> "crypto/candle"
            clean.contains("OANDA:") || clean.contains("FX_IDC:") -> "forex/candle"
            else -> "stock/candle"
        }
        val toSec = (endTimeMs ?: System.currentTimeMillis()) / 1000L
        val fromSec = toSec - (timeframe.ms / 1000L) * limit.coerceIn(30, 1500)
        val url = "https://finnhub.io/api/v1/$path?symbol=${URLEncoder.encode(clean, "UTF-8")}&resolution=${resolutionStr(timeframe)}&from=$fromSec&to=$toSec"
        val req = Request.Builder()
            .url(url)
            .header("X-Finnhub-Token", token)
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Finnhub HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optString("s") != "ok") return@withContext emptyList()
            val tArr = root.optJSONArray("t") ?: return@withContext emptyList()
            val oArr = root.optJSONArray("o") ?: return@withContext emptyList()
            val hArr = root.optJSONArray("h") ?: return@withContext emptyList()
            val lArr = root.optJSONArray("l") ?: return@withContext emptyList()
            val cArr = root.optJSONArray("c") ?: return@withContext emptyList()
            val vArr = root.optJSONArray("v")
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(tArr.length())
            for (i in 0 until tArr.length()) {
                val ts = tArr.optLong(i, 0L) * 1000L
                val o = oArr.optDouble(i, Double.NaN)
                val h = hArr.optDouble(i, Double.NaN)
                val l = lArr.optDouble(i, Double.NaN)
                val c = cArr.optDouble(i, Double.NaN)
                val v = vArr?.optDouble(i, 0.0)?.let { if (it.isFinite() && it >= 0.0) it else 0.0 } ?: 0.0
                if (ts > 0L) {
                    MarketDataRepository.normalizeCandle(
                        Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs)
                    )?.let { out.add(it) }
                }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Finnhub uses REST polling")
}

class AlphaVantageAdapter(
    private val credsProvider: () -> Map<String, String>
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = "ALPHA_VANTAGE"

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M5, Timeframe.M15, Timeframe.H1, Timeframe.D1
    )

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (timeframe !in nativeTimeframes) {
            val baseTf = when {
                timeframe.minutes >= Timeframe.D1.minutes -> Timeframe.D1
                timeframe.minutes >= Timeframe.H1.minutes -> Timeframe.H1
                timeframe.minutes >= Timeframe.M15.minutes && timeframe.minutes % 15 == 0 -> Timeframe.M15
                timeframe.minutes >= Timeframe.M5.minutes && timeframe.minutes % 5 == 0 -> Timeframe.M5
                else -> Timeframe.M1
            }
            val ratio = (timeframe.minutes / baseTf.minutes).coerceAtLeast(1)
            val baseBars = fetchCandlesPage(
                symbol = symbol,
                timeframe = baseTf,
                limit = (limit * ratio).coerceIn(limit, 5000),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val key = credsProvider()["apiKey"].orEmpty().trim()
        if (key.isBlank()) {
            throw IllegalStateException("Alpha Vantage requiere API Key gratuita en Ajustes > Brokers y APIs")
        }
        val clean = symbol.uppercase().trim()
        val isCrypto = clean in setOf("BTC", "ETH", "SOL", "XRP", "BNB")
        val url = when {
            timeframe == Timeframe.D1 && isCrypto ->
                "https://www.alphavantage.co/query?function=DIGITAL_CURRENCY_DAILY&symbol=$clean&market=USD&apikey=${URLEncoder.encode(key, "UTF-8")}"
            timeframe == Timeframe.D1 ->
                "https://www.alphavantage.co/query?function=TIME_SERIES_DAILY&symbol=$clean&outputsize=compact&apikey=${URLEncoder.encode(key, "UTF-8")}"
            isCrypto -> {
                val iv = when (timeframe) {
                    Timeframe.M1 -> "1min"
                    Timeframe.M5 -> "5min"
                    Timeframe.M15 -> "15min"
                    else -> "60min"
                }
                "https://www.alphavantage.co/query?function=CRYPTO_INTRADAY&symbol=$clean&market=USD&interval=$iv&outputsize=full&apikey=${URLEncoder.encode(key, "UTF-8")}"
            }
            else -> {
                val iv = when (timeframe) {
                    Timeframe.M1 -> "1min"
                    Timeframe.M5 -> "5min"
                    Timeframe.M15 -> "15min"
                    else -> "60min"
                }
                "https://www.alphavantage.co/query?function=TIME_SERIES_INTRADAY&symbol=$clean&interval=$iv&outputsize=full&apikey=${URLEncoder.encode(key, "UTF-8")}"
            }
        }
        val req = Request.Builder().url(url).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("AlphaVantage HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val note = root.optString("Note").ifBlank { root.optString("Error Message") }
            if (note.isNotBlank()) throw IllegalStateException("AlphaVantage: $note")
            var tsObj: JSONObject? = null
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k.startsWith("Time Series")) {
                    tsObj = root.optJSONObject(k)
                    break
                }
            }
            if (tsObj == null) return@withContext emptyList()
            val out = ArrayList<Candle>()
            val nowMs = System.currentTimeMillis()
            val dates = tsObj.keys()
            while (dates.hasNext()) {
                val dt = dates.next()
                val row = tsObj.optJSONObject(dt) ?: continue
                val ts = parseIsoOrEpochMs(dt) ?: continue
                val o = row.optString("1. open", row.optString("1a. open (USD)")).toDoubleOrNull() ?: continue
                val h = row.optString("2. high", row.optString("2a. high (USD)")).toDoubleOrNull() ?: continue
                val l = row.optString("3. low", row.optString("3a. low (USD)")).toDoubleOrNull() ?: continue
                val c = row.optString("4. close", row.optString("4a. close (USD)")).toDoubleOrNull() ?: continue
                val v = row.optString("5. volume", row.optString("6. volume")).toDoubleOrNull() ?: 0.0
                if (endTimeMs == null || ts <= endTimeMs) {
                    MarketDataRepository.normalizeCandle(
                        Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs)
                    )?.let { out.add(it) }
                }
            }
            out.sortBy { it.openTimeMs }
            if (out.size > limit) out.takeLast(limit) else out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Alpha Vantage uses REST polling")
}

internal fun parseIsoOrEpochMs(raw: String): Long? {
    val t = raw.trim()
    if (t.isBlank()) return null
    t.toLongOrNull()?.let { n ->
        return if (n in 1L..9_999_999_999L) n * 1000L else n
    }
    return CompatTime.parseIsoToEpochMs(t)
}
