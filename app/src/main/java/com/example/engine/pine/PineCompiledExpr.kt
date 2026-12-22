package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Compile-once Expression IR, call-site slot allocator, and zero-allocation
 * circular numeric buffer for [PineV6BlockRuntime].
 *
 * Inspired by DegenView's Pine architecture (Lexer -> Parser -> Compiled IR ->
 * Runtime Session with dense per-call-site state slots). Eliminates per-bar
 * string scanning, substring allocation, and boxed ArrayDeque window copies.
 */

internal const val BUILTIN_NONE = 0
internal const val BUILTIN_OPEN = 1
internal const val BUILTIN_HIGH = 2
internal const val BUILTIN_LOW = 3
internal const val BUILTIN_CLOSE = 4
internal const val BUILTIN_VOLUME = 5
internal const val BUILTIN_HL2 = 6
internal const val BUILTIN_HLC3 = 7
internal const val BUILTIN_OHLC4 = 8
internal const val BUILTIN_TIME = 9
internal const val BUILTIN_BAR_INDEX = 10
internal const val BUILTIN_LAST_BAR_INDEX = 11
internal const val BUILTIN_BARSTATE_ISFIRST = 12
internal const val BUILTIN_BARSTATE_ISLAST = 13
internal const val BUILTIN_BARSTATE_ISCONFIRMED = 14
internal const val BUILTIN_SYMINFO_TICKER = 15
internal const val BUILTIN_SYMINFO_MINTICK = 16
internal const val BUILTIN_TF_MULTIPLIER = 17
internal const val BUILTIN_TF_PERIOD = 18
internal const val BUILTIN_TF_ISINTRADAY = 19
internal const val BUILTIN_STRAT_POS_SIZE = 20
internal const val BUILTIN_STRAT_POS_AVG_PRICE = 21
internal const val BUILTIN_STRAT_EQUITY = 22
internal const val BUILTIN_STRAT_NETPROFIT = 23
internal const val BUILTIN_STRAT_CLOSED = 24
internal const val BUILTIN_STRAT_WIN = 25
internal const val BUILTIN_STRAT_LOSS = 26
internal const val BUILTIN_LINE_ALL = 27
internal const val BUILTIN_BOX_ALL = 28
internal const val BUILTIN_LABEL_ALL = 29

internal const val CMP_EQ = 1
internal const val CMP_NE = 2
internal const val CMP_GE = 3
internal const val CMP_LE = 4
internal const val CMP_GT = 5
internal const val CMP_LT = 6

internal const val ARITH_ADD = 1
internal const val ARITH_SUB = 2
internal const val ARITH_MUL = 3
internal const val ARITH_DIV = 4
internal const val ARITH_MOD = 5

internal const val TA_UNKNOWN = 0
internal const val TA_SMA = 1
internal const val TA_EMA = 2
internal const val TA_RMA = 3
internal const val TA_WMA = 4
internal const val TA_RSI = 5
internal const val TA_ATR = 6
internal const val TA_TR = 7
internal const val TA_HIGHEST = 8
internal const val TA_LOWEST = 9
internal const val TA_CHANGE = 10
internal const val TA_MOM = 11
internal const val TA_ROC = 12
internal const val TA_STDEV = 13
internal const val TA_CROSSOVER = 14
internal const val TA_CROSSUNDER = 15
internal const val TA_CROSS = 16
internal const val TA_RISING = 17
internal const val TA_FALLING = 18
internal const val TA_BARSSINCE = 19
internal const val TA_VALUEWHEN = 20
internal const val TA_PIVOTHIGH = 21
internal const val TA_PIVOTLOW = 22
internal const val TA_SUPERTREND = 23
internal const val TA_MACD = 24
internal const val TA_BB = 25
internal const val TA_KC = 26
internal const val TA_STOCH = 27
internal const val TA_DMI = 28
internal const val TA_VWAP = 29
internal const val TA_DONCHIAN = 30
internal const val TA_CMF = 31
internal const val TA_ADL = 32
internal const val TA_AO = 33
internal const val TA_SQUEEZE = 34

