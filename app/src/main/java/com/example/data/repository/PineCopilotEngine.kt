package com.example.data.repository

import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineDiagnostic
import com.example.engine.pine.PineInterpreter
import com.example.i18n.AppLanguage
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class PineValidationReport(
    val isValid: Boolean,
    val normalizedCode: String,
    val diagnostics: List<PineDiagnostic>,
    val formattedErrors: List<String>,
    val renderedModel: IndicatorRenderModel? = null
)

object PineCopilotEngine {

    private val SUPPORTED_TA_FUNCTIONS = setOf(
        "ta.sma", "ta.ema", "ta.rma", "ta.wma", "ta.hma", "ta.rsi", "ta.atr", "ta.tr",
        "ta.stdev", "ta.vwap", "ta.change", "ta.mom", "ta.roc", "ta.sar", "ta.psar",
        "ta.cci", "ta.obv", "ta.mfi", "ta.willr", "ta.wpr", "ta.cmf", "ta.adl", "ta.ao",
        "ta.highest", "ta.lowest", "ta.crossover", "ta.crossunder", "ta.cross",
        "ta.rising", "ta.falling", "ta.barssince", "ta.valuewhen",
        "ta.pivothigh", "ta.pivotlow", "ta.macd", "ta.bb", "ta.kc", "ta.donchian",
        "ta.supertrend", "ta.stoch", "ta.dmi", "ta.ichimoku", "ta.pivots", "ta.camarilla", "ta.squeeze"
    )

    private val SUPPORTED_STRATEGY_MEMBERS = setOf(
        "strategy.entry", "strategy.close", "strategy.close_all", "strategy.exit",
        "strategy.long", "strategy.short", "strategy.cash", "strategy.percent_of_equity",
        "strategy.position_size", "strategy.position_avg_price", "strategy.equity",
        "strategy.netprofit", "strategy.closedtrades", "strategy.wintrades", "strategy.losstrades"
    )

