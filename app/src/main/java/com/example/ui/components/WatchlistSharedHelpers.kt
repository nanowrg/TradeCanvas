package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.data.network.MarketTickerQuote
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppStrings
import com.example.model.AssetClass
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.TimeoutYellow
import java.util.Locale
import kotlin.math.abs

sealed interface WatchlistFilterMode {
    data object All : WatchlistFilterMode
    data object Favorites : WatchlistFilterMode
    data class Provider(val providerId: String) : WatchlistFilterMode
}

enum class WatchlistSortMode {
    SAVED_ORDER,
    SYMBOL_AZ,
    CHANGE_DESC,
    CHANGE_ASC,
    VOLUME_DESC
}

val WATCHLIST_COLOR_PALETTE: List<Long> = listOf(
    0xFF00E676L, // Bull Green
    0xFF2962FFL, // TradingView Blue
    0xFFFACC15L, // Gold Yellow
    0xFF06B6D4L, // Cyan
    0xFFFF3B69L, // Bear Red
    0xFFA855F7L, // Purple
    0xFFFF9100L, // Orange
    0xFFF4F4F6L, // Monochrome Platinum
    0xFF7D818EL  // Monochrome Slate
)

fun formatCompactQuoteVolume(vol: Double?): String {
    if (vol == null || !vol.isFinite() || vol <= 0.0) return "—"
    return when {
        vol >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", vol / 1_000_000_000.0)
        vol >= 1_000_000.0 -> String.format(Locale.US, "$%.1fM", vol / 1_000_000.0)
        vol >= 1_000.0 -> String.format(Locale.US, "$%.1fK", vol / 1_000.0)
        else -> String.format(Locale.US, "$%.0f", vol)
    }
}

fun formatNetPriceChange(quote: MarketTickerQuote, minTick: Double): String {
    val net = quote.priceChange24h ?: run {
        val pct = quote.change24hPct / 100.0
        val denom = 1.0 + pct
        if (quote.lastPrice > 0.0 && denom > 1e-6) quote.lastPrice - (quote.lastPrice / denom) else 0.0
    }
    if (!net.isFinite()) return "0.00"
    val sign = if (net >= 0.0) "+" else "-"
    return "$sign${PineTechnicalLib.formatPrice(abs(net), minTick)}"
}

fun assetClassBadge(
    assetClass: AssetClass,
    strings: AppStrings,
    palette: DegenPalette
): Pair<String, Color> = when (assetClass) {
    AssetClass.CRYPTO -> strings.assetCrypto to palette.accent
    AssetClass.GOLD -> strings.assetGold to (if (palette.isMonochrome) palette.textSecondary else TimeoutYellow)
    AssetClass.INDEX -> strings.assetIndex to palette.info
    AssetClass.FOREX -> strings.assetForex to (if (palette.isMonochrome) palette.textSecondary else Color(0xFF06B6D4))
    AssetClass.STOCK -> strings.assetStock to palette.info
}
