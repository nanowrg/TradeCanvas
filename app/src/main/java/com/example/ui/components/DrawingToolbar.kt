package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.ChartDrawingEntity
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.ui.chart.DrawingColors
import com.example.ui.chart.DrawingLineStyle
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingToolType
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.WarnOrange
import java.util.Locale

data class DrawingToolUiMeta(
    val tool: DrawingToolType,
    val label: String,
    val icon: ImageVector
)

fun drawingToolUiMeta(tool: DrawingToolType, strings: AppStrings): DrawingToolUiMeta = when (tool) {
    DrawingToolType.NONE -> DrawingToolUiMeta(tool, strings.toolCursor, Icons.Rounded.NearMe)
    // Lines & Rays
    DrawingToolType.HORIZONTAL_LINE -> DrawingToolUiMeta(tool, strings.toolHorizontal, Icons.Rounded.HorizontalRule)
    DrawingToolType.HORIZONTAL_RAY -> DrawingToolUiMeta(tool, strings.toolHorizRay, Icons.AutoMirrored.Rounded.TrendingFlat)
    DrawingToolType.VERTICAL_LINE -> DrawingToolUiMeta(tool, strings.toolVertical, Icons.Rounded.Height)
    DrawingToolType.CROSS_LINE -> DrawingToolUiMeta(tool, strings.toolCrossLine, Icons.Rounded.ControlCamera)
    DrawingToolType.TREND_LINE -> DrawingToolUiMeta(tool, strings.toolTrendLine, Icons.AutoMirrored.Rounded.ShowChart)
    DrawingToolType.RAY -> DrawingToolUiMeta(tool, strings.toolRay, Icons.AutoMirrored.Rounded.TrendingUp)
    DrawingToolType.EXTENDED_LINE -> DrawingToolUiMeta(tool, strings.toolExtended, Icons.Rounded.Timeline)
    DrawingToolType.INFO_LINE -> DrawingToolUiMeta(tool, strings.toolInfoLine, Icons.Rounded.Info)
    DrawingToolType.TREND_ANGLE -> DrawingToolUiMeta(tool, strings.toolTrendAngle, Icons.Rounded.Straighten)
    DrawingToolType.ARROW_LINE -> DrawingToolUiMeta(tool, strings.toolArrow, Icons.Rounded.NorthEast)
    // Channels, Pitchfork, Fib & Gann
    DrawingToolType.PARALLEL_CHANNEL -> DrawingToolUiMeta(tool, strings.toolChannel, Icons.Rounded.Dehaze)
    DrawingToolType.REGRESSION_CHANNEL -> DrawingToolUiMeta(tool, strings.toolRegressionChannel, Icons.Rounded.LinearScale)
    DrawingToolType.PITCHFORK -> DrawingToolUiMeta(tool, strings.toolPitchfork, Icons.Rounded.CallSplit)
    DrawingToolType.FIB_RETRACEMENT -> DrawingToolUiMeta(tool, strings.toolFib, Icons.Rounded.FormatListNumbered)
    DrawingToolType.FIB_EXTENSION -> DrawingToolUiMeta(tool, strings.toolFibExtension, Icons.Rounded.FormatListNumbered)
    DrawingToolType.FIB_CHANNEL -> DrawingToolUiMeta(tool, strings.toolFibChannel, Icons.Rounded.Dehaze)
    DrawingToolType.GANN_BOX -> DrawingToolUiMeta(tool, strings.toolGannBox, Icons.Rounded.GridOn)
    // Patterns & Elliott Waves
    DrawingToolType.XABCD_PATTERN -> DrawingToolUiMeta(tool, strings.toolXabcdPattern, Icons.Rounded.Insights)
    DrawingToolType.HEAD_SHOULDERS -> DrawingToolUiMeta(tool, strings.toolHeadShoulders, Icons.Rounded.Insights)
    DrawingToolType.ELLIOTT_IMPULSE -> DrawingToolUiMeta(tool, strings.toolElliottImpulse, Icons.Rounded.Waves)
    DrawingToolType.ELLIOTT_CORRECTION -> DrawingToolUiMeta(tool, strings.toolElliottCorrection, Icons.Rounded.Waves)
    // Shapes, Brushes & Annotations
    DrawingToolType.RECTANGLE -> DrawingToolUiMeta(tool, strings.toolRect, Icons.Rounded.CropSquare)
    DrawingToolType.TRIANGLE -> DrawingToolUiMeta(tool, strings.toolTriangle, Icons.Rounded.ChangeHistory)
    DrawingToolType.ELLIPSE -> DrawingToolUiMeta(tool, strings.toolEllipse, Icons.Rounded.RadioButtonUnchecked)
    DrawingToolType.ARC -> DrawingToolUiMeta(tool, strings.toolArc, Icons.Rounded.Gesture)
    DrawingToolType.CURVE -> DrawingToolUiMeta(tool, strings.toolCurve, Icons.Rounded.Gesture)
    DrawingToolType.BRUSH -> DrawingToolUiMeta(tool, strings.toolBrush, Icons.Rounded.Brush)
    DrawingToolType.HIGHLIGHTER -> DrawingToolUiMeta(tool, strings.toolHighlighter, Icons.Rounded.Draw)
    DrawingToolType.TEXT_NOTE -> DrawingToolUiMeta(tool, strings.toolNote, Icons.Rounded.TextFields)
    DrawingToolType.PRICE_LABEL -> DrawingToolUiMeta(tool, strings.toolPriceLabel, Icons.Rounded.Sell)
    DrawingToolType.CALLOUT -> DrawingToolUiMeta(tool, strings.toolCallout, Icons.AutoMirrored.Rounded.Comment)
    DrawingToolType.ANCHORED_VWAP -> DrawingToolUiMeta(tool, strings.toolAnchoredVwap, Icons.Rounded.Functions)
    // Positions, Forecast & Measurement
    DrawingToolType.LONG_POSITION -> DrawingToolUiMeta(tool, strings.toolLongRr, Icons.AutoMirrored.Rounded.TrendingUp)
    DrawingToolType.SHORT_POSITION -> DrawingToolUiMeta(tool, strings.toolShortRr, Icons.Rounded.TrendingDown)
    DrawingToolType.PRICE_RANGE -> DrawingToolUiMeta(tool, strings.toolPriceRange, Icons.Rounded.UnfoldMore)
    DrawingToolType.DATE_RANGE -> DrawingToolUiMeta(tool, strings.toolDateRange, Icons.Rounded.CalendarMonth)
    DrawingToolType.DATE_PRICE_RANGE -> DrawingToolUiMeta(tool, strings.toolDatePriceRange, Icons.Rounded.CalendarMonth)
    DrawingToolType.FORECAST -> DrawingToolUiMeta(tool, strings.toolForecast, Icons.Rounded.Timeline)
    DrawingToolType.BARS_PATTERN -> DrawingToolUiMeta(tool, strings.toolBarsPattern, Icons.Rounded.BarChart)
}

