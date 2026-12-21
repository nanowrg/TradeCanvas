package com.example.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs

const val PROVIDER_SIMPLEFX = "SIMPLEFX"

/**
 * Open position visualization and management is strictly limited to
 * Bitget Futures and SimpleFX. No order-opening capabilities are exposed.
 */
fun isPositionManagementSupported(providerId: String): Boolean {
    return providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true) ||
        providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true)
}

@Immutable
data class OpenTradeSlOrder(
    val orderId: String?,
    val triggerPrice: Double,
    val size: Double,
    val isFullPosition: Boolean,
    val planType: String = "pos_loss",
    val triggerType: String = "mark_price",
    val estimatedPnl: Double? = null
)

@Immutable
data class OpenTradeTpOrder(
    val orderId: String,
    val triggerPrice: Double,
    val size: Double,
    val isFullPosition: Boolean,
    val planType: String = "pos_profit",
    val triggerType: String = "mark_price",
    val sizePctOfPosition: Double? = null,
    val estimatedPnl: Double? = null
)

@Immutable
data class OpenTradePosition(
    val id: String,
    val providerId: String,
    val symbol: String,
    val isLong: Boolean,
    val size: Double,
    val entryPrice: Double,
    val breakEvenPrice: Double,
    val markPrice: Double,
    val unrealizedPnl: Double,
    val roePct: Double? = null,
    val marginSize: Double? = null,
    val leverage: Double? = null,
    val liquidationPrice: Double? = null,
    val stopLoss: OpenTradeSlOrder? = null,
    val takeProfits: List<OpenTradeTpOrder> = emptyList(),
    val marginCoin: String = "USDT",
    val marginMode: String = "crossed",
    val positionMode: String = "one_way_mode",
    val accountLogin: Long? = null,
    val reality: String? = null,
    val swapAndFees: Double = 0.0,
    val openedAtMs: Long? = null,
    val quoteCurrency: String = "USDT",
    val contractUnitValue: Double = 1.0
)

@Immutable
data class OpenPositionsUiState(
    val isSupportedProvider: Boolean = false,
    val hasCredentials: Boolean = false,
    val positions: List<OpenTradePosition> = emptyList(),
    val showOnChart: Boolean = true,
    val isLoading: Boolean = false,
    val isActionInProgress: Boolean = false,
    val lastError: String? = null,
    val selectedClosePositionId: String? = null
)

sealed class TradeActionResult {
    data class Success(val message: String) : TradeActionResult()
    data class Error(val message: String) : TradeActionResult()
}

/**
 * Computes estimated PnL when closing [sizeOverride] at [targetPrice],
 * scaled by [OpenTradePosition.contractUnitValue] inferred from live exchange PnL when available.
 */
fun estimatePnlAtPrice(
    pos: OpenTradePosition,
    targetPrice: Double,
    sizeOverride: Double = pos.size
): Double {
    if (!targetPrice.isFinite() || !pos.entryPrice.isFinite() || !sizeOverride.isFinite()) return 0.0
    val safeSize = sizeOverride.coerceAtLeast(0.0)
    val priceDiff = if (pos.isLong) (targetPrice - pos.entryPrice) else (pos.entryPrice - targetPrice)
    val unitMult = if (pos.contractUnitValue.isFinite() && pos.contractUnitValue > 0.0) pos.contractUnitValue else 1.0
    return priceDiff * safeSize * unitMult
}

/**
 * Computes live ROE% strictly synchronized with [livePnl] when margin size is known
 * (or can be inferred from leverage), preventing stale sign mismatches between PnL and ROE%.
 */
fun estimateLiveRoePct(pos: OpenTradePosition, livePnl: Double): Double? {
    if (!livePnl.isFinite()) return pos.roePct
    val margin = pos.marginSize?.takeIf { it.isFinite() && it > 0.0 }
        ?: pos.leverage?.takeIf { it.isFinite() && it > 0.0 && pos.entryPrice > 0.0 && pos.size > 0.0 }?.let { lev ->
            val unitMult = if (pos.contractUnitValue.isFinite() && pos.contractUnitValue > 0.0) pos.contractUnitValue else 1.0
            (pos.entryPrice * pos.size * unitMult) / lev
        }
    return if (margin != null && margin > 0.0) (livePnl / margin) * 100.0 else pos.roePct
}

