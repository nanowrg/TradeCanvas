package com.example.data.network

import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.math.max
import kotlin.math.min

class BybitAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BYBIT_LINEAR

    private fun interval(tf: Timeframe): String = when (tf) {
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
        val cleanSymbol = symbol.uppercase().trim()
        val iv = interval(timeframe)
        val clamped = limit.coerceIn(1, 1000)
        val url = StringBuilder("https://api.bybit.com/v5/market/kline")
            .append("?category=linear")
            .append("&symbol=").append(cleanSymbol)
            .append("&interval=").append(iv)
            .append("&limit=").append(clamped)
        if (endTimeMs != null) {
            url.append("&end=").append(endTimeMs)
        }
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Bybit HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optInt("retCode", -1) != 0) {
                throw IllegalStateException("Bybit API ${root.optString("retMsg")}")
            }
            val list = root.optJSONObject("result")?.optJSONArray("list") ?: return@withContext emptyList()
            val out = ArrayList<Candle>(list.length())
            val nowMs = System.currentTimeMillis()
            for (i in 0 until list.length()) {
                val row = list.optJSONArray(i) ?: continue
                if (row.length() < 6) continue
                val ts = row.optString(0).toLongOrNull() ?: continue
                val o = row.optString(1).toDoubleOrNull() ?: continue
                val h = row.optString(2).toDoubleOrNull() ?: continue
                val l = row.optString(3).toDoubleOrNull() ?: continue
                val c = row.optString(4).toDoubleOrNull() ?: continue
                val v = row.optString(5).toDoubleOrNull() ?: 0.0
                val confirmed = (endTimeMs != null) || (ts + timeframe.ms <= nowMs)
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = confirmed))
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val cleanSymbol = symbol.uppercase().trim()
        val topic = "kline.${interval(timeframe)}.$cleanSymbol"
        val req = Request.Builder().url("wss://stream.bybit.com/v5/public/linear").build()
        var webSocket: WebSocket? = null
        val pingJob = launch(Dispatchers.IO) {
            while (isActive) {
                delay(20_000L)
                webSocket?.send("""{"op":"ping"}""")
            }
        }
        webSocket = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val sub = JSONObject().put("op", "subscribe").put("args", JSONArray().put(topic))
                ws.send(sub.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val obj = JSONObject(text)
                    val data = obj.optJSONArray("data") ?: return
                    for (i in 0 until data.length()) {
                        val row = data.optJSONObject(i) ?: continue
                        val ts = row.optLong("start", 0L)
                        if (ts <= 0L) continue
                        val o = row.optString("open").toDoubleOrNull() ?: continue
                        val h = row.optString("high").toDoubleOrNull() ?: continue
                        val l = row.optString("low").toDoubleOrNull() ?: continue
                        val c = row.optString("close").toDoubleOrNull() ?: continue
                        val v = row.optString("volume").toDoubleOrNull() ?: 0.0
                        val confirm = row.optBoolean("confirm", false)
                        trySend(Candle(ts, o, h, l, c, v, isConfirmed = confirm))
                    }
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                close()
            }
        })
        awaitClose {
            pingJob.cancel()
            webSocket?.close(1000, "closed")
        }
    }
}

class BinanceSpotAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.BINANCE_SPOT

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val cleanSymbol = symbol.uppercase().trim()
        val clamped = limit.coerceIn(1, 1000)
        val hosts = listOf("https://api.binance.com", "https://data-api.binance.vision")
        var lastError: Exception? = null
        for (host in hosts) {
            val url = StringBuilder("$host/api/v3/klines")
                .append("?symbol=").append(cleanSymbol)
                .append("&interval=").append(timeframe.code)
                .append("&limit=").append(clamped)
            if (endTimeMs != null) {
                url.append("&endTime=").append(endTimeMs)
            }
            val req = Request.Builder().url(url.toString()).get().build()
            try {
                NetworkClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Binance Spot HTTP ${resp.code}")
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    val out = ArrayList<Candle>(arr.length())
                    val nowMs = System.currentTimeMillis()
                    for (i in 0 until arr.length()) {
                        val row = arr.optJSONArray(i) ?: continue
                        if (row.length() < 7) continue
                        val ts = row.getLong(0)
                        val closeTime = row.optLong(6, ts + timeframe.ms - 1L)
                        val o = row.optString(1).toDoubleOrNull() ?: continue
                        val h = row.optString(2).toDoubleOrNull() ?: continue
                        val l = row.optString(3).toDoubleOrNull() ?: continue
                        val c = row.optString(4).toDoubleOrNull() ?: continue
                        val v = row.optString(5).toDoubleOrNull() ?: 0.0
                        out.add(Candle(ts, o, h, l, c, v, isConfirmed = nowMs >= closeTime))
                    }
                    out.sortBy { it.openTimeMs }
                    return@withContext out
                }
            } catch (ex: Exception) {
                lastError = ex
            }
        }
        throw (lastError ?: IllegalStateException("Binance Spot unavailable"))
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val stream = "${symbol.lowercase().trim()}@kline_${timeframe.code}"
        val req = Request.Builder().url("wss://stream.binance.com:9443/ws/$stream").build()
        val ws = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val k = JSONObject(text).optJSONObject("k") ?: return
                    val ts = k.optLong("t", 0L)
                    if (ts <= 0L) return
                    val o = k.optString("o").toDoubleOrNull() ?: return
                    val h = k.optString("h").toDoubleOrNull() ?: return
                    val l = k.optString("l").toDoubleOrNull() ?: return
                    val c = k.optString("c").toDoubleOrNull() ?: return
                    val v = k.optString("v").toDoubleOrNull() ?: 0.0
                    val x = k.optBoolean("x", false)
                    trySend(Candle(ts, o, h, l, c, v, isConfirmed = x))
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                close()
            }
        })
        awaitClose { ws.close(1000, "closed") }
    }
}

class OkxSwapAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.OKX_SWAP

    private fun barStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1m"
        Timeframe.M5 -> "5m"
        Timeframe.M15 -> "15m"
        Timeframe.H1 -> "1H"
        Timeframe.H4 -> "4H"
        Timeframe.D1 -> "1D"
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val instId = if (symbol.contains("-")) symbol.uppercase().trim()
        else "${symbol.uppercase().removeSuffix("USDT")}-USDT-SWAP"
        val bar = barStr(timeframe)
        val endpoint = if (endTimeMs == null) {
            "https://www.okx.com/api/v5/market/candles"
        } else {
            "https://www.okx.com/api/v5/market/history-candles"
        }
        val url = StringBuilder(endpoint)
            .append("?instId=").append(instId)
            .append("&bar=").append(bar)
            .append("&limit=").append(limit.coerceIn(1, 300))
        if (endTimeMs != null) {
            url.append("&after=").append(endTimeMs)
        }
        val req = Request.Builder().url(url.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("OKX HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val data = root.optJSONArray("data") ?: return@withContext emptyList()
            val out = ArrayList<Candle>(data.length())
            val nowMs = System.currentTimeMillis()
            for (i in 0 until data.length()) {
                val row = data.optJSONArray(i) ?: continue
                if (row.length() < 6) continue
                val ts = row.optString(0).toLongOrNull() ?: continue
                val o = row.optString(1).toDoubleOrNull() ?: continue
                val h = row.optString(2).toDoubleOrNull() ?: continue
                val l = row.optString(3).toDoubleOrNull() ?: continue
                val c = row.optString(4).toDoubleOrNull() ?: continue
                val v = row.optString(5).toDoubleOrNull() ?: 0.0
                val confirmFlag = row.optString(8)
                val confirmed = if (confirmFlag.isNotEmpty()) confirmFlag == "1" else (ts + timeframe.ms <= nowMs)
                out.add(Candle(ts, o, h, l, c, v, isConfirmed = confirmed))
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val instId = if (symbol.contains("-")) symbol.uppercase().trim()
        else "${symbol.uppercase().removeSuffix("USDT")}-USDT-SWAP"
        val channel = "candle${barStr(timeframe)}"
        val req = Request.Builder().url("wss://ws.okx.com:8443/ws/v5/public").build()
        var webSocket: WebSocket? = null
        val pingJob = launch(Dispatchers.IO) {
            while (isActive) {
                delay(20_000L)
                webSocket?.send("ping")
            }
        }
        webSocket = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val sub = JSONObject().put(
                    "args",
                    JSONArray().put(JSONObject().put("channel", channel).put("instId", instId))
                ).put("op", "subscribe")
                ws.send(sub.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                if (text == "pong") return
                runCatching {
                    val obj = JSONObject(text)
                    val data = obj.optJSONArray("data") ?: return
                    for (i in 0 until data.length()) {
                        val row = data.optJSONArray(i) ?: continue
                        if (row.length() < 6) continue
                        val ts = row.optString(0).toLongOrNull() ?: continue
                        val o = row.optString(1).toDoubleOrNull() ?: continue
                        val h = row.optString(2).toDoubleOrNull() ?: continue
                        val l = row.optString(3).toDoubleOrNull() ?: continue
                        val c = row.optString(4).toDoubleOrNull() ?: continue
                        val v = row.optString(5).toDoubleOrNull() ?: 0.0
                        val confirm = row.optString(8) == "1"
                        trySend(Candle(ts, o, h, l, c, v, isConfirmed = confirm))
                    }
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                close()
            }
        })
        awaitClose {
            pingJob.cancel()
            webSocket?.close(1000, "closed")
        }
    }
}

class IndexAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.INDICES

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(symbol.trim(), "UTF-8")
        val candidates = when (timeframe) {
            Timeframe.M1 -> listOf("1m" to "7d", "1m" to "5d")
            Timeframe.M5 -> listOf("5m" to "60d", "5m" to "30d")
            Timeframe.M15 -> listOf("15m" to "60d", "15m" to "30d")
            Timeframe.H1 -> listOf("1h" to "730d", "1h" to "180d")
            Timeframe.H4 -> listOf("1h" to "730d", "1h" to "180d")
            Timeframe.D1 -> listOf("1d" to "max", "1d" to "10y", "1d" to "5y", "1d" to "2y")
        }
        val hosts = listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")

        var lastError: Exception? = null
        for ((iv, range) in candidates) {
            for (host in hosts) {
                try {
                    val url = "https://$host/v8/finance/chart/$encoded?interval=$iv&range=$range&includePrePost=true"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    NetworkClient.httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("Index HTTP ${resp.code}")
                        val root = JSONObject(resp.body?.string().orEmpty())
                        val chart = root.optJSONObject("chart")
                            ?: throw IllegalStateException("Missing chart payload")
                        val result = chart.optJSONArray("result")?.optJSONObject(0)
                            ?: throw IllegalStateException("Empty chart result")
                        val timestamps = result.optJSONArray("timestamp")
                            ?: throw IllegalStateException("Empty timestamps")
                        if (timestamps.length() == 0) {
                            throw IllegalStateException("Zero timestamps")
                        }
                        val quote = result.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)
                            ?: throw IllegalStateException("Missing quote payload")
                        val opens = quote.optJSONArray("open")
                        val highs = quote.optJSONArray("high")
                        val lows = quote.optJSONArray("low")
                        val closes = quote.optJSONArray("close")
                        val vols = quote.optJSONArray("volume")

                        val raw = ArrayList<Candle>(timestamps.length())
                        val nowMs = System.currentTimeMillis()
                        val stepMs = if (timeframe == Timeframe.H4) Timeframe.H1.ms else timeframe.ms
                        for (i in 0 until timestamps.length()) {
                            val tsSec = timestamps.optLong(i, 0L)
                            if (tsSec <= 0L) continue
                            val o = opens?.optDouble(i, Double.NaN) ?: Double.NaN
                            val h = highs?.optDouble(i, Double.NaN) ?: Double.NaN
                            val l = lows?.optDouble(i, Double.NaN) ?: Double.NaN
                            val c = closes?.optDouble(i, Double.NaN) ?: Double.NaN
                            if (o.isNaN() || h.isNaN() || l.isNaN() || c.isNaN()) continue
                            val v = vols?.optDouble(i, 0.0)?.let { if (it.isNaN()) 0.0 else it } ?: 0.0
                            val tsMs = tsSec * 1000L
                            raw.add(Candle(tsMs, o, h, l, c, v, isConfirmed = (tsMs + stepMs) <= nowMs))
                        }
                        val normalized = if (timeframe == Timeframe.H4) aggregate4h(raw) else raw
                        val filtered = if (endTimeMs != null) normalized.filter { it.openTimeMs <= endTimeMs } else normalized
                        return@withContext if (filtered.size > limit) filtered.takeLast(limit) else filtered
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }
        }
        throw lastError ?: IllegalStateException("Index data unavailable")
    }

    private fun aggregate4h(bars1h: List<Candle>): List<Candle> {
        if (bars1h.isEmpty()) return emptyList()
        val bucketMs = Timeframe.H4.ms
        val out = ArrayList<Candle>(bars1h.size / 4 + 1)
        var curBucket = -1L
        var o = 0.0
        var h = 0.0
        var l = 0.0
        var c = 0.0
        var v = 0.0
        var confirmed = true
        for (bar in bars1h) {
            val b = (bar.openTimeMs / bucketMs) * bucketMs
            if (b != curBucket) {
                if (curBucket >= 0L) {
                    out.add(Candle(curBucket, o, h, l, c, v, isConfirmed = confirmed))
                }
                curBucket = b
                o = bar.open
                h = bar.high
                l = bar.low
                c = bar.close
                v = bar.volume
                confirmed = bar.isConfirmed
            } else {
                h = max(h, bar.high)
                l = min(l, bar.low)
                c = bar.close
                v += bar.volume
                confirmed = confirmed && bar.isConfirmed
            }
        }
        if (curBucket >= 0L) {
            out.add(Candle(curBucket, o, h, l, c, v, isConfirmed = confirmed))
        }
        return out
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Indices use REST polling")
}
