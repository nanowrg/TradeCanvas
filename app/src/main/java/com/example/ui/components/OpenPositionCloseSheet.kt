package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.pine.PineTechnicalLib
import com.example.model.OpenTradePosition
import com.example.model.estimateLiveRoePct
import com.example.model.estimatePnlAtPrice
import com.example.model.formatSignedPnl
import com.example.model.formatTradePricePlain
import com.example.model.formatTradeSize
import com.example.model.roundCloseSize
import com.example.model.validateBreakEvenSlMove
import com.example.model.validateCloseSize
import com.example.ui.theme.LocalDegenColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Management sheet for an ALREADY OPEN position on Bitget Futures or SimpleFX.
 * Strictly provides partial/full closing, 1-tap Move SL to Break-Even, and active TP overview.
 * Zero order-opening controls exist here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenPositionCloseSheet(
    position: OpenTradePosition,
    liveMarkPrice: Double?,
    minTick: Double,
    isActionInProgress: Boolean,
    lastError: String?,
    onDismiss: () -> Unit,
    onConfirmClose: (closeSize: Double, isFullClose: Boolean) -> Unit,
    onMoveSlToBreakEven: () -> Unit
) {
    val palette = LocalDegenColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveMark = liveMarkPrice?.takeIf { it.isFinite() && it > 0.0 } ?: position.markPrice
    val sideColor = if (position.isLong) palette.bull else palette.bear
    val livePnl = if (liveMarkPrice != null && liveMarkPrice > 0.0 && liveMarkPrice.isFinite()) {
        estimatePnlAtPrice(position, liveMarkPrice, position.size) + position.swapAndFees
    } else {
        position.unrealizedPnl
    }

    var selectedPct by remember(position.id) { mutableStateOf<Int?>(100) }
    var sizeText by remember(position.id) { mutableStateOf(formatTradePricePlain(position.size)) }
    androidx.compose.runtime.LaunchedEffect(position.id, position.size) {
        val pct = selectedPct
        if (pct != null) {
            val target = if (pct == 100) position.size else roundCloseSize(position.size * (pct / 100.0))
            sizeText = formatTradePricePlain(target)
        } else {
            val currentVal = sizeText.trim().replace(',', '.').toDoubleOrNull()
            if (currentVal != null && currentVal > position.size) {
                selectedPct = 100
                sizeText = formatTradePricePlain(position.size)
            }
        }
    }
    val parsedSize = sizeText.trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN
    val isFullClose = parsedSize.isFinite() && abs(parsedSize - position.size) <= position.size * 0.001
    val sizeError = validateCloseSize(parsedSize, position.size)
    val estRealizedPnl = if (sizeError == null) estimatePnlAtPrice(position, effectiveMark, parsedSize) else 0.0
    val beError = validateBreakEvenSlMove(position.copy(markPrice = effectiveMark))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(sideColor)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (position.isLong) "LONG" else "SHORT",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = position.symbol,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    position.leverage?.let { lev ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${lev.roundToInt()}x",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textMuted
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatSignedPnl(livePnl, position.quoteCurrency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (livePnl >= 0.0) palette.bull else palette.bear
                    )
                    estimateLiveRoePct(position, livePnl)?.let { roe ->
                        val sign = if (roe > 0.0) "+" else ""
                        Text(
                            text = "$sign${String.format(Locale.US, "%.2f", roe)}% ROE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (roe >= 0.0) palette.bull else palette.bear
                        )
                    }
                }
            }

            // Key Metrics Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("Entrada", PineTechnicalLib.formatPrice(position.entryPrice, minTick))
                MetricCol("Actual", PineTechnicalLib.formatPrice(effectiveMark, minTick))
                MetricCol("BE", PineTechnicalLib.formatPrice(position.breakEvenPrice, minTick))
                MetricCol("Tamaño", formatTradeSize(position.size))
            }

            position.liquidationPrice?.let { liq ->
                Text(
                    text = "Liquidación estimada: ${PineTechnicalLib.formatPrice(liq, minTick)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFF7043)
                )
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

            // Partial / Full Close Section
            Text(
                text = "Cerrar posición (parcial o completo)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25, 50, 75, 100).forEach { pct ->
                    val selected = selectedPct == pct
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.18f) else palette.card)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.border,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = !isActionInProgress) {
                                selectedPct = pct
                                val target = if (pct == 100) position.size else roundCloseSize(position.size * (pct / 100.0))
                                sizeText = formatTradePricePlain(target)
                            }
                            .testTag("close_pct_chip_$pct")
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) palette.accent else palette.textPrimary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = sizeText,
                onValueChange = { next ->
                    selectedPct = null
                    sizeText = next
                },
                label = { Text("Cantidad a cerrar (máx. ${formatTradeSize(position.size)})") },
                singleLine = true,
                enabled = !isActionInProgress,
                isError = sizeError != null,
                supportingText = {
                    if (sizeError != null) {
                        Text(sizeError, color = palette.bear)
                    } else {
                        Text(
                            "PnL estimado al cerrar: ${formatSignedPnl(estRealizedPnl, position.quoteCurrency)}",
                            color = if (estRealizedPnl >= 0.0) palette.bull else palette.bear
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("close_size_input")
            )

            Button(
                onClick = { onConfirmClose(parsedSize, isFullClose) },
                enabled = sizeError == null && !isActionInProgress,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.bear,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("confirm_close_position_button")
            ) {
                if (isActionInProgress) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isFullClose) "Cerrar 100% (todo)" else "Cerrar parcial (${formatTradeSize(parsedSize.takeIf { it.isFinite() } ?: 0.0)})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

            // Stop Loss / Break-Even helper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Stop Loss",
                        tint = palette.bear,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Stop Loss actual",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        val sl = position.stopLoss
                        Text(
                            text = if (sl != null) {
                                "${PineTechnicalLib.formatPrice(sl.triggerPrice, minTick)} (${formatSignedPnl(sl.estimatedPnl ?: estimatePnlAtPrice(position, sl.triggerPrice, sl.size), position.quoteCurrency)})"
                            } else {
                                "Sin Stop Loss activo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
                OutlinedButton(
                    onClick = onMoveSlToBreakEven,
                    enabled = beError == null && !isActionInProgress,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("move_sl_to_be_button")
                ) {
                    Text(
                        text = "SL a BE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            if (beError != null) {
                Text(
                    text = beError,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }

            // Active Take Profits summary
            if (position.takeProfits.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = "Take Profit",
                            tint = palette.bull,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Take Profits activos (${position.takeProfits.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    position.takeProfits.forEachIndexed { idx, tp ->
                        val pctText = tp.sizePctOfPosition?.roundToInt()?.let { "$it%" } ?: if (tp.isFullPosition) "100%" else ""
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "TP${idx + 1} ($pctText) • ${PineTechnicalLib.formatPrice(tp.triggerPrice, minTick)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = formatSignedPnl(tp.estimatedPnl ?: estimatePnlAtPrice(position, tp.triggerPrice, tp.size), position.quoteCurrency),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.bull
                            )
                        }
                    }
                }
            }

            Text(
                text = "Desliza las líneas SL/TP verticalmente en el gráfico para ajustar sus precios.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = palette.textMuted
            )

            if (!lastError.isNullOrBlank()) {
                Text(
                    text = lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.bear,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bear.copy(alpha = 0.12f))
                        .padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    val palette = LocalDegenColors.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
    }
}
