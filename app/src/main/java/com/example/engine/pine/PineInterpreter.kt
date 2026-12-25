package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.Candle
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Local Pine Script v6 parser, validator, and AST/expression evaluator for custom Pine Studio scripts.
 * Enforces TradeCanvas Pine v6 subset rules: //@version=6 header, explicit integer series indexing,
 * ta.*, math.*, str.*, syminfo.*, timeframe.*, barstate.*, input.*, plot(), alertcondition(), log.*().
 */
class PineInterpreter {

    data class ParseResult(
        val inputDefs: List<PineInputDef>,
        val diagnostics: List<PineDiagnostic>,
        val indicatorTitle: String,
        val overlay: Boolean
    )

    private data class PreparedLine(
        val lineNum: Int,
        val text: String
    )

    private data class CachedScript(
        val parseResult: ParseResult,
        val bodyLines: List<PreparedLine>,
        val usesTime: Boolean,
        val usesHl2: Boolean,
        val usesHlc3: Boolean,
        val usesOhlc4: Boolean,
        val usesBarIndex: Boolean,
        val usesTfMultiplier: Boolean
    )

    private val scriptCacheLock = Any()
    private val scriptCache = object : LinkedHashMap<String, CachedScript>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedScript>?): Boolean = size > 16
    }

    private val overridesCacheLock = Any()
    private val overridesCache = object : LinkedHashMap<String, Map<String, String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean = size > 16
    }

    private val indexRegex = Regex("""\[([^\]\s]+)\]""")

    fun analyzeOnly(source: String): ParseResult {
        return if (PineV6BlockRuntime.requiresBlockRuntime(source)) {
            PineV6BlockRuntime.analyzeOnly(source)
        } else {
            getOrPrepareScript(source).parseResult
        }
    }

    private fun getOrPrepareScript(source: String): CachedScript {
        synchronized(scriptCacheLock) {
            scriptCache[source]?.let { return it }
        }
        val lines = source.lines()
        val diagnostics = mutableListOf<PineDiagnostic>()
        val inputs = mutableListOf<PineInputDef>()
        val bodyLines = mutableListOf<PreparedLine>()

        // No blocking errors/warnings for missing //@version=6 or older version markers:
        // execute seamlessly as Pine v6 as requested.

        var title = "Custom Pine v6"
        var overlay = true
        var usesTime = false
        var usesHl2 = false
        var usesHlc3 = false
        var usesOhlc4 = false
        var usesBarIndex = false
        var usesTfMultiplier = false

        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val line = stripComments(raw).trim()
            if (line.isEmpty()) return@forEachIndexed

            if (line.startsWith("indicator(") || line.startsWith("strategy(")) {
                val args = extractParenArgs(line)
                val firstPositional = args.firstOrNull()?.takeIf { !it.contains("=") }
                val namedTitle = args.firstOrNull { it.substringBefore("=").trim() == "title" }
                    ?.substringAfter("=")?.trim()
                val namedShort = args.firstOrNull { it.substringBefore("=").trim() == "shorttitle" }
                    ?.substringAfter("=")?.trim()
                val parsedTitle = (namedTitle ?: namedShort ?: firstPositional)?.let { unquote(it) }?.trim()
                if (!parsedTitle.isNullOrBlank()) title = parsedTitle
                args.forEach { arg ->
                    if (arg.substringBefore("=").trim() == "overlay") {
                        overlay = arg.substringAfter("=").trim().equals("true", ignoreCase = true)
                    }
                }
                return@forEachIndexed
            }

            // Keep indexing permissive; only actual runtime/syntax failures emit errors.

            // Parse input.* declarations
            val eqIdx = line.indexOf('=')
            if (eqIdx > 0 && !line.startsWith("if ") && !line.startsWith("for ")) {
                val lhs = line.substring(0, eqIdx).trim().split(" ").last()
                val rhs = line.substring(eqIdx + 1).trim()
                parseInputDef(lhs, rhs)?.let { inputs.add(it) }
            }

            if (!usesTime && line.contains("time")) usesTime = true
            if (!usesHl2 && line.contains("hl2")) usesHl2 = true
            if (!usesHlc3 && (line.contains("hlc3") || line.contains("ta.vwap"))) usesHlc3 = true
            if (!usesOhlc4 && line.contains("ohlc4")) usesOhlc4 = true
            if (!usesBarIndex && line.contains("bar_index")) usesBarIndex = true
            if (!usesTfMultiplier && line.contains("timeframe.multiplier")) usesTfMultiplier = true

            bodyLines.add(PreparedLine(lineNum, line))
        }

        val cached = CachedScript(
            parseResult = ParseResult(inputs.toList(), diagnostics.toList(), title, overlay),
            bodyLines = bodyLines.toList(),
            usesTime = usesTime,
            usesHl2 = usesHl2,
            usesHlc3 = usesHlc3,
            usesOhlc4 = usesOhlc4,
            usesBarIndex = usesBarIndex,
            usesTfMultiplier = usesTfMultiplier
        )
        synchronized(scriptCacheLock) {
            scriptCache[source] = cached
        }
        return cached
    }

    fun evaluate(
        scriptId: String,
        source: String,
        candles: List<Candle>,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        overridesJson: String,
        h1Candles: List<Candle> = emptyList(),
        fallbackTitle: String? = null,
        series: CandleSeriesSnapshot? = null,
        isCancelled: (() -> Boolean)? = null
    ): IndicatorRenderModel {
        val seriesSnap = if (candles.isNotEmpty()) {
            series?.takeIf { it.size == candles.size } ?: CandleSeriesSnapshot.fromCandles(candles)
        } else null
        if (PineV6BlockRuntime.requiresBlockRuntime(source)) {
            return PineV6BlockRuntime.evaluate(
                scriptId = scriptId,
                source = source,
                candles = candles,
                h1Candles = h1Candles,
                symbolMeta = symbolMeta,
                timeframe = timeframe,
                overridesJson = overridesJson,
                fallbackTitle = fallbackTitle,
                series = seriesSnap,
                isCancelled = isCancelled
            )
        }
        val prepared = getOrPrepareScript(source)
        val analysis = prepared.parseResult
        val resolvedTitle = analysis.indicatorTitle
            .takeIf { it.isNotBlank() && it != "Custom Pine v6" }
            ?: fallbackTitle?.takeIf { it.isNotBlank() }
            ?: "Custom Pine v6"
        val diagnostics = analysis.diagnostics.toMutableList()
        if (diagnostics.any { it.severity == DiagnosticSeverity.ERROR } || candles.isEmpty()) {
            return IndicatorRenderModel(
                scriptId = scriptId,
                scriptTitle = resolvedTitle,
                diagnostics = diagnostics
            )
        }

        val overrides = parseOverrides(overridesJson)
        val n = candles.size
        val snap = seriesSnap ?: error("Candle series snapshot not initialized")
        val openArr = snap.open
        val highArr = snap.high
        val lowArr = snap.low
        val closeArr = snap.close
        val volArr = snap.volume
        val timeArr = snap.timeMs

        // Series environment: variable name -> DoubleArray(n)
        val seriesEnv = mutableMapOf<String, DoubleArray>()
        val boolSeriesEnv = mutableMapOf<String, BooleanArray>()
        val scalarEnv = mutableMapOf<String, String>()
        val colorEnv = mutableMapOf<String, Color>()
        val logs = mutableListOf<PineLogEntry>()

        seriesEnv["open"] = openArr
        seriesEnv["high"] = highArr
        seriesEnv["low"] = lowArr
        seriesEnv["close"] = closeArr
        seriesEnv["volume"] = volArr
        if (prepared.usesTime) {
            seriesEnv["time"] = DoubleArray(n) { timeArr[it].toDouble() }
        }
        if (prepared.usesHl2) {
            seriesEnv["hl2"] = DoubleArray(n) { (highArr[it] + lowArr[it]) / 2.0 }
        }
        if (prepared.usesHlc3) {
            seriesEnv["hlc3"] = DoubleArray(n) { (highArr[it] + lowArr[it] + closeArr[it]) / 3.0 }
        }
        if (prepared.usesOhlc4) {
            seriesEnv["ohlc4"] = DoubleArray(n) { (openArr[it] + highArr[it] + lowArr[it] + closeArr[it]) / 4.0 }
        }
        if (prepared.usesBarIndex) {
            seriesEnv["bar_index"] = DoubleArray(n) { it.toDouble() }
        }
        if (prepared.usesTfMultiplier) {
            val tfMin = timeframe.minutes.toDouble()
            seriesEnv["timeframe.multiplier"] = DoubleArray(n).also { it.fill(tfMin) }
        }
        scalarEnv["syminfo.ticker"] = symbolMeta.symbol
        scalarEnv["syminfo.mintick"] = symbolMeta.minTick.toString()

        val overlayPlots = mutableListOf<PlotSeries>()
        val subpanePlots = mutableListOf<PlotSeries>()
        val alerts = mutableListOf<PineAlertTrigger>()

        for (preparedLine in prepared.bodyLines) {
            val lineNum = preparedLine.lineNum
            val line = preparedLine.text

            try {
                when {
                    line.startsWith("plot(") -> {
                        val args = extractParenArgs(line)
                        if (args.isNotEmpty()) {
                            val series = evalSeriesExpr(args[0], n, seriesEnv, boolSeriesEnv, scalarEnv, candles, timeArr)
                            var title = "Plot ${overlayPlots.size + subpanePlots.size + 1}"
                            var color = Color(0xFFCCFF00)
                            var width = 2
                            var forceOverlay = analysis.overlay
                            var style = PinePlotStyle.LINE
                            args.drop(1).forEach { arg ->
                                val k = arg.substringBefore("=").trim()
                                val v = arg.substringAfter("=", "").trim()
                                when (k) {
                                    "title" -> title = unquote(v)
                                    "color" -> color = resolvePineColor(v, color, colorEnv, boolSeriesEnv, scalarEnv)
                                    "linewidth" -> width = evalScalarInt(v, scalarEnv, 2).coerceIn(1, 5)
                                    "force_overlay" -> forceOverlay = v.equals("true", ignoreCase = true)
                                    "style" -> style = when {
                                        v.contains("circles", true) -> PinePlotStyle.CIRCLES
                                        v.contains("histogram", true) -> PinePlotStyle.HISTOGRAM
                                        else -> PinePlotStyle.LINE
                                    }
                                }
                            }
                            val p = PlotSeries(
                                id = "plot_$lineNum",
                                title = title,
                                values = series,
                                defaultColor = color,
                                lineWidth = width,
                                forceOverlay = forceOverlay,
                                style = style
                            )
                            if (forceOverlay) overlayPlots.add(p) else subpanePlots.add(p)
                        }
                    }

                    line.startsWith("hline(") -> {
                        val args = extractParenArgs(line)
                        if (args.isNotEmpty()) {
                            val price = evalScalarDouble(args[0], scalarEnv, Double.NaN)
                            if (!price.isNaN()) {
                                var title = "HLine ${overlayPlots.size + subpanePlots.size + 1}"
                                var color = Color(0xFF6B7488)
                                var width = 1
                                args.drop(1).forEach { arg ->
                                    val k = arg.substringBefore("=").trim()
                                    val v = arg.substringAfter("=", "").trim()
                                    when (k) {
                                        "title" -> title = unquote(v)
                                        "color" -> color = resolvePineColor(v, color, colorEnv, boolSeriesEnv, scalarEnv)
                                        "linewidth" -> width = evalScalarInt(v, scalarEnv, 1).coerceIn(1, 5)
                                    }
                                }
                                val p = PlotSeries(
                                    id = "hline_$lineNum",
                                    title = title,
                                    values = DoubleArray(n) { price },
                                    defaultColor = color,
                                    lineWidth = width,
                                    forceOverlay = analysis.overlay,
                                    style = PinePlotStyle.CIRCLES
                                )
                                if (analysis.overlay) overlayPlots.add(p) else subpanePlots.add(p)
                            }
                        }
                    }

                    line.startsWith("alertcondition(") -> {
                        val args = extractParenArgs(line)
                        if (args.isNotEmpty()) {
                            val cond = evalBoolExpr(args[0], n, seriesEnv, boolSeriesEnv, scalarEnv, candles)
                            val title = if (args.size > 1) unquote(args[1]) else "Alert"
                            val msg = if (args.size > 2) unquote(args[2]) else title
                            if (n > 0 && cond[n - 1]) {
                                alerts.add(PineAlertTrigger(title, msg, n - 1, candles.last().openTimeMs))
                            }
                        }
                    }

                    line.startsWith("log.") -> {
                        val level = line.substringAfter("log.").substringBefore("(").uppercase()
                        val args = extractParenArgs(line)
                        if (args.isNotEmpty()) {
                            logs.add(PineLogEntry(level, unquote(args[0]), n - 1))
                        }
                    }

                    (line.contains("=") || line.contains(":=")) && !line.startsWith("if ") -> {
                        val opPos = line.indexOf(":=").takeIf { it >= 0 } ?: line.indexOf('=')
                        val opLen = if (line.indexOf(":=") >= 0) 2 else 1
                        val lhsRaw = line.substring(0, opPos).trim()
                        val rhs = line.substring(opPos + opLen).trim()

                        if (lhsRaw.startsWith("[") && lhsRaw.endsWith("]")) {
                            val vars = splitTopLevel(lhsRaw.removePrefix("[").removeSuffix("]"))
                                .map { it.trim().split(" ").last() }
                            val tupleSeries = evalTupleExpr(rhs, n, seriesEnv, boolSeriesEnv, scalarEnv, candles, timeArr)
                            vars.forEachIndexed { vIdx, name ->
                                if (name.isNotBlank() && name != "_") {
                                    val arr = tupleSeries.getOrNull(vIdx) ?: DoubleArray(n) { Double.NaN }
                                    seriesEnv[name] = arr
                                    arr.lastOrNull()?.takeIf { !it.isNaN() }?.let { lastVal ->
                                        scalarEnv[name] = lastVal.toString()
                                    }
                                }
                            }
                        } else {
                            val varName = lhsRaw
                                .removePrefix("var ")
                                .removePrefix("float ")
                                .removePrefix("int ")
                                .removePrefix("bool ")
                                .removePrefix("color ")
                                .removePrefix("string ")
                                .trim()
                                .split(" ")
                                .last()

                            val inputDef = parseInputDef(varName, rhs)
                            if (inputDef != null) {
                                val resolved = overrides[varName] ?: inputDef.defaultValue
                                scalarEnv[varName] = resolved
                                resolved.toDoubleOrNull()?.let { d ->
                                    seriesEnv[varName] = DoubleArray(n) { d }
                                }
                                if (resolved.equals("true", true) || resolved.equals("false", true)) {
                                    val b = resolved.equals("true", true)
                                    boolSeriesEnv[varName] = BooleanArray(n) { b }
                                }
                            } else if (rhs.startsWith("input.color(")) {
                                val args = extractParenArgs(rhs)
                                val rawCol = overrides[varName] ?: args.firstOrNull().orEmpty()
                                colorEnv[varName] = resolvePineColor(rawCol, Color(0xFFCCFF00), colorEnv, boolSeriesEnv, scalarEnv)
                            } else if (rhs.startsWith("color.") || rhs.startsWith("#")) {
                                colorEnv[varName] = resolvePineColor(rhs, Color(0xFFCCFF00), colorEnv, boolSeriesEnv, scalarEnv)
                            } else if (isBooleanExpr(rhs)) {
                                boolSeriesEnv[varName] = evalBoolExpr(rhs, n, seriesEnv, boolSeriesEnv, scalarEnv, candles)
                            } else {
                                val evaluated = evalSeriesExpr(rhs, n, seriesEnv, boolSeriesEnv, scalarEnv, candles, timeArr)
                                seriesEnv[varName] = evaluated
                                evaluated.lastOrNull()?.takeIf { !it.isNaN() }?.let { lastVal ->
                                    scalarEnv[varName] = lastVal.toString()
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                diagnostics.add(
                    PineDiagnostic(lineNum, e.message ?: "Evaluation error", DiagnosticSeverity.ERROR)
                )
            }
        }

        return IndicatorRenderModel(
            scriptId = scriptId,
            scriptTitle = resolvedTitle,
            overlayPlots = overlayPlots,
            subpanePlots = subpanePlots,
            alertTriggers = alerts,
            diagnostics = diagnostics,
            logs = logs,
            hasSubpane = subpanePlots.isNotEmpty()
        )
    }

    private fun parseInputDef(name: String, rhs: String): PineInputDef? {
        if (!rhs.startsWith("input.")) return null
        val fn = rhs.substringAfter("input.").substringBefore("(")
        val args = extractParenArgs(rhs)
        val defVal = if (args.isNotEmpty()) unquote(args[0]) else ""
        var title = name
        var group = "Inputs"
        var minVal = -Double.MAX_VALUE
        var maxVal = Double.MAX_VALUE
        var stepVal = 1.0
        var options = emptyList<String>()

        args.forEachIndexed { idx, arg ->
            if (idx == 1 && !arg.contains("=")) {
                title = unquote(arg)
            } else if (arg.contains("=")) {
                val k = arg.substringBefore("=").trim()
                val v = arg.substringAfter("=").trim()
                when (k) {
                    "title" -> title = unquote(v)
                    "group" -> group = unquote(v)
                    "minval" -> minVal = v.toDoubleOrNull() ?: minVal
                    "maxval" -> maxVal = v.toDoubleOrNull() ?: maxVal
                    "step" -> stepVal = v.toDoubleOrNull() ?: stepVal
                    "options" -> {
                        val inside = v.removePrefix("[").removeSuffix("]")
                        options = splitTopLevel(inside).map { unquote(it) }.filter { it.isNotEmpty() }
                    }
                }
            }
        }

        val type = when (fn) {
            "int" -> PineInputType.IntInput(
                min = if (minVal == -Double.MAX_VALUE) Int.MIN_VALUE else minVal.toInt(),
                max = if (maxVal == Double.MAX_VALUE) Int.MAX_VALUE else maxVal.toInt(),
                step = stepVal.toInt().coerceAtLeast(1)
            )
            "float" -> PineInputType.FloatInput(minVal, maxVal, stepVal)
            "bool" -> PineInputType.BoolInput
            "string" -> if (options.isNotEmpty()) PineInputType.StringOptionsInput(options) else PineInputType.StringTextInput
            else -> return null
        }
        return PineInputDef(name, title, group, type, defVal)
    }

    private fun isBooleanExpr(rhs: String): Boolean {
        if (findTopLevelOp(rhs, "?") > 0) return false
        return rhs.startsWith("ta.crossover(") || rhs.startsWith("ta.crossunder(") ||
            rhs.startsWith("not ") || findTopLevelWord(rhs, "and") > 0 || findTopLevelWord(rhs, "or") > 0 ||
            rhs.contains(">") || rhs.contains("<") || rhs.contains("==") || rhs.contains("!=")
    }

    private fun evalBoolExpr(
        expr: String,
        n: Int,
        seriesEnv: Map<String, DoubleArray>,
        boolEnv: Map<String, BooleanArray>,
        scalarEnv: Map<String, String>,
        candles: List<Candle>
    ): BooleanArray {
        val t = unwrapParens(expr.trim())
        boolEnv[t]?.let { return it }
        if (t == "true") return BooleanArray(n) { true }
        if (t == "false") return BooleanArray(n) { false }

        val orIdx = findTopLevelWord(t, "or")
        if (orIdx > 0) {
            val l = evalBoolExpr(t.substring(0, orIdx), n, seriesEnv, boolEnv, scalarEnv, candles)
            val r = evalBoolExpr(t.substring(orIdx + 2), n, seriesEnv, boolEnv, scalarEnv, candles)
            return BooleanArray(n) { i -> l[i] || r[i] }
        }
        val andIdx = findTopLevelWord(t, "and")
        if (andIdx > 0) {
            val l = evalBoolExpr(t.substring(0, andIdx), n, seriesEnv, boolEnv, scalarEnv, candles)
            val r = evalBoolExpr(t.substring(andIdx + 3), n, seriesEnv, boolEnv, scalarEnv, candles)
            return BooleanArray(n) { i -> l[i] && r[i] }
        }
        if (t.startsWith("not ") || t.startsWith("not(")) {
            val inner = evalBoolExpr(t.removePrefix("not").trim(), n, seriesEnv, boolEnv, scalarEnv, candles)
            return BooleanArray(n) { i -> !inner[i] }
        }

        if (t.startsWith("ta.crossover(")) {
            val args = extractParenArgs(t)
            if (args.size >= 2) {
                val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                val b = evalSeriesExpr(args[1], n, seriesEnv, boolEnv, scalarEnv, candles)
                return BooleanArray(n) { i -> PineTechnicalLib.crossover(a, b, i) }
            }
        }
        if (t.startsWith("ta.crossunder(")) {
            val args = extractParenArgs(t)
            if (args.size >= 2) {
                val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                val b = evalSeriesExpr(args[1], n, seriesEnv, boolEnv, scalarEnv, candles)
                return BooleanArray(n) { i -> PineTechnicalLib.crossunder(a, b, i) }
            }
        }
        if (t.startsWith("na(")) {
            val args = extractParenArgs(t)
            if (args.isNotEmpty()) {
                val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                return BooleanArray(n) { i -> a[i].isNaN() }
            }
        }
        for (op in listOf(">=", "<=", "==", "!=", ">", "<")) {
            val idx = findTopLevelOp(t, op)
            if (idx > 0) {
                val l = evalSeriesExpr(t.substring(0, idx), n, seriesEnv, boolEnv, scalarEnv, candles)
                val r = evalSeriesExpr(t.substring(idx + op.length), n, seriesEnv, boolEnv, scalarEnv, candles)
                return BooleanArray(n) { i ->
                    when (op) {
                        ">" -> l[i] > r[i]
                        "<" -> l[i] < r[i]
                        ">=" -> l[i] >= r[i]
                        "<=" -> l[i] <= r[i]
                        "==" -> l[i] == r[i]
                        else -> l[i] != r[i]
                    }
                }
            }
        }
        return BooleanArray(n) { false }
    }

    private fun evalSeriesExpr(
        expr: String,
        n: Int,
        seriesEnv: Map<String, DoubleArray>,
        boolEnv: Map<String, BooleanArray>,
        scalarEnv: Map<String, String>,
        candles: List<Candle>,
        timeMs: LongArray? = null
    ): DoubleArray {
        val t = unwrapParens(expr.trim())
        if (t == "na") return DoubleArray(n).also { it.fill(Double.NaN) }
        t.toDoubleOrNull()?.let { d -> return DoubleArray(n).also { it.fill(d) } }
        seriesEnv[t]?.let { return it }
        scalarEnv[t]?.toDoubleOrNull()?.let { d -> return DoubleArray(n).also { it.fill(d) } }

        // Ternary operator: cond ? a : b
        val qIdx = findTopLevelOp(t, "?")
        if (qIdx > 0) {
            val rest = t.substring(qIdx + 1)
            val colonRel = findTopLevelOp(rest, ":")
            if (colonRel > 0) {
                val cond = evalBoolExpr(t.substring(0, qIdx), n, seriesEnv, boolEnv, scalarEnv, candles)
                val trueSeries = evalSeriesExpr(rest.substring(0, colonRel), n, seriesEnv, boolEnv, scalarEnv, candles)
                val falseSeries = evalSeriesExpr(rest.substring(colonRel + 1), n, seriesEnv, boolEnv, scalarEnv, candles)
                return DoubleArray(n) { i -> if (cond[i]) trueSeries[i] else falseSeries[i] }
            }
        }

        // Unary minus
        if (t.startsWith("-") && findTopLevelOpReverse(t.substring(1), "+") < 0 && findTopLevelOpReverse(t.substring(1), "-") < 0) {
            val inner = evalSeriesExpr(t.substring(1), n, seriesEnv, boolEnv, scalarEnv, candles)
            return DoubleArray(n) { i -> -inner[i] }
        }

        // Handle arithmetic +, -, *, / at top level
        for (op in listOf("+", "-")) {
            val idx = findTopLevelOpReverse(t, op)
            if (idx > 0) {
                val prevCh = t.substring(0, idx).trimEnd().lastOrNull()
                if (prevCh != null && prevCh !in listOf('+', '-', '*', '/', '(', ',', '?', ':')) {
                    val l = evalSeriesExpr(t.substring(0, idx), n, seriesEnv, boolEnv, scalarEnv, candles)
                    val r = evalSeriesExpr(t.substring(idx + 1), n, seriesEnv, boolEnv, scalarEnv, candles)
                    return DoubleArray(n) { i -> if (op == "+") l[i] + r[i] else l[i] - r[i] }
                }
            }
        }
        for (op in listOf("*", "/")) {
            val idx = findTopLevelOpReverse(t, op)
            if (idx > 0) {
                val l = evalSeriesExpr(t.substring(0, idx), n, seriesEnv, boolEnv, scalarEnv, candles)
                val r = evalSeriesExpr(t.substring(idx + 1), n, seriesEnv, boolEnv, scalarEnv, candles)
                return DoubleArray(n) { i ->
                    if (op == "*") l[i] * r[i] else if (r[i] == 0.0) Double.NaN else l[i] / r[i]
                }
            }
        }

        // Handle function calls
        if (t.contains("(") && t.endsWith(")")) {
            val fn = t.substringBefore("(").trim()
            val args = extractParenArgs(t)
            return when (fn) {
                "ta.ema" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.ema(src, len)
                }
                "ta.sma" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.sma(src, len)
                }
                "ta.rma" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.rma(src, len)
                }
                "ta.wma" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.wma(src, len)
                }
                "ta.stdev" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "20" }, scalarEnv, 20)
                    PineTechnicalLib.stdev(src, len)
                }
                "ta.vwap" -> {
                    val src = if (args.isNotEmpty()) evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles, timeMs) else (seriesEnv["hlc3"] ?: DoubleArray(n))
                    val vol = seriesEnv["volume"] ?: DoubleArray(n)
                    val times = timeMs ?: LongArray(n) { candles[it].openTimeMs }
                    PineTechnicalLib.vwap(src, vol, times)
                }
                "ta.change" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "1" }, scalarEnv, 1)
                    PineTechnicalLib.change(src, len)
                }
                "ta.mom" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "10" }, scalarEnv, 10)
                    PineTechnicalLib.mom(src, len)
                }
                "ta.hma" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "21" }, scalarEnv, 21)
                    PineTechnicalLib.hma(src, len)
                }
                "ta.sar", "ta.psar" -> {
                    val start = evalScalarDouble(args.getOrElse(0) { "0.02" }, scalarEnv, 0.02)
                    val inc = evalScalarDouble(args.getOrElse(1) { "0.02" }, scalarEnv, 0.02)
                    val maxStep = evalScalarDouble(args.getOrElse(2) { "0.2" }, scalarEnv, 0.2)
                    PineTechnicalLib.psar(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        start, inc, maxStep
                    )
                }
                "ta.cci" -> {
                    val len = if (args.size >= 2) evalScalarInt(args[1], scalarEnv, 20) else evalScalarInt(args.getOrElse(0) { "20" }, scalarEnv, 20)
                    PineTechnicalLib.cci(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        len
                    )
                }
                "ta.obv" -> {
                    PineTechnicalLib.obv(
                        seriesEnv["close"] ?: DoubleArray(n),
                        seriesEnv["volume"] ?: DoubleArray(n)
                    )
                }
                "ta.mfi" -> {
                    val len = if (args.size >= 2) evalScalarInt(args[1], scalarEnv, 14) else evalScalarInt(args.getOrElse(0) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.mfi(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        seriesEnv["volume"] ?: DoubleArray(n),
                        len
                    )
                }
                "ta.willr", "ta.wpr" -> {
                    val len = evalScalarInt(args.getOrElse(0) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.willr(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        len
                    )
                }
                "ta.roc" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "12" }, scalarEnv, 12)
                    PineTechnicalLib.roc(src, len)
                }
                "ta.cmf" -> {
                    val len = evalScalarInt(args.getOrElse(0) { "20" }, scalarEnv, 20)
                    PineTechnicalLib.cmf(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        seriesEnv["volume"] ?: DoubleArray(n),
                        len
                    )
                }
                "ta.adl" -> {
                    PineTechnicalLib.adl(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        seriesEnv["volume"] ?: DoubleArray(n)
                    )
                }
                "ta.ao" -> {
                    val fast = evalScalarInt(args.getOrElse(0) { "5" }, scalarEnv, 5)
                    val slow = evalScalarInt(args.getOrElse(1) { "34" }, scalarEnv, 34)
                    PineTechnicalLib.awesomeOscillator(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        fast,
                        slow
                    )
                }
                "ta.rsi" -> {
                    val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                    val len = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.rsi(src, len)
                }
                "ta.atr" -> {
                    val len = evalScalarInt(args.getOrElse(0) { "14" }, scalarEnv, 14)
                    PineTechnicalLib.atr(
                        seriesEnv["high"] ?: DoubleArray(n),
                        seriesEnv["low"] ?: DoubleArray(n),
                        seriesEnv["close"] ?: DoubleArray(n),
                        len
                    )
                }
                "ta.highest" -> {
                    val src = if (args.size >= 2) evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles) else (seriesEnv["high"] ?: DoubleArray(n))
                    val len = evalScalarInt(args.lastOrNull() ?: "14", scalarEnv, 14)
                    PineTechnicalLib.highest(src, len)
                }
                "ta.lowest" -> {
                    val src = if (args.size >= 2) evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles) else (seriesEnv["low"] ?: DoubleArray(n))
                    val len = evalScalarInt(args.lastOrNull() ?: "14", scalarEnv, 14)
                    PineTechnicalLib.lowest(src, len)
                }
                "math.abs" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { abs(a[it]) } }
                "math.floor" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { floor(a[it]) } }
                "math.ceil" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { ceil(a[it]) } }
                "math.round" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { if (a[it].isNaN()) Double.NaN else a[it].roundToInt().toDouble() } }
                "math.sqrt" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { sqrt(a[it]) } }
                "math.pow" -> {
                    val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                    val b = evalSeriesExpr(args[1], n, seriesEnv, boolEnv, scalarEnv, candles)
                    DoubleArray(n) { a[it].pow(b[it]) }
                }
                "math.max" -> {
                    val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                    val b = evalSeriesExpr(args[1], n, seriesEnv, boolEnv, scalarEnv, candles)
                    DoubleArray(n) { max(a[it], b[it]) }
                }
                "math.min" -> {
                    val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                    val b = evalSeriesExpr(args[1], n, seriesEnv, boolEnv, scalarEnv, candles)
                    DoubleArray(n) { min(a[it], b[it]) }
                }
                "int" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles).let { a -> DoubleArray(n) { if (a[it].isNaN()) Double.NaN else a[it].toInt().toDouble() } }
                "float" -> evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                "nz" -> {
                    val a = evalSeriesExpr(args[0], n, seriesEnv, boolEnv, scalarEnv, candles)
                    val rep = if (args.size > 1) evalScalarDouble(args[1], scalarEnv, 0.0) else 0.0
                    DoubleArray(n) { if (a[it].isNaN()) rep else a[it] }
                }
                else -> DoubleArray(n) { Double.NaN }
            }
        }

        // Handle series offset access like close[1]
        if (t.endsWith("]") && t.contains("[")) {
            val baseName = t.substringBefore("[").trim()
            val offsetStr = t.substringAfter("[").substringBeforeLast("]").trim()
            val base = evalSeriesExpr(baseName, n, seriesEnv, boolEnv, scalarEnv, candles)
            val offset = evalScalarInt(offsetStr, scalarEnv, 0).coerceAtLeast(0)
            return DoubleArray(n) { i -> if (i - offset >= 0) base[i - offset] else Double.NaN }
        }

        return DoubleArray(n) { Double.NaN }
    }

    private fun evalTupleExpr(
        expr: String,
        n: Int,
        seriesEnv: Map<String, DoubleArray>,
        boolEnv: Map<String, BooleanArray>,
        scalarEnv: Map<String, String>,
        candles: List<Candle>,
        timeMs: LongArray? = null
    ): List<DoubleArray> {
        val t = expr.trim()
        if (!t.contains("(") || !t.endsWith(")")) return emptyList()
        val fn = t.substringBefore("(").trim()
        val args = extractParenArgs(t)
        val high = seriesEnv["high"] ?: DoubleArray(n)
        val low = seriesEnv["low"] ?: DoubleArray(n)
        val close = seriesEnv["close"] ?: DoubleArray(n)
        return when (fn) {
            "ta.macd" -> {
                val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                val fast = evalScalarInt(args.getOrElse(1) { "12" }, scalarEnv, 12)
                val slow = evalScalarInt(args.getOrElse(2) { "26" }, scalarEnv, 26)
                val sig = evalScalarInt(args.getOrElse(3) { "9" }, scalarEnv, 9)
                val (m, s, h) = PineTechnicalLib.macd(src, fast, slow, sig)
                listOf(m, s, h)
            }
            "ta.bb" -> {
                val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                val len = evalScalarInt(args.getOrElse(1) { "20" }, scalarEnv, 20)
                val mult = evalScalarDouble(args.getOrElse(2) { "2.0" }, scalarEnv, 2.0)
                val (b, u, l) = PineTechnicalLib.bollingerBands(src, len, mult)
                listOf(b, u, l)
            }
            "ta.kc" -> {
                val len = evalScalarInt(args.getOrElse(1) { "20" }, scalarEnv, 20)
                val mult = evalScalarDouble(args.getOrElse(2) { "1.5" }, scalarEnv, 1.5)
                val (b, u, l) = PineTechnicalLib.keltnerChannels(high, low, close, len, mult)
                listOf(b, u, l)
            }
            "ta.donchian" -> {
                val len = evalScalarInt(args.getOrElse(0) { "20" }, scalarEnv, 20)
                val (m, u, l) = PineTechnicalLib.donchianChannels(high, low, len)
                listOf(m, u, l)
            }
            "ta.supertrend" -> {
                val factor = evalScalarDouble(args.getOrElse(0) { "3.0" }, scalarEnv, 3.0)
                val atrLen = evalScalarInt(args.getOrElse(1) { "10" }, scalarEnv, 10)
                val (st, dir) = PineTechnicalLib.supertrend(high, low, close, factor, atrLen)
                listOf(st, dir)
            }
            "ta.stoch" -> {
                val src = evalSeriesExpr(args.getOrElse(0) { "close" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                val hi = evalSeriesExpr(args.getOrElse(1) { "high" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                val lo = evalSeriesExpr(args.getOrElse(2) { "low" }, n, seriesEnv, boolEnv, scalarEnv, candles)
                val kLen = evalScalarInt(args.getOrElse(3) { "14" }, scalarEnv, 14)
                val kSmooth = evalScalarInt(args.getOrElse(4) { "3" }, scalarEnv, 3)
                val dSmooth = evalScalarInt(args.getOrElse(5) { "3" }, scalarEnv, 3)
                val (k, d) = PineTechnicalLib.stoch(src, hi, lo, kLen, kSmooth, dSmooth)
                listOf(k, d)
            }
            "ta.dmi" -> {
                val diLen = evalScalarInt(args.getOrElse(0) { "14" }, scalarEnv, 14)
                val adxLen = evalScalarInt(args.getOrElse(1) { "14" }, scalarEnv, 14)
                val (dp, dm, adx) = PineTechnicalLib.dmi(high, low, close, diLen, adxLen)
                listOf(dp, dm, adx)
            }
            "ta.ichimoku" -> {
                val tLen = evalScalarInt(args.getOrElse(0) { "9" }, scalarEnv, 9)
                val kLen = evalScalarInt(args.getOrElse(1) { "26" }, scalarEnv, 26)
                val bLen = evalScalarInt(args.getOrElse(2) { "52" }, scalarEnv, 52)
                val disp = evalScalarInt(args.getOrElse(3) { "26" }, scalarEnv, 26)
                PineTechnicalLib.ichimoku(high, low, close, tLen, kLen, bLen, disp)
            }
            "ta.pivots" -> {
                val times = timeMs ?: LongArray(n) { candles[it].openTimeMs }
                PineTechnicalLib.dailyPivotPoints(high, low, close, times)
            }
            "ta.camarilla" -> {
                val times = timeMs ?: LongArray(n) { candles[it].openTimeMs }
                PineTechnicalLib.camarillaPivotPoints(high, low, close, times)
            }
            "ta.squeeze" -> {
                val bbLen = evalScalarInt(args.getOrElse(0) { "20" }, scalarEnv, 20)
                val bbMult = evalScalarDouble(args.getOrElse(1) { "2.0" }, scalarEnv, 2.0)
                val kcLen = evalScalarInt(args.getOrElse(2) { "20" }, scalarEnv, 20)
                val kcMult = evalScalarDouble(args.getOrElse(3) { "1.5" }, scalarEnv, 1.5)
                val (mom, sqz) = PineTechnicalLib.bollingerSqueeze(high, low, close, bbLen, bbMult, kcLen, kcMult)
                val sqzNum = DoubleArray(n) { i -> if (sqz[i]) 1.0 else 0.0 }
                listOf(mom, sqzNum)
            }
            else -> emptyList()
        }
    }

    private fun findTopLevelWord(s: String, word: String): Int {
        var depth = 0
        var inStr = false
        for (i in 0..(s.length - word.length)) {
            val c = s[i]
            if (c == '"' || c == '\'') inStr = !inStr
            if (!inStr) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(word, i)) {
                    val beforeOk = i == 0 || !s[i - 1].isLetterOrDigit()
                    val afterIdx = i + word.length
                    val afterOk = afterIdx >= s.length || !s[afterIdx].isLetterOrDigit()
                    if (beforeOk && afterOk) return i
                }
            }
        }
        return -1
    }

    private fun evalScalarInt(token: String, scalarEnv: Map<String, String>, defaultVal: Int): Int {
        val clean = token.trim()
        clean.toIntOrNull()?.let { return it }
        scalarEnv[clean]?.toDoubleOrNull()?.let { return it.roundToInt() }
        return defaultVal
    }

    private fun evalScalarDouble(token: String, scalarEnv: Map<String, String>, defaultVal: Double): Double {
        val clean = token.trim()
        clean.toDoubleOrNull()?.let { return it }
        scalarEnv[clean]?.toDoubleOrNull()?.let { return it }
        return defaultVal
    }

    private fun resolvePineColor(
        raw: String,
        fallback: Color,
        colorEnv: Map<String, Color>,
        boolEnv: Map<String, BooleanArray>,
        scalarEnv: Map<String, String>
    ): Color {
        val s = raw.trim()
        colorEnv[s]?.let { return it }
        val qIdx = findTopLevelOp(s, "?")
        if (qIdx > 0) {
            val rest = s.substring(qIdx + 1)
            val colonRel = findTopLevelOp(rest, ":")
            if (colonRel > 0) {
                val condStr = s.substring(0, qIdx).trim()
                val cond = boolEnv[condStr]?.lastOrNull() ?: condStr.equals("true", true)
                val branch = if (cond) rest.substring(0, colonRel) else rest.substring(colonRel + 1)
                return resolvePineColor(branch, fallback, colorEnv, boolEnv, scalarEnv)
            }
        }
        if (s.startsWith("color.new(") && s.endsWith(")")) {
            val args = extractParenArgs(s)
            if (args.isNotEmpty()) {
                val base = resolvePineColor(args[0], fallback, colorEnv, boolEnv, scalarEnv)
                val transp = args.getOrNull(1)?.let { evalScalarInt(it, scalarEnv, 0) }?.coerceIn(0, 100) ?: 0
                return base.copy(alpha = (100 - transp) / 100f)
            }
        }
        if (s.startsWith("color.rgb(") && s.endsWith(")")) {
            val args = extractParenArgs(s)
            if (args.size >= 3) {
                val r = evalScalarInt(args[0], scalarEnv, 200).coerceIn(0, 255)
                val g = evalScalarInt(args[1], scalarEnv, 200).coerceIn(0, 255)
                val b = evalScalarInt(args[2], scalarEnv, 200).coerceIn(0, 255)
                val transp = args.getOrNull(3)?.let { evalScalarInt(it, scalarEnv, 0) }?.coerceIn(0, 100) ?: 0
                return Color(r / 255f, g / 255f, b / 255f, (100 - transp) / 100f)
            }
        }
        return parsePineColor(s, fallback)
    }

    private fun parsePineColor(raw: String, fallback: Color): Color {
        val s = raw.trim()
        if (s.startsWith("#")) {
            val hex = s.removePrefix("#")
            return runCatching {
                when (hex.length) {
                    6 -> Color(android.graphics.Color.parseColor("#FF$hex"))
                    8 -> Color(android.graphics.Color.parseColor("#$hex"))
                    else -> fallback
                }
            }.getOrDefault(fallback)
        }
        return when (s) {
            "color.lime" -> Color(0xFFCCFF00)
            "color.green" -> Color(0xFF00E676)
            "color.red" -> Color(0xFFFF3B69)
            "color.blue" -> Color(0xFF2962FF)
            "color.orange" -> Color(0xFFFF9800)
            "color.yellow" -> Color(0xFFFACC15)
            "color.white" -> Color.White
            "color.black" -> Color.Black
            "color.gray" -> Color(0xFF6B7488)
            else -> fallback
        }
    }

    private fun stripComments(line: String): String {
        var inStr = false
        var quoteChar = '"'
        for (i in 0 until line.length - 1) {
            val c = line[i]
            if (inStr) {
                if (c == quoteChar) inStr = false
            } else {
                if (c == '"' || c == '\'') {
                    inStr = true
                    quoteChar = c
                } else if (c == '/' && line[i + 1] == '/') {
                    return line.substring(0, i)
                }
            }
        }
        return line
    }

    private fun extractParenArgs(call: String): List<String> {
        val start = call.indexOf('(')
        val end = call.lastIndexOf(')')
        if (start < 0 || end <= start) return emptyList()
        return splitTopLevel(call.substring(start + 1, end))
    }

    private fun splitTopLevel(s: String): List<String> {
        val out = mutableListOf<String>()
        var depth = 0
        var bracket = 0
        var inStr = false
        var strChar = '"'
        var start = 0
        for (i in s.indices) {
            val c = s[i]
            if (inStr) {
                if (c == strChar) inStr = false
            } else {
                when (c) {
                    '"', '\'' -> {
                        inStr = true
                        strChar = c
                    }
                    '(' -> depth++
                    ')' -> depth--
                    '[' -> bracket++
                    ']' -> bracket--
                    ',' -> if (depth == 0 && bracket == 0) {
                        out.add(s.substring(start, i).trim())
                        start = i + 1
                    }
                }
            }
        }
        val tail = s.substring(start).trim()
        if (tail.isNotEmpty()) out.add(tail)
        return out
    }

    private fun findTopLevelOp(s: String, op: String): Int {
        var depth = 0
        var inStr = false
        for (i in 0..(s.length - op.length)) {
            val c = s[i]
            if (c == '"') inStr = !inStr
            if (!inStr) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(op, i)) return i
            }
        }
        return -1
    }

    private fun findTopLevelOpReverse(s: String, op: String): Int {
        var depth = 0
        var inStr = false
        for (i in (s.length - op.length) downTo 0) {
            val c = s[i]
            if (c == '"') inStr = !inStr
            if (!inStr) {
                if (c == ')' || c == ']') depth++
                else if (c == '(' || c == '[') depth--
                else if (depth == 0 && s.startsWith(op, i)) return i
            }
        }
        return -1
    }

    private fun unwrapParens(s: String): String {
        if (s.startsWith("(") && s.endsWith(")")) {
            var depth = 0
            for (i in s.indices) {
                if (s[i] == '(') depth++
                else if (s[i] == ')') depth--
                if (depth == 0 && i < s.lastIndex) return s
            }
            return s.substring(1, s.length - 1).trim()
        }
        return s
    }

    private fun unquote(s: String): String =
        s.trim().removePrefix("\"").removeSuffix("\"").removePrefix("'").removeSuffix("'")

    private fun parseOverrides(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        synchronized(overridesCacheLock) {
            overridesCache[json]?.let { return it }
        }
        val parsed = runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        }.getOrElse {
            val out = LinkedHashMap<String, String>()
            val pairRegex = Regex("\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"])*)\"|([^,}\\s]+))")
            pairRegex.findAll(json).forEach { m ->
                val key = m.groupValues[1]
                val value = if (m.groupValues[2].isNotEmpty() || m.value.substringAfter(':').trimStart().startsWith("\"")) {
                    m.groupValues[2].replace("\\\"", "\"")
                } else {
                    m.groupValues[3]
                }
                out[key] = value
            }
            out
        }
        synchronized(overridesCacheLock) {
            overridesCache[json] = parsed
        }
        return parsed
    }

    companion object {
        private val staticOverridesLock = Any()
        private val staticOverridesCache = object : LinkedHashMap<String, Map<String, String>>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean = size > 16
        }

        fun extractParenArgsStatic(call: String): List<String> {
            val start = call.indexOf('(')
            val end = call.lastIndexOf(')')
            if (start < 0 || end <= start) return emptyList()
            return splitTopLevelStatic(call.substring(start + 1, end))
        }

        fun splitTopLevelStatic(s: String): List<String> {
            val out = mutableListOf<String>()
            var depth = 0
            var bracket = 0
            var inStr = false
            var strChar = '"'
            var start = 0
            for (i in s.indices) {
                val c = s[i]
                if (inStr) {
                    if (c == strChar && (i == 0 || s[i - 1] != '\\')) inStr = false
                } else {
                    when (c) {
                        '"', '\'' -> {
                            inStr = true
                            strChar = c
                        }
                        '(' -> depth++
                        ')' -> depth--
                        '[' -> bracket++
                        ']' -> bracket--
                        ',' -> if (depth == 0 && bracket == 0) {
                            out.add(s.substring(start, i).trim())
                            start = i + 1
                        }
                    }
                }
            }
            val tail = s.substring(start).trim()
            if (tail.isNotEmpty()) out.add(tail)
            return out
        }

        fun unquoteStatic(s: String): String =
            s.trim().removePrefix("\"").removeSuffix("\"").removePrefix("'").removeSuffix("'")

        fun unwrapParensStatic(s: String): String {
            if (s.startsWith("(") && s.endsWith(")")) {
                var depth = 0
                var inStr = false
                var strChar = '"'
                for (i in s.indices) {
                    val c = s[i]
                    if (inStr) {
                        if (c == strChar && (i == 0 || s[i - 1] != '\\')) inStr = false
                    } else {
                        when (c) {
                            '"', '\'' -> { inStr = true; strChar = c }
                            '(' -> depth++
                            ')' -> depth--
                        }
                    }
                    if (depth == 0 && i < s.lastIndex) return s
                }
                return s.substring(1, s.length - 1).trim()
            }
            return s
        }

        fun findTopLevelOpStatic(s: String, op: String): Int {
            var depth = 0
            var bracket = 0
            var inStr = false
            var strChar = '"'
            for (i in 0..(s.length - op.length)) {
                val c = s[i]
                if (inStr) {
                    if (c == strChar && (i == 0 || s[i - 1] != '\\')) inStr = false
                } else {
                    when (c) {
                        '"', '\'' -> { inStr = true; strChar = c }
                        '(', '[' -> if (c == '(') depth++ else bracket++
                        ')', ']' -> if (c == ')') depth-- else bracket--
                        else -> if (depth == 0 && bracket == 0 && s.startsWith(op, i)) return i
                    }
                }
            }
            return -1
        }

        fun findTopLevelOpReverseStatic(s: String, op: String): Int {
            var depth = 0
            var bracket = 0
            var inStr = false
            var strChar = '"'
            for (i in (s.length - op.length) downTo 0) {
                val c = s[i]
                if (inStr) {
                    if (c == strChar && (i == 0 || s[i - 1] != '\\')) inStr = false
                } else {
                    when (c) {
                        '"', '\'' -> { inStr = true; strChar = c }
                        ')' -> depth++
                        '(' -> depth--
                        ']' -> bracket++
                        '[' -> bracket--
                        else -> if (depth == 0 && bracket == 0 && s.startsWith(op, i)) return i
                    }
                }
            }
            return -1
        }

        fun parseHexColorStatic(raw: String): Color {
            val s = raw.trim()
            if (!s.startsWith("#")) return Color(0xFFCCFF00)
            val hex = s.removePrefix("#")
            return runCatching {
                when (hex.length) {
                    6 -> Color(0xFF000000L or hex.toLong(16))
                    8 -> Color(hex.toLong(16))
                    else -> Color(0xFFCCFF00)
                }
            }.getOrDefault(Color(0xFFCCFF00))
        }

        fun resolveNamedPineColorStatic(raw: String, fallback: Color): Color {
            val s = raw.trim()
            if (s.startsWith("#")) return parseHexColorStatic(s)
            return when (s) {
                "color.lime" -> Color(0xFFCCFF00)
                "color.green" -> Color(0xFF00E676)
                "color.red" -> Color(0xFFFF3B69)
                "color.blue" -> Color(0xFF2962FF)
                "color.orange" -> Color(0xFFFF9800)
                "color.yellow" -> Color(0xFFFACC15)
                "color.aqua" -> Color(0xFF00E5FF)
                "color.purple" -> Color(0xFFAB47BC)
                "color.fuchsia" -> Color(0xFFE040FB)
                "color.teal" -> Color(0xFF009688)
                "color.silver" -> Color(0xFFB0BEC5)
                "color.maroon" -> Color(0xFF880E4F)
                "color.olive" -> Color(0xFF827717)
                "color.navy" -> Color(0xFF1A237E)
                "color.white" -> Color.White
                "color.black" -> Color.Black
                "color.gray" -> Color(0xFF6B7488)
                else -> fallback
            }
        }

        fun parseInputDefStatic(name: String, rhs: String): PineInputDef? {
            if (!rhs.startsWith("input.") && !rhs.startsWith("input(")) return null
            val fn = if (rhs.startsWith("input.")) rhs.substringAfter("input.").substringBefore("(") else "float"
            val args = extractParenArgsStatic(rhs)
            val defVal = if (args.isNotEmpty()) unquoteStatic(args[0]) else ""
            var title = name
            var group = "Inputs"
            var minVal = -Double.MAX_VALUE
            var maxVal = Double.MAX_VALUE
            var stepVal = 1.0
            var options = emptyList<String>()

            args.forEachIndexed { idx, arg ->
                if (idx == 1 && !arg.contains("=")) {
                    title = unquoteStatic(arg)
                } else if (arg.contains("=")) {
                    val k = arg.substringBefore("=").trim()
                    val v = arg.substringAfter("=").trim()
                    when (k) {
                        "title" -> title = unquoteStatic(v)
                        "group" -> group = unquoteStatic(v)
                        "minval" -> minVal = v.toDoubleOrNull() ?: minVal
                        "maxval" -> maxVal = v.toDoubleOrNull() ?: maxVal
                        "step" -> stepVal = v.toDoubleOrNull() ?: stepVal
                        "options" -> {
                            val inside = v.removePrefix("[").removeSuffix("]")
                            options = splitTopLevelStatic(inside).map { unquoteStatic(it) }.filter { it.isNotEmpty() }
                        }
                    }
                }
            }

            val type = when (fn) {
                "int" -> PineInputType.IntInput(
                    min = if (minVal == -Double.MAX_VALUE) Int.MIN_VALUE else minVal.toInt(),
                    max = if (maxVal == Double.MAX_VALUE) Int.MAX_VALUE else maxVal.toInt(),
                    step = stepVal.toInt().coerceAtLeast(1)
                )
                "float" -> PineInputType.FloatInput(minVal, maxVal, stepVal)
                "bool" -> PineInputType.BoolInput
                "string" -> if (options.isNotEmpty()) PineInputType.StringOptionsInput(options) else PineInputType.StringTextInput
                "source" -> PineInputType.StringOptionsInput(listOf("close", "open", "high", "low", "hl2", "hlc3", "ohlc4"))
                else -> return null
            }
            return PineInputDef(name, title, group, type, defVal)
        }

        fun parseOverridesStatic(json: String): Map<String, String> {
            if (json.isBlank() || json == "{}") return emptyMap()
            synchronized(staticOverridesLock) {
                staticOverridesCache[json]?.let { return it }
            }
            val parsed = runCatching {
                val obj = JSONObject(json)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.optString(k))
                    }
                }
            }.getOrElse {
                val out = LinkedHashMap<String, String>()
                val pairRegex = Regex("\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"])*)\"|([^,}\\s]+))")
                pairRegex.findAll(json).forEach { m ->
                    val key = m.groupValues[1]
                    val value = if (m.groupValues[2].isNotEmpty() || m.value.substringAfter(':').trimStart().startsWith("\"")) {
                        m.groupValues[2].replace("\\\"", "\"")
                    } else {
                        m.groupValues[3]
                    }
                    out[key] = value
                }
                out
            }
            synchronized(staticOverridesLock) {
                staticOverridesCache[json] = parsed
            }
            return parsed
        }
    }
}
