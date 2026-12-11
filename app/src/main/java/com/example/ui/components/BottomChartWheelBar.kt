package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WatchlistEntity
import com.example.i18n.LocalStrings
import com.example.model.Timeframe
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Compact TradingView-style bottom chart control strip sitting directly above the slim
 * navigation bar:
 *  - Left: Two textured vertical swipeable 3D wheel pickers with dial ticks & haptic detents.
 *  - Right: Icon-pack-aware quick chart controls (Draw, Indicators, More, Undo/Redo, Save, Zen, Share/Snapshot).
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
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    var tfMenuOpen by remember { mutableStateOf(false) }

    val orderedWatchlist = remember(watchlist) {
        watchlist.sortedWith(
            compareByDescending<WatchlistEntity> { it.isFavorite }
                .thenBy { it.sortOrder }
                .thenBy { it.symbol }
        )
    }

    val activeSymbolIdx = remember(orderedWatchlist, activeProviderId, activeSymbol) {
        orderedWatchlist.indexOfFirst {
            it.exchange == activeProviderId && it.symbol.equals(activeSymbol, ignoreCase = true)
        }
    }

    val timeframeItems = remember { Timeframe.entries.toList() }
    val activeTfIdx = remember(activeTimeframe) {
        timeframeItems.indexOf(activeTimeframe).coerceAtLeast(0)
    }

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 1. Watchlist-only Vertical Swipe 3D Wheel Picker
                val symbolLabels = remember(orderedWatchlist, activeDisplayName) {
                    if (orderedWatchlist.isEmpty()) {
                        listOf(activeDisplayName.ifBlank { strings.wheelNoWatchlist })
                    } else {
                        orderedWatchlist.map { it.displayName.ifBlank { it.symbol } }
                    }
                }
                VerticalWheelSelector(
                    items = symbolLabels,
                    selectedIndex = if (activeSymbolIdx >= 0) activeSymbolIdx else 0,
                    wheelWidth = 108.dp,
                    surfaceColor = palette.surface,
                    alignStart = true,
                    testTag = "symbol_wheel_picker",
                    onSelectIndex = { idx ->
                        val chosen = orderedWatchlist.getOrNull(idx)
                        if (chosen != null) {
                            onSelectMarket(chosen.exchange, chosen.symbol)
                        }
                    },
                    onTapCenter = onOpenWatchlist
                )

                // 2. Timeframe Vertical Swipe 3D Wheel Picker + Dropdown on Tap
                Box(modifier = Modifier.testTag("timeframe_wheel_picker")) {
                    VerticalWheelSelector(
                        items = timeframeItems.map { it.label },
                        selectedIndex = activeTfIdx,
                        wheelWidth = 50.dp,
                        surfaceColor = palette.surface,
                        alignStart = false,
                        testTag = "timeframe_picker_button",
                        onSelectIndex = { idx ->
                            timeframeItems.getOrNull(idx)?.let(onSelectTimeframe)
                        },
                        onTapCenter = { tfMenuOpen = true }
                    )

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

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(palette.border.copy(alpha = 0.65f))
                )

                // 3. Icon-pack-aware Quick Chart Action Icons
                val iconCorner = iconPack.style.cornerRadius
                val activeChipBg = iconPack.style.softTint?.copy(alpha = 0.22f) ?: palette.accentDim
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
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

                    // Indicators (fx) with active count dot
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("top_indicators_button")
                            .size(width = 36.dp, height = 34.dp)
                            .clip(RoundedCornerShape(iconCorner))
                            .background(
                                if (isIndicatorsDrawerOpen) activeChipBg
                                else Color.Transparent
                            )
                            .clickable { onToggleIndicators() }
                    ) {
                        Icon(
                            imageVector = iconPack.indicators,
                            contentDescription = strings.indicatorsBtnDesc,
                            tint = if (isIndicatorsDrawerOpen || activeIndicatorCount > 0) palette.accent else palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (activeIndicatorCount > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 2.dp)
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            ) {
                                Text(
                                    text = if (activeIndicatorCount > 9) "9+" else "$activeIndicatorCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = palette.onAccent
                                )
                            }
                        }
                    }

                    ExpressiveChartBarIcon(
                        icon = iconPack.moreTools,
                        contentDescription = strings.menuMoreToolsDesc,
                        active = false,
                        cornerRadius = iconCorner,
                        activeBgColor = activeChipBg,
                        onClick = onOpenMenu,
                        testTag = "bottom_more_menu_button"
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(palette.border.copy(alpha = 0.5f))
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

                    ExpressiveChartBarIcon(
                        icon = if (isZenMode) iconPack.fullscreenExit else iconPack.fullscreenEnter,
                        contentDescription = if (isZenMode) strings.zenModeExitDesc else strings.zenModeEnterDesc,
                        active = isZenMode,
                        cornerRadius = iconCorner,
                        activeBgColor = activeChipBg,
                        onClick = onToggleZenMode,
                        testTag = "zen_mode_button"
                    )

                    ExpressiveChartBarIcon(
                        icon = iconPack.snapshot,
                        contentDescription = strings.snapshotBtnDesc,
                        active = false,
                        cornerRadius = iconCorner,
                        activeBgColor = activeChipBg,
                        onClick = onCaptureSnapshot,
                        testTag = "capture_snapshot_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveChartBarIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    cornerRadius: Dp = 11.dp,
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

/**
 * Textured 3D vertical swipeable drum/wheel selector with:
 *  - Cylindrical 3D perspective shading + rotationX/scale falloff
 *  - Subtle center guide hairlines
 *  - Mechanical dial graduation tick marks that scroll with drag offset
 *  - HapticFeedback detents while rotating and snapping
 */
@Composable
private fun VerticalWheelSelector(
    items: List<String>,
    selectedIndex: Int,
    wheelWidth: Dp,
    surfaceColor: Color,
    alignStart: Boolean,
    testTag: String,
    onSelectIndex: (Int) -> Unit,
    onTapCenter: () -> Unit,
    tapButtonTag: String? = null
) {
    val palette = LocalDegenColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val itemHeightDp = 16.dp
    val stepPx = with(density) { 12.dp.toPx() }.coerceAtLeast(12f)

    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val latestItems by rememberUpdatedState(items)
    val latestSelected by rememberUpdatedState(safeSelected)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)

    var previewIndex by remember(safeSelected, items.size) { mutableIntStateOf(safeSelected) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val snapAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val displayCenter = if (isDragging) previewIndex else safeSelected
    val count = items.size

    fun wrapIdx(raw: Int): Int {
        if (count <= 0) return 0
        return ((raw % count) + count) % count
    }

    val prevPrevText = if (count > 2) items[wrapIdx(displayCenter - 2)] else ""
    val prevText = if (count > 1) items[wrapIdx(displayCenter - 1)] else ""
    val centerText = if (count > 0) items[wrapIdx(displayCenter)] else ""
    val nextText = if (count > 1) items[wrapIdx(displayCenter + 1)] else ""
    val nextNextText = if (count > 2) items[wrapIdx(displayCenter + 2)] else ""

    Box(
        modifier = Modifier
            .testTag(testTag)
            .then(if (tapButtonTag != null) Modifier.testTag(tapButtonTag) else Modifier)
            .width(wheelWidth)
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.bgVoid.copy(alpha = 0.52f),
                        palette.card.copy(alpha = 0.38f),
                        palette.bgVoid.copy(alpha = 0.52f)
                    )
                )
            )
            .border(0.8.dp, palette.border.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
            .clipToBounds()
            .pointerInput(count, stepPx) {
                if (count <= 1) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = {
                        isDragging = true
                        previewIndex = latestSelected
                        dragAccumulator = 0f
                        scope.launch { snapAnim.snapTo(0f) }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        while (dragAccumulator <= -stepPx) {
                            dragAccumulator += stepPx
                            previewIndex = ((previewIndex + 1) % count + count) % count
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        while (dragAccumulator >= stepPx) {
                            dragAccumulator -= stepPx
                            previewIndex = ((previewIndex - 1) % count + count) % count
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        var finalIdx = previewIndex
                        val leftover = dragAccumulator
                        if (finalIdx == latestSelected && count > 1) {
                            if (leftover <= -stepPx * 0.35f) {
                                finalIdx = ((previewIndex + 1) % count + count) % count
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (leftover >= stepPx * 0.35f) {
                                finalIdx = ((previewIndex - 1) % count + count) % count
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else if (finalIdx != latestSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        dragAccumulator = 0f
                        isDragging = false
                        if (finalIdx != latestSelected && finalIdx in latestItems.indices) {
                            latestOnSelect(finalIdx)
                        }
                        scope.launch {
                            snapAnim.snapTo(leftover.coerceIn(-stepPx * 0.6f, stepPx * 0.6f))
                            snapAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    },
                    onDragCancel = {
                        dragAccumulator = 0f
                        isDragging = false
                        scope.launch { snapAnim.snapTo(0f) }
                    }
                )
            }
            .clickable { onTapCenter() }
    ) {
        val currentOffsetPx = if (isDragging) dragAccumulator else snapAnim.value
        val textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
        val horizPadStart = if (alignStart) 7.dp else 4.dp
        val horizPadEnd = if (alignStart) 8.dp else 8.dp

        // Center lens highlight band + subtle center guide hairlines
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(18.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.cardElevated.copy(alpha = 0.65f),
                            palette.card.copy(alpha = 0.42f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(palette.accent.copy(alpha = 0.38f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(palette.border.copy(alpha = 0.72f))
            )
        }

        // Textured dial graduation tick marks along right edge (and left micro notches)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickSpacing = 4.5.dp.toPx()
            val offsetMod = currentOffsetPx % tickSpacing
            val centerY = size.height / 2f
            var y = offsetMod
            var tickIdx = 0
            while (y <= size.height) {
                val distNorm = kotlin.math.abs(y - centerY) / (size.height * 0.5f).coerceAtLeast(1f)
                val alphaFactor = (1f - distNorm * 0.78f).coerceIn(0.15f, 1f)
                val isCenterBand = kotlin.math.abs(y - centerY) < 4.dp.toPx()
                val isMajor = tickIdx % 2 == 0 || isCenterBand
                val len = if (isCenterBand) 5.5.dp.toPx() else if (isMajor) 4.dp.toPx() else 2.2.dp.toPx()
                val tickCol = if (isCenterBand) {
                    palette.accent.copy(alpha = 0.85f)
                } else {
                    palette.textMuted.copy(alpha = 0.48f * alphaFactor)
                }
                drawLine(
                    color = tickCol,
                    start = Offset(size.width - len - 1.5.dp.toPx(), y),
                    end = Offset(size.width - 1.5.dp.toPx(), y),
                    strokeWidth = if (isCenterBand) 1.4.dp.toPx() else 0.9.dp.toPx()
                )
                y += tickSpacing
                tickIdx++
            }
        }

        Column(
            horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, currentOffsetPx.roundToInt()) }
                .padding(start = horizPadStart, end = horizPadEnd)
        ) {
            if (count > 2 && currentOffsetPx > 2f) {
                Text(
                    text = prevPrevText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    modifier = Modifier
                        .height(itemHeightDp)
                        .graphicsLayer {
                            scaleX = 0.82f
                            scaleY = 0.78f
                            rotationX = 42f
                            alpha = 0.22f
                        }
                )
            }
            Text(
                text = prevText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
                    .graphicsLayer {
                        scaleX = 0.92f
                        scaleY = 0.88f
                        rotationX = 24f
                        alpha = 0.44f
                    }
            )
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
            )
            Text(
                text = nextText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
                    .graphicsLayer {
                        scaleX = 0.92f
                        scaleY = 0.88f
                        rotationX = -24f
                        alpha = 0.44f
                    }
            )
            if (count > 2 && currentOffsetPx < -2f) {
                Text(
                    text = nextNextText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    modifier = Modifier
                        .height(itemHeightDp)
                        .graphicsLayer {
                            scaleX = 0.82f
                            scaleY = 0.78f
                            rotationX = -42f
                            alpha = 0.22f
                        }
                )
            }
        }

        // Top & bottom 3D cylindrical perspective shading gradients
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(15.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            surfaceColor.copy(alpha = 0.98f),
                            surfaceColor.copy(alpha = 0.62f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(15.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            surfaceColor.copy(alpha = 0.62f),
                            surfaceColor.copy(alpha = 0.98f)
                        )
                    )
                )
        )
    }
}
