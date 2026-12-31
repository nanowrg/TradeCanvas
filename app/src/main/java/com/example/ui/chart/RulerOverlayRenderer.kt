package com.example.ui.chart

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Memoizes summed volume across the measured bar slice so continuous 60/120fps
 * crosshair sliding never re-scans candles unless the integer bar range changes.
 */
internal class RulerVolumeMemo {
    private var lastStart: Int = -1
    private var lastEnd: Int = -1
    private var lastSize: Int = -1
    private var cachedSum: Double = 0.0
    private var cachedText: String = ""

    fun getVolumeText(candles: List<Candle>, b1: Float, b2: Float): String {
        if (candles.isEmpty()) return ""
        val startIdx = min(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
        val endIdx = max(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
        if (startIdx == lastStart && endIdx == lastEnd && candles.size == lastSize) {
            return cachedText
        }
        var sum = 0.0
        for (i in startIdx..endIdx) {
            sum += candles[i].volume.coerceAtLeast(0.0)
        }
        lastStart = startIdx
        lastEnd = endIdx
        lastSize = candles.size
        cachedSum = sum
        cachedText = formatRulerVolumeCompact(sum)
        return cachedText
    }

    fun reset() {
        lastStart = -1
        lastEnd = -1
        lastSize = -1
        cachedSum = 0.0
        cachedText = ""
    }
}

internal fun formatRulerVolumeCompact(volume: Double): String {
    if (!volume.isFinite() || volume <= 0.0) return ""
    return when {
        volume >= 1_000_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000_000.0)}B"
        volume >= 1_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000.0)}M"
        volume >= 1_000.0 -> "${"%.1f".format(Locale.US, volume / 1_000.0)}K"
        else -> "${"%.0f".format(Locale.US, volume)}"
    }
}

/**
 * Lightweight, zero-allocation TradingView-style Ruler overlay driven by a persistent
 * free-moving crosshair ("cruz") — no magnifier loupe, zero per-frame Path allocations,
 * memoized volume sum, full-width axis guides, right-axis price pills, and on-chart card.
 */
