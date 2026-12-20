package com.example.data.network

import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.flow.Flow
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object NetworkClient {
    val httpClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 8
        }
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(12, 2, TimeUnit.MINUTES))
            .dispatcher(dispatcher)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

interface ExchangeAdapter {
    val exchangeId: ExchangeId
    val providerId: String get() = exchangeId.id

    /**
     * Fetch a page of historical candles ending at or before [endTimeMs] (inclusive/exclusive per exchange),
     * returned sorted ascending by openTimeMs.
     */
    suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long? = null
    ): List<Candle>

    /**
     * Opens a live WebSocket stream emitting candle updates for [symbol] and [timeframe].
     * Implementations throw or complete with an error if the socket fails so the repository
     * can transparently fall back to REST polling.
     */
    fun streamLiveCandle(
        symbol: String,
        timeframe: Timeframe
    ): Flow<Candle>
}