internal const val CALL_KIND_OTHER = 0
internal const val CALL_KIND_PLOT = 1
internal const val CALL_KIND_HLINE = 2
internal const val CALL_KIND_PLOTSHAPE = 3
internal const val CALL_KIND_ALERTCOND = 4
internal const val CALL_KIND_LOG = 5
internal const val CALL_KIND_SECURITY = 6
internal const val CALL_KIND_ARRAY = 7
internal const val CALL_KIND_MATRIX = 8
internal const val CALL_KIND_MAP = 9
internal const val CALL_KIND_LINE = 10
internal const val CALL_KIND_BOX = 11
internal const val CALL_KIND_LABEL = 12
internal const val CALL_KIND_TABLE = 13
internal const val CALL_KIND_STRATEGY = 14
internal const val CALL_KIND_TA = 15
internal const val CALL_KIND_MATH = 16
internal const val CALL_KIND_STR = 17
internal const val CALL_KIND_COLOR_CTOR = 18
internal const val CALL_KIND_NZ = 19
internal const val CALL_KIND_NA = 20
internal const val CALL_KIND_INT = 21
internal const val CALL_KIND_FLOAT = 22
internal const val CALL_KIND_FIXNAN = 23

internal fun lookupBuiltinKind(name: String): Int = when (name) {
    "open" -> BUILTIN_OPEN
    "high" -> BUILTIN_HIGH
    "low" -> BUILTIN_LOW
    "close" -> BUILTIN_CLOSE
    "volume" -> BUILTIN_VOLUME
    "hl2" -> BUILTIN_HL2
    "hlc3" -> BUILTIN_HLC3
    "ohlc4" -> BUILTIN_OHLC4
    "time" -> BUILTIN_TIME
    "bar_index" -> BUILTIN_BAR_INDEX
    "last_bar_index" -> BUILTIN_LAST_BAR_INDEX
    "barstate.isfirst" -> BUILTIN_BARSTATE_ISFIRST
    "barstate.islast" -> BUILTIN_BARSTATE_ISLAST
    "barstate.isconfirmed" -> BUILTIN_BARSTATE_ISCONFIRMED
    "syminfo.ticker", "syminfo.tickerid" -> BUILTIN_SYMINFO_TICKER
    "syminfo.mintick" -> BUILTIN_SYMINFO_MINTICK
    "timeframe.multiplier" -> BUILTIN_TF_MULTIPLIER
    "timeframe.period" -> BUILTIN_TF_PERIOD
    "timeframe.isintraday" -> BUILTIN_TF_ISINTRADAY
    "strategy.position_size" -> BUILTIN_STRAT_POS_SIZE
    "strategy.position_avg_price" -> BUILTIN_STRAT_POS_AVG_PRICE
    "strategy.equity" -> BUILTIN_STRAT_EQUITY
    "strategy.netprofit" -> BUILTIN_STRAT_NETPROFIT
    "strategy.closedtrades" -> BUILTIN_STRAT_CLOSED
    "strategy.wintrades" -> BUILTIN_STRAT_WIN
    "strategy.losstrades" -> BUILTIN_STRAT_LOSS
    "line.all" -> BUILTIN_LINE_ALL
    "box.all" -> BUILTIN_BOX_ALL
    "label.all" -> BUILTIN_LABEL_ALL
    else -> BUILTIN_NONE
}

internal fun lookupSeriesBuiltinKind(name: String): Int = when (name) {
    "open" -> BUILTIN_OPEN
    "high" -> BUILTIN_HIGH
    "low" -> BUILTIN_LOW
    "close" -> BUILTIN_CLOSE
    "volume" -> BUILTIN_VOLUME
    "hl2" -> BUILTIN_HL2
    "hlc3" -> BUILTIN_HLC3
    "ohlc4" -> BUILTIN_OHLC4
    "time" -> BUILTIN_TIME
    "bar_index" -> BUILTIN_BAR_INDEX
    else -> BUILTIN_NONE
}

