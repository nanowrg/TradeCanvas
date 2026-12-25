package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

data class PineQuickToken(
    val id: String,
    val label: String,
    val insertText: String
)

data class PineStarterExample(
    val id: String,
    val titleEs: String,
    val titleEn: String,
    val descEs: String,
    val descEn: String,
    val badge: String,
    val sourceCode: String
)

object PineCodeUtils {

    val QUICK_TOKENS: List<PineQuickToken> = listOf(
        PineQuickToken("ta_ema", "ta.ema(", "ta.ema("),
        PineQuickToken("ta_rsi", "ta.rsi(", "ta.rsi("),
        PineQuickToken("plot", "plot(", "plot("),
        PineQuickToken("input_int", "input.int(", "input.int("),
        PineQuickToken("alertcondition", "alertcondition(", "alertcondition("),
        PineQuickToken("strategy_entry", "strategy.entry(", "strategy.entry("),
        PineQuickToken("close", "close", "close"),
        PineQuickToken("prev_bar", "[1]", "[1]"),
        PineQuickToken("arrow", "=>", " => ")
    )

    private val KEYWORDS = setOf(
        "indicator", "strategy", "library", "if", "else", "for", "to", "by", "in",
        "while", "break", "continue", "var", "varip", "type", "method", "export",
        "import", "switch", "true", "false", "na", "and", "or", "not",
        "int", "float", "bool", "string", "color", "series", "simple", "const"
    )

    private val NAMESPACES = setOf(
        "ta", "strategy", "math", "str", "array", "matrix", "map",
        "line", "box", "label", "table", "request", "input", "color",
        "plot", "barstate", "syminfo", "timeframe", "log"
    )

    private val BUILTIN_FUNCTIONS = setOf(
        "plot", "hline", "plotshape", "fill", "alertcondition", "nz", "na", "fixnan",
        "open", "high", "low", "close", "volume", "hl2", "hlc3", "ohlc4", "time", "bar_index"
    )

    fun formatPineCode(raw: String): String {
        val lines = raw.replace("\r\n", "\n").lines()
        val out = ArrayList<String>(lines.size)
        var indentLevel = 0
        var prevBlank = false

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (out.isNotEmpty() && !prevBlank) {
                    out.add("")
                }
                prevBlank = true
                continue
            }
            prevBlank = false

            if (trimmed.startsWith("//")) {
                out.add("    ".repeat(indentLevel) + trimmed)
                continue
            }

            if (trimmed == "else" || trimmed.startsWith("else ") || trimmed.startsWith("else if ")) {
                indentLevel = (indentLevel - 1).coerceAtLeast(0)
            } else if (trimmed.startsWith(")") || trimmed.startsWith("]")) {
                indentLevel = (indentLevel - 1).coerceAtLeast(0)
            }

            val codeOnly = stripCommentsOnly(trimmed).trim()
            val formattedLine = "    ".repeat(indentLevel) + trimmed
            out.add(formattedLine)

            val opensBlock = codeOnly.startsWith("if ") ||
                codeOnly == "else" ||
                codeOnly.startsWith("else ") ||
                codeOnly.startsWith("for ") ||
                codeOnly.startsWith("while ") ||
                codeOnly.startsWith("type ") ||
                codeOnly.endsWith("=>")

