package com.example.ui.chart

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.local.ChartDrawingEntity
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NordSurface
import com.example.ui.theme.WarnOrange
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val DRAW_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(12f, 7f))
private val DRAW_DOT_EFFECT = PathEffect.dashPathEffect(floatArrayOf(3f, 5f))
private val DRAW_MID_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
private val DRAW_FIB_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))

private val FIB_LEVEL_COLORS = listOf(
    Color(0xFF9BA4B8),
    Color(0xFFEF5350),
    Color(0xFFFF9800),
    Color(0xFF00E676),
    Color(0xFFCCFF00),
    Color(0xFF2962FF),
    Color(0xFF9BA4B8)
)

fun DrawScope.drawUserDrawings(
    drawings: List<ChartDrawingEntity>,
    liveOverrideDrawing: ChartDrawingEntity?,
    draftDrawing: DrawingAnchorDragState?,
    draftColorHex: Long,
    draftStrokeWidth: Float,
    draftLineStyle: DrawingLineStyle,
    selectedDrawingId: String?,
    candles: List<Candle>,
    geo: ChartGeometry,
    timeframeMs: Long,
    minTick: Double,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    reusableChannelPath: Path,
    renderCache: ChartRenderCache? = null,
    reusableBrushPath: Path = reusableChannelPath,
    activeTimeframe: Timeframe = Timeframe.M5,
    paneId: String = "main",
    paneTop: Float = geo.mainTop,
    paneBottom: Float = geo.mainBottom,
    priceToY: (Double) -> Float = { p -> geo.priceToMainY(p) },
    activeDrawingAlertIds: Set<String> = emptySet(),
    bullColor: Color = BullGreen,
    bearColor: Color = BearRed,
    accentColor: Color = NeonLime,
    surfaceColor: Color = NordSurface,
    infoColor: Color = InfoBlue,
    warningColor: Color = WarnOrange
) {
    if (candles.isEmpty()) return

    val sortedDrawings = drawings
        .map { raw -> if (liveOverrideDrawing != null && raw.id == liveOverrideDrawing.id) liveOverrideDrawing else raw }
        .filter {
            it.paneId == paneId &&
                !DrawingStyleConfig.fromJson(it.styleConfigJson).isHidden &&
                DrawingMath.isVisibleOnTimeframe(it.timeframeVisibilityJson, activeTimeframe)
        }
        .sortedWith(compareBy<ChartDrawingEntity> { it.zOrder }.thenBy { it.createdAtMs })

    for (d in sortedDrawings) {
        val tool = DrawingToolType.fromName(d.toolType)
        val style = DrawingLineStyle.fromName(d.lineStyle)
        val styleCfg = DrawingStyleConfig.fromJson(d.styleConfigJson)
        val storedPts = if (tool.isFreehand) {
            DrawingMath.resolveFreehandPoints(d)
        } else {
            DrawingMath.resolveStoredVertices(d)
        }
        renderSingleDrawing(
            tool = tool,
            timeMs1 = d.timeMs1,
            price1 = d.price1,
            timeMs2 = d.timeMs2,
            price2 = d.price2,
            timeMs3 = d.timeMs3,
            price3 = d.price3,
            color = Color(d.colorHex),
            strokeWidth = d.strokeWidth,
            lineStyle = style,
            styleConfig = styleCfg,
            labelText = DrawingMath.extractDisplayLabel(d.labelText),
            strokePoints = storedPts,
            isSelected = d.id == selectedDrawingId,
            isLocked = d.isLocked,
            hasActiveAlert = d.id in activeDrawingAlertIds,
            candles = candles,
            geo = geo,
            paneTop = paneTop,
            paneBottom = paneBottom,
            priceToY = priceToY,
            timeframeMs = timeframeMs,
            minTick = minTick,
            textMeasurer = textMeasurer,
            baseTextStyle = baseTextStyle,
            reusableChannelPath = reusableChannelPath,
            reusableBrushPath = reusableBrushPath,
            renderCache = renderCache,
            bullColor = bullColor,
            bearColor = bearColor,
            accentColor = accentColor,
            surfaceColor = surfaceColor,
            infoColor = infoColor,
            warningColor = warningColor
        )
    }

    if (draftDrawing != null && draftDrawing.paneId == paneId) {
        renderSingleDrawing(
            tool = draftDrawing.toolType,
            timeMs1 = draftDrawing.timeMs1,
            price1 = draftDrawing.price1,
            timeMs2 = draftDrawing.timeMs2,
            price2 = draftDrawing.price2,
            timeMs3 = draftDrawing.timeMs3,
            price3 = draftDrawing.price3,
            color = Color(draftColorHex),
            strokeWidth = draftStrokeWidth,
            lineStyle = draftLineStyle,
            styleConfig = draftDrawing.styleConfig,
            labelText = "",
            strokePoints = draftDrawing.strokePoints,
            isSelected = true,
            isLocked = false,
            hasActiveAlert = false,
            candles = candles,
            geo = geo,
            paneTop = paneTop,
            paneBottom = paneBottom,
            priceToY = priceToY,
            timeframeMs = timeframeMs,
            minTick = minTick,
            textMeasurer = textMeasurer,
            baseTextStyle = baseTextStyle,
            reusableChannelPath = reusableChannelPath,
            reusableBrushPath = reusableBrushPath,
            renderCache = renderCache,
            bullColor = bullColor,
            bearColor = bearColor,
            accentColor = accentColor,
            surfaceColor = surfaceColor,
            infoColor = infoColor,
            warningColor = warningColor
        )
    }
}

