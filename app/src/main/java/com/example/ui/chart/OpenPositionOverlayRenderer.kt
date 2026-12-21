package com.example.ui.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.pine.PineTechnicalLib
import com.example.model.OpenTradePosition
import com.example.model.estimateLiveRoePct
import com.example.model.estimatePnlAtPrice
import com.example.model.formatSignedPnl
import com.example.model.formatTradeSize
import com.example.model.roundToTick
import kotlin.math.roundToInt

enum class OpenTradeLineKind {
    STOP_LOSS,
    TAKE_PROFIT
}

@Immutable
data class OpenTradeDragTarget(
    val positionId: String,
    val kind: OpenTradeLineKind,
    val orderId: String? = null
)

@Immutable
data class OpenTradeLiveDrag(
    val target: OpenTradeDragTarget,
    val price: Double,
    val estimatedPnl: Double,
    val quoteCurrency: String
)

private val DashLongEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
private val DashShortEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
private val DotEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f), 0f)

private val BreakEvenColor = Color(0xFF42A5F5)
private val LiqColor = Color(0xFFFF7043)

/**
 * Draws horizontal lines for open trades (Entry, Break-even, Liquidation, Stop Loss, and full/partial Take Profits).
 * Executed inside the main chart clipRect.
 */
fun DrawScope.drawOpenPositionLines(
    positions: List<OpenTradePosition>,
    liveDrag: OpenTradeLiveDrag?,
    geo: ChartGeometry,
    minTick: Double,
    bullColor: Color,
    bearColor: Color,
    textMeasurer: TextMeasurer,
    tagStyle: TextStyle,
    renderCache: ChartRenderCache
) {
    if (positions.isEmpty()) return

    for (pos in positions) {
        val sideColor = if (pos.isLong) bullColor else bearColor

        // 1. Entry line (solid, crisp)
        val entryY = geo.priceToMainY(pos.entryPrice)
        if (entryY in (geo.mainTop - 4f)..(geo.mainBottom + 4f)) {
            drawLine(
                color = sideColor.copy(alpha = 0.95f),
                start = Offset(geo.plotLeft, entryY),
                end = Offset(geo.plotRight, entryY),
                strokeWidth = 2.0f
            )
        }

        // 2. Break-even line (Punto de equilibrio / BE)
        val be = pos.breakEvenPrice
        if (be.isFinite() && be > 0.0) {
            val beY = geo.priceToMainY(be)
            if (beY in (geo.mainTop - 4f)..(geo.mainBottom + 4f)) {
                drawLine(
                    color = BreakEvenColor.copy(alpha = 0.85f),
                    start = Offset(geo.plotLeft, beY),
                    end = Offset(geo.plotRight, beY),
                    strokeWidth = 1.3f,
                    pathEffect = DashShortEffect
                )
                drawSmallLineBadge(
                    text = "BE ${PineTechnicalLib.formatPrice(be, minTick)}",
                    y = beY,
                    bgColor = BreakEvenColor.copy(alpha = 0.92f),
                    geo = geo,
                    alignLeft = true,
                    textMeasurer = textMeasurer,
                    tagStyle = tagStyle,
                    renderCache = renderCache
                )
            }
        }

        // 3. Liquidation line (Bitget Futures when present)
        val liq = pos.liquidationPrice
        if (liq != null && liq.isFinite() && liq > 0.0) {
            val liqY = geo.priceToMainY(liq)
            if (liqY in (geo.mainTop - 4f)..(geo.mainBottom + 4f)) {
                drawLine(
                    color = LiqColor.copy(alpha = 0.78f),
                    start = Offset(geo.plotLeft, liqY),
                    end = Offset(geo.plotRight, liqY),
                    strokeWidth = 1.3f,
                    pathEffect = DotEffect
                )
                drawSmallLineBadge(
                    text = "LIQ ${PineTechnicalLib.formatPrice(liq, minTick)}",
                    y = liqY,
                    bgColor = LiqColor.copy(alpha = 0.90f),
                    geo = geo,
                    alignLeft = true,
                    textMeasurer = textMeasurer,
                    tagStyle = tagStyle,
                    renderCache = renderCache
                )
            }
        }

        // 4. Stop Loss line (SL) — solid thicker while dragging
        val sl = pos.stopLoss
        if (sl != null && sl.triggerPrice > 0.0) {
            val isDraggingSl = liveDrag?.target?.positionId == pos.id &&
                liveDrag.target.kind == OpenTradeLineKind.STOP_LOSS
            val drawPrice = if (isDraggingSl) liveDrag.price else sl.triggerPrice
            val slY = geo.priceToMainY(drawPrice)
            if (slY in (geo.mainTop - 6f)..(geo.mainBottom + 6f)) {
                drawLine(
                    color = bearColor.copy(alpha = if (isDraggingSl) 1f else 0.92f),
                    start = Offset(geo.plotLeft, slY),
                    end = Offset(geo.plotRight, slY),
                    strokeWidth = if (isDraggingSl) 2.6f else 1.7f,
                    pathEffect = if (isDraggingSl) null else DashLongEffect
                )
            }
        }

        // 5. Take Profit line(s) (full or multiple partial TPs)
        for (tp in pos.takeProfits) {
            if (tp.triggerPrice <= 0.0) continue
            val isDraggingTp = liveDrag?.target?.positionId == pos.id &&
                liveDrag.target.kind == OpenTradeLineKind.TAKE_PROFIT &&
                liveDrag.target.orderId == tp.orderId
            val drawPrice = if (isDraggingTp) liveDrag.price else tp.triggerPrice
            val tpY = geo.priceToMainY(drawPrice)
            if (tpY in (geo.mainTop - 6f)..(geo.mainBottom + 6f)) {
                drawLine(
                    color = bullColor.copy(alpha = if (isDraggingTp) 1f else 0.90f),
                    start = Offset(geo.plotLeft, tpY),
                    end = Offset(geo.plotRight, tpY),
                    strokeWidth = if (isDraggingTp) 2.6f else 1.6f,
                    pathEffect = if (isDraggingTp) null else DashLongEffect
                )
            }
        }
    }
}

