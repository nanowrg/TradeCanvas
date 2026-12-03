package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DEFAULT_FAVORITE_TIMEFRAMES
import com.example.data.network.MarketTickerQuote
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
    onOpenAlerts: () -> Unit = {},
    // Module 1 (UI Overhaul): Compact header, fx button, Zen mode, fav timeframes, symbol cycling
    activeIndicatorCount: Int = 0,
    isIndicatorsDrawerOpen: Boolean = false,
    onToggleIndicators: () -> Unit = {},
    favoriteTimeframes: Set<String> = DEFAULT_FAVORITE_TIMEFRAMES,
    onToggleFavoriteTimeframe: (Timeframe) -> Unit = {},
    canCycleSymbols: Boolean = false,
    onPrevSymbol: () -> Unit = {},
    onNextSymbol: () -> Unit = {},
    isZenMode: Boolean = false,
    onToggleZenMode: () -> Unit = {},
    compactSingleRow: Boolean = false,
    // Module 4 (UI Overhaul): 24h Ticker Quote + Quick Favorite + Market Details popover
    activeTickerQuote: MarketTickerQuote? = null,
    isActiveFavorite: Boolean = false,
    onToggleActiveFavorite: () -> Unit = {},
    minimalHeaderMode: Boolean = false
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var chartMenuOpen by remember { mutableStateOf(false) }
    var tfMenuOpen by remember { mutableStateOf(false) }

    val lastCandle = candles.lastOrNull()
    val prevClose = if (candles.size >= 2) candles[candles.size - 2].close else lastCandle?.open
    val lastPrice = activeTickerQuote?.lastPrice ?: lastCandle?.close
    val candleDeltaPct = if (lastCandle != null && prevClose != null && prevClose != 0.0) {
        ((lastCandle.close - prevClose) / prevClose) * 100.0
    } else null
    val pctDelta = activeTickerQuote?.change24hPct ?: candleDeltaPct

    val displayedTimeframes = remember(favoriteTimeframes, timeframe) {
        val pinned = Timeframe.entries.filter { it.code in favoriteTimeframes || it == timeframe }
        pinned.ifEmpty { listOf(timeframe) }
    }

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (minimalHeaderMode) {
                // Ultra-clean single-row TradingView-style header (~42dp): Ticker + Chart Type on left, Live Price & Status on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        TickerSelectorCluster(
                            symbolMeta = symbolMeta,
                            canCycleSymbols = false,
                            onOpenWatchlist = onOpenWatchlist,
                            onPrevSymbol = onPrevSymbol,
                            onNextSymbol = onNextSymbol,
                            compact = true,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        MinimalChartTypePicker(
                            chartType = chartType,
                            chartMenuOpen = chartMenuOpen,
                            onSetChartMenuOpen = { chartMenuOpen = it },
                            onSelectChartType = onSelectChartType,
                            strings = strings
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    LivePriceCluster(
                        symbolMeta = symbolMeta,
                        lastPrice = lastPrice,
                        pctDelta = pctDelta,
                        activeTickerQuote = activeTickerQuote,
                        isActiveFavorite = isActiveFavorite,
                        onToggleActiveFavorite = onToggleActiveFavorite,
                        onOpenWatchlist = onOpenWatchlist,
                        minTick = symbolMeta.minTick,
                        streamHealth = streamHealth,
                        isReplayActive = isReplayActive,
                        isLoadingOlderHistory = isLoadingOlderHistory,
                        onRetryStream = onRetryStream,
                        inline = true
                    )
                }
            } else if (compactSingleRow) {
                // Landscape ultra-compact single-row terminal header (~46dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TickerSelectorCluster(
                        symbolMeta = symbolMeta,
                        canCycleSymbols = canCycleSymbols,
                        onOpenWatchlist = onOpenWatchlist,
                        onPrevSymbol = onPrevSymbol,
                        onNextSymbol = onNextSymbol,
                        compact = true
                    )

                    LivePriceCluster(
                        symbolMeta = symbolMeta,
                        lastPrice = lastPrice,
                        pctDelta = pctDelta,
                        activeTickerQuote = activeTickerQuote,
                        isActiveFavorite = isActiveFavorite,
                        onToggleActiveFavorite = onToggleActiveFavorite,
                        onOpenWatchlist = onOpenWatchlist,
                        minTick = symbolMeta.minTick,
                        streamHealth = streamHealth,
                        isReplayActive = isReplayActive,
                        isLoadingOlderHistory = isLoadingOlderHistory,
                        onRetryStream = onRetryStream,
                        inline = true
                    )

                    TimeframeAndTypeStrip(
                        displayedTimeframes = displayedTimeframes,
                        activeTimeframe = timeframe,
                        tfMenuOpen = tfMenuOpen,
                        onSetTfMenuOpen = { tfMenuOpen = it },
                        favoriteTimeframes = favoriteTimeframes,
                        onSelectTimeframe = onSelectTimeframe,
                        onToggleFavoriteTimeframe = onToggleFavoriteTimeframe,
                        chartType = chartType,
                        chartMenuOpen = chartMenuOpen,
                        onSetChartMenuOpen = { chartMenuOpen = it },
                        onSelectChartType = onSelectChartType,
                        strings = strings,
                        modifier = Modifier.weight(1f)
                    )

                    TopActionIconsStrip(
                        activeIndicatorCount = activeIndicatorCount,
                        isIndicatorsDrawerOpen = isIndicatorsDrawerOpen,
                        onToggleIndicators = onToggleIndicators,
                        isReplayActive = isReplayActive,
                        isReplayPicking = isReplayPicking,
                        onToggleReplay = onToggleReplay,
                        hasUnsavedChanges = hasUnsavedChanges,
                        onSaveSession = onSaveSession,
                        onCaptureSnapshot = onCaptureSnapshot,
                        activeAlertCount = activeAlertCount,
                        onOpenAlerts = onOpenAlerts,
                        includeZenButton = true,
                        isZenMode = isZenMode,
                        onToggleZenMode = onToggleZenMode
                    )
                }
            } else {
                // Portrait 2-row clean & compact header (~78dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Row 1: [<] [Ticker ▾] [>]   +   Price / % / ●Status   +   [Zen]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TickerSelectorCluster(
                            symbolMeta = symbolMeta,
                            canCycleSymbols = canCycleSymbols,
                            onOpenWatchlist = onOpenWatchlist,
                            onPrevSymbol = onPrevSymbol,
                            onNextSymbol = onNextSymbol,
                            compact = false,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(Modifier.width(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LivePriceCluster(
                                symbolMeta = symbolMeta,
                                lastPrice = lastPrice,
                                pctDelta = pctDelta,
                                activeTickerQuote = activeTickerQuote,
                                isActiveFavorite = isActiveFavorite,
                                onToggleActiveFavorite = onToggleActiveFavorite,
                                onOpenWatchlist = onOpenWatchlist,
                                minTick = symbolMeta.minTick,
                                streamHealth = streamHealth,
                                isReplayActive = isReplayActive,
                                isLoadingOlderHistory = isLoadingOlderHistory,
                                onRetryStream = onRetryStream,
                                inline = false
                            )

                            ZenModeToggleButton(
                                isZenMode = isZenMode,
                                onToggleZenMode = onToggleZenMode
                            )
                        }
                    }

                    // Row 2: Favorite Timeframes + All TF Picker + Chart Type  |  fx + Replay + Save? + Snap + Alerts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TimeframeAndTypeStrip(
                            displayedTimeframes = displayedTimeframes,
                            activeTimeframe = timeframe,
                            tfMenuOpen = tfMenuOpen,
                            onSetTfMenuOpen = { tfMenuOpen = it },
                            favoriteTimeframes = favoriteTimeframes,
                            onSelectTimeframe = onSelectTimeframe,
                            onToggleFavoriteTimeframe = onToggleFavoriteTimeframe,
                            chartType = chartType,
                            chartMenuOpen = chartMenuOpen,
                            onSetChartMenuOpen = { chartMenuOpen = it },
                            onSelectChartType = onSelectChartType,
                            strings = strings,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(Modifier.width(6.dp))

                        TopActionIconsStrip(
                            activeIndicatorCount = activeIndicatorCount,
                            isIndicatorsDrawerOpen = isIndicatorsDrawerOpen,
                            onToggleIndicators = onToggleIndicators,
                            isReplayActive = isReplayActive,
                            isReplayPicking = isReplayPicking,
                            onToggleReplay = onToggleReplay,
                            hasUnsavedChanges = hasUnsavedChanges,
                            onSaveSession = onSaveSession,
                            onCaptureSnapshot = onCaptureSnapshot,
                            activeAlertCount = activeAlertCount,
                            onOpenAlerts = onOpenAlerts,
                            includeZenButton = false,
                            isZenMode = isZenMode,
                            onToggleZenMode = onToggleZenMode
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun TickerSelectorCluster(
    symbolMeta: SymbolMeta,
    canCycleSymbols: Boolean,
    onOpenWatchlist: () -> Unit,
    onPrevSymbol: () -> Unit,
    onNextSymbol: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        if (canCycleSymbols) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("prev_symbol_button")
                    .size(width = 24.dp, height = 32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                    .clickable { onPrevSymbol() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = strings.prevSymbolDesc,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("ticker_selector_button")
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.card)
                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                .pointerInput(canCycleSymbols) {
                    if (!canCycleSymbols) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccumulator > 48f) {
                                onPrevSymbol()
                            } else if (dragAccumulator < -48f) {
                                onNextSymbol()
                            }
                            dragAccumulator = 0f
                        },
                        onDragCancel = { dragAccumulator = 0f }
                    )
                }
                .clickable { onOpenWatchlist() }
                .padding(horizontal = if (compact) 8.dp else 8.dp, vertical = 4.dp)
        ) {
            if (compact) {
                Text(
                    text = symbolMeta.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = symbolMeta.providerShortName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.textSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.marketsTitle,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = symbolMeta.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.marketsTitle,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = symbolMeta.providerShortName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (canCycleSymbols) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("next_symbol_button")
                    .size(width = 24.dp, height = 32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                    .clickable { onNextSymbol() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = strings.nextSymbolDesc,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatCompactMarketVol(vol: Double?): String {
    if (vol == null || !vol.isFinite() || vol <= 0.0) return "—"
    return when {
        vol >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", vol / 1_000_000_000.0)
        vol >= 1_000_000.0 -> String.format(Locale.US, "$%.1fM", vol / 1_000_000.0)
        vol >= 1_000.0 -> String.format(Locale.US, "$%.1fK", vol / 1_000.0)
        else -> String.format(Locale.US, "$%.0f", vol)
    }
}

@Composable
private fun LivePriceCluster(
    symbolMeta: SymbolMeta,
    lastPrice: Double?,
    pctDelta: Double?,
    activeTickerQuote: MarketTickerQuote?,
    isActiveFavorite: Boolean,
    onToggleActiveFavorite: () -> Unit,
    onOpenWatchlist: () -> Unit,
    minTick: Double,
    streamHealth: StreamHealth,
    isReplayActive: Boolean,
    isLoadingOlderHistory: Boolean,
    onRetryStream: () -> Unit,
    inline: Boolean
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var detailsMenuOpen by remember { mutableStateOf(false) }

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

    Box {
        if (inline) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .testTag("top_price_details_trigger")
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { detailsMenuOpen = true }
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = lastPrice?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                        color = if ((pctDelta ?: 0.0) >= 0.0) palette.bull else palette.bear,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (pctDelta != null) {
                        val sign = if (pctDelta >= 0.0) "+" else ""
                        Text(
                            text = "$sign${"%.2f".format(Locale.US, pctDelta)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = if (pctDelta >= 0.0) palette.bull else palette.bear,
                            maxLines = 1
                        )
                    }
                }
                if (isLoadingOlderHistory) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(10.dp)
                            .testTag("history_backfill_spinner"),
                        strokeWidth = 1.5.dp,
                        color = palette.accent
                    )
                }
                StreamStatusChip(
                    dotColor = dotColor,
                    badgeText = badgeText,
                    canReconnect = canReconnect,
                    onRetryStream = onRetryStream
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .testTag("top_price_details_trigger")
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { detailsMenuOpen = true }
                        .padding(horizontal = 3.dp, vertical = 1.dp)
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
                        text = lastPrice?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = if ((pctDelta ?: 0.0) >= 0.0) palette.bull else palette.bear,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                    StreamStatusChip(
                        dotColor = dotColor,
                        badgeText = badgeText,
                        canReconnect = canReconnect,
                        onRetryStream = onRetryStream
                    )
                }
            }
        }

        DropdownMenu(
            expanded = detailsMenuOpen,
            onDismissRequest = { detailsMenuOpen = false },
            modifier = Modifier
                .background(palette.surface)
                .testTag("top_market_details_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = symbolMeta.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${symbolMeta.providerShortName} · ${symbolMeta.timezone}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    IconButton(
                        onClick = onToggleActiveFavorite,
                        modifier = Modifier.size(30.dp).testTag("top_favorite_active_button")
                    ) {
                        Icon(
                            imageVector = if (isActiveFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                            contentDescription = strings.favoritesOnly,
                            tint = if (isActiveFavorite) palette.accent else palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HorizontalDivider(color = palette.border)
                if (pctDelta != null) {
                    val sign = if (pctDelta >= 0.0) "+" else ""
                    val col = if (pctDelta >= 0.0) palette.bull else palette.bear
                    Text(
                        text = "${strings.change24hLabel}: $sign${"%.2f".format(Locale.US, pctDelta)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = col,
                        fontWeight = FontWeight.Bold
                    )
                }
                activeTickerQuote?.high24h?.let { h ->
                    Text(
                        text = "${strings.high24hLabel}: ${PineTechnicalLib.formatPrice(h, minTick)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                activeTickerQuote?.low24h?.let { l ->
                    Text(
                        text = "${strings.low24hLabel}: ${PineTechnicalLib.formatPrice(l, minTick)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                activeTickerQuote?.volume24hQuote?.let { v ->
                    Text(
                        text = "${strings.vol24hLabel}: ${formatCompactMarketVol(v)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
                Text(
                    text = "${strings.minTickLabel}: $minTick",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            HorizontalDivider(color = palette.border)
            DropdownMenuItem(
                text = {
                    Text(
                        text = strings.openMarketsAction,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                },
                onClick = {
                    detailsMenuOpen = false
                    onOpenWatchlist()
                },
                modifier = Modifier.testTag("market_details_open_watchlist_btn")
            )
        }
    }
}

@Composable
private fun StreamStatusChip(
    dotColor: androidx.compose.ui.graphics.Color,
    badgeText: String,
    canReconnect: Boolean,
    onRetryStream: () -> Unit
) {
    val strings = LocalStrings.current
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
                imageVector = Icons.Rounded.Refresh,
                contentDescription = strings.reconnectStream,
                tint = dotColor,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun MinimalChartTypePicker(
    chartType: ChartType,
    chartMenuOpen: Boolean,
    onSetChartMenuOpen: (Boolean) -> Unit,
    onSelectChartType: (ChartType) -> Unit,
    strings: AppStrings
) {
    val palette = LocalDegenColors.current
    val isLineFamily = chartType == ChartType.LINE ||
        chartType == ChartType.AREA ||
        chartType == ChartType.BASELINE ||
        chartType == ChartType.KAGI
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .testTag("chart_type_button")
                .size(30.dp)
                .clip(CircleShape)
                .background(palette.accentDim.copy(alpha = 0.65f))
                .border(1.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                .clickable { onSetChartMenuOpen(true) }
        ) {
            Icon(
                imageVector = if (isLineFamily) Icons.AutoMirrored.Rounded.ShowChart else Icons.Rounded.CandlestickChart,
                contentDescription = strings.chartTypeTitle,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )
        }
        DropdownMenu(
            expanded = chartMenuOpen,
            onDismissRequest = { onSetChartMenuOpen(false) },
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
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelectChartType(ct)
                        onSetChartMenuOpen(false)
                    }
                )
            }
        }
    }
}

@Composable
private fun TimeframeAndTypeStrip(
    displayedTimeframes: List<Timeframe>,
    activeTimeframe: Timeframe,
    tfMenuOpen: Boolean,
    onSetTfMenuOpen: (Boolean) -> Unit,
    favoriteTimeframes: Set<String>,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleFavoriteTimeframe: (Timeframe) -> Unit,
    chartType: ChartType,
    chartMenuOpen: Boolean,
    onSetChartMenuOpen: (Boolean) -> Unit,
    onSelectChartType: (ChartType) -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        displayedTimeframes.forEach { tf ->
            val selected = tf == activeTimeframe
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("tf_chip_${tf.code}")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) palette.accentDim else palette.card)
                    .border(
                        1.dp,
                        if (selected) palette.accent else palette.border,
                        RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectTimeframe(tf) }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tf.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) palette.accent else palette.textSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }

        // All timeframes + favorite pin selector dropdown
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("timeframe_picker_button")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .clickable { onSetTfMenuOpen(true) }
                    .padding(horizontal = 5.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.allTimeframesDesc,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            DropdownMenu(
                expanded = tfMenuOpen,
                onDismissRequest = { onSetTfMenuOpen(false) },
                modifier = Modifier.background(palette.surface)
            ) {
                Timeframe.entries.forEach { tf ->
                    val isSel = tf == activeTimeframe
                    val isPinned = tf.code in favoriteTimeframes
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = tf.label,
                                    color = if (isSel) palette.accent else palette.textPrimary,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSel) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { onToggleFavoriteTimeframe(tf) },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("tf_star_${tf.code}")
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                    contentDescription = strings.pinTimeframeDesc,
                                    tint = if (isPinned) palette.accent else palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        onClick = {
                            onSelectTimeframe(tf)
                            onSetTfMenuOpen(false)
                        }
                    )
                }
            }
        }

        // Chart Type Selector
        Box {
            val isLineFamily = chartType == ChartType.LINE ||
                chartType == ChartType.AREA ||
                chartType == ChartType.BASELINE ||
                chartType == ChartType.KAGI
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("chart_type_button")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .clickable { onSetChartMenuOpen(true) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (isLineFamily) Icons.AutoMirrored.Rounded.ShowChart else Icons.Rounded.CandlestickChart,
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
                onDismissRequest = { onSetChartMenuOpen(false) },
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
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectChartType(ct)
                            onSetChartMenuOpen(false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopActionIconsStrip(
    activeIndicatorCount: Int,
    isIndicatorsDrawerOpen: Boolean,
    onToggleIndicators: () -> Unit,
    isReplayActive: Boolean,
    isReplayPicking: Boolean,
    onToggleReplay: () -> Unit,
    hasUnsavedChanges: Boolean,
    onSaveSession: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    activeAlertCount: Int,
    onOpenAlerts: () -> Unit,
    includeZenButton: Boolean,
    isZenMode: Boolean,
    onToggleZenMode: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Direct Indicators (fx) button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .testTag("top_indicators_button")
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (isIndicatorsDrawerOpen) palette.accentDim else palette.card)
                .border(
                    1.dp,
                    if (isIndicatorsDrawerOpen) palette.accent else palette.border,
                    RoundedCornerShape(7.dp)
                )
                .clickable { onToggleIndicators() }
                .padding(horizontal = 7.dp, vertical = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "fx",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isIndicatorsDrawerOpen || activeIndicatorCount > 0) palette.accent else palette.textSecondary
                )
                if (activeIndicatorCount > 0) {
                    Text(
                        text = "$activeIndicatorCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = palette.accent
                    )
                }
            }
        }

        // Replay button
        val replayHighlighted = isReplayActive || isReplayPicking
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .testTag("top_replay_button")
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (replayHighlighted) palette.accentDim else palette.card)
                .border(
                    1.dp,
                    if (replayHighlighted) palette.accent else palette.border,
                    RoundedCornerShape(7.dp)
                )
                .clickable { onToggleReplay() }
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FastRewind,
                contentDescription = strings.replayTopBtnDesc,
                tint = if (replayHighlighted) palette.accent else palette.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        // Conditional Save Local Session button
        if (hasUnsavedChanges) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("save_session_button")
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accentDim)
                    .border(1.dp, palette.accent, RoundedCornerShape(7.dp))
                    .clickable { onSaveSession() }
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = strings.saveSessionBtnDesc,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Snapshot button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .testTag("capture_snapshot_button")
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.card)
                .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                .clickable { onCaptureSnapshot() }
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = strings.snapshotBtnDesc,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )
        }

        // Alerts button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .testTag("top_alerts_button")
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (activeAlertCount > 0) WarnOrange.copy(alpha = 0.14f) else palette.card)
                .border(
                    1.dp,
                    if (activeAlertCount > 0) WarnOrange.copy(alpha = 0.7f) else palette.border,
                    RoundedCornerShape(7.dp)
                )
                .clickable { onOpenAlerts() }
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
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

        if (includeZenButton) {
            ZenModeToggleButton(
                isZenMode = isZenMode,
                onToggleZenMode = onToggleZenMode
            )
        }
    }
}

@Composable
private fun ZenModeToggleButton(
    isZenMode: Boolean,
    onToggleZenMode: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .testTag("zen_mode_button")
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (isZenMode) palette.accentDim else palette.card)
            .border(1.dp, if (isZenMode) palette.accent else palette.border, RoundedCornerShape(7.dp))
            .clickable { onToggleZenMode() }
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = if (isZenMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            contentDescription = if (isZenMode) strings.zenModeExitDesc else strings.zenModeEnterDesc,
            tint = if (isZenMode) palette.accent else palette.textSecondary,
            modifier = Modifier.size(16.dp)
        )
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