/**
 * Infers contract multiplier (e.g., 100_000 for Forex lots on SimpleFX, 1.0 for crypto perpetuals)
 * from the exchange-reported unrealized PnL, falling back to 1.0 if prices are too close.
 */
fun inferContractUnitValue(
    isLong: Boolean,
    entryPrice: Double,
    markPrice: Double,
    size: Double,
    reportedProfitMinusFees: Double
): Double {
    if (size <= 0.0 || !entryPrice.isFinite() || !markPrice.isFinite()) return 1.0
    val diff = if (isLong) (markPrice - entryPrice) else (entryPrice - markPrice)
    if (abs(diff) <= entryPrice * 0.0001) return 1.0
    val implied = reportedProfitMinusFees / (diff * size)
    return if (implied.isFinite() && implied > 0.01 && implied < 1_000_000.0) implied else 1.0
}

/**
 * Computes break-even price including exchange-provided BE when valid,
 * or estimating from round-trip fees + swaps.
 */
fun computeEstimatedBreakEvenPrice(
    entryPrice: Double,
    isLong: Boolean,
    size: Double,
    exchangeBreakEven: Double?,
    swapAndFees: Double = 0.0,
    defaultRoundTripFeeRate: Double = 0.0,
    contractUnitValue: Double = 1.0
): Double {
    if (exchangeBreakEven != null && exchangeBreakEven.isFinite() && exchangeBreakEven > 0.0) {
        return exchangeBreakEven
    }
    if (!entryPrice.isFinite() || entryPrice <= 0.0) return entryPrice
    val direction = if (isLong) 1.0 else -1.0
    val unitMult = if (contractUnitValue.isFinite() && contractUnitValue > 0.0) contractUnitValue else 1.0
    val feeOffsetPrice = if (size > 0.0 && swapAndFees != 0.0 && swapAndFees.isFinite()) {
        // Negative swaps/commission mean cost to recover, so push BE in trade's profit direction
        val costToRecover = -swapAndFees
        costToRecover / (size * unitMult)
    } else {
        entryPrice * defaultRoundTripFeeRate
    }
    return (entryPrice + direction * feeOffsetPrice).coerceAtLeast(entryPrice * 0.0001)
}

fun normalizeTradeSymbolKey(raw: String): String {
    return raw.trim()
        .uppercase(Locale.US)
        .replace("/", "")
        .replace("-", "")
        .replace("_", "")
        .replace(":USDT", "")
        .replace("PERP", "")
        .substringBefore(".")
}

private val KNOWN_BROKER_SUFFIXES = listOf("MICRO", "RAW", "ECN", "PRO", "M", "I", "C")

private fun stripKnownBrokerSuffix(symbolKey: String): String {
    for (suffix in KNOWN_BROKER_SUFFIXES) {
        if (symbolKey.length > suffix.length + 4 && symbolKey.endsWith(suffix)) {
            return symbolKey.removeSuffix(suffix)
        }
    }
    return symbolKey
}

fun isSymbolMatchingPosition(
    providerId: String,
    chartSymbol: String,
    posSymbol: String
): Boolean {
    val a = normalizeTradeSymbolKey(chartSymbol)
    val b = normalizeTradeSymbolKey(posSymbol)
    if (a.isEmpty() || b.isEmpty()) return false
    if (a == b) return true
    if (providerId.equals(PROVIDER_SIMPLEFX, ignoreCase = true)) {
        // Strictly allow only exact matches after stripping known non-numeric broker account suffixes
        return stripKnownBrokerSuffix(a) == stripKnownBrokerSuffix(b)
    }
    return false
}

