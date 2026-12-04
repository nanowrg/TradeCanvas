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
    reusableBrushPath: Path = reusableChannelPath
) {
    if (candles.isEmpty()) return

    for (raw in drawings) {
        val d = if (liveOverrideDrawing != null && raw.id == liveOverrideDrawing.id) liveOverrideDrawing else raw
        val tool = DrawingToolType.fromName(d.toolType)
        val style = DrawingLineStyle.fromName(d.lineStyle)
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
            labelText = d.labelText,
            strokePoints = emptyList(),
            isSelected = d.id == selectedDrawingId,
            isLocked = d.isLocked,
            candles = candles,
            geo = geo,
            timeframeMs = timeframeMs,
            minTick = minTick,
            textMeasurer = textMeasurer,
            baseTextStyle = baseTextStyle,
            reusableChannelPath = reusableChannelPath,
            reusableBrushPath = reusableBrushPath,
            renderCache = renderCache
        )
    }

    if (draftDrawing != null) {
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
            labelText = "",
            strokePoints = draftDrawing.strokePoints,
            isSelected = true,
            isLocked = false,
            candles = candles,
            geo = geo,
            timeframeMs = timeframeMs,
            minTick = minTick,
            textMeasurer = textMeasurer,
            baseTextStyle = baseTextStyle,
            reusableChannelPath = reusableChannelPath,
            reusableBrushPath = reusableBrushPath,
            renderCache = renderCache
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
    labelText: String,
    strokePoints: List<Pair<Long, Double>>,
    isSelected: Boolean,
    isLocked: Boolean,
    candles: List<Candle>,
    geo: ChartGeometry,
    timeframeMs: Long,
    minTick: Double,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    reusableChannelPath: Path,
    reusableBrushPath: Path,
    renderCache: ChartRenderCache?
) {
    val b1 = DrawingMath.timeToBarFloat(candles, timeMs1, timeframeMs)
    val b2 = DrawingMath.timeToBarFloat(candles, timeMs2, timeframeMs)
    val x1 = geo.barToX(b1)
    val y1 = geo.priceToMainY(price1)
    val x2 = geo.barToX(b2)
    val y2 = geo.priceToMainY(price2)
    val freeX3 = if (timeMs3 > 0L && tool.supportsFreeTimeThirdAnchor) {
        geo.barToX(DrawingMath.timeToBarFloat(candles, timeMs3, timeframeMs))
    } else null

    val effect = when (lineStyle) {
        DrawingLineStyle.SOLID -> null
        DrawingLineStyle.DASHED -> DRAW_DASH_EFFECT
        DrawingLineStyle.DOTTED -> DRAW_DOT_EFFECT
    }
    val onTagColor = if (color.luminance() > 0.45f) Color(0xFF0D1117) else Color.White

    when (tool) {
        DrawingToolType.HORIZONTAL_LINE -> {
            drawLine(color = color, start = Offset(geo.plotLeft, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
            drawTagPill(txt, Offset(geo.plotRight - 4f, y1), alignRight = true, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.HORIZONTAL_RAY -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
            drawTagPill(txt, Offset(geo.plotRight - 4f, y1), alignRight = true, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.VERTICAL_LINE -> {
            drawLine(color = color, start = Offset(x1, geo.mainTop), end = Offset(x1, geo.mainBottom), strokeWidth = strokeWidth, pathEffect = effect)
            if (labelText.isNotBlank()) {
                val measured = measureCached(renderCache, textMeasurer, labelText, baseTextStyle, onTagColor, 9f, bold = true)
                val tagW = measured.size.width + 10f
                val tagH = measured.size.height + 4f
                drawRoundRect(color = color, topLeft = Offset(x1 - tagW / 2f, geo.mainTop + 6f), size = Size(tagW, tagH), cornerRadius = CornerRadius(4f, 4f))
                drawText(measured, topLeft = Offset(x1 - measured.size.width / 2f, geo.mainTop + 8f))
            }
        }

        DrawingToolType.CROSS_LINE -> {
            drawLine(color = color, start = Offset(geo.plotLeft, y1), end = Offset(geo.plotRight, y1), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color, start = Offset(x1, geo.mainTop), end = Offset(x1, geo.mainBottom), strokeWidth = strokeWidth, pathEffect = effect)
        }

        DrawingToolType.TREND_LINE -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
        }

        DrawingToolType.RAY -> {
            val dx = x2 - x1
            val dy = y2 - y1
            val len = hypot(dx, dy)
            val endPt = if (len > 1f) Offset(x1 + dx * (4000f / len), y1 + dy * (4000f / len)) else Offset(geo.plotRight, y1)
            drawLine(color = color, start = Offset(x1, y1), end = endPt, strokeWidth = strokeWidth, pathEffect = effect)
        }

        DrawingToolType.EXTENDED_LINE -> {
            val dx = x2 - x1
            val dy = y2 - y1
            val len = hypot(dx, dy)
            val (startPt, endPt) = if (len > 1f) {
                val scale = 4000f / len
                Offset(x1 - dx * scale, y1 - dy * scale) to Offset(x1 + dx * scale, y1 + dy * scale)
            } else {
                Offset(geo.plotLeft, y1) to Offset(geo.plotRight, y1)
            }
            drawLine(color = color, start = startPt, end = endPt, strokeWidth = strokeWidth, pathEffect = effect)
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

        DrawingToolType.PARALLEL_CHANNEL -> {
            val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val y1b = geo.priceToMainY(price1 + deltaPrice)
            val y2b = geo.priceToMainY(price2 + deltaPrice)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(x2, y2b)
            reusableChannelPath.lineTo(x1, y1b)
            reusableChannelPath.close()
            drawPath(path = reusableChannelPath, color = color.copy(alpha = 0.10f))
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color, start = Offset(x1, y1b), end = Offset(x2, y2b), strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color.copy(alpha = 0.5f), start = Offset(x1, (y1 + y1b) * 0.5f), end = Offset(x2, (y2 + y2b) * 0.5f), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.REGRESSION_CHANNEL -> {
            val reg = DrawingMath.computeLinearRegression(candles, b1.roundToInt(), b2.roundToInt())
            if (reg != null) {
                val sx = geo.barToX(reg.startBar.toFloat())
                val ex = geo.barToX(reg.endBar.toFloat())
                val pStartMid = reg.intercept
                val pEndMid = reg.intercept + reg.slope * (reg.endBar - reg.startBar)
                val band = reg.stdDev * 2.0
                val yS = geo.priceToMainY(pStartMid)
                val yE = geo.priceToMainY(pEndMid)
                val ySTop = geo.priceToMainY(pStartMid + band)
                val yETop = geo.priceToMainY(pEndMid + band)
                val ySBot = geo.priceToMainY(pStartMid - band)
                val yEBot = geo.priceToMainY(pEndMid - band)
                reusableChannelPath.reset()
                reusableChannelPath.moveTo(sx, ySTop)
                reusableChannelPath.lineTo(ex, yETop)
                reusableChannelPath.lineTo(ex, yEBot)
                reusableChannelPath.lineTo(sx, ySBot)
                reusableChannelPath.close()
                drawPath(reusableChannelPath, color = InfoBlue.copy(alpha = 0.11f))
                drawLine(color = InfoBlue, start = Offset(sx, ySTop), end = Offset(ex, yETop), strokeWidth = strokeWidth)
                drawLine(color = InfoBlue, start = Offset(sx, ySBot), end = Offset(ex, yEBot), strokeWidth = strokeWidth)
                drawLine(color = color, start = Offset(sx, yS), end = Offset(ex, yE), strokeWidth = strokeWidth, pathEffect = DRAW_MID_DASH_EFFECT)
            } else {
                drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, pathEffect = effect)
            }
        }

        DrawingToolType.PITCHFORK -> {
            val useFreeTime3 = timeMs3 > 0L && price3 != 0.0
            val p3Price = if (useFreeTime3) price3 else price1 + DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val x3 = freeX3 ?: x2
            val y3 = geo.priceToMainY(p3Price)
            val midX = (x2 + x3) * 0.5f
            val midY = (y2 + y3) * 0.5f
            val dx = midX - x1
            val dy = midY - y1
            val len = hypot(dx, dy)
            val scale = if (len > 1f) 3200f / len else 20f
            val medEnd = Offset(x1 + dx * scale, y1 + dy * scale)
            val topEnd = Offset(x2 + dx * scale, y2 + dy * scale)
            val botEnd = Offset(x3 + dx * scale, y3 + dy * scale)
            drawLine(color = color, start = Offset(x2, y2), end = Offset(x3, y3), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = color, start = Offset(x1, y1), end = medEnd, strokeWidth = strokeWidth, pathEffect = effect)
            drawLine(color = color.copy(alpha = 0.85f), start = Offset(x2, y2), end = topEnd, strokeWidth = strokeWidth, pathEffect = DRAW_FIB_DASH_EFFECT)
            drawLine(color = color.copy(alpha = 0.85f), start = Offset(x3, y3), end = botEnd, strokeWidth = strokeWidth, pathEffect = DRAW_FIB_DASH_EFFECT)
        }

        DrawingToolType.FIB_RETRACEMENT -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 60f)
            val levels = DrawingMath.computeFibLevels(price1, price2)
            levels.forEachIndexed { idx, (ratio, levelPrice) ->
                val ly = geo.priceToMainY(levelPrice)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawLine(
                    color = lc,
                    start = Offset(left, ly),
                    end = Offset(right, ly),
                    strokeWidth = if (ratio == 0.5 || ratio == 0.618) strokeWidth + 0.8f else strokeWidth * 0.85f,
                    pathEffect = if (ratio == 0.0 || ratio == 1.0) null else DRAW_FIB_DASH_EFFECT
                )
                if (ly in geo.mainTop..geo.mainBottom) {
                    val lbl = "${"%.3f".format(Locale.US, ratio)} (${PineTechnicalLib.formatPrice(levelPrice, minTick)})"
                    val m = measureCached(renderCache, textMeasurer, lbl, baseTextStyle, lc, 8.5f, bold = false)
                    drawText(m, topLeft = Offset((left + 4f).coerceAtLeast(geo.plotLeft + 2f), ly - m.size.height - 1f))
                }
            }
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 1f, pathEffect = DRAW_MID_DASH_EFFECT)
        }

        DrawingToolType.FIB_EXTENSION -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5
            val y3 = geo.priceToMainY(p3Actual)
            val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
            val left = minOf(x1, x2, p3X)
            val right = maxOf(x1, x2, p3X).coerceAtLeast(left + 80f)
            val levels = DrawingMath.computeFibExtensionLevels(price1, price2, p3Actual)
            levels.forEachIndexed { idx, (ratio, levelPrice) ->
                val ly = geo.priceToMainY(levelPrice)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawLine(
                    color = lc,
                    start = Offset(left, ly),
                    end = Offset(right, ly),
                    strokeWidth = if (ratio == 1.0 || ratio == 1.618) strokeWidth + 0.8f else strokeWidth * 0.85f,
                    pathEffect = if (ratio == 0.0 || ratio == 1.0) null else DRAW_FIB_DASH_EFFECT
                )
                if (ly in geo.mainTop..geo.mainBottom) {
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
            val ratios = listOf(0.0, 0.382, 0.5, 0.618, 1.0, 1.618)
            ratios.forEachIndexed { idx, r ->
                val ya = geo.priceToMainY(price1 + deltaPrice * r)
                val yb = geo.priceToMainY(price2 + deltaPrice * r)
                val lc = FIB_LEVEL_COLORS.getOrElse(idx) { color }
                drawLine(color = lc, start = Offset(x1, ya), end = Offset(x2, yb), strokeWidth = if (r == 0.0 || r == 1.0) strokeWidth else 1.1f, pathEffect = if (r == 0.0 || r == 1.0) null else DRAW_FIB_DASH_EFFECT)
            }
        }

        DrawingToolType.GANN_BOX -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 40f)
            val top = min(y1, y2)
            val bot = max(y1, y2).coerceAtLeast(top + 40f)
            val w = right - left
            val h = bot - top
            drawRect(color = color.copy(alpha = 0.08f), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth))
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawLine(color = color.copy(alpha = 0.45f), start = Offset(left + w * frac, top), end = Offset(left + w * frac, bot), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
                drawLine(color = color.copy(alpha = 0.45f), start = Offset(left, top + h * frac), end = Offset(right, top + h * frac), strokeWidth = 1f, pathEffect = DRAW_FIB_DASH_EFFECT)
            }
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, top), end = Offset(right, bot), strokeWidth = 1.2f)
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(left, bot), end = Offset(right, top), strokeWidth = 1.2f)
        }

        DrawingToolType.XABCD_PATTERN,
        DrawingToolType.HEAD_SHOULDERS,
        DrawingToolType.ELLIOTT_IMPULSE,
        DrawingToolType.ELLIOTT_CORRECTION -> {
            val p3Y = if (price3 != 0.0) geo.priceToMainY(price3) else y1
            val verts = DrawingMath.computePatternVertices(tool, x1, y1, x2, y2, p3Y)
            if (verts.size >= 2) {
                for (i in 0 until verts.lastIndex) {
                    drawLine(color = color, start = verts[i].first, end = verts[i + 1].first, strokeWidth = strokeWidth, pathEffect = effect)
                }
                if (tool == DrawingToolType.HEAD_SHOULDERS && verts.size >= 5) {
                    drawLine(color = color.copy(alpha = 0.55f), start = verts.first().first, end = verts.last().first, strokeWidth = 1.2f, pathEffect = DRAW_DASH_EFFECT)
                }
                verts.forEach { (pt, tag) ->
                    if (tag.isNotBlank()) {
                        drawCircle(color = NordSurface, radius = 9f, center = pt)
                        drawCircle(color = color, radius = 6f, center = pt, style = Stroke(1.6f))
                        val m = measureCached(renderCache, textMeasurer, tag, baseTextStyle, color, 8.5f, bold = true)
                        drawText(m, topLeft = Offset(pt.x - m.size.width * 0.5f, pt.y - m.size.height - 9f))
                    }
                }
            }
        }

        DrawingToolType.RECTANGLE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(4f, abs(x2 - x1))
            val h = max(4f, abs(y2 - y1))
            drawRect(color = color.copy(alpha = 0.16f), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.TRIANGLE -> {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5 + abs(price2 - price1) * 0.35
            val y3 = geo.priceToMainY(p3Actual)
            val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
            reusableChannelPath.reset()
            reusableChannelPath.moveTo(x1, y1)
            reusableChannelPath.lineTo(x2, y2)
            reusableChannelPath.lineTo(p3X, y3)
            reusableChannelPath.close()
            drawPath(reusableChannelPath, color = color.copy(alpha = 0.16f))
            drawPath(reusableChannelPath, color = color, style = Stroke(width = strokeWidth, pathEffect = effect))
        }

        DrawingToolType.ELLIPSE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(6f, abs(x2 - x1))
            val h = max(6f, abs(y2 - y1))
            drawOval(color = color.copy(alpha = 0.14f), topLeft = Offset(left, top), size = Size(w, h))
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

        DrawingToolType.PRICE_RANGE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(24f, abs(x2 - x1))
            val h = max(4f, abs(y2 - y1))
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fillCol = if (diff >= 0.0) BullGreen else BearRed
            drawRect(color = fillCol.copy(alpha = 0.16f), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = fillCol, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
            val sign = if (diff >= 0.0) "+" else ""
            val txt = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)"
            drawTagPill(txt, Offset(left + 4f, top + 14f), alignRight = false, color = fillCol, textColor = Color(0xFF0D1117), textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.DATE_RANGE -> {
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 20f)
            val w = right - left
            val barsDelta = abs(b2 - b1).roundToInt()
            val durStr = formatDurationCompact(abs(timeMs2 - timeMs1))
            drawRect(color = InfoBlue.copy(alpha = 0.14f), topLeft = Offset(left, geo.mainTop + 8f), size = Size(w, (geo.mainBottom - geo.mainTop - 16f).coerceAtLeast(24f)))
            drawLine(color = InfoBlue, start = Offset(left, geo.mainTop + 8f), end = Offset(left, geo.mainBottom - 8f), strokeWidth = 1.4f, pathEffect = DRAW_DASH_EFFECT)
            drawLine(color = InfoBlue, start = Offset(right, geo.mainTop + 8f), end = Offset(right, geo.mainBottom - 8f), strokeWidth = 1.4f, pathEffect = DRAW_DASH_EFFECT)
            val txt = "${barsDelta} velas · $durStr"
            drawTagPill(txt, Offset((left + right) * 0.5f - 28f, (y1 + y2) * 0.5f), alignRight = false, color = InfoBlue, textColor = Color.White, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.DATE_PRICE_RANGE -> {
            val left = min(x1, x2)
            val top = min(y1, y2)
            val w = max(28f, abs(x2 - x1))
            val h = max(20f, abs(y2 - y1))
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fillCol = if (diff >= 0.0) BullGreen else BearRed
            drawRect(color = fillCol.copy(alpha = 0.16f), topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = fillCol, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = strokeWidth, pathEffect = effect))
            val barsDelta = abs(b2 - b1).roundToInt()
            val durStr = formatDurationCompact(abs(timeMs2 - timeMs1))
            val sign = if (diff >= 0.0) "+" else ""
            val txt = "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b $durStr"
            drawTagPill(txt, Offset(left + 4f, top + 14f), alignRight = false, color = fillCol, textColor = Color(0xFF0D1117), textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.FORECAST -> {
            val diff = price2 - price1
            val pct = if (abs(price1) > 1e-12) (diff / price1) * 100.0 else 0.0
            val fcCol = if (diff >= 0.0) BullGreen else BearRed
            drawLine(color = fcCol, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth + 0.5f)
            drawArrowHead(x1, y1, x2, y2, fcCol, strokeWidth + 0.5f)
            val barsDelta = abs(b2 - b1).roundToInt()
            val sign = if (diff >= 0.0) "+" else ""
            val txt = "TARGET ${PineTechnicalLib.formatPrice(price2, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%) · ${barsDelta}b"
            drawTagPill(txt, Offset(x2, y2 - 16f), alignRight = false, color = fcCol, textColor = Color(0xFF0D1117), textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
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
                val ghostCol = if (cP >= oP) BullGreen.copy(alpha = 0.45f) else BearRed.copy(alpha = 0.45f)
                drawLine(color = ghostCol, start = Offset(bx, geo.priceToMainY(hP)), end = Offset(bx, geo.priceToMainY(lP)), strokeWidth = 1.4f)
                val topY = min(geo.priceToMainY(oP), geo.priceToMainY(cP))
                val bodyH = max(2f, abs(geo.priceToMainY(oP) - geo.priceToMainY(cP)))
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
                val py = geo.priceToMainY(v)
                if (!started) {
                    reusableBrushPath.moveTo(px, py)
                    started = true
                } else {
                    reusableBrushPath.lineTo(px, py)
                }
            }
            drawPath(path = reusableBrushPath, color = color, style = Stroke(width = strokeWidth + 0.6f, cap = StrokeCap.Round, pathEffect = effect))
            drawLine(color = color.copy(alpha = 0.4f), start = Offset(x1, geo.mainTop), end = Offset(x1, geo.mainBottom), strokeWidth = 1f, pathEffect = DRAW_DOT_EFFECT)
            drawTagPill("AVWAP", Offset(x1 + 4f, y1 - 14f), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.BRUSH, DrawingToolType.HIGHLIGHTER -> {
            val pts = if (strokePoints.isNotEmpty()) strokePoints else DrawingMath.decodeBrushPoints(labelText)
            val isHl = tool == DrawingToolType.HIGHLIGHTER
            val strokeCol = if (isHl) color.copy(alpha = 0.32f) else color
            val w = if (isHl) max(14f, strokeWidth * 5f) else max(2f, strokeWidth)
            if (pts.size >= 2) {
                reusableBrushPath.reset()
                pts.forEachIndexed { idx, (t, p) ->
                    val px = geo.barToX(DrawingMath.timeToBarFloat(candles, t, timeframeMs))
                    val py = geo.priceToMainY(p)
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

        DrawingToolType.LONG_POSITION, DrawingToolType.SHORT_POSITION -> {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 90f)
            val entry = price1
            val (slPrice, tpPrice) = DrawingMath.computeLongShortTargets(isLong, entry, price2, price3, minTick)

            val yEntry = geo.priceToMainY(entry)
            val ySl = geo.priceToMainY(slPrice)
            val yTp = geo.priceToMainY(tpPrice)
            val boxW = right - left

            drawRect(color = BullGreen.copy(alpha = 0.18f), topLeft = Offset(left, min(yEntry, yTp)), size = Size(boxW, abs(yTp - yEntry)))
            drawRect(color = BearRed.copy(alpha = 0.18f), topLeft = Offset(left, min(yEntry, ySl)), size = Size(boxW, abs(ySl - yEntry)))
            drawLine(color = BullGreen.copy(alpha = 0.85f), start = Offset(left, yTp), end = Offset(right, yTp), strokeWidth = 1.4f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = BearRed.copy(alpha = 0.85f), start = Offset(left, ySl), end = Offset(right, ySl), strokeWidth = 1.4f, pathEffect = DRAW_MID_DASH_EFFECT)
            drawLine(color = NeonLime, start = Offset(left, yEntry), end = Offset(right, yEntry), strokeWidth = 1.8f)

            val tpPct = if (abs(entry) > 1e-12) abs(tpPrice - entry) / entry * 100.0 else 0.0
            val slPct = if (abs(entry) > 1e-12) abs(entry - slPrice) / entry * 100.0 else 0.0
            val rrTxt = "${if (isLong) "LONG" else "SHORT"} ${DrawingMath.formatRR(entry, slPrice, tpPrice)}"
            val measured = measureCached(renderCache, textMeasurer, rrTxt, baseTextStyle, Color(0xFF0D1117), 9f, bold = true)
            drawRoundRect(
                color = if (isLong) BullGreen else BearRed,
                topLeft = Offset(left + 4f, yEntry - measured.size.height - 6f),
                size = Size(measured.size.width + 10f, measured.size.height + 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawText(measured, topLeft = Offset(left + 9f, yEntry - measured.size.height - 4f))

            if (boxW >= 72f) {
                val tpTxt = "TP ${PineTechnicalLib.formatPrice(tpPrice, minTick)} (+${"%.2f".format(Locale.US, tpPct)}%)"
                val tpM = measureCached(renderCache, textMeasurer, tpTxt, baseTextStyle, BullGreen, 8f, bold = false)
                val tpLabelY = if (yTp < yEntry) yTp + 2f else yTp - tpM.size.height - 2f
                drawText(tpM, topLeft = Offset(left + 4f, tpLabelY))

                val slTxt = "SL ${PineTechnicalLib.formatPrice(slPrice, minTick)} (-${"%.2f".format(Locale.US, slPct)}%)"
                val slM = measureCached(renderCache, textMeasurer, slTxt, baseTextStyle, BearRed, 8f, bold = false)
                val slLabelY = if (ySl > yEntry) ySl - slM.size.height - 2f else ySl + 2f
                drawText(slM, topLeft = Offset(left + 4f, slLabelY))
            }
        }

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

        DrawingToolType.PRICE_LABEL -> {
            val txt = "${labelText.ifBlank { "" }} ${PineTechnicalLib.formatPrice(price1, minTick)}".trim()
            drawTagPill(txt, Offset(x1 + 10f, y1), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
            drawCircle(color = color, radius = 4f, center = Offset(x1, y1))
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x1 + 10f, y1), strokeWidth = 1.5f)
        }

        DrawingToolType.CALLOUT -> {
            drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth)
            drawCircle(color = color, radius = 4f, center = Offset(x1, y1))
            val txt = labelText.ifBlank { PineTechnicalLib.formatPrice(price1, minTick) }
            drawTagPill(txt, Offset(x2, y2), alignRight = false, color = color, textColor = onTagColor, textMeasurer = textMeasurer, baseTextStyle = baseTextStyle, renderCache = renderCache)
        }

        DrawingToolType.NONE -> Unit
    }

    if (isSelected && tool != DrawingToolType.NONE && !tool.isFreehand) {
        val handleFill = if (isLocked) WarnOrange else NeonLime
        drawSelectionHandle(Offset(x1, y1), handleFill)

        if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
            val isLong = tool == DrawingToolType.LONG_POSITION
            val (slPrice, tpPrice) = DrawingMath.computeLongShortTargets(isLong, price1, price2, price3, minTick)
            val left = min(x1, x2)
            val right = max(x1, x2).coerceAtLeast(left + 90f)
            val handleX2 = if (x2 >= x1) right else left
            val yTp = geo.priceToMainY(tpPrice)
            val ySl = geo.priceToMainY(slPrice)
            drawSelectionHandle(Offset(handleX2, yTp), if (isLocked) WarnOrange else BullGreen)
            drawSelectionHandle(Offset(handleX2, ySl), if (isLocked) WarnOrange else BearRed)
        } else if (tool == DrawingToolType.PARALLEL_CHANNEL || tool == DrawingToolType.FIB_CHANNEL) {
            val deltaPrice = DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val y1b = geo.priceToMainY(price1 + deltaPrice)
            drawSelectionHandle(Offset(x2, y2), handleFill)
            drawSelectionHandle(Offset(x1, y1b), if (isLocked) WarnOrange else color)
        } else if (tool == DrawingToolType.PITCHFORK) {
            val useFreeTime3 = timeMs3 > 0L && price3 != 0.0
            val p3Price = if (useFreeTime3) price3 else price1 + DrawingMath.computeChannelDeltaPrice(price1, price2, price3)
            val x3 = freeX3 ?: x2
            val y3 = geo.priceToMainY(p3Price)
            drawSelectionHandle(Offset(x2, y2), handleFill)
            drawSelectionHandle(Offset(x3, y3), if (isLocked) WarnOrange else color)
        } else if (tool == DrawingToolType.FIB_EXTENSION || tool == DrawingToolType.TRIANGLE) {
            val p3Actual = if (price3 != 0.0) price3 else (price1 + price2) * 0.5
            val y3 = geo.priceToMainY(p3Actual)
            val p3X = freeX3 ?: ((x1 + x2) * 0.5f)
            drawSelectionHandle(Offset(x2, y2), handleFill)
            drawSelectionHandle(Offset(p3X, y3), if (isLocked) WarnOrange else color)
        } else if (!tool.isSinglePoint) {
            drawSelectionHandle(Offset(x2, y2), handleFill)
        }
    }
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

private fun DrawScope.drawSelectionHandle(center: Offset, fill: Color) {
    drawCircle(color = fill.copy(alpha = 0.22f), radius = 19f, center = center)
    drawCircle(color = NordSurface, radius = 12f, center = center)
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