            if (opensBlock) {
                indentLevel = (indentLevel + 1).coerceAtMost(6)
            }
        }
        return out.joinToString("\n").trimEnd()
    }

    private fun stripCommentsOnly(line: String): String {
        var inStr = false
        var quote = ' '
        for (i in 0 until line.length - 1) {
            val c = line[i]
            if (inStr) {
                if (c == quote && (i == 0 || line[i - 1] != '\\')) inStr = false
            } else {
                if (c == '"' || c == '\'') {
                    inStr = true
                    quote = c
                } else if (c == '/' && line[i + 1] == '/') {
                    return line.substring(0, i)
                }
            }
        }
        return line
    }

    fun highlightPineSyntax(
        text: String,
        keywordColor: Color = Color(0xFFC792EA),
        functionColor: Color = Color(0xFF82AAFF),
        commentColor: Color = Color(0xFF6A9955),
        stringColor: Color = Color(0xFFC3E88D),
        numberColor: Color = Color(0xFFF78C6C),
        accentColor: Color = Color(0xFFCCFF00)
    ): AnnotatedString {
        if (text.length > 15_000) return AnnotatedString(text)
        return buildAnnotatedString {
            append(text)
            val len = text.length
            var i = 0
            while (i < len) {
                val c = text[i]
                // Comment //
                if (c == '/' && i + 1 < len && text[i + 1] == '/') {
                    var end = text.indexOf('\n', i)
                    if (end < 0) end = len
                    val isDirective = text.startsWith("//@version", i)
                    addStyle(
                        SpanStyle(
                            color = if (isDirective) accentColor else commentColor,
                            fontStyle = if (isDirective) FontStyle.Normal else FontStyle.Italic,
                            fontWeight = if (isDirective) FontWeight.Bold else FontWeight.Normal
                        ),
                        i,
                        end
                    )
                    i = end
                    continue
                }
                // String literal "..." or '...'
                if (c == '"' || c == '\'') {
                    val start = i
                    i++
                    while (i < len) {
                        if (text[i] == c && text[i - 1] != '\\') {
                            i++
                            break
                        }
                        if (text[i] == '\n') break
                        i++
                    }
                    addStyle(SpanStyle(color = stringColor), start, i)
                    continue
                }
                // Hex color #RRGGBB
                if (c == '#') {
                    val start = i
                    i++
                    while (i < len && text[i].isLetterOrDigit()) i++
                    addStyle(SpanStyle(color = numberColor, fontWeight = FontWeight.SemiBold), start, i)
                    continue
                }
                // Numbers
                if (c.isDigit() && (i == 0 || !text[i - 1].isLetterOrDigit())) {
                    val start = i
                    while (i < len && (text[i].isDigit() || text[i] == '.')) i++
                    addStyle(SpanStyle(color = numberColor), start, i)
                    continue
                }
                // Identifiers / namespaces / keywords
                if (c.isLetter() || c == '_') {
                    val start = i
                    while (i < len && (text[i].isLetterOrDigit() || text[i] == '_' || text[i] == '.')) i++
                    val word = text.substring(start, i)
                    val dot = word.indexOf('.')
                    val prefix = if (dot > 0) word.substring(0, dot) else word
                    when {
                        word in KEYWORDS -> {
                            addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), start, i)
                        }
                        prefix in NAMESPACES -> {
                            addStyle(SpanStyle(color = functionColor, fontWeight = FontWeight.Medium), start, i)
                        }
                        word in BUILTIN_FUNCTIONS -> {
                            addStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Medium), start, i)
                        }
                    }
                    continue
                }
                // Arrow => or :=
                if ((c == '=' && i + 1 < len && text[i + 1] == '>') || (c == ':' && i + 1 < len && text[i + 1] == '=')) {
                    addStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold), i, i + 2)
                    i += 2
                    continue
                }
                i++
            }
        }
    }
}

