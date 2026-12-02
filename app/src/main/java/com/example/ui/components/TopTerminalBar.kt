package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.model.Candle
import com.example.model.ChartType
import com.example.model.StreamHealth
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.TimeoutYellow
import com.example.ui.theme.WarnOrange
import java.util.Locale

@Composable
fun TopTerminalBar(
    symbolMeta: SymbolMeta,
    timeframe: Timeframe,
    candles: List<Candle>,
    streamHealth: StreamHealth,
    isReplayActive: Boolean,
    onOpenWatchlist: () -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    modifier: Modifier = Modifier,
    isLoadingOlderHistory: Boolean = false,
    onRetryStream: () -> Unit = {},
    chartType: ChartType = ChartType.CANDLES,
    onSelectChartType: (ChartType) -> Unit = {},
    onCaptureSnapshot: () -> Unit = {},
    hasUnsavedChanges: Boolean = false,
    onSaveSession: () -> Unit = {},
    isReplayPicking: Boolean = false,
    onToggleReplay: () -> Unit = {},
    activeAlertCount: Int = 0,
    onOpenAlerts: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var chartMenuOpen by remember { mutableStateOf(false) }
    val lastCandle = candles.lastOrNull()
    val prevClose = if (candles.size >= 2) candles[candles.size - 2].close else lastCandle?.open
    val lastPrice = lastCandle?.close
    val pctDelta = if (lastPrice != null && prevClose != null && prevClose != 0.0) {
        ((lastPrice - prevClose) / prevClose) * 100.0
    } else null

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Row 1: Ticker selector + Live Price, % delta & stream health
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("ticker_selector_button")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .clickable { onOpenWatchlist() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = symbolMeta.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = strings.marketsTitle,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = symbolMeta.providerShortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Live Price + % change + connection badge
                    Column(horizontalAlignment = Alignment.End) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (pctDelta != null) {
                                val sign = if (pctDelta >= 0.0) "+" else ""
                                Text(
                                    text = "$sign${"%.2f".format(Locale.US, pctDelta)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (pctDelta >= 0.0) palette.bull else palette.bear
                                )
                            }
                            Text(
                                text = lastPrice?.let { PineTechnicalLib.formatPrice(it, symbolMeta.minTick) } ?: "—",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                color = if ((pctDelta ?: 0.0) >= 0.0) palette.bull else palette.bear,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLoadingOlderHistory) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .testTag("history_backfill_spinner"),
                                    strokeWidth = 1.5.dp,
                                    color = palette.accent
                                )
                            }
                            Text(
                                text = "${candles.size} ${strings.barsLoadedSuffix}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = palette.textMuted
                            )
                            val (dotColor, badgeText) = when {
                                isReplayActive -> palette.accent to strings.replayBadge
                                streamHealth == StreamHealth.LIVE_WS -> palette.bull to strings.liveWs
                                streamHealth == StreamHealth.POLLING_FALLBACK -> InfoBlue to strings.restFallback
                                streamHealth == StreamHealth.LOADING -> TimeoutYellow to strings.loadingHistory
                                streamHealth == StreamHealth.CACHED_OFFLINE -> WarnOrange to strings.cachedOffline
                                else -> palette.bear to "ERR"
                            }
                            val canReconnect = !isReplayActive &&
                                (streamHealth == StreamHealth.ERROR || streamHealth == StreamHealth.CACHED_OFFLINE)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = if (canReconnect) {
                                    Modifier
                                        .testTag("retry_stream_button")
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(dotColor.copy(alpha = 0.14f))
                                        .border(1.dp, dotColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .clickable { onRetryStream() }
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                } else {
                                    Modifier
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = dotColor,
                                    maxLines = 1
                                )
                                if (canReconnect) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = strings.reconnectStream,
                                        tint = dotColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 2: Scrollable Timeframes + Chart Type on left, Action Icons (Replay, Save, Snapshot, Alerts) on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Timeframe.entries.forEach { tf ->
                            val selected = tf == timeframe
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("tf_chip_${tf.code}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) palette.accentDim else palette.card)
                                    .border(
                                        1.dp,
                                        if (selected) palette.accent else palette.border,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onSelectTimeframe(tf) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = tf.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.accent else palette.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }

                        Box {
                            val isLineFamily = chartType == ChartType.LINE || chartType == ChartType.AREA || chartType == ChartType.BASELINE || chartType == ChartType.KAGI
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .testTag("chart_type_button")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable { chartMenuOpen = true }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLineFamily) Icons.AutoMirrored.Filled.ShowChart else Icons.Default.CandlestickChart,
                                    contentDescription = strings.chartTypeTitle,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = chartTypeShortLabel(chartType, strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = chartMenuOpen,
                                onDismissRequest = { chartMenuOpen = false },
                                modifier = Modifier.background(palette.surface)
                            ) {
                                ChartType.entries.forEach { ct ->
                                    val selectedCt = ct == chartType
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = chartTypeLabel(ct, strings),
                                                color = if (selectedCt) palette.accent else palette.textPrimary,
                                                fontWeight = if (selectedCt) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (selectedCt) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            onSelectChartType(ct)
                                            chartMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val replayHighlighted = isReplayActive || isReplayPicking
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("top_replay_button")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (replayHighlighted) palette.accentDim else palette.card)
                                .border(
                                    1.dp,
                                    if (replayHighlighted) palette.accent else palette.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onToggleReplay() }
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastRewind,
                                contentDescription = strings.replayTopBtnDesc,
                                tint = if (replayHighlighted) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (hasUnsavedChanges) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("save_session_button")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentDim)
                                    .border(1.dp, palette.accent, RoundedCornerShape(8.dp))
                                    .clickable { onSaveSession() }
                                    .padding(horizontal = 7.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = strings.saveSessionBtnDesc,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("capture_snapshot_button")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { onCaptureSnapshot() }
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = strings.snapshotBtnDesc,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("top_alerts_button")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (activeAlertCount > 0) WarnOrange.copy(alpha = 0.14f) else palette.card)
                                .border(
                                    1.dp,
                                    if (activeAlertCount > 0) WarnOrange.copy(alpha = 0.7f) else palette.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onOpenAlerts() }
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = strings.navAlerts,
                                    tint = if (activeAlertCount > 0) WarnOrange else palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (activeAlertCount > 0) {
                                    Text(
                                        text = "$activeAlertCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = WarnOrange
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.65f))
        }
    }
}

private fun chartTypeLabel(type: ChartType, strings: AppStrings): String = when (type) {
    ChartType.CANDLES -> strings.chartCandles
    ChartType.HOLLOW_CANDLES -> strings.chartHollowCandles
    ChartType.HEIKIN_ASHI -> strings.chartHeikinAshi
    ChartType.OHLC_BARS -> strings.chartOhlcBars
    ChartType.LINE -> strings.chartLine
    ChartType.AREA -> strings.chartArea
    ChartType.BASELINE -> strings.chartBaseline
    ChartType.RENKO -> strings.chartRenko
    ChartType.KAGI -> strings.chartKagi
}

private fun chartTypeShortLabel(type: ChartType, strings: AppStrings): String = when (type) {
    ChartType.CANDLES -> strings.chartCandles
    ChartType.HOLLOW_CANDLES -> "Hollow"
    ChartType.HEIKIN_ASHI -> "HA"
    ChartType.OHLC_BARS -> "OHLC"
    ChartType.LINE -> strings.chartLine
    ChartType.AREA -> strings.chartArea
    ChartType.BASELINE -> "Base"
    ChartType.RENKO -> strings.chartRenko
    ChartType.KAGI -> strings.chartKagi
}
