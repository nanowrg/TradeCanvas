package com.example.data.network

import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import com.example.util.CompatTime
import java.net.URLEncoder
import java.util.TreeMap
import kotlin.math.max
import kotlin.math.min

/**
 * Coinbase Exchange Public Candles + WebSocket Ticker Aggregator.
 * Supports 1m, 5m, 15m, 1h, 1d directly and aggregates 1h buckets into 4h cleanly
 * because Coinbase Exchange /candles does not expose 14400s natively.
 */
class CoinbaseAdapter : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.COINBASE
    override val providerId: String = ExchangeId.COINBASE.id

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val productId = normalizeProductId(symbol)
        val encodedProduct = URLEncoder.encode(productId, "UTF-8")
        val requestTf = resolveCoinbaseBaseTimeframe(timeframe)
        val ratio = (timeframe.minutes / requestTf.minutes).coerceAtLeast(1)
        val granularitySec = requestTf.ms / 1000L
        val maxBars = if (requestTf == timeframe) limit.coerceIn(10, 300) else (limit * ratio).coerceIn(40, 300)

        val endMs = endTimeMs ?: System.currentTimeMillis()
        val startMs = (endMs - granularitySec * 1000L * maxBars).coerceAtLeast(0L)
        val url = buildString {
            append("https://api.exchange.coinbase.com/products/")
            append(encodedProduct)
            append("/candles?granularity=")
            append(granularitySec)
            append("&start=")
            append(URLEncoder.encode(CompatTime.formatIsoUtc(startMs), "UTF-8"))
            append("&end=")
            append(URLEncoder.encode(CompatTime.formatIsoUtc(endMs), "UTF-8"))
        }

        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "TradeCanvas-Android/1.0")
            .get()
            .build()

        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Coinbase HTTP ${resp.code}")
            }
            val raw = resp.body?.string().orEmpty()
            val baseBars = parseCandlesJson(raw, requestTf.ms)
            when {
                requestTf == timeframe -> baseBars
                timeframe == Timeframe.H4 && requestTf == Timeframe.H1 -> aggregateTo4hCandles(baseBars)
                else -> MarketDataRepository.resampleCandles(baseBars, timeframe.ms, requestTf.ms)
            }
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        val productId = normalizeProductId(symbol)
        val req = Request.Builder()
            .url("wss://ws-feed.exchange.coinbase.com")
            .header("User-Agent", "TradeCanvas-Android/1.0")
            .build()

        var bucketStartMs = 0L
        var bucketOpen = 0.0
        var bucketHigh = 0.0
        var bucketLow = 0.0
        var bucketVol = 0.0

        val ws = NetworkClient.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val sub = JSONObject()
                    .put("type", "subscribe")
                    .put("product_ids", JSONArray().put(productId))
                    .put("channels", JSONArray().put("ticker"))
                webSocket.send(sub.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val msg = JSONObject(text)
                    val type = msg.optString("type")
                    if (type != "ticker") return@runCatching
                    val price = msg.optString("price").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                        ?: return@runCatching
                    val lastSize = msg.optString("last_size").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                    val eventMs = msg.optString("time").takeIf { it.isNotBlank() }?.let { ts ->
                        CompatTime.parseIsoToEpochMs(ts)
                    } ?: System.currentTimeMillis()
                    val alignedBucket = MarketDataRepository.alignBucketStartMs(eventMs, timeframe.ms)

                    if (alignedBucket < bucketStartMs) {
                        return@runCatching
                    } else if (alignedBucket > bucketStartMs) {
                        bucketStartMs = alignedBucket
                        bucketOpen = price
                        bucketHigh = price
                        bucketLow = price
                        bucketVol = lastSize
                    } else {
                        bucketHigh = max(bucketHigh, price)
                        bucketLow = min(bucketLow, price)
                        bucketVol += lastSize
                    }
                    trySend(
                        Candle(
                            openTimeMs = bucketStartMs,
                            open = bucketOpen,
                            high = bucketHigh,
                            low = bucketLow,
                            close = price,
                            volume = bucketVol,
                            isConfirmed = false
                        )
                    )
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
        private val COINBASE_NATIVE_DESC = listOf(
            Timeframe.D1,
            Timeframe.H6,
            Timeframe.H1,
            Timeframe.M15,
            Timeframe.M5,
            Timeframe.M1
        )

        fun resolveCoinbaseBaseTimeframe(timeframe: Timeframe): Timeframe {
            val mins = timeframe.minutes.coerceAtLeast(1)
            return COINBASE_NATIVE_DESC.firstOrNull { base ->
                mins >= base.minutes && mins % base.minutes == 0
            } ?: Timeframe.M1
        }

        fun normalizeProductId(raw: String): String {
            val clean = raw.uppercase().trim().replace('_', '-').replace('/', '-')
            if ('-' in clean) return clean
            for (quote in listOf("USDT", "USDC", "USD", "EUR", "GBP", "BTC", "ETH")) {
                if (clean.endsWith(quote) && clean.length > quote.length) {
                    val base = clean.removeSuffix(quote)
                    return "$base-$quote"
                }
            }
            return "$clean-USD"
        }

        fun parseCandlesJson(raw: String, timeframeMs: Long, nowMs: Long = System.currentTimeMillis()): List<Candle> {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val map = TreeMap<Long, Candle>()
            for (i in 0 until arr.length()) {
                val row = arr.optJSONArray(i) ?: continue
                if (row.length() < 5) continue
                val sec = row.optLong(0, 0L)
                if (sec <= 0L) continue
                val tsMs = sec * 1000L
                val low = row.optDouble(1, Double.NaN)
                val high = row.optDouble(2, Double.NaN)
                val open = row.optDouble(3, Double.NaN)
                val close = row.optDouble(4, Double.NaN)
                val vol = if (row.length() > 5) row.optDouble(5, 0.0).let { if (it.isFinite() && it >= 0.0) it else 0.0 } else 0.0
                val normalized = MarketDataRepository.normalizeCandle(
                    Candle(
                        openTimeMs = tsMs,
                        open = open,
                        high = high,
                        low = low,
                        close = close,
                        volume = vol,
                        isConfirmed = tsMs + timeframeMs <= nowMs
                    )
                ) ?: continue
                map[tsMs] = normalized
            }
            return map.values.toList()
        }

        fun aggregateTo4hCandles(h1Bars: List<Candle>, nowMs: Long = System.currentTimeMillis()): List<Candle> {
            if (h1Bars.isEmpty()) return emptyList()
            val h4Ms = Timeframe.H4.ms
            val deduped = TreeMap<Long, Candle>()
            for (raw in h1Bars) {
                val normalized = MarketDataRepository.normalizeCandle(raw) ?: continue
                deduped[normalized.openTimeMs] = normalized
            }
            val buckets = TreeMap<Long, Candle>()
            for (bar in deduped.values) {
                val bucketMs = MarketDataRepository.alignBucketStartMs(bar.openTimeMs, h4Ms)
                val existing = buckets[bucketMs]
                buckets[bucketMs] = if (existing == null) {
                    bar.copy(openTimeMs = bucketMs, isConfirmed = bucketMs + h4Ms <= nowMs)
                } else {
                    existing.copy(
                        high = max(existing.high, bar.high),
                        low = min(existing.low, bar.low),
                        close = bar.close,
                        volume = existing.volume + bar.volume,
                        isConfirmed = bucketMs + h4Ms <= nowMs
                    )
                }
            }
            return buckets.values.toList()
        }
    }
}

