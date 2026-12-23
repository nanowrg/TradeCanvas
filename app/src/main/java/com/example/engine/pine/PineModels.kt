package com.example.engine.pine

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class PineLineStyle {
    SOLID, DASHED, DOTTED
}

enum class PineLabelStyle {
    LABEL_LEFT,
    LABEL_RIGHT,
    LABEL_UP,
    LABEL_DOWN,
    LABEL_LOWER_LEFT,
    NONE
}

enum class PineTextSize {
    TINY, SMALL, NORMAL, LARGE
}

enum class PineTablePosition {
    TOP_LEFT, TOP_CENTER, TOP_RIGHT,
    MIDDLE_LEFT, MIDDLE_CENTER, MIDDLE_RIGHT,
    BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
}

enum class PinePlotStyle {
    LINE, CIRCLES, HISTOGRAM
}

@Immutable
data class PlotSeries(
    val id: String,
    val title: String,
    val values: DoubleArray,
    val colors: Array<Color?>? = null,
    val defaultColor: Color,
    val lineWidth: Int = 2,
    val forceOverlay: Boolean = true,
    val style: PinePlotStyle = PinePlotStyle.LINE,
    val visible: Boolean = true
)

@Immutable
data class FillBand(
    val id: String,
    val seriesIdA: String,
    val upperThreshold: Double,
    val lowerThreshold: Double,
    val topColor: Color,
    val bottomColor: Color,
    val isOverbought: Boolean,
    val forceOverlay: Boolean = false
)

@Immutable
data class PineLine(
    val x1BarIndex: Int,
    val y1: Double,
    val x2BarIndex: Int,
    val y2: Double,
    val color: Color,
    val width: Int = 1,
    val style: PineLineStyle = PineLineStyle.SOLID,
    val forceOverlay: Boolean = true
)

@Immutable
data class PineBox(
    val leftBarIndex: Int,
    val topPrice: Double,
    val rightBarIndex: Int,
    val bottomPrice: Double,
    val borderColor: Color,
    val bgColor: Color,
    val borderWidth: Int = 1,
    val forceOverlay: Boolean = true
)

@Immutable
data class PineLabel(
    val barIndex: Int,
    val price: Double,
    val text: String,
    val style: PineLabelStyle = PineLabelStyle.LABEL_LEFT,
    val bgColor: Color,
    val textColor: Color,
    val size: PineTextSize = PineTextSize.SMALL,
    val forceOverlay: Boolean = true
)

@Immutable
data class PineTableCell(
    val row: Int,
    val col: Int,
    val text: String,
    val bgColor: Color,
    val textColor: Color,
    val textSize: PineTextSize = PineTextSize.SMALL
)

@Immutable
data class PineTable(
    val position: PineTablePosition,
    val rows: Int,
    val cols: Int,
    val bgColor: Color,
    val borderColor: Color,
    val borderWidth: Int,
    val cells: List<PineTableCell>
)

sealed class PineInputType {
    data class IntInput(val min: Int = Int.MIN_VALUE, val max: Int = Int.MAX_VALUE, val step: Int = 1) : PineInputType()
    data class FloatInput(val min: Double = -Double.MAX_VALUE, val max: Double = Double.MAX_VALUE, val step: Double = 0.1) : PineInputType()
    data object BoolInput : PineInputType()
    data class StringOptionsInput(val options: List<String>) : PineInputType()
    data object StringTextInput : PineInputType()
    data object ColorInput : PineInputType()
}

data class PineInputDef(
    val key: String,
    val title: String,
    val group: String,
    val type: PineInputType,
    val defaultValue: String
)

enum class DiagnosticSeverity { ERROR, WARNING, INFO }

@Immutable
data class PineDiagnostic(
    val line: Int,
    val message: String,
    val severity: DiagnosticSeverity
)

@Immutable
data class PineAlertTrigger(
    val title: String,
    val message: String,
    val barIndex: Int,
    val barTimeMs: Long
)

@Immutable
data class PineLogEntry(
    val level: String,
    val message: String,
    val barIndex: Int
)

