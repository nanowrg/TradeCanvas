package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Native Kotlin port of the user's "Orb" Pine v6 indicator (© nanowrg).
 * Zero interpreter overhead; evaluates in a few milliseconds over thousands of bars
 * while matching TradingView's UTC/DST session math, index detection, box lifecycle,
 * extension lines, 1:1 WIN/LOSE tracking, EMA 200 1H (lookahead_off), and alerts.
 */
class OrbNativeEvaluator {

    companion object {
        const val ORB_ID = "builtin_orb_v1"
        const val ORB_TITLE = "Orb"

        private const val ORB_TIMEOUT_MIN = 120
        private const val ORB_TIMEOUT_MS = ORB_TIMEOUT_MIN * 60L * 1000L
        private const val EMA200_LEN = 200
        private const val HOUR_MS = 3_600_000L
        private const val MAX_LINES = 20
        private const val MAX_LABELS = 300
        private const val MAX_BOXES = 300
        private const val MAX_PENDING_TRADES = 20

        // Exact Pine v6 default ARGB colors (transp T -> alpha = (100 - T) / 100)
        private const val DEFAULT_NEUTRAL_BG = "#262196F3"      // color.new(#2196F3, 85)
        private const val DEFAULT_NEUTRAL_BORDER = "#FF2196F3"  // #2196F3
        private const val DEFAULT_LONG_BG = "#2E4CAF50"         // color.new(color.green, 82)
        private const val DEFAULT_LONG_BORDER = "#FF4CAF50"     // color.green
        private const val DEFAULT_SHORT_BG = "#2EFF5252"        // color.new(color.red, 82)
        private const val DEFAULT_SHORT_BORDER = "#FFFF5252"    // color.red
        private const val DEFAULT_NO_BREAK_BG = "#2EFFEB3B"     // color.new(color.yellow, 82)
        private const val DEFAULT_NO_BREAK_BORDER = "#FFFFEB3B" // color.yellow
        private const val DEFAULT_EXT05_COLOR = "#A64CAF50"     // color.new(color.green, 35)
        private const val DEFAULT_EXT10_COLOR = "#A6FF5252"     // color.new(color.red, 35)
        private const val DEFAULT_AMP_BG = "#CCFF9800"          // color.new(color.orange, 20)
        private const val DEFAULT_AMP_TEXT = "#FFFFFFFF"        // color.white
        private const val DEFAULT_WIN_BG = "#FF487A63"          // color.rgb(72, 122, 99)
        private const val DEFAULT_LOSE_BG = "#FF8B5256"         // color.rgb(139, 82, 86)
        private const val DEFAULT_RES_TEXT = "#FFEEF2F4"        // color.rgb(238, 242, 244)
        private const val DEFAULT_EMA200_COLOR = "#FF2962FF"    // #2962FF

        private const val GROUP_TIME = "ORB · Ventana"
        private const val GROUP_CFG = "ORB · Filtros"
        private const val GROUP_STYLE = "ORB · Colores"
        private const val GROUP_EMA = "EMA 200 1H"

        val INPUT_DEFS: List<PineInputDef> = listOf(
            // ORB · Ventana
            PineInputDef("useAutoSession", "Ventana automática por índice", GROUP_TIME, PineInputType.BoolInput, "true"),
            PineInputDef("hStart", "Hora inicio (manual)", GROUP_TIME, PineInputType.IntInput(0, 23), "8"),
            PineInputDef("mStart", "Minuto inicio (manual)", GROUP_TIME, PineInputType.IntInput(0, 59), "30"),
            PineInputDef("hEnd", "Hora fin (manual)", GROUP_TIME, PineInputType.IntInput(0, 23), "10"),
            PineInputDef("mEnd", "Minuto fin (manual)", GROUP_TIME, PineInputType.IntInput(0, 59), "0"),
            PineInputDef("tzOffsetManual", "Offset UTC manual (horas)", GROUP_TIME, PineInputType.IntInput(-12, 14), "-5"),
            // ORB · Filtros
            PineInputDef("forceShow", "Forzar en cualquier símbolo", GROUP_CFG, PineInputType.BoolInput, "false"),
            PineInputDef("atrLen", "Periodo ATR", GROUP_CFG, PineInputType.IntInput(5, 50), "14"),
            PineInputDef("ampFactor", "Factor de amplitud", GROUP_CFG, PineInputType.FloatInput(0.5, 2.0, 0.05), "1.0"),
            PineInputDef("onlyToday", "Mostrar solo caja actual", GROUP_CFG, PineInputType.BoolInput, "true"),
            // ORB · Colores
            PineInputDef("neutralBg", "Caja neutral", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_NEUTRAL_BG),
            PineInputDef("neutralBorder", "Borde neutral", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_NEUTRAL_BORDER),
            PineInputDef("longBg", "Caja LONG", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_LONG_BG),
            PineInputDef("longBorder", "Borde LONG", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_LONG_BORDER),
            PineInputDef("shortBg", "Caja SHORT", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_SHORT_BG),
            PineInputDef("shortBorder", "Borde SHORT", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_SHORT_BORDER),
            PineInputDef("noBreakBg", "Caja sin ruptura", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_NO_BREAK_BG),
            PineInputDef("noBreakBorder", "Borde sin ruptura", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_NO_BREAK_BORDER),
            PineInputDef("boxWidth", "Ancho borde", GROUP_STYLE, PineInputType.IntInput(1, 4), "2"),
            PineInputDef("ext05Color", "Extensión 0.5x", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_EXT05_COLOR),
            PineInputDef("ext10Color", "Extensión 1.0x", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_EXT10_COLOR),
            PineInputDef("ampBg", "Etiqueta amplitud fondo", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_AMP_BG),
            PineInputDef("ampText", "Etiqueta amplitud texto", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_AMP_TEXT),
            PineInputDef("winBg", "Etiqueta WIN fondo", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_WIN_BG),
            PineInputDef("loseBg", "Etiqueta LOSE fondo", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_LOSE_BG),
            PineInputDef("resText", "Etiqueta resultado texto", GROUP_STYLE, PineInputType.ColorInput, DEFAULT_RES_TEXT),
            // EMA 200 1H
            PineInputDef("showEma200", "Mostrar EMA 200 1H", GROUP_EMA, PineInputType.BoolInput, "true"),
            PineInputDef("ema200Color", "Color", GROUP_EMA, PineInputType.ColorInput, DEFAULT_EMA200_COLOR),
            PineInputDef("ema200Width", "Grosor", GROUP_EMA, PineInputType.IntInput(1, 5), "2")
        )

        val HEADER_SOURCE: String = """
//@version=6
// © nanowrg — Ejecución nativa en Kotlin (TradeCanvas)
indicator("Orb", shorttitle="Orb", overlay=true, max_lines_count=20, max_labels_count=300, max_boxes_count=300)
// Todos los parámetros son editables desde la pestaña Inputs.
        """.trimIndent()

        // Civil calendar helper matching Pine f_civil_from_days(z)
        internal fun civilFromDays(z: Long): IntArray {
            val z1 = z + 719468L
            val era = floorDiv(z1, 146097L)
            val doe = z1 - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
            val m = (if (mp < 10L) mp + 3L else mp - 9L).toInt()
            val yr = (if (m <= 2) y + 1L else y).toInt()
            val dow = ((((z + 4L) % 7L) + 7L) % 7L).toInt()
            return intArrayOf(yr, m, d, dow)
        }

        internal fun isUsDst(m: Int, d: Int, dow: Int, utcH: Int): Boolean {
            val prevSun = d - dow
            return when {
                m > 3 && m < 11 -> true
                m == 3 -> prevSun > 14 || (prevSun >= 8 && (dow > 0 || utcH >= 7))
                m == 11 -> prevSun < 1 || (prevSun <= 7 && dow == 0 && utcH < 6)
                else -> false
            }
        }

        internal fun isEuDst(m: Int, d: Int, dow: Int, utcH: Int): Boolean {
            val prevSun = d - dow
            return when {
                m > 3 && m < 10 -> true
                m == 3 -> prevSun >= 25 && (dow > 0 || utcH >= 1)
                m == 10 -> prevSun < 25 || (dow == 0 && utcH < 1)
                else -> false
            }
        }

        internal fun isAuDst(m: Int, d: Int, dow: Int): Boolean {
            val prevSun = d - dow
            return when {
                m > 10 || m < 4 -> true
                m == 10 -> prevSun >= 1
                m == 4 -> prevSun < 1
                else -> false
            }
        }

        private val FLAT_JSON_PAIR_REGEX =
            Regex(""""([^"]+)"\s*:\s*(?:"((?:\\.|[^"\\])*)"|(true|false|-?\d+(?:\.\d+)?))""")

        private fun floorDiv(a: Long, b: Long): Long {
            var q = a / b
            if ((a xor b) < 0L && q * b != a) q -= 1L
            return q
        }

        internal data class IndexSpec(
            val isMatched: Boolean,
            val isExcluded: Boolean,
            val baseMin: Double,
            val baseMax: Double,
            val openH: Int,
            val openM: Int,
            val tzKind: Int, // 0=NY, 1=London, 2=Berlin, 3=Tokyo, 4=HK, 5=Sydney
            val sessionLabel: String
        )

        internal fun detectIndex(symbolMeta: SymbolMeta): IndexSpec {
            val t = symbolMeta.symbol.lowercase(Locale.US)
            val r = t.substringBefore('=').substringBefore('.').substringBefore(':')
            val dsc = "${symbolMeta.description} ${symbolMeta.displayName}".lowercase(Locale.US)

            val isGold = t.contains("xau") || t.contains("gold") || t == "oro" ||
                dsc.contains("gold") || dsc.contains("xau") || dsc == "oro" ||
                r == "xauusd" || r == "gold" || r == "xau"
            val isVix = t.contains("vix") || r == "vix"

            val isSP = t.contains("spx") || t.contains("sp500") || t.contains("us500") || t.contains("usa500") ||
                t.contains("gspc") || t.contains("spy") || t.contains("s&p") ||
                r == "es" || r == "mes" || t == "es" ||
                t.contains("es1!") || t.contains("es=f") || t.contains("mes1!") || t.contains("mes=f") ||
                dsc.contains("s&p 500") || dsc.contains("s&p500") || dsc.contains("sp 500")
            val isNQ = t.contains("ndx") || t.contains("nas100") || t.contains("us100") || t.contains("usa100") ||
                t.contains("ustec") || t.contains("nsx") || t.contains("nasdaq") || t.contains("ixic") || t.contains("qqq") ||
                r == "nq" || r == "mnq" || t == "nq" ||
                t.contains("nq1!") || t.contains("nq=f") || t.contains("mnq1!") || t.contains("mnq=f") ||
                dsc.contains("nasdaq 100") || dsc.contains("nasdaq100") || dsc.contains("us 100")
            val isRTY = t.contains("rut") || t.contains("rty") || t.contains("m2k") || t.contains("us2000") ||
                t.contains("usa2000") || t.contains("iwm") || t.contains("russell") || t.contains("rus2000") || t.contains("r2k") ||
                r == "rty" || r == "rut" || r == "m2k" || dsc.contains("russell")
            val isDJI = t.contains("dji") || t.contains("us30") || t.contains("usa30") || t.contains("ws30") ||
                t.contains("dj30") || t.contains("dia") || r == "ym" || r == "mym" ||
                t.contains("ym1!") || t.contains("ym=f") || t.contains("mym1!") || t.contains("mym=f") ||
                dsc.contains("dow jones") || dsc.contains("dow 30")
            val isUSOther = t.contains("^nya") || t.contains("^sox") || t.contains("^oex") ||
                t.contains("^mid") || t.contains("^sp600") || t.contains("sp600")
            val isJP225 = t.contains("jp225") || t.contains("jpn225") || t.contains("ni225") || t.contains("n225") ||
                t.contains("nikkei") || t.contains("nik225") || t.contains("nkd") || t.contains("nky") ||
                r == "jp225" || r == "ni225" || r == "n225" || r == "nkd" || dsc.contains("nikkei")
            val isDAX = t.contains("dax") || t.contains("fdax") || t.contains("de40") || t.contains("de30") ||
                t.contains("ger40") || t.contains("ger30") || t.contains("gdaxi") || r == "dax" || r == "fdax" || dsc.contains("dax")
            val isFTSE = t.contains("ftse") || t.contains("uk100") || t.contains("ukx") || r == "ftse" || r == "z" || dsc.contains("ftse")
            val isSX5E = t.contains("sx5e") || t.contains("stoxx") || t.contains("eu50") || t.contains("euro50") ||
                r == "sx5e" || dsc.contains("euro stoxx") || dsc.contains("stoxx 50")
            val isHSI = t.contains("hsi") || t.contains("hangseng") || t.contains("hk50") || r == "hsi" || dsc.contains("hang seng")
            val isASX = t.contains("asx") || t.contains("aus200") || t.contains("au200") || t.contains("axjo") ||
                r == "ap" || dsc.contains("asx 200") || dsc.contains("asx200")
            val isGenericIdx = symbolMeta.assetClass == AssetClass.INDEX

            val matched = isSP || isNQ || isRTY || isDJI || isUSOther || isJP225 || isDAX ||
                isFTSE || isSX5E || isHSI || isASX || isGenericIdx

            return when {
                isSP -> IndexSpec(matched, isGold || isVix, 0.25, 0.90, 9, 30, 0, "SP NY")
                isNQ -> IndexSpec(matched, isGold || isVix, 0.35, 1.00, 9, 30, 0, "NQ NY")
                isRTY -> IndexSpec(matched, isGold || isVix, 0.40, 1.20, 9, 30, 0, "RTY NY")
                isDJI || isUSOther -> IndexSpec(matched, isGold || isVix, 0.25, 0.90, 9, 30, 0, "US NY")
                isDAX -> IndexSpec(matched, isGold || isVix, 0.30, 1.05, 9, 0, 2, "DAX BER")
                isFTSE -> IndexSpec(matched, isGold || isVix, 0.20, 0.70, 8, 0, 1, "FTSE LON")
                isSX5E -> IndexSpec(matched, isGold || isVix, 0.30, 1.00, 9, 0, 2, "SX5E BER")
                isJP225 -> IndexSpec(matched, isGold || isVix, 0.35, 1.15, 9, 0, 3, "JP225 TKY")
                isHSI -> IndexSpec(matched, isGold || isVix, 0.35, 1.10, 9, 30, 4, "HSI HK")
                isASX -> IndexSpec(matched, isGold || isVix, 0.25, 0.90, 10, 0, 5, "ASX SYD")
                else -> IndexSpec(matched, isGold || isVix, 0.25, 0.90, 9, 30, 0, "NY")
            }
        }
    }