internal fun lookupTaOpCode(fn: String): Int = when (fn) {
    "ta.sma" -> TA_SMA
    "ta.ema" -> TA_EMA
    "ta.rma" -> TA_RMA
    "ta.wma" -> TA_WMA
    "ta.rsi" -> TA_RSI
    "ta.atr" -> TA_ATR
    "ta.tr" -> TA_TR
    "ta.highest" -> TA_HIGHEST
    "ta.lowest" -> TA_LOWEST
    "ta.change" -> TA_CHANGE
    "ta.mom" -> TA_MOM
    "ta.roc" -> TA_ROC
    "ta.stdev" -> TA_STDEV
    "ta.crossover" -> TA_CROSSOVER
    "ta.crossunder" -> TA_CROSSUNDER
    "ta.cross" -> TA_CROSS
    "ta.rising" -> TA_RISING
    "ta.falling" -> TA_FALLING
    "ta.barssince" -> TA_BARSSINCE
    "ta.valuewhen" -> TA_VALUEWHEN
    "ta.pivothigh" -> TA_PIVOTHIGH
    "ta.pivotlow" -> TA_PIVOTLOW
    "ta.supertrend" -> TA_SUPERTREND
    "ta.macd" -> TA_MACD
    "ta.bb" -> TA_BB
    "ta.kc" -> TA_KC
    "ta.stoch" -> TA_STOCH
    "ta.dmi" -> TA_DMI
    "ta.vwap" -> TA_VWAP
    "ta.donchian" -> TA_DONCHIAN
    "ta.cmf" -> TA_CMF
    "ta.adl" -> TA_ADL
    "ta.ao" -> TA_AO
    "ta.squeeze" -> TA_SQUEEZE
    else -> TA_UNKNOWN
}

internal fun lookupCallKind(cleanTarget: String): Int = when {
    cleanTarget == "plot" -> CALL_KIND_PLOT
    cleanTarget == "hline" -> CALL_KIND_HLINE
    cleanTarget == "plotshape" -> CALL_KIND_PLOTSHAPE
    cleanTarget == "alertcondition" -> CALL_KIND_ALERTCOND
    cleanTarget.startsWith("log.") -> CALL_KIND_LOG
    cleanTarget == "request.security" -> CALL_KIND_SECURITY
    cleanTarget.startsWith("array.") -> CALL_KIND_ARRAY
    cleanTarget.startsWith("matrix.") -> CALL_KIND_MATRIX
    cleanTarget.startsWith("map.") -> CALL_KIND_MAP
    cleanTarget.startsWith("line.") -> CALL_KIND_LINE
    cleanTarget.startsWith("box.") -> CALL_KIND_BOX
    cleanTarget.startsWith("label.") -> CALL_KIND_LABEL
    cleanTarget.startsWith("table.") -> CALL_KIND_TABLE
    cleanTarget.startsWith("strategy.") -> CALL_KIND_STRATEGY
    cleanTarget.startsWith("ta.") -> CALL_KIND_TA
    cleanTarget.startsWith("math.") -> CALL_KIND_MATH
    cleanTarget.startsWith("str.") -> CALL_KIND_STR
    cleanTarget == "color.new" || cleanTarget == "color.rgb" -> CALL_KIND_COLOR_CTOR
    cleanTarget == "nz" -> CALL_KIND_NZ
    cleanTarget == "na" -> CALL_KIND_NA
    cleanTarget == "int" -> CALL_KIND_INT
    cleanTarget == "float" -> CALL_KIND_FLOAT
    cleanTarget == "fixnan" -> CALL_KIND_FIXNAN
    else -> CALL_KIND_OTHER
}

internal sealed interface PExpr {
    data class Lit(val value: PineV6BlockRuntime.PVal) : PExpr
    data class Ident(val name: String, val builtinKind: Int) : PExpr
    data class ColorRef(val raw: String, val staticColor: Color?) : PExpr
    data class Ternary(val cond: PExpr, val thenExpr: PExpr, val elseExpr: PExpr) : PExpr
    data class LogicalOr(val left: PExpr, val right: PExpr) : PExpr
    data class LogicalAnd(val left: PExpr, val right: PExpr) : PExpr
    data class LogicalNot(val inner: PExpr) : PExpr
    data class BinaryCmp(val op: Int, val left: PExpr, val right: PExpr) : PExpr
    data class BinaryArith(val op: Int, val left: PExpr, val right: PExpr) : PExpr
    data class UnaryMinus(val inner: PExpr) : PExpr
    data class TupleLit(val items: List<PExpr>) : PExpr
    data class SeriesIndex(
        val baseName: String,
        val baseBuiltinKind: Int,
        val offsetExpr: PExpr
    ) : PExpr
    data class FieldAccess(val objExpr: PExpr, val fieldName: String) : PExpr
    data class Call(
        val rawTarget: String,
        val cleanTarget: String,
        val callKind: Int,
        val taOp: Int,
        val callId: Int,
        val rawArgs: List<String>,
        val argExprs: List<PExpr>,
        val argValueExprs: List<PExpr>,
        val namedKeys: List<String?>,
        val receiverName: String?,
        val receiverExpr: PExpr?,
        val methodName: String?,
        val newTypeName: String?,
        val colorArgIndex: Int,
        val fullText: String
    ) : PExpr
}

