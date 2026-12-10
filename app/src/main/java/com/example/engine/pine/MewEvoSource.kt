package com.example.engine.pine

object MewEvoSource {
    const val MEW_EVO_ID = "builtin_mew_evo_v4"
    const val EMA_RSI_SAMPLE_ID = "builtin_ema_rsi_sample"
    const val ORB_SIMPLE_SAMPLE_ID = "builtin_vwap_orb_sample"

    val MEW_EVO_INPUT_DEFS: List<PineInputDef> = listOf(
        // MEW · Cálculo
        PineInputDef("emaLength1m", "EMA 1m", "MEW · Cálculo", PineInputType.IntInput(1, 200), "15"),
        PineInputDef("emaLength5m", "EMA 5m", "MEW · Cálculo", PineInputType.IntInput(1, 200), "12"),
        PineInputDef("emaLength15m", "EMA 15m", "MEW · Cálculo", PineInputType.IntInput(1, 200), "9"),
        PineInputDef("rsiLength", "Periodo RSI", "MEW · Cálculo", PineInputType.IntInput(1, 100), "14"),
        PineInputDef("rsiOB", "RSI sobrecompra", "MEW · Cálculo", PineInputType.FloatInput(0.0, 100.0, 0.5), "70.0"),
        PineInputDef("rsiMid", "RSI nivel medio", "MEW · Cálculo", PineInputType.FloatInput(0.0, 100.0, 0.5), "50.0"),
        PineInputDef("rsiOS", "RSI sobreventa", "MEW · Cálculo", PineInputType.FloatInput(0.0, 100.0, 0.5), "30.0"),
        PineInputDef("lbL", "Pivote barras izquierda", "MEW · Cálculo", PineInputType.IntInput(1, 30), "5"),
        PineInputDef("lbR", "Pivote barras derecha", "MEW · Cálculo", PineInputType.IntInput(1, 30), "3"),
        PineInputDef("tp1R", "Distancia TP1 (R)", "MEW · Cálculo", PineInputType.FloatInput(0.1, 10.0, 0.1), "1.0"),
        PineInputDef("tp2R", "Distancia TP2 (R)", "MEW · Cálculo", PineInputType.FloatInput(0.1, 15.0, 0.1), "2.0"),
        // MEW · Visual
        PineInputDef("showEMA", "Mostrar EMA", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("emaWidth", "Grosor EMA", "MEW · Visual", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("showRSI", "Mostrar RSI", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("rsiWidth", "Grosor RSI", "MEW · Visual", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("showRsiLevels", "Mostrar niveles RSI", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("showRsiFill", "Mostrar relleno OB/OS", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("showDivLines", "Mostrar líneas de divergencia", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("divNormalWidth", "Grosor divergencia Normal", "MEW · Visual", PineInputType.IntInput(1, 5), "1"),
        PineInputDef("divHqWidth", "Grosor divergencia HQ", "MEW · Visual", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("showTradeBoxes", "Mostrar zonas riesgo/beneficio", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("showTradeLines", "Mostrar líneas de operación", "MEW · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("entryLineWidth", "Entry · grosor", "MEW · Líneas", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("entryLineStyleInput", "Entry · estilo", "MEW · Líneas", PineInputType.StringOptionsInput(listOf("Sólida", "Discontinua", "Punteada")), "Sólida"),
        PineInputDef("slLineWidth", "SL · grosor", "MEW · Líneas", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("slLineStyleInput", "SL · estilo", "MEW · Líneas", PineInputType.StringOptionsInput(listOf("Sólida", "Discontinua", "Punteada")), "Sólida"),
        PineInputDef("tp1LineWidth", "TP1 · grosor", "MEW · Líneas", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("tp1LineStyleInput", "TP1 · estilo", "MEW · Líneas", PineInputType.StringOptionsInput(listOf("Sólida", "Discontinua", "Punteada")), "Sólida"),
        PineInputDef("tp2LineWidth", "TP2 · grosor", "MEW · Líneas", PineInputType.IntInput(1, 5), "2"),
        PineInputDef("tp2LineStyleInput", "TP2 · estilo", "MEW · Líneas", PineInputType.StringOptionsInput(listOf("Sólida", "Discontinua", "Punteada")), "Sólida"),
        PineInputDef(
            "priceLabelPosition",
            "Posición etiquetas",
            "MEW · Etiquetas",
            PineInputType.StringOptionsInput(listOf("Izquierda", "Derecha")),
            "Izquierda"
        ),
        PineInputDef(
            "priceLabelSizeInput",
            "Tamaño etiquetas de precio",
            "MEW · Etiquetas",
            PineInputType.StringOptionsInput(listOf("Minúscula", "Pequeña", "Normal", "Grande")),
            "Pequeña"
        ),
        PineInputDef("showSetupInEntryLabel", "Mostrar setup en Entry pendiente", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showEntryLabel", "Mostrar Entry", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showSlLabel", "Mostrar SL", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showTp1Label", "Mostrar TP1", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showTp2Label", "Mostrar TP2", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showWinLabel", "Mostrar WIN", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showLoseLabel", "Mostrar LOSE", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef("showNoEntryLabel", "Mostrar NO ENTRY", "MEW · Etiquetas", PineInputType.BoolInput, "true"),
        PineInputDef(
            "resultLabelSizeInput",
            "Tamaño etiquetas WIN/LOSE",
            "MEW · Etiquetas",
            PineInputType.StringOptionsInput(listOf("Minúscula", "Pequeña", "Normal", "Grande")),
            "Normal"
        ),
        // MEW · Historial y Dashboard
        PineInputDef(
            "historyMode",
            "Modo de historial",
            "MEW · Historial y Dashboard",
            PineInputType.StringOptionsInput(listOf("Historial oculto", "Automática", "Historial")),
            "Automática"
        ),
        PineInputDef("showLatestHidden", "Historial oculto · mostrar última/actual", "MEW · Historial y Dashboard", PineInputType.BoolInput, "true"),
        PineInputDef("showDashboard", "Mostrar Dashboard", "MEW · Historial y Dashboard", PineInputType.BoolInput, "true"),
        PineInputDef(
            "dashboardPositionInput",
            "Posición Dashboard",
            "MEW · Historial y Dashboard",
            PineInputType.StringOptionsInput(
                listOf(
                    "Superior izquierda", "Superior centro", "Superior derecha",
                    "Centro izquierda", "Centro", "Centro derecha",
                    "Inferior izquierda", "Inferior centro", "Inferior derecha"
                )
            ),
            "Superior derecha"
        ),
        // ORB EVO
        PineInputDef("useAutoSession", "Ventana automática según índice", "ORB · Ventana", PineInputType.BoolInput, "true"),
        PineInputDef("hStart", "Hora inicio (manual)", "ORB · Ventana", PineInputType.IntInput(0, 23), "8"),
        PineInputDef("mStart", "Minuto inicio (manual)", "ORB · Ventana", PineInputType.IntInput(0, 59), "30"),
        PineInputDef("hEnd", "Hora fin (manual)", "ORB · Ventana", PineInputType.IntInput(0, 23), "10"),
        PineInputDef("mEnd", "Minuto fin (manual)", "ORB · Ventana", PineInputType.IntInput(0, 59), "0"),
        PineInputDef("tzManual", "Zona horaria (manual)", "ORB · Ventana", PineInputType.StringTextInput, "UTC-5"),
        PineInputDef("boxWidth", "Ancho borde ORB", "ORB · Visual", PineInputType.IntInput(1, 4), "2"),
        PineInputDef("onlyToday", "Mostrar solo caja actual", "ORB · Visual", PineInputType.BoolInput, "true"),
        PineInputDef("atrLen", "Periodo ATR", "ORB · ATR y Amplitud", PineInputType.IntInput(5, 50), "14"),
        PineInputDef("ampFactor", "Factor de amplitud", "ORB · ATR y Amplitud", PineInputType.FloatInput(0.5, 2.0, 0.05), "1.0")
    )

    val MEW_EVO_SCRIPT_HEADER = """
//@version=6
// © rangfern
// Mew Evo — Fusión de Mew + ORB Evo v4
// · Mew completo (EMA, setups, dashboard) → no-índices, SOLO en 1m / 5m / 15m
// · Divergencias Mew                      → no-índices, cualquier TF (como en Mew original)
// · RSI + niveles + fills                 → universal, siempre visible
// · ORB Evo completo                      → solo índices, force_overlay
// · EMA 200 1H                            → solo índices
// · Oro (XAU/GOLD/ORO)                    → siempre tratado como NO-índice
indicator("Mew Evo", shorttitle="Mew Evo", overlay=false, format=format.price, max_lines_count=500, max_labels_count=500, max_boxes_count=500)

groupLogic = "MEW · Cálculo"
emaLength1m = input.int(15, "EMA 1m", minval=1, group=groupLogic)
emaLength5m = input.int(12, "EMA 5m", minval=1, group=groupLogic)
emaLength15m = input.int(9, "EMA 15m", minval=1, group=groupLogic)
rsiLength = input.int(14, "Periodo RSI", minval=1, group=groupLogic)
rsiOB = input.float(70.0, "RSI sobrecompra", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
rsiMid = input.float(50.0, "RSI nivel medio", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
rsiOS = input.float(30.0, "RSI sobreventa", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
lbL = input.int(5, "Pivote barras izquierda", minval=1, group=groupLogic)
lbR = input.int(3, "Pivote barras derecha", minval=1, group=groupLogic)
tp1R = input.float(1.0, "Distancia TP1 (R)", minval=0.1, step=0.1, group=groupLogic)
tp2R = input.float(2.0, "Distancia TP2 (R)", minval=0.1, step=0.1, group=groupLogic)

groupHistory = "MEW · Historial de operaciones"
historyMode = input.string("Automática", "Modo de historial", options=["Historial oculto", "Automática", "Historial"], group=groupHistory)
showLatestHidden = input.bool(true, "Historial oculto · mostrar última/actual", group=groupHistory)
showDashboard = input.bool(true, "Mostrar Dashboard", group="MEW · Dashboard")

orbTime = "ORB · Ventana"
useAutoSession = input.bool(true, "Calcular ventana automáticamente según índice", group=orbTime)
ampFactor = input.float(1.0, "Factor de amplitud", minval=0.5, maxval=2.0, step=0.05, group="ORB · Amplitud")
atrLen = input.int(14, "ATR", minval=5, maxval=50, group="ORB · ATR")

// Motor completo Mew Evo + ORB Evo v4 compilado nativamente en TradeCanvas Android.
// Puedes ajustar todos los parámetros en la pestaña Parámetros o crear scripts Pine v6 propios.
""".trimIndent()

    const val SUPERTREND_SAMPLE_ID = "builtin_supertrend_sample"
    const val BB_SQUEEZE_SAMPLE_ID = "builtin_bb_squeeze_sample"
    const val VWAP_BANDS_SAMPLE_ID = "builtin_vwap_bands_sample"
    const val MACD_MOMENTUM_SAMPLE_ID = "builtin_macd_momentum_sample"
    const val CMF_FLOW_SAMPLE_ID = "builtin_cmf_flow_sample"
    const val AWESOME_OSC_SAMPLE_ID = "builtin_awesome_osc_sample"
    const val DONCHIAN_BREAKOUT_SAMPLE_ID = "builtin_donchian_breakout_sample"

    val SAMPLE_EMA_RIBBON_RSI = """
//@version=6
indicator("EMA Ribbon & RSI Momentum", overlay=true)
fastLen = input.int(9, "EMA Fast", minval=1)
slowLen = input.int(21, "EMA Slow", minval=1)
trendLen = input.int(55, "EMA Trend", minval=1)
rsiLen = input.int(14, "RSI Length", minval=1)

emaFast = ta.ema(close, fastLen)
emaSlow = ta.ema(close, slowLen)
emaTrend = ta.ema(close, trendLen)
r = ta.rsi(close, rsiLen)

plot(emaFast, title="EMA Fast", color=#CCFF00, linewidth=2, force_overlay=true)
plot(emaSlow, title="EMA Slow", color=#2962FF, linewidth=2, force_overlay=true)
plot(emaTrend, title="EMA Trend", color=#FF9800, linewidth=1, force_overlay=true)
plot(r, title="RSI", color=#2962FF, linewidth=2, force_overlay=false)

bullCross = ta.crossover(emaFast, emaSlow)
bearCross = ta.crossunder(emaFast, emaSlow)
alertcondition(bullCross, "EMA Bull Cross", "Fast EMA crossed above Slow EMA")
alertcondition(bearCross, "EMA Bear Cross", "Fast EMA crossed below Slow EMA")
""".trimIndent()

    val SAMPLE_ATR_BANDS = """
//@version=6
indicator("ATR Volatility Channel", overlay=true)
len = input.int(20, "SMA Period", minval=2)
atrPeriod = input.int(14, "ATR Period", minval=2)
mult = input.float(1.5, "Band Multiplier", minval=0.2, step=0.1)

basis = ta.sma(close, len)
rangeAtr = ta.atr(atrPeriod)
upper = basis + rangeAtr * mult
lower = basis - rangeAtr * mult

plot(basis, title="Basis SMA", color=#CCFF00, linewidth=2, force_overlay=true)
plot(upper, title="Upper Band", color=#00E676, linewidth=1, force_overlay=true)
plot(lower, title="Lower Band", color=#FF3B69, linewidth=1, force_overlay=true)
""".trimIndent()

    val SAMPLE_SUPERTREND_SIGNALS = """
//@version=6
indicator("SuperTrend Flip Signals", overlay=true)
atrPeriod = input.int(10, "ATR Length", minval=2)
factor = input.float(3.0, "ATR Factor", minval=0.5, step=0.1)
[st, dir] = ta.supertrend(factor, atrPeriod)
plot(st, title="SuperTrend", color=#CCFF00, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(close, st), "SuperTrend Long", "Price flipped above SuperTrend")
alertcondition(ta.crossunder(close, st), "SuperTrend Short", "Price flipped below SuperTrend")
""".trimIndent()

    val SAMPLE_BB_SQUEEZE = """
//@version=6
indicator("BB Squeeze Momentum", overlay=false)
bbLen = input.int(20, "BB Length", minval=5)
kcLen = input.int(20, "KC Length", minval=5)
[mom, sqz] = ta.squeeze(bbLen, 2.0, kcLen, 1.5)
plot(mom, title="Squeeze Momentum", color=#00E676, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
""".trimIndent()

    val SAMPLE_VWAP_BANDS = """
//@version=6
indicator("Session VWAP + StDev Bands", overlay=true)
devLen = input.int(20, "StDev Period", minval=5)
v = ta.vwap(hlc3)
d = ta.stdev(close, devLen)
plot(v, title="VWAP", color=#FACC15, linewidth=2, force_overlay=true)
plot(v + d, title="VWAP +1SD", color=#38BDF8, linewidth=1, force_overlay=true)
plot(v - d, title="VWAP -1SD", color=#38BDF8, linewidth=1, force_overlay=true)
""".trimIndent()

    val SAMPLE_MACD_MOMENTUM = """
//@version=6
indicator("MACD Institutional Momentum", overlay=false)
fast = input.int(12, "Fast", minval=2)
slow = input.int(26, "Slow", minval=5)
sig = input.int(9, "Signal", minval=2)
[m, s, h] = ta.macd(close, fast, slow, sig)
plot(m, title="MACD", color=#2962FF, linewidth=2, force_overlay=false)
plot(s, title="Signal", color=#FF9800, linewidth=2, force_overlay=false)
plot(h, title="Histogram", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
""".trimIndent()

    val SAMPLE_CMF_FLOW = """
//@version=6
indicator("Chaikin Money Flow (20)", overlay=false)
len = input.int(20, "CMF Period", minval=2)
c = ta.cmf(len)
plot(c, title="CMF", color=#00E676, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
""".trimIndent()

    val SAMPLE_AWESOME_OSC = """
//@version=6
indicator("Awesome Oscillator (5/34)", overlay=false)
fast = input.int(5, "Fast SMA", minval=2)
slow = input.int(34, "Slow SMA", minval=5)
ao = ta.ao(fast, slow)
plot(ao, title="AO", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
""".trimIndent()

    val SAMPLE_DONCHIAN_BREAKOUT = """
//@version=6
indicator("Donchian Breakout (20)", overlay=true)
len = input.int(20, "Channel Length", minval=2)
[mid, up, lo] = ta.donchian(len)
plot(up, title="Upper Channel", color=#00E676, linewidth=2, force_overlay=true)
plot(mid, title="Mid Channel", color=#9BA4B8, linewidth=1, force_overlay=true)
plot(lo, title="Lower Channel", color=#FF3B69, linewidth=2, force_overlay=true)
alertcondition(ta.crossover(close, up[1]), "Breakout High", "Price broke Donchian Upper")
""".trimIndent()

    data class BundledSampleScript(
        val id: String,
        val title: String,
        val sourceCode: String
    )

    val BUNDLED_SAMPLE_SCRIPTS: List<BundledSampleScript> = listOf(
        BundledSampleScript(EMA_RSI_SAMPLE_ID, "EMA Ribbon & RSI Momentum", SAMPLE_EMA_RIBBON_RSI),
        BundledSampleScript(ORB_SIMPLE_SAMPLE_ID, "ATR Volatility Channel", SAMPLE_ATR_BANDS),
        BundledSampleScript(SUPERTREND_SAMPLE_ID, "SuperTrend Flip Signals", SAMPLE_SUPERTREND_SIGNALS),
        BundledSampleScript(BB_SQUEEZE_SAMPLE_ID, "BB Squeeze Momentum", SAMPLE_BB_SQUEEZE),
        BundledSampleScript(VWAP_BANDS_SAMPLE_ID, "Session VWAP + StDev Bands", SAMPLE_VWAP_BANDS),
        BundledSampleScript(MACD_MOMENTUM_SAMPLE_ID, "MACD Institutional Momentum", SAMPLE_MACD_MOMENTUM),
        BundledSampleScript(CMF_FLOW_SAMPLE_ID, "Chaikin Money Flow (20)", SAMPLE_CMF_FLOW),
        BundledSampleScript(AWESOME_OSC_SAMPLE_ID, "Awesome Oscillator (5/34)", SAMPLE_AWESOME_OSC),
        BundledSampleScript(DONCHIAN_BREAKOUT_SAMPLE_ID, "Donchian Breakout (20)", SAMPLE_DONCHIAN_BREAKOUT)
    )
}