@Immutable
data class MewStatsSummary(
    val winCount: Int = 0,
    val loseCount: Int = 0,
    val tp2Count: Int = 0,
    val noEntryCount: Int = 0,
    val openedCount: Int = 0,
    val isMewSupported: Boolean = false,
    val isOrbIndex: Boolean = false,
    val statusBadge: String = "",
    val latestEmaValue: Double? = null,
    val latestEma200H1Value: Double? = null,
    val activeDir: Int = 0,
    val activeSetupType: String = "",
    val activeSetupCount: Int = 0,
    val activeOrderState: Int = 0,
    val activeEntryPrice: Double? = null,
    val activeSlPrice: Double? = null,
    val activeTp1Price: Double? = null,
    val activeStatusText: String = ""
) {
    val winRatePct: Double?
        get() {
            val closed = winCount + loseCount
            return if (closed > 0) 100.0 * winCount / closed else null
        }
}

@Immutable
data class StrategyTradeMarker(
    val barIndex: Int,
    val price: Double,
    val direction: String, // "LONG" or "SHORT"
    val isEntry: Boolean,
    val label: String,
    val pnlUsd: Double = 0.0,
    val pnlPct: Double = 0.0
)

@Immutable
data class StrategyBacktestSummary(
    val initialCapital: Double = 10_000.0,
    val netProfit: Double = 0.0,
    val netProfitPct: Double = 0.0,
    val winRatePct: Double = 0.0,
    val profitFactor: Double = 0.0,
    val maxDrawdownPct: Double = 0.0,
    val totalTrades: Int = 0,
    val winningTrades: Int = 0,
    val losingTrades: Int = 0,
    val trades: List<StrategyTradeMarker> = emptyList()
)

@Immutable
data class IndicatorRenderModel(
    val scriptId: String,
    val scriptTitle: String,
    val overlayPlots: List<PlotSeries> = emptyList(),
    val subpanePlots: List<PlotSeries> = emptyList(),
    val subpaneFills: List<FillBand> = emptyList(),
    val lines: List<PineLine> = emptyList(),
    val boxes: List<PineBox> = emptyList(),
    val labels: List<PineLabel> = emptyList(),
    val tables: List<PineTable> = emptyList(),
    val alertTriggers: List<PineAlertTrigger> = emptyList(),
    val diagnostics: List<PineDiagnostic> = emptyList(),
    val logs: List<PineLogEntry> = emptyList(),
    val mewStats: MewStatsSummary? = null,
    val strategySummary: StrategyBacktestSummary? = null,
    val hasSubpane: Boolean = false
)

object PlotStyleOverrides {
    fun colorKey(index: Int): String = "__plot_color_$index"
    fun widthKey(index: Int): String = "__plot_width_$index"
    fun visibleKey(index: Int): String = "__plot_visible_$index"

    fun parseColorLong(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val t = raw.trim()
        return if (t.startsWith("0x", ignoreCase = true)) {
            t.substring(2).toLongOrNull(16)
        } else if (t.startsWith("#")) {
            val hex = t.substring(1)
            when (hex.length) {
                6 -> ("FF$hex").toLongOrNull(16)
                8 -> hex.toLongOrNull(16)
                else -> null
            }
        } else {
            t.toLongOrNull()
        }
    }

    fun applyToModel(model: IndicatorRenderModel, overridesJson: String): IndicatorRenderModel {
        if (overridesJson.isBlank() || overridesJson == "{}") return model
        val obj = runCatching { org.json.JSONObject(overridesJson) }.getOrNull() ?: return model
        if (obj.length() == 0) return model

        val overlayCount = model.overlayPlots.size
        fun applyAt(idx: Int, plot: PlotSeries): PlotSeries {
            val cHex = parseColorLong(obj.optString(colorKey(idx), ""))
            val widthStr = obj.optString(widthKey(idx), "")
            val lineWidth = widthStr.toIntOrNull()?.coerceIn(1, 6) ?: plot.lineWidth
            val visStr = obj.optString(visibleKey(idx), "")
            val visible = when {
                visStr.equals("false", ignoreCase = true) -> false
                visStr.equals("true", ignoreCase = true) -> true
                else -> plot.visible
            }
            val nextColor = if (cHex != null) Color(cHex) else plot.defaultColor
            return if (nextColor != plot.defaultColor || lineWidth != plot.lineWidth || visible != plot.visible) {
                plot.copy(
                    defaultColor = nextColor,
                    colors = if (cHex != null) null else plot.colors,
                    lineWidth = lineWidth,
                    visible = visible
                )
            } else {
                plot
            }
        }

        val nextOverlay = model.overlayPlots.mapIndexed { idx, p -> applyAt(idx, p) }
        val nextSubpane = model.subpanePlots.mapIndexed { idx, p -> applyAt(overlayCount + idx, p) }
        return model.copy(overlayPlots = nextOverlay, subpanePlots = nextSubpane)
    }
}