internal fun DrawScope.drawProRulerOverlay(
    candles: List<Candle>,
    geo: ChartGeometry,
    plotLeft: Float,
    plotRight: Float,
    mainTop: Float,
    mainBottom: Float,
    totalW: Float,
    minTick: Double,
    barsLabel: String,
    durationFormatter: (Long) -> String,
    volumeMemo: RulerVolumeMemo,
    reusableArrowPath: Path,
    rBar1: Float?,
    rPrice1: Double?,
    rTime1: Long?,
    rSnapTag1: String,
    rBar2: Float?,
    rPrice2: Double?,
    rTime2: Long?,
    rSnapTag2: String,
    cursorBar: Float?,
    cursorPrice: Double?,
    cursorTime: Long?,
    cursorSnapTag: String,
    draggingEndpoint: Int,
    bullColor: Color,
    bearColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color,
    axisTextStyle: TextStyle,
    hudTextStyle: TextStyle,
    dashEffect: PathEffect,
    subgridDashEffect: PathEffect,
    textMeasurer: TextMeasurer,
    renderCache: ChartRenderCache
) {
    // Active target for P2 preview: finalized P2 if locked, otherwise the live free crosshair
    val effBar2 = rBar2 ?: if (rBar1 != null) cursorBar else null
    val effPrice2 = rPrice2 ?: if (rPrice1 != null) cursorPrice else null
    val effTime2 = rTime2 ?: if (rTime1 != null) cursorTime else null
    val effSnap2 = if (rBar2 != null) rSnapTag2 else cursorSnapTag

    val hasP1 = rBar1 != null && rPrice1 != null
    val hasRange = hasP1 && effBar2 != null && effPrice2 != null
    val isAimingP1 = !hasP1 && cursorBar != null && cursorPrice != null
    val isAimingP2 = hasP1 && rBar2 == null && cursorBar != null && cursorPrice != null

    val tint = if (hasRange && effPrice2 != null && rPrice1 != null) {
        if (effPrice2 >= rPrice1) bullColor else bearColor
    } else accentColor

    clipRect(plotLeft, mainTop, plotRight, mainBottom) {
        // 1. If P1 is locked, draw its anchor guides
        if (hasP1 && rBar1 != null && rPrice1 != null) {
            val rx1 = geo.barToX(rBar1)
            val ry1 = geo.priceToMainY(rPrice1)
            drawLine(
                color = accentColor.copy(alpha = 0.42f),
                start = Offset(plotLeft, ry1),
                end = Offset(plotRight, ry1),
                strokeWidth = 1f,
                pathEffect = subgridDashEffect
            )
            drawLine(
                color = accentColor.copy(alpha = 0.30f),
                start = Offset(rx1, mainTop),
                end = Offset(rx1, mainBottom),
                strokeWidth = 1f,
                pathEffect = subgridDashEffect
            )

            // 2. Range box + directional vector + card (finalized OR live preview to crosshair)
            if (hasRange && effBar2 != null && effPrice2 != null) {
                val rx2 = geo.barToX(effBar2)
                val ry2 = geo.priceToMainY(effPrice2)
                val rLeft = min(rx1, rx2)
                val rTop = min(ry1, ry2)
                val rRight = max(rx1, rx2)
                val rW = max(2f, rRight - rLeft)
                val rH = max(2f, abs(ry2 - ry1))

                drawLine(
                    color = tint.copy(alpha = 0.45f),
                    start = Offset(plotLeft, ry2),
                    end = Offset(plotRight, ry2),
                    strokeWidth = 1f,
                    pathEffect = subgridDashEffect
                )
                drawLine(
                    color = tint.copy(alpha = 0.35f),
                    start = Offset(rx2, mainTop),
                    end = Offset(rx2, mainBottom),
                    strokeWidth = 1f,
                    pathEffect = subgridDashEffect
                )

                drawRect(
                    color = tint.copy(alpha = 0.13f),
                    topLeft = Offset(rLeft, rTop),
                    size = Size(rW, rH)
                )
                drawRect(
                    color = tint.copy(alpha = 0.78f),
                    topLeft = Offset(rLeft, rTop),
                    size = Size(rW, rH),
                    style = Stroke(width = if (draggingEndpoint == 3) 2.2f else 1.4f)
                )

                val midX = rLeft + rW * 0.5f
                val midY = rTop + rH * 0.5f
                drawLine(
                    color = tint.copy(alpha = 0.30f),
                    start = Offset(midX, rTop),
                    end = Offset(midX, rTop + rH),
                    strokeWidth = 1f,
                    pathEffect = subgridDashEffect
                )
                drawLine(
                    color = tint.copy(alpha = 0.30f),
                    start = Offset(rLeft, midY),
                    end = Offset(rLeft + rW, midY),
                    strokeWidth = 1f,
                    pathEffect = subgridDashEffect
                )

                // Diagonal directional arrow P1 -> P2 (reused Path, zero allocation)
                drawLine(
                    color = tint.copy(alpha = 0.92f),
                    start = Offset(rx1, ry1),
                    end = Offset(rx2, ry2),
                    strokeWidth = 2.0f,
                    pathEffect = dashEffect
                )
                val segLen = kotlin.math.hypot(rx2 - rx1, ry2 - ry1)
                if (segLen > 20f) {
                    val angle = atan2((ry2 - ry1).toDouble(), (rx2 - rx1).toDouble())
                    val headLen = 11f
                    val spread = 0.48
                    reusableArrowPath.reset()
                    reusableArrowPath.moveTo(rx2, ry2)
                    reusableArrowPath.lineTo(
                        rx2 - (cos(angle - spread) * headLen).toFloat(),
                        ry2 - (sin(angle - spread) * headLen).toFloat()
                    )
                    reusableArrowPath.lineTo(
                        rx2 - (cos(angle + spread) * headLen).toFloat(),
                        ry2 - (sin(angle + spread) * headLen).toFloat()
                    )
                    reusableArrowPath.close()
                    drawPath(path = reusableArrowPath, color = tint)
                }

                // Center slide grip dot once finalized and large enough
                if (rBar2 != null && rW > 64f && rH > 44f) {
                    drawCircle(
                        color = surfaceColor.copy(alpha = 0.85f),
                        radius = 7f,
                        center = Offset(midX, midY)
                    )
                    drawCircle(
                        color = tint.copy(alpha = 0.85f),
                        radius = 7f,
                        center = Offset(midX, midY),
                        style = Stroke(width = 1.4f)
                    )
                    drawCircle(
                        color = tint,
                        radius = 2.2f,
                        center = Offset(midX, midY)
                    )
                }

                // P2 anchor pin (when finalized)
                if (rBar2 != null) {
                    if (draggingEndpoint == 2 || effSnap2.isNotEmpty()) {
                        drawCircle(
                            color = tint.copy(alpha = if (draggingEndpoint == 2) 0.34f else 0.24f),
                            radius = if (draggingEndpoint == 2) 18f else 13f,
                            center = Offset(rx2, ry2)
                        )
                    }
                    drawCircle(color = tint, radius = 8f, center = Offset(rx2, ry2))
                    drawCircle(color = Color.White, radius = 3.2f, center = Offset(rx2, ry2))
                }

                // Floating TradingView measurement card anchored to the box
                val dp = effPrice2 - rPrice1
                val pct = if (abs(rPrice1) > 1e-12) (dp / rPrice1) * 100.0 else 0.0
                val sign = if (dp >= 0.0) "+" else ""
                val primaryLine = "$sign${PineTechnicalLib.formatPrice(dp, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)"

                val barsCount = abs((effBar2 - rBar1).roundToInt())
                val durStr = durationFormatter(abs((effTime2 ?: 0L) - (rTime1 ?: 0L)))
                val volStr = volumeMemo.getVolumeText(candles, rBar1, effBar2)
                val secondaryLine = if (volStr.isNotEmpty()) {
                    "$barsCount $barsLabel · $durStr · Vol $volStr"
                } else {
                    "$barsCount $barsLabel · $durStr"
                }

                val m1 = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = primaryLine,
                    baseStyle = hudTextStyle,
                    colorOverride = tint,
                    boldOverride = true
                )
                val m2 = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = secondaryLine,
                    baseStyle = axisTextStyle,
                    colorOverride = textSecondaryColor,
                    boldOverride = false
                )
                val padX = 12f
                val padY = 8f
                val gap = 3f
                val cardW = max(m1.size.width, m2.size.width) + padX * 2f
                val cardH = m1.size.height + m2.size.height + gap + padY * 2f

                val rBottom = max(ry1, ry2)
                val preferAbove = effPrice2 >= rPrice1
                val cardYRaw = if (preferAbove) {
                    val above = rTop - cardH - 12f
                    if (above >= mainTop + 8f) above else (rBottom + 12f)
                } else {
                    val below = rBottom + 12f
                    if (below + cardH <= mainBottom - 8f) below else (rTop - cardH - 12f)
                }
                val cardX = ((rLeft + rRight) * 0.5f - cardW * 0.5f)
                    .coerceIn(plotLeft + 6f, (plotRight - cardW - 6f).coerceAtLeast(plotLeft + 6f))
                val cardY = cardYRaw
                    .coerceIn(mainTop + 8f, (mainBottom - cardH - 8f).coerceAtLeast(mainTop + 8f))

                drawRoundRect(
                    color = surfaceColor.copy(alpha = 0.94f),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.80f),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 1.3f)
                )
                drawText(m1, topLeft = Offset(cardX + (cardW - m1.size.width) * 0.5f, cardY + padY))
                drawText(m2, topLeft = Offset(cardX + (cardW - m2.size.width) * 0.5f, cardY + padY + m1.size.height + gap))
            }

            // P1 anchor pin
            if (draggingEndpoint == 1 || rSnapTag1.isNotEmpty()) {
                drawCircle(
                    color = accentColor.copy(alpha = if (draggingEndpoint == 1) 0.34f else 0.24f),
                    radius = if (draggingEndpoint == 1) 18f else 13f,
                    center = Offset(rx1, ry1)
                )
            }
            drawCircle(color = accentColor, radius = 8f, center = Offset(rx1, ry1))
            drawCircle(color = Color.White, radius = 3.2f, center = Offset(rx1, ry1))
        }

        // 3. Persistent free-moving Crosshair ("cruz") while aiming P1 or P2
        if ((isAimingP1 || isAimingP2) && cursorBar != null && cursorPrice != null) {
            val cx = geo.barToX(cursorBar).coerceIn(plotLeft, plotRight)
            val cy = geo.priceToMainY(cursorPrice).coerceIn(mainTop, mainBottom)
            val crossColor = if (isAimingP2) tint else textPrimaryColor

            drawLine(
                color = crossColor.copy(alpha = 0.72f),
                start = Offset(plotLeft, cy),
                end = Offset(plotRight, cy),
                strokeWidth = 1.2f,
                pathEffect = dashEffect
            )
            drawLine(
                color = crossColor.copy(alpha = 0.72f),
                start = Offset(cx, mainTop),
                end = Offset(cx, mainBottom),
                strokeWidth = 1.2f,
                pathEffect = dashEffect
            )

            // Crisp reticle ring so the exact wick stays visible right through the open center
            drawCircle(
                color = crossColor.copy(alpha = if (cursorSnapTag.isNotEmpty()) 0.30f else 0.16f),
                radius = if (cursorSnapTag.isNotEmpty()) 17f else 14f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = crossColor,
                radius = 9f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8f)
            )
            drawCircle(
                color = if (isAimingP2) tint else accentColor,
                radius = 2.6f,
                center = Offset(cx, cy)
            )

            // Compact snap tag chip offset safely away from center so it never blocks the candle
            if (cursorSnapTag.isNotEmpty()) {
                val tm = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = cursorSnapTag,
                    baseStyle = axisTextStyle,
                    colorOverride = Color.White,
                    boldOverride = true
                )
                val tw = tm.size.width + 10f
                val th = tm.size.height + 4f
                val tx = (cx + 14f).coerceAtMost(plotRight - tw - 4f)
                val ty = (cy - th - 14f).coerceAtLeast(mainTop + 4f)
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.92f),
                    topLeft = Offset(tx, ty),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawText(tm, topLeft = Offset(tx + 5f, ty + 2f))
            }
        }
    }

    // 4. Right-axis live price pills (clipped cleanly inside price gutter)
    val gutterLeft = plotRight + 2f
    val gutterWidth = (totalW - gutterLeft - 2f).coerceAtLeast(24f)
    clipRect(plotRight + 1f, mainTop, totalW, mainBottom) {
        var pillH = 20f
        var p1Y = -1000f

        if (hasP1 && rPrice1 != null) {
            val ry1 = geo.priceToMainY(rPrice1)
            val p1Txt = geo.formatAxisPrice(rPrice1, minTick)
            val p1TextColor = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val p1M = renderCache.measure(
                textMeasurer = textMeasurer,
                text = p1Txt,
                baseStyle = axisTextStyle,
                colorOverride = p1TextColor,
                boldOverride = true
            )
            pillH = p1M.size.height + 6f
            p1Y = ry1.coerceIn(mainTop + pillH * 0.5f, (mainBottom - pillH * 0.5f).coerceAtLeast(mainTop + pillH * 0.5f))

            drawRoundRect(
                color = accentColor,
                topLeft = Offset(gutterLeft, p1Y - pillH * 0.5f),
                size = Size(gutterWidth, pillH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawText(
                p1M,
                topLeft = Offset(
                    (totalW - 5f - p1M.size.width).coerceAtLeast(gutterLeft + 3f),
                    p1Y - p1M.size.height * 0.5f
                )
            )
        }

        // Second pill: finalized P2 OR live crosshair price
        val secondPrice = if (hasRange) effPrice2 else if (isAimingP1) cursorPrice else null
        if (secondPrice != null) {
            val ry2 = geo.priceToMainY(secondPrice)
            val p2Color = if (hasRange) tint else textPrimaryColor
            val p2TextColor = if (p2Color.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val p2Txt = geo.formatAxisPrice(secondPrice, minTick)
            val p2M = renderCache.measure(
                textMeasurer = textMeasurer,
                text = p2Txt,
                baseStyle = axisTextStyle,
                colorOverride = p2TextColor,
                boldOverride = true
            )
            pillH = p2M.size.height + 6f
            var p2Y = ry2.coerceIn(mainTop + pillH * 0.5f, (mainBottom - pillH * 0.5f).coerceAtLeast(mainTop + pillH * 0.5f))
            if (p1Y > -500f && abs(p2Y - p1Y) < pillH + 2f) {
                p2Y = if (p2Y >= p1Y) {
                    (p1Y + pillH + 2f).coerceAtMost(mainBottom - pillH * 0.5f)
                } else {
                    (p1Y - pillH - 2f).coerceAtLeast(mainTop + pillH * 0.5f)
                }
            }
            drawRoundRect(
                color = p2Color,
                topLeft = Offset(gutterLeft, p2Y - pillH * 0.5f),
                size = Size(gutterWidth, pillH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawText(
                p2M,
                topLeft = Offset(
                    (totalW - 5f - p2M.size.width).coerceAtLeast(gutterLeft + 3f),
                    p2Y - p2M.size.height * 0.5f
                )
            )
        }
    }
}
