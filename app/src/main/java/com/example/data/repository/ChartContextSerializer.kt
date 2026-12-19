package com.example.data.repository

import com.example.data.local.ChartDrawingEntity
import com.example.data.local.PineScriptEntity
import com.example.data.network.MarketTickerQuote
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineTechnicalLib
import com.example.engine.pine.PlotSeries
import com.example.i18n.AppLanguage
import com.example.model.Candle
import com.example.model.ChartType
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.util.CompatTime
import java.util.Locale

data class ChartContextSummary(
    val symbolLabel: String,
    val timeframeLabel: String,
    val candleCount: Int,
    val activeIndicatorCount: Int,
    val drawingCount: Int,
    val activeCustomScriptCount: Int
)

/**
 * Read-only structured serializer that captures chart state
 * (market, timeframe, OHLCV bars, active indicators + values, canvas drawings)
 * for injection into Gemini's system prompt. Supports strict screen-only mode
 * so only currently visible bars, prices, indicators, and drawings are shared.
 */
object ChartContextSerializer {

    private fun resolveSliceIndices(
        totalCandles: Int,
        visibleBarRange: IntRange?,
        strictScreenOnly: Boolean
    ): IntRange {
        if (totalCandles <= 0) return 0 until 0
        if (visibleBarRange != null && !visibleBarRange.isEmpty()) {
            val s = visibleBarRange.first.coerceIn(0, totalCandles - 1)
            val e = visibleBarRange.last.coerceIn(s, totalCandles - 1)
            return s..e
        }
        return if (strictScreenOnly) {
            val start = (totalCandles - 45).coerceAtLeast(0)
            start..(totalCandles - 1)
        } else {
            0..(totalCandles - 1)
        }
    }

    private fun filterScreenDrawings(
        drawings: List<ChartDrawingEntity>,
        hideAllDrawings: Boolean,
        visibleCandles: List<Candle>,
        visiblePriceRange: Pair<Double, Double>?,
        strictScreenOnly: Boolean
    ): List<ChartDrawingEntity> {
        if (hideAllDrawings || drawings.isEmpty()) return emptyList()
        if (!strictScreenOnly) return drawings
        val minT = visibleCandles.firstOrNull()?.openTimeMs ?: Long.MIN_VALUE
        val maxT = visibleCandles.lastOrNull()?.openTimeMs ?: Long.MAX_VALUE
        val minP = visiblePriceRange?.first ?: visibleCandles.minOfOrNull { it.low } ?: Double.NEGATIVE_INFINITY
        val maxP = visiblePriceRange?.second ?: visibleCandles.maxOfOrNull { it.high } ?: Double.POSITIVE_INFINITY
        return drawings.filter { d ->
            val isHorizLike = d.toolType.contains("HORIZONTAL", ignoreCase = true) ||
                d.toolType.contains("EXTENDED", ignoreCase = true) ||
                d.toolType.contains("RAY", ignoreCase = true)
            val pLo = minOf(d.price1, if (d.price2 != 0.0) d.price2 else d.price1, if (d.price3 != 0.0) d.price3 else d.price1)
            val pHi = maxOf(d.price1, if (d.price2 != 0.0) d.price2 else d.price1, if (d.price3 != 0.0) d.price3 else d.price1)
            val priceIntersects = pHi >= minP && pLo <= maxP
            if (isHorizLike) {
                priceIntersects
            } else {
                val tLo = minOf(d.timeMs1, if (d.timeMs2 > 0L) d.timeMs2 else d.timeMs1)
                val tHi = maxOf(d.timeMs1, if (d.timeMs2 > 0L) d.timeMs2 else d.timeMs1)
                val timeIntersects = (tHi <= 0L) || (tHi >= minT && tLo <= maxT)
                timeIntersects && priceIntersects
            }
        }
    }