/**
 * Draws the right-axis price pill for whichever SL/TP line the user is actively dragging.
 */
fun DrawScope.drawOpenPositionDragAxisPill(
    liveDrag: OpenTradeLiveDrag?,
    geo: ChartGeometry,
    plotRight: Float,
    mainTop: Float,
    mainBottom: Float,
    totalW: Float,
    priceAxisWidthPx: Float,
    minTick: Double,
    bullColor: Color,
    bearColor: Color,
    textMeasurer: TextMeasurer,
    pillStyle: TextStyle,
    renderCache: ChartRenderCache
) {
    val drag = liveDrag ?: return
    val bgColor = if (drag.target.kind == OpenTradeLineKind.STOP_LOSS) bearColor else bullColor
    val maxMainAxisBottom = (mainBottom - 2f).coerceAtLeast(mainTop + 26f)
    val ay = geo.priceToMainY(drag.price)
        .coerceIn(mainTop + 12f, (maxMainAxisBottom - 12f).coerceAtLeast(mainTop + 12f))
    val txt = geo.formatAxisPrice(drag.price, minTick)
    val m = renderCache.measure(textMeasurer, txt, pillStyle, colorOverride = Color.White, boldOverride = true)
    val pillH = m.size.height + 6f
    clipRect(plotRight + 1f, mainTop, totalW, mainBottom) {
        drawRoundRect(
            color = bgColor,
            topLeft = Offset(plotRight + 2f, ay - pillH / 2f),
            size = Size(priceAxisWidthPx - 4f, pillH),
            cornerRadius = CornerRadius(3f, 3f)
        )
        val ax = (totalW - 5f - m.size.width).coerceAtLeast(plotRight + 4f)
        drawText(m, topLeft = Offset(ax, ay - m.size.height / 2f))
    }
}

private fun DrawScope.drawSmallLineBadge(
    text: String,
    y: Float,
    bgColor: Color,
    geo: ChartGeometry,
    alignLeft: Boolean,
    textMeasurer: TextMeasurer,
    tagStyle: TextStyle,
    renderCache: ChartRenderCache
) {
    val m = renderCache.measure(textMeasurer, text, tagStyle, colorOverride = Color.White, boldOverride = true)
    val padX = 6f
    val padY = 2.5f
    val pw = m.size.width + padX * 2f
    val ph = m.size.height + padY * 2f
    val left = if (alignLeft) geo.plotLeft + 6f else (geo.plotRight - pw - 6f).coerceAtLeast(geo.plotLeft + 4f)
    val top = (y - ph / 2f).coerceIn(geo.mainTop + 2f, (geo.mainBottom - ph - 2f).coerceAtLeast(geo.mainTop + 2f))
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(left, top),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawText(m, topLeft = Offset(left + padX, top + padY))
}