    fun buildCopilotSystemPrompt(
        language: AppLanguage,
        scriptTitle: String,
        currentCode: String
    ): String {
        val replyLang = if (language == AppLanguage.ES) "Spanish" else "English"
        val cleanTitle = scriptTitle.trim().ifBlank { "Custom Pine v6" }
        val editorSection = if (currentCode.isBlank()) {
            "(Editor is currently empty — generate a complete new script.)"
        } else {
            "Current code in editor:\n```pine\n${currentCode.trim()}\n```"
        }

        return """
You are the TradeCanvas Pine Script v6 Copilot inside an Android native trading terminal.
Always explain briefly in $replyLang, and ALWAYS include the COMPLETE runnable script inside a single ```pine ... ``` code fence (never partial diffs or ellipses `...`).

=== TRADECANVAS PINE ENGINE SPECIFICATION (EXACT SUPPORTED SUBSET) ===
1. Header & Declaration (REQUIRED):
   //@version=6
   indicator("$cleanTitle", overlay=true)   // or overlay=false for oscillators/histograms
   OR for backtestable strategies:
   strategy("$cleanTitle", overlay=true, initial_capital=10000)

2. Built-in Series & Variables:
   open, high, low, close, volume, hl2, hlc3, ohlc4, time, bar_index
   timeframe.multiplier, syminfo.ticker, syminfo.tickerid, syminfo.mintick, barstate.islast, na
   Series offset indexing: close[1], high[2], etc. (always integer offset >= 0).

3. Supported Inputs:
   input.int(defval, "Title", minval=..., maxval=..., step=...)
   input.float(defval, "Title", minval=..., maxval=..., step=...)
   input.bool(true, "Title")
   input.string("60", "Title")
   input.color(#00E676, "Title")

4. Supported Technical Analysis Functions (`ta.*`):
   Single series / numeric:
   ta.sma(src, len), ta.ema(src, len), ta.rma(src, len), ta.wma(src, len), ta.hma(src, len)
   ta.rsi(src, len), ta.atr(len), ta.tr, ta.stdev(src, len), ta.vwap(src)
   ta.change(src, len), ta.mom(src, len), ta.roc(src, len), ta.sar(start, inc, max), ta.cci(src, len)
   ta.obv, ta.mfi(src, len), ta.willr(len), ta.cmf(len), ta.adl, ta.ao
   ta.highest(src, len), ta.lowest(src, len)
   ta.crossover(a, b), ta.crossunder(a, b), ta.cross(a, b), ta.rising(src, len), ta.falling(src, len)
   ta.barssince(cond), ta.valuewhen(cond, src, occ)
   ta.pivothigh(high, left, right), ta.pivotlow(low, left, right)

   Tuple destructuring functions:
   [macdLine, sigLine, histLine] = ta.macd(close, 12, 26, 9)
   [basis, upper, lower] = ta.bb(close, 20, 2.0)
   [kMid, kUpper, kLower] = ta.kc(close, 20, 1.5)
   [dMid, dUpper, dLower] = ta.donchian(20)
   [stVal, stDir] = ta.supertrend(3.0, 10)
   [k, d] = ta.stoch(close, high, low, 14, 3, 3)
   [diPlus, diMinus, adx] = ta.dmi(14, 14)
   [mom, sqz] = ta.squeeze(20, 2.0, 20, 1.5)

5. Multi-Timeframe, Math, String & Plotting:
   request.security(syminfo.tickerid, "60", ta.ema(close, 50))
   math.abs, math.max, math.min, math.sqrt, math.pow, math.round, math.floor, math.ceil
   nz(x, 0.0), na(x), int(x), float(x), str.tostring(x, "#.00")
   plot(series, title="...", color=#00E676, linewidth=2, style=plot.style_line, force_overlay=true)
   plot styles: plot.style_line, plot.style_histogram, plot.style_circles, plot.style_stepline
   hline(50, title="Mid", color=#6B7488, linewidth=1)
   alertcondition(cond, "Alert Title", "Message")
   Colors: #RRGGBB, color.lime, color.green, color.red, color.blue, color.yellow, color.orange, color.white, color.gray, color.new(color.green, 50)

6. Control Flow, State, Tables & Drawings:
   if ... / else if ... / else (4-space indentation!)
   var float x = na   and reassignment x := ...
   for i = 0 to n     / while cond
   User functions: myFn(x) => ...
   table.new(position.top_right, cols, rows, bgcolor=#161B22, border_color=#333A4D, border_width=1)
   table.cell(tbl, col, row, "text", text_color=#E6EDF3)
   line.new / box.new / label.new (plus .set_*, .delete)

7. Strategy Backtest Engine (`strategy.*`):
   strategy.entry("Long", strategy.long)
   strategy.entry("Short", strategy.short)
   strategy.close("Long") / strategy.close_all()
   strategy.exit("Exit", "Long", profit=..., loss=..., stop=..., limit=...)
   Variables: strategy.position_size, strategy.position_avg_price, strategy.equity, strategy.netprofit

8. STRICT RESTRICTIONS (DO NOT USE — NOT SUPPORTED):
   - Do NOT use `import`, `library()`, `//@version=5` or older, `switch` with multi-line unindented syntax unless standard `if/else`, `ta.percentrank`, `ta.linreg`, `ta.correlation`, `request.financial`, or TradingView-only UI plots like `bgcolor()` / `barcolor()` / `plotcandle()` as sole output without `plot()` or `strategy.entry()`.
   - Always include at least one `plot(...)`, `hline(...)`, `table.new(...)`, `line.new(...)`, `box.new(...)`, `label.new(...)`, or `strategy.*` call so the script produces visible chart output.
   - Keep variable names simple alphanumeric/underscore. Use explicit 4-space indentation inside `if`/`for`/`while`.
    - Use TradeCanvas's exact `ta.*` signatures (note: `ta.bb(close, 20, 2.0)` takes 3 args, `ta.donchian(20)` takes 1 arg, `ta.supertrend(3.0, 10)` takes 2 args).

$editorSection
        """.trimIndent()
    }