internal class PineExprCompiler(startCallId: Int = 0) {
    private var nextCallId = startCallId
    val allocatedCallSites: Int get() = nextCallId

    fun compile(rawExpr: String): PExpr {
        val t = PineInterpreter.unwrapParensStatic(rawExpr.trim())
        if (t.isEmpty() || t == "na") return NA_LIT
        if (t == "true") return TRUE_LIT
        if (t == "false") return FALSE_LIT

        // Fast numeric check before calling toDoubleOrNull()
        val first = t[0]
        if (first in '0'..'9' || first == '.' || (first == '-' && t.length > 1 && (t[1] in '0'..'9' || t[1] == '.'))) {
            t.toDoubleOrNull()?.let { return PExpr.Lit(PineV6BlockRuntime.PNum(it)) }
        }

        if ((first == '"' && t.endsWith('"')) || (first == '\'' && t.endsWith('\''))) {
            if (t.length >= 2 && !hasUnquotedContent(t)) {
                return PExpr.Lit(PineV6BlockRuntime.PStr(t.substring(1, t.length - 1)))
            }
        }
        if (first == '#') {
            return PExpr.Lit(PineV6BlockRuntime.PCol(PineInterpreter.parseHexColorStatic(t)))
        }

        // Fast constant literals
        STATIC_CONSTANTS[t]?.let { return it }

        // Static builtin series & env scalars (no parens/operators)
        val bk = lookupBuiltinKind(t)
        if (bk != BUILTIN_NONE) {
            return PExpr.Ident(t, bk)
        }

        // Static named color constants (e.g. color.lime)
        if (t.startsWith("color.") && !t.contains('(') && !t.contains('?')) {
            val resolved = PineInterpreter.resolveNamedPineColorStatic(t, DEFAULT_COLOR)
            return PExpr.ColorRef(t, resolved)
        }

        // Simple identifier fast path (avoids all top-level operator scans)
        if (isSimpleIdentifier(t)) {
            return PExpr.Ident(t, BUILTIN_NONE)
        }

        // Ternary ?:
        val qIdx = PineInterpreter.findTopLevelOpStatic(t, "?")
        if (qIdx > 0) {
            val rest = t.substring(qIdx + 1)
            val cRel = PineInterpreter.findTopLevelOpStatic(rest, ":")
            if (cRel > 0) {
                return PExpr.Ternary(
                    cond = compile(t.substring(0, qIdx)),
                    thenExpr = compile(rest.substring(0, cRel)),
                    elseExpr = compile(rest.substring(cRel + 1))
                )
            }
        }

        // Logical OR / AND / NOT
        val orIdx = findTopLevelWord(t, "or")
        if (orIdx > 0) {
            return PExpr.LogicalOr(compile(t.substring(0, orIdx)), compile(t.substring(orIdx + 2)))
        }
        val andIdx = findTopLevelWord(t, "and")
        if (andIdx > 0) {
            return PExpr.LogicalAnd(compile(t.substring(0, andIdx)), compile(t.substring(andIdx + 3)))
        }
        if (t.startsWith("not ") || t.startsWith("not(")) {
            return PExpr.LogicalNot(compile(t.removePrefix("not").trim()))
        }

        // Tuple literal [a, b]
        if (first == '[' && t.endsWith(']') && !t.substring(0, t.length - 1).contains('[')) {
            val parts = PineInterpreter.splitTopLevelStatic(t.substring(1, t.length - 1))
            return PExpr.TupleLit(parts.map { compile(it) })
        }

        // Comparisons
        for (i in CMP_OPS.indices) {
            val opStr = CMP_OPS[i]
            val idx = PineInterpreter.findTopLevelOpStatic(t, opStr)
            if (idx > 0) {
                return PExpr.BinaryCmp(
                    op = CMP_CODES[i],
                    left = compile(t.substring(0, idx)),
                    right = compile(t.substring(idx + opStr.length))
                )
            }
        }

        // Arithmetic +, - (reverse scan for left-associativity)
        for (i in ADD_OPS.indices) {
            val opStr = ADD_OPS[i]
            val idx = PineInterpreter.findTopLevelOpReverseStatic(t, opStr)
            if (idx > 0) {
                val prevCh = findPrevNonSpaceChar(t, idx)
                if (prevCh != null && !isPrefixBoundaryChar(prevCh)) {
                    return PExpr.BinaryArith(
                        op = ADD_CODES[i],
                        left = compile(t.substring(0, idx)),
                        right = compile(t.substring(idx + 1))
                    )
                }
            }
        }

        // Arithmetic *, /, %
        for (i in MUL_OPS.indices) {
            val opStr = MUL_OPS[i]
            val idx = PineInterpreter.findTopLevelOpReverseStatic(t, opStr)
            if (idx > 0) {
                return PExpr.BinaryArith(
                    op = MUL_CODES[i],
                    left = compile(t.substring(0, idx)),
                    right = compile(t.substring(idx + 1))
                )
            }
        }

        // Unary minus
        if (first == '-') {
            return PExpr.UnaryMinus(compile(t.substring(1)))
        }

        // Function / Method call or Type.new(...)
        if (t.endsWith(')') && t.indexOf('(') >= 0) {
            val openIdx = findCallOpenParen(t)
            if (openIdx > 0) {
                val target = t.substring(0, openIdx).trim()
                val rawArgs = PineInterpreter.splitTopLevelStatic(t.substring(openIdx + 1, t.length - 1))
                val cleanTarget = stripGenericTypeParams(target)
                val callKind = lookupCallKind(cleanTarget)
                val taOp = if (callKind == CALL_KIND_TA) lookupTaOpCode(cleanTarget) else TA_UNKNOWN
                val namedKeys = ArrayList<String?>(rawArgs.size)
                val argExprs = ArrayList<PExpr>(rawArgs.size)
                val argValueExprs = ArrayList<PExpr>(rawArgs.size)
                var colorArgIdx = -1

                for (idx in rawArgs.indices) {
                    val arg = rawArgs[idx]
                    val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                    val isNamed = eq > 0 && !arg.startsWith("=", eq + 1) && (arg[eq - 1] !in "=!<>" )
                    if (isNamed) {
                        val k = arg.substring(0, eq).trim()
                        val vRaw = arg.substring(eq + 1).trim()
                        val vExpr = compile(vRaw)
                        namedKeys.add(k)
                        argExprs.add(vExpr)
                        argValueExprs.add(vExpr)
                        if (k == "color" && colorArgIdx < 0) colorArgIdx = idx
                    } else {
                        val expr = compile(arg)
                        namedKeys.add(null)
                        argExprs.add(expr)
                        argValueExprs.add(expr)
                    }
                }

                val newTypeName = if (cleanTarget.endsWith(".new")) cleanTarget.removeSuffix(".new") else null
                val dotPos = cleanTarget.lastIndexOf('.')
                val receiverName = if (dotPos > 0) cleanTarget.substring(0, dotPos).trim() else null
                val methodName = if (dotPos > 0) cleanTarget.substring(dotPos + 1).trim() else null
                val receiverExpr = if (receiverName != null && newTypeName == null && callKind == CALL_KIND_OTHER) {
                    compile(receiverName)
                } else {
                    null
                }

                val callId = nextCallId++
                return PExpr.Call(
                    rawTarget = target,
                    cleanTarget = cleanTarget,
                    callKind = callKind,
                    taOp = taOp,
                    callId = callId,
                    rawArgs = rawArgs,
                    argExprs = argExprs,
                    argValueExprs = argValueExprs,
                    namedKeys = namedKeys,
                    receiverName = receiverName,
                    receiverExpr = receiverExpr,
                    methodName = methodName,
                    newTypeName = newTypeName,
                    colorArgIndex = colorArgIdx,
                    fullText = t
                )
            }
        }

        // Series offset indexing x[offset]
        if (t.endsWith(']') && t.indexOf('[') >= 0) {
            val openBr = findMatchingOpenBracket(t)
            if (openBr > 0) {
                val base = t.substring(0, openBr).trim()
                val offExpr = t.substring(openBr + 1, t.length - 1).trim()
                return PExpr.SeriesIndex(
                    baseName = base,
                    baseBuiltinKind = lookupSeriesBuiltinKind(base),
                    offsetExpr = compile(offExpr)
                )
            }
        }

        // UDT / builtin dot field access
        val lastDot = t.lastIndexOf('.')
        if (lastDot > 0) {
            val objRaw = t.substring(0, lastDot).trim()
            val field = t.substring(lastDot + 1).trim()
            if (objRaw.isNotEmpty() && field.isNotEmpty()) {
                return PExpr.FieldAccess(compile(objRaw), field)
            }
        }

        // Fallback enum/identifier string literal (e.g., plot styles, positions)
        return PExpr.Lit(PineV6BlockRuntime.PStr(t))
    }

