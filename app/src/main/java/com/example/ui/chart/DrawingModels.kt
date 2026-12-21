package com.example.ui.chart

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import com.example.data.local.ChartDrawingEntity
import java.util.Locale
import kotlin.math.abs

enum class DrawingToolCategory {
    LINES,
    GANN_FIB,
    CHANNELS_PITCHFORK,
    PATTERNS_ELLIOTT,
    PROJECTION_RISK_MEASURE,
    SHAPES_BRUSHES,
    TEXT_NOTES_STICKERS
}

enum class DrawingToolType(
    val isSinglePoint: Boolean,
    val category: DrawingToolCategory,
    val requiredPoints: Int,
    val searchAliases: String = ""
) {
    NONE(true, DrawingToolCategory.LINES, 0, "cursor pointer flecha seleccionar"),

    // 1. Lines & Rays (10)
    HORIZONTAL_LINE(true, DrawingToolCategory.LINES, 1, "horizontal line linea nivel soporte resistencia"),
    HORIZONTAL_RAY(true, DrawingToolCategory.LINES, 1, "horizontal ray rayo semirrecta"),
    VERTICAL_LINE(true, DrawingToolCategory.LINES, 1, "vertical line linea tiempo fecha"),
    CROSS_LINE(true, DrawingToolCategory.LINES, 1, "cross line cruz eje"),
    TREND_LINE(false, DrawingToolCategory.LINES, 2, "trend line linea tendencia diagonal"),
    RAY(false, DrawingToolCategory.LINES, 2, "ray rayo proyeccion"),
    EXTENDED_LINE(false, DrawingToolCategory.LINES, 2, "extended line extendida infinita"),
    INFO_LINE(false, DrawingToolCategory.LINES, 2, "info line medida angulo porcentaje"),
    TREND_ANGLE(false, DrawingToolCategory.LINES, 2, "trend angle angulo grados"),
    ARROW_LINE(false, DrawingToolCategory.LINES, 2, "arrow line flecha vector"),

    // 2. Gann & Fibonacci (11)
    FIB_RETRACEMENT(false, DrawingToolCategory.GANN_FIB, 2, "fib fibonacci retracement retroceso 0.618 0.5"),
    FIB_EXTENSION(false, DrawingToolCategory.GANN_FIB, 3, "fib fibonacci extension trend based"),
    FIB_CHANNEL(false, DrawingToolCategory.GANN_FIB, 3, "fib fibonacci channel canal"),
    FIB_TIME_ZONE(false, DrawingToolCategory.GANN_FIB, 2, "fib fibonacci time zone zonas tiempo"),
    TREND_BASED_FIB_TIME(false, DrawingToolCategory.GANN_FIB, 3, "fib fibonacci trend based time tiempo 3pts"),
    FIB_CIRCLES(false, DrawingToolCategory.GANN_FIB, 2, "fib fibonacci circles circulos"),
    FIB_ARCS(false, DrawingToolCategory.GANN_FIB, 2, "fib fibonacci spiral arcs arcos espiral"),
    FIB_WEDGE(false, DrawingToolCategory.GANN_FIB, 3, "fib fibonacci wedge cuna abanico"),
    GANN_BOX(false, DrawingToolCategory.GANN_FIB, 2, "gann box caja cuadricula"),
    GANN_FAN(false, DrawingToolCategory.GANN_FIB, 2, "gann fan abanico angulos 1x1"),
    GANN_SQUARE(false, DrawingToolCategory.GANN_FIB, 2, "gann square cuadrado"),

    // 3. Channels & Pitchfork (8)
    PARALLEL_CHANNEL(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "parallel channel canal paralelo"),
    REGRESSION_CHANNEL(false, DrawingToolCategory.CHANNELS_PITCHFORK, 2, "regression channel regresion lineal"),
    DISJOINT_CHANNEL(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "disjoint channel canal disjunto"),
    FLAT_TOP_BOTTOM_CHANNEL(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "flat top bottom channel plano techo suelo"),
    PITCHFORK(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "pitchfork andrews tridente horquilla"),
    SCHIFF_PITCHFORK(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "schiff pitchfork tridente"),
    MODIFIED_SCHIFF_PITCHFORK(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "modified schiff pitchfork tridente modificado"),
    INSIDE_PITCHFORK(false, DrawingToolCategory.CHANNELS_PITCHFORK, 3, "inside pitchfork tridente interior"),

    // 4. Patterns & Elliott Waves (10)
    XABCD_PATTERN(false, DrawingToolCategory.PATTERNS_ELLIOTT, 5, "xabcd harmonic patron armonico gartley bat"),
    CYPHER_PATTERN(false, DrawingToolCategory.PATTERNS_ELLIOTT, 5, "cypher harmonic patron armonico"),
    ABCD_PATTERN(false, DrawingToolCategory.PATTERNS_ELLIOTT, 4, "abcd harmonic patron armonico"),
    THREE_DRIVES(false, DrawingToolCategory.PATTERNS_ELLIOTT, 6, "three drives tres impulsos armonico"),
    HEAD_SHOULDERS(false, DrawingToolCategory.PATTERNS_ELLIOTT, 7, "head shoulders hombro cabeza"),
    ELLIOTT_IMPULSE(false, DrawingToolCategory.PATTERNS_ELLIOTT, 6, "elliott impulse onda 12345 impulso"),
    ELLIOTT_CORRECTION(false, DrawingToolCategory.PATTERNS_ELLIOTT, 4, "elliott correction onda abc correccion"),
    ELLIOTT_TRIPLE_COMBO(false, DrawingToolCategory.PATTERNS_ELLIOTT, 6, "elliott triple combo wxyxz onda"),
    CYCLIC_LINES(false, DrawingToolCategory.PATTERNS_ELLIOTT, 2, "cyclic lines lineas ciclicas tiempo"),
    TIME_CYCLES(false, DrawingToolCategory.PATTERNS_ELLIOTT, 2, "time cycles ciclos tiempo ondas"),

    // 5. Projection, Risk & Measurement (11)
    LONG_POSITION(true, DrawingToolCategory.PROJECTION_RISK_MEASURE, 3, "long position compra riesgo rr risk reward"),
    SHORT_POSITION(true, DrawingToolCategory.PROJECTION_RISK_MEASURE, 3, "short position venta corto riesgo rr risk reward"),
    PRICE_RANGE(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "price range rango precio porcentaje"),
    DATE_RANGE(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "date range rango fecha barras"),
    DATE_PRICE_RANGE(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "date price range rango fecha precio"),
    FORECAST(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "forecast pronostico proyeccion target"),
    PROJECTION(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 3, "projection proyeccion cono 3pts"),
    GHOST_FEED(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "ghost feed barras fantasma"),
    BARS_PATTERN(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "bars pattern patron velas"),
    ANCHORED_VWAP(true, DrawingToolCategory.PROJECTION_RISK_MEASURE, 1, "anchored vwap volumen ponderado"),
    ANCHORED_VOLUME_PROFILE(false, DrawingToolCategory.PROJECTION_RISK_MEASURE, 2, "anchored volume profile perfil volumen poc vah val"),

    // 6. Shapes & Brushes (9)
    RECTANGLE(false, DrawingToolCategory.SHAPES_BRUSHES, 2, "rectangle rectangulo caja zona oferta demanda"),
    ROTATED_RECTANGLE(false, DrawingToolCategory.SHAPES_BRUSHES, 3, "rotated rectangle rectangulo rotado inclinado"),
    TRIANGLE(false, DrawingToolCategory.SHAPES_BRUSHES, 3, "triangle triangulo"),
    ELLIPSE(false, DrawingToolCategory.SHAPES_BRUSHES, 2, "ellipse circulo ovalo"),
    ARC(false, DrawingToolCategory.SHAPES_BRUSHES, 2, "arc arco curva"),
    CURVE(false, DrawingToolCategory.SHAPES_BRUSHES, 2, "curve bezier curva"),
    POLYLINE(false, DrawingToolCategory.SHAPES_BRUSHES, 0, "polyline polilinea ruta vertices"),
    BRUSH(false, DrawingToolCategory.SHAPES_BRUSHES, 0, "brush pincel trazo libre freehand"),
    HIGHLIGHTER(false, DrawingToolCategory.SHAPES_BRUSHES, 0, "highlighter resaltador marcador"),

    // 7. Text, Notes, Labels & Stickers (12)
    TEXT_NOTE(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "text note nota texto"),
    ANCHORED_TEXT(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "anchored text texto anclado"),
    PRICE_LABEL(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "price label etiqueta precio"),
    PRICE_NOTE(false, DrawingToolCategory.TEXT_NOTES_STICKERS, 2, "price note nota precio conector"),
    CALLOUT(false, DrawingToolCategory.TEXT_NOTES_STICKERS, 2, "callout globo comentario"),
    ARROW_UP(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "arrow up flecha arriba alcista"),
    ARROW_DOWN(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "arrow down flecha abajo bajista"),
    FLAG_MARK(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "flag mark bandera marcador"),
    STICKER_BULL(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "sticker bull toro alcista emoji"),
    STICKER_BEAR(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "sticker bear oso bajista emoji"),
    STICKER_ALERT(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "sticker alert alerta campana emoji"),
    STICKER_TARGET(true, DrawingToolCategory.TEXT_NOTES_STICKERS, 1, "sticker target objetivo diana emoji");

    val isFreehand: Boolean
        get() = this == BRUSH || this == HIGHLIGHTER

    val isVariablePolyline: Boolean
        get() = this == POLYLINE

    val isMultiVertexPattern: Boolean
        get() = this == XABCD_PATTERN ||
            this == CYPHER_PATTERN ||
            this == ABCD_PATTERN ||
            this == THREE_DRIVES ||
            this == HEAD_SHOULDERS ||
            this == ELLIOTT_IMPULSE ||
            this == ELLIOTT_CORRECTION ||
            this == ELLIOTT_TRIPLE_COMBO

    val isPitchforkTool: Boolean
        get() = this == PITCHFORK ||
            this == SCHIFF_PITCHFORK ||
            this == MODIFIED_SCHIFF_PITCHFORK ||
            this == INSIDE_PITCHFORK

    val isChannelTool: Boolean
        get() = this == PARALLEL_CHANNEL ||
            this == FIB_CHANNEL ||
            this == DISJOINT_CHANNEL ||
            this == FLAT_TOP_BOTTOM_CHANNEL

    val isNotePromptTool: Boolean
        get() = this == TEXT_NOTE ||
            this == ANCHORED_TEXT ||
            this == CALLOUT ||
            this == PRICE_NOTE

    val usesDefaultLongShortPlacement: Boolean
        get() = this == LONG_POSITION || this == SHORT_POSITION

    val supportsOffsetParallelChannel: Boolean
        get() = this == PARALLEL_CHANNEL ||
            this == FIB_CHANNEL ||
            this == FLAT_TOP_BOTTOM_CHANNEL

    val supportsThirdHandle: Boolean
        get() = this == LONG_POSITION ||
            this == SHORT_POSITION ||
            isChannelTool ||
            isPitchforkTool ||
            this == FIB_EXTENSION ||
            this == TREND_BASED_FIB_TIME ||
            this == FIB_WEDGE ||
            this == TRIANGLE ||
            this == ROTATED_RECTANGLE ||
            this == PROJECTION

    val usesDirectThreePointFlow: Boolean
        get() = isChannelTool ||
            isPitchforkTool ||
            this == FIB_EXTENSION ||
            this == TREND_BASED_FIB_TIME ||
            this == FIB_WEDGE ||
            this == TRIANGLE ||
            this == ROTATED_RECTANGLE ||
            this == PROJECTION

    val supportsFreeTimeThirdAnchor: Boolean
        get() = isPitchforkTool ||
            this == FIB_EXTENSION ||
            this == TREND_BASED_FIB_TIME ||
            this == FIB_WEDGE ||
            this == TRIANGLE ||
            this == ROTATED_RECTANGLE ||
            this == DISJOINT_CHANNEL ||
            this == PROJECTION

    val supportsAngleSnap: Boolean
        get() = this == TREND_LINE ||
            this == RAY ||
            this == EXTENDED_LINE ||
            this == INFO_LINE ||
            this == TREND_ANGLE ||
            this == ARROW_LINE ||
            isChannelTool ||
            this == FORECAST ||
            this == PROJECTION ||
            this == ROTATED_RECTANGLE ||
            this == FIB_WEDGE

    fun badgeLabel(isSpanish: Boolean): String = when {
        isFreehand -> if (isSpanish) "Trazo libre" else "Freehand"
        isVariablePolyline -> if (isSpanish) "Multi pts" else "Multi pts"
        this == LONG_POSITION || this == SHORT_POSITION -> "1/3 pts"
        isSinglePoint -> if (isSpanish) "1 toque" else "1 tap"
        else -> "$requiredPoints pts"
    }

    companion object {
        fun fromName(raw: String): DrawingToolType =
            entries.firstOrNull { it.name == raw } ?: NONE

        val allDrawableTools: List<DrawingToolType> =
            entries.filter { it != NONE }

        val lineTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.LINES }

        val gannAndFibTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.GANN_FIB }

        val channelAndPitchforkTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.CHANNELS_PITCHFORK }

        val patternAndWaveTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.PATTERNS_ELLIOTT }

        val projectionAndMeasureTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.PROJECTION_RISK_MEASURE }

        val shapeAndBrushTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.SHAPES_BRUSHES }

        val textAndStickerTools: List<DrawingToolType> =
            allDrawableTools.filter { it.category == DrawingToolCategory.TEXT_NOTES_STICKERS }

        // Compatibility aliases
        val fibAndChannelTools: List<DrawingToolType> = channelAndPitchforkTools + gannAndFibTools
        val shapeAndTextTools: List<DrawingToolType> = shapeAndBrushTools + textAndStickerTools
        val measureAndPositionTools: List<DrawingToolType> = projectionAndMeasureTools
    }
}