fun validateStopLossPrice(newSlPrice: Double): String? {
    if (!newSlPrice.isFinite() || newSlPrice <= 0.0) {
        return "El precio de Stop Loss debe ser mayor que 0."
    }
    return null
}

fun validateBreakEvenSlMove(
    pos: OpenTradePosition,
    liveMarkPrice: Double? = null
): String? {
    val be = pos.breakEvenPrice
    val mark = liveMarkPrice?.takeIf { it.isFinite() && it > 0.0 } ?: pos.markPrice
    if (!be.isFinite() || be <= 0.0) {
        return "No hay un punto de equilibrio válido disponible."
    }
    if (mark.isFinite() && mark > 0.0) {
        if (pos.isLong && be >= mark) {
            return "Para mover SL a BE en LONG, el precio actual debe estar por encima del BE."
        }
        if (!pos.isLong && be <= mark) {
            return "Para mover SL a BE en SHORT, el precio actual debe estar por debajo del BE."
        }
    }
    return null
}

fun validateCloseSize(requestedSize: Double, positionSize: Double): String? {
    if (!requestedSize.isFinite() || requestedSize <= 0.0) {
        return "Ingresa una cantidad válida mayor que 0."
    }
    if (!positionSize.isFinite() || positionSize <= 0.0) {
        return "La posición no tiene tamaño disponible para cerrar."
    }
    if (requestedSize > positionSize * 1.000001) {
        return "La cantidad supera el tamaño abierto (${formatTradeSize(positionSize)})."
    }
    return null
}

fun formatTradePricePlain(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return "0"
    return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}

/**
 * Rounds [value] to the nearest valid [minTick] increment using BigDecimal
 * to prevent floating-point dust rejected by Bitget/SimpleFX.
 */
fun roundToTick(value: Double, minTick: Double): Double {
    if (!value.isFinite() || value <= 0.0) return 0.0
    if (!minTick.isFinite() || minTick <= 0.0) return value
    return runCatching {
        val tickBd = BigDecimal.valueOf(minTick).stripTrailingZeros()
        val valBd = BigDecimal.valueOf(value)
        val steps = valBd.divide(tickBd, 0, java.math.RoundingMode.HALF_UP)
        steps.multiply(tickBd).stripTrailingZeros().toDouble()
    }.getOrDefault(value)
}

fun formatPriceForTick(value: Double, minTick: Double): String {
    val rounded = roundToTick(value, minTick)
    return formatTradePricePlain(rounded)
}

/**
 * Rounds partial close volume DOWN so it never exceeds the open position size.
 */
fun roundCloseSize(value: Double, maxDecimals: Int = 6): Double {
    if (!value.isFinite() || value <= 0.0) return 0.0
    val safeScale = maxDecimals.coerceIn(0, 8)
    return runCatching {
        BigDecimal.valueOf(value)
            .setScale(safeScale, java.math.RoundingMode.DOWN)
            .stripTrailingZeros()
            .toDouble()
    }.getOrDefault(value)
}

fun formatTradeSize(value: Double): String {
    if (!value.isFinite()) return "0"
    val absVal = abs(value)
    val text = when {
        absVal >= 1000.0 -> String.format(Locale.US, "%.2f", value)
        absVal >= 1.0 -> String.format(Locale.US, "%.4f", value)
        else -> String.format(Locale.US, "%.6f", value)
    }
    return text.trimEnd('0').trimEnd('.').ifEmpty { "0" }
}

fun formatSignedPnl(value: Double, currency: String = "USD"): String {
    if (!value.isFinite()) return "0.00"
    val sign = if (value > 0.0) "+" else if (value < 0.0) "-" else ""
    val sym = if (currency.equals("USDT", ignoreCase = true) || currency.equals("USD", ignoreCase = true)) "$" else ""
    val formatted = String.format(Locale.US, "%.2f", abs(value))
    return if (sym.isNotEmpty()) "$sign$sym$formatted" else "$sign$formatted $currency"
}