/**
 * Alpaca Markets Data v2 adapter (US Equities / ETFs via free IEX feed, plus v1beta3 crypto pairs if formatted BTC/USD).
 * Requires APCA-API-KEY-ID + APCA-API-SECRET-KEY stored locally via EncryptedSharedPreferences-backed Room store.
 */
class AlpacaAdapter(
    private val credsProvider: () -> Map<String, String>,
    private val isDemoProvider: () -> Boolean
) : ExchangeAdapter {
    override val exchangeId: ExchangeId = ExchangeId.ALPACA
    override val providerId: String = ExchangeId.ALPACA.id

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val creds = credsProvider()
        val apiKey = creds["apiKey"].orEmpty().trim()
        val apiSecret = creds["apiSecret"].orEmpty().trim()
        if (apiKey.isBlank() || apiSecret.isBlank()) {
            throw IllegalStateException("Alpaca requiere API Key ID y Secret Key en Ajustes > Brokers")
        }

        val cleanSym = symbol.trim().uppercase()
        val isCrypto = cleanSym.contains("/")
        val requestTf = resolveAlpacaBaseTimeframe(timeframe)
        val ratio = (timeframe.minutes / requestTf.minutes).coerceAtLeast(1)
        val tfParam = alpacaTimeframeParam(requestTf)
        val endMs = endTimeMs ?: System.currentTimeMillis()
        // US Equities trade ~6.5h/day + closed weekends: use a generous lookback window so limits fill reliably.
        val lookbackMultiplier = if (isCrypto) 2L else 6L
        val safeBars = (limit * ratio).coerceIn(20, 1000)
        val startMs = (endMs - safeBars.toLong() * requestTf.ms * lookbackMultiplier).coerceAtLeast(0L)
        val startIso = URLEncoder.encode(CompatTime.formatIsoUtc(startMs), "UTF-8")
        val endIso = URLEncoder.encode(CompatTime.formatIsoUtc(endMs), "UTF-8")

        val url = if (isCrypto) {
            val encodedPair = URLEncoder.encode(cleanSym, "UTF-8")
            "https://data.alpaca.markets/v1beta3/crypto/us/bars?symbols=$encodedPair" +
                "&timeframe=$tfParam&limit=$safeBars&start=$startIso&end=$endIso"
        } else {
            val encodedTicker = URLEncoder.encode(cleanSym, "UTF-8")
            "https://data.alpaca.markets/v2/stocks/$encodedTicker/bars" +
                "?timeframe=$tfParam&limit=$safeBars&adjustment=raw&feed=iex&sort=asc&start=$startIso&end=$endIso"
        }

        val req = Request.Builder()
            .url(url)
            .header("APCA-API-KEY-ID", apiKey)
            .header("APCA-API-SECRET-KEY", apiSecret)
            .header("Accept", "application/json")
            .get()
            .build()

        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Alpaca Data HTTP ${resp.code}")
            }
            val raw = resp.body?.string().orEmpty()
            val baseBars = parseBarsJson(raw, cleanSym, requestTf.ms)
            if (requestTf == timeframe) baseBars
            else MarketDataRepository.resampleCandles(baseBars, timeframe.ms, requestTf.ms)
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> = callbackFlow {
        // Alpaca free IEX WS enforces 1 connection per key; use reliable REST polling fallback in MarketDataRepository.
        close(IllegalStateException("Alpaca uses REST polling mode"))
        awaitClose {}
    }

    companion object {
        private val ALPACA_NATIVE_DESC = listOf(
            Timeframe.W1,
            Timeframe.D1,
            Timeframe.H4,
            Timeframe.H1,
            Timeframe.M30,
            Timeframe.M15,
            Timeframe.M5,
            Timeframe.M1
        )

        fun resolveAlpacaBaseTimeframe(tf: Timeframe): Timeframe {
            val mins = tf.minutes.coerceAtLeast(1)
            return ALPACA_NATIVE_DESC.firstOrNull { base ->
                mins >= base.minutes && mins % base.minutes == 0
            } ?: Timeframe.M1
        }

        fun alpacaTimeframeParam(tf: Timeframe): String = when (tf) {
            Timeframe.M1 -> "1Min"
            Timeframe.M5 -> "5Min"
            Timeframe.M15 -> "15Min"
            Timeframe.M30 -> "30Min"
            Timeframe.H1 -> "1Hour"
            Timeframe.H4 -> "4Hour"
            Timeframe.D1 -> "1Day"
            Timeframe.W1 -> "1Week"
            else -> "5Min"
        }

        fun parseBarsJson(
            raw: String,
            symbol: String,
            timeframeMs: Long,
            nowMs: Long = System.currentTimeMillis()
        ): List<Candle> {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{")) return emptyList()
            val root = JSONObject(trimmed)
            val barsArray = root.optJSONArray("bars")
                ?: root.optJSONObject("bars")?.optJSONArray(symbol.uppercase())
                ?: return emptyList()

            val map = TreeMap<Long, Candle>()
            for (i in 0 until barsArray.length()) {
                val bar = barsArray.optJSONObject(i) ?: continue
                val tStr = bar.optString("t")
                if (tStr.isBlank()) continue
                val tsMs = CompatTime.parseIsoToEpochMs(tStr) ?: continue
                val o = bar.optDouble("o", Double.NaN)
                val h = bar.optDouble("h", Double.NaN)
                val l = bar.optDouble("l", Double.NaN)
                val c = bar.optDouble("c", Double.NaN)
                val v = bar.optDouble("v", 0.0).let { if (it.isFinite() && it >= 0.0) it else 0.0 }
                val normalized = MarketDataRepository.normalizeCandle(
                    Candle(
                        openTimeMs = tsMs,
                        open = o,
                        high = h,
                        low = l,
                        close = c,
                        volume = v,
                        isConfirmed = tsMs + timeframeMs <= nowMs
                    )
                ) ?: continue
                map[tsMs] = normalized
            }
            return map.values.toList()
        }
    }
}