enum class DrawingLineStyle {
    SOLID,
    DASHED,
    DOTTED;

    companion object {
        fun fromName(raw: String): DrawingLineStyle =
            entries.firstOrNull { it.name == raw } ?: SOLID
    }
}

enum class MagnetMode(val code: String) {
    OFF("OFF"),
    WEAK("WEAK"),
    STRONG("STRONG");

    val isEnabled: Boolean get() = this != OFF

    companion object {
        fun fromCode(raw: String): MagnetMode =
            entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) } ?: STRONG
    }
}

enum class FibRatioPreset(
    val id: String,
    val labelEs: String,
    val labelEn: String,
    val retracementLevels: List<Double>,
    val extensionLevels: List<Double>
) {
    STANDARD(
        id = "STANDARD",
        labelEs = "Estándar",
        labelEn = "Standard",
        retracementLevels = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0),
        extensionLevels = listOf(0.0, 0.382, 0.618, 1.0, 1.272, 1.618, 2.618)
    ),
    GOLDEN_POCKET(
        id = "GOLDEN_POCKET",
        labelEs = "Golden Pocket",
        labelEn = "Golden Pocket",
        retracementLevels = listOf(0.0, 0.382, 0.5, 0.618, 0.65, 0.786, 1.0),
        extensionLevels = listOf(0.0, 0.618, 0.65, 1.0, 1.618)
    ),
    OTE(
        id = "OTE",
        labelEs = "OTE Inst.",
        labelEn = "OTE Inst.",
        retracementLevels = listOf(0.0, 0.5, 0.618, 0.705, 0.786, 1.0),
        extensionLevels = listOf(0.0, 0.618, 0.705, 0.786, 1.0, 1.618)
    ),
    SCALP_EXT(
        id = "SCALP_EXT",
        labelEs = "Scalp Ext.",
        labelEn = "Scalp Ext.",
        retracementLevels = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0, 1.272, 1.618),
        extensionLevels = listOf(0.0, 0.5, 1.0, 1.272, 1.414, 1.618, 2.0, 2.618)
    );

    companion object {
        fun fromId(raw: String): FibRatioPreset =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: STANDARD

        fun parseCustomLevels(raw: String): List<Double> {
            if (raw.isBlank()) return emptyList()
            return raw.split(',', ';', ' ')
                .mapNotNull { token ->
                    token.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it.isFinite() && it in -5.0..10.0 }
                }
                .distinct()
                .sorted()
                .take(16)
        }

        fun formatLevels(levels: List<Double>): String =
            levels.joinToString(", ") { String.format(Locale.US, "%.3f", it).trimEnd('0').trimEnd('.') }
    }
}

