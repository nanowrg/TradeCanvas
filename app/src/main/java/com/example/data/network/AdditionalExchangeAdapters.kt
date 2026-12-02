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

    private fun cPeriodSeconds(tf: Timeframe): Long = when (tf) {
        Timeframe.M1 -> 60L
        Timeframe.M5 -> 300L
        Timeframe.M15 -> 900L
        Timeframe.H1 -> 3600L
        Timeframe.H4 -> 14400L
        Timeframe.D1 -> 86400L
    }

    private fun fetchBearerTokenOrNull(): String? {
        val creds = credsProvider()
        val clientId = creds["clientId"].orEmpty().trim()
        val clientSecret = creds["clientSecret"].orEmpty().trim()
        if (clientId.isBlank() || clientSecret.isBlank()) return null
        return runCatching {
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
                root.optJSONObject("data")?.optString("token")
                    ?: root.optString("token").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val cleanSymbol = symbol.uppercase().trim()
        val periodSec = cPeriodSeconds(timeframe)
        val timeToSec = (endTimeMs ?: System.currentTimeMillis()) / 1000L
        val barsWanted = limit.coerceIn(20, 2000).toLong()
        val timeFromSec = timeToSec - (periodSec * barsWanted)
        val encodedSym = URLEncoder.encode(cleanSymbol, "UTF-8")
        val url = "https://candles-core.simplefx.com/api/v3/candles" +
            "?symbol=$encodedSym&cPeriod=$periodSec&timeFrom=$timeFromSec&timeTo=$timeToSec"

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
        fetchBearerTokenOrNull()?.let { token ->
            reqBuilder.header("Authorization", "Bearer $token")
        }

        NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("SimpleFX HTTP ${resp.code}")
            val rawText = resp.body?.string().orEmpty().trim()
            if (rawText.isBlank()) return@withContext emptyList()
            val arr = if (rawText.startsWith("[")) {
                JSONArray(rawText)
            } else {
                val root = JSONObject(rawText)
                root.optJSONArray("data") ?: root.optJSONArray("candles") ?: return@withContext emptyList()
            }
            val nowMs = System.currentTimeMillis()
            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                if (obj != null) {
                    val rawTs = obj.optLong("time", obj.optLong("t", 0L))
                    if (rawTs <= 0L) continue
                    val tsMs = if (rawTs in 1L..9_999_999_999L) rawTs * 1000L else rawTs
                    val o = obj.optDouble("open", obj.optDouble("o", Double.NaN))
                    val h = obj.optDouble("high", obj.optDouble("h", Double.NaN))
                    val l = obj.optDouble("low", obj.optDouble("l", Double.NaN))
                    val c = obj.optDouble("close", obj.optDouble("c", Double.NaN))
                    val v = obj.optDouble("volume", obj.optDouble("v", 0.0)).let { if (it.isNaN()) 0.0 else it }
                    if (!o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN()) {
                        out.add(Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframe.ms <= nowMs))
                    }
                } else {
                    val row = arr.optJSONArray(i) ?: continue
                    if (row.length() < 5) continue
                    val rawTs = row.optLong(0, 0L)
                    if (rawTs <= 0L) continue
                    val tsMs = if (rawTs in 1L..9_999_999_999L) rawTs * 1000L else rawTs
                    val o = row.optDouble(1, Double.NaN)
                    val h = row.optDouble(2, Double.NaN)
                    val l = row.optDouble(3, Double.NaN)
                    val c = row.optDouble(4, Double.NaN)
                    val v = if (row.length() > 5) row.optDouble(5, 0.0) else 0.0
                    if (!o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN()) {
                        out.add(Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframe.ms <= nowMs))
                    }
                }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val cleanSymbol = symbol.uppercase().trim()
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
                    .put("d", JSONArray().put(cleanSymbol))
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
                            if (!s.equals(cleanSymbol, ignoreCase = true)) continue
                            val bid = item.optDouble("b", item.optDouble("a", Double.NaN))
                            if (bid.isNaN()) continue
                            val rawT = item.optLong("t", System.currentTimeMillis() / 1000L)
                            val tsMs = if (rawT in 1L..9_999_999_999L) rawT * 1000L else rawT
                            val bucket = (tsMs / timeframe.ms) * timeframe.ms
                            if (bucket != currentBucketStart) {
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
        Timeframe.M5 -> "M5"
        Timeframe.M15 -> "M15"
        Timeframe.H1 -> "H1"
        Timeframe.H4 -> "H4"
        Timeframe.D1 -> "D"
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
        Timeframe.M5 -> "5min"
        Timeframe.M15 -> "15min"
        Timeframe.H1 -> "1hour"
        Timeframe.H4 -> "4hour"
        Timeframe.D1 -> "1day"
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
        Timeframe.H1 -> "60m"
        Timeframe.H4 -> "4h"
        Timeframe.D1 -> "1d"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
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
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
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
        Timeframe.H1 -> "1h"
        Timeframe.H4 -> "4h"
        Timeframe.D1 -> "1day"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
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
                    out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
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
        Timeframe.H1 -> "60"
        Timeframe.H4 -> "240"
        Timeframe.D1 -> "D"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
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
                val v = vArr?.optDouble(i, 0.0)?.let { if (it.isNaN()) 0.0 else it } ?: 0.0
                if (ts > 0L && !o.isNaN() && !h.isNaN() && !l.isNaN() && !c.isNaN()) {
                    out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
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

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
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
                    out.add(Candle(ts, o, h, l, c, v, isConfirmed = ts + timeframe.ms <= nowMs))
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
