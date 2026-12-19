package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AssetClass
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private enum class SymbolVectorGlyph {
    NONE,
    ETH_DIAMOND,
    SOL_BARS,
    BNB_HEX,
    HYPE_WAVE,
    GOLD_BARS,
    SILVER_BARS,
    XRP_MARK,
    AVAX_TRI,
    LINK_HEX,
    TON_TRI,
    OIL_DROP,
    DEFAULT_CHART
}

private data class SymbolIconSpec(
    val bgTop: Color,
    val bgBottom: Color,
    val fg: Color,
    val text: String = "",
    val glyph: SymbolVectorGlyph = SymbolVectorGlyph.NONE,
    val ringColor: Color = Color.Transparent
)

private fun normalizeBaseSymbol(rawSymbol: String): String {
    var s = rawSymbol.uppercase(Locale.US).trim()
    val slashIdx = s.indexOf('/')
    if (slashIdx > 0 && !s.startsWith("EUR/USD") && !s.startsWith("GBP/USD") && !s.startsWith("USD/JPY")) {
        s = s.substring(0, slashIdx)
    }
    s = s
        .removeSuffix("_BG")
        .removeSuffix("_BX")
        .removeSuffix(".P")
        .removeSuffix("-PERP")
        .removeSuffix("-SWAP")
        .removeSuffix("PERP")
        .removeSuffix("-USD")
        .removeSuffix("-USDT")
        .removeSuffix("USDT")
        .removeSuffix("USDC")
        .removeSuffix("BUSD")
        .trim()
    return s
}