    fun summarize(
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        candles: List<Candle>,
        indicatorModels: List<IndicatorRenderModel>,
        hiddenIndicatorIds: Set<String>,
        drawings: List<ChartDrawingEntity>,
        hideAllDrawings: Boolean,
        pineScripts: List<PineScriptEntity>,
        visibleBarRange: IntRange? = null,
        visiblePriceRange: Pair<Double, Double>? = null,
        strictScreenOnly: Boolean = false
    ): ChartContextSummary {
        val sliceIdx = resolveSliceIndices(candles.size, visibleBarRange, strictScreenOnly)
        val slicedCandles = if (sliceIdx.isEmpty() || candles.isEmpty()) emptyList() else candles.subList(sliceIdx.first, sliceIdx.last + 1)
        val visibleIndicators = indicatorModels.count { it.scriptId !in hiddenIndicatorIds }
        val customActive = if (strictScreenOnly) 0 else pineScripts.count { it.isActive && !it.isBuiltIn }
        val visibleDrawings = filterScreenDrawings(
            drawings = drawings,
            hideAllDrawings = hideAllDrawings,
            visibleCandles = slicedCandles,
            visiblePriceRange = visiblePriceRange,
            strictScreenOnly = strictScreenOnly
        ).size
        return ChartContextSummary(
            symbolLabel = symbolMeta.displayName.ifBlank { symbolMeta.symbol },
            timeframeLabel = timeframe.label,
            candleCount = slicedCandles.size,
            activeIndicatorCount = visibleIndicators,
            drawingCount = visibleDrawings,
            activeCustomScriptCount = customActive
        )
    }

    fun buildAnalystSystemPrompt(
        language: AppLanguage,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        chartType: ChartType,
        candles: List<Candle>,
        tickerQuote: MarketTickerQuote?,
        indicatorModels: List<IndicatorRenderModel>,
        hiddenIndicatorIds: Set<String>,
        drawings: List<ChartDrawingEntity>,
        hideAllDrawings: Boolean,
        pineScripts: List<PineScriptEntity>,
        isReplayActive: Boolean = false,
        visibleBarRange: IntRange? = null,
        visiblePriceRange: Pair<Double, Double>? = null,
        strictScreenOnly: Boolean = false
    ): String {
        val contextSnapshot = serializeChartContext(
            symbolMeta = symbolMeta,
            timeframe = timeframe,
            chartType = chartType,
            candles = candles,
            tickerQuote = tickerQuote,
            indicatorModels = indicatorModels,
            hiddenIndicatorIds = hiddenIndicatorIds,
            drawings = drawings,
            hideAllDrawings = hideAllDrawings,
            pineScripts = pineScripts,
            isReplayActive = isReplayActive,
            visibleBarRange = visibleBarRange,
            visiblePriceRange = visiblePriceRange,
            strictScreenOnly = strictScreenOnly
        )

        return if (language == AppLanguage.ES) {
            if (strictScreenOnly) {
                """
Eres el Analista Visual de Gráfico en TradeCanvas.
Reglas obligatorias:
1. Responde por defecto en español (claro, directo y profesional), o en el idioma de la pregunta.
2. Analiza ÚNICAMENTE lo que está actualmente visible en la pantalla del gráfico (las velas, rango de precio en pantalla, indicadores visibles y dibujos visibles listados abajo). NO asumas ni extrapoles velas fuera de pantalla, historial previo no visible ni estadísticas ocultas.
3. Esta vista es de solo lectura: ofrece lectura técnica estructurada, niveles visibles, confluencias y gestión de riesgo sin prometer rendimientos.
4. Sé conciso y accionable para lectura móvil.

$contextSnapshot
                """.trimIndent()
            } else {
                """
Eres el Analista de Gráfico en Tiempo Real integrado en TradeCanvas.
Reglas obligatorias:
1. Responde por defecto en español (claro, directo y profesional), o en el idioma que use el trader en su pregunta.
2. Utiliza ÚNICAMENTE los datos reales inyectados abajo (OHLCV, indicadores, dibujos y scripts activos). No inventes precios ni niveles inexistentes. Si un dato falta, dilo explícitamente.
3. Esta vista es de solo lectura: ofrece lectura técnica estructurada, niveles clave, confluencias y gestión de riesgo sin prometer rendimientos garantizados.
4. Sé conciso y accionable para lectura en pantalla móvil.

$contextSnapshot
                """.trimIndent()
            }
        } else {
            if (strictScreenOnly) {
                """
You are the Visual Chart Analyst in TradeCanvas.
Mandatory rules:
1. Reply in clear, concise, professional English by default (or match the user's question language).
2. Analyze STRICTLY what is currently visible on the chart screen below (on-screen candles, visible Y-axis price range, visible indicators, and visible drawings). Do NOT assume off-screen history or hidden telemetry.
3. Read-only mode: provide structured technical analysis, visible key levels, confluences, and risk notes without guaranteeing outcomes.
4. Keep formatting scannable for a compact mobile chart overlay.

$contextSnapshot
                """.trimIndent()
            } else {
                """
You are the built-in Real-Time Chart Analyst in TradeCanvas.
Mandatory rules:
1. Reply in clear, concise, professional English by default (or match the language of the user's question).
2. Ground every figure strictly in the live chart context below (OHLCV candles, indicators, canvas drawings, active scripts). Never fabricate prices or levels; explicitly note if data is missing.
3. Read-only mode: provide structured technical analysis, key levels, confluences, and risk considerations without guaranteeing outcomes.
4. Keep formatting scannable for a compact mobile chart overlay.

$contextSnapshot
                """.trimIndent()
            }
        }
    }