/**
 * Interactive Compose pills layered over the chart plot for open trades:
 * - Entry pill with `✕` button (48.dp touch target) to open the partial/full close sheet.
 * - Vertically draggable SL pill (with live price & est. PnL preview, commits on release).
 * - Vertically draggable TP pill(s) (supports full or multiple partial TPs).
 */
@Composable
fun OpenPositionInteractivePills(
    positions: List<OpenTradePosition>,
    liveMarkPrice: Double?,
    geo: ChartGeometry,
    plotLeft: Float,
    plotRight: Float,
    mainTop: Float,
    mainBottom: Float,
    minTick: Double,
    bullColor: Color,
    bearColor: Color,
    surfaceColor: Color,
    liveDrag: OpenTradeLiveDrag?,
    onLiveDragChange: (OpenTradeLiveDrag?) -> Unit,
    onOpenCloseSheet: (positionId: String) -> Unit,
    onCommitStopLoss: (pos: OpenTradePosition, newPrice: Double) -> Unit,
    onCommitTakeProfit: (pos: OpenTradePosition, tpOrderId: String, newPrice: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    if (positions.isEmpty()) return
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val halfTouchPx = with(density) { 24.dp.toPx() }
    val minPillSpacingPx = with(density) { 30.dp.toPx() }
    val rightInsetPx = with(density) { 6.dp.toPx() }
    val leftInsetPx = with(density) { 6.dp.toPx() }

    val minPillCenterY = mainTop + halfTouchPx
    val maxPillCenterY = (mainBottom - halfTouchPx).coerceAtLeast(minPillCenterY)

    // Precompute vertical positions for all visible right-side SL/TP pills to avoid visual overlap
    val rawRightPillYs = mutableListOf<Pair<String, Float>>()
    var activeDragKey: String? = null
    for (pos in positions) {
        val sl = pos.stopLoss
        if (sl != null && sl.triggerPrice > 0.0) {
            val isDraggingSl = liveDrag?.target?.positionId == pos.id &&
                liveDrag.target.kind == OpenTradeLineKind.STOP_LOSS
            val displayPrice = if (isDraggingSl) liveDrag.price else sl.triggerPrice
            val slY = geo.priceToMainY(displayPrice)
            if (slY in (mainTop + 2f)..(mainBottom - 2f)) {
                val key = "sl_${pos.id}"
                rawRightPillYs.add(key to slY)
                if (isDraggingSl) activeDragKey = key
            }
        }
        pos.takeProfits.forEachIndexed { idx, tp ->
            if (tp.triggerPrice <= 0.0) return@forEachIndexed
            val isDraggingTp = liveDrag?.target?.positionId == pos.id &&
                liveDrag.target.kind == OpenTradeLineKind.TAKE_PROFIT &&
                liveDrag.target.orderId == tp.orderId
            val displayPrice = if (isDraggingTp) liveDrag.price else tp.triggerPrice
            val tpY = geo.priceToMainY(displayPrice)
            if (tpY in (mainTop + 2f)..(mainBottom - 2f)) {
                val key = "tp_${pos.id}_$idx"
                rawRightPillYs.add(key to tpY)
                if (isDraggingTp) activeDragKey = key
            }
        }
    }
    val resolvedPillYs = resolveVerticalPillPositions(
        items = rawRightPillYs,
        minSpacingPx = minPillSpacingPx,
        minY = minPillCenterY,
        maxY = maxPillCenterY,
        pinnedKey = activeDragKey
    )

    Box(modifier = modifier) {
        for (pos in positions) {
            val sideColor = if (pos.isLong) bullColor else bearColor
            val livePnl = if (liveMarkPrice != null && liveMarkPrice > 0.0 && liveMarkPrice.isFinite()) {
                estimatePnlAtPrice(pos, liveMarkPrice, pos.size) + pos.swapAndFees
            } else {
                pos.unrealizedPnl
            }

            // 1. Entry Pill (left side of chart) with accessible 48.dp `✕` button
            val entryY = geo.priceToMainY(pos.entryPrice)
            if (entryY in (mainTop + 4f)..(mainBottom - 4f)) {
                val sideLabel = if (pos.isLong) "L" else "S"
                val sizeLabel = formatTradeSize(pos.size)
                val pnlLabel = formatSignedPnl(livePnl, pos.quoteCurrency)
                val roePart = estimateLiveRoePct(pos, livePnl)?.let {
                    val sign = if (it > 0) "+" else ""
                    " ($sign${String.format(java.util.Locale.US, "%.1f", it)}%)"
                }.orEmpty()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset {
                            val x = (plotLeft + leftInsetPx).roundToInt()
                            val y = (entryY - halfTouchPx).roundToInt()
                                .coerceIn(mainTop.roundToInt(), (mainBottom - halfTouchPx * 2f).roundToInt().coerceAtLeast(mainTop.roundToInt()))
                            IntOffset(x, y)
                        }
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(surfaceColor.copy(alpha = 0.94f))
                            .border(1.2.dp, sideColor, RoundedCornerShape(6.dp))
                            .clickable { onOpenCloseSheet(pos.id) }
                            .padding(start = 7.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
                            .testTag("open_pos_entry_pill_${pos.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(sideColor)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "$sideLabel $sizeLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = " $pnlLabel$roePart",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                            color = if (livePnl >= 0.0) bullColor else bearColor,
                            maxLines = 1
                        )
                    }

                    // Dedicated 48.dp `✕` close button right next to Entry pill
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clickable { onOpenCloseSheet(pos.id) }
                            .testTag("open_pos_close_btn_${pos.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(bearColor.copy(alpha = 0.92f))
                                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar posición ${pos.symbol}",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // 2. Draggable Stop Loss Pill (right side inside plot)
            val sl = pos.stopLoss
            if (sl != null && sl.triggerPrice > 0.0) {
                val slKey = "sl_${pos.id}"
                val slY = resolvedPillYs[slKey]
                if (slY != null) {
                    val isDraggingSl = liveDrag?.target?.positionId == pos.id &&
                        liveDrag.target.kind == OpenTradeLineKind.STOP_LOSS
                    val displayPrice = if (isDraggingSl) liveDrag.price else sl.triggerPrice
                    val displayPnl = if (isDraggingSl) liveDrag.estimatedPnl else (sl.estimatedPnl ?: estimatePnlAtPrice(pos, displayPrice, sl.size))

                    DraggableLevelPill(
                        label = if (isDraggingSl) {
                            "SL ${PineTechnicalLib.formatPrice(displayPrice, minTick)} (${formatSignedPnl(displayPnl, pos.quoteCurrency)})"
                        } else {
                            "SL ${formatSignedPnl(displayPnl, pos.quoteCurrency)}"
                        },
                        accentColor = bearColor,
                        isDragging = isDraggingSl,
                        yPx = slY,
                        initialDragPrice = sl.triggerPrice,
                        geo = geo,
                        minTick = minTick,
                        plotLeft = plotLeft,
                        plotRight = plotRight,
                        mainTop = mainTop,
                        mainBottom = mainBottom,
                        halfTouchPx = halfTouchPx,
                        rightInsetPx = rightInsetPx,
                        contentDescription = "Arrastrar Stop Loss de ${pos.symbol}",
                        testTag = "open_pos_sl_pill_${pos.id}",
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLiveDragChange(
                                OpenTradeLiveDrag(
                                    target = OpenTradeDragTarget(pos.id, OpenTradeLineKind.STOP_LOSS, sl.orderId),
                                    price = sl.triggerPrice,
                                    estimatedPnl = estimatePnlAtPrice(pos, sl.triggerPrice, sl.size),
                                    quoteCurrency = pos.quoteCurrency
                                )
                            )
                        },
                        onDragToPrice = { newPrice ->
                            val curDrag = liveDrag ?: OpenTradeLiveDrag(
                                target = OpenTradeDragTarget(pos.id, OpenTradeLineKind.STOP_LOSS, sl.orderId),
                                price = sl.triggerPrice,
                                estimatedPnl = estimatePnlAtPrice(pos, sl.triggerPrice, sl.size),
                                quoteCurrency = pos.quoteCurrency
                            )
                            onLiveDragChange(
                                curDrag.copy(
                                    price = newPrice,
                                    estimatedPnl = estimatePnlAtPrice(pos, newPrice, sl.size)
                                )
                            )
                        },
                        onDragEnd = { finalPrice ->
                            onLiveDragChange(null)
                            if (finalPrice != null && finalPrice.isFinite() && finalPrice > 0.0) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCommitStopLoss(pos, finalPrice)
                            }
                        },
                        onDragCancel = { onLiveDragChange(null) }
                    )
                }
            }

            // 3. Draggable Take Profit Pill(s) — full or multiple partial TPs
            pos.takeProfits.forEachIndexed { idx, tp ->
                if (tp.triggerPrice <= 0.0) return@forEachIndexed
                val tpKey = "tp_${pos.id}_$idx"
                val tpY = resolvedPillYs[tpKey] ?: return@forEachIndexed
                val isDraggingTp = liveDrag?.target?.positionId == pos.id &&
                    liveDrag.target.kind == OpenTradeLineKind.TAKE_PROFIT &&
                    liveDrag.target.orderId == tp.orderId
                val displayPrice = if (isDraggingTp) liveDrag.price else tp.triggerPrice
                val displayPnl = if (isDraggingTp) liveDrag.estimatedPnl else (tp.estimatedPnl ?: estimatePnlAtPrice(pos, displayPrice, tp.size))
                val prefix = if (pos.takeProfits.size > 1) {
                    val pct = tp.sizePctOfPosition?.roundToInt()
                    if (pct != null && !tp.isFullPosition) "TP${idx + 1} $pct%" else "TP${idx + 1}"
                } else {
                    val pct = tp.sizePctOfPosition?.roundToInt()
                    if (pct != null && !tp.isFullPosition) "TP $pct%" else "TP"
                }

                DraggableLevelPill(
                    label = if (isDraggingTp) {
                        "$prefix ${PineTechnicalLib.formatPrice(displayPrice, minTick)} (${formatSignedPnl(displayPnl, pos.quoteCurrency)})"
                    } else {
                        "$prefix ${formatSignedPnl(displayPnl, pos.quoteCurrency)}"
                    },
                    accentColor = bullColor,
                    isDragging = isDraggingTp,
                    yPx = tpY,
                    initialDragPrice = tp.triggerPrice,
                    geo = geo,
                    minTick = minTick,
                    plotLeft = plotLeft,
                    plotRight = plotRight,
                    mainTop = mainTop,
                    mainBottom = mainBottom,
                    halfTouchPx = halfTouchPx,
                    rightInsetPx = rightInsetPx,
                    contentDescription = "Arrastrar $prefix de ${pos.symbol}",
                    testTag = "open_pos_tp_pill_${pos.id}_$idx",
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLiveDragChange(
                            OpenTradeLiveDrag(
                                target = OpenTradeDragTarget(pos.id, OpenTradeLineKind.TAKE_PROFIT, tp.orderId),
                                price = tp.triggerPrice,
                                estimatedPnl = estimatePnlAtPrice(pos, tp.triggerPrice, tp.size),
                                quoteCurrency = pos.quoteCurrency
                            )
                        )
                    },
                    onDragToPrice = { newPrice ->
                        val curDrag = liveDrag ?: OpenTradeLiveDrag(
                            target = OpenTradeDragTarget(pos.id, OpenTradeLineKind.TAKE_PROFIT, tp.orderId),
                            price = tp.triggerPrice,
                            estimatedPnl = estimatePnlAtPrice(pos, tp.triggerPrice, tp.size),
                            quoteCurrency = pos.quoteCurrency
                        )
                        onLiveDragChange(
                            curDrag.copy(
                                price = newPrice,
                                estimatedPnl = estimatePnlAtPrice(pos, newPrice, tp.size)
                            )
                        )
                    },
                    onDragEnd = { finalPrice ->
                        onLiveDragChange(null)
                        if (finalPrice != null && finalPrice.isFinite() && finalPrice > 0.0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCommitTakeProfit(pos, tp.orderId, finalPrice)
                        }
                    },
                    onDragCancel = { onLiveDragChange(null) }
                )
            }
        }
    }
}

