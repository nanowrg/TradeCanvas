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
    val pineSource: String,
    val isNative: Boolean = false,
    val defaultParamsEs: String = "",
    val defaultParamsEn: String = ""
)

object IndicatorCatalog {

    val allIndicators: List<BuiltInIndicatorSpec> = listOf(
        BuiltInIndicatorSpec(
            id = OrbNativeEvaluator.ORB_ID,
            title = OrbNativeEvaluator.ORB_TITLE,
            descEs = "ORB por índice (NY/LON/BER/TKY/HK/SYD) + extensiones 0.5x/1x + WIN/LOSE 1:1 + EMA 200 1H",
            descEn = "Index ORB (NY/LON/BER/TKY/HK/SYD) + 0.5x/1x extensions + 1:1 WIN/LOSE + EMA 200 1H",
            category = IndicatorCategory.STRATEGY,
            isOverlay = true,
            pineSource = OrbNativeEvaluator.HEADER_SOURCE,
            isNative = true,
            defaultParamsEs = "Auto DST · ATR 14 · EMA 200 1H · Colores editables",
            defaultParamsEn = "Auto DST · ATR 14 · EMA 200 1H · Editable colors"
        ),
        BuiltInIndicatorSpec(
            id = MewNativeEvaluator.MEW_ID,
            title = MewNativeEvaluator.MEW_TITLE,
            descEs = "EMA (1m/5m/15m) + divergencias RSI + setups Entry/SL/TP1 (2R) + últimas 5 operaciones",
            descEn = "EMA (1m/5m/15m) + RSI divergences + Entry/SL/TP1 (2R) setups + last 5 trades",
            category = IndicatorCategory.STRATEGY,
            isOverlay = false,
            pineSource = MewNativeEvaluator.HEADER_SOURCE,
            isNative = true,
            defaultParamsEs = "EMA 15/12/9 · RSI 14 (70/50/30) · TP1 2R · Colores editables",
            defaultParamsEn = "EMA 15/12/9 · RSI 14 (70/50/30) · TP1 2R · Editable colors"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_VOL_TURNOVER,
            title = "Volumen + Vol MA + Turnover ($)",
            descEs = "Subpanel dedicado de volumen con media móvil y volumen nocional en $",
            descEn = "Dedicated volume subpanel with Volume MA and notional USD turnover",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Volumen + Vol MA + Turnover", overlay=false)
maLen = input.int(20, "Vol MA", minval=2)
plot(volume, title="Volume", color=#00E676, style=plot.style_histogram, force_overlay=false)
plot(ta.sma(volume, maLen), title="Vol MA", color=#FACC15, linewidth=2, force_overlay=false)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "Métrica: Volumen / Turnover ($) · Vol MA 20",
            defaultParamsEn = "Metric: Volume / Turnover ($) · Vol MA 20"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_TREND_FLIPS,
            title = "Trend Flips (ATR 10×3)",
            descEs = "Marcadores alcistas/bajistas por cambio de tendencia ATR 10×3",
            descEn = "Bullish/bearish trend flip markers via ATR 10x3 trailing stop",
            category = IndicatorCategory.STRATEGY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Trend Flips (ATR 10x3)", overlay=true)
atrLen = input.int(10, "ATR Length", minval=2)
factor = input.float(3.0, "ATR Factor", minval=0.5, step=0.1)
[st, dir] = ta.supertrend(factor, atrLen)
plot(st, title="Trend Flip", color=#00E676, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(close, st), "Flip Bull", "Trend flipped bullish")
alertcondition(ta.crossunder(close, st), "Flip Bear", "Trend flipped bearish")
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "ATR 10 · Factor 3.0 · Etiquetas FLIP ▲/▼",
            defaultParamsEn = "ATR 10 · Factor 3.0 · FLIP ▲/▼ markers"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_VPVR,
            title = "VPVR (Perfil de Volumen Rango Visible)",
            descEs = "Histograma horizontal de volumen por precio con POC, VAH y VAL",
            descEn = "Visible Range Volume Profile with POC, VAH and VAL levels",
            category = IndicatorCategory.VOLUME,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("VPVR Profile", overlay=true)
v = ta.vwap(hlc3)
plot(v, title="VP Anchor", color=#FACC15, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "24 bins · Rango 140 velas · Value Area 70%",
            defaultParamsEn = "24 bins · 140-bar lookback · 70% Value Area"
        ),
        BuiltInIndicatorSpec(
            id = "cat_cmf",
            title = "Chaikin Money Flow (CMF 20)",
            descEs = "Flujo de dinero ponderado por cierre en el rango (entre -1 y +1)",
            descEn = "Accumulation/distribution volume flow normalized (-1 to +1)",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Chaikin Money Flow (20)", overlay=false)
len = input.int(20, "CMF Length", minval=2)
c = ta.cmf(len)
plot(c, title="CMF", color=#00E676, linewidth=2, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 20 · Línea base 0.0",
            defaultParamsEn = "Length 20 · Zero baseline"
        ),
        BuiltInIndicatorSpec(
            id = "cat_adl",
            title = "Accumulation / Distribution (ADL)",
            descEs = "Línea acumulada de flujo comprador/vendedor institucional",
            descEn = "Cumulative Accumulation/Distribution Line vs EMA 20",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Accumulation/Distribution (ADL)", overlay=false)
a = ta.adl()
plot(a, title="ADL", color=#38BDF8, linewidth=2, force_overlay=false)
plot(ta.ema(a, 20), title="ADL EMA 20", color=#FF9800, linewidth=1, force_overlay=false)
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "ADL acumulado · EMA señal 20",
            defaultParamsEn = "Cumulative ADL · Signal EMA 20"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_VOL_SPIKE,
            title = "Volume Spike Alert (Volumen Relativo)",
            descEs = "Detecta picos anómalos de volumen >= 2.0x su media móvil",
            descEn = "Detects institutional volume spikes >= 2.0x moving average",
            category = IndicatorCategory.VOLUME,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Volume Spike Alert", overlay=false)
maLen = input.int(20, "Vol MA", minval=5)
r = volume / ta.sma(volume, maLen)
plot(r, title="Rel Vol", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
hline(2.0, title="Spike 2x", color=#FF9800)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "Vol MA 20 · Umbral Spike 2.0x",
            defaultParamsEn = "Vol MA 20 · Spike threshold 2.0x"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_WILLIAMS_FRACTALS,
            title = "Williams Fractals (Swings ▲/▼)",
            descEs = "Fractales de Bill Williams para detectar techos y suelos locales",
            descEn = "Bill Williams 5-bar swing high/low fractal markers",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Williams Fractals", overlay=true)
hh = ta.highest(high, 5)
ll = ta.lowest(low, 5)
plot(hh, title="Swing High", color=#FF3B69, linewidth=1, force_overlay=true)
plot(ll, title="Swing Low", color=#00E676, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "2 velas por lado (patrón de 5 velas)",
            defaultParamsEn = "2 bars per side (5-bar fractal)"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_FVG,
            title = "Fair Value Gaps (FVG / Inbalances)",
            descEs = "Cajas de ineficiencia alcista y bajista sin mitigar en el precio",
            descEn = "Unmitigated bullish & bearish 3-candle Fair Value Gap zones",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Fair Value Gaps", overlay=true)
plot(hl2, title="Mid", color=#9BA4B8, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "Gap mín 0.15×ATR · Máx 12 cajas",
            defaultParamsEn = "Min gap 0.15×ATR · Max 12 zones"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_SMC_OB,
            title = "Order Blocks & BOS / CHoCH",
            descEs = "Smart Money Concepts: rupturas de estructura y bloques institucionales",
            descEn = "Smart Money Concepts: BOS/CHoCH structure breaks & Order Blocks",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Order Blocks & BOS/CHoCH", overlay=true)
plot(ta.highest(high, 10), title="Structure High", color=#00E676, linewidth=1, force_overlay=true)
plot(ta.lowest(low, 10), title="Structure Low", color=#FF3B69, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "Swing 5 velas · Máx 8 Order Blocks",
            defaultParamsEn = "5-bar swing · Max 8 Order Blocks"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_LIQ_SWEEP,
            title = "Liquidity Sweeps (Barridos BSL/SSL)",
            descEs = "Mechas que barren liquidez sobre máximos/mínimos y cierran dentro",
            descEn = "Wick sweeps above/below swing liquidity with immediate reclaim",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Liquidity Sweeps", overlay=true)
plot(ta.highest(high, 12), title="BSL", color=#FF9800, linewidth=1, force_overlay=true)
plot(ta.lowest(low, 12), title="SSL", color=#00E676, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "Swing 6 velas · Máx 10 barridos + alerta",
            defaultParamsEn = "6-bar swing · Max 10 sweeps + alert"
        ),
        BuiltInIndicatorSpec(
            id = "cat_pivots_camarilla",
            title = "Pivot Points Camarilla (R3/R4 / S3/S4)",
            descEs = "Niveles Camarilla diarios para reversiones y rupturas intradía",
            descEn = "Daily Camarilla Pivot levels R3/R4 & S3/S4",
            category = IndicatorCategory.STRUCTURE,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Camarilla Pivots", overlay=true)
[pp, r3, r4, s3, s4] = ta.camarilla()
plot(pp, title="Cam Pivot", color=#FACC15, linewidth=1, force_overlay=true)
plot(r3, title="Cam R3", color=#FF9800, linewidth=1, force_overlay=true)
plot(r4, title="Cam R4", color=#FF3B69, linewidth=2, force_overlay=true)
plot(s3, title="Cam S3", color=#26A69A, linewidth=1, force_overlay=true)
plot(s4, title="Cam S4", color=#00E676, linewidth=2, force_overlay=true)
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Sesión diaria · Niveles P, R3, R4, S3, S4",
            defaultParamsEn = "Daily session · P, R3, R4, S3, S4 levels"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_BB_SQUEEZE,
            title = "Bollinger Squeeze (BB + KC + Mom)",
            descEs = "Compresión BB dentro de Keltner con histograma de momentum y puntos",
            descEn = "Bollinger inside Keltner squeeze dots with momentum histogram",
            category = IndicatorCategory.VOLATILITY,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Bollinger Squeeze", overlay=false)
[mom, sqz] = ta.squeeze(20, 2.0, 20, 1.5)
plot(mom, title="Squeeze Mom", color=#00E676, style=plot.style_histogram, force_overlay=false)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "BB (20, 2.0) · KC (20, 1.5)",
            defaultParamsEn = "BB (20, 2.0) · KC (20, 1.5)"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_HTF_EMA,
            title = "HTF EMA / Trend Overlay (Multi-TF)",
            descEs = "EMAs 21 y 50 calculadas en temporalidad superior (1H/4H/1D)",
            descEn = "Higher-timeframe EMA 21 & 50 trend overlay projected on chart",
            category = IndicatorCategory.TREND,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("HTF EMA Overlay", overlay=true)
plot(ta.ema(close, 55), title="EMA 55", color=#CCFF00, linewidth=2, force_overlay=true)
plot(ta.ema(close, 200), title="EMA 200", color=#38BDF8, linewidth=2, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "HTF 4H · EMA 21 / EMA 50",
            defaultParamsEn = "HTF 4H · EMA 21 / EMA 50"
        ),
        BuiltInIndicatorSpec(
            id = NativeIndicatorEvaluator.ID_STATS_TABLE,
            title = "Stats Table (Tabla Multi-TF)",
            descEs = "Tabla resumen flotante en esquina con sesgo 15m/1H/4H/1D, RSI y ATR%",
            descEn = "Corner summary table with 15m/1H/4H/1D bias, RSI & ATR%",
            category = IndicatorCategory.STRATEGY,
            isOverlay = true,
            pineSource = """
//@version=6
indicator("Multi-TF Stats Table", overlay=true)
plot(ta.ema(close, 21), title="EMA 21", color=#CCFF00, linewidth=1, force_overlay=true)
            """.trimIndent(),
            isNative = true,
            defaultParamsEs = "RSI 14 · ATR 14 · Esquina Inf. Izq.",
            defaultParamsEn = "RSI 14 · ATR 14 · Bottom-Left corner"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "EMAs 9 / 21 / 55 / 200",
            defaultParamsEn = "EMAs 9 / 21 / 55 / 200"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "SMA 50 / SMA 200 + alertas",
            defaultParamsEn = "SMA 50 / SMA 200 + alerts"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo HMA 21",
            defaultParamsEn = "HMA Length 21"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Fuente hlc3 · Bandas ±1 SD (20)",
            defaultParamsEn = "Source hlc3 · ±1 SD bands (20)"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "ATR 10 · Factor 3.0",
            defaultParamsEn = "ATR 10 · Factor 3.0"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Inicio 0.02 · Paso 0.02 · Máx 0.2",
            defaultParamsEn = "Start 0.02 · Inc 0.02 · Max 0.2"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "9 / 26 / 52 · Desplazamiento 26",
            defaultParamsEn = "9 / 26 / 52 · Displacement 26"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 20 · StdDev 2.0",
            defaultParamsEn = "Length 20 · StdDev 2.0"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "EMA 20 · ATR Mult 1.5",
            defaultParamsEn = "EMA 20 · ATR Mult 1.5"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 20",
            defaultParamsEn = "Period 20"
        ),
        BuiltInIndicatorSpec(
            id = "cat_pivots",
            title = "Pivot Points Standard (P / R1 / R2 / S1 / S2)",
            descEs = "Niveles pivote diarios estándar institucionales",
            descEn = "Daily standard institutional Pivot, R1/R2 & S1/S2 levels",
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Sesión diaria · Niveles P, R1/R2, S1/S2",
            defaultParamsEn = "Daily session · P, R1/R2, S1/S2 levels"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 14 · OB 70 / OS 30",
            defaultParamsEn = "Length 14 · OB 70 / OS 30"
        ),
        BuiltInIndicatorSpec(
            id = "cat_ao",
            title = "Awesome Oscillator (AO 5/34)",
            descEs = "Diferencia SMA(5) - SMA(34) del punto medio HL/2 en histograma",
            descEn = "Bill Williams Awesome Oscillator (SMA 5 - SMA 34 of HL/2)",
            category = IndicatorCategory.OSCILLATOR,
            isOverlay = false,
            pineSource = """
//@version=6
indicator("Awesome Oscillator", overlay=false)
fast = input.int(5, "Fast SMA", minval=2)
slow = input.int(34, "Slow SMA", minval=5)
ao = ta.ao(fast, slow)
plot(ao, title="AO", color=#00E676, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "SMA rápida 5 · SMA lenta 34 (HL/2)",
            defaultParamsEn = "Fast SMA 5 · Slow SMA 34 (HL/2)"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Rápida 12 · Lenta 26 · Señal 9",
            defaultParamsEn = "Fast 12 · Slow 26 · Signal 9"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "K 14 · Suavizado K 3 · D 3",
            defaultParamsEn = "K 14 · Smooth K 3 · D 3"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "RSI 14 · Stoch 14 · 3 / 3",
            defaultParamsEn = "RSI 14 · Stoch 14 · 3 / 3"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 20",
            defaultParamsEn = "Length 20"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "DI 14 · Suavizado ADX 14",
            defaultParamsEn = "DI 14 · ADX Smooth 14"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo ATR 14",
            defaultParamsEn = "ATR Length 14"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "OBV + EMA 20",
            defaultParamsEn = "OBV + EMA 20"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 14",
            defaultParamsEn = "Length 14"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 14",
            defaultParamsEn = "Length 14"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 12",
            defaultParamsEn = "Length 12"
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
            """.trimIndent(),
            isNative = false,
            defaultParamsEs = "Periodo 10",
            defaultParamsEn = "Length 10"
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
        ),
        PineV6SnippetSpec(
            id = "vwap_bands",
            labelEs = "VWAP + Bandas",
            labelEn = "VWAP + Bands",
            source = """
//@version=6
indicator("VWAP Session Bands", overlay=true)
sdLen = input.int(20, "StDev Length", minval=5)
v = ta.vwap(hlc3)
d = ta.stdev(close, sdLen)
plot(v, title="VWAP", color=#FACC15, linewidth=2, force_overlay=true)
plot(v + d, title="VWAP +1SD", color=#38BDF8, linewidth=1, force_overlay=true)
plot(v - d, title="VWAP -1SD", color=#38BDF8, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "macd_rsi",
            labelEs = "MACD Impulso",
            labelEn = "MACD Momentum",
            source = """
//@version=6
indicator("MACD Momentum", overlay=false)
fast = input.int(12, "Fast", minval=1)
slow = input.int(26, "Slow", minval=1)
sig = input.int(9, "Signal", minval=1)
[m, s, h] = ta.macd(close, fast, slow, sig)
plot(m, title="MACD", color=#2962FF, linewidth=2, force_overlay=false)
plot(s, title="Signal", color=#FF9800, linewidth=2, force_overlay=false)
plot(h, title="Hist", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "cmf_obv",
            labelEs = "CMF Flujo (20)",
            labelEn = "CMF Flow (20)",
            source = """
//@version=6
indicator("Chaikin Money Flow", overlay=false)
len = input.int(20, "CMF Length", minval=2)
c = ta.cmf(len)
plot(c, title="CMF", color=#00E676, style=plot.style_histogram, force_overlay=false)
hline(0, "Zero", color=#6B7488)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "awesome_osc",
            labelEs = "Awesome Osc.",
            labelEn = "Awesome Osc.",
            source = """
//@version=6
indicator("Awesome Oscillator", overlay=false)
ao = ta.ao(5, 34)
plot(ao, title="AO", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
hline(0, "Zero", color=#6B7488)
            """.trimIndent()
        ),
        PineV6SnippetSpec(
            id = "donchian_breakout",
            labelEs = "Ruptura Donchian",
            labelEn = "Donchian Breakout",
            source = """
//@version=6
indicator("Donchian Breakout", overlay=true)
len = input.int(20, "Period", minval=2)
[mid, up, lo] = ta.donchian(len)
plot(up, title="Upper", color=#00E676, linewidth=2, force_overlay=true)
plot(mid, title="Mid", color=#9BA4B8, linewidth=1, force_overlay=true)
plot(lo, title="Lower", color=#FF3B69, linewidth=2, force_overlay=true)
            """.trimIndent()
        )
    )
}