    private companion object {
        val DEFAULT_COLOR = Color(0xFFCCFF00)
        val NA_LIT = PExpr.Lit(PineV6BlockRuntime.PNa)
        val TRUE_LIT = PExpr.Lit(PineV6BlockRuntime.PBool(true))
        val FALSE_LIT = PExpr.Lit(PineV6BlockRuntime.PBool(false))

        val STATIC_CONSTANTS = hashMapOf<String, PExpr>(
            "math.pi" to PExpr.Lit(PineV6BlockRuntime.PNum(Math.PI)),
            "math.e" to PExpr.Lit(PineV6BlockRuntime.PNum(Math.E)),
            "strategy.long" to PExpr.Lit(PineV6BlockRuntime.PStr("LONG")),
            "strategy.short" to PExpr.Lit(PineV6BlockRuntime.PStr("SHORT")),
            "strategy.cash" to PExpr.Lit(PineV6BlockRuntime.PStr("CASH")),
            "strategy.percent_of_equity" to PExpr.Lit(PineV6BlockRuntime.PStr("PERCENT")),
            "plot.style_histogram" to PExpr.Lit(PineV6BlockRuntime.PStr("plot.style_histogram")),
            "plot.style_circles" to PExpr.Lit(PineV6BlockRuntime.PStr("plot.style_circles")),
            "plot.style_line" to PExpr.Lit(PineV6BlockRuntime.PStr("plot.style_line"))
        )

        val CMP_OPS = arrayOf("==", "!=", ">=", "<=", ">", "<")
        val CMP_CODES = intArrayOf(CMP_EQ, CMP_NE, CMP_GE, CMP_LE, CMP_GT, CMP_LT)
        val ADD_OPS = arrayOf("+", "-")
        val ADD_CODES = intArrayOf(ARITH_ADD, ARITH_SUB)
        val MUL_OPS = arrayOf("*", "/", "%")
        val MUL_CODES = intArrayOf(ARITH_MUL, ARITH_DIV, ARITH_MOD)

        fun isSimpleIdentifier(s: String): Boolean {
            if (s.isEmpty()) return false
            val c0 = s[0]
            if (!(c0.isLetter() || c0 == '_')) return false
            for (i in 1 until s.length) {
                val c = s[i]
                if (!(c.isLetterOrDigit() || c == '_')) return false
            }
            return true
        }

        fun findPrevNonSpaceChar(s: String, idx: Int): Char? {
            var i = idx - 1
            while (i >= 0) {
                val c = s[i]
                if (!c.isWhitespace()) return c
                i--
            }
            return null
        }

        fun isPrefixBoundaryChar(c: Char): Boolean =
            c == '+' || c == '-' || c == '*' || c == '/' || c == '%' ||
                c == '(' || c == ',' || c == '?' || c == ':'

        fun hasUnquotedContent(s: String): Boolean {
            val quote = s.first()
            for (i in 1 until s.length - 1) {
                if (s[i] == quote && s[i - 1] != '\\') return true
            }
            return false
        }

        fun findTopLevelWord(s: String, word: String): Int {
            var depth = 0
            var inStr = false
            val wLen = word.length
            val limit = s.length - wLen
            for (i in 0..limit) {
                val c = s[i]
                if (c == '"') inStr = !inStr
                if (!inStr) {
                    if (c == '(' || c == '[') depth++
                    else if (c == ')' || c == ']') depth--
                    else if (depth == 0 && s.startsWith(word, i)) {
                        val bOk = i == 0 || !s[i - 1].isLetterOrDigit()
                        val aOk = i + wLen >= s.length || !s[i + wLen].isLetterOrDigit()
                        if (bOk && aOk) return i
                    }
                }
            }
            return -1
        }

        fun findCallOpenParen(s: String): Int {
            var depth = 0
            var inStr = false
            for (i in s.lastIndex downTo 0) {
                val c = s[i]
                if (c == '"') inStr = !inStr
                if (!inStr) {
                    if (c == ')') depth++
                    else if (c == '(') {
                        depth--
                        if (depth == 0) return i
                    }
                }
            }
            return -1
        }

        fun findMatchingOpenBracket(s: String): Int {
            var depth = 0
            var inStr = false
            for (i in s.lastIndex downTo 0) {
                val c = s[i]
                if (c == '"') inStr = !inStr
                if (!inStr) {
                    if (c == ']') depth++
                    else if (c == '[') {
                        depth--
                        if (depth == 0) return i
                    }
                }
            }
            return -1
        }

        fun stripGenericTypeParams(target: String): String {
            val lt = target.indexOf('<')
            val gt = target.lastIndexOf('>')
            return if (lt > 0 && gt > lt) target.removeRange(lt, gt + 1) else target
        }
    }
}

