package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AreaChart
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GpsFixed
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.StackedLineChart
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.ChartDrawingEntity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.model.Candle
import com.example.ui.chart.DrawingColors
import com.example.ui.chart.DrawingJsonCodec
import com.example.ui.chart.DrawingLineStyle
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.FibRatioPreset
import com.example.ui.chart.MagnetMode
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DrawingToolUiMeta(
    val tool: DrawingToolType,
    val label: String,
    val icon: ImageVector
)

fun drawingToolUiMeta(tool: DrawingToolType, strings: AppStrings): DrawingToolUiMeta = when (tool) {
    DrawingToolType.NONE -> DrawingToolUiMeta(tool, strings.toolCursor, Icons.Rounded.NearMe)
    // 1. Lines & Rays (10)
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
    // 2. Gann & Fibonacci (11)
    DrawingToolType.FIB_RETRACEMENT -> DrawingToolUiMeta(tool, strings.toolFib, Icons.Rounded.FormatListNumbered)
    DrawingToolType.FIB_EXTENSION -> DrawingToolUiMeta(tool, strings.toolFibExtension, Icons.Rounded.FormatListNumbered)
    DrawingToolType.FIB_CHANNEL -> DrawingToolUiMeta(tool, strings.toolFibChannel, Icons.Rounded.Dehaze)
    DrawingToolType.FIB_TIME_ZONE -> DrawingToolUiMeta(tool, strings.toolFibTimeZone, Icons.Rounded.Schedule)
    DrawingToolType.TREND_BASED_FIB_TIME -> DrawingToolUiMeta(tool, strings.toolTrendBasedFibTime, Icons.Rounded.ViewColumn)
    DrawingToolType.FIB_CIRCLES -> DrawingToolUiMeta(tool, strings.toolFibCircles, Icons.Rounded.DonutLarge)
    DrawingToolType.FIB_ARCS -> DrawingToolUiMeta(tool, strings.toolFibArcs, Icons.Rounded.TrackChanges)
    DrawingToolType.FIB_WEDGE -> DrawingToolUiMeta(tool, strings.toolFibWedge, Icons.Rounded.ChangeHistory)
    DrawingToolType.GANN_BOX -> DrawingToolUiMeta(tool, strings.toolGannBox, Icons.Rounded.GridOn)
    DrawingToolType.GANN_FAN -> DrawingToolUiMeta(tool, strings.toolGannFan, Icons.Rounded.AutoGraph)
    DrawingToolType.GANN_SQUARE -> DrawingToolUiMeta(tool, strings.toolGannSquare, Icons.Rounded.GridOn)
    // 3. Channels & Pitchfork (8)
    DrawingToolType.PARALLEL_CHANNEL -> DrawingToolUiMeta(tool, strings.toolChannel, Icons.Rounded.Dehaze)
    DrawingToolType.REGRESSION_CHANNEL -> DrawingToolUiMeta(tool, strings.toolRegressionChannel, Icons.Rounded.LinearScale)
    DrawingToolType.DISJOINT_CHANNEL -> DrawingToolUiMeta(tool, strings.toolDisjointChannel, Icons.Rounded.Dehaze)
    DrawingToolType.FLAT_TOP_BOTTOM_CHANNEL -> DrawingToolUiMeta(tool, strings.toolFlatTopBottomChannel, Icons.Rounded.Dehaze)
    DrawingToolType.PITCHFORK -> DrawingToolUiMeta(tool, strings.toolPitchfork, Icons.AutoMirrored.Rounded.CallSplit)
    DrawingToolType.SCHIFF_PITCHFORK -> DrawingToolUiMeta(tool, strings.toolSchiffPitchfork, Icons.AutoMirrored.Rounded.CallSplit)
    DrawingToolType.MODIFIED_SCHIFF_PITCHFORK -> DrawingToolUiMeta(tool, strings.toolModifiedSchiffPitchfork, Icons.AutoMirrored.Rounded.CallSplit)
    DrawingToolType.INSIDE_PITCHFORK -> DrawingToolUiMeta(tool, strings.toolInsidePitchfork, Icons.AutoMirrored.Rounded.CallSplit)
    // 4. Patterns & Elliott Waves (10)
    DrawingToolType.XABCD_PATTERN -> DrawingToolUiMeta(tool, strings.toolXabcdPattern, Icons.Rounded.Insights)
    DrawingToolType.CYPHER_PATTERN -> DrawingToolUiMeta(tool, strings.toolCypherPattern, Icons.Rounded.Insights)
    DrawingToolType.ABCD_PATTERN -> DrawingToolUiMeta(tool, strings.toolAbcdPattern, Icons.Rounded.StackedLineChart)
    DrawingToolType.THREE_DRIVES -> DrawingToolUiMeta(tool, strings.toolThreeDrives, Icons.Rounded.AutoGraph)
    DrawingToolType.HEAD_SHOULDERS -> DrawingToolUiMeta(tool, strings.toolHeadShoulders, Icons.Rounded.Insights)
    DrawingToolType.ELLIOTT_IMPULSE -> DrawingToolUiMeta(tool, strings.toolElliottImpulse, Icons.Rounded.Waves)
    DrawingToolType.ELLIOTT_CORRECTION -> DrawingToolUiMeta(tool, strings.toolElliottCorrection, Icons.Rounded.Waves)
    DrawingToolType.ELLIOTT_TRIPLE_COMBO -> DrawingToolUiMeta(tool, strings.toolElliottTripleCombo, Icons.Rounded.Waves)
    DrawingToolType.CYCLIC_LINES -> DrawingToolUiMeta(tool, strings.toolCyclicLines, Icons.Rounded.ViewColumn)
    DrawingToolType.TIME_CYCLES -> DrawingToolUiMeta(tool, strings.toolTimeCycles, Icons.Rounded.Schedule)
    // 5. Projection, Risk & Measurement (11)
    DrawingToolType.LONG_POSITION -> DrawingToolUiMeta(tool, strings.toolLongRr, Icons.AutoMirrored.Rounded.TrendingUp)
    DrawingToolType.SHORT_POSITION -> DrawingToolUiMeta(tool, strings.toolShortRr, Icons.AutoMirrored.Rounded.TrendingDown)
    DrawingToolType.PRICE_RANGE -> DrawingToolUiMeta(tool, strings.toolPriceRange, Icons.Rounded.UnfoldMore)
    DrawingToolType.DATE_RANGE -> DrawingToolUiMeta(tool, strings.toolDateRange, Icons.Rounded.CalendarMonth)
    DrawingToolType.DATE_PRICE_RANGE -> DrawingToolUiMeta(tool, strings.toolDatePriceRange, Icons.Rounded.CalendarMonth)
    DrawingToolType.FORECAST -> DrawingToolUiMeta(tool, strings.toolForecast, Icons.Rounded.Timeline)
    DrawingToolType.PROJECTION -> DrawingToolUiMeta(tool, strings.toolProjection, Icons.Rounded.AreaChart)
    DrawingToolType.GHOST_FEED -> DrawingToolUiMeta(tool, strings.toolGhostFeed, Icons.Rounded.BarChart)
    DrawingToolType.BARS_PATTERN -> DrawingToolUiMeta(tool, strings.toolBarsPattern, Icons.Rounded.BarChart)
    DrawingToolType.ANCHORED_VWAP -> DrawingToolUiMeta(tool, strings.toolAnchoredVwap, Icons.Rounded.Functions)
    DrawingToolType.ANCHORED_VOLUME_PROFILE -> DrawingToolUiMeta(tool, strings.toolAnchoredVolumeProfile, Icons.Rounded.Assessment)
    // 6. Shapes & Brushes (9)
    DrawingToolType.RECTANGLE -> DrawingToolUiMeta(tool, strings.toolRect, Icons.Rounded.CropSquare)
    DrawingToolType.ROTATED_RECTANGLE -> DrawingToolUiMeta(tool, strings.toolRotatedRectangle, Icons.Rounded.Transform)
    DrawingToolType.TRIANGLE -> DrawingToolUiMeta(tool, strings.toolTriangle, Icons.Rounded.ChangeHistory)
    DrawingToolType.ELLIPSE -> DrawingToolUiMeta(tool, strings.toolEllipse, Icons.Rounded.RadioButtonUnchecked)
    DrawingToolType.ARC -> DrawingToolUiMeta(tool, strings.toolArc, Icons.Rounded.Gesture)
    DrawingToolType.CURVE -> DrawingToolUiMeta(tool, strings.toolCurve, Icons.Rounded.Gesture)
    DrawingToolType.POLYLINE -> DrawingToolUiMeta(tool, strings.toolPolyline, Icons.Rounded.Timeline)
    DrawingToolType.BRUSH -> DrawingToolUiMeta(tool, strings.toolBrush, Icons.Rounded.Brush)
    DrawingToolType.HIGHLIGHTER -> DrawingToolUiMeta(tool, strings.toolHighlighter, Icons.Rounded.Draw)
    // 7. Text, Notes, Labels & Stickers (12)
    DrawingToolType.TEXT_NOTE -> DrawingToolUiMeta(tool, strings.toolNote, Icons.Rounded.TextFields)
    DrawingToolType.ANCHORED_TEXT -> DrawingToolUiMeta(tool, strings.toolAnchoredText, Icons.Rounded.TextFormat)
    DrawingToolType.PRICE_LABEL -> DrawingToolUiMeta(tool, strings.toolPriceLabel, Icons.Rounded.Sell)
    DrawingToolType.PRICE_NOTE -> DrawingToolUiMeta(tool, strings.toolPriceNote, Icons.Rounded.Sell)
    DrawingToolType.CALLOUT -> DrawingToolUiMeta(tool, strings.toolCallout, Icons.AutoMirrored.Rounded.Comment)
    DrawingToolType.ARROW_UP -> DrawingToolUiMeta(tool, strings.toolArrowUp, Icons.Rounded.ArrowUpward)
    DrawingToolType.ARROW_DOWN -> DrawingToolUiMeta(tool, strings.toolArrowDown, Icons.Rounded.ArrowDownward)
    DrawingToolType.FLAG_MARK -> DrawingToolUiMeta(tool, strings.toolFlagMark, Icons.Rounded.Flag)
    DrawingToolType.STICKER_BULL -> DrawingToolUiMeta(tool, strings.toolStickerBull, Icons.AutoMirrored.Rounded.TrendingUp)
    DrawingToolType.STICKER_BEAR -> DrawingToolUiMeta(tool, strings.toolStickerBear, Icons.AutoMirrored.Rounded.TrendingDown)
    DrawingToolType.STICKER_ALERT -> DrawingToolUiMeta(tool, strings.toolStickerAlert, Icons.Rounded.NotificationsActive)
    DrawingToolType.STICKER_TARGET -> DrawingToolUiMeta(tool, strings.toolStickerTarget, Icons.Rounded.GpsFixed)
}

