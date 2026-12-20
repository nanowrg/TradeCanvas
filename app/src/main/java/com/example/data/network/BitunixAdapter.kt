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

class BitunixAdapter : ExchangeAdapter {

    override val exchangeId: ExchangeId = ExchangeId.BITUNIX_FUTURES

    private fun intervalStr(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1m"
        Timeframe.M3 -> "3m"
        Timeframe.M5 -> "5m"
        Timeframe.M15 -> "15m"
        Timeframe.M30 -> "30m"
        Timeframe.H1 -> "1h"
        Timeframe.H2 -> "2h"
        Timeframe.H4 -> "4h"
        Timeframe.H6 -> "6h"
        Timeframe.H8 -> "8h"
        Timeframe.H12 -> "12h"
        Timeframe.D1 -> "1d"
        Timeframe.D3 -> "3d"
        Timeframe.W1 -> "1w"
        else -> "1m"
    }

    private fun normalizeTs(rawTs: Long): Long =
        if (rawTs in 1L..9_999_999_999L) rawTs * 1000L else rawTs

    private val nativeTimeframes = setOf(
        Timeframe.M1, Timeframe.M3, Timeframe.M5, Timeframe.M15, Timeframe.M30,
        Timeframe.H1, Timeframe.H2, Timeframe.H4, Timeframe.H6, Timeframe.H8,
        Timeframe.H12, Timeframe.D1, Timeframe.D3, Timeframe.W1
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
        val iv = intervalStr(timeframe)
        val clampedLimit = limit.coerceIn(1, 200)
        val urlBuilder = StringBuilder("https://fapi.bitunix.com/api/v1/futures/market/kline")
            .append("?symbol=").append(cleanSymbol)
            .append("&interval=").append(iv)
            .append("&limit=").append(clampedLimit)
        if (endTimeMs != null) {
            urlBuilder.append("&endTime=").append(endTimeMs)
        }

        val req = Request.Builder().url(urlBuilder.toString()).get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Bitunix HTTP ${resp.code}")
            }
            val root = JSONObject(resp.body?.string().orEmpty())
            if (root.optInt("code", -1) != 0) {
                throw IllegalStateException("Bitunix API ${root.optString("msg")}")
            }
            val data = root.optJSONArray("data") ?: return@withContext emptyList()
            val out = ArrayList<Candle>(data.length())
            val nowMs = System.currentTimeMillis()
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val rawTs = obj.optString("time").toLongOrNull() ?: obj.optLong("time", 0L)
                if (rawTs <= 0L) continue
                val ts = normalizeTs(rawTs)
                val o = obj.optString("open").toDoubleOrNull() ?: continue
                val h = obj.optString("high").toDoubleOrNull() ?: continue
                val l = obj.optString("low").toDoubleOrNull() ?: continue
                val c = obj.optString("close").toDoubleOrNull() ?: continue
                val v = obj.optString("baseVol").toDoubleOrNull() ?: 0.0
                val confirmed = (endTimeMs != null) || (ts + timeframe.ms <= nowMs)
                MarketDataRepository.normalizeCandle(
                    Candle(ts, o, h, l, c, v, isConfirmed = confirmed)
                )?.let { out.add(it) }
            }
            out.sortBy { it.openTimeMs }
            out
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val cleanSymbol = symbol.uppercase().trim()
        val ch = "market_kline_${intervalStr(timeframe)}"
        val request = Request.Builder().url("wss://fapi.bitunix.com/public/").build()

        var webSocket: WebSocket? = null
        val pingJob = launch(Dispatchers.IO) {
            while (isActive) {
                delay(20_000L)
                val ping = JSONObject().put("op", "ping").put("ping", System.currentTimeMillis() / 1000)
                webSocket?.send(ping.toString())
            }
        }

        fun parseWsBar(data: JSONObject): Candle? {
            val rawTs = data.optLong("t", data.optLong("time", 0L)).takeIf { it > 0L }
                ?: data.optString("t").toLongOrNull()
                ?: data.optString("time").toLongOrNull()
                ?: return null
            if (rawTs <= 0L) return null
            val ts = normalizeTs(rawTs)
            val o = data.optString("o", data.optString("open")).toDoubleOrNull() ?: return null
            val h = data.optString("h", data.optString("high")).toDoubleOrNull() ?: return null
            val l = data.optString("l", data.optString("low")).toDoubleOrNull() ?: return null
            val c = data.optString("c", data.optString("close")).toDoubleOrNull() ?: return null
            val v = data.optString("b", data.optString("baseVol")).toDoubleOrNull() ?: 0.0
            val confirmed = (ts + timeframe.ms) <= System.currentTimeMillis()
            return MarketDataRepository.normalizeCandle(Candle(ts, o, h, l, c, v, isConfirmed = confirmed))
        }

        webSocket = NetworkClient.httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val sub = JSONObject().apply {
                    put("op", "subscribe")
                    put(
                        "args",
                        JSONArray().put(
                            JSONObject().apply {
                                put("symbol", cleanSymbol)
                                put("ch", ch)
                            }
                        )
                    )
                }
                ws.send(sub.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val obj = JSONObject(text)
                    val dataObj = obj.optJSONObject("data")
                    if (dataObj != null) {
                        parseWsBar(dataObj)?.let { trySend(it) }
                    } else {
                        val dataArr = obj.optJSONArray("data") ?: return
                        for (i in 0 until dataArr.length()) {
                            val item = dataArr.optJSONObject(i) ?: continue
                            parseWsBar(item)?.let { trySend(it) }
                        }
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
