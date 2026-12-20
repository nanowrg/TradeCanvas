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
        Timeframe.M3 -> "3"
        Timeframe.M5 -> "5"
        Timeframe.M15 -> "15"
        Timeframe.M30 -> "30"
        Timeframe.H1 -> "60"
        Timeframe.H2 -> "120"
        Timeframe.H4 -> "240"
        Timeframe.H6 -> "360"
        Timeframe.H12 -> "720"
        Timeframe.D1 -> "D"
        Timeframe.W1 -> "W"
        else -> "1"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M3, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H2, Timeframe.H4, Timeframe.H6, Timeframe.H12,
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
                limit = (limit * ratio).coerceIn(limit, 1000),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val cleanSymbol = symbol.uppercase().trim()
        val iv = interval(timeframe)
        val clamped = limit.coerceIn(1, 1000)
        val hosts = listOf("https://api.bybit.com", "https://api.bytick.com")
        var lastError: Exception? = null
        for (host in hosts) {
            val url = StringBuilder("$host/v5/market/kline")
                .append("?category=linear")
                .append("&symbol=").append(cleanSymbol)
                .append("&interval=").append(iv)
                .append("&limit=").append(clamped)
            if (endTimeMs != null) {
                url.append("&end=").append(endTimeMs)
            }
            for (attempt in 0..1) {
                val req = Request.Builder().url(url.toString()).get().build()
                try {
                    NetworkClient.httpClient.newCall(req).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (resp.code == 429 && attempt == 0) {
                            val waitMs = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)?.coerceIn(400L, 2000L) ?: 650L
                            delay(waitMs)
                            return@use
                        }
                        if (!resp.isSuccessful) {
                            val retrySec = resp.header("Retry-After")?.toIntOrNull()
                            throw ApiRequestException(ApiErrorClassifier.fromHttp("Bybit", resp.code, bodyStr, retrySec))
                        }
                        val root = JSONObject(bodyStr)
                        if (root.optInt("retCode", -1) != 0) {
                            throw ApiRequestException(
                                ClassifiedApiError(
                                    category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                                    httpCode = resp.code,
                                    title = "Bybit API Error",
                                    message = "Bybit: ${root.optString("retMsg", "Error desconocido")}",
                                    hint = "Verifica que el símbolo '$cleanSymbol' exista en Bybit Linear."
                                )
                            )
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
                            MarketDataRepository.normalizeCandle(
                                Candle(ts, o, h, l, c, v, isConfirmed = confirmed)
                            )?.let { out.add(it) }
                        }
                        out.sortBy { it.openTimeMs }
                        return@withContext out
                    }
                } catch (e: ApiRequestException) {
                    lastError = e
                    if (e.classified.category == ApiErrorCategory.RATE_LIMIT && attempt == 0) continue
                    break
                } catch (e: Exception) {
                    lastError = ApiRequestException(ApiErrorClassifier.fromThrowable("Bybit", e), e)
                    break
                }
            }
        }
        throw (lastError ?: ApiRequestException(ApiErrorClassifier.fromThrowable("Bybit", IllegalStateException("Bybit unavailable"))))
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
                        MarketDataRepository.normalizeCandle(
                            Candle(ts, o, h, l, c, v, isConfirmed = confirm)
                        )?.let { trySend(it) }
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
            for (attempt in 0..1) {
                val req = Request.Builder().url(url.toString()).get().build()
                try {
                    NetworkClient.httpClient.newCall(req).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (resp.code == 429 && attempt == 0) {
                            val waitMs = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)?.coerceIn(400L, 2000L) ?: 650L
                            delay(waitMs)
                            return@use
                        }
                        if (!resp.isSuccessful) {
                            val retrySec = resp.header("Retry-After")?.toIntOrNull()
                            throw ApiRequestException(ApiErrorClassifier.fromHttp("Binance Spot", resp.code, bodyStr, retrySec))
                        }
                        val arr = JSONArray(bodyStr)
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
                            MarketDataRepository.normalizeCandle(
                                Candle(ts, o, h, l, c, v, isConfirmed = nowMs >= closeTime)
                            )?.let { out.add(it) }
                        }
                        out.sortBy { it.openTimeMs }
                        return@withContext out
                    }
                } catch (e: ApiRequestException) {
                    lastError = e
                    if (e.classified.category == ApiErrorCategory.RATE_LIMIT && attempt == 0) continue
                    break
                } catch (ex: Exception) {
                    lastError = ApiRequestException(ApiErrorClassifier.fromThrowable("Binance Spot", ex), ex)
                    break
                }
            }
        }
        throw (lastError ?: ApiRequestException(ApiErrorClassifier.fromThrowable("Binance Spot", IllegalStateException("Binance Spot unavailable"))))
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
                    MarketDataRepository.normalizeCandle(
                        Candle(ts, o, h, l, c, v, isConfirmed = x)
                    )?.let { trySend(it) }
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
        Timeframe.M3 -> "3m"
        Timeframe.M5 -> "5m"
        Timeframe.M15 -> "15m"
        Timeframe.M30 -> "30m"
        Timeframe.H1 -> "1H"
        Timeframe.H2 -> "2H"
        Timeframe.H4 -> "4H"
        Timeframe.H6 -> "6H"
        Timeframe.H12 -> "12H"
        Timeframe.D1 -> "1D"
        Timeframe.D3 -> "3D"
        Timeframe.W1 -> "1W"
        else -> "1m"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M3, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H2, Timeframe.H4, Timeframe.H6, Timeframe.H12,
        Timeframe.D1, Timeframe.D3, Timeframe.W1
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
                limit = (limit * ratio).coerceIn(limit, 300),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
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
                MarketDataRepository.normalizeCandle(
                    Candle(ts, o, h, l, c, v, isConfirmed = confirmed)
                )?.let { out.add(it) }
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
                        MarketDataRepository.normalizeCandle(
                            Candle(ts, o, h, l, c, v, isConfirmed = confirm)
                        )?.let { trySend(it) }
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
        val nativeYahoo = setOf(
            Timeframe.M1, Timeframe.M2, Timeframe.M5, Timeframe.M15,
            Timeframe.M30, Timeframe.H1, Timeframe.H4, Timeframe.D1, Timeframe.W1
        )
        if (timeframe !in nativeYahoo) {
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
        val symbolCandidates = candidateYahooSymbols(symbol)
        val candidates = when (timeframe) {
            Timeframe.M1 -> listOf("1m" to "7d", "1m" to "5d")
            Timeframe.M2 -> listOf("2m" to "30d", "2m" to "14d")
            Timeframe.M5 -> listOf("5m" to "60d", "5m" to "30d")
            Timeframe.M15 -> listOf("15m" to "60d", "15m" to "30d")
            Timeframe.M30 -> listOf("30m" to "60d", "30m" to "30d")
            Timeframe.H1 -> listOf("1h" to "730d", "1h" to "180d")
            Timeframe.H4 -> listOf("1h" to "730d", "1h" to "180d")
            Timeframe.D1 -> listOf("1d" to "max", "1d" to "10y", "1d" to "5y", "1d" to "2y")
            Timeframe.W1 -> listOf("1wk" to "max", "1wk" to "10y", "1d" to "5y")
            else -> listOf("1h" to "730d", "1h" to "180d")
        }
        val hosts = listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")

        var lastError: Exception? = null
        for (yahooSymbol in symbolCandidates) {
            val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
            for ((iv, range) in candidates) {
                for (host in hosts) {
                    for (attempt in 0..1) {
                        try {
                            val url = "https://$host/v8/finance/chart/$encoded?interval=$iv&range=$range&includePrePost=true"
                            val req = Request.Builder()
                                .url(url)
                                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                                .header("Accept", "application/json")
                                .header("Referer", "https://finance.yahoo.com/")
                                .header("Origin", "https://finance.yahoo.com")
                                .get()
                                .build()
                            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                                val bodyStr = resp.body?.string().orEmpty()
                                if (resp.code == 429 && attempt == 0) {
                                    val waitMs = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)?.coerceIn(500L, 2500L) ?: 700L
                                    delay(waitMs)
                                    return@use
                                }
                                if (!resp.isSuccessful) {
                                    val retrySec = resp.header("Retry-After")?.toIntOrNull()
                                    throw ApiRequestException(ApiErrorClassifier.fromHttp("Yahoo Finance", resp.code, bodyStr, retrySec))
                                }
                                val bars = parseYahooChartJson(
                                    rawJson = bodyStr,
                                    timeframe = timeframe,
                                    limit = limit,
                                    endTimeMs = endTimeMs
                                )
                                if (bars.isNotEmpty()) {
                                    return@withContext bars
                                }
                            }
                        } catch (e: ApiRequestException) {
                            lastError = e
                            if (e.classified.category == ApiErrorCategory.RATE_LIMIT && attempt == 0) continue
                            break
                        } catch (e: Exception) {
                            lastError = ApiRequestException(ApiErrorClassifier.fromThrowable("Yahoo Finance", e), e)
                            break
                        }
                    }
                }
            }
        }
        throw (lastError ?: ApiRequestException(ApiErrorClassifier.fromThrowable("Yahoo Finance", IllegalStateException("Index data unavailable"))))
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("Indices use REST polling")

    companion object {
        fun normalizeYahooSymbol(raw: String): String {
            val trimmed = raw.trim().uppercase()
            val compact = trimmed.replace("/", "").replace("_", "").replace("-", "").replace(" ", "")
            return when (compact) {
                "XAUUSD", "GOLD", "ORO", "XAU" -> "GC=F"
                "SPX", "SPX500", "SP500", "US500" -> "^GSPC"
                "NDX", "NAS100", "NASDAQ100", "US100" -> "^NDX"
                "US30", "DJI", "DJIA", "DOW", "DOW30", "WS30" -> "^DJI"
                "US2000", "RUT", "RUSSELL", "RUSSELL2000" -> "^RUT"
                "DAX", "DAX40", "GER40", "DE40" -> "^GDAXI"
                "FTSE", "FTSE100", "UK100" -> "^FTSE"
                "SX5E", "STOXX50", "EUROSTOXX50" -> "^STOXX50E"
                "JP225", "NIKKEI", "NIKKEI225", "N225" -> "^N225"
                "HSI", "HK50", "HANGSENG" -> "^HSI"
                "ASX200", "AU200" -> "^AXJO"
                "EURUSD" -> "EURUSD=X"
                "GBPUSD" -> "GBPUSD=X"
                "USDJPY" -> "USDJPY=X"
                "AUDUSD" -> "AUDUSD=X"
                "USDCAD" -> "USDCAD=X"
                "USDCHF" -> "USDCHF=X"
                "EURJPY" -> "EURJPY=X"
                "GBPJPY" -> "GBPJPY=X"
                else -> trimmed
            }
        }

        fun candidateYahooSymbols(raw: String): List<String> {
            val primary = normalizeYahooSymbol(raw)
            return when {
                raw.trim().uppercase() == "XAUUSD=X" -> listOf("XAUUSD=X", "GC=F")
                primary == "GC=F" -> listOf("GC=F", "XAUUSD=X")
                else -> listOf(primary)
            }
        }

        fun parseYahooChartJson(
            rawJson: String,
            timeframe: Timeframe,
            limit: Int,
            endTimeMs: Long? = null,
            nowMs: Long = System.currentTimeMillis()
        ): List<Candle> {
            val root = JSONObject(rawJson)
            val chart = root.optJSONObject("chart")
                ?: throw IllegalStateException("Missing chart payload")
            val chartErr = chart.optJSONObject("error")
            if (chartErr != null) {
                val desc = chartErr.optString("description").ifBlank { chartErr.optString("code", "Yahoo chart error") }
                throw IllegalStateException(desc)
            }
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

            val deduped = java.util.TreeMap<Long, Candle>()
            val stepMs = if (timeframe == Timeframe.H4) Timeframe.H1.ms else timeframe.ms
            for (i in 0 until timestamps.length()) {
                val tsSec = timestamps.optLong(i, 0L)
                if (tsSec <= 0L) continue
                val o = opens?.optDouble(i, Double.NaN) ?: Double.NaN
                val h = highs?.optDouble(i, Double.NaN) ?: Double.NaN
                val l = lows?.optDouble(i, Double.NaN) ?: Double.NaN
                val c = closes?.optDouble(i, Double.NaN) ?: Double.NaN
                val v = vols?.optDouble(i, 0.0)?.let { if (it.isFinite() && it >= 0.0) it else 0.0 } ?: 0.0
                val tsMs = tsSec * 1000L
                val normalizedBar = MarketDataRepository.normalizeCandle(
                    Candle(tsMs, o, h, l, c, v, isConfirmed = (tsMs + stepMs) <= nowMs)
                ) ?: continue
                deduped[tsMs] = normalizedBar
            }
            val sortedRaw = deduped.values.toList()
            val normalized = if (timeframe == Timeframe.H4) aggregate4h(sortedRaw) else sortedRaw
            val filtered = if (endTimeMs != null) normalized.filter { it.openTimeMs <= endTimeMs } else normalized
            return if (filtered.size > limit) filtered.takeLast(limit) else filtered
        }

        fun parseYahooQuoteFromChartJson(
            providerId: String,
            symbol: String,
            rawJson: String,
            nowMs: Long = System.currentTimeMillis()
        ): MarketTickerQuote? {
            if (!rawJson.trimStart().startsWith("{")) return null
            val result = JSONObject(rawJson)
                .optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null
            val lastPrice = meta.optDouble("regularMarketPrice", Double.NaN)
                .takeIf { !it.isNaN() && it > 0.0 }
                ?: return null
            val prevClose = meta.optDouble("chartPreviousClose", Double.NaN)
                .takeIf { !it.isNaN() && it > 0.0 }
                ?: meta.optDouble("previousClose", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            val chgPct = if (prevClose != null) ((lastPrice - prevClose) / prevClose) * 100.0 else 0.0
            val chgNet = if (prevClose != null) lastPrice - prevClose else null
            val dayHigh = meta.optDouble("regularMarketDayHigh", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            val dayLow = meta.optDouble("regularMarketDayLow", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            val vol = meta.optDouble("regularMarketVolume", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 }
            return MarketTickerQuote(
                providerId = providerId,
                symbol = symbol,
                lastPrice = lastPrice,
                change24hPct = chgPct,
                priceChange24h = chgNet,
                high24h = dayHigh,
                low24h = dayLow,
                volume24hQuote = vol,
                updatedAtMs = nowMs
            )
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
                val b = MarketDataRepository.alignBucketStartMs(bar.openTimeMs, bucketMs)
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
    }
}
