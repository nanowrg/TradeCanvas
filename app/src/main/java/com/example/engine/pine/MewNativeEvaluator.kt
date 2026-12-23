package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Native Kotlin port of the user's lightweight "Mew" Pine v6 indicator (© rangfern).
 * Zero interpreter overhead: evaluates EMA (1m/5m/15m), RSI + levels (universal),
 * divergence chains (non-indices, any TF), back-dated + real-time trade setups
 * (Entry/SL/TP1 at configurable R), WIN/LOSE/NO ENTRY tracking (last 5 trades),
 * and optional native overlay boxes/lines/labels with live WIN +XR updates.
 */
class MewNativeEvaluator {

    companion object {
        const val MEW_ID = "builtin_mew_v1"
        const val MEW_TITLE = "Mew"

        private const val G_EMA = "01 · MEW · EMA"
        private const val G_RSI = "02 · MEW · RSI y Niveles"
        private const val G_DIV = "03 · MEW · Divergencias"
        private const val G_LVL = "04 · MEW · Entry / SL / TP1"
        private const val G_RES = "05 · MEW · Resultado"
        private const val G_NAT = "06 · MEW · Nativo force_overlay"

        private val LINE_STYLE_OPTIONS = listOf("Sólida", "Discontinua", "Punteada")
        private val LABEL_SIZE_OPTIONS = listOf("Minúscula", "Pequeña", "Normal", "Grande")
        private val PRICE_POS_OPTIONS = listOf("Izquierda", "Derecha")
        private val FLAT_JSON_PAIR_REGEX =
            Regex(""""([^"]+)"\s*:\s*(?:"((?:\\.|[^"\\])*)"|(true|false|-?\d+(?:\.\d+)?))""")

        val INPUT_DEFS: List<PineInputDef> = listOf(
            // 01 · MEW · EMA
            PineInputDef("showEMA", "Mostrar EMA", G_EMA, PineInputType.BoolInput, "true"),
            PineInputDef("emaLength1m", "EMA 1m", G_EMA, PineInputType.IntInput(1, 500), "15"),
            PineInputDef("emaLength5m", "EMA 5m", G_EMA, PineInputType.IntInput(1, 500), "12"),
            PineInputDef("emaLength15m", "EMA 15m", G_EMA, PineInputType.IntInput(1, 500), "9"),
            PineInputDef("emaWidth", "Grosor EMA", G_EMA, PineInputType.IntInput(1, 5), "2"),
            PineInputDef("emaColor", "Color EMA", G_EMA, PineInputType.ColorInput, "#FF2196F3"),

            // 02 · MEW · RSI y Niveles
            PineInputDef("showRSI", "Mostrar RSI", G_RSI, PineInputType.BoolInput, "true"),
            PineInputDef("rsiLength", "Periodo RSI", G_RSI, PineInputType.IntInput(1, 200), "14"),
            PineInputDef("rsiWidth", "Grosor RSI", G_RSI, PineInputType.IntInput(1, 5), "2"),
            PineInputDef("rsiColor", "Color RSI", G_RSI, PineInputType.ColorInput, "#FF2962FF"),
            PineInputDef("enableRsiTint", "Colorear RSI en OB/OS", G_RSI, PineInputType.BoolInput, "false"),
            PineInputDef("rsiTintTransp", "Transparencia tinte OB/OS", G_RSI, PineInputType.IntInput(0, 100), "40"),
            PineInputDef("rsiObTintColor", "Tinte RSI sobrecompra", G_RSI, PineInputType.ColorInput, "#FF4CAF50"),
            PineInputDef("rsiOsTintColor", "Tinte RSI sobreventa", G_RSI, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("showRsiLevels", "Mostrar niveles RSI", G_RSI, PineInputType.BoolInput, "true"),
            PineInputDef("rsiOB", "RSI sobrecompra", G_RSI, PineInputType.FloatInput(0.0, 100.0, 0.1), "70.0"),
            PineInputDef("rsiMid", "RSI nivel medio", G_RSI, PineInputType.FloatInput(0.0, 100.0, 0.1), "50.0"),
            PineInputDef("rsiOS", "RSI sobreventa", G_RSI, PineInputType.FloatInput(0.0, 100.0, 0.1), "30.0"),
            PineInputDef("rsiLevelWidth", "Grosor niveles RSI", G_RSI, PineInputType.IntInput(1, 5), "1"),
            PineInputDef("rsiObColor", "Color nivel sobrecompra", G_RSI, PineInputType.ColorInput, "#FF787B86"),
            PineInputDef("rsiMidColor", "Color nivel medio", G_RSI, PineInputType.ColorInput, "#FF787B86"),
            PineInputDef("rsiOsColor", "Color nivel sobreventa", G_RSI, PineInputType.ColorInput, "#FF787B86"),

            // 03 · MEW · Divergencias
            PineInputDef("showDivLines", "Mostrar líneas de divergencia", G_DIV, PineInputType.BoolInput, "true"),
            PineInputDef("maxDivLines", "Máx. líneas de divergencia", G_DIV, PineInputType.IntInput(1, 80), "20"),
            PineInputDef("lbL", "Pivote barras izquierda", G_DIV, PineInputType.IntInput(1, 4999), "5"),
            PineInputDef("lbR", "Pivote barras derecha", G_DIV, PineInputType.IntInput(1, 4999), "3"),
            PineInputDef("divNormalWidth", "Grosor div. Normal", G_DIV, PineInputType.IntInput(1, 5), "1"),
            PineInputDef("divHqWidth", "Grosor div. HQ", G_DIV, PineInputType.IntInput(1, 5), "2"),
            PineInputDef("divNormalTransp", "Transparencia div. Normal", G_DIV, PineInputType.IntInput(0, 100), "55"),
            PineInputDef("bullHqColor", "Color LONG HQ", G_DIV, PineInputType.ColorInput, "#FF93FF00"),
            PineInputDef("bullNormalColor", "Color LONG Normal", G_DIV, PineInputType.ColorInput, "#FF93FF00"),
            PineInputDef("bearHqColor", "Color SHORT HQ", G_DIV, PineInputType.ColorInput, "#FFE91E63"),
            PineInputDef("bearNormalColor", "Color SHORT Normal", G_DIV, PineInputType.ColorInput, "#FFE91E63"),

            // 04 · MEW · Entry / SL / TP1
            PineInputDef("showPlotEntries", "Mostrar Entry / SL / TP1", G_LVL, PineInputType.BoolInput, "true"),
            PineInputDef("tp1R", "Distancia TP1 (R)", G_LVL, PineInputType.FloatInput(0.1, 20.0, 0.1), "2.0"),
            PineInputDef("plotHoldBars", "Mín. velas visibles por trade", G_LVL, PineInputType.IntInput(1, 50), "12"),
            PineInputDef("entryLineWidth", "Grosor Entry", G_LVL, PineInputType.IntInput(1, 5), "4"),
            PineInputDef("entryPendingColor", "Color Entry pendiente", G_LVL, PineInputType.ColorInput, "#FFFFD54F"),
            PineInputDef("entryFilledColor", "Color Entry ejecutada", G_LVL, PineInputType.ColorInput, "#FF00E5FF"),
            PineInputDef("slLineWidth", "Grosor SL", G_LVL, PineInputType.IntInput(1, 5), "4"),
            PineInputDef("slLineColor", "Color SL", G_LVL, PineInputType.ColorInput, "#FFFF1744"),
            PineInputDef("tp1LineWidth", "Grosor TP1 (2R)", G_LVL, PineInputType.IntInput(1, 5), "4"),
            PineInputDef("tp1LineColor", "Color TP1 (2R)", G_LVL, PineInputType.ColorInput, "#FF00C853"),

            // 05 · MEW · Resultado
            PineInputDef("showResultPlots", "Mostrar puntos de resultado", G_RES, PineInputType.BoolInput, "true"),
            PineInputDef("resultPlotWidth", "Grosor punto resultado", G_RES, PineInputType.IntInput(1, 5), "4"),
            PineInputDef("showWinLabel", "Mostrar WIN", G_RES, PineInputType.BoolInput, "true"),
            PineInputDef("winLabelBg", "Color WIN", G_RES, PineInputType.ColorInput, "#FF00E676"),
            PineInputDef("winLabelText", "Texto WIN (nativo)", G_RES, PineInputType.ColorInput, "#FF000000"),
            PineInputDef("showLoseLabel", "Mostrar LOSE", G_RES, PineInputType.BoolInput, "true"),
            PineInputDef("loseLabelBg", "Color LOSE", G_RES, PineInputType.ColorInput, "#FFFF1744"),
            PineInputDef("loseLabelText", "Texto LOSE (nativo)", G_RES, PineInputType.ColorInput, "#FFFFFFFF"),
            PineInputDef("showNoEntryLabel", "Mostrar NO ENTRY", G_RES, PineInputType.BoolInput, "true"),
            PineInputDef("noEntryLabelBg", "Color NO ENTRY", G_RES, PineInputType.ColorInput, "#FFFF9100"),
            PineInputDef("noEntryLabelText", "Texto NO ENTRY (nativo)", G_RES, PineInputType.ColorInput, "#FFFFFFFF"),
            PineInputDef("resultLabelSizeInput", "Tamaño etiqueta resultado (nativo)", G_RES, PineInputType.StringOptionsInput(LABEL_SIZE_OPTIONS), "Normal"),

            // 06 · MEW · Nativo force_overlay
            PineInputDef("enableNativeOverlay", "Activar dibujos nativos (Linux/TV)", G_NAT, PineInputType.BoolInput, "false"),
            PineInputDef("showTradeBoxes", "Mostrar zonas riesgo/beneficio", G_NAT, PineInputType.BoolInput, "false"),
            PineInputDef("tradeBoxBorderWidth", "Grosor borde zonas", G_NAT, PineInputType.IntInput(0, 5), "1"),
            PineInputDef("tradeBoxBgTransp", "Transparencia relleno zonas", G_NAT, PineInputType.IntInput(0, 100), "86"),
            PineInputDef("tradeBoxBorderTransp", "Transparencia borde zonas", G_NAT, PineInputType.IntInput(0, 100), "60"),
            PineInputDef("longProfitBg", "LONG beneficio relleno", G_NAT, PineInputType.ColorInput, "#FF4CAF50"),
            PineInputDef("longProfitBorder", "LONG beneficio borde", G_NAT, PineInputType.ColorInput, "#FF4CAF50"),
            PineInputDef("longRiskBg", "LONG riesgo relleno", G_NAT, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("longRiskBorder", "LONG riesgo borde", G_NAT, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("shortProfitBg", "SHORT beneficio relleno", G_NAT, PineInputType.ColorInput, "#FF4CAF50"),
            PineInputDef("shortProfitBorder", "SHORT beneficio borde", G_NAT, PineInputType.ColorInput, "#FF4CAF50"),
            PineInputDef("shortRiskBg", "SHORT riesgo relleno", G_NAT, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("shortRiskBorder", "SHORT riesgo borde", G_NAT, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("showTradeLines", "Mostrar líneas nativas de operación", G_NAT, PineInputType.BoolInput, "false"),
            PineInputDef("entryLineStyleInput", "Estilo línea Entry nativa", G_NAT, PineInputType.StringOptionsInput(LINE_STYLE_OPTIONS), "Sólida"),
            PineInputDef("slLineStyleInput", "Estilo línea SL nativa", G_NAT, PineInputType.StringOptionsInput(LINE_STYLE_OPTIONS), "Sólida"),
            PineInputDef("tp1LineStyleInput", "Estilo línea TP1 nativa", G_NAT, PineInputType.StringOptionsInput(LINE_STYLE_OPTIONS), "Sólida"),
            PineInputDef("priceLabelPosition", "Posición etiquetas precio", G_NAT, PineInputType.StringOptionsInput(PRICE_POS_OPTIONS), "Izquierda"),
            PineInputDef("priceLabelSizeInput", "Tamaño etiquetas precio", G_NAT, PineInputType.StringOptionsInput(LABEL_SIZE_OPTIONS), "Pequeña"),
            PineInputDef("showSetupInEntryLabel", "Mostrar tipo setup en Entry", G_NAT, PineInputType.BoolInput, "true"),
            PineInputDef("showEntryLabel", "Mostrar etiqueta Entry", G_NAT, PineInputType.BoolInput, "true"),
            PineInputDef("entryLabelBg", "Fondo Entry pendiente", G_NAT, PineInputType.ColorInput, "#FF787B86"),
            PineInputDef("entryFilledLabelBg", "Fondo Entry ejecutada", G_NAT, PineInputType.ColorInput, "#FF2196F3"),
            PineInputDef("entryLabelText", "Texto Entry", G_NAT, PineInputType.ColorInput, "#FFFFFFFF"),
            PineInputDef("showSlLabel", "Mostrar etiqueta SL", G_NAT, PineInputType.BoolInput, "true"),
            PineInputDef("slLabelBg", "Fondo SL", G_NAT, PineInputType.ColorInput, "#FFF44336"),
            PineInputDef("slLabelText", "Texto SL", G_NAT, PineInputType.ColorInput, "#FFFFFFFF"),
            PineInputDef("showTp1Label", "Mostrar etiqueta TP1", G_NAT, PineInputType.BoolInput, "true"),
            PineInputDef("tp1LabelBg", "Fondo TP1", G_NAT, PineInputType.ColorInput, "#FF00C853"),
            PineInputDef("tp1LabelText", "Texto TP1", G_NAT, PineInputType.ColorInput, "#FFFFFFFF")
        )

        val HEADER_SOURCE: String = """
//@version=6
// © rangfern — Ejecución nativa en Kotlin (TradeCanvas)
indicator("Mew", shorttitle="Mew", overlay=false, format=format.price, max_lines_count=100, max_labels_count=50, max_boxes_count=20)
// Todos los parámetros son editables desde la pestaña Inputs.
        """.trimIndent()

        /**
         * Exact index exclusion check from the user's Mew script:
         * Crypto and Gold (XAU/GOLD/ORO) are ALWAYS treated as non-index (allowed = false).
         */
        internal fun isExcludedIndex(symbolMeta: SymbolMeta): Boolean {
            if (symbolMeta.assetClass == AssetClass.CRYPTO) return false
            val tickerL = symbolMeta.symbol.lowercase(Locale.US)
            val rootL = tickerL.substringBefore('=').substringBefore('.').substringBefore(':').removePrefix("^")
            val isGold = tickerL.contains("xau") || tickerL.contains("gold") || tickerL.contains("oro") ||
                rootL == "xauusd" || rootL == "gold" || rootL == "xau"
            if (isGold) return false

            val isSP = tickerL.contains("spx") || tickerL.contains("sp500") || tickerL.contains("us500") ||
                tickerL.contains("spy") || rootL == "es" || rootL == "gspc"
            val isNQ = tickerL.contains("ndx") || tickerL.contains("nas100") || tickerL.contains("us100") ||
                tickerL.contains("qqq") || rootL == "nq"
            val isRTY = tickerL.contains("rut") || tickerL.contains("us2000") || tickerL.contains("iwm") ||
                rootL == "rty"
            val isJP225 = tickerL.contains("jp225") || tickerL.contains("ni225") || tickerL.contains("nkd") ||
                rootL == "jp225" || rootL == "ni225" || rootL == "nkd"
            val isDAX = tickerL.contains("dax") || tickerL.contains("fdax") || rootL == "dax" || rootL == "fdax"
            val isFTSE = tickerL.contains("ftse") || tickerL.contains("uk100") || rootL == "ftse" || rootL == "z"
            val isSX5E = tickerL.contains("sx5e") || tickerL.contains("stoxx50") || rootL == "sx5e"
            val isHSI = tickerL.contains("hsi") || tickerL.contains("hangseng") || rootL == "hsi"
            val isASX = tickerL.contains("asx") || tickerL.contains("aus200") || rootL == "ap"

            return isSP || isNQ || isRTY || isJP225 || isDAX || isFTSE || isSX5E || isHSI || isASX
        }

        private fun lineStyleOf(name: String): PineLineStyle = when (name) {
            "Discontinua" -> PineLineStyle.DASHED
            "Punteada" -> PineLineStyle.DOTTED
            else -> PineLineStyle.SOLID
        }

        private fun labelSizeOf(name: String): PineTextSize = when (name) {
            "Minúscula" -> PineTextSize.TINY
            "Normal" -> PineTextSize.NORMAL
            "Grande" -> PineTextSize.LARGE
            else -> PineTextSize.SMALL
        }

        private fun withTransp(color: Color, transp: Int): Color {
            val alpha = ((100 - transp.coerceIn(0, 100)) / 100f).coerceIn(0f, 1f)
            return color.copy(alpha = alpha)
        }

        private fun formatR(value: Double): String {
            val formatted = String.format(Locale.US, "%.2f", value)
            return formatted.trimEnd('0').trimEnd('.')
        }
    }

    private val overridesCacheLock = Any()
    private val overridesCache = object : LinkedHashMap<String, Map<String, String>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean = size > 8
    }

    private class MutBox(
        val left: Int,
        var top: Double,
        var right: Int,
        var bottom: Double,
        val borderColor: Color,
        val bgColor: Color,
        val borderWidth: Int
    ) {
        fun toPineBox(): PineBox = PineBox(
            leftBarIndex = left,
            topPrice = top,
            rightBarIndex = right,
            bottomPrice = bottom,
            borderColor = borderColor,
            bgColor = bgColor,
            borderWidth = borderWidth,
            forceOverlay = true
        )
    }

    private class MutLine(
        val x1: Int,
        val y1: Double,
        var x2: Int,
        val y2: Double,
        var color: Color,
        val width: Int,
        val style: PineLineStyle
    ) {
        fun toPineLine(): PineLine = PineLine(
            x1BarIndex = x1,
            y1 = y1,
            x2BarIndex = x2,
            y2 = y2,
            color = color,
            width = width,
            style = style,
            forceOverlay = true
        )
    }

    private class MutLabel(
        var x: Int,
        val y: Double,
        var text: String,
        val style: PineLabelStyle,
        var bgColor: Color,
        var textColor: Color,
        val size: PineTextSize
    ) {
        fun toPineLabel(): PineLabel = PineLabel(
            barIndex = x,
            price = y,
            text = text,
            style = style,
            bgColor = bgColor,
            textColor = textColor,
            size = size,
            forceOverlay = true
        )
    }

    private class WinTracker(
        val dir: Int,
        val entry: Double,
        val risk: Double,
        var maxR: Double,
        val startBar: Int,
        val label: MutLabel,
        val seq: Int
    )

    fun evaluate(
        scriptId: String = MEW_ID,
        scriptTitle: String = MEW_TITLE,
        candles: List<Candle>,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        overridesJson: String,
        series: CandleSeriesSnapshot? = null
    ): IndicatorRenderModel {
        val n = candles.size
        if (n == 0) {
            return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle, hasSubpane = true)
        }

        val overrides = parseOverrides(overridesJson)
        fun boolIn(k: String, d: Boolean): Boolean = overrides[k]?.equals("true", ignoreCase = true) ?: d
        fun intIn(k: String, d: Int, minV: Int, maxV: Int): Int = (overrides[k]?.toIntOrNull() ?: d).coerceIn(minV, maxV)
        fun floatIn(k: String, d: Double, minV: Double, maxV: Double): Double =
            (overrides[k]?.replace(',', '.')?.toDoubleOrNull() ?: d).coerceIn(minV, maxV)
        fun strIn(k: String, d: String): String = overrides[k]?.takeIf { it.isNotBlank() } ?: d
        fun colorIn(k: String, defHex: String): Color {
            val parsed = PlotStyleOverrides.parseColorLong(overrides[k])
                ?: PlotStyleOverrides.parseColorLong(defHex)
                ?: 0xFFFFFFFFL
            return Color(parsed.toInt())
        }

        // 01 · EMA
        val showEMA = boolIn("showEMA", true)
        val emaLength1m = intIn("emaLength1m", 15, 1, 500)
        val emaLength5m = intIn("emaLength5m", 12, 1, 500)
        val emaLength15m = intIn("emaLength15m", 9, 1, 500)
        val emaWidth = intIn("emaWidth", 2, 1, 5)
        val emaColor = colorIn("emaColor", "#FF2196F3")

        // 02 · RSI
        val showRSI = boolIn("showRSI", true)
        val rsiLength = intIn("rsiLength", 14, 1, 200)
        val rsiWidth = intIn("rsiWidth", 2, 1, 5)
        val rsiColor = colorIn("rsiColor", "#FF2962FF")
        val enableRsiTint = boolIn("enableRsiTint", false)
        val rsiTintTransp = intIn("rsiTintTransp", 40, 0, 100)
        val rsiObTintColor = colorIn("rsiObTintColor", "#FF4CAF50")
        val rsiOsTintColor = colorIn("rsiOsTintColor", "#FFF44336")
        val showRsiLevels = boolIn("showRsiLevels", true)
        val rsiOB = floatIn("rsiOB", 70.0, 0.0, 100.0)
        val rsiMid = floatIn("rsiMid", 50.0, 0.0, 100.0)
        val rsiOS = floatIn("rsiOS", 30.0, 0.0, 100.0)
        val rsiLevelWidth = intIn("rsiLevelWidth", 1, 1, 5)
        val rsiObColor = colorIn("rsiObColor", "#FF787B86")
        val rsiMidColor = colorIn("rsiMidColor", "#FF787B86")
        val rsiOsColor = colorIn("rsiOsColor", "#FF787B86")

        // 03 · Divergences
        val showDivLines = boolIn("showDivLines", true)
        val maxDivLines = intIn("maxDivLines", 20, 1, 80)
        val lbL = intIn("lbL", 5, 1, 4999)
        val lbR = intIn("lbR", 3, 1, 4999)
        val divNormalWidth = intIn("divNormalWidth", 1, 1, 5)
        val divHqWidth = intIn("divHqWidth", 2, 1, 5)
        val divNormalTransp = intIn("divNormalTransp", 55, 0, 100)
        val bullHqColor = colorIn("bullHqColor", "#FF93FF00")
        val bullNormalColor = colorIn("bullNormalColor", "#FF93FF00")
        val bearHqColor = colorIn("bearHqColor", "#FFE91E63")
        val bearNormalColor = colorIn("bearNormalColor", "#FFE91E63")

        // 04 · Entry / SL / TP1
        val showPlotEntries = boolIn("showPlotEntries", true)
        val tp1R = floatIn("tp1R", 2.0, 0.1, 20.0)
        val plotHoldBars = intIn("plotHoldBars", 12, 1, 50)
        val entryLineWidth = intIn("entryLineWidth", 4, 1, 5)
        val entryPendingColor = colorIn("entryPendingColor", "#FFFFD54F")
        val entryFilledColor = colorIn("entryFilledColor", "#FF00E5FF")
        val slLineWidth = intIn("slLineWidth", 4, 1, 5)
        val slLineColor = colorIn("slLineColor", "#FFFF1744")
        val tp1LineWidth = intIn("tp1LineWidth", 4, 1, 5)
        val tp1LineColor = colorIn("tp1LineColor", "#FF00C853")

        // 05 · Result
        val showResultPlots = boolIn("showResultPlots", true)
        val resultPlotWidth = intIn("resultPlotWidth", 4, 1, 5)
        val showWinLabel = boolIn("showWinLabel", true)
        val winLabelBg = colorIn("winLabelBg", "#FF00E676")
        val winLabelText = colorIn("winLabelText", "#FF000000")
        val showLoseLabel = boolIn("showLoseLabel", true)
        val loseLabelBg = colorIn("loseLabelBg", "#FFFF1744")
        val loseLabelText = colorIn("loseLabelText", "#FFFFFFFF")
        val showNoEntryLabel = boolIn("showNoEntryLabel", true)
        val noEntryLabelBg = colorIn("noEntryLabelBg", "#FFFF9100")
        val noEntryLabelText = colorIn("noEntryLabelText", "#FFFFFFFF")
        val resultLabelSize = labelSizeOf(strIn("resultLabelSizeInput", "Normal"))

        // 06 · Native force_overlay
        val enableNativeOverlay = boolIn("enableNativeOverlay", false)
        val showTradeBoxes = boolIn("showTradeBoxes", false)
        val tradeBoxBorderWidth = intIn("tradeBoxBorderWidth", 1, 0, 5)
        val tradeBoxBgTransp = intIn("tradeBoxBgTransp", 86, 0, 100)
        val tradeBoxBorderTransp = intIn("tradeBoxBorderTransp", 60, 0, 100)
        val longProfitBg = colorIn("longProfitBg", "#FF4CAF50")
        val longProfitBorder = colorIn("longProfitBorder", "#FF4CAF50")
        val longRiskBg = colorIn("longRiskBg", "#FFF44336")
        val longRiskBorder = colorIn("longRiskBorder", "#FFF44336")
        val shortProfitBg = colorIn("shortProfitBg", "#FF4CAF50")
        val shortProfitBorder = colorIn("shortProfitBorder", "#FF4CAF50")
        val shortRiskBg = colorIn("shortRiskBg", "#FFF44336")
        val shortRiskBorder = colorIn("shortRiskBorder", "#FFF44336")
        val showTradeLines = boolIn("showTradeLines", false)
        val entryLineStyle = lineStyleOf(strIn("entryLineStyleInput", "Sólida"))
        val slLineStyle = lineStyleOf(strIn("slLineStyleInput", "Sólida"))
        val tp1LineStyle = lineStyleOf(strIn("tp1LineStyleInput", "Sólida"))
        val priceLabelsOnLeft = strIn("priceLabelPosition", "Izquierda") == "Izquierda"
        val priceLabelStyle = if (priceLabelsOnLeft) PineLabelStyle.LABEL_RIGHT else PineLabelStyle.LABEL_LEFT
        val priceLabelSize = labelSizeOf(strIn("priceLabelSizeInput", "Pequeña"))
        val showSetupInEntryLabel = boolIn("showSetupInEntryLabel", true)
        val showEntryLabel = boolIn("showEntryLabel", true)
        val entryLabelBg = colorIn("entryLabelBg", "#FF787B86")
        val entryFilledLabelBg = colorIn("entryFilledLabelBg", "#FF2196F3")
        val entryLabelText = colorIn("entryLabelText", "#FFFFFFFF")
        val showSlLabel = boolIn("showSlLabel", true)
        val slLabelBg = colorIn("slLabelBg", "#FFF44336")
        val slLabelText = colorIn("slLabelText", "#FFFFFFFF")
        val showTp1Label = boolIn("showTp1Label", true)
        val tp1LabelBg = colorIn("tp1LabelBg", "#FF00C853")
        val tp1LabelText = colorIn("tp1LabelText", "#FFFFFFFF")

        val allowed = isExcludedIndex(symbolMeta)
        val is1m = timeframe == Timeframe.M1
        val is5m = timeframe == Timeframe.M5
        val is15m = timeframe == Timeframe.M15
        val isSupported = !allowed && (is1m || is5m || is15m)
        val maxChainMs: Long? = when {
            is15m -> 2L * 24L * 60L * 60_000L
            is1m -> 240L * 60_000L
            is5m -> 480L * 60_000L
            else -> null
        }

        val minTick = if (symbolMeta.minTick > 0.0) symbolMeta.minTick else 0.01
        val highArr = series?.high ?: DoubleArray(n) { candles[it].high }
        val lowArr = series?.low ?: DoubleArray(n) { candles[it].low }
        val closeArr = series?.close ?: DoubleArray(n) { candles[it].close }
        val timeArr = series?.timeMs ?: LongArray(n) { candles[it].openTimeMs }

        val emaArr = when {
            is1m -> PineTechnicalLib.ema(closeArr, emaLength1m)
            is5m -> PineTechnicalLib.ema(closeArr, emaLength5m)
            is15m -> PineTechnicalLib.ema(closeArr, emaLength15m)
            else -> DoubleArray(n) { Double.NaN }
        }
        val rsiArr = PineTechnicalLib.rsi(closeArr, rsiLength)
        val lowPeakArr = PineTechnicalLib.pivotLow(rsiArr, lbL, lbR)
        val highPeakArr = PineTechnicalLib.pivotHigh(rsiArr, lbL, lbR)

        // Overlay plot series buffers
        val pendingEntryPlot = DoubleArray(n) { Double.NaN }
        val filledEntryPlot = DoubleArray(n) { Double.NaN }
        val slPlot = DoubleArray(n) { Double.NaN }
        val tp1Plot = DoubleArray(n) { Double.NaN }
        val winPlot = DoubleArray(n) { Double.NaN }
        val losePlot = DoubleArray(n) { Double.NaN }
        val noEntryPlot = DoubleArray(n) { Double.NaN }

        // Drawings buffers
        val divLines = ArrayList<PineLine>()
        val recentDetailBoxes = ArrayList<MutBox?>()
        val recentDetailLines = ArrayList<MutLine?>()
        val recentDetailLabels = ArrayList<MutLabel?>()
        val recentResultLabels = ArrayList<MutLabel?>()
        val recentResultSeqs = ArrayList<Int>()
        val winTrackers = ArrayList<WinTracker>()
        val alerts = ArrayList<PineAlertTrigger>()

        fun registerDivLine(ln: PineLine) {
            divLines.add(ln)
            while (divLines.size > maxDivLines) {
                divLines.removeAt(0)
            }
        }

        fun setTradeResult(lbl: MutLabel?) {
            if (recentResultLabels.isNotEmpty()) {
                recentResultLabels[recentResultLabels.lastIndex] = lbl
            }
        }

        fun registerTradeDetails(
            profitBx: MutBox?,
            riskBx: MutBox?,
            entryLn: MutLine?,
            stopLn: MutLine?,
            targetLn: MutLine?,
            entryLbl: MutLabel?,
            stopLbl: MutLabel?,
            targetLbl: MutLabel?,
            tSeq: Int
        ) {
            recentDetailBoxes.add(profitBx)
            recentDetailBoxes.add(riskBx)
            recentDetailLines.add(entryLn)
            recentDetailLines.add(stopLn)
            recentDetailLines.add(targetLn)
            recentDetailLabels.add(entryLbl)
            recentDetailLabels.add(stopLbl)
            recentDetailLabels.add(targetLbl)
            recentResultLabels.add(null)
            recentResultSeqs.add(tSeq)
            while (recentDetailBoxes.size > 10) recentDetailBoxes.removeAt(0)
            while (recentDetailLines.size > 15) recentDetailLines.removeAt(0)
            while (recentDetailLabels.size > 15) recentDetailLabels.removeAt(0)
            while (recentResultLabels.size > 5) {
                recentResultLabels.removeAt(0)
                val oldSeq = recentResultSeqs.removeAt(0)
                winTrackers.removeAll { it.seq == oldSeq }
            }
        }

        // Divergence & setup state
        var prevLowRsi = Double.NaN
        var prevLowPrice = Double.NaN
        var prevLowBar = -1
        var bullTouched50 = false
        var prevHighRsi = Double.NaN
        var prevHighPrice = Double.NaN
        var prevHighBar = -1
        var bearTouched50 = false

        val minSincePrevLowArr = DoubleArray(n) { Double.NaN }
        val maxSincePrevHighArr = DoubleArray(n) { Double.NaN }
        var minSincePrevLow = Double.NaN
        var maxSincePrevHigh = Double.NaN

        var bullChainCount = 0
        var bullChainHQ = false
        var bullChainLastBar = -1
        var bearChainCount = 0
        var bearChainHQ = false
        var bearChainLastBar = -1

        var bullAnchorRsi = Double.NaN
        var bullAnchorPrice = Double.NaN
        var bullAnchorTime = Long.MIN_VALUE
        var bullEntryPeakCount = 0
        var bullAnchorTouched50 = false
        var bullEntryHQ = false

        var bearAnchorRsi = Double.NaN
        var bearAnchorPrice = Double.NaN
        var bearAnchorTime = Long.MIN_VALUE
        var bearEntryPeakCount = 0
        var bearAnchorTouched50 = false
        var bearEntryHQ = false

        var setupDir = 0
        var setupType = ""
        var setupCount = 0
        var setupSL = Double.NaN
        var setupPeakBar = -1

        var orderState = 0
        var tradeDir = 0
        var tradeEntry = Double.NaN
        var tradeSL = Double.NaN
        var tradeTP1 = Double.NaN
        var tradeSignalBar = -1
        var tradeFillBar = -1
        var tradeSeq = 0

        var profitBox: MutBox? = null
        var riskBox: MutBox? = null
        var entryLine: MutLine? = null
        var slLine: MutLine? = null
        var tp1Line: MutLine? = null
        var entryLabel: MutLabel? = null
        var slLabel: MutLabel? = null
        var tp1Label: MutLabel? = null

        var histEntryBar = -1
        var histEntryPrice = Double.NaN
        var histEntrySL = Double.NaN
        var histShortEntryBar = -1
        var histShortEntryPrice = Double.NaN
        var histShortEntrySL = Double.NaN

        var holdEntry = Double.NaN
        var holdSL = Double.NaN
        var holdTP1 = Double.NaN
        var holdPending = false
        var holdLeft = 0
        var activeTradeBars = 0

        var winCount = 0
        var loseCount = 0
        var noEntryCount = 0
        var openedCount = 0

        fun buildTradeDrawings(
            dir: Int,
            startBar: Int,
            endBar: Int,
            entryPrice: Double,
            slPrice: Double,
            tp1Price: Double,
            isPending: Boolean,
            entryText: String,
            seq: Int
        ) {
            val priceLabelBar = if (priceLabelsOnLeft) startBar else endBar
            if (enableNativeOverlay && showTradeBoxes) {
                if (dir == 1) {
                    profitBox = MutBox(startBar, tp1Price, endBar, entryPrice, withTransp(longProfitBorder, tradeBoxBorderTransp), withTransp(longProfitBg, tradeBoxBgTransp), tradeBoxBorderWidth)
                    riskBox = MutBox(startBar, entryPrice, endBar, slPrice, withTransp(longRiskBorder, tradeBoxBorderTransp), withTransp(longRiskBg, tradeBoxBgTransp), tradeBoxBorderWidth)
                } else {
                    profitBox = MutBox(startBar, entryPrice, endBar, tp1Price, withTransp(shortProfitBorder, tradeBoxBorderTransp), withTransp(shortProfitBg, tradeBoxBgTransp), tradeBoxBorderWidth)
                    riskBox = MutBox(startBar, slPrice, endBar, entryPrice, withTransp(shortRiskBorder, tradeBoxBorderTransp), withTransp(shortRiskBg, tradeBoxBgTransp), tradeBoxBorderWidth)
                }
            } else {
                profitBox = null
                riskBox = null
            }

            if (enableNativeOverlay && showTradeLines) {
                val eCol = if (isPending) entryPendingColor else entryFilledColor
                entryLine = MutLine(startBar, entryPrice, endBar, entryPrice, eCol, entryLineWidth, entryLineStyle)
                slLine = MutLine(startBar, slPrice, endBar, slPrice, slLineColor, slLineWidth, slLineStyle)
                tp1Line = MutLine(startBar, tp1Price, endBar, tp1Price, tp1LineColor, tp1LineWidth, tp1LineStyle)
            } else {
                entryLine = null
                slLine = null
                tp1Line = null
            }

            entryLabel = if (enableNativeOverlay && showEntryLabel) {
                MutLabel(priceLabelBar, entryPrice, entryText, priceLabelStyle, if (isPending) entryLabelBg else entryFilledLabelBg, entryLabelText, priceLabelSize)
            } else null
            slLabel = if (enableNativeOverlay && showSlLabel) {
                MutLabel(priceLabelBar, slPrice, "SL ${PineTechnicalLib.formatPrice(slPrice, minTick)}", priceLabelStyle, slLabelBg, slLabelText, priceLabelSize)
            } else null
            tp1Label = if (enableNativeOverlay && showTp1Label) {
                MutLabel(priceLabelBar, tp1Price, "TP1 ${PineTechnicalLib.formatPrice(tp1Price, minTick)}", priceLabelStyle, tp1LabelBg, tp1LabelText, priceLabelSize)
            } else null

            if (enableNativeOverlay) {
                registerTradeDetails(profitBox, riskBox, entryLine, slLine, tp1Line, entryLabel, slLabel, tp1Label, seq)
            }
        }

        fun closeTradeRight(endBar: Int) {
            profitBox?.right = endBar
            riskBox?.right = endBar
            entryLine?.x2 = endBar
            slLine?.x2 = endBar
            tp1Line?.x2 = endBar
        }

        for (bar in 0 until n) {
            val h = highArr[bar]
            val l = lowArr[bar]
            val c = closeArr[bar]
            val t = timeArr[bar]
            val emaV = emaArr[bar]

            // Pine uses barstate.isconfirmed: historical bars are confirmed
            val rsiLag = if (bar >= lbR) rsiArr[bar - lbR] else Double.NaN
            if (!rsiLag.isNaN()) {
                if (prevLowBar >= 0) {
                    minSincePrevLow = if (minSincePrevLow.isNaN()) l else min(minSincePrevLow, l)
                }
                if (prevHighBar >= 0) {
                    maxSincePrevHigh = if (maxSincePrevHigh.isNaN()) h else max(maxSincePrevHigh, h)
                }
                if (!prevLowRsi.isNaN() && rsiLag >= rsiMid) bullTouched50 = true
                if (!prevHighRsi.isNaN() && rsiLag <= rsiMid) bearTouched50 = true
                if (isSupported) {
                    if (!bullAnchorRsi.isNaN() && rsiLag >= rsiMid) bullAnchorTouched50 = true
                    if (!bearAnchorRsi.isNaN() && rsiLag <= rsiMid) bearAnchorTouched50 = true
                }
            }
            minSincePrevLowArr[bar] = minSincePrevLow
            maxSincePrevHighArr[bar] = maxSincePrevHigh

            if (orderState == 0 && !setupSL.isNaN()) {
                if (setupDir == 1) setupSL = min(setupSL, l)
                else if (setupDir == -1) setupSL = max(setupSL, h)
            }

            // PineTechnicalLib.pivotLow/pivotHigh stores the pivot value at confirmation bar `bar` (matching Pine).
            val pivotBar = bar - lbR
            val lowPeakFound = pivotBar >= 0 && !lowPeakArr[bar].isNaN()
            val highPeakFound = pivotBar >= 0 && !highPeakArr[bar].isNaN()

            if (lowPeakFound) {
                val currentRsi = rsiArr[pivotBar]
                val currentPrice = lowArr[pivotBar]
                val currentBar = pivotBar
                val currentTime = timeArr[pivotBar]
                if (!currentRsi.isNaN() && currentRsi <= rsiOS) {
                    val minRef = minSincePrevLowArr[pivotBar]
                    val isLowestInSwing = minRef.isNaN() || currentPrice <= minRef
                    val normalBull = !prevLowRsi.isNaN() && prevLowRsi <= rsiOS &&
                        currentRsi > prevLowRsi && currentPrice < prevLowPrice && isLowestInSwing
                    val hqBull = normalBull && bullTouched50
                    if (normalBull) {
                        val continuesChain = bullChainCount >= 2 && bullChainLastBar >= 0 && bullChainLastBar == prevLowBar
                        if (continuesChain) bullChainCount++ else {
                            bullChainCount = 2
                            bullChainHQ = false
                        }
                        bullChainHQ = bullChainHQ || hqBull
                        bullChainLastBar = currentBar
                        val divColor = if (bullChainHQ) bullHqColor else withTransp(bullNormalColor, divNormalTransp)
                        if (showDivLines && !allowed && prevLowBar >= 0) {
                            registerDivLine(
                                PineLine(
                                    x1BarIndex = prevLowBar,
                                    y1 = prevLowRsi,
                                    x2BarIndex = currentBar,
                                    y2 = currentRsi,
                                    color = divColor,
                                    width = if (bullChainHQ) divHqWidth else divNormalWidth,
                                    style = PineLineStyle.SOLID,
                                    forceOverlay = false
                                )
                            )
                        }
                    } else {
                        bullChainCount = 0
                        bullChainHQ = false
                        bullChainLastBar = -1
                    }

                    if (isSupported) {
                        val sweptBull = !prevLowRsi.isNaN() && currentRsi < prevLowRsi
                        val expiredBull = !bullAnchorRsi.isNaN() && maxChainMs != null && (currentTime - bullAnchorTime) >= maxChainMs
                        val restartBull = bullAnchorRsi.isNaN() || sweptBull || expiredBull
                        if (restartBull) {
                            if (orderState == 0 && setupDir == 1) {
                                setupDir = 0
                                setupType = ""
                                setupCount = 0
                                setupSL = Double.NaN
                                setupPeakBar = -1
                                histEntryBar = -1
                                histEntryPrice = Double.NaN
                                histEntrySL = Double.NaN
                            }
                            bullAnchorRsi = currentRsi
                            bullAnchorPrice = currentPrice
                            bullAnchorTime = currentTime
                            bullEntryPeakCount = 1
                            bullAnchorTouched50 = false
                            bullEntryHQ = false
                        } else {
                            bullEntryPeakCount++
                            val insideWindow = maxChainMs == null || (currentTime - bullAnchorTime) < maxChainMs
                            val validBull = bullEntryPeakCount >= 2 && insideWindow &&
                                currentRsi > bullAnchorRsi && currentPrice < bullAnchorPrice && isLowestInSwing
                            if (validBull) {
                                bullEntryHQ = bullEntryHQ || bullAnchorTouched50
                                if (orderState == 0) {
                                    var initSL = lowArr[pivotBar]
                                    for (k in pivotBar..bar) initSL = min(initSL, lowArr[k])
                                    setupSL = if (setupDir == 1 && !setupSL.isNaN()) min(setupSL, initSL) else initSL
                                    setupDir = 1
                                    setupType = if (bullEntryHQ) "HQ" else "NORMAL"
                                    setupCount = bullEntryPeakCount
                                    setupPeakBar = currentBar
                                    bearAnchorRsi = Double.NaN
                                    bearAnchorPrice = Double.NaN
                                    bearAnchorTime = Long.MIN_VALUE
                                    bearEntryPeakCount = 0
                                    bearAnchorTouched50 = false
                                    bearEntryHQ = false
                                    if (lbR > 1) {
                                        for (off in (lbR - 1) downTo 1) {
                                            val ci = bar - off
                                            if (ci >= 1 && !emaArr[ci].isNaN() && !emaArr[ci - 1].isNaN() &&
                                                closeArr[ci] > emaArr[ci] && closeArr[ci - 1] <= emaArr[ci - 1]
                                            ) {
                                                histEntryBar = ci
                                                histEntryPrice = emaArr[ci]
                                                var sl = lowArr[pivotBar]
                                                for (k in pivotBar..ci) sl = min(sl, lowArr[k])
                                                histEntrySL = sl
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    prevLowRsi = currentRsi
                    prevLowPrice = currentPrice
                    prevLowBar = currentBar
                    minSincePrevLow = currentPrice
                    bullTouched50 = false
                }
            }

            if (highPeakFound) {
                val currentRsi = rsiArr[pivotBar]
                val currentPrice = highArr[pivotBar]
                val currentBar = pivotBar
                val currentTime = timeArr[pivotBar]
                if (!currentRsi.isNaN() && currentRsi >= rsiOB) {
                    val maxRef = maxSincePrevHighArr[pivotBar]
                    val isHighestInSwing = maxRef.isNaN() || currentPrice >= maxRef
                    val normalBear = !prevHighRsi.isNaN() && prevHighRsi >= rsiOB &&
                        currentRsi < prevHighRsi && currentPrice > prevHighPrice && isHighestInSwing
                    val hqBear = normalBear && bearTouched50
                    if (normalBear) {
                        val continuesChain = bearChainCount >= 2 && bearChainLastBar >= 0 && bearChainLastBar == prevHighBar
                        if (continuesChain) bearChainCount++ else {
                            bearChainCount = 2
                            bearChainHQ = false
                        }
                        bearChainHQ = bearChainHQ || hqBear
                        bearChainLastBar = currentBar
                        val divColor = if (bearChainHQ) bearHqColor else withTransp(bearNormalColor, divNormalTransp)
                        if (showDivLines && !allowed && prevHighBar >= 0) {
                            registerDivLine(
                                PineLine(
                                    x1BarIndex = prevHighBar,
                                    y1 = prevHighRsi,
                                    x2BarIndex = currentBar,
                                    y2 = currentRsi,
                                    color = divColor,
                                    width = if (bearChainHQ) divHqWidth else divNormalWidth,
                                    style = PineLineStyle.SOLID,
                                    forceOverlay = false
                                )
                            )
                        }
                    } else {
                        bearChainCount = 0
                        bearChainHQ = false
                        bearChainLastBar = -1
                    }

                    if (isSupported) {
                        val sweptBear = !prevHighRsi.isNaN() && currentRsi > prevHighRsi
                        val expiredBear = !bearAnchorRsi.isNaN() && maxChainMs != null && (currentTime - bearAnchorTime) >= maxChainMs
                        val restartBear = bearAnchorRsi.isNaN() || sweptBear || expiredBear
                        if (restartBear) {
                            if (orderState == 0 && setupDir == -1) {
                                setupDir = 0
                                setupType = ""
                                setupCount = 0
                                setupSL = Double.NaN
                                setupPeakBar = -1
                                histShortEntryBar = -1
                                histShortEntryPrice = Double.NaN
                                histShortEntrySL = Double.NaN
                            }
                            bearAnchorRsi = currentRsi
                            bearAnchorPrice = currentPrice
                            bearAnchorTime = currentTime
                            bearEntryPeakCount = 1
                            bearAnchorTouched50 = false
                            bearEntryHQ = false
                        } else {
                            bearEntryPeakCount++
                            val insideWindow = maxChainMs == null || (currentTime - bearAnchorTime) < maxChainMs
                            val validBear = bearEntryPeakCount >= 2 && insideWindow &&
                                currentRsi < bearAnchorRsi && currentPrice > bearAnchorPrice && isHighestInSwing
                            if (validBear) {
                                bearEntryHQ = bearEntryHQ || bearAnchorTouched50
                                if (orderState == 0) {
                                    var initSL = highArr[pivotBar]
                                    for (k in pivotBar..bar) initSL = max(initSL, highArr[k])
                                    setupSL = if (setupDir == -1 && !setupSL.isNaN()) max(setupSL, initSL) else initSL
                                    setupDir = -1
                                    setupType = if (bearEntryHQ) "HQ" else "NORMAL"
                                    setupCount = bearEntryPeakCount
                                    setupPeakBar = currentBar
                                    bullAnchorRsi = Double.NaN
                                    bullAnchorPrice = Double.NaN
                                    bullAnchorTime = Long.MIN_VALUE
                                    bullEntryPeakCount = 0
                                    bullAnchorTouched50 = false
                                    bullEntryHQ = false
                                    if (lbR > 1) {
                                        for (off in (lbR - 1) downTo 1) {
                                            val ci = bar - off
                                            if (ci >= 1 && !emaArr[ci].isNaN() && !emaArr[ci - 1].isNaN() &&
                                                closeArr[ci] < emaArr[ci] && closeArr[ci - 1] >= emaArr[ci - 1]
                                            ) {
                                                histShortEntryBar = ci
                                                histShortEntryPrice = emaArr[ci]
                                                var sl = highArr[pivotBar]
                                                for (k in pivotBar..ci) sl = max(sl, highArr[k])
                                                histShortEntrySL = sl
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    prevHighRsi = currentRsi
                    prevHighPrice = currentPrice
                    prevHighBar = currentBar
                    maxSincePrevHigh = currentPrice
                    bearTouched50 = false
                }
            }

            // Per-bar plot values
            var plotEntryVal = Double.NaN
            var plotSlVal = Double.NaN
            var plotTp1Val = Double.NaN
            var plotEntryIsPending = false
            var plotWinVal = Double.NaN
            var plotLoseVal = Double.NaN
            var plotNoEntryVal = Double.NaN
            var plottedThisBar = false

            // Back-dating LONG
            if (orderState == 0 && setupDir == 1 && histEntryBar >= 0) {
                val risk = histEntryPrice - histEntrySL
                if (risk > minTick) {
                    tradeSeq++
                    openedCount++
                    tradeDir = 1
                    tradeEntry = histEntryPrice
                    tradeSL = histEntrySL
                    tradeTP1 = tradeEntry + risk * tp1R
                    tradeSignalBar = histEntryBar
                    tradeFillBar = histEntryBar
                    orderState = 2
                    plotEntryVal = tradeEntry
                    plotSlVal = tradeSL
                    plotTp1Val = tradeTP1
                    plotEntryIsPending = false
                    holdEntry = tradeEntry
                    holdSL = tradeSL
                    holdTP1 = tradeTP1
                    holdPending = false
                    activeTradeBars = 1
                    holdLeft = 0
                    plottedThisBar = true

                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    buildTradeDrawings(1, histEntryBar, bar, tradeEntry, tradeSL, tradeTP1, false, entryText, tradeSeq)
                    alerts.add(PineAlertTrigger("Mew — LONG ($setupType$countText)", "Mew LONG @ ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}", bar, t))

                    val barsAfterEntry = bar - histEntryBar
                    if (barsAfterEntry > 1) {
                        for (k in (barsAfterEntry - 1) downTo 1) {
                            val idx = bar - k
                            if (lowArr[idx] <= tradeSL) {
                                closeTradeRight(idx)
                                plotLoseVal = tradeSL
                                loseCount++
                                holdLeft = max(0, plotHoldBars - 1)
                                if (enableNativeOverlay) {
                                    val lbl = if (showLoseLabel) {
                                        MutLabel(idx, tradeSL, "LOSE -1R", PineLabelStyle.LABEL_LEFT, loseLabelBg, loseLabelText, resultLabelSize)
                                    } else null
                                    setTradeResult(lbl)
                                }
                                orderState = 0
                                tradeDir = 0
                                break
                            }
                            if (highArr[idx] >= tradeTP1) {
                                closeTradeRight(idx)
                                var bestR = max(tp1R, (highArr[idx] - tradeEntry) / risk)
                                var returnedToEntry = lowArr[idx] <= tradeEntry
                                if (!returnedToEntry) {
                                    for (m in (idx + 1)..bar) {
                                        bestR = max(bestR, (highArr[m] - tradeEntry) / risk)
                                        if (lowArr[m] <= tradeEntry) {
                                            returnedToEntry = true
                                            break
                                        }
                                    }
                                }
                                plotWinVal = tradeTP1
                                winCount++
                                holdLeft = max(0, plotHoldBars - 1)
                                if (enableNativeOverlay) {
                                    val lbl = if (showWinLabel) {
                                        MutLabel(idx, tradeTP1, "WIN +${formatR(bestR)}R", PineLabelStyle.LABEL_LEFT, winLabelBg, winLabelText, resultLabelSize)
                                    } else null
                                    setTradeResult(lbl)
                                    if (!returnedToEntry && lbl != null) {
                                        winTrackers.add(WinTracker(1, tradeEntry, risk, bestR, bar, lbl, tradeSeq))
                                    }
                                }
                                orderState = 0
                                tradeDir = 0
                                break
                            }
                        }
                    }
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
                histEntryBar = -1
                histEntryPrice = Double.NaN
                histEntrySL = Double.NaN
            }

            // Back-dating SHORT
            if (orderState == 0 && setupDir == -1 && histShortEntryBar >= 0) {
                val risk = histShortEntrySL - histShortEntryPrice
                if (risk > minTick) {
                    tradeSeq++
                    openedCount++
                    tradeDir = -1
                    tradeEntry = histShortEntryPrice
                    tradeSL = histShortEntrySL
                    tradeTP1 = tradeEntry - risk * tp1R
                    tradeSignalBar = histShortEntryBar
                    tradeFillBar = histShortEntryBar
                    orderState = 2
                    plotEntryVal = tradeEntry
                    plotSlVal = tradeSL
                    plotTp1Val = tradeTP1
                    plotEntryIsPending = false
                    holdEntry = tradeEntry
                    holdSL = tradeSL
                    holdTP1 = tradeTP1
                    holdPending = false
                    activeTradeBars = 1
                    holdLeft = 0
                    plottedThisBar = true

                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    buildTradeDrawings(-1, histShortEntryBar, bar, tradeEntry, tradeSL, tradeTP1, false, entryText, tradeSeq)
                    alerts.add(PineAlertTrigger("Mew — SHORT ($setupType$countText)", "Mew SHORT @ ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}", bar, t))

                    val barsAfterEntry = bar - histShortEntryBar
                    if (barsAfterEntry > 1) {
                        for (k in (barsAfterEntry - 1) downTo 1) {
                            val idx = bar - k
                            if (highArr[idx] >= tradeSL) {
                                closeTradeRight(idx)
                                plotLoseVal = tradeSL
                                loseCount++
                                holdLeft = max(0, plotHoldBars - 1)
                                if (enableNativeOverlay) {
                                    val lbl = if (showLoseLabel) {
                                        MutLabel(idx, tradeSL, "LOSE -1R", PineLabelStyle.LABEL_LEFT, loseLabelBg, loseLabelText, resultLabelSize)
                                    } else null
                                    setTradeResult(lbl)
                                }
                                orderState = 0
                                tradeDir = 0
                                break
                            }
                            if (lowArr[idx] <= tradeTP1) {
                                closeTradeRight(idx)
                                var bestR = max(tp1R, (tradeEntry - lowArr[idx]) / risk)
                                var returnedToEntry = highArr[idx] >= tradeEntry
                                if (!returnedToEntry) {
                                    for (m in (idx + 1)..bar) {
                                        bestR = max(bestR, (tradeEntry - lowArr[m]) / risk)
                                        if (highArr[m] >= tradeEntry) {
                                            returnedToEntry = true
                                            break
                                        }
                                    }
                                }
                                plotWinVal = tradeTP1
                                winCount++
                                holdLeft = max(0, plotHoldBars - 1)
                                if (enableNativeOverlay) {
                                    val lbl = if (showWinLabel) {
                                        MutLabel(idx, tradeTP1, "WIN +${formatR(bestR)}R", PineLabelStyle.LABEL_LEFT, winLabelBg, winLabelText, resultLabelSize)
                                    } else null
                                    setTradeResult(lbl)
                                    if (!returnedToEntry && lbl != null) {
                                        winTrackers.add(WinTracker(-1, tradeEntry, risk, bestR, bar, lbl, tradeSeq))
                                    }
                                }
                                orderState = 0
                                tradeDir = 0
                                break
                            }
                        }
                    }
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
                histShortEntryBar = -1
                histShortEntryPrice = Double.NaN
                histShortEntrySL = Double.NaN
            }

            // Real-time EMA crosses
            val longCross = isSupported && PineTechnicalLib.crossover(closeArr, emaArr, bar)
            val shortCross = isSupported && PineTechnicalLib.crossunder(closeArr, emaArr, bar)

            if (orderState == 0 && setupDir == 1 && setupPeakBar >= 0 && !setupSL.isNaN() && bar > setupPeakBar && longCross) {
                val risk = emaV - setupSL
                if (risk > minTick) {
                    tradeSeq++
                    openedCount++
                    tradeDir = 1
                    tradeEntry = emaV
                    tradeSL = setupSL
                    tradeTP1 = tradeEntry + risk * tp1R
                    tradeSignalBar = bar
                    tradeFillBar = -1
                    orderState = 1
                    plotEntryVal = tradeEntry
                    plotSlVal = tradeSL
                    plotTp1Val = tradeTP1
                    plotEntryIsPending = true
                    holdEntry = tradeEntry
                    holdSL = tradeSL
                    holdTP1 = tradeTP1
                    holdPending = true
                    activeTradeBars = 1
                    holdLeft = 0
                    plottedThisBar = true

                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    buildTradeDrawings(1, bar, bar, tradeEntry, tradeSL, tradeTP1, true, entryText, tradeSeq)
                    alerts.add(PineAlertTrigger("Mew — LONG ($setupType$countText)", "Mew LONG pendiente @ ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}", bar, t))
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
            }

            if (orderState == 0 && setupDir == -1 && setupPeakBar >= 0 && !setupSL.isNaN() && bar > setupPeakBar && shortCross) {
                val risk = setupSL - emaV
                if (risk > minTick) {
                    tradeSeq++
                    openedCount++
                    tradeDir = -1
                    tradeEntry = emaV
                    tradeSL = setupSL
                    tradeTP1 = tradeEntry - risk * tp1R
                    tradeSignalBar = bar
                    tradeFillBar = -1
                    orderState = 1
                    plotEntryVal = tradeEntry
                    plotSlVal = tradeSL
                    plotTp1Val = tradeTP1
                    plotEntryIsPending = true
                    holdEntry = tradeEntry
                    holdSL = tradeSL
                    holdTP1 = tradeTP1
                    holdPending = true
                    activeTradeBars = 1
                    holdLeft = 0
                    plottedThisBar = true

                    val countText = if (setupCount > 2) " ${setupCount}x" else ""
                    val entryText = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}" +
                        if (showSetupInEntryLabel) "\n$setupType$countText" else ""
                    buildTradeDrawings(-1, bar, bar, tradeEntry, tradeSL, tradeTP1, true, entryText, tradeSeq)
                    alerts.add(PineAlertTrigger("Mew — SHORT ($setupType$countText)", "Mew SHORT pendiente @ ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}", bar, t))
                    setupDir = 0
                    setupType = ""
                    setupCount = 0
                    setupSL = Double.NaN
                    setupPeakBar = -1
                }
            }

            if (orderState != 0) {
                if (!plottedThisBar) activeTradeBars++
                plotEntryVal = tradeEntry
                plotSlVal = tradeSL
                plotTp1Val = tradeTP1
                plotEntryIsPending = orderState == 1
                holdPending = orderState == 1
                plottedThisBar = true
                closeTradeRight(bar)
                if (!priceLabelsOnLeft) {
                    entryLabel?.x = bar
                    slLabel?.x = bar
                    tp1Label?.x = bar
                }
            }

            // Pending order fill / NO ENTRY check
            if (orderState == 1 && bar > tradeSignalBar) {
                val filled = if (tradeDir == 1) l <= tradeEntry else h >= tradeEntry
                val reachedTP1 = if (tradeDir == 1) h >= tradeTP1 else l <= tradeTP1
                if (filled) {
                    plotEntryIsPending = false
                    holdPending = false
                    val hitSLNow = if (tradeDir == 1) l <= tradeSL else h >= tradeSL
                    entryLine?.color = entryFilledColor
                    entryLabel?.let {
                        it.text = "ENTRY ${PineTechnicalLib.formatPrice(tradeEntry, minTick)}"
                        it.bgColor = entryFilledLabelBg
                        it.textColor = entryLabelText
                    }
                    if (hitSLNow) {
                        closeTradeRight(bar)
                        plotLoseVal = tradeSL
                        loseCount++
                        holdLeft = max(0, plotHoldBars - activeTradeBars)
                        if (enableNativeOverlay) {
                            val lbl = if (showLoseLabel) {
                                MutLabel(bar, tradeSL, "LOSE -1R", PineLabelStyle.LABEL_LEFT, loseLabelBg, loseLabelText, resultLabelSize)
                            } else null
                            setTradeResult(lbl)
                        }
                        orderState = 0
                        tradeDir = 0
                    } else {
                        orderState = 2
                        tradeFillBar = bar
                    }
                } else if (reachedTP1) {
                    closeTradeRight(bar)
                    plotNoEntryVal = tradeTP1
                    noEntryCount++
                    holdLeft = max(0, plotHoldBars - activeTradeBars)
                    if (enableNativeOverlay) {
                        val lbl = if (showNoEntryLabel) {
                            MutLabel(bar, tradeTP1, "NO ENTRY", PineLabelStyle.LABEL_LEFT, noEntryLabelBg, noEntryLabelText, resultLabelSize)
                        } else null
                        setTradeResult(lbl)
                    }
                    orderState = 0
                    tradeDir = 0
                }
            }

            // Filled order resolution (SL has priority)
            if (orderState == 2 && tradeFillBar >= 0 && bar > tradeFillBar) {
                val hitSL = if (tradeDir == 1) l <= tradeSL else h >= tradeSL
                val hitTP1 = if (tradeDir == 1) h >= tradeTP1 else l <= tradeTP1
                if (hitSL) {
                    closeTradeRight(bar)
                    plotLoseVal = tradeSL
                    loseCount++
                    holdLeft = max(0, plotHoldBars - activeTradeBars)
                    if (enableNativeOverlay) {
                        val lbl = if (showLoseLabel) {
                            MutLabel(bar, tradeSL, "LOSE -1R", PineLabelStyle.LABEL_LEFT, loseLabelBg, loseLabelText, resultLabelSize)
                        } else null
                        setTradeResult(lbl)
                    }
                    orderState = 0
                    tradeDir = 0
                } else if (hitTP1) {
                    closeTradeRight(bar)
                    val riskAbs = abs(tradeEntry - tradeSL).coerceAtLeast(minTick)
                    var bestR = if (tradeDir == 1) (h - tradeEntry) / riskAbs else (tradeEntry - l) / riskAbs
                    bestR = max(tp1R, bestR)
                    val returnedNow = if (tradeDir == 1) l <= tradeEntry else h >= tradeEntry
                    plotWinVal = tradeTP1
                    winCount++
                    holdLeft = max(0, plotHoldBars - activeTradeBars)
                    if (enableNativeOverlay) {
                        val lbl = if (showWinLabel) {
                            MutLabel(bar, tradeTP1, "WIN +${formatR(bestR)}R", PineLabelStyle.LABEL_LEFT, winLabelBg, winLabelText, resultLabelSize)
                        } else null
                        setTradeResult(lbl)
                        if (!returnedNow && lbl != null) {
                            winTrackers.add(WinTracker(tradeDir, tradeEntry, riskAbs, bestR, bar, lbl, tradeSeq))
                        }
                    }
                    orderState = 0
                    tradeDir = 0
                }
            }

            // Visual hold extension for fast trades
            if (!plottedThisBar && orderState == 0 && holdLeft > 0) {
                plotEntryVal = holdEntry
                plotSlVal = holdSL
                plotTp1Val = holdTP1
                plotEntryIsPending = holdPending
                holdLeft--
            }

            if (isSupported) {
                if (plotEntryIsPending) pendingEntryPlot[bar] = plotEntryVal
                else filledEntryPlot[bar] = plotEntryVal
                slPlot[bar] = plotSlVal
                tp1Plot[bar] = plotTp1Val
                winPlot[bar] = plotWinVal
                losePlot[bar] = plotLoseVal
                noEntryPlot[bar] = plotNoEntryVal
            }

            // Live R update for WIN labels of last 5 trades until price returns to Entry
            if (enableNativeOverlay && winTrackers.isNotEmpty()) {
                var wIdx = winTrackers.lastIndex
                while (wIdx >= 0) {
                    val tr = winTrackers[wIdx]
                    if (bar > tr.startBar) {
                        val candidate = if (tr.dir == 1) (h - tr.entry) / tr.risk else (tr.entry - l) / tr.risk
                        if (candidate > tr.maxR) {
                            tr.maxR = candidate
                            tr.label.text = "WIN +${formatR(tr.maxR)}R"
                        }
                        val returned = if (tr.dir == 1) l <= tr.entry else h >= tr.entry
                        if (returned) {
                            winTrackers.removeAt(wIdx)
                        }
                    }
                    wIdx--
                }
            }
        }

        // Build overlay plots
        val overlayPlots = buildList {
            if (showEMA && isSupported) {
                add(
                    PlotSeries(
                        id = "mew_ema",
                        title = "EMA Mew",
                        values = emaArr,
                        defaultColor = emaColor,
                        lineWidth = emaWidth,
                        forceOverlay = true,
                        style = PinePlotStyle.LINE
                    )
                )
            }
            if (showPlotEntries && isSupported) {
                add(
                    PlotSeries(
                        id = "mew_entry_pending",
                        title = "Mew Entry Pendiente",
                        values = pendingEntryPlot,
                        defaultColor = entryPendingColor,
                        lineWidth = entryLineWidth,
                        forceOverlay = true,
                        style = PinePlotStyle.CIRCLES
                    )
                )
                add(
                    PlotSeries(
                        id = "mew_entry_filled",
                        title = "Mew Entry Ejecutada",
                        values = filledEntryPlot,
                        defaultColor = entryFilledColor,
                        lineWidth = entryLineWidth,
                        forceOverlay = true,
                        style = PinePlotStyle.CIRCLES
                    )
                )
                add(
                    PlotSeries(
                        id = "mew_sl",
                        title = "Mew SL",
                        values = slPlot,
                        defaultColor = slLineColor,
                        lineWidth = slLineWidth,
                        forceOverlay = true,
                        style = PinePlotStyle.CIRCLES
                    )
                )
                add(
                    PlotSeries(
                        id = "mew_tp1",
                        title = "Mew TP1 (${formatR(tp1R)}R)",
                        values = tp1Plot,
                        defaultColor = tp1LineColor,
                        lineWidth = tp1LineWidth,
                        forceOverlay = true,
                        style = PinePlotStyle.CIRCLES
                    )
                )
            }
            if (showResultPlots && isSupported) {
                if (showWinLabel) {
                    add(
                        PlotSeries(
                            id = "mew_win",
                            title = "Mew WIN",
                            values = winPlot,
                            defaultColor = winLabelBg,
                            lineWidth = resultPlotWidth,
                            forceOverlay = true,
                            style = PinePlotStyle.CIRCLES
                        )
                    )
                }
                if (showLoseLabel) {
                    add(
                        PlotSeries(
                            id = "mew_lose",
                            title = "Mew LOSE",
                            values = losePlot,
                            defaultColor = loseLabelBg,
                            lineWidth = resultPlotWidth,
                            forceOverlay = true,
                            style = PinePlotStyle.CIRCLES
                        )
                    )
                }
                if (showNoEntryLabel) {
                    add(
                        PlotSeries(
                            id = "mew_no_entry",
                            title = "Mew NO ENTRY",
                            values = noEntryPlot,
                            defaultColor = noEntryLabelBg,
                            lineWidth = resultPlotWidth,
                            forceOverlay = true,
                            style = PinePlotStyle.CIRCLES
                        )
                    )
                }
            }
        }

        // Build subpane RSI plots
        val subpanePlots = buildList {
            if (showRSI) {
                val rsiColors: Array<Color?>? = if (enableRsiTint) {
                    val obTint = withTransp(rsiObTintColor, rsiTintTransp)
                    val osTint = withTransp(rsiOsTintColor, rsiTintTransp)
                    Array(n) { idx ->
                        val v = rsiArr[idx]
                        when {
                            v.isNaN() -> null
                            v >= rsiOB -> obTint
                            v <= rsiOS -> osTint
                            else -> rsiColor
                        }
                    }
                } else null
                add(
                    PlotSeries(
                        id = "mew_rsi",
                        title = "RSI",
                        values = rsiArr,
                        colors = rsiColors,
                        defaultColor = rsiColor,
                        lineWidth = rsiWidth,
                        forceOverlay = false,
                        style = PinePlotStyle.LINE
                    )
                )
            }
            if (showRsiLevels) {
                add(
                    PlotSeries(
                        id = "mew_rsi_ob",
                        title = "RSI OB",
                        values = DoubleArray(n).also { it.fill(rsiOB) },
                        defaultColor = rsiObColor,
                        lineWidth = rsiLevelWidth,
                        forceOverlay = false,
                        style = PinePlotStyle.CIRCLES
                    )
                )
                add(
                    PlotSeries(
                        id = "mew_rsi_mid",
                        title = "RSI MID",
                        values = DoubleArray(n).also { it.fill(rsiMid) },
                        defaultColor = rsiMidColor,
                        lineWidth = rsiLevelWidth,
                        forceOverlay = false,
                        style = PinePlotStyle.CIRCLES
                    )
                )
                add(
                    PlotSeries(
                        id = "mew_rsi_os",
                        title = "RSI OS",
                        values = DoubleArray(n).also { it.fill(rsiOS) },
                        defaultColor = rsiOsColor,
                        lineWidth = rsiLevelWidth,
                        forceOverlay = false,
                        style = PinePlotStyle.CIRCLES
                    )
                )
            }
        }

        val finalLines = buildList {
            addAll(divLines)
            recentDetailLines.forEach { it?.let { ln -> add(ln.toPineLine()) } }
        }
        val finalBoxes = recentDetailBoxes.mapNotNull { it?.toPineBox() }
        val finalLabels = buildList {
            recentDetailLabels.forEach { it?.let { lbl -> add(lbl.toPineLabel()) } }
            recentResultLabels.forEach { it?.let { lbl -> add(lbl.toPineLabel()) } }
        }

        val latestEma = emaArr.lastOrNull { !it.isNaN() }
        val statusText = when {
            allowed -> "RSI (Índice excluido)"
            !isSupported -> "Divergencias + RSI"
            orderState == 1 -> if (tradeDir == 1) "LONG pendiente" else "SHORT pendiente"
            orderState == 2 -> if (tradeDir == 1) "LONG activo" else "SHORT activo"
            setupDir == 1 -> "Setup LONG $setupType"
            setupDir == -1 -> "Setup SHORT $setupType"
            else -> "Mew activo"
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            overlayPlots = overlayPlots,
            subpanePlots = subpanePlots,
            lines = finalLines,
            boxes = finalBoxes,
            labels = finalLabels,
            alertTriggers = alerts.takeLast(16),
            mewStats = MewStatsSummary(
                winCount = winCount,
                loseCount = loseCount,
                noEntryCount = noEntryCount,
                openedCount = openedCount,
                isMewSupported = isSupported,
                isOrbIndex = false,
                statusBadge = when {
                    allowed -> "IDX"
                    isSupported -> timeframe.code.uppercase(Locale.US)
                    else -> "DIV"
                },
                latestEmaValue = latestEma,
                activeDir = if (orderState != 0) tradeDir else setupDir,
                activeSetupType = setupType,
                activeSetupCount = setupCount,
                activeOrderState = orderState,
                activeEntryPrice = if (orderState != 0) tradeEntry else null,
                activeSlPrice = if (orderState != 0) tradeSL else null,
                activeTp1Price = if (orderState != 0) tradeTP1 else null,
                activeStatusText = statusText
            ),
            hasSubpane = showRSI || showRsiLevels || divLines.isNotEmpty()
        )
    }

    private fun parseOverrides(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        synchronized(overridesCacheLock) {
            overridesCache[json]?.let { return it }
        }
        val parsed = runCatching {
            val obj = JSONObject(json)
            val len = obj.length()
            val keys = obj.keys()
            if (keys != null) {
                val map = HashMap<String, String>(len)
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = obj.optString(k)
                }
                map
            } else {
                parseFlatJsonFallback(json)
            }
        }.getOrElse { parseFlatJsonFallback(json) }
        synchronized(overridesCacheLock) {
            overridesCache[json] = parsed
        }
        return parsed
    }

    private fun parseFlatJsonFallback(json: String): Map<String, String> {
        val map = HashMap<String, String>()
        FLAT_JSON_PAIR_REGEX.findAll(json).forEach { match ->
            val key = match.groupValues[1]
            val value = if (match.groups[2] != null) match.groupValues[2] else match.groupValues[3]
            map[key] = value
        }
        return map
    }
}