private fun resolveSymbolIconSpec(
    symbol: String,
    assetClass: AssetClass,
    fallbackAccent: Color
): SymbolIconSpec {
    val raw = symbol.uppercase(Locale.US).trim()
    val base = normalizeBaseSymbol(symbol)

    return when {
        // Dominance & Dollar Index
        raw.contains("BTC.D") || base == "BTCD" -> SymbolIconSpec(
            bgTop = Color(0xFFFFA726), bgBottom = Color(0xFFEF6C00), fg = Color.White, text = "₿"
        )
        raw.contains("ETH.D") || base == "ETHD" -> SymbolIconSpec(
            bgTop = Color(0xFF7B93F5), bgBottom = Color(0xFF4B62C9), fg = Color.White, glyph = SymbolVectorGlyph.ETH_DIAMOND
        )
        base == "DXY" || raw.startsWith("DXY") || base == "USDX" -> SymbolIconSpec(
            bgTop = Color(0xFF10B981), bgBottom = Color(0xFF047857), fg = Color.White, text = "$"
        )

        // Major Crypto
        base == "BTC" || base == "XBT" || base.startsWith("BTC") -> SymbolIconSpec(
            bgTop = Color(0xFFFB9B26), bgBottom = Color(0xFFE07708), fg = Color.White, text = "₿"
        )
        base == "ETH" || base.startsWith("ETH") -> SymbolIconSpec(
            bgTop = Color(0xFF6B85EE), bgBottom = Color(0xFF475EC4), fg = Color.White, glyph = SymbolVectorGlyph.ETH_DIAMOND
        )
        base == "SOL" || base.startsWith("SOL") -> SymbolIconSpec(
            bgTop = Color(0xFF131823), bgBottom = Color(0xFF0B0E14), fg = Color(0xFF14F195), glyph = SymbolVectorGlyph.SOL_BARS,
            ringColor = Color(0xFF9945FF).copy(alpha = 0.45f)
        )
        base == "BNB" || base.startsWith("BNB") -> SymbolIconSpec(
            bgTop = Color(0xFF1B1D22), bgBottom = Color(0xFF111216), fg = Color(0xFFF3BA2F), glyph = SymbolVectorGlyph.BNB_HEX,
            ringColor = Color(0xFFF3BA2F).copy(alpha = 0.35f)
        )
        base == "HYPE" || base.startsWith("HYPE") -> SymbolIconSpec(
            bgTop = Color(0xFF0D1E22), bgBottom = Color(0xFF071215), fg = Color(0xFF97FCE4), glyph = SymbolVectorGlyph.HYPE_WAVE,
            ringColor = Color(0xFF97FCE4).copy(alpha = 0.3f)
        )
        base == "XRP" || base.startsWith("XRP") -> SymbolIconSpec(
            bgTop = Color(0xFF1F242C), bgBottom = Color(0xFF0E1116), fg = Color(0xFFF3F4F6), glyph = SymbolVectorGlyph.XRP_MARK,
            ringColor = Color(0xFF64748B).copy(alpha = 0.4f)
        )
        base == "AVAX" -> SymbolIconSpec(
            bgTop = Color(0xFFF43F5E), bgBottom = Color(0xFFBE123C), fg = Color.White, glyph = SymbolVectorGlyph.AVAX_TRI
        )
        base == "LINK" -> SymbolIconSpec(
            bgTop = Color(0xFF3B82F6), bgBottom = Color(0xFF1D4ED8), fg = Color.White, glyph = SymbolVectorGlyph.LINK_HEX
        )
        base == "TON" -> SymbolIconSpec(
            bgTop = Color(0xFF38BDF8), bgBottom = Color(0xFF0284C7), fg = Color.White, glyph = SymbolVectorGlyph.TON_TRI
        )
        base == "DOGE" -> SymbolIconSpec(
            bgTop = Color(0xFFE0BA58), bgBottom = Color(0xFFB58928), fg = Color.White, text = "Ð"
        )
        base == "ADA" -> SymbolIconSpec(
            bgTop = Color(0xFF1D4ED8), bgBottom = Color(0xFF1E3A8A), fg = Color.White, text = "₳"
        )
        base == "DOT" -> SymbolIconSpec(
            bgTop = Color(0xFFEC4899), bgBottom = Color(0xFFBE185D), fg = Color.White, text = "●"
        )
        base == "LTC" -> SymbolIconSpec(
            bgTop = Color(0xFF64748B), bgBottom = Color(0xFF334155), fg = Color.White, text = "Ł"
        )
        base == "TRX" -> SymbolIconSpec(
            bgTop = Color(0xFFEF4444), bgBottom = Color(0xFFB91C1C), fg = Color.White, text = "T"
        )
        base == "SUI" -> SymbolIconSpec(
            bgTop = Color(0xFF60A5FA), bgBottom = Color(0xFF2563EB), fg = Color.White, text = "S"
        )
        base == "APT" -> SymbolIconSpec(
            bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF0F172A), fg = Color(0xFF38BDF8), text = "A"
        )
        base == "ARB" -> SymbolIconSpec(
            bgTop = Color(0xFF2563EB), bgBottom = Color(0xFF1E40AF), fg = Color.White, text = "Ar"
        )
        base == "OP" -> SymbolIconSpec(
            bgTop = Color(0xFFEF4444), bgBottom = Color(0xFFDC2626), fg = Color.White, text = "OP"
        )
        base == "NEAR" -> SymbolIconSpec(
            bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF020617), fg = Color(0xFF22C55E), text = "N"
        )
        base == "MATIC" || base == "POL" -> SymbolIconSpec(
            bgTop = Color(0xFF8B5CF6), bgBottom = Color(0xFF6D28D9), fg = Color.White, text = "P"
        )
        base == "ATOM" -> SymbolIconSpec(
            bgTop = Color(0xFF334155), bgBottom = Color(0xFF1E293B), fg = Color(0xFF93C5FD), text = "⚛"
        )
        base == "AAVE" -> SymbolIconSpec(
            bgTop = Color(0xFF2EBAC6), bgBottom = Color(0xFFB6509E), fg = Color.White, text = "A"
        )
        base == "UNI" -> SymbolIconSpec(
            bgTop = Color(0xFFFF007A), bgBottom = Color(0xFFC2185B), fg = Color.White, text = "U"
        )
        base == "PEPE" -> SymbolIconSpec(
            bgTop = Color(0xFF22C55E), bgBottom = Color(0xFF15803D), fg = Color.White, text = "PP"
        )
        base == "SHIB" -> SymbolIconSpec(
            bgTop = Color(0xFFF97316), bgBottom = Color(0xFFDC2626), fg = Color.White, text = "SH"
        )
        base == "WIF" -> SymbolIconSpec(
            bgTop = Color(0xFFD97706), bgBottom = Color(0xFF92400E), fg = Color.White, text = "W"
        )
        base == "XLM" -> SymbolIconSpec(
            bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF0F172A), fg = Color.White, text = "✦"
        )
        base == "XMR" -> SymbolIconSpec(
            bgTop = Color(0xFFFF6600), bgBottom = Color(0xFFC2410C), fg = Color.White, text = "M"
        )
        base == "BCH" -> SymbolIconSpec(
            bgTop = Color(0xFF22C55E), bgBottom = Color(0xFF15803D), fg = Color.White, text = "₿"
        )

        // Commodities
        base.contains("XAU") || base == "GOLD" || base == "PAXG" || assetClass == AssetClass.GOLD -> SymbolIconSpec(
            bgTop = Color(0xFFFBBF24), bgBottom = Color(0xFFD97706), fg = Color.White, glyph = SymbolVectorGlyph.GOLD_BARS
        )
        base.contains("XAG") || base == "SILVER" -> SymbolIconSpec(
            bgTop = Color(0xFFCBD5E1), bgBottom = Color(0xFF64748B), fg = Color.White, glyph = SymbolVectorGlyph.SILVER_BARS
        )
        base.contains("OIL") || base.contains("WTI") || base.contains("BRENT") || base == "USOIL" || base == "UKOIL" -> SymbolIconSpec(
            bgTop = Color(0xFF334155), bgBottom = Color(0xFF0F172A), fg = Color(0xFFF59E0B), glyph = SymbolVectorGlyph.OIL_DROP
        )

        // Indices (TradingView-inspired numbers)
        base.contains("SPX") || base == "US500" || base == "SP500" || base == "ES" || base == "ES1!" -> SymbolIconSpec(
            bgTop = Color(0xFFDC2626), bgBottom = Color(0xFF991B1B), fg = Color.White, text = "500"
        )
        base.contains("NAS") || base == "NDX" || base == "US100" || base == "USTEC" || base == "NQ" || base == "NQ1!" -> SymbolIconSpec(
            bgTop = Color(0xFF0284C7), bgBottom = Color(0xFF0369A1), fg = Color.White, text = "100"
        )
        base.contains("2000") || base.contains("RUT") || base == "RTY" -> SymbolIconSpec(
            bgTop = Color(0xFF6D28D9), bgBottom = Color(0xFF4C1D95), fg = Color.White, text = "2000"
        )
        base.contains("225") || base.contains("NIK") || base.contains("JPN") -> SymbolIconSpec(
            bgTop = Color(0xFF2563EB), bgBottom = Color(0xFF1D4ED8), fg = Color.White, text = "225"
        )
        base.contains("US30") || base.contains("DJI") || base.contains("DOW") || base == "YM" -> SymbolIconSpec(
            bgTop = Color(0xFF1E3A8A), bgBottom = Color(0xFF172554), fg = Color.White, text = "30"
        )
        base.contains("GER") || base.contains("DAX") || base.contains("DE40") -> SymbolIconSpec(
            bgTop = Color(0xFF1D4ED8), bgBottom = Color(0xFF1E3A8A), fg = Color(0xFFFACC15), text = "40"
        )
        base.contains("UK100") || base.contains("FTSE") -> SymbolIconSpec(
            bgTop = Color(0xFF0F766E), bgBottom = Color(0xFF115E59), fg = Color.White, text = "100"
        )
        base.contains("EU50") || base.contains("STOXX") -> SymbolIconSpec(
            bgTop = Color(0xFF1D4ED8), bgBottom = Color(0xFF1E3A8A), fg = Color.White, text = "50"
        )
        base.contains("HK50") || base.contains("HSI") -> SymbolIconSpec(
            bgTop = Color(0xFFBE123C), bgBottom = Color(0xFF881337), fg = Color.White, text = "HK"
        )
        base.contains("VIX") -> SymbolIconSpec(
            bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFF431407), fg = Color(0xFFFDBA74), text = "VIX"
        )

        // Major Forex
        raw.contains("EURUSD") || raw.startsWith("EUR") -> SymbolIconSpec(
            bgTop = Color(0xFF2563EB), bgBottom = Color(0xFF1E3A8A), fg = Color.White, text = "€"
        )
        raw.contains("GBPUSD") || raw.startsWith("GBP") -> SymbolIconSpec(
            bgTop = Color(0xFF4F46E5), bgBottom = Color(0xFF312E81), fg = Color.White, text = "£"
        )
        raw.contains("JPY") -> SymbolIconSpec(
            bgTop = Color(0xFFE11D48), bgBottom = Color(0xFF9F1239), fg = Color.White, text = "¥"
        )
        raw.contains("CHF") -> SymbolIconSpec(
            bgTop = Color(0xFFDC2626), bgBottom = Color(0xFF991B1B), fg = Color.White, text = "+"
        )
        raw.contains("AUD") -> SymbolIconSpec(
            bgTop = Color(0xFF0284C7), bgBottom = Color(0xFF075985), fg = Color(0xFFFDE047), text = "A$"
        )
        raw.contains("CAD") -> SymbolIconSpec(
            bgTop = Color(0xFFEF4444), bgBottom = Color(0xFFB91C1C), fg = Color.White, text = "C$"
        )
        raw.contains("NZD") -> SymbolIconSpec(
            bgTop = Color(0xFF0F766E), bgBottom = Color(0xFF134E4A), fg = Color.White, text = "N$"
        )
        assetClass == AssetClass.FOREX -> SymbolIconSpec(
            bgTop = Color(0xFF059669), bgBottom = Color(0xFF065F46), fg = Color.White, text = "FX"
        )

        // Popular Stocks
        base == "AAPL" -> SymbolIconSpec(
            bgTop = Color(0xFF334155), bgBottom = Color(0xFF0F172A), fg = Color.White, text = "AP"
        )
        base == "TSLA" -> SymbolIconSpec(
            bgTop = Color(0xFFDC2626), bgBottom = Color(0xFF991B1B), fg = Color.White, text = "T"
        )
        base == "NVDA" -> SymbolIconSpec(
            bgTop = Color(0xFF84CC16), bgBottom = Color(0xFF4D7C0F), fg = Color(0xFF0F172A), text = "NV"
        )
        base == "MSFT" -> SymbolIconSpec(
            bgTop = Color(0xFF0284C7), bgBottom = Color(0xFF0369A1), fg = Color.White, text = "MS"
        )
        base == "AMZN" -> SymbolIconSpec(
            bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF0F172A), fg = Color(0xFFF59E0B), text = "AZ"
        )
        base == "META" -> SymbolIconSpec(
            bgTop = Color(0xFF2563EB), bgBottom = Color(0xFF1D4ED8), fg = Color.White, text = "M"
        )
        base == "GOOGL" || base == "GOOG" -> SymbolIconSpec(
            bgTop = Color(0xFF0EA5E9), bgBottom = Color(0xFF0284C7), fg = Color.White, text = "G"
        )
        base == "AMD" -> SymbolIconSpec(
            bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF020617), fg = Color(0xFF22C55E), text = "AM"
        )

        // Stylized deterministic default icon for any other pair
        else -> {
            val paletteChoices = listOf(
                Color(0xFF3B82F6) to Color(0xFF1D4ED8),
                Color(0xFF06B6D4) to Color(0xFF0E7490),
                Color(0xFF10B981) to Color(0xFF047857),
                Color(0xFF8B5CF6) to Color(0xFF5B21B6),
                Color(0xFFF59E0B) to Color(0xFFB45309),
                Color(0xFFEC4899) to Color(0xFF9D174D),
                Color(0xFF6366F1) to Color(0xFF3730A3)
            )
            val hash = base.ifBlank { raw }.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
            val (top, bot) = if (base.isBlank()) {
                fallbackAccent to fallbackAccent.copy(alpha = 0.72f)
            } else {
                paletteChoices[hash % paletteChoices.size]
            }
            val label = base.take(3).ifBlank { "" }
            SymbolIconSpec(
                bgTop = top,
                bgBottom = bot,
                fg = Color.White,
                text = label,
                glyph = if (label.isEmpty()) SymbolVectorGlyph.DEFAULT_CHART else SymbolVectorGlyph.NONE,
                ringColor = Color.White.copy(alpha = 0.2f)
            )
        }
    }
}

