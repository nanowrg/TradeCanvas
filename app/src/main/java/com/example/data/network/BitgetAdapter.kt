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

class BitgetAdapter : ExchangeAdapter {

    override val exchangeId: ExchangeId = ExchangeId.BITGET_FUTURES

    /**
     * Bitget v2 Futures `/mix/market/history-candles` uses `1min`, `5min`, `15min`, `1h`, `4h`, `1day`.
     * Futures `/mix/market/candles` uses `1m`, `5m`, `15m`, `1H`, `4H`, `1D`.
     */
    private fun restGranularity(tf: Timeframe, isHistoryEndpoint: Boolean): String {
        return if (isHistoryEndpoint) {
            when (tf) {
                Timeframe.M1 -> "1min"
                Timeframe.M3 -> "3min"
                Timeframe.M5 -> "5min"
                Timeframe.M15 -> "15min"
                Timeframe.M30 -> "30min"
                Timeframe.H1 -> "1h"
                Timeframe.H4 -> "4h"
                Timeframe.H6 -> "6h"
                Timeframe.H12 -> "12h"
                Timeframe.D1 -> "1day"
                Timeframe.W1 -> "1week"
                else -> "1min"
            }
        } else {
            when (tf) {
                Timeframe.M1 -> "1m"
                Timeframe.M3 -> "3m"
                Timeframe.M5 -> "5m"
                Timeframe.M15 -> "15m"
                Timeframe.M30 -> "30m"
                Timeframe.H1 -> "1H"
                Timeframe.H4 -> "4H"
                Timeframe.H6 -> "6H"
                Timeframe.H12 -> "12H"
                Timeframe.D1 -> "1D"
                Timeframe.W1 -> "1W"
                else -> "1m"
            }
        }
    }

    private fun wsChannel(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "candle1m"
        Timeframe.M3 -> "candle3m"
        Timeframe.M5 -> "candle5m"
        Timeframe.M15 -> "candle15m"
        Timeframe.M30 -> "candle30m"
        Timeframe.H1 -> "candle1H"
        Timeframe.H4 -> "candle4H"
        Timeframe.H6 -> "candle6H"
        Timeframe.H12 -> "candle12H"
        Timeframe.D1 -> "candle1D"
        Timeframe.W1 -> "candle1W"
        else -> "candle1m"
    }

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M3, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H4, Timeframe.H6, Timeframe.H12, Timeframe.D1, Timeframe.W1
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
                limit = (limit * ratio).coerceIn(limit, 200),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val cleanSymbol = symbol.uppercase().trim()
        val isHistory = endTimeMs != null
        val gran = restGranularity(timeframe, isHistory)
        val clampedLimit = limit.coerceIn(1, 200)
        val endpoint = if (!isHistory) {
            "https://api.bitget.com/api/v2/mix/market/candles"
        } else {
            "https://api.bitget.com/api/v2/mix/market/history-candles"
        }

        val urlBuilder = StringBuilder(endpoint)
            .append("?symbol=").append(cleanSymbol)
            .append("&granularity=").append(gran)
            .append("&limit=").append(clampedLimit)
            .append("&productType=USDT-FUTURES")
        if (endTimeMs != null) {
            urlBuilder.append("&endTime=").append(endTimeMs)
        }

        val req = Request.Builder().url(urlBuilder.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Bitget HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            val root = JSONObject(body)
            if (root.optString("code") != "00000") {
                throw IllegalStateException("Bitget API ${root.optString("msg")}")
            }
            val data = root.optJSONArray("data") ?: return@withContext emptyList()
            val parsed = ArrayList<Candle>(data.length())
            val nowMs = System.currentTimeMillis()
            for (i in 0 until data.length()) {
                val arr = data.optJSONArray(i) ?: continue
                if (arr.length() < 6) continue
                val rawTs = arr.optString(0).toLongOrNull() ?: continue
                val ts = if (rawTs in 1L..9_999_999_999L) rawTs * 1000L else rawTs
                val o = arr.optString(1).toDoubleOrNull() ?: continue
                val h = arr.optString(2).toDoubleOrNull() ?: continue
                val l = arr.optString(3).toDoubleOrNull() ?: continue
                val c = arr.optString(4).toDoubleOrNull() ?: continue
                val v = arr.optString(5).toDoubleOrNull() ?: 0.0
                val confirmed = isHistory || (ts + timeframe.ms <= nowMs)
                MarketDataRepository.normalizeCandle(
                    Candle(ts, o, h, l, c, v, isConfirmed = confirmed)
                )?.let { parsed.add(it) }
            }
            parsed.sortBy { it.openTimeMs }
            parsed
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val cleanSymbol = symbol.uppercase().trim()
        val instType = "USDT-FUTURES"
        val channel = wsChannel(timeframe)
        val request = Request.Builder().url("wss://ws.bitget.com/v2/ws/public").build()

        var webSocket: WebSocket? = null
        val pingJob = launch(Dispatchers.IO) {
            while (isActive) {
                delay(20_000L)
                webSocket?.send("ping")
            }
        }

        webSocket = NetworkClient.httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val sub = JSONObject().apply {
                    put("op", "subscribe")
                    put(
                        "args",
                        JSONArray().put(
                            JSONObject().apply {
                                put("instType", instType)
                                put("channel", channel)
                                put("instId", cleanSymbol)
                            }
                        )
                    )
                }
                ws.send(sub.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                if (text == "pong") return
                runCatching {
                    val obj = JSONObject(text)
                    val data = obj.optJSONArray("data") ?: return
                    val nowMs = System.currentTimeMillis()
                    for (i in 0 until data.length()) {
                        val row = data.optJSONArray(i) ?: continue
                        if (row.length() < 6) continue
                        val rawTs = row.optString(0).toLongOrNull() ?: continue
                        val ts = if (rawTs in 1L..9_999_999_999L) rawTs * 1000L else rawTs
                        val o = row.optString(1).toDoubleOrNull() ?: continue
                        val h = row.optString(2).toDoubleOrNull() ?: continue
                        val l = row.optString(3).toDoubleOrNull() ?: continue
                        val c = row.optString(4).toDoubleOrNull() ?: continue
                        val v = row.optString(5).toDoubleOrNull() ?: 0.0
                        val confirmed = (ts + timeframe.ms) <= nowMs
                        MarketDataRepository.normalizeCandle(
                            Candle(ts, o, h, l, c, v, isConfirmed = confirmed)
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