data class DrawingStyleConfig(
    val fillAlpha: Float = 0.16f,
    val extendLeft: Boolean = false,
    val extendRight: Boolean = false,
    val showMidline: Boolean = true,
    val showLabels: Boolean = true,
    val fibPresetId: String = "STANDARD",
    val customFibLevels: List<Double> = emptyList(),
    val isHidden: Boolean = false,
    val accountSize: Double = 10_000.0,
    val riskPercent: Double = 1.0,
    val showPosRatio: Boolean = true,
    val showPosSideOutcome: Boolean = true,
    val showPosQty: Boolean = true,
    val showPosTargets: Boolean = true,
    val posProfitColorHex: Long? = null,
    val posLossColorHex: Long? = null,
    val posEntryColorHex: Long? = null
) {
    fun effectiveFibLevels(isExtension: Boolean = false): List<Double> {
        if (customFibLevels.isNotEmpty()) return customFibLevels
        val preset = FibRatioPreset.fromId(fibPresetId)
        return if (isExtension) preset.extensionLevels else preset.retracementLevels
    }

    val isPositionRatioOnly: Boolean
        get() = showLabels && showPosRatio && !showPosSideOutcome && !showPosQty && !showPosTargets

    fun withPositionColorsFromPrefs(profitHex: Long, lossHex: Long, entryHex: Long): DrawingStyleConfig =
        copy(
            posProfitColorHex = posProfitColorHex ?: profitHex.takeIf { it > 0L },
            posLossColorHex = posLossColorHex ?: lossHex.takeIf { it > 0L },
            posEntryColorHex = posEntryColorHex ?: entryHex.takeIf { it > 0L }
        )

    fun toJson(): String {
        val alphaStr = String.format(Locale.US, "%.2f", fillAlpha.coerceIn(0f, 0.85f))
        val safePreset = fibPresetId.replace("\"", "").ifBlank { "STANDARD" }
        val levelsStr = customFibLevels.joinToString(",") { String.format(Locale.US, "%.4f", it) }
        val safeAcct = accountSize.takeIf { it.isFinite() && it > 0.0 } ?: 10_000.0
        val safeRisk = riskPercent.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.01, 100.0) ?: 1.0
        val acctStr = String.format(Locale.US, "%.2f", safeAcct)
        val riskStr = String.format(Locale.US, "%.2f", safeRisk)
        val profitJson = posProfitColorHex?.takeIf { it > 0L }?.let { ",\"posProfitColorHex\":$it" }.orEmpty()
        val lossJson = posLossColorHex?.takeIf { it > 0L }?.let { ",\"posLossColorHex\":$it" }.orEmpty()
        val entryJson = posEntryColorHex?.takeIf { it > 0L }?.let { ",\"posEntryColorHex\":$it" }.orEmpty()
        return "{\"fillAlpha\":$alphaStr,\"extendLeft\":$extendLeft,\"extendRight\":$extendRight,\"showMidline\":$showMidline,\"showLabels\":$showLabels,\"fibPresetId\":\"$safePreset\",\"customFibLevels\":[$levelsStr],\"isHidden\":$isHidden,\"accountSize\":$acctStr,\"riskPercent\":$riskStr,\"showPosRatio\":$showPosRatio,\"showPosSideOutcome\":$showPosSideOutcome,\"showPosQty\":$showPosQty,\"showPosTargets\":$showPosTargets$profitJson$lossJson$entryJson}"
    }

    companion object {
        private val fillAlphaRx = Regex("\"fillAlpha\"\\s*:\\s*([-0-9.]+)")
        private val extendLeftRx = Regex("\"extendLeft\"\\s*:\\s*(true|false)")
        private val extendRightRx = Regex("\"extendRight\"\\s*:\\s*(true|false)")
        private val showMidlineRx = Regex("\"showMidline\"\\s*:\\s*(true|false)")
        private val showLabelsRx = Regex("\"showLabels\"\\s*:\\s*(true|false)")
        private val fibPresetRx = Regex("\"fibPresetId\"\\s*:\\s*\"([^\"]+)\"")
        private val customFibRx = Regex("\"customFibLevels\"\\s*:\\s*\\[([^\\]]*)\\]")
        private val isHiddenRx = Regex("\"isHidden\"\\s*:\\s*(true|false)")
        private val accountSizeRx = Regex("\"accountSize\"\\s*:\\s*([-0-9eE.+]+)")
        private val riskPercentRx = Regex("\"riskPercent\"\\s*:\\s*([-0-9eE.+]+)")
        private val showPosRatioRx = Regex("\"showPosRatio\"\\s*:\\s*(true|false)")
        private val showPosSideOutcomeRx = Regex("\"showPosSideOutcome\"\\s*:\\s*(true|false)")
        private val showPosQtyRx = Regex("\"showPosQty\"\\s*:\\s*(true|false)")
        private val showPosTargetsRx = Regex("\"showPosTargets\"\\s*:\\s*(true|false)")
        private val posProfitColorRx = Regex("\"posProfitColorHex\"\\s*:\\s*(\\d+)")
        private val posLossColorRx = Regex("\"posLossColorHex\"\\s*:\\s*(\\d+)")
        private val posEntryColorRx = Regex("\"posEntryColorHex\"\\s*:\\s*(\\d+)")

        fun fromJson(raw: String): DrawingStyleConfig {
            if (raw.isBlank() || raw == "{}") return DrawingStyleConfig()
            val fillAlpha = fillAlphaRx.find(raw)?.groupValues?.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 0.85f) ?: 0.16f
            val extendLeft = extendLeftRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: false
            val extendRight = extendRightRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: false
            val showMidline = showMidlineRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val showLabels = showLabelsRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val fibPresetId = fibPresetRx.find(raw)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "STANDARD"
            val isHidden = isHiddenRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: false
            val accountSize = accountSizeRx.find(raw)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it > 0.0 } ?: 10_000.0
            val riskPercent = riskPercentRx.find(raw)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.01, 100.0) ?: 1.0
            val showPosRatio = showPosRatioRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val showPosSideOutcome = showPosSideOutcomeRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val showPosQty = showPosQtyRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val showPosTargets = showPosTargetsRx.find(raw)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            val posProfitColorHex = posProfitColorRx.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            val posLossColorHex = posLossColorRx.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            val posEntryColorHex = posEntryColorRx.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            val customFibLevels = customFibRx.find(raw)?.groupValues?.getOrNull(1)
                ?.split(',')
                ?.mapNotNull { it.trim().toDoubleOrNull()?.takeIf { d -> d.isFinite() } }
                ?.distinct()
                ?.take(16)
                ?: emptyList()
            return DrawingStyleConfig(
                fillAlpha = fillAlpha,
                extendLeft = extendLeft,
                extendRight = extendRight,
                showMidline = showMidline,
                showLabels = showLabels,
                fibPresetId = fibPresetId,
                customFibLevels = customFibLevels,
                isHidden = isHidden,
                accountSize = accountSize,
                riskPercent = riskPercent,
                showPosRatio = showPosRatio,
                showPosSideOutcome = showPosSideOutcome,
                showPosQty = showPosQty,
                showPosTargets = showPosTargets,
                posProfitColorHex = posProfitColorHex,
                posLossColorHex = posLossColorHex,
                posEntryColorHex = posEntryColorHex
            )
        }
    }
}