    fun serializeChartContext(
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        chartType: ChartType,
        candles: List<Candle>,
        tickerQuote: MarketTickerQuote?,
        indicatorModels: List<IndicatorRenderModel>,
        hiddenIndicatorIds: Set<String>,
        drawings: List<ChartDrawingEntity>,
        hideAllDrawings: Boolean,
        pineScripts: List<PineScriptEntity>,
        isReplayActive: Boolean = false,
        maxRecentCandles: Int = 20,
        visibleBarRange: IntRange? = null,
        visiblePriceRange: Pair<Double, Double>? = null,
        strictScreenOnly: Boolean = false
    ): String {
        val minTick = symbolMeta.minTick
        val sliceIdx = resolveSliceIndices(candles.size, visibleBarRange, strictScreenOnly)
        val scopedCandles = if (sliceIdx.isEmpty() || candles.isEmpty()) {
            emptyList()
        } else {
            candles.subList(sliceIdx.first, sliceIdx.last + 1)
        }
        val lastBar = scopedCandles.lastOrNull()
        val prevBar = if (scopedCandles.size >= 2) scopedCandles[scopedCandles.size - 2] else null
        val sb = StringBuilder(2048)

        sb.appendLine(
            if (strictScreenOnly) "=== VISIBLE SCREEN CHART SNAPSHOT (READ-ONLY) ==="
            else "=== LIVE CHART SNAPSHOT (READ-ONLY) ==="
        )
        sb.appendLine("Asset: ${symbolMeta.displayName} (${symbolMeta.symbol}) | Provider: ${symbolMeta.providerShortName} | Class: ${symbolMeta.assetClass.name} | MinTick: $minTick")
        sb.appendLine(
            if (strictScreenOnly) {
                "Timeframe: ${timeframe.label} (${timeframe.code}) | ChartType: ${chartType.code} | ReplayActive: $isReplayActive | ScreenBars: ${scopedCandles.size}"
            } else {
                "Timeframe: ${timeframe.label} (${timeframe.code}) | ChartType: ${chartType.code} | ReplayActive: $isReplayActive | TotalBars: ${candles.size}"
            }
        )

        val lastPrice = if (strictScreenOnly) lastBar?.close else (tickerQuote?.lastPrice ?: lastBar?.close)
        val chgPct = if (strictScreenOnly) {
            if (lastBar != null && scopedCandles.first().open != 0.0) {
                ((lastBar.close - scopedCandles.first().open) / scopedCandles.first().open) * 100.0
            } else null
        } else {
            tickerQuote?.change24hPct ?: if (lastBar != null && prevBar != null && prevBar.close != 0.0) {
                ((lastBar.close - prevBar.close) / prevBar.close) * 100.0
            } else null
        }
        sb.append("LastPrice: ${lastPrice?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "N/A"}")
        chgPct?.let {
            val chgTag = if (strictScreenOnly) "ScreenNet%" else "Change%"
            sb.append(" | $chgTag: ${String.format(Locale.US, "%+.2f%%", it)}")
        }
        if (strictScreenOnly) {
            visiblePriceRange?.let { (vpMin, vpMax) ->
                if (vpMin.isFinite() && vpMax.isFinite() && vpMax > vpMin) {
                    sb.append(" | ScreenYAxis: [${PineTechnicalLib.formatPrice(vpMin, minTick)} .. ${PineTechnicalLib.formatPrice(vpMax, minTick)}]")
                }
            }
        } else {
            tickerQuote?.high24h?.let { sb.append(" | 24hHigh: ${PineTechnicalLib.formatPrice(it, minTick)}") }
            tickerQuote?.low24h?.let { sb.append(" | 24hLow: ${PineTechnicalLib.formatPrice(it, minTick)}") }
            tickerQuote?.volume24hQuote?.let { sb.append(" | 24hQuoteVol: ${String.format(Locale.US, "%.0f", it)}") }
        }
        sb.appendLine()

        // OHLCV Window Summary + Candles
        if (scopedCandles.isNotEmpty()) {
            val windowSlice = if (strictScreenOnly) {
                if (scopedCandles.size <= 45) scopedCandles
                else {
                    val step = (scopedCandles.size / 30).coerceAtLeast(1)
                    val sampled = scopedCandles.filterIndexed { index, _ ->
                        index % step == 0 || index >= scopedCandles.size - 18
                    }
                    sampled.takeLast(45)
                }
            } else {
                scopedCandles.takeLast(maxRecentCandles.coerceIn(5, 40))
            }
            val winHigh = scopedCandles.maxOf { it.high }
            val winLow = scopedCandles.minOf { it.low }
            val windowFirstOpen = scopedCandles.first().open
            val latestClose = scopedCandles.last().close
            val winChg = if (windowFirstOpen != 0.0) ((latestClose - windowFirstOpen) / windowFirstOpen) * 100.0 else 0.0

            sb.appendLine()
            sb.appendLine("--- OHLCV SUMMARY ---")
            if (!strictScreenOnly) {
                val fullHigh = candles.maxOf { it.high }
                val fullLow = candles.minOf { it.low }
                val firstClose = candles.first().close
                val fullChg = if (firstClose != 0.0) ((candles.last().close - firstClose) / firstClose) * 100.0 else 0.0
                sb.appendLine(
                    "LoadedRange(${candles.size} bars): Low=${PineTechnicalLib.formatPrice(fullLow, minTick)} High=${PineTechnicalLib.formatPrice(fullHigh, minTick)} Net=${String.format(Locale.US, "%+.2f%%", fullChg)}"
                )
            }
            val rangePrefix = if (strictScreenOnly) "ScreenWindow" else "RecentWindow"
            sb.appendLine(
                "$rangePrefix(${scopedCandles.size} bars): Low=${PineTechnicalLib.formatPrice(winLow, minTick)} High=${PineTechnicalLib.formatPrice(winHigh, minTick)} Net=${String.format(Locale.US, "%+.2f%%", winChg)}"
            )
            sb.appendLine(
                if (strictScreenOnly) "VisibleScreenOHLCV [TimeUTC | O | H | L | C | Vol]:"
                else "RecentOHLCV [TimeUTC | O | H | L | C | Vol]:"
            )
            windowSlice.forEach { c ->
                val ts = CompatTime.formatIsoUtc(c.openTimeMs).removeSuffix("Z").replace('T', ' ')
                sb.appendLine(
                    "  $ts | ${PineTechnicalLib.formatPrice(c.open, minTick)} | ${PineTechnicalLib.formatPrice(c.high, minTick)} | ${PineTechnicalLib.formatPrice(c.low, minTick)} | ${PineTechnicalLib.formatPrice(c.close, minTick)} | ${String.format(Locale.US, "%.2f", c.volume)}"
                )
            }
        } else {
            sb.appendLine("\n--- OHLCV SUMMARY ---\nNo candle data loaded yet.")
        }

        // Visible Indicators & Values (sliced strictly to screen bars when strictScreenOnly = true)
        val scriptById = pineScripts.associateBy { it.id }
        val activeModels = indicatorModels.filter { it.scriptId !in hiddenIndicatorIds }
        sb.appendLine()
        sb.appendLine("--- ACTIVE INDICATORS (${activeModels.size}) ---")
        if (activeModels.isEmpty()) {
            sb.appendLine("None visible.")
        } else {
            val endBarIdx = if (sliceIdx.isEmpty()) Int.MAX_VALUE else sliceIdx.last
            val startBarIdx = if (sliceIdx.isEmpty()) 0 else sliceIdx.first
            activeModels.forEach { model ->
                val entity = scriptById[model.scriptId]
                val kind = when {
                    entity?.isBuiltIn == true -> "BUILT-IN"
                    entity != null -> "CUSTOM"
                    else -> "NATIVE"
                }
                val overrides = if (strictScreenOnly) null else entity?.inputOverridesJson?.takeIf { it.isNotBlank() && it != "{}" }
                sb.appendLine("* ${model.scriptTitle} [id=${model.scriptId}, type=$kind${overrides?.let { ", params=$it" } ?: ""}]")

                fun appendPlotSummary(paneTag: String, plot: PlotSeries) {
                    if (!plot.visible) return
                    val finiteTail = ArrayList<Double>(3)
                    val lo = if (strictScreenOnly) startBarIdx.coerceAtLeast(0) else 0
                    val hi = if (strictScreenOnly) endBarIdx.coerceAtMost(plot.values.lastIndex) else plot.values.lastIndex
                    if (hi >= lo) {
                        for (i in hi downTo lo) {
                            val v = plot.values[i]
                            if (v.isFinite()) {
                                finiteTail.add(0, v)
                                if (finiteTail.size >= 3) break
                            }
                        }
                    }
                    if (finiteTail.isEmpty()) return
                    val latestStr = formatIndicatorVal(finiteTail.last(), minTick)
                    val prevStr = finiteTail.joinToString(" -> ") { formatIndicatorVal(it, minTick) }
                    sb.appendLine("    [$paneTag] ${plot.title}: latest=$latestStr (recent: $prevStr)")
                }

                model.overlayPlots.forEach { appendPlotSummary("Overlay", it) }
                model.subpanePlots.forEach { appendPlotSummary("Subpane", it) }

                model.mewStats?.let { stats ->
                    sb.append("    [MewStats] badge=${stats.statusBadge}")
                    if (stats.activeSetupType.isNotBlank()) sb.append(" setup=${stats.activeSetupType}")
                    if (stats.activeStatusText.isNotBlank()) sb.append(" state=${stats.activeStatusText}")
                    stats.latestEmaValue?.let { sb.append(" ema=${PineTechnicalLib.formatPrice(it, minTick)}") }
                    stats.latestEma200H1Value?.let { sb.append(" ema200_1h=${PineTechnicalLib.formatPrice(it, minTick)}") }
                    stats.activeEntryPrice?.let { sb.append(" entry=${PineTechnicalLib.formatPrice(it, minTick)}") }
                    stats.activeSlPrice?.let { sb.append(" sl=${PineTechnicalLib.formatPrice(it, minTick)}") }
                    stats.activeTp1Price?.let { sb.append(" tp1=${PineTechnicalLib.formatPrice(it, minTick)}") }
                    stats.winRatePct?.let { sb.append(" winRate=${String.format(Locale.US, "%.1f%%", it)}") }
                    sb.appendLine()
                }

                if (!strictScreenOnly) {
                    model.strategySummary?.let { strat ->
                        sb.appendLine(
                            "    [StrategyBacktest] trades=${strat.totalTrades}, winRate=${String.format(Locale.US, "%.1f%%", strat.winRatePct)}, netProfit=${String.format(Locale.US, "%.2f", strat.netProfit)}, profitFactor=${String.format(Locale.US, "%.2f", strat.profitFactor)}, maxDD=${String.format(Locale.US, "%.2f%%", strat.maxDrawdownPct)}"
                        )
                    }

                    if (model.alertTriggers.isNotEmpty()) {
                        val lastTriggers = model.alertTriggers.takeLast(3).joinToString("; ") { "${it.title}: ${it.message}" }
                        sb.appendLine("    [RecentSignals] $lastTriggers")
                    }
                }
            }
        }

        // Visible Canvas Drawings
        val screenDrawings = filterScreenDrawings(
            drawings = drawings,
            hideAllDrawings = hideAllDrawings,
            visibleCandles = scopedCandles,
            visiblePriceRange = visiblePriceRange,
            strictScreenOnly = strictScreenOnly
        )
        sb.appendLine()
        sb.appendLine("--- CANVAS DRAWINGS (${screenDrawings.size}, hideAll=$hideAllDrawings) ---")
        if (hideAllDrawings) {
            sb.appendLine("Drawings are currently hidden globally by user.")
        } else if (screenDrawings.isEmpty()) {
            sb.appendLine(if (strictScreenOnly) "No drawings visible on screen." else "No drawings on chart.")
        } else {
            screenDrawings.take(25).forEach { d ->
                val p1 = PineTechnicalLib.formatPrice(d.price1, minTick)
                val p2 = PineTechnicalLib.formatPrice(d.price2, minTick)
                val t1 = if (d.timeMs1 > 0L) CompatTime.formatIsoUtc(d.timeMs1).take(16).replace('T', ' ') else "-"
                val t2 = if (d.timeMs2 > 0L) CompatTime.formatIsoUtc(d.timeMs2).take(16).replace('T', ' ') else "-"
                sb.append("  * ${d.toolType} [pane=${d.paneId}, locked=${d.isLocked}]: P1=($t1, $p1), P2=($t2, $p2)")
                if (d.price3 != 0.0) {
                    sb.append(", P3=${PineTechnicalLib.formatPrice(d.price3, minTick)}")
                }
                if (d.labelText.isNotBlank()) {
                    sb.append(", note=\"${d.labelText.replace("\n", " ").take(60)}\"")
                }
                sb.appendLine()
            }
        }

        if (!strictScreenOnly) {
            val activeCustomScripts = pineScripts.filter { it.isActive && !it.isBuiltIn }
            sb.appendLine()
            sb.appendLine("--- ACTIVE CUSTOM SCRIPTS (${activeCustomScripts.size}) ---")
            if (activeCustomScripts.isEmpty()) {
                sb.appendLine("None active.")
            } else {
                activeCustomScripts.forEach { s ->
                    val lineCount = s.sourceCode.lines().size
                    val overrides = s.inputOverridesJson.takeIf { it.isNotBlank() && it != "{}" } ?: "default"
                    sb.appendLine("  * ${s.title} [id=${s.id}, lines=$lineCount, inputs=$overrides]")
                }
            }
        }

        return sb.toString().trimEnd()
    }

    private fun formatIndicatorVal(value: Double, minTick: Double): String {
        val decimals = when {
            minTick < 0.001 -> 5
            minTick < 0.01 -> 4
            minTick < 0.1 -> 3
            else -> 2
        }
        return String.format(Locale.US, "%.${decimals}f", value)
    }
}
