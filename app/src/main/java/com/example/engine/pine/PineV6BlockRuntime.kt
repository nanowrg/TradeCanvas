package com.example.engine.pine

import androidx.compose.ui.graphics.Color
import com.example.model.Candle
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.chart.DrawingMath
import kotlinx.coroutines.CancellationException
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-performance Pine Script v6 block & AST runtime.
 * Supports:
 * - User functions (`=>`, single & multi-line, optional `method` / `export`)
 * - Indented multi-line `if / else if / else`, `for ... to ... by ...`, `for in`, `while`
 * - Custom user types (`type`) with constructors `.new(...)` and mutable field access
 * - Collections: `array.*`, `matrix.*`, `map.*`
 * - Dynamic chart drawings: `line.new`, `box.new`, `label.new`, `table.new` + setters/getters/delete
 * - Multi-timeframe `request.security(symbol, tf, expr)` with causal alignment
 */
internal object PineV6BlockRuntime {

    private const val MAX_LOOP_ITERS_PER_BAR = 4096
    private const val MAX_CALL_DEPTH = 32
    private const val MAX_DYNAMIC_OBJECTS = 250

    class PineRuntimeException(val lineNum: Int, message: String) : RuntimeException(message)

    private val WS_REGEX = Regex("\\s+")

    // ── AST Definitions ──────────────────────────────────────────────────────

    data class TypeField(
        val typeHint: String,
        val name: String,
        val defaultExpr: String?,
        val defaultPExpr: PExpr? = null
    )
    data class TypeDecl(val lineNum: Int, val name: String, val fields: List<TypeField>)
    data class ParamDef(
        val typeHint: String?,
        val name: String,
        val defaultExpr: String?,
        val defaultPExpr: PExpr? = null
    )

    sealed interface Stmt { val lineNum: Int }
    data class FuncDecl(
        override val lineNum: Int,
        val name: String,
        val receiverType: String?,
        val params: List<ParamDef>,
        val body: List<Stmt>
    ) : Stmt

    data class TypeStmt(override val lineNum: Int, val decl: TypeDecl) : Stmt
    data class AssignStmt(
        override val lineNum: Int,
        val isVar: Boolean,
        val isReassign: Boolean,
        val varName: String,
        val op: String, // "=", ":=", "+=", "-=", "*=", "/="
        val rhs: String,
        val rhsPExpr: PExpr? = null,
        val isInputCall: Boolean = false,
        val isInputColorCall: Boolean = false
    ) : Stmt

    data class FieldAssignStmt(
        override val lineNum: Int,
        val objExpr: String,
        val fieldName: String,
        val op: String,
        val rhs: String,
        val objPExpr: PExpr? = null,
        val rhsPExpr: PExpr? = null
    ) : Stmt

    data class TupleAssignStmt(
        override val lineNum: Int,
        val targets: List<String>,
        val rhs: String,
        val rhsPExpr: PExpr? = null
    ) : Stmt

    data class IfBranch(val condExpr: String?, val body: List<Stmt>, val condPExpr: PExpr? = null)
    data class IfStmt(override val lineNum: Int, val branches: List<IfBranch>) : Stmt
    data class ForRangeStmt(
        override val lineNum: Int,
        val varName: String,
        val startExpr: String,
        val endExpr: String,
        val stepExpr: String?,
        val body: List<Stmt>,
        val startPExpr: PExpr? = null,
        val endPExpr: PExpr? = null,
        val stepPExpr: PExpr? = null
    ) : Stmt

    data class ForInStmt(
        override val lineNum: Int,
        val indexVar: String?,
        val itemVar: String,
        val collExpr: String,
        val body: List<Stmt>,
        val collPExpr: PExpr? = null
    ) : Stmt

    data class WhileStmt(
        override val lineNum: Int,
        val condExpr: String,
        val body: List<Stmt>,
        val condPExpr: PExpr? = null
    ) : Stmt

    data class BreakStmt(override val lineNum: Int) : Stmt
    data class ContinueStmt(override val lineNum: Int) : Stmt
    data class ExprStmt(override val lineNum: Int, val expr: String, val pExpr: PExpr? = null) : Stmt

    data class CompiledProgram(
        val title: String,
        val overlay: Boolean,
        val inputDefs: List<PineInputDef>,
        val inputDefMap: Map<String, PineInputDef>,
        val types: Map<String, TypeDecl>,
        val functions: Map<String, FuncDecl>,
        val statements: List<Stmt>,
        val parseErrors: List<PineDiagnostic>,
        val callSiteCount: Int = 0,
        val isStrategy: Boolean = false,
        val initialCapital: Double = 10_000.0,
        val defaultQtyValue: Double = 100.0,
        val qtyTypeIsPercent: Boolean = true
    )

    // ── Value Representation ─────────────────────────────────────────────────

    sealed interface PVal
    data class PNum(val v: Double) : PVal
    data class PBool(val v: Boolean) : PVal
    data class PStr(val v: String) : PVal
    data class PCol(val v: Color) : PVal
    data object PNa : PVal
    data class PList(val items: MutableList<PVal> = mutableListOf()) : PVal
    data class PMatrix(
        var rows: Int,
        var cols: Int,
        val data: MutableList<MutableList<PVal>>
    ) : PVal

    data class PMap(val entries: LinkedHashMap<String, PVal> = linkedMapOf()) : PVal
    data class PUdt(val typeName: String, val fields: LinkedHashMap<String, PVal>) : PVal
    data class PTuple(val items: List<PVal>) : PVal

    private class DynLine(
        var x1: Int,
        var y1: Double,
        var x2: Int,
        var y2: Double,
        var color: Color,
        var width: Int,
        var style: PineLineStyle,
        var extendRight: Boolean,
        var forceOverlay: Boolean,
        var deleted: Boolean = false
    )

    private class DynBox(
        var left: Int,
        var top: Double,
        var right: Int,
        var bottom: Double,
        var borderColor: Color,
        var bgColor: Color,
        var borderWidth: Int,
        var extendRight: Boolean,
        var forceOverlay: Boolean,
        var deleted: Boolean = false
    )

    private class DynLabel(
        var x: Int,
        var y: Double,
        var text: String,
        var style: PineLabelStyle,
        var bgColor: Color,
        var textColor: Color,
        var size: PineTextSize,
        var forceOverlay: Boolean,
        var deleted: Boolean = false
    )

    private class DynTable(
        var position: PineTablePosition,
        var rows: Int,
        var cols: Int,
        var bgColor: Color,
        var borderColor: Color,
        var borderWidth: Int,
        val cells: MutableMap<Pair<Int, Int>, PineTableCell> = linkedMapOf(),
        var deleted: Boolean = false
    )

    private class PlotCollector(
        val id: String,
        val title: String,
        val values: DoubleArray,
        val colors: Array<Color?>,
        val defaultColor: Color,
        val lineWidth: Int,
        val style: PinePlotStyle,
        val forceOverlay: Boolean
    )

    private class BreakSignal : RuntimeException()
    private class ContinueSignal : RuntimeException()

    // ── Quick Feature Detector ───────────────────────────────────────────────