@Composable
fun rememberDrawingToolMetaMap(strings: AppStrings): Map<DrawingToolType, DrawingToolUiMeta> =
    remember(strings.language) {
        DrawingToolType.entries.associateWith { tool -> drawingToolUiMeta(tool, strings) }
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
    recentToolNames: List<String> = emptyList(),
    directDrawMode: Boolean = false,
    magnetEnabled: Boolean = false,
    angleSnapEnabled: Boolean = false,
    continuousMode: Boolean = false,
    lockAllDrawings: Boolean = false,
    hideAllDrawings: Boolean = false,
    onSelectTool: (DrawingToolType) -> Unit,
    onToggleDirectDrawMode: () -> Unit = {},
    onToggleMagnet: () -> Unit = {},
    onToggleAngleSnap: () -> Unit = {},
    onToggleContinuousMode: () -> Unit = {},
    onToggleLockAll: () -> Unit = {},
    onToggleHideAll: () -> Unit = {},
    onOpenAllTools: () -> Unit,
    selectedDrawingId: String? = null,
    onTrashAction: () -> Unit = {},
    onDeleteSelected: () -> Unit = onTrashAction,
    onClearAll: () -> Unit = {},
    initialCollapsed: Boolean = true,
    autoExpandKey: Boolean = false,
    isHorizontal: Boolean = false,
    savedOffset: IntOffset = IntOffset.Zero,
    minDragX: Int = -200,
    maxDragX: Int = 720,
    minDragY: Int = -120,
    maxDragY: Int = 900,
    containerWidthPx: Int = 0,
    containerHeightPx: Int = 0,
    onOrientationChange: (Boolean) -> Unit = {},
    onOffsetCommitted: (IntOffset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val toolMetaMap = rememberDrawingToolMetaMap(strings)
    var collapsed by remember { mutableStateOf(initialCollapsed) }
    LaunchedEffect(autoExpandKey) {
        if (autoExpandKey) {
            collapsed = false
        }
    }
    var localHorizontal by remember(isHorizontal) { mutableStateOf(isHorizontal) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxHorizontalWidthDp = if (containerWidthPx > 0) {
        with(density) { containerWidthPx.toDp() }.coerceIn(48.dp, 360.dp)
    } else {
        360.dp
    }
    var railSize by remember { mutableStateOf(IntSize.Zero) }

    val effectiveMaxX = if (containerWidthPx > 0 && railSize.width > 0) {
        minOf(maxDragX, (containerWidthPx - railSize.width).coerceAtLeast(minDragX))
    } else {
        maxDragX
    }.coerceAtLeast(minDragX)
    val effectiveMaxY = if (containerHeightPx > 0 && railSize.height > 0) {
        minOf(maxDragY, (containerHeightPx - railSize.height).coerceAtLeast(minDragY))
    } else {
        maxDragY
    }.coerceAtLeast(minDragY)

    var dragOffset by remember {
        mutableStateOf(
            IntOffset(
                x = savedOffset.x.coerceIn(minDragX, effectiveMaxX),
                y = savedOffset.y.coerceIn(minDragY, effectiveMaxY)
            )
        )
    }
    LaunchedEffect(savedOffset) {
        dragOffset = IntOffset(
            x = savedOffset.x.coerceIn(minDragX, effectiveMaxX),
            y = savedOffset.y.coerceIn(minDragY, effectiveMaxY)
        )
    }
    LaunchedEffect(minDragX, effectiveMaxX, minDragY, effectiveMaxY) {
        val clamped = IntOffset(
            x = dragOffset.x.coerceIn(minDragX, effectiveMaxX),
            y = dragOffset.y.coerceIn(minDragY, effectiveMaxY)
        )
        if (clamped != dragOffset) {
            dragOffset = clamped
        }
    }
    val latestMinX by rememberUpdatedState(minDragX)
    val latestMaxX by rememberUpdatedState(effectiveMaxX)
    val latestMinY by rememberUpdatedState(minDragY)
    val latestMaxY by rememberUpdatedState(effectiveMaxY)
    val latestOnOffsetCommitted by rememberUpdatedState(onOffsetCommitted)

    val railTools = remember(favoriteToolNames) {
        val favs = DrawingToolType.allDrawableTools.filter { it.name in favoriteToolNames }
        val base = if (favs.isNotEmpty()) favs else listOf(
            DrawingToolType.TREND_LINE,
            DrawingToolType.HORIZONTAL_LINE,
            DrawingToolType.FIB_RETRACEMENT,
            DrawingToolType.LONG_POSITION,
            DrawingToolType.SHORT_POSITION
        )
        listOf(DrawingToolType.NONE) + base
    }

    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragEnd = { latestOnOffsetCommitted(dragOffset) },
            onDragCancel = { latestOnOffsetCommitted(dragOffset) }
        ) { change, dragAmount ->
            change.consume()
            dragOffset = IntOffset(
                x = (dragOffset.x + dragAmount.x.roundToInt()).coerceIn(latestMinX, latestMaxX),
                y = (dragOffset.y + dragAmount.y.roundToInt()).coerceIn(latestMinY, latestMaxY)
            )
        }
    }

    if (collapsed) {
        Surface(
            color = palette.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            modifier = modifier
                .offset {
                    IntOffset(
                        x = dragOffset.x.coerceIn(minDragX, effectiveMaxX),
                        y = dragOffset.y.coerceIn(minDragY, effectiveMaxY)
                    )
                }
                .onSizeChanged { railSize = it }
                .minimumInteractiveComponentSize()
                .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .then(dragModifier)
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
                    imageVector = iconPack.nextArrow,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        return
    }

    Surface(
        color = palette.surface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .offset {
                IntOffset(
                    x = dragOffset.x.coerceIn(minDragX, effectiveMaxX),
                    y = dragOffset.y.coerceIn(minDragY, effectiveMaxY)
                )
            }
            .onSizeChanged { railSize = it }
            .then(if (localHorizontal) Modifier.height(50.dp).widthIn(max = maxHorizontalWidthDp) else Modifier.width(50.dp))
            .border(1.dp, palette.border.copy(alpha = 0.70f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Final)
                    }
                }
            }
            .testTag("floating_favorite_drawing_rail")
    ) {
        if (localHorizontal) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .then(dragModifier)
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable {
                            localHorizontal = false
                            onOrientationChange(false)
                        }
                        .testTag("floating_rail_orientation_btn")
                ) {
                    Icon(
                        imageVector = iconPack.swap,
                        contentDescription = strings.drawRailRotateDesc,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                VerticalDivider(
                    color = palette.border.copy(alpha = 0.55f),
                    modifier = Modifier.height(26.dp).padding(horizontal = 2.dp)
                )
                railTools.forEach { tool ->
                    val meta = toolMetaMap.getValue(tool)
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
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelectTool(tool) }
                            .testTag("rail_tool_${tool.name}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) palette.accent else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = meta.label,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                VerticalDivider(
                    color = palette.border.copy(alpha = 0.55f),
                    modifier = Modifier.height(26.dp).padding(horizontal = 2.dp)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onOpenAllTools() }
                        .testTag("rail_open_toolbar_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.card.copy(alpha = 0.75f))
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    ) {
                        Icon(
                            imageVector = iconPack.add,
                            contentDescription = strings.sideDrawerAll,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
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
                        .then(dragModifier)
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

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable {
                            localHorizontal = true
                            onOrientationChange(true)
                        }
                        .testTag("floating_rail_orientation_btn")
                ) {
                    Icon(
                        imageVector = iconPack.swap,
                        contentDescription = strings.drawRailRotateDesc,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                HorizontalDivider(
                    color = palette.border.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )

                railTools.forEach { tool ->
                    val meta = toolMetaMap.getValue(tool)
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
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelectTool(tool) }
                            .testTag("rail_tool_${tool.name}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) palette.accent else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = meta.label,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = palette.border.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onOpenAllTools() }
                        .testTag("rail_open_toolbar_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.card.copy(alpha = 0.75f))
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    ) {
                        Icon(
                            imageVector = iconPack.add,
                            contentDescription = strings.sideDrawerAll,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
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
    onCycleStrokeWidth: () -> Unit = {},
    onToggleDirectDrawMode: () -> Unit = {},
    onToggleAngleSnap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val toolMetaMap = rememberDrawingToolMetaMap(strings)
    var selectedCategory by remember { mutableStateOf(ToolbarToolCategory.FAVORITES) }
    var showManualColorPicker by remember { mutableStateOf(false) }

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
                            val meta = toolMetaMap[tool] ?: drawingToolUiMeta(tool, strings)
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
                            Icon(iconPack.add, contentDescription = strings.sideDrawerAll, tint = palette.accent, modifier = Modifier.size(16.dp))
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
                                        iconPack.check,
                                        contentDescription = null,
                                        tint = if (swatchColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        ManualColorWheelToggle(
                            isExpanded = showManualColorPicker,
                            isCustomSelected = drawingColorHex !in DrawingColors.palette,
                            selectedHex = drawingColorHex,
                            testTagPrefix = "drawing_toolbar_color",
                            size = 24.dp,
                            onClick = { showManualColorPicker = !showManualColorPicker }
                        )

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
                                .background(if (lockAllDrawings) palette.warning.copy(alpha = 0.22f) else palette.card)
                                .border(1.dp, if (lockAllDrawings) palette.warning else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onToggleLockAll() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (lockAllDrawings) iconPack.lock else iconPack.unlock,
                                contentDescription = if (lockAllDrawings) strings.drawUnlockAllDesc else strings.drawLockAllDesc,
                                tint = if (lockAllDrawings) palette.warning else palette.textSecondary,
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
                                if (hideAllDrawings) iconPack.hidden else iconPack.visible,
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
                                iconPack.undo,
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
                                iconPack.redo,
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
                                Icon(iconPack.delete, contentDescription = strings.drawDeleteSelected, tint = palette.bear, modifier = Modifier.size(13.dp))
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

                    AnimatedVisibility(
                        visible = showManualColorPicker,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InlineColorPickerPanel(
                            selectedHex = drawingColorHex,
                            testTagPrefix = "drawing_toolbar_color",
                            onColorSelected = onSelectColor,
                            onClose = { showManualColorPicker = false }
                        )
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
                            imageVector = if (isExpanded) iconPack.close else iconPack.drawTool,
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
                        Icon(iconPack.hidden, contentDescription = strings.drawShowAllDesc, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.drawHiddenBadge, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (lockAllDrawings && drawingCount > 0 && !isExpanded) {
                Surface(
                    color = palette.warning.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .testTag("quick_unlock_all_pill")
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.warning, RoundedCornerShape(10.dp))
                        .clickable { onToggleLockAll() }
                ) {
                    Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                        Icon(iconPack.lock, contentDescription = strings.drawUnlockAllDesc, tint = palette.warning, modifier = Modifier.size(14.dp))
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
                        Icon(iconPack.undo, contentDescription = strings.drawUndo, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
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
                        Icon(iconPack.redo, contentDescription = strings.drawRedo, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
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
    magnetMode: MagnetMode = if (magnetEnabled) MagnetMode.STRONG else MagnetMode.OFF,
    onCycleMagnetMode: () -> Unit = onToggleMagnet,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val meta = drawingToolUiMeta(activeTool, strings)
    val hint = when {
        activeTool.isFreehand -> strings.drawBrushHint
        activeTool.isSinglePoint -> strings.drawSingleTapHint
        activeTool.isVariablePolyline -> strings.drawStepPolylineHint
        activeTool.isMultiVertexPattern -> "${strings.drawStepPatternHintPrefix} $draftStep/${activeTool.requiredPoints}"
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .testTag("banner_magnet_mode_chip")
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (magnetMode.isEnabled) palette.accentDim else palette.card)
                    .border(1.dp, if (magnetMode.isEnabled) palette.accent else palette.border, RoundedCornerShape(10.dp))
                    .clickable { onCycleMagnetMode() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(
                    Icons.Rounded.MyLocation,
                    contentDescription = strings.crosshairMagnetLabel,
                    tint = if (magnetMode.isEnabled) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = when (magnetMode) {
                        MagnetMode.OFF -> "OFF"
                        MagnetMode.WEAK -> "~"
                        MagnetMode.STRONG -> "+"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (magnetMode.isEnabled) palette.accent else palette.textSecondary,
                    fontWeight = FontWeight.Bold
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
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("banner_cancel_drawing_button")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.bear.copy(alpha = 0.16f))
                    .clickable { onCancel() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Icon(LocalIconPack.current.close, contentDescription = "Cancel drawing", tint = palette.bear, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    onToggleHidden: () -> Unit = {},
    onCreateDrawingAlert: () -> Unit = {},
    onCreateTargetAlert: (conditionType: String, price: Double) -> Unit = { _, _ -> },
    onCycleRiskPercent: () -> Unit = {},
    onToggleExtendRight: () -> Unit = {},
    onToggleTimeframeScope: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
    onUpdateStyleConfig: (DrawingStyleConfig) -> Unit = {},
    onSaveDefaultPosColors: ((profitHex: Long, lossHex: Long, entryHex: Long) -> Unit)? = null,
    onPrimaryBarHeightChanged: ((Int) -> Unit)? = null,
    containerWidthPx: Int = 0,
    containerHeightPx: Int = 0,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val style = DrawingLineStyle.fromName(drawing.lineStyle)
    val styleCfg = remember(drawing.styleConfigJson) { DrawingStyleConfig.fromJson(drawing.styleConfigJson) }
    val tfScopeTags = remember(drawing.timeframeVisibilityJson) {
        DrawingJsonCodec.decodeTimeframeVisibility(drawing.timeframeVisibilityJson)
    }
    val tool = DrawingToolType.fromName(drawing.toolType)
    val meta = drawingToolUiMeta(tool, strings)
    val effectivelyLocked = drawing.isLocked || globalLocked
    val isPositionTool = tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION

    var showColorPanel by remember(drawing.id) { mutableStateOf(false) }
    var showMoreMenu by remember(drawing.id) { mutableStateOf(false) }
    var showManualColorPicker by remember(drawing.id) { mutableStateOf(false) }
    val density = LocalDensity.current
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var pillSize by remember { mutableStateOf(IntSize.Zero) }

    val padLeftPx = with(density) { 10.dp.toPx() }
    val padRightPx = with(density) { 72.dp.toPx() }
    val padTopPx = with(density) { 56.dp.toPx() }
    val padBottomPx = with(density) { 72.dp.toPx() }
    val minDragX = if (containerWidthPx > 0) {
        -((containerWidthPx - padLeftPx - padRightPx - pillSize.width) / 2f).coerceAtLeast(0f)
    } else with(density) { -120.dp.toPx() }
    val maxDragX = if (containerWidthPx > 0) {
        (((containerWidthPx - padLeftPx - padRightPx - pillSize.width) / 2f).coerceAtLeast(0f) + with(density) { 48.dp.toPx() })
    } else with(density) { 120.dp.toPx() }
    val minDragY = if (containerHeightPx > 0) {
        -(containerHeightPx - padTopPx - padBottomPx - pillSize.height).coerceAtLeast(0f)
    } else with(density) { -320.dp.toPx() }
    val maxDragY = with(density) { 56.dp.toPx() }

    LaunchedEffect(minDragX, maxDragX, minDragY, maxDragY) {
        dragOffsetX = dragOffsetX.coerceIn(minDragX, maxDragX)
        dragOffsetY = dragOffsetY.coerceIn(minDragY, maxDragY)
    }

    val openPopoverBelow = dragOffsetY < with(density) { -120.dp.toPx() }

    val metricSummary = remember(drawing, styleCfg, tool, minTick) {
        when (tool) {
            DrawingToolType.LONG_POSITION, DrawingToolType.SHORT_POSITION -> {
                val isLong = tool == DrawingToolType.LONG_POSITION
                val (sl, tp) = DrawingMath.computeLongShortTargets(isLong, drawing.price1, drawing.price2, drawing.price3, minTick)
                val rm = DrawingMath.computePositionRiskMetrics(
                    isLong = isLong,
                    entry = drawing.price1,
                    price2 = drawing.price2,
                    price3 = drawing.price3,
                    minTick = minTick,
                    accountSize = styleCfg.accountSize,
                    riskPercent = styleCfg.riskPercent
                )
                val qtyStr = DrawingMath.formatCompactQty(rm.qty)
                val parts = mutableListOf<String>()
                if (!styleCfg.showLabels) {
                    parts.add(if (isLong) "LONG" else "SHORT")
                } else {
                    if (styleCfg.showPosSideOutcome && styleCfg.showPosRatio) {
                        parts.add("${if (isLong) "LONG" else "SHORT"} ${DrawingMath.formatRR(drawing.price1, sl, tp)}")
                    } else {
                        if (styleCfg.showPosSideOutcome) parts.add(if (isLong) "LONG" else "SHORT")
                        if (styleCfg.showPosRatio) parts.add("R:R ${DrawingMath.formatRR(drawing.price1, sl, tp)}")
                    }
                    if (styleCfg.showPosQty) {
                        parts.add("${strings.drawPositionQtyLabel} $qtyStr (-$${rm.riskUsd.roundToInt()} / +$${rm.rewardUsd.roundToInt()})")
                    }
                }
                parts.joinToString(" · ").ifBlank { if (isLong) "LONG" else "SHORT" }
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

    val themeBullHex = palette.bull.toArgb().toLong() and 0xFFFFFFFFL
    val themeBearHex = palette.bear.toArgb().toLong() and 0xFFFFFFFFL
    val resolvedProfitHex = styleCfg.posProfitColorHex ?: themeBullHex
    val resolvedLossHex = styleCfg.posLossColorHex ?: themeBearHex

    val supportsLineAlert = drawing.paneId == "main" && (
        tool == DrawingToolType.TREND_LINE ||
            tool == DrawingToolType.RAY ||
            tool == DrawingToolType.EXTENDED_LINE ||
            tool == DrawingToolType.INFO_LINE ||
            tool == DrawingToolType.TREND_ANGLE ||
            tool == DrawingToolType.ARROW_LINE ||
            tool == DrawingToolType.HORIZONTAL_RAY ||
            tool == DrawingToolType.PARALLEL_CHANNEL
        )

    @Composable
    fun SummaryPill() {
        if (metricSummary.isNotBlank() || drawing.paneId != "main") {
            Surface(
                color = palette.surface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(1.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    if (metricSummary.isNotBlank()) {
                        Text(
                            text = metricSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (effectivelyLocked) palette.warning else palette.accent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.testTag("quick_edit_metric_summary")
                        )
                    }
                    if (drawing.paneId != "main") {
                        Text(
                            text = "${strings.paneSubLabel}: ${drawing.paneId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun PopoversBlock() {
        AnimatedVisibility(
            visible = showColorPanel,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag("quick_edit_color_panel")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.drawColorAndStyleTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showColorPanel = false },
                            modifier = Modifier.testTag("quick_edit_color_panel_close")
                        ) {
                            Icon(iconPack.close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    if (isPositionTool) {
                        PositionColorsEditor(
                            profitColorHex = styleCfg.posProfitColorHex,
                            lossColorHex = styleCfg.posLossColorHex,
                            entryColorHex = styleCfg.posEntryColorHex,
                            testTagPrefix = "quick_edit_pos_color",
                            onColorsChanged = { p, l, e ->
                                onUpdateStyleConfig(
                                    styleCfg.copy(
                                        posProfitColorHex = p,
                                        posLossColorHex = l,
                                        posEntryColorHex = e
                                    )
                                )
                            },
                            onSaveAsDefault = onSaveDefaultPosColors,
                            compact = true
                        )
                    } else {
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
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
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
                                            iconPack.check,
                                            contentDescription = null,
                                            tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            ManualColorWheelToggle(
                                isExpanded = showManualColorPicker,
                                isCustomSelected = drawing.colorHex !in DrawingColors.palette,
                                selectedHex = drawing.colorHex,
                                testTagPrefix = "quick_edit_color",
                                size = 26.dp,
                                onClick = { showManualColorPicker = !showManualColorPicker }
                            )
                        }

                        AnimatedVisibility(
                            visible = showManualColorPicker,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            InlineColorPickerPanel(
                                selectedHex = drawing.colorHex,
                                testTagPrefix = "quick_edit_color",
                                onColorSelected = onChangeColor,
                                onClose = { showManualColorPicker = false }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("quick_edit_style_button")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { onCycleLineStyle() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${strings.drawLineStyleLabel}: " + when (style) {
                                    DrawingLineStyle.SOLID -> "━━"
                                    DrawingLineStyle.DASHED -> "╌╌"
                                    DrawingLineStyle.DOTTED -> "···"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("quick_edit_stroke_button")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { onCycleStrokeWidth() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${strings.drawStrokeWidthLabel}: ${drawing.strokeWidth.toInt()}px",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showMoreMenu,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .heightIn(max = 280.dp)
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag("quick_edit_more_menu")
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(meta.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = meta.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("quick_edit_close_button")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                    .clickable { onDismissSelection() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.drawDeselectDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { showMoreMenu = false },
                                modifier = Modifier.testTag("quick_edit_more_menu_close")
                            ) {
                                Icon(iconPack.close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Templates
                        QuickMenuActionChip(
                            icon = Icons.Rounded.DashboardCustomize,
                            label = strings.drawTemplatesBtn,
                            isActive = false,
                            activeColor = palette.accent,
                            tag = "quick_edit_templates_button",
                            onClick = {
                                showMoreMenu = false
                                onOpenTemplates()
                            }
                        )

                        // Edit text / note (T)
                        QuickMenuActionChip(
                            icon = Icons.Rounded.TextFields,
                            label = strings.drawEditLabel,
                            isActive = false,
                            activeColor = palette.accent,
                            tag = "quick_edit_label_button",
                            onClick = {
                                showMoreMenu = false
                                onEditLabel()
                            }
                        )

                        // Exact coordinates
                        if (!tool.isFreehand && tool != DrawingToolType.VERTICAL_LINE && !effectivelyLocked) {
                            QuickMenuActionChip(
                                icon = iconPack.settings,
                                label = strings.drawCoordsBtn,
                                isActive = false,
                                activeColor = palette.accent,
                                tag = "quick_edit_coords_button",
                                onClick = {
                                    showMoreMenu = false
                                    onEditCoords()
                                }
                            )
                        }

                        // 1-tap Alert at drawing level
                        if (drawing.paneId == "main" && tool != DrawingToolType.VERTICAL_LINE && tool != DrawingToolType.DATE_RANGE) {
                            QuickMenuActionChip(
                                icon = iconPack.alerts,
                                label = strings.drawAddAlertHere,
                                isActive = false,
                                activeColor = palette.warning,
                                tag = "quick_edit_alert_button",
                                onClick = {
                                    showMoreMenu = false
                                    onCreateAlertAtDrawing(drawing.price1)
                                }
                            )
                        }

                        // Lock / Unlock
                        QuickMenuActionChip(
                            icon = if (drawing.isLocked) iconPack.lock else iconPack.unlock,
                            label = if (drawing.isLocked) strings.drawUnlock else strings.drawLock,
                            isActive = drawing.isLocked,
                            activeColor = palette.warning,
                            tag = "quick_edit_lock_button",
                            onClick = onToggleLock
                        )

                        // Delete
                        QuickMenuActionChip(
                            icon = iconPack.delete,
                            label = strings.drawDeleteSelected,
                            isActive = true,
                            activeColor = palette.bear,
                            tag = "quick_edit_delete_button",
                            onClick = onDelete
                        )

                        // Hide / Show drawing
                        QuickMenuActionChip(
                            icon = if (styleCfg.isHidden) iconPack.hidden else iconPack.visible,
                            label = if (styleCfg.isHidden) strings.drawShowDrawing else strings.drawHideDrawing,
                            isActive = styleCfg.isHidden,
                            activeColor = palette.accent,
                            tag = "quick_edit_hide_button",
                            onClick = onToggleHidden
                        )

                        // Duplicate
                        QuickMenuActionChip(
                            icon = iconPack.copy,
                            label = strings.drawDuplicate,
                            isActive = false,
                            activeColor = palette.accent,
                            tag = "quick_edit_duplicate_button",
                            onClick = onDuplicate
                        )

                        // Timeframe Scope
                        val tfScoped = tfScopeTags.isNotEmpty()
                        QuickMenuActionChip(
                            icon = Icons.Rounded.Schedule,
                            label = if (tfScoped) tfScopeTags.joinToString(",") else strings.drawTfScopeShort,
                            isActive = tfScoped,
                            activeColor = palette.accent,
                            tag = "quick_edit_tf_scope_button",
                            onClick = onToggleTimeframeScope
                        )

                        // Extend Right
                        if (DrawingMath.supportsExtendRightQuickToggle(tool)) {
                            QuickMenuActionChip(
                                icon = Icons.AutoMirrored.Rounded.TrendingFlat,
                                label = strings.drawExtendRightShort,
                                isActive = styleCfg.extendRight,
                                activeColor = palette.accent,
                                tag = "quick_edit_extend_right_button",
                                onClick = onToggleExtendRight
                            )
                        }

                        // Line alert
                        if (supportsLineAlert) {
                            QuickMenuActionChip(
                                icon = iconPack.alerts,
                                label = strings.drawAddLineAlert,
                                isActive = true,
                                activeColor = palette.accent,
                                tag = "quick_edit_trend_alert_button",
                                onClick = onCreateDrawingAlert
                            )
                        }

                        // Position-specific controls (TP/SL alerts, Risk %, Ratio-only, Stat toggles)
                        if (drawing.paneId == "main" && isPositionTool) {
                            val isLongPos = tool == DrawingToolType.LONG_POSITION
                            val (slTarget, tpTarget) = DrawingMath.computeLongShortTargets(
                                isLongPos,
                                drawing.price1,
                                drawing.price2,
                                drawing.price3,
                                minTick
                            )
                            val tpCond = if (tpTarget >= drawing.price1) "PRICE_ABOVE" else "PRICE_BELOW"
                            val slCond = if (slTarget <= drawing.price1) "PRICE_BELOW" else "PRICE_ABOVE"

                            QuickMenuActionChip(
                                icon = iconPack.alerts,
                                label = strings.drawTpAlertShort,
                                isActive = true,
                                activeColor = palette.bull,
                                tag = "quick_edit_tp_alert_button",
                                onClick = { onCreateTargetAlert(tpCond, tpTarget) }
                            )
                            QuickMenuActionChip(
                                icon = iconPack.alerts,
                                label = strings.drawSlAlertShort,
                                isActive = true,
                                activeColor = palette.bear,
                                tag = "quick_edit_sl_alert_button",
                                onClick = { onCreateTargetAlert(slCond, slTarget) }
                            )
                        }

                        if (isPositionTool) {
                            val riskText = String.format(Locale.US, "%.1f", styleCfg.riskPercent).trimEnd('0').trimEnd('.')
                            QuickMenuActionChip(
                                icon = iconPack.tune,
                                label = "${riskText}%",
                                isActive = true,
                                activeColor = palette.accent,
                                tag = "quick_edit_risk_pct_button",
                                onClick = onCycleRiskPercent
                            )
                            QuickMenuActionChip(
                                icon = Icons.Rounded.Insights,
                                label = strings.drawPosStatRatioOnly,
                                isActive = styleCfg.isPositionRatioOnly,
                                activeColor = palette.accent,
                                tag = "quick_edit_pos_ratio_only",
                                onClick = {
                                    val next = if (styleCfg.isPositionRatioOnly) {
                                        styleCfg.copy(
                                            showLabels = true,
                                            showPosRatio = true,
                                            showPosSideOutcome = true,
                                            showPosQty = true,
                                            showPosTargets = true
                                        )
                                    } else {
                                        styleCfg.copy(
                                            showLabels = true,
                                            showPosRatio = true,
                                            showPosSideOutcome = false,
                                            showPosQty = false,
                                            showPosTargets = false
                                        )
                                    }
                                    onUpdateStyleConfig(next)
                                }
                            )
                            QuickMenuActionChip(
                                icon = null,
                                label = strings.drawPosStatSide,
                                isActive = styleCfg.showLabels && styleCfg.showPosSideOutcome,
                                activeColor = palette.accent,
                                tag = "quick_edit_pos_stat_side",
                                onClick = {
                                    onUpdateStyleConfig(
                                        styleCfg.copy(showLabels = true, showPosSideOutcome = !styleCfg.showPosSideOutcome)
                                    )
                                }
                            )
                            QuickMenuActionChip(
                                icon = null,
                                label = strings.drawPosStatQty,
                                isActive = styleCfg.showLabels && styleCfg.showPosQty,
                                activeColor = palette.accent,
                                tag = "quick_edit_pos_stat_qty",
                                onClick = {
                                    onUpdateStyleConfig(
                                        styleCfg.copy(showLabels = true, showPosQty = !styleCfg.showPosQty)
                                    )
                                }
                            )
                            QuickMenuActionChip(
                                icon = null,
                                label = strings.drawPosStatTargets,
                                isActive = styleCfg.showLabels && styleCfg.showPosTargets,
                                activeColor = palette.accent,
                                tag = "quick_edit_pos_stat_targets",
                                onClick = {
                                    onUpdateStyleConfig(
                                        styleCfg.copy(showLabels = true, showPosTargets = !styleCfg.showPosTargets)
                                    )
                                }
                            )
                        }
                    }

                    if (!effectivelyLocked) {
                        HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = strings.drawNudgeGroupLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            listOf(
                                Triple(iconPack.chevronUp, strings.drawNudgeUp, 0 to 1),
                                Triple(iconPack.chevronDown, strings.drawNudgeDown, 0 to -1),
                                Triple(iconPack.prevArrow, strings.drawNudgeLeft, -1 to 0),
                                Triple(iconPack.nextArrow, strings.drawNudgeRight, 1 to 0)
                            ).forEach { (icon, desc, delta) ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .testTag("nudge_${delta.first}_${delta.second}")
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .clickable { onNudge(delta.first, delta.second) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(icon, contentDescription = desc, tint = palette.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
            .testTag("drawing_quick_edit_bar")
    ) {
        if (!openPopoverBelow) {
            PopoversBlock()
            SummaryPill()
        }

        // Minimalist floating draggable pill: drag grip + drawing name + color selector
        val pillDisplayName = remember(drawing.labelText, meta.label) {
            DrawingMath.extractDisplayLabel(drawing.labelText).ifBlank { meta.label }
        }
        Surface(
            color = palette.surface.copy(alpha = 0.96f),
            shape = CircleShape,
            tonalElevation = 8.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .onSizeChanged {
                    pillSize = it
                    onPrimaryBarHeightChanged?.invoke(it.height)
                }
                .border(
                    width = 1.dp,
                    color = if (effectivelyLocked) palette.warning else palette.border.copy(alpha = 0.95f),
                    shape = CircleShape
                )
                .testTag("quick_edit_compact_row")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                // Drag handle (double-tap resets position)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("quick_edit_drag_handle")
                        .width(48.dp)
                        .height(48.dp)
                        .pointerInput(minDragX, maxDragX, minDragY, maxDragY) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(minDragX, maxDragX)
                                dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(minDragY, maxDragY)
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                }
                            )
                        }
                ) {
                    Icon(
                        Icons.Rounded.DragIndicator,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Drawing name (tap to open secondary options popover)
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .clickable {
                            val next = !showMoreMenu
                            showMoreMenu = next
                            if (next) showColorPanel = false
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("quick_edit_more_button")
                ) {
                    Text(
                        text = pillDisplayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (effectivelyLocked) palette.warning else palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Color choice swatch trigger
                IconButton(
                    onClick = {
                        val next = !showColorPanel
                        showColorPanel = next
                        if (next) showMoreMenu = false
                    },
                    modifier = Modifier.testTag("quick_edit_color_button")
                ) {
                    if (isPositionTool) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (showColorPanel) palette.accentDim else Color.Transparent)
                                .border(
                                    width = if (showColorPanel) 1.5.dp else 1.dp,
                                    color = if (showColorPanel) palette.accent else palette.border,
                                    shape = CircleShape
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(resolvedProfitHex))
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(resolvedLossHex))
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(drawing.colorHex))
                                .border(
                                    width = if (showColorPanel) 2.dp else 1.5.dp,
                                    color = if (showColorPanel) palette.accent else palette.textPrimary.copy(alpha = 0.75f),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }

        if (openPopoverBelow) {
            SummaryPill()
            PopoversBlock()
        }
    }
}

@Composable
private fun QuickMenuActionChip(
    icon: ImageVector?,
    label: String,
    isActive: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val palette = LocalDegenColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .testTag(tag)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) activeColor.copy(alpha = 0.16f) else palette.card)
            .border(
                width = 1.dp,
                color = if (isActive) activeColor.copy(alpha = 0.7f) else palette.border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (isActive) activeColor else palette.textSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) activeColor else palette.textPrimary,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private data class EditableCoordVertex(
    val label: String,
    val priceText: String,
    val timeText: String,
    val barText: String,
    val fallbackTimeMs: Long
)

@Composable
fun DrawingCoordinatesDialog(
    drawing: ChartDrawingEntity,
    minTick: Double,
    onConfirm: (p1: Double, p2: Double?, p3: Double?) -> Unit = { _, _, _ -> },
    candles: List<Candle> = emptyList(),
    timeframeMs: Long = 300_000L,
    maxZOrder: Int = 10,
    onConfirmFull: (
        points: List<Pair<Long, Double>>?,
        timeMs1: Long,
        price1: Double,
        timeMs2: Long,
        price2: Double,
        timeMs3: Long,
        price3: Double,
        zOrder: Int,
        tfVisibility: List<String>,
        styleConfig: DrawingStyleConfig
    ) -> Unit = { _, _, p1, _, p2, _, p3, _, _, _ ->
        onConfirm(p1, p2, p3)
    },
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val tool = DrawingToolType.fromName(drawing.toolType)
    val meta = drawingToolUiMeta(tool, strings)
    val isLongOrShort = tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION
    val isChannelOffsetTool = tool.supportsOffsetParallelChannel
    val hasThirdPrice = isLongOrShort || tool.supportsThirdHandle
    val isMultiVertex = tool.isMultiVertexPattern || tool.isVariablePolyline

    val timeFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    }

    fun formatTs(ms: Long): String {
        val safe = if (ms > 0L) ms else candles.lastOrNull()?.openTimeMs ?: System.currentTimeMillis()
        return timeFormatter.format(Date(safe))
    }

    fun formatBar(ms: Long): String {
        if (candles.isEmpty() || ms <= 0L) return "0"
        return DrawingMath.timeToBarFloat(candles, ms, timeframeMs).roundToInt().toString()
    }

    fun parseTs(text: String, barText: String, fallback: Long): Long {
        val parsedDate = runCatching {
            timeFormatter.isLenient = false
            timeFormatter.parse(text.trim())?.time
        }.getOrNull()
        if (parsedDate != null) return parsedDate
        val barNum = barText.trim().toFloatOrNull()
        if (barNum != null && candles.isNotEmpty()) {
            return DrawingMath.barFloatToTime(candles, barNum, timeframeMs)
        }
        return fallback
    }

    val initialVertices = remember(drawing.id, drawing.timeMs1, drawing.price1, drawing.timeMs2, drawing.price2, drawing.timeMs3, drawing.price3, drawing.pointsJson) {
        if (isMultiVertex) {
            val stored = DrawingMath.resolveStoredVertices(drawing).ifEmpty {
                listOf(drawing.timeMs1 to drawing.price1, drawing.timeMs2 to drawing.price2)
            }
            val labels = DrawingMath.vertexLabelsForTool(tool, stored.size)
            stored.mapIndexed { idx, (t, p) ->
                EditableCoordVertex(
                    label = labels.getOrElse(idx) { "P${idx + 1}" },
                    priceText = PineTechnicalLib.formatPrice(p, minTick).replace(",", ""),
                    timeText = formatTs(t),
                    barText = formatBar(t),
                    fallbackTimeMs = t
                )
            }
        } else {
            val (initSl, initTp) = if (isLongOrShort) {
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
            val initThirdPrice = when {
                isLongOrShort -> initSl
                isChannelOffsetTool -> drawing.price1 + DrawingMath.computeChannelDeltaPrice(drawing.price1, drawing.price2, drawing.price3)
                tool.supportsFreeTimeThirdAnchor -> if (drawing.price3 != 0.0) drawing.price3 else drawing.price1
                else -> drawing.price3
            }
            val initSecondPrice = if (isLongOrShort) initTp else drawing.price2
            val initThirdTime = when {
                drawing.timeMs3 > 0L -> drawing.timeMs3
                drawing.timeMs2 > 0L -> drawing.timeMs2
                else -> drawing.timeMs1
            }
            buildList {
                add(
                    EditableCoordVertex(
                        label = if (isLongOrShort) strings.drawEntryPrice else strings.drawPrice1Label,
                        priceText = PineTechnicalLib.formatPrice(drawing.price1, minTick).replace(",", ""),
                        timeText = formatTs(drawing.timeMs1),
                        barText = formatBar(drawing.timeMs1),
                        fallbackTimeMs = drawing.timeMs1
                    )
                )
                if (!tool.isSinglePoint || isLongOrShort) {
                    val t2 = if (drawing.timeMs2 > 0L) drawing.timeMs2 else drawing.timeMs1
                    add(
                        EditableCoordVertex(
                            label = if (isLongOrShort) strings.drawTakeProfitPrice else strings.drawPrice2Label,
                            priceText = PineTechnicalLib.formatPrice(initSecondPrice, minTick).replace(",", ""),
                            timeText = formatTs(t2),
                            barText = formatBar(t2),
                            fallbackTimeMs = t2
                        )
                    )
                }
                if (hasThirdPrice) {
                    val p3Label = when {
                        isLongOrShort -> strings.drawStopLossPrice
                        isChannelOffsetTool -> strings.drawChannelPrice3
                        else -> strings.drawPrice3Label
                    }
                    add(
                        EditableCoordVertex(
                            label = p3Label,
                            priceText = PineTechnicalLib.formatPrice(initThirdPrice, minTick).replace(",", ""),
                            timeText = formatTs(initThirdTime),
                            barText = formatBar(initThirdTime),
                            fallbackTimeMs = initThirdTime
                        )
                    )
                }
            }
        }
    }

    var vertices by remember(drawing.id) { mutableStateOf(initialVertices) }
    var zOrderVal by remember(drawing.id) { mutableIntStateOf(drawing.zOrder) }
    var tfVisibility by remember(drawing.id) {
        mutableStateOf(DrawingJsonCodec.decodeTimeframeVisibility(drawing.timeframeVisibilityJson))
    }
    var styleConfig by remember(drawing.id) {
        mutableStateOf(DrawingStyleConfig.fromJson(drawing.styleConfigJson))
    }
    var accountSizeText by remember(drawing.id) {
        mutableStateOf(String.format(Locale.US, "%.0f", styleConfig.accountSize))
    }
    var riskPctText by remember(drawing.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", styleConfig.riskPercent).trimEnd('0').trimEnd('.'))
    }

    val parsedPrices = vertices.map { it.priceText.trim().replace(",", ".").toDoubleOrNull() }
    val allPricesValid = parsedPrices.isNotEmpty() && parsedPrices.all { it != null }

    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(32f)
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(min = 300.dp, max = 460.dp)
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .testTag("drawing_coordinates_dialog")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(meta.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${strings.drawCoordsTitle} · ${meta.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(LocalIconPack.current.close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 390.dp)
                        .testTag("coords_scroll_container"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(vertices, key = { idx, _ -> "coord_vertex_$idx" }) { idx, row ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = row.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = row.priceText,
                                onValueChange = { next ->
                                    vertices = vertices.toMutableList().also { list ->
                                        list[idx] = row.copy(priceText = next)
                                    }
                                },
                                label = { Text(strings.drawVertexPriceLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.border,
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("coords_price_$idx")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = row.timeText,
                                    onValueChange = { next ->
                                        val parsed = runCatching {
                                            timeFormatter.isLenient = false
                                            timeFormatter.parse(next.trim())?.time
                                        }.getOrNull()
                                        vertices = vertices.toMutableList().also { list ->
                                            list[idx] = row.copy(
                                                timeText = next,
                                                barText = if (parsed != null && candles.isNotEmpty()) formatBar(parsed) else row.barText
                                            )
                                        }
                                    },
                                    label = { Text(strings.drawVertexTimeLabel) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.border,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1.65f)
                                        .testTag("coords_time_$idx")
                                )
                                OutlinedTextField(
                                    value = row.barText,
                                    onValueChange = { next ->
                                        val barF = next.trim().toFloatOrNull()
                                        val syncedTime = if (barF != null && candles.isNotEmpty()) {
                                            formatTs(DrawingMath.barFloatToTime(candles, barF, timeframeMs))
                                        } else row.timeText
                                        vertices = vertices.toMutableList().also { list ->
                                            list[idx] = row.copy(barText = next, timeText = syncedTime)
                                        }
                                    },
                                    label = { Text(strings.drawVertexBarLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.border,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("coords_bar_$idx")
                                )
                            }
                        }
                    }

                    if (isLongOrShort && parsedPrices.size >= 3) {
                        val p1v = parsedPrices[0]
                        val p2v = parsedPrices[1]
                        val p3v = parsedPrices[2]
                        if (p1v != null && p2v != null && p3v != null) {
                            item(key = "coords_rr") {
                                val rm = DrawingMath.computePositionRiskMetrics(
                                    isLong = tool == DrawingToolType.LONG_POSITION,
                                    entry = p1v,
                                    price2 = p2v,
                                    price3 = p3v,
                                    minTick = minTick,
                                    accountSize = styleConfig.accountSize,
                                    riskPercent = styleConfig.riskPercent
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "R:R ${DrawingMath.formatRR(p1v, p3v, p2v)} · ${strings.drawPositionQtyLabel} ${DrawingMath.formatCompactQty(rm.qty)} · -$${rm.riskUsd.roundToInt()} / +$${rm.rewardUsd.roundToInt()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("coords_position_preview")
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = accountSizeText,
                                            onValueChange = { next ->
                                                accountSizeText = next
                                                val parsed = next.trim().replace(",", ".").toDoubleOrNull()
                                                if (parsed != null && parsed.isFinite() && parsed > 0.0) {
                                                    styleConfig = styleConfig.copy(accountSize = parsed)
                                                }
                                            },
                                            label = { Text(strings.drawAccountSizeLabel) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.accent,
                                                unfocusedBorderColor = palette.border,
                                                focusedTextColor = palette.textPrimary,
                                                unfocusedTextColor = palette.textPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("coords_account_size_input")
                                        )
                                        OutlinedTextField(
                                            value = riskPctText,
                                            onValueChange = { next ->
                                                riskPctText = next
                                                val parsed = next.trim().replace(",", ".").toDoubleOrNull()
                                                if (parsed != null && parsed.isFinite() && parsed > 0.0) {
                                                    styleConfig = styleConfig.copy(riskPercent = parsed.coerceIn(0.01, 100.0))
                                                }
                                            },
                                            label = { Text(strings.drawRiskPercentLabel) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.accent,
                                                unfocusedBorderColor = palette.border,
                                                focusedTextColor = palette.textPrimary,
                                                unfocusedTextColor = palette.textPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .testTag("coords_risk_pct_input")
                                        )
                                    }
                                    Text(
                                        text = strings.drawPosStatsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        FilterChip(
                                            selected = styleConfig.isPositionRatioOnly,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosRatio = true,
                                                    showPosSideOutcome = false,
                                                    showPosQty = false,
                                                    showPosTargets = false
                                                )
                                            },
                                            label = { Text(strings.drawPosStatRatioOnly, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_ratio_only")
                                        )
                                        FilterChip(
                                            selected = styleConfig.showLabels && styleConfig.showPosRatio && styleConfig.showPosSideOutcome && styleConfig.showPosQty && styleConfig.showPosTargets,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosRatio = true,
                                                    showPosSideOutcome = true,
                                                    showPosQty = true,
                                                    showPosTargets = true
                                                )
                                            },
                                            label = { Text(strings.drawPosStatAll, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_all")
                                        )
                                        FilterChip(
                                            selected = styleConfig.showLabels && styleConfig.showPosRatio,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosRatio = !styleConfig.showPosRatio
                                                )
                                            },
                                            label = { Text(strings.drawPosStatRatio, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_stat_ratio")
                                        )
                                        FilterChip(
                                            selected = styleConfig.showLabels && styleConfig.showPosSideOutcome,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosSideOutcome = !styleConfig.showPosSideOutcome
                                                )
                                            },
                                            label = { Text(strings.drawPosStatSide, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_stat_side")
                                        )
                                        FilterChip(
                                            selected = styleConfig.showLabels && styleConfig.showPosQty,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosQty = !styleConfig.showPosQty
                                                )
                                            },
                                            label = { Text(strings.drawPosStatQty, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_stat_qty")
                                        )
                                        FilterChip(
                                            selected = styleConfig.showLabels && styleConfig.showPosTargets,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    showLabels = true,
                                                    showPosTargets = !styleConfig.showPosTargets
                                                )
                                            },
                                            label = { Text(strings.drawPosStatTargets, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_pos_stat_targets")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isLongOrShort) {
                        item(key = "coords_pos_colors") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = strings.drawPosColorsLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                PositionColorsEditor(
                                    profitColorHex = styleConfig.posProfitColorHex,
                                    lossColorHex = styleConfig.posLossColorHex,
                                    entryColorHex = styleConfig.posEntryColorHex,
                                    testTagPrefix = "coords_pos_color",
                                    onColorsChanged = { p, l, e ->
                                        styleConfig = styleConfig.copy(
                                            posProfitColorHex = p,
                                            posLossColorHex = l,
                                            posEntryColorHex = e
                                        )
                                    }
                                )
                            }
                        }
                    }

                    item(key = "coords_z_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = palette.border)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${strings.drawZOrderLabel}: $zOrderVal",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .testTag("coords_z_front")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .clickable { zOrderVal = maxZOrder + 1 }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Rounded.FlipToFront, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.drawLayerFrontBtn, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .testTag("coords_z_back")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .clickable { zOrderVal = -1 }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Rounded.FlipToBack, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.drawLayerBackBtn, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .testTag("coords_z_dec")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .clickable { zOrderVal -= 1 }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("-1", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .testTag("coords_z_inc")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .clickable { zOrderVal += 1 }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("+1", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item(key = "coords_tf_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.drawTfVisibilityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = tfVisibility.isEmpty(),
                                    onClick = { tfVisibility = emptyList() },
                                    label = { Text(strings.drawTfAllLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_tf_ALL")
                                )
                                listOf(
                                    "LE_15M" to strings.drawTfLe15mLabel,
                                    "LE_1H" to strings.drawTfLe1hLabel,
                                    "GE_1H" to strings.drawTfGe1hLabel,
                                    "GE_4H" to strings.drawTfGe4hLabel
                                ).forEach { (code, label) ->
                                    val sel = code in tfVisibility
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            tfVisibility = if (sel) tfVisibility - code else tfVisibility + code
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("coords_tf_$code")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "coords_style_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = styleConfig.extendLeft,
                                    onClick = { styleConfig = styleConfig.copy(extendLeft = !styleConfig.extendLeft) },
                                    label = { Text(strings.drawStyleExtendLeftLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_style_ext_left")
                                )
                                FilterChip(
                                    selected = styleConfig.extendRight,
                                    onClick = { styleConfig = styleConfig.copy(extendRight = !styleConfig.extendRight) },
                                    label = { Text(strings.drawStyleExtendRightLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_style_ext_right")
                                )
                                FilterChip(
                                    selected = styleConfig.showMidline,
                                    onClick = { styleConfig = styleConfig.copy(showMidline = !styleConfig.showMidline) },
                                    label = { Text(strings.drawStyleMidlineLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_style_midline")
                                )
                                FilterChip(
                                    selected = styleConfig.showLabels,
                                    onClick = { styleConfig = styleConfig.copy(showLabels = !styleConfig.showLabels) },
                                    label = { Text(strings.drawStyleLabelsLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_style_labels")
                                )
                                val fillPct = (styleConfig.fillAlpha * 100f).roundToInt()
                                FilterChip(
                                    selected = styleConfig.fillAlpha > 0f,
                                    onClick = {
                                        val nextAlpha = when {
                                            styleConfig.fillAlpha < 0.05f -> 0.16f
                                            styleConfig.fillAlpha < 0.25f -> 0.32f
                                            styleConfig.fillAlpha < 0.45f -> 0.50f
                                            else -> 0.0f
                                        }
                                        styleConfig = styleConfig.copy(fillAlpha = nextAlpha)
                                    },
                                    label = { Text("${strings.drawStyleFillAlphaLabel} $fillPct%", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("coords_style_fill_alpha")
                                )
                            }
                            if (tool == DrawingToolType.FIB_RETRACEMENT || tool == DrawingToolType.FIB_EXTENSION || tool == DrawingToolType.FIB_CHANNEL) {
                                Text(
                                    text = strings.drawFibPresetLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    FibRatioPreset.entries.forEach { preset ->
                                        val sel = styleConfig.customFibLevels.isEmpty() && styleConfig.fibPresetId == preset.name
                                        val lbl = if (strings.language == AppLanguage.ES) preset.labelEs else preset.labelEn
                                        FilterChip(
                                            selected = sel,
                                            onClick = {
                                                styleConfig = styleConfig.copy(
                                                    fibPresetId = preset.name,
                                                    customFibLevels = emptyList()
                                                )
                                            },
                                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("coords_fib_preset_${preset.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("coords_cancel_btn")
                    ) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = allPricesValid,
                        onClick = {
                            if (!allPricesValid) return@Button
                            val resolvedPairs = vertices.mapIndexed { idx, row ->
                                val t = parseTs(row.timeText, row.barText, row.fallbackTimeMs)
                                val p = parsedPrices[idx] ?: drawing.price1
                                t to p
                            }
                            if (isMultiVertex) {
                                val pFirst = resolvedPairs.first()
                                val pLast = resolvedPairs.last()
                                onConfirmFull(
                                    resolvedPairs,
                                    pFirst.first,
                                    pFirst.second,
                                    pLast.first,
                                    pLast.second,
                                    drawing.timeMs3,
                                    drawing.price3,
                                    zOrderVal,
                                    tfVisibility,
                                    styleConfig
                                )
                            } else {
                                val (t1, p1) = resolvedPairs.first()
                                val (t2, p2) = resolvedPairs.getOrNull(1) ?: (drawing.timeMs2 to drawing.price2)
                                val (t3, p3) = resolvedPairs.getOrNull(2) ?: (drawing.timeMs3 to drawing.price3)
                                onConfirmFull(
                                    null,
                                    t1,
                                    p1,
                                    t2,
                                    p2,
                                    t3,
                                    p3,
                                    zOrderVal,
                                    tfVisibility,
                                    styleConfig
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.testTag("coords_save_btn")
                    ) {
                        Text(strings.drawSaveCoords, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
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
    onMoveZOrder: (String, Int) -> Unit = { _, _ -> },
    indicators: List<IndicatorRenderModel> = emptyList(),
    hiddenIndicatorIds: Set<String> = emptySet(),
    subpaneOrder: List<String> = emptyList(),
    onToggleDrawingVisibility: (String) -> Unit = {},
    onToggleIndicatorVisibility: (String) -> Unit = {},
    onMoveSubpaneIndicator: (String, Int) -> Unit = { _, _ -> },
    onOpenIndicatorSettings: (String) -> Unit = {},
    onRemoveIndicator: (String) -> Unit = {},
    onExportSymbolDrawings: () -> String = { "[]" },
    onImportSymbolDrawings: (String) -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = Drawings, 2 = Indicators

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
                priceStr.contains(q, ignoreCase = true) ||
                item.paneId.contains(q, ignoreCase = true)
        }
    }

    val orderedIndicators = remember(indicators, subpaneOrder) {
        val overlays = indicators.filter { !it.hasSubpane }
        val subs = indicators.filter { it.hasSubpane }
        val orderedSubs = if (subpaneOrder.isEmpty()) subs else {
            val byId = subs.associateBy { it.scriptId }
            val head = subpaneOrder.mapNotNull { byId[it] }
            val tail = subs.filter { it.scriptId !in subpaneOrder }
            head + tail
        }
        overlays + orderedSubs
    }

    val filteredIndicators = remember(orderedIndicators, searchQuery, strings) {
        val q = searchQuery.trim()
        if (q.isEmpty()) orderedIndicators
        else orderedIndicators.filter { m ->
            val paneLabel = if (m.hasSubpane) strings.paneSubLabel else strings.paneMainLabel
            m.scriptTitle.contains(q, ignoreCase = true) || paneLabel.contains(q, ignoreCase = true)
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
                .widthIn(min = 280.dp, max = 460.dp)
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
                        text = "${strings.drawObjectsListTitle} (${drawings.size + indicators.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = iconPack.close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Category tabs: All / Drawings / Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val tabs = listOf(
                        Triple(0, "${strings.objectsTabAll} (${drawings.size + indicators.size})", "objects_tab_ALL"),
                        Triple(1, "${strings.objectsTabDrawings} (${drawings.size})", "objects_tab_DRAWINGS"),
                        Triple(2, "${strings.objectsTabIndicators} (${indicators.size})", "objects_tab_INDICATORS")
                    )
                    tabs.forEach { (idx, label, tag) ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentDim,
                                selectedLabelColor = palette.accent
                            ),
                            modifier = Modifier.testTag(tag)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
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
                            imageVector = if (hideAllDrawings) iconPack.hidden else iconPack.visible,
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
                            .background(if (lockAllDrawings) palette.warning.copy(alpha = 0.2f) else palette.card)
                            .border(1.dp, if (lockAllDrawings) palette.warning else palette.border, RoundedCornerShape(8.dp))
                            .clickable { onToggleLockAll() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (lockAllDrawings) iconPack.lock else iconPack.unlock,
                            contentDescription = null,
                            tint = if (lockAllDrawings) palette.warning else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (lockAllDrawings) strings.drawUnlockAllDesc else strings.drawLockAllDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lockAllDrawings) palette.warning else palette.textPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("object_tree_export_drawings_btn")
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable {
                                val json = onExportSymbolDrawings()
                                clipboard.setText(AnnotatedString(json))
                                onNotifyMessage(strings.backupCopiedMsg)
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = iconPack.copy,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.exportDrawingsSymbolBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("object_tree_import_drawings_btn")
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable {
                                val clip = clipboard.getText()?.text?.trim().orEmpty()
                                if (clip.isBlank()) {
                                    onNotifyMessage(strings.backupInvalidMsg)
                                } else {
                                    onImportSymbolDrawings(clip)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.importDrawingsSymbolBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                }

                if (drawings.isNotEmpty() || indicators.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.drawObjectsSearchHint, style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = {
                            Icon(iconPack.search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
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

                val showDrawings = activeTab == 0 || activeTab == 1
                val showIndicators = activeTab == 0 || activeTab == 2
                val visibleDrawingsCount = if (showDrawings) filteredDrawings.size else 0
                val visibleIndicatorsCount = if (showIndicators) filteredIndicators.size else 0

                if (visibleDrawingsCount == 0 && visibleIndicatorsCount == 0) {
                    val emptyMsg = if (activeTab == 2) strings.indObjectsEmpty else strings.drawObjectsEmpty
                    Text(emptyMsg, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                } else {
                    val objectToolMetaMap = rememberDrawingToolMetaMap(strings)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showIndicators) {
                            items(filteredIndicators, key = { "ind_${it.scriptId}" }) { model ->
                                val isHiddenInd = model.scriptId in hiddenIndicatorIds
                                val firstPlot = model.overlayPlots.firstOrNull { it.visible }
                                    ?: model.subpanePlots.firstOrNull { it.visible }
                                    ?: model.overlayPlots.firstOrNull()
                                    ?: model.subpanePlots.firstOrNull()
                                val dotColor = firstPlot?.defaultColor ?: palette.accent
                                val paneTag = if (model.hasSubpane) strings.paneSubLabel else strings.paneMainLabel
                                val plotCount = model.overlayPlots.size + model.subpanePlots.size

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("object_ind_row_${model.scriptId}")
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (isHiddenInd) palette.textMuted else dotColor)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Rounded.StackedLineChart,
                                        contentDescription = model.scriptTitle,
                                        tint = if (isHiddenInd) palette.textMuted else palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = model.scriptTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isHiddenInd) palette.textMuted else palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "$paneTag · $plotCount plots",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleIndicatorVisibility(model.scriptId) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_ind_vis_${model.scriptId}")
                                    ) {
                                        Icon(
                                            imageVector = if (isHiddenInd) iconPack.hidden else iconPack.visible,
                                            contentDescription = if (isHiddenInd) strings.drawShowDrawing else strings.drawHideDrawing,
                                            tint = if (isHiddenInd) palette.textMuted else palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (model.hasSubpane) {
                                        IconButton(
                                            onClick = { onMoveSubpaneIndicator(model.scriptId, -1) },
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("object_ind_up_${model.scriptId}")
                                        ) {
                                            Icon(
                                                imageVector = iconPack.chevronUp,
                                                contentDescription = strings.drawLayerFrontBtn,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveSubpaneIndicator(model.scriptId, 1) },
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("object_ind_down_${model.scriptId}")
                                        ) {
                                            Icon(
                                                imageVector = iconPack.chevronDown,
                                                contentDescription = strings.drawLayerBackBtn,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenIndicatorSettings(model.scriptId)
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_ind_settings_${model.scriptId}")
                                    ) {
                                        Icon(
                                            imageVector = iconPack.settings,
                                            contentDescription = model.scriptTitle,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveIndicator(model.scriptId) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_ind_delete_${model.scriptId}")
                                    ) {
                                        Icon(
                                            imageVector = iconPack.delete,
                                            contentDescription = strings.drawDeleteSelected,
                                            tint = palette.bear,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showDrawings) {
                            items(filteredDrawings, key = { it.id }) { item ->
                                val tool = remember(item.toolType) { DrawingToolType.fromName(item.toolType) }
                                val meta = objectToolMetaMap[tool] ?: drawingToolUiMeta(tool, strings)
                                val isSel = item.id == selectedDrawingId
                                val styleCfgItem = remember(item.styleConfigJson) { DrawingStyleConfig.fromJson(item.styleConfigJson) }
                                val isHiddenItem = styleCfgItem.isHidden
                                val note = remember(item.labelText) { DrawingMath.extractDisplayLabel(item.labelText) }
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
                                            .background(if (isHiddenItem) palette.textMuted else Color(item.colorHex))
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        meta.icon,
                                        contentDescription = meta.label,
                                        tint = if (isHiddenItem) palette.textMuted else if (isSel) palette.accent else palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = titleLine,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isHiddenItem) palette.textMuted else palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        val tfTags = DrawingJsonCodec.decodeTimeframeVisibility(item.timeframeVisibilityJson)
                                        val tfBadge = if (tfTags.isNotEmpty()) " · TF:${tfTags.joinToString(",")}" else ""
                                        val paneBadge = if (item.paneId != "main") " · ${strings.paneSubLabel}:${item.paneId}" else ""
                                        Text(
                                            text = "$priceSummary · Z:${item.zOrder}$tfBadge$paneBadge",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleDrawingVisibility(item.id) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_vis_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isHiddenItem) iconPack.hidden else iconPack.visible,
                                            contentDescription = if (isHiddenItem) strings.drawShowDrawing else strings.drawHideDrawing,
                                            tint = if (isHiddenItem) palette.textMuted else palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveZOrder(item.id, 1) },
                                        modifier = Modifier
                                            .size(26.dp)
                                            .testTag("object_z_up_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = iconPack.chevronUp,
                                            contentDescription = strings.drawLayerFrontBtn,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveZOrder(item.id, -1) },
                                        modifier = Modifier
                                            .size(26.dp)
                                            .testTag("object_z_down_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = iconPack.chevronDown,
                                            contentDescription = strings.drawLayerBackBtn,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onJumpToDrawing(item.id)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_jump_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CenterFocusStrong,
                                            contentDescription = strings.drawLocateOnChartDesc,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (!tool.isFreehand) {
                                        IconButton(
                                            onClick = {
                                                onDismiss()
                                                onEditLabel(item.id)
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("object_label_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = iconPack.edit,
                                                contentDescription = strings.drawEditLabel,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleLock(item.id) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_lock_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (item.isLocked || lockAllDrawings) iconPack.lock else iconPack.unlock,
                                            contentDescription = if (item.isLocked || lockAllDrawings) strings.drawUnlock else strings.drawLock,
                                            tint = if (item.isLocked || lockAllDrawings) palette.warning else palette.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDelete(item.id) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("object_delete_${item.id}")
                                    ) {
                                        Icon(
                                            iconPack.delete,
                                            contentDescription = strings.drawDeleteSelected,
                                            tint = palette.bear,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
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

enum class PositionColorTarget { PROFIT, LOSS, ENTRY }

@Composable
fun PositionColorsEditor(
    profitColorHex: Long?,
    lossColorHex: Long?,
    entryColorHex: Long?,
    testTagPrefix: String,
    onColorsChanged: (profitHex: Long?, lossHex: Long?, entryHex: Long?) -> Unit,
    onSaveAsDefault: ((profitHex: Long, lossHex: Long, entryHex: Long) -> Unit)? = null,
    compact: Boolean = false
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var activeTarget by remember { mutableStateOf(PositionColorTarget.PROFIT) }
    var showManualPicker by remember { mutableStateOf(false) }

    val themeBullHex = palette.bull.toArgb().toLong() and 0xFFFFFFFFL
    val themeBearHex = palette.bear.toArgb().toLong() and 0xFFFFFFFFL
    val themeAccentHex = palette.accent.toArgb().toLong() and 0xFFFFFFFFL

    val resolvedProfit = profitColorHex ?: themeBullHex
    val resolvedLoss = lossColorHex ?: themeBearHex
    val resolvedEntry = entryColorHex ?: themeAccentHex

    val activeHex = when (activeTarget) {
        PositionColorTarget.PROFIT -> resolvedProfit
        PositionColorTarget.LOSS -> resolvedLoss
        PositionColorTarget.ENTRY -> resolvedEntry
    }

    fun applyTargetColor(hex: Long) {
        when (activeTarget) {
            PositionColorTarget.PROFIT -> onColorsChanged(hex, lossColorHex, entryColorHex)
            PositionColorTarget.LOSS -> onColorsChanged(profitColorHex, hex, entryColorHex)
            PositionColorTarget.ENTRY -> onColorsChanged(profitColorHex, lossColorHex, hex)
        }
    }

    val isClassicSelected = profitColorHex == DrawingColors.CLASSIC_POS_PROFIT_HEX &&
        lossColorHex == DrawingColors.CLASSIC_POS_LOSS_HEX &&
        entryColorHex == DrawingColors.CLASSIC_POS_ENTRY_HEX
    val isThemeSelected = profitColorHex == null && lossColorHex == null && entryColorHex == null

    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            listOf(
                Triple(PositionColorTarget.PROFIT, strings.drawPosColorProfit, resolvedProfit to "profit"),
                Triple(PositionColorTarget.LOSS, strings.drawPosColorLoss, resolvedLoss to "loss"),
                Triple(PositionColorTarget.ENTRY, strings.drawPosColorEntry, resolvedEntry to "entry")
            ).forEach { (target, label, hexAndTag) ->
                val (dotHex, targetTag) = hexAndTag
                val selected = activeTarget == target
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .testTag("${testTagPrefix}_target_$targetTag")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.accentDim else palette.card)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) palette.accent else palette.border,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { activeTarget = target }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(dotHex))
                            .border(1.dp, palette.textPrimary.copy(alpha = 0.6f), CircleShape)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) palette.accent else palette.textPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("${testTagPrefix}_preset_classic")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isClassicSelected) palette.accentDim else palette.card)
                    .border(
                        width = if (isClassicSelected) 1.5.dp else 1.dp,
                        color = if (isClassicSelected) palette.accent else palette.border,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable {
                        onColorsChanged(
                            DrawingColors.CLASSIC_POS_PROFIT_HEX,
                            DrawingColors.CLASSIC_POS_LOSS_HEX,
                            DrawingColors.CLASSIC_POS_ENTRY_HEX
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(DrawingColors.CLASSIC_POS_PROFIT_HEX))
                )
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(DrawingColors.CLASSIC_POS_LOSS_HEX))
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.drawPosColorClassicPreset,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isClassicSelected) palette.accent else palette.textPrimary,
                    fontWeight = if (isClassicSelected) FontWeight.Bold else FontWeight.Medium
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("${testTagPrefix}_preset_theme")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isThemeSelected) palette.accentDim else palette.card)
                    .border(
                        width = if (isThemeSelected) 1.5.dp else 1.dp,
                        color = if (isThemeSelected) palette.accent else palette.border,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onColorsChanged(null, null, null) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = strings.drawPosColorThemePreset,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isThemeSelected) palette.accent else palette.textSecondary,
                    fontWeight = if (isThemeSelected) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (onSaveAsDefault != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("${testTagPrefix}_save_default")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .clickable {
                            onSaveAsDefault(
                                profitColorHex ?: 0L,
                                lossColorHex ?: 0L,
                                entryColorHex ?: 0L
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = strings.drawPosColorSetDefaultBtn,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            DrawingColors.palette.forEachIndexed { idx, hex ->
                val sel = activeHex == hex
                val col = Color(hex)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("${testTagPrefix}_swatch_$idx")
                        .minimumInteractiveComponentSize()
                        .clickable { applyTargetColor(hex) }
                ) {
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
                    ) {
                        if (sel) {
                            Icon(
                                LocalIconPack.current.check,
                                contentDescription = null,
                                tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            ManualColorWheelToggle(
                isExpanded = showManualPicker,
                isCustomSelected = activeHex !in DrawingColors.palette,
                selectedHex = activeHex,
                testTagPrefix = testTagPrefix,
                size = 24.dp,
                onClick = { showManualPicker = !showManualPicker }
            )
        }

        AnimatedVisibility(
            visible = showManualPicker,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            InlineColorPickerPanel(
                selectedHex = activeHex,
                testTagPrefix = testTagPrefix,
                onColorSelected = { applyTargetColor(it) },
                onClose = { showManualPicker = false }
            )
        }
    }
}

