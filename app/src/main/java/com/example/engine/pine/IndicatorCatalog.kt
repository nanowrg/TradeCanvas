package com.example.engine.pine

enum class IndicatorCategory(val labelEs: String, val labelEn: String) {
    STRATEGY("Estrategias", "Strategies"),
    TREND("Tendencia", "Trend"),
    VOLATILITY("Volatilidad", "Volatility"),
    OSCILLATOR("Osciladores", "Oscillators"),
    VOLUME("Volumen", "Volume"),
    STRUCTURE("Estructura", "Structure")
}

data class BuiltInIndicatorSpec(
    val id: String,
    val title: String,
    val descEs: String,
    val descEn: String,
    val category: IndicatorCategory,
    val isOverlay: Boolean,
    val pineSource: String
)

object IndicatorCatalog {

    val allIndicators: List<BuiltInIndicatorSpec> = listOf(
        BuiltInIndicatorSpec(
            id = MewEvoSource.MEW_EVO_ID,
            title = "Mew Evo (Mew + ORB Evo v4)",
            descEs = "Estrategia principal Mew + divergencias + ORB Evo v4 + RSI",
            descEn = "Main Mew strategy + divergences + ORB Evo v4 + RSI",
            category = IndicatorCategory.STRATEGY,
            isOverlay = true,
            pineSource = MewEvoSource.MEW_EVO_SCRIPT_HEADER
        ),
        BuiltInIndicatorSpec(
            id = "cat_ema_ribbon",
            title = "EMA Ribbon (9 / 21 / 55 / 200)",
            descEs = "Cinta de 4 EMAs exponenciales para tendencia institucional",
            descEn = "4-EMA institutional trend ribbon",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("EMA Ribbon (9/21/55/200)", overlay=true)
l1 = input.int(9, "EMA Fast", minval=1)
l2 = input.int(21, "EMA Mid", minval=1)
l3 = input.int(55, "EMA Slow", minval=1)
l4 = input.int(200, "EMA Trend", minval=1)
plot(ta.ema(close, l1), title="EMA 9", color=#CCFF00, linewidth=2, force_overlay=true)
plot(ta.ema(close, l2), title="EMA 21", color=#2962FF, linewidth=2, force_overlay=true)
plot(ta.ema(close, l3), title="EMA 55", color=#FF9800, linewidth=1, force_overlay=true)
plot(ta.ema(close, l4), title="EMA 200", color=#EF5350, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_sma_cross",
            title = "SMA Golden/Death Cross (50/200)",
            descEs = "Medias móviles simples de 50 y 200 periodos con alertas",
            descEn = "50 & 200 Simple Moving Averages with cross alerts",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("SMA 50/200 Cross", overlay=true)
fast = input.int(50, "SMA Fast", minval=1)
slow = input.int(200, "SMA Slow", minval=1)
s1 = ta.sma(close, fast)
s2 = ta.sma(close, slow)
plot(s1, title="SMA 50", color=#00E676, linewidth=2, force_overlay=true)
plot(s2, title="SMA 200", color=#FF3B69, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(s1, s2), "Golden Cross", "SMA 50 crossed above SMA 200")
alertcondition(ta.crossunder(s1, s2), "Death Cross", "SMA 50 crossed below SMA 200")
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_hma",
            title = "Hull Moving Average (HMA)",
            descEs = "Media móvil de Hull de baja latencia",
            descEn = "Low-lag Hull Moving Average",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Hull MA", overlay=true)
len = input.int(21, "HMA Length", minval=2)
h = ta.hma(close, len)
plot(h, title="HMA", color=#38BDF8, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_vwap",
            title = "VWAP Diario + Bandas",
            descEs = "Precio promedio ponderado por volumen de sesión",
            descEn = "Session Volume Weighted Average Price",
            category = IndicatorCategory.VOLUME,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Session VWAP", overlay=true)
v = ta.vwap(hlc3)
dev = ta.stdev(close, 20)
plot(v, title="VWAP", color=#FACC15, linewidth=2, force_overlay=true)
plot(v + dev, title="VWAP +1SD", color=#2962FF, linewidth=1, force_overlay=true)
plot(v - dev, title="VWAP -1SD", color=#2962FF, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_supertrend",
            title = "SuperTrend",
            descEs = "Seguimiento de tendencia basado en ATR con señales",
            descEn = "ATR trend-following SuperTrend with flip signals",
            category = IndicatorCategory.STRATEGY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("SuperTrend", overlay=true)
atrPeriod = input.int(10, "ATR Length", minval=1)
factor = input.float(3.0, "Factor", minval=0.5, step=0.1)
[st, dir] = ta.supertrend(factor, atrPeriod)
plot(st, title="SuperTrend", color=#CCFF00, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(close, st), "SuperTrend Long", "Price flipped above SuperTrend")
alertcondition(ta.crossunder(close, st), "SuperTrend Short", "Price flipped below SuperTrend")
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_psar",
            title = "Parabolic SAR",
            descEs = "Puntos parabólicos de parada y reversión",
            descEn = "Parabolic Stop and Reverse dots",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Parabolic SAR", overlay=true)
sar = ta.sar(0.02, 0.02, 0.2)
plot(sar, title="PSAR", color=#FACC15, linewidth=2, style=plot.style_circles, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_ichimoku",
            title = "Ichimoku Cloud",
            descEs = "Tenkan-sen, Kijun-sen, Senkou Span A/B y Chikou",
            descEn = "Full Ichimoku Kinko Hyo lines",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Ichimoku Cloud", overlay=true)
[tenkan, kijun, spanA, spanB, chikou] = ta.ichimoku(9, 26, 52, 26)
plot(tenkan, title="Tenkan", color=#2962FF, linewidth=1, force_overlay=true)
plot(kijun, title="Kijun", color=#FF3B69, linewidth=1, force_overlay=true)
plot(spanA, title="Senkou A", color=#00E676, linewidth=1, force_overlay=true)
plot(spanB, title="Senkou B", color=#EF5350, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_bb",
            title = "Bollinger Bands (BB 20, 2.0)",
            descEs = "Bandas de volatilidad con SMA 20 y 2 desviaciones",
            descEn = "Volatility bands with 20 SMA & 2x StDev",
            category = IndicatorCategory.VOLATILITY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Bollinger Bands", overlay=true)
len = input.int(20, "Length", minval=2)
mult = input.float(2.0, "Multiplier", minval=0.5, step=0.1)
[basis, upper, lower] = ta.bb(close, len, mult)
plot(basis, title="BB Basis", color=#FF9800, linewidth=1, force_overlay=true)
plot(upper, title="BB Upper", color=#2962FF, linewidth=2, force_overlay=true)
plot(lower, title="BB Lower", color=#2962FF, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_kc",
            title = "Keltner Channels (KC 20, 1.5)",
            descEs = "Canales de EMA + ATR para rupturas",
            descEn = "EMA + ATR volatility channels",
            category = IndicatorCategory.VOLATILITY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Keltner Channels", overlay=true)
len = input.int(20, "Length", minval=2)
mult = input.float(1.5, "ATR Mult", minval=0.5, step=0.1)
[basis, upper, lower] = ta.kc(close, len, mult)
plot(basis, title="KC Basis", color=#CCFF00, linewidth=1, force_overlay=true)
plot(upper, title="KC Upper", color=#00E676, linewidth=1, force_overlay=true)
plot(lower, title="KC Lower", color=#FF3B69, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_donchian",
            title = "Donchian Channels (20)",
            descEs = "Máximos y mínimos de N velas para breakouts",
            descEn = "N-period High/Low breakout channels",
            category = IndicatorCategory.VOLATILITY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Donchian Channels", overlay=true)
len = input.int(20, "Period", minval=2)
[mid, upper, lower] = ta.donchian(len)
plot(upper, title="DC Upper", color=#38BDF8, linewidth=2, force_overlay=true)
plot(mid, title="DC Mid", color=#9BA4B8, linewidth=1, force_overlay=true)
plot(lower, title="DC Lower", color=#38BDF8, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_pivots",
            title = "Pivot Points (P / R1 / R2 / S1 / S2)",
            descEs = "Niveles pivote diarios institucionales",
            descEn = "Daily institutional Pivot, R1/R2 & S1/S2 levels",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Daily Pivot Points", overlay=true)
[pp, r1, s1, r2, s2] = ta.pivots()
plot(pp, title="Pivot", color=#FACC15, linewidth=2, force_overlay=true)
plot(r1, title="R1", color=#FF3B69, linewidth=1, force_overlay=true)
plot(s1, title="S1", color=#00E676, linewidth=1, force_overlay=true)
plot(r2, title="R2", color=#EF5350, linewidth=1, force_overlay=true)
plot(s2, title="S2", color=#26A69A, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_rsi",
            title = "RSI (14)",
            descEs = "Índice de Fuerza Relativa clásico con niveles 70/30",
            descEn = "Classic Relative Strength Index with 70/30 levels",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("RSI (14)", overlay=false)
len = input.int(14, "RSI Length", minval=2)
r = ta.rsi(close, len)
plot(r, title="RSI", color=#2962FF, linewidth=2, force_overlay=false)
hline(70, title="OB", color=#00E676)
hline(30, title="OS", color=#FF3B69)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_macd",
            title = "MACD (12, 26, 9)",
            descEs = "Convergencia/divergencia de medias móviles + señal",
            descEn = "Moving Average Convergence Divergence + Signal",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("MACD (12,26,9)", overlay=false)
fast = input.int(12, "Fast", minval=1)
slow = input.int(26, "Slow", minval=1)
sig = input.int(9, "Signal", minval=1)
[macdLine, signalLine, histLine] = ta.macd(close, fast, slow, sig)
plot(macdLine, title="MACD", color=#2962FF, linewidth=2, force_overlay=false)
plot(signalLine, title="Signal", color=#FF9800, linewidth=2, force_overlay=false)
plot(histLine, title="Histogram", color=#CCFF00, linewidth=1, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_stoch",
            title = "Stochastic (14, 3, 3)",
            descEs = "Oscilador estocástico %K y %D",
            descEn = "Stochastic %K and %D momentum oscillator",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Stochastic", overlay=false)
kLen = input.int(14, "K Length", minval=1)
[k, d] = ta.stoch(close, high, low, kLen, 3, 3)
plot(k, title="%K", color=#2962FF, linewidth=2, force_overlay=false)
plot(d, title="%D", color=#FF9800, linewidth=1, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_stoch_rsi",
            title = "Stochastic RSI (14, 14, 3, 3)",
            descEs = "Estocástico aplicado sobre el RSI para giros rápidos",
            descEn = "Stochastic of RSI for fast overbought/oversold flips",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Stoch RSI", overlay=false)
r = ta.rsi(close, 14)
[k, d] = ta.stoch(r, r, r, 14, 3, 3)
plot(k, title="StochRSI K", color=#CCFF00, linewidth=2, force_overlay=false)
plot(d, title="StochRSI D", color=#FF3B69, linewidth=1, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_cci",
            title = "CCI (20)",
            descEs = "Commodity Channel Index para extremos cíclicos",
            descEn = "Commodity Channel Index oscillator",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("CCI (20)", overlay=false)
len = input.int(20, "Length", minval=2)
c = ta.cci(len)
plot(c, title="CCI", color=#38BDF8, linewidth=2, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_adx",
            title = "ADX / DMI (14)",
            descEs = "Fuerza de tendencia ADX junto a +DI y -DI",
            descEn = "Directional Movement Index & ADX trend strength",
            category = IndicatorCategory.TREND,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("ADX / DMI (14)", overlay=false)
[dip, dim, adxVal] = ta.dmi(14, 14)
plot(adxVal, title="ADX", color=#CCFF00, linewidth=2, force_overlay=false)
plot(dip, title="+DI", color=#00E676, linewidth=1, force_overlay=false)
plot(dim, title="-DI", color=#FF3B69, linewidth=1, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_atr",
            title = "ATR (14)",
            descEs = "Rango verdadero promedio (volatilidad absoluta)",
            descEn = "Average True Range volatility panel",
            category = IndicatorCategory.VOLATILITY,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("ATR (14)", overlay=false)
len = input.int(14, "ATR Length", minval=1)
a = ta.atr(len)
plot(a, title="ATR", color=#FF9800, linewidth=2, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_obv",
            title = "OBV (On-Balance Volume)",
            descEs = "Flujo acumulado de volumen comprador vs vendedor",
            descEn = "Cumulative On-Balance Volume flow",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("On-Balance Volume", overlay=false)
o = ta.obv()
plot(o, title="OBV", color=#26A69A, linewidth=2, force_overlay=false)
plot(ta.ema(o, 20), title="OBV EMA", color=#FF9800, linewidth=1, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_mfi",
            title = "MFI (Money Flow Index 14)",
            descEs = "RSI ponderado por volumen (0-100)",
            descEn = "Volume-weighted RSI Money Flow Index",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("MFI (14)", overlay=false)
m = ta.mfi(14)
plot(m, title="MFI", color=#A855F7, linewidth=2, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_willr",
            title = "Williams %R (14)",
            descEs = "Oscilador rápido de sobrecompra/sobreventa (-100 a 0)",
            descEn = "Fast momentum oscillator (-100 to 0)",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Williams %R", overlay=false)
w = ta.willr(14)
plot(w, title="WillR", color=#FACC15, linewidth=2, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_roc",
            title = "ROC (Rate of Change 12)",
            descEs = "Velocidad porcentual del cambio de precio",
            descEn = "Percentage price Rate of Change",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("ROC (12)", overlay=false)
r = ta.roc(close, 12)
plot(r, title="ROC %", color=#38BDF8, linewidth=2, force_overlay=false)
            """.trimIndent()
        ),
        BuiltInIndicatorSpec(
            id = "cat_mom",
            title = "Momentum (10)",
            descEs = "Impulso neto respecto a 10 velas atrás",
            descEn = "Net price momentum over 10 bars",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Momentum (10)", overlay=false)
m = ta.mom(close, 10)
plot(m, title="MOM", color=#00E676, linewidth=2, force_overlay=false)
            """.trimIndent()
        )
    )

    fun findById(id: String): BuiltInIndicatorSpec? =
        allIndicators.firstOrNull { it.id == id }
}

data class PineV6SnippetSpec(
    val id: String,
    val labelEs: String,
    val labelEn: String,
    val source: String
)

object PineV6Snippets {
    val snippets: List<PineV6SnippetSpec> = listOf(
        PineV6SnippetSpec(
            id = "ema_cross",
            labelEs = "Cruce EMA 9/21",
            labelEn = "EMA 9/21 Cross",
            source = """
//@version=6
indicator("EMA 9/21 Cross", overlay=true)
fast = input.int(9, "EMA Fast", minval=1)
slow = input.int(21, "EMA Slow", minval=1)
eFast = ta.ema(close, fast)
eSlow = ta.ema(close, slow)
plot(eFast, title="EMA Fast", color=#00E676, linewidth=2, force_overlay=true)
plot(eSlow, title="EMA Slow", color=#FF3B69, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(eFast, eSlow), "Bull Cross", "EMA Fast crossed above Slow")
alertcondition(ta.crossunder(eFast, eSlow), "Bear Cross", "EMA Fast crossed below Slow")
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "rsi_zones",
            labelEs = "RSI Zonas 70/30",
            labelEn = "RSI 70/30 Zones",
            source = """
//@version=6
indicator("RSI Zonas", overlay=false)
len = input.int(14, "RSI Length", minval=2)
ob = input.int(70, "Overbought", minval=50, maxval=95)
os = input.int(30, "Oversold", minval=5, maxval=50)
r = ta.rsi(close, len)
plot(r, title="RSI", color=#CCFF00, linewidth=2, force_overlay=false)
hline(ob, "Overbought", color=#FF3B69)
hline(os, "Oversold", color=#00E676)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "bb_squeeze",
            labelEs = "Bollinger 20",
            labelEn = "Bollinger 20",
            source = """
//@version=6
indicator("Bollinger Bands", overlay=true)
len = input.int(20, "BB Length", minval=2)
mult = input.float(2.0, "StdDev", minval=0.5, step=0.1)
[mid, upper, lower] = ta.bb(close, len, mult)
plot(mid, title="BB Basis", color=#FACC15, linewidth=1, force_overlay=true)
plot(upper, title="BB Upper", color=#2962FF, linewidth=2, force_overlay=true)
plot(lower, title="BB Lower", color=#2962FF, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "supertrend_sig",
            labelEs = "SuperTrend",
            labelEn = "SuperTrend",
            source = """
//@version=6
indicator("SuperTrend Signals", overlay=true)
atrLen = input.int(10, "ATR Length", minval=1)
factor = input.float(3.0, "Factor", minval=0.5, step=0.1)
[st, dir] = ta.supertrend(factor, atrLen)
plot(st, title="SuperTrend", color=#CCFF00, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(close, st), "Flip Long", "Price crossed above SuperTrend")
alertcondition(ta.crossunder(close, st), "Flip Short", "Price crossed below SuperTrend")
            """.trimIndent()
        )
    )
}

