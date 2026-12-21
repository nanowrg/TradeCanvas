package com.example.data.repository

import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineDiagnostic
import com.example.engine.pine.PineInterpreter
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
