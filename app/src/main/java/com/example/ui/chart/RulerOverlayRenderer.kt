package com.example.ui.chart

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import com.example.engine.pine.PineTechnicalLib
import com.example.model.Candle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun formatRulerVolumeCompact(volume: Double): String {
    if (!volume.isFinite() || volume <= 0.0) return ""
    return when {
        volume >= 1_000_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000_000.0)}B"
        volume >= 1_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000.0)}M"
        volume >= 1_000.0 -> "${"%.1f".format(Locale.US, volume / 1_000.0)}K"
        else -> "${"%.0f".format(Locale.US, volume)}"
    }
}

internal fun sumMeasuredBarVolume(candles: List<Candle>, b1: Float, b2: Float): Double {
    if (candles.isEmpty()) return 0.0
    val startIdx = min(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
    val endIdx = max(b1.roundToInt(), b2.roundToInt()).coerceIn(0, candles.lastIndex)
    var sum = 0.0
    for (i in startIdx..endIdx) {
        sum += candles[i].volume.coerceAtLeast(0.0)
    }
    return sum
}

/**
 * TradingView-inspired interactive Ruler overlay:
 * - Full-width dashed guide lines to price/time axes
 * - Right-axis P1/P2 price pills (auto-nudged to avoid overlap)
 * - Directional arrow vector with subtle shaded range box
 * - On-chart floating measurement card (Δprice, %, bars, duration, volume)
 * - Live 2.2x circular candlestick magnifier loupe hovering above the finger while dragging an endpoint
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
    rBar1: Float,
    rPrice1: Double,
    rTime1: Long?,
    rSnapTag1: String,
    rBar2: Float?,
    rPrice2: Double?,
    rTime2: Long?,
    rSnapTag2: String,
    draggingEndpoint: Int,
    dragTouchOffset: Offset?,
    bullColor: Color,
    bearColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color,
    gridColor: Color,
    axisTextStyle: TextStyle,
    hudTextStyle: TextStyle,
    dashEffect: PathEffect,
    subgridDashEffect: PathEffect,
    textMeasurer: TextMeasurer,
    renderCache: ChartRenderCache
) {
    val rx1 = geo.barToX(rBar1)
    val ry1 = geo.priceToMainY(rPrice1)
    val hasP2 = rBar2 != null && rPrice2 != null
    val tint = if (hasP2) {
        if (rPrice2!! >= rPrice1) bullColor else bearColor
    } else accentColor

    val clampedPlotRight = plotRight

    clipRect(plotLeft, mainTop, clampedPlotRight, mainBottom) {
        // Horizontal guide line for P1
        drawLine(
            color = accentColor.copy(alpha = 0.42f),
            start = Offset(plotLeft, ry1),
            end = Offset(clampedPlotRight, ry1),
            strokeWidth = 1f,
            pathEffect = subgridDashEffect
        )
        // Vertical guide line for P1
        drawLine(
            color = accentColor.copy(alpha = 0.30f),
            start = Offset(rx1, mainTop),
            end = Offset(rx1, mainBottom),
            strokeWidth = 1f,
            pathEffect = subgridDashEffect
        )

        if (hasP2 && rBar2 != null && rPrice2 != null) {
            val rx2 = geo.barToX(rBar2)
            val ry2 = geo.priceToMainY(rPrice2)
            val rLeft = min(rx1, rx2)
            val rTop = min(ry1, ry2)
            val rW = max(2f, abs(rx2 - rx1))
            val rH = max(2f, abs(ry2 - ry1))

            // Guide lines extending from P2 to axes
            drawLine(
                color = tint.copy(alpha = 0.45f),
                start = Offset(plotLeft, ry2),
                end = Offset(clampedPlotRight, ry2),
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

            // Shaded range rectangle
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

            // Subtle cross-guides through box center
            val midX = rLeft + rW * 0.5f
            val midY = rTop + rH * 0.5f
            drawLine(
                color = tint.copy(alpha = 0.32f),
                start = Offset(midX, rTop),
                end = Offset(midX, rTop + rH),
                strokeWidth = 1f,
                pathEffect = subgridDashEffect
            )
            drawLine(
                color = tint.copy(alpha = 0.32f),
                start = Offset(rLeft, midY),
                end = Offset(rLeft + rW, midY),
                strokeWidth = 1f,
                pathEffect = subgridDashEffect
            )

            // Directional diagonal vector + arrowhead (P1 -> P2)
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
                val ax1 = rx2 - (cos(angle - spread) * headLen).toFloat()
                val ay1 = ry2 - (sin(angle - spread) * headLen).toFloat()
                val ax2 = rx2 - (cos(angle + spread) * headLen).toFloat()
                val ay2 = ry2 - (sin(angle + spread) * headLen).toFloat()
                val arrowPath = Path().apply {
                    moveTo(rx2, ry2)
                    lineTo(ax1, ay1)
                    lineTo(ax2, ay2)
                    close()
                }
                drawPath(path = arrowPath, color = tint)
            }

            // Center move grip dot when box is large enough
            if (rW > 64f && rH > 44f) {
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

            // Endpoint P2 handle
            val p2Halo = draggingEndpoint == 2 || rSnapTag2.isNotEmpty()
            if (p2Halo) {
                drawCircle(
                    color = tint.copy(alpha = if (draggingEndpoint == 2) 0.34f else 0.24f),
                    radius = if (draggingEndpoint == 2) 18f else 13f,
                    center = Offset(rx2, ry2)
                )
            }
            drawCircle(color = tint, radius = 8f, center = Offset(rx2, ry2))
            drawCircle(color = Color.White, radius = 3.2f, center = Offset(rx2, ry2))
        }

        // Endpoint P1 handle
        val p1Halo = draggingEndpoint == 1 || rSnapTag1.isNotEmpty()
        if (p1Halo) {
            drawCircle(
                color = accentColor.copy(alpha = if (draggingEndpoint == 1) 0.34f else 0.24f),
                radius = if (draggingEndpoint == 1) 18f else 13f,
                center = Offset(rx1, ry1)
            )
        }
        drawCircle(color = accentColor, radius = 8f, center = Offset(rx1, ry1))
        drawCircle(color = Color.White, radius = 3.2f, center = Offset(rx1, ry1))

        // On-chart TradingView floating readout card anchored directly to the ruler box
        if (hasP2 && rBar2 != null && rPrice2 != null) {
            val rx2 = geo.barToX(rBar2)
            val ry2 = geo.priceToMainY(rPrice2)
            val rLeft = min(rx1, rx2)
            val rRight = max(rx1, rx2)
            val rTop = min(ry1, ry2)
            val rBottom = max(ry1, ry2)

            val dp = rPrice2 - rPrice1
            val pct = if (abs(rPrice1) > 1e-12) (dp / rPrice1) * 100.0 else 0.0
            val sign = if (dp >= 0.0) "+" else ""
            val primaryLine = "$sign${PineTechnicalLib.formatPrice(dp, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)"

            val barsCount = abs((rBar2 - rBar1).roundToInt())
            val durStr = durationFormatter(abs((rTime2 ?: 0L) - (rTime1 ?: 0L)))
            val volSum = sumMeasuredBarVolume(candles, rBar1, rBar2)
            val volStr = formatRulerVolumeCompact(volSum)
            val secondaryLine = buildString {
                append("$barsCount $barsLabel · $durStr")
                if (volStr.isNotEmpty()) {
                    append(" · Vol $volStr")
                }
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

            val preferAbove = rPrice2 >= rPrice1
            val cardYRaw = if (preferAbove) {
                val above = rTop - cardH - 12f
                if (above >= mainTop + 8f) above else (rBottom + 12f)
            } else {
                val below = rBottom + 12f
                if (below + cardH <= mainBottom - 8f) below else (rTop - cardH - 12f)
            }
            val cardX = ((rLeft + rRight) * 0.5f - cardW * 0.5f)
                .coerceIn(plotLeft + 6f, (clampedPlotRight - cardW - 6f).coerceAtLeast(plotLeft + 6f))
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
    }

    // Right-axis live P1 / P2 price pills (clipped strictly inside the price gutter)
    val gutterLeft = clampedPlotRight + 2f
    val gutterWidth = (totalW - gutterLeft - 2f).coerceAtLeast(24f)
    clipRect(clampedPlotRight + 1f, mainTop, totalW, mainBottom) {
        val p1Txt = geo.formatAxisPrice(rPrice1, minTick)
        val p1TextColor = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
        val p1M = renderCache.measure(
            textMeasurer = textMeasurer,
            text = p1Txt,
            baseStyle = axisTextStyle,
            colorOverride = p1TextColor,
            boldOverride = true
        )
        val pillH = p1M.size.height + 6f
        val p1Y = ry1.coerceIn(mainTop + pillH * 0.5f, (mainBottom - pillH * 0.5f).coerceAtLeast(mainTop + pillH * 0.5f))

        if (hasP2 && rPrice2 != null) {
            val ry2 = geo.priceToMainY(rPrice2)
            val p2Txt = geo.formatAxisPrice(rPrice2, minTick)
            val p2TextColor = if (tint.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val p2M = renderCache.measure(
                textMeasurer = textMeasurer,
                text = p2Txt,
                baseStyle = axisTextStyle,
                colorOverride = p2TextColor,
                boldOverride = true
            )
            var p2Y = ry2.coerceIn(mainTop + pillH * 0.5f, (mainBottom - pillH * 0.5f).coerceAtLeast(mainTop + pillH * 0.5f))

            // Avoid overlapping P1 and P2 pills on the right axis
            if (abs(p2Y - p1Y) < pillH + 2f) {
                val pushDown = p2Y >= p1Y
                p2Y = if (pushDown) {
                    (p1Y + pillH + 2f).coerceAtMost(mainBottom - pillH * 0.5f)
                } else {
                    (p1Y - pillH - 2f).coerceAtLeast(mainTop + pillH * 0.5f)
                }
            }

            drawRoundRect(
                color = tint,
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

    // Live 2.2x circular candlestick magnifier loupe while dragging P1 or P2
    if ((draggingEndpoint == 1 || draggingEndpoint == 2) && dragTouchOffset != null && candles.isNotEmpty()) {
        val activeBar = if (draggingEndpoint == 1) rBar1 else (rBar2 ?: rBar1)
        val activePrice = if (draggingEndpoint == 1) rPrice1 else (rPrice2 ?: rPrice1)
        val activeTag = if (draggingEndpoint == 1) rSnapTag1 else rSnapTag2
        val activeColor = if (draggingEndpoint == 1) accentColor else tint
        val targetX = geo.barToX(activeBar)
        val targetY = geo.priceToMainY(activePrice)

        val loupeRadius = (52f * density).coerceIn(72f, 156f)
        val verticalOffset = loupeRadius + 30f * density
        val preferLoupeAbove = dragTouchOffset.y - verticalOffset - loupeRadius >= mainTop + 4f
        val loupeCenterY = if (preferLoupeAbove) {
            (dragTouchOffset.y - verticalOffset).coerceAtLeast(mainTop + loupeRadius + 6f)
        } else {
            (dragTouchOffset.y + verticalOffset).coerceAtMost(mainBottom - loupeRadius - 6f)
        }
        val loupeCenterX = dragTouchOffset.x
            .coerceIn(plotLeft + loupeRadius + 6f, (clampedPlotRight - loupeRadius - 6f).coerceAtLeast(plotLeft + loupeRadius + 6f))
        val loupeCenter = Offset(loupeCenterX, loupeCenterY)
        val zoom = 2.15f

        // Subtle outer drop shadow ring
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = loupeRadius + 4f,
            center = loupeCenter
        )

        val loupePath = Path().apply {
            addOval(Rect(center = loupeCenter, radius = loupeRadius))
        }
        clipPath(loupePath) {
            drawCircle(
                color = surfaceColor.copy(alpha = 0.98f),
                radius = loupeRadius,
                center = loupeCenter
            )

            // Faint zoomed horizontal gridlines
            val stepPx = 32f
            var gy = loupeCenter.y - loupeRadius
            while (gy <= loupeCenter.y + loupeRadius) {
                drawLine(
                    color = gridColor.copy(alpha = 0.35f),
                    start = Offset(loupeCenter.x - loupeRadius, gy),
                    end = Offset(loupeCenter.x + loupeRadius, gy),
                    strokeWidth = 0.8f
                )
                gy += stepPx
            }

            // Render nearby candles zoomed 2.15x centered on (targetX, targetY)
            val centerIdx = activeBar.roundToInt().coerceIn(0, candles.lastIndex)
            val startIdx = (centerIdx - 12).coerceAtLeast(0)
            val endIdx = (centerIdx + 12).coerceAtMost(candles.lastIndex)
            val zoomedBodyHalfW = (geo.barSpacingPx * zoom * 0.34f).coerceIn(3f, 20f)
            for (i in startIdx..endIdx) {
                val c = candles[i]
                val cx = loupeCenter.x + (geo.barToX(i.toFloat()) - targetX) * zoom
                if (cx < loupeCenter.x - loupeRadius - zoomedBodyHalfW || cx > loupeCenter.x + loupeRadius + zoomedBodyHalfW) continue
                val col = if (c.close >= c.open) bullColor else bearColor
                val hy = loupeCenter.y + (geo.priceToMainY(c.high) - targetY) * zoom
                val ly = loupeCenter.y + (geo.priceToMainY(c.low) - targetY) * zoom
                val oy = loupeCenter.y + (geo.priceToMainY(c.open) - targetY) * zoom
                val cy = loupeCenter.y + (geo.priceToMainY(c.close) - targetY) * zoom
                drawLine(
                    color = col,
                    start = Offset(cx, hy),
                    end = Offset(cx, ly),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
                val bodyTop = min(oy, cy)
                val bodyH = max(2f, abs(cy - oy))
                drawRect(
                    color = col,
                    topLeft = Offset(cx - zoomedBodyHalfW, bodyTop),
                    size = Size(zoomedBodyHalfW * 2f, bodyH)
                )
            }

            // Crosshair lines centered on target OHLC anchor
            drawLine(
                color = activeColor.copy(alpha = 0.72f),
                start = Offset(loupeCenter.x - loupeRadius, loupeCenter.y),
                end = Offset(loupeCenter.x + loupeRadius, loupeCenter.y),
                strokeWidth = 1.1f,
                pathEffect = subgridDashEffect
            )
            drawLine(
                color = activeColor.copy(alpha = 0.72f),
                start = Offset(loupeCenter.x, loupeCenter.y - loupeRadius),
                end = Offset(loupeCenter.x, loupeCenter.y + loupeRadius),
                strokeWidth = 1.1f,
                pathEffect = subgridDashEffect
            )
            drawCircle(color = activeColor.copy(alpha = 0.30f), radius = 10f, center = loupeCenter)
            drawCircle(color = activeColor, radius = 4.2f, center = loupeCenter)
            drawCircle(color = Color.White, radius = 1.8f, center = loupeCenter)

            // Bottom readout pill inside the loupe rim
            val readout = if (activeTag.isNotEmpty()) {
                "$activeTag  ${geo.formatAxisPrice(activePrice, minTick)}"
            } else {
                geo.formatAxisPrice(activePrice, minTick)
            }
            val rm = renderCache.measure(
                textMeasurer = textMeasurer,
                text = readout,
                baseStyle = axisTextStyle,
                colorOverride = textPrimaryColor,
                boldOverride = true
            )
            val rw = rm.size.width + 14f
            val rh = rm.size.height + 6f
            val rx = loupeCenter.x - rw * 0.5f
            val ry = loupeCenter.y + loupeRadius - rh - 10f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.78f),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(rh * 0.5f, rh * 0.5f)
            )
            drawText(rm, topLeft = Offset(rx + 7f, ry + 3f))
        }

        // Crisp glowing outer ring border
        drawCircle(
            color = activeColor,
            radius = loupeRadius,
            center = loupeCenter,
            style = Stroke(width = 2.6f)
        )
    }
}