data class DrawingTemplate(
    val id: String,
    val name: String,
    val toolType: String = "",
    val colorHex: Long = 0xFFCCFF00L,
    val strokeWidth: Float = 2.5f,
    val lineStyle: String = "SOLID",
    val styleConfig: DrawingStyleConfig = DrawingStyleConfig(),
    val isBuiltIn: Boolean = false
)

data class IndicatorTemplate(
    val id: String,
    val name: String,
    val descriptionEs: String = "",
    val descriptionEn: String = "",
    val indicatorIds: List<String>,
    val isBuiltIn: Boolean = false
)

object BuiltInTemplates {
    val drawingTemplates: List<DrawingTemplate> = listOf(
        DrawingTemplate(
            id = "tpl_golden_pocket",
            name = "Golden Pocket 0.618-0.65",
            toolType = DrawingToolType.FIB_RETRACEMENT.name,
            colorHex = 0xFFFACC15L,
            strokeWidth = 2.0f,
            lineStyle = DrawingLineStyle.SOLID.name,
            styleConfig = DrawingStyleConfig(
                fillAlpha = 0.22f,
                extendRight = true,
                showLabels = true,
                fibPresetId = FibRatioPreset.GOLDEN_POCKET.id,
                customFibLevels = FibRatioPreset.GOLDEN_POCKET.retracementLevels
            ),
            isBuiltIn = true
        ),
        DrawingTemplate(
            id = "tpl_ote_institutional",
            name = "OTE Institucional",
            toolType = DrawingToolType.FIB_RETRACEMENT.name,
            colorHex = 0xFF2962FFL,
            strokeWidth = 2.0f,
            lineStyle = DrawingLineStyle.SOLID.name,
            styleConfig = DrawingStyleConfig(
                fillAlpha = 0.20f,
                extendRight = true,
                showLabels = true,
                fibPresetId = FibRatioPreset.OTE.id,
                customFibLevels = FibRatioPreset.OTE.retracementLevels
            ),
            isBuiltIn = true
        ),
        DrawingTemplate(
            id = "tpl_scalp_ext",
            name = "Scalp Ext 1.618",
            toolType = DrawingToolType.FIB_EXTENSION.name,
            colorHex = 0xFFCCFF00L,
            strokeWidth = 2.5f,
            lineStyle = DrawingLineStyle.SOLID.name,
            styleConfig = DrawingStyleConfig(
                fillAlpha = 0.16f,
                extendRight = true,
                showLabels = true,
                fibPresetId = FibRatioPreset.SCALP_EXT.id,
                customFibLevels = FibRatioPreset.SCALP_EXT.extensionLevels
            ),
            isBuiltIn = true
        ),
        DrawingTemplate(
            id = "tpl_demand_zone",
            name = "Zona Demanda Limpia",
            toolType = DrawingToolType.RECTANGLE.name,
            colorHex = 0xFF00E676L,
            strokeWidth = 1.5f,
            lineStyle = DrawingLineStyle.SOLID.name,
            styleConfig = DrawingStyleConfig(
                fillAlpha = 0.22f,
                extendRight = true,
                showMidline = true,
                showLabels = true
            ),
            isBuiltIn = true
        ),
        DrawingTemplate(
            id = "tpl_clean_channel",
            name = "Canal Discreto",
            toolType = DrawingToolType.PARALLEL_CHANNEL.name,
            colorHex = 0xFFA855F7L,
            strokeWidth = 2.0f,
            lineStyle = DrawingLineStyle.DASHED.name,
            styleConfig = DrawingStyleConfig(
                fillAlpha = 0.12f,
                extendRight = false,
                showMidline = true,
                showLabels = true
            ),
            isBuiltIn = true
        )
    )