/**
 * Zero-allocation primitive circular buffer for stateful Pine TA functions.
 * Replaces ArrayDeque<Double>.toList().takeLast(len) which allocated millions of
 * boxed Doubles and temporary Lists on 3,000-5,000 bar charts.
 */
internal class DoubleRingBuffer(initialCap: Int = 64) {
    private var buf = DoubleArray(initialCap.coerceAtLeast(16))
    private var head = 0
    var count = 0
        private set

    // O(1) running window state for SMA
    private var smaLen = -1
    private var smaSum = 0.0
    private var smaNanCount = 0
    private var smaTicks = 0

    // O(1) valid-only count for EMA/RMA warmup
    private var validCount = 0

    fun ensureCapacity(needed: Int) {
        val target = needed.coerceAtLeast(16)
        if (target <= buf.size) return
        val newCap = max(target, buf.size * 2)
        val next = DoubleArray(newCap)
        val cur = count
        val cap = buf.size
        val start = (head - cur + cap) % cap
        for (i in 0 until cur) {
            next[i] = buf[(start + i) % cap]
        }
        buf = next
        head = cur
        smaLen = -1
    }

    fun push(v: Double, maxKeep: Int) {
        if (maxKeep > buf.size) ensureCapacity(maxKeep)
        val cap = buf.size

        // Update O(1) SMA state BEFORE overwriting buf[head]
        if (smaLen > 0) {
            if (count >= smaLen) {
                val dropped = getFromEnd(smaLen - 1)
                if (dropped.isNaN()) smaNanCount-- else smaSum -= dropped
            }
            if (v.isNaN()) smaNanCount++ else smaSum += v
            if ((++smaTicks and 2047) == 0) smaLen = -1
        }

        if (count == cap) {
            val evicted = buf[head]
            if (!evicted.isNaN()) validCount--
        }
        buf[head] = v
        if (!v.isNaN()) validCount++
        head = (head + 1) % cap
        if (count < cap) count++
    }