    private val blockCheckLock = Any()
    private val blockCheckCache = object : LinkedHashMap<String, Boolean>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean = size > 64
    }

    fun requiresBlockRuntime(source: String): Boolean {
        synchronized(blockCheckLock) {
            blockCheckCache[source]?.let { return it }
        }
        val result = computeRequiresBlockRuntime(source)
        synchronized(blockCheckLock) {
            blockCheckCache[source] = result
        }
        return result
    }

    private fun computeRequiresBlockRuntime(source: String): Boolean {
        val lines = source.lines()
        for (raw in lines) {
            val line = stripCommentsPreserveStrings(raw).trim()
            if (line.isEmpty()) continue
            if (line.contains("=>") ||
                line.startsWith("type ") ||
                line.startsWith("if ") ||
                line == "else" ||
                line.startsWith("else ") ||
                line.startsWith("for ") ||
                line.startsWith("while ") ||
                line.startsWith("method ") ||
                line.startsWith("export ") ||
                line.contains("array.") ||
                line.contains("matrix.") ||
                line.contains("map.") ||
                line.contains("line.") ||
                line.contains("box.") ||
                line.contains("label.") ||
                line.contains("table.") ||
                line.contains("request.security") ||
                line.startsWith("strategy(") ||
                line.contains("strategy.") ||
                line.startsWith("var ") ||
                line.startsWith("varip ") ||
                line.contains(":=") ||
                line.contains("+=") ||
                line.contains("-=") ||
                line.contains("*=") ||
                line.contains("/=")
            ) {
                return true
            }
        }
        return false
    }

    // ── Cached Compilation ───────────────────────────────────────────────────

    private val programCacheLock = Any()
    private val programCache = object : LinkedHashMap<String, CompiledProgram>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CompiledProgram>?): Boolean = size > 16
    }

    fun analyzeOnly(source: String): PineInterpreter.ParseResult {
        val prog = getOrCompile(source)
        return PineInterpreter.ParseResult(
            inputDefs = prog.inputDefs,
            diagnostics = prog.parseErrors,
            indicatorTitle = prog.title,
            overlay = prog.overlay
        )
    }

    fun getOrCompile(source: String): CompiledProgram {
        synchronized(programCacheLock) {
            programCache[source]?.let { return it }
        }
        val compiled = compile(source)
        synchronized(programCacheLock) {
            programCache[source] = compiled
        }
        return compiled
    }

    private data class RawLine(val lineNum: Int, val indent: Int, val text: String)

    private fun joinContinuationLines(source: String): Pair<List<RawLine>, List<PineDiagnostic>> {
        val diagnostics = mutableListOf<PineDiagnostic>()
        val rawLines = source.lines()
        val result = mutableListOf<RawLine>()

        var i = 0
        while (i < rawLines.size) {
            val raw = rawLines[i]
            val cleaned = stripCommentsPreserveStrings(raw)
            val trimmed = cleaned.trim()
            if (trimmed.isEmpty()) {
                i++
                continue
            }
            val startLine = i + 1
            val indent = measureIndent(cleaned)
            val sb = StringBuilder(trimmed)
            var parenDepth = parenBalanceDelta(trimmed)
            var braceDepth = bracketBalanceDelta(trimmed)

            while (i + 1 < rawLines.size && (parenDepth > 0 || braceDepth > 0 || endsWithContinuationOp(sb.toString()))) {
                i++
                val nextCleaned = stripCommentsPreserveStrings(rawLines[i]).trim()
                if (nextCleaned.isNotEmpty()) {
                    sb.append(' ').append(nextCleaned)
                    parenDepth += parenBalanceDelta(nextCleaned)
                    braceDepth += bracketBalanceDelta(nextCleaned)
                }
            }
            if (parenDepth != 0 || braceDepth != 0) {
                diagnostics.add(
                    PineDiagnostic(
                        startLine,
                        "Unbalanced parentheses or brackets near: ${trimmed.take(40)}",
                        DiagnosticSeverity.ERROR
                    )
                )
            }
            result.add(RawLine(startLine, indent, sb.toString()))
            i++
        }
        return result to diagnostics
    }

    private fun compile(source: String): CompiledProgram {
        val (lines, parseErrorsRaw) = joinContinuationLines(source)
        val errors = parseErrorsRaw.toMutableList()
        val inputs = mutableListOf<PineInputDef>()
        var title = "Custom Pine v6"
        var overlay = true
        var isStrategy = false
        var initialCapital = 10_000.0
        var defaultQtyValue = 100.0
        var qtyTypeIsPercent = true

        val filtered = mutableListOf<RawLine>()
        for (rl in lines) {
            val t = rl.text
            if (t.startsWith("indicator(") || t.startsWith("strategy(")) {
                if (t.startsWith("strategy(")) isStrategy = true
                val args = PineInterpreter.extractParenArgsStatic(t)
                val firstPositional = args.firstOrNull()?.takeIf { !it.contains("=") }
                val namedTitle = args.firstOrNull { it.substringBefore("=").trim() == "title" }
                    ?.substringAfter("=")?.trim()
                val namedShort = args.firstOrNull { it.substringBefore("=").trim() == "shorttitle" }
                    ?.substringAfter("=")?.trim()
                val parsedTitle = (namedTitle ?: namedShort ?: firstPositional)
                    ?.let { PineInterpreter.unquoteStatic(it) }?.trim()
                if (!parsedTitle.isNullOrBlank()) title = parsedTitle
                args.forEach { arg ->
                    val k = arg.substringBefore("=").trim()
                    val v = arg.substringAfter("=").trim()
                    when (k) {
                        "overlay" -> overlay = v.equals("true", ignoreCase = true)
                        "initial_capital" -> initialCapital = v.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialCapital
                        "default_qty_value" -> defaultQtyValue = v.toDoubleOrNull()?.coerceAtLeast(0.0001) ?: defaultQtyValue
                        "default_qty_type" -> qtyTypeIsPercent = v.contains("percent", ignoreCase = true)
                    }
                }
                continue
            }
            val eqIdx = findTopLevelAssignOp(t)
            if (eqIdx != null && eqIdx.op == "=" && !t.startsWith("if ") && !t.startsWith("for ")) {
                val lhs = t.substring(0, eqIdx.pos).trim().split(" ").last()
                val rhs = t.substring(eqIdx.pos + 1).trim()
                PineInterpreter.parseInputDefStatic(lhs, rhs)?.let { inputs.add(it) }
            }
            filtered.add(rl)
        }

        val types = linkedMapOf<String, TypeDecl>()
        val functions = linkedMapOf<String, FuncDecl>()
        val exprCompiler = PineExprCompiler()
        val topStmts = try {
            parseBlock(filtered, 0, baseIndent = 0, types = types, functions = functions, exprCompiler = exprCompiler).first
        } catch (e: PineRuntimeException) {
            errors.add(PineDiagnostic(e.lineNum, e.message ?: "Syntax error", DiagnosticSeverity.ERROR))
            emptyList()
        } catch (e: Exception) {
            errors.add(PineDiagnostic(1, e.message ?: "Syntax error", DiagnosticSeverity.ERROR))
            emptyList()
        }

        val inputDefMap = HashMap<String, PineInputDef>(inputs.size * 2 + 1)
        for (def in inputs) inputDefMap[def.key] = def

        return CompiledProgram(
            title = title,
            overlay = overlay,
            inputDefs = inputs,
            inputDefMap = inputDefMap,
            types = types,
            functions = functions,
            statements = topStmts,
            parseErrors = errors,
            callSiteCount = exprCompiler.allocatedCallSites,
            isStrategy = isStrategy,
            initialCapital = initialCapital,
            defaultQtyValue = defaultQtyValue,
            qtyTypeIsPercent = qtyTypeIsPercent
        )
    }

    private fun parseBlock(
        lines: List<RawLine>,
        startIdx: Int,
        baseIndent: Int,
        types: MutableMap<String, TypeDecl>,
        functions: MutableMap<String, FuncDecl>,
        exprCompiler: PineExprCompiler
    ): Pair<List<Stmt>, Int> {
        val stmts = mutableListOf<Stmt>()
        var idx = startIdx
        while (idx < lines.size) {
            val cur = lines[idx]
            if (cur.indent < baseIndent) break

            val t = cur.text
            when {
                t.startsWith("type ") -> {
                    val typeName = t.removePrefix("type ").trim()
                    val blockIndent = lines.getOrNull(idx + 1)?.indent ?: (cur.indent + 4)
                    val fields = mutableListOf<TypeField>()
                    idx++
                    while (idx < lines.size && lines[idx].indent > cur.indent) {
                        val fl = lines[idx]
                        if (fl.indent >= blockIndent) {
                            val eq = fl.text.indexOf('=')
                            val declPart = (if (eq >= 0) fl.text.substring(0, eq) else fl.text).trim()
                            val defExpr = if (eq >= 0) fl.text.substring(eq + 1).trim() else null
                            val parts = declPart.split(WS_REGEX).filter { it.isNotBlank() }
                            val fName = parts.lastOrNull() ?: ""
                            val fType = if (parts.size >= 2) parts.dropLast(1).joinToString(" ") else "float"
                            if (fName.isNotEmpty()) {
                                fields.add(TypeField(fType, fName, defExpr, defExpr?.let { exprCompiler.compile(it) }))
                            }
                        }
                        idx++
                    }
                    val td = TypeDecl(cur.lineNum, typeName, fields)
                    types[typeName] = td
                    stmts.add(TypeStmt(cur.lineNum, td))
                }

                isFunctionDefHeader(t) -> {
                    val arrowIdx = findTopLevelArrow(t) ?: continue
                    val sigPart = t.substring(0, arrowIdx).trim()
                        .removePrefix("export ")
                        .trim()
                    val isMethod = sigPart.startsWith("method ")
                    val sigClean = sigPart.removePrefix("method ").trim()
                    val openParen = sigClean.indexOf('(')
                    val closeParen = sigClean.lastIndexOf(')')
                    if (openParen <= 0 || closeParen < openParen) {
                        throw PineRuntimeException(cur.lineNum, "Invalid function signature: $t")
                    }
                    val fnName = sigClean.substring(0, openParen).trim()
                    val rawParams = sigClean.substring(openParen + 1, closeParen)
                    val params = if (rawParams.isBlank()) emptyList() else {
                        PineInterpreter.splitTopLevelStatic(rawParams).map { p ->
                            val eq = p.indexOf('=')
                            val head = (if (eq >= 0) p.substring(0, eq) else p).trim()
                            val def = if (eq >= 0) p.substring(eq + 1).trim() else null
                            val tokens = head.split(WS_REGEX).filter { it.isNotBlank() }
                            val pName = tokens.last()
                            val pType = if (tokens.size >= 2) tokens.dropLast(1).joinToString(" ") else null
                            ParamDef(pType, pName, def, def?.let { exprCompiler.compile(it) })
                        }
                    }
                    val receiverType = if (isMethod) params.firstOrNull()?.typeHint else null
                    val inlineBody = t.substring(arrowIdx + 2).trim()
                    val body = if (inlineBody.isNotEmpty()) {
                        idx++
                        listOf(parseSingleLineStmt(cur.lineNum, inlineBody, exprCompiler))
                    } else {
                        idx++
                        val childIndent = lines.getOrNull(idx)?.takeIf { it.indent > cur.indent }?.indent
                        if (childIndent == null) {
                            emptyList()
                        } else {
                            val (bStmts, nextIdx) = parseBlock(lines, idx, childIndent, types, functions, exprCompiler)
                            idx = nextIdx
                            bStmts
                        }
                    }
                    val fnDecl = FuncDecl(cur.lineNum, fnName, receiverType, params, body)
                    functions[fnName] = fnDecl
                    stmts.add(fnDecl)
                }

                t.startsWith("if ") || isIfAssignment(t) -> {
                    val assignPrefix = extractIfAssignTarget(t)
                    val condStr = if (assignPrefix != null) {
                        t.substringAfter("if ").trim()
                    } else {
                        t.removePrefix("if ").trim()
                    }
                    val branches = mutableListOf<IfBranch>()
                    idx++
                    val (firstBody, afterFirst) = readChildBlock(lines, idx, cur.indent, types, functions, exprCompiler)
                    idx = afterFirst
                    branches.add(IfBranch(condStr, firstBody, exprCompiler.compile(condStr)))

                    while (idx < lines.size && lines[idx].indent == cur.indent) {
                        val nextText = lines[idx].text
                        if (nextText.startsWith("else if ")) {
                            val ec = nextText.removePrefix("else if ").trim()
                            idx++
                            val (b, nextIdx) = readChildBlock(lines, idx, cur.indent, types, functions, exprCompiler)
                            idx = nextIdx
                            branches.add(IfBranch(ec, b, exprCompiler.compile(ec)))
                        } else if (nextText == "else" || nextText.startsWith("else ")) {
                            val inlineElse = nextText.removePrefix("else").trim()
                            idx++
                            if (inlineElse.isNotEmpty()) {
                                branches.add(IfBranch(null, listOf(parseSingleLineStmt(lines[idx - 1].lineNum, inlineElse, exprCompiler)), null))
                            } else {
                                val (b, nextIdx) = readChildBlock(lines, idx, cur.indent, types, functions, exprCompiler)
                                idx = nextIdx
                                branches.add(IfBranch(null, b, null))
                            }
                            break
                        } else {
                            break
                        }
                    }
                    if (assignPrefix != null) {
                        val finalBranches = branches.map { br ->
                            val rewritten = rewriteTailAsAssign(assignPrefix, br.body, exprCompiler)
                            br.copy(body = rewritten)
                        }
                        stmts.add(IfStmt(cur.lineNum, finalBranches))
                    } else {
                        stmts.add(IfStmt(cur.lineNum, branches))
                    }
                }

                t.startsWith("for ") -> {
                    val spec = t.removePrefix("for ").trim()
                    idx++
                    val (body, nextIdx) = readChildBlock(lines, idx, cur.indent, types, functions, exprCompiler)
                    idx = nextIdx
                    val inPos = findWord(spec, "in")
                    if (inPos > 0) {
                        val lhs = spec.substring(0, inPos).trim()
                        val coll = spec.substring(inPos + 2).trim()
                        val collP = exprCompiler.compile(coll)
                        if (lhs.startsWith("[") && lhs.endsWith("]")) {
                            val parts = PineInterpreter.splitTopLevelStatic(lhs.removePrefix("[").removeSuffix("]"))
                            stmts.add(
                                ForInStmt(
                                    cur.lineNum,
                                    parts.getOrNull(0)?.trim(),
                                    parts.getOrNull(1)?.trim() ?: "_item",
                                    coll,
                                    body,
                                    collP
                                )
                            )
                        } else {
                            stmts.add(ForInStmt(cur.lineNum, null, lhs.split(" ").last(), coll, body, collP))
                        }
                    } else {
                        val eq = spec.indexOf('=')
                        val toPos = findWord(spec, "to")
                        if (eq <= 0 || toPos <= eq) {
                            throw PineRuntimeException(cur.lineNum, "Invalid 'for' syntax: $t")
                        }
                        val varName = spec.substring(0, eq).trim().split(" ").last()
                        val startExpr = spec.substring(eq + 1, toPos).trim()
                        val rest = spec.substring(toPos + 2).trim()
                        val byPos = findWord(rest, "by")
                        val endExpr = if (byPos > 0) rest.substring(0, byPos).trim() else rest
                        val stepExpr = if (byPos > 0) rest.substring(byPos + 2).trim() else null
                        stmts.add(
                            ForRangeStmt(
                                cur.lineNum,
                                varName,
                                startExpr,
                                endExpr,
                                stepExpr,
                                body,
                                exprCompiler.compile(startExpr),
                                exprCompiler.compile(endExpr),
                                stepExpr?.let { exprCompiler.compile(it) }
                            )
                        )
                    }
                }

                t.startsWith("while ") -> {
                    val cond = t.removePrefix("while ").trim()
                    idx++
                    val (body, nextIdx) = readChildBlock(lines, idx, cur.indent, types, functions, exprCompiler)
                    idx = nextIdx
                    stmts.add(WhileStmt(cur.lineNum, cond, body, exprCompiler.compile(cond)))
                }

                t == "break" -> {
                    stmts.add(BreakStmt(cur.lineNum))
                    idx++
                }

                t == "continue" -> {
                    stmts.add(ContinueStmt(cur.lineNum))
                    idx++
                }

                else -> {
                    stmts.add(parseSingleLineStmt(cur.lineNum, t, exprCompiler))
                    idx++
                }
            }
        }
        return stmts to idx
    }

    private fun readChildBlock(
        lines: List<RawLine>,
        idx: Int,
        parentIndent: Int,
        types: MutableMap<String, TypeDecl>,
        functions: MutableMap<String, FuncDecl>,
        exprCompiler: PineExprCompiler
    ): Pair<List<Stmt>, Int> {
        val next = lines.getOrNull(idx) ?: return emptyList<Stmt>() to idx
        if (next.indent <= parentIndent) return emptyList<Stmt>() to idx
        return parseBlock(lines, idx, next.indent, types, functions, exprCompiler)
    }

    private fun parseSingleLineStmt(lineNum: Int, t: String, exprCompiler: PineExprCompiler): Stmt {
        val assign = findTopLevelAssignOp(t)
        if (assign != null) {
            val lhsRaw = t.substring(0, assign.pos).trim()
            val rhs = t.substring(assign.pos + assign.op.length).trim()
            if (lhsRaw.startsWith("[") && lhsRaw.endsWith("]")) {
                val vars = PineInterpreter.splitTopLevelStatic(lhsRaw.removePrefix("[").removeSuffix("]"))
                    .map { it.trim().split(WS_REGEX).last() }
                return TupleAssignStmt(lineNum, vars, rhs, exprCompiler.compile(rhs))
            }
            val dotIdx = lhsRaw.lastIndexOf('.')
            if (dotIdx > 0 && assign.op != "=" && !lhsRaw.contains(" ")) {
                val obj = lhsRaw.substring(0, dotIdx).trim()
                val field = lhsRaw.substring(dotIdx + 1).trim()
                return FieldAssignStmt(lineNum, obj, field, assign.op, rhs, exprCompiler.compile(obj), exprCompiler.compile(rhs))
            }
            val isVar = lhsRaw.startsWith("var ") || lhsRaw.startsWith("varip ")
            val cleanLhs = lhsRaw.removePrefix("varip ").removePrefix("var ").trim()
            val varName = cleanLhs.split(WS_REGEX).last()
            val isInputCall = rhs.startsWith("input.")
            val isInputColorCall = rhs.startsWith("input.color(")
            return AssignStmt(
                lineNum = lineNum,
                isVar = isVar,
                isReassign = assign.op != "=",
                varName = varName,
                op = assign.op,
                rhs = rhs,
                rhsPExpr = if (isInputCall) null else exprCompiler.compile(rhs),
                isInputCall = isInputCall,
                isInputColorCall = isInputColorCall
            )
        }
        return ExprStmt(lineNum, t, exprCompiler.compile(t))
    }

    private data class AssignMatch(val pos: Int, val op: String, val isVar: Boolean, val varName: String, val opLen: Int)

    private fun rewriteTailAsAssign(assign: AssignMatch, body: List<Stmt>, exprCompiler: PineExprCompiler): List<Stmt> {
        if (body.isEmpty()) return body
        val last = body.last()
        return if (last is ExprStmt) {
            body.dropLast(1) + AssignStmt(
                lineNum = last.lineNum,
                isVar = assign.isVar,
                isReassign = assign.op != "=",
                varName = assign.varName,
                op = assign.op,
                rhs = last.expr,
                rhsPExpr = last.pExpr ?: exprCompiler.compile(last.expr)
            )
        } else body
    }

    private fun isIfAssignment(t: String): Boolean = extractIfAssignTarget(t) != null

    private fun extractIfAssignTarget(t: String): AssignMatch? {
        val assign = findTopLevelAssignOp(t) ?: return null
        val rhs = t.substring(assign.pos + assign.op.length).trim()
        if (!rhs.startsWith("if ")) return null
        val lhsRaw = t.substring(0, assign.pos).trim()
        val isVar = lhsRaw.startsWith("var ") || lhsRaw.startsWith("varip ")
        val varName = lhsRaw.removePrefix("varip ").removePrefix("var ").trim().split(WS_REGEX).last()
        return AssignMatch(assign.pos, assign.op, isVar, varName, assign.op.length)
    }

    // ── Execution Engine ─────────────────────────────────────────────────────

    fun evaluate(
        scriptId: String,
        source: String,
        candles: List<Candle>,
        h1Candles: List<Candle> = emptyList(),
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        overridesJson: String,
        fallbackTitle: String? = null,
        series: CandleSeriesSnapshot? = null,
        isCancelled: (() -> Boolean)? = null
    ): IndicatorRenderModel {
        val program = getOrCompile(source)
        val resolvedTitle = program.title
            .takeIf { it.isNotBlank() && it != "Custom Pine v6" }
            ?: fallbackTitle?.takeIf { it.isNotBlank() }
            ?: "Custom Pine v6"
        val diagnostics = program.parseErrors.toMutableList()
        if (diagnostics.any { it.severity == DiagnosticSeverity.ERROR } || candles.isEmpty()) {
            return IndicatorRenderModel(
                scriptId = scriptId,
                scriptTitle = resolvedTitle,
                diagnostics = diagnostics
            )
        }

        val overrides = PineInterpreter.parseOverridesStatic(overridesJson)
        val executor = RuntimeSession(
            program = program,
            candles = candles,
            h1Candles = h1Candles,
            symbolMeta = symbolMeta,
            timeframe = timeframe,
            overrides = overrides,
            sharedSeries = series?.takeIf { it.size == candles.size },
            isCancelled = isCancelled
        )
        return executor.run(scriptId, diagnostics, resolvedTitle)
    }

    private class StatefulTaTracker(initialCap: Int = 64) {
        val inputs = DoubleRingBuffer(initialCap)
        var emaVal: Double = Double.NaN
        var rmaVal: Double = Double.NaN
        var prevA: Double = Double.NaN
        var prevB: Double = Double.NaN
        var avgGain: Double = Double.NaN
        var avgLoss: Double = Double.NaN
        var prevRsiSrc: Double = Double.NaN
        var barsSinceCounter: Int = -1
        var lastTrueValue: Double = Double.NaN
        var atrRma: Double = Double.NaN
        var prevCloseForAtr: Double = Double.NaN
        var stUpper: Double = Double.NaN
        var stLower: Double = Double.NaN
        var stDir: Double = 1.0
        var prevHigh: Double = Double.NaN
        var prevLow: Double = Double.NaN

        fun pushInput(v: Double, cap: Int) {
            inputs.push(v, cap)
        }
    }

    private class ScopeFrame(
        val locals: MutableMap<String, PVal> = hashMapOf(),
        val varInitialized: MutableSet<String> = hashSetOf(),
        val parent: ScopeFrame? = null
    ) {
        fun get(name: String): PVal? {
            locals[name]?.let { return it }
            return parent?.get(name)
        }

        fun setLocal(name: String, value: PVal) {
            locals[name] = value
        }

        fun assignExistingOrLocal(name: String, value: PVal) {
            if (name in locals || parent == null) {
                locals[name] = value
            } else if (parent.containsKey(name)) {
                parent.assignExistingOrLocal(name, value)
            } else {
                locals[name] = value
            }
        }

        private fun containsKey(name: String): Boolean =
            name in locals || (parent?.containsKey(name) == true)
    }

    private class RuntimeSession(
        val program: CompiledProgram,
        val candles: List<Candle>,
        val h1Candles: List<Candle>,
        val symbolMeta: SymbolMeta,
        val timeframe: Timeframe,
        val overrides: Map<String, String>,
        sharedSeries: CandleSeriesSnapshot? = null,
        val isCancelled: (() -> Boolean)? = null
    ) {
        val n = candles.size
        private val seriesSnap = sharedSeries ?: CandleSeriesSnapshot.fromCandles(candles)
        val timeArr = seriesSnap.timeMs
        val openArr = seriesSnap.open
        val highArr = seriesSnap.high
        val lowArr = seriesSnap.low
        val closeArr = seriesSnap.close
        val volArr = seriesSnap.volume
        val hl2Arr: DoubleArray by lazy(LazyThreadSafetyMode.NONE) {
            DoubleArray(n) { (highArr[it] + lowArr[it]) * 0.5 }
        }
        val hlc3Arr: DoubleArray by lazy(LazyThreadSafetyMode.NONE) {
            DoubleArray(n) { (highArr[it] + lowArr[it] + closeArr[it]) / 3.0 }
        }
        val ohlc4Arr: DoubleArray by lazy(LazyThreadSafetyMode.NONE) {
            DoubleArray(n) { (openArr[it] + highArr[it] + lowArr[it] + closeArr[it]) * 0.25 }
        }

        val seriesHistory = hashMapOf<String, DoubleArray>()
        val topScope = ScopeFrame()
        val dynLines = mutableListOf<DynLine>()
        val dynBoxes = mutableListOf<DynBox>()
        val dynLabels = mutableListOf<DynLabel>()
        val dynTables = mutableListOf<DynTable>()
        val plots = linkedMapOf<String, PlotCollector>()
        val alerts = mutableListOf<PineAlertTrigger>()
        val logs = mutableListOf<PineLogEntry>()
        val taSlots = arrayOfNulls<StatefulTaTracker>(program.callSiteCount.coerceAtLeast(1))
        val taTrackers = hashMapOf<String, StatefulTaTracker>()
        val securitySlotCache = arrayOfNulls<List<DoubleArray>>(program.callSiteCount.coerceAtLeast(1))
        val securityCache = hashMapOf<String, List<DoubleArray>>()
        private val dynamicExprCompiler = PineExprCompiler(startCallId = program.callSiteCount)
        private val dynamicExprCache = hashMapOf<String, PExpr>()
        private val plotSlotCache = arrayOfNulls<PlotCollector>(program.callSiteCount.coerceAtLeast(1))

        var currentBar = 0
        var callDepth = 0

        // Strategy Backtest Engine State
        var cashEquity = program.initialCapital
        var posSize = 0.0
        var posAvgPrice = 0.0
        var openEntryId = ""
        var pendingSlPrice = Double.NaN
        var pendingTpPrice = Double.NaN
        var totalTrades = 0
        var winningTrades = 0
        var losingTrades = 0
        var grossProfit = 0.0
        var grossLoss = 0.0
        var peakEquity = program.initialCapital
        var maxDrawdownPct = 0.0
        val strategyMarkers = mutableListOf<StrategyTradeMarker>()

        private fun currentEquity(price: Double): Double =
            cashEquity + if (posSize != 0.0) posSize * (price - posAvgPrice) else 0.0

        private fun closeCurrentPosition(exitPrice: Double, exitLabel: String) {
            if (posSize == 0.0) return
            val dir = if (posSize > 0.0) "LONG" else "SHORT"
            val pnl = posSize * (exitPrice - posAvgPrice)
            val notional = abs(posSize) * posAvgPrice
            val pnlPct = if (notional > 1e-12) (pnl / notional) * 100.0 else 0.0
            cashEquity += pnl
            totalTrades++
            if (pnl >= 0.0) {
                winningTrades++
                grossProfit += pnl
            } else {
                losingTrades++
                grossLoss += abs(pnl)
            }
            strategyMarkers.add(
                StrategyTradeMarker(
                    barIndex = currentBar,
                    price = exitPrice,
                    direction = dir,
                    isEntry = false,
                    label = exitLabel.ifBlank { "Exit" },
                    pnlUsd = pnl,
                    pnlPct = pnlPct
                )
            )
            val exitColor = if (pnl >= 0.0) Color(0xFF00E676) else Color(0xFFFF3B69)
            val sign = if (pnl >= 0.0) "+" else ""
            dynLabels.add(
                DynLabel(
                    x = currentBar,
                    y = if (posSize > 0.0) highArr[currentBar] else lowArr[currentBar],
                    text = "$exitLabel $sign${"%.1f".format(java.util.Locale.US, pnlPct)}%",
                    style = if (posSize > 0.0) PineLabelStyle.LABEL_DOWN else PineLabelStyle.LABEL_UP,
                    bgColor = exitColor,
                    textColor = Color(0xFF090B10),
                    size = PineTextSize.TINY,
                    forceOverlay = true
                )
            )
            posSize = 0.0
            posAvgPrice = 0.0
            openEntryId = ""
            pendingSlPrice = Double.NaN
            pendingTpPrice = Double.NaN
        }

        private fun checkIntraBarExits(barIdx: Int) {
            if (posSize == 0.0) return
            val hi = highArr[barIdx]
            val lo = lowArr[barIdx]
            if (posSize > 0.0) {
                if (!pendingSlPrice.isNaN() && lo <= pendingSlPrice) {
                    closeCurrentPosition(pendingSlPrice, "SL")
                } else if (!pendingTpPrice.isNaN() && hi >= pendingTpPrice) {
                    closeCurrentPosition(pendingTpPrice, "TP")
                }
            } else {
                if (!pendingSlPrice.isNaN() && hi >= pendingSlPrice) {
                    closeCurrentPosition(pendingSlPrice, "SL")
                } else if (!pendingTpPrice.isNaN() && lo <= pendingTpPrice) {
                    closeCurrentPosition(pendingTpPrice, "TP")
                }
            }
        }

        fun run(
            scriptId: String,
            diagnostics: MutableList<PineDiagnostic>,
            resolvedTitle: String = program.title
        ): IndicatorRenderModel {
            try {
                for (barIdx in 0 until n) {
                    if ((barIdx and 63) == 0 && isCancelled?.invoke() == true) {
                        throw CancellationException("Pine indicator evaluation cancelled")
                    }
                    currentBar = barIdx
                    checkIntraBarExits(barIdx)
                    execBlock(program.statements, topScope)
                    val eq = currentEquity(closeArr[barIdx])
                    if (eq > peakEquity) peakEquity = eq
                    if (peakEquity > 1e-12) {
                        val dd = ((peakEquity - eq) / peakEquity) * 100.0
                        if (dd > maxDrawdownPct) maxDrawdownPct = dd
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: PineRuntimeException) {
                diagnostics.add(PineDiagnostic(e.lineNum, e.message ?: "Pine v6 runtime error", DiagnosticSeverity.ERROR))
            } catch (e: Exception) {
                diagnostics.add(PineDiagnostic(1, e.message ?: "Pine v6 execution error", DiagnosticSeverity.ERROR))
            }

            val overlayPlots = mutableListOf<PlotSeries>()
            val subpanePlots = mutableListOf<PlotSeries>()
            plots.values.forEach { pc ->
                val ps = PlotSeries(
                    id = pc.id,
                    title = pc.title,
                    values = pc.values,
                    colors = if (pc.colors.any { it != null }) pc.colors else null,
                    defaultColor = pc.defaultColor,
                    lineWidth = pc.lineWidth,
                    forceOverlay = pc.forceOverlay,
                    style = pc.style
                )
                if (pc.forceOverlay) overlayPlots.add(ps) else subpanePlots.add(ps)
            }

            val finalLines = dynLines.filter { !it.deleted }.takeLast(MAX_DYNAMIC_OBJECTS).map {
                PineLine(it.x1, it.y1, it.x2, it.y2, it.color, it.width, it.style, it.forceOverlay)
            }
            val finalBoxes = dynBoxes.filter { !it.deleted }.takeLast(MAX_DYNAMIC_OBJECTS).map {
                val rBar = if (it.extendRight) max(it.right, n + 10) else it.right
                PineBox(it.left, it.top, rBar, it.bottom, it.borderColor, it.bgColor, it.borderWidth, it.forceOverlay)
            }
            val finalLabels = dynLabels.filter { !it.deleted }.takeLast(MAX_DYNAMIC_OBJECTS).map {
                PineLabel(it.x, it.y, it.text, it.style, it.bgColor, it.textColor, it.size, it.forceOverlay)
            }
            val finalTables = dynTables.filter { !it.deleted && it.cells.isNotEmpty() }.takeLast(4).map {
                PineTable(
                    position = it.position,
                    rows = it.rows,
                    cols = it.cols,
                    bgColor = it.bgColor,
                    borderColor = it.borderColor,
                    borderWidth = it.borderWidth,
                    cells = it.cells.values.toList()
                )
            }

            val strategySummary = if (program.isStrategy || totalTrades > 0 || strategyMarkers.isNotEmpty()) {
                val finalEquity = if (totalTrades > 0) {
                    cashEquity
                } else {
                    currentEquity(closeArr.lastOrNull() ?: 0.0)
                }
                val netProfit = finalEquity - program.initialCapital
                val netProfitPct = if (program.initialCapital > 1e-12) (netProfit / program.initialCapital) * 100.0 else 0.0
                val winRatePct = if (totalTrades > 0) (winningTrades.toDouble() / totalTrades.toDouble()) * 100.0 else 0.0
                val profitFactor = when {
                    grossLoss > 1e-9 -> grossProfit / grossLoss
                    grossProfit > 0.0 -> 99.99
                    else -> 0.0
                }
                StrategyBacktestSummary(
                    initialCapital = program.initialCapital,
                    netProfit = netProfit,
                    netProfitPct = netProfitPct,
                    winRatePct = winRatePct,
                    profitFactor = profitFactor,
                    maxDrawdownPct = maxDrawdownPct,
                    totalTrades = totalTrades,
                    winningTrades = winningTrades,
                    losingTrades = losingTrades,
                    trades = strategyMarkers.toList()
                )
            } else {
                null
            }

            return IndicatorRenderModel(
                scriptId = scriptId,
                scriptTitle = resolvedTitle,
                overlayPlots = overlayPlots,
                subpanePlots = subpanePlots,
                lines = finalLines,
                boxes = finalBoxes,
                labels = finalLabels,
                tables = finalTables,
                alertTriggers = alerts,
                diagnostics = diagnostics,
                logs = logs,
                strategySummary = strategySummary,
                hasSubpane = subpanePlots.isNotEmpty()
            )
        }

        private fun execBlock(stmts: List<Stmt>, scope: ScopeFrame): PVal {
            var lastVal: PVal = PNa
            for (stmt in stmts) {
                lastVal = execStmt(stmt, scope)
            }
            return lastVal
        }

        private fun execStmt(stmt: Stmt, scope: ScopeFrame): PVal {
            when (stmt) {
                is TypeStmt, is FuncDecl -> return PNa
                is BreakStmt -> throw BreakSignal()
                is ContinueStmt -> throw ContinueSignal()
                is AssignStmt -> {
                    if (stmt.isVar && currentBar > 0 && stmt.varName in scope.varInitialized) {
                        val existing = scope.get(stmt.varName) ?: PNa
                        recordHistory(stmt.varName, existing, scope)
                        return existing
                    }
                    val inputDef = program.inputDefMap[stmt.varName]
                    val value = if (inputDef != null && !stmt.isReassign && stmt.isInputCall) {
                        val raw = overrides[stmt.varName] ?: inputDef.defaultValue
                        when (inputDef.type) {
                            is PineInputType.BoolInput -> PBool(raw.equals("true", true))
                            is PineInputType.IntInput, is PineInputType.FloatInput -> PNum(raw.toDoubleOrNull() ?: 0.0)
                            else -> PStr(raw)
                        }
                    } else if (inputDef == null && !stmt.isReassign && stmt.isInputColorCall) {
                        val args = PineInterpreter.extractParenArgsStatic(stmt.rhs)
                        val rawCol = overrides[stmt.varName] ?: args.firstOrNull().orEmpty()
                        PCol(resolveColor(rawCol, Color(0xFFCCFF00), scope))
                    } else {
                        val rhsVal = stmt.rhsPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                            ?: evalExpr(stmt.rhs, stmt.lineNum, scope)
                        when (stmt.op) {
                            "+=" -> binaryArith(scope.get(stmt.varName) ?: PNum(0.0), rhsVal, "+")
                            "-=" -> binaryArith(scope.get(stmt.varName) ?: PNum(0.0), rhsVal, "-")
                            "*=" -> binaryArith(scope.get(stmt.varName) ?: PNum(0.0), rhsVal, "*")
                            "/=" -> binaryArith(scope.get(stmt.varName) ?: PNum(0.0), rhsVal, "/")
                            else -> rhsVal
                        }
                    }
                    if (stmt.isVar) scope.varInitialized.add(stmt.varName)
                    if (stmt.isReassign) {
                        scope.assignExistingOrLocal(stmt.varName, value)
                    } else {
                        scope.setLocal(stmt.varName, value)
                    }
                    recordHistory(stmt.varName, value, scope)
                    return value
                }

                is FieldAssignStmt -> {
                    val obj = stmt.objPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                        ?: evalExpr(stmt.objExpr, stmt.lineNum, scope)
                    if (obj is PUdt) {
                        val rhsVal = stmt.rhsPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                            ?: evalExpr(stmt.rhs, stmt.lineNum, scope)
                        val nextVal = when (stmt.op) {
                            "+=" -> binaryArith(obj.fields[stmt.fieldName] ?: PNum(0.0), rhsVal, "+")
                            "-=" -> binaryArith(obj.fields[stmt.fieldName] ?: PNum(0.0), rhsVal, "-")
                            "*=" -> binaryArith(obj.fields[stmt.fieldName] ?: PNum(0.0), rhsVal, "*")
                            "/=" -> binaryArith(obj.fields[stmt.fieldName] ?: PNum(0.0), rhsVal, "/")
                            else -> rhsVal
                        }
                        obj.fields[stmt.fieldName] = nextVal
                        return nextVal
                    }
                    throw PineRuntimeException(stmt.lineNum, "Cannot assign field '${stmt.fieldName}' on non-object")
                }

                is TupleAssignStmt -> {
                    val res = stmt.rhsPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                        ?: evalExpr(stmt.rhs, stmt.lineNum, scope)
                    val items = when (res) {
                        is PTuple -> res.items
                        else -> listOf(res)
                    }
                    stmt.targets.forEachIndexed { idx, name ->
                        if (name.isNotBlank() && name != "_") {
                            val v = items.getOrElse(idx) { PNa }
                            scope.setLocal(name, v)
                            recordHistory(name, v, scope)
                        }
                    }
                    return res
                }

                is IfStmt -> {
                    for (br in stmt.branches) {
                        val condMet = if (br.condExpr == null) {
                            true
                        } else {
                            asBool(
                                br.condPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                                    ?: evalExpr(br.condExpr, stmt.lineNum, scope)
                            )
                        }
                        if (condMet) {
                            val child = ScopeFrame(parent = scope)
                            return execBlock(br.body, child)
                        }
                    }
                    return PNa
                }

                is ForRangeStmt -> {
                    val startV = asDouble(
                        stmt.startPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                            ?: evalExpr(stmt.startExpr, stmt.lineNum, scope)
                    ).roundToInt()
                    val endV = asDouble(
                        stmt.endPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                            ?: evalExpr(stmt.endExpr, stmt.lineNum, scope)
                    ).roundToInt()
                    val stepRaw = when {
                        stmt.stepPExpr != null -> asDouble(evalPExpr(stmt.stepPExpr, stmt.lineNum, scope)).roundToInt()
                        stmt.stepExpr != null -> asDouble(evalExpr(stmt.stepExpr, stmt.lineNum, scope)).roundToInt()
                        else -> null
                    }
                    val step = when {
                        stepRaw != null && stepRaw != 0 -> stepRaw
                        endV >= startV -> 1
                        else -> -1
                    }
                    var iters = 0
                    var i = startV
                    val child = ScopeFrame(parent = scope)
                    while ((step > 0 && i <= endV) || (step < 0 && i >= endV)) {
                        iters++
                        if (iters > MAX_LOOP_ITERS_PER_BAR) {
                            throw PineRuntimeException(stmt.lineNum, "Loop iteration limit exceeded (>$MAX_LOOP_ITERS_PER_BAR)")
                        }
                        child.setLocal(stmt.varName, PNum(i.toDouble()))
                        try {
                            execBlock(stmt.body, child)
                        } catch (_: BreakSignal) {
                            break
                        } catch (_: ContinueSignal) {
                            // continue loop
                        }
                        i += step
                    }
                    return PNa
                }

                is ForInStmt -> {
                    val coll = stmt.collPExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                        ?: evalExpr(stmt.collExpr, stmt.lineNum, scope)
                    val listItems: List<PVal> = when (coll) {
                        is PList -> coll.items.toList()
                        is PMap -> coll.entries.keys.map { PStr(it) }
                        else -> emptyList()
                    }
                    val child = ScopeFrame(parent = scope)
                    var iters = 0
                    for ((idx, item) in listItems.withIndex()) {
                        iters++
                        if (iters > MAX_LOOP_ITERS_PER_BAR) {
                            throw PineRuntimeException(stmt.lineNum, "Loop iteration limit exceeded")
                        }
                        if (stmt.indexVar != null) {
                            child.setLocal(stmt.indexVar, PNum(idx.toDouble()))
                        }
                        child.setLocal(stmt.itemVar, item)
                        try {
                            execBlock(stmt.body, child)
                        } catch (_: BreakSignal) {
                            break
                        } catch (_: ContinueSignal) {
                            // continue
                        }
                    }
                    return PNa
                }

                is WhileStmt -> {
                    var iters = 0
                    val child = ScopeFrame(parent = scope)
                    val condP = stmt.condPExpr
                    while (asBool(if (condP != null) evalPExpr(condP, stmt.lineNum, scope) else evalExpr(stmt.condExpr, stmt.lineNum, scope))) {
                        iters++
                        if (iters > MAX_LOOP_ITERS_PER_BAR) {
                            throw PineRuntimeException(stmt.lineNum, "while loop exceeded $MAX_LOOP_ITERS_PER_BAR iterations per bar")
                        }
                        try {
                            execBlock(stmt.body, child)
                        } catch (_: BreakSignal) {
                            break
                        } catch (_: ContinueSignal) {
                            // continue
                        }
                    }
                    return PNa
                }

                is ExprStmt -> return stmt.pExpr?.let { evalPExpr(it, stmt.lineNum, scope) }
                    ?: evalExpr(stmt.expr, stmt.lineNum, scope)
            }
        }

        private fun recordHistory(name: String, v: PVal, scope: ScopeFrame) {
            if (scope !== topScope) return
            val num = when (v) {
                is PNum -> v.v
                is PBool -> if (v.v) 1.0 else 0.0
                is PNa -> Double.NaN
                else -> return
            }
            val arr = seriesHistory.getOrPut(name) { DoubleArray(n) { Double.NaN } }
            if (currentBar in arr.indices) arr[currentBar] = num
        }

        // ── Compiled Expression Evaluator (DegenView-style IR) ───────────────

        private fun evalExpr(rawExpr: String, lineNum: Int, scope: ScopeFrame): PVal {
            val compiled = dynamicExprCache.getOrPut(rawExpr) { dynamicExprCompiler.compile(rawExpr) }
            return evalPExpr(compiled, lineNum, scope)
        }

        private fun evalPExpr(expr: PExpr, lineNum: Int, scope: ScopeFrame): PVal = when (expr) {
            is PExpr.Lit -> expr.value
            is PExpr.ColorRef -> {
                expr.staticColor?.let { PCol(it) } ?: PCol(resolveColor(expr.raw, Color(0xFFCCFF00), scope))
            }
            is PExpr.Ident -> {
                if (expr.builtinKind != BUILTIN_NONE) {
                    evalBuiltinByKind(expr.builtinKind)
                } else {
                    scope.get(expr.name) ?: PStr(expr.name)
                }
            }
            is PExpr.Ternary -> {
                if (asBool(evalPExpr(expr.cond, lineNum, scope))) {
                    evalPExpr(expr.thenExpr, lineNum, scope)
                } else {
                    evalPExpr(expr.elseExpr, lineNum, scope)
                }
            }
            is PExpr.LogicalOr -> {
                if (asBool(evalPExpr(expr.left, lineNum, scope))) PBool(true)
                else PBool(asBool(evalPExpr(expr.right, lineNum, scope)))
            }
            is PExpr.LogicalAnd -> {
                if (!asBool(evalPExpr(expr.left, lineNum, scope))) PBool(false)
                else PBool(asBool(evalPExpr(expr.right, lineNum, scope)))
            }
            is PExpr.LogicalNot -> PBool(!asBool(evalPExpr(expr.inner, lineNum, scope)))
            is PExpr.TupleLit -> PTuple(expr.items.map { evalPExpr(it, lineNum, scope) })
            is PExpr.BinaryCmp -> compareValsCode(
                evalPExpr(expr.left, lineNum, scope),
                evalPExpr(expr.right, lineNum, scope),
                expr.op
            )
            is PExpr.BinaryArith -> binaryArithCode(
                evalPExpr(expr.left, lineNum, scope),
                evalPExpr(expr.right, lineNum, scope),
                expr.op
            )
            is PExpr.UnaryMinus -> PNum(-asDouble(evalPExpr(expr.inner, lineNum, scope)))
            is PExpr.SeriesIndex -> {
                val offD = asDouble(evalPExpr(expr.offsetExpr, lineNum, scope))
                val offset = if (offD.isNaN()) 0 else offD.toInt()
                getSeriesOffsetFast(expr.baseName, expr.baseBuiltinKind, offset, lineNum, scope)
            }
            is PExpr.FieldAccess -> {
                val obj = evalPExpr(expr.objExpr, lineNum, scope)
                if (obj is PUdt) obj.fields[expr.fieldName] ?: PNa else PNa
            }
            is PExpr.Call -> evalCallCompiled(expr, lineNum, scope)
        }

        private fun evalBuiltinByKind(kind: Int): PVal = when (kind) {
            BUILTIN_OPEN -> PNum(openArr[currentBar])
            BUILTIN_HIGH -> PNum(highArr[currentBar])
            BUILTIN_LOW -> PNum(lowArr[currentBar])
            BUILTIN_CLOSE -> PNum(closeArr[currentBar])
            BUILTIN_VOLUME -> PNum(volArr[currentBar])
            BUILTIN_HL2 -> PNum(hl2Arr[currentBar])
            BUILTIN_HLC3 -> PNum(hlc3Arr[currentBar])
            BUILTIN_OHLC4 -> PNum(ohlc4Arr[currentBar])
            BUILTIN_TIME -> PNum(timeArr[currentBar].toDouble())
            BUILTIN_BAR_INDEX -> PNum(currentBar.toDouble())
            BUILTIN_LAST_BAR_INDEX -> PNum((n - 1).toDouble())
            BUILTIN_BARSTATE_ISFIRST -> PBool(currentBar == 0)
            BUILTIN_BARSTATE_ISLAST -> PBool(currentBar == n - 1)
            BUILTIN_BARSTATE_ISCONFIRMED -> PBool(true)
            BUILTIN_SYMINFO_TICKER -> PStr(symbolMeta.symbol)
            BUILTIN_SYMINFO_MINTICK -> PNum(symbolMeta.minTick)
            BUILTIN_TF_MULTIPLIER -> PNum(timeframe.minutes.toDouble())
            BUILTIN_TF_PERIOD -> PStr(timeframe.code)
            BUILTIN_TF_ISINTRADAY -> PBool(timeframe.minutes < 1440)
            BUILTIN_STRAT_POS_SIZE -> PNum(posSize)
            BUILTIN_STRAT_POS_AVG_PRICE -> if (posSize == 0.0) PNa else PNum(posAvgPrice)
            BUILTIN_STRAT_EQUITY -> PNum(currentEquity(closeArr[currentBar]))
            BUILTIN_STRAT_NETPROFIT -> PNum(cashEquity - program.initialCapital)
            BUILTIN_STRAT_CLOSED -> PNum(totalTrades.toDouble())
            BUILTIN_STRAT_WIN -> PNum(winningTrades.toDouble())
            BUILTIN_STRAT_LOSS -> PNum(losingTrades.toDouble())
            BUILTIN_LINE_ALL -> PList(dynLines.filter { !it.deleted }.mapIndexed { idx, _ -> PNum(idx.toDouble()) }.toMutableList())
            BUILTIN_BOX_ALL -> PList(dynBoxes.filter { !it.deleted }.mapIndexed { idx, _ -> PNum(idx.toDouble()) }.toMutableList())
            BUILTIN_LABEL_ALL -> PList(dynLabels.filter { !it.deleted }.mapIndexed { idx, _ -> PNum(idx.toDouble()) }.toMutableList())
            else -> PNa
        }

        private fun getSeriesOffsetFast(
            base: String,
            builtinKind: Int,
            offset: Int,
            lineNum: Int,
            scope: ScopeFrame
        ): PVal {
            if (offset < 0) return PNa
            val idx = currentBar - offset
            if (builtinKind != BUILTIN_NONE) {
                return when (builtinKind) {
                    BUILTIN_OPEN -> if (idx in openArr.indices) PNum(openArr[idx]) else PNa
                    BUILTIN_HIGH -> if (idx in highArr.indices) PNum(highArr[idx]) else PNa
                    BUILTIN_LOW -> if (idx in lowArr.indices) PNum(lowArr[idx]) else PNa
                    BUILTIN_CLOSE -> if (idx in closeArr.indices) PNum(closeArr[idx]) else PNa
                    BUILTIN_VOLUME -> if (idx in volArr.indices) PNum(volArr[idx]) else PNa
                    BUILTIN_HL2 -> if (idx in hl2Arr.indices) PNum(hl2Arr[idx]) else PNa
                    BUILTIN_HLC3 -> if (idx in hlc3Arr.indices) PNum(hlc3Arr[idx]) else PNa
                    BUILTIN_OHLC4 -> if (idx in ohlc4Arr.indices) PNum(ohlc4Arr[idx]) else PNa
                    BUILTIN_TIME -> if (idx in timeArr.indices) PNum(timeArr[idx].toDouble()) else PNa
                    BUILTIN_BAR_INDEX -> if (idx >= 0) PNum(idx.toDouble()) else PNa
                    else -> PNa
                }
            }
            val arr = seriesHistory[base]
            if (arr != null) {
                return if (idx in arr.indices && !arr[idx].isNaN()) PNum(arr[idx]) else PNa
            }
            val obj = scope.get(base)
            return if (obj is PList && offset in obj.items.indices) obj.items[offset]
            else if (offset == 0) evalExpr(base, lineNum, scope)
            else PNa
        }

        private fun getTaTracker(callId: Int, lineNum: Int, fullCallText: String): StatefulTaTracker {
            if (callId in taSlots.indices) {
                return taSlots[callId] ?: StatefulTaTracker().also { taSlots[callId] = it }
            }
            return taTrackers.getOrPut("${lineNum}_$fullCallText") { StatefulTaTracker() }
        }

        // ── Function & Built-in Calls ────────────────────────────────────────

        private fun evalCallCompiled(call: PExpr.Call, lineNum: Int, scope: ScopeFrame): PVal {
            val cleanTarget = call.cleanTarget

            // 1. User-defined type constructors: MyType.new(...)
            val newType = call.newTypeName
            if (newType != null) {
                val decl = program.types[newType]
                if (decl != null) {
                    val fields = linkedMapOf<String, PVal>()
                    var posIdx = 0
                    for (f in decl.fields) {
                        fields[f.name] = f.defaultPExpr?.let { evalPExpr(it, decl.lineNum, topScope) }
                            ?: f.defaultExpr?.let { evalExpr(it, decl.lineNum, topScope) }
                            ?: PNa
                    }
                    for (i in call.argExprs.indices) {
                        val key = call.namedKeys[i]
                        val v = evalPExpr(call.argExprs[i], lineNum, scope)
                        if (key != null) {
                            fields[key] = v
                        } else if (posIdx < decl.fields.size) {
                            fields[decl.fields[posIdx].name] = v
                            posIdx++
                        }
                    }
                    return PUdt(newType, fields)
                }
            }

            // 2. Method-call style `obj.method(...)` where `method` is a user method or collection op
            val recName = call.receiverName
            val methodName = call.methodName
            if (recName != null && methodName != null && call.callKind == CALL_KIND_OTHER) {
                val methodFn = program.functions[methodName]
                if (methodFn != null && methodFn.receiverType != null) {
                    val recVal = call.receiverExpr?.let { evalPExpr(it, lineNum, scope) }
                        ?: evalExpr(recName, lineNum, scope)
                    return invokeUserFunction(methodFn, listOf(recVal) + call.argExprs.map { evalPExpr(it, lineNum, scope) }, lineNum)
                }
                val recVal = scope.get(recName)
                if (recVal is PList) {
                    return evalArrayOp("array.$methodName", listOf(recVal) + call.argExprs.map { evalPExpr(it, lineNum, scope) }, lineNum)
                }
                if (recVal is PMatrix) {
                    return evalMatrixOp("matrix.$methodName", listOf(recVal) + call.argExprs.map { evalPExpr(it, lineNum, scope) }, lineNum)
                }
                if (recVal is PMap) {
                    return evalMapOp("map.$methodName", listOf(recVal) + call.argExprs.map { evalPExpr(it, lineNum, scope) })
                }
            }

            // 3. User-defined functions (`foo(...)`)
            if (call.callKind == CALL_KIND_OTHER) {
                program.functions[cleanTarget]?.let { fn ->
                    val evalArgs = call.argExprs.map { evalPExpr(it, lineNum, scope) }
                    return invokeUserFunction(fn, evalArgs, lineNum)
                }
                return PNa
            }

            // 4. Built-in Pine namespaces (integer switch dispatch — zero prefix checks)
            return when (call.callKind) {
                CALL_KIND_PLOT -> evalPlotCompiled(call, lineNum, scope)
                CALL_KIND_HLINE -> evalHline(call.rawArgs, lineNum, scope)
                CALL_KIND_PLOTSHAPE -> evalPlotShape(call.rawArgs, lineNum, scope)
                CALL_KIND_ALERTCOND -> evalAlertCondition(call.rawArgs, lineNum, scope)
                CALL_KIND_LOG -> {
                    val lvl = cleanTarget.substringAfter("log.").uppercase()
                    val msg = call.argExprs.firstOrNull()?.let { asString(evalPExpr(it, lineNum, scope)) }.orEmpty()
                    if (currentBar == n - 1) logs.add(PineLogEntry(lvl, msg, currentBar))
                    PNa
                }
                CALL_KIND_SECURITY -> evalRequestSecurity(call.rawArgs, lineNum, scope, call.fullText, call.callId, call.argExprs)
                CALL_KIND_ARRAY -> evalArrayOp(cleanTarget, call.argExprs.map { evalPExpr(it, lineNum, scope) }, lineNum)
                CALL_KIND_MATRIX -> evalMatrixOp(cleanTarget, call.argExprs.map { evalPExpr(it, lineNum, scope) }, lineNum)
                CALL_KIND_MAP -> evalMapOp(cleanTarget, call.argExprs.map { evalPExpr(it, lineNum, scope) })
                CALL_KIND_LINE -> evalLineOp(cleanTarget, call.rawArgs, lineNum, scope)
                CALL_KIND_BOX -> evalBoxOp(cleanTarget, call.rawArgs, lineNum, scope)
                CALL_KIND_LABEL -> evalLabelOp(cleanTarget, call.rawArgs, lineNum, scope)
                CALL_KIND_TABLE -> evalTableOp(cleanTarget, call.rawArgs, lineNum, scope)
                CALL_KIND_STRATEGY -> evalStrategyOp(cleanTarget, call.rawArgs, lineNum, scope)
                CALL_KIND_TA -> evalTaOpCompiled(call, lineNum, scope)
                CALL_KIND_MATH -> evalMathOpCompiled(cleanTarget, call.argExprs, lineNum, scope)
                CALL_KIND_STR -> evalStrOpCompiled(cleanTarget, call.argExprs, lineNum, scope)
                CALL_KIND_COLOR_CTOR -> PCol(resolveColor(call.fullText, Color(0xFFCCFF00), scope))
                CALL_KIND_NZ -> {
                    val v = call.argExprs.getOrNull(0)?.let { evalPExpr(it, lineNum, scope) } ?: PNa
                    val rep = call.argExprs.getOrNull(1)?.let { evalPExpr(it, lineNum, scope) } ?: PNum(0.0)
                    if (v is PNa || (v is PNum && v.v.isNaN())) rep else v
                }
                CALL_KIND_NA -> {
                    val v = call.argExprs.getOrNull(0)?.let { evalPExpr(it, lineNum, scope) } ?: PNa
                    PBool(v is PNa || (v is PNum && v.v.isNaN()))
                }
                CALL_KIND_INT -> {
                    val d = call.argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    if (d.isNaN()) PNa else PNum(d.toInt().toDouble())
                }
                CALL_KIND_FLOAT -> {
                    val d = call.argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    if (d.isNaN()) PNa else PNum(d)
                }
                CALL_KIND_FIXNAN -> {
                    val tracker = getTaTracker(call.callId, lineNum, call.fullText)
                    val d = call.argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    if (!d.isNaN()) tracker.lastTrueValue = d
                    if (tracker.lastTrueValue.isNaN()) PNa else PNum(tracker.lastTrueValue)
                }
                else -> PNa
            }
        }

        private fun invokeUserFunction(fn: FuncDecl, argVals: List<PVal>, callLine: Int): PVal {
            if (callDepth >= MAX_CALL_DEPTH) {
                throw PineRuntimeException(callLine, "Recursion depth limit exceeded in '${fn.name}()'")
            }
            callDepth++
            try {
                val frame = ScopeFrame(parent = topScope)
                fn.params.forEachIndexed { idx, param ->
                    val v = argVals.getOrNull(idx)
                        ?: param.defaultPExpr?.let { evalPExpr(it, fn.lineNum, frame) }
                        ?: param.defaultExpr?.let { evalExpr(it, fn.lineNum, frame) }
                        ?: PNa
                    frame.setLocal(param.name, v)
                }
                return execBlock(fn.body, frame)
            } finally {
                callDepth--
            }
        }

        // ── Plotting & Alerts ────────────────────────────────────────────────

        private fun evalPlotCompiled(call: PExpr.Call, lineNum: Int, scope: ScopeFrame): PVal {
            if (call.argExprs.isEmpty()) return PNa
            val v = asDouble(evalPExpr(call.argExprs[0], lineNum, scope))
            val cid = call.callId
            val collector = (if (cid in plotSlotCache.indices) plotSlotCache[cid] else null)
                ?: plots.getOrPut("plot_$lineNum") {
                    var title = "Plot ${plots.size + 1}"
                    var defColor = Color(0xFFCCFF00)
                    var width = 2
                    var forceOverlay = program.overlay
                    var style = PinePlotStyle.LINE
                    for (i in 1 until call.argExprs.size) {
                        val k = call.namedKeys[i] ?: continue
                        val av = call.rawArgs[i].substringAfter("=", "").trim()
                        when (k) {
                            "title" -> title = asString(evalPExpr(call.argExprs[i], lineNum, scope))
                            "color" -> defColor = resolveColor(av, defColor, scope)
                            "linewidth" -> width = asDouble(evalPExpr(call.argExprs[i], lineNum, scope)).takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(1, 5) ?: 2
                            "force_overlay" -> forceOverlay = av.equals("true", true)
                            "style" -> style = when {
                                av.contains("circles", true) -> PinePlotStyle.CIRCLES
                                av.contains("histogram", true) -> PinePlotStyle.HISTOGRAM
                                else -> PinePlotStyle.LINE
                            }
                        }
                    }
                    PlotCollector("plot_$lineNum", title, DoubleArray(n) { Double.NaN }, arrayOfNulls(n), defColor, width, style, forceOverlay)
                }.also { if (cid in plotSlotCache.indices) plotSlotCache[cid] = it }

            val cIdx = call.colorArgIndex
            if (currentBar in collector.values.indices) {
                collector.values[currentBar] = v
                if (cIdx >= 0) {
                    val ce = call.argExprs[cIdx]
                    val colVal = when {
                        ce is PExpr.ColorRef && ce.staticColor != null -> ce.staticColor
                        ce is PExpr.Lit && ce.value is PCol -> ce.value.v
                        else -> (evalPExpr(ce, lineNum, scope) as? PCol)?.v ?: collector.defaultColor
                    }
                    if (colVal != collector.defaultColor) collector.colors[currentBar] = colVal
                }
            }
            return PNa
        }

        private fun evalHline(args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (currentBar != 0 || args.isEmpty()) return PNa
            val price = asDouble(evalExpr(args[0], lineNum, scope))
            if (price.isNaN()) return PNa
            var title = "HLine ${plots.size + 1}"
            var color = Color(0xFF6B7488)
            var width = 1
            args.drop(1).forEach { arg ->
                val k = arg.substringBefore("=").trim()
                val v = arg.substringAfter("=", "").trim()
                when (k) {
                    "title" -> title = asString(evalExpr(v, lineNum, scope))
                    "color" -> color = resolveColor(v, color, scope)
                    "linewidth" -> width = asDouble(evalExpr(v, lineNum, scope)).takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(1, 5) ?: 1
                }
            }
            val key = "hline_$lineNum"
            plots[key] = PlotCollector(
                id = key,
                title = title,
                values = DoubleArray(n) { price },
                colors = arrayOfNulls(n),
                defaultColor = color,
                lineWidth = width,
                style = PinePlotStyle.CIRCLES,
                forceOverlay = program.overlay
            )
            return PNa
        }

        private fun evalPlotShape(args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (args.isEmpty()) return PNa
            val show = asBool(evalExpr(args[0], lineNum, scope))
            if (!show) return PNa
            var title = "Signal"
            var color = Color(0xFFCCFF00)
            var text = "•"
            var location = "abovebar"
            args.drop(1).forEach { arg ->
                val k = arg.substringBefore("=").trim()
                val v = arg.substringAfter("=", "").trim()
                when (k) {
                    "title" -> title = asString(evalExpr(v, lineNum, scope))
                    "text" -> text = asString(evalExpr(v, lineNum, scope))
                    "color" -> color = resolveColor(v, color, scope)
                    "location" -> location = v
                }
            }
            val isBelow = location.contains("below", true)
            dynLabels.add(
                DynLabel(
                    x = currentBar,
                    y = if (isBelow) lowArr[currentBar] else highArr[currentBar],
                    text = text.ifBlank { title },
                    style = if (isBelow) PineLabelStyle.LABEL_UP else PineLabelStyle.LABEL_DOWN,
                    bgColor = color,
                    textColor = Color.White,
                    size = PineTextSize.TINY,
                    forceOverlay = true
                )
            )
            return PNa
        }

        private fun evalAlertCondition(args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (currentBar != n - 1 || args.isEmpty()) return PNa
            val cond = asBool(evalExpr(args[0], lineNum, scope))
            if (cond) {
                val title = args.getOrNull(1)?.let { asString(evalExpr(it, lineNum, scope)) } ?: "Alert"
                val msg = args.getOrNull(2)?.let { asString(evalExpr(it, lineNum, scope)) } ?: title
                alerts.add(PineAlertTrigger(title, msg, currentBar, candles[currentBar].openTimeMs))
            }
            return PNa
        }

        // ── Strategy Execution (entry / close / exit) ────────────────────────

        private fun parseNamedOrPosArgs(args: List<String>): Pair<List<String>, Map<String, String>> {
            val positional = mutableListOf<String>()
            val named = linkedMapOf<String, String>()
            for (arg in args) {
                val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                if (eq > 0 && !arg.contains("==") && !arg.contains("!=") && !arg.contains(">=") && !arg.contains("<=")) {
                    named[arg.substring(0, eq).trim()] = arg.substring(eq + 1).trim()
                } else {
                    positional.add(arg.trim())
                }
            }
            return positional to named
        }

        private fun evalStrategyOp(fn: String, args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            val (posArgs, namedArgs) = parseNamedOrPosArgs(args)
            val whenExpr = namedArgs["when"]
            if (whenExpr != null && !asBool(evalExpr(whenExpr, lineNum, scope))) {
                return PNa
            }

            when (fn) {
                "strategy.entry" -> {
                    val idRaw = namedArgs["id"] ?: posArgs.getOrElse(0) { "\"Entry\"" }
                    val dirRaw = namedArgs["direction"] ?: posArgs.getOrElse(1) { "strategy.long" }
                    val id = asString(evalExpr(idRaw, lineNum, scope)).ifBlank { "Entry" }
                    val dirStr = asString(evalExpr(dirRaw, lineNum, scope)).uppercase()
                    val isLong = !dirStr.contains("SHORT")
                    val targetDir = if (isLong) "LONG" else "SHORT"

                    // Avoid duplicate pyramiding on same side
                    if ((isLong && posSize > 0.0) || (!isLong && posSize < 0.0)) {
                        return PNa
                    }
                    val fillPrice = closeArr[currentBar]
                    if (fillPrice <= 0.0 || fillPrice.isNaN()) return PNa

                    if (posSize != 0.0) {
                        closeCurrentPosition(fillPrice, "Rev")
                    }

                    val qtyExpr = namedArgs["qty"] ?: posArgs.getOrNull(2)
                    val explicitQty = qtyExpr?.let { asDouble(evalExpr(it, lineNum, scope)) }?.takeIf { !it.isNaN() && it > 0.0 }
                    val eq = currentEquity(fillPrice).coerceAtLeast(1.0)
                    val units = explicitQty ?: if (program.qtyTypeIsPercent) {
                        (eq * (program.defaultQtyValue / 100.0)) / fillPrice
                    } else {
                        program.defaultQtyValue
                    }

                    posSize = if (isLong) units else -units
                    posAvgPrice = fillPrice
                    openEntryId = id
                    pendingSlPrice = Double.NaN
                    pendingTpPrice = Double.NaN

                    strategyMarkers.add(
                        StrategyTradeMarker(
                            barIndex = currentBar,
                            price = fillPrice,
                            direction = targetDir,
                            isEntry = true,
                            label = id
                        )
                    )
                    dynLabels.add(
                        DynLabel(
                            x = currentBar,
                            y = if (isLong) lowArr[currentBar] else highArr[currentBar],
                            text = if (isLong) "▲ $id" else "▼ $id",
                            style = if (isLong) PineLabelStyle.LABEL_UP else PineLabelStyle.LABEL_DOWN,
                            bgColor = if (isLong) Color(0xFF00E676) else Color(0xFFFF3B69),
                            textColor = Color(0xFF090B10),
                            size = PineTextSize.TINY,
                            forceOverlay = true
                        )
                    )
                }

                "strategy.close" -> {
                    val idRaw = namedArgs["id"] ?: posArgs.getOrNull(0)
                    val targetId = idRaw?.let { asString(evalExpr(it, lineNum, scope)) }.orEmpty()
                    if (posSize != 0.0 && (targetId.isBlank() || targetId == openEntryId)) {
                        closeCurrentPosition(closeArr[currentBar], "Close")
                    }
                }

                "strategy.close_all" -> {
                    if (posSize != 0.0) {
                        closeCurrentPosition(closeArr[currentBar], "CloseAll")
                    }
                }

                "strategy.exit" -> {
                    if (posSize == 0.0) return PNa
                    val fromEntry = namedArgs["from_entry"]?.let { asString(evalExpr(it, lineNum, scope)) }
                    if (!fromEntry.isNullOrBlank() && fromEntry != openEntryId) return PNa

                    val limitExpr = namedArgs["limit"]
                    val stopExpr = namedArgs["stop"]
                    val profitExpr = namedArgs["profit"]
                    val lossExpr = namedArgs["loss"]

                    val tick = symbolMeta.minTick.coerceAtLeast(1e-6)
                    if (limitExpr != null) {
                        val lv = asDouble(evalExpr(limitExpr, lineNum, scope))
                        if (!lv.isNaN()) pendingTpPrice = lv
                    } else if (profitExpr != null) {
                        val pts = asDouble(evalExpr(profitExpr, lineNum, scope))
                        if (!pts.isNaN() && pts > 0.0) {
                            pendingTpPrice = if (posSize > 0.0) posAvgPrice + pts * tick else posAvgPrice - pts * tick
                        }
                    }

                    if (stopExpr != null) {
                        val sv = asDouble(evalExpr(stopExpr, lineNum, scope))
                        if (!sv.isNaN()) pendingSlPrice = sv
                    } else if (lossExpr != null) {
                        val pts = asDouble(evalExpr(lossExpr, lineNum, scope))
                        if (!pts.isNaN() && pts > 0.0) {
                            pendingSlPrice = if (posSize > 0.0) posAvgPrice - pts * tick else posAvgPrice + pts * tick
                        }
                    }
                }
            }
            return PNa
        }

        // ── Collections: array.*, matrix.*, map.* ────────────────────────────

        private fun evalArrayOp(fn: String, args: List<PVal>, lineNum: Int): PVal {
            when (fn) {
                "array.new", "array.new_float", "array.new_int", "array.new_bool",
                "array.new_string", "array.new_color", "array.new_line", "array.new_box", "array.new_label" -> {
                    val sz = args.getOrNull(0)?.let { asDouble(it).takeIf { d -> !d.isNaN() }?.roundToInt()?.coerceAtLeast(0) } ?: 0
                    val initVal = args.getOrNull(1) ?: PNa
                    val list = MutableList(sz) { initVal }
                    return PList(list)
                }
                "array.from" -> return PList(args.toMutableList())
            }
            val list = (args.firstOrNull() as? PList)?.items ?: return PNa
            return when (fn) {
                "array.size" -> PNum(list.size.toDouble())
                "array.push" -> {
                    if (args.size >= 2) list.add(args[1])
                    PNa
                }
                "array.pop" -> if (list.isNotEmpty()) list.removeAt(list.lastIndex) else PNa
                "array.shift" -> if (list.isNotEmpty()) list.removeAt(0) else PNa
                "array.unshift" -> {
                    if (args.size >= 2) list.add(0, args[1])
                    PNa
                }
                "array.clear" -> {
                    list.clear()
                    PNa
                }
                "array.get" -> {
                    val idx = args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: -1
                    if (idx in list.indices) list[idx] else throw PineRuntimeException(lineNum, "array.get index $idx out of bounds (size ${list.size})")
                }
                "array.set" -> {
                    val idx = args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: -1
                    if (idx in list.indices && args.size >= 3) list[idx] = args[2]
                    PNa
                }
                "array.insert" -> {
                    val idx = args.getOrNull(1)?.let { asDouble(it).roundToInt().coerceIn(0, list.size) } ?: 0
                    if (args.size >= 3) list.add(idx, args[2])
                    PNa
                }
                "array.remove" -> {
                    val idx = args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: -1
                    if (idx in list.indices) list.removeAt(idx) else PNa
                }
                "array.first" -> list.firstOrNull() ?: PNa
                "array.last" -> list.lastOrNull() ?: PNa
                "array.includes" -> {
                    val needle = args.getOrNull(1) ?: PNa
                    PBool(list.any { pvalEquals(it, needle) })
                }
                "array.indexof" -> {
                    val needle = args.getOrNull(1) ?: PNa
                    PNum(list.indexOfFirst { pvalEquals(it, needle) }.toDouble())
                }
                "array.copy" -> PList(list.toMutableList())
                "array.reverse" -> {
                    list.reverse()
                    PNa
                }
                "array.slice" -> {
                    val from = (args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: 0).coerceIn(0, list.size)
                    val to = (args.getOrNull(2)?.let { asDouble(it).roundToInt() } ?: list.size).coerceIn(from, list.size)
                    PList(list.subList(from, to).toMutableList())
                }
                "array.sort" -> {
                    val desc = args.getOrNull(1)?.let { asString(it).contains("desc", true) } == true
                    list.sortWith { a, b ->
                        val cmp = asDouble(a).compareTo(asDouble(b))
                        if (desc) -cmp else cmp
                    }
                    PNa
                }
                "array.sum" -> {
                    var sum = 0.0
                    list.forEach { val d = asDouble(it); if (!d.isNaN()) sum += d }
                    PNum(sum)
                }
                "array.avg" -> {
                    val nums = list.mapNotNull { val d = asDouble(it); if (d.isNaN()) null else d }
                    if (nums.isEmpty()) PNa else PNum(nums.sum() / nums.size)
                }
                "array.min" -> {
                    val nums = list.mapNotNull { val d = asDouble(it); if (d.isNaN()) null else d }
                    if (nums.isEmpty()) PNa else PNum(nums.min())
                }
                "array.max" -> {
                    val nums = list.mapNotNull { val d = asDouble(it); if (d.isNaN()) null else d }
                    if (nums.isEmpty()) PNa else PNum(nums.max())
                }
                "array.stdev" -> {
                    val nums = list.mapNotNull { val d = asDouble(it); if (d.isNaN()) null else d }
                    if (nums.isEmpty()) PNa else {
                        val mean = nums.average()
                        PNum(sqrt(nums.sumOf { (it - mean) * (it - mean) } / nums.size))
                    }
                }
                "array.join" -> {
                    val sep = args.getOrNull(1)?.let { asString(it) } ?: ","
                    PStr(list.joinToString(sep) { asString(it) })
                }
                else -> PNa
            }
        }

        private fun evalMatrixOp(fn: String, args: List<PVal>, lineNum: Int): PVal {
            if (fn == "matrix.new") {
                val r = (args.getOrNull(0)?.let { asDouble(it).roundToInt() } ?: 0).coerceAtLeast(0)
                val c = (args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: 0).coerceAtLeast(0)
                val init = args.getOrNull(2) ?: PNa
                val data = MutableList(r) { MutableList(c) { init } }
                return PMatrix(r, c, data)
            }
            val m = args.firstOrNull() as? PMatrix ?: return PNa
            return when (fn) {
                "matrix.rows" -> PNum(m.rows.toDouble())
                "matrix.columns" -> PNum(m.cols.toDouble())
                "matrix.get" -> {
                    val r = args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: -1
                    val c = args.getOrNull(2)?.let { asDouble(it).roundToInt() } ?: -1
                    if (r !in m.data.indices || c !in m.data[r].indices) {
                        throw PineRuntimeException(lineNum, "matrix.get($r, $c) out of bounds (${m.rows}x${m.cols})")
                    }
                    m.data[r][c]
                }
                "matrix.set" -> {
                    val r = args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: -1
                    val c = args.getOrNull(2)?.let { asDouble(it).roundToInt() } ?: -1
                    if (r in m.data.indices && c in m.data[r].indices && args.size >= 4) {
                        m.data[r][c] = args[3]
                    }
                    PNa
                }
                "matrix.fill" -> {
                    val v = args.getOrNull(1) ?: PNa
                    for (row in m.data) for (j in row.indices) row[j] = v
                    PNa
                }
                "matrix.add_row" -> {
                    val r = (args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: m.rows).coerceIn(0, m.rows)
                    val arrArg = args.getOrNull(2) as? PList
                    val row = MutableList(m.cols) { cIdx -> arrArg?.items?.getOrNull(cIdx) ?: PNa }
                    m.data.add(r, row)
                    m.rows = m.data.size
                    PNa
                }
                "matrix.remove_row" -> {
                    val r = (args.getOrNull(1)?.let { asDouble(it).roundToInt() } ?: (m.rows - 1))
                    if (r in m.data.indices) {
                        val rem = m.data.removeAt(r)
                        m.rows = m.data.size
                        PList(rem)
                    } else PNa
                }
                "matrix.copy" -> PMatrix(m.rows, m.cols, m.data.map { it.toMutableList() }.toMutableList())
                "matrix.transpose" -> {
                    val tData = MutableList(m.cols) { c -> MutableList(m.rows) { r -> m.data[r][c] } }
                    PMatrix(m.cols, m.rows, tData)
                }
                "matrix.sum" -> PNum(m.data.flatten().sumOf { d -> asDouble(d).takeIf { !it.isNaN() } ?: 0.0 })
                "matrix.avg" -> {
                    val nums = m.data.flatten().mapNotNull { asDouble(it).takeIf { d -> !d.isNaN() } }
                    if (nums.isEmpty()) PNa else PNum(nums.average())
                }
                "matrix.min" -> {
                    val nums = m.data.flatten().mapNotNull { asDouble(it).takeIf { d -> !d.isNaN() } }
                    if (nums.isEmpty()) PNa else PNum(nums.min())
                }
                "matrix.max" -> {
                    val nums = m.data.flatten().mapNotNull { asDouble(it).takeIf { d -> !d.isNaN() } }
                    if (nums.isEmpty()) PNa else PNum(nums.max())
                }
                else -> PNa
            }
        }

        private fun evalMapOp(fn: String, args: List<PVal>): PVal {
            if (fn == "map.new") return PMap(linkedMapOf())
            val map = (args.firstOrNull() as? PMap)?.entries ?: return PNa
            return when (fn) {
                "map.put" -> {
                    val k = args.getOrNull(1)?.let { asString(it) } ?: return PNa
                    val v = args.getOrNull(2) ?: PNa
                    map.put(k, v) ?: PNa
                }
                "map.get" -> map[args.getOrNull(1)?.let { asString(it) } ?: ""] ?: PNa
                "map.contains" -> PBool(map.containsKey(args.getOrNull(1)?.let { asString(it) } ?: ""))
                "map.remove" -> map.remove(args.getOrNull(1)?.let { asString(it) } ?: "") ?: PNa
                "map.clear" -> { map.clear(); PNa }
                "map.size" -> PNum(map.size.toDouble())
                "map.keys" -> PList(map.keys.map { PStr(it) }.toMutableList())
                "map.values" -> PList(map.values.toMutableList())
                else -> PNa
            }
        }

        // ── Dynamic Chart Objects: line.*, box.*, label.*, table.* ───────────

        private fun toChartBar(rawX: Double): Int {
            if (rawX.isNaN()) return currentBar
            return if (rawX > 1_000_000_000_000.0) {
                DrawingMath.timeToBarFloat(candles, rawX.toLong(), timeframe.ms).roundToInt()
            } else {
                rawX.roundToInt()
            }
        }

        private fun evalLineOp(fn: String, args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (fn == "line.new") {
                var x1 = currentBar; var y1 = closeArr[currentBar]
                var x2 = currentBar; var y2 = closeArr[currentBar]
                var col = Color(0xFF2962FF); var width = 1
                var style = PineLineStyle.SOLID; var ext = false
                val pos = mutableListOf<String>()
                args.forEach { arg ->
                    val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                    if (eq > 0 && !arg.contains("==")) {
                        val k = arg.substring(0, eq).trim()
                        val v = arg.substring(eq + 1).trim()
                        when (k) {
                            "x1" -> x1 = toChartBar(asDouble(evalExpr(v, lineNum, scope)))
                            "y1" -> y1 = asDouble(evalExpr(v, lineNum, scope))
                            "x2" -> x2 = toChartBar(asDouble(evalExpr(v, lineNum, scope)))
                            "y2" -> y2 = asDouble(evalExpr(v, lineNum, scope))
                            "color" -> col = resolveColor(v, col, scope)
                            "width" -> width = asDouble(evalExpr(v, lineNum, scope)).takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(1, 5) ?: 1
                            "style" -> style = parseLineStyle(v)
                            "extend" -> ext = v.contains("right", true) || v.contains("both", true)
                        }
                    } else pos.add(arg)
                }
                if (pos.size >= 4) {
                    x1 = toChartBar(asDouble(evalExpr(pos[0], lineNum, scope)))
                    y1 = asDouble(evalExpr(pos[1], lineNum, scope))
                    x2 = toChartBar(asDouble(evalExpr(pos[2], lineNum, scope)))
                    y2 = asDouble(evalExpr(pos[3], lineNum, scope))
                }
                if (ext) x2 = max(x2, n + 10)
                val obj = DynLine(x1, y1, x2, y2, col, width, style, ext, program.overlay)
                val id = dynLines.size
                dynLines.add(obj)
                return PUdt("_line", linkedMapOf("_id" to PNum(id.toDouble())))
            }
            val idUdt = args.firstOrNull()?.let { evalExpr(it, lineNum, scope) as? PUdt } ?: return PNa
            val idx = (idUdt.fields["_id"] as? PNum)?.v?.toInt() ?: return PNa
            val obj = dynLines.getOrNull(idx) ?: return PNa
            return when (fn) {
                "line.set_xy1" -> {
                    obj.x1 = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)))
                    obj.y1 = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)); PNa
                }
                "line.set_xy2" -> {
                    obj.x2 = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)))
                    obj.y2 = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)); PNa
                }
                "line.set_x1" -> { obj.x1 = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope))); PNa }
                "line.set_y1" -> { obj.y1 = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)); PNa }
                "line.set_x2" -> { obj.x2 = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope))); PNa }
                "line.set_y2" -> { obj.y2 = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)); PNa }
                "line.set_color" -> { obj.color = resolveColor(args.getOrElse(1) { "" }, obj.color, scope); PNa }
                "line.set_width" -> { obj.width = asDouble(evalExpr(args.getOrElse(1) { "1" }, lineNum, scope)).roundToInt().coerceIn(1, 5); PNa }
                "line.set_style" -> { obj.style = parseLineStyle(args.getOrElse(1) { "" }); PNa }
                "line.get_x1" -> PNum(obj.x1.toDouble())
                "line.get_y1" -> PNum(obj.y1)
                "line.get_x2" -> PNum(obj.x2.toDouble())
                "line.get_y2" -> PNum(obj.y2)
                "line.delete" -> { obj.deleted = true; PNa }
                else -> PNa
            }
        }

        private fun evalBoxOp(fn: String, args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (fn == "box.new") {
                var left = currentBar; var top = highArr[currentBar]
                var right = currentBar; var bottom = lowArr[currentBar]
                var borderCol = Color(0xFF2962FF)
                var bgCol = Color(0xFF2962FF).copy(alpha = 0.16f)
                var bw = 1; var ext = false
                val pos = mutableListOf<String>()
                args.forEach { arg ->
                    val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                    if (eq > 0 && !arg.contains("==")) {
                        val k = arg.substring(0, eq).trim()
                        val v = arg.substring(eq + 1).trim()
                        when (k) {
                            "left" -> left = toChartBar(asDouble(evalExpr(v, lineNum, scope)))
                            "top" -> top = asDouble(evalExpr(v, lineNum, scope))
                            "right" -> right = toChartBar(asDouble(evalExpr(v, lineNum, scope)))
                            "bottom" -> bottom = asDouble(evalExpr(v, lineNum, scope))
                            "border_color" -> borderCol = resolveColor(v, borderCol, scope)
                            "bgcolor" -> bgCol = resolveColor(v, bgCol, scope)
                            "border_width" -> bw = asDouble(evalExpr(v, lineNum, scope)).takeIf { !it.isNaN() }?.roundToInt()?.coerceIn(0, 5) ?: 1
                            "extend" -> ext = v.contains("right", true) || v.contains("both", true)
                        }
                    } else pos.add(arg)
                }
                if (pos.size >= 4) {
                    left = toChartBar(asDouble(evalExpr(pos[0], lineNum, scope)))
                    top = asDouble(evalExpr(pos[1], lineNum, scope))
                    right = toChartBar(asDouble(evalExpr(pos[2], lineNum, scope)))
                    bottom = asDouble(evalExpr(pos[3], lineNum, scope))
                }
                val id = dynBoxes.size
                dynBoxes.add(DynBox(left, top, right, bottom, borderCol, bgCol, bw, ext, program.overlay))
                return PUdt("_box", linkedMapOf("_id" to PNum(id.toDouble())))
            }
            val idUdt = args.firstOrNull()?.let { evalExpr(it, lineNum, scope) as? PUdt } ?: return PNa
            val idx = (idUdt.fields["_id"] as? PNum)?.v?.toInt() ?: return PNa
            val obj = dynBoxes.getOrNull(idx) ?: return PNa
            return when (fn) {
                "box.set_left" -> { obj.left = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope))); PNa }
                "box.set_top" -> { obj.top = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)); PNa }
                "box.set_right" -> { obj.right = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope))); PNa }
                "box.set_bottom" -> { obj.bottom = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)); PNa }
                "box.set_lefttop" -> {
                    obj.left = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)))
                    obj.top = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)); PNa
                }
                "box.set_rightbottom" -> {
                    obj.right = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)))
                    obj.bottom = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)); PNa
                }
                "box.set_bgcolor" -> { obj.bgColor = resolveColor(args.getOrElse(1) { "" }, obj.bgColor, scope); PNa }
                "box.set_border_color" -> { obj.borderColor = resolveColor(args.getOrElse(1) { "" }, obj.borderColor, scope); PNa }
                "box.get_left" -> PNum(obj.left.toDouble())
                "box.get_top" -> PNum(obj.top)
                "box.get_right" -> PNum(obj.right.toDouble())
                "box.get_bottom" -> PNum(obj.bottom)
                "box.delete" -> { obj.deleted = true; PNa }
                else -> PNa
            }
        }

        private fun evalLabelOp(fn: String, args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (fn == "label.new") {
                var x = currentBar; var y = Double.NaN
                var text = ""; var bg = Color(0xFF2962FF); var tc = Color.White
                var style = PineLabelStyle.LABEL_DOWN; var sz = PineTextSize.SMALL; var yloc = ""
                val pos = mutableListOf<String>()
                args.forEach { arg ->
                    val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                    if (eq > 0 && !arg.contains("==")) {
                        val k = arg.substring(0, eq).trim()
                        val v = arg.substring(eq + 1).trim()
                        when (k) {
                            "x" -> x = toChartBar(asDouble(evalExpr(v, lineNum, scope)))
                            "y" -> y = asDouble(evalExpr(v, lineNum, scope))
                            "text" -> text = asString(evalExpr(v, lineNum, scope))
                            "color" -> bg = resolveColor(v, bg, scope)
                            "textcolor" -> tc = resolveColor(v, tc, scope)
                            "style" -> style = parseLabelStyle(v)
                            "size" -> sz = parseTextSize(v)
                            "yloc" -> yloc = v
                        }
                    } else pos.add(arg)
                }
                if (pos.size >= 2) {
                    x = toChartBar(asDouble(evalExpr(pos[0], lineNum, scope)))
                    y = asDouble(evalExpr(pos[1], lineNum, scope))
                    if (pos.size >= 3) text = asString(evalExpr(pos[2], lineNum, scope))
                }
                if (y.isNaN()) {
                    y = when {
                        yloc.contains("below", true) || style == PineLabelStyle.LABEL_UP -> lowArr[x.coerceIn(0, n - 1)]
                        else -> highArr[x.coerceIn(0, n - 1)]
                    }
                }
                val id = dynLabels.size
                dynLabels.add(DynLabel(x, y, text, style, bg, tc, sz, program.overlay))
                return PUdt("_label", linkedMapOf("_id" to PNum(id.toDouble())))
            }
            val idUdt = args.firstOrNull()?.let { evalExpr(it, lineNum, scope) as? PUdt } ?: return PNa
            val idx = (idUdt.fields["_id"] as? PNum)?.v?.toInt() ?: return PNa
            val obj = dynLabels.getOrNull(idx) ?: return PNa
            return when (fn) {
                "label.set_xy" -> {
                    obj.x = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)))
                    obj.y = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)); PNa
                }
                "label.set_x" -> { obj.x = toChartBar(asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope))); PNa }
                "label.set_y" -> { obj.y = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)); PNa }
                "label.set_text" -> { obj.text = asString(evalExpr(args.getOrElse(1) { "\"\"" }, lineNum, scope)); PNa }
                "label.set_color" -> { obj.bgColor = resolveColor(args.getOrElse(1) { "" }, obj.bgColor, scope); PNa }
                "label.set_textcolor" -> { obj.textColor = resolveColor(args.getOrElse(1) { "" }, obj.textColor, scope); PNa }
                "label.get_x" -> PNum(obj.x.toDouble())
                "label.get_y" -> PNum(obj.y)
                "label.delete" -> { obj.deleted = true; PNa }
                else -> PNa
            }
        }

        private fun evalTableOp(fn: String, args: List<String>, lineNum: Int, scope: ScopeFrame): PVal {
            if (fn == "table.new") {
                var posEnum = PineTablePosition.TOP_RIGHT
                var cols = 2; var rows = 2
                var bg = Color(0xE6161B22); var borderCol = Color(0xFF333A4D); var bw = 1
                val posArgs = mutableListOf<String>()
                args.forEach { arg ->
                    val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                    if (eq > 0 && !arg.contains("==")) {
                        val k = arg.substring(0, eq).trim()
                        val v = arg.substring(eq + 1).trim()
                        when (k) {
                            "position" -> posEnum = parseTablePos(v)
                            "columns" -> cols = asDouble(evalExpr(v, lineNum, scope)).roundToInt().coerceIn(1, 12)
                            "rows" -> rows = asDouble(evalExpr(v, lineNum, scope)).roundToInt().coerceIn(1, 20)
                            "bgcolor" -> bg = resolveColor(v, bg, scope)
                            "border_color", "frame_color" -> borderCol = resolveColor(v, borderCol, scope)
                            "border_width", "frame_width" -> bw = asDouble(evalExpr(v, lineNum, scope)).roundToInt().coerceIn(0, 4)
                        }
                    } else posArgs.add(arg)
                }
                if (posArgs.size >= 3) {
                    posEnum = parseTablePos(posArgs[0])
                    cols = asDouble(evalExpr(posArgs[1], lineNum, scope)).roundToInt().coerceIn(1, 12)
                    rows = asDouble(evalExpr(posArgs[2], lineNum, scope)).roundToInt().coerceIn(1, 20)
                }
                val id = dynTables.size
                dynTables.add(DynTable(posEnum, rows, cols, bg, borderCol, bw))
                return PUdt("_table", linkedMapOf("_id" to PNum(id.toDouble())))
            }
            val idUdt = args.firstOrNull()?.let { evalExpr(it, lineNum, scope) as? PUdt } ?: return PNa
            val idx = (idUdt.fields["_id"] as? PNum)?.v?.toInt() ?: return PNa
            val tbl = dynTables.getOrNull(idx) ?: return PNa
            return when (fn) {
                "table.cell" -> {
                    var col = 0; var row = 0; var text = ""
                    var tc = Color.White; var bg = tbl.bgColor; var ts = PineTextSize.SMALL
                    val posArgs = mutableListOf<String>()
                    args.drop(1).forEach { arg ->
                        val eq = PineInterpreter.findTopLevelOpStatic(arg, "=")
                        if (eq > 0 && !arg.contains("==")) {
                            val k = arg.substring(0, eq).trim()
                            val v = arg.substring(eq + 1).trim()
                            when (k) {
                                "column" -> col = asDouble(evalExpr(v, lineNum, scope)).roundToInt()
                                "row" -> row = asDouble(evalExpr(v, lineNum, scope)).roundToInt()
                                "text" -> text = asString(evalExpr(v, lineNum, scope))
                                "text_color" -> tc = resolveColor(v, tc, scope)
                                "bgcolor" -> bg = resolveColor(v, bg, scope)
                                "text_size" -> ts = parseTextSize(v)
                            }
                        } else posArgs.add(arg)
                    }
                    if (posArgs.isNotEmpty()) col = asDouble(evalExpr(posArgs[0], lineNum, scope)).roundToInt()
                    if (posArgs.size >= 2) row = asDouble(evalExpr(posArgs[1], lineNum, scope)).roundToInt()
                    if (posArgs.size >= 3) text = asString(evalExpr(posArgs[2], lineNum, scope))
                    if (row in 0 until tbl.rows && col in 0 until tbl.cols) {
                        tbl.cells[row to col] = PineTableCell(row, col, text, bg, tc, ts)
                    }
                    PNa
                }
                "table.cell_set_text" -> {
                    val col = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)).roundToInt()
                    val row = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)).roundToInt()
                    val txt = asString(evalExpr(args.getOrElse(3) { "\"\"" }, lineNum, scope))
                    tbl.cells[row to col]?.let { tbl.cells[row to col] = it.copy(text = txt) }
                    PNa
                }
                "table.cell_set_bgcolor" -> {
                    val col = asDouble(evalExpr(args.getOrElse(1) { "0" }, lineNum, scope)).roundToInt()
                    val row = asDouble(evalExpr(args.getOrElse(2) { "0" }, lineNum, scope)).roundToInt()
                    val bg = resolveColor(args.getOrElse(3) { "" }, tbl.bgColor, scope)
                    tbl.cells[row to col]?.let { tbl.cells[row to col] = it.copy(bgColor = bg) }
                    PNa
                }
                "table.clear" -> { tbl.cells.clear(); PNa }
                "table.delete" -> { tbl.deleted = true; PNa }
                else -> PNa
            }
        }

        // ── Multi-Timeframe request.security() ───────────────────────────────

        private fun evalRequestSecurity(
            args: List<String>,
            lineNum: Int,
            scope: ScopeFrame,
            fullCallText: String,
            callId: Int,
            argExprs: List<PExpr>
        ): PVal {
            if (args.size < 3) return PNa
            val cachedSeries = if (callId in securitySlotCache.indices) securitySlotCache[callId] else null
            val projectedSeries = if (cachedSeries != null) {
                cachedSeries
            } else {
                val tfStr = argExprs.getOrNull(1)?.let { asString(evalPExpr(it, lineNum, scope)).trim() }
                    ?: asString(evalExpr(args[1], lineNum, scope)).trim()
                val targetMs = parseTfMillis(tfStr, timeframe.ms)
                val htfCandles = buildHtfCandles(targetMs)
                val computed = if (htfCandles.isEmpty()) {
                    listOf(DoubleArray(n) { Double.NaN })
                } else {
                    val expr = args[2].trim()
                    val htfTupleSeries = evaluateHtfExpression(htfCandles, targetMs, expr)
                    val m = htfCandles.size
                    htfTupleSeries.map { htfArr ->
                        val out = DoubleArray(n) { Double.NaN }
                        var hIdx = 0
                        for (i in 0 until n) {
                            val cTs = timeArr[i]
                            while (hIdx + 1 < m && htfCandles[hIdx + 1].openTimeMs <= cTs) {
                                hIdx++
                            }
                            if (htfCandles[hIdx].openTimeMs <= cTs) {
                                out[i] = htfArr[hIdx]
                            }
                        }
                        out
                    }
                }
                if (callId in securitySlotCache.indices) {
                    securitySlotCache[callId] = computed
                } else {
                    securityCache["${lineNum}_$fullCallText"] = computed
                }
                computed
            }
            return if (projectedSeries.size == 1) {
                val d = projectedSeries[0][currentBar]
                if (d.isNaN()) PNa else PNum(d)
            } else {
                PTuple(projectedSeries.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
            }
        }

        private fun buildHtfCandles(targetMs: Long): List<Candle> {
            if (targetMs == 3_600_000L && h1Candles.isNotEmpty() && timeframe.ms <= 3_600_000L) {
                return h1Candles
            }
            if (targetMs <= timeframe.ms) return candles
            val out = ArrayList<Candle>()
            var curBucket = -1L
            var o = 0.0; var h = 0.0; var l = 0.0; var c = 0.0; var v = 0.0
            var openTs = 0L
            for (bar in candles) {
                val bucket = (bar.openTimeMs / targetMs) * targetMs
                if (bucket != curBucket) {
                    if (curBucket >= 0L) out.add(Candle(openTs, o, h, l, c, v))
                    curBucket = bucket
                    openTs = bucket
                    o = bar.open
                    h = bar.high
                    l = bar.low
                    c = bar.close
                    v = bar.volume
                } else {
                    h = max(h, bar.high)
                    l = min(l, bar.low)
                    c = bar.close
                    v += bar.volume
                }
            }
            if (curBucket >= 0L) out.add(Candle(openTs, o, h, l, c, v))
            return out
        }

        private fun evaluateHtfExpression(htfCandles: List<Candle>, targetMs: Long, expr: String): List<DoubleArray> {
            val trimmed = expr.trim()
            val htfTf = Timeframe.entries.minByOrNull { abs(it.ms - targetMs) } ?: timeframe
            val unwrapped = if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                PineInterpreter.splitTopLevelStatic(trimmed.removePrefix("[").removeSuffix("]"))
            } else listOf(trimmed)

            val htfScript = buildString {
                appendLine("//@version=6")
                appendLine("indicator(\"__sec__\", overlay=true)")
                unwrapped.forEachIndexed { idx, e ->
                    appendLine("float __sec_$idx = $e")
                    appendLine("plot(__sec_$idx)")
                }
            }
            val subProg = compile(htfScript)
            val subModel = RuntimeSession(
                program = subProg,
                candles = htfCandles,
                h1Candles = emptyList(),
                symbolMeta = symbolMeta,
                timeframe = htfTf,
                overrides = emptyMap(),
                isCancelled = isCancelled
            ).run("__sec__", mutableListOf())
            return subModel.overlayPlots.map { it.values }.ifEmpty {
                listOf(DoubleArray(htfCandles.size) { Double.NaN })
            }
        }

        // ── Stateful Incremental TA Operations ───────────────────────────────

        private fun evalTaOpCompiled(
            call: PExpr.Call,
            lineNum: Int,
            scope: ScopeFrame
        ): PVal {
            val trk = getTaTracker(call.callId, lineNum, call.fullText)
            val argExprs = call.argExprs
            val args = call.rawArgs
            val callId = call.callId

            return when (call.taOp) {
                TA_SMA -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    val res = trk.inputs.sma(len)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_EMA -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    if (v.isNaN()) return if (trk.emaVal.isNaN()) PNa else PNum(trk.emaVal)
                    if (trk.emaVal.isNaN()) {
                        trk.pushInput(v, len + 2)
                        val init = trk.inputs.validMeanLast(len)
                        if (!init.isNaN()) {
                            trk.emaVal = init
                            PNum(init)
                        } else PNa
                    } else {
                        val alpha = 2.0 / (len + 1.0)
                        trk.emaVal = alpha * v + (1.0 - alpha) * trk.emaVal
                        PNum(trk.emaVal)
                    }
                }
                TA_RMA -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    if (v.isNaN()) return if (trk.rmaVal.isNaN()) PNa else PNum(trk.rmaVal)
                    if (trk.rmaVal.isNaN()) {
                        trk.pushInput(v, len + 2)
                        val init = trk.inputs.validMeanLast(len)
                        if (!init.isNaN()) {
                            trk.rmaVal = init
                            PNum(init)
                        } else PNa
                    } else {
                        val alpha = 1.0 / len.toDouble()
                        trk.rmaVal = alpha * v + (1.0 - alpha) * trk.rmaVal
                        PNum(trk.rmaVal)
                    }
                }
                TA_WMA -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    val res = trk.inputs.wma(len)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_RSI -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    if (v.isNaN()) return PNa
                    if (trk.prevRsiSrc.isNaN()) {
                        trk.prevRsiSrc = v
                        return PNa
                    }
                    val diff = v - trk.prevRsiSrc
                    trk.prevRsiSrc = v
                    val g = max(diff, 0.0)
                    val l = max(-diff, 0.0)
                    if (trk.avgGain.isNaN()) {
                        trk.pushInput(diff, len + 2)
                        if (trk.inputs.count >= len) {
                            trk.avgGain = trk.inputs.avgGainLast(len)
                            trk.avgLoss = trk.inputs.avgLossLast(len)
                        } else return PNa
                    } else {
                        val alpha = 1.0 / len.toDouble()
                        trk.avgGain = alpha * g + (1.0 - alpha) * trk.avgGain
                        trk.avgLoss = alpha * l + (1.0 - alpha) * trk.avgLoss
                    }
                    PNum(if (trk.avgLoss <= 1e-12) 100.0 else 100.0 - (100.0 / (1.0 + trk.avgGain / trk.avgLoss)))
                }
                TA_ATR -> {
                    val len = (argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    val h = highArr[currentBar]; val l = lowArr[currentBar]; val c = closeArr[currentBar]
                    val tr = if (trk.prevCloseForAtr.isNaN()) (h - l) else max(h - l, max(abs(h - trk.prevCloseForAtr), abs(l - trk.prevCloseForAtr)))
                    trk.prevCloseForAtr = c
                    if (trk.atrRma.isNaN()) {
                        trk.pushInput(tr, len + 2)
                        val init = trk.inputs.meanLast(len)
                        if (!init.isNaN()) {
                            trk.atrRma = init
                            PNum(init)
                        } else PNa
                    } else {
                        val alpha = 1.0 / len.toDouble()
                        trk.atrRma = alpha * tr + (1.0 - alpha) * trk.atrRma
                        PNum(trk.atrRma)
                    }
                }
                TA_TR -> {
                    val h = highArr[currentBar]; val l = lowArr[currentBar]
                    val pc = if (currentBar > 0) closeArr[currentBar - 1] else h
                    PNum(if (currentBar == 0) h - l else max(h - l, max(abs(h - pc), abs(l - pc))))
                }
                TA_HIGHEST -> {
                    val v = if (argExprs.size >= 2) asDouble(evalPExpr(argExprs[0], lineNum, scope)) else highArr[currentBar]
                    val len = (argExprs.lastOrNull()?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    val res = trk.inputs.highest(len)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_LOWEST -> {
                    val v = if (argExprs.size >= 2) asDouble(evalPExpr(argExprs[0], lineNum, scope)) else lowArr[currentBar]
                    val len = (argExprs.lastOrNull()?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 14.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    val res = trk.inputs.lowest(len)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_CHANGE -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 1.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 4)
                    val prev = trk.inputs.getFromEnd(len)
                    if (v.isNaN() || prev.isNaN()) PNa else PNum(v - prev)
                }
                TA_MOM -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 10.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 4)
                    val prev = trk.inputs.getFromEnd(len)
                    if (v.isNaN() || prev.isNaN()) PNa else PNum(v - prev)
                }
                TA_ROC -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 12.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 4)
                    val prev = trk.inputs.getFromEnd(len)
                    if (v.isNaN() || prev.isNaN() || abs(prev) <= 1e-12) PNa else PNum(((v - prev) / prev) * 100.0)
                }
                TA_STDEV -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 20.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    val res = trk.inputs.stdev(len)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_CROSSOVER -> {
                    val a = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val b = argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val res = !a.isNaN() && !b.isNaN() && !trk.prevA.isNaN() && !trk.prevB.isNaN() &&
                        a > b && trk.prevA <= trk.prevB
                    trk.prevA = a; trk.prevB = b
                    PBool(res)
                }
                TA_CROSSUNDER -> {
                    val a = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val b = argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val res = !a.isNaN() && !b.isNaN() && !trk.prevA.isNaN() && !trk.prevB.isNaN() &&
                        a < b && trk.prevA >= trk.prevB
                    trk.prevA = a; trk.prevB = b
                    PBool(res)
                }
                TA_CROSS -> {
                    val a = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val b = argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val res = !a.isNaN() && !b.isNaN() && !trk.prevA.isNaN() && !trk.prevB.isNaN() &&
                        ((a > b && trk.prevA <= trk.prevB) || (a < b && trk.prevA >= trk.prevB))
                    trk.prevA = a; trk.prevB = b
                    PBool(res)
                }
                TA_RISING -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 1.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    PBool(trk.inputs.rising(len))
                }
                TA_FALLING -> {
                    val v = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: closeArr[currentBar]
                    val len = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 1.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(v, len + 2)
                    PBool(trk.inputs.falling(len))
                }
                TA_BARSSINCE -> {
                    val cond = argExprs.getOrNull(0)?.let { asBool(evalPExpr(it, lineNum, scope)) } ?: false
                    if (cond) trk.barsSinceCounter = 0 else if (trk.barsSinceCounter >= 0) trk.barsSinceCounter++
                    if (trk.barsSinceCounter < 0) PNa else PNum(trk.barsSinceCounter.toDouble())
                }
                TA_VALUEWHEN -> {
                    val cond = argExprs.getOrNull(0)?.let { asBool(evalPExpr(it, lineNum, scope)) } ?: false
                    val src = argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
                    val occ = (argExprs.getOrNull(2)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 0.0).roundToInt().coerceAtLeast(0)
                    if (cond && !src.isNaN()) {
                        trk.pushInput(src, 32)
                    }
                    val res = trk.inputs.getFromEnd(occ)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_PIVOTHIGH -> {
                    val hasSource = argExprs.size >= 3
                    val srcVal = if (hasSource) asDouble(evalPExpr(argExprs[0], lineNum, scope)) else highArr[currentBar]
                    val lbL = (argExprs.getOrNull(if (hasSource) 1 else 0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 5.0).roundToInt().coerceAtLeast(1)
                    val lbR = (argExprs.getOrNull(if (hasSource) 2 else 1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 5.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(srcVal, lbL + lbR + 4)
                    val res = trk.inputs.pivotHigh(lbL, lbR)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_PIVOTLOW -> {
                    val hasSource = argExprs.size >= 3
                    val srcVal = if (hasSource) asDouble(evalPExpr(argExprs[0], lineNum, scope)) else lowArr[currentBar]
                    val lbL = (argExprs.getOrNull(if (hasSource) 1 else 0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 5.0).roundToInt().coerceAtLeast(1)
                    val lbR = (argExprs.getOrNull(if (hasSource) 2 else 1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 5.0).roundToInt().coerceAtLeast(1)
                    trk.pushInput(srcVal, lbL + lbR + 4)
                    val res = trk.inputs.pivotLow(lbL, lbR)
                    if (res.isNaN()) PNa else PNum(res)
                }
                TA_SUPERTREND -> {
                    val factor = argExprs.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 3.0
                    val atrLen = (argExprs.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: 10.0).roundToInt().coerceAtLeast(1)
                    val h = highArr[currentBar]; val l = lowArr[currentBar]; val c = closeArr[currentBar]
                    val tr = if (trk.prevCloseForAtr.isNaN()) (h - l) else max(h - l, max(abs(h - trk.prevCloseForAtr), abs(l - trk.prevCloseForAtr)))
                    val prevC = trk.prevCloseForAtr
                    trk.prevCloseForAtr = c
                    if (trk.atrRma.isNaN()) {
                        trk.pushInput(tr, atrLen + 2)
                        val init = trk.inputs.meanLast(atrLen)
                        if (!init.isNaN()) trk.atrRma = init else return PTuple(listOf(PNa, PNum(1.0)))
                    } else {
                        val alpha = 1.0 / atrLen.toDouble()
                        trk.atrRma = alpha * tr + (1.0 - alpha) * trk.atrRma
                    }
                    val hl2 = (h + l) * 0.5
                    val basicU = hl2 + factor * trk.atrRma
                    val basicL = hl2 - factor * trk.atrRma
                    trk.stUpper = if (trk.stUpper.isNaN() || basicU < trk.stUpper || (!prevC.isNaN() && prevC > trk.stUpper)) basicU else trk.stUpper
                    trk.stLower = if (trk.stLower.isNaN() || basicL > trk.stLower || (!prevC.isNaN() && prevC < trk.stLower)) basicL else trk.stLower
                    trk.stDir = when {
                        trk.stDir == 1.0 && c > trk.stUpper -> -1.0
                        trk.stDir == -1.0 && c < trk.stLower -> 1.0
                        else -> trk.stDir
                    }
                    val stVal = if (trk.stDir < 0.0) trk.stLower else trk.stUpper
                    PTuple(listOf(PNum(stVal), PNum(trk.stDir)))
                }
                TA_MACD -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val fast = asDouble(evalExpr(args.getOrElse(1) { "12" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val slow = asDouble(evalExpr(args.getOrElse(2) { "26" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val sig = asDouble(evalExpr(args.getOrElse(3) { "9" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val (m, s, h) = PineTechnicalLib.macd(resolveFullSeries(args.getOrElse(0) { "close" }), fast, slow, sig)
                        listOf(m, s, h)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_BB -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val len = asDouble(evalExpr(args.getOrElse(1) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val mult = asDouble(evalExpr(args.getOrElse(2) { "2.0" }, lineNum, topScope))
                        val (b, u, l) = PineTechnicalLib.bollingerBands(resolveFullSeries(args.getOrElse(0) { "close" }), len, mult)
                        listOf(b, u, l)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_KC -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val len = asDouble(evalExpr(args.getOrElse(1) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val mult = asDouble(evalExpr(args.getOrElse(2) { "1.5" }, lineNum, topScope))
                        val (b, u, l) = PineTechnicalLib.keltnerChannels(highArr, lowArr, closeArr, len, mult)
                        listOf(b, u, l)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_STOCH -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val kLen = asDouble(evalExpr(args.getOrElse(3) { "14" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val kS = asDouble(evalExpr(args.getOrElse(4) { "3" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val dS = asDouble(evalExpr(args.getOrElse(5) { "3" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val (k, d) = PineTechnicalLib.stoch(closeArr, highArr, lowArr, kLen, kS, dS)
                        listOf(k, d)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_DMI -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val diLen = asDouble(evalExpr(args.getOrElse(0) { "14" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val adxLen = asDouble(evalExpr(args.getOrElse(1) { "14" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val (p, m, a) = PineTechnicalLib.dmi(highArr, lowArr, closeArr, diLen, adxLen)
                        listOf(p, m, a)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_VWAP -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        listOf(PineTechnicalLib.vwap(hlc3Arr, volArr, timeArr))
                    }
                    val d = res[0][currentBar]
                    if (d.isNaN()) PNa else PNum(d)
                }
                TA_DONCHIAN -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val len = asDouble(evalExpr(args.getOrElse(0) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val (m, u, l) = PineTechnicalLib.donchianChannels(highArr, lowArr, len)
                        listOf(m, u, l)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                TA_CMF -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val len = asDouble(evalExpr(args.getOrElse(0) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        listOf(PineTechnicalLib.cmf(highArr, lowArr, closeArr, volArr, len))
                    }
                    val d = res[0][currentBar]
                    if (d.isNaN()) PNa else PNum(d)
                }
                TA_ADL -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        listOf(PineTechnicalLib.adl(highArr, lowArr, closeArr, volArr))
                    }
                    val d = res[0][currentBar]
                    if (d.isNaN()) PNa else PNum(d)
                }
                TA_AO -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val fast = asDouble(evalExpr(args.getOrElse(0) { "5" }, lineNum, topScope)).roundToInt().coerceAtLeast(1)
                        val slow = asDouble(evalExpr(args.getOrElse(1) { "34" }, lineNum, topScope)).roundToInt().coerceAtLeast(2)
                        listOf(PineTechnicalLib.awesomeOscillator(highArr, lowArr, fast, slow))
                    }
                    val d = res[0][currentBar]
                    if (d.isNaN()) PNa else PNum(d)
                }
                TA_SQUEEZE -> {
                    val res = evalPrecomputedTuple(callId, lineNum, call.fullText) {
                        val bbLen = asDouble(evalExpr(args.getOrElse(0) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(2)
                        val bbMult = asDouble(evalExpr(args.getOrElse(1) { "2.0" }, lineNum, topScope))
                        val kcLen = asDouble(evalExpr(args.getOrElse(2) { "20" }, lineNum, topScope)).roundToInt().coerceAtLeast(2)
                        val kcMult = asDouble(evalExpr(args.getOrElse(3) { "1.5" }, lineNum, topScope))
                        val (mom, sqz) = PineTechnicalLib.bollingerSqueeze(highArr, lowArr, closeArr, bbLen, bbMult, kcLen, kcMult)
                        val sqzArr = DoubleArray(n) { i -> if (sqz[i]) 1.0 else 0.0 }
                        listOf(mom, sqzArr)
                    }
                    PTuple(res.map { arr -> val d = arr[currentBar]; if (d.isNaN()) PNa else PNum(d) })
                }
                else -> PNa
            }
        }

        private inline fun evalPrecomputedTuple(
            callId: Int,
            lineNum: Int,
            fullCall: String,
            compute: () -> List<DoubleArray>
        ): List<DoubleArray> {
            if (callId in securitySlotCache.indices) {
                securitySlotCache[callId]?.let { return it }
                val res = compute()
                securitySlotCache[callId] = res
                return res
            }
            return securityCache.getOrPut("ta_${lineNum}_$fullCall") { compute() }
        }

        private fun resolveFullSeries(expr: String): DoubleArray = when (expr.trim()) {
            "open" -> openArr
            "high" -> highArr
            "low" -> lowArr
            "hl2" -> hl2Arr
            "hlc3" -> hlc3Arr
            "ohlc4" -> ohlc4Arr
            "volume" -> volArr
            else -> seriesHistory[expr.trim()] ?: closeArr
        }

        // ── math.* & str.* ───────────────────────────────────────────────────

        private fun evalMathOpCompiled(fn: String, args: List<PExpr>, lineNum: Int, scope: ScopeFrame): PVal {
            val a = args.getOrNull(0)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
            val b = args.getOrNull(1)?.let { asDouble(evalPExpr(it, lineNum, scope)) } ?: Double.NaN
            val res = when (fn) {
                "math.abs" -> abs(a)
                "math.floor" -> floor(a)
                "math.ceil" -> ceil(a)
                "math.round" -> if (a.isNaN()) Double.NaN else a.roundToInt().toDouble()
                "math.sqrt" -> sqrt(a)
                "math.pow" -> a.pow(b)
                "math.max" -> max(a, b)
                "math.min" -> min(a, b)
                "math.log" -> ln(a)
                "math.log10" -> log10(a)
                "math.exp" -> exp(a)
                "math.sin" -> sin(a)
                "math.cos" -> cos(a)
                "math.sign" -> when {
                    a.isNaN() -> Double.NaN
                    a > 0.0 -> 1.0
                    a < 0.0 -> -1.0
                    else -> 0.0
                }
                "math.avg" -> {
                    var sum = 0.0; var cnt = 0
                    for (arg in args) {
                        val v = asDouble(evalPExpr(arg, lineNum, scope))
                        if (!v.isNaN()) { sum += v; cnt++ }
                    }
                    if (cnt == 0) Double.NaN else sum / cnt
                }
                "math.sum" -> {
                    var sum = 0.0
                    for (arg in args) {
                        val v = asDouble(evalPExpr(arg, lineNum, scope))
                        if (!v.isNaN()) sum += v
                    }
                    sum
                }
                else -> Double.NaN
            }
            return if (res.isNaN()) PNa else PNum(res)
        }

        private fun evalStrOpCompiled(fn: String, args: List<PExpr>, lineNum: Int, scope: ScopeFrame): PVal {
            return when (fn) {
                "str.tostring" -> {
                    val v = args.getOrNull(0)?.let { evalPExpr(it, lineNum, scope) } ?: PNa
                    val fmt = args.getOrNull(1)?.let { asString(evalPExpr(it, lineNum, scope)) }
                    if (v is PNum && fmt != null && fmt.contains(".")) {
                        val decs = fmt.substringAfter(".").count { it == '#' || it == '0' }.coerceIn(0, 8)
                        PStr("%. ${decs}f".replace(" ", "").format(java.util.Locale.US, v.v))
                    } else {
                        PStr(asString(v))
                    }
                }
                "str.tonumber" -> {
                    val d = (args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: "").toDoubleOrNull()
                    if (d == null) PNa else PNum(d)
                }
                "str.length" -> PNum((args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: "").length.toDouble())
                "str.contains" -> {
                    val s = args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    val sub = args.getOrNull(1)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    PBool(s.contains(sub))
                }
                "str.upper" -> PStr((args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: "").uppercase())
                "str.lower" -> PStr((args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: "").lowercase())
                "str.trim" -> PStr((args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: "").trim())
                "str.replace_all" -> {
                    val s = args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    val target = args.getOrNull(1)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    val rep = args.getOrNull(2)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    PStr(s.replace(target, rep))
                }
                "str.format" -> {
                    val template = args.getOrNull(0)?.let { asString(evalPExpr(it, lineNum, scope)) } ?: ""
                    var out = template
                    for (i in 1 until args.size) {
                        val vStr = asString(evalPExpr(args[i], lineNum, scope))
                        out = out.replace("{${i - 1}}", vStr)
                    }
                    PStr(out)
                }
                else -> PStr("")
            }
        }

        // ── Coercions & Operators ────────────────────────────────────────────

        private fun asDouble(v: PVal): Double = when (v) {
            is PNum -> v.v
            is PBool -> if (v.v) 1.0 else 0.0
            is PStr -> v.v.toDoubleOrNull() ?: Double.NaN
            else -> Double.NaN
        }

        private fun asBool(v: PVal): Boolean = when (v) {
            is PBool -> v.v
            is PNum -> !v.v.isNaN() && v.v != 0.0
            is PStr -> v.v.isNotEmpty()
            is PNa -> false
            else -> true
        }

        private fun asString(v: PVal): String = when (v) {
            is PStr -> v.v
            is PNum -> if (v.v.isNaN()) "na" else if (v.v % 1.0 == 0.0 && abs(v.v) < 1e12) v.v.toLong().toString() else "%.4f".format(java.util.Locale.US, v.v).trimEnd('0').trimEnd('.')
            is PBool -> v.v.toString()
            is PNa -> "na"
            else -> v.toString()
        }

        private fun pvalEquals(a: PVal, b: PVal): Boolean = when {
            a is PNa && b is PNa -> true
            a is PNum && b is PNum -> a.v == b.v
            a is PStr && b is PStr -> a.v == b.v
            a is PBool && b is PBool -> a.v == b.v
            a is PUdt && b is PUdt -> a === b || a.fields["_id"] == b.fields["_id"]
            else -> false
        }

        private fun compareValsCode(l: PVal, r: PVal, op: Int): PBool {
            if (l is PStr || r is PStr) {
                val ls = asString(l); val rs = asString(r)
                return PBool(
                    when (op) {
                        CMP_EQ -> ls == rs
                        CMP_NE -> ls != rs
                        else -> false
                    }
                )
            }
            if ((l is PNa || r is PNa) && (op == CMP_EQ || op == CMP_NE)) {
                val bothNa = (l is PNa || (l is PNum && l.v.isNaN())) && (r is PNa || (r is PNum && r.v.isNaN()))
                return PBool(if (op == CMP_EQ) bothNa else !bothNa)
            }
            val ld = asDouble(l); val rd = asDouble(r)
            if (ld.isNaN() || rd.isNaN()) return PBool(op == CMP_NE && ld.isNaN() != rd.isNaN())
            return PBool(
                when (op) {
                    CMP_GT -> ld > rd
                    CMP_LT -> ld < rd
                    CMP_GE -> ld >= rd
                    CMP_LE -> ld <= rd
                    CMP_EQ -> ld == rd
                    else -> ld != rd
                }
            )
        }

        private fun binaryArithCode(l: PVal, r: PVal, op: Int): PVal {
            if (op == ARITH_ADD && (l is PStr || r is PStr)) {
                return PStr(asString(l) + asString(r))
            }
            val ld = asDouble(l); val rd = asDouble(r)
            if (ld.isNaN() || rd.isNaN()) return PNa
            val res = when (op) {
                ARITH_ADD -> ld + rd
                ARITH_SUB -> ld - rd
                ARITH_MUL -> ld * rd
                ARITH_DIV -> if (rd == 0.0) Double.NaN else ld / rd
                ARITH_MOD -> if (rd == 0.0) Double.NaN else ld % rd
                else -> Double.NaN
            }
            return if (res.isNaN()) PNa else PNum(res)
        }

        private fun binaryArith(l: PVal, r: PVal, op: String): PVal = when (op) {
            "+" -> binaryArithCode(l, r, ARITH_ADD)
            "-" -> binaryArithCode(l, r, ARITH_SUB)
            "*" -> binaryArithCode(l, r, ARITH_MUL)
            "/" -> binaryArithCode(l, r, ARITH_DIV)
            "%" -> binaryArithCode(l, r, ARITH_MOD)
            else -> PNa
        }

        private fun resolveColor(raw: String, fallback: Color, scope: ScopeFrame): Color {
            val s = raw.trim()
            if (s.isEmpty()) return fallback
            (scope.get(s) as? PCol)?.let { return it.v }
            if (s.startsWith("color.new(") && s.endsWith(")")) {
                val args = PineInterpreter.extractParenArgsStatic(s)
                if (args.isNotEmpty()) {
                    val base = resolveColor(args[0], fallback, scope)
                    val transp = args.getOrNull(1)?.let { asDouble(evalExpr(it, 0, scope)).takeIf { d -> !d.isNaN() }?.roundToInt() }?.coerceIn(0, 100) ?: 0
                    return base.copy(alpha = (100 - transp) / 100f)
                }
            }
            if (s.startsWith("color.rgb(") && s.endsWith(")")) {
                val args = PineInterpreter.extractParenArgsStatic(s)
                val r = args.getOrNull(0)?.let { asDouble(evalExpr(it, 0, scope)).roundToInt().coerceIn(0, 255) } ?: 255
                val g = args.getOrNull(1)?.let { asDouble(evalExpr(it, 0, scope)).roundToInt().coerceIn(0, 255) } ?: 255
                val b = args.getOrNull(2)?.let { asDouble(evalExpr(it, 0, scope)).roundToInt().coerceIn(0, 255) } ?: 255
                val t = args.getOrNull(3)?.let { asDouble(evalExpr(it, 0, scope)).roundToInt().coerceIn(0, 100) } ?: 0
                return Color(red = r, green = g, blue = b, alpha = ((100 - t) * 2.55f).roundToInt().coerceIn(0, 255))
            }
            val qIdx = PineInterpreter.findTopLevelOpStatic(s, "?")
            if (qIdx > 0) {
                val rest = s.substring(qIdx + 1)
                val cRel = PineInterpreter.findTopLevelOpStatic(rest, ":")
                if (cRel > 0) {
                    val cond = asBool(evalExpr(s.substring(0, qIdx), 0, scope))
                    return resolveColor(if (cond) rest.substring(0, cRel) else rest.substring(cRel + 1), fallback, scope)
                }
            }
            return PineInterpreter.resolveNamedPineColorStatic(s, fallback)
        }
    }

    // ── Parsing & Lexical Helpers ────────────────────────────────────────────

    private data class AssignOpFound(val pos: Int, val op: String)

    private fun findTopLevelAssignOp(s: String): AssignOpFound? {
        var depth = 0
        var inStr = false
        var quote = ' '
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (inStr) {
                if (c == quote && (i == 0 || s[i - 1] != '\\')) inStr = false
                i++
                continue
            }
            if (c == '"' || c == '\'') { inStr = true; quote = c; i++; continue }
            if (c == '(' || c == '[') { depth++; i++; continue }
            if (c == ')' || c == ']') { depth--; i++; continue }
            if (depth == 0) {
                for (op in listOf(":=", "+=", "-=", "*=", "/=")) {
                    if (s.startsWith(op, i)) return AssignOpFound(i, op)
                }
                if (c == '=') {
                    val prev = s.getOrNull(i - 1)
                    val next = s.getOrNull(i + 1)
                    if (prev !in listOf('=', '!', '<', '>', ':', '+', '-', '*', '/') && next != '=' && next != '>') {
                        return AssignOpFound(i, "=")
                    }
                }
            }
            i++
        }
        return null
    }

    private fun isFunctionDefHeader(line: String): Boolean {
        val arrow = findTopLevelArrow(line) ?: return false
        val before = line.substring(0, arrow)
        return before.contains('(') && before.contains(')')
    }

    private fun findTopLevelArrow(s: String): Int? {
        var depth = 0
        var inStr = false
        for (i in 0 until s.length - 1) {
            val c = s[i]
            if (c == '"') inStr = !inStr
            if (!inStr) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && c == '=' && s[i + 1] == '>') return i
            }
        }
        return null
    }

    private fun stripCommentsPreserveStrings(line: String): String {
        var inStr = false
        var quote = ' '
        for (i in 0 until line.length - 1) {
            val c = line[i]
            if (inStr) {
                if (c == quote && (i == 0 || line[i - 1] != '\\')) inStr = false
            } else {
                if (c == '"' || c == '\'') { inStr = true; quote = c }
                else if (c == '/' && line[i + 1] == '/') return line.substring(0, i)
            }
        }
        return line
    }

    private fun measureIndent(raw: String): Int {
        var count = 0
        for (c in raw) {
            when (c) {
                ' ' -> count++
                '\t' -> count += 4
                else -> break
            }
        }
        return count
    }

    private fun parenBalanceDelta(s: String): Int {
        var d = 0; var inStr = false
        for (c in s) {
            if (c == '"') inStr = !inStr
            else if (!inStr) {
                if (c == '(') d++ else if (c == ')') d--
            }
        }
        return d
    }

    private fun bracketBalanceDelta(s: String): Int {
        var d = 0; var inStr = false
        for (c in s) {
            if (c == '"') inStr = !inStr
            else if (!inStr) {
                if (c == '[') d++ else if (c == ']') d--
            }
        }
        return d
    }

    private fun endsWithContinuationOp(s: String): Boolean {
        val t = s.trimEnd()
        return t.endsWith("+") || t.endsWith("-") || t.endsWith("*") || t.endsWith("/") ||
            t.endsWith(",") || t.endsWith("?") || t.endsWith(":") ||
            t.endsWith(" and") || t.endsWith(" or")
    }

    private fun hasUnquotedContent(s: String): Boolean {
        var inStr = true
        val quote = s.first()
        for (i in 1 until s.length - 1) {
            if (s[i] == quote && s[i - 1] != '\\') {
                inStr = false
                break
            }
        }
        return !inStr
    }

    private fun findWord(s: String, word: String): Int {
        for (i in 0..(s.length - word.length)) {
            if (s.startsWith(word, i)) {
                val bOk = i == 0 || s[i - 1].isWhitespace()
                val aOk = i + word.length >= s.length || s[i + word.length].isWhitespace()
                if (bOk && aOk) return i
            }
        }
        return -1
    }

    private fun findTopLevelWordStatic(s: String, word: String): Int {
        var depth = 0; var inStr = false
        for (i in 0..(s.length - word.length)) {
            val c = s[i]
            if (c == '"') inStr = !inStr
            if (!inStr) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(word, i)) {
                    val bOk = i == 0 || !s[i - 1].isLetterOrDigit()
                    val aOk = i + word.length >= s.length || !s[i + word.length].isLetterOrDigit()
                    if (bOk && aOk) return i
                }
            }
        }
        return -1
    }

    private fun findCallOpenParen(s: String): Int {
        var depth = 0; var inStr = false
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

    private fun findMatchingOpenBracket(s: String): Int {
        var depth = 0; var inStr = false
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

    private fun stripGenericTypeParams(target: String): String {
        val lt = target.indexOf('<')
        val gt = target.lastIndexOf('>')
        return if (lt > 0 && gt > lt) target.removeRange(lt, gt + 1) else target
    }

    private fun parseLineStyle(s: String): PineLineStyle = when {
        s.contains("dashed", true) -> PineLineStyle.DASHED
        s.contains("dotted", true) -> PineLineStyle.DOTTED
        else -> PineLineStyle.SOLID
    }

    private fun parseLabelStyle(s: String): PineLabelStyle = when {
        s.contains("label_up", true) -> PineLabelStyle.LABEL_UP
        s.contains("label_down", true) -> PineLabelStyle.LABEL_DOWN
        s.contains("label_left", true) -> PineLabelStyle.LABEL_LEFT
        s.contains("label_right", true) -> PineLabelStyle.LABEL_RIGHT
        s.contains("lower_left", true) -> PineLabelStyle.LABEL_LOWER_LEFT
        s.contains("none", true) -> PineLabelStyle.NONE
        else -> PineLabelStyle.LABEL_DOWN
    }

    private fun parseTextSize(s: String): PineTextSize = when {
        s.contains("tiny", true) -> PineTextSize.TINY
        s.contains("normal", true) -> PineTextSize.NORMAL
        s.contains("large", true) || s.contains("huge", true) -> PineTextSize.LARGE
        else -> PineTextSize.SMALL
    }

    private fun parseTablePos(s: String): PineTablePosition = when {
        s.contains("top_left", true) -> PineTablePosition.TOP_LEFT
        s.contains("top_center", true) -> PineTablePosition.TOP_CENTER
        s.contains("middle_left", true) -> PineTablePosition.MIDDLE_LEFT
        s.contains("middle_center", true) -> PineTablePosition.MIDDLE_CENTER
        s.contains("middle_right", true) -> PineTablePosition.MIDDLE_RIGHT
        s.contains("bottom_left", true) -> PineTablePosition.BOTTOM_LEFT
        s.contains("bottom_center", true) -> PineTablePosition.BOTTOM_CENTER
        s.contains("bottom_right", true) -> PineTablePosition.BOTTOM_RIGHT
        else -> PineTablePosition.TOP_RIGHT
    }

    private fun parseTfMillis(tfStr: String, chartTfMs: Long): Long {
        val clean = tfStr.trim().lowercase()
        if (clean.isEmpty()) return chartTfMs
        return when {
            clean == "1" || clean == "1m" -> 60_000L
            clean == "3" || clean == "3m" -> 180_000L
            clean == "5" || clean == "5m" -> 300_000L
            clean == "15" || clean == "15m" -> 900_000L
            clean == "30" || clean == "30m" -> 1_800_000L
            clean == "60" || clean == "1h" -> 3_600_000L
            clean == "240" || clean == "4h" -> 14_400_000L
            clean == "1d" || clean == "d" -> 86_400_000L
            clean == "1w" || clean == "w" -> 604_800_000L
            clean.toLongOrNull() != null -> clean.toLong().coerceAtLeast(1L) * 60_000L
            else -> chartTfMs
        }
    }
}