private fun resolveVerticalPillPositions(
    items: List<Pair<String, Float>>,
    minSpacingPx: Float,
    minY: Float,
    maxY: Float,
    pinnedKey: String? = null
): Map<String, Float> {
    if (items.size <= 1) return items.toMap()
    val safeMax = maxY.coerceAtLeast(minY)
    val sorted = items.sortedBy { it.second }
    val ys = FloatArray(sorted.size) { sorted[it].second.coerceIn(minY, safeMax) }

    // Forward pass: push overlapping lower pills down
    for (i in 1 until ys.size) {
        if (ys[i] - ys[i - 1] < minSpacingPx) {
            ys[i] = (ys[i - 1] + minSpacingPx).coerceAtMost(safeMax)
        }
    }
    // Backward pass: push overlapping upper pills up if clamped at bottom
    for (i in ys.size - 2 downTo 0) {
        if (ys[i + 1] - ys[i] < minSpacingPx) {
            ys[i] = (ys[i + 1] - minSpacingPx).coerceAtLeast(minY)
        }
    }

    val result = HashMap<String, Float>(sorted.size)
    for (i in sorted.indices) {
        val (key, rawY) = sorted[i]
        result[key] = if (key == pinnedKey) rawY.coerceIn(minY, safeMax) else ys[i]
    }
    return result
}