    /** 0 = most recent value pushed, 1 = previous, ... */
    fun getFromEnd(offset: Int): Double {
        if (offset < 0 || offset >= count) return Double.NaN
        val cap = buf.size
        val idx = (head - 1 - offset + cap) % cap
        return buf[idx]
    }

    /** O(1) amortized SMA after first call for a given [len]. */
    fun sma(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        if (smaLen != len) {
            var sum = 0.0
            var nans = 0
            for (i in 0 until len) {
                val v = getFromEnd(i)
                if (v.isNaN()) nans++ else sum += v
            }
            smaLen = len
            smaSum = sum
            smaNanCount = nans
        }
        return if (smaNanCount > 0) Double.NaN else smaSum / len
    }

    /** Mean of last [len] non-NaN values if at least [len] valid values exist, else NaN. */
    fun validMeanLast(len: Int): Double {
        if (validCount < len || len <= 0) return Double.NaN
        var sum = 0.0
        var taken = 0
        for (i in 0 until count) {
            val v = getFromEnd(i)
            if (!v.isNaN()) {
                sum += v
                taken++
                if (taken == len) return sum / len
            }
        }
        return Double.NaN
    }

    fun meanLast(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        var sum = 0.0
        for (i in 0 until len) {
            val v = getFromEnd(i)
            if (v.isNaN()) return Double.NaN
            sum += v
        }
        return sum / len
    }