    fun buildAutoFixUserPrompt(
        language: AppLanguage,
        scriptTitle: String,
        brokenCode: String,
        errors: List<String>
    ): String {
        val errText = errors.joinToString("\n") { "- $it" }
        return if (language == AppLanguage.ES) {
            """
El script "$scriptTitle" falló la validación/compilación en TradeCanvas con estos errores:
$errText

Código actual:
```pine
$brokenCode
```

Corrige todos los errores usando únicamente funciones, argumentos y sintaxis válidas de TradeCanvas Pine v6. Devuelve el código completo corregido dentro de un único bloque ```pine ... ```.
            """.trimIndent()
        } else {
            """
The script "$scriptTitle" failed TradeCanvas validation/compilation with these errors:
$errText

Current code:
```pine
$brokenCode
```

Fix all errors using only valid TradeCanvas Pine v6 syntax, functions, and signatures. Return the complete corrected code inside a single ```pine ... ``` block.
            """.trimIndent()
        }
    }

    fun extractPineCode(modelReply: String): String? {
        val fencedRegex = Regex("```(?:pine|pinescript|pinev6)?\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val match = fencedRegex.findAll(modelReply).lastOrNull()
        val fromFence = match?.groupValues?.getOrNull(1)?.trim()
        if (!fromFence.isNullOrBlank()) {
            return normalizePineHeader(fromFence)
        }
        val trimmed = modelReply.trim()
        if (trimmed.contains("//@version=") ||
            Regex("""^\s*(indicator|strategy)\s*\(""", RegexOption.MULTILINE).containsMatchIn(trimmed)
        ) {
            return normalizePineHeader(trimmed)
        }
        return null
    }

    fun normalizePineHeader(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        val verRegex = Regex("""^\s*//@version=\d+""", RegexOption.MULTILINE)
        return if (verRegex.containsMatchIn(clean)) {
            verRegex.replaceFirst(clean, "//@version=6")
        } else {
            "//@version=6\n$clean"
        }
    }

    fun validatePineScript(
        scriptId: String,
        title: String,
        sourceCode: String,
        candles: List<Candle>,
        h1Candles: List<Candle> = emptyList(),
        symbolMeta: SymbolMeta? = null,
        timeframe: Timeframe = Timeframe.M5,
        interpreter: PineInterpreter = PineInterpreter()
    ): PineValidationReport {
        val trimmed = sourceCode.trim()
        val diagnostics = mutableListOf<PineDiagnostic>()

        if (trimmed.isEmpty()) {
            diagnostics.add(PineDiagnostic(1, "Script source is empty", DiagnosticSeverity.ERROR))
            return PineValidationReport(
                isValid = false,
                normalizedCode = "",
                diagnostics = diagnostics,
                formattedErrors = formatErrors(diagnostics)
            )
        }

        val lines = trimmed.lines()
        var hasDeclaration = false
        var hasOutputStatement = false
        var totalParenBalance = 0
        var totalBracketBalance = 0
        var firstOpenParenLine = -1
        var firstOpenBracketLine = -1

        lines.forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            val stripped = stripLineCommentPreserveStrings(rawLine).trim()
            if (stripped.isEmpty()) return@forEachIndexed

            if (Regex("""^(indicator|strategy)\s*\(""").containsMatchIn(stripped)) {
                hasDeclaration = true
            }
            if (stripped.contains("plot(") ||
                stripped.contains("hline(") ||
                stripped.contains("plotshape(") ||
                stripped.contains("fill(") ||
                stripped.contains("strategy.") ||
                stripped.contains("table.") ||
                stripped.contains("line.new") ||
                stripped.contains("box.new") ||
                stripped.contains("label.new") ||
                stripped.contains("alertcondition(")
            ) {
                hasOutputStatement = true
            }

            if (stripped.startsWith("import ")) {
                diagnostics.add(
                    PineDiagnostic(lineNum, "Unsupported directive 'import' in TradeCanvas Pine v6", DiagnosticSeverity.ERROR)
                )
            }

            val balanceDelta = checkLineQuotesAndDelims(stripped)
            if (balanceDelta.unclosedQuote) {
                diagnostics.add(PineDiagnostic(lineNum, "Unclosed string literal", DiagnosticSeverity.ERROR))
            }
            if (totalParenBalance == 0 && balanceDelta.parenDelta > 0) firstOpenParenLine = lineNum
            if (totalBracketBalance == 0 && balanceDelta.bracketDelta > 0) firstOpenBracketLine = lineNum
            totalParenBalance += balanceDelta.parenDelta
            totalBracketBalance += balanceDelta.bracketDelta
            if (totalParenBalance < 0) {
                diagnostics.add(PineDiagnostic(lineNum, "Unexpected closing ')'", DiagnosticSeverity.ERROR))
                totalParenBalance = 0
            }
            if (totalBracketBalance < 0) {
                diagnostics.add(PineDiagnostic(lineNum, "Unexpected closing ']'", DiagnosticSeverity.ERROR))
                totalBracketBalance = 0
            }

            // Catch unsupported ta.* or strategy.* identifiers early
            Regex("""\b(ta\.[A-Za-z_][A-Za-z0-9_]*)""").findAll(stripped).forEach { m ->
                val fn = m.groupValues[1]
                if (fn !in SUPPORTED_TA_FUNCTIONS) {
                    diagnostics.add(
                        PineDiagnostic(lineNum, "Unsupported function '$fn' in TradeCanvas Pine v6", DiagnosticSeverity.ERROR)
                    )
                }
            }
            Regex("""\b(strategy\.[A-Za-z_][A-Za-z0-9_]*)""").findAll(stripped).forEach { m ->
                val member = m.groupValues[1]
                if (member !in SUPPORTED_STRATEGY_MEMBERS) {
                    diagnostics.add(
                        PineDiagnostic(lineNum, "Unsupported strategy member '$member'", DiagnosticSeverity.ERROR)
                    )
                }
            }

            if (Regex("""\b(ta\.[A-Za-z_][A-Za-z0-9_]*|plot|hline|indicator|strategy|alertcondition)\s*\(\s*\)""").containsMatchIn(stripped) ||
                Regex("""\(\s*,|,\s*\)""").containsMatchIn(stripped)
            ) {
                diagnostics.add(
                    PineDiagnostic(lineNum, "Invalid or empty function arguments near: ${stripped.take(40)}", DiagnosticSeverity.ERROR)
                )
            }

            if (looksLikePlainProse(stripped)) {
                diagnostics.add(
                    PineDiagnostic(lineNum, "Invalid Pine syntax near: ${stripped.take(40)}", DiagnosticSeverity.ERROR)
                )
            }
        }

        if (totalParenBalance > 0) {
            val ln = if (firstOpenParenLine > 0) firstOpenParenLine else 1
            diagnostics.add(PineDiagnostic(ln, "Unclosed '('", DiagnosticSeverity.ERROR))
        }
        if (totalBracketBalance > 0) {
            val ln = if (firstOpenBracketLine > 0) firstOpenBracketLine else 1
            diagnostics.add(PineDiagnostic(ln, "Unclosed '['", DiagnosticSeverity.ERROR))
        }

        if (!hasDeclaration) {
            diagnostics.add(
                PineDiagnostic(1, "Missing indicator(...) or strategy(...) declaration", DiagnosticSeverity.ERROR)
            )
        }

        val normalized = normalizePineHeader(trimmed)
        val parseResult = interpreter.analyzeOnly(normalized)
        diagnostics.addAll(parseResult.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR })

        val effectiveCandles = if (candles.size >= 25) candles else fallbackValidationCandles(96)
        val effectiveMeta = symbolMeta ?: SymbolMeta(
            exchange = ExchangeId.BITGET_FUTURES,
            symbol = "BTCUSDT",
            displayName = "BTC/USDT",
            description = "Validation Feed",
            assetClass = AssetClass.CRYPTO,
            timezone = "UTC",
            minTick = 0.1
        )

        var evaluatedModel: IndicatorRenderModel? = null
        if (diagnostics.none { it.severity == DiagnosticSeverity.ERROR }) {
            val model = interpreter.evaluate(
                scriptId = scriptId,
                source = normalized,
                candles = effectiveCandles,
                symbolMeta = effectiveMeta,
                timeframe = timeframe,
                overridesJson = "{}",
                h1Candles = h1Candles,
                fallbackTitle = title
            )
            evaluatedModel = model
            diagnostics.addAll(model.diagnostics.filter { it.severity == DiagnosticSeverity.ERROR })

            val hasRenderedData = model.overlayPlots.isNotEmpty() ||
                model.subpanePlots.isNotEmpty() ||
                model.strategySummary != null ||
                model.lines.isNotEmpty() ||
                model.boxes.isNotEmpty() ||
                model.labels.isNotEmpty() ||
                model.tables.isNotEmpty() ||
                model.alertTriggers.isNotEmpty()

            if (!hasOutputStatement && !hasRenderedData && diagnostics.none { it.severity == DiagnosticSeverity.ERROR }) {
                diagnostics.add(
                    PineDiagnostic(
                        1,
                        "Script has no plot(), hline(), table, drawing, or strategy.* output",
                        DiagnosticSeverity.ERROR
                    )
                )
            }
        }