private fun measureCached(
    renderCache: ChartRenderCache?,
    textMeasurer: TextMeasurer,
    text: String,
    baseStyle: TextStyle,
    color: Color,
    sizeSp: Float,
    bold: Boolean
) = renderCache?.measure(textMeasurer, text, baseStyle, color, sizeSp, bold)
    ?: textMeasurer.measure(
        text,
        baseStyle.copy(
            color = color,
            fontSize = sizeSp.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    )

private fun DrawScope.renderSingleDrawing(
    tool: DrawingToolType,
    timeMs1: Long,
    price1: Double,
    timeMs2: Long,
    price2: Double,
    timeMs3: Long = 0L,
    price3: Double,
    color: Color,
    strokeWidth: Float,
    lineStyle: DrawingLineStyle,
    styleConfig: DrawingStyleConfig,
    labelText: String,
    strokePoints: List<Pair<Long, Double>>,
    isSelected: Boolean,
    isLocked: Boolean,
    hasActiveAlert: Boolean,
    candles: List<Candle>,
    geo: ChartGeometry,
    paneTop: Float,
    paneBottom: Float,
    priceToY: (Double) -> Float,
    timeframeMs: Long,
    minTick: Double,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    reusableChannelPath: Path,
    reusableBrushPath: Path,
    renderCache: ChartRenderCache?,
    bullColor: Color,
    bearColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    infoColor: Color,
    warningColor: Color
) {
    val b1 = DrawingMath.timeToBarFloat(candles, timeMs1, timeframeMs)
    val b2 = DrawingMath.timeToBarFloat(candles, timeMs2, timeframeMs)
    val x1 = geo.barToX(b1)
    val y1 = priceToY(price1)
    val x2 = geo.barToX(b2)
    val y2 = priceToY(price2)
    val freeX3 = if (timeMs3 > 0L && tool.supportsFreeTimeThirdAnchor) {
        geo.barToX(DrawingMath.timeToBarFloat(candles, timeMs3, timeframeMs))
    } else null

    val effect = when (lineStyle) {
        DrawingLineStyle.SOLID -> null
        DrawingLineStyle.DASHED -> DRAW_DASH_EFFECT
        DrawingLineStyle.DOTTED -> DRAW_DOT_EFFECT
    }
    val onTagColor = if (color.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val onBullColor = if (bullColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val onBearColor = if (bearColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val onInfoColor = if (infoColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val onWarningColor = if (warningColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val fillAlpha = styleConfig.fillAlpha.coerceIn(0f, 0.85f)

    when (tool) {
        // 1. Lines & Rays (10)
        DrawingToolType.HORIZONTAL_LINE -> {
            drawLine(color = color, start = Offset(geo.plotLeft, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            if (styleConfig.showLabels) {
                val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
                drawTagPill(txt, Offset(geo.plotRight - 4f, y1), alignRight = true, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.HORIZONTAL_RAY -> {
            val startX = if (styleConfig.extendLeft) geo.plotLeft else x1
            drawLine(color = color, start = Offset(startX, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            if (styleConfig.showLabels) {
                val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
                drawTagPill(txt, Offset(geo.plotRight - 4f, y1), alignRight = true, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.VERTICAL_LINE -> {
            drawLine(color = color, start = Offset(x1, paneTop), end = Offset(x1, paneBottom), strokeWidth = strokeWidth, pathEffect = effect)
            if (labelText.isNotBlank() && styleConfig.showLabels) {
                val measured = measureCached(renderCache, textMeasurer, labelText, baseTextStyle, onTagColor, 9f, bold = true)
                val tagW = measured.size.width + 10f
                val tagH = measured.size.height + 4f
                drawRoundRect(color = color, topLeft = Offset(x1 - tagW / 2f, paneTop + 6f), size = Size(tagW, tagH), cornerRadius = CornerRadius(4f, 4f))
                drawText(measured, topLeft = Offset(x1 - measured.size.width / 2f, paneTop + 8f))
            }
        }

        DrawingToolType.CROSS_LINE -> {
            drawLine(color = color, start = Offset(geo.plotLeft, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color, start = Offset(x1, paneTop), end = Offset(x1, paneBottom), strokeWidth = strokeWidth, pathEffect = effect)
        }

        DrawingToolType.TREND_LINE -> {
            drawExtendableLine(
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                extendLeft = styleConfig.extendLeft,
                extendRight = styleConfig.extendRight,
                color = color,
                strokeWidth = strokeWidth,
                effect = effect
            )
            if (labelText.isNotBlank() && styleConfig.showLabels) {
                drawTagPill(labelText, Offset((x1 + x2) * 0.5f, (y1 + y2) * 0.5f - 14f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.RAY -> {
            drawExtendableLine(
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                extendLeft = styleConfig.extendLeft,
                extendRight = true,
                color = color,
                strokeWidth = strokeWidth,
                effect = effect
            )
        }

        DrawingToolType.EXTENDED_LINE -> {
            drawExtendableLine(
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                extendLeft = true,
                extendRight = true,
                color = color,
                strokeWidth = strokeWidth,
                effect = effect
            )
        }

        DrawingToolType.INFO_LINE -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val barsDelta = abs(b2 - b1).roundToInt()
            val deg = -Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).roundToInt()
            val sign = if (diff >= 0) "+" else ""
            val txt = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b · ${deg}°"
            drawTagPill(txt, Offset((x1 + x2) * 0.5f, (y1 + y2) * 0.5f - 16f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.TREND_ANGLE -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x1 + max(48f, abs(x2 - x1) * 0.6f), y1), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            val deg = -Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble()))
            val txt = "${"%.1f".format(Locale.US, deg)}°"
            drawTagPill(txt, Offset(x1 + 36f, y1 - 14f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.ARROW_LINE -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawArrowHead(x1, y1, x2, y2, color, strokeWidth)
        }

        // 2. Gann & Fibonacci (11)
        DrawingToolType.FIB_RETRACEMENT -> {
            val baseLeft = min(x1, x2)
            val baseRight = max(x1, x2).coerceAtLeast(baseLeft + 60f)
            val left = if (styleConfig.extendLeft) geo.plotLeft else baseLeft
            val right = if (styleConfig.extendRight) geo.plotRight else baseRight
            val levels = DrawingMath.computeFibLevels(
                p1 = price1,
                p2 = price2,
                customRatios = styleConfig.effectiveFibLevels(isExtension = false)
            )
            for (idx in 0 until levels.lastIndex) {
                val yA = priceToY(levels[idx].second)
                val yB = priceToY(levels[idx + 1].second)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawRect(
                    color = lc.copy(alpha = (fillAlpha * 0.45f).coerceIn(0f, 0.25f)),
                    topLeft = Offset(left, min(yA, yB)),
                    size = Size(right - left, abs(yB - yA))
                )
            }
            levels.forEachIndexed { idx, (ratio, levelPrice) ->
                val ly = priceToY(levelPrice)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawLine(
                    color = lc,
                    start = Offset(left, ly),
                    end = Offset(right, ly),
                    strokeWidth = if (ratio == 0.5 || ratio == 0.618) strokeWidth + 0.8f else strokeWidth * 0.85f,
                    pathEffect = if (ratio == 0.0 || ratio == 1.0) null else DRAW_FIB_DASH_EFFECT
                )
                if (styleConfig.showLabels && ly in paneTop..paneBottom) {
                    val lbl = "${"%.3f".format(Locale.US, ratio)} (${PineTechnicalLib.formatPrice(levelPrice, minTick)})"
                    val m = measureCached(renderCache, textMeasurer, lbl, baseTextStyle, lc, 8.5f, bold = false)
                    drawText(m, topLeft = Offset((left + 4f).coerceAtLeast(geo.plotLeft + 2f), ly - m.size.height - 1f))
                }
            }
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.FIB_EXTENSION -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5
            val y3 = priceToY(p3Actual)
            val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
            val baseLeft = minOf(x1, x2, p3X)
            val baseRight = maxOf(x1, x2, p3X).coerceAtLeast(baseLeft + 80f)
            val left = if (styleConfig.extendLeft) geo.plotLeft else baseLeft
            val right = if (styleConfig.extendRight) geo.plotRight else baseRight
            val levels = DrawingMath.computeFibExtensionLevels(
                p1 = price1,
                p2 = price2,
                p3 = p3Actual,
                customRatios = styleConfig.effectiveFibLevels(isExtension = true)
            )
            levels.forEachIndexed { idx, (ratio, levelPrice) ->
                val ly = priceToY(levelPrice)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawLine(
                    color = lc,
                    start = Offset(left, ly),
                    end = Offset(right, ly),
                    strokeWidth = if (ratio == 1.0 || ratio == 1.618) strokeWidth + 0.8f else strokeWidth * 0.85f,
                    pathEffect = if (ratio == 0.0 || ratio == 1.0) null else DRAW_FIB_DASH_EFFECT
                )
                if (styleConfig.showLabels && ly in paneTop..paneBottom) {
                    val lbl = "Ext ${"%.3f".format(Locale.US, ratio)} (${PineTechnicalLib.formatPrice(levelPrice, minTick)})"
                    val m = measureCached(renderCache, textMeasurer, lbl, baseTextStyle, lc, 8.5f, bold = false)
                    drawText(m, topLeft = Offset((left + 4f).coerceAtLeast(geo.plotLeft + 2f), ly - m.size.height - 1f))
                }
            }
            drawLine(color = color.copy(alpha = 0.5f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = color.copy(alpha = 0.5f), start = Offset(x2, y2), end = Offset(p3X, y3), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.FIB_CHANNEL -> {
            val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val ratios = if (styleConfig.customFibLevels.isNotEmpty()) {
                styleConfig.customFibLevels
            } else {
                listOf(0.0, 0.382, 0.5, 0.618, 1.0, 1.618)
            }
            ratios.forEachIndexed { idx, r ->
                val ya = priceToY(price1 + deltaPrice * r)
                val yb = priceToY(price2 + deltaPrice * r)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawExtendableLine(
                    start = Offset(x1, ya),
                    end = Offset(x2, yb),
                    extendLeft = styleConfig.extendLeft,
                    extendRight = styleConfig.extendRight,
                    color = lc,
                    strokeWidth = if (r == 0.0 || r == 1.0) strokeWidth else 1.1f,
                    effect = if (r == 0.0 || r == 1.0) null else DRAW_FIB_DASH_EFFECT
                )
            }
        }

        DrawingToolType.FIB_TIME_ZONE -> {
            val stepB = (b2 - b1).let { if (abs(it) < 0.5f) 4f else it }
            DrawingMath.fibTimeRatios.forEachIndexed { idx, fib ->
                val lx = geo.barToX(b1 + stepB * fib)
                if (lx in (geo.plotLeft - 20f)..(geo.plotRight + 20f)) {
                    val lc = FIB_LEVEL_COLORS.getOrElse(idx % FIB_LEVEL_COLORS.size) { color }
                    drawLine(
                        color = lc,
                        start = Offset(lx, paneTop),
                        end = Offset(lx, paneBottom),
                        strokeWidth = if (fib <= 1) strokeWidth else 1.15f,
                        pathEffect = if (fib == 0 || fib == 1) null else DRAW_FIB_DASH_EFFECT
                    )
                    if (styleConfig.showLabels) {
                        val m = measureCached(renderCache, textMeasurer, "$fib", baseTextStyle, lc, 8.5f, bold = true)
                        drawText(m, topLeft = Offset(lx + 3f, paneTop + 6f))
                    }
                }
            }
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.TREND_BASED_FIB_TIME -> {
            val baseX3 = freeX3 ?: x2
            val p3Price = if (price3 != 0.0) price3 else price2
            val y3 = priceToY(p3Price)
            val b3 = DrawingMath.timeToBarFloat(candles, if (timeMs3 > 0L) timeMs3 else timeMs2, timeframeMs)
            val spanB = abs(b2 - b1).coerceAtLeast(2f)
            val timeRatios = listOf(0.0, 0.382, 0.5, 0.618, 1.0, 1.618, 2.618)
            timeRatios.forEachIndexed { idx, r ->
                val lx = geo.barToX(b3 + (spanB * r).toFloat())
                if (lx in (geo.plotLeft - 20f)..(geo.plotRight + 20f)) {
                    val lc = FIB_LEVEL_COLORS.getOrElse(idx % FIB_LEVEL_COLORS.size) { color }
                    drawLine(
                        color = lc,
                        start = Offset(lx, paneTop),
                        end = Offset(lx, paneBottom),
                        strokeWidth = if (r == 0.0 || r == 1.0) strokeWidth else 1.15f,
                        pathEffect = if (r == 0.0) null else DRAW_FIB_DASH_EFFECT
                    )
                    if (styleConfig.showLabels) {
                        val m = measureCached(renderCache, textMeasurer, "${"%.3f".format(Locale.US, r)}", baseTextStyle, lc, 8.5f, bold = true)
                        drawText(m, topLeft = Offset(lx + 3f, paneTop + 6f))
                    }
                }
            }
            drawLine(color = color.copy(alpha = 0.5f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = color.copy(alpha = 0.5f), start = Offset(x2, y2), end = Offset(baseX3, y3), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.FIB_CIRCLES -> {
            val radiusBase = hypot(x2 - x1, y2 - y1).coerceAtLeast(18f)
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            DrawingMath.fibCircleRatios.forEachIndexed { idx, r ->
                val rad = (radiusBase * r.toFloat()).coerceIn(6f, 2400f)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx % FIB_LEVEL_COLORS.size) { color }
                drawCircle(
                    color = lc,
                    radius = rad,
                    center = Offset(x1, y1),
                    style = Stroke(width = if (r == 1.0) strokeWidth else 1.2f, pathEffect = if (r == 1.0) null else DRAW_FIB_DASH_EFFECT)
                )
                if (styleConfig.showLabels) {
                    val m = measureCached(renderCache, textMeasurer, "${"%.3f".format(Locale.US, r)}", baseTextStyle, lc, 8f, bold = false)
                    drawText(m, topLeft = Offset(x1 + rad * 0.7f, y1 - rad * 0.7f))
                }
            }
        }

        DrawingToolType.FIB_ARCS -> {
            val radiusBase = hypot(x2 - x1, y2 - y1).coerceAtLeast(24f)
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            val startAngle = if (y1 >= y2) 180f else 0f
            listOf(0.382, 0.5, 0.618, 1.0).forEachIndexed { idx, r ->
                val rad = (radiusBase * r.toFloat()).coerceIn(10f, 2400f)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawArc(
                    color = lc,
                    startAngle = startAngle,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(x2 - rad, y2 - rad),
                    size = Size(rad * 2f, rad * 2f),
                    style = Stroke(width = if (r == 0.618 || r == 1.0) strokeWidth else 1.2f, pathEffect = if (r == 1.0) null else DRAW_FIB_DASH_EFFECT)
                )
            }
        }

        DrawingToolType.FIB_WEDGE -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5 + abs(price2 - price1) * 0.35
            val y3 = priceToY(p3Actual)
            val x3 = freeX3 ?: x2
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x3, y3), strokeWidth = strokeWidth, pathEffect = effect)
            val radMax = max(hypot(x2 - x1, y2 - y1), hypot(x3 - x1, y3 - y1)).coerceAtLeast(24f)
            val ang1 = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            val ang2 = Math.toDegrees(atan2((y3 - y1).toDouble(), (x3 - x1).toDouble())).toFloat()
            var sweep = ang2 - ang1
            while (sweep > 180f) sweep -= 360f
            while (sweep < -180f) sweep += 360f
            listOf(0.236f, 0.382f, 0.5f, 0.618f, 0.786f, 1.0f).forEachIndexed { idx, r ->
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                val rayAng = Math.toRadians((ang1 + sweep * r).toDouble())
                drawLine(
                    color = lc.copy(alpha = 0.75f),
                    start = Offset(x1, y1),
                    end = Offset((x1 + radMax * cos(rayAng)).toFloat(), (y1 + radMax * sin(rayAng)).toFloat()),
                    strokeWidth = 1.1f,
                    pathEffect = DRAW_FIB_DASH_EFFECT
                )
                val arcR = radMax * r
                drawArc(
                    color = lc,
                    startAngle = ang1,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(x1 - arcR, y1 - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 1.1f)
                )
            }
        }

        DrawingToolType.GANN_BOX -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 40f)
            val top = min(y1, y2)
            val bot = max(y1, y2).coerceAtLeast(top + 40f)
            val w = right - left
            val h = bot - top
            drawRect(color = color.copy(alpha = (fillAlpha * 0.6f).coerceIn(0.04f, 0.35f)), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth))
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawLine(color = color.copy(alpha = 0.45f), start = Offset(left + w * frac, top), end = Offset(left + w * frac, bot), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
                drawLine(color = color.copy(alpha = 0.45f), start = Offset(left, top + h * frac), end = Offset(right, top + h * frac), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
            }
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, top), end = Offset(right, bot), strokeWidth = 1.2f)
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, bot), end = Offset(right, top), strokeWidth = 1.2f)
        }

        DrawingToolType.GANN_FAN -> {
            val dx = (x2 - x1).let { if (abs(it) < 12f) 120f else it }
            val dy = (y2 - y1).let { if (abs(it) < 12f) -80f else it }
            val scale = 2800f / hypot(dx, dy).coerceAtLeast(1f)
            val slopes = listOf(8f to "8x1", 4f to "4x1", 3f to "3x1", 2f to "2x1", 1f to "1x1", 0.5f to "1x2", 0.333f to "1x3", 0.25f to "1x4", 0.125f to "1x8")
            slopes.forEachIndexed { idx, (ratio, tag) ->
                val lc = if (tag == "1x1") color else FIB_LEVEL_COLORS.getOrElse(idx % FIB_LEVEL_COLORS.size) { color }
                val ex = x1 + dx * scale
                val ey = y1 + dy * ratio * scale
                drawLine(
                    color = lc,
                    start = Offset(x1, y1),
                    end = Offset(ex, ey),
                    strokeWidth = if (tag == "1x1") strokeWidth else 1.2f,
                    pathEffect = if (tag == "1x1") null else DRAW_FIB_DASH_EFFECT
                )
                if (styleConfig.showLabels) {
                    val tx = (x1 + dx * 0.9f).coerceIn(geo.plotLeft + 8f, geo.plotRight - 28f)
                    val ty = (y1 + dy * ratio * 0.9f).coerceIn(paneTop + 8f, paneBottom - 16f)
                    val m = measureCached(renderCache, textMeasurer, tag, baseTextStyle, lc, 8f, bold = tag == "1x1")
                    drawText(m, topLeft = Offset(tx, ty))
                }
            }
        }

        DrawingToolType.GANN_SQUARE -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 44f)
            val top = min(y1, y2)
            val bot = max(y1, y2).coerceAtLeast(top + 44f)
            val w = right - left
            val h = bot - top
            drawRect(color = color.copy(alpha = (fillAlpha * 0.5f).coerceIn(0.04f, 0.3f)), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth))
            listOf(0.25f, 0.333f, 0.5f, 0.667f, 0.75f).forEach { frac ->
                drawLine(color = color.copy(alpha = 0.42f), start = Offset(left + w * frac, top), end = Offset(left + w * frac, bot), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
                drawLine(color = color.copy(alpha = 0.42f), start = Offset(left, top + h * frac), end = Offset(right, top + h * frac), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
            }
            // Inscribed diamond + oval + diagonals
            val cx = (left + right) * 0.5f
            val cy = (top + bot) * 0.5f
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(cx, top)
            reusableChannelPath.lineTo(right, cy)
            reusableChannelPath.lineTo(cx, bot)
            reusableChannelPath.lineTo(left, cy)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = 0.75f), style = Stroke(width = 1.3f))
            drawOval(color = color.copy(alpha = 0.65f), topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = 1.1f))
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, top), end = Offset(right, bot), strokeWidth = 1.2f)
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, bot), end = Offset(right, top), strokeWidth = 1.2f)
        }

        // 3. Channels & Pitchfork (8)
        DrawingToolType.PARALLEL_CHANNEL -> {
            val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val y1b = priceToY(price1 + deltaPrice)
            val y2b = priceToY(price2 + deltaPrice)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(x2, y2b)
            reusableChannelPath.lineTo(x1, y1b)
            reusableChannelPath.close()
            drawPath(path = reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.06f)))
            drawExtendableLine(Offset(x1, y1), Offset(x2, y2), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            drawExtendableLine(Offset(x1, y1b), Offset(x2, y2b), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            if (styleConfig.showMidline) {
                drawExtendableLine(Offset(x1, (y1 + y1b) * 0.5f), Offset(x2, (y2 + y2b) * 0.5f), styleConfig.extendLeft, styleConfig.extendRight, color.copy(alpha = 0.55f), 1f, DRAW_MID_DASH_EFFECT)
            }
        }

        DrawingToolType.REGRESSION_CHANNEL -> {
            val reg = DrawingMath.computeLinearRegression(candles, b1.roundToInt(), b2.roundToInt())
            if (reg != null) {
                val sx = geo.barToX(reg.startBar.toFloat())
                val ex = geo.barToX(reg.endBar.toFloat())
                val pStartMid = reg.intercept
                val pEndMid = reg.intercept + reg.slope * (reg.endBar - reg.startBar)
                val band = reg.stdDev * 2.0
                val yS = priceToY(pStartMid)
                val yE = priceToY(pEndMid)
                val ySTop = priceToY(pStartMid + band)
                val yETop = priceToY(pEndMid + band)
                val ySBot = priceToY(pStartMid - band)
                val yEBot = priceToY(pEndMid - band)
                reusableChannelPath.reset()
                reusableChannelPath.moveTo(sx, ySTop)
                reusableChannelPath.lineTo(ex, yETop)
                reusableChannelPath.lineTo(ex, yEBot)
                reusableChannelPath.lineTo(sx, ySBot)
                reusableChannelPath.close()
                drawPath(reusableChannelPath, color = infoColor.copy(alpha = (fillAlpha * 0.7f).coerceAtLeast(0.06f)))
                drawExtendableLine(Offset(sx, ySTop), Offset(ex, yETop), styleConfig.extendLeft, styleConfig.extendRight, infoColor, strokeWidth, null)
                drawExtendableLine(Offset(sx, ySBot), Offset(ex, yEBot), styleConfig.extendLeft, styleConfig.extendRight, infoColor, strokeWidth, null)
                if (styleConfig.showMidline) {
                    drawExtendableLine(Offset(sx, yS), Offset(ex, yE), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, DRAW_MID_DASH_EFFECT)
                }
            } else {
                drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            }
        }

        DrawingToolType.DISJOINT_CHANNEL -> {
            val p3Actual = if (price3 != 0.0) price3 else price1 + DrawingMath.computeChannelDeltaPrice(price1, price2, 0.0)
            val x3 = freeX3 ?: x1
            val y3 = priceToY(p3Actual)
            val mirroredY2 = y3 - (y2 - y1)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(x2, mirroredY2)
            reusableChannelPath.lineTo(x3, y3)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.06f)))
            drawExtendableLine(Offset(x1, y1), Offset(x2, y2), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            drawExtendableLine(Offset(x3, y3), Offset(x2, mirroredY2), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            if (styleConfig.showMidline) {
                drawExtendableLine(Offset((x1 + x3) * 0.5f, (y1 + y3) * 0.5f), Offset(x2, (y2 + mirroredY2) * 0.5f), styleConfig.extendLeft, styleConfig.extendRight, color.copy(alpha = 0.55f), 1f, DRAW_MID_DASH_EFFECT)
            }
        }

        DrawingToolType.FLAT_TOP_BOTTOM_CHANNEL -> {
            val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val flatY = priceToY(price1 + deltaPrice)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(x2, flatY)
            reusableChannelPath.lineTo(x1, flatY)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.06f)))
            drawExtendableLine(Offset(x1, y1), Offset(x2, y2), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            drawExtendableLine(Offset(x1, flatY), Offset(x2, flatY), styleConfig.extendLeft, styleConfig.extendRight, color, strokeWidth, effect)
            if (styleConfig.showMidline) {
                drawExtendableLine(Offset(x1, (y1 + flatY) * 0.5f), Offset(x2, (y2 + flatY) * 0.5f), styleConfig.extendLeft, styleConfig.extendRight, color.copy(alpha = 0.55f), 1f, DRAW_MID_DASH_EFFECT)
            }
        }

        DrawingToolType.PITCHFORK,
        DrawingToolType.SCHIFF_PITCHFORK,
        DrawingToolType.MODIFIED_SCHIFF_PITCHFORK,
        DrawingToolType.INSIDE_PITCHFORK -> {
            val useFreeTime3 = timeMs3 > 0L && price3 != 0.0
            val p3Price = if (useFreeTime3) price3 else price1 + DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val x3 = freeX3 ?: x2
            val y3 = priceToY(p3Price)
            val (origin, midHandle) = DrawingMath.computePitchforkBasePoints(tool, x1, y1, x2, y2, x3, y3)
            val dx = midHandle.x - origin.x
            val dy = midHandle.y - origin.y
            val len = hypot(dx, dy)
            val scale = if (len > 1f) 3200f / len else 20f
            val medEnd = Offset(origin.x + dx * scale, origin.y + dy * scale)
            val topEnd = Offset(x2 + dx * scale, y2 + dy * scale)
            val botEnd = Offset(x3 + dx * scale, y3 + dy * scale)

            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x2, y2)
            reusableChannelPath.lineTo(topEnd.x, topEnd.y)
            reusableChannelPath.lineTo(botEnd.x, botEnd.y)
            reusableChannelPath.lineTo(x3, y3)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = (fillAlpha * 0.45f).coerceIn(0f, 0.22f)))

            drawLine(color = color.copy(alpha = 0.6f), start = Offset(x1, y1), end = origin, strokeWidth = 1f, pathEffect = DRAW_DOT_EFFECT)
            drawLine(color = color, start = Offset(x2, y2), end = Offset(x3, y3), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = color, start = origin, end = medEnd, strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color.copy(alpha = 0.85f), start = Offset(x2, y2), end = topEnd, strokeWidth = strokeWidth, pathEffect = DRAW_FIB_DASH_EFFECT)
            drawLine(color = color.copy(alpha = 0.85f), start = Offset(x3, y3), end = botEnd, strokeWidth = strokeWidth, pathEffect = DRAW_FIB_DASH_EFFECT)
        }

        // 4. Patterns & Elliott Waves (10)
        DrawingToolType.XABCD_PATTERN,
        DrawingToolType.CYPHER_PATTERN,
        DrawingToolType.ABCD_PATTERN,
        DrawingToolType.THREE_DRIVES,
        DrawingToolType.HEAD_SHOULDERS,
        DrawingToolType.ELLIOTT_IMPULSE,
        DrawingToolType.ELLIOTT_CORRECTION,
        DrawingToolType.ELLIOTT_TRIPLE_COMBO -> {
            val verts: List<Pair<Offset, String>> = if (strokePoints.size >= 2) {
                val labels = DrawingMath.vertexLabelsForTool(tool, strokePoints.size)
                strokePoints.mapIndexed { idx, (vt, vp) ->
                    val vx = geo.barToX(DrawingMath.timeToBarFloat(candles, vt, timeframeMs))
                    val vy = priceToY(vp)
                    Offset(vx, vy) to labels.getOrElse(idx) { "P${idx + 1}" }
                }
            } else {
                val p3Y = if (price3 != 0.0) priceToY(price3) else y1
                DrawingMath.computePatternVertices(tool, x1, y1, x2, y2, p3Y)
            }
            if (verts.size >= 2) {
                if ((tool == DrawingToolType.XABCD_PATTERN || tool == DrawingToolType.CYPHER_PATTERN || tool == DrawingToolType.ABCD_PATTERN) && verts.size >= 3) {
                    reusableChannelPath.reset()
                    reusableChannelPath.moveTo(verts[0].first.x, verts[0].first.y)
                    reusableChannelPath.lineTo(verts[1].first.x, verts[1].first.y)
                    reusableChannelPath.lineTo(verts[2].first.x, verts[2].first.y)
                    reusableChannelPath.close()
                    drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.08f)))
                    if (verts.size >= 5) {
                        reusableChannelPath.reset()
                        reusableChannelPath.moveTo(verts[2].first.x, verts[2].first.y)
                        reusableChannelPath.lineTo(verts[3].first.x, verts[3].first.y)
                        reusableChannelPath.lineTo(verts[4].first.x, verts[4].first.y)
                        reusableChannelPath.close()
                        drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.08f)))
                    }
                } else if (tool == DrawingToolType.HEAD_SHOULDERS && verts.size >= 5) {
                    reusableChannelPath.reset()
                    verts.forEachIndexed { i, (pt, _) ->
                        if (i == 0) reusableChannelPath.moveTo(pt.x, pt.y) else reusableChannelPath.lineTo(pt.x, pt.y)
                    }
                    reusableChannelPath.close()
                    drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.08f)))
                }

                for (i in 0 until verts.lastIndex) {
                    drawLine(color = color, start = verts[i].first, end = verts[i + 1].first, strokeWidth = strokeWidth, pathEffect = effect)
                }
                if (tool == DrawingToolType.HEAD_SHOULDERS && verts.size >= 5) {
                    drawExtendableLine(
                        start = verts[2].first,
                        end = verts[4].first,
                        extendLeft = styleConfig.extendLeft,
                        extendRight = styleConfig.extendRight,
                        color = color.copy(alpha = 0.65f),
                        strokeWidth = 1.4f,
                        effect = DRAW_DASH_EFFECT
                    )
                }
                verts.forEach { (pt, tag) ->
                    drawCircle(color = surfaceColor, radius = 9f, center = pt)
                    drawCircle(color = color, radius = 6f, center = pt, style = Stroke(1.6f))
                    if (styleConfig.showLabels && tag.isNotBlank()) {
                        val m = measureCached(renderCache, textMeasurer, tag, baseTextStyle, color, 8.5f, bold = true)
                        drawText(m, topLeft = Offset(pt.x - m.size.width * 0.5f, pt.y - m.size.height - 9f))
                    }
                }
            }
        }

        DrawingToolType.CYCLIC_LINES -> {
            val stepPx = max(12f, abs(x2 - x1))
            val startRef = min(x1, x2)
            var count = 0
            var k = -24
            while (k <= 48 && count < 60) {
                val lx = startRef + k * stepPx
                if (lx in geo.plotLeft..geo.plotRight) {
                    drawLine(color = color, start = Offset(lx, paneTop), end = Offset(lx, paneBottom), strokeWidth = if (k == 0 || k == 1) strokeWidth else 1.2f, pathEffect = effect ?: DRAW_DASH_EFFECT)
                    count++
                }
                k++
            }
        }

        DrawingToolType.TIME_CYCLES -> {
            val stepPx = max(16f, abs(x2 - x1))
            val rad = stepPx * 0.5f
            val baseY = max(y1, y2).coerceIn(paneTop + 20f, paneBottom - 6f)
            val startRef = min(x1, x2)
            var count = 0
            for (k in -10..36) {
                if (count >= 48) break
                val cx = startRef + k * stepPx + rad
                if (cx + rad >= geo.plotLeft && cx - rad <= geo.plotRight) {
                    drawArc(
                        color = color,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - rad, baseY - rad),
                        size = Size(rad * 2f, rad * 2f),
                        style = Stroke(width = strokeWidth, pathEffect = effect)
                    )
                    count++
                }
            }
        }

        // 5. Projection, Risk & Measurement (11)
        DrawingToolType.LONG_POSITION, DrawingToolType.SHORT_POSITION -> {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 90f)
            val entry = price1
            val (slPrice, tpPrice) = DrawingMath.computeLongShortTargets(isLong, entry, price2, price3, minTick)
            val riskMetrics = DrawingMath.computePositionRiskMetrics(
                isLong = isLong,
                entry = entry,
                price2 = price2,
                price3 = price3,
                minTick = minTick,
                accountSize = styleConfig.accountSize,
                riskPercent = styleConfig.riskPercent
            )
            val outcome = DrawingMath.evaluatePositionOutcome(
                isLong = isLong,
                entryTimeMs = min(timeMs1, timeMs2),
                endTimeMs = max(timeMs1, timeMs2),
                slPrice = slPrice,
                tpPrice = tpPrice,
                candles = candles
            )

            val yEntry = priceToY(entry)
            val ySl = priceToY(slPrice)
            val yTp = priceToY(tpPrice)
            val boxW = right - left
            val profitCol = styleConfig.posProfitColorHex?.let { Color(it) } ?: bullColor
            val lossCol = styleConfig.posLossColorHex?.let { Color(it) } ?: bearColor
            val entryCol = styleConfig.posEntryColorHex?.let { Color(it) } ?: accentColor

            drawRect(color = profitCol.copy(alpha = fillAlpha.coerceAtLeast(0.10f)), topLeft = Offset(left, min(yEntry, yTp)), size = Size(boxW, abs(yTp - yEntry)))
            drawRect(color = lossCol.copy(alpha = fillAlpha.coerceAtLeast(0.10f)), topLeft = Offset(left, min(yEntry, ySl)), size = Size(boxW, abs(ySl - yEntry)))
            drawLine(color = profitCol.copy(alpha = 0.85f), start = Offset(left, yTp), end = Offset(right, yTp), strokeWidth = 1.4f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = lossCol.copy(alpha = 0.85f), start = Offset(left, ySl), end = Offset(right, ySl), strokeWidth = 1.4f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = entryCol, start = Offset(left, yEntry), end = Offset(right, yEntry), strokeWidth = 1.8f)

            if (styleConfig.showLabels) {
                val pillParts = ArrayList<String>(4)
                if (styleConfig.showPosSideOutcome) {
                    pillParts.add(if (isLong) "LONG" else "SHORT")
                }
                if (styleConfig.showPosRatio) {
                    val rrVal = DrawingMath.formatRR(entry, slPrice, tpPrice)
                    pillParts.add(if (styleConfig.showPosSideOutcome) rrVal else "R:R $rrVal")
                }
                if (styleConfig.showPosQty && boxW >= 115f && riskMetrics.qty > 0.0) {
                    pillParts.add("Qty ${DrawingMath.formatCompactQty(riskMetrics.qty)}")
                }
                if (styleConfig.showPosSideOutcome) {
                    when (outcome) {
                        PositionOutcome.TP_HIT -> pillParts.add("TP ✓")
                        PositionOutcome.SL_HIT -> pillParts.add("SL ✕")
                        PositionOutcome.OPEN -> Unit
                    }
                }
                if (pillParts.isNotEmpty()) {
                    val rrTxt = if (styleConfig.showPosSideOutcome && styleConfig.showPosRatio && pillParts.size >= 2) {
                        val head = "${pillParts[0]} ${pillParts[1]}"
                        if (pillParts.size > 2) "$head · ${pillParts.drop(2).joinToString(" · ")}" else head
                    } else {
                        pillParts.joinToString(" · ")
                    }
                    val pillBg = when {
                        styleConfig.showPosSideOutcome && outcome == PositionOutcome.TP_HIT -> profitCol
                        styleConfig.showPosSideOutcome && outcome == PositionOutcome.SL_HIT -> lossCol
                        isLong -> profitCol
                        else -> lossCol
                    }
                    val onPillBg = if (pillBg.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                    val measured = measureCached(renderCache, textMeasurer, rrTxt, baseTextStyle, onPillBg, 9f, bold = true)
                    drawRoundRect(
                        color = pillBg,
                        topLeft = Offset(left + 4f, yEntry - measured.size.height - 6f),
                        size = Size(measured.size.width + 10f, measured.size.height + 4f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawText(measured, topLeft = Offset(left + 9f, yEntry - measured.size.height - 4f))
                }

                if (styleConfig.showPosTargets && boxW >= 72f) {
                    val rewardStr = if (styleConfig.showPosQty && riskMetrics.rewardUsd >= 1.0) " · +$${riskMetrics.rewardUsd.roundToInt()}" else ""
                    val riskStr = if (styleConfig.showPosQty && riskMetrics.riskUsd >= 1.0) " · -$${riskMetrics.riskUsd.roundToInt()}" else ""
                    val tpTxt = "TP ${PineTechnicalLib.formatPrice(tpPrice, minTick)} (+${"%.2f".format(Locale.US, riskMetrics.tpPct)}%)$rewardStr"
                    val tpM = measureCached(renderCache, textMeasurer, tpTxt, baseTextStyle, profitCol, 8f, bold = false)
                    val tpLabelY = if (yTp < yEntry) yTp + 2f else yTp - tpM.size.height - 2f
                    drawText(tpM, topLeft = Offset(left + 4f, tpLabelY))

                    val slTxt = "SL ${PineTechnicalLib.formatPrice(slPrice, minTick)} (-${"%.2f".format(Locale.US, riskMetrics.slPct)}%)$riskStr"
                    val slM = measureCached(renderCache, textMeasurer, slTxt, baseTextStyle, lossCol, 8f, bold = false)
                    val slLabelY = if (ySl > yEntry) ySl - slM.size.height - 2f else ySl + 2f
                    drawText(slM, topLeft = Offset(left + 4f, slLabelY))
                }
            }
        }

        DrawingToolType.PRICE_RANGE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(24f, abs(x2 - x1))
            val h = max(4f, abs(y2 - y1))
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fillCol = if (diff >= 0.0) bullColor else bearColor
            val onFillCol = if (diff >= 0.0) onBullColor else onBearColor
            drawRect(color = fillCol.copy(alpha = fillAlpha.coerceAtLeast(0.08f)), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = fillCol, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
            if (styleConfig.showLabels) {
                val sign = if (diff >= 0.0) "+" else ""
                val txt = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)"
                drawTagPill(txt, Offset(left + 4f, top + 14f), alignRight = false, color = fillCol, textColor = onFillCol, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.DATE_RANGE -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 20f)
            val w = right - left
            val barsDelta = abs(b2 - b1).roundToInt()
            val durStr = formatDurationCompact(abs(timeMs2 - timeMs1))
            drawRect(color = infoColor.copy(alpha = fillAlpha.coerceAtLeast(0.08f)), topLeft = Offset(left, paneTop + 8f), size = Size(w, (paneBottom - paneTop - 16f).coerceAtLeast(24f)))
            drawLine(color = infoColor, start = Offset(left, paneTop + 8f), end = Offset(left, paneBottom - 8f), strokeWidth = 1.4f, pathEffect = DRAW_DASH_EFFECT)
            drawLine(color = infoColor, start = Offset(right, paneTop + 8f), end = Offset(right, paneBottom - 8f), strokeWidth = 1.4f, pathEffect = DRAW_DASH_EFFECT)
            if (styleConfig.showLabels) {
                val txt = "${barsDelta} velas · $durStr"
                drawTagPill(txt, Offset((left + right) * 0.5f - 28f, (y1 + y2) * 0.5f), alignRight = false, color = infoColor, textColor = onInfoColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.DATE_PRICE_RANGE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(28f, abs(x2 - x1))
            val h = max(20f, abs(y2 - y1))
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fillCol = if (diff >= 0.0) bullColor else bearColor
            val onFillCol = if (diff >= 0.0) onBullColor else onBearColor
            drawRect(color = fillCol.copy(alpha = fillAlpha.coerceAtLeast(0.08f)), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = fillCol, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
            if (styleConfig.showLabels) {
                val barsDelta = abs(b2 - b1).roundToInt()
                val durStr = formatDurationCompact(abs(timeMs2 - timeMs1))
                val sign = if (diff >= 0.0) "+" else ""
                val txt = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b $durStr"
                drawTagPill(txt, Offset(left + 4f, top + 14f), alignRight = false, color = fillCol, textColor = onFillCol, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.FORECAST -> {
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fcCol = if (diff >= 0.0) bullColor else bearColor
            val onFcCol = if (diff >= 0.0) onBullColor else onBearColor
            drawLine(color = fcCol, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth + 0.5f)
            drawArrowHead(x1, y1, x2, y2, fcCol, strokeWidth + 0.5f)
            if (styleConfig.showLabels) {
                val barsDelta = abs(b2 - b1).roundToInt()
                val sign = if (diff >= 0.0) "+" else ""
                val txt = "TARGET ${PineTechnicalLib.formatPrice(price2, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b"
                drawTagPill(txt, Offset(x2, y2 - 16f), alignRight = false, color = fcCol, textColor = onFcCol, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.PROJECTION -> {
            val p3Actual = if (price3 != 0.0) price3 else price1 + (price2 - price1) * 0.5
            val y3 = priceToY(p3Actual)
            val x3 = freeX3 ?: ((x1 + x2) * 0.5f)
            val rad = hypot(x2 - x1, y2 - y1).coerceAtLeast(24f)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(x3, y3)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha.coerceAtLeast(0.08f)))
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x3, y3), strokeWidth = strokeWidth, pathEffect = effect)
            val a1 = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            val a2 = Math.toDegrees(atan2((y3 - y1).toDouble(), (x3 - x1).toDouble())).toFloat()
            var sweep = a2 - a1
            while (sweep > 180f) sweep -= 360f
            while (sweep < -180f) sweep += 360f
            drawArc(
                color = color.copy(alpha = 0.7f),
                startAngle = a1,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(x1 - rad, y1 - rad),
                size = Size(rad * 2f, rad * 2f),
                style = Stroke(width = 1.2f, pathEffect = DRAW_FIB_DASH_EFFECT)
            )
        }

        DrawingToolType.GHOST_FEED -> {
            val startIdx = min(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
            val endIdx = max(b1.roundToInt(), b2.roundToInt()).coerceIn(startIdx, candles.lastIndex)
            val len = (endIdx - startIdx + 1).coerceIn(2, 48)
            val baseClose = candles[startIdx].close
            val priceShift = price2 - baseClose
            val deltaBars = (b2.roundToInt() - startIdx).coerceAtLeast(1)
            val bw = max(2.5f, geo.barSpacingPx * 0.65f)
            for (k in 0 until len) {
                val src = candles[startIdx + k]
                val bx = geo.barToX((startIdx + deltaBars + k).toFloat())
                val oP = src.open + priceShift
                val cP = src.close + priceShift
                val hP = src.high + priceShift
                val lP = src.low + priceShift
                val ghostCol = color.copy(alpha = 0.45f)
                drawLine(color = ghostCol, start = Offset(bx, priceToY(hP)), end = Offset(bx, priceToY(lP)), strokeWidth = 1.3f, pathEffect = DRAW_DOT_EFFECT)
                val topY = min(priceToY(oP), priceToY(cP))
                val bodyH = max(2f, abs(priceToY(oP) - priceToY(cP)))
                drawRect(color = ghostCol, topLeft = Offset(bx - bw / 2f, topY), size = Size(bw, bodyH), style = Stroke(width = 1.2f))
            }
        }

        DrawingToolType.BARS_PATTERN -> {
            val startIdx = min(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
            val endIdx = max(b1.roundToInt(), b2.roundToInt()).coerceIn(startIdx, candles.lastIndex)
            val len = (endIdx - startIdx + 1).coerceIn(1, 60)
            val baseClose = candles[startIdx].close
            val targetBasePrice = candles[endIdx].close
            for (k in 0 until len) {
                val src = candles[startIdx + k]
                val bx = geo.barToX((endIdx + k + 1).toFloat())
                val oP = targetBasePrice + (src.open - baseClose)
                val cP = targetBasePrice + (src.close - baseClose)
                val hP = targetBasePrice + (src.high - baseClose)
                val lP = targetBasePrice + (src.low - baseClose)
                val ghostCol = if (cP >= oP) bullColor.copy(alpha = 0.45f) else bearColor.copy(alpha = 0.45f)
                drawLine(color = ghostCol, start = Offset(bx, priceToY(hP)), end = Offset(bx, priceToY(lP)), strokeWidth = 1.4f)
                val topY = min(priceToY(oP), priceToY(cP))
                val bodyH = max(2f, abs(priceToY(oP) - priceToY(cP)))
                val bw = max(2.5f, geo.barSpacingPx * 0.65f)
                drawRect(color = ghostCol, topLeft = Offset(bx - bw / 2f, topY), size = Size(bw, bodyH))
            }
            drawRect(
                color = color.copy(alpha = 0.35f),
                topLeft = Offset(min(x1, x2), min(y1, y2)),
                size = Size(max(12f, abs(x2 - x1)), max(12f, abs(y2 - y1))),
                style = Stroke(1.2f, pathEffect = DRAW_DASH_EFFECT)
            )
        }

        DrawingToolType.ANCHORED_VWAP -> {
            val startIdx = b1.roundToInt().coerceIn(0, candles.lastIndex)
            val vwap = DrawingMath.computeAnchoredVwap(candles, startIdx)
            reusableBrushPath.reset()
            var started = false
            for (i in startIdx..candles.lastIndex) {
                val v = vwap[i]
                if (!v.isFinite()) continue
                val px = geo.barToX(i.toFloat())
                val py = priceToY(v)
                if (!started) {
                    reusableBrushPath.moveTo(px, py)
                    started = true
                } else {
                    reusableBrushPath.lineTo(px, py)
                }
            }
            drawPath(path = reusableBrushPath, color = color, style = Stroke(width = strokeWidth + 0.6f, cap = StrokeCap.Round, pathEffect = effect))
            drawLine(color = color.copy(alpha = 0.4f), start = Offset(x1, paneTop), end = Offset(x1, paneBottom), strokeWidth = 1f, pathEffect = DRAW_DOT_EFFECT)
            if (styleConfig.showLabels) {
                drawTagPill("AVWAP", Offset(x1 + 4f, y1 - 14f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.ANCHORED_VOLUME_PROFILE -> {
            val startIdx = min(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
            val endIdx = max(b1.roundToInt(), b2.roundToInt()).coerceIn(startIdx, candles.lastIndex)
            val (bins, pocPrice) = DrawingMath.computeAnchoredVolumeProfile(candles, startIdx, endIdx, numBins = 24)
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 48f)
            val spanW = (right - left) * 0.85f
            val maxVol = bins.maxOfOrNull { it.totalVol }?.coerceAtLeast(1e-9) ?: 1.0
            bins.forEach { bin ->
                val yTop = priceToY(bin.priceHigh)
                val yBot = priceToY(bin.priceLow)
                val bh = max(1.5f, abs(yBot - yTop) - 1f)
                val bw = ((bin.totalVol / maxVol) * spanW).toFloat().coerceAtLeast(2f)
                val isPoc = pocPrice in bin.priceLow..bin.priceHigh
                drawRect(
                    color = if (isPoc) warningColor.copy(alpha = 0.68f) else color.copy(alpha = 0.36f),
                    topLeft = Offset(left, min(yTop, yBot)),
                    size = Size(bw, bh)
                )
            }
            val pocY = priceToY(pocPrice)
            drawLine(color = warningColor, start = Offset(left, pocY), end = Offset(right, pocY), strokeWidth = 1.6f, pathEffect = DRAW_DASH_EFFECT)
            drawLine(color = color.copy(alpha = 0.55f), start = Offset(left, paneTop), end = Offset(left, paneBottom), strokeWidth = 1f, pathEffect = DRAW_DOT_EFFECT)
            drawLine(color = color.copy(alpha = 0.55f), start = Offset(right, paneTop), end = Offset(right, paneBottom), strokeWidth = 1f, pathEffect = DRAW_DOT_EFFECT)
            if (styleConfig.showLabels) {
                drawTagPill("POC ${PineTechnicalLib.formatPrice(pocPrice, minTick)}", Offset(left + 4f, pocY - 12f), alignRight = false, color = warningColor, textColor = onWarningColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        // 6. Shapes & Brushes (9)
        DrawingToolType.RECTANGLE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(4f, abs(x2 - x1))
            val h = max(4f, abs(y2 - y1))
            drawRect(color = color.copy(alpha = fillAlpha), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
            if (styleConfig.showMidline) {
                drawLine(color = color.copy(alpha = 0.5f), start = Offset(left, top + h * 0.5f), end = Offset(left + w, top + h * 0.5f), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            }
        }

        DrawingToolType.ROTATED_RECTANGLE -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5 + abs(price2 - price1) * 0.35
            val y3 = priceToY(p3Actual)
            val x3 = freeX3 ?: ((x1 + x2) * 0.5f)
            val ux = x2 - x1
            val uy = y2 - y1
            val uLenSq = ux * ux + uy * uy
            val (px, py) = if (uLenSq > 1f) {
                val wx = x3 - x1
                val wy = y3 - y1
                val proj = (wx * ux + wy * uy) / uLenSq
                (wx - proj * ux) to (wy - proj * uy)
            } else {
                0f to (y3 - y1)
            }
            val c1 = Offset(x1, y1)
            val c2 = Offset(x2, y2)
            val c3 = Offset(x2 + px, y2 + py)
            val c4 = Offset(x1 + px, y1 + py)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(c1.x, c1.y)
            reusableChannelPath.lineTo(c2.x, c2.y)
            reusableChannelPath.lineTo(c3.x, c3.y)
            reusableChannelPath.lineTo(c4.x, c4.y)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha))
            drawPath(reusableChannelPath, color = color, style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.TRIANGLE -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5 + abs(price2 - price1) * 0.35
            val y3 = priceToY(p3Actual)
            val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(p3X, y3)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = fillAlpha))
            drawPath(reusableChannelPath, color = color, style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.ELLIPSE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(6f, abs(x2 - x1))
            val h = max(6f, abs(y2 - y1))
            drawOval(color = color.copy(alpha = fillAlpha.coerceAtMost(0.6f)), topLeft = Offset(left, top), size = Size(w, h))
            drawOval(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.ARC -> {
            val cx = (x1 + x2) * 0.5f
            val cy = min(y1, y2) - max(32f, abs(x2 - x1) * 0.38f)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.quadraticTo(cx, cy, x2, y2)
            drawPath(reusableChannelPath, color = color, style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.CURVE -> {
            val cx = x1 + (x2 - x1) * 0.35f
            val cy = y2 - (y2 - y1) * 0.15f
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.quadraticTo(cx, cy, x2, y2)
            drawPath(reusableChannelPath, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, pathEffect = effect))
        }

        DrawingToolType.POLYLINE -> {
            if (strokePoints.size >= 2) {
                reusableBrushPath.reset()
                strokePoints.forEachIndexed { idx, (vt, vp) ->
                    val px = geo.barToX(DrawingMath.timeToBarFloat(candles, vt, timeframeMs))
                    val py = priceToY(vp)
                    if (idx == 0) reusableBrushPath.moveTo(px, py) else reusableBrushPath.lineTo(px, py)
                    drawCircle(color = surfaceColor, radius = 5f, center = Offset(px, py))
                    drawCircle(color = color, radius = 3.5f, center = Offset(px, py), style = Stroke(1.5f))
                }
                drawPath(path = reusableBrushPath, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect))
            } else {
                drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, cap = StrokeCap.Round, pathEffect = effect)
            }
        }

        DrawingToolType.BRUSH, DrawingToolType.HIGHLIGHTER -> {
            val pts = strokePoints
            val isHl = tool == DrawingToolType.HIGHLIGHTER
            val strokeCol = if (isHl) color.copy(alpha = 0.32f) else color
            val w = if (isHl) max(14f, strokeWidth * 5f) else max(2f, strokeWidth)
            if (pts.size >= 2) {
                reusableBrushPath.reset()
                pts.forEachIndexed { idx, (t, p) ->
                    val px = geo.barToX(DrawingMath.timeToBarFloat(candles, t, timeframeMs))
                    val py = priceToY(p)
                    if (idx == 0) reusableBrushPath.moveTo(px, py) else reusableBrushPath.lineTo(px, py)
                }
                drawPath(
                    path = reusableBrushPath,
                    color = strokeCol,
                    style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (isHl) null else effect)
                )
            } else {
                drawLine(color = strokeCol, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = w, cap = StrokeCap.Round)
            }
        }

        // 7. Text, Notes, Labels & Stickers (12)
        DrawingToolType.TEXT_NOTE -> {
            val txt = labelText.ifBlank { "Nota • ${PineTechnicalLib.formatPrice(price1, minTick)}" }
            val m = measureCached(renderCache, textMeasurer, txt, baseTextStyle, onTagColor, 10f, bold = true)
            val padX = 8f
            val padY = 4f
            drawRoundRect(
                color = color,
                topLeft = Offset(x1 - (m.size.width + padX * 2f) / 2f, y1 - (m.size.height + padY * 2f) / 2f),
                size = Size(m.size.width + padX * 2f, m.size.height + padY * 2f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawText(m, topLeft = Offset(x1 - m.size.width / 2f, y1 - m.size.height / 2f))
        }

        DrawingToolType.ANCHORED_TEXT -> {
            val txt = labelText.ifBlank { "Anchor @ ${PineTechnicalLib.formatPrice(price1, minTick)}" }
            val m = measureCached(renderCache, textMeasurer, txt, baseTextStyle, color, 10.5f, bold = true)
            val padX = 7f
            val padY = 4f
            drawRoundRect(
                color = surfaceColor.copy(alpha = 0.88f),
                topLeft = Offset(x1 - (m.size.width + padX * 2f) / 2f, y1 - (m.size.height + padY * 2f) / 2f),
                size = Size(m.size.width + padX * 2f, m.size.height + padY * 2f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(x1 - (m.size.width + padX * 2f) / 2f, y1 - (m.size.height + padY * 2f) / 2f),
                size = Size(m.size.width + padX * 2f, m.size.height + padY * 2f),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(1.3f)
            )
            drawText(m, topLeft = Offset(x1 - m.size.width / 2f, y1 - m.size.height / 2f))
        }

        DrawingToolType.PRICE_LABEL -> {
            val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
            drawTagPill(txt, Offset(x1 + 10f, y1), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            drawCircle(color = color, radius = 4f, center = Offset(x1, y1))
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x1 + 10f, y1), strokeWidth = 1.5f)
        }

        DrawingToolType.PRICE_NOTE -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawCircle(color = color, radius = 4.5f, center = Offset(x1, y1))
            val notePart = if (labelText.isNotBlank()) " · $labelText" else ""
            val txt = "${PineTechnicalLib.formatPrice(price1, minTick)}$notePart"
            drawTagPill(txt, Offset(x2, y2), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.CALLOUT -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth)
            drawCircle(color = color, radius = 4f, center = Offset(x1, y1))
            val txt = labelText.ifBlank { PineTechnicalLib.formatPrice(price1, minTick) }
            drawTagPill(txt, Offset(x2, y2), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.ARROW_UP -> {
            val col = if (color == Color(0xFFCCFF00L) || color == accentColor) bullColor else color
            val onCol = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1 - 12f)
            reusableChannelPath.lineTo(x1 + 9f, y1 + 2f)
            reusableChannelPath.lineTo(x1 + 3.5f, y1 + 2f)
            reusableChannelPath.lineTo(x1 + 3.5f, y1 + 14f)
            reusableChannelPath.lineTo(x1 - 3.5f, y1 + 14f)
            reusableChannelPath.lineTo(x1 - 3.5f, y1 + 2f)
            reusableChannelPath.lineTo(x1 - 9f, y1 + 2f)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = col)
            if (labelText.isNotBlank()) {
                drawTagPill(labelText, Offset(x1 + 12f, y1), alignRight = false, color = col, textColor = onCol, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.ARROW_DOWN -> {
            val col = if (color == Color(0xFFCCFF00L) || color == accentColor) bearColor else color
            val onCol = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1 + 12f)
            reusableChannelPath.lineTo(x1 + 9f, y1 - 2f)
            reusableChannelPath.lineTo(x1 + 3.5f, y1 - 2f)
            reusableChannelPath.lineTo(x1 + 3.5f, y1 - 14f)
            reusableChannelPath.lineTo(x1 - 3.5f, y1 - 14f)
            reusableChannelPath.lineTo(x1 - 3.5f, y1 - 2f)
            reusableChannelPath.lineTo(x1 - 9f, y1 - 2f)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = col)
            if (labelText.isNotBlank()) {
                drawTagPill(labelText, Offset(x1 + 12f, y1), alignRight = false, color = col, textColor = onCol, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.FLAG_MARK -> {
            drawLine(color = color, start = Offset(x1, y1 + 14f), end = Offset(x1, y1 - 16f), strokeWidth = 2.2f)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1 - 16f)
            reusableChannelPath.lineTo(x1 + 18f, y1 - 10f)
            reusableChannelPath.lineTo(x1, y1 - 4f)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color)
            if (labelText.isNotBlank()) {
                drawTagPill(labelText, Offset(x1 + 20f, y1 - 10f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            }
        }

        DrawingToolType.STICKER_BULL -> {
            val txt = if (labelText.isNotBlank()) "BULL · $labelText" else "BULL"
            drawStickerBadge("▲", txt, Offset(x1, y1), bullColor, onBullColor, textMeasurer, baseTextStyle, renderCache)
        }

        DrawingToolType.STICKER_BEAR -> {
            val txt = if (labelText.isNotBlank()) "BEAR · $labelText" else "BEAR"
            drawStickerBadge("▼", txt, Offset(x1, y1), bearColor, onBearColor, textMeasurer, baseTextStyle, renderCache)
        }

        DrawingToolType.STICKER_ALERT -> {
            val txt = if (labelText.isNotBlank()) "! $labelText" else "ALERT"
            drawStickerBadge("!", txt, Offset(x1, y1), warningColor, onWarningColor, textMeasurer, baseTextStyle, renderCache)
        }

        DrawingToolType.STICKER_TARGET -> {
            val txt = if (labelText.isNotBlank()) "TP · $labelText" else "TARGET"
            drawStickerBadge("◎", txt, Offset(x1, y1), color, onTagColor, textMeasurer, baseTextStyle, renderCache)
        }

        DrawingToolType.NONE -> Unit
    }

    if (hasActiveAlert && tool != DrawingToolType.NONE) {
        val bx = ((x1 + x2) * 0.5f).coerceIn(geo.plotLeft + 8f, (geo.plotRight - 44f).coerceAtLeast(geo.plotLeft + 8f))
        val by = ((y1 + y2) * 0.5f - 18f).coerceIn(paneTop + 6f, (paneBottom - 18f).coerceAtLeast(paneTop + 6f))
        drawTagPill(
            txt = "🔔",
            anchor = Offset(bx, by),
            alignRight = false,
            color = warningColor,
            textColor = onWarningColor,
            textMeasurer = textMeasurer,
            baseTextStyle = baseTextStyle,
            renderCache = renderCache
        )
    }

    if (isSelected && tool != DrawingToolType.NONE && !tool.isFreehand) {
        val handleFill = if (isLocked) warningColor else accentColor
        if ((tool.isMultiVertexPattern || tool.isVariablePolyline) && strokePoints.isNotEmpty()) {
            strokePoints.forEach { (vt, vp) ->
                val vx = geo.barToX(DrawingMath.timeToBarFloat(candles, vt, timeframeMs))
                val vy = priceToY(vp)
                drawSelectionHandle(Offset(vx, vy), handleFill, surfaceColor)
            }
            return
        }

        if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val (slPrice, tpPrice) = DrawingMath.computeLongShortTargets(isLong, price1, price2, price3, minTick)
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 90f)
            val handleX2 = if (x2 >= x1) right else left
            val yTp = priceToY(tpPrice)
            val ySl = priceToY(slPrice)
            val entryHandleFill = if (isLocked) warningColor else (styleConfig.posEntryColorHex?.let { Color(it) } ?: accentColor)
            val tpHandleFill = if (isLocked) warningColor else (styleConfig.posProfitColorHex?.let { Color(it) } ?: bullColor)
            val slHandleFill = if (isLocked) warningColor else (styleConfig.posLossColorHex?.let { Color(it) } ?: bearColor)
            drawSelectionHandle(Offset(x1, y1), entryHandleFill, surfaceColor)
            drawSelectionHandle(Offset(handleX2, yTp), tpHandleFill, surfaceColor)
            drawSelectionHandle(Offset(handleX2, ySl), slHandleFill, surfaceColor)
        } else {
            drawSelectionHandle(Offset(x1, y1), handleFill, surfaceColor)
            if (tool.supportsOffsetParallelChannel) {
                val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
                val y1b = priceToY(price1 + deltaPrice)
                drawSelectionHandle(Offset(x2, y2), handleFill, surfaceColor)
                drawSelectionHandle(Offset(x1, y1b), if (isLocked) warningColor else color, surfaceColor)
            } else if (tool.isPitchforkTool || tool == DrawingToolType.DISJOINT_CHANNEL) {
                val useFreeTime3 = timeMs3 > 0L && price3 != 0.0
                val p3Price = if (useFreeTime3) price3 else price1 + DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
                val x3 = freeX3 ?: x2
                val y3 = priceToY(p3Price)
                drawSelectionHandle(Offset(x2, y2), handleFill, surfaceColor)
                drawSelectionHandle(Offset(x3, y3), if (isLocked) warningColor else color, surfaceColor)
            } else if (tool.supportsFreeTimeThirdAnchor) {
                val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5
                val y3 = priceToY(p3Actual)
                val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
                drawSelectionHandle(Offset(x2, y2), handleFill, surfaceColor)
                drawSelectionHandle(Offset(p3X, y3), if (isLocked) warningColor else color, surfaceColor)
            } else if (!tool.isSinglePoint) {
                drawSelectionHandle(Offset(x2, y2), handleFill, surfaceColor)
            }
        }
    }
}

private fun DrawScope.drawExtendableLine(
    start: Offset,
    end: Offset,
    extendLeft: Boolean,
    extendRight: Boolean,
    color: Color,
    strokeWidth: Float,
    effect: PathEffect?
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy)
    val s = if (extendLeft && len > 1f) {
        val scale = 4000f / len
        Offset(start.x - dx * scale, start.y - dy * scale)
    } else start
    val e = if (extendRight && len > 1f) {
        val scale = 4000f / len
        Offset(start.x + dx * scale, start.y + dy * scale)
    } else end
    drawLine(color = color, start = s, end = e, strokeWidth = strokeWidth, pathEffect = effect)
}

private fun DrawScope.drawStickerBadge(
    symbol: String,
    text: String,
    center: Offset,
    color: Color,
    textColor: Color,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    renderCache: ChartRenderCache?
) {
    val combined = "$symbol $text".trim()
    val measured = measureCached(renderCache, textMeasurer, combined, baseTextStyle, textColor, 9.5f, bold = true)
    val pillW = measured.size.width + 14f
    val pillH = measured.size.height + 8f
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - pillW * 0.5f, center.y - pillH * 0.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
    drawText(measured, topLeft = Offset(center.x - measured.size.width * 0.5f, center.y - measured.size.height * 0.5f))
}

private fun DrawScope.drawTagPill(
    txt: String,
    anchor: Offset,
    alignRight: Boolean,
    color: Color,
    textColor: Color,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    renderCache: ChartRenderCache?
) {
    val measured = measureCached(renderCache, textMeasurer, txt, baseTextStyle, textColor, 9f, bold = true)
    val tagW = measured.size.width + 10f
    val tagH = measured.size.height + 4f
    val left = if (alignRight) anchor.x - tagW else anchor.x
    val top = anchor.y - tagH / 2f
    drawRoundRect(color = color, topLeft = Offset(left, top), size = Size(tagW, tagH), cornerRadius = CornerRadius(4f, 4f))
    drawText(measured, topLeft = Offset(left + 5f, top + 2f))
}

private fun DrawScope.drawArrowHead(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, strokeWidth: Float) {
    val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
    val headLen = 14f + strokeWidth * 1.5f
    val a1 = angle + Math.toRadians(150.0)
    val a2 = angle - Math.toRadians(150.0)
    drawLine(color = color, start = Offset(x2, y2), end = Offset((x2 + headLen * cos(a1)).toFloat(), (y2 + headLen * sin(a1)).toFloat()), strokeWidth = strokeWidth)
    drawLine(color = color, start = Offset(x2, y2), end = Offset((x2 + headLen * cos(a2)).toFloat(), (y2 + headLen * sin(a2)).toFloat()), strokeWidth = strokeWidth)
}

private fun DrawScope.drawSelectionHandle(center: Offset, fill: Color, surfaceColor: Color = NordSurface) {
    drawCircle(color = fill.copy(alpha = 0.22f), radius = 19f, center = center)
    drawCircle(color = surfaceColor, radius = 12f, center = center)
    drawCircle(color = fill, radius = 8f, center = center)
}

fun DrawScope.drawAimTargetReticle(
    pos: Offset,
    magnetTag: String,
    accentColor: Color,
    surfaceColor: Color,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    renderCache: ChartRenderCache? = null,
    plotLeft: Float = Float.NaN,
    plotRight: Float = Float.NaN,
    mainTop: Float = Float.NaN,
    mainBottom: Float = Float.NaN
) {
    if (plotLeft.isFinite() && plotRight.isFinite() && mainTop.isFinite() && mainBottom.isFinite()) {
        drawLine(
            color = accentColor.copy(alpha = 0.60f),
            start = Offset(plotLeft, pos.y),
            end = Offset(plotRight, pos.y),
            strokeWidth = 1.2f,
            pathEffect = DRAW_DASH_EFFECT
        )
        drawLine(
            color = accentColor.copy(alpha = 0.60f),
            start = Offset(pos.x, mainTop),
            end = Offset(pos.x, mainBottom),
            strokeWidth = 1.2f,
            pathEffect = DRAW_DASH_EFFECT
        )
    }

    drawCircle(color = accentColor.copy(alpha = 0.18f), radius = 24f, center = pos)
    drawCircle(color = accentColor, radius = 14f, center = pos, style = Stroke(width = 2.2f))
    drawLine(color = accentColor, start = Offset(pos.x - 22f, pos.y), end = Offset(pos.x + 22f, pos.y), strokeWidth = 2f)
    drawLine(color = accentColor, start = Offset(pos.x, pos.y - 22f), end = Offset(pos.x, pos.y + 22f), strokeWidth = 2f)
    drawCircle(color = surfaceColor, radius = 3.5f, center = pos)
    drawCircle(color = accentColor, radius = 2.2f, center = pos)

    if (magnetTag.isNotEmpty()) {
        val badgeText = "SNAP $magnetTag"
        val m = measureCached(renderCache, textMeasurer, badgeText, baseTextStyle, surfaceColor, 8.5f, bold = true)
        val w = m.size.width + 10f
        val h = m.size.height + 4f
        val bx = pos.x + 18f
        val by = pos.y - h - 12f
        drawRoundRect(color = accentColor, topLeft = Offset(bx, by), size = Size(w, h), cornerRadius = CornerRadius(4f, 4f))
        drawText(m, topLeft = Offset(bx + 5f, by + 2f))
    }
}

private fun formatDurationCompact(ms: Long): String {
    val mins = ms / 60_000L
    return when {
        mins < 60 -> "${mins}m"
        mins < 1440 -> "${mins / 60}h"
        else -> "${mins / 1440}d"
    }
}