    fun wma(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        var num = 0.0
        for (i in 0 until len) {
            val v = getFromEnd(i)
            if (v.isNaN()) return Double.NaN
            num += v * (len - i)
        }
        val denom = len * (len + 1) * 0.5
        return num / denom
    }

    fun highest(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        var mx = Double.NEGATIVE_INFINITY
        for (i in 0 until len) {
            val v = getFromEnd(i)
            if (v.isNaN()) return Double.NaN
            if (v > mx) mx = v
        }
        return mx
    }

    fun lowest(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        var mn = Double.POSITIVE_INFINITY
        for (i in 0 until len) {
            val v = getFromEnd(i)
            if (v.isNaN()) return Double.NaN
            if (v < mn) mn = v
        }
        return mn
    }

    fun stdev(len: Int): Double {
        if (count < len || len <= 0) return Double.NaN
        val mean = sma(len)
        if (mean.isNaN()) return Double.NaN
        var acc = 0.0
        for (i in 0 until len) {
            val d = getFromEnd(i) - mean
            acc += d * d
        }
        return sqrt(acc / len)
    }

    fun rising(len: Int): Boolean {
        if (count <= len || len <= 0) return false
        val target = getFromEnd(0)
        if (target.isNaN()) return false
        for (i in 1..len) {
            val prev = getFromEnd(i)
            if (prev.isNaN() || target <= prev) return false
        }
        return true
    }

    fun falling(len: Int): Boolean {
        if (count <= len || len <= 0) return false
        val target = getFromEnd(0)
        if (target.isNaN()) return false
        for (i in 1..len) {
            val prev = getFromEnd(i)
            if (prev.isNaN() || target >= prev) return false
        }
        return true
    }

    fun pivotHigh(lbL: Int, lbR: Int): Double {
        val total = lbL + lbR + 1
        if (count < total) return Double.NaN
        val center = getFromEnd(lbR)
        if (center.isNaN()) return Double.NaN
        for (i in 0 until lbR) {
            val v = getFromEnd(i)
            if (v.isNaN() || v >= center) return Double.NaN
        }
        for (i in (lbR + 1) until total) {
            val v = getFromEnd(i)
            if (v.isNaN() || v > center) return Double.NaN
        }
        return center
    }

    fun pivotLow(lbL: Int, lbR: Int): Double {
        val total = lbL + lbR + 1
        if (count < total) return Double.NaN
        val center = getFromEnd(lbR)
        if (center.isNaN()) return Double.NaN
        for (i in 0 until lbR) {
            val v = getFromEnd(i)
            if (v.isNaN() || v <= center) return Double.NaN
        }
        for (i in (lbR + 1) until total) {
            val v = getFromEnd(i)
            if (v.isNaN() || v < center) return Double.NaN
        }
        return center
    }

    fun avgGainLast(len: Int): Double {
        var sum = 0.0
        for (i in 0 until len) {
            val d = getFromEnd(i)
            if (d > 0.0) sum += d
        }
        return sum / len
    }

    fun avgLossLast(len: Int): Double {
        var sum = 0.0
        for (i in 0 until len) {
            val d = getFromEnd(i)
            if (d < 0.0) sum -= d
        }
        return sum / len
    }
}