    val indicatorTemplates: List<IndicatorTemplate> = listOf(
        IndicatorTemplate(
            id = "ind_tpl_scalping",
            name = "Scalping EMA + VWAP + RSI",
            descriptionEs = "Cruce rápido intraday + RSI 14",
            descriptionEn = "Fast intraday EMA + VWAP + RSI",
            indicatorIds = listOf("cat_ema_ribbon", "cat_vwap", "cat_rsi"),
            isBuiltIn = true
        ),
        IndicatorTemplate(
            id = "ind_tpl_breakout",
            name = "Breakout SuperTrend + BB + ATR",
            descriptionEs = "Volatilidad y rupturas limpias",
            descriptionEn = "Volatility bands & SuperTrend",
            indicatorIds = listOf("cat_supertrend", "cat_bb", "cat_atr"),
            isBuiltIn = true
        ),
        IndicatorTemplate(
            id = "ind_tpl_momentum",
            name = "Momentum MACD + StochRSI",
            descriptionEs = "Confirmación doble de impulso",
            descriptionEn = "Dual momentum oscillators",
            indicatorIds = listOf("cat_macd", "cat_stoch_rsi"),
            isBuiltIn = true
        ),
        IndicatorTemplate(
            id = "ind_tpl_mew_pro",
            name = "Mew Evo + EMA200 + RSI",
            descriptionEs = "Setup completo institucional",
            descriptionEn = "Full Mew Evo institutional setup",
            indicatorIds = listOf("builtin_mew_evo_v4", "cat_ema200", "cat_rsi"),
            isBuiltIn = true
        )
    )
}

