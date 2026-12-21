package com.example.model

import androidx.compose.runtime.Immutable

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
    M2("2m", "2m", 2, 120_000L),
    M3("3m", "3m", 3, 180_000L),
    M5("5m", "5m", 5, 300_000L),
    M10("10m", "10m", 10, 600_000L),
    M15("15m", "15m", 15, 900_000L),
    M30("30m", "30m", 30, 1_800_000L),
    H1("1h", "1h", 60, 3_600_000L),
    H2("2h", "2h", 120, 7_200_000L),
    H4("4h", "4h", 240, 14_400_000L),
    H6("6h", "6h", 360, 21_600_000L),
    H8("8h", "8h", 480, 28_800_000L),
    H12("12h", "12h", 720, 43_200_000L),
    D1("1d", "1D", 1440, 86_400_000L),
    D3("3d", "3D", 4320, 259_200_000L),
    W1("1w", "1W", 10080, 604_800_000L);

    fun toSpec(): TimeframeSpec = TimeframeSpec(
        code = code,
        label = label,
        minutes = minutes,
        ms = ms,
        isCustom = false
    )

    companion object {
        fun findByCodeOrNull(code: String?): Timeframe? {
            if (code.isNullOrBlank()) return null
            val trimmed = code.trim()
            return entries.firstOrNull { it.code.equals(trimmed, ignoreCase = true) }
        }

        fun fromCode(code: String): Timeframe =
            findByCodeOrNull(code) ?: M5
    }
}

data class TimeframeSpec(
    val code: String,
    val label: String,
    val minutes: Int,
    val ms: Long,
    val isCustom: Boolean = false
)

private val CUSTOM_TF_REGEX = Regex("""^(\d{1,4})([mhdwMHDW])$""")

fun parseCustomTimeframe(raw: String): TimeframeSpec? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    Timeframe.findByCodeOrNull(clean)?.let { return it.toSpec() }
    val match = CUSTOM_TF_REGEX.matchEntire(clean) ?: return null
    val num = match.groupValues[1].toIntOrNull() ?: return null
    val unit = match.groupValues[2].lowercase()
    val minutes = when (unit) {
        "m" -> if (num in 1..1440) num else return null
        "h" -> if (num in 1..168) num * 60 else return null
        "d" -> if (num in 1..30) num * 1440 else return null
        "w" -> if (num in 1..12) num * 10080 else return null
        else -> return null
    }
    val canonicalCode = "$num$unit"
    Timeframe.findByCodeOrNull(canonicalCode)?.let { return it.toSpec() }
    val displayUnit = if (unit == "d" || unit == "w") unit.uppercase() else unit
    return TimeframeSpec(
        code = canonicalCode,
        label = "$num$displayUnit",
        minutes = minutes,
        ms = minutes.toLong() * 60_000L,
        isCustom = true
    )
}

fun resolveTimeframeSpec(code: String?): TimeframeSpec {
    if (code.isNullOrBlank()) return Timeframe.M5.toSpec()
    return parseCustomTimeframe(code) ?: Timeframe.M5.toSpec()
}

fun allKnownTimeframeSpecs(customCodes: List<String>): List<TimeframeSpec> {
    val builtIn = Timeframe.entries.map { it.toSpec() }
    val builtInCodes = builtIn.map { it.code.lowercase() }.toHashSet()
    val customSpecs = customCodes.mapNotNull { parseCustomTimeframe(it) }
        .filter { it.code.lowercase() !in builtInCodes }
        .distinctBy { it.code.lowercase() }
    return (builtIn + customSpecs).sortedBy { it.minutes }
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

@Immutable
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

@Immutable
data class Candle(
    val openTimeMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val isConfirmed: Boolean = true
)