/**
 * Circular TradingView-style asset badge with crisp vector logos for major crypto,
 * commodities, indices, forex, and stocks, plus a deterministic stylized fallback
 * icon for any other pair in the app.
 */
@Composable
fun SymbolIconBadge(
    symbol: String,
    assetClass: AssetClass,
    size: Dp = 30.dp,
    accentFallback: Color = Color(0xFF3B82F6),
    modifier: Modifier = Modifier
) {
    val spec = remember(symbol, assetClass, accentFallback) {
        resolveSymbolIconSpec(symbol, assetClass, accentFallback)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom)))
            .then(
                if (spec.ringColor != Color.Transparent) {
                    Modifier.border(1.dp, spec.ringColor, CircleShape)
                } else {
                    Modifier
                }
            )
    ) {
        when (spec.glyph) {
            SymbolVectorGlyph.NONE -> {
                val fontSp = when {
                    spec.text.length >= 4 -> (size.value * 0.25f).sp
                    spec.text.length == 3 -> (size.value * 0.30f).sp
                    spec.text.length == 2 -> (size.value * 0.38f).sp
                    else -> (size.value * 0.48f).sp
                }
                Text(
                    text = spec.text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = fontSp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = fontSp
                    ),
                    color = spec.fg,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            SymbolVectorGlyph.ETH_DIAMOND -> Canvas(Modifier.fillMaxSize(0.62f)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val top = Path().apply {
                    moveTo(cx, 0f)
                    lineTo(this@Canvas.size.width * 0.88f, cy * 0.96f)
                    lineTo(cx, cy * 1.24f)
                    lineTo(this@Canvas.size.width * 0.12f, cy * 0.96f)
                    close()
                }
                val bot = Path().apply {
                    moveTo(this@Canvas.size.width * 0.12f, cy * 1.12f)
                    lineTo(cx, cy * 1.40f)
                    lineTo(this@Canvas.size.width * 0.88f, cy * 1.12f)
                    lineTo(cx, this@Canvas.size.height)
                    close()
                }
                drawPath(top, color = spec.fg)
                drawPath(bot, color = spec.fg.copy(alpha = 0.78f))
            }
            SymbolVectorGlyph.SOL_BARS -> Canvas(Modifier.fillMaxSize(0.58f)) {
                val w = this.size.width
                val h = this.size.height
                val skew = w * 0.14f
                val barH = h * 0.21f
                val brush = Brush.horizontalGradient(listOf(Color(0xFF00FFA3), Color(0xFF03E1FF), Color(0xFFDC1FFF)))
                listOf(h * 0.08f to true, h * 0.40f to false, h * 0.72f to true).forEach { (y, right) ->
                    val path = Path().apply {
                        if (right) {
                            moveTo(skew, y); lineTo(w, y)
                            lineTo(w - skew, y + barH); lineTo(0f, y + barH)
                        } else {
                            moveTo(0f, y); lineTo(w - skew, y)
                            lineTo(w, y + barH); lineTo(skew, y + barH)
                        }
                        close()
                    }
                    drawPath(path, brush = brush)
                }
            }
            SymbolVectorGlyph.BNB_HEX -> Canvas(Modifier.fillMaxSize(0.60f)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val d = this.size.minDimension * 0.17f
                fun drawDiamond(ox: Float, oy: Float, r: Float) {
                    val p = Path().apply {
                        moveTo(ox, oy - r)
                        lineTo(ox + r, oy)
                        lineTo(ox, oy + r)
                        lineTo(ox - r, oy)
                        close()
                    }
                    drawPath(p, spec.fg)
                }
                drawDiamond(cx, cy, d)
                drawDiamond(cx, cy - d * 2.0f, d * 0.85f)
                drawDiamond(cx, cy + d * 2.0f, d * 0.85f)
                drawDiamond(cx - d * 2.0f, cy, d * 0.85f)
                drawDiamond(cx + d * 2.0f, cy, d * 0.85f)
            }
            SymbolVectorGlyph.HYPE_WAVE -> Canvas(Modifier.fillMaxSize(0.62f)) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(spec.fg, radius = h * 0.24f, center = Offset(w * 0.27f, h * 0.5f))
                drawCircle(spec.fg, radius = h * 0.28f, center = Offset(w * 0.72f, h * 0.5f))
                drawRect(
                    color = spec.fg,
                    topLeft = Offset(w * 0.27f, h * 0.36f),
                    size = Size(w * 0.45f, h * 0.28f)
                )
            }
            SymbolVectorGlyph.GOLD_BARS, SymbolVectorGlyph.SILVER_BARS -> Canvas(Modifier.fillMaxSize(0.60f)) {
                val w = this.size.width
                val h = this.size.height
                // Top ingot
                val topIngot = Path().apply {
                    moveTo(w * 0.32f, h * 0.20f)
                    lineTo(w * 0.68f, h * 0.20f)
                    lineTo(w * 0.76f, h * 0.46f)
                    lineTo(w * 0.24f, h * 0.46f)
                    close()
                }
                // Bottom-left ingot
                val blIngot = Path().apply {
                    moveTo(w * 0.14f, h * 0.56f)
                    lineTo(w * 0.44f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.06f, h * 0.82f)
                    close()
                }
                // Bottom-right ingot
                val brIngot = Path().apply {
                    moveTo(w * 0.56f, h * 0.56f)
                    lineTo(w * 0.86f, h * 0.56f)
                    lineTo(w * 0.94f, h * 0.82f)
                    lineTo(w * 0.50f, h * 0.82f)
                    close()
                }
                drawPath(topIngot, spec.fg)
                drawPath(blIngot, spec.fg)
                drawPath(brIngot, spec.fg)
            }
            SymbolVectorGlyph.XRP_MARK -> Canvas(Modifier.fillMaxSize(0.54f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val top = Path().apply {
                    moveTo(w * 0.12f, h * 0.16f)
                    quadraticTo(w * 0.5f, h * 0.60f, w * 0.88f, h * 0.16f)
                }
                val bot = Path().apply {
                    moveTo(w * 0.12f, h * 0.84f)
                    quadraticTo(w * 0.5f, h * 0.40f, w * 0.88f, h * 0.84f)
                }
                drawPath(top, spec.fg, style = stroke)
                drawPath(bot, spec.fg, style = stroke)
            }
            SymbolVectorGlyph.AVAX_TRI -> Canvas(Modifier.fillMaxSize(0.56f)) {
                val w = this.size.width
                val h = this.size.height
                val left = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.66f, h * 0.42f)
                    lineTo(w * 0.38f, h * 0.90f)
                    lineTo(w * 0.08f, h * 0.90f)
                    close()
                }
                val right = Path().apply {
                    moveTo(w * 0.72f, h * 0.56f)
                    lineTo(w * 0.92f, h * 0.90f)
                    lineTo(w * 0.56f, h * 0.90f)
                    close()
                }
                drawPath(left, spec.fg)
                drawPath(right, spec.fg)
            }
            SymbolVectorGlyph.LINK_HEX -> Canvas(Modifier.fillMaxSize(0.58f)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.44f
                val p = Path()
                for (i in 0..5) {
                    val a = Math.toRadians(60.0 * i - 90.0)
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, spec.fg, style = Stroke(width = this.size.minDimension * 0.18f))
            }
            SymbolVectorGlyph.TON_TRI -> Canvas(Modifier.fillMaxSize(0.56f)) {
                val w = this.size.width
                val h = this.size.height
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.22f)
                    lineTo(w * 0.88f, h * 0.22f)
                    lineTo(w * 0.50f, h * 0.88f)
                    close()
                }
                drawPath(p, spec.fg, style = Stroke(width = w * 0.12f, join = StrokeJoin.Round))
                drawLine(spec.fg, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.88f), strokeWidth = w * 0.11f)
            }
            SymbolVectorGlyph.OIL_DROP -> Canvas(Modifier.fillMaxSize(0.56f)) {
                val w = this.size.width
                val h = this.size.height
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    cubicTo(w * 0.88f, h * 0.52f, w * 0.86f, h * 0.90f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.14f, h * 0.90f, w * 0.12f, h * 0.52f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(p, spec.fg)
            }
            SymbolVectorGlyph.DEFAULT_CHART -> Canvas(Modifier.fillMaxSize(0.58f)) {
                val w = this.size.width
                val h = this.size.height
                drawRoundRect(
                    color = spec.fg,
                    topLeft = Offset(w * 0.14f, h * 0.48f),
                    size = Size(w * 0.18f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.05f)
                )
                drawRoundRect(
                    color = spec.fg,
                    topLeft = Offset(w * 0.41f, h * 0.22f),
                    size = Size(w * 0.18f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.05f)
                )
                drawRoundRect(
                    color = spec.fg,
                    topLeft = Offset(w * 0.68f, h * 0.36f),
                    size = Size(w * 0.18f, h * 0.50f),
                    cornerRadius = CornerRadius(w * 0.05f)
                )
            }
        }
    }
}