@Composable
private fun DraggableLevelPill(
    label: String,
    accentColor: Color,
    isDragging: Boolean,
    yPx: Float,
    initialDragPrice: Double,
    geo: ChartGeometry,
    minTick: Double,
    plotLeft: Float,
    plotRight: Float,
    mainTop: Float,
    mainBottom: Float,
    halfTouchPx: Float,
    rightInsetPx: Float,
    contentDescription: String,
    testTag: String,
    onDragStart: () -> Unit,
    onDragToPrice: (Double) -> Unit,
    onDragEnd: (Double?) -> Unit,
    onDragCancel: () -> Unit
) {
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragToPrice by rememberUpdatedState(onDragToPrice)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)
    val latestGeo by rememberUpdatedState(geo)
    val latestMainTop by rememberUpdatedState(mainTop)
    val latestMainBottom by rememberUpdatedState(mainBottom)
    val latestMinTick by rememberUpdatedState(minTick)
    val latestInitialPrice by rememberUpdatedState(initialDragPrice)
    val fallbackWidthPx = with(LocalDensity.current) { (if (isDragging) 180.dp else 112.dp).toPx().roundToInt() }
    var measuredWidthPx by remember { mutableIntStateOf(0) }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier
            .onSizeChanged { measuredWidthPx = it.width }
            .offset {
                val activeW = if (measuredWidthPx > 0) measuredWidthPx else fallbackWidthPx
                val x = (plotRight - rightInsetPx - activeW)
                    .coerceAtLeast(plotLeft + 4f)
                    .roundToInt()
                val y = (yPx - halfTouchPx).roundToInt()
                    .coerceIn(
                        mainTop.roundToInt(),
                        (mainBottom - halfTouchPx * 2f).roundToInt().coerceAtLeast(mainTop.roundToInt())
                    )
                IntOffset(x, y)
            }
            .height(48.dp)
            .pointerInput(testTag) {
                var dragCursorY = Float.NaN
                var lastSnappedPrice: Double? = null
                detectVerticalDragGestures(
                    onDragStart = {
                        dragCursorY = latestGeo.priceToMainY(latestInitialPrice)
                            .coerceIn(latestMainTop + 4f, latestMainBottom - 4f)
                        lastSnappedPrice = roundToTick(latestInitialPrice, latestMinTick)
                        latestOnDragStart()
                    },
                    onDragEnd = {
                        val committed = lastSnappedPrice
                        dragCursorY = Float.NaN
                        lastSnappedPrice = null
                        latestOnDragEnd(committed)
                    },
                    onDragCancel = {
                        dragCursorY = Float.NaN
                        lastSnappedPrice = null
                        latestOnDragCancel()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        if (!dragCursorY.isFinite()) {
                            dragCursorY = latestGeo.priceToMainY(latestInitialPrice)
                        }
                        dragCursorY = (dragCursorY + dragAmount)
                            .coerceIn(latestMainTop + 4f, latestMainBottom - 4f)
                        val rawPrice = latestGeo.mainYToPrice(dragCursorY)
                        val snapped = roundToTick(rawPrice, latestMinTick)
                        if (snapped.isFinite() && snapped > 0.0) {
                            lastSnappedPrice = snapped
                            latestOnDragToPrice(snapped)
                        }
                    }
                )
            }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (isDragging) accentColor else accentColor.copy(alpha = 0.90f))
                .border(
                    width = if (isDragging) 1.5.dp else 0.8.dp,
                    color = Color.White.copy(alpha = if (isDragging) 0.85f else 0.35f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
