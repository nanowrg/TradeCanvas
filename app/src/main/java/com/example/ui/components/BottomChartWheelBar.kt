package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WatchlistEntity
import com.example.i18n.LocalStrings
import com.example.model.ChartType
import com.example.model.Timeframe
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack

/**
 * Clean TradingView-inspired chart action toolbar sitting directly above the slim 4-tab
 * bottom navigation bar:
 *  - Left cluster: [Timeframe ▾] pill (tap dropdown + vertical swipe detent cycling),
 *    Chart Type picker icon, and `fx Indicadores` pill.
 *  - Right cluster: Draw pencil toggle, Undo / Redo, conditional Save session, and `•••`
 *    secondary chart tools menu (Ruler, Multi-Chart, Zen, Snapshot, Replay, Go to Date, Rail).
 */
@Composable
fun BottomChartWheelBar(
    watchlist: List<WatchlistEntity>,
    activeProviderId: String,
    activeSymbol: String,
    activeDisplayName: String,
    activeTimeframe: Timeframe,
    favoriteTimeframes: Set<String>,
    onSelectMarket: (providerId: String, symbol: String) -> Unit,
    onOpenWatchlist: () -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleFavoriteTimeframe: (Timeframe) -> Unit,
    isDrawingModeActive: Boolean,
    onToggleDrawings: () -> Unit,
    activeIndicatorCount: Int,
    isIndicatorsDrawerOpen: Boolean,
    onToggleIndicators: () -> Unit,
    onOpenMenu: () -> Unit,
    canUndoDrawing: Boolean,
    canRedoDrawing: Boolean,
    onUndoDrawing: () -> Unit,
    onRedoDrawing: () -> Unit,
    hasUnsavedChanges: Boolean,
    onSaveSession: () -> Unit,
    isZenMode: Boolean,
    onToggleZenMode: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    chartType: ChartType = ChartType.CANDLES,
    onSelectChartType: (ChartType) -> Unit = {},
    onOpenBoxConfig: () -> Unit = {},
    isRulerActive: Boolean = false,
    onToggleRuler: () -> Unit = {},
    multiChartEnabled: Boolean = false,
    onToggleMultiChart: () -> Unit = {},
    isReplayActive: Boolean = false,
    isReplayPicking: Boolean = false,
    onToggleReplay: () -> Unit = {},
    onOpenGoToDate: () -> Unit = {},
    showFloatingRail: Boolean = false,
    onToggleFloatingRail: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var tfMenuOpen by remember { mutableStateOf(false) }
    var chartTypeMenuOpen by remember { mutableStateOf(false) }
    var moreToolsMenuOpen by remember { mutableStateOf(false) }

    val timeframeItems = remember { Timeframe.entries.toList() }
    val activeTfIdx = remember(activeTimeframe) {
        timeframeItems.indexOf(activeTimeframe).coerceAtLeast(0)
    }
    val latestTfIdx by rememberUpdatedState(activeTfIdx)
    val latestOnSelectTf by rememberUpdatedState(onSelectTimeframe)
    val swipeStepPx = with(density) { 16.dp.toPx() }.coerceAtLeast(14f)
    var tfDragAccumulator by remember { mutableFloatStateOf(0f) }

    val iconCorner = iconPack.style.cornerRadius
    val activeChipBg = iconPack.style.softTint?.copy(alpha = 0.22f) ?: palette.accentDim
    val isLineFamily = chartType == ChartType.LINE ||
        chartType == ChartType.LINE_MARKERS ||
        chartType == ChartType.STEP_LINE ||
        chartType == ChartType.AREA ||
        chartType == ChartType.HLC_AREA ||
        chartType == ChartType.BASELINE ||
        chartType == ChartType.KAGI

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useSplitLayout = maxWidth >= 380.dp && !hasUnsavedChanges
                val rowScrollModifier = if (useSplitLayout) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                }

                Row(
                    modifier = rowScrollModifier
                        .height(50.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (useSplitLayout) Arrangement.SpaceBetween else Arrangement.spacedBy(4.dp)
                ) {
                    // Left cluster: [15m ▾] + Chart Type + fx Indicadores
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.testTag("timeframe_wheel_picker")) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .testTag("timeframe_picker_button")
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                    .pointerInput(timeframeItems.size, swipeStepPx) {
                                        detectVerticalDragGestures(
                                            onDragStart = { tfDragAccumulator = 0f },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                tfDragAccumulator += dragAmount
                                            },
                                            onDragEnd = {
                                                val steps = (tfDragAccumulator / swipeStepPx).toInt()
                                                if (steps != 0 && timeframeItems.isNotEmpty()) {
                                                    val count = timeframeItems.size
                                                    val nextIdx = ((latestTfIdx - steps) % count + count) % count
                                                    if (nextIdx != latestTfIdx) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        latestOnSelectTf(timeframeItems[nextIdx])
                                                    }
                                                } else if (kotlin.math.abs(tfDragAccumulator) >= swipeStepPx * 0.4f) {
                                                    val dir = if (tfDragAccumulator < 0f) 1 else -1
                                                    val count = timeframeItems.size
                                                    val nextIdx = ((latestTfIdx + dir) % count + count) % count
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    latestOnSelectTf(timeframeItems[nextIdx])
                                                }
                                                tfDragAccumulator = 0f
                                            },
                                            onDragCancel = { tfDragAccumulator = 0f }
                                        )
                                    }
                                    .clickable { tfMenuOpen = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = activeTimeframe.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = strings.allTimeframesDesc,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = tfMenuOpen,
                                onDismissRequest = { tfMenuOpen = false },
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
                                            tfMenuOpen = false
                                        },
                                        modifier = Modifier.testTag("tf_dropdown_item_${tf.code}")
                                    )
                                }
                            }
                        }

                        // Chart Type Selector
                        Box {
                            ExpressiveChartBarIcon(
                                icon = if (isLineFamily) iconPack.lineChart else iconPack.candleChart,
                                contentDescription = strings.chartTypeTitle,
                                active = chartTypeMenuOpen,
                                cornerRadius = iconCorner,
                                activeBgColor = activeChipBg,
                                onClick = { chartTypeMenuOpen = true },
                                testTag = "chart_type_button"
                            )
                            ChartTypeDropdownMenu(
                                chartType = chartType,
                                expanded = chartTypeMenuOpen,
                                onDismiss = { chartTypeMenuOpen = false },
                                onSelectChartType = onSelectChartType,
                                onOpenBoxConfig = onOpenBoxConfig,
                                strings = strings
                            )
                        }

                        // fx Indicadores Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .testTag("top_indicators_button")
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(iconCorner))
                                .background(
                                    if (isIndicatorsDrawerOpen) activeChipBg else Color.Transparent
                                )
                                .clickable { onToggleIndicators() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "fx",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (isIndicatorsDrawerOpen || activeIndicatorCount > 0) palette.accent else palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = strings.indActionBtnLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isIndicatorsDrawerOpen) palette.accent else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeIndicatorCount > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                ) {
                                    Text(
                                        text = if (activeIndicatorCount > 9) "9+" else "$activeIndicatorCount",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = palette.onAccent
                                    )
                                }
                            }
                        }
                    }

                    // Right cluster: Pencil + Undo/Redo + conditional Save + More Tools (•••)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ExpressiveChartBarIcon(
                            icon = iconPack.drawTool,
                            contentDescription = strings.drawToolsTitle,
                            active = isDrawingModeActive,
                            cornerRadius = iconCorner,
                            activeBgColor = activeChipBg,
                            onClick = onToggleDrawings,
                            testTag = "bottom_draw_button"
                        )

                        ExpressiveChartBarIcon(
                            icon = iconPack.undo,
                            contentDescription = strings.drawUndo,
                            active = false,
                            enabled = canUndoDrawing,
                            cornerRadius = iconCorner,
                            activeBgColor = activeChipBg,
                            onClick = onUndoDrawing,
                            testTag = "bottom_undo_drawing_button"
                        )

                        ExpressiveChartBarIcon(
                            icon = iconPack.redo,
                            contentDescription = strings.drawRedo,
                            active = false,
                            enabled = canRedoDrawing,
                            cornerRadius = iconCorner,
                            activeBgColor = activeChipBg,
                            onClick = onRedoDrawing,
                            testTag = "bottom_redo_drawing_button"
                        )

                        if (hasUnsavedChanges) {
                            ExpressiveChartBarIcon(
                                icon = iconPack.save,
                                contentDescription = strings.saveSessionBtnDesc,
                                active = true,
                                cornerRadius = iconCorner,
                                activeBgColor = activeChipBg,
                                onClick = onSaveSession,
                                testTag = "save_session_button"
                            )
                        }

                        Box {
                            ExpressiveChartBarIcon(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = strings.chartMoreToolsDesc,
                                active = moreToolsMenuOpen || isRulerActive || multiChartEnabled || isZenMode || isReplayActive || isReplayPicking,
                                cornerRadius = iconCorner,
                                activeBgColor = activeChipBg,
                                onClick = { moreToolsMenuOpen = true },
                                testTag = "chart_more_tools_button"
                            )

                            DropdownMenu(
                                expanded = moreToolsMenuOpen,
                                onDismissRequest = { moreToolsMenuOpen = false },
                                modifier = Modifier.background(palette.surface)
                            ) {
                                ChartMoreMenuItem(
                                    icon = iconPack.ruler,
                                    label = strings.menuRulerTile,
                                    active = isRulerActive,
                                    testTag = "chart_ruler_toggle",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleRuler()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = iconPack.multiChart,
                                    label = strings.multiChartToggleLabel,
                                    active = multiChartEnabled,
                                    testTag = "multi_chart_toggle_button",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleMultiChart()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = if (isZenMode) iconPack.fullscreenExit else iconPack.fullscreenEnter,
                                    label = if (isZenMode) strings.zenModeExitDesc else strings.zenModeEnterDesc,
                                    active = isZenMode,
                                    testTag = "zen_mode_button",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleZenMode()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = iconPack.snapshot,
                                    label = strings.menuSnapshotTile,
                                    active = false,
                                    testTag = "capture_snapshot_button",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onCaptureSnapshot()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = iconPack.replay,
                                    label = strings.navReplay,
                                    active = isReplayActive || isReplayPicking,
                                    testTag = "top_replay_button",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleReplay()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = iconPack.goToDate,
                                    label = strings.menuGoToDateTile,
                                    active = false,
                                    testTag = "go_to_date_button",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onOpenGoToDate()
                                    }
                                )
                                ChartMoreMenuItem(
                                    icon = iconPack.drawTool,
                                    label = strings.drawFloatingRailToggle,
                                    active = showFloatingRail,
                                    testTag = "toggle_floating_rail_menu_item",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleFloatingRail()
                                    }
                                )
                                if (hasUnsavedChanges) {
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                    ChartMoreMenuItem(
                                        icon = iconPack.save,
                                        label = strings.saveSessionBtnDesc,
                                        active = true,
                                        testTag = "menu_save_session_item",
                                        onClick = {
                                            moreToolsMenuOpen = false
                                            onSaveSession()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartMoreMenuItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDegenColors.current
    DropdownMenuItem(
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) palette.accent else palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        },
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (active) palette.accent else palette.textPrimary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        },
        trailingIcon = if (active) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else null,
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun ExpressiveChartBarIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    cornerRadius: Dp = 10.dp,
    activeBgColor: Color = LocalDegenColors.current.accentDim,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalDegenColors.current
    val tint = when {
        !enabled -> palette.textMuted.copy(alpha = 0.35f)
        active -> palette.accent
        else -> palette.textPrimary.copy(alpha = 0.88f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .testTag(testTag)
            .size(width = 34.dp, height = 34.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (active) activeBgColor else Color.Transparent)
            .clickable(enabled = enabled) { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}
