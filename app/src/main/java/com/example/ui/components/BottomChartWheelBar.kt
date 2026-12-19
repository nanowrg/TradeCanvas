package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.example.data.local.WatchlistEntity
import com.example.i18n.LocalStrings
import com.example.model.ChartType
import com.example.model.Timeframe
import com.example.model.allKnownTimeframeSpecs
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import kotlin.math.abs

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
    isLaserActive: Boolean = false,
    onToggleLaser: () -> Unit = {},
    multiChartEnabled: Boolean = false,
    onToggleMultiChart: () -> Unit = {},
    isReplayActive: Boolean = false,
    isReplayPicking: Boolean = false,
    onToggleReplay: () -> Unit = {},
    onOpenGoToDate: () -> Unit = {},
    showFloatingRail: Boolean = false,
    onToggleFloatingRail: () -> Unit = {},
    activeTimeframeCode: String = activeTimeframe.code,
    activeTimeframeLabel: String = activeTimeframe.label,
    customTimeframes: List<String> = emptyList(),
    onSelectTimeframeCode: (String) -> Unit = { Timeframe.findByCodeOrNull(it)?.let(onSelectTimeframe) },
    onToggleFavoriteTimeframeCode: (String) -> Unit = { Timeframe.findByCodeOrNull(it)?.let(onToggleFavoriteTimeframe) },
    onAddCustomTimeframe: (String) -> Boolean = { false },
    onRemoveCustomTimeframe: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var tfMenuOpen by remember { mutableStateOf(false) }
    var customTfDialogOpen by remember { mutableStateOf(false) }
    var customTfInput by remember { mutableStateOf("") }
    var customTfError by remember { mutableStateOf(false) }
    var chartTypeMenuOpen by remember { mutableStateOf(false) }
    var moreToolsMenuOpen by remember { mutableStateOf(false) }

    val timeframeSpecs = remember(customTimeframes) {
        allKnownTimeframeSpecs(customTimeframes)
    }
    val activeSpecIdx = remember(timeframeSpecs, activeTimeframeCode) {
        timeframeSpecs.indexOfFirst { it.code.equals(activeTimeframeCode, ignoreCase = true) }
            .takeIf { it >= 0 }
            ?: timeframeSpecs.indexOfFirst { it.code == activeTimeframe.code }.coerceAtLeast(0)
    }
    val latestTfIdx by rememberUpdatedState(activeSpecIdx)
    val latestSpecs by rememberUpdatedState(timeframeSpecs)
    val latestOnSelectTfCode by rememberUpdatedState(onSelectTimeframeCode)
    val swipeStepPx = with(density) { 16.dp.toPx() }.coerceAtLeast(14f)
    var isDraggingWheel by remember { mutableStateOf(false) }
    var wheelPreviewIdx by remember { mutableIntStateOf(activeSpecIdx) }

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
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(iconCorner))
                                    .background(if (isDraggingWheel) palette.accentDim else palette.card)
                                    .border(
                                        1.dp,
                                        if (isDraggingWheel) palette.accent else palette.border.copy(alpha = 0.85f),
                                        RoundedCornerShape(iconCorner)
                                    )
                                    .pointerInput(timeframeSpecs.size, swipeStepPx) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var curIdx = latestTfIdx
                                            var accumY = 0f
                                            var accumX = 0f
                                            var totalDy = 0f
                                            var dragging = false
                                            var stepsFired = 0
                                            val slop = viewConfiguration.touchSlop * 0.45f
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break
                                                if (!change.pressed) {
                                                    if (dragging && stepsFired == 0 && abs(totalDy) >= swipeStepPx * 0.35f) {
                                                        val specs = latestSpecs
                                                        if (specs.isNotEmpty()) {
                                                            val count = specs.size
                                                            val dir = if (totalDy < 0f) 1 else -1
                                                            val nextIdx = ((curIdx + dir) % count + count) % count
                                                            curIdx = nextIdx
                                                            wheelPreviewIdx = nextIdx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            latestOnSelectTfCode(specs[nextIdx].code)
                                                        }
                                                    }
                                                    isDraggingWheel = false
                                                    break
                                                }
                                                val delta = change.position - change.previousPosition
                                                accumY += delta.y
                                                accumX += delta.x
                                                totalDy += delta.y
                                                if (!dragging && abs(totalDy) > slop && abs(totalDy) >= abs(accumX)) {
                                                    dragging = true
                                                    isDraggingWheel = true
                                                    wheelPreviewIdx = curIdx
                                                }
                                                if (dragging) {
                                                    change.consume()
                                                    val steps = (accumY / swipeStepPx).toInt()
                                                    if (steps != 0) {
                                                        accumY -= steps * swipeStepPx
                                                        val specs = latestSpecs
                                                        if (specs.isNotEmpty()) {
                                                            val count = specs.size
                                                            val nextIdx = ((curIdx - steps) % count + count) % count
                                                            if (nextIdx != curIdx) {
                                                                curIdx = nextIdx
                                                                stepsFired++
                                                                wheelPreviewIdx = nextIdx
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                latestOnSelectTfCode(specs[nextIdx].code)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .clickable { tfMenuOpen = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = activeTimeframeLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isDraggingWheel) palette.accent else palette.textPrimary,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = iconPack.chevronDown,
                                    contentDescription = strings.allTimeframesDesc,
                                    tint = if (isDraggingWheel) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            if (isDraggingWheel && timeframeSpecs.isNotEmpty()) {
                                val safeIdx = wheelPreviewIdx.coerceIn(timeframeSpecs.indices)
                                val prevSpec = timeframeSpecs[(safeIdx - 1 + timeframeSpecs.size) % timeframeSpecs.size]
                                val curSpec = timeframeSpecs[safeIdx]
                                val nextSpec = timeframeSpecs[(safeIdx + 1) % timeframeSpecs.size]
                                val offsetPx = with(density) { 54.dp.roundToPx() }
                                Popup(
                                    alignment = Alignment.TopCenter,
                                    offset = IntOffset(0, -offsetPx)
                                ) {
                                    Surface(
                                        color = palette.surface.copy(alpha = 0.96f),
                                        shape = RoundedCornerShape(12.dp),
                                        tonalElevation = 6.dp,
                                        modifier = Modifier
                                            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                            .testTag("timeframe_swipe_preview_popup")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = prevSpec.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                            Text(
                                                text = curSpec.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.accent,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = nextSpec.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = tfMenuOpen,
                                onDismissRequest = { tfMenuOpen = false },
                                modifier = Modifier
                                    .background(palette.surface)
                                    .heightIn(max = 380.dp)
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = iconPack.add,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = strings.tfAddCustomBtn,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    onClick = {
                                        tfMenuOpen = false
                                        customTfInput = ""
                                        customTfError = false
                                        customTfDialogOpen = true
                                    },
                                    modifier = Modifier.testTag("tf_add_custom_button")
                                )
                                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                timeframeSpecs.forEach { spec ->
                                    val isSel = spec.code.equals(activeTimeframeCode, ignoreCase = true)
                                    val isPinned = spec.code in favoriteTimeframes
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = spec.label,
                                                    color = if (isSel) palette.accent else palette.textPrimary,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                )
                                                if (spec.isCustom) {
                                                    Text(
                                                        text = strings.tfCustomSectionLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = palette.info,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(palette.info.copy(alpha = 0.14f))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                                if (isSel) {
                                                    Icon(
                                                        imageVector = iconPack.check,
                                                        contentDescription = null,
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (spec.isCustom) {
                                                    IconButton(
                                                        onClick = { onRemoveCustomTimeframe(spec.code) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(32.dp)
                                                            .testTag("tf_delete_custom_${spec.code}")
                                                    ) {
                                                        Icon(
                                                            imageVector = iconPack.delete,
                                                            contentDescription = strings.deleteSymbol,
                                                            tint = palette.textMuted,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onToggleFavoriteTimeframeCode(spec.code) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(32.dp)
                                                        .testTag("tf_star_${spec.code}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPinned) iconPack.starFilled else iconPack.starOutline,
                                                        contentDescription = strings.pinTimeframeDesc,
                                                        tint = if (isPinned) palette.accent else palette.textMuted,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            onSelectTimeframeCode(spec.code)
                                            tfMenuOpen = false
                                        },
                                        modifier = Modifier.testTag("tf_dropdown_item_${spec.code}")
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
                                icon = iconPack.moreTools,
                                contentDescription = strings.chartMoreToolsDesc,
                                active = moreToolsMenuOpen || isRulerActive || isLaserActive || multiChartEnabled || isZenMode || isReplayActive || isReplayPicking,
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
                                    icon = iconPack.laser,
                                    label = strings.menuLaserPointerTile,
                                    active = isLaserActive,
                                    testTag = "chart_laser_toggle",
                                    onClick = {
                                        moreToolsMenuOpen = false
                                        onToggleLaser()
                                    }
                                )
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
                            }
                        }
                    }
                }
            }
        }
    }

    if (customTfDialogOpen) {
        AlertDialog(
            onDismissRequest = { customTfDialogOpen = false },
            containerColor = palette.surface,
            title = {
                Text(
                    text = strings.tfAddCustomTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customTfInput,
                        onValueChange = {
                            customTfInput = it
                            customTfError = false
                        },
                        singleLine = true,
                        isError = customTfError,
                        placeholder = {
                            Text(strings.tfCustomHint, color = palette.textMuted)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_tf_input")
                    )
                    if (customTfError) {
                        Text(
                            text = strings.tfCustomInvalidMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.bear
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onAddCustomTimeframe(customTfInput)) {
                            customTfDialogOpen = false
                        } else {
                            customTfError = true
                        }
                    },
                    modifier = Modifier.testTag("confirm_custom_tf_button")
                ) {
                    Text(strings.add, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { customTfDialogOpen = false }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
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
    val iconPack = LocalIconPack.current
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
                    imageVector = iconPack.check,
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
            .minimumInteractiveComponentSize()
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