object PineStarterLibrary {
    val examples: List<PineStarterExample> = listOf(
        PineStarterExample(
            id = "starter_bollinger_squeeze",
            titleEs = "Bollinger Squeeze",
            titleEn = "Bollinger Squeeze",
            descEs = "Bandas de Bollinger vs Keltner + histograma de compresión",
            descEn = "Bollinger vs Keltner compression & momentum histogram",
            badge = "VOLATILIDAD",
            sourceCode = """
//@version=6
indicator("Bollinger Squeeze", overlay=false)
bbLen = input.int(20, "BB Length", minval=5)
kcLen = input.int(20, "KC Length", minval=5)
[mom, sqz] = ta.squeeze(bbLen, 2.0, kcLen, 1.5)
plot(mom, title="Squeeze Momentum", color=#00E676, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_ema_cross",
            titleEs = "EMA Cross",
            titleEn = "EMA Cross",
            descEs = "Cruce rápido EMA 9/21 con alertas de cruce alcista y bajista",
            descEn = "Fast 9/21 EMA crossover with bull & bear alert conditions",
            badge = "TENDENCIA",
            sourceCode = """
//@version=6
indicator("EMA Cross", overlay=true)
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
        PineStarterExample(
            id = "starter_htf_trend",
            titleEs = "HTF Trend",
            titleEn = "HTF Trend",
            descEs = "Media móvil EMA 50 proyectada desde temporalidad superior (1H)",
            descEn = "Higher-timeframe 1H EMA 50 causal trend overlay",
            badge = "MULTI-TF",
            sourceCode = """
//@version=6
indicator("HTF Trend (1H EMA)", overlay=true)
htfTf = input.string("60", "HTF Minutes")
emaLen = input.int(50, "HTF EMA Length", minval=5)
htfEma = request.security(syminfo.tickerid, htfTf, ta.ema(close, emaLen))
plot(htfEma, title="HTF EMA", color=#FACC15, linewidth=2, force_overlay=true)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_macd_histogram",
            titleEs = "MACD Histogram",
            titleEn = "MACD Histogram",
            descEs = "MACD 12/26/9 completo con señal e histograma en subpanel",
            descEn = "Full 12/26/9 MACD line, signal and histogram subpane",
            badge = "MOMENTUM",
            sourceCode = """
//@version=6
indicator("MACD Histogram", overlay=false)
fast = input.int(12, "Fast", minval=2)
slow = input.int(26, "Slow", minval=5)
sig = input.int(9, "Signal", minval=2)
[m, s, h] = ta.macd(close, fast, slow, sig)
plot(m, title="MACD", color=#2962FF, linewidth=2, force_overlay=false)
plot(s, title="Signal", color=#FF9800, linewidth=2, force_overlay=false)
plot(h, title="Histogram", color=#CCFF00, style=plot.style_histogram, force_overlay=false)
hline(0, title="Zero", color=#6B7488)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_pivot_levels",
            titleEs = "Pivot Levels",
            titleEn = "Pivot Levels",
            descEs = "Detección de máximos y mínimos pivote en el gráfico",
            descEn = "Swing pivot high and pivot low detection overlay",
            badge = "ESTRUCTURA",
            sourceCode = """
//@version=6
indicator("Pivot Levels", overlay=true)
leftBars = input.int(5, "Pivot Left", minval=1)
rightBars = input.int(3, "Pivot Right", minval=1)
ph = ta.pivothigh(high, leftBars, rightBars)
pl = ta.pivotlow(low, leftBars, rightBars)
var float lastRes = na
var float lastSup = na
if not na(ph)
    lastRes := ph
if not na(pl)
    lastSup := pl
plot(lastRes, title="Pivot High", color=#FF3B69, linewidth=1, force_overlay=true)
plot(lastSup, title="Pivot Low", color=#00E676, linewidth=1, force_overlay=true)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_rsi_zones",
            titleEs = "RSI Zones",
            titleEn = "RSI Zones",
            descEs = "RSI 14 con niveles de sobrecompra (70) y sobreventa (30)",
            descEn = "RSI 14 oscillator with 70/30 overbought/oversold zones",
            badge = "OSCILADOR",
            sourceCode = """
//@version=6
indicator("RSI Zones", overlay=false)
len = input.int(14, "RSI Length", minval=2)
ob = input.int(70, "Overbought", minval=50, maxval=95)
os = input.int(30, "Oversold", minval=5, maxval=50)
r = ta.rsi(close, len)
plot(r, title="RSI", color=#CCFF00, linewidth=2, force_overlay=false)
hline(ob, title="Overbought", color=#FF3B69)
hline(os, title="Oversold", color=#00E676)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_stats_table",
            titleEs = "Stats Table",
            titleEn = "Stats Table",
            descEs = "Tabla resumen en esquina con tendencia EMA, RSI y rango ATR",
            descEn = "Corner telemetry table displaying EMA trend, RSI & ATR",
            badge = "TELEMETRÍA",
            sourceCode = """
//@version=6
indicator("Stats Table", overlay=true)
emaLen = input.int(50, "EMA Length", minval=5)
rsiLen = input.int(14, "RSI Length", minval=2)
e = ta.ema(close, emaLen)
r = ta.rsi(close, rsiLen)
a = ta.atr(14)
plot(e, title="Trend EMA", color=#CCFF00, linewidth=2, force_overlay=true)
var tbl = table.new(position.top_right, 2, 3, bgcolor=#161B22, border_color=#333A4D, border_width=1)
if barstate.islast
    table.cell(tbl, 0, 0, "Trend", text_color=#9BA4B8)
    table.cell(tbl, 1, 0, close >= e ? "BULL" : "BEAR", text_color=close >= e ? #00E676 : #FF3B69)
    table.cell(tbl, 0, 1, "RSI", text_color=#9BA4B8)
    table.cell(tbl, 1, 1, str.tostring(r, "#.0"), text_color=#E6EDF3)
    table.cell(tbl, 0, 2, "ATR", text_color=#9BA4B8)
    table.cell(tbl, 1, 2, str.tostring(a, "#.00"), text_color=#FACC15)
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_volume_spike_alert",
            titleEs = "Volume Spike Alert",
            titleEn = "Volume Spike Alert",
            descEs = "Detector de picos de volumen respecto a su media móvil",
            descEn = "Abnormal volume spike detector vs moving average",
            badge = "VOLUMEN",
            sourceCode = """
//@version=6
indicator("Volume Spike Alert", overlay=false)
len = input.int(20, "Vol MA Length", minval=2)
mult = input.float(2.0, "Spike Multiplier", minval=1.1, step=0.1)
vma = ta.sma(volume, len)
spike = volume > vma * mult
plot(volume, title="Volume", color=#38BDF8, style=plot.style_histogram, force_overlay=false)
plot(vma * mult, title="Threshold", color=#FF9800, linewidth=1, force_overlay=false)
alertcondition(spike, "Volume Spike", "Volume exceeded MA threshold")
            """.trimIndent()
        ),
        PineStarterExample(
            id = "starter_strategy_backtest",
            titleEs = "Strategy Backtest",
            titleEn = "Strategy Backtest",
            descEs = "Estrategia de cruce EMA 9/21 con backtest, PnL, Win Rate y marcadores",
            descEn = "EMA 9/21 crossover strategy with equity stats & chart markers",
            badge = "STRATEGY",
            sourceCode = """
//@version=6
strategy("EMA Cross Strategy", overlay=true, initial_capital=10000)
fastLen = input.int(9, "EMA Fast", minval=2)
slowLen = input.int(21, "EMA Slow", minval=5)
eFast = ta.ema(close, fastLen)
eSlow = ta.ema(close, slowLen)
plot(eFast, title="EMA Fast", color=#00E676, linewidth=2, force_overlay=true)
plot(eSlow, title="EMA Slow", color=#FF3B69, linewidth=2, force_overlay=true)
longCond = ta.crossover(eFast, eSlow)
shortCond = ta.crossunder(eFast, eSlow)
if longCond
    strategy.entry("Long", strategy.long)
if shortCond
    strategy.entry("Short", strategy.short)
            """.trimIndent()
        )
    )
}