enum class ToolbarToolCategory {
    FAVORITES,
    RECENTS,
    LINES,
    FIB_CHANNEL,
    PATTERNS,
    SHAPES,
    MEASURE_POS
}

@Composable
fun FloatingFavoriteDrawingRail(
    activeTool: DrawingToolType,
    favoriteToolNames: Set<String>,
    recentToolNames: List<String>,
    directDrawMode: Boolean,
    magnetEnabled: Boolean,
    angleSnapEnabled: Boolean,
    continuousMode: Boolean,
    lockAllDrawings: Boolean,
    hideAllDrawings: Boolean,
    onSelectTool: (DrawingToolType) -> Unit,
    onToggleDirectDrawMode: () -> Unit,
    onToggleMagnet: () -> Unit,
    onToggleAngleSnap: () -> Unit,
    onToggleContinuousMode: () -> Unit,
    onToggleLockAll: () -> Unit,
    onToggleHideAll: () -> Unit,
    onOpenAllTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var collapsed by remember { mutableStateOf(false) }

    val railTools = remember(favoriteToolNames, recentToolNames) {
        val favs = DrawingToolType.allDrawableTools.filter { it.name in favoriteToolNames }
        val base = if (favs.isNotEmpty()) favs else listOf(
            DrawingToolType.TREND_LINE,
            DrawingToolType.HORIZONTAL_LINE,
            DrawingToolType.PARALLEL_CHANNEL,
            DrawingToolType.FIB_RETRACEMENT,
            DrawingToolType.LONG_POSITION,
            DrawingToolType.SHORT_POSITION,
            DrawingToolType.RECTANGLE,
            DrawingToolType.TEXT_NOTE
        )
        val recents = recentToolNames
            .mapNotNull { name -> DrawingToolType.entries.firstOrNull { it.name == name && it != DrawingToolType.NONE } }
            .filter { it !in base }
            .take(2)
        listOf(DrawingToolType.NONE) + base + recents
    }

    if (collapsed) {
        Surface(
            color = palette.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .clickable { collapsed = false }
                .testTag("floating_rail_expand_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = strings.drawFloatingRailToggle,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        return
    }

    Surface(
        color = palette.surface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .width(48.dp)
            .border(1.dp, palette.border.copy(alpha = 0.70f), RoundedCornerShape(16.dp))
            .testTag("floating_favorite_drawing_rail")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { collapsed = true }
                    .testTag("floating_rail_collapse_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = strings.drawFloatingRailToggle,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            HorizontalDivider(
                color = palette.border.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            railTools.forEach { tool ->
                val meta = drawingToolUiMeta(tool, strings)
                val selected = activeTool == tool
                val tint = when {
                    selected -> palette.onAccent
                    tool == DrawingToolType.LONG_POSITION -> palette.bull
                    tool == DrawingToolType.SHORT_POSITION -> palette.bear
                    else -> palette.textPrimary.copy(alpha = 0.85f)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) palette.accent else Color.Transparent)
                        .clickable { onSelectTool(tool) }
                        .testTag("rail_tool_${tool.name}")
                ) {
                    Icon(
                        imageVector = meta.icon,
                        contentDescription = meta.label,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(
                color = palette.border.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            RailModeToggleButton(
                active = directDrawMode,
                icon = if (directDrawMode) Icons.Rounded.TouchApp else Icons.Rounded.NearMe,
                contentDescription = if (directDrawMode) strings.drawDirectDragLabel else strings.drawAimModeLabel,
                testTag = "rail_direct_mode_toggle",
                onClick = onToggleDirectDrawMode
            )
            RailModeToggleButton(
                active = magnetEnabled,
                icon = Icons.Rounded.MyLocation,
                contentDescription = strings.crosshairMagnetLabel,
                testTag = "rail_magnet_toggle",
                onClick = onToggleMagnet
            )
            RailModeToggleButton(
                active = angleSnapEnabled,
                icon = Icons.Rounded.SquareFoot,
                contentDescription = strings.drawAngleSnapLabel,
                testTag = "rail_angle_snap_toggle",
                onClick = onToggleAngleSnap
            )
            RailModeToggleButton(
                active = continuousMode,
                icon = Icons.Rounded.Repeat,
                contentDescription = strings.drawContinuousMode,
                testTag = "rail_continuous_toggle",
                onClick = onToggleContinuousMode
            )
            RailModeToggleButton(
                active = lockAllDrawings,
                activeColor = WarnOrange,
                icon = if (lockAllDrawings) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = if (lockAllDrawings) strings.drawUnlockAllDesc else strings.drawLockAllDesc,
                testTag = "rail_lock_all_toggle",
                onClick = onToggleLockAll
            )
            RailModeToggleButton(
                active = hideAllDrawings,
                icon = if (hideAllDrawings) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (hideAllDrawings) strings.drawShowAllDesc else strings.drawHideAllDesc,
                testTag = "rail_hide_all_toggle",
                onClick = onToggleHideAll
            )

            HorizontalDivider(
                color = palette.border.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.card.copy(alpha = 0.75f))
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    .clickable { onOpenAllTools() }
                    .testTag("rail_open_toolbar_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.sideDrawerAll,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RailModeToggleButton(
    active: Boolean,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    activeColor: Color? = null
) {
    val palette = LocalDegenColors.current
    val resolvedColor = activeColor ?: palette.accent
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) resolvedColor.copy(alpha = 0.22f) else Color.Transparent)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) resolvedColor else palette.textSecondary,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
fun ChartDrawingToolbarOverlay(
    isExpanded: Boolean,
    activeTool: DrawingToolType,
    favoriteToolNames: Set<String>,
    drawingColorHex: Long,
    drawingLineStyle: DrawingLineStyle,
    selectedDrawingId: String?,
    drawingCount: Int,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    continuousMode: Boolean = false,
    magnetEnabled: Boolean = true,
    hideAllDrawings: Boolean = false,
    lockAllDrawings: Boolean = false,
    onToggleExpanded: () -> Unit,
    onSelectTool: (DrawingToolType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onCycleLineStyle: () -> Unit,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onToggleContinuousMode: () -> Unit = {},
    onToggleMagnet: () -> Unit = {},
    onToggleHideAll: () -> Unit = {},
    onToggleLockAll: () -> Unit = {},
    onDeleteSelected: () -> Unit,
    onClearAll: () -> Unit,
    onOpenSideDrawer: () -> Unit = {},
    onOpenObjectsList: () -> Unit = {},
    showCollapsedTogglePill: Boolean = true,
    recentToolNames: List<String> = emptyList(),
    drawingStrokeWidth: Float = 2.5f,
    directDrawMode: Boolean = false,
    angleSnapEnabled: Boolean = false,
    showFloatingRail: Boolean = true,
    onCycleStrokeWidth: () -> Unit = {},
    onToggleDirectDrawMode: () -> Unit = {},
    onToggleAngleSnap: () -> Unit = {},
    onToggleFloatingRail: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var selectedCategory by remember { mutableStateOf(ToolbarToolCategory.FAVORITES) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        if (isExpanded) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.border(1.dp, palette.border, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val categoryTabs = remember(strings) {
                        listOf(
                            ToolbarToolCategory.FAVORITES to strings.drawCatFavorites,
                            ToolbarToolCategory.RECENTS to strings.drawCatRecents,
                            ToolbarToolCategory.LINES to strings.drawCatLines,
                            ToolbarToolCategory.FIB_CHANNEL to strings.drawCatFibChannel,
                            ToolbarToolCategory.PATTERNS to strings.drawCatPatterns,
                            ToolbarToolCategory.SHAPES to strings.drawCatShapes,
                            ToolbarToolCategory.MEASURE_POS to strings.drawCatMeasurePos
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        categoryTabs.forEach { (cat, label) ->
                            val selCat = selectedCategory == cat
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("draw_cat_tab_${cat.name}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selCat) palette.accentDim else palette.card)
                                    .border(1.dp, if (selCat) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selCat) palette.accent else palette.textSecondary,
                                    fontWeight = if (selCat) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    val displayedTools = remember(selectedCategory, favoriteToolNames, recentToolNames) {
                        val catTools = when (selectedCategory) {
                            ToolbarToolCategory.FAVORITES -> {
                                val favs = DrawingToolType.allDrawableTools.filter { it.name in favoriteToolNames }
                                if (favs.isNotEmpty()) favs else DrawingToolType.allDrawableTools.take(8)
                            }
                            ToolbarToolCategory.RECENTS -> {
                                recentToolNames.mapNotNull { name ->
                                    DrawingToolType.entries.firstOrNull { it.name == name && it != DrawingToolType.NONE }
                                }
                            }
                            ToolbarToolCategory.LINES -> DrawingToolType.lineTools
                            ToolbarToolCategory.FIB_CHANNEL -> DrawingToolType.fibAndChannelTools
                            ToolbarToolCategory.PATTERNS -> DrawingToolType.patternAndWaveTools
                            ToolbarToolCategory.SHAPES -> DrawingToolType.shapeAndTextTools
                            ToolbarToolCategory.MEASURE_POS -> DrawingToolType.measureAndPositionTools
                        }
                        listOf(DrawingToolType.NONE) + catTools
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        displayedTools.forEach { tool ->
                            val meta = drawingToolUiMeta(tool, strings)
                            val selected = activeTool == tool
                            val tint = when {
                                selected -> palette.accent
                                tool == DrawingToolType.LONG_POSITION -> palette.bull
                                tool == DrawingToolType.SHORT_POSITION -> palette.bear
                                else -> palette.textSecondary
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .testTag("draw_tool_${tool.name}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) palette.accentDim else palette.card)
                                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { onSelectTool(tool) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(meta.icon, contentDescription = meta.label, tint = tint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(meta.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (selected) palette.accent else palette.textPrimary)
                            }
                        }

                        if (selectedCategory == ToolbarToolCategory.RECENTS && displayedTools.size <= 1) {
                            Text(
                                text = strings.drawRecentsEmpty,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }

                        // Shortcut chip to open side drawer for all tools & star favorites
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .testTag("open_all_tools_from_toolbar")
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.cardElevated)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggleExpanded()
                                    onOpenSideDrawer()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.sideDrawerAll, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(strings.sideDrawerAll, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.accent)
                        }
                    }

                    // Color swatches + style + delete actions
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DrawingColors.palette.forEach { hex ->
                            val isSel = hex == drawingColorHex
                            val swatchColor = Color(hex)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) palette.textPrimary else palette.border,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectColor(hex) }
                            ) {
                                if (isSel) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (swatchColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable { onCycleLineStyle() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when (drawingLineStyle) {
                                    DrawingLineStyle.SOLID -> "━━"
                                    DrawingLineStyle.DASHED -> "╌╌"
                                    DrawingLineStyle.DOTTED -> "···"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary
                            )
                        }

                        // Stroke width cycle pill
                        val strokeLabel = remember(drawingStrokeWidth) {
                            when {
                                drawingStrokeWidth < 2f -> "1px"
                                drawingStrokeWidth < 3.2f -> "2.5px"
                                else -> "4px"
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .testTag("draw_stroke_width_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable { onCycleStrokeWidth() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LineWeight,
                                contentDescription = strings.drawStrokeWidthDesc,
                                tint = palette.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(strokeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }

                        // Direct Draw vs Crosshair Aim Mode toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .testTag("draw_direct_mode_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (directDrawMode) palette.accentDim else palette.card)
                                .border(1.dp, if (directDrawMode) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleDirectDrawMode() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (directDrawMode) Icons.Rounded.TouchApp else Icons.Rounded.NearMe,
                                contentDescription = if (directDrawMode) strings.drawDirectDragLabel else strings.drawAimModeLabel,
                                tint = if (directDrawMode) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (directDrawMode) strings.drawDirectDragLabel else strings.drawAimModeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (directDrawMode) palette.accent else palette.textSecondary
                            )
                        }

                        // 45° Angle Snap toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .testTag("draw_angle_snap_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (angleSnapEnabled) palette.accentDim else palette.card)
                                .border(1.dp, if (angleSnapEnabled) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleAngleSnap() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SquareFoot,
                                contentDescription = strings.drawAngleSnapLabel,
                                tint = if (angleSnapEnabled) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = strings.drawAngleSnapLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (angleSnapEnabled) palette.accent else palette.textSecondary
                            )
                        }

                        // Magnet OHLC Snap toggle
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("draw_magnet_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (magnetEnabled) palette.accentDim else palette.card)
                                .border(1.dp, if (magnetEnabled) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleMagnet() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = strings.crosshairMagnetLabel,
                                tint = if (magnetEnabled) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Floating Favorites Rail visibility toggle
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("draw_rail_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (showFloatingRail) palette.accentDim else palette.card)
                                .border(1.dp, if (showFloatingRail) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleFloatingRail() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ViewSidebar,
                                contentDescription = strings.drawFloatingRailToggle,
                                tint = if (showFloatingRail) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Continuous Draw mode toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .testTag("continuous_draw_toggle_toolbar")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (continuousMode) palette.accentDim else palette.card)
                                .border(1.dp, if (continuousMode) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleContinuousMode() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Repeat, contentDescription = strings.drawContinuousMode, tint = if (continuousMode) palette.accent else palette.textSecondary, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(strings.drawContinuousMode, style = MaterialTheme.typography.labelSmall, color = if (continuousMode) palette.accent else palette.textSecondary)
                        }

                        // Lock All Drawings toggle
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("draw_lock_all_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (lockAllDrawings) WarnOrange.copy(alpha = 0.22f) else palette.card)
                                .border(1.dp, if (lockAllDrawings) WarnOrange else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleLockAll() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (lockAllDrawings) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (lockAllDrawings) strings.drawUnlockAllDesc else strings.drawLockAllDesc,
                                tint = if (lockAllDrawings) WarnOrange else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Hide All Drawings toggle
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("draw_hide_all_toggle")
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (hideAllDrawings) palette.accentDim else palette.card)
                                .border(1.dp, if (hideAllDrawings) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleHideAll() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (hideAllDrawings) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hideAllDrawings) strings.drawShowAllDesc else strings.drawHideAllDesc,
                                tint = if (hideAllDrawings) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Undo / Redo
                        Box(
                            modifier = Modifier
                                .testTag("draw_undo_button")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable(enabled = canUndo) { onUndo() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = strings.drawUndo,
                                tint = if (canUndo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .testTag("draw_redo_button")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable(enabled = canRedo) { onRedo() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = strings.drawRedo,
                                tint = if (canRedo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (selectedDrawingId != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .testTag("delete_selected_drawing_button")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.bear.copy(alpha = 0.2f))
                                    .border(1.dp, palette.bear, RoundedCornerShape(6.dp))
                                    .clickable { onDeleteSelected() }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.drawDeleteSelected, tint = palette.bear, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(strings.drawDeleteSelected, style = MaterialTheme.typography.labelSmall, color = palette.bear)
                            }
                        }

                        if (drawingCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .testTag("draw_objects_list_button")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.cardElevated)
                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .clickable { onOpenObjectsList() }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = strings.drawObjectsListBtn, tint = palette.accent, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${strings.drawObjectsListBtn} ($drawingCount)", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .testTag("clear_all_drawings_button")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable { onClearAll() }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = strings.drawClearAll, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(strings.drawClearAll, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Compact toggle FAB pill + quick Undo/Redo/Objects pills when collapsed
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showCollapsedTogglePill || isExpanded || activeTool != DrawingToolType.NONE) {
                Surface(
                    color = if (isExpanded || activeTool != DrawingToolType.NONE) palette.accent else palette.card.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("toggle_drawing_toolbar_button")
                        .minimumInteractiveComponentSize()
                        .border(
                            1.dp,
                            if (isExpanded || activeTool != DrawingToolType.NONE) palette.accent else palette.border,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onToggleExpanded() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeBg = isExpanded || activeTool != DrawingToolType.NONE
                        val activeLabel = if (activeTool != DrawingToolType.NONE) {
                            drawingToolUiMeta(activeTool, strings).label
                        } else {
                            strings.drawToolsTitle
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.Close else Icons.Rounded.Edit,
                            contentDescription = strings.drawToolsTitle,
                            tint = if (activeBg) palette.onAccent else palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = activeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeBg) palette.onAccent else palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (drawingCount > 0 && !isExpanded) {
                Surface(
                    color = palette.card.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_objects_list_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .clickable { onOpenObjectsList() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = strings.drawObjectsListBtn, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("$drawingCount", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (hideAllDrawings && drawingCount > 0 && !isExpanded) {
                Surface(
                    color = palette.accentDim,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_unhide_drawings_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
                        .clickable { onToggleHideAll() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = strings.drawShowAllDesc, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.drawHiddenBadge, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (lockAllDrawings && drawingCount > 0 && !isExpanded) {
                Surface(
                    color = WarnOrange.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_unlock_all_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, WarnOrange, RoundedCornerShape(10.dp))
                        .clickable { onToggleLockAll() }
                ) {
                    Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, contentDescription = strings.drawUnlockAllDesc, tint = WarnOrange, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (showCollapsedTogglePill && canUndo && !isExpanded) {
                Surface(
                    color = palette.card.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_undo_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .clickable { onUndo() }
                ) {
                    Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.drawUndo, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                    }
                }
            }
            if (showCollapsedTogglePill && canRedo && !isExpanded) {
                Surface(
                    color = palette.card.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_redo_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .clickable { onRedo() }
                ) {
                    Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.drawRedo, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun DrawingPlacementBanner(
    activeTool: DrawingToolType,
    magnetEnabled: Boolean,
    continuousMode: Boolean = false,
    draftStep: Int = 1,
    directDrawMode: Boolean = false,
    angleSnapEnabled: Boolean = false,
    onToggleMagnet: () -> Unit,
    onToggleContinuous: () -> Unit = {},
    onToggleDirectDrawMode: () -> Unit = {},
    onToggleAngleSnap: () -> Unit = {},
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val meta = drawingToolUiMeta(activeTool, strings)
    val hint = when {
        activeTool.isFreehand -> strings.drawBrushHint
        activeTool.isSinglePoint -> strings.drawSingleTapHint
        draftStep == 3 -> strings.drawStep3Hint
        else -> strings.drawStep2DragHint
    }

    Surface(
        color = palette.surface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        modifier = modifier
            .testTag("drawing_placement_banner")
            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(meta.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
            Text(
                text = "${meta.label} · $hint",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f, fill = false)
            )
            Box(
                modifier = Modifier
                    .testTag("banner_direct_mode_toggle")
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (directDrawMode) palette.accentDim else palette.card)
                    .border(1.dp, if (directDrawMode) palette.accent else palette.border, RoundedCornerShape(10.dp))
                    .clickable { onToggleDirectDrawMode() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(
                    if (directDrawMode) Icons.Rounded.TouchApp else Icons.Rounded.NearMe,
                    contentDescription = if (directDrawMode) strings.drawDirectDragLabel else strings.drawAimModeLabel,
                    tint = if (directDrawMode) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (activeTool.supportsAngleSnap) {
                Box(
                    modifier = Modifier
                        .testTag("banner_angle_snap_toggle")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (angleSnapEnabled) palette.accentDim else palette.card)
                        .border(1.dp, if (angleSnapEnabled) palette.accent else palette.border, RoundedCornerShape(10.dp))
                        .clickable { onToggleAngleSnap() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = strings.drawAngleSnapLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (angleSnapEnabled) palette.accent else palette.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (magnetEnabled) palette.accentDim else palette.card)
                    .border(1.dp, if (magnetEnabled) palette.accent else palette.border, RoundedCornerShape(10.dp))
                    .clickable { onToggleMagnet() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(
                    Icons.Rounded.MyLocation,
                    contentDescription = strings.crosshairMagnetLabel,
                    tint = if (magnetEnabled) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Box(
                modifier = Modifier
                    .testTag("banner_continuous_toggle")
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (continuousMode) palette.accentDim else palette.card)
                    .border(1.dp, if (continuousMode) palette.accent else palette.border, RoundedCornerShape(10.dp))
                    .clickable { onToggleContinuous() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(
                    Icons.Rounded.Repeat,
                    contentDescription = strings.drawContinuousMode,
                    tint = if (continuousMode) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.bear.copy(alpha = 0.16f))
                    .clickable { onCancel() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel drawing", tint = palette.bear, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun DrawingQuickEditBar(
    drawing: ChartDrawingEntity,
    minTick: Double = 0.01,
    globalLocked: Boolean = false,
    onChangeColor: (Long) -> Unit,
    onCycleLineStyle: () -> Unit,
    onCycleStrokeWidth: () -> Unit,
    onEditLabel: () -> Unit,
    onEditCoords: () -> Unit,
    onToggleLock: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismissSelection: () -> Unit,
    onNudge: (deltaBars: Int, deltaTicks: Int) -> Unit = { _, _ -> },
    onCreateAlertAtDrawing: (Double) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val style = DrawingLineStyle.fromName(drawing.lineStyle)
    val tool = DrawingToolType.fromName(drawing.toolType)
    val effectivelyLocked = drawing.isLocked || globalLocked

    val metricSummary = remember(drawing, tool, minTick) {
        when (tool) {
            DrawingToolType.LONG_POSITION, DrawingToolType.SHORT_POSITION -> {
                val isLong = tool == DrawingToolType.LONG_POSITION
                val (sl, tp) = DrawingMath.computeLongShortTargets(isLong, drawing.price1, drawing.price2, drawing.price3, minTick)
                val tpPct = if (kotlin.math.abs(drawing.price1) > 1e-12) kotlin.math.abs(tp - drawing.price1) / drawing.price1 * 100.0 else 0.0
                val slPct = if (kotlin.math.abs(drawing.price1) > 1e-12) kotlin.math.abs(drawing.price1 - sl) / drawing.price1 * 100.0 else 0.0
                "${if (isLong) "LONG" else "SHORT"} ${DrawingMath.formatRR(drawing.price1, sl, tp)} · TP +${"%.2f".format(Locale.US, tpPct)}% · SL -${"%.2f".format(Locale.US, slPct)}%"
            }
            DrawingToolType.PRICE_RANGE, DrawingToolType.DATE_PRICE_RANGE, DrawingToolType.FORECAST -> {
                val diff = drawing.price2 - drawing.price1
                val pct = if (kotlin.math.abs(drawing.price1) > 1e-12) (diff / drawing.price1) * 100.0 else 0.0
                val sign = if (diff >= 0.0) "+" else ""
                "$sign${PineTechnicalLib.formatPrice(diff, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)"
            }
            else -> {
                val displayLbl = DrawingMath.extractDisplayLabel(drawing.labelText)
                if (displayLbl.isNotBlank()) {
                    "$displayLbl · ${PineTechnicalLib.formatPrice(drawing.price1, minTick)}"
                } else ""
            }
        }
    }

    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .testTag("drawing_quick_edit_bar")
            .border(1.dp, if (effectivelyLocked) WarnOrange else palette.accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (metricSummary.isNotBlank()) {
                Text(
                    text = metricSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (effectivelyLocked) WarnOrange else palette.accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("quick_edit_metric_summary")
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                DrawingColors.palette.forEach { hex ->
                    val sel = drawing.colorHex == hex
                    val col = Color(hex)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(
                                width = if (sel) 2.dp else 1.dp,
                                color = if (sel) palette.textPrimary else palette.border,
                                shape = CircleShape
                            )
                            .clickable { onChangeColor(hex) }
                    ) {
                        if (sel) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                // Lock / Unlock button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("quick_edit_lock_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (drawing.isLocked) WarnOrange.copy(alpha = 0.22f) else palette.card)
                        .border(1.dp, if (drawing.isLocked) WarnOrange else palette.border, RoundedCornerShape(8.dp))
                        .clickable { onToggleLock() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(
                        if (drawing.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (drawing.isLocked) strings.drawUnlock else strings.drawLock,
                        tint = if (drawing.isLocked) WarnOrange else palette.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (drawing.isLocked) strings.drawUnlock else strings.drawLock,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (drawing.isLocked) WarnOrange else palette.textPrimary
                    )
                }

                // Exact numeric coordinates button (for non-vertical tools when unlocked)
                if (tool != DrawingToolType.VERTICAL_LINE && !effectivelyLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("quick_edit_coords_button")
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { onEditCoords() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Straighten, contentDescription = strings.drawCoordsBtn, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.drawCoordsBtn, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                    }
                }

                // 1-tap Alert at drawing level
                if (tool != DrawingToolType.VERTICAL_LINE && tool != DrawingToolType.DATE_RANGE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("quick_edit_alert_button")
                            .clip(RoundedCornerShape(8.dp))
                            .background(WarnOrange.copy(alpha = 0.16f))
                            .border(1.dp, WarnOrange.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .clickable { onCreateAlertAtDrawing(drawing.price1) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.AddAlert, contentDescription = strings.drawAddAlertHere, tint = WarnOrange, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.drawAddAlertHere, style = MaterialTheme.typography.labelSmall, color = WarnOrange, fontWeight = FontWeight.Bold)
                    }
                }

                // Line style chip
                Box(
                    modifier = Modifier
                        .testTag("quick_edit_style_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onCycleLineStyle() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when (style) {
                            DrawingLineStyle.SOLID -> "━━"
                            DrawingLineStyle.DASHED -> "╌╌"
                            DrawingLineStyle.DOTTED -> "···"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary
                    )
                }

                // Stroke thickness chip
                Box(
                    modifier = Modifier
                        .testTag("quick_edit_stroke_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onCycleStrokeWidth() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${drawing.strokeWidth.toInt()}px",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary
                    )
                }

                // Edit label/note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("quick_edit_label_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onEditLabel() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = strings.drawEditLabel, tint = palette.accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(strings.drawEditLabel, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                }

                // Duplicate
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("quick_edit_duplicate_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onDuplicate() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.drawDuplicate, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(strings.drawDuplicate, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                }

                // Delete
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("quick_edit_delete_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bear.copy(alpha = 0.2f))
                        .border(1.dp, palette.bear, RoundedCornerShape(8.dp))
                        .clickable { onDelete() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.drawDeleteSelected, tint = palette.bear, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(strings.drawDeleteSelected, style = MaterialTheme.typography.labelSmall, color = palette.bear)
                }

                // Close
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { onDismissSelection() }
                        .padding(5.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                }
            }

            // Micro-Nudge directional bar when unlocked
            if (!effectivelyLocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        Triple(Icons.Rounded.KeyboardArrowUp, strings.drawNudgeUp, 0 to 1),
                        Triple(Icons.Rounded.KeyboardArrowDown, strings.drawNudgeDown, 0 to -1),
                        Triple(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, strings.drawNudgeLeft, -1 to 0),
                        Triple(Icons.AutoMirrored.Rounded.KeyboardArrowRight, strings.drawNudgeRight, 1 to 0)
                    ).forEach { (icon, desc, delta) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("nudge_${delta.first}_${delta.second}")
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                                .clickable { onNudge(delta.first, delta.second) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(icon, contentDescription = desc, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawingCoordinatesDialog(
    drawing: ChartDrawingEntity,
    minTick: Double,
    onConfirm: (p1: Double, p2: Double?, p3: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val tool = DrawingToolType.fromName(drawing.toolType)
    val isLongOrShort = tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION
    val isChannelOffsetTool = tool == DrawingToolType.PARALLEL_CHANNEL || tool == DrawingToolType.FIB_CHANNEL
    val hasThirdPrice = isLongOrShort || tool.supportsThirdHandle

    val (initSl, initTp) = remember(drawing) {
        if (isLongOrShort) {
            DrawingMath.computeLongShortTargets(
                tool == DrawingToolType.LONG_POSITION,
                drawing.price1,
                drawing.price2,
                drawing.price3,
                minTick
            )
        } else {
            drawing.price3 to drawing.price2
        }
    }
    val initThirdPrice = remember(drawing) {
        when {
            isChannelOffsetTool -> drawing.price1 + DrawingMath.computeChannelDeltaPrice(drawing.price1, drawing.price2, drawing.price3)
            tool.supportsFreeTimeThirdAnchor -> if (drawing.price3 != 0.0) drawing.price3 else drawing.price1
            else -> 0.0
        }
    }

    var p1Text by remember(drawing.id) { mutableStateOf(PineTechnicalLib.formatPrice(drawing.price1, minTick).replace(",", "")) }
    var p2Text by remember(drawing.id) {
        val v = if (isLongOrShort) initTp else drawing.price2
        mutableStateOf(PineTechnicalLib.formatPrice(v, minTick).replace(",", ""))
    }
    var p3Text by remember(drawing.id) {
        val v = if (isLongOrShort) initSl else initThirdPrice
        mutableStateOf(PineTechnicalLib.formatPrice(v, minTick).replace(",", ""))
    }

    val p1Val = p1Text.trim().replace(",", ".").toDoubleOrNull()
    val p2Val = p2Text.trim().replace(",", ".").toDoubleOrNull()
    val p3Val = p3Text.trim().replace(",", ".").toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = palette.surface,
        title = { Text(strings.drawCoordsTitle, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = p1Text,
                    onValueChange = { p1Text = it },
                    label = { Text(if (isLongOrShort) strings.drawEntryPrice else strings.drawPrice1Label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )
                if (!tool.isSinglePoint) {
                    OutlinedTextField(
                        value = p2Text,
                        onValueChange = { p2Text = it },
                        label = { Text(if (isLongOrShort) strings.drawTakeProfitPrice else strings.drawPrice2Label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.bull,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                }
                if (hasThirdPrice) {
                    val p3Label = when {
                        isLongOrShort -> strings.drawStopLossPrice
                        isChannelOffsetTool -> strings.drawChannelPrice3
                        else -> strings.drawPrice3Label
                    }
                    OutlinedTextField(
                        value = p3Text,
                        onValueChange = { p3Text = it },
                        label = { Text(p3Label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isLongOrShort) palette.bear else palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                }
                if (isLongOrShort && p1Val != null && p2Val != null && p3Val != null) {
                    val rr = DrawingMath.formatRR(p1Val, p3Val, p2Val)
                    Text(
                        text = "R:R $rr",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = p1Val != null,
                onClick = {
                    val v1 = p1Val ?: return@Button
                    val v2 = if (!tool.isSinglePoint) p2Val else null
                    val v3 = if (hasThirdPrice) p3Val else null
                    onConfirm(v1, v2, v3)
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
            ) {
                Text(strings.drawSaveCoords, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun DrawingNoteDialog(
    initialText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = palette.surface,
        title = { Text(strings.toolNote, color = palette.textPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(strings.drawNotePrompt) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
            ) {
                Text(strings.add, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun DrawingObjectsListDialog(
    drawings: List<ChartDrawingEntity>,
    selectedDrawingId: String?,
    minTick: Double,
    hideAllDrawings: Boolean = false,
    lockAllDrawings: Boolean = false,
    onToggleHideAll: () -> Unit = {},
    onToggleLockAll: () -> Unit = {},
    onSelect: (String) -> Unit,
    onJumpToDrawing: (String) -> Unit = { onSelect(it) },
    onEditLabel: (String) -> Unit = {},
    onToggleLock: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredDrawings = remember(drawings, searchQuery, strings, minTick) {
        val rev = drawings.reversed()
        val q = searchQuery.trim()
        if (q.isEmpty()) rev
        else rev.filter { item ->
            val tool = DrawingToolType.fromName(item.toolType)
            val meta = drawingToolUiMeta(tool, strings)
            val note = DrawingMath.extractDisplayLabel(item.labelText)
            val priceStr = PineTechnicalLib.formatPrice(item.price1, minTick)
            meta.label.contains(q, ignoreCase = true) ||
                note.contains(q, ignoreCase = true) ||
                priceStr.contains(q, ignoreCase = true)
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
            .background(Color.Black.copy(alpha = 0.56f))
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 16.dp, vertical = 24.dp)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(min = 280.dp, max = 440.dp)
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("drawing_objects_list_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.drawObjectsListTitle} (${drawings.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("objects_tree_hide_all")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (hideAllDrawings) palette.accentDim else palette.card)
                            .border(1.dp, if (hideAllDrawings) palette.accent else palette.border, RoundedCornerShape(8.dp))
                            .clickable { onToggleHideAll() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (hideAllDrawings) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (hideAllDrawings) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hideAllDrawings) strings.drawShowAllDesc else strings.drawHideAllDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hideAllDrawings) palette.accent else palette.textPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("objects_tree_lock_all")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (lockAllDrawings) WarnOrange.copy(alpha = 0.2f) else palette.card)
                            .border(1.dp, if (lockAllDrawings) WarnOrange else palette.border, RoundedCornerShape(8.dp))
                            .clickable { onToggleLockAll() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (lockAllDrawings) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (lockAllDrawings) WarnOrange else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (lockAllDrawings) strings.drawUnlockAllDesc else strings.drawLockAllDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lockAllDrawings) WarnOrange else palette.textPrimary
                        )
                    }
                }

                if (drawings.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.drawObjectsSearchHint, style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("objects_tree_search")
                    )
                }

                if (filteredDrawings.isEmpty()) {
                    Text(strings.drawObjectsEmpty, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredDrawings, key = { it.id }) { item ->
                            val tool = DrawingToolType.fromName(item.toolType)
                            val meta = drawingToolUiMeta(tool, strings)
                            val isSel = item.id == selectedDrawingId
                            val note = DrawingMath.extractDisplayLabel(item.labelText)
                            val priceSummary = if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
                                val (sl, tp) = DrawingMath.computeLongShortTargets(
                                    tool == DrawingToolType.LONG_POSITION,
                                    item.price1,
                                    item.price2,
                                    item.price3,
                                    minTick
                                )
                                "${PineTechnicalLib.formatPrice(item.price1, minTick)} · ${DrawingMath.formatRR(item.price1, sl, tp)}"
                            } else if (!tool.isSinglePoint && item.price2 != item.price1) {
                                "${PineTechnicalLib.formatPrice(item.price1, minTick)} → ${PineTechnicalLib.formatPrice(item.price2, minTick)}"
                            } else {
                                PineTechnicalLib.formatPrice(item.price1, minTick)
                            }
                            val titleLine = if (note.isNotBlank()) "${meta.label} · $note" else meta.label

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("object_row_${item.id}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) palette.accentDim else palette.card)
                                    .border(1.dp, if (isSel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelect(item.id)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(item.colorHex))
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(meta.icon, contentDescription = meta.label, tint = if (isSel) palette.accent else palette.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titleLine,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = priceSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onJumpToDrawing(item.id)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("object_jump_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusStrong,
                                        contentDescription = strings.drawLocateOnChartDesc,
                                        tint = palette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                if (!tool.isFreehand) {
                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onEditLabel(item.id)
                                        },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("object_label_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.drawEditLabel,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleLock(item.id) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("object_lock_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (item.isLocked || lockAllDrawings) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = if (item.isLocked || lockAllDrawings) strings.drawUnlock else strings.drawLock,
                                        tint = if (item.isLocked || lockAllDrawings) WarnOrange else palette.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(item.id) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("object_delete_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = strings.drawDeleteSelected,
                                        tint = palette.bear,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("OK", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