        val distinctErrors = diagnostics
            .filter { it.severity == DiagnosticSeverity.ERROR }
            .distinctBy { "${it.line}:${it.message}" }

        return PineValidationReport(
            isValid = distinctErrors.isEmpty(),
            normalizedCode = normalized,
            diagnostics = distinctErrors,
            formattedErrors = formatErrors(distinctErrors),
            renderedModel = evaluatedModel
        )
    }

    private fun formatErrors(diagnostics: List<PineDiagnostic>): List<String> {
        return diagnostics
            .filter { it.severity == DiagnosticSeverity.ERROR }
            .map { "L${it.line}: ${it.message}" }
    }

    private fun stripLineCommentPreserveStrings(raw: String): String {
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (i in raw.indices) {
            val c = raw[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\') {
                escaped = true
                continue
            }
            if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (c == '/' && i + 1 < raw.length && raw[i + 1] == '/' && !inSingle && !inDouble) {
                return raw.substring(0, i)
            }
        }
        return raw
    }

    private data class LineDelimsResult(
        val unclosedQuote: Boolean,
        val parenDelta: Int,
        val bracketDelta: Int
    )

    private fun checkLineQuotesAndDelims(line: String): LineDelimsResult {
        var inSingle = false
        var inDouble = false
        var escaped = false
        var parenBalance = 0
        var bracketBalance = 0
        for (c in line) {
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\') {
                escaped = true
                continue
            }
            if (c == '"' && !inSingle) {
                inDouble = !inDouble
                continue
            }
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle
                continue
            }
            if (inSingle || inDouble) continue
            when (c) {
                '(' -> parenBalance++
                ')' -> parenBalance--
                '[' -> bracketBalance++
                ']' -> bracketBalance--
            }
        }
        return LineDelimsResult(
            unclosedQuote = inSingle || inDouble,
            parenDelta = parenBalance,
            bracketDelta = bracketBalance
        )
    }

    private fun looksLikePlainProse(line: String): Boolean {
        val controlPrefixes = listOf(
            "if ", "else", "for ", "while ", "type ", "method ", "export ", "break", "continue", "var ", "varip "
        )
        if (controlPrefixes.any { line == it.trim() || line.startsWith(it) }) return false
        if (line.any { it in "=()[]+-*/<>?:.&|," }) return false
        val tokens = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return tokens.size >= 2
    }

    private fun fallbackValidationCandles(count: Int): List<Candle> {
        val startMs = 1_700_000_000_000L
        val out = ArrayList<Candle>(count)
        var price = 42_000.0
        for (i in 0 until count) {
            val wave = sin(i * 0.24) * 280.0 + cos(i * 0.09) * 180.0
            val open = price
            val close = (42_000.0 + i * 25.0 + wave).coerceAtLeast(1000.0)
            val high = max(open, close) + 110.0 + abs(sin(i * 0.5)) * 75.0
            val low = min(open, close) - 110.0 - abs(cos(i * 0.4)) * 75.0
            val vol = 900.0 + abs(sin(i * 0.35)) * 1800.0
            out.add(Candle(startMs + i * 300_000L, open, high, low, close, vol, isConfirmed = true))
            price = close
        }
        return out
    }
}
