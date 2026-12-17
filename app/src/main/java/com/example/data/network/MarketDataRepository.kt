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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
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
    ): List<Candle> = withContext(Dispatchers.IO) {
        candleDao.getCandles(providerId, symbol, timeframe.code).map {
            Candle(it.openTimeMs, it.open, it.high, it.low, it.close, it.volume, it.isConfirmed)
        }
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
            if (page.isNotEmpty()) persistCandles(providerId, symbol, Timeframe.H1, page)
            page.ifEmpty { cached }
        }.getOrElse { getCachedCandles(providerId, symbol, Timeframe.H1) }
    }

    suspend fun fetchLatestCandlesSnapshot(
        providerId: String,
        symbol: String,
        timeframe: Timeframe = Timeframe.M5,
        limit: Int = 120
    ): List<Candle> = withContext(Dispatchers.IO) {
        val cached = getCachedCandles(providerId, symbol, timeframe)
        runCatching {
            val page = resolveAdapter(providerId).fetchCandlesPage(symbol, timeframe, limit = limit, endTimeMs = null)
            if (page.isNotEmpty()) {
                val merged = TreeMap<Long, Candle>()
                cached.forEach { merged[it.openTimeMs] = it }
                page.forEach { merged[it.openTimeMs] = it }
                persistIncrementalCandles(providerId, symbol, timeframe, page)
                merged.values.toList()
            } else {
                cached
            }
        }.getOrElse { cached }
    }

    fun observeMarketStream(
        providerId: String,
        symbol: String,
        assetClass: AssetClass,
        timeframe: Timeframe,
        preferRestPolling: Boolean,
        targetCount: Int = 3200
    ): Flow<MarketStreamUpdate> = flow {
        val adapter = resolveAdapter(providerId)
        val needsH1 = assetClass == AssetClass.INDEX
        val cached = getCachedCandles(providerId, symbol, timeframe)
        val cachedNewestMs = cached.lastOrNull()?.openTimeMs
        val cachedH1 = when {
            !needsH1 -> emptyList()
            timeframe == Timeframe.H1 -> cached
            else -> getCachedCandles(providerId, symbol, Timeframe.H1)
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
                for (c in firstPage) {
                    freshMerged[c.openTimeMs] = c
                    candlesMap[c.openTimeMs] = c
                }
                persistCandles(providerId, symbol, timeframe, firstPage)
            }
            val snapshot = candlesMap.values.toList()
            if (needsH1 && timeframe == Timeframe.H1) {
                h1Bars = snapshot
            } else if (needsH1 && h1Bars.isEmpty()) {
                h1Bars = loadH1Companion(providerId, symbol, needsH1 = true)
            }
            emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.LOADING))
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
                persistCandles(providerId, symbol, timeframe, freshMerged.values.toList())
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

                if (added > 0 && (!hadBarsBeforePage || pages % 2 == 0)) {
                    persistCandles(providerId, symbol, timeframe, page)
                    val snapshot = candlesMap.values.toList()
                    if (needsH1 && timeframe == Timeframe.H1) {
                        h1Bars = snapshot
                    }
                    emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.LOADING))
                }
                delay(45L)
            }
        }

        if (candlesMap.isNotEmpty()) {
            val snapshot = candlesMap.values.toList()
            persistCandles(providerId, symbol, timeframe, snapshot)
            if (needsH1 && timeframe == Timeframe.H1) {
                h1Bars = snapshot
            }
            emit(MarketStreamUpdate(snapshot, h1Bars, StreamHealth.POLLING_FALLBACK))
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
        while (currentCoroutineContext().isActive) {
            if (!usePolling) {
                var hadMessages = false
                try {
                    adapter.streamLiveCandle(symbol, timeframe).collect { liveBar ->
                        hadMessages = true
                        wsFailures = 0
                        val prevLast = candlesMap.lastEntry()?.value
                        val confirmedPrev = if (prevLast != null && liveBar.openTimeMs > prevLast.openTimeMs) {
                            prevLast.copy(isConfirmed = true).also {
                                candlesMap[prevLast.openTimeMs] = it
                            }
                        } else {
                            null
                        }
                        val mergedBar = if (prevLast != null && liveBar.openTimeMs == prevLast.openTimeMs && providerId == "SIMPLEFX") {
                            prevLast.copy(
                                high = maxOf(prevLast.high, liveBar.close),
                                low = minOf(prevLast.low, liveBar.close),
                                close = liveBar.close,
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
                                persistIncrementalCandles(providerId, symbol, timeframe, listOf(confirmedPrev, mergedBar))
                                lastWsPersistMs = nowMs
                            } else if (nowMs - lastWsPersistMs >= 12_000L) {
                                persistIncrementalCandles(providerId, symbol, timeframe, listOf(mergedBar))
                                lastWsPersistMs = nowMs
                            }
                            val snapshot = candlesMap.values.toList()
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
                while (currentCoroutineContext().isActive) {
                    try {
                        val latest = adapter.fetchCandlesPage(symbol, timeframe, limit = 25, endTimeMs = null)
                        if (latest.isNotEmpty()) {
                            var changed = false
                            var closedToPersist: MutableList<Candle>? = null
                            for (bar in latest) {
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
                                persistIncrementalCandles(providerId, symbol, timeframe, closedToPersist)
                            }
                            if (changed) {
                                val snapshot = candlesMap.values.toList()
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
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun loadOlderHistoryPage(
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
            persistCandles(providerId, symbol, timeframe, collected.values.toList())
        }
        collected.values.toList()
    }

    suspend fun prefetchCompanionTimeframes(
        providerId: String,
        symbol: String,
        activeTimeframe: Timeframe
    ) = withContext(Dispatchers.IO) {
        val adapter = runCatching { resolveAdapter(providerId) }.getOrNull() ?: return@withContext
        val companions = listOf(Timeframe.M15, Timeframe.H1, Timeframe.H4, Timeframe.D1, Timeframe.M5, Timeframe.M1)
            .filter { it != activeTimeframe }
        for (tf in companions) {
            if (!currentCoroutineContext().isActive) break
            val existing = getCachedCandles(providerId, symbol, tf)
            if (existing.size >= 250) continue
            runCatching {
                val page = adapter.fetchCandlesPage(symbol, tf, limit = 500, endTimeMs = null)
                if (page.isNotEmpty()) {
                    persistCandles(providerId, symbol, tf, page)
                }
            }
            delay(180L)
        }
    }

    private suspend fun persistIncrementalCandles(
        providerId: String,
        symbol: String,
        timeframe: Timeframe,
        candles: List<Candle>
    ) {
        if (candles.isEmpty()) return
        candleDao.upsertCandles(candles.toEntities(providerId, symbol, timeframe))
    }

    private suspend fun persistCandles(
        providerId: String,
        symbol: String,
        timeframe: Timeframe,
        candles: List<Candle>
    ) {
        if (candles.isEmpty()) return
        candleDao.upsertCandles(candles.toEntities(providerId, symbol, timeframe))
        candleDao.trimOldCandles(providerId, symbol, timeframe.code, 25000)
    }

    private fun List<Candle>.toEntities(
        providerId: String,
        symbol: String,
        timeframe: Timeframe
    ): List<CandleEntity> = map {
        CandleEntity(
            exchange = providerId,
            symbol = symbol,
            timeframe = timeframe.code,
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
        candleDao.clearAllCandles()
    }

    private fun TreeMap<Long, Candle>.firstKeyOrNull(): Long? =
        if (isEmpty()) null else firstKey()
}