    private val overridesCacheLock = Any()
    private val overridesCache = object : LinkedHashMap<String, Map<String, String>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean = size > 8
    }

    private data class PendingTrade(
        val dir: Int,
        val target: Double,
        val stop: Double,
        val breakBar: Int,
        val labelX: Int,
        val labelY: Double
    )

    private class MutableBox(
        val left: Int,
        var top: Double,
        var right: Int,
        var bottom: Double,
        var borderColor: Color,
        var bgColor: Color,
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

    fun evaluate(
        scriptId: String = ORB_ID,
        scriptTitle: String = ORB_TITLE,
        candles: List<Candle>,
        h1Candles: List<Candle>,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        overridesJson: String,
        series: CandleSeriesSnapshot? = null,
        nowMs: Long = System.currentTimeMillis()
    ): IndicatorRenderModel {
        val n = candles.size
        if (n == 0) {
            return IndicatorRenderModel(scriptId = scriptId, scriptTitle = scriptTitle)
        }

        val overrides = parseOverrides(overridesJson)
        fun boolInput(key: String, def: Boolean): Boolean =
            overrides[key]?.let { it.equals("true", ignoreCase = true) } ?: def

        fun intInput(key: String, def: Int, minV: Int, maxV: Int): Int =
            (overrides[key]?.toIntOrNull() ?: def).coerceIn(minV, maxV)

        fun doubleInput(key: String, def: Double, minV: Double, maxV: Double): Double =
            (overrides[key]?.replace(',', '.')?.toDoubleOrNull() ?: def).coerceIn(minV, maxV)

        fun colorInput(key: String, defHex: String): Color {
            val parsed = PlotStyleOverrides.parseColorLong(overrides[key])
                ?: PlotStyleOverrides.parseColorLong(defHex)
                ?: 0xFFFFFFFFL
            return Color(parsed.toInt())
        }

        // Inputs · Ventana
        val useAutoSession = boolInput("useAutoSession", true)
        val hStart = intInput("hStart", 8, 0, 23)
        val mStart = intInput("mStart", 30, 0, 59)
        val hEnd = intInput("hEnd", 10, 0, 23)
        val mEnd = intInput("mEnd", 0, 0, 59)
        val tzOffsetManual = intInput("tzOffsetManual", -5, -12, 14)

        // Inputs · Filtros
        val forceShow = boolInput("forceShow", false)
        val atrLen = intInput("atrLen", 14, 5, 50)
        val ampFactor = doubleInput("ampFactor", 1.0, 0.5, 2.0)
        val onlyToday = boolInput("onlyToday", true)

        // Inputs · Colores
        val neutralBg = colorInput("neutralBg", DEFAULT_NEUTRAL_BG)
        val neutralBorder = colorInput("neutralBorder", DEFAULT_NEUTRAL_BORDER)
        val longBg = colorInput("longBg", DEFAULT_LONG_BG)
        val longBorder = colorInput("longBorder", DEFAULT_LONG_BORDER)
        val shortBg = colorInput("shortBg", DEFAULT_SHORT_BG)
        val shortBorder = colorInput("shortBorder", DEFAULT_SHORT_BORDER)
        val noBreakBg = colorInput("noBreakBg", DEFAULT_NO_BREAK_BG)
        val noBreakBorder = colorInput("noBreakBorder", DEFAULT_NO_BREAK_BORDER)
        val boxWidth = intInput("boxWidth", 2, 1, 4)
        val ext05Color = colorInput("ext05Color", DEFAULT_EXT05_COLOR)
        val ext10Color = colorInput("ext10Color", DEFAULT_EXT10_COLOR)
        val ampBg = colorInput("ampBg", DEFAULT_AMP_BG)
        val ampText = colorInput("ampText", DEFAULT_AMP_TEXT)
        val winBg = colorInput("winBg", DEFAULT_WIN_BG)
        val loseBg = colorInput("loseBg", DEFAULT_LOSE_BG)
        val resText = colorInput("resText", DEFAULT_RES_TEXT)

        // Inputs · EMA 200 1H
        val showEma200 = boolInput("showEma200", true)
        val ema200Color = colorInput("ema200Color", DEFAULT_EMA200_COLOR)
        val ema200Width = intInput("ema200Width", 2, 1, 5)

        val spec = detectIndex(symbolMeta)
        val allowed = forceShow || (!spec.isExcluded && spec.isMatched)
        val minAmp = spec.baseMin * ampFactor
        val maxAmp = spec.baseMax * ampFactor
        val openTotal = spec.openH * 60 + spec.openM
        val startTotal = if (useAutoSession) (openTotal - 60 + 1440) % 1440 else hStart * 60 + mStart
        val endTotal = if (useAutoSession) (openTotal + 30) % 1440 else hEnd * 60 + mEnd

        val isIntraday = timeframe.ms < 86_400_000L
        val tfSec = if (isIntraday) (timeframe.ms / 1000L).toInt().coerceAtLeast(1) else 0
        val timeoutBars = if (tfSec > 0) {
            min(450, max(1, ((ORB_TIMEOUT_MIN * 60.0) / tfSec.toDouble()).roundToInt()))
        } else {
            8
        }

        val highArr = series?.high ?: DoubleArray(n) { candles[it].high }
        val lowArr = series?.low ?: DoubleArray(n) { candles[it].low }
        val closeArr = series?.close ?: DoubleArray(n) { candles[it].close }
        val timeArr = series?.timeMs ?: LongArray(n) { candles[it].openTimeMs }

        // Global data computed on every bar
        val atrArr = PineTechnicalLib.atr(highArr, lowArr, closeArr, atrLen)
        val ema200H1Series = computeEma200H1Aligned(
            candles = candles,
            candleTimes = timeArr,
            candleCloses = closeArr,
            h1Candles = h1Candles,
            timeframe = timeframe,
            allowed = allowed && showEma200
        )

        val boxes = ArrayList<MutableBox>()
        val resultLabels = ArrayList<PineLabel>()
        val ampLabels = ArrayList<PineLabel>()
        val alerts = ArrayList<PineAlertTrigger>()
        val pending = ArrayList<PendingTrade>(MAX_PENDING_TRADES + 2)

        var activeBox: MutableBox? = null
        var activeAmpLabelIdx = -1
        var extUp05Line: PineLine? = null
        var extUp10Line: PineLine? = null
        var extDn05Line: PineLine? = null
        var extDn10Line: PineLine? = null
        var extExpireTime: Long? = null

        var orbHi = Double.NaN
        var orbLo = Double.NaN
        var orbStartBar = -1
        var orbEndBar = -1
        var orbEndTime = Long.MIN_VALUE
        var sessionResult = 0
        var breakoutRecorded = false
        var prevInOrb = false
        var winCount = 0
        var loseCount = 0

        val minTick = if (symbolMeta.minTick > 0.0) symbolMeta.minTick else 0.01
        var cachedDayIdx = Long.MIN_VALUE
        var cachedCivil = intArrayOf(1970, 1, 1, 4)

        for (i in 0 until n) {
            val tMs = timeArr[i]
            val h = highArr[i]
            val l = lowArr[i]
            val c = closeArr[i]

            val totalMin = floorDiv(tMs, 60_000L)
            val dayIdx = floorDiv(totalMin, 1440L)
            val utcMin = (totalMin - dayIdx * 1440L).toInt()
            val utcH = utcMin / 60
            if (dayIdx != cachedDayIdx) {
                cachedDayIdx = dayIdx
                cachedCivil = civilFromDays(dayIdx)
            }
            val mU = cachedCivil[1]
            val dU = cachedCivil[2]
            val dowU = cachedCivil[3]

            val autoOffsetH = when (spec.tzKind) {
                0 -> if (isUsDst(mU, dU, dowU, utcH)) -4 else -5
                1 -> if (isEuDst(mU, dU, dowU, utcH)) 1 else 0
                2 -> if (isEuDst(mU, dU, dowU, utcH)) 2 else 1
                3 -> 9
                4 -> 8
                else -> if (isAuDst(mU, dU, dowU)) 11 else 10
            }
            val offsetH = if (useAutoSession) autoOffsetH else tzOffsetManual
            val localMin = (((utcMin + offsetH * 60) % 1440) + 1440) % 1440
            val inWindow = if (startTotal < endTotal) {
                localMin >= startTotal && localMin < endTotal
            } else {
                localMin >= startTotal || localMin < endTotal
            }
            val inOrb = allowed && isIntraday && inWindow
            val newOrb = inOrb && !prevInOrb
            val endOrb = !inOrb && prevInOrb
            prevInOrb = inOrb

            val isConfirmedBar = (i < n - 1) || (nowMs >= tMs + timeframe.ms)

            if (newOrb) {
                orbHi = h
                orbLo = l
                orbStartBar = i
                orbEndBar = -1
                orbEndTime = Long.MIN_VALUE
                sessionResult = 0
                breakoutRecorded = false
                if (onlyToday) {
                    boxes.clear()
                    ampLabels.clear()
                    activeBox = null
                    activeAmpLabelIdx = -1
                }
                val b = MutableBox(
                    left = i,
                    top = orbHi,
                    right = i + 1,
                    bottom = orbLo,
                    borderColor = neutralBorder,
                    bgColor = neutralBg,
                    borderWidth = boxWidth
                )
                boxes.add(b)
                if (boxes.size > MAX_BOXES) boxes.removeAt(0)
                activeBox = b
            }

            if (inOrb && !newOrb && activeBox != null) {
                orbHi = max(orbHi, h)
                orbLo = min(orbLo, l)
                activeBox.top = orbHi
                activeBox.bottom = orbLo
                activeBox.right = i
            }

            if (endOrb && !orbHi.isNaN() && !orbLo.isNaN()) {
                orbEndBar = i - 1
                orbEndTime = tMs
                val boxRight = max(orbEndBar, (if (orbStartBar >= 0) orbStartBar else orbEndBar) + 1)
                activeBox?.right = boxRight

                val orbSizeEnd = orbHi - orbLo
                val amp = if (orbLo != 0.0) (orbSizeEnd / orbLo) * 100.0 else Double.NaN
                if (!amp.isNaN() && (amp < minAmp || amp > maxAmp)) {
                    val txt = if (amp < minAmp) {
                        "ORB BAJO ${String.format(Locale.US, "%.2f", amp)}%"
                    } else {
                        "ORB ALTO ${String.format(Locale.US, "%.2f", amp)}%"
                    }
                    val lbl = PineLabel(
                        barIndex = orbEndBar,
                        price = orbHi,
                        text = txt,
                        style = PineLabelStyle.LABEL_LOWER_LEFT,
                        bgColor = ampBg,
                        textColor = ampText,
                        size = PineTextSize.SMALL,
                        forceOverlay = true
                    )
                    ampLabels.add(lbl)
                    activeAmpLabelIdx = ampLabels.lastIndex
                }

                extUp05Line = null
                extUp10Line = null
                extDn05Line = null
                extDn10Line = null
                extExpireTime = null

                if (orbSizeEnd > 0.0) {
                    val extEndBar = boxRight + timeoutBars
                    extExpireTime = orbEndTime + ORB_TIMEOUT_MS
                    extUp05Line = PineLine(boxRight, orbHi + orbSizeEnd * 0.5, extEndBar, orbHi + orbSizeEnd * 0.5, ext05Color, 1, PineLineStyle.DASHED, true)
                    extUp10Line = PineLine(boxRight, orbHi + orbSizeEnd, extEndBar, orbHi + orbSizeEnd, ext10Color, 1, PineLineStyle.DASHED, true)
                    extDn05Line = PineLine(boxRight, orbLo - orbSizeEnd * 0.5, extEndBar, orbLo - orbSizeEnd * 0.5, ext05Color, 1, PineLineStyle.DASHED, true)
                    extDn10Line = PineLine(boxRight, orbLo - orbSizeEnd, extEndBar, orbLo - orbSizeEnd, ext10Color, 1, PineLineStyle.DASHED, true)
                }
            }

            // Breakout and timeout (120 min)
            val orbReady = allowed && !inOrb && orbEndTime != Long.MIN_VALUE && !orbHi.isNaN() && !orbLo.isNaN()
            val elapsedMin = if (orbReady) (tMs - orbEndTime) / 60_000.0 else Double.NaN
            val withinWindow = orbReady && elapsedMin >= 0.0 && elapsedMin <= ORB_TIMEOUT_MIN
            val validBreakUp = withinWindow && isConfirmedBar && !breakoutRecorded && c > orbHi
            val validBreakDn = withinWindow && isConfirmedBar && !breakoutRecorded && c < orbLo

            if (validBreakUp || validBreakDn) {
                val bDir = if (validBreakUp) 1 else -1
                breakoutRecorded = true
                sessionResult = bDir
                activeBox?.let {
                    it.bgColor = if (bDir == 1) longBg else shortBg
                    it.borderColor = if (bDir == 1) longBorder else shortBorder
                }
                alerts.add(
                    PineAlertTrigger(
                        title = if (validBreakUp) "Orb — LONG breakout" else "Orb — SHORT breakout",
                        message = if (validBreakUp) "Orb: cierre confirmado sobre ORB High." else "Orb: cierre confirmado bajo ORB Low.",
                        barIndex = i,
                        barTimeMs = tMs
                    )
                )
                val orbSize = orbHi - orbLo
                val ampPct = if (orbLo != 0.0) (orbSize / orbLo) * 100.0 else Double.NaN
                if (!ampPct.isNaN() && ampPct >= minAmp && ampPct <= maxAmp) {
                    val lx = if (orbStartBar >= 0 && orbEndBar >= 0) ((orbStartBar + orbEndBar) / 2.0).roundToInt() else i
                    val atrVal = atrArr[i].let { if (it.isNaN()) 0.0 else it }
                    val ly = orbHi + max(atrVal * 0.12, minTick * 10.0)
                    pending.add(
                        PendingTrade(
                            dir = bDir,
                            target = if (bDir == 1) orbHi + orbSize else orbLo - orbSize,
                            stop = if (bDir == 1) orbLo else orbHi,
                            breakBar = i,
                            labelX = lx,
                            labelY = ly
                        )
                    )
                    if (pending.size > MAX_PENDING_TRADES) {
                        pending.removeAt(0)
                    }
                }
            }

            if (orbReady && sessionResult == 0 && !breakoutRecorded && elapsedMin > ORB_TIMEOUT_MIN) {
                sessionResult = 2
                activeBox?.let {
                    it.bgColor = noBreakBg
                    it.borderColor = noBreakBorder
                }
            }

            // 1:1 theoretical outcome (WIN / LOSE)
            if (pending.isNotEmpty()) {
                var idx = pending.lastIndex
                while (idx >= 0) {
                    val pt = pending[idx]
                    if (i > pt.breakBar) {
                        val hitT = if (pt.dir == 1) h >= pt.target else l <= pt.target
                        val hitS = if (pt.dir == 1) l <= pt.stop else h >= pt.stop
                        if (hitT || hitS) {
                            if (hitT) winCount++ else loseCount++
                            resultLabels.add(
                                PineLabel(
                                    barIndex = pt.labelX,
                                    price = pt.labelY,
                                    text = if (hitT) "WIN" else "LOSE",
                                    style = PineLabelStyle.LABEL_DOWN,
                                    bgColor = if (hitT) winBg else loseBg,
                                    textColor = resText,
                                    size = PineTextSize.SMALL,
                                    forceOverlay = true
                                )
                            )
                            pending.removeAt(idx)
                        }
                    }
                    idx--
                }
            }

            // Clear extension lines after 120 min
            val expire = extExpireTime
            if (expire != null && tMs >= expire) {
                extUp05Line = null
                extUp10Line = null
                extDn05Line = null
                extDn10Line = null
                extExpireTime = null
            }
        }

        val activeLines = buildList {
            extUp05Line?.let(::add)
            extUp10Line?.let(::add)
            extDn05Line?.let(::add)
            extDn10Line?.let(::add)
        }.takeLast(MAX_LINES)

        val finalBoxes = boxes.map { it.toPineBox() }.takeLast(MAX_BOXES)
        val combinedLabels = (resultLabels + ampLabels).takeLast(MAX_LABELS)

        val latestEma = ema200H1Series.lastOrNull { !it.isNaN() }
        val overlayPlots = if (allowed && showEma200) {
            listOf(
                PlotSeries(
                    id = "orb_ema200_1h",
                    title = "EMA 200 1H",
                    values = ema200H1Series,
                    defaultColor = ema200Color,
                    lineWidth = ema200Width,
                    forceOverlay = true,
                    style = PinePlotStyle.LINE,
                    visible = true
                )
            )
        } else {
            emptyList()
        }

        val statusText = when {
            !allowed -> if (spec.isExcluded) "ORB excluido" else "Solo índices"
            sessionResult == 1 -> "ORB LONG"
            sessionResult == -1 -> "ORB SHORT"
            sessionResult == 2 -> "ORB sin ruptura"
            prevInOrb -> "En rango ORB"
            else -> "${spec.sessionLabel} · Esperando"
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = scriptTitle,
            overlayPlots = overlayPlots,
            subpanePlots = emptyList(),
            lines = activeLines,
            boxes = finalBoxes,
            labels = combinedLabels,
            alertTriggers = alerts.takeLast(16),
            mewStats = MewStatsSummary(
                winCount = winCount,
                loseCount = loseCount,
                isMewSupported = false,
                isOrbIndex = allowed,
                statusBadge = if (allowed) spec.sessionLabel else "OFF",
                latestEma200H1Value = latestEma,
                activeDir = when (sessionResult) {
                    1 -> 1
                    -1 -> -1
                    else -> 0
                },
                activeStatusText = statusText
            ),
            hasSubpane = false
        )
    }

    /**
     * Computes EMA 200 on 1H bars aligned to chart bars with lookahead_off (non-repainting).
     * Prefers external h1Candles when available; falls back to bucketing intraday candles into 1H bars.
     */
    private fun computeEma200H1Aligned(
        candles: List<Candle>,
        candleTimes: LongArray,
        candleCloses: DoubleArray,
        h1Candles: List<Candle>,
        timeframe: Timeframe,
        allowed: Boolean
    ): DoubleArray {
        val n = candles.size
        val out = DoubleArray(n) { Double.NaN }
        if (!allowed || n == 0) return out

        val h1Times: LongArray
        val h1Closes: DoubleArray
        if (timeframe == Timeframe.H1) {
            return PineTechnicalLib.ema(candleCloses, EMA200_LEN)
        } else if (h1Candles.isNotEmpty()) {
            h1Times = LongArray(h1Candles.size) { h1Candles[it].openTimeMs }
            h1Closes = DoubleArray(h1Candles.size) { h1Candles[it].close }
        } else if (timeframe.ms < HOUR_MS) {
            // Aggregate intraday candles into 1H buckets so EMA 200 1H still works offline/without separate feed
            val bTimes = ArrayList<Long>(n / 4 + 2)
            val bCloses = ArrayList<Double>(n / 4 + 2)
            var curBucket = Long.MIN_VALUE
            for (i in 0 until n) {
                val bucket = floorDiv(candleTimes[i], HOUR_MS) * HOUR_MS
                if (bucket != curBucket) {
                    curBucket = bucket
                    bTimes.add(bucket)
                    bCloses.add(candleCloses[i])
                } else {
                    bCloses[bCloses.lastIndex] = candleCloses[i]
                }
            }
            h1Times = bTimes.toLongArray()
            h1Closes = bCloses.toDoubleArray()
        } else {
            return out
        }

        val h1Ema = PineTechnicalLib.ema(h1Closes, EMA200_LEN)
        var ptr = -1
        val tfMs = timeframe.ms
        for (i in 0 until n) {
            val barCloseMs = candleTimes[i] + tfMs
            while (ptr + 1 < h1Times.size && h1Times[ptr + 1] + HOUR_MS <= barCloseMs) {
                ptr++
            }
            if (ptr >= 0) {
                out[i] = h1Ema[ptr]
            }
        }
        return out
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
