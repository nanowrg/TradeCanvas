package com.example.model

enum class ExchangeId(
    val id: String,
    val displayName: String,
    val shortName: String
) {
    BITGET_FUTURES("BITGET_FUTURES", "Bitget Futures", "Bitget"),
    BITUNIX_FUTURES("BITUNIX_FUTURES", "Bitunix Futures", "Bitunix"),
    BYBIT_LINEAR("BYBIT_LINEAR", "Bybit Perp", "Bybit"),
    BINANCE_SPOT("BINANCE_SPOT", "Binance Spot", "Binance"),
    OKX_SWAP("OKX_SWAP", "OKX Swap", "OKX"),
    COINBASE("COINBASE", "Coinbase Exchange", "Coinbase"),
    ALPACA("ALPACA", "Alpaca Markets", "Alpaca"),
    INDICES("INDICES", "Global Indices", "Índices");

    companion object {
        fun fromId(id: String): ExchangeId = when (id) {
            "BITGET_SPOT" -> BITGET_FUTURES
            "BINANCE_FUTURES" -> BINANCE_SPOT
            else -> entries.firstOrNull { it.id == id } ?: BITGET_FUTURES
        }
    }
}

enum class Timeframe(
    val code: String,
    val label: String,
    val minutes: Int,
    val ms: Long
) {
    M1("1m", "1m", 1, 60_000L),
    M5("5m", "5m", 5, 300_000L),
    M15("15m", "15m", 15, 900_000L),
    H1("1h", "1h", 60, 3_600_000L),
    H4("4h", "4h", 240, 14_400_000L),
    D1("1d", "1D", 1440, 86_400_000L);

    companion object {
        fun fromCode(code: String): Timeframe =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: M5
    }
}

enum class AssetClass {
    CRYPTO,
    GOLD,
    INDEX,
    FOREX,
    STOCK
}

enum class ChartType(val code: String) {
    CANDLES("CANDLES"),
    HOLLOW_CANDLES("HOLLOW_CANDLES"),
    HEIKIN_ASHI("HEIKIN_ASHI"),
    OHLC_BARS("OHLC_BARS"),
    HIGH_LOW("HIGH_LOW"),
    COLUMNS("COLUMNS"),
    LINE("LINE"),
    LINE_MARKERS("LINE_MARKERS"),
    STEP_LINE("STEP_LINE"),
    AREA("AREA"),
    HLC_AREA("HLC_AREA"),
    BASELINE("BASELINE"),
    VOLUME_CANDLES("VOLUME_CANDLES"),
    RENKO("RENKO"),
    KAGI("KAGI"),
    LINE_BREAK("LINE_BREAK"),
    POINT_FIGURE("POINT_FIGURE"),
    RANGE_BARS("RANGE_BARS");

    val supportsBoxConfig: Boolean
        get() = this == RENKO || this == KAGI || this == LINE_BREAK || this == POINT_FIGURE || this == RANGE_BARS

    companion object {
        fun fromCode(code: String): ChartType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CANDLES
    }
}

enum class BoxSizingMode(val code: String) {
    ATR("ATR"),
    FIXED("FIXED");

    companion object {
        fun fromCode(code: String): BoxSizingMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ATR
    }
}

data class ChartBoxConfig(
    val sizingMode: BoxSizingMode = BoxSizingMode.ATR,
    val atrLength: Int = 14,
    val fixedBoxSize: Double = 0.0,
    val reversalAmount: Int = 3,
    val lineBreakCount: Int = 3
)

enum class StreamHealth {
    LOADING,
    LIVE_WS,
    POLLING_FALLBACK,
    CACHED_OFFLINE,
    ERROR
}

data class SymbolMeta(
    val exchange: ExchangeId,
    val symbol: String,
    val displayName: String,
    val description: String,
    val assetClass: AssetClass,
    val timezone: String,
    val minTick: Double,
    val isFavorite: Boolean = false,
    val lastPrice: Double? = null,
    val changePct24h: Double? = null,
    val providerId: String = exchange.id,
    val providerShortName: String = exchange.shortName,
    val changeNet24h: Double? = null
)

data class Candle(
    val openTimeMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val isConfirmed: Boolean = true
)
