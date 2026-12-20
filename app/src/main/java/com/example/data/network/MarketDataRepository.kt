package com.example.data.network

import com.example.data.local.ApiConnectionDao
import com.example.data.local.CandleDao
import com.example.data.local.CandleEntity
import com.example.data.local.CustomProviderDao
import com.example.data.security.LocalCredentialCrypto
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.StreamHealth
import com.example.model.Timeframe
import com.example.model.resolveTimeframeSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.LinkedHashMap
import java.util.TreeMap

data class MarketStreamUpdate(
    val candles: List<Candle>,
    val h1Candles: List<Candle>,
    val health: StreamHealth,
    val errorMessage: String? = null
)

class MarketDataRepository(
    private val candleDao: CandleDao,
    private val apiConnectionDao: ApiConnectionDao? = null,
    private val customProviderDao: CustomProviderDao? = null
) {
    companion object {
        private val NATIVE_BASE_DESC = listOf(
            Timeframe.D1,
            Timeframe.H4,
            Timeframe.H1,
            Timeframe.M15,
            Timeframe.M5,
            Timeframe.M1
        )
        private val NATIVE_BASE_CODES = setOf("1m", "5m", "15m", "1h", "4h", "1d")
        private const val DAY_MS = 86_400_000L
        private const val WEEK_MS = 7L * DAY_MS
        // Unix epoch 0 (1970-01-01) was Thursday; shifting +3 days aligns floorDiv(WEEK_MS) to Monday 00:00 UTC.
        private const val WEEK_EPOCH_OFFSET_MS = 3L * DAY_MS

        fun resolveBaseTimeframeFor(targetMinutes: Int): Timeframe {
            val safeMin = targetMinutes.coerceAtLeast(1)
            return NATIVE_BASE_DESC.firstOrNull { base ->
                safeMin >= base.minutes && safeMin % base.minutes == 0
            } ?: Timeframe.M1
        }

        fun alignBucketStartMs(openTimeMs: Long, targetMs: Long): Long {
            if (targetMs <= 0L) return openTimeMs
            return if (targetMs >= WEEK_MS && targetMs % WEEK_MS == 0L) {
                Math.floorDiv(openTimeMs + WEEK_EPOCH_OFFSET_MS, targetMs) * targetMs - WEEK_EPOCH_OFFSET_MS
            } else {
                Math.floorDiv(openTimeMs, targetMs) * targetMs
            }
        }

        fun isValidCandle(c: Candle): Boolean {
            return c.openTimeMs > 0L &&
                c.open.isFinite() && c.high.isFinite() && c.low.isFinite() && c.close.isFinite() &&
                c.open > 0.0 && c.high > 0.0 && c.low > 0.0 && c.close > 0.0 &&
                c.high >= c.low &&
                c.volume.isFinite() && c.volume >= 0.0
        }

        fun normalizeCandle(c: Candle): Candle? {
            if (!c.openTimeMs.let { it > 0L } ||
                !c.open.isFinite() || !c.high.isFinite() || !c.low.isFinite() || !c.close.isFinite() ||
                c.open <= 0.0 || c.high <= 0.0 || c.low <= 0.0 || c.close <= 0.0
            ) {
                return null
            }
            val safeHigh = maxOf(c.high, c.open, c.close)
            val safeLow = minOf(c.low, c.open, c.close)
            val safeVol = if (c.volume.isFinite() && c.volume >= 0.0) c.volume else 0.0
            return if (safeHigh == c.high && safeLow == c.low && safeVol == c.volume) {
                c
            } else {
                c.copy(high = safeHigh, low = safeLow, volume = safeVol)
            }
        }

        /**
         * Verifies a cached candle series actually matches [targetMs] spacing so poisoned caches
         * (e.g., 1m/15m/1h bars stored under "30m") are detected and self-healed automatically.
         */
        fun isSeriesConsistentWithTimeframe(candles: List<Candle>, targetMs: Long): Boolean {
            if (targetMs <= 0L) return false
            if (candles.size < 4) return true
            val start = (candles.size - 26).coerceAtLeast(0)
            val deltas = ArrayList<Long>(25)
            for (i in start + 1 until candles.size) {
                val d = candles[i].openTimeMs - candles[i - 1].openTimeMs
                if (d > 0L) deltas.add(d)
            }
            if (deltas.size < 3) return true
            deltas.sort()
            val median = deltas[deltas.size / 2]
            val minOk = (targetMs * 0.70).toLong().coerceAtLeast(1L)
            val maxOk = (targetMs * 1.35).toLong()
            return median in minOk..maxOk
        }

        fun mergeWithValidOlderCache(
            cached: List<Candle>,
            fresh: List<Candle>,
            targetMs: Long
        ): List<Candle> {
            val validFresh = fresh.mapNotNull { normalizeCandle(it) }
            val validCached = if (isSeriesConsistentWithTimeframe(cached, targetMs)) {
                cached.mapNotNull { normalizeCandle(it) }
            } else {
                emptyList()
            }
            if (validFresh.isEmpty()) return validCached
            if (validCached.isEmpty()) return validFresh
            val freshFirstMs = validFresh.first().openTimeMs
            val map = TreeMap<Long, Candle>()
            for (c in validCached) {
                if (c.openTimeMs < freshFirstMs) {
                    map[c.openTimeMs] = c
                }
            }
            for (c in validFresh) {
                map[c.openTimeMs] = c
            }
            return map.values.toList()
        }

        fun resampleCandles(
            baseCandles: List<Candle>,
            targetMs: Long,
            baseMs: Long,
            nowMs: Long = System.currentTimeMillis()
        ): List<Candle> {
            if (baseCandles.isEmpty() || targetMs <= baseMs || targetMs <= 0L) return baseCandles
            val deduped = TreeMap<Long, Candle>()
            for (raw in baseCandles) {
                val c = normalizeCandle(raw) ?: continue
                deduped[c.openTimeMs] = c
            }
            if (deduped.isEmpty()) return emptyList()
            val buckets = TreeMap<Long, Candle>()
            for (c in deduped.values) {
                val bucketMs = alignBucketStartMs(c.openTimeMs, targetMs)
                val endMs = bucketMs + targetMs
                val closedByClock = endMs <= nowMs
                val closedByTailBar = c.isConfirmed && (c.openTimeMs + baseMs >= endMs)
                val prev = buckets[bucketMs]
                if (prev == null) {
                    buckets[bucketMs] = c.copy(
                        openTimeMs = bucketMs,
                        isConfirmed = closedByClock || closedByTailBar
                    )
                } else {
                    buckets[bucketMs] = prev.copy(
                        high = maxOf(prev.high, c.high),
                        low = minOf(prev.low, c.low),
                        close = c.close,
                        volume = prev.volume + c.volume,
                        isConfirmed = closedByClock || closedByTailBar
                    )
                }
            }
            return buckets.values.toList()
        }
    }

    private val memoryCandleCache: MutableMap<String, List<Candle>> = Collections.synchronizedMap(
        object : LinkedHashMap<String, List<Candle>>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Candle>>?): Boolean {
                return size > 28
            }
        }
    )

    private fun cacheKey(providerId: String, symbol: String, timeframeCode: String): String =
        "${providerId}_${symbol.uppercase()}_${timeframeCode.lowercase()}"

    fun peekCachedCandles(providerId: String, symbol: String, timeframeCode: String): List<Candle>? =
        memoryCandleCache[cacheKey(providerId, symbol, timeframeCode)]?.takeIf { it.isNotEmpty() }

    private fun putMemoryCache(providerId: String, symbol: String, timeframeCode: String, candles: List<Candle>) {
        if (candles.isNotEmpty()) {
            memoryCandleCache[cacheKey(providerId, symbol, timeframeCode)] = candles
        }
    }

    private val staticAdapters: Map<String, ExchangeAdapter> = mapOf(
        ExchangeId.BITGET_FUTURES.id to BitgetAdapter(),
        ExchangeId.BITUNIX_FUTURES.id to BitunixAdapter(),
        ExchangeId.BYBIT_LINEAR.id to BybitAdapter(),
        ExchangeId.BINANCE_SPOT.id to BinanceSpotAdapter(),
        ExchangeId.OKX_SWAP.id to OkxSwapAdapter(),
        ExchangeId.COINBASE.id to CoinbaseAdapter(),
        ExchangeId.INDICES.id to IndexAdapter(),
        "KRAKEN" to KrakenAdapter(),
        "KUCOIN" to KuCoinAdapter(),
        "MEXC" to MexcAdapter(),
        "GATE_IO" to GateIoAdapter(),
        "BINGX" to BingXAdapter()
    )

    private suspend fun credentialsFor(providerId: String): Pair<Map<String, String>, Boolean> {
        val conn = apiConnectionDao?.getById(providerId) ?: return emptyMap<String, String>() to false
        val map = LocalCredentialCrypto.decryptMap(conn.encryptedPayload)
        val isDemo = conn.environment.equals("DEMO", ignoreCase = true)
        return map to isDemo
    }

    private suspend fun resolveAdapter(providerId: String): ExchangeAdapter {
        staticAdapters[providerId]?.let { return it }
        val custom = customProviderDao?.getById(providerId)
        if (custom != null) {
            val (creds, _) = credentialsFor(providerId)
            return DynamicRestExchangeAdapter(custom) { creds }
        }
        return when (providerId) {
            "SIMPLEFX" -> {
                val (creds, isDemo) = credentialsFor("SIMPLEFX")
                SimpleFxAdapter(
                    credsProvider = { creds },
                    isDemoProvider = { isDemo }
                )
            }
            "OANDA_V20" -> {
                val (creds, isDemo) = credentialsFor("OANDA_V20")
                OandaAdapter(
                    credsProvider = { creds },
                    isDemoProvider = { isDemo }
                )
            }
            "TWELVE_DATA" -> {
                val (creds, _) = credentialsFor("TWELVE_DATA")
                TwelveDataAdapter(credsProvider = { creds })
            }
            "FINNHUB" -> {
                val (creds, _) = credentialsFor("FINNHUB")
                FinnhubAdapter(credsProvider = { creds })
            }
            "ALPHA_VANTAGE" -> {
                val (creds, _) = credentialsFor("ALPHA_VANTAGE")
                AlphaVantageAdapter(credsProvider = { creds })
            }
            ExchangeId.ALPACA.id -> {
                val (creds, isDemo) = credentialsFor(ExchangeId.ALPACA.id)
                AlpacaAdapter(credsProvider = { creds }, isDemoProvider = { isDemo })
            }
            else -> staticAdapters.getValue(ExchangeId.BITGET_FUTURES.id)
        }
    }

    suspend fun getCachedCandles(
        providerId: String,
        symbol: String,
        timeframe: Timeframe
    ): List<Candle> = getCachedCandles(providerId, symbol, timeframe.code)

    suspend fun getCachedCandles(
        providerId: String,
        symbol: String,
        timeframeCode: String
    ): List<Candle> = withContext(Dispatchers.IO) {
        val mem = memoryCandleCache[cacheKey(providerId, symbol, timeframeCode)]
        if (!mem.isNullOrEmpty()) return@withContext mem
        val loaded = candleDao.getCandles(providerId, symbol, timeframeCode).map {
            Candle(it.openTimeMs, it.open, it.high, it.low, it.close, it.volume, it.isConfirmed)
        }
        if (loaded.isNotEmpty()) {
            putMemoryCache(providerId, symbol, timeframeCode, loaded)
        }
        loaded
    }

    suspend fun getCachedCandleCount(): Int = withContext(Dispatchers.IO) {
        candleDao.getCandleCount()
    }

    suspend fun loadH1Companion(
        providerId: String,
        symbol: String,
        needsH1: Boolean
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (!needsH1) return@withContext emptyList()
        runCatching {
            val cached = getCachedCandles(providerId, symbol, Timeframe.H1)
            if (cached.size >= 400) return@runCatching cached
            val h1Limit = if (providerId == "SIMPLEFX") 500 else 600
            val page = resolveAdapter(providerId).fetchCandlesPage(symbol, Timeframe.H1, limit = h1Limit, endTimeMs = null)
            if (page.isNotEmpty()) persistCandles(providerId, symbol, Timeframe.H1.code, page)
            page.ifEmpty { cached }
        }.getOrElse { getCachedCandles(providerId, symbol, Timeframe.H1) }
    }

    suspend fun fetchLatestCandlesSnapshot(
        providerId: String,
        symbol: String,
        timeframe: Timeframe = Timeframe.M5,
        limit: Int = 120
    ): List<Candle> = fetchLatestCandlesSnapshot(
        providerId = providerId,
        symbol = symbol,
        timeframeCode = timeframe.code,
        timeframeMs = timeframe.ms,
        limit = limit
    )

    suspend fun fetchLatestCandlesSnapshot(
        providerId: String,
        symbol: String,
        timeframeCode: String,
        timeframeMs: Long,
        limit: Int = 120
    ): List<Candle> = withContext(Dispatchers.IO) {
        val canonicalCode = timeframeCode.lowercase()
        if (canonicalCode in NATIVE_BASE_CODES) {
            val tf = Timeframe.fromCode(canonicalCode)
            val cached = getCachedCandles(providerId, symbol, tf.code)
            runCatching {
                val page = resolveAdapter(providerId).fetchCandlesPage(symbol, tf, limit = limit, endTimeMs = null)
                if (page.isNotEmpty()) {
                    val merged = TreeMap<Long, Candle>()
                    cached.forEach { merged[it.openTimeMs] = it }
                    page.forEach { merged[it.openTimeMs] = it }
                    persistIncrementalCandles(providerId, symbol, tf.code, page)
                    merged.values.toList()
                } else {
                    cached
                }
            }.getOrElse { cached }
        } else {
            val targetMinutes = (timeframeMs / 60_000L).toInt().coerceAtLeast(1)
            val baseTf = resolveBaseTimeframeFor(targetMinutes)
            val ratio = (timeframeMs / baseTf.ms).coerceAtLeast(1L)
            val baseLimit = (limit.toLong() * ratio).coerceIn(limit.toLong(), 1500L).toInt()
            val cached = getCachedCandles(providerId, symbol, timeframeCode)
            runCatching {
                val basePage = resolveAdapter(providerId).fetchCandlesPage(symbol, baseTf, limit = baseLimit, endTimeMs = null)
                if (basePage.isNotEmpty()) {
                    val resampled = resampleCandles(basePage, timeframeMs, baseTf.ms)
                    val merged = mergeWithValidOlderCache(cached, resampled, timeframeMs)
                    if (merged.isNotEmpty()) {
                        putMemoryCache(providerId, symbol, timeframeCode, merged)
                    }
                    persistIncrementalCandles(providerId, symbol, timeframeCode, resampled)
                    merged
                } else {
                    cached.takeIf { isSeriesConsistentWithTimeframe(it, timeframeMs) }.orEmpty()
                }
            }.getOrElse { cached.takeIf { isSeriesConsistentWithTimeframe(it, timeframeMs) }.orEmpty() }
        }
    }

    fun observeMarketStream(
        providerId: String,
        symbol: String,
        assetClass: AssetClass,
        timeframe: Timeframe,
        preferRestPolling: Boolean,
        targetCount: Int = 3200
    ): Flow<MarketStreamUpdate> = observeMarketStream(
        providerId = providerId,
        symbol = symbol,
        assetClass = assetClass,
        timeframeCode = timeframe.code,
        timeframeMs = timeframe.ms,
        preferRestPolling = preferRestPolling,
        targetCount = targetCount
    )

    fun observeMarketStream(
        providerId: String,
        symbol: String,
        assetClass: AssetClass,
        timeframeCode: String,
        timeframeMs: Long,
        preferRestPolling: Boolean,
        targetCount: Int = 3200
    ): Flow<MarketStreamUpdate> {
        val canonical = resolveTimeframeSpec(timeframeCode)
        if (canonical.code.lowercase() in NATIVE_BASE_CODES) {
            return observeNativeMarketStream(
                providerId = providerId,
                symbol = symbol,
                assetClass = assetClass,
                timeframe = Timeframe.fromCode(canonical.code),
                preferRestPolling = preferRestPolling,
                targetCount = targetCount
            )
        }
        val baseTf = resolveBaseTimeframeFor(canonical.minutes)
        val ratio = (canonical.ms / baseTf.ms).coerceAtLeast(1L)
        // Cap initial custom-TF base fetch to keep uncached switches fast; users can scroll left for older history.
        val baseTargetCount = (targetCount.toLong() * ratio).coerceIn(300L, 4_500L).toInt()
        return flow {
            val needsH1 = assetClass == AssetClass.INDEX
            val rawCachedDerived = getCachedCandles(providerId, symbol, canonical.code)
            val cachedDerived = if (isSeriesConsistentWithTimeframe(rawCachedDerived, canonical.ms)) {
                rawCachedDerived
            } else {
                // Drop poisoned cache (e.g., wrong interval bars previously saved under this TF code)
                emptyList()
            }
            val cachedH1 = if (needsH1) getCachedCandles(providerId, symbol, Timeframe.H1.code) else emptyList()
            if (cachedDerived.isNotEmpty()) {
                emit(MarketStreamUpdate(cachedDerived, cachedH1, StreamHealth.LOADING))
            }
            var persistedFullDerived = false
            var lastPersistMs = 0L
            observeNativeMarketStream(
                providerId = providerId,
                symbol = symbol,
                assetClass = assetClass,
                timeframe = baseTf,
                preferRestPolling = preferRestPolling,
                targetCount = baseTargetCount
            ).collect { update ->
                val resampled = resampleCandles(update.candles, canonical.ms, baseTf.ms)
                val finalSeries = mergeWithValidOlderCache(cachedDerived, resampled, canonical.ms)
                putMemoryCache(providerId, symbol, canonical.code, finalSeries)
                emit(
                    MarketStreamUpdate(
                        candles = finalSeries,
                        h1Candles = update.h1Candles,
                        health = update.health,
                        errorMessage = update.errorMessage
                    )
                )
                val nowMs = System.currentTimeMillis()
                if (resampled.isNotEmpty()) {
                    if (!persistedFullDerived && update.health != StreamHealth.LOADING) {
                        persistCandles(providerId, symbol, canonical.code, finalSeries)
                        persistedFullDerived = true
                        lastPersistMs = nowMs
                    } else if (nowMs - lastPersistMs >= 8_000L) {
                        persistIncrementalCandles(providerId, symbol, canonical.code, resampled.takeLast(4))
                        lastPersistMs = nowMs
                    }
                }
            }
        }.flowOn(Dispatchers.IO)
    }

    private fun observeNativeMarketStream(
        providerId: String,
        symbol: String,
        assetClass: AssetClass,
        timeframe: Timeframe,
        preferRestPolling: Boolean,
        targetCount: Int = 3200
    ): Flow<MarketStreamUpdate> = flow {
        val adapter = resolveAdapter(providerId)
        val needsH1 = assetClass == AssetClass.INDEX
        val rawCached = getCachedCandles(providerId, symbol, timeframe.code)
        val cached = if (isSeriesConsistentWithTimeframe(rawCached, timeframe.ms)) {
            rawCached.mapNotNull { normalizeCandle(it) }
        } else {
            emptyList()
        }
        val cachedNewestMs = cached.lastOrNull()?.openTimeMs
        val cachedH1 = when {
            !needsH1 -> emptyList()
            timeframe == Timeframe.H1 -> cached
            else -> getCachedCandles(providerId, symbol, Timeframe.H1.code)
        }
        if (cached.isNotEmpty()) {
            emit(MarketStreamUpdate(cached, cachedH1, StreamHealth.LOADING))
        }

        val candlesMap = TreeMap<Long, Candle>()
        cached.forEach { candlesMap[it.openTimeMs] = it }

        var h1Bars = cachedH1
        val pageSize = when (providerId) {
            ExchangeId.INDICES.id, "TWELVE_DATA", "FINNHUB", "ALPHA_VANTAGE" -> targetCount.coerceAtMost(5000)
            ExchangeId.BINANCE_SPOT.id, ExchangeId.BYBIT_LINEAR.id, ExchangeId.ALPACA.id, "MEXC", "GATE_IO", "BINGX", "KUCOIN" -> 1000
            "OANDA_V20" -> 1500
            "SIMPLEFX" -> 500
            "KRAKEN" -> 720
            ExchangeId.OKX_SWAP.id, ExchangeId.COINBASE.id -> 300
            else -> 200
        }

        val freshMerged = TreeMap<Long, Candle>()
        try {
            val firstPage = adapter.fetchCandlesPage(symbol, timeframe, limit = pageSize, endTimeMs = null)
            if (firstPage.isNotEmpty()) {
                for (raw in firstPage) {
                    val c = normalizeCandle(raw) ?: continue
                    freshMerged[c.openTimeMs] = c
                    candlesMap[c.openTimeMs] = c
                }
            }
            val snapshot = candlesMap.values.toList()
            if (snapshot.isNotEmpty()) {
                putMemoryCache(providerId, symbol, timeframe.code, snapshot)
            }
            if (needsH1 && timeframe == Timeframe.H1) {
                h1Bars = snapshot
            } else if (needsH1 && h1Bars.isEmpty()) {
                h1Bars = loadH1Companion(providerId, symbol, needsH1 = true)
            }
            // Emit immediately so chart + indicators appear before SQLite upsert/trim completes
            emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.LOADING))
            if (firstPage.isNotEmpty()) {
                persistIncrementalCandles(providerId, symbol, timeframe.code, firstPage)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            if (candlesMap.isEmpty()) {
                emit(MarketStreamUpdate(emptyList(), emptyList(), StreamHealth.ERROR, e.message))
                return@flow
            } else {
                emit(MarketStreamUpdate(candlesMap.values.toList(), h1Bars, StreamHealth.CACHED_OFFLINE, e.message))
            }
        }

        val supportsBackwardPagination = providerId !in setOf(
            ExchangeId.INDICES.id, "KRAKEN", "ALPHA_VANTAGE", "TWELVE_DATA"
        )
        val hasMarketWeekends = providerId in setOf("SIMPLEFX", "OANDA_V20", "FINNHUB", ExchangeId.ALPACA.id)

        // Step A: Forward bridge (if cached bars exist and there's a gap between cachedNewestMs and firstPage oldest)
        if (supportsBackwardPagination && cachedNewestMs != null) {
            var bridgeCursor = freshMerged.firstKeyOrNull()?.minus(1L)
            var bridgePages = 0
            while (currentCoroutineContext().isActive &&
                bridgeCursor != null &&
                bridgeCursor > cachedNewestMs &&
                bridgePages < 12
            ) {
                val page = try {
                    adapter.fetchCandlesPage(symbol, timeframe, pageSize, bridgeCursor)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    break
                }
                if (page.isEmpty()) {
                    if (hasMarketWeekends) {
                        bridgeCursor -= pageSize.toLong() * timeframe.ms
                        bridgePages++
                        continue
                    } else {
                        break
                    }
                }
                for (c in page) {
                    freshMerged[c.openTimeMs] = c
                    candlesMap[c.openTimeMs] = c
                }
                val oldestInPage = page.first().openTimeMs
                val nextCursor = oldestInPage - 1L
                if (nextCursor >= bridgeCursor) break
                bridgeCursor = nextCursor
                bridgePages++
                delay(45L)
            }
            if (freshMerged.isNotEmpty()) {
                persistCandles(providerId, symbol, timeframe.code, freshMerged.values.toList())
            }
        }

        // Step B: Deep backward backfill starting below the oldest cached/loaded candle
        // (or stepping back past weekend/after-hours closures when firstPage returned empty)
        if (supportsBackwardPagination && candlesMap.size < targetCount) {
            var endCursor = candlesMap.firstKeyOrNull()?.minus(1L)
                ?: if (hasMarketWeekends) {
                    System.currentTimeMillis() - (pageSize.toLong() * timeframe.ms) - 1L
                } else {
                    null
                }
            var pages = 0
            val maxPages = ((targetCount - candlesMap.size) / pageSize.coerceAtLeast(100)) + 16
            val maxConsecutiveEmpty = when {
                hasMarketWeekends && timeframe.ms <= Timeframe.M5.ms -> 12
                hasMarketWeekends -> 8
                else -> 2
            }
            var consecutiveEmpty = 0

            while (currentCoroutineContext().isActive &&
                candlesMap.size < targetCount &&
                pages < maxPages &&
                consecutiveEmpty < maxConsecutiveEmpty &&
                endCursor != null &&
                endCursor > 0L
            ) {
                val hadBarsBeforePage = candlesMap.isNotEmpty()
                val page = try {
                    adapter.fetchCandlesPage(symbol, timeframe, pageSize, endCursor)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    break
                }

                if (page.isEmpty()) {
                    consecutiveEmpty++
                    if (hasMarketWeekends) {
                        endCursor -= pageSize.toLong() * timeframe.ms
                        pages++
                        delay(45L)
                        continue
                    } else {
                        break
                    }
                }

                var added = 0
                for (c in page) {
                    if (!candlesMap.containsKey(c.openTimeMs)) added++
                    candlesMap[c.openTimeMs] = c
                }
                val pageOldest = page.first().openTimeMs
                val nextCursor = pageOldest - 1L
                if (nextCursor >= endCursor) {
                    if (hasMarketWeekends) {
                        endCursor -= pageSize.toLong() * timeframe.ms
                        consecutiveEmpty++
                    } else {
                        break
                    }
                } else {
                    endCursor = nextCursor
                    consecutiveEmpty = if (added == 0) consecutiveEmpty + 1 else 0
                }
                pages++

                if (added > 0 && (!hadBarsBeforePage || pages % 3 == 0)) {
                    val snapshot = candlesMap.values.toList()
                    putMemoryCache(providerId, symbol, timeframe.code, snapshot)
                    if (needsH1 && timeframe == Timeframe.H1) {
                        h1Bars = snapshot
                    }
                    emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.LOADING))
                    persistIncrementalCandles(providerId, symbol, timeframe.code, page)
                }
                delay(30L)
            }
        }

        if (candlesMap.isNotEmpty()) {
            val snapshot = candlesMap.values.toList()
            putMemoryCache(providerId, symbol, timeframe.code, snapshot)
            if (needsH1 && timeframe == Timeframe.H1) {
                h1Bars = snapshot
            }
            emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.POLLING_FALLBACK))
            persistCandles(providerId, symbol, timeframe.code, snapshot)
        } else {
            emit(MarketStreamUpdate(emptyList(), h1Bars, StreamHealth.POLLING_FALLBACK))
        }

        val wsSupported = providerId in setOf(
            ExchangeId.BITGET_FUTURES.id,
            ExchangeId.BITUNIX_FUTURES.id,
            ExchangeId.BYBIT_LINEAR.id,
            ExchangeId.BINANCE_SPOT.id,
            ExchangeId.OKX_SWAP.id,
            ExchangeId.COINBASE.id,
            "SIMPLEFX",
            "KRAKEN"
        )
        var usePolling = preferRestPolling || !wsSupported
        var wsFailures = 0

        var lastWsPersistMs = System.currentTimeMillis()
        var lastWsCacheMs = System.currentTimeMillis()
        while (currentCoroutineContext().isActive) {
            if (!usePolling) {
                var hadMessages = false
                try {
                    adapter.streamLiveCandle(symbol, timeframe).collect { rawLiveBar ->
                        val liveBar = normalizeCandle(rawLiveBar) ?: return@collect
                        hadMessages = true
                        wsFailures = 0
                        val prevLast = candlesMap.lastEntry()?.value
                        // Ignore stale out-of-order WS frames older than the previous candle.
                        if (prevLast != null && liveBar.openTimeMs < prevLast.openTimeMs - timeframe.ms) {
                            return@collect
                        }
                        val confirmedPrev = if (prevLast != null && liveBar.openTimeMs > prevLast.openTimeMs) {
                            prevLast.copy(isConfirmed = true).also {
                                candlesMap[prevLast.openTimeMs] = it
                            }
                        } else {
                            null
                        }
                        val mergedBar = if (prevLast != null &&
                            liveBar.openTimeMs == prevLast.openTimeMs &&
                            (providerId == "SIMPLEFX" || providerId == ExchangeId.COINBASE.id)
                        ) {
                            val nextHigh = maxOf(prevLast.high, liveBar.high, liveBar.close)
                            val nextLow = minOf(prevLast.low, liveBar.low, liveBar.close)
                            val nextVol = if (providerId == ExchangeId.COINBASE.id) {
                                maxOf(prevLast.volume, liveBar.volume)
                            } else {
                                prevLast.volume
                            }
                            prevLast.copy(
                                high = nextHigh,
                                low = nextLow,
                                close = liveBar.close,
                                volume = nextVol,
                                isConfirmed = false
                            )
                        } else {
                            liveBar
                        }
                        val existing = candlesMap[mergedBar.openTimeMs]
                        val changed = confirmedPrev != null || existing != mergedBar
                        if (changed) {
                            candlesMap[mergedBar.openTimeMs] = mergedBar
                            val nowMs = System.currentTimeMillis()
                            if (confirmedPrev != null) {
                                persistIncrementalCandles(providerId, symbol, timeframe.code, listOf(confirmedPrev, mergedBar))
                                lastWsPersistMs = nowMs
                            } else if (nowMs - lastWsPersistMs >= 12_000L) {
                                persistIncrementalCandles(providerId, symbol, timeframe.code, listOf(mergedBar))
                                lastWsPersistMs = nowMs
                            }
                            val snapshot = candlesMap.values.toList()
                            if (confirmedPrev != null || nowMs - lastWsCacheMs >= 2_000L) {
                                putMemoryCache(providerId, symbol, timeframe.code, snapshot)
                                lastWsCacheMs = nowMs
                            }
                            if (needsH1 && timeframe == Timeframe.H1) {
                                h1Bars = snapshot
                            }
                            emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.LIVE_WS))
                        }
                    }
                    wsFailures++
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    wsFailures++
                }
                if (!hadMessages || wsFailures >= 2) {
                    usePolling = true
                } else {
                    delay(1_200L)
                }
            } else {
                val pollDelay = when (providerId) {
                    "TWELVE_DATA", "ALPHA_VANTAGE" -> 12_000L
                    ExchangeId.INDICES.id, "FINNHUB" -> 4_500L
                    ExchangeId.ALPACA.id -> 3_500L
                    else -> 2_000L
                }
                var pollCycles = 0
                val maxPollCyclesBeforeWsRetry = if (!preferRestPolling && wsSupported) 10 else Int.MAX_VALUE
                while (currentCoroutineContext().isActive && pollCycles < maxPollCyclesBeforeWsRetry) {
                    pollCycles++
                    try {
                        val latest = adapter.fetchCandlesPage(symbol, timeframe, limit = 25, endTimeMs = null)
                        if (latest.isNotEmpty()) {
                            var changed = false
                            var closedToPersist: MutableList<Candle>? = null
                            for (rawBar in latest) {
                                val bar = normalizeCandle(rawBar) ?: continue
                                val prev = candlesMap[bar.openTimeMs]
                                if (prev != bar) {
                                    candlesMap[bar.openTimeMs] = bar
                                    changed = true
                                    if (bar.isConfirmed && (prev == null || !prev.isConfirmed)) {
                                        if (closedToPersist == null) closedToPersist = ArrayList(4)
                                        closedToPersist.add(bar)
                                    }
                                }
                            }
                            if (closedToPersist != null) {
                                persistIncrementalCandles(providerId, symbol, timeframe.code, closedToPersist)
                            }
                            if (changed) {
                                val snapshot = candlesMap.values.toList()
                                putMemoryCache(providerId, symbol, timeframe.code, snapshot)
                                if (needsH1 && timeframe == Timeframe.H1) {
                                    h1Bars = snapshot
                                }
                                emit(
                                    MarketStreamUpdate(
                                        snapshot,
                                        h1Bars,
                                        StreamHealth.POLLING_FALLBACK
                                    )
                                )
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        emit(
                            MarketStreamUpdate(
                                candlesMap.values.toList(),
                                h1Bars,
                                StreamHealth.CACHED_OFFLINE,
                                e.message
                            )
                        )
                    }
                    delay(pollDelay)
                }
                if (!preferRestPolling && wsSupported) {
                    usePolling = false
                    wsFailures = 0
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun loadOlderHistoryPage(
        providerId: String,
        symbol: String,
        timeframeCode: String,
        timeframeMs: Long,
        oldestLoadedMs: Long
    ): List<Candle> = withContext(Dispatchers.IO) {
        val nativeTf = Timeframe.findByCodeOrNull(timeframeCode)
        if (nativeTf != null && timeframeCode.lowercase() in NATIVE_BASE_CODES) {
            return@withContext loadNativeOlderHistoryPage(providerId, symbol, nativeTf, oldestLoadedMs)
        }
        val baseTf = resolveBaseTimeframeFor((timeframeMs / 60_000L).toInt().coerceAtLeast(1))
        val ratio = (timeframeMs / baseTf.ms).coerceAtLeast(1L).coerceIn(1L, 6L).toInt()
        val collectedBase = TreeMap<Long, Candle>()
        var cursor = oldestLoadedMs
        for (step in 0 until ratio) {
            val basePage = loadNativeOlderHistoryPage(providerId, symbol, baseTf, cursor)
            if (basePage.isEmpty()) break
            basePage.forEach { collectedBase[it.openTimeMs] = it }
            val earliest = basePage.first().openTimeMs
            if (earliest >= cursor) break
            cursor = earliest
        }
        if (collectedBase.isEmpty()) return@withContext emptyList()
        val resampled = resampleCandles(collectedBase.values.toList(), timeframeMs, baseTf.ms)
            .filter { it.openTimeMs < oldestLoadedMs }
        if (resampled.isNotEmpty()) {
            persistCandles(providerId, symbol, timeframeCode, resampled)
        }
        resampled
    }

    suspend fun loadOlderHistoryPage(
        providerId: String,
        symbol: String,
        timeframe: Timeframe,
        oldestLoadedMs: Long
    ): List<Candle> = loadOlderHistoryPage(providerId, symbol, timeframe.code, timeframe.ms, oldestLoadedMs)

    private suspend fun loadNativeOlderHistoryPage(
        providerId: String,
        symbol: String,
        timeframe: Timeframe,
        oldestLoadedMs: Long
    ): List<Candle> = withContext(Dispatchers.IO) {
        val supportsBackward = providerId !in setOf(
            ExchangeId.INDICES.id, "KRAKEN", "ALPHA_VANTAGE", "TWELVE_DATA"
        )
        if (!supportsBackward) return@withContext emptyList()
        val adapter = resolveAdapter(providerId)
        val pageSize = when (providerId) {
            ExchangeId.BINANCE_SPOT.id, ExchangeId.BYBIT_LINEAR.id, ExchangeId.ALPACA.id, "MEXC", "GATE_IO", "BINGX", "KUCOIN", "OANDA_V20" -> 1000
            "SIMPLEFX" -> 500
            ExchangeId.OKX_SWAP.id, ExchangeId.COINBASE.id -> 300
            else -> 200
        }
        val hasWeekends = providerId in setOf("SIMPLEFX", "OANDA_V20", "FINNHUB", ExchangeId.ALPACA.id)
        val collected = TreeMap<Long, Candle>()
        var cursor = oldestLoadedMs - 1L
        var emptySteps = 0
        val maxAttempts = if (hasWeekends) 8 else 3
        val maxEmpty = if (hasWeekends) 6 else 1
        for (attempt in 0 until maxAttempts) {
            if (cursor <= 0L) break
            val page = runCatching {
                adapter.fetchCandlesPage(symbol, timeframe, pageSize, cursor)
            }.getOrDefault(emptyList())
            if (page.isEmpty()) {
                emptySteps++
                if (hasWeekends && emptySteps < maxEmpty) {
                    cursor -= pageSize.toLong() * timeframe.ms
                    continue
                }
                break
            }
            page.forEach { c ->
                if (c.openTimeMs < oldestLoadedMs) collected[c.openTimeMs] = c
            }
            val next = page.first().openTimeMs - 1L
            if (next >= cursor) break
            cursor = next
            if (collected.size >= pageSize) break
        }
        if (collected.isNotEmpty()) {
            persistCandles(providerId, symbol, timeframe.code, collected.values.toList())
        }
        collected.values.toList()
    }

    suspend fun prefetchCompanionTimeframes(
        providerId: String,
        symbol: String,
        activeTimeframeCode: String,
        preferredCodes: Collection<String> = emptyList()
    ) = withContext(Dispatchers.IO) {
        val adapter = runCatching { resolveAdapter(providerId) }.getOrNull() ?: return@withContext
        // Only prefetch native base intervals (1m, 5m, 15m, 1h, 4h, 1d).
        // Derived intervals like 30m, 2h, 3d, 1w must NEVER be fetched directly into cache
        // because some exchanges/adapters lack them or return fallback intervals.
        val preferredBases = preferredCodes.mapNotNull { raw ->
            val spec = resolveTimeframeSpec(raw)
            if (spec.code.lowercase() in NATIVE_BASE_CODES) {
                Timeframe.findByCodeOrNull(spec.code)
            } else {
                resolveBaseTimeframeFor(spec.minutes)
            }
        }
        val activeBase = resolveTimeframeSpec(activeTimeframeCode).let { spec ->
            if (spec.code.lowercase() in NATIVE_BASE_CODES) spec.code.lowercase()
            else resolveBaseTimeframeFor(spec.minutes).code.lowercase()
        }
        val defaults = listOf(Timeframe.M15, Timeframe.H1, Timeframe.H4, Timeframe.D1, Timeframe.M5, Timeframe.M1)
        val companions = (preferredBases + defaults)
            .distinctBy { it.code.lowercase() }
            .filter { it.code.lowercase() in NATIVE_BASE_CODES && it.code.lowercase() != activeBase }
        for (tf in companions) {
            if (!currentCoroutineContext().isActive) break
            val existing = getCachedCandles(providerId, symbol, tf.code)
            if (existing.size >= 200 && isSeriesConsistentWithTimeframe(existing, tf.ms)) {
                putMemoryCache(providerId, symbol, tf.code, existing)
                continue
            }
            runCatching {
                val page = adapter.fetchCandlesPage(symbol, tf, limit = 500, endTimeMs = null)
                    .mapNotNull { normalizeCandle(it) }
                if (page.isNotEmpty() && isSeriesConsistentWithTimeframe(page, tf.ms)) {
                    putMemoryCache(providerId, symbol, tf.code, page)
                    persistCandles(providerId, symbol, tf.code, page)
                }
            }
            delay(120L)
        }
    }

    suspend fun prefetchCompanionTimeframes(
        providerId: String,
        symbol: String,
        activeTimeframe: Timeframe
    ) = prefetchCompanionTimeframes(providerId, symbol, activeTimeframe.code)

    private suspend fun persistIncrementalCandles(
        providerId: String,
        symbol: String,
        timeframeCode: String,
        candles: List<Candle>
    ) {
        if (candles.isEmpty()) return
        candleDao.upsertCandles(candles.toEntities(providerId, symbol, timeframeCode))
    }

    private suspend fun persistCandles(
        providerId: String,
        symbol: String,
        timeframeCode: String,
        candles: List<Candle>
    ) {
        if (candles.isEmpty()) return
        candleDao.upsertCandles(candles.toEntities(providerId, symbol, timeframeCode))
        candleDao.trimOldCandles(providerId, symbol, timeframeCode, 25000)
    }

    private fun List<Candle>.toEntities(
        providerId: String,
        symbol: String,
        timeframeCode: String
    ): List<CandleEntity> = map {
        CandleEntity(
            exchange = providerId,
            symbol = symbol,
            timeframe = timeframeCode,
            openTimeMs = it.openTimeMs,
            open = it.open,
            high = it.high,
            low = it.low,
            close = it.close,
            volume = it.volume,
            isConfirmed = it.isConfirmed
        )
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        memoryCandleCache.clear()
        candleDao.clearAllCandles()
    }

    private fun TreeMap<Long, Candle>.firstKeyOrNull(): Long? =
        if (isEmpty()) null else firstKey()
}