object TemplateJsonCodec {
    fun encodeDrawingTemplates(list: List<DrawingTemplate>): String {
        val customOnly = list.filter { !it.isBuiltIn }
        if (customOnly.isEmpty()) return "[]"
        val arr = org.json.JSONArray()
        customOnly.forEach { t ->
            val obj = org.json.JSONObject()
            obj.put("id", t.id)
            obj.put("name", t.name)
            obj.put("toolType", t.toolType)
            obj.put("colorHex", t.colorHex)
            obj.put("strokeWidth", t.strokeWidth.toDouble())
            obj.put("lineStyle", t.lineStyle)
            obj.put("styleConfigJson", t.styleConfig.toJson())
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeDrawingTemplates(raw: String): List<DrawingTemplate> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    add(
                        DrawingTemplate(
                            id = id,
                            name = name,
                            toolType = o.optString("toolType", ""),
                            colorHex = o.optLong("colorHex", 0xFFCCFF00L),
                            strokeWidth = o.optDouble("strokeWidth", 2.5).toFloat().coerceIn(1f, 8f),
                            lineStyle = o.optString("lineStyle", "SOLID"),
                            styleConfig = DrawingStyleConfig.fromJson(o.optString("styleConfigJson", "{}")),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeIndicatorTemplates(list: List<IndicatorTemplate>): String {
        val customOnly = list.filter { !it.isBuiltIn }
        if (customOnly.isEmpty()) return "[]"
        val arr = org.json.JSONArray()
        customOnly.forEach { t ->
            val obj = org.json.JSONObject()
            obj.put("id", t.id)
            obj.put("name", t.name)
            val idsArr = org.json.JSONArray()
            t.indicatorIds.forEach { idsArr.put(it) }
            obj.put("indicatorIds", idsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeIndicatorTemplates(raw: String): List<IndicatorTemplate> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val idsArr = o.optJSONArray("indicatorIds") ?: continue
                    val ids = buildList {
                        for (j in 0 until idsArr.length()) {
                            val s = idsArr.optString(j).trim()
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                    if (ids.isNotEmpty()) {
                        add(
                            IndicatorTemplate(
                                id = id,
                                name = name,
                                indicatorIds = ids,
                                isBuiltIn = false
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

object DrawingJsonCodec {
    private val pointObjRx = Regex("\\{([^}]*)\\}")
    private val timeFieldRx = Regex("\"t\"\\s*:\\s*(-?\\d+)")
    private val priceFieldRx = Regex("\"p\"\\s*:\\s*([-0-9eE.+]+)")
    private val stringTokenRx = Regex("\"((?:\\\\.|[^\"\\\\])*)\"")

    fun encodePointsJson(points: List<Pair<Long, Double>>): String {
        if (points.isEmpty()) return "[]"
        val sb = StringBuilder(points.size * 28 + 2)
        sb.append('[')
        points.forEachIndexed { idx, (t, p) ->
            if (idx > 0) sb.append(',')
            val safeP = if (p.isFinite()) p else 0.0
            sb.append("{\"t\":").append(t).append(",\"p\":").append(String.format(Locale.US, "%.10g", safeP)).append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodePointsJson(raw: String): List<Pair<Long, Double>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        val out = ArrayList<Pair<Long, Double>>(16)
        pointObjRx.findAll(trimmed).forEach { m ->
            val body = m.groupValues[1]
            val t = timeFieldRx.find(body)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val p = priceFieldRx.find(body)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            if (t != null && p != null && p.isFinite()) {
                out.add(t to p)
            }
        }
        return out
    }

    fun shiftPointsJson(raw: String, deltaTimeMs: Long, deltaPrice: Double): String {
        val pts = decodePointsJson(raw)
        if (pts.isEmpty()) return raw
        return encodePointsJson(pts.map { (t, p) -> (t + deltaTimeMs) to (p + deltaPrice) })
    }

    fun encodeTimeframeVisibility(tokens: List<String>): String {
        val clean = tokens.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isEmpty()) return "[]"
        return clean.joinToString(prefix = "[", postfix = "]", separator = ",") { tok ->
            "\"${tok.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        }
    }

    fun decodeTimeframeVisibility(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return stringTokenRx.findAll(trimmed)
            .map { it.groupValues[1].replace("\\\"", "\"").replace("\\\\", "\\").trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }
}

data class DrawingAnchorDragState(
    val toolType: DrawingToolType,
    val timeMs1: Long,
    val price1: Double,
    val timeMs2: Long,
    val price2: Double,
    val price3: Double = 0.0,
    val strokePoints: List<Pair<Long, Double>> = emptyList(),
    val timeMs3: Long = 0L,
    val styleConfig: DrawingStyleConfig = DrawingStyleConfig(),
    val paneId: String = "main",
    val zOrder: Int = 0,
    val timeframeVisibility: List<String> = emptyList()
)

@Immutable
data class ChartAppearanceConfig(
    val showGrid: Boolean = true,
    val showVolume: Boolean = true,
    val showCountdown: Boolean = true,
    val showLegendHud: Boolean = true,
    val crosshairMagnet: Boolean = true,
    val showWatermark: Boolean = true,
    val bullColorHex: Long = 0xFFF4F4F6L,
    val bearColorHex: Long = 0xFF7D818EL,
    val bgColorHex: Long = 0xFF0A0A0CL,
    val surfaceColorHex: Long = 0xFF131317L,
    val gridColorHex: Long = 0xFF1D1D24L,
    val borderColorHex: Long = 0xFF2C2C36L,
    val accentColorHex: Long = 0xFFF4F4F6L,
    val textPrimaryHex: Long = 0xFFF4F4F6L,
    val textSecondaryHex: Long = 0xFFB4B6C2L,
    val magnetMode: MagnetMode = if (crosshairMagnet) MagnetMode.STRONG else MagnetMode.OFF,
    val posProfitColorHex: Long = 0L,
    val posLossColorHex: Long = 0L,
    val posEntryColorHex: Long = 0L,
    val chartFontScale: Float = 1.0f
)

object DrawingColors {
    const val CLASSIC_POS_PROFIT_HEX: Long = 0xFF00E676L
    const val CLASSIC_POS_LOSS_HEX: Long = 0xFFFF3B69L
    const val CLASSIC_POS_ENTRY_HEX: Long = 0xFF2962FFL

    val palette: List<Long> = listOf(
        0xFFF4F4F6L, // Monochrome Pearl
        0xFF7D818EL, // Monochrome Slate
        0xFFCCFF00L, // Neon Lime
        0xFF2962FFL, // Electric Blue
        0xFF00E676L, // Bull Green
        0xFFFF3B69L, // Bear Red
        0xFFFF9800L, // Warn Orange
        0xFFFACC15L, // Gold Yellow
        0xFFA855F7L  // Cyber Violet
    )
}
