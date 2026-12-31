package com.example.ui.chart

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ChartDrawingEntity
import com.example.data.repository.AlertDispatcher
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineLabel
import com.example.engine.pine.PineLabelStyle
import com.example.engine.pine.PineLineStyle
import com.example.engine.pine.PinePlotStyle
import com.example.engine.pine.PineTable
import com.example.engine.pine.PineTablePosition
import com.example.engine.pine.PineTechnicalLib
import com.example.engine.pine.PineTextSize
import com.example.engine.pine.PlotSeries
import com.example.i18n.LocalStrings
import com.example.model.Candle
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import com.example.model.OpenTradePosition
import com.example.model.Timeframe
import com.example.ui.components.ColorSwatchesWithManualPicker
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalBaseSystemFontScale
import com.example.ui.theme.LocalDegenColors
import com.example.util.CompatTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class PaneLayout(
    val plotLeft: Float,
    val plotRight: Float,
    val mainTop: Float,
    val mainBottom: Float,
    val subTop: Float,
    val subBottom: Float
)

private data class ResolvedPaneTarget(
    val paneId: String,
    val top: Float,
    val bottom: Float,
    val valueToY: (Double) -> Float,
    val yToValue: (Float) -> Double
)

private fun DrawingToolType.isMainPaneOnlyTool(): Boolean =
    this == DrawingToolType.ANCHORED_VWAP ||
        this == DrawingToolType.ANCHORED_VOLUME_PROFILE ||
        this == DrawingToolType.GHOST_FEED ||
        this == DrawingToolType.BARS_PATTERN ||
        this == DrawingToolType.REGRESSION_CHANNEL

internal const val LASER_HOLD_MS = 7_000L
internal const val LASER_FADE_MS = 3_000L
internal const val LASER_TOTAL_MS = LASER_HOLD_MS + LASER_FADE_MS

internal data class LaserAnchorPoint(
    val timeMs: Long,
    val price: Double
)

internal data class EphemeralLaserStroke(
    val id: Long,
    val points: List<LaserAnchorPoint>,
    val paneId: String = "main",
    val colorHex: Long,
    val strokeWidthDp: Float = 4f,
    val endedAtMs: Long? = null,
    val fallbackScreenPoints: List<Offset> = emptyList()
)

internal fun projectLaserAnchorToScreen(
    anchor: LaserAnchorPoint,
    candles: List<Candle>,
    timeframeMs: Long,
    geo: ChartGeometry,
    valueToY: (Double) -> Float
): Offset {
    val barF = DrawingMath.timeToBarFloat(candles, anchor.timeMs, timeframeMs)
    return Offset(geo.barToX(barF), valueToY(anchor.price))
}

internal fun computeLaserStrokeAlpha(endedAtMs: Long?, nowMs: Long): Float {
    if (endedAtMs == null) return 1f
    val elapsed = (nowMs - endedAtMs).coerceAtLeast(0L)
    return when {
        elapsed < LASER_HOLD_MS -> 1f
        elapsed < LASER_TOTAL_MS -> (1f - (elapsed - LASER_HOLD_MS).toFloat() / LASER_FADE_MS.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
}

private fun computePaneLayout(
    totalW: Float,
    totalH: Float,
    showSubpane: Boolean,
    subpaneHeightFraction: Float,
    priceAxisWidthPx: Float,
    timeAxisHeightPx: Float,
    subpaneDividerHeightPx: Float
): PaneLayout {
    val plotLeft = 0f
    val plotRight = (totalW - priceAxisWidthPx).coerceAtLeast(100f)
    val mainTop = 4f
    val mainBottom: Float
    val subTop: Float
    val subBottom: Float
    if (showSubpane) {
        val usableH = (totalH - timeAxisHeightPx - subpaneDividerHeightPx).coerceAtLeast(180f)
        val clampedFrac = subpaneHeightFraction.coerceIn(0.14f, 0.68f)
        mainBottom = (usableH * (1f - clampedFrac)).coerceAtLeast(110f)
        subTop = mainBottom + subpaneDividerHeightPx
        subBottom = (totalH - timeAxisHeightPx).coerceAtLeast(subTop + 56f)
    } else {
        mainBottom = (totalH - timeAxisHeightPx).coerceAtLeast(120f)
        subTop = mainBottom
        subBottom = mainBottom
    }
    return PaneLayout(plotLeft, plotRight, mainTop, mainBottom, subTop, subBottom)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MultiPaneChartCanvas(
    candles: List<Candle>,
    indicators: List<IndicatorRenderModel>,
    minTick: Double,
    timeframe: Timeframe,
    timeframeMsOverride: Long = timeframe.ms,
    timeframeLabelOverride: String = timeframe.label,
    viewport: ChartViewportState = ChartViewportState(),
    onViewportChange: (ChartViewportState) -> Unit,
    onSubpaneFractionCommitted: (Float) -> Unit = {},
    onLoadMoreHistory: () -> Unit = {},
    isReplayPickingCut: Boolean,
    onReplayBarPicked: (Int) -> Unit,
    onCancelReplayPick: () -> Unit = {},
    appearance: ChartAppearanceConfig = ChartAppearanceConfig(),
    drawings: List<ChartDrawingEntity> = emptyList(),
    activeDrawingTool: DrawingToolType = DrawingToolType.NONE,
    drawingColorHex: Long = 0xFFF4F4F6L,
    drawingStrokeWidth: Float = 2.5f,
    drawingLineStyle: DrawingLineStyle = DrawingLineStyle.SOLID,
    selectedDrawingId: String? = null,
    onSelectDrawing: (String?) -> Unit = {},
    onDrawingCreated: (DrawingAnchorDragState) -> Unit = {},
    onDrawingUpdated: (id: String, timeMs1: Long, price1: Double, timeMs2: Long, price2: Double, price3: Double) -> Unit = { _, _, _, _, _, _ -> },
    onDrawingAnchors3Update: (id: String, timeMs1: Long, price1: Double, timeMs2: Long, price2: Double, timeMs3: Long, price3: Double) -> Unit = { id, t1, p1, t2, p2, _, p3 ->
        onDrawingUpdated(id, t1, p1, t2, p2, p3)
    },
    onDrawingPointsUpdate: (
        id: String,
        timeMs1: Long,
        price1: Double,
        timeMs2: Long,
        price2: Double,
        timeMs3: Long,
        price3: Double,
        pointsJson: String
    ) -> Unit = { id, t1, p1, t2, p2, t3, p3, _ ->
        onDrawingAnchors3Update(id, t1, p1, t2, p2, t3, p3)
    },
    directDrawMode: Boolean = false,
    angleSnapEnabled: Boolean = false,
    onDraftStepChanged: (Int) -> Unit = {},
    priceAlerts: List<AlertRuleEntity> = emptyList(),
    indicatorAlerts: List<AlertRuleEntity> = emptyList(),
    drawingAlerts: List<AlertRuleEntity> = emptyList(),
    onMovePriceAlert: (ruleId: Long, newPrice: Double) -> Unit = { _, _ -> },
    onDeleteAlert: (AlertRuleEntity) -> Unit = {},
    onCreateAlertAtPrice: (Double) -> Unit = {},
    onCreateAlertAtPriceWithCondition: (conditionType: String, price: Double, customMessage: String?) -> Unit = { _, p, _ -> onCreateAlertAtPrice(p) },
    onCreateIndicatorAlert: (scriptId: String, plotTitle: String, conditionType: String, thresholdValue: Double?, customMessage: String?) -> Unit = { _, _, _, _, _ -> },
    hiddenIndicatorIds: Set<String> = emptySet(),
    subpaneOrder: List<String> = emptyList(),
    onToggleIndicatorVisibility: (String) -> Unit = {},
    onMoveSubpaneIndicator: (String, Int) -> Unit = { _, _ -> },
    onOpenIndicatorSettings: (String) -> Unit = {},
    onRemoveIndicator: (String) -> Unit = {},
    onOpenIndicatorsDrawer: () -> Unit = {},
    chartType: ChartType = ChartType.CANDLES,
    chartBoxConfig: ChartBoxConfig = ChartBoxConfig(),
    isCapturingSnapshot: Boolean = false,
    symbolLabel: String = "",
    hideAllDrawings: Boolean = false,
    lockAllDrawings: Boolean = false,
    showFloatingUtilityButtons: Boolean = true,
    openGoToDateRequestTick: Int = 0,
    toggleRulerRequestTick: Int = 0,
    toggleLaserRequestTick: Int = 0,
    topOverlayClearanceDp: Dp = 0.dp,
    hasExternalBottomOverlayBar: Boolean = false,
    externalBottomOverlayHeightDp: Dp = 0.dp,
    isZenMode: Boolean = false,
    isSwitchingTimeframe: Boolean = false,
    onTopLeftHudHeightChange: (Int) -> Unit = {},
    onRulerActiveChanged: (Boolean) -> Unit = {},
    onLaserActiveChanged: (Boolean) -> Unit = {},
    onVisibleViewportInfoChanged: (visibleBarRange: IntRange, visibleMinPrice: Double, visibleMaxPrice: Double) -> Unit = { _, _, _ -> },
    openPositions: List<OpenTradePosition> = emptyList(),
    showOpenPositions: Boolean = false,
    onOpenPositionCloseSheet: (String) -> Unit = {},
    onCommitPositionStopLoss: (OpenTradePosition, Double) -> Unit = { _, _ -> },
    onCommitPositionTakeProfit: (OpenTradePosition, String, Double) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    viewportSnapshotState: State<ChartViewportState>? = null
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val context = LocalContext.current
    val baseSystemFontScale = LocalBaseSystemFontScale.current
    val currentDensity = LocalDensity.current
    val safeChartFontScale = appearance.chartFontScale.coerceIn(0.85f, 1.55f)
    val chartDensity = remember(currentDensity.density, baseSystemFontScale, safeChartFontScale) {
        Density(
            density = currentDensity.density,
            fontScale = baseSystemFontScale * safeChartFontScale
        )
    }
    val density = chartDensity
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = remember(fontFamilyResolver, chartDensity, layoutDirection) {
        TextMeasurer(
            defaultFontFamilyResolver = fontFamilyResolver,
            defaultDensity = chartDensity,
            defaultLayoutDirection = layoutDirection
        )
    }
    val isImeVisible = WindowInsets.ime.getBottom(currentDensity) > 0
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var deviceTimeZoneId by remember { mutableStateOf(TimeZone.getDefault().id) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val nextId = TimeZone.getDefault().id
                if (nextId != deviceTimeZoneId) {
                    deviceTimeZoneId = nextId
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_TIMEZONE_CHANGED)
        runCatching { context.registerReceiver(receiver, filter) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    val deviceTimeZone = remember(deviceTimeZoneId) { TimeZone.getTimeZone(deviceTimeZoneId) }

    val bullColor = remember(appearance.bullColorHex) { Color(appearance.bullColorHex) }
    val bearColor = remember(appearance.bearColorHex) { Color(appearance.bearColorHex) }
    val bgColor = remember(appearance.bgColorHex) { Color(appearance.bgColorHex) }
    val surfaceColor = remember(appearance.surfaceColorHex) { Color(appearance.surfaceColorHex) }
    val gridColor = remember(appearance.gridColorHex) { Color(appearance.gridColorHex) }
    val borderColor = remember(appearance.borderColorHex) { Color(appearance.borderColorHex) }
    val accentColor = remember(appearance.accentColorHex) { Color(appearance.accentColorHex) }
    val textPrimaryColor = remember(appearance.textPrimaryHex) { Color(appearance.textPrimaryHex) }
    val textSecondaryColor = remember(appearance.textSecondaryHex) { Color(appearance.textSecondaryHex) }

    val effectiveAxisScale = (baseSystemFontScale * safeChartFontScale).coerceIn(1f, 1.48f)
    val priceAxisWidthPx = with(currentDensity) { (66f * effectiveAxisScale).dp.toPx() }
    val timeAxisHeightPx = with(currentDensity) { (22f * effectiveAxisScale.coerceAtMost(1.45f)).dp.toPx() }
    val subpaneDividerHeightPx = with(currentDensity) { 10.dp.toPx() }
    val subpaneSlotGapPx = with(currentDensity) { 6.dp.toPx() }
    val minTimeTickGapPx = with(currentDensity) { (72f * effectiveAxisScale.coerceAtMost(1.42f)).dp.toPx() }
    val loupeRadiusPx = with(currentDensity) { 54.dp.toPx() }
    val drawingThumbOffsetPx = with(currentDensity) { 60.dp.toPx() }
    val rulerHandleHitPx = with(currentDensity) { 42.dp.toPx() }

    // Pre-allocated drawing primitives for 60/120fps zero-GC Canvas rendering
    val reusableChannelPath = remember { Path() }
    val reusableBrushPath = remember { Path() }
    val reusableSubFillPath = remember { Path() }
    val reusableLoupePath = remember { Path() }
    val reusablePlotPath = remember { Path() }
    val bullWickPath = remember { Path() }
    val bullBodyPath = remember { Path() }
    val bearWickPath = remember { Path() }
    val bearBodyPath = remember { Path() }
    val bullVolPath = remember { Path() }
    val bearVolPath = remember { Path() }
    val renderCache = remember(chartDensity.density, chartDensity.fontScale, deviceTimeZoneId) { ChartRenderCache() }
    val crosshairDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
    val subgridDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(4f, 4f)) }
    val alertDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) }
    val sdfCrosshair = remember(deviceTimeZoneId) {
        SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).apply { timeZone = deviceTimeZone }
    }
    val sdf1d = remember(deviceTimeZoneId) {
        SimpleDateFormat("dd MMM", Locale.getDefault()).apply { timeZone = deviceTimeZone }
    }
    val sdfHours = remember(deviceTimeZoneId) {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).apply { timeZone = deviceTimeZone }
    }
    val sdfIntraday = remember(deviceTimeZoneId) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = deviceTimeZone }
    }

    var crosshairBarIndex by remember { mutableStateOf<Int?>(null) }
    var crosshairY by remember { mutableStateOf<Float?>(null) }
    var crosshairPrice by remember { mutableDoubleStateOf(0.0).let { mutableStateOf<Double?>(null) } }
    var crosshairSubpaneScriptId by remember { mutableStateOf<String?>(null) }
    var crosshairSubpanePlotTitle by remember { mutableStateOf<String?>(null) }
    var crosshairSubpaneValue by remember { mutableStateOf<Double?>(null) }
    var quickAlertDraft by remember { mutableStateOf<QuickAlertDraft?>(null) }
    var draftDrawing by remember { mutableStateOf<DrawingAnchorDragState?>(null) }
    var draftStep by remember { mutableIntStateOf(1) }
    var activeAngleSnapDeg by remember { mutableStateOf<Int?>(null) }
    var liveEditedDrawing by remember { mutableStateOf<ChartDrawingEntity?>(null) }
    var liveMovedAlert by remember { mutableStateOf<Pair<Long, Double>?>(null) }
    var armedAlertId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(priceAlerts, symbolLabel) {
        if (armedAlertId != null && priceAlerts.none { it.id == armedAlertId }) {
            armedAlertId = null
        }
    }
    var liveOpenTradeDrag by remember { mutableStateOf<OpenTradeLiveDrag?>(null) }
    LaunchedEffect(showOpenPositions, openPositions.isEmpty(), symbolLabel) {
        if (!showOpenPositions || openPositions.isEmpty()) {
            liveOpenTradeDrag = null
        } else {
            val dragPosId = liveOpenTradeDrag?.target?.positionId
            if (dragPosId != null && openPositions.none { it.id == dragPosId }) {
                liveOpenTradeDrag = null
            }
        }
    }
    var aimTargetPos by remember { mutableStateOf<Offset?>(null) }
    var aimMagnetTag by remember { mutableStateOf("") }
    var activeAimPaneId by remember { mutableStateOf("main") }
    val activeDrawingAlertIds = remember(drawingAlerts) {
        drawingAlerts.mapNotNull { AlertDispatcher.parseDrawingSignal(it.signalName)?.drawingId }.toSet()
    }
    var replayPickBarIndex by remember { mutableStateOf<Int?>(null) }
    var loupeFocusPos by remember { mutableStateOf<Offset?>(null) }
    var loupeFocusBarFloat by remember { mutableFloatStateOf(0f) }
    var loupeFocusPrice by remember { mutableDoubleStateOf(0.0) }
    var loupeMagnetSnapped by remember { mutableStateOf(false) }
    var legendExpanded by remember { mutableStateOf(false) }
    val dashboardDragOffsets = remember { mutableStateMapOf<String, Offset>() }
    var canvasSizePx by remember { mutableStateOf(IntSize(800, 600)) }
    val nowMsState = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val minuteBucketState = remember { mutableLongStateOf(System.currentTimeMillis() / 60_000L) }

    // Module 2 & 8: TradingView-style Crosshair Ruler (trackpad slide + "Fijar P1" -> slide -> "Fijar P2")
    var isRulerActive by remember { mutableStateOf(false) }
    var rulerBar1 by remember { mutableStateOf<Float?>(null) }
    var rulerPrice1 by remember { mutableStateOf<Double?>(null) }
    var rulerTime1 by remember { mutableStateOf<Long?>(null) }
    var rulerBar2 by remember { mutableStateOf<Float?>(null) }
    var rulerPrice2 by remember { mutableStateOf<Double?>(null) }
    var rulerTime2 by remember { mutableStateOf<Long?>(null) }
    var rulerSnapTag1 by remember { mutableStateOf("") }
    var rulerSnapTag2 by remember { mutableStateOf("") }
    var rulerCursorBar by remember { mutableStateOf<Float?>(null) }
    var rulerCursorPrice by remember { mutableStateOf<Double?>(null) }
    var rulerCursorTime by remember { mutableStateOf<Long?>(null) }
    var rulerCursorSnapTag by remember { mutableStateOf("") }
    var rulerDraggingEndpoint by remember { mutableIntStateOf(0) } // 0=none, 1=P1, 2=P2, 3=move box
    var rulerMagnetEnabled by remember(appearance.crosshairMagnet) {
        mutableStateOf(appearance.crosshairMagnet)
    }
    val rulerVolumeMemo = remember { RulerVolumeMemo() }
    val reusableRulerArrowPath = remember { Path() }
    var showGoToDateDialog by remember { mutableStateOf(false) }
    var showPriceScaleMenu by remember { mutableStateOf(false) }
    var scaleMenuTappedPrice by remember { mutableStateOf<Double?>(null) }
    var topLeftHudHeightPx by remember { mutableIntStateOf(0) }

    // Ephemeral chart-anchored Laser Pointer (7s solid + 3s fade-out = 10s total)
    var isLaserActive by remember { mutableStateOf(false) }
    val laserStrokes = remember { mutableStateListOf<EphemeralLaserStroke>() }
    var activeLaserStroke by remember { mutableStateOf<EphemeralLaserStroke?>(null) }
    var laserColorHex by remember { mutableLongStateOf(0xFFFF3B5CL) }
    var showLaserColorPicker by remember { mutableStateOf(false) }
    var nextLaserStrokeId by remember { mutableLongStateOf(1L) }
    val laserFrameNowMs = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val reusableLaserPath = remember { Path() }
    var laserPillOffsetX by remember { mutableFloatStateOf(0f) }
    var laserPillOffsetY by remember { mutableFloatStateOf(0f) }
    var laserPillSize by remember { mutableStateOf(IntSize.Zero) }

    fun clearRulerPoints() {
        rulerBar1 = null
        rulerPrice1 = null
        rulerTime1 = null
        rulerBar2 = null
        rulerPrice2 = null
        rulerTime2 = null
        rulerSnapTag1 = ""
        rulerSnapTag2 = ""
        rulerCursorBar = null
        rulerCursorPrice = null
        rulerCursorTime = null
        rulerCursorSnapTag = ""
        rulerDraggingEndpoint = 0
        rulerVolumeMemo.reset()
    }

    LaunchedEffect(symbolLabel, timeframe) {
        isRulerActive = false
        clearRulerPoints()
        laserStrokes.clear()
        activeLaserStroke = null
    }
    LaunchedEffect(isRulerActive) {
        onRulerActiveChanged(isRulerActive)
    }
    LaunchedEffect(isLaserActive) {
        if (!isLaserActive) {
            laserPillOffsetX = 0f
            laserPillOffsetY = 0f
        }
        onLaserActiveChanged(isLaserActive)
    }
    LaunchedEffect(laserStrokes.size) {
        if (laserStrokes.isEmpty()) return@LaunchedEffect
        while (laserStrokes.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserFrameNowMs.longValue = now
            laserStrokes.removeAll { stroke ->
                val ended = stroke.endedAtMs ?: return@removeAll false
                now - ended >= LASER_TOTAL_MS
            }
            if (laserStrokes.isEmpty()) break
            val anyFading = laserStrokes.any { stroke ->
                val ended = stroke.endedAtMs ?: return@any false
                now - ended >= LASER_HOLD_MS
            }
            delay(if (anyFading) 33L else 120L)
        }
    }

    val chartSeries = remember(candles, chartType, chartBoxConfig) {
        ChartSeriesTransformer.transform(candles, chartType, chartBoxConfig)
    }
    val renderCandles = chartSeries.displayCandles

    LaunchedEffect(appearance.showCountdown, candles.isNotEmpty()) {
        if (!appearance.showCountdown || candles.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(1000L)
            val now = System.currentTimeMillis()
            nowMsState.longValue = now
            val bucket = now / 60_000L
            if (bucket != minuteBucketState.longValue) {
                minuteBucketState.longValue = bucket
            }
        }
    }

    // Pre-filtered & ordered indicator models outside Canvas draw loop
    val visibleIndicators = remember(indicators, hiddenIndicatorIds) {
        indicators.filter { it.scriptId !in hiddenIndicatorIds }
    }
    val orderedSubpaneModels = remember(visibleIndicators, subpaneOrder) {
        val subs = visibleIndicators.filter { it.hasSubpane && it.subpanePlots.any { p -> p.visible } }
        if (subpaneOrder.isEmpty()) subs
        else {
            val byId = subs.associateBy { it.scriptId }
            val ordered = subpaneOrder.mapNotNull { byId[it] }
            val rest = subs.filter { it.scriptId !in subpaneOrder }
            ordered + rest
        }
    }
    val subpaneGroupInputs = remember(orderedSubpaneModels) {
        orderedSubpaneModels.map { model ->
            SubpaneGroupInput(
                scriptId = model.scriptId,
                title = model.scriptTitle,
                plots = model.subpanePlots.filter { it.visible }.map { it.title to it.values }
            )
        }
    }
    val activeOverlayPlots = remember(visibleIndicators) {
        visibleIndicators.flatMap { m -> m.overlayPlots.filter { it.visible } }
    }
    val sortedOverlayLabels = remember(visibleIndicators) {
        visibleIndicators.flatMap { m -> m.labels.filter { it.forceOverlay } }
            .sortedByDescending { it.price }
    }
    val visibleOverlayBoxes = remember(visibleIndicators) {
        visibleIndicators.flatMap { m -> m.boxes.filter { it.forceOverlay } }
    }
    val visibleOverlayLines = remember(visibleIndicators) {
        visibleIndicators.flatMap { m -> m.lines.filter { it.forceOverlay } }
    }

    val hasSubpane = orderedSubpaneModels.isNotEmpty()
    val viewportShowSubpane by remember(viewport, viewportSnapshotState) {
        derivedStateOf { (viewportSnapshotState?.value ?: viewport).showSubpane }
    }
    val subpaneFractionUi by remember(viewport, viewportSnapshotState) {
        derivedStateOf { (viewportSnapshotState?.value ?: viewport).subpaneHeightFraction }
    }
    val viewportAutoFitUi by remember(viewport, viewportSnapshotState) {
        derivedStateOf { (viewportSnapshotState?.value ?: viewport).autoFit }
    }
    val showJumpToLatestUi by remember(viewport, viewportSnapshotState, candles.size) {
        derivedStateOf {
            (viewportSnapshotState?.value ?: viewport).rightOffsetBars < -6f && candles.isNotEmpty()
        }
    }
    val showSubpane = hasSubpane && viewportShowSubpane

    LaunchedEffect(
        renderCandles,
        chartSeries,
        viewport,
        viewportSnapshotState,
        canvasSizePx,
        showSubpane
    ) {
        if (renderCandles.isEmpty() || canvasSizePx.width <= 0 || canvasSizePx.height <= 0) return@LaunchedEffect
        snapshotFlow { viewportSnapshotState?.value ?: viewport }
            .distinctUntilChanged()
            .collectLatest { liveScreenViewport ->
                delay(140L)
                val paneLayout = computePaneLayout(
                    totalW = canvasSizePx.width.toFloat(),
                    totalH = canvasSizePx.height.toFloat(),
                    showSubpane = showSubpane,
                    subpaneHeightFraction = liveScreenViewport.subpaneHeightFraction,
                    priceAxisWidthPx = priceAxisWidthPx,
                    timeAxisHeightPx = timeAxisHeightPx,
                    subpaneDividerHeightPx = subpaneDividerHeightPx
                )
                val geo = ChartGeometry.compute(
                    candles = renderCandles,
                    viewport = liveScreenViewport,
                    plotLeft = paneLayout.plotLeft,
                    plotRight = paneLayout.plotRight,
                    mainTop = paneLayout.mainTop,
                    mainBottom = paneLayout.mainBottom,
                    subTop = paneLayout.subTop,
                    subBottom = paneLayout.subBottom
                )
                val dispRange = geo.strictVisibleRange()
                val idxMap = chartSeries.sourceBarIndices
                val rawRange = if (!dispRange.isEmpty() && idxMap != null && idxMap.isNotEmpty() && candles.isNotEmpty()) {
                    val rawStart = idxMap[dispRange.first.coerceIn(0, idxMap.lastIndex)].coerceIn(0, candles.lastIndex)
                    val rawEnd = idxMap[dispRange.last.coerceIn(0, idxMap.lastIndex)].coerceIn(rawStart, candles.lastIndex)
                    rawStart..rawEnd
                } else {
                    dispRange
                }
                onVisibleViewportInfoChanged(rawRange, geo.minPrice, geo.maxPrice)
            }
    }

    var plotWidthPx by remember { mutableFloatStateOf(800f) }

    val latestCandles by rememberUpdatedState(renderCandles)
    val latestCandlesRaw by rememberUpdatedState(candles)
    val latestChartSeries by rememberUpdatedState(chartSeries)
    val latestChartType by rememberUpdatedState(chartType)
    val latestStaticViewport by rememberUpdatedState(viewport)
    val latestShowSubpane by rememberUpdatedState(showSubpane)
    val latestIsReplayPicking by rememberUpdatedState(isReplayPickingCut)
    val latestOnViewportChange by rememberUpdatedState(onViewportChange)
    val latestOnSubpaneFractionCommitted by rememberUpdatedState(onSubpaneFractionCommitted)
    val latestOnLoadMoreHistory by rememberUpdatedState(onLoadMoreHistory)
    val latestOnReplayPicked by rememberUpdatedState(onReplayBarPicked)
    val latestCrosshairBar by rememberUpdatedState(crosshairBarIndex)
    val latestActiveTool by rememberUpdatedState(activeDrawingTool)
    val latestReplayPickIdx by rememberUpdatedState(replayPickBarIndex)
    val latestDrawings by rememberUpdatedState(drawings)
    val latestSelectedDrawingId by rememberUpdatedState(selectedDrawingId)
    val latestPriceAlerts by rememberUpdatedState(priceAlerts)
    val latestArmedAlertId by rememberUpdatedState(armedAlertId)
    val latestOnMovePriceAlert by rememberUpdatedState(onMovePriceAlert)
    val latestTimeframe by rememberUpdatedState(timeframe)
    val latestTimeframeMs by rememberUpdatedState(timeframeMsOverride)
    val latestTimeframeLabel by rememberUpdatedState(timeframeLabelOverride)
    val latestMinTick by rememberUpdatedState(minTick)
    val latestAppearance by rememberUpdatedState(appearance)
    val latestOnSelectDrawing by rememberUpdatedState(onSelectDrawing)
    val latestOnDrawingCreated by rememberUpdatedState(onDrawingCreated)
    val latestOnDrawingUpdated by rememberUpdatedState(onDrawingUpdated)
    val latestOnDrawingAnchors3Update by rememberUpdatedState(onDrawingAnchors3Update)
    val latestOnDrawingPointsUpdate by rememberUpdatedState(onDrawingPointsUpdate)
    val latestDirectDrawMode by rememberUpdatedState(directDrawMode)
    val latestAngleSnapEnabled by rememberUpdatedState(angleSnapEnabled)
    val latestOrderedSubpaneModels by rememberUpdatedState(orderedSubpaneModels)
    val latestSubpaneGroupInputs by rememberUpdatedState(subpaneGroupInputs)
    val latestIsRulerActive by rememberUpdatedState(isRulerActive)
    val latestIsImeVisible by rememberUpdatedState(isImeVisible)
    val latestRulerMagnetEnabled by rememberUpdatedState(rulerMagnetEnabled)
    val latestRulerBar1 by rememberUpdatedState(rulerBar1)
    val latestRulerPrice1 by rememberUpdatedState(rulerPrice1)
    val latestRulerBar2 by rememberUpdatedState(rulerBar2)
    val latestRulerPrice2 by rememberUpdatedState(rulerPrice2)
    val latestRulerCursorBar by rememberUpdatedState(rulerCursorBar)
    val latestRulerCursorPrice by rememberUpdatedState(rulerCursorPrice)
    val latestRulerHandleHitPx by rememberUpdatedState(rulerHandleHitPx)
    val latestHideAllDrawings by rememberUpdatedState(hideAllDrawings)
    val latestLockAllDrawings by rememberUpdatedState(lockAllDrawings)
    val latestIsLaserActive by rememberUpdatedState(isLaserActive)
    val latestLaserColorHex by rememberUpdatedState(laserColorHex)

    fun computeSlotsFor(
        c: List<Candle>,
        layout: PaneLayout,
        geo: ChartGeometry,
        showSub: Boolean,
        groups: List<SubpaneGroupInput>,
        srcIdx: IntArray?
    ): List<SubpaneSlotGeometry> {
        if (!showSub || groups.isEmpty() || c.isEmpty()) return emptyList()
        val visRange = geo.visibleRange()
        val mappedLeft = srcIdx?.getOrNull(visRange.first.coerceAtLeast(0)) ?: visRange.first
        val mappedRight = srcIdx?.getOrNull(visRange.last.coerceIn(0, c.lastIndex)) ?: visRange.last
        val rawTotalBars = latestCandlesRaw.size.coerceAtLeast(c.size)
        return ChartGeometry.computeSubpaneSlots(
            totalBars = rawTotalBars,
            leftIdx = mappedLeft,
            rightIdx = mappedRight,
            subTop = layout.subTop,
            subBottom = layout.subBottom,
            groups = groups,
            gapPx = subpaneSlotGapPx
        )
    }

    fun resolvePaneForY(
        y: Float,
        layout: PaneLayout,
        geo: ChartGeometry,
        slots: List<SubpaneSlotGeometry>,
        forcedPaneId: String? = null
    ): ResolvedPaneTarget {
        if (forcedPaneId != null) {
            if (forcedPaneId != "main") {
                val slot = slots.firstOrNull { it.scriptId == forcedPaneId }
                if (slot != null) {
                    return ResolvedPaneTarget(
                        paneId = slot.scriptId,
                        top = slot.top,
                        bottom = slot.bottom,
                        valueToY = { v -> slot.valueToY(v) },
                        yToValue = { py -> slot.yToValue(py) }
                    )
                }
            }
            return ResolvedPaneTarget(
                paneId = "main",
                top = layout.mainTop,
                bottom = layout.mainBottom,
                valueToY = { p -> geo.priceToMainY(p) },
                yToValue = { py -> geo.mainYToPrice(py) }
            )
        }
        if (y > layout.mainBottom && slots.isNotEmpty()) {
            val slot = slots.firstOrNull { y in it.top..it.bottom }
                ?: slots.minByOrNull { abs(y - (it.top + it.bottom) * 0.5f) }
            if (slot != null) {
                return ResolvedPaneTarget(
                    paneId = slot.scriptId,
                    top = slot.top,
                    bottom = slot.bottom,
                    valueToY = { v -> slot.valueToY(v) },
                    yToValue = { py -> slot.yToValue(py) }
                )
            }
        }
        return ResolvedPaneTarget(
            paneId = "main",
            top = layout.mainTop,
            bottom = layout.mainBottom,
            valueToY = { p -> geo.priceToMainY(p) },
            yToValue = { py -> geo.mainYToPrice(py) }
        )
    }

    fun applyCrosshairAt(
        offset: Offset,
        barIndex: Int,
        layout: PaneLayout,
        geo: ChartGeometry,
        candles: List<Candle>,
        allowMagnet: Boolean
    ) {
        crosshairBarIndex = barIndex
        if (latestShowSubpane && latestSubpaneGroupInputs.isNotEmpty() && offset.y >= layout.subTop - 4f) {
            val visRange = geo.visibleRange()
            val srcIdx = latestChartSeries.sourceBarIndices
            val mappedLeft = srcIdx?.getOrNull(visRange.first.coerceAtLeast(0)) ?: visRange.first
            val mappedRight = srcIdx?.getOrNull(visRange.last.coerceIn(0, candles.lastIndex.coerceAtLeast(0))) ?: visRange.last
            val slots = ChartGeometry.computeSubpaneSlots(
                totalBars = candles.size,
                leftIdx = mappedLeft,
                rightIdx = mappedRight,
                subTop = layout.subTop,
                subBottom = layout.subBottom,
                groups = latestSubpaneGroupInputs,
                gapPx = subpaneSlotGapPx
            )
            val hitSlot = slots.firstOrNull { offset.y >= it.top - 6f && offset.y <= it.bottom + 6f }
                ?: slots.minByOrNull { abs(offset.y - (it.top + it.bottom) * 0.5f) }
            if (hitSlot != null) {
                val model = latestOrderedSubpaneModels.firstOrNull { it.scriptId == hitSlot.scriptId }
                val firstPlot = model?.subpanePlots?.firstOrNull { it.visible }
                val subVal = hitSlot.yToValue(offset.y.coerceIn(hitSlot.top, hitSlot.bottom))
                crosshairY = hitSlot.valueToY(subVal).coerceIn(hitSlot.top, hitSlot.bottom)
                crosshairPrice = null
                crosshairSubpaneScriptId = hitSlot.scriptId
                crosshairSubpanePlotTitle = firstPlot?.title ?: hitSlot.title
                crosshairSubpaneValue = subVal
                return
            }
        }
        val clampedY = offset.y.coerceIn(layout.mainTop, layout.mainBottom)
        val rawPrice = geo.mainYToPrice(clampedY)
        val effectiveMode = if (allowMagnet) latestAppearance.magnetMode else MagnetMode.OFF
        val snapped = DrawingMath.snapPriceWithMagnetMode(
            candles = candles,
            barIdx = barIndex,
            rawPrice = rawPrice,
            touchYPx = clampedY,
            geo = geo,
            magnetMode = effectiveMode
        ).first
        crosshairY = geo.priceToMainY(snapped).coerceIn(layout.mainTop, layout.mainBottom)
        crosshairPrice = snapped
        crosshairSubpaneScriptId = null
        crosshairSubpanePlotTitle = null
        crosshairSubpaneValue = null
    }

    fun clearCrosshair() {
        crosshairBarIndex = null
        crosshairY = null
        crosshairPrice = null
        crosshairSubpaneScriptId = null
        crosshairSubpanePlotTitle = null
        crosshairSubpaneValue = null
    }

    LaunchedEffect(openGoToDateRequestTick) {
        if (openGoToDateRequestTick > 0) {
            showGoToDateDialog = true
        }
    }

    LaunchedEffect(toggleRulerRequestTick) {
        if (toggleRulerRequestTick > 0) {
            val next = !isRulerActive
            isRulerActive = next
            clearRulerPoints()
            if (next) {
                isLaserActive = false
                activeLaserStroke = null
                showLaserColorPicker = false
                clearCrosshair()
                draftDrawing = null
            }
        }
    }

    // Seed the free crosshair cleanly at the visible center whenever ruler activates or resets
    LaunchedEffect(isRulerActive, rulerBar1 == null, rulerBar2 == null, rulerCursorBar == null, renderCandles.isNotEmpty(), canvasSizePx) {
        if (!isRulerActive || rulerBar2 != null || rulerCursorBar != null || renderCandles.isEmpty()) return@LaunchedEffect
        val w = canvasSizePx.width.toFloat().coerceAtLeast(240f)
        val h = canvasSizePx.height.toFloat().coerceAtLeast(240f)
        val layout = computePaneLayout(
            w,
            h,
            showSubpane,
            viewport.subpaneHeightFraction,
            priceAxisWidthPx,
            timeAxisHeightPx,
            subpaneDividerHeightPx
        )
        val geo = ChartGeometry.compute(
            candles = renderCandles,
            viewport = viewport,
            plotLeft = layout.plotLeft,
            plotRight = layout.plotRight,
            mainTop = layout.mainTop,
            mainBottom = layout.mainBottom,
            subTop = layout.subTop,
            subBottom = layout.subBottom
        )
        val cx = (layout.plotLeft + layout.plotRight) * 0.5f
        val cy = (layout.mainTop + layout.mainBottom) * 0.5f
        val barF = geo.xToBarFloat(cx)
        rulerCursorBar = barF
        rulerCursorPrice = geo.mainYToPrice(cy)
        rulerCursorTime = DrawingMath.barFloatToTime(renderCandles, barF, timeframeMsOverride)
        rulerCursorSnapTag = ""
    }

    LaunchedEffect(toggleLaserRequestTick) {
        if (toggleLaserRequestTick > 0) {
            val next = !isLaserActive
            isLaserActive = next
            activeLaserStroke = null
            showLaserColorPicker = false
            if (next) {
                isRulerActive = false
                clearRulerPoints()
                clearCrosshair()
                draftDrawing = null
                aimTargetPos = null
                aimMagnetTag = ""
            }
        }
    }

    var flingJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(draftStep) {
        onDraftStepChanged(draftStep)
    }

    LaunchedEffect(activeDrawingTool, renderCandles.isNotEmpty(), canvasSizePx, isReplayPickingCut, directDrawMode) {
        draftDrawing = null
        draftStep = 1
        activeAngleSnapDeg = null
        activeAimPaneId = "main"
        loupeFocusPos = null
        if (activeDrawingTool != DrawingToolType.NONE || isReplayPickingCut) {
            isRulerActive = false
            clearRulerPoints()
            isLaserActive = false
            activeLaserStroke = null
            showLaserColorPicker = false
        }
        if (activeDrawingTool == DrawingToolType.NONE || activeDrawingTool.isFreehand || isReplayPickingCut || renderCandles.isEmpty() || directDrawMode) {
            aimTargetPos = null
            aimMagnetTag = ""
        } else {
            clearCrosshair()
            val vp = viewportSnapshotState?.value ?: viewport
            val layout = computePaneLayout(
                totalW = canvasSizePx.width.toFloat().coerceAtLeast(300f),
                totalH = canvasSizePx.height.toFloat().coerceAtLeast(300f),
                showSubpane = hasSubpane && vp.showSubpane,
                subpaneHeightFraction = vp.subpaneHeightFraction,
                priceAxisWidthPx = priceAxisWidthPx,
                timeAxisHeightPx = timeAxisHeightPx,
                subpaneDividerHeightPx = subpaneDividerHeightPx
            )
            val geo = ChartGeometry.compute(
                candles = renderCandles,
                viewport = vp,
                plotLeft = layout.plotLeft,
                plotRight = layout.plotRight,
                mainTop = layout.mainTop,
                mainBottom = layout.mainBottom,
                subTop = layout.subTop,
                subBottom = layout.subBottom
            )
            val initX = ((layout.plotLeft + layout.plotRight) * 0.5f).coerceIn(layout.plotLeft + 24f, (layout.plotRight - 24f).coerceAtLeast(layout.plotLeft + 24f))
            val initY = ((layout.mainTop + layout.mainBottom) * 0.48f).coerceIn(layout.mainTop + 24f, (layout.mainBottom - 24f).coerceAtLeast(layout.mainTop + 24f))
            val rawPrice = geo.mainYToPrice(initY)
            if (appearance.crosshairMagnet) {
                val barIdx = geo.xToBarIndex(initX)
                val (snapped, tag) = DrawingMath.snapPriceToNearestOhlcWithTag(renderCandles, barIdx, rawPrice)
                val didSnap = tag.isNotEmpty() && snapped != rawPrice
                aimTargetPos = Offset(initX, geo.priceToMainY(snapped).coerceIn(layout.mainTop, layout.mainBottom))
                aimMagnetTag = if (didSnap) tag else ""
            } else {
                aimTargetPos = Offset(initX, initY)
                aimMagnetTag = ""
            }
        }
    }

    LaunchedEffect(isReplayPickingCut, renderCandles.size) {
        if (isReplayPickingCut && renderCandles.isNotEmpty()) {
            clearCrosshair()
            draftDrawing = null
            aimTargetPos = null
            aimMagnetTag = ""
            val minBar = 30.coerceAtMost(renderCandles.lastIndex)
            val vp = viewportSnapshotState?.value ?: viewport
            val layout = computePaneLayout(
                totalW = canvasSizePx.width.toFloat().coerceAtLeast(300f),
                totalH = canvasSizePx.height.toFloat().coerceAtLeast(300f),
                showSubpane = hasSubpane && vp.showSubpane,
                subpaneHeightFraction = vp.subpaneHeightFraction,
                priceAxisWidthPx = priceAxisWidthPx,
                timeAxisHeightPx = timeAxisHeightPx,
                subpaneDividerHeightPx = subpaneDividerHeightPx
            )
            val geo = ChartGeometry.compute(
                candles = renderCandles,
                viewport = vp,
                plotLeft = layout.plotLeft,
                plotRight = layout.plotRight,
                mainTop = layout.mainTop,
                mainBottom = layout.mainBottom,
                subTop = layout.subTop,
                subBottom = layout.subBottom
            )
            val defaultIdx = geo.xToBarIndex(layout.plotLeft + geo.plotWidth * 0.62f)
                .coerceIn(minBar, renderCandles.lastIndex)
            replayPickBarIndex = (replayPickBarIndex ?: defaultIdx).coerceIn(minBar, renderCandles.lastIndex)
        } else {
            replayPickBarIndex = null
        }
    }

    LaunchedEffect(renderCandles.size, plotWidthPx, viewportSnapshotState, viewport) {
        snapshotFlow {
            val vp = viewportSnapshotState?.value ?: viewport
            vp.rightOffsetBars to vp.barSpacingPx
        }.collect { (rightOffset, rawSpacing) ->
            if (renderCandles.isNotEmpty()) {
                val spacing = rawSpacing.coerceIn(3f, 64f)
                val rightEdge = (renderCandles.size - 1).toFloat() + rightOffset
                val leftIdx = (rightEdge - plotWidthPx / spacing).toInt() - 2
                if (leftIdx <= 40) {
                    latestOnLoadMoreHistory()
                }
            }
        }
    }

    val labelTextStyle = remember(textPrimaryColor) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = textPrimaryColor
        )
    }
    val axisTextStyle = remember(textSecondaryColor) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 9.5.sp,
            color = textSecondaryColor
        )
    }
    val countdownTextStyle = remember(axisTextStyle) {
        axisTextStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold)
    }
    val rulerHudTextStyle = remember(axisTextStyle) {
        axisTextStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
    }
    val alertPillTextStyle = remember(labelTextStyle, palette.onWarning) {
        labelTextStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.onWarning)
    }

    val mewStats = remember(visibleIndicators) {
        visibleIndicators.firstNotNullOfOrNull { it.mewStats }
    }
    val hasTopLeftTable = remember(visibleIndicators) {
        visibleIndicators.any { m -> m.tables.any { it.position == PineTablePosition.TOP_LEFT } }
    }

    val currentMinuteBucket = minuteBucketState.longValue
    val deviceTimeZoneLabel = remember(deviceTimeZoneId, currentMinuteBucket) {
        val currentSystemId = TimeZone.getDefault().id
        val activeZone = if (currentSystemId != deviceTimeZoneId) {
            deviceTimeZoneId = currentSystemId
            TimeZone.getTimeZone(currentSystemId)
        } else {
            deviceTimeZone
        }
        CompatTime.formatUtcOffsetLabel(activeZone, currentMinuteBucket * 60_000L)
    }

    LaunchedEffect(canvasSizePx.width, priceAxisWidthPx) {
        if (canvasSizePx.width > 0) {
            plotWidthPx = (canvasSizePx.width - priceAxisWidthPx).coerceAtLeast(100f)
        }
    }

    CompositionLocalProvider(LocalDensity provides chartDensity) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .onSizeChanged { sz ->
                canvasSizePx = sz
                plotWidthPx = (sz.width - priceAxisWidthPx).coerceAtLeast(100f)
            }
    ) {
        val subpaneReserveDp = if (showSubpane) (maxHeight * subpaneFractionUi + 30.dp) else 32.dp
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("multi_pane_chart_canvas")
                .pointerInput(Unit) {
                    fun currentVp(): ChartViewportState = viewportSnapshotState?.value ?: latestStaticViewport
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            if (latestIsImeVisible) return@detectTapGestures
                            val vp = currentVp()
                            val layout = computePaneLayout(
                                size.width.toFloat(),
                                size.height.toFloat(),
                                latestShowSubpane,
                                vp.subpaneHeightFraction,
                                priceAxisWidthPx,
                                timeAxisHeightPx,
                                subpaneDividerHeightPx
                            )
                            val dividerCenterY = layout.mainBottom + subpaneDividerHeightPx * 0.5f
                            val maxPaneBottom = if (latestShowSubpane) layout.subBottom else layout.mainBottom
                            if ((latestIsLaserActive || latestActiveTool.isFreehand) &&
                                offset.x <= layout.plotRight &&
                                offset.y < maxPaneBottom - 6f
                            ) {
                                return@detectTapGestures
                            }
                            flingJob?.cancel()
                            when {
                                latestShowSubpane && abs(offset.y - dividerCenterY) <= 36f -> {
                                    val nextFrac = if (vp.subpaneHeightFraction >= 0.42f) 0.26f else 0.50f
                                    latestOnViewportChange(vp.copy(subpaneHeightFraction = nextFrac))
                                    latestOnSubpaneFractionCommitted(nextFrac)
                                }
                                offset.x > layout.plotRight -> {
                                    // Double-tap Y-axis: reset ONLY price auto-fit
                                    latestOnViewportChange(
                                        vp.copy(
                                            manualPriceScale = 1f,
                                            manualPriceOffset = 0.0,
                                            lockedMinPrice = null,
                                            lockedMaxPrice = null,
                                            autoFit = true
                                        )
                                    )
                                }
                                offset.y >= maxPaneBottom - 6f -> {
                                    // Double-tap X-axis: reset ONLY time scale & offset
                                    latestOnViewportChange(
                                        vp.copy(
                                            barSpacingPx = 14f,
                                            rightOffsetBars = 8f
                                        )
                                    )
                                }
                                else -> {
                                    latestOnViewportChange(
                                        vp.copy(
                                            manualPriceScale = 1f,
                                            manualPriceOffset = 0.0,
                                            lockedMinPrice = null,
                                            lockedMaxPrice = null,
                                            autoFit = true,
                                            rightOffsetBars = 8f
                                        )
                                    )
                                }
                            }
                            clearCrosshair()
                        },
                        onTap = { offset ->
                            if (latestIsImeVisible) return@detectTapGestures
                            val c = latestCandles
                            val vp = currentVp()
                            val layout = computePaneLayout(
                                size.width.toFloat(),
                                size.height.toFloat(),
                                latestShowSubpane,
                                vp.subpaneHeightFraction,
                                priceAxisWidthPx,
                                timeAxisHeightPx,
                                subpaneDividerHeightPx
                            )
                            val geo = ChartGeometry.compute(
                                candles = c,
                                viewport = vp,
                                plotLeft = layout.plotLeft,
                                plotRight = layout.plotRight,
                                mainTop = layout.mainTop,
                                mainBottom = layout.mainBottom,
                                subTop = layout.subTop,
                                subBottom = layout.subBottom
                            )
                            if (latestIsReplayPicking && c.isNotEmpty() && offset.x <= layout.plotRight && offset.y <= layout.mainBottom) {
                                val minBar = 30.coerceAtMost(c.lastIndex)
                                replayPickBarIndex = geo.xToBarIndex(offset.x).coerceIn(minBar, c.lastIndex)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (latestIsRulerActive &&
                                latestActiveTool == DrawingToolType.NONE &&
                                c.isNotEmpty() &&
                                offset.x <= layout.plotRight &&
                                offset.y in layout.mainTop..layout.mainBottom
                            ) {
                                val cx = offset.x.coerceIn(layout.plotLeft, layout.plotRight)
                                val cy = offset.y.coerceIn(layout.mainTop, layout.mainBottom)
                                val barF = geo.xToBarFloat(cx)
                                val timeMs = DrawingMath.barFloatToTime(c, barF, latestTimeframeMs)
                                val rawPrice = geo.mainYToPrice(cy)
                                val magnetMode = if (latestRulerMagnetEnabled) {
                                    if (latestAppearance.magnetMode == MagnetMode.OFF) MagnetMode.WEAK else latestAppearance.magnetMode
                                } else MagnetMode.OFF
                                val (price, snapTag) = DrawingMath.snapPriceWithMagnetMode(
                                    candles = c,
                                    barIdx = geo.xToBarIndex(cx),
                                    rawPrice = rawPrice,
                                    touchYPx = cy,
                                    geo = geo,
                                    magnetMode = magnetMode
                                )
                                when {
                                    rulerBar1 == null || rulerBar2 == null -> {
                                        // Single tap quickly repositions the free crosshair without locking prematurely
                                        rulerCursorBar = barF
                                        rulerCursorPrice = price
                                        rulerCursorTime = timeMs
                                        rulerCursorSnapTag = snapTag
                                    }
                                    else -> {
                                        // Measurement already complete: tapping outside dismisses cleanly
                                        isRulerActive = false
                                        clearRulerPoints()
                                    }
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (latestIsRulerActive &&
                                latestActiveTool == DrawingToolType.NONE &&
                                (offset.x > layout.plotRight || offset.y !in layout.mainTop..layout.mainBottom)
                            ) {
                                isRulerActive = false
                                clearRulerPoints()
                            } else if (latestActiveTool != DrawingToolType.NONE &&
                                !latestActiveTool.isFreehand &&
                                c.isNotEmpty() &&
                                offset.x <= layout.plotRight &&
                                offset.y in layout.mainTop..(if (latestShowSubpane && !latestActiveTool.isMainPaneOnlyTool()) layout.subBottom else layout.mainBottom)
                            ) {
                                val tapSlots = computeSlotsFor(
                                    c = c,
                                    layout = layout,
                                    geo = geo,
                                    showSub = latestShowSubpane,
                                    groups = latestSubpaneGroupInputs,
                                    srcIdx = latestChartSeries.sourceBarIndices
                                )
                                val forcedPane = draftDrawing?.paneId
                                    ?: if (latestActiveTool.isMainPaneOnlyTool()) "main" else null
                                val pane = resolvePaneForY(
                                    y = offset.y,
                                    layout = layout,
                                    geo = geo,
                                    slots = tapSlots,
                                    forcedPaneId = forcedPane
                                )
                                activeAimPaneId = pane.paneId
                                val clampedX = offset.x.coerceIn(layout.plotLeft, layout.plotRight)
                                val clampedY = offset.y.coerceIn(pane.top, pane.bottom)
                                val aimBarF = geo.xToBarFloat(clampedX)
                                val aimBarIdx = geo.xToBarIndex(clampedX)
                                val aimTime = DrawingMath.barFloatToTime(c, aimBarF, latestTimeframeMs)
                                val rawPrice = pane.yToValue(clampedY)
                                val magnetMode = if (pane.paneId == "main" && latestAppearance.crosshairMagnet) latestAppearance.magnetMode else MagnetMode.OFF
                                val (snappedPrice, snapTag) = if (pane.paneId == "main") {
                                    DrawingMath.snapPriceWithMagnetMode(
                                        candles = c,
                                        barIdx = aimBarIdx,
                                        rawPrice = rawPrice,
                                        touchYPx = clampedY,
                                        geo = geo,
                                        magnetMode = magnetMode
                                    )
                                } else {
                                    rawPrice to ""
                                }
                                val didSnap = snapTag.isNotEmpty() && snappedPrice != rawPrice
                                val snappedPos = Offset(clampedX, pane.valueToY(snappedPrice).coerceIn(pane.top, pane.bottom))

                                if (latestDirectDrawMode) {
                                    val curDraft = draftDrawing
                                    when {
                                        latestActiveTool.isMultiVertexPattern -> {
                                            val nextPts = (curDraft?.strokePoints ?: emptyList()) + (aimTime to snappedPrice)
                                            if (nextPts.size >= latestActiveTool.requiredPoints) {
                                                latestOnDrawingCreated(
                                                    DrawingAnchorDragState(
                                                        toolType = latestActiveTool,
                                                        timeMs1 = nextPts.first().first,
                                                        price1 = nextPts.first().second,
                                                        timeMs2 = nextPts.last().first,
                                                        price2 = nextPts.last().second,
                                                        strokePoints = nextPts,
                                                        paneId = pane.paneId
                                                    )
                                                )
                                                draftDrawing = null
                                                draftStep = 1
                                                activeAngleSnapDeg = null
                                                activeAimPaneId = "main"
                                                aimTargetPos = null
                                                aimMagnetTag = ""
                                            } else {
                                                draftDrawing = DrawingAnchorDragState(
                                                    toolType = latestActiveTool,
                                                    timeMs1 = nextPts.first().first,
                                                    price1 = nextPts.first().second,
                                                    timeMs2 = nextPts.last().first,
                                                    price2 = nextPts.last().second,
                                                    strokePoints = nextPts,
                                                    paneId = pane.paneId
                                                )
                                                draftStep = nextPts.size + 1
                                                aimTargetPos = snappedPos
                                                aimMagnetTag = if (didSnap) snapTag else ""
                                            }
                                        }
                                        latestActiveTool.isVariablePolyline -> {
                                            val nextPts = (curDraft?.strokePoints ?: emptyList()) + (aimTime to snappedPrice)
                                            draftDrawing = DrawingAnchorDragState(
                                                toolType = latestActiveTool,
                                                timeMs1 = nextPts.first().first,
                                                price1 = nextPts.first().second,
                                                timeMs2 = nextPts.last().first,
                                                price2 = nextPts.last().second,
                                                strokePoints = nextPts,
                                                paneId = pane.paneId
                                            )
                                            draftStep = nextPts.size + 1
                                            aimTargetPos = snappedPos
                                            aimMagnetTag = if (didSnap) snapTag else ""
                                        }
                                        draftStep == 3 && curDraft != null -> {
                                            val (finalT3, finalP3) = if (latestActiveTool.supportsFreeTimeThirdAnchor) {
                                                aimTime to snappedPrice
                                            } else {
                                                aimTime to DrawingMath.computeParallelChannelOffsetPrice3(
                                                    candles = c,
                                                    timeframeMs = latestTimeframeMs,
                                                    timeMs1 = curDraft.timeMs1,
                                                    price1 = curDraft.price1,
                                                    timeMs2 = curDraft.timeMs2,
                                                    price2 = curDraft.price2,
                                                    rawTimeMs3 = aimTime,
                                                    rawPrice3 = snappedPrice
                                                )
                                            }
                                            latestOnDrawingCreated(curDraft.copy(timeMs3 = finalT3, price3 = finalP3))
                                            draftDrawing = null
                                            draftStep = 1
                                            activeAngleSnapDeg = null
                                            activeAimPaneId = "main"
                                            aimTargetPos = null
                                            aimMagnetTag = ""
                                        }
                                        latestActiveTool.usesDefaultLongShortPlacement -> {
                                            val (tp, sl, t2) = DrawingMath.computeDefaultLongShortPlacement(
                                                isLong = latestActiveTool == DrawingToolType.LONG_POSITION,
                                                entryPrice = snappedPrice,
                                                timeMs1 = aimTime,
                                                candles = c,
                                                barIdx = aimBarIdx,
                                                timeframeMs = latestTimeframeMs,
                                                minTick = latestMinTick
                                            )
                                            latestOnDrawingCreated(
                                                DrawingAnchorDragState(
                                                    toolType = latestActiveTool,
                                                    timeMs1 = aimTime,
                                                    price1 = snappedPrice,
                                                    timeMs2 = t2,
                                                    price2 = tp,
                                                    price3 = sl,
                                                    paneId = pane.paneId
                                                )
                                            )
                                        }
                                        latestActiveTool.isSinglePoint -> {
                                            latestOnDrawingCreated(
                                                DrawingAnchorDragState(
                                                    toolType = latestActiveTool,
                                                    timeMs1 = aimTime,
                                                    price1 = snappedPrice,
                                                    timeMs2 = aimTime,
                                                    price2 = snappedPrice,
                                                    paneId = pane.paneId
                                                )
                                            )
                                        }
                                        else -> {
                                            if (curDraft == null || draftStep == 1) {
                                                draftDrawing = DrawingAnchorDragState(
                                                    toolType = latestActiveTool,
                                                    timeMs1 = aimTime,
                                                    price1 = snappedPrice,
                                                    timeMs2 = aimTime,
                                                    price2 = snappedPrice,
                                                    paneId = pane.paneId
                                                )
                                                draftStep = 2
                                                aimTargetPos = snappedPos
                                                aimMagnetTag = if (didSnap) snapTag else ""
                                            } else if (draftStep == 2 && latestActiveTool.usesDirectThreePointFlow) {
                                                draftDrawing = curDraft.copy(timeMs2 = aimTime, price2 = snappedPrice)
                                                draftStep = 3
                                                aimTargetPos = snappedPos
                                                aimMagnetTag = if (didSnap) snapTag else ""
                                            } else {
                                                latestOnDrawingCreated(curDraft.copy(timeMs2 = aimTime, price2 = snappedPrice))
                                                draftDrawing = null
                                                draftStep = 1
                                                activeAngleSnapDeg = null
                                                activeAimPaneId = "main"
                                                aimTargetPos = null
                                                aimMagnetTag = ""
                                            }
                                        }
                                    }
                                } else {
                                    aimTargetPos = snappedPos
                                    aimMagnetTag = if (didSnap) snapTag else ""
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (latestIsLaserActive &&
                                latestActiveTool == DrawingToolType.NONE &&
                                offset.x <= layout.plotRight
                            ) {
                                // Laser mode handles plot touches in awaitEachGesture as ephemeral screen strokes
                                return@detectTapGestures
                            } else if (latestActiveTool == DrawingToolType.NONE &&
                                c.isNotEmpty() &&
                                offset.x > layout.plotRight &&
                                offset.y in layout.mainTop..layout.mainBottom
                            ) {
                                // 1-tap on main right price scale opens contextual scale menu (%, Invert, Auto, Log, Alert)
                                scaleMenuTappedPrice = geo.mainYToPrice(offset.y.coerceIn(layout.mainTop, layout.mainBottom))
                                showPriceScaleMenu = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (latestActiveTool == DrawingToolType.NONE &&
                                c.isNotEmpty() &&
                                latestShowSubpane &&
                                offset.x > layout.plotRight &&
                                offset.y in layout.subTop..layout.subBottom
                            ) {
                                // 1-tap on subpane right axis pins that exact horizontal level for quick + alert
                                val pinBar = (c.lastIndex).coerceAtLeast(0)
                                applyCrosshairAt(
                                    offset = offset,
                                    barIndex = pinBar,
                                    layout = layout,
                                    geo = geo,
                                    candles = c,
                                    allowMagnet = false
                                )
                            } else if (latestActiveTool == DrawingToolType.NONE) {
                                if (c.isNotEmpty() && offset.x <= layout.plotRight && offset.y in layout.mainTop..layout.mainBottom) {
                                    val tappedAlert = latestPriceAlerts.firstOrNull { rule ->
                                        val thresh = rule.thresholdPrice ?: return@firstOrNull false
                                        abs(offset.y - geo.priceToMainY(thresh)) <= 30f
                                    }
                                    if (tappedAlert != null) {
                                        armedAlertId = if (latestArmedAlertId == tappedAlert.id) null else tappedAlert.id
                                        clearCrosshair()
                                        latestOnSelectDrawing(null)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        return@detectTapGestures
                                    }
                                }
                                if (latestArmedAlertId != null) {
                                    armedAlertId = null
                                }
                                clearCrosshair()
                                val hit = if (latestHideAllDrawings) {
                                    null
                                } else {
                                    val tapSlots = computeSlotsFor(
                                        c = c,
                                        layout = layout,
                                        geo = geo,
                                        showSub = latestShowSubpane,
                                        groups = latestSubpaneGroupInputs,
                                        srcIdx = latestChartSeries.sourceBarIndices
                                    )
                                    val tfVisibleDrawings = latestDrawings
                                        .filter { DrawingMath.isVisibleOnTimeframe(it.timeframeVisibilityJson, latestTimeframe) }
                                        .sortedWith(compareBy<ChartDrawingEntity> { it.zOrder }.thenBy { it.createdAtMs })
                                    DrawingMath.hitTestDrawings(
                                        drawings = tfVisibleDrawings,
                                        touch = offset,
                                        candles = c,
                                        geo = geo,
                                        timeframeMs = latestTimeframeMs,
                                        minTick = latestMinTick,
                                        subpaneSlots = tapSlots
                                    )
                                }
                                latestOnSelectDrawing(hit?.drawingId)
                            }
                        },
                        onLongPress = { offset ->
                            if (latestIsImeVisible || latestIsLaserActive || latestActiveTool.isFreehand) return@detectTapGestures
                            flingJob?.cancel()
                            val c = latestCandles
                            if (c.isNotEmpty()) {
                                val vp = currentVp()
                                val layout = computePaneLayout(
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    latestShowSubpane,
                                    vp.subpaneHeightFraction,
                                    priceAxisWidthPx,
                                    timeAxisHeightPx,
                                    subpaneDividerHeightPx
                                )
                                val geo = ChartGeometry.compute(
                                    candles = c,
                                    viewport = vp,
                                    plotLeft = layout.plotLeft,
                                    plotRight = layout.plotRight,
                                    mainTop = layout.mainTop,
                                    mainBottom = layout.mainBottom,
                                    subTop = layout.subTop,
                                    subBottom = layout.subBottom
                                )
                                val idx = geo.xToBarIndex(offset.x)
                                applyCrosshairAt(
                                    offset = offset,
                                    barIndex = idx,
                                    layout = layout,
                                    geo = geo,
                                    candles = c,
                                    allowMagnet = latestAppearance.crosshairMagnet
                                )
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    fun currentVp(): ChartViewportState = viewportSnapshotState?.value ?: latestStaticViewport
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestIsImeVisible) {
                            down.consume()
                            return@awaitEachGesture
                        }
                        flingJob?.cancel()

                        val isAxisDrag = down.position.x > (size.width - priceAxisWidthPx)
                        var currentVp = currentVp()
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var accumPanX = 0f
                        var accumPanY = 0f
                        val startedAutoFit = currentVp.autoFit
                        var unlockedVerticalPan = !currentVp.autoFit
                        var wasPinching = false

                        val initialLayout = computePaneLayout(
                            size.width.toFloat(),
                            size.height.toFloat(),
                            latestShowSubpane,
                            currentVp.subpaneHeightFraction,
                            priceAxisWidthPx,
                            timeAxisHeightPx,
                            subpaneDividerHeightPx
                        )
                        val maxPaneBottomInitial = if (latestShowSubpane) initialLayout.subBottom else initialLayout.mainBottom
                        val isDividerDrag = latestShowSubpane &&
                            abs(down.position.y - (initialLayout.mainBottom + subpaneDividerHeightPx * 0.5f)) <= 32f
                        val isTimeAxisDrag = !isAxisDrag && !isDividerDrag && down.position.y >= maxPaneBottomInitial - 6f
                        val isAnyRulerCandidate = !isAxisDrag &&
                            !isDividerDrag &&
                            !isTimeAxisDrag &&
                            !latestIsReplayPicking &&
                            latestActiveTool == DrawingToolType.NONE &&
                            latestIsRulerActive &&
                            latestCandles.isNotEmpty() &&
                            down.position.x <= initialLayout.plotRight &&
                            down.position.y in initialLayout.mainTop..initialLayout.mainBottom
                        val isLaserDraw = !isAxisDrag &&
                            !isDividerDrag &&
                            !isTimeAxisDrag &&
                            !isAnyRulerCandidate &&
                            !latestIsReplayPicking &&
                            latestActiveTool == DrawingToolType.NONE &&
                            latestIsLaserActive &&
                            down.position.x <= initialLayout.plotRight &&
                            down.position.y in initialLayout.mainTop..maxPaneBottomInitial
                        var rulerDragStarted = false
                        var draggingRulerEndpoint = 2 // 1=P1, 2=P2, 3=move box, 4=trackpad free crosshair
                        var rulerBoxStartB1 = 0f
                        var rulerBoxStartB2 = 0f
                        var rulerBoxStartP1 = 0.0
                        var rulerBoxStartP2 = 0.0
                        var rulerBoxOriginBar = 0f
                        var rulerBoxOriginPrice = 0.0
                        var rulerTrackStartCursorX = 0f
                        var rulerTrackStartCursorY = 0f
                        var lastRulerSnapSig = ""

                        val initialGeo = ChartGeometry.compute(
                            candles = latestCandles,
                            viewport = currentVp,
                            plotLeft = initialLayout.plotLeft,
                            plotRight = initialLayout.plotRight,
                            mainTop = initialLayout.mainTop,
                            mainBottom = initialLayout.mainBottom,
                            subTop = initialLayout.subTop,
                            subBottom = initialLayout.subBottom
                        )

                        // Thumb-free aim coordinate: 60dp above touch point so finger never occludes anchor
                        fun thumbFreeAim(
                            touch: Offset,
                            layout: PaneLayout,
                            applyOffset: Boolean = true,
                            minY: Float = layout.mainTop,
                            maxY: Float = layout.mainBottom
                        ): Offset {
                            val offset = if (applyOffset) drawingThumbOffsetPx else 0f
                            return Offset(
                                x = touch.x.coerceIn(layout.plotLeft, layout.plotRight),
                                y = (touch.y - offset).coerceIn(minY, maxY)
                            )
                        }

                        // Track magnet OHLC snap tag transitions cleanly for subtle haptic tick
                        var lastSnapSignature = ""
                        fun resolveSnapWithHaptic(candles: List<Candle>, geo: ChartGeometry, aim: Offset, allowMagnet: Boolean): Triple<Double, String, Boolean> {
                            val raw = geo.mainYToPrice(aim.y)
                            val mode = if (allowMagnet) latestAppearance.magnetMode else MagnetMode.OFF
                            if (mode == MagnetMode.OFF) {
                                lastSnapSignature = ""
                                return Triple(raw, "", false)
                            }
                            val barIdx = geo.xToBarIndex(aim.x)
                            val (snapped, tag) = DrawingMath.snapPriceWithMagnetMode(
                                candles = candles,
                                barIdx = barIdx,
                                rawPrice = raw,
                                touchYPx = aim.y,
                                geo = geo,
                                magnetMode = mode
                            )
                            val didSnap = tag.isNotEmpty() && snapped != raw
                            if (didSnap) {
                                val sig = "$barIdx:$tag"
                                if (sig != lastSnapSignature) {
                                    lastSnapSignature = sig
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else {
                                lastSnapSignature = ""
                            }
                            return Triple(snapped, if (didSnap) tag else "", didSnap)
                        }

                        val initialSlots = computeSlotsFor(
                            c = latestCandles,
                            layout = initialLayout,
                            geo = initialGeo,
                            showSub = latestShowSubpane,
                            groups = latestSubpaneGroupInputs,
                            srcIdx = latestChartSeries.sourceBarIndices
                        )

                        // Check if dragging an anchor handle (1..3) or whole drawing body (0) of the selected unlocked drawing
                        var editingTarget: Pair<ChartDrawingEntity, Int>? = null
                        var downBarFloat = 0f
                        var downPrice = 0.0
                        var origBar1 = 0f
                        var origBar2 = 0f
                        var origBar3 = 0f
                        var anchorDragStarted = false
                        if (!isDividerDrag && !isTimeAxisDrag && !isAnyRulerCandidate && !isLaserDraw && !latestHideAllDrawings && !latestLockAllDrawings && latestActiveTool == DrawingToolType.NONE && latestSelectedDrawingId != null && !isAxisDrag && latestCandles.isNotEmpty()) {
                            val selectedEntity = latestDrawings.firstOrNull { it.id == latestSelectedDrawingId }
                            if (selectedEntity != null &&
                                !selectedEntity.isLocked &&
                                DrawingMath.isVisibleOnTimeframe(selectedEntity.timeframeVisibilityJson, latestTimeframe)
                            ) {
                                val hit = DrawingMath.hitTestDrawings(
                                    drawings = listOf(selectedEntity),
                                    touch = down.position,
                                    candles = latestCandles,
                                    geo = initialGeo,
                                    timeframeMs = latestTimeframeMs,
                                    minTick = latestMinTick,
                                    tolerancePx = 44f,
                                    handleTolerancePx = 54f,
                                    subpaneSlots = initialSlots
                                )
                                if (hit != null) {
                                    val editDownPane = resolvePaneForY(
                                        y = down.position.y,
                                        layout = initialLayout,
                                        geo = initialGeo,
                                        slots = initialSlots,
                                        forcedPaneId = selectedEntity.paneId
                                    )
                                    editingTarget = selectedEntity to hit.anchorIndex
                                    downBarFloat = initialGeo.xToBarFloat(down.position.x)
                                    downPrice = editDownPane.yToValue(down.position.y.coerceIn(editDownPane.top, editDownPane.bottom))
                                    origBar1 = DrawingMath.timeToBarFloat(latestCandles, selectedEntity.timeMs1, latestTimeframeMs)
                                    origBar2 = DrawingMath.timeToBarFloat(latestCandles, selectedEntity.timeMs2, latestTimeframeMs)
                                    origBar3 = if (selectedEntity.timeMs3 > 0L) {
                                        DrawingMath.timeToBarFloat(latestCandles, selectedEntity.timeMs3, latestTimeframeMs)
                                    } else 0f
                                    if (hit.anchorIndex > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }

                        // Check if dragging an ARMED (unlocked) price alert horizontal line
                        var alertDragTargetId: Long? = null
                        var alertDragStarted = false
                        val curArmedAlertId = latestArmedAlertId
                        if (!isDividerDrag &&
                            !isTimeAxisDrag &&
                            !isAnyRulerCandidate &&
                            !isLaserDraw &&
                            editingTarget == null &&
                            latestActiveTool == DrawingToolType.NONE &&
                            !isAxisDrag &&
                            latestCandles.isNotEmpty() &&
                            curArmedAlertId != null &&
                            down.position.x <= initialLayout.plotRight &&
                            down.position.y <= initialLayout.mainBottom
                        ) {
                            val armedRule = latestPriceAlerts.firstOrNull { it.id == curArmedAlertId }
                            val thresh = armedRule?.thresholdPrice
                            if (armedRule != null && thresh != null && abs(down.position.y - initialGeo.priceToMainY(thresh)) <= 30f) {
                                alertDragTargetId = armedRule.id
                            }
                        }

                        // Check if dragging the Replay cut line handle
                        var isReplayLineDrag = false
                        if (!isDividerDrag &&
                            !isTimeAxisDrag &&
                            !isAxisDrag &&
                            latestIsReplayPicking &&
                            latestCandles.isNotEmpty() &&
                            down.position.x <= initialLayout.plotRight &&
                            down.position.y <= initialLayout.mainBottom
                        ) {
                            val curPick = latestReplayPickIdx
                            if (curPick != null) {
                                val cutX = initialGeo.barToX(curPick.toFloat())
                                if (abs(down.position.x - cutX) <= 56f) {
                                    isReplayLineDrag = true
                                    down.consume()
                                }
                            }
                        }

                        // Active drawing gesture: Freehand (BRUSH/HIGHLIGHTER) draws directly; non-freehand moves the persistent '+' crosshair
                        val maxDrawBottomInitial = if (latestShowSubpane && !latestActiveTool.isMainPaneOnlyTool()) maxPaneBottomInitial else initialLayout.mainBottom
                        val isActiveDrawingGesture = !isDividerDrag &&
                            !isTimeAxisDrag &&
                            !isAxisDrag &&
                            !isAnyRulerCandidate &&
                            !latestIsReplayPicking &&
                            !isReplayLineDrag &&
                            alertDragTargetId == null &&
                            latestActiveTool != DrawingToolType.NONE &&
                            latestCandles.isNotEmpty() &&
                            down.position.x <= initialLayout.plotRight &&
                            down.position.y <= maxDrawBottomInitial

                        val activeDrawTool = if (isActiveDrawingGesture) latestActiveTool else DrawingToolType.NONE
                        val isBrushDraw = isActiveDrawingGesture && activeDrawTool.isFreehand
                        val isDirectNonBrushDraw = isActiveDrawingGesture &&
                            !isBrushDraw &&
                            latestDirectDrawMode &&
                            !activeDrawTool.isMultiVertexPattern &&
                            !activeDrawTool.isVariablePolyline
                        val isAimCrosshairDrag = isActiveDrawingGesture && !isBrushDraw && !isDirectNonBrushDraw
                        val initialDrawPane = if (isActiveDrawingGesture) {
                            val forced = draftDrawing?.paneId ?: if (activeDrawTool.isMainPaneOnlyTool()) "main" else null
                            resolvePaneForY(down.position.y, initialLayout, initialGeo, initialSlots, forcedPaneId = forced)
                        } else {
                            ResolvedPaneTarget("main", initialLayout.mainTop, initialLayout.mainBottom, { p -> initialGeo.priceToMainY(p) }, { py -> initialGeo.mainYToPrice(py) })
                        }
                        val activeBrushPaneId = initialDrawPane.paneId
                        var aimDragMoved = false
                        var aimCancelledByPinch = false
                        var brushCancelledByPinch = false
                        var laserCancelledByPinch = false
                        var directDragStarted = false
                        var directAnchor2Set = false
                        var prevAimDragTouch = down.position
                        var curAimRawPos = aimTargetPos ?: Offset(
                            down.position.x.coerceIn(initialLayout.plotLeft, initialLayout.plotRight),
                            down.position.y.coerceIn(initialDrawPane.top, initialDrawPane.bottom)
                        )
                        var drawAnchor1TimeMs = 0L
                        var drawAnchor1Price = 0.0
                        var brushLastTouch = down.position
                        val brushPoints = if (isBrushDraw) {
                            val b0 = initialGeo.xToBarFloat(down.position.x)
                            val t0 = DrawingMath.barFloatToTime(latestCandles, b0, latestTimeframeMs)
                            val p0 = initialDrawPane.yToValue(down.position.y.coerceIn(initialDrawPane.top, initialDrawPane.bottom))
                            drawAnchor1TimeMs = t0
                            drawAnchor1Price = p0
                            mutableListOf(t0 to p0)
                        } else null
                        val laserInitialPane = if (isLaserDraw) {
                            resolvePaneForY(down.position.y, initialLayout, initialGeo, initialSlots)
                        } else {
                            ResolvedPaneTarget("main", initialLayout.mainTop, initialLayout.mainBottom, { p -> initialGeo.priceToMainY(p) }, { py -> initialGeo.mainYToPrice(py) })
                        }
                        val activeLaserPaneId = laserInitialPane.paneId
                        var laserLastTouch = Offset(
                            down.position.x.coerceIn(initialLayout.plotLeft, initialLayout.plotRight),
                            down.position.y.coerceIn(laserInitialPane.top, laserInitialPane.bottom)
                        )
                        val laserAnchorPoints = if (isLaserDraw && latestCandles.isNotEmpty()) {
                            val b0 = initialGeo.xToBarFloat(laserLastTouch.x)
                            val t0 = DrawingMath.barFloatToTime(latestCandles, b0, latestTimeframeMs)
                            val p0 = laserInitialPane.yToValue(laserLastTouch.y)
                            mutableListOf(LaserAnchorPoint(t0, p0))
                        } else null
                        val laserFallbackPoints = if (isLaserDraw && latestCandles.isEmpty()) {
                            mutableListOf(laserLastTouch)
                        } else null

                        if (isBrushDraw && brushPoints != null) {
                            down.consume()
                            draftDrawing = DrawingAnchorDragState(
                                toolType = activeDrawTool,
                                timeMs1 = drawAnchor1TimeMs,
                                price1 = drawAnchor1Price,
                                timeMs2 = drawAnchor1TimeMs,
                                price2 = drawAnchor1Price,
                                strokePoints = brushPoints.toList(),
                                paneId = activeBrushPaneId
                            )
                        } else if (isLaserDraw && (laserAnchorPoints != null || laserFallbackPoints != null)) {
                            down.consume()
                            activeLaserStroke = EphemeralLaserStroke(
                                id = nextLaserStrokeId++,
                                points = laserAnchorPoints?.toList().orEmpty(),
                                paneId = activeLaserPaneId,
                                colorHex = latestLaserColorHex,
                                strokeWidthDp = 4f,
                                endedAtMs = null,
                                fallbackScreenPoints = laserFallbackPoints?.toList().orEmpty()
                            )
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.isEmpty()) break

                            val c = latestCandles
                            val layout = computePaneLayout(
                                size.width.toFloat(),
                                size.height.toFloat(),
                                latestShowSubpane,
                                currentVp.subpaneHeightFraction,
                                priceAxisWidthPx,
                                timeAxisHeightPx,
                                subpaneDividerHeightPx
                            )

                            if (isDividerDrag && pressedChanges.size == 1) {
                                val pos = pressedChanges.first().position
                                val usableH = (size.height.toFloat() - timeAxisHeightPx - subpaneDividerHeightPx).coerceAtLeast(180f)
                                val newFrac = (1f - (pos.y - layout.mainTop) / usableH).coerceIn(0.14f, 0.68f)
                                currentVp = currentVp.copy(subpaneHeightFraction = newFrac)
                                latestOnViewportChange(currentVp)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            if (pressedChanges.size == 1 && alertDragTargetId != null && c.isNotEmpty()) {
                                val pos = pressedChanges.first().position
                                val moveDist = kotlin.math.hypot(pos.x - down.position.x, pos.y - down.position.y)
                                if (alertDragStarted || moveDist > 8f) {
                                    alertDragStarted = true
                                    val geo = ChartGeometry.compute(
                                        candles = c,
                                        viewport = currentVp,
                                        plotLeft = layout.plotLeft,
                                        plotRight = layout.plotRight,
                                        mainTop = layout.mainTop,
                                        mainBottom = layout.mainBottom,
                                        subTop = layout.subTop,
                                        subBottom = layout.subBottom
                                    )
                                    val aim = thumbFreeAim(pos, layout, applyOffset = true)
                                    val rawPrice = geo.mainYToPrice(aim.y)
                                    liveMovedAlert = alertDragTargetId to rawPrice
                                    aimTargetPos = aim
                                    aimMagnetTag = ""
                                    loupeFocusPos = aim
                                    loupeFocusBarFloat = geo.xToBarFloat(aim.x)
                                    loupeFocusPrice = rawPrice
                                    loupeMagnetSnapped = false
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                                continue
                            }

                            if (pressedChanges.size == 1 && isReplayLineDrag && c.isNotEmpty()) {
                                val pos = pressedChanges.first().position
                                val geo = ChartGeometry.compute(
                                    candles = c,
                                    viewport = currentVp,
                                    plotLeft = layout.plotLeft,
                                    plotRight = layout.plotRight,
                                    mainTop = layout.mainTop,
                                    mainBottom = layout.mainBottom,
                                    subTop = layout.subTop,
                                    subBottom = layout.subBottom
                                )
                                val minBar = 30.coerceAtMost(c.lastIndex)
                                replayPickBarIndex = geo.xToBarIndex(pos.x).coerceIn(minBar, c.lastIndex)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            if (pressedChanges.size == 1 && editingTarget != null && c.isNotEmpty()) {
                                val pos = pressedChanges.first().position
                                val moveDist = kotlin.math.hypot(pos.x - down.position.x, pos.y - down.position.y)
                                if (anchorDragStarted || moveDist > 8f) {
                                    anchorDragStarted = true
                                    val geo = ChartGeometry.compute(
                                        candles = c,
                                        viewport = currentVp,
                                        plotLeft = layout.plotLeft,
                                        plotRight = layout.plotRight,
                                        mainTop = layout.mainTop,
                                        mainBottom = layout.mainBottom,
                                        subTop = layout.subTop,
                                        subBottom = layout.subBottom
                                    )
                                    val (origEnt, anchorIdx) = editingTarget
                                    val isHandleDrag = anchorIdx != 0
                                    val curSlots = computeSlotsFor(
                                        c = c,
                                        layout = layout,
                                        geo = geo,
                                        showSub = latestShowSubpane,
                                        groups = latestSubpaneGroupInputs,
                                        srcIdx = latestChartSeries.sourceBarIndices
                                    )
                                    val editPane = resolvePaneForY(
                                        y = pos.y,
                                        layout = layout,
                                        geo = geo,
                                        slots = curSlots,
                                        forcedPaneId = origEnt.paneId
                                    )
                                    val aim = thumbFreeAim(pos, layout, applyOffset = isHandleDrag, minY = editPane.top, maxY = editPane.bottom)
                                    val curBarFloat = geo.xToBarFloat(aim.x)
                                    val rawPrice = editPane.yToValue(aim.y)
                                    val (snappedPrice, snapTag, didSnap) = if (origEnt.paneId == "main") {
                                        resolveSnapWithHaptic(
                                            c,
                                            geo,
                                            aim,
                                            allowMagnet = isHandleDrag && latestAppearance.crosshairMagnet
                                        )
                                    } else {
                                        Triple(rawPrice, "", false)
                                    }

                                    var displayAim = aim
                                    var displayBarFloat = curBarFloat
                                    var displayPrice = snappedPrice
                                    var displaySnapTag = snapTag
                                    var displayDidSnap = didSnap

                                    val dragTool = DrawingToolType.fromName(origEnt.toolType)
                                    val storedPts = DrawingMath.resolveStoredVertices(origEnt)
                                    val updated = when {
                                        anchorIdx == 0 -> {
                                            activeAngleSnapDeg = null
                                            val deltaBars = curBarFloat - downBarFloat
                                            val deltaPrice = rawPrice - downPrice
                                            val t1 = DrawingMath.barFloatToTime(c, origBar1 + deltaBars, latestTimeframeMs)
                                            val t2 = DrawingMath.barFloatToTime(c, origBar2 + deltaBars, latestTimeframeMs)
                                            val t3 = if (origEnt.timeMs3 > 0L) {
                                                DrawingMath.barFloatToTime(c, origBar3 + deltaBars, latestTimeframeMs)
                                            } else 0L
                                            val dt = t1 - origEnt.timeMs1
                                            val shiftedLabel = if (dragTool.isFreehand && origEnt.labelText.startsWith("BRUSH:")) {
                                                DrawingMath.shiftBrushPoints(origEnt.labelText, dt, deltaPrice)
                                            } else origEnt.labelText
                                            val shiftedPointsJson = if (storedPts.isNotEmpty()) {
                                                DrawingJsonCodec.encodePointsJson(storedPts.map { (vt, vp) -> (vt + dt) to (vp + deltaPrice) })
                                            } else origEnt.pointsJson
                                            origEnt.copy(
                                                timeMs1 = t1,
                                                price1 = origEnt.price1 + deltaPrice,
                                                timeMs2 = t2,
                                                price2 = origEnt.price2 + deltaPrice,
                                                timeMs3 = t3,
                                                price3 = if (origEnt.price3 != 0.0) origEnt.price3 + deltaPrice else 0.0,
                                                labelText = shiftedLabel,
                                                pointsJson = shiftedPointsJson
                                            )
                                        }
                                        anchorIdx >= 1 &&
                                            (dragTool.isMultiVertexPattern || dragTool.isVariablePolyline) &&
                                            (anchorIdx - 1) in storedPts.indices -> {
                                            activeAngleSnapDeg = null
                                            val vIdx = anchorIdx - 1
                                            val newVt = DrawingMath.barFloatToTime(c, curBarFloat, latestTimeframeMs)
                                            val nextPts = storedPts.toMutableList()
                                            nextPts[vIdx] = newVt to snappedPrice
                                            origEnt.copy(
                                                timeMs1 = nextPts.first().first,
                                                price1 = nextPts.first().second,
                                                timeMs2 = nextPts.last().first,
                                                price2 = nextPts.last().second,
                                                pointsJson = DrawingJsonCodec.encodePointsJson(nextPts)
                                            )
                                        }
                                        anchorIdx == 1 -> {
                                            activeAngleSnapDeg = null
                                            val newT1 = DrawingMath.barFloatToTime(c, curBarFloat, latestTimeframeMs)
                                            if (dragTool == DrawingToolType.LONG_POSITION || dragTool == DrawingToolType.SHORT_POSITION) {
                                                val isLong = dragTool == DrawingToolType.LONG_POSITION
                                                val (sl, tp) = DrawingMath.computeLongShortTargets(
                                                    isLong = isLong,
                                                    entry = origEnt.price1,
                                                    price2 = origEnt.price2,
                                                    price3 = origEnt.price3,
                                                    minTick = latestMinTick
                                                )
                                                val clampedEntry = DrawingMath.clampLongShortEntryMove(
                                                    isLong = isLong,
                                                    newEntry = snappedPrice,
                                                    sl = sl,
                                                    tp = tp,
                                                    minTick = latestMinTick
                                                )
                                                displayPrice = clampedEntry
                                                displayAim = Offset(
                                                    displayAim.x,
                                                    editPane.valueToY(clampedEntry).coerceIn(editPane.top, editPane.bottom)
                                                )
                                                origEnt.copy(
                                                    timeMs1 = newT1,
                                                    price1 = clampedEntry,
                                                    price2 = tp,
                                                    price3 = sl
                                                )
                                            } else {
                                                origEnt.copy(timeMs1 = newT1, price1 = snappedPrice)
                                            }
                                        }
                                        anchorIdx == 2 -> {
                                            val newT2: Long
                                            val newP2: Double
                                            if (origEnt.paneId == "main" && latestAngleSnapEnabled && dragTool.supportsAngleSnap) {
                                                val b1 = DrawingMath.timeToBarFloat(c, origEnt.timeMs1, latestTimeframeMs)
                                                val snapRes = DrawingMath.snapEndpointAngle45(
                                                    geo = geo,
                                                    x1 = geo.barToX(b1),
                                                    y1 = geo.priceToMainY(origEnt.price1),
                                                    rawX2 = aim.x,
                                                    rawY2 = aim.y
                                                )
                                                displayBarFloat = snapRes.barFloat
                                                newP2 = snapRes.price
                                                newT2 = DrawingMath.barFloatToTime(c, snapRes.barFloat, latestTimeframeMs)
                                                displayPrice = newP2
                                                displaySnapTag = "${snapRes.snapDegrees}°"
                                                displayDidSnap = false
                                                activeAngleSnapDeg = snapRes.snapDegrees
                                                displayAim = Offset(
                                                    geo.barToX(snapRes.barFloat).coerceIn(layout.plotLeft, layout.plotRight),
                                                    geo.priceToMainY(newP2).coerceIn(editPane.top, editPane.bottom)
                                                )
                                            } else {
                                                activeAngleSnapDeg = null
                                                newT2 = DrawingMath.barFloatToTime(c, curBarFloat, latestTimeframeMs)
                                                newP2 = snappedPrice
                                            }
                                            if (dragTool == DrawingToolType.LONG_POSITION || dragTool == DrawingToolType.SHORT_POSITION) {
                                                val isLong = dragTool == DrawingToolType.LONG_POSITION
                                                val (resolvedSl, _) = DrawingMath.computeLongShortTargets(
                                                    isLong,
                                                    origEnt.price1,
                                                    origEnt.price2,
                                                    origEnt.price3,
                                                    latestMinTick
                                                )
                                                val clampedTp = DrawingMath.clampLongShortTpMove(
                                                    isLong = isLong,
                                                    entry = origEnt.price1,
                                                    newTp = newP2,
                                                    minTick = latestMinTick
                                                )
                                                displayPrice = clampedTp
                                                displayAim = Offset(
                                                    displayAim.x,
                                                    editPane.valueToY(clampedTp).coerceIn(editPane.top, editPane.bottom)
                                                )
                                                origEnt.copy(timeMs2 = newT2, price2 = clampedTp, price3 = resolvedSl)
                                            } else {
                                                origEnt.copy(timeMs2 = newT2, price2 = newP2)
                                            }
                                        }
                                        else -> {
                                            activeAngleSnapDeg = null
                                            val newT3 = DrawingMath.barFloatToTime(c, curBarFloat, latestTimeframeMs)
                                            when {
                                                dragTool == DrawingToolType.LONG_POSITION || dragTool == DrawingToolType.SHORT_POSITION -> {
                                                    val isLong = dragTool == DrawingToolType.LONG_POSITION
                                                    val (_, resolvedTp) = DrawingMath.computeLongShortTargets(
                                                        isLong,
                                                        origEnt.price1,
                                                        origEnt.price2,
                                                        origEnt.price3,
                                                        latestMinTick
                                                    )
                                                    val clampedSl = DrawingMath.clampLongShortSlMove(
                                                        isLong = isLong,
                                                        entry = origEnt.price1,
                                                        newSl = snappedPrice,
                                                        minTick = latestMinTick
                                                    )
                                                    displayPrice = clampedSl
                                                    displayAim = Offset(
                                                        displayAim.x,
                                                        editPane.valueToY(clampedSl).coerceIn(editPane.top, editPane.bottom)
                                                    )
                                                    origEnt.copy(
                                                        timeMs2 = newT3,
                                                        price2 = resolvedTp,
                                                        price3 = clampedSl
                                                    )
                                                }
                                                dragTool.supportsOffsetParallelChannel -> {
                                                    val offsetP3 = DrawingMath.computeParallelChannelOffsetPrice3(
                                                        candles = c,
                                                        timeframeMs = latestTimeframeMs,
                                                        timeMs1 = origEnt.timeMs1,
                                                        price1 = origEnt.price1,
                                                        timeMs2 = origEnt.timeMs2,
                                                        price2 = origEnt.price2,
                                                        rawTimeMs3 = newT3,
                                                        rawPrice3 = snappedPrice
                                                    )
                                                    origEnt.copy(timeMs3 = newT3, price3 = offsetP3)
                                                }
                                                dragTool.supportsFreeTimeThirdAnchor -> {
                                                    origEnt.copy(timeMs3 = newT3, price3 = snappedPrice)
                                                }
                                                else -> {
                                                    origEnt.copy(price3 = snappedPrice)
                                                }
                                            }
                                        }
                                    }
                                    liveEditedDrawing = updated
                                    if (isHandleDrag) {
                                        activeAimPaneId = editPane.paneId
                                        aimTargetPos = Offset(displayAim.x, editPane.valueToY(displayPrice).coerceIn(editPane.top, editPane.bottom))
                                        aimMagnetTag = displaySnapTag
                                    } else {
                                        activeAimPaneId = "main"
                                        aimTargetPos = null
                                        aimMagnetTag = ""
                                    }
                                    loupeFocusPos = displayAim
                                    loupeFocusBarFloat = displayBarFloat
                                    loupeFocusPrice = if (anchorIdx == 0) rawPrice else displayPrice
                                    loupeMagnetSnapped = displayDidSnap
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                                continue
                            }

                            if (pressedChanges.size >= 2) {
                                editingTarget = null
                                anchorDragStarted = false
                                liveEditedDrawing = null
                                alertDragTargetId = null
                                alertDragStarted = false
                                liveMovedAlert = null
                                aimTargetPos = null
                                loupeFocusPos = null
                            }

                            if (pressedChanges.size >= 2 && (isAimCrosshairDrag || isDirectNonBrushDraw || isBrushDraw || isLaserDraw)) {
                                aimCancelledByPinch = true
                                loupeFocusPos = null
                                if (isBrushDraw && !brushCancelledByPinch) {
                                    brushCancelledByPinch = true
                                    draftDrawing = null
                                }
                                if (isLaserDraw && !laserCancelledByPinch) {
                                    laserCancelledByPinch = true
                                    activeLaserStroke = null
                                }
                            }

                            if (pressedChanges.size == 1 && isLaserDraw && !laserCancelledByPinch) {
                                val pos = pressedChanges.first().position
                                val geo = ChartGeometry.compute(
                                    candles = c,
                                    viewport = currentVp,
                                    plotLeft = layout.plotLeft,
                                    plotRight = layout.plotRight,
                                    mainTop = layout.mainTop,
                                    mainBottom = layout.mainBottom,
                                    subTop = layout.subTop,
                                    subBottom = layout.subBottom
                                )
                                val curSlots = computeSlotsFor(
                                    c = c,
                                    layout = layout,
                                    geo = geo,
                                    showSub = latestShowSubpane,
                                    groups = latestSubpaneGroupInputs,
                                    srcIdx = latestChartSeries.sourceBarIndices
                                )
                                val laserPane = resolvePaneForY(pos.y, layout, geo, curSlots, forcedPaneId = activeLaserPaneId)
                                val clampedPos = Offset(
                                    pos.x.coerceIn(layout.plotLeft, layout.plotRight),
                                    pos.y.coerceIn(laserPane.top, laserPane.bottom)
                                )
                                val distPt = kotlin.math.hypot(clampedPos.x - laserLastTouch.x, clampedPos.y - laserLastTouch.y)
                                if (distPt >= 4f) {
                                    laserLastTouch = clampedPos
                                    if (laserAnchorPoints != null && c.isNotEmpty()) {
                                        val b = geo.xToBarFloat(clampedPos.x)
                                        val t = DrawingMath.barFloatToTime(c, b, latestTimeframeMs)
                                        val p = laserPane.yToValue(clampedPos.y)
                                        laserAnchorPoints.add(LaserAnchorPoint(t, p))
                                        activeLaserStroke = activeLaserStroke?.copy(points = laserAnchorPoints.toList())
                                    } else if (laserFallbackPoints != null) {
                                        laserFallbackPoints.add(clampedPos)
                                        activeLaserStroke = activeLaserStroke?.copy(fallbackScreenPoints = laserFallbackPoints.toList())
                                    }
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            if (pressedChanges.size == 1 && isActiveDrawingGesture && !aimCancelledByPinch && !brushCancelledByPinch && c.isNotEmpty()) {
                                val pos = pressedChanges.first().position
                                val geo = ChartGeometry.compute(
                                    candles = c,
                                    viewport = currentVp,
                                    plotLeft = layout.plotLeft,
                                    plotRight = layout.plotRight,
                                    mainTop = layout.mainTop,
                                    mainBottom = layout.mainBottom,
                                    subTop = layout.subTop,
                                    subBottom = layout.subBottom
                                )
                                val curSlots = computeSlotsFor(
                                    c = c,
                                    layout = layout,
                                    geo = geo,
                                    showSub = latestShowSubpane,
                                    groups = latestSubpaneGroupInputs,
                                    srcIdx = latestChartSeries.sourceBarIndices
                                )
                                if (isBrushDraw && brushPoints != null) {
                                    val brushPane = resolvePaneForY(pos.y, layout, geo, curSlots, forcedPaneId = activeBrushPaneId)
                                    val distPt = kotlin.math.hypot(pos.x - brushLastTouch.x, pos.y - brushLastTouch.y)
                                    if (distPt >= 8f) {
                                        brushLastTouch = pos
                                        val cx = pos.x.coerceIn(layout.plotLeft, layout.plotRight)
                                        val cy = pos.y.coerceIn(brushPane.top, brushPane.bottom)
                                        val bt = DrawingMath.barFloatToTime(c, geo.xToBarFloat(cx), latestTimeframeMs)
                                        val bp = brushPane.yToValue(cy)
                                        brushPoints.add(bt to bp)
                                        draftDrawing = DrawingAnchorDragState(
                                            toolType = activeDrawTool,
                                            timeMs1 = drawAnchor1TimeMs,
                                            price1 = drawAnchor1Price,
                                            timeMs2 = bt,
                                            price2 = bp,
                                            strokePoints = brushPoints.toList(),
                                            paneId = activeBrushPaneId
                                        )
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    continue
                                } else if (isDirectNonBrushDraw) {
                                    val forcedPane = draftDrawing?.paneId
                                        ?: if (activeDrawTool.isMainPaneOnlyTool()) "main" else initialDrawPane.paneId
                                    val directPane = resolvePaneForY(pos.y, layout, geo, curSlots, forcedPaneId = forcedPane)
                                    activeAimPaneId = directPane.paneId
                                    val moveDist = kotlin.math.hypot(pos.x - down.position.x, pos.y - down.position.y)
                                    if (!directDragStarted && moveDist > 8f) {
                                        directDragStarted = true
                                        if (draftStep == 1 || draftDrawing == null) {
                                            val p1Pos = thumbFreeAim(down.position, layout, applyOffset = false, minY = directPane.top, maxY = directPane.bottom)
                                            val p1BarF = geo.xToBarFloat(p1Pos.x)
                                            val p1Time = DrawingMath.barFloatToTime(c, p1BarF, latestTimeframeMs)
                                            val (p1Price, _, _) = if (directPane.paneId == "main") {
                                                resolveSnapWithHaptic(
                                                    c,
                                                    geo,
                                                    p1Pos,
                                                    allowMagnet = latestAppearance.crosshairMagnet
                                                )
                                            } else {
                                                Triple(directPane.yToValue(p1Pos.y), "", false)
                                            }
                                            draftStep = 2
                                            draftDrawing = DrawingAnchorDragState(
                                                toolType = activeDrawTool,
                                                timeMs1 = p1Time,
                                                price1 = p1Price,
                                                timeMs2 = p1Time,
                                                price2 = p1Price,
                                                paneId = directPane.paneId
                                            )
                                        }
                                    }
                                    if (directDragStarted) {
                                        val curDraft = draftDrawing
                                        val aim = thumbFreeAim(pos, layout, applyOffset = false, minY = directPane.top, maxY = directPane.bottom)
                                        if (curDraft != null && draftStep == 3) {
                                            val barF3 = geo.xToBarFloat(aim.x)
                                            val rawT3 = DrawingMath.barFloatToTime(c, barF3, latestTimeframeMs)
                                            val (snappedP3, snapTag, didSnap) = if (directPane.paneId == "main") {
                                                resolveSnapWithHaptic(
                                                    c,
                                                    geo,
                                                    aim,
                                                    allowMagnet = latestAppearance.crosshairMagnet
                                                )
                                            } else {
                                                Triple(directPane.yToValue(aim.y), "", false)
                                            }
                                            val finalP3 = if (activeDrawTool.supportsFreeTimeThirdAnchor) {
                                                snappedP3
                                            } else {
                                                DrawingMath.computeParallelChannelOffsetPrice3(
                                                    candles = c,
                                                    timeframeMs = latestTimeframeMs,
                                                    timeMs1 = curDraft.timeMs1,
                                                    price1 = curDraft.price1,
                                                    timeMs2 = curDraft.timeMs2,
                                                    price2 = curDraft.price2,
                                                    rawTimeMs3 = rawT3,
                                                    rawPrice3 = snappedP3
                                                )
                                            }
                                            activeAngleSnapDeg = null
                                            draftDrawing = curDraft.copy(timeMs3 = rawT3, price3 = finalP3)
                                            val snappedPos = Offset(aim.x, directPane.valueToY(snappedP3).coerceIn(directPane.top, directPane.bottom))
                                            aimTargetPos = snappedPos
                                            aimMagnetTag = snapTag
                                            loupeFocusPos = snappedPos
                                            loupeFocusBarFloat = barF3
                                            loupeFocusPrice = snappedP3
                                            loupeMagnetSnapped = didSnap
                                        } else if (curDraft != null) {
                                            val barF2: Float
                                            val p2Price: Double
                                            val snapTag: String
                                            val didSnap: Boolean
                                            val snappedPos: Offset
                                            if (directPane.paneId == "main" && latestAngleSnapEnabled && activeDrawTool.supportsAngleSnap) {
                                                val b1 = DrawingMath.timeToBarFloat(c, curDraft.timeMs1, latestTimeframeMs)
                                                val snapRes = DrawingMath.snapEndpointAngle45(
                                                    geo = geo,
                                                    x1 = geo.barToX(b1),
                                                    y1 = geo.priceToMainY(curDraft.price1),
                                                    rawX2 = aim.x,
                                                    rawY2 = aim.y
                                                )
                                                barF2 = snapRes.barFloat
                                                p2Price = snapRes.price
                                                snapTag = "${snapRes.snapDegrees}°"
                                                didSnap = false
                                                activeAngleSnapDeg = snapRes.snapDegrees
                                                snappedPos = Offset(
                                                    geo.barToX(barF2).coerceIn(layout.plotLeft, layout.plotRight),
                                                    geo.priceToMainY(p2Price).coerceIn(directPane.top, directPane.bottom)
                                                )
                                            } else {
                                                activeAngleSnapDeg = null
                                                barF2 = geo.xToBarFloat(aim.x)
                                                val (sp, tag, snapped) = if (directPane.paneId == "main") {
                                                    resolveSnapWithHaptic(
                                                        c,
                                                        geo,
                                                        aim,
                                                        allowMagnet = latestAppearance.crosshairMagnet
                                                    )
                                                } else {
                                                    Triple(directPane.yToValue(aim.y), "", false)
                                                }
                                                p2Price = sp
                                                snapTag = tag
                                                didSnap = snapped
                                                snappedPos = Offset(aim.x, directPane.valueToY(sp).coerceIn(directPane.top, directPane.bottom))
                                            }
                                            val t2 = DrawingMath.barFloatToTime(c, barF2, latestTimeframeMs)
                                            draftDrawing = curDraft.copy(timeMs2 = t2, price2 = p2Price)
                                            directAnchor2Set = true
                                            aimTargetPos = snappedPos
                                            aimMagnetTag = snapTag
                                            loupeFocusPos = snappedPos
                                            loupeFocusBarFloat = barF2
                                            loupeFocusPrice = p2Price
                                            loupeMagnetSnapped = didSnap
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                    continue
                                } else {
                                    val delta = pos - prevAimDragTouch
                                    prevAimDragTouch = pos
                                    val moveDist = kotlin.math.hypot(pos.x - down.position.x, pos.y - down.position.y)
                                    if (aimDragMoved || moveDist > 8f) {
                                        aimDragMoved = true
                                        val lockedPane = draftDrawing?.paneId
                                            ?: if (activeDrawTool.isMainPaneOnlyTool()) "main" else null
                                        val lockedBounds = if (lockedPane != null) {
                                            val rp = resolvePaneForY(curAimRawPos.y, layout, geo, curSlots, forcedPaneId = lockedPane)
                                            rp.top to rp.bottom
                                        } else {
                                            val maxAimY = if (latestShowSubpane && !activeDrawTool.isMainPaneOnlyTool()) layout.subBottom else layout.mainBottom
                                            layout.mainTop to maxAimY
                                        }
                                        curAimRawPos = Offset(
                                            x = (curAimRawPos.x + delta.x).coerceIn(layout.plotLeft, layout.plotRight),
                                            y = (curAimRawPos.y + delta.y).coerceIn(lockedBounds.first, lockedBounds.second)
                                        )
                                        val aimPane = resolvePaneForY(
                                            y = curAimRawPos.y,
                                            layout = layout,
                                            geo = geo,
                                            slots = curSlots,
                                            forcedPaneId = lockedPane
                                        )
                                        activeAimPaneId = aimPane.paneId
                                        val curDraft = draftDrawing
                                        if (aimPane.paneId == "main" && curDraft != null && draftStep == 2 && latestAngleSnapEnabled && activeDrawTool.supportsAngleSnap) {
                                            val b1 = DrawingMath.timeToBarFloat(c, curDraft.timeMs1, latestTimeframeMs)
                                            val snapRes = DrawingMath.snapEndpointAngle45(
                                                geo = geo,
                                                x1 = geo.barToX(b1),
                                                y1 = geo.priceToMainY(curDraft.price1),
                                                rawX2 = curAimRawPos.x,
                                                rawY2 = curAimRawPos.y
                                            )
                                            val snappedPos = Offset(
                                                geo.barToX(snapRes.barFloat).coerceIn(layout.plotLeft, layout.plotRight),
                                                geo.priceToMainY(snapRes.price).coerceIn(aimPane.top, aimPane.bottom)
                                            )
                                            activeAngleSnapDeg = snapRes.snapDegrees
                                            aimTargetPos = snappedPos
                                            aimMagnetTag = "${snapRes.snapDegrees}°"
                                            loupeFocusPos = snappedPos
                                            loupeFocusBarFloat = snapRes.barFloat
                                            loupeFocusPrice = snapRes.price
                                            loupeMagnetSnapped = false
                                        } else {
                                            activeAngleSnapDeg = null
                                            val barF = geo.xToBarFloat(curAimRawPos.x)
                                            val (pCur, snapTag, didSnap) = if (aimPane.paneId == "main") {
                                                resolveSnapWithHaptic(
                                                    c,
                                                    geo,
                                                    curAimRawPos,
                                                    allowMagnet = latestAppearance.crosshairMagnet
                                                )
                                            } else {
                                                Triple(aimPane.yToValue(curAimRawPos.y.coerceIn(aimPane.top, aimPane.bottom)), "", false)
                                            }
                                            val snappedPos = Offset(
                                                curAimRawPos.x,
                                                aimPane.valueToY(pCur).coerceIn(aimPane.top, aimPane.bottom)
                                            )
                                            aimTargetPos = snappedPos
                                            aimMagnetTag = snapTag
                                            loupeFocusPos = snappedPos
                                            loupeFocusBarFloat = barF
                                            loupeFocusPrice = pCur
                                            loupeMagnetSnapped = didSnap
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                    continue
                                }
                            }

                            if (pressedChanges.size == 1 && latestCrosshairBar != null) {
                                val pos = pressedChanges.first().position
                                val geo = ChartGeometry.compute(
                                    candles = c,
                                    viewport = currentVp,
                                    plotLeft = layout.plotLeft,
                                    plotRight = layout.plotRight,
                                    mainTop = layout.mainTop,
                                    mainBottom = layout.mainBottom,
                                    subTop = layout.subTop,
                                    subBottom = layout.subBottom
                                )
                                val idx = geo.xToBarIndex(pos.x)
                                applyCrosshairAt(
                                    offset = pos,
                                    barIndex = idx,
                                    layout = layout,
                                    geo = geo,
                                    candles = c,
                                    allowMagnet = latestAppearance.crosshairMagnet && pos.x <= layout.plotRight
                                )
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            if (pressedChanges.size == 1 && isAnyRulerCandidate && c.isNotEmpty()) {
                                val pos = pressedChanges.first().position
                                val moveDist = kotlin.math.hypot(pos.x - down.position.x, pos.y - down.position.y)
                                val dragThreshold = 6f
                                if (rulerDragStarted || moveDist > dragThreshold) {
                                    val geo = ChartGeometry.compute(
                                        candles = c,
                                        viewport = currentVp,
                                        plotLeft = layout.plotLeft,
                                        plotRight = layout.plotRight,
                                        mainTop = layout.mainTop,
                                        mainBottom = layout.mainBottom,
                                        subTop = layout.subTop,
                                        subBottom = layout.subBottom
                                    )
                                    val rulerMagnetMode = if (latestRulerMagnetEnabled) {
                                        if (latestAppearance.magnetMode == MagnetMode.OFF) MagnetMode.WEAK else latestAppearance.magnetMode
                                    } else MagnetMode.OFF
                                    if (!rulerDragStarted) {
                                        rulerDragStarted = true
                                        val existingB1 = latestRulerBar1
                                        val existingP1 = latestRulerPrice1
                                        val existingB2 = latestRulerBar2
                                        val existingP2 = latestRulerPrice2
                                        val hitR = latestRulerHandleHitPx
                                        if (existingB1 != null && existingP1 != null && existingB2 != null && existingP2 != null) {
                                            val x1Px = geo.barToX(existingB1)
                                            val y1Px = geo.priceToMainY(existingP1)
                                            val x2Px = geo.barToX(existingB2)
                                            val y2Px = geo.priceToMainY(existingP2)
                                            val d1 = kotlin.math.hypot(down.position.x - x1Px, down.position.y - y1Px)
                                            val d2 = kotlin.math.hypot(down.position.x - x2Px, down.position.y - y2Px)
                                            val inBox = down.position.x in min(x1Px, x2Px)..max(x1Px, x2Px) &&
                                                down.position.y in min(y1Px, y2Px)..max(y1Px, y2Px)
                                            when {
                                                d1 <= hitR && d1 <= d2 -> draggingRulerEndpoint = 1
                                                d2 <= hitR -> draggingRulerEndpoint = 2
                                                inBox && abs(x2Px - x1Px) > 24f && abs(y2Px - y1Px) > 24f -> {
                                                    draggingRulerEndpoint = 3
                                                    rulerBoxStartB1 = existingB1
                                                    rulerBoxStartB2 = existingB2
                                                    rulerBoxStartP1 = existingP1
                                                    rulerBoxStartP2 = existingP2
                                                    val ox = down.position.x.coerceIn(layout.plotLeft, layout.plotRight)
                                                    val oy = down.position.y.coerceIn(layout.mainTop, layout.mainBottom)
                                                    rulerBoxOriginBar = geo.xToBarFloat(ox)
                                                    rulerBoxOriginPrice = geo.mainYToPrice(oy)
                                                }
                                                else -> {
                                                    // Ignore random outside drag on completed range; keep range intact
                                                    draggingRulerEndpoint = 0
                                                }
                                            }
                                        } else {
                                            // Trackpad mode: move persistent crosshair relatively so the finger never blocks the wick
                                            draggingRulerEndpoint = 4
                                            val curB = latestRulerCursorBar
                                            val curP = latestRulerCursorPrice
                                            rulerTrackStartCursorX = if (curB != null) geo.barToX(curB).coerceIn(layout.plotLeft, layout.plotRight)
                                            else (layout.plotLeft + layout.plotRight) * 0.5f
                                            rulerTrackStartCursorY = if (curP != null) geo.priceToMainY(curP).coerceIn(layout.mainTop, layout.mainBottom)
                                            else (layout.mainTop + layout.mainBottom) * 0.5f
                                        }
                                        rulerDraggingEndpoint = draggingRulerEndpoint
                                    }
                                    if (draggingRulerEndpoint == 4) {
                                        val dx = pos.x - down.position.x
                                        val dy = pos.y - down.position.y
                                        val nx = (rulerTrackStartCursorX + dx).coerceIn(layout.plotLeft, layout.plotRight)
                                        val ny = (rulerTrackStartCursorY + dy).coerceIn(layout.mainTop, layout.mainBottom)
                                        val bCur = geo.xToBarFloat(nx)
                                        val pRaw = geo.mainYToPrice(ny)
                                        val barIdxCur = geo.xToBarIndex(nx)
                                        val (pCur, snapTagCur) = DrawingMath.snapPriceWithMagnetMode(
                                            candles = c,
                                            barIdx = barIdxCur,
                                            rawPrice = pRaw,
                                            touchYPx = ny,
                                            geo = geo,
                                            magnetMode = rulerMagnetMode
                                        )
                                        if (snapTagCur.isNotEmpty() && pCur != pRaw) {
                                            val sig = "$barIdxCur:$snapTagCur"
                                            if (sig != lastRulerSnapSig) {
                                                lastRulerSnapSig = sig
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else {
                                            lastRulerSnapSig = ""
                                        }
                                        rulerCursorBar = bCur
                                        rulerCursorPrice = pCur
                                        rulerCursorTime = DrawingMath.barFloatToTime(c, bCur, latestTimeframeMs)
                                        rulerCursorSnapTag = snapTagCur
                                    } else if (draggingRulerEndpoint == 3) {
                                        val ex = pos.x.coerceIn(layout.plotLeft, layout.plotRight)
                                        val ey = pos.y.coerceIn(layout.mainTop, layout.mainBottom)
                                        val bCur = geo.xToBarFloat(ex)
                                        val pCurRaw = geo.mainYToPrice(ey)
                                        val deltaBar = bCur - rulerBoxOriginBar
                                        val deltaPrice = pCurRaw - rulerBoxOriginPrice
                                        val nb1 = rulerBoxStartB1 + deltaBar
                                        val nb2 = rulerBoxStartB2 + deltaBar
                                        rulerBar1 = nb1
                                        rulerBar2 = nb2
                                        rulerPrice1 = rulerBoxStartP1 + deltaPrice
                                        rulerPrice2 = rulerBoxStartP2 + deltaPrice
                                        rulerTime1 = DrawingMath.barFloatToTime(c, nb1, latestTimeframeMs)
                                        rulerTime2 = DrawingMath.barFloatToTime(c, nb2, latestTimeframeMs)
                                        rulerSnapTag1 = ""
                                        rulerSnapTag2 = ""
                                    } else if (draggingRulerEndpoint == 1 || draggingRulerEndpoint == 2) {
                                        val ex = pos.x.coerceIn(layout.plotLeft, layout.plotRight)
                                        val ey = pos.y.coerceIn(layout.mainTop, layout.mainBottom)
                                        val bCur = geo.xToBarFloat(ex)
                                        val pCurRaw = geo.mainYToPrice(ey)
                                        val barIdxCur = geo.xToBarIndex(ex)
                                        val (pCur, snapTagCur) = DrawingMath.snapPriceWithMagnetMode(
                                            candles = c,
                                            barIdx = barIdxCur,
                                            rawPrice = pCurRaw,
                                            touchYPx = ey,
                                            geo = geo,
                                            magnetMode = rulerMagnetMode
                                        )
                                        if (snapTagCur.isNotEmpty() && pCur != pCurRaw) {
                                            val sig = "$barIdxCur:$snapTagCur"
                                            if (sig != lastRulerSnapSig) {
                                                lastRulerSnapSig = sig
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else {
                                            lastRulerSnapSig = ""
                                        }
                                        val tCur = DrawingMath.barFloatToTime(c, bCur, latestTimeframeMs)
                                        if (draggingRulerEndpoint == 1) {
                                            rulerBar1 = bCur
                                            rulerPrice1 = pCur
                                            rulerTime1 = tCur
                                            rulerSnapTag1 = snapTagCur
                                        } else {
                                            rulerBar2 = bCur
                                            rulerPrice2 = pCur
                                            rulerTime2 = tCur
                                            rulerSnapTag2 = snapTagCur
                                        }
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                                continue
                            }

                            if (pressedChanges.size >= 2) {
                                wasPinching = true
                            } else if (!isAxisDrag && !isTimeAxisDrag && !wasPinching) {
                                val pt = pressedChanges.first()
                                velocityTracker.addPosition(pt.uptimeMillis, pt.position)
                            }

                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)

                            if (zoom != 1f || pan != Offset.Zero) {
                                fun ensureLockedRange(vp: ChartViewportState, curLayout: PaneLayout): ChartViewportState {
                                    if (!vp.autoFit && vp.lockedMinPrice != null && vp.lockedMaxPrice != null && vp.lockedMaxPrice > vp.lockedMinPrice) {
                                        return vp
                                    }
                                    if (c.isEmpty()) return vp.copy(autoFit = false)
                                    val g = ChartGeometry.compute(
                                        candles = c,
                                        viewport = vp,
                                        plotLeft = curLayout.plotLeft,
                                        plotRight = curLayout.plotRight,
                                        mainTop = curLayout.mainTop,
                                        mainBottom = curLayout.mainBottom,
                                        subTop = curLayout.subTop,
                                        subBottom = curLayout.subBottom
                                    )
                                    return vp.copy(
                                        autoFit = false,
                                        manualPriceOffset = 0.0,
                                        manualPriceScale = 1f,
                                        lockedMinPrice = g.minPrice,
                                        lockedMaxPrice = g.maxPrice
                                    )
                                }

                                if (isTimeAxisDrag && pressedChanges.size == 1 && c.isNotEmpty()) {
                                    val timeZoomFactor = (1f + pan.x / 240f).coerceIn(0.85f, 1.18f)
                                    val oldSpacing = currentVp.barSpacingPx.coerceIn(3f, 64f)
                                    val newSpacing = (oldSpacing * timeZoomFactor).coerceIn(3f, 64f)
                                    val plotW = (layout.plotRight - layout.plotLeft).coerceAtLeast(100f)
                                    val clampedRight = ChartGeometry.clampRightOffset(
                                        rightOffset = currentVp.rightOffsetBars,
                                        totalBars = c.size,
                                        plotWidth = plotW,
                                        barSpacingPx = newSpacing
                                    )
                                    currentVp = currentVp.copy(
                                        barSpacingPx = newSpacing,
                                        rightOffsetBars = clampedRight
                                    )
                                    latestOnViewportChange(currentVp)
                                } else if (isAxisDrag) {
                                    val lockedVp = ensureLockedRange(currentVp, layout)
                                    val scaleFactor = (1f - pan.y / 360f).coerceIn(0.8f, 1.25f)
                                    val lMin = lockedVp.lockedMinPrice
                                    val lMax = lockedVp.lockedMaxPrice
                                    currentVp = if (lMin != null && lMax != null && lMax > lMin) {
                                        if (lockedVp.scaleMode == PriceScaleMode.LOG && lMin > 0.0) {
                                            val logMin = ln(lMin)
                                            val logMax = ln(lMax)
                                            val logMid = (logMin + logMax) * 0.5
                                            val logHalf = ((logMax - logMin) * 0.5 / scaleFactor).coerceAtLeast(1e-6)
                                            lockedVp.copy(
                                                lockedMinPrice = exp(logMid - logHalf),
                                                lockedMaxPrice = exp(logMid + logHalf),
                                                manualPriceScale = (lockedVp.manualPriceScale * scaleFactor).coerceIn(0.25f, 5f),
                                                autoFit = false
                                            )
                                        } else {
                                            val mid = (lMin + lMax) * 0.5
                                            val halfSpan = ((lMax - lMin) * 0.5 / scaleFactor).coerceAtLeast(1e-8)
                                            lockedVp.copy(
                                                lockedMinPrice = mid - halfSpan,
                                                lockedMaxPrice = mid + halfSpan,
                                                manualPriceScale = (lockedVp.manualPriceScale * scaleFactor).coerceIn(0.25f, 5f),
                                                autoFit = false
                                            )
                                        }
                                    } else {
                                        lockedVp.copy(
                                            manualPriceScale = (lockedVp.manualPriceScale * scaleFactor).coerceIn(0.25f, 5f),
                                            autoFit = false
                                        )
                                    }
                                    latestOnViewportChange(currentVp)
                                } else if (c.isNotEmpty()) {
                                    accumPanX += pan.x
                                    accumPanY += pan.y

                                    val lockedVp = ensureLockedRange(currentVp, layout)
                                    val oldSpacing = lockedVp.barSpacingPx.coerceIn(3f, 64f)
                                    val newSpacing = (oldSpacing * zoom).coerceIn(3f, 64f)
                                    val plotW = (layout.plotRight - layout.plotLeft).coerceAtLeast(100f)

                                    val oldRightEdgeBar = (c.size - 1).toFloat() + lockedVp.rightOffsetBars
                                    val anchorX = if (centroid != Offset.Unspecified) {
                                        centroid.x.coerceIn(layout.plotLeft, layout.plotRight)
                                    } else {
                                        layout.plotRight * 0.5f
                                    }
                                    val anchorBar = oldRightEdgeBar - (layout.plotRight - anchorX) / oldSpacing
                                    val newRightEdgeBar = anchorBar + (layout.plotRight - anchorX) / newSpacing - (pan.x / newSpacing)
                                    val rawRightOffset = newRightEdgeBar - (c.size - 1).toFloat()
                                    val newRightOffset = ChartGeometry.clampRightOffset(
                                        rightOffset = rawRightOffset,
                                        totalBars = c.size,
                                        plotWidth = plotW,
                                        barSpacingPx = newSpacing
                                    )

                                    val allowTwoFingerPanY = latestIsLaserActive && pressedChanges.size >= 2 &&
                                        (!startedAutoFit || abs(zoom - 1f) < 0.03f)
                                    if (!unlockedVerticalPan &&
                                        abs(accumPanY) > 16f &&
                                        abs(accumPanY) > abs(accumPanX) * 0.6f &&
                                        (pressedChanges.size == 1 || allowTwoFingerPanY)
                                    ) {
                                        unlockedVerticalPan = true
                                    }

                                    val curMin = lockedVp.lockedMinPrice
                                    val curMax = lockedVp.lockedMaxPrice
                                    currentVp = if (unlockedVerticalPan &&
                                        abs(pan.y) > 0.1f &&
                                        (pressedChanges.size == 1 || allowTwoFingerPanY) &&
                                        curMin != null &&
                                        curMax != null &&
                                        curMax > curMin
                                    ) {
                                        val mainH = (layout.mainBottom - layout.mainTop).coerceAtLeast(1f).toDouble()
                                        val invSign = if (lockedVp.invertPriceAxis) -1.0 else 1.0
                                        if (lockedVp.scaleMode == PriceScaleMode.LOG && curMin > 0.0) {
                                            val logMin = ln(curMin)
                                            val logMax = ln(curMax)
                                            val logPerPx = (logMax - logMin).coerceAtLeast(1e-8) / mainH
                                            val deltaLog = pan.y * logPerPx * invSign
                                            lockedVp.copy(
                                                barSpacingPx = newSpacing,
                                                rightOffsetBars = newRightOffset,
                                                lockedMinPrice = exp(logMin + deltaLog),
                                                lockedMaxPrice = exp(logMax + deltaLog),
                                                autoFit = false
                                            )
                                        } else {
                                            val pricePerPx = (curMax - curMin).coerceAtLeast(1e-8) / mainH
                                            val deltaPrice = pan.y * pricePerPx * invSign
                                            lockedVp.copy(
                                                barSpacingPx = newSpacing,
                                                rightOffsetBars = newRightOffset,
                                                lockedMinPrice = curMin + deltaPrice,
                                                lockedMaxPrice = curMax + deltaPrice,
                                                autoFit = false
                                            )
                                        }
                                    } else {
                                        lockedVp.copy(
                                            barSpacingPx = newSpacing,
                                            rightOffsetBars = newRightOffset,
                                            autoFit = false
                                        )
                                    }
                                    latestOnViewportChange(currentVp)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }

                        if (isDividerDrag) {
                            latestOnSubpaneFractionCommitted(currentVp.subpaneHeightFraction)
                        }

                        if (alertDragStarted) {
                            liveMovedAlert?.let { (ruleId, newPrice) ->
                                latestOnMovePriceAlert(ruleId, newPrice)
                            }
                            liveMovedAlert = null
                            aimTargetPos = null
                            aimMagnetTag = ""
                            loupeFocusPos = null
                        }

                        if (anchorDragStarted) {
                            liveEditedDrawing?.let { committed ->
                                if (committed.pointsJson.isNotBlank() && committed.pointsJson != "[]") {
                                    latestOnDrawingPointsUpdate(
                                        committed.id,
                                        committed.timeMs1,
                                        committed.price1,
                                        committed.timeMs2,
                                        committed.price2,
                                        committed.timeMs3,
                                        committed.price3,
                                        committed.pointsJson
                                    )
                                } else {
                                    latestOnDrawingAnchors3Update(
                                        committed.id,
                                        committed.timeMs1,
                                        committed.price1,
                                        committed.timeMs2,
                                        committed.price2,
                                        committed.timeMs3,
                                        committed.price3
                                    )
                                }
                            }
                            liveEditedDrawing = null
                            activeAngleSnapDeg = null
                            activeAimPaneId = "main"
                            aimTargetPos = null
                            aimMagnetTag = ""
                            loupeFocusPos = null
                        }

                        if (rulerDragStarted) {
                            rulerDraggingEndpoint = 0
                        }

                        if (isLaserDraw) {
                            val finishedLaser = activeLaserStroke
                            if (!laserCancelledByPinch && finishedLaser != null &&
                                (finishedLaser.points.isNotEmpty() || finishedLaser.fallbackScreenPoints.isNotEmpty())
                            ) {
                                val liftedAt = System.currentTimeMillis()
                                laserFrameNowMs.longValue = liftedAt
                                laserStrokes.add(finishedLaser.copy(endedAtMs = liftedAt))
                            }
                            activeLaserStroke = null
                        }

                        if (isActiveDrawingGesture) {
                            loupeFocusPos = null
                            activeAngleSnapDeg = null
                            if (isBrushDraw) {
                                val finished = draftDrawing
                                if (!brushCancelledByPinch && finished != null && finished.strokePoints.size >= 2) {
                                    latestOnDrawingCreated(finished)
                                }
                                draftDrawing = null
                                draftStep = 1
                                activeAimPaneId = "main"
                            } else if (isDirectNonBrushDraw && directDragStarted) {
                                val cur = draftDrawing
                                if (cur != null) {
                                    if (draftStep == 3) {
                                        latestOnDrawingCreated(cur)
                                        draftDrawing = null
                                        draftStep = 1
                                        activeAimPaneId = "main"
                                        aimTargetPos = null
                                        aimMagnetTag = ""
                                    } else if (directAnchor2Set && activeDrawTool.usesDirectThreePointFlow) {
                                        draftStep = 3
                                    } else if (directAnchor2Set) {
                                        latestOnDrawingCreated(cur)
                                        draftDrawing = null
                                        draftStep = 1
                                        activeAimPaneId = "main"
                                        aimTargetPos = null
                                        aimMagnetTag = ""
                                    } else {
                                        draftDrawing = null
                                        draftStep = 1
                                        activeAimPaneId = "main"
                                    }
                                }
                            }
                        }

                        // Horizontal inertial fling on finger lift
                        val c = latestCandles
                        if (!isDividerDrag && !isAxisDrag && !isTimeAxisDrag && !isAnyRulerCandidate && !isLaserDraw && !wasPinching && !isActiveDrawingGesture && !isReplayLineDrag && !alertDragStarted && editingTarget == null && alertDragTargetId == null && latestCrosshairBar == null && c.isNotEmpty()) {
                            val vx = velocityTracker.calculateVelocity().x
                            if (abs(vx) > 140f) {
                                val layout = computePaneLayout(
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    latestShowSubpane,
                                    currentVp.subpaneHeightFraction,
                                    priceAxisWidthPx,
                                    timeAxisHeightPx,
                                    subpaneDividerHeightPx
                                )
                                val plotW = (layout.plotRight - layout.plotLeft).coerceAtLeast(100f)
                                flingJob = coroutineScope.launch {
                                    var prevValue = 0f
                                    AnimationState(
                                        initialValue = 0f,
                                        initialVelocity = vx
                                    ).animateDecay(
                                        animationSpec = exponentialDecay(frictionMultiplier = 2.4f)
                                    ) {
                                        val deltaPx = value - prevValue
                                        prevValue = value
                                        val vp = currentVp()
                                        val spacing = vp.barSpacingPx.coerceIn(3f, 64f)
                                        val nextOffset = ChartGeometry.clampRightOffset(
                                            rightOffset = vp.rightOffsetBars - deltaPx / spacing,
                                            totalBars = latestCandles.size,
                                            plotWidth = plotW,
                                            barSpacingPx = spacing
                                        )
                                        if (nextOffset != vp.rightOffsetBars) {
                                            latestOnViewportChange(vp.copy(rightOffsetBars = nextOffset))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val activeVp = viewportSnapshotState?.value ?: viewport
            val activeShowSubpane = hasSubpane && activeVp.showSubpane
            val totalW = size.width
            val totalH = size.height
            val layout = computePaneLayout(
                totalW = totalW,
                totalH = totalH,
                showSubpane = activeShowSubpane,
                subpaneHeightFraction = activeVp.subpaneHeightFraction,
                priceAxisWidthPx = priceAxisWidthPx,
                timeAxisHeightPx = timeAxisHeightPx,
                subpaneDividerHeightPx = subpaneDividerHeightPx
            )

            val geo = ChartGeometry.compute(
                candles = renderCandles,
                viewport = activeVp,
                plotLeft = layout.plotLeft,
                plotRight = layout.plotRight,
                mainTop = layout.mainTop,
                mainBottom = layout.mainBottom,
                subTop = layout.subTop,
                subBottom = layout.subBottom
            )

            // 1. Precompute right-axis pill bands to prevent grid tick label overlap
            val blockedAxisBands = ArrayList<AxisBand>(6)

            renderCandles.lastOrNull()?.let { last ->
                val ly = geo.priceToMainY(last.close).coerceIn(layout.mainTop + 12f, layout.mainBottom - 18f)
                val liveTxt = geo.formatAxisPrice(last.close, minTick)
                val liveMeasured = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = liveTxt,
                    baseStyle = axisTextStyle,
                    boldOverride = true
                )
                val pillH = liveMeasured.size.height + 6f
                blockedAxisBands.add(AxisBand(ly - pillH / 2f - 2f, ly + pillH / 2f + 2f))
                if (appearance.showCountdown && nowMsState.longValue <= last.openTimeMs + timeframeMsOverride * 2L) {
                    val cdY = ly + pillH / 2f + 2f
                    val cdH = countdownTextStyle.fontSize.toPx() + 6f
                    blockedAxisBands.add(AxisBand(cdY, cdY + cdH))
                }
            }
            liveMovedAlert?.let { (_, movedPrice) ->
                val ay = geo.priceToMainY(movedPrice).coerceIn(layout.mainTop + 12f, layout.mainBottom - 12f)
                val m = renderCache.measure(textMeasurer, geo.formatAxisPrice(movedPrice, minTick), alertPillTextStyle)
                val ph = m.size.height + 6f
                blockedAxisBands.add(AxisBand(ay - ph / 2f - 2f, ay + ph / 2f + 2f))
            }
            crosshairBarIndex?.let { idx ->
                val cPrice = crosshairPrice
                if (idx in renderCandles.indices && crosshairSubpaneValue == null && cPrice != null) {
                    val cy = (crosshairY ?: geo.priceToMainY(renderCandles[idx].close)).coerceIn(layout.mainTop, layout.mainBottom)
                    val m = renderCache.measure(textMeasurer, geo.formatAxisPrice(cPrice, minTick), axisTextStyle, boldOverride = true)
                    val ph = m.size.height + 6f
                    val top = (cy - ph / 2f).coerceIn(layout.mainTop + 2f, layout.mainBottom - ph - 2f)
                    blockedAxisBands.add(AxisBand(top - 2f, top + ph + 2f))
                }
            }
            aimTargetPos?.let { aimPos ->
                if (activeAimPaneId == "main" && renderCandles.isNotEmpty()) {
                    val pVal = geo.mainYToPrice(aimPos.y.coerceIn(layout.mainTop, layout.mainBottom))
                    val m = renderCache.measure(textMeasurer, geo.formatAxisPrice(pVal, minTick), axisTextStyle, boldOverride = true)
                    val ph = m.size.height + 6f
                    val top = (aimPos.y - ph / 2f).coerceIn(layout.mainTop + 2f, (layout.mainBottom - ph - 2f).coerceAtLeast(layout.mainTop + 2f))
                    blockedAxisBands.add(AxisBand(top - 2f, top + ph + 2f))
                }
            }

            // Grid lines & nice-rounded non-overlapping price axis labels (main pane)
            drawMainGrid(
                geo = geo,
                minTick = minTick,
                textMeasurer = textMeasurer,
                axisStyle = axisTextStyle,
                renderCache = renderCache,
                totalW = totalW,
                showGridLines = appearance.showGrid,
                gridColor = gridColor,
                borderColor = borderColor,
                blockedAxisBands = blockedAxisBands
            )

            // 2. Main Pane Clipped Layers
            clipRect(layout.plotLeft, layout.mainTop, layout.plotRight, layout.mainBottom) {
                if (appearance.showWatermark && symbolLabel.isNotBlank()) {
                    val wmTitle = renderCache.measure(
                        textMeasurer = textMeasurer,
                        text = symbolLabel,
                        baseStyle = labelTextStyle,
                        colorOverride = textPrimaryColor.copy(alpha = 0.065f),
                        fontSizeSpOverride = 30f,
                        boldOverride = true
                    )
                    val wmSub = renderCache.measure(
                        textMeasurer = textMeasurer,
                        text = timeframeLabelOverride,
                        baseStyle = labelTextStyle,
                        colorOverride = textSecondaryColor.copy(alpha = 0.065f),
                        fontSizeSpOverride = 16f,
                        boldOverride = true
                    )
                    val centerX = (layout.plotLeft + layout.plotRight) * 0.5f
                    val totalWmH = wmTitle.size.height + wmSub.size.height + 4f
                    val topWmY = (layout.mainTop + layout.mainBottom - totalWmH) * 0.5f
                    drawText(wmTitle, topLeft = Offset(centerX - wmTitle.size.width * 0.5f, topWmY))
                    drawText(wmSub, topLeft = Offset(centerX - wmSub.size.width * 0.5f, topWmY + wmTitle.size.height + 4f))
                }

                val idxMap = chartSeries.sourceBarIndices
                // Pine boxes (pre-filtered outside Canvas)
                visibleOverlayBoxes.forEach { box ->
                    val x1 = geo.barToX(mapRawBarToDisplay(box.leftBarIndex, idxMap).toFloat())
                    val x2 = geo.barToX(mapRawBarToDisplay(box.rightBarIndex, idxMap).toFloat())
                    val y1 = geo.priceToMainY(max(box.topPrice, box.bottomPrice))
                    val y2 = geo.priceToMainY(min(box.topPrice, box.bottomPrice))
                    val yTop = min(y1, y2)
                    val yBot = max(y1, y2)
                    val left = min(x1, x2)
                    val width = max(2f, abs(x2 - x1))
                    val height = max(2f, yBot - yTop)
                    if (left + width >= layout.plotLeft && left <= layout.plotRight) {
                        drawRect(
                            color = box.bgColor,
                            topLeft = Offset(left, yTop),
                            size = Size(width, height)
                        )
                        drawRect(
                            color = box.borderColor,
                            topLeft = Offset(left, yTop),
                            size = Size(width, height),
                            style = Stroke(width = box.borderWidth.toFloat())
                        )
                    }
                }

                // Volume histogram at bottom 13% of main pane (2-Path batched)
                if (appearance.showVolume) {
                    drawVolumeHistogram(
                        candles = renderCandles,
                        geo = geo,
                        bullColor = bullColor,
                        bearColor = bearColor,
                        bullVolPath = bullVolPath,
                        bearVolPath = bearVolPath
                    )
                }

                // Price series according to selected ChartType
                drawPriceSeries(
                    chartType = chartType,
                    chartSeries = chartSeries,
                    geo = geo,
                    bullColor = bullColor,
                    bearColor = bearColor,
                    accentColor = accentColor,
                    borderColor = borderColor,
                    crosshairDashEffect = crosshairDashEffect,
                    bullWickPath = bullWickPath,
                    bullBodyPath = bullBodyPath,
                    bearWickPath = bearWickPath,
                    bearBodyPath = bearBodyPath,
                    reusableLinePath = reusablePlotPath,
                    reusableFillPath = reusableSubFillPath,
                    renderCache = renderCache
                )

                // Overlay PlotSeries using fast single-Path drawing when uniform color
                activeOverlayPlots.forEach { plot ->
                    drawPlotSeries(
                        plot = plot,
                        geo = geo,
                        isSubpane = false,
                        reusablePath = reusablePlotPath,
                        sourceBarIndices = idxMap
                    )
                }

                // Pine Lines (Entry / SL / TP / ORB extensions)
                visibleOverlayLines.forEach { line ->
                    val x1 = geo.barToX(mapRawBarToDisplay(line.x1BarIndex, idxMap).toFloat())
                    val x2 = geo.barToX(mapRawBarToDisplay(line.x2BarIndex, idxMap).toFloat())
                    val y1 = geo.priceToMainY(line.y1)
                    val y2 = geo.priceToMainY(line.y2)
                    drawLine(
                        color = line.color,
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                        strokeWidth = line.width.toFloat(),
                        pathEffect = pathEffectFor(line.style)
                    )
                }

                // Pine Labels with collision avoidance
                drawOverlayLabelsWithCollisionAvoidance(
                    labels = sortedOverlayLabels,
                    geo = geo,
                    textMeasurer = textMeasurer,
                    baseStyle = labelTextStyle,
                    renderCache = renderCache,
                    sourceBarIndices = idxMap
                )

                val canvasSlots = computeSlotsFor(
                    c = renderCandles,
                    layout = layout,
                    geo = geo,
                    showSub = activeShowSubpane,
                    groups = subpaneGroupInputs,
                    srcIdx = chartSeries.sourceBarIndices
                )

                val curAimPos = aimTargetPos
                val liveAimPreview: DrawingAnchorDragState? = if (
                    activeDrawingTool != DrawingToolType.NONE &&
                    !activeDrawingTool.isFreehand &&
                    curAimPos != null &&
                    renderCandles.isNotEmpty()
                ) {
                    val aimPos = curAimPos
                    val forcedPane = draftDrawing?.paneId ?: if (activeDrawingTool.isMainPaneOnlyTool()) "main" else null
                    val aimPane = resolvePaneForY(aimPos.y, layout, geo, canvasSlots, forcedPaneId = forcedPane)
                    val aimBarF = geo.xToBarFloat(aimPos.x)
                    val aimBarIdx = geo.xToBarIndex(aimPos.x)
                    val aimTime = DrawingMath.barFloatToTime(renderCandles, aimBarF, timeframeMsOverride)
                    val aimPrice = aimPane.yToValue(aimPos.y.coerceIn(aimPane.top, aimPane.bottom))
                    val curDraft = draftDrawing
                    when {
                        curDraft != null && (activeDrawingTool.isMultiVertexPattern || activeDrawingTool.isVariablePolyline) -> {
                            curDraft.copy(
                                timeMs2 = aimTime,
                                price2 = aimPrice,
                                strokePoints = curDraft.strokePoints + (aimTime to aimPrice)
                            )
                        }
                        curDraft != null && draftStep == 3 -> {
                            if (activeDrawingTool.supportsFreeTimeThirdAnchor) {
                                curDraft.copy(timeMs3 = aimTime, price3 = aimPrice)
                            } else {
                                val offsetP3 = DrawingMath.computeParallelChannelOffsetPrice3(
                                    candles = renderCandles,
                                    timeframeMs = timeframeMsOverride,
                                    timeMs1 = curDraft.timeMs1,
                                    price1 = curDraft.price1,
                                    timeMs2 = curDraft.timeMs2,
                                    price2 = curDraft.price2,
                                    rawTimeMs3 = aimTime,
                                    rawPrice3 = aimPrice
                                )
                                curDraft.copy(timeMs3 = aimTime, price3 = offsetP3)
                            }
                        }
                        curDraft != null -> curDraft.copy(timeMs2 = aimTime, price2 = aimPrice)
                        activeDrawingTool.usesDefaultLongShortPlacement -> {
                            val (tp, sl, t2) = DrawingMath.computeDefaultLongShortPlacement(
                                isLong = activeDrawingTool == DrawingToolType.LONG_POSITION,
                                entryPrice = aimPrice,
                                timeMs1 = aimTime,
                                candles = renderCandles,
                                barIdx = aimBarIdx,
                                timeframeMs = timeframeMsOverride,
                                minTick = minTick
                            )
                            DrawingAnchorDragState(
                                toolType = activeDrawingTool,
                                timeMs1 = aimTime,
                                price1 = aimPrice,
                                timeMs2 = t2,
                                price2 = tp,
                                price3 = sl,
                                styleConfig = DrawingStyleConfig().withPositionColorsFromPrefs(
                                    appearance.posProfitColorHex,
                                    appearance.posLossColorHex,
                                    appearance.posEntryColorHex
                                ),
                                paneId = aimPane.paneId
                            )
                        }
                        activeDrawingTool.isSinglePoint -> DrawingAnchorDragState(
                            toolType = activeDrawingTool,
                            timeMs1 = aimTime,
                            price1 = aimPrice,
                            timeMs2 = aimTime,
                            price2 = aimPrice,
                            paneId = aimPane.paneId
                        )
                        else -> null
                    }
                } else draftDrawing

                // User interactive chart drawings
                drawUserDrawings(
                    drawings = if (hideAllDrawings) emptyList() else drawings,
                    liveOverrideDrawing = if (hideAllDrawings) null else liveEditedDrawing,
                    draftDrawing = liveAimPreview,
                    draftColorHex = drawingColorHex,
                    draftStrokeWidth = drawingStrokeWidth,
                    draftLineStyle = drawingLineStyle,
                    selectedDrawingId = selectedDrawingId,
                    candles = renderCandles,
                    geo = geo,
                    timeframeMs = timeframeMsOverride,
                    minTick = minTick,
                    textMeasurer = textMeasurer,
                    baseTextStyle = labelTextStyle,
                    reusableChannelPath = reusableChannelPath,
                    renderCache = renderCache,
                    reusableBrushPath = reusableBrushPath,
                    activeTimeframe = timeframe,
                    paneId = "main",
                    paneTop = layout.mainTop,
                    paneBottom = layout.mainBottom,
                    priceToY = { p -> geo.priceToMainY(p) },
                    activeDrawingAlertIds = activeDrawingAlertIds,
                    bullColor = bullColor,
                    bearColor = bearColor,
                    accentColor = accentColor,
                    surfaceColor = surfaceColor,
                    infoColor = palette.info,
                    warningColor = palette.warning
                )

                // Interactive On-Chart Price Alert Lines (tap to arm/unlock, then drag up/down or delete)
                drawPriceAlertLines(
                    alerts = priceAlerts,
                    liveMovedAlert = liveMovedAlert,
                    armedAlertId = armedAlertId,
                    deleteReservePx = with(density) { 44.dp.toPx() },
                    geo = geo,
                    minTick = minTick,
                    alertDashEffect = alertDashEffect,
                    textMeasurer = textMeasurer,
                    pillStyle = alertPillTextStyle,
                    renderCache = renderCache,
                    warningColor = palette.warning,
                    borderHighlightColor = textPrimaryColor
                )

                // Open Position Lines (Bitget Futures & SimpleFX ONLY)
                if (showOpenPositions && openPositions.isNotEmpty()) {
                    drawOpenPositionLines(
                        positions = openPositions,
                        liveDrag = liveOpenTradeDrag,
                        geo = geo,
                        minTick = minTick,
                        bullColor = bullColor,
                        bearColor = bearColor,
                        textMeasurer = textMeasurer,
                        tagStyle = alertPillTextStyle,
                        renderCache = renderCache
                    )
                }

                // Live close price line (real market close)
                candles.lastOrNull()?.let { last ->
                    val ly = geo.priceToMainY(last.close)
                    val col = if (last.close >= last.open) bullColor else bearColor
                    drawLine(
                        color = col.copy(alpha = 0.7f),
                        start = Offset(layout.plotLeft, ly),
                        end = Offset(layout.plotRight, ly),
                        strokeWidth = 1.3f,
                        pathEffect = crosshairDashEffect
                    )
                }

                // Persistent trackpad crosshair Ruler overlay (no loupe, reused Path, memoized volume)
                if (isRulerActive) {
                    drawProRulerOverlay(
                        candles = candles,
                        geo = geo,
                        plotLeft = layout.plotLeft,
                        plotRight = layout.plotRight,
                        mainTop = layout.mainTop,
                        mainBottom = layout.mainBottom,
                        totalW = totalW,
                        minTick = minTick,
                        barsLabel = strings.rulerBarsLabel,
                        durationFormatter = ::formatRulerDuration,
                        volumeMemo = rulerVolumeMemo,
                        reusableArrowPath = reusableRulerArrowPath,
                        rBar1 = rulerBar1,
                        rPrice1 = rulerPrice1,
                        rTime1 = rulerTime1,
                        rSnapTag1 = rulerSnapTag1,
                        rBar2 = rulerBar2,
                        rPrice2 = rulerPrice2,
                        rTime2 = rulerTime2,
                        rSnapTag2 = rulerSnapTag2,
                        cursorBar = rulerCursorBar,
                        cursorPrice = rulerCursorPrice,
                        cursorTime = rulerCursorTime,
                        cursorSnapTag = rulerCursorSnapTag,
                        draggingEndpoint = rulerDraggingEndpoint,
                        bullColor = bullColor,
                        bearColor = bearColor,
                        accentColor = accentColor,
                        surfaceColor = surfaceColor,
                        textPrimaryColor = textPrimaryColor,
                        textSecondaryColor = textSecondaryColor,
                        axisTextStyle = axisTextStyle,
                        hudTextStyle = rulerHudTextStyle,
                        dashEffect = crosshairDashEffect,
                        subgridDashEffect = subgridDashEffect,
                        textMeasurer = textMeasurer,
                        renderCache = renderCache
                    )
                }
            }

            // Live Price Pill + Bar Countdown on right axis (right-aligned & clipped inside axis gutter)
            val axisRightPad = 5f
            val maxMainAxisBottom = (layout.mainBottom - 2f).coerceAtLeast(layout.mainTop + 26f)
            candles.lastOrNull()?.let { last ->
                val ly = geo.priceToMainY(last.close).coerceIn(layout.mainTop + 12f, (maxMainAxisBottom - 12f).coerceAtLeast(layout.mainTop + 12f))
                val col = if (last.close >= last.open) bullColor else bearColor
                val textCol = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                val txt = geo.formatAxisPrice(last.close, minTick)
                val measured = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = txt,
                    baseStyle = axisTextStyle,
                    colorOverride = textCol,
                    boldOverride = true
                )
                val pillH = measured.size.height + 6f
                clipRect(layout.plotRight + 1f, layout.mainTop, totalW, maxMainAxisBottom) {
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(layout.plotRight + 2f, ly - pillH / 2f),
                        size = Size(priceAxisWidthPx - 4f, pillH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    val tx = (totalW - axisRightPad - measured.size.width).coerceAtLeast(layout.plotRight + 4f)
                    drawText(
                        measured,
                        topLeft = Offset(tx, ly - measured.size.height / 2f)
                    )
                }

                val nowMs = nowMsState.longValue
                val nextCloseMs = last.openTimeMs + timeframeMsOverride
                if (appearance.showCountdown && nowMs <= nextCloseMs + timeframeMsOverride) {
                    val remSec = ((nextCloseMs - nowMs) / 1000L).coerceAtLeast(0L)
                    val cdText = formatCountdown(remSec)
                    val cdMeasured = renderCache.measure(
                        textMeasurer = textMeasurer,
                        text = cdText,
                        baseStyle = countdownTextStyle,
                        colorOverride = col
                    )
                    val cdPillH = cdMeasured.size.height + 3f
                    val cdBelowY = ly + pillH / 2f + 2f
                    val cdAboveY = ly - pillH / 2f - cdPillH - 2f
                    val cdY = when {
                        cdBelowY + cdPillH <= maxMainAxisBottom - 1f -> cdBelowY
                        cdAboveY >= layout.mainTop + 1f -> cdAboveY
                        else -> null
                    }
                    if (cdY != null) {
                        clipRect(layout.plotRight + 1f, layout.mainTop, totalW, maxMainAxisBottom) {
                            drawRoundRect(
                                color = surfaceColor.copy(alpha = 0.94f),
                                topLeft = Offset(layout.plotRight + 2f, cdY),
                                size = Size(priceAxisWidthPx - 4f, cdPillH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                            val cdX = (totalW - axisRightPad - cdMeasured.size.width).coerceAtLeast(layout.plotRight + 4f)
                            drawText(
                                cdMeasured,
                                topLeft = Offset(cdX, cdY + 1.5f)
                            )
                        }
                    }
                }
            }

            // Right-axis price pill for currently dragged alert
            liveMovedAlert?.let { (_, movedPrice) ->
                val ay = geo.priceToMainY(movedPrice).coerceIn(layout.mainTop + 12f, (maxMainAxisBottom - 12f).coerceAtLeast(layout.mainTop + 12f))
                val txt = geo.formatAxisPrice(movedPrice, minTick)
                val m = renderCache.measure(textMeasurer, txt, alertPillTextStyle)
                val pillH = m.size.height + 6f
                clipRect(layout.plotRight + 1f, layout.mainTop, totalW, layout.mainBottom) {
                    drawRoundRect(
                        color = palette.warning,
                        topLeft = Offset(layout.plotRight + 2f, ay - pillH / 2f),
                        size = Size(priceAxisWidthPx - 4f, pillH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    val ax = (totalW - axisRightPad - m.size.width).coerceAtLeast(layout.plotRight + 4f)
                    drawText(m, topLeft = Offset(ax, ay - m.size.height / 2f))
                }
            }

            // Right-axis price pill for currently dragged SL/TP line
            if (showOpenPositions && liveOpenTradeDrag != null) {
                drawOpenPositionDragAxisPill(
                    liveDrag = liveOpenTradeDrag,
                    geo = geo,
                    plotRight = layout.plotRight,
                    mainTop = layout.mainTop,
                    mainBottom = layout.mainBottom,
                    totalW = totalW,
                    priceAxisWidthPx = priceAxisWidthPx,
                    minTick = minTick,
                    bullColor = bullColor,
                    bearColor = bearColor,
                    textMeasurer = textMeasurer,
                    pillStyle = alertPillTextStyle,
                    renderCache = renderCache
                )
            }

            // 3. Independent Multi-Subpane Slots (RSI / MACD / ATR / Stoch etc.)
            val activeCanvasSlots = computeSlotsFor(
                c = renderCandles,
                layout = layout,
                geo = geo,
                showSub = activeShowSubpane,
                groups = subpaneGroupInputs,
                srcIdx = chartSeries.sourceBarIndices
            )
            if (activeShowSubpane) {
                val curSubAimPos = aimTargetPos
                val subAimPreview: DrawingAnchorDragState? = if (
                    activeDrawingTool != DrawingToolType.NONE &&
                    !activeDrawingTool.isFreehand &&
                    curSubAimPos != null &&
                    renderCandles.isNotEmpty()
                ) {
                    val aimPos = curSubAimPos
                    val forcedPane = draftDrawing?.paneId ?: if (activeDrawingTool.isMainPaneOnlyTool()) "main" else null
                    val aimPane = resolvePaneForY(aimPos.y, layout, geo, activeCanvasSlots, forcedPaneId = forcedPane)
                    if (aimPane.paneId != "main") {
                        val aimBarF = geo.xToBarFloat(aimPos.x)
                        val aimBarIdx = geo.xToBarIndex(aimPos.x)
                        val aimTime = DrawingMath.barFloatToTime(renderCandles, aimBarF, timeframeMsOverride)
                        val aimVal = aimPane.yToValue(aimPos.y.coerceIn(aimPane.top, aimPane.bottom))
                        val curDraft = draftDrawing
                        when {
                            curDraft != null && (activeDrawingTool.isMultiVertexPattern || activeDrawingTool.isVariablePolyline) -> {
                                curDraft.copy(
                                    timeMs2 = aimTime,
                                    price2 = aimVal,
                                    strokePoints = curDraft.strokePoints + (aimTime to aimVal)
                                )
                            }
                            curDraft != null && draftStep == 3 -> {
                                if (activeDrawingTool.supportsFreeTimeThirdAnchor) {
                                    curDraft.copy(timeMs3 = aimTime, price3 = aimVal)
                                } else {
                                    val offsetP3 = DrawingMath.computeParallelChannelOffsetPrice3(
                                        candles = renderCandles,
                                        timeframeMs = timeframeMsOverride,
                                        timeMs1 = curDraft.timeMs1,
                                        price1 = curDraft.price1,
                                        timeMs2 = curDraft.timeMs2,
                                        price2 = curDraft.price2,
                                        rawTimeMs3 = aimTime,
                                        rawPrice3 = aimVal
                                    )
                                    curDraft.copy(timeMs3 = aimTime, price3 = offsetP3)
                                }
                            }
                            curDraft != null -> curDraft.copy(timeMs2 = aimTime, price2 = aimVal)
                            activeDrawingTool.usesDefaultLongShortPlacement -> {
                                val (tp, sl, t2) = DrawingMath.computeDefaultLongShortPlacement(
                                    isLong = activeDrawingTool == DrawingToolType.LONG_POSITION,
                                    entryPrice = aimVal,
                                    timeMs1 = aimTime,
                                    candles = renderCandles,
                                    barIdx = aimBarIdx,
                                    timeframeMs = timeframeMsOverride,
                                    minTick = minTick
                                )
                                DrawingAnchorDragState(
                                    toolType = activeDrawingTool,
                                    timeMs1 = aimTime,
                                    price1 = aimVal,
                                    timeMs2 = t2,
                                    price2 = tp,
                                    price3 = sl,
                                    styleConfig = DrawingStyleConfig().withPositionColorsFromPrefs(
                                        appearance.posProfitColorHex,
                                        appearance.posLossColorHex,
                                        appearance.posEntryColorHex
                                    ),
                                    paneId = aimPane.paneId
                                )
                            }
                            activeDrawingTool.isSinglePoint -> DrawingAnchorDragState(
                                toolType = activeDrawingTool,
                                timeMs1 = aimTime,
                                price1 = aimVal,
                                timeMs2 = aimTime,
                                price2 = aimVal,
                                paneId = aimPane.paneId
                            )
                            else -> null
                        }
                    } else null
                } else draftDrawing

                drawMultiSubpanes(
                    geo = geo,
                    slots = activeCanvasSlots,
                    models = orderedSubpaneModels,
                    indicatorAlerts = indicatorAlerts,
                    alertDashEffect = alertDashEffect,
                    alertPillStyle = alertPillTextStyle,
                    textMeasurer = textMeasurer,
                    axisStyle = axisTextStyle,
                    renderCache = renderCache,
                    totalW = totalW,
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    gridColor = gridColor,
                    accentColor = accentColor,
                    subgridDashEffect = subgridDashEffect,
                    reusableFillPath = reusableSubFillPath,
                    reusablePlotPath = reusablePlotPath,
                    sourceBarIndices = chartSeries.sourceBarIndices,
                    renderCandles = renderCandles,
                    drawings = drawings,
                    liveOverrideDrawing = liveEditedDrawing,
                    draftDrawing = subAimPreview,
                    draftColorHex = drawingColorHex,
                    draftStrokeWidth = drawingStrokeWidth,
                    draftLineStyle = drawingLineStyle,
                    selectedDrawingId = selectedDrawingId,
                    timeframeMs = timeframeMsOverride,
                    minTick = minTick,
                    activeTimeframe = timeframe,
                    hideAllDrawings = hideAllDrawings,
                    activeDrawingAlertIds = activeDrawingAlertIds,
                    reusableChannelPath = reusableChannelPath,
                    reusableBrushPath = reusableBrushPath,
                    labelTextStyle = labelTextStyle,
                    bullColor = bullColor,
                    bearColor = bearColor,
                    infoColor = palette.info,
                    warningColor = palette.warning
                )
            }

            // 4. Time Axis
            drawTimeAxis(
                candles = renderCandles,
                geo = geo,
                timeframeMs = timeframeMsOverride,
                mainBottom = layout.mainBottom,
                subBottom = layout.subBottom,
                showSubpane = activeShowSubpane,
                minTickGapPx = minTimeTickGapPx,
                textMeasurer = textMeasurer,
                axisStyle = axisTextStyle,
                renderCache = renderCache,
                totalW = totalW,
                borderColor = borderColor,
                sdf1d = sdf1d,
                sdfHours = sdfHours,
                sdfIntraday = sdfIntraday,
                tzLabel = deviceTimeZoneLabel
            )

            // 5. Right Axis Separator Line
            drawLine(
                color = borderColor,
                start = Offset(layout.plotRight, 0f),
                end = Offset(layout.plotRight, totalH - timeAxisHeightPx),
                strokeWidth = 1f
            )

            // 6. Crosshair Overlay + Selected Right-Axis (Y) & Bottom Time-Axis (X) Badges
            crosshairBarIndex?.let { idx ->
                if (idx in renderCandles.indices) {
                    val cx = geo.barToX(idx.toFloat())
                    val maxPaneBottom = if (activeShowSubpane) layout.subBottom else layout.mainBottom
                    val cy = (crosshairY ?: geo.priceToMainY(renderCandles[idx].close)).coerceIn(layout.mainTop, maxPaneBottom)
                    drawLine(
                        color = accentColor.copy(alpha = 0.55f),
                        start = Offset(cx, layout.mainTop),
                        end = Offset(cx, maxPaneBottom),
                        strokeWidth = 1f,
                        pathEffect = crosshairDashEffect
                    )
                    drawLine(
                        color = accentColor.copy(alpha = 0.72f),
                        start = Offset(layout.plotLeft, cy),
                        end = Offset(layout.plotRight, cy),
                        strokeWidth = 1.2f,
                        pathEffect = crosshairDashEffect
                    )
                    val pillTextCol = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                    val levelText = crosshairSubpaneValue?.let { formatSubAxisVal(it) }
                        ?: crosshairPrice?.let { geo.formatAxisPrice(it, minTick) }
                    if (levelText != null) {
                        val m = renderCache.measure(
                            textMeasurer = textMeasurer,
                            text = levelText,
                            baseStyle = axisTextStyle,
                            colorOverride = pillTextCol,
                            boldOverride = true
                        )
                        val pillH = m.size.height + 6f
                        val pillBottomLimit = if (crosshairSubpaneValue == null) {
                            maxMainAxisBottom
                        } else {
                            maxPaneBottom
                        }
                        val clampedPillTop = (cy - pillH / 2f).coerceIn(
                            layout.mainTop + 2f,
                            (pillBottomLimit - pillH - 2f).coerceAtLeast(layout.mainTop + 2f)
                        )
                        clipRect(layout.plotRight + 1f, layout.mainTop, totalW, pillBottomLimit) {
                            drawRoundRect(
                                color = accentColor,
                                topLeft = Offset(layout.plotRight + 2f, clampedPillTop),
                                size = Size(priceAxisWidthPx - 4f, pillH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                            val cxText = (totalW - axisRightPad - m.size.width).coerceAtLeast(layout.plotRight + 4f)
                            drawText(
                                m,
                                topLeft = Offset(cxText, clampedPillTop + 3f)
                            )
                        }
                    }

                    // X-axis timestamp pill at bottom axis (matching TradeCanvas desktop)
                    if (cx in layout.plotLeft..layout.plotRight) {
                        val crossTimeStr = sdfCrosshair.format(Date(renderCandles[idx].openTimeMs))
                        val tm = renderCache.measure(
                            textMeasurer = textMeasurer,
                            text = crossTimeStr,
                            baseStyle = axisTextStyle,
                            colorOverride = pillTextCol,
                            boldOverride = true
                        )
                        val tPillW = tm.size.width + 10f
                        val tPillH = tm.size.height + 5f
                        val tAxisY = maxPaneBottom + 2f
                        val tPillLeft = (cx - tPillW * 0.5f).coerceIn(
                            layout.plotLeft + 2f,
                            (layout.plotRight - tPillW - 2f).coerceAtLeast(layout.plotLeft + 2f)
                        )
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(tPillLeft, tAxisY),
                            size = Size(tPillW, tPillH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawText(tm, topLeft = Offset(tPillLeft + 5f, tAxisY + 2.5f))
                    }
                }
            }

            // 6b. Interactive Replay Cut-Line Preview & Shaded Future Zone
            val curReplayPickIdx = replayPickBarIndex
            if (isReplayPickingCut && curReplayPickIdx != null && renderCandles.isNotEmpty()) {
                val pickIdx = curReplayPickIdx.coerceIn(0, renderCandles.lastIndex)
                val cutX = geo.barToX(pickIdx.toFloat())
                val maxPaneBottom = if (activeShowSubpane) layout.subBottom else layout.mainBottom
                val clampedCutX = cutX.coerceIn(layout.plotLeft, layout.plotRight)
                if (clampedCutX < layout.plotRight) {
                    drawRect(
                        color = bgColor.copy(alpha = 0.60f),
                        topLeft = Offset(clampedCutX, layout.mainTop),
                        size = Size(layout.plotRight - clampedCutX, maxPaneBottom - layout.mainTop)
                    )
                }
                if (cutX in (layout.plotLeft - 2f)..(layout.plotRight + 2f)) {
                    drawLine(
                        color = accentColor,
                        start = Offset(cutX, layout.mainTop),
                        end = Offset(cutX, maxPaneBottom),
                        strokeWidth = 2.4f,
                        pathEffect = crosshairDashEffect
                    )
                    val knobY = (layout.mainTop + layout.mainBottom) * 0.45f
                    drawCircle(color = surfaceColor, radius = 14f, center = Offset(cutX, knobY))
                    drawCircle(color = accentColor, radius = 14f, center = Offset(cutX, knobY), style = Stroke(2.2f))
                    drawLine(color = accentColor, start = Offset(cutX - 5f, knobY - 5f), end = Offset(cutX - 5f, knobY + 5f), strokeWidth = 1.6f)
                    drawLine(color = accentColor, start = Offset(cutX + 5f, knobY - 5f), end = Offset(cutX + 5f, knobY + 5f), strokeWidth = 1.6f)

                    val cutDateStr = sdfCrosshair.format(Date(renderCandles[pickIdx].openTimeMs))
                    val onAccentCol = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                    val cutMeasured = renderCache.measure(
                        textMeasurer = textMeasurer,
                        text = cutDateStr,
                        baseStyle = axisTextStyle,
                        colorOverride = onAccentCol,
                        boldOverride = true
                    )
                    val pillW = cutMeasured.size.width + 12f
                    val pillH = cutMeasured.size.height + 6f
                    val pillX = (cutX - pillW * 0.5f).coerceIn(layout.plotLeft + 4f, (layout.plotRight - pillW - 4f).coerceAtLeast(layout.plotLeft + 4f))
                    val timeBarY = (maxPaneBottom + 2f)
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(pillX, timeBarY),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawText(cutMeasured, topLeft = Offset(pillX + 6f, timeBarY + 3f))
                }
            }

            // 7. Movable Aim Reticle (+ full X/Y guides & axis badges) & Precision Magnifier Loupe
            val activeAimPos = aimTargetPos
            if (activeAimPos != null && renderCandles.isNotEmpty()) {
                val aimForcedPane = draftDrawing?.paneId ?: if (activeDrawingTool != DrawingToolType.NONE && activeDrawingTool.isMainPaneOnlyTool()) "main" else null
                val aimPane = resolvePaneForY(activeAimPos.y, layout, geo, activeCanvasSlots, forcedPaneId = aimForcedPane)
                drawAimTargetReticle(
                    pos = activeAimPos,
                    magnetTag = aimMagnetTag,
                    accentColor = accentColor,
                    surfaceColor = surfaceColor,
                    textMeasurer = textMeasurer,
                    baseTextStyle = labelTextStyle,
                    renderCache = renderCache,
                    plotLeft = layout.plotLeft,
                    plotRight = layout.plotRight,
                    mainTop = aimPane.top,
                    mainBottom = aimPane.bottom
                )

                val onAimAccent = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                val aimValue = aimPane.yToValue(activeAimPos.y.coerceIn(aimPane.top, aimPane.bottom))
                val aimPriceStr = if (aimPane.paneId == "main") {
                    geo.formatAxisPrice(aimValue, minTick)
                } else {
                    formatSubAxisVal(aimValue)
                }
                val pm = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = aimPriceStr,
                    baseStyle = axisTextStyle,
                    colorOverride = onAimAccent,
                    boldOverride = true
                )
                val pPillH = pm.size.height + 6f
                val aimPillBottomLimit = aimPane.bottom
                val pPillTop = (activeAimPos.y - pPillH * 0.5f).coerceIn(aimPane.top + 2f, (aimPillBottomLimit - pPillH - 2f).coerceAtLeast(aimPane.top + 2f))
                clipRect(layout.plotRight + 1f, aimPane.top, totalW, aimPillBottomLimit) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(layout.plotRight + 2f, pPillTop),
                        size = Size(priceAxisWidthPx - 4f, pPillH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    val pxText = (totalW - axisRightPad - pm.size.width).coerceAtLeast(layout.plotRight + 4f)
                    drawText(pm, topLeft = Offset(pxText, pPillTop + 3f))
                }

                val aimBarIdx = geo.xToBarIndex(activeAimPos.x).coerceIn(0, renderCandles.lastIndex)
                val aimTimeStr = sdfCrosshair.format(Date(renderCandles[aimBarIdx].openTimeMs))
                val tm = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = aimTimeStr,
                    baseStyle = axisTextStyle,
                    colorOverride = onAimAccent,
                    boldOverride = true
                )
                val tPillW = tm.size.width + 10f
                val tPillH = tm.size.height + 5f
                val tAxisY = (if (activeShowSubpane) layout.subBottom else layout.mainBottom) + 2f
                val tPillLeft = (activeAimPos.x - tPillW * 0.5f).coerceIn(layout.plotLeft + 2f, (layout.plotRight - tPillW - 2f).coerceAtLeast(layout.plotLeft + 2f))
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(tPillLeft, tAxisY),
                    size = Size(tPillW, tPillH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawText(tm, topLeft = Offset(tPillLeft + 5f, tAxisY + 2.5f))
            }

            // 7b. Chart-anchored Ephemeral Laser Pointer Strokes (7s solid + 3s linear fade)
            if (!isCapturingSnapshot && (laserStrokes.isNotEmpty() || activeLaserStroke != null)) {
                val laserNow = laserFrameNowMs.longValue
                val strokesToDraw = buildList {
                    addAll(laserStrokes)
                    activeLaserStroke?.let { add(it) }
                }
                strokesToDraw.forEach { stroke ->
                    val alpha = computeLaserStrokeAlpha(stroke.endedAtMs, laserNow)
                    if (alpha <= 0.005f) return@forEach
                    val paneTarget = if (stroke.paneId == "main") {
                        ResolvedPaneTarget(
                            paneId = "main",
                            top = layout.mainTop,
                            bottom = layout.mainBottom,
                            valueToY = { p -> geo.priceToMainY(p) },
                            yToValue = { py -> geo.mainYToPrice(py) }
                        )
                    } else {
                        val slot = activeCanvasSlots.firstOrNull { it.scriptId == stroke.paneId } ?: return@forEach
                        ResolvedPaneTarget(
                            paneId = slot.scriptId,
                            top = slot.top,
                            bottom = slot.bottom,
                            valueToY = { v -> slot.valueToY(v) },
                            yToValue = { py -> slot.yToValue(py) }
                        )
                    }
                    val pts = if (stroke.points.isNotEmpty() && renderCandles.isNotEmpty()) {
                        stroke.points.map { anchor ->
                            projectLaserAnchorToScreen(
                                anchor = anchor,
                                candles = renderCandles,
                                timeframeMs = timeframeMsOverride,
                                geo = geo,
                                valueToY = paneTarget.valueToY
                            )
                        }
                    } else {
                        stroke.fallbackScreenPoints
                    }
                    if (pts.isEmpty()) return@forEach
                    val baseColor = Color(stroke.colorHex)
                    val corePx = with(density) { stroke.strokeWidthDp.dp.toPx() }
                    val haloPx = corePx * 2.7f
                    clipRect(layout.plotLeft, paneTarget.top, layout.plotRight, paneTarget.bottom) {
                        if (pts.size == 1) {
                            val pt = pts.first()
                            drawCircle(
                                color = baseColor.copy(alpha = 0.28f * alpha),
                                radius = haloPx * 0.75f,
                                center = pt
                            )
                            drawCircle(
                                color = baseColor.copy(alpha = 0.96f * alpha),
                                radius = corePx * 0.8f,
                                center = pt
                            )
                        } else {
                            reusableLaserPath.reset()
                            reusableLaserPath.moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size - 1) {
                                val midX = (pts[i].x + pts[i + 1].x) * 0.5f
                                val midY = (pts[i].y + pts[i + 1].y) * 0.5f
                                reusableLaserPath.quadraticTo(pts[i].x, pts[i].y, midX, midY)
                            }
                            reusableLaserPath.lineTo(pts.last().x, pts.last().y)
                            drawPath(
                                path = reusableLaserPath,
                                color = baseColor.copy(alpha = 0.26f * alpha),
                                style = Stroke(
                                    width = haloPx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = reusableLaserPath,
                                color = baseColor.copy(alpha = 0.96f * alpha),
                                style = Stroke(
                                    width = corePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }

            val activeLoupePos = loupeFocusPos
            if (activeLoupePos != null && renderCandles.isNotEmpty() && activeLoupePos.y <= layout.mainBottom + 4f) {
                drawPrecisionLoupe(
                    candles = renderCandles,
                    geo = geo,
                    focusScreenPos = activeLoupePos,
                    focusBarFloat = loupeFocusBarFloat,
                    focusPrice = loupeFocusPrice,
                    magnetSnapped = loupeMagnetSnapped,
                    minTick = minTick,
                    radiusPx = loupeRadiusPx,
                    bullColor = bullColor,
                    bearColor = bearColor,
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    accentColor = accentColor,
                    textMeasurer = textMeasurer,
                    labelStyle = labelTextStyle,
                    renderCache = renderCache,
                    reusableLoupePath = reusableLoupePath
                )
            }
        }

        // Interactive open-position pills (Entry X close + draggable SL/TP handles)
        if (!isCapturingSnapshot && showOpenPositions && openPositions.isNotEmpty() && renderCandles.isNotEmpty() && canvasSizePx.width > 0 && canvasSizePx.height > 0) {
            val posVp = viewportSnapshotState?.value ?: viewport
            val posLayout = computePaneLayout(
                totalW = canvasSizePx.width.toFloat(),
                totalH = canvasSizePx.height.toFloat(),
                showSubpane = hasSubpane && posVp.showSubpane,
                subpaneHeightFraction = posVp.subpaneHeightFraction,
                priceAxisWidthPx = priceAxisWidthPx,
                timeAxisHeightPx = timeAxisHeightPx,
                subpaneDividerHeightPx = subpaneDividerHeightPx
            )
            val posGeo = ChartGeometry.compute(
                candles = renderCandles,
                viewport = posVp,
                plotLeft = posLayout.plotLeft,
                plotRight = posLayout.plotRight,
                mainTop = posLayout.mainTop,
                mainBottom = posLayout.mainBottom,
                subTop = posLayout.subTop,
                subBottom = posLayout.subBottom
            )
            OpenPositionInteractivePills(
                positions = openPositions,
                liveMarkPrice = renderCandles.lastOrNull()?.close,
                geo = posGeo,
                plotLeft = posLayout.plotLeft,
                plotRight = posLayout.plotRight,
                mainTop = posLayout.mainTop,
                mainBottom = posLayout.mainBottom,
                minTick = minTick,
                bullColor = bullColor,
                bearColor = bearColor,
                surfaceColor = surfaceColor,
                liveDrag = liveOpenTradeDrag,
                onLiveDragChange = { liveOpenTradeDrag = it },
                onOpenCloseSheet = onOpenPositionCloseSheet,
                onCommitStopLoss = onCommitPositionStopLoss,
                onCommitTakeProfit = onCommitPositionTakeProfit,
                modifier = Modifier.fillMaxSize()
            )
        }

        val isAimConfirmVisible = !isCapturingSnapshot &&
            activeDrawingTool != DrawingToolType.NONE &&
            !activeDrawingTool.isFreehand &&
            aimTargetPos != null &&
            renderCandles.isNotEmpty() &&
            !isReplayPickingCut &&
            (!directDrawMode || draftStep > 1 || ((activeDrawingTool.isVariablePolyline || activeDrawingTool.isMultiVertexPattern) && draftDrawing != null))
        val isReplayConfirmVisible = !isCapturingSnapshot &&
            isReplayPickingCut &&
            replayPickBarIndex != null &&
            renderCandles.isNotEmpty()

        var aimConfirmBarHeightPx by remember { mutableIntStateOf(0) }
        var replayConfirmBarHeightPx by remember { mutableIntStateOf(0) }
        LaunchedEffect(isAimConfirmVisible) {
            if (!isAimConfirmVisible) aimConfirmBarHeightPx = 0
        }
        LaunchedEffect(isReplayConfirmVisible) {
            if (!isReplayConfirmVisible) replayConfirmBarHeightPx = 0
        }

        val aimConfirmBottomDp = when {
            externalBottomOverlayHeightDp > 0.dp -> subpaneReserveDp + externalBottomOverlayHeightDp + 12.dp
            hasExternalBottomOverlayBar -> subpaneReserveDp + 142.dp
            else -> subpaneReserveDp + 8.dp
        }
        val internalBottomClearanceDp = when {
            isAimConfirmVisible -> {
                val hDp = if (aimConfirmBarHeightPx > 0) with(density) { aimConfirmBarHeightPx.toDp() } else 52.dp
                (aimConfirmBottomDp - subpaneReserveDp) + hDp
            }
            isReplayConfirmVisible -> {
                val hDp = if (replayConfirmBarHeightPx > 0) with(density) { replayConfirmBarHeightPx.toDp() } else 52.dp
                8.dp + hDp
            }
            else -> 0.dp
        }
        val externalBottomClearanceDp = when {
            externalBottomOverlayHeightDp > 0.dp -> externalBottomOverlayHeightDp + 10.dp
            hasExternalBottomOverlayBar -> 56.dp
            else -> 0.dp
        }
        val bottomBarLiftDp = maxOf(internalBottomClearanceDp, externalBottomClearanceDp)

        val hasTopLeftHud = !isCapturingSnapshot && (
            (crosshairBarIndex == null && (indicators.isNotEmpty() || (appearance.showLegendHud && mewStats != null))) ||
                (crosshairBarIndex != null && crosshairBarIndex in renderCandles.indices)
            )
        LaunchedEffect(hasTopLeftHud) {
            if (!hasTopLeftHud) topLeftHudHeightPx = 0
        }
        LaunchedEffect(topLeftHudHeightPx) {
            onTopLeftHudHeightChange(topLeftHudHeightPx)
        }
        val topLeftHudClearanceDp = with(density) { topLeftHudHeightPx.toDp() }

        // BottomEnd Quick Pro Controls inside plot: [Auto] [Ruler / Jump-to-Latest] + Contextual Scale Menu
        if (!isCapturingSnapshot) {
            val activeVpUi = viewportSnapshotState?.value ?: viewport
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 72.dp, bottom = subpaneReserveDp + 8.dp + bottomBarLiftDp)
            ) {
                if (!isReplayPickingCut) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Small compact 'A' auto-scale button (tap toggles AutoFit, long-press opens price scale menu)
                        val autoSelected = viewportAutoFitUi
                        val scaleBadgeSuffix = buildString {
                            if (activeVpUi.scaleMode == PriceScaleMode.LOG) append("·L")
                            else if (activeVpUi.scaleMode == PriceScaleMode.PERCENT) append("·%")
                            if (activeVpUi.invertPriceAxis) append("·Inv")
                        }
                        val autoLabelText = "A$scaleBadgeSuffix"
                        val isCompactSingleA = scaleBadgeSuffix.isEmpty()
                        val autoShape = if (isCompactSingleA) CircleShape else RoundedCornerShape(15.dp)
                        Surface(
                            color = if (autoSelected) palette.accentDim else palette.card.copy(alpha = 0.90f),
                            shape = autoShape,
                            modifier = Modifier
                                .then(
                                    if (isCompactSingleA) Modifier.size(30.dp)
                                    else Modifier.heightIn(min = 30.dp)
                                )
                                .clip(autoShape)
                                .border(
                                    1.dp,
                                    if (autoSelected) palette.accent else palette.border.copy(alpha = 0.85f),
                                    autoShape
                                )
                                .combinedClickable(
                                    onClickLabel = strings.scaleAutoFullLabel,
                                    onClick = {
                                        val cur = viewportSnapshotState?.value ?: viewport
                                        if (!cur.autoFit) {
                                            onViewportChange(
                                                cur.copy(
                                                    manualPriceScale = 1f,
                                                    manualPriceOffset = 0.0,
                                                    lockedMinPrice = null,
                                                    lockedMaxPrice = null,
                                                    autoFit = true
                                                )
                                            )
                                        } else {
                                            onViewportChange(cur.copy(autoFit = false))
                                        }
                                    },
                                    onLongClick = {
                                        scaleMenuTappedPrice = renderCandles.lastOrNull()?.close
                                        showPriceScaleMenu = true
                                    }
                                )
                                .then(
                                    if (isCompactSingleA) Modifier
                                    else Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                                .testTag("scale_mode_auto")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = autoLabelText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (autoSelected) palette.accent else palette.textSecondary
                                )
                            }
                        }

                        // 3. Circular 3rd button: Jump-to-Latest when scrolled back (Ruler lives exclusively in the ••• tools menu)
                        if (showJumpToLatestUi) {
                            Surface(
                                color = palette.card.copy(alpha = 0.94f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, palette.accent.copy(alpha = 0.8f), CircleShape)
                                    .clickable {
                                        flingJob?.cancel()
                                        val cur = viewportSnapshotState?.value ?: viewport
                                        onViewportChange(cur.copy(rightOffsetBars = 8f))
                                    }
                                    .testTag("jump_to_latest_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardDoubleArrowRight,
                                        contentDescription = strings.jumpToLatest,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (showFloatingUtilityButtons) {
                            Surface(
                                color = palette.card.copy(alpha = 0.92f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, palette.border.copy(alpha = 0.85f), CircleShape)
                                    .clickable { showGoToDateDialog = true }
                                    .testTag("go_to_date_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = strings.goToDateDesc,
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = showPriceScaleMenu,
                    onDismissRequest = { showPriceScaleMenu = false },
                    modifier = Modifier
                        .background(palette.surface)
                        .testTag("price_scale_context_menu")
                ) {
                    Text(
                        text = strings.scaleMenuTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                strings.scaleAutoFullLabel,
                                color = if (viewportAutoFitUi) palette.accent else palette.textPrimary,
                                fontWeight = if (viewportAutoFitUi) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = {
                            if (viewportAutoFitUi) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            val cur = viewportSnapshotState?.value ?: viewport
                            onViewportChange(
                                cur.copy(
                                    manualPriceScale = 1f,
                                    manualPriceOffset = 0.0,
                                    lockedMinPrice = null,
                                    lockedMaxPrice = null,
                                    autoFit = true
                                )
                            )
                            showPriceScaleMenu = false
                        },
                        modifier = Modifier.testTag("scale_menu_auto")
                    )
                    DropdownMenuItem(
                        text = {
                            val isLog = activeVpUi.scaleMode == PriceScaleMode.LOG
                            Text(
                                strings.scaleLogFullLabel,
                                color = if (isLog) palette.accent else palette.textPrimary,
                                fontWeight = if (isLog) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = {
                            if (activeVpUi.scaleMode == PriceScaleMode.LOG) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            val cur = viewportSnapshotState?.value ?: viewport
                            val next = if (cur.scaleMode == PriceScaleMode.LOG) PriceScaleMode.LINEAR else PriceScaleMode.LOG
                            onViewportChange(
                                cur.copy(
                                    scaleMode = next,
                                    manualPriceScale = 1f,
                                    manualPriceOffset = 0.0,
                                    lockedMinPrice = null,
                                    lockedMaxPrice = null,
                                    autoFit = true
                                )
                            )
                            showPriceScaleMenu = false
                        },
                        modifier = Modifier.testTag("scale_mode_log")
                    )
                    DropdownMenuItem(
                        text = {
                            val isPct = activeVpUi.scaleMode == PriceScaleMode.PERCENT
                            Text(
                                strings.scalePercentFullLabel,
                                color = if (isPct) palette.accent else palette.textPrimary,
                                fontWeight = if (isPct) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = {
                            if (activeVpUi.scaleMode == PriceScaleMode.PERCENT) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            val cur = viewportSnapshotState?.value ?: viewport
                            val next = if (cur.scaleMode == PriceScaleMode.PERCENT) PriceScaleMode.LINEAR else PriceScaleMode.PERCENT
                            onViewportChange(
                                cur.copy(
                                    scaleMode = next,
                                    manualPriceScale = 1f,
                                    manualPriceOffset = 0.0,
                                    lockedMinPrice = null,
                                    lockedMaxPrice = null,
                                    autoFit = true
                                )
                            )
                            showPriceScaleMenu = false
                        },
                        modifier = Modifier.testTag("scale_mode_percent")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                strings.scaleInvertFullLabel,
                                color = if (activeVpUi.invertPriceAxis) palette.accent else palette.textPrimary,
                                fontWeight = if (activeVpUi.invertPriceAxis) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = {
                            if (activeVpUi.invertPriceAxis) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            val cur = viewportSnapshotState?.value ?: viewport
                            onViewportChange(
                                cur.copy(
                                    invertPriceAxis = !cur.invertPriceAxis,
                                    manualPriceScale = 1f,
                                    manualPriceOffset = 0.0,
                                    lockedMinPrice = null,
                                    lockedMaxPrice = null,
                                    autoFit = true
                                )
                            )
                            showPriceScaleMenu = false
                        },
                        modifier = Modifier.testTag("scale_mode_invert")
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                    DropdownMenuItem(
                        text = { Text(strings.scaleResetLabel, color = palette.textPrimary) },
                        leadingIcon = {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            val cur = viewportSnapshotState?.value ?: viewport
                            onViewportChange(
                                cur.copy(
                                    scaleMode = PriceScaleMode.LINEAR,
                                    invertPriceAxis = false,
                                    manualPriceScale = 1f,
                                    manualPriceOffset = 0.0,
                                    lockedMinPrice = null,
                                    lockedMaxPrice = null,
                                    autoFit = true
                                )
                            )
                            showPriceScaleMenu = false
                        },
                        modifier = Modifier.testTag("scale_menu_reset")
                    )
                    val tappedPrice = scaleMenuTappedPrice
                    if (tappedPrice != null && renderCandles.isNotEmpty()) {
                        val lastClose = renderCandles.last().close
                        val condDefault = if (tappedPrice >= lastClose) "PRICE_ABOVE" else "PRICE_BELOW"
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${strings.scaleAlertHerePrefix} ${PineTechnicalLib.formatPrice(tappedPrice, minTick)}",
                                    color = palette.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.AddAlert, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            },
                            onClick = {
                                quickAlertDraft = QuickAlertDraft(
                                    isIndicator = false,
                                    targetPrice = tappedPrice,
                                    priceCondition = condDefault,
                                    scriptId = "",
                                    plotTitle = "",
                                    isOverlayIndicator = false,
                                    indCondition = "CROSS_ABOVE",
                                    indThreshold = null,
                                    isRsiLike = false
                                )
                                showPriceScaleMenu = false
                            },
                            modifier = Modifier.testTag("scale_menu_quick_alert")
                        )
                    }
                }
            }
        }

        // Top-Left Interactive Indicator HUD (mockup-style stacked translucent pills when collapsed, full controls on expand)
        if (!isCapturingSnapshot && crosshairBarIndex == null && (indicators.isNotEmpty() || (appearance.showLegendHud && mewStats != null))) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 8.dp)
                    .onSizeChanged { topLeftHudHeightPx = it.height }
            ) {
                if (!legendExpanded) {
                    if (appearance.showLegendHud && mewStats != null && !hasTopLeftTable) {
                        Surface(
                            color = palette.surface.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .border(0.8.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                                .clickable { legendExpanded = true }
                                .then(if (indicators.isEmpty()) Modifier.testTag("indicator_legend_toggle") else Modifier)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                val emaLine = when {
                                    mewStats.isOrbIndex -> {
                                        val e = mewStats.latestEma200H1Value?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—"
                                        "EMA 200 1H  $e"
                                    }
                                    mewStats.isMewSupported -> {
                                        val e = mewStats.latestEmaValue?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—"
                                        "EMA(${timeframeLabelOverride})  $e"
                                    }
                                    else -> strings.mewDivOnlyHint
                                }
                                Text(
                                    text = emaLine,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (mewStats.isOrbIndex || mewStats.isMewSupported) palette.info else palette.textSecondary
                                )
                                if (mewStats.activeStatusText.isNotBlank()) {
                                    val badgeCol = when {
                                        mewStats.activeDir > 0 -> palette.bull
                                        mewStats.activeDir < 0 -> palette.bear
                                        else -> palette.warning
                                    }
                                    Text(
                                        text = mewStats.activeStatusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = badgeCol
                                    )
                                }
                            }
                        }
                    }

                    indicators.take(4).forEachIndexed { idx, model ->
                        val isHidden = model.scriptId in hiddenIndicatorIds
                        val allVisiblePlots = (model.overlayPlots + model.subpanePlots).filter { it.visible }
                        val valuesSummary = remember(allVisiblePlots, isHidden, minTick) {
                            if (isHidden || allVisiblePlots.isEmpty()) ""
                            else allVisiblePlots.take(2).mapNotNull { plot ->
                                val v = plot.values.lastOrNull { !it.isNaN() } ?: return@mapNotNull null
                                if (plot in model.overlayPlots) PineTechnicalLib.formatPrice(v, minTick)
                                else formatSubAxisVal(v)
                            }.joinToString(" ")
                        }
                        Surface(
                            color = palette.surface.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .border(0.8.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .then(if (idx == 0) Modifier.testTag("indicator_legend_toggle") else Modifier)
                                        .clickable { legendExpanded = true }
                                        .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = model.scriptTitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isHidden) palette.textMuted else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 120.dp)
                                    )
                                    if (valuesSummary.isNotBlank()) {
                                        Text(
                                            text = valuesSummary,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = allVisiblePlots.firstOrNull()?.defaultColor ?: palette.accent,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable { onToggleIndicatorVisibility(model.scriptId) }
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isHidden) strings.indShow else strings.indHide,
                                        tint = if (isHidden) palette.textMuted else palette.textSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (indicators.size > 4) {
                        Surface(
                            color = palette.surface.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .border(0.8.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                                .clickable { legendExpanded = true }
                        ) {
                            Text(
                                text = "+${indicators.size - 4} ${strings.indLegendTitle}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = palette.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .testTag("indicator_legend_toggle")
                                    .clickable { legendExpanded = false }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = strings.indLegendTitle,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${strings.indLegendTitle} (${visibleIndicators.size}/${indicators.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandLess,
                                    contentDescription = strings.indLegendTitle,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            if (appearance.showLegendHud && mewStats != null && !hasTopLeftTable) {
                                val emaLine = when {
                                    mewStats.isOrbIndex -> {
                                        val e = mewStats.latestEma200H1Value?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—"
                                        "EMA 200 1H  $e"
                                    }
                                    mewStats.isMewSupported -> {
                                        val e = mewStats.latestEmaValue?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: "—"
                                        "EMA(${timeframeLabelOverride})  $e"
                                    }
                                    else -> strings.mewDivOnlyHint
                                }
                                Text(
                                    text = emaLine,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = if (mewStats.isOrbIndex || mewStats.isMewSupported) palette.info else palette.textSecondary
                                )
                                if (mewStats.activeStatusText.isNotBlank()) {
                                    val badgeCol = when {
                                        mewStats.activeDir > 0 -> palette.bull
                                        mewStats.activeDir < 0 -> palette.bear
                                        else -> palette.warning
                                    }
                                    Text(
                                        text = mewStats.activeStatusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = badgeCol
                                    )
                                } else if (mewStats.isMewSupported) {
                                    Text(
                                        text = strings.setupWaitingCross,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            if (indicators.isNotEmpty()) {
                                Spacer(Modifier.size(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasSubpane) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .testTag("toggle_subpane_from_legend")
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.card.copy(alpha = 0.8f))
                                                .border(1.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                                .clickable {
                                                    val cur = viewportSnapshotState?.value ?: viewport
                                                    onViewportChange(cur.copy(showSubpane = !cur.showSubpane))
                                                }
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = strings.toggleSubpanesLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                                color = if (viewportShowSubpane) palette.accent else palette.textSecondary
                                            )
                                            Icon(
                                                imageVector = if (viewportShowSubpane) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                                contentDescription = strings.toggleSubpanesLabel,
                                                tint = if (viewportShowSubpane) palette.accent else palette.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        if (viewportShowSubpane) {
                                            val isSubpaneExpanded = subpaneFractionUi >= 0.42f
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier
                                                    .testTag("toggle_subpane_maximize_button")
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSubpaneExpanded) palette.accentDim else palette.card.copy(alpha = 0.8f))
                                                    .border(
                                                        1.dp,
                                                        if (isSubpaneExpanded) palette.accent else palette.border.copy(alpha = 0.65f),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable {
                                                        val cur = viewportSnapshotState?.value ?: viewport
                                                        val nextFrac = if (cur.subpaneHeightFraction >= 0.42f) 0.26f else 0.50f
                                                        onViewportChange(cur.copy(subpaneHeightFraction = nextFrac))
                                                        onSubpaneFractionCommitted(nextFrac)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSubpaneExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                                    contentDescription = if (isSubpaneExpanded) strings.subpaneRestoreDesc else strings.subpaneMaximizeDesc,
                                                    tint = if (isSubpaneExpanded) palette.accent else palette.textSecondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .testTag("ind_hud_add_button")
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.accentDim)
                                            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                            .clickable { onOpenIndicatorsDrawer() }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = strings.indAddMoreBtn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            color = palette.accent
                                        )
                                    }
                                }
                                Spacer(Modifier.size(4.dp))
                                indicators.forEach { model ->
                                    val isHidden = model.scriptId in hiddenIndicatorIds
                                    val allVisiblePlots = (model.overlayPlots + model.subpanePlots).filter { it.visible }
                                    val primaryPlot = allVisiblePlots.firstOrNull()
                                    val latestVal = primaryPlot?.values?.lastOrNull { !it.isNaN() }
                                    val valLabel = latestVal?.let {
                                        if (primaryPlot in model.overlayPlots) PineTechnicalLib.formatPrice(it, minTick)
                                        else formatSubAxisVal(it)
                                    }
                                    val subIdx = if (!isHidden && model.hasSubpane) {
                                        orderedSubpaneModels.indexOfFirst { it.scriptId == model.scriptId }
                                    } else -1
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Column(modifier = Modifier.widthIn(max = 210.dp)) {
                                            Text(
                                                text = if (allVisiblePlots.size <= 1 && valLabel != null && !isHidden) "${model.scriptTitle}: $valLabel" else model.scriptTitle,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = if (isHidden) palette.textSecondary.copy(alpha = 0.55f) else (primaryPlot?.defaultColor ?: palette.textPrimary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!isHidden && allVisiblePlots.size > 1) {
                                                val multiPlotText = buildAnnotatedString {
                                                    allVisiblePlots.take(3).forEachIndexed { idx, plot ->
                                                        val v = plot.values.lastOrNull { !it.isNaN() }
                                                        val formatted = v?.let {
                                                            if (plot in model.overlayPlots) PineTechnicalLib.formatPrice(it, minTick)
                                                            else formatSubAxisVal(it)
                                                        } ?: "—"
                                                        if (idx > 0) {
                                                            withStyle(SpanStyle(color = palette.textSecondary)) { append(" · ") }
                                                        }
                                                        withStyle(SpanStyle(color = plot.defaultColor, fontWeight = FontWeight.Medium)) {
                                                            append("${plot.title} $formatted")
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = multiPlotText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("ind_hud_values_${model.scriptId}")
                                                )
                                            }
                                        }
                                        if (orderedSubpaneModels.size > 1 && subIdx > 0) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .testTag("ind_move_up_${model.scriptId}")
                                                    .clickable { onMoveSubpaneIndicator(model.scriptId, -1) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowUpward,
                                                    contentDescription = strings.indMoveUp,
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        if (orderedSubpaneModels.size > 1 && subIdx in 0 until orderedSubpaneModels.lastIndex) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .testTag("ind_move_down_${model.scriptId}")
                                                    .clickable { onMoveSubpaneIndicator(model.scriptId, +1) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowDownward,
                                                    contentDescription = strings.indMoveDown,
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable { onToggleIndicatorVisibility(model.scriptId) }
                                        ) {
                                            Icon(
                                                imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (isHidden) strings.indShow else strings.indHide,
                                                tint = if (isHidden) palette.accent else palette.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .testTag("ind_alert_btn_${model.scriptId}")
                                                .clickable {
                                                    val isOverlay = primaryPlot != null && primaryPlot in model.overlayPlots
                                                    val pTitle = primaryPlot?.title ?: model.scriptTitle
                                                    val isRsi = pTitle.contains("RSI", true) || pTitle.contains("STOCH", true)
                                                    quickAlertDraft = QuickAlertDraft(
                                                        isIndicator = true,
                                                        targetPrice = null,
                                                        priceCondition = "PRICE_ABOVE",
                                                        scriptId = model.scriptId,
                                                        plotTitle = pTitle,
                                                        isOverlayIndicator = isOverlay,
                                                        indCondition = if (isOverlay) "PRICE_CROSS_IND_ABOVE" else "INDICATOR_ABOVE",
                                                        indThreshold = latestVal ?: if (isRsi) 70.0 else null,
                                                        isRsiLike = isRsi
                                                    )
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddAlert,
                                                contentDescription = strings.alertQuickIndTitle,
                                                tint = palette.warning,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable { onOpenIndicatorSettings(model.scriptId) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = model.scriptTitle,
                                                tint = palette.accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable { onRemoveIndicator(model.scriptId) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.indRemove,
                                                tint = palette.bear,
                                                modifier = Modifier.size(13.dp)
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

        // Crosshair OHLCV HUD + active subpane values + 1-tap "+ Alert here"
        if (!isCapturingSnapshot) {
            crosshairBarIndex?.let { idx ->
            if (idx in renderCandles.indices) {
                val c = renderCandles[idx]
                val mappedSubIdx = chartSeries.sourceBarIndices?.getOrNull(idx) ?: idx
                val targetAlertPrice = crosshairPrice ?: c.close
                val subScriptId = crosshairSubpaneScriptId
                val subValue = crosshairSubpaneValue
                val isSubpaneCrosshair = subScriptId != null && subValue != null
                fun openDraftFromCrosshair() {
                    if (subScriptId != null && subValue != null) {
                        val pTitle = crosshairSubpanePlotTitle ?: "RSI"
                        val v = subValue
                        val isRsi = pTitle.contains("RSI", true) || pTitle.contains("STOCH", true)
                        quickAlertDraft = QuickAlertDraft(
                            isIndicator = true,
                            targetPrice = null,
                            priceCondition = "PRICE_ABOVE",
                            scriptId = subScriptId,
                            plotTitle = pTitle,
                            isOverlayIndicator = false,
                            indCondition = if (v >= 50.0) "INDICATOR_ABOVE" else "INDICATOR_BELOW",
                            indThreshold = v,
                            isRsiLike = isRsi
                        )
                    } else {
                        val p = targetAlertPrice
                        val lastClose = renderCandles.lastOrNull()?.close
                        val defCond = if (lastClose != null && p < lastClose) "PRICE_BELOW" else "PRICE_ABOVE"
                        val firstOverlayModel = visibleIndicators.firstOrNull { it.overlayPlots.any { op -> op.visible } }
                        val firstOverlayPlot = firstOverlayModel?.overlayPlots?.firstOrNull { it.visible }
                        quickAlertDraft = QuickAlertDraft(
                            isIndicator = false,
                            targetPrice = p,
                            priceCondition = defCond,
                            scriptId = firstOverlayModel?.scriptId ?: AlertDispatcher.BUILTIN_RSI_SCRIPT_ID,
                            plotTitle = firstOverlayPlot?.title ?: AlertDispatcher.BUILTIN_RSI_PLOT_TITLE,
                            isOverlayIndicator = firstOverlayPlot != null,
                            indCondition = if (firstOverlayPlot != null) "PRICE_CROSS_IND_ABOVE" else "INDICATOR_ABOVE",
                            indThreshold = if (firstOverlayPlot != null) null else 70.0,
                            isRsiLike = firstOverlayPlot == null
                        )
                    }
                }
                val prevClose = if (idx > 0) renderCandles[idx - 1].close else c.open
                val changeAbs = c.close - prevClose
                val changePct = if (abs(prevClose) > 1e-12) (changeAbs / prevClose) * 100.0 else 0.0
                val changeSign = if (changeAbs >= 0.0) "+" else ""
                val changeColor = if (changeAbs >= 0.0) palette.bull else palette.bear
                val changeLabel = "$changeSign${PineTechnicalLib.formatPrice(changeAbs, minTick)} ($changeSign${"%.2f".format(Locale.US, changePct)}%)"
                val volLabel = formatCompactVolume(c.volume)

                Surface(
                    color = palette.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp, top = 8.dp)
                        .onSizeChanged { topLeftHudHeightPx = it.height }
                        .testTag("crosshair_ohlcv_hud")
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sdfCrosshair.format(Date(c.openTimeMs)), style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            Text(
                                text = changeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = changeColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("crosshair_change_text")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("O ${PineTechnicalLib.formatPrice(c.open, minTick)}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Text("H ${PineTechnicalLib.formatPrice(c.high, minTick)}", style = MaterialTheme.typography.labelSmall, color = palette.bull)
                            Text("L ${PineTechnicalLib.formatPrice(c.low, minTick)}", style = MaterialTheme.typography.labelSmall, color = palette.bear)
                            Text("C ${PineTechnicalLib.formatPrice(c.close, minTick)}", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                            Text("V $volLabel", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        if (orderedSubpaneModels.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                orderedSubpaneModels.take(3).forEach { m ->
                                    val p = m.subpanePlots.firstOrNull { it.visible } ?: return@forEach
                                    val v = p.values.getOrNull(mappedSubIdx)?.takeIf { !it.isNaN() } ?: return@forEach
                                    Text(
                                        text = "${p.title} ${formatSubAxisVal(v)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = p.defaultColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating on-chart '+' alert button directly beside the selected price/indicator crosshair level
                val activeCrosshairY = crosshairY
                if (activeCrosshairY != null && quickAlertDraft == null && !isReplayPickingCut && activeDrawingTool == DrawingToolType.NONE) {
                    val touchBoxSizePx = with(density) { 48.dp.roundToPx() }
                    val btnX = (canvasSizePx.width - priceAxisWidthPx - touchBoxSizePx + with(density) { 4.dp.roundToPx() })
                        .roundToInt()
                        .coerceAtLeast(8)
                    val maxPaneBottomPx = (canvasSizePx.height - timeAxisHeightPx - touchBoxSizePx).roundToInt().coerceAtLeast(8)
                    val btnY = (activeCrosshairY - touchBoxSizePx * 0.5f)
                        .roundToInt()
                        .coerceIn(4, maxPaneBottomPx)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset(btnX, btnY) }
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("chart_plus_alert_button")
                            .clickable { openDraftFromCrosshair() }
                    ) {
                        Surface(
                            color = palette.warning,
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(30.dp)
                                .border(1.5.dp, palette.onWarning, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.alertPlusDesc,
                                    tint = palette.onWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        } // end if (!isCapturingSnapshot) crosshair HUD

        // Floating Draggable Pine Tables (Mew Stats Dashboard / Stats Table — drag independently, double-tap to reset)
        visibleIndicators.forEach { model ->
            model.tables.forEachIndexed { tableIdx, table ->
                val tableKey = "${model.scriptId}_$tableIdx"
                val curOffset = dashboardDragOffsets[tableKey] ?: Offset.Zero
                val topEndOverlayClearanceDp = when {
                    isZenMode && isSwitchingTimeframe -> 82.dp
                    isZenMode -> 50.dp
                    isSwitchingTimeframe -> 38.dp
                    else -> 10.dp
                }
                val tableTopPad = when (table.position) {
                    PineTablePosition.TOP_LEFT -> if (topLeftHudHeightPx > 0) topLeftHudClearanceDp + 14.dp else 10.dp
                    PineTablePosition.TOP_CENTER -> maxOf(
                        topOverlayClearanceDp + 10.dp,
                        if (topLeftHudHeightPx > 0) topLeftHudClearanceDp + 14.dp else 10.dp,
                        if (isZenMode) 50.dp else 10.dp
                    )
                    PineTablePosition.TOP_RIGHT -> topEndOverlayClearanceDp
                    else -> 10.dp
                }
                PineDashboardOverlay(
                    table = table,
                    dragOffset = curOffset,
                    showDragHandle = !isCapturingSnapshot,
                    onDragDelta = { delta ->
                        val maxX = (canvasSizePx.width.toFloat() * 0.65f).coerceAtLeast(120f)
                        val maxY = (canvasSizePx.height.toFloat() * 0.65f).coerceAtLeast(120f)
                        val latest = dashboardDragOffsets[tableKey] ?: Offset.Zero
                        dashboardDragOffsets[tableKey] = Offset(
                            x = (latest.x + delta.x).coerceIn(-maxX, maxX),
                            y = (latest.y + delta.y).coerceIn(-maxY, maxY)
                        )
                    },
                    onResetPosition = { dashboardDragOffsets.remove(tableKey) },
                    modifier = Modifier
                        .align(mapTableAlignment(table.position))
                        .padding(
                            top = tableTopPad,
                            start = 10.dp,
                            end = 74.dp,
                            bottom = subpaneReserveDp
                        )
                )
            }
        }

        // Consolidated TopCenter Stack (Replay Hint, TradingView 2-Step Ruler Badge, Live Measurement HUD)
        val liveHudEntity = if (!isCapturingSnapshot && renderCandles.isNotEmpty() && !isReplayPickingCut) {
            liveEditedDrawing
        } else null
        val draftSnap = draftDrawing
        val liveHudDraft = if (!isCapturingSnapshot && renderCandles.isNotEmpty() && !isReplayPickingCut &&
            liveHudEntity == null && activeDrawingTool != DrawingToolType.NONE && !activeDrawingTool.isFreehand && draftSnap != null
        ) {
            val curDraft = draftSnap
            val aimPos = aimTargetPos
            if (aimPos != null) {
                val vp = viewportSnapshotState?.value ?: viewport
                val layout = computePaneLayout(
                    totalW = canvasSizePx.width.toFloat().coerceAtLeast(300f),
                    totalH = canvasSizePx.height.toFloat().coerceAtLeast(300f),
                    showSubpane = hasSubpane && vp.showSubpane,
                    subpaneHeightFraction = vp.subpaneHeightFraction,
                    priceAxisWidthPx = priceAxisWidthPx,
                    timeAxisHeightPx = timeAxisHeightPx,
                    subpaneDividerHeightPx = subpaneDividerHeightPx
                )
                val geo = ChartGeometry.compute(
                    candles = renderCandles,
                    viewport = vp,
                    plotLeft = layout.plotLeft,
                    plotRight = layout.plotRight,
                    mainTop = layout.mainTop,
                    mainBottom = layout.mainBottom,
                    subTop = layout.subTop,
                    subBottom = layout.subBottom
                )
                val hudSlots = computeSlotsFor(
                    c = renderCandles,
                    layout = layout,
                    geo = geo,
                    showSub = hasSubpane && vp.showSubpane,
                    groups = subpaneGroupInputs,
                    srcIdx = chartSeries.sourceBarIndices
                )
                val hudPane = resolvePaneForY(
                    y = aimPos.y,
                    layout = layout,
                    geo = geo,
                    slots = hudSlots,
                    forcedPaneId = curDraft.paneId
                )
                val aimTime = DrawingMath.barFloatToTime(renderCandles, geo.xToBarFloat(aimPos.x), timeframeMsOverride)
                val aimPrice = hudPane.yToValue(aimPos.y.coerceIn(hudPane.top, hudPane.bottom))
                if (activeDrawingTool.isMultiVertexPattern || activeDrawingTool.isVariablePolyline) {
                    curDraft.copy(
                        timeMs2 = aimTime,
                        price2 = aimPrice,
                        strokePoints = curDraft.strokePoints + (aimTime to aimPrice)
                    )
                } else if (draftStep == 3) {
                    val p3 = if (activeDrawingTool.supportsFreeTimeThirdAnchor) {
                        aimPrice
                    } else {
                        DrawingMath.computeParallelChannelOffsetPrice3(
                            candles = renderCandles,
                            timeframeMs = timeframeMsOverride,
                            timeMs1 = curDraft.timeMs1,
                            price1 = curDraft.price1,
                            timeMs2 = curDraft.timeMs2,
                            price2 = curDraft.price2,
                            rawTimeMs3 = aimTime,
                            rawPrice3 = aimPrice
                        )
                    }
                    curDraft.copy(timeMs3 = aimTime, price3 = p3)
                } else {
                    curDraft.copy(timeMs2 = aimTime, price2 = aimPrice)
                }
            } else {
                curDraft
            }
        } else null
        val liveHudText = when {
            liveHudEntity != null -> DrawingMath.formatDraftMeasurement(
                tool = DrawingToolType.fromName(liveHudEntity.toolType),
                timeMs1 = liveHudEntity.timeMs1,
                price1 = liveHudEntity.price1,
                timeMs2 = liveHudEntity.timeMs2,
                price2 = liveHudEntity.price2,
                price3 = liveHudEntity.price3,
                candles = renderCandles,
                timeframeMs = timeframeMsOverride,
                minTick = minTick,
                snapAngleDeg = activeAngleSnapDeg,
                vertexCount = DrawingMath.resolveStoredVertices(liveHudEntity).size
            )
            liveHudDraft != null -> DrawingMath.formatDraftMeasurement(
                tool = liveHudDraft.toolType,
                timeMs1 = liveHudDraft.timeMs1,
                price1 = liveHudDraft.price1,
                timeMs2 = liveHudDraft.timeMs2,
                price2 = liveHudDraft.price2,
                price3 = liveHudDraft.price3,
                candles = renderCandles,
                timeframeMs = timeframeMsOverride,
                minTick = minTick,
                snapAngleDeg = activeAngleSnapDeg,
                vertexCount = liveHudDraft.strokePoints.size
            )
            else -> ""
        }
        if (!isCapturingSnapshot && isLaserActive) {
            val activeLaserCol = Color(laserColorHex)
            val laserTopClearanceDp = maxOf(
                8.dp + topOverlayClearanceDp,
                if (topLeftHudHeightPx > 0) topLeftHudClearanceDp + 12.dp else 8.dp,
                if (isZenMode) 50.dp else 8.dp
            )
            val padLeftPx = with(density) { 12.dp.toPx() }
            val padRightPx = with(density) { 74.dp.toPx() }
            val padTopPx = with(density) { laserTopClearanceDp.toPx() }
            val padBottomPx = with(density) { 56.dp.toPx() }
            val cw = canvasSizePx.width.toFloat()
            val ch = canvasSizePx.height.toFloat()
            val minLaserX = if (cw > 0f) {
                -((cw - padLeftPx - padRightPx - laserPillSize.width) / 2f).coerceAtLeast(0f)
            } else with(density) { -120.dp.toPx() }
            val maxLaserX = if (cw > 0f) {
                (((cw - padLeftPx - padRightPx - laserPillSize.width) / 2f).coerceAtLeast(0f) + with(density) { 48.dp.toPx() })
            } else with(density) { 120.dp.toPx() }
            val minLaserY = -padTopPx.coerceAtLeast(0f)
            val maxLaserY = if (ch > 0f) {
                (ch - padTopPx - padBottomPx - laserPillSize.height).coerceAtLeast(0f)
            } else with(density) { 320.dp.toPx() }

            LaunchedEffect(minLaserX, maxLaserX, minLaserY, maxLaserY) {
                laserPillOffsetX = laserPillOffsetX.coerceIn(minLaserX, maxLaserX)
                laserPillOffsetY = laserPillOffsetY.coerceIn(minLaserY, maxLaserY)
            }

            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                shape = CircleShape,
                tonalElevation = 8.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = laserTopClearanceDp, start = 12.dp, end = 74.dp)
                    .offset { IntOffset(laserPillOffsetX.roundToInt(), laserPillOffsetY.roundToInt()) }
                    .onSizeChanged { laserPillSize = it }
                    .border(1.2.dp, activeLaserCol.copy(alpha = 0.80f), CircleShape)
                    .testTag("laser_pointer_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("laser_pill_drag_handle")
                            .size(48.dp)
                            .pointerInput(minLaserX, maxLaserX, minLaserY, maxLaserY) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    laserPillOffsetX = (laserPillOffsetX + dragAmount.x).coerceIn(minLaserX, maxLaserX)
                                    laserPillOffsetY = (laserPillOffsetY + dragAmount.y).coerceIn(minLaserY, maxLaserY)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        laserPillOffsetX = 0f
                                        laserPillOffsetY = 0f
                                    }
                                )
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Gesture,
                        contentDescription = null,
                        tint = activeLaserCol,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.laserPointerBadgeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 128.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(
                                    onClickLabel = strings.laserPointerColorDesc,
                                    onClick = { showLaserColorPicker = true }
                                )
                                .testTag("laser_color_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(activeLaserCol)
                                    .border(1.5.dp, palette.textPrimary.copy(alpha = 0.8f), CircleShape)
                            )
                        }
                        DropdownMenu(
                            expanded = showLaserColorPicker,
                            onDismissRequest = { showLaserColorPicker = false },
                            modifier = Modifier
                                .background(palette.surface)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .widthIn(min = 240.dp, max = 300.dp)
                        ) {
                            ColorSwatchesWithManualPicker(
                                swatches = listOf(
                                    0xFFFF3B5CL,
                                    0xFFFFD166L,
                                    0xFF38BDF8L,
                                    0xFF22C55EL,
                                    0xFFF4F4F6L
                                ),
                                selectedHex = laserColorHex,
                                testTagPrefix = "laser_color",
                                onColorSelected = { hex ->
                                    laserColorHex = hex
                                }
                            )
                        }
                    }
                    if (laserStrokes.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                laserStrokes.clear()
                                activeLaserStroke = null
                            },
                            modifier = Modifier.testTag("laser_clear_strokes_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.laserPointerClearBtn,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            isLaserActive = false
                            activeLaserStroke = null
                            showLaserColorPicker = false
                        },
                        modifier = Modifier.testTag("laser_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.laserPointerCloseDesc,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        if (!isCapturingSnapshot && (isReplayPickingCut || isRulerActive || liveHudText.isNotBlank())) {
            val effectiveTopCenterDp = maxOf(
                8.dp + topOverlayClearanceDp,
                if (topLeftHudHeightPx > 0) topLeftHudClearanceDp + 12.dp else 8.dp,
                if (isZenMode) 50.dp else 8.dp
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = effectiveTopCenterDp, start = 12.dp, end = 74.dp)
            ) {
                if (isReplayPickingCut) {
                    Surface(
                        color = palette.accent,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.replaySelectPrompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (isRulerActive) {
                    val rb1 = rulerBar1
                    val rp1 = rulerPrice1
                    val rb2 = rulerBar2
                    val rp2 = rulerPrice2
                    val effB2 = rb2 ?: if (rb1 != null) rulerCursorBar else null
                    val effP2 = rp2 ?: if (rp1 != null) rulerCursorPrice else null
                    val effT2 = rulerTime2 ?: if (rb1 != null) rulerCursorTime else null
                    val hasRange = rb1 != null && rp1 != null && effB2 != null && effP2 != null
                    val hasFullMeasure = rb1 != null && rp1 != null && rb2 != null && rp2 != null
                    val rTrendColor = if (hasRange && rp1 != null && effP2 != null) {
                        if (effP2 >= rp1) palette.bull else palette.bear
                    } else palette.accent
                    Surface(
                        color = palette.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .border(1.2.dp, rTrendColor.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                            .testTag("ruler_measurement_badge")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = strings.rulerToolDesc,
                                    tint = rTrendColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (hasRange && rp1 != null && effP2 != null) {
                                    val dp = effP2 - rp1
                                    val pct = if (abs(rp1) > 1e-12) (dp / rp1) * 100.0 else 0.0
                                    val sign = if (dp >= 0.0) "+" else ""
                                    Text(
                                        text = "$sign${PineTechnicalLib.formatPrice(dp, minTick)} ($sign${"%.2f".format(Locale.US, pct)}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = rTrendColor,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    val hintText = if (rb1 != null) strings.rulerCrosshairP2Hint else strings.rulerCrosshairP1Hint
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = if (rulerMagnetEnabled) palette.accentDim else palette.card,
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(7.dp))
                                        .border(
                                            1.dp,
                                            if (rulerMagnetEnabled) palette.accent else palette.border,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .clickable { rulerMagnetEnabled = !rulerMagnetEnabled }
                                        .testTag("ruler_magnet_toggle")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = strings.rulerMagnetLabel,
                                            tint = if (rulerMagnetEnabled) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "OHLC",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (rulerMagnetEnabled) palette.accent else palette.textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (hasFullMeasure && rp1 != null && rp2 != null && rb1 != null && rb2 != null) {
                                    val t1Final = rulerTime1 ?: DrawingMath.barFloatToTime(renderCandles, rb1, timeframeMsOverride)
                                    val t2Final = rulerTime2 ?: DrawingMath.barFloatToTime(renderCandles, rb2, timeframeMsOverride)
                                    Surface(
                                        color = palette.card,
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(7.dp))
                                            .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                                            .clickable {
                                                onDrawingCreated(
                                                    DrawingAnchorDragState(
                                                        toolType = DrawingToolType.DATE_PRICE_RANGE,
                                                        timeMs1 = t1Final,
                                                        price1 = rp1,
                                                        timeMs2 = t2Final,
                                                        price2 = rp2,
                                                        paneId = "main"
                                                    )
                                                )
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isRulerActive = false
                                                clearRulerPoints()
                                            }
                                            .testTag("ruler_pin_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = strings.rulerSaveDrawingLabel,
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = strings.rulerSaveDrawingLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Surface(
                                        color = palette.card,
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(7.dp))
                                            .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                                            .clickable {
                                                clearRulerPoints()
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .testTag("ruler_reset_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = strings.rulerResetLabel,
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = strings.rulerResetLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(palette.card.copy(alpha = 0.85f))
                                        .clickable {
                                            isRulerActive = false
                                            clearRulerPoints()
                                        }
                                        .testTag("ruler_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.rulerClearBtn,
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            if (hasRange && rb1 != null && effB2 != null) {
                                val barsCount = abs((effB2 - rb1).roundToInt())
                                val durStr = formatRulerDuration(abs((effT2 ?: 0L) - (rulerTime1 ?: 0L)))
                                val snap2 = if (rb2 != null) rulerSnapTag2 else rulerCursorSnapTag
                                val snapSuffix = buildString {
                                    if (rulerSnapTag1.isNotEmpty() || snap2.isNotEmpty()) {
                                        append(" · ")
                                        if (rulerSnapTag1.isNotEmpty()) append(rulerSnapTag1)
                                        if (rulerSnapTag1.isNotEmpty() && snap2.isNotEmpty()) append("→")
                                        if (snap2.isNotEmpty()) append(snap2)
                                    }
                                }
                                val hintTail = if (hasFullMeasure) " • ${strings.rulerTapOutsideHint}" else ""
                                Text(
                                    text = "$barsCount ${strings.rulerBarsLabel} • $durStr$snapSuffix$hintTail",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
                if (liveHudText.isNotBlank()) {
                    Surface(
                        color = palette.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .testTag("live_drawing_measurement_hud")
                    ) {
                        Text(
                            text = liveHudText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Floating thumb-friendly "Fijar P1 / Fijar P2" pill while aiming the free crosshair
        if (!isCapturingSnapshot && isRulerActive && (rulerBar1 == null || rulerBar2 == null) && rulerCursorBar != null && rulerCursorPrice != null) {
            val isLockingP1 = rulerBar1 == null
            val lockLabel = if (isLockingP1) strings.rulerLockP1Label else strings.rulerLockP2Label
            val pillAccent = if (isLockingP1) {
                palette.accent
            } else {
                val p1v = rulerPrice1 ?: 0.0
                val p2v = rulerCursorPrice ?: p1v
                if (p2v >= p1v) palette.bull else palette.bear
            }
            val pillTextColor = if (pillAccent.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            Surface(
                color = pillAccent,
                shape = CircleShape,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = subpaneReserveDp + 14.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                        val cb = rulerCursorBar ?: return@clickable
                        val cp = rulerCursorPrice ?: return@clickable
                        val ct = rulerCursorTime ?: DrawingMath.barFloatToTime(renderCandles, cb, timeframeMsOverride)
                        val ctag = rulerCursorSnapTag
                        if (isLockingP1) {
                            rulerBar1 = cb
                            rulerPrice1 = cp
                            rulerTime1 = ct
                            rulerSnapTag1 = ctag
                            rulerBar2 = null
                            rulerPrice2 = null
                            rulerTime2 = null
                            rulerSnapTag2 = ""
                        } else {
                            rulerBar2 = cb
                            rulerPrice2 = cp
                            rulerTime2 = ct
                            rulerSnapTag2 = ctag
                            rulerCursorBar = null
                            rulerCursorPrice = null
                            rulerCursorTime = null
                            rulerCursorSnapTag = ""
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("ruler_lock_point_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = lockLabel,
                        tint = pillTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = lockLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = pillTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Replay interactive cut confirmation bar
        if (!isCapturingSnapshot && isReplayPickingCut) {

            val pickIdx = replayPickBarIndex
            if (pickIdx != null && renderCandles.isNotEmpty()) {
                val minBar = 30.coerceAtMost(renderCandles.lastIndex)
                val maxBar = renderCandles.lastIndex
                Surface(
                    color = palette.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 8.dp, end = 70.dp, bottom = subpaneReserveDp + 8.dp)
                        .onSizeChanged { replayConfirmBarHeightPx = it.height }
                        .border(1.dp, palette.accent.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                        .testTag("replay_cut_confirm_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        TextButton(
                            onClick = { replayPickBarIndex = (pickIdx - 10).coerceIn(minBar, maxBar) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("replay_pick_minus10")
                        ) {
                            Text("-10", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                        TextButton(
                            onClick = { replayPickBarIndex = (pickIdx - 1).coerceIn(minBar, maxBar) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("replay_pick_minus1")
                        ) {
                            Text("-1", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                        Text(
                            text = "${strings.replayBarLabel} ${pickIdx + 1}/${renderCandles.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        TextButton(
                            onClick = { replayPickBarIndex = (pickIdx + 1).coerceIn(minBar, maxBar) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("replay_pick_plus1")
                        ) {
                            Text("+1", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                        TextButton(
                            onClick = { replayPickBarIndex = (pickIdx + 10).coerceIn(minBar, maxBar) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("replay_pick_plus10")
                        ) {
                            Text("+10", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                        Button(
                            onClick = {
                                val mappedIdx = chartSeries.sourceBarIndices?.getOrNull(pickIdx) ?: pickIdx
                                onReplayBarPicked(mappedIdx)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("confirm_replay_cut_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.replayConfirmCutBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bear.copy(alpha = 0.16f))
                                .clickable { onCancelReplayPick() }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("cancel_replay_pick_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.replayExit, tint = palette.bear, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Movable Crosshair (+) Confirm Bar when placing a non-freehand drawing tool
        if (isAimConfirmVisible) {
            val placedVertCount = draftDrawing?.strokePoints?.size ?: 0
            val nextVertNumber = placedVertCount + 1
            val btnLabel = when {
                activeDrawingTool == DrawingToolType.LONG_POSITION -> strings.drawPlaceLongBtn
                activeDrawingTool == DrawingToolType.SHORT_POSITION -> strings.drawPlaceShortBtn
                activeDrawingTool.isSinglePoint -> strings.drawPlaceHereBtn
                activeDrawingTool.isMultiVertexPattern -> {
                    val vLabels = DrawingMath.vertexLabelsForTool(activeDrawingTool, activeDrawingTool.requiredPoints)
                    val vLbl = vLabels.getOrNull(placedVertCount) ?: "P$nextVertNumber"
                    "${strings.drawSetPointPrefix} $vLbl"
                }
                activeDrawingTool.isVariablePolyline -> "${strings.drawSetPointPrefix} P$nextVertNumber"
                draftDrawing == null -> strings.drawSetP1Btn
                draftStep == 3 -> strings.drawSetP3Btn
                else -> strings.drawSetP2Btn
            }
            val undoBtnLabel = when {
                (activeDrawingTool.isMultiVertexPattern || activeDrawingTool.isVariablePolyline) && placedVertCount > 0 ->
                    "↩ P$placedVertCount"
                draftStep == 3 -> strings.drawUndoP2Btn
                else -> strings.drawUndoP1Btn
            }
            val btnContainerColor = when (activeDrawingTool) {
                DrawingToolType.LONG_POSITION -> appearance.posProfitColorHex.takeIf { it > 0L }?.let { Color(it) } ?: palette.bull
                DrawingToolType.SHORT_POSITION -> appearance.posLossColorHex.takeIf { it > 0L }?.let { Color(it) } ?: palette.bear
                else -> palette.accent
            }
            val btnContentColor = if (btnContainerColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White

            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 10.dp, end = 72.dp, bottom = aimConfirmBottomDp)
                    .onSizeChanged { aimConfirmBarHeightPx = it.height }
                    .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .testTag("drawing_aim_confirm_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    if (draftDrawing != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (activeDrawingTool.isMultiVertexPattern || activeDrawingTool.isVariablePolyline) {
                                        val pts = draftDrawing?.strokePoints.orEmpty()
                                        if (pts.size <= 1) {
                                            draftDrawing = null
                                            draftStep = 1
                                        } else {
                                            val popped = pts.dropLast(1)
                                            draftDrawing = draftDrawing?.copy(
                                                timeMs1 = popped.first().first,
                                                price1 = popped.first().second,
                                                timeMs2 = popped.last().first,
                                                price2 = popped.last().second,
                                                strokePoints = popped
                                            )
                                            draftStep = popped.size + 1
                                        }
                                    } else if (draftStep == 3) {
                                        draftStep = 2
                                        draftDrawing = draftDrawing?.copy(timeMs3 = 0L, price3 = 0.0)
                                    } else {
                                        draftDrawing = null
                                        draftStep = 1
                                    }
                                    activeAngleSnapDeg = null
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("undo_drawing_p1_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = undoBtnLabel, tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(undoBtnLabel, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                    }

                    Button(
                        onClick = {
                            val curAim = aimTargetPos ?: return@Button
                            val vp = viewportSnapshotState?.value ?: viewport
                            val layout = computePaneLayout(
                                totalW = canvasSizePx.width.toFloat().coerceAtLeast(300f),
                                totalH = canvasSizePx.height.toFloat().coerceAtLeast(300f),
                                showSubpane = hasSubpane && vp.showSubpane,
                                subpaneHeightFraction = vp.subpaneHeightFraction,
                                priceAxisWidthPx = priceAxisWidthPx,
                                timeAxisHeightPx = timeAxisHeightPx,
                                subpaneDividerHeightPx = subpaneDividerHeightPx
                            )
                            val geo = ChartGeometry.compute(
                                candles = renderCandles,
                                viewport = vp,
                                plotLeft = layout.plotLeft,
                                plotRight = layout.plotRight,
                                mainTop = layout.mainTop,
                                mainBottom = layout.mainBottom,
                                subTop = layout.subTop,
                                subBottom = layout.subBottom
                            )
                            val btnSlots = computeSlotsFor(
                                c = renderCandles,
                                layout = layout,
                                geo = geo,
                                showSub = hasSubpane && vp.showSubpane,
                                groups = subpaneGroupInputs,
                                srcIdx = chartSeries.sourceBarIndices
                            )
                            val forcedBtnPane = draftDrawing?.paneId
                                ?: if (activeDrawingTool.isMainPaneOnlyTool()) "main" else null
                            val aimPane = resolvePaneForY(
                                y = curAim.y,
                                layout = layout,
                                geo = geo,
                                slots = btnSlots,
                                forcedPaneId = forcedBtnPane
                            )
                            val aimBarF = geo.xToBarFloat(curAim.x)
                            val aimBarIdx = geo.xToBarIndex(curAim.x)
                            val aimTime = DrawingMath.barFloatToTime(renderCandles, aimBarF, timeframeMsOverride)
                            val rawP = aimPane.yToValue(curAim.y.coerceIn(aimPane.top, aimPane.bottom))
                            val confirmMagnetMode = if (aimPane.paneId == "main" && appearance.crosshairMagnet) appearance.magnetMode else MagnetMode.OFF
                            val snappedRawPrice = if (aimPane.paneId == "main") {
                                DrawingMath.snapPriceWithMagnetMode(
                                    candles = renderCandles,
                                    barIdx = aimBarIdx,
                                    rawPrice = rawP,
                                    touchYPx = curAim.y,
                                    geo = geo,
                                    magnetMode = confirmMagnetMode
                                ).first
                            } else rawP

                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val curDraft = draftDrawing
                            val panePadTop = (aimPane.top + 12f).coerceAtMost(aimPane.bottom - 4f)
                            val panePadBot = (aimPane.bottom - 12f).coerceAtLeast(aimPane.top + 4f)
                            when {
                                activeDrawingTool.usesDefaultLongShortPlacement -> {
                                    val (tp, sl, t2) = DrawingMath.computeDefaultLongShortPlacement(
                                        isLong = activeDrawingTool == DrawingToolType.LONG_POSITION,
                                        entryPrice = snappedRawPrice,
                                        timeMs1 = aimTime,
                                        candles = renderCandles,
                                        barIdx = aimBarIdx,
                                        timeframeMs = timeframeMsOverride,
                                        minTick = minTick
                                    )
                                    onDrawingCreated(
                                        DrawingAnchorDragState(
                                            toolType = activeDrawingTool,
                                            timeMs1 = aimTime,
                                            price1 = snappedRawPrice,
                                            timeMs2 = t2,
                                            price2 = tp,
                                            price3 = sl,
                                            styleConfig = DrawingStyleConfig().withPositionColorsFromPrefs(
                                                appearance.posProfitColorHex,
                                                appearance.posLossColorHex,
                                                appearance.posEntryColorHex
                                            ),
                                            paneId = aimPane.paneId
                                        )
                                    )
                                }
                                activeDrawingTool.isSinglePoint -> {
                                    onDrawingCreated(
                                        DrawingAnchorDragState(
                                            toolType = activeDrawingTool,
                                            timeMs1 = aimTime,
                                            price1 = snappedRawPrice,
                                            timeMs2 = aimTime,
                                            price2 = snappedRawPrice,
                                            paneId = aimPane.paneId
                                        )
                                    )
                                }
                                activeDrawingTool.isMultiVertexPattern -> {
                                    val nextPts = (curDraft?.strokePoints ?: emptyList()) + (aimTime to snappedRawPrice)
                                    if (nextPts.size >= activeDrawingTool.requiredPoints) {
                                        val completed = DrawingAnchorDragState(
                                            toolType = activeDrawingTool,
                                            timeMs1 = nextPts.first().first,
                                            price1 = nextPts.first().second,
                                            timeMs2 = nextPts.last().first,
                                            price2 = nextPts.last().second,
                                            strokePoints = nextPts,
                                            paneId = aimPane.paneId
                                        )
                                        draftDrawing = null
                                        draftStep = 1
                                        activeAngleSnapDeg = null
                                        activeAimPaneId = "main"
                                        onDrawingCreated(completed)
                                    } else {
                                        draftDrawing = DrawingAnchorDragState(
                                            toolType = activeDrawingTool,
                                            timeMs1 = nextPts.first().first,
                                            price1 = nextPts.first().second,
                                            timeMs2 = nextPts.last().first,
                                            price2 = nextPts.last().second,
                                            strokePoints = nextPts,
                                            paneId = aimPane.paneId
                                        )
                                        draftStep = nextPts.size + 1
                                        val nextX = if (curAim.x + 68f <= layout.plotRight - 20f) curAim.x + 68f else (curAim.x - 68f).coerceAtLeast(layout.plotLeft + 20f)
                                        val zigSign = if (nextPts.size % 2 == 1) -1f else 1f
                                        val nextY = (curAim.y + zigSign * 36f).coerceIn(panePadTop, panePadBot)
                                        aimTargetPos = Offset(nextX, nextY)
                                        aimMagnetTag = ""
                                    }
                                }
                                activeDrawingTool.isVariablePolyline -> {
                                    val nextPts = (curDraft?.strokePoints ?: emptyList()) + (aimTime to snappedRawPrice)
                                    draftDrawing = DrawingAnchorDragState(
                                        toolType = activeDrawingTool,
                                        timeMs1 = nextPts.first().first,
                                        price1 = nextPts.first().second,
                                        timeMs2 = nextPts.last().first,
                                        price2 = nextPts.last().second,
                                        strokePoints = nextPts,
                                        paneId = aimPane.paneId
                                    )
                                    draftStep = nextPts.size + 1
                                    val nextX = if (curAim.x + 68f <= layout.plotRight - 20f) curAim.x + 68f else (curAim.x - 68f).coerceAtLeast(layout.plotLeft + 20f)
                                    val nextY = if (curAim.y - 30f >= panePadTop) curAim.y - 30f else (curAim.y + 30f).coerceAtMost(panePadBot)
                                    aimTargetPos = Offset(nextX, nextY)
                                    aimMagnetTag = ""
                                }
                                curDraft == null -> {
                                    draftDrawing = DrawingAnchorDragState(
                                        toolType = activeDrawingTool,
                                        timeMs1 = aimTime,
                                        price1 = snappedRawPrice,
                                        timeMs2 = aimTime,
                                        price2 = snappedRawPrice,
                                        paneId = aimPane.paneId
                                    )
                                    draftStep = 2
                                    val nextX = if (curAim.x + 88f <= layout.plotRight - 20f) curAim.x + 88f else (curAim.x - 88f).coerceAtLeast(layout.plotLeft + 20f)
                                    val nextY = if (curAim.y - 36f >= panePadTop) curAim.y - 36f else (curAim.y + 36f).coerceAtMost(panePadBot)
                                    aimTargetPos = Offset(nextX, nextY)
                                    aimMagnetTag = ""
                                }
                                draftStep == 3 -> {
                                    val (finalT3, finalP3) = if (activeDrawingTool.supportsFreeTimeThirdAnchor) {
                                        aimTime to snappedRawPrice
                                    } else {
                                        aimTime to DrawingMath.computeParallelChannelOffsetPrice3(
                                            candles = renderCandles,
                                            timeframeMs = timeframeMsOverride,
                                            timeMs1 = curDraft.timeMs1,
                                            price1 = curDraft.price1,
                                            timeMs2 = curDraft.timeMs2,
                                            price2 = curDraft.price2,
                                            rawTimeMs3 = aimTime,
                                            rawPrice3 = snappedRawPrice
                                        )
                                    }
                                    val completed = curDraft.copy(timeMs3 = finalT3, price3 = finalP3)
                                    draftDrawing = null
                                    draftStep = 1
                                    activeAngleSnapDeg = null
                                    activeAimPaneId = "main"
                                    onDrawingCreated(completed)
                                }
                                else -> {
                                    val (finalT2, finalP2) = if (aimPane.paneId == "main" && angleSnapEnabled && activeDrawingTool.supportsAngleSnap) {
                                        val b1 = DrawingMath.timeToBarFloat(renderCandles, curDraft.timeMs1, timeframeMsOverride)
                                        val snapRes = DrawingMath.snapEndpointAngle45(
                                            geo = geo,
                                            x1 = geo.barToX(b1),
                                            y1 = geo.priceToMainY(curDraft.price1),
                                            rawX2 = curAim.x,
                                            rawY2 = curAim.y
                                        )
                                        DrawingMath.barFloatToTime(renderCandles, snapRes.barFloat, timeframeMsOverride) to snapRes.price
                                    } else {
                                        aimTime to snappedRawPrice
                                    }
                                    if (activeDrawingTool.usesDirectThreePointFlow) {
                                        draftDrawing = curDraft.copy(timeMs2 = finalT2, price2 = finalP2)
                                        draftStep = 3
                                        activeAngleSnapDeg = null
                                        val midX = if (activeDrawingTool.supportsFreeTimeThirdAnchor) {
                                            (geo.barToX(DrawingMath.timeToBarFloat(renderCandles, curDraft.timeMs1, timeframeMsOverride)) + curAim.x) * 0.5f
                                        } else curAim.x
                                        val nextX = midX.coerceIn(layout.plotLeft + 20f, (layout.plotRight - 20f).coerceAtLeast(layout.plotLeft + 20f))
                                        val nextY = if (curAim.y + 42f <= panePadBot) curAim.y + 42f else (curAim.y - 42f).coerceAtLeast(panePadTop)
                                        aimTargetPos = Offset(nextX, nextY)
                                        aimMagnetTag = ""
                                    } else {
                                        val completed = curDraft.copy(timeMs2 = finalT2, price2 = finalP2)
                                        draftDrawing = null
                                        draftStep = 1
                                        activeAngleSnapDeg = null
                                        activeAimPaneId = "main"
                                        onDrawingCreated(completed)
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = btnContainerColor,
                            contentColor = btnContentColor
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("confirm_drawing_aim_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(btnLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }

                    if (activeDrawingTool.isVariablePolyline && placedVertCount >= 2) {
                        Button(
                            onClick = {
                                val fin = draftDrawing ?: return@Button
                                val completed = fin.copy(
                                    timeMs1 = fin.strokePoints.first().first,
                                    price1 = fin.strokePoints.first().second,
                                    timeMs2 = fin.strokePoints.last().first,
                                    price2 = fin.strokePoints.last().second
                                )
                                draftDrawing = null
                                draftStep = 1
                                activeAngleSnapDeg = null
                                onDrawingCreated(completed)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.bull,
                                contentColor = if (palette.bull.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("finish_polyline_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.drawFinishPolylineBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Floating On-Chart Quick Alert Config Popover (Price OR Indicator)
        if (!isCapturingSnapshot) {
            quickAlertDraft?.let { draft ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .pointerInput(Unit) {
                            detectTapGestures { quickAlertDraft = null }
                        }
                        .testTag("on_chart_alert_scrim")
                ) {
                    OnChartQuickAlertPopover(
                        draft = draft,
                        minTick = minTick,
                        indicators = visibleIndicators,
                        onDismiss = { quickAlertDraft = null },
                        onConfirmPrice = { cond, price, msg ->
                            onCreateAlertAtPriceWithCondition(cond, price, msg)
                            quickAlertDraft = null
                            clearCrosshair()
                        },
                        onConfirmIndicator = { sid, title, cond, thresh, msg ->
                            onCreateIndicatorAlert(sid, title, cond, thresh, msg)
                            quickAlertDraft = null
                            clearCrosshair()
                        },
                        modifier = Modifier
                            .imePadding()
                            .padding(horizontal = 16.dp)
                    )
                }
            }

            // Right-side Delete Icon for the armed (tapped) price alert line
            val armedRule = armedAlertId?.let { id -> priceAlerts.firstOrNull { it.id == id } }
            val armedPrice = armedRule?.thresholdPrice
            if (armedRule != null &&
                armedPrice != null &&
                liveMovedAlert == null &&
                renderCandles.isNotEmpty() &&
                canvasSizePx.width > 0 &&
                canvasSizePx.height > 0
            ) {
                val activeVp = viewportSnapshotState?.value ?: viewport
                val activeShowSub = hasSubpane && activeVp.showSubpane
                val alertLayout = computePaneLayout(
                    totalW = canvasSizePx.width.toFloat(),
                    totalH = canvasSizePx.height.toFloat(),
                    showSubpane = activeShowSub,
                    subpaneHeightFraction = activeVp.subpaneHeightFraction,
                    priceAxisWidthPx = priceAxisWidthPx,
                    timeAxisHeightPx = timeAxisHeightPx,
                    subpaneDividerHeightPx = subpaneDividerHeightPx
                )
                val alertGeo = ChartGeometry.compute(
                    candles = renderCandles,
                    viewport = activeVp,
                    plotLeft = alertLayout.plotLeft,
                    plotRight = alertLayout.plotRight,
                    mainTop = alertLayout.mainTop,
                    mainBottom = alertLayout.mainBottom,
                    subTop = alertLayout.subTop,
                    subBottom = alertLayout.subBottom
                )
                val lineYPx = alertGeo.priceToMainY(armedPrice)
                if (lineYPx in (alertLayout.mainTop - 16f)..(alertLayout.mainBottom + 16f)) {
                    val touchPx = with(density) { 48.dp.toPx() }
                    val halfTouchPx = touchPx * 0.5f
                    val minCenterY = alertLayout.mainTop + halfTouchPx
                    val maxCenterY = (alertLayout.mainBottom - halfTouchPx).coerceAtLeast(minCenterY)
                    val clampedCenterY = lineYPx.coerceIn(minCenterY, maxCenterY)
                    val btnX = (alertLayout.plotRight - touchPx).roundToInt().coerceAtLeast(0)
                    val btnY = (clampedCenterY - halfTouchPx).roundToInt().coerceAtLeast(0)
                    IconButton(
                        onClick = {
                            onDeleteAlert(armedRule)
                            armedAlertId = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(btnX, btnY) }
                            .size(48.dp)
                            .testTag("delete_armed_alert_button")
                    ) {
                        Surface(
                            color = palette.bear,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(30.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.alertDeleteLineDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        // Go-To-Date Dialog
        if (showGoToDateDialog && !isCapturingSnapshot) {
            GoToDateDialog(
                candles = renderCandles,
                onJumpToTimestamp = { targetMs ->
                    flingJob?.cancel()
                    if (renderCandles.isNotEmpty()) {
                        if (targetMs < renderCandles.first().openTimeMs) {
                            onLoadMoreHistory()
                        }
                        val targetIdx = renderCandles.indices.minByOrNull {
                            abs(renderCandles[it].openTimeMs - targetMs)
                        } ?: 0
                        val cur = viewportSnapshotState?.value ?: viewport
                        val spacing = cur.barSpacingPx.coerceIn(3f, 64f)
                        val visibleHalfBars = (plotWidthPx / spacing) * 0.5f
                        val desiredRightEdgeBar = targetIdx.toFloat() + visibleHalfBars
                        val rawOffset = desiredRightEdgeBar - (renderCandles.size - 1).toFloat()
                        val clamped = ChartGeometry.clampRightOffset(
                            rightOffset = rawOffset,
                            totalBars = renderCandles.size,
                            plotWidth = plotWidthPx,
                            barSpacingPx = spacing
                        )
                        onViewportChange(cur.copy(rightOffsetBars = clamped))
                        crosshairBarIndex = targetIdx
                        crosshairPrice = renderCandles[targetIdx].close
                        crosshairY = null
                        crosshairSubpaneScriptId = null
                        crosshairSubpanePlotTitle = null
                        crosshairSubpaneValue = null
                    }
                    showGoToDateDialog = false
                },
                onDismiss = { showGoToDateDialog = false }
            )
        }
    }
    }
}

private fun formatCompactVolume(volume: Double): String {
    val v = abs(volume)
    return when {
        v >= 1_000_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000_000.0)}B"
        v >= 1_000_000.0 -> "${"%.2f".format(Locale.US, volume / 1_000_000.0)}M"
        v >= 1_000.0 -> "${"%.1f".format(Locale.US, volume / 1_000.0)}K"
        v >= 10.0 -> "${"%.1f".format(Locale.US, volume)}"
        else -> "${"%.3f".format(Locale.US, volume)}"
    }
}

private fun formatCountdown(remSec: Long): String {
    val h = remSec / 3600L
    val m = (remSec % 3600L) / 60L
    val s = remSec % 60L
    return if (h > 0L) {
        "%02d:%02d:%02d".format(Locale.US, h, m, s)
    } else {
        "%02d:%02d".format(Locale.US, m, s)
    }
}

@Composable
private fun PineDashboardOverlay(
    table: PineTable,
    dragOffset: Offset,
    showDragHandle: Boolean = true,
    onDragDelta: (Offset) -> Unit,
    onResetPosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    Column(
        modifier = modifier
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .clip(RoundedCornerShape(8.dp))
            .background(table.bgColor)
            .border(max(1, table.borderWidth).dp, table.borderColor, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onResetPosition() })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount)
                }
            }
    ) {
        for (r in 0 until table.rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                if (showDragHandle) {
                    if (r == 0) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Drag Dashboard",
                            tint = palette.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                    } else {
                        Spacer(Modifier.width(13.dp))
                    }
                }
                for (c in 0 until table.cols) {
                    val cell = table.cells.firstOrNull { it.row == r && it.col == c }
                    Text(
                        text = cell?.text.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (r == 0) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        color = cell?.textColor ?: palette.textPrimary,
                        modifier = Modifier.width(if (c == 0) 64.dp else 54.dp)
                    )
                }
            }
        }
    }
}

private fun mapTableAlignment(pos: PineTablePosition): Alignment = when (pos) {
    PineTablePosition.TOP_LEFT -> Alignment.TopStart
    PineTablePosition.TOP_CENTER -> Alignment.TopCenter
    PineTablePosition.TOP_RIGHT -> Alignment.TopEnd
    PineTablePosition.MIDDLE_LEFT -> Alignment.CenterStart
    PineTablePosition.MIDDLE_CENTER -> Alignment.Center
    PineTablePosition.MIDDLE_RIGHT -> Alignment.CenterEnd
    PineTablePosition.BOTTOM_LEFT -> Alignment.BottomStart
    PineTablePosition.BOTTOM_CENTER -> Alignment.BottomCenter
    PineTablePosition.BOTTOM_RIGHT -> Alignment.BottomEnd
}

private data class AxisBand(val top: Float, val bottom: Float)

private fun DrawScope.drawMainGrid(
    geo: ChartGeometry,
    minTick: Double,
    textMeasurer: TextMeasurer,
    axisStyle: TextStyle,
    renderCache: ChartRenderCache,
    totalW: Float,
    showGridLines: Boolean,
    gridColor: Color,
    borderColor: Color,
    blockedAxisBands: List<AxisBand> = emptyList()
) {
    val sampleMeasured = renderCache.measure(textMeasurer, "88888.88", axisStyle)
    val minReadableGapPx = (sampleMeasured.size.height + 10f).coerceAtLeast(24f)
    val niceTicks = geo.computeNicePriceTicks(minGapPx = minReadableGapPx)
    val placedLabelBands = ArrayList<AxisBand>(niceTicks.size + blockedAxisBands.size)
    placedLabelBands.addAll(blockedAxisBands)

    val axisRightPad = 5f
    val minTickY = geo.mainTop + 6f
    val maxTickY = geo.mainBottom - 6f

    if (niceTicks.isNotEmpty()) {
        for (price in niceTicks) {
            val y = geo.priceToMainY(price)
            if (y < geo.mainTop + 2f || y > geo.mainBottom - 2f) continue
            if (showGridLines) {
                drawLine(
                    color = gridColor,
                    start = Offset(geo.plotLeft, y),
                    end = Offset(geo.plotRight, y),
                    strokeWidth = 1f
                )
            }
            if (y in minTickY..maxTickY) {
                val txt = geo.formatAxisPrice(price, minTick)
                val measured = renderCache.measure(textMeasurer, txt, axisStyle)
                val topY = y - measured.size.height / 2f
                val botY = topY + measured.size.height
                val overlaps = placedLabelBands.any { band ->
                    botY + 1.5f > band.top && topY - 1.5f < band.bottom
                }
                if (!overlaps && topY >= geo.mainTop && botY <= geo.mainBottom) {
                    placedLabelBands.add(AxisBand(topY, botY))
                    clipRect(geo.plotRight + 1f, geo.mainTop, totalW, geo.mainBottom) {
                        val tx = (totalW - axisRightPad - measured.size.width).coerceAtLeast(geo.plotRight + 4f)
                        drawText(measured, topLeft = Offset(tx, topY))
                    }
                }
            }
        }
    } else {
        val rows = 14
        for (r in 0..rows) {
            val frac = r.toFloat() / rows.toFloat()
            val y = geo.mainTop + geo.mainHeight * frac
            if (showGridLines) {
                drawLine(
                    color = gridColor,
                    start = Offset(geo.plotLeft, y),
                    end = Offset(geo.plotRight, y),
                    strokeWidth = 1f
                )
            }
            if (r in 1 until rows) {
                val price = geo.mainYToPrice(y)
                val txt = geo.formatAxisPrice(price, minTick)
                val measured = renderCache.measure(textMeasurer, txt, axisStyle)
                val topY = y - measured.size.height / 2f
                val botY = topY + measured.size.height
                val overlaps = placedLabelBands.any { band ->
                    botY + 1.5f > band.top && topY - 1.5f < band.bottom
                }
                if (!overlaps) {
                    placedLabelBands.add(AxisBand(topY, botY))
                    clipRect(geo.plotRight + 1f, geo.mainTop, totalW, geo.mainBottom) {
                        val tx = (totalW - axisRightPad - measured.size.width).coerceAtLeast(geo.plotRight + 4f)
                        drawText(measured, topLeft = Offset(tx, topY))
                    }
                }
            }
        }
    }
    drawLine(
        color = borderColor,
        start = Offset(0f, geo.mainBottom),
        end = Offset(totalW, geo.mainBottom),
        strokeWidth = 1f
    )
}

private fun DrawScope.drawVolumeHistogram(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullVolPath: Path,
    bearVolPath: Path
) {
    if (candles.isEmpty()) return
    val range = geo.visibleRange()
    var maxVol = 0.0
    for (i in range) {
        maxVol = max(maxVol, candles[i].volume)
    }
    if (maxVol <= 0.0) return
    val maxBarH = geo.mainHeight * 0.13f
    val halfBarW = max(1.2f, geo.barSpacingPx * 0.65f) * 0.5f
    val bottom = geo.mainBottom

    bullVolPath.reset()
    bearVolPath.reset()
    for (i in range) {
        val c = candles[i]
        val x = geo.barToX(i.toFloat())
        val h = ((c.volume / maxVol) * maxBarH).toFloat()
        if (h <= 0f) continue
        val path = if (c.close >= c.open) bullVolPath else bearVolPath
        path.addRectFast(x - halfBarW, bottom - h, x + halfBarW, bottom)
    }
    drawPath(path = bullVolPath, color = bullColor.copy(alpha = 0.18f))
    drawPath(path = bearVolPath, color = bearColor.copy(alpha = 0.18f))
}

private fun Path.addRectFast(left: Float, top: Float, right: Float, bottom: Float) {
    asAndroidPath().addRect(left, top, right, bottom, android.graphics.Path.Direction.CW)
}

private fun Path.addOvalFast(left: Float, top: Float, right: Float, bottom: Float) {
    asAndroidPath().addOval(left, top, right, bottom, android.graphics.Path.Direction.CW)
}

private fun mapRawBarToDisplay(rawBarIndex: Int, sourceBarIndices: IntArray?): Int {
    if (sourceBarIndices == null || sourceBarIndices.isEmpty()) return rawBarIndex
    var lo = 0
    var hi = sourceBarIndices.lastIndex
    while (lo < hi) {
        val mid = (lo + hi) ushr 1
        if (sourceBarIndices[mid] < rawBarIndex) lo = mid + 1 else hi = mid
    }
    return lo
}

private fun DrawScope.drawPriceSeries(
    chartType: ChartType,
    chartSeries: TransformedChartSeries,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    accentColor: Color,
    borderColor: Color,
    crosshairDashEffect: PathEffect,
    bullWickPath: Path,
    bullBodyPath: Path,
    bearWickPath: Path,
    bearBodyPath: Path,
    reusableLinePath: Path,
    reusableFillPath: Path,
    renderCache: ChartRenderCache
) {
    val candles = chartSeries.displayCandles
    if (candles.isEmpty()) return
    when (chartType) {
        ChartType.CANDLES, ChartType.HEIKIN_ASHI, ChartType.RANGE_BARS -> {
            drawCandlesticks(candles, geo, bullColor, bearColor, bullWickPath, bullBodyPath, bearWickPath, bearBodyPath)
        }
        ChartType.HOLLOW_CANDLES -> {
            drawHollowCandlesticks(candles, geo, bullColor, bearColor, bullWickPath, bullBodyPath, bearWickPath, bearBodyPath)
        }
        ChartType.VOLUME_CANDLES -> {
            drawVolumeCandlesticks(candles, geo, bullColor, bearColor, bullWickPath, bullBodyPath, bearWickPath, bearBodyPath)
        }
        ChartType.OHLC_BARS -> {
            drawOhlcBars(candles, geo, bullColor, bearColor, bullBodyPath, bearBodyPath)
        }
        ChartType.HIGH_LOW -> {
            drawHighLowBars(candles, geo, bullColor, bearColor, bullBodyPath, bearBodyPath)
        }
        ChartType.COLUMNS -> {
            drawColumnsChart(candles, geo, bullColor, bearColor, bullBodyPath, bearBodyPath)
        }
        ChartType.LINE -> {
            drawCloseLineOrArea(candles, geo, accentColor, fillArea = false, withMarkers = false, linePath = reusableLinePath, fillPath = reusableFillPath, renderCache = renderCache)
        }
        ChartType.LINE_MARKERS -> {
            drawCloseLineOrArea(candles, geo, accentColor, fillArea = false, withMarkers = true, linePath = reusableLinePath, fillPath = reusableFillPath, renderCache = renderCache)
        }
        ChartType.STEP_LINE -> {
            drawStepLine(candles, geo, accentColor, linePath = reusableLinePath)
        }
        ChartType.AREA -> {
            drawCloseLineOrArea(candles, geo, accentColor, fillArea = true, withMarkers = false, linePath = reusableLinePath, fillPath = reusableFillPath, renderCache = renderCache)
        }
        ChartType.HLC_AREA -> {
            drawHlcArea(candles, geo, accentColor, bullColor, linePath = reusableLinePath, fillPath = reusableFillPath)
        }
        ChartType.BASELINE -> {
            drawBaselineChart(candles, geo, bullColor, bearColor, borderColor, crosshairDashEffect, reusableLinePath, reusableFillPath, renderCache)
        }
        ChartType.RENKO, ChartType.LINE_BREAK -> {
            drawRenkoBricks(candles, geo, bullColor, bearColor, borderColor, bullBodyPath, bearBodyPath)
        }
        ChartType.KAGI -> {
            drawKagiLines(candles, chartSeries.kagiIsYang, geo, bullColor, bearColor, bullBodyPath, bearBodyPath)
        }
        ChartType.POINT_FIGURE -> {
            drawPointAndFigure(candles, chartSeries.pnfBoxSize, geo, bullColor, bearColor, bullBodyPath, bearBodyPath)
        }
    }
}

private fun DrawScope.drawHollowCandlesticks(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullWickPath: Path,
    bullBodyPath: Path,
    bearWickPath: Path,
    bearBodyPath: Path
) {
    val range = geo.visibleRange()
    val halfBodyW = max(1.5f, geo.barSpacingPx * 0.7f) * 0.5f
    val halfWickW = max(1f, min(2.2f, geo.barSpacingPx * 0.15f)) * 0.5f
    val strokeW = max(1.3f, min(2.4f, geo.barSpacingPx * 0.14f))

    bullWickPath.reset()
    bullBodyPath.reset()
    bearWickPath.reset()
    bearBodyPath.reset()

    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yHigh = geo.priceToMainY(c.high)
        val yLow = geo.priceToMainY(c.low)
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val isBull = c.close >= c.open

        val bTop = min(yOpen, yClose)
        val bBot = max(bTop + 1.5f, max(yOpen, yClose))
        if (isBull) {
            val wTop = min(yHigh, yLow)
            val wBot = max(yHigh, yLow)
            if (wTop < bTop) {
                bullWickPath.addRectFast(cx - halfWickW, wTop, cx + halfWickW, bTop)
            }
            if (wBot > bBot) {
                bullWickPath.addRectFast(cx - halfWickW, bBot, cx + halfWickW, wBot)
            }
            bullBodyPath.addRectFast(cx - halfBodyW, bTop, cx + halfBodyW, bBot)
        } else {
            bearWickPath.addRectFast(cx - halfWickW, min(yHigh, yLow), cx + halfWickW, max(yHigh, yLow))
            bearBodyPath.addRectFast(cx - halfBodyW, bTop, cx + halfBodyW, bBot)
        }
    }

    drawPath(path = bullWickPath, color = bullColor)
    drawPath(path = bullBodyPath, color = bullColor, style = Stroke(width = strokeW))
    drawPath(path = bearWickPath, color = bearColor)
    drawPath(path = bearBodyPath, color = bearColor)
}

private fun DrawScope.drawVolumeCandlesticks(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullWickPath: Path,
    bullBodyPath: Path,
    bearWickPath: Path,
    bearBodyPath: Path
) {
    val range = geo.visibleRange()
    var maxVol = 1e-9
    for (i in range) {
        val v = candles[i].volume
        if (v.isFinite() && v > maxVol) maxVol = v
    }
    val halfWickW = max(1f, min(2.2f, geo.barSpacingPx * 0.14f)) * 0.5f
    bullWickPath.reset()
    bullBodyPath.reset()
    bearWickPath.reset()
    bearBodyPath.reset()

    for (i in range) {
        val c = candles[i]
        val volRatio = (c.volume / maxVol).toFloat().coerceIn(0.18f, 1.0f)
        val halfBodyW = max(1.4f, geo.barSpacingPx * (0.28f + 0.62f * volRatio)) * 0.5f
        val cx = geo.barToX(i.toFloat())
        val yHigh = geo.priceToMainY(c.high)
        val yLow = geo.priceToMainY(c.low)
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val isBull = c.close >= c.open
        val wickPath = if (isBull) bullWickPath else bearWickPath
        val bodyPath = if (isBull) bullBodyPath else bearBodyPath
        val wTop = min(yHigh, yLow)
        val wBot = max(yHigh, yLow).coerceAtLeast(wTop + 1f)
        wickPath.addRectFast(cx - halfWickW, wTop, cx + halfWickW, wBot)
        val bTop = min(yOpen, yClose)
        val bHeight = max(1.5f, abs(yClose - yOpen))
        bodyPath.addRectFast(cx - halfBodyW, bTop, cx + halfBodyW, bTop + bHeight)
    }
    drawPath(path = bullWickPath, color = bullColor)
    drawPath(path = bullBodyPath, color = bullColor)
    drawPath(path = bearWickPath, color = bearColor)
    drawPath(path = bearBodyPath, color = bearColor)
}

private fun DrawScope.drawOhlcBars(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullPath: Path,
    bearPath: Path
) {
    val range = geo.visibleRange()
    val tickW = max(2f, geo.barSpacingPx * 0.34f)
    val strokeW = max(1.4f, min(2.8f, geo.barSpacingPx * 0.18f))
    bullPath.reset()
    bearPath.reset()

    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yHigh = geo.priceToMainY(c.high)
        val yLow = geo.priceToMainY(c.low)
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val path = if (c.close >= c.open) bullPath else bearPath

        path.moveTo(cx, min(yHigh, yLow))
        path.lineTo(cx, max(yHigh, yLow).coerceAtLeast(min(yHigh, yLow) + 1f))
        path.moveTo(cx - tickW, yOpen)
        path.lineTo(cx, yOpen)
        path.moveTo(cx, yClose)
        path.lineTo(cx + tickW, yClose)
    }

    drawPath(path = bullPath, color = bullColor, style = Stroke(width = strokeW))
    drawPath(path = bearPath, color = bearColor, style = Stroke(width = strokeW))
}

private fun DrawScope.drawHighLowBars(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullPath: Path,
    bearPath: Path
) {
    val range = geo.visibleRange()
    val halfW = max(1.6f, geo.barSpacingPx * 0.42f) * 0.5f
    bullPath.reset()
    bearPath.reset()
    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yTop = min(geo.priceToMainY(c.high), geo.priceToMainY(c.low))
        val yBot = max(geo.priceToMainY(c.high), geo.priceToMainY(c.low)).coerceAtLeast(yTop + 2f)
        val target = if (c.close >= c.open) bullPath else bearPath
        target.addRectFast(cx - halfW, yTop, cx + halfW, yBot)
    }
    drawPath(path = bullPath, color = bullColor.copy(alpha = 0.85f))
    drawPath(path = bearPath, color = bearColor.copy(alpha = 0.85f))
}

private fun DrawScope.drawColumnsChart(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullPath: Path,
    bearPath: Path
) {
    val range = geo.visibleRange()
    val halfW = max(1.5f, geo.barSpacingPx * 0.62f) * 0.5f
    val baseY = geo.mainBottom
    bullPath.reset()
    bearPath.reset()
    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yClose = geo.priceToMainY(c.close).coerceIn(geo.mainTop, baseY - 2f)
        val prevClose = if (i > 0) candles[i - 1].close else c.open
        val target = if (c.close >= prevClose) bullPath else bearPath
        target.addRectFast(cx - halfW, yClose, cx + halfW, baseY)
    }
    drawPath(path = bullPath, color = bullColor.copy(alpha = 0.68f))
    drawPath(path = bearPath, color = bearColor.copy(alpha = 0.68f))
}

private fun DrawScope.drawCloseLineOrArea(
    candles: List<Candle>,
    geo: ChartGeometry,
    lineColor: Color,
    fillArea: Boolean,
    withMarkers: Boolean,
    linePath: Path,
    fillPath: Path,
    renderCache: ChartRenderCache
) {
    val range = geo.visibleRange()
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(candles.lastIndex)
    if (first > last) return

    linePath.reset()
    if (fillArea) fillPath.reset()

    val lastX = geo.barToX(last.toFloat())
    for (i in first..last) {
        val x = geo.barToX(i.toFloat())
        val y = geo.priceToMainY(candles[i].close)
        if (i == first) {
            linePath.moveTo(x, y)
            if (fillArea) {
                fillPath.moveTo(x, geo.mainBottom)
                fillPath.lineTo(x, y)
            }
        } else {
            linePath.lineTo(x, y)
            if (fillArea) fillPath.lineTo(x, y)
        }
    }
    if (fillArea) {
        fillPath.lineTo(lastX, geo.mainBottom)
        fillPath.close()
        drawPath(
            path = fillPath,
            brush = renderCache.verticalGradient(
                topColor = lineColor.copy(alpha = 0.32f),
                bottomColor = lineColor.copy(alpha = 0.02f),
                startY = geo.mainTop,
                endY = geo.mainBottom
            )
        )
    }
    drawPath(path = linePath, color = lineColor, style = Stroke(width = 2.4f))
    if (withMarkers) {
        val step = if (geo.barSpacingPx < 7f) 2 else 1
        val r = max(2.2f, min(4.2f, geo.barSpacingPx * 0.24f))
        for (i in first..last step step) {
            val x = geo.barToX(i.toFloat())
            val y = geo.priceToMainY(candles[i].close)
            drawCircle(color = lineColor, radius = r, center = Offset(x, y))
        }
    } else if (lastX in geo.plotLeft..geo.plotRight) {
        val lastY = geo.priceToMainY(candles[last].close)
        drawCircle(color = lineColor, radius = 3.8f, center = Offset(lastX, lastY))
    }
}

private fun DrawScope.drawStepLine(
    candles: List<Candle>,
    geo: ChartGeometry,
    lineColor: Color,
    linePath: Path
) {
    val range = geo.visibleRange()
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(candles.lastIndex)
    if (first > last) return

    linePath.reset()
    var prevY = geo.priceToMainY(candles[first].close)
    linePath.moveTo(geo.barToX(first.toFloat()), prevY)
    for (i in (first + 1)..last) {
        val x = geo.barToX(i.toFloat())
        val y = geo.priceToMainY(candles[i].close)
        linePath.lineTo(x, prevY)
        linePath.lineTo(x, y)
        prevY = y
    }
    drawPath(path = linePath, color = lineColor, style = Stroke(width = 2.3f))
}

private fun DrawScope.drawHlcArea(
    candles: List<Candle>,
    geo: ChartGeometry,
    lineColor: Color,
    bandColor: Color,
    linePath: Path,
    fillPath: Path
) {
    val range = geo.visibleRange()
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(candles.lastIndex)
    if (first > last) return

    linePath.reset()
    fillPath.reset()
    for (i in first..last) {
        val x = geo.barToX(i.toFloat())
        val yH = geo.priceToMainY(candles[i].high)
        val yC = geo.priceToMainY(candles[i].close)
        if (i == first) {
            fillPath.moveTo(x, yH)
            linePath.moveTo(x, yC)
        } else {
            fillPath.lineTo(x, yH)
            linePath.lineTo(x, yC)
        }
    }
    for (i in last downTo first) {
        val x = geo.barToX(i.toFloat())
        val yL = geo.priceToMainY(candles[i].low)
        fillPath.lineTo(x, yL)
    }
    fillPath.close()
    drawPath(path = fillPath, color = bandColor.copy(alpha = 0.22f))
    drawPath(path = linePath, color = lineColor, style = Stroke(width = 2.2f))
}

private fun DrawScope.drawPointAndFigure(
    candles: List<Candle>,
    pnfBoxSize: Double,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    xPath: Path,
    oPath: Path
) {
    val range = geo.visibleRange()
    val boxStep = pnfBoxSize.takeIf { it > 0.0 } ?: 1e-8
    val halfW = max(2.2f, min(14f, geo.barSpacingPx * 0.36f))
    val strokeW = max(1.4f, min(2.6f, halfW * 0.28f))
    xPath.reset()
    oPath.reset()

    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val isBullX = c.close >= c.open
        val botPrice = min(c.open, c.close)
        val topPrice = max(c.open, c.close)
        val boxesCount = (((topPrice - botPrice) / boxStep).roundToInt() + 1).coerceIn(1, 80)
        for (b in 0 until boxesCount) {
            val midPrice = botPrice + b * boxStep + boxStep * 0.5
            val cy = geo.priceToMainY(midPrice)
            val boxH = abs(geo.priceToMainY(midPrice + boxStep * 0.5) - geo.priceToMainY(midPrice - boxStep * 0.5))
            val r = max(2.0f, min(halfW, boxH * 0.42f))
            if (isBullX) {
                xPath.moveTo(cx - r, cy - r)
                xPath.lineTo(cx + r, cy + r)
                xPath.moveTo(cx + r, cy - r)
                xPath.lineTo(cx - r, cy + r)
            } else {
                oPath.addOvalFast(cx - r, cy - r, cx + r, cy + r)
            }
        }
    }
    drawPath(path = xPath, color = bullColor, style = Stroke(width = strokeW))
    drawPath(path = oPath, color = bearColor, style = Stroke(width = strokeW))
}

private fun DrawScope.drawBaselineChart(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    borderColor: Color,
    dashEffect: PathEffect,
    linePath: Path,
    fillPath: Path,
    renderCache: ChartRenderCache
) {
    val range = geo.visibleRange()
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(candles.lastIndex)
    if (first > last) return

    val baselinePrice = (candles[first].close + candles[last].close) * 0.5
    val baseY = geo.priceToMainY(baselinePrice).coerceIn(geo.mainTop + 4f, geo.mainBottom - 4f)

    linePath.reset()
    fillPath.reset()
    val firstX = geo.barToX(first.toFloat())
    val lastX = geo.barToX(last.toFloat())
    for (i in first..last) {
        val x = geo.barToX(i.toFloat())
        val y = geo.priceToMainY(candles[i].close)
        if (i == first) {
            linePath.moveTo(x, y)
            fillPath.moveTo(firstX, baseY)
            fillPath.lineTo(x, y)
        } else {
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
    }
    fillPath.lineTo(lastX, baseY)
    fillPath.close()

    drawLine(
        color = borderColor.copy(alpha = 0.85f),
        start = Offset(geo.plotLeft, baseY),
        end = Offset(geo.plotRight, baseY),
        strokeWidth = 1.2f,
        pathEffect = dashEffect
    )

    val upperColor = if (geo.isInverted) bearColor else bullColor
    val lowerColor = if (geo.isInverted) bullColor else bearColor
    clipRect(geo.plotLeft, geo.mainTop, geo.plotRight, baseY) {
        drawPath(
            path = fillPath,
            brush = renderCache.verticalGradient(
                topColor = upperColor.copy(alpha = 0.30f),
                bottomColor = upperColor.copy(alpha = 0.03f),
                startY = geo.mainTop,
                endY = baseY
            )
        )
        drawPath(path = linePath, color = upperColor, style = Stroke(width = 2.3f))
    }
    clipRect(geo.plotLeft, baseY, geo.plotRight, geo.mainBottom) {
        drawPath(
            path = fillPath,
            brush = renderCache.verticalGradient(
                topColor = lowerColor.copy(alpha = 0.03f),
                bottomColor = lowerColor.copy(alpha = 0.30f),
                startY = baseY,
                endY = geo.mainBottom
            )
        )
        drawPath(path = linePath, color = lowerColor, style = Stroke(width = 2.3f))
    }
}

private fun DrawScope.drawRenkoBricks(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    borderColor: Color,
    bullBodyPath: Path,
    bearBodyPath: Path
) {
    val range = geo.visibleRange()
    val halfBrickW = max(2f, geo.barSpacingPx * 0.92f) * 0.5f
    bullBodyPath.reset()
    bearBodyPath.reset()
    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val top = min(yOpen, yClose)
        val bot = max(top + 2f, max(yOpen, yClose))
        val target = if (c.close >= c.open) bullBodyPath else bearBodyPath
        target.addRectFast(cx - halfBrickW, top, cx + halfBrickW, bot)
    }
    drawPath(path = bullBodyPath, color = bullColor)
    drawPath(path = bearBodyPath, color = bearColor)
    drawPath(path = bullBodyPath, color = borderColor.copy(alpha = 0.45f), style = Stroke(width = 0.9f))
    drawPath(path = bearBodyPath, color = borderColor.copy(alpha = 0.45f), style = Stroke(width = 0.9f))
}

private fun DrawScope.drawKagiLines(
    candles: List<Candle>,
    kagiIsYang: BooleanArray?,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    yangPath: Path,
    yinPath: Path
) {
    val range = geo.visibleRange()
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(candles.lastIndex)
    if (first > last) return

    yangPath.reset()
    yinPath.reset()

    for (i in first..last) {
        val c = candles[i]
        val x = geo.barToX(i.toFloat())
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val isYang = kagiIsYang?.getOrNull(i) ?: (c.close >= c.open)
        val path = if (isYang) yangPath else yinPath
        if (i > first) {
            val prevX = geo.barToX((i - 1).toFloat())
            path.moveTo(prevX, yOpen)
            path.lineTo(x, yOpen)
        } else {
            path.moveTo(x, yOpen)
        }
        path.lineTo(x, yClose)
    }

    drawPath(path = yinPath, color = bearColor, style = Stroke(width = 2.0f))
    drawPath(path = yangPath, color = bullColor, style = Stroke(width = 4.4f))
}

private fun DrawScope.drawCandlesticks(
    candles: List<Candle>,
    geo: ChartGeometry,
    bullColor: Color,
    bearColor: Color,
    bullWickPath: Path,
    bullBodyPath: Path,
    bearWickPath: Path,
    bearBodyPath: Path
) {
    if (candles.isEmpty()) return
    val range = geo.visibleRange()
    val halfBodyW = max(1.5f, geo.barSpacingPx * 0.7f) * 0.5f
    val halfWickW = max(1f, min(2.2f, geo.barSpacingPx * 0.15f)) * 0.5f

    bullWickPath.reset()
    bullBodyPath.reset()
    bearWickPath.reset()
    bearBodyPath.reset()

    for (i in range) {
        val c = candles[i]
        val cx = geo.barToX(i.toFloat())
        val yHigh = geo.priceToMainY(c.high)
        val yLow = geo.priceToMainY(c.low)
        val yOpen = geo.priceToMainY(c.open)
        val yClose = geo.priceToMainY(c.close)
        val isBull = c.close >= c.open

        val wickPath = if (isBull) bullWickPath else bearWickPath
        val bodyPath = if (isBull) bullBodyPath else bearBodyPath

        val wTop = min(yHigh, yLow)
        val wBot = max(yHigh, yLow).coerceAtLeast(wTop + 1f)
        wickPath.addRectFast(cx - halfWickW, wTop, cx + halfWickW, wBot)

        val bTop = min(yOpen, yClose)
        val bHeight = max(1.5f, abs(yClose - yOpen))
        bodyPath.addRectFast(cx - halfBodyW, bTop, cx + halfBodyW, bTop + bHeight)
    }

    drawPath(path = bullWickPath, color = bullColor)
    drawPath(path = bullBodyPath, color = bullColor)
    drawPath(path = bearWickPath, color = bearColor)
    drawPath(path = bearBodyPath, color = bearColor)
}

private fun DrawScope.drawPriceAlertLines(
    alerts: List<AlertRuleEntity>,
    liveMovedAlert: Pair<Long, Double>?,
    armedAlertId: Long? = null,
    deleteReservePx: Float = 0f,
    geo: ChartGeometry,
    minTick: Double,
    alertDashEffect: PathEffect,
    textMeasurer: TextMeasurer,
    pillStyle: TextStyle,
    renderCache: ChartRenderCache,
    warningColor: Color = Color(0xFFFF9800),
    borderHighlightColor: Color = Color.White
) {
    if (alerts.isEmpty()) return
    for (rule in alerts) {
        val isDragging = liveMovedAlert?.first == rule.id
        val isArmed = armedAlertId == rule.id
        val isHighlighted = isDragging || isArmed
        val price = if (isDragging) liveMovedAlert.second else (rule.thresholdPrice ?: continue)
        val y = geo.priceToMainY(price)
        if (y < geo.mainTop - 16f || y > geo.mainBottom + 16f) continue
        drawLine(
            color = warningColor.copy(alpha = if (isHighlighted) 1f else 0.84f),
            start = Offset(geo.plotLeft, y),
            end = Offset(geo.plotRight, y),
            strokeWidth = when {
                isDragging -> 2.8f
                isArmed -> 2.2f
                else -> 1.5f
            },
            pathEffect = if (isHighlighted) null else alertDashEffect
        )
        if (isArmed && !isDragging) {
            // Subtle drag handle dot on the left to indicate the line is unlocked & draggable
            drawCircle(
                color = warningColor,
                radius = 5.5f,
                center = Offset(geo.plotLeft + 10f, y)
            )
            drawCircle(
                color = borderHighlightColor,
                radius = 2.5f,
                center = Offset(geo.plotLeft + 10f, y)
            )
        }
        val label = "ALT ${PineTechnicalLib.formatPrice(price, minTick)}"
        val m = renderCache.measure(textMeasurer, label, pillStyle)
        val padX = 6f
        val padY = 2.5f
        val pw = m.size.width + padX * 2f
        val ph = m.size.height + padY * 2f
        val rightInset = if (isArmed && !isDragging) (deleteReservePx + 6f) else 6f
        val pillLeft = (geo.plotRight - pw - rightInset).coerceAtLeast(geo.plotLeft + 4f)
        val pillTop = (y - ph / 2f).coerceIn(geo.mainTop + 2f, geo.mainBottom - ph - 2f)
        drawRoundRect(
            color = warningColor,
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(4f, 4f)
        )
        if (isHighlighted) {
            drawRoundRect(
                color = borderHighlightColor.copy(alpha = 0.9f),
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.6f)
            )
        }
        drawText(m, topLeft = Offset(pillLeft + padX, pillTop + padY))
    }
}

private fun DrawScope.drawPlotSeries(
    plot: PlotSeries,
    geo: ChartGeometry,
    isSubpane: Boolean,
    reusablePath: Path,
    subpaneSlot: SubpaneSlotGeometry? = null,
    sourceBarIndices: IntArray? = null
) {
    val vals = plot.values
    if (vals.isEmpty()) return
    val range = geo.visibleRange()
    val maxIdx = if (sourceBarIndices != null) (geo.totalBars - 1) else vals.lastIndex
    val first = range.first.coerceAtLeast(0)
    val last = range.last.coerceAtMost(maxIdx)
    if (first > last) return

    fun mapY(v: Double): Float = when {
        subpaneSlot != null -> subpaneSlot.valueToY(v)
        isSubpane -> geo.valueToSubY(v)
        else -> geo.priceToMainY(v)
    }

    fun valueAt(displayIdx: Int): Double {
        val rawIdx = if (sourceBarIndices != null) sourceBarIndices.getOrElse(displayIdx) { -1 } else displayIdx
        return if (rawIdx in vals.indices) vals[rawIdx] else Double.NaN
    }

    val isHistogram = plot.style == PinePlotStyle.HISTOGRAM ||
        (isSubpane && plot.title.equals("Histogram", ignoreCase = true))
    if (isHistogram) {
        val minR = subpaneSlot?.minVal ?: geo.subMinVal
        val maxR = subpaneSlot?.maxVal ?: geo.subMaxVal
        val baselineVal = 0.0.coerceIn(minR, maxR)
        val baselineY = mapY(baselineVal)
        val barW = max(1.6f, geo.barSpacingPx * 0.56f)
        for (i in first..last) {
            val rawIdx = if (sourceBarIndices != null) sourceBarIndices.getOrElse(i) { -1 } else i
            val v = if (rawIdx in vals.indices) vals[rawIdx] else Double.NaN
            if (v.isNaN()) continue
            val x = geo.barToX(i.toFloat())
            val y = mapY(v)
            val col = plot.colors?.getOrNull(rawIdx)
                ?: if (v >= 0.0) BullGreen.copy(alpha = 0.55f) else BearRed.copy(alpha = 0.55f)
            val top = min(y, baselineY)
            val h = max(1.5f, abs(y - baselineY))
            drawRect(
                color = col,
                topLeft = Offset(x - barW / 2f, top),
                size = Size(barW, h)
            )
        }
        return
    }

    if (plot.style == PinePlotStyle.CIRCLES) {
        if (plot.id == "mew_rsi_ob" || plot.id == "mew_rsi_mid" || plot.id == "mew_rsi_os") {
            val levelVal = valueAt(first)
            if (!levelVal.isNaN()) {
                val y = mapY(levelVal)
                val x1 = geo.barToX(first.toFloat())
                val x2 = geo.barToX(last.toFloat())
                val dotLen = max(1.6f, plot.lineWidth.toFloat())
                drawLine(
                    color = plot.defaultColor,
                    start = Offset(x1, y),
                    end = Offset(x2, y),
                    strokeWidth = max(1f, plot.lineWidth.toFloat()),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(dotLen * 2f, dotLen * 3f), 0f)
                )
            }
            return
        }
        val stepSize = if (plot.id.startsWith("mew_") || geo.barSpacingPx >= 3.5f) 1 else 2
        val radius = max(1.4f, plot.lineWidth.toFloat())
        for (i in first..last step stepSize) {
            val v = valueAt(i)
            if (v.isNaN()) continue
            val x = geo.barToX(i.toFloat())
            val y = mapY(v)
            drawCircle(color = plot.defaultColor, radius = radius, center = Offset(x, y))
        }
        return
    }

    val perBarColors = plot.colors
    if (perBarColors == null) {
        // Fast single-Path batching for uniform-color LINE series (zero per-segment drawLine overhead)
        reusablePath.reset()
        var hasSegmentStart = false
        for (i in first..last) {
            val v = valueAt(i)
            if (v.isNaN()) {
                hasSegmentStart = false
                continue
            }
            val x = geo.barToX(i.toFloat())
            val y = mapY(v)
            if (!hasSegmentStart) {
                reusablePath.moveTo(x, y)
                hasSegmentStart = true
            } else {
                reusablePath.lineTo(x, y)
            }
        }
        drawPath(
            path = reusablePath,
            color = plot.defaultColor,
            style = Stroke(width = plot.lineWidth.toFloat())
        )
    } else {
        // Batch consecutive same-color segments into reusablePath to avoid per-bar drawLine overhead
        var prevX = Float.NaN
        var prevY = Float.NaN
        var runColor: Color? = null
        val stroke = Stroke(width = plot.lineWidth.toFloat())
        reusablePath.reset()
        for (i in first..last) {
            val rawIdx = if (sourceBarIndices != null) sourceBarIndices.getOrElse(i) { -1 } else i
            val v = if (rawIdx in vals.indices) vals[rawIdx] else Double.NaN
            if (v.isNaN()) {
                if (runColor != null) {
                    drawPath(path = reusablePath, color = runColor, style = stroke)
                    reusablePath.reset()
                    runColor = null
                }
                prevX = Float.NaN
                prevY = Float.NaN
                continue
            }
            val x = geo.barToX(i.toFloat())
            val y = mapY(v)
            val segColor = perBarColors.getOrNull(rawIdx) ?: plot.defaultColor
            if (!prevX.isNaN() && !prevY.isNaN()) {
                if (runColor != segColor) {
                    if (runColor != null) {
                        drawPath(path = reusablePath, color = runColor, style = stroke)
                        reusablePath.reset()
                    }
                    runColor = segColor
                    reusablePath.moveTo(prevX, prevY)
                }
                reusablePath.lineTo(x, y)
            }
            prevX = x
            prevY = y
        }
        if (runColor != null) {
            drawPath(path = reusablePath, color = runColor, style = stroke)
        }
    }
}

private fun formatSubAxisVal(v: Double): String {
    val a = abs(v)
    return when {
        a >= 1_000_000.0 -> "%.1fM".format(Locale.US, v / 1_000_000.0)
        a >= 1_000.0 -> "%.1fK".format(Locale.US, v / 1_000.0)
        a >= 10.0 -> "%.0f".format(Locale.US, v)
        a >= 1.0 -> "%.1f".format(Locale.US, v)
        else -> "%.3f".format(Locale.US, v)
    }
}

private fun DrawScope.drawMultiSubpanes(
    geo: ChartGeometry,
    slots: List<SubpaneSlotGeometry>,
    models: List<IndicatorRenderModel>,
    indicatorAlerts: List<AlertRuleEntity>,
    alertDashEffect: PathEffect,
    alertPillStyle: TextStyle,
    textMeasurer: TextMeasurer,
    axisStyle: TextStyle,
    renderCache: ChartRenderCache,
    totalW: Float,
    surfaceColor: Color,
    borderColor: Color,
    gridColor: Color,
    accentColor: Color,
    subgridDashEffect: PathEffect,
    reusableFillPath: Path,
    reusablePlotPath: Path,
    sourceBarIndices: IntArray? = null,
    renderCandles: List<Candle> = emptyList(),
    drawings: List<ChartDrawingEntity> = emptyList(),
    liveOverrideDrawing: ChartDrawingEntity? = null,
    draftDrawing: DrawingAnchorDragState? = null,
    draftColorHex: Long = 0xFFF4F4F6L,
    draftStrokeWidth: Float = 2.5f,
    draftLineStyle: DrawingLineStyle = DrawingLineStyle.SOLID,
    selectedDrawingId: String? = null,
    timeframeMs: Long = 300_000L,
    minTick: Double = 0.01,
    activeTimeframe: Timeframe = Timeframe.M5,
    hideAllDrawings: Boolean = false,
    activeDrawingAlertIds: Set<String> = emptySet(),
    reusableChannelPath: Path = reusableFillPath,
    reusableBrushPath: Path = reusablePlotPath,
    labelTextStyle: TextStyle = axisStyle,
    bullColor: Color = BullGreen,
    bearColor: Color = BearRed,
    infoColor: Color = Color(0xFF2962FF),
    warningColor: Color = Color(0xFFFF9800)
) {
    val divH = (geo.subTop - geo.mainBottom).coerceAtLeast(4f)
    val divCenterY = geo.mainBottom + divH * 0.5f
    // Minimal centered resize pill only (no divider line)
    val handleW = 54f
    val handleH = 5f
    val handleLeft = geo.plotRight * 0.5f - handleW * 0.5f
    drawRoundRect(
        color = surfaceColor.copy(alpha = 0.92f),
        topLeft = Offset(handleLeft - 6f, divCenterY - (handleH + 8f) * 0.5f),
        size = Size(handleW + 12f, handleH + 8f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawRoundRect(
        color = accentColor.copy(alpha = 0.78f),
        topLeft = Offset(handleLeft, divCenterY - handleH * 0.5f),
        size = Size(handleW, handleH),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )

    if (slots.isEmpty()) return
    val visRange = geo.visibleRange()
    val first = visRange.first.coerceAtLeast(0)

    slots.forEachIndexed { slotIdx, slot ->
        val model = models.getOrNull(slotIdx) ?: return@forEachIndexed
        if (slotIdx > 0) {
            val sepY = slot.top - 3f
            drawLine(
                color = borderColor.copy(alpha = 0.75f),
                start = Offset(0f, sepY),
                end = Offset(totalW, sepY),
                strokeWidth = 1f
            )
        }

        val gridLevels: List<Double> = when {
            slot.minVal == 0.0 && slot.maxVal == 100.0 -> listOf(70.0, 50.0, 30.0)
            slot.minVal == -100.0 && slot.maxVal == 0.0 -> listOf(-20.0, -50.0, -80.0)
            slot.isZeroBased && slot.minVal < 0.0 && slot.maxVal > 0.0 -> {
                listOf(slot.maxVal * 0.72, 0.0, slot.minVal * 0.72)
            }
            else -> {
                val mid = (slot.minVal + slot.maxVal) * 0.5
                val pad = (slot.maxVal - slot.minVal) * 0.15
                listOf(slot.maxVal - pad, mid, slot.minVal + pad)
            }
        }

        val isFixedBounds = (slot.minVal == 0.0 && slot.maxVal == 100.0) ||
            (slot.minVal == -100.0 && slot.maxVal == 0.0)
        for (lvl in gridLevels) {
            val y = slot.valueToY(lvl)
            drawLine(
                color = if (lvl == 0.0) borderColor else gridColor,
                start = Offset(geo.plotLeft, y),
                end = Offset(geo.plotRight, y),
                strokeWidth = if (lvl == 0.0) 1.2f else 1f,
                pathEffect = if (lvl == 0.0) null else subgridDashEffect
            )
            val label = if (isFixedBounds) lvl.toInt().toString() else formatSubAxisVal(lvl)
            val m = renderCache.measure(textMeasurer, label, axisStyle)
            val clampedY = (y - m.size.height / 2f).coerceIn(
                slot.top + 1f,
                (slot.bottom - m.size.height - 1f).coerceAtLeast(slot.top + 1f)
            )
            val subAxisRightPad = 5f
            val subAxisX = (totalW - subAxisRightPad - m.size.width).coerceAtLeast(geo.plotRight + 4f)
            drawText(m, topLeft = Offset(subAxisX, clampedY))
        }

        clipRect(geo.plotLeft, slot.top, geo.plotRight, slot.bottom) {
            model.subpaneFills.forEach { fill ->
                val series = model.subpanePlots.firstOrNull { it.id == fill.seriesIdA } ?: return@forEach
                val maxFillIdx = if (sourceBarIndices != null) (geo.totalBars - 1) else series.values.lastIndex
                val last = visRange.last.coerceAtMost(maxFillIdx)
                if (first <= last) {
                    if (fill.isOverbought) {
                        val yThresh = slot.valueToY(fill.lowerThreshold)
                        val yTop = slot.valueToY(fill.upperThreshold)
                        reusableFillPath.reset()
                        var started = false
                        for (i in first..last) {
                            val rawIdx = if (sourceBarIndices != null) sourceBarIndices.getOrElse(i) { -1 } else i
                            val v = if (rawIdx in series.values.indices) series.values[rawIdx] else Double.NaN
                            val x = geo.barToX(i.toFloat())
                            if (!v.isNaN() && v > fill.lowerThreshold) {
                                val y = slot.valueToY(v)
                                if (!started) {
                                    reusableFillPath.moveTo(x, yThresh)
                                    reusableFillPath.lineTo(x, y)
                                    started = true
                                } else {
                                    reusableFillPath.lineTo(x, y)
                                }
                            } else if (started) {
                                reusableFillPath.lineTo(x, yThresh)
                                reusableFillPath.close()
                                started = false
                            }
                        }
                        if (started) {
                            reusableFillPath.lineTo(geo.barToX(last.toFloat()), yThresh)
                            reusableFillPath.close()
                        }
                        drawPath(
                            path = reusableFillPath,
                            brush = renderCache.verticalGradient(
                                topColor = fill.topColor,
                                bottomColor = fill.bottomColor,
                                startY = yTop,
                                endY = yThresh
                            )
                        )
                    } else {
                        val yThresh = slot.valueToY(fill.upperThreshold)
                        val yBot = slot.valueToY(fill.lowerThreshold)
                        reusableFillPath.reset()
                        var started = false
                        for (i in first..last) {
                            val rawIdx = if (sourceBarIndices != null) sourceBarIndices.getOrElse(i) { -1 } else i
                            val v = if (rawIdx in series.values.indices) series.values[rawIdx] else Double.NaN
                            val x = geo.barToX(i.toFloat())
                            if (!v.isNaN() && v < fill.upperThreshold) {
                                val y = slot.valueToY(v)
                                if (!started) {
                                    reusableFillPath.moveTo(x, yThresh)
                                    reusableFillPath.lineTo(x, y)
                                    started = true
                                } else {
                                    reusableFillPath.lineTo(x, y)
                                }
                            } else if (started) {
                                reusableFillPath.lineTo(x, yThresh)
                                reusableFillPath.close()
                                started = false
                            }
                        }
                        if (started) {
                            reusableFillPath.lineTo(geo.barToX(last.toFloat()), yThresh)
                            reusableFillPath.close()
                        }
                        drawPath(
                            path = reusableFillPath,
                            brush = renderCache.verticalGradient(
                                topColor = fill.topColor,
                                bottomColor = fill.bottomColor,
                                startY = yThresh,
                                endY = yBot
                            )
                        )
                    }
                }
            }

            model.subpanePlots.forEach { plot ->
                if (plot.visible) {
                    drawPlotSeries(
                        plot = plot,
                        geo = geo,
                        isSubpane = true,
                        reusablePath = reusablePlotPath,
                        subpaneSlot = slot,
                        sourceBarIndices = sourceBarIndices
                    )
                }
            }

            model.lines.forEach { line ->
                if (!line.forceOverlay) {
                    val x1 = geo.barToX(mapRawBarToDisplay(line.x1BarIndex, sourceBarIndices).toFloat())
                    val x2 = geo.barToX(mapRawBarToDisplay(line.x2BarIndex, sourceBarIndices).toFloat())
                    val y1 = slot.valueToY(line.y1)
                    val y2 = slot.valueToY(line.y2)
                    drawLine(
                        color = line.color,
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                        strokeWidth = line.width.toFloat(),
                        pathEffect = pathEffectFor(line.style)
                    )
                }
            }

            // Active subpane indicator alert horizontal levels (e.g. RSI 70 / RSI 30)
            if (indicatorAlerts.isNotEmpty()) {
                val plotNames = model.subpanePlots.flatMap { listOf(it.title.lowercase(), it.id.lowercase()) }.toSet()
                val slotIsRsi = slot.title.contains("RSI", ignoreCase = true) || plotNames.any { it.contains("rsi") }
                for (rule in indicatorAlerts) {
                    val thresh = rule.thresholdPrice ?: continue
                    val (sigScript, sigPlot) = AlertDispatcher.parseIndicatorSignal(rule.signalName)
                    val matchesSlot = (sigScript.isNotBlank() && sigScript == model.scriptId) ||
                        (sigPlot.isNotBlank() && sigPlot.lowercase() in plotNames) ||
                        (slotIsRsi && (sigScript == AlertDispatcher.BUILTIN_RSI_SCRIPT_ID || sigPlot.contains("rsi", ignoreCase = true)))
                    if (!matchesSlot) continue
                    if (thresh < slot.minVal || thresh > slot.maxVal) continue
                    val ay = slot.valueToY(thresh)
                    drawLine(
                        color = warningColor.copy(alpha = 0.88f),
                        start = Offset(geo.plotLeft, ay),
                        end = Offset(geo.plotRight, ay),
                        strokeWidth = 1.4f,
                        pathEffect = alertDashEffect
                    )
                    val pillText = "ALT ${formatSubAxisVal(thresh)}"
                    val pm = renderCache.measure(textMeasurer, pillText, alertPillStyle)
                    val padX = 5f
                    val padY = 2f
                    val pw = pm.size.width + padX * 2f
                    val ph = pm.size.height + padY * 2f
                    val pillLeft = (geo.plotRight - pw - 6f).coerceAtLeast(geo.plotLeft + 4f)
                    val pillTop = (ay - ph / 2f).coerceIn(slot.top + 1f, (slot.bottom - ph - 1f).coerceAtLeast(slot.top + 1f))
                    drawRoundRect(
                        color = warningColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawText(pm, topLeft = Offset(pillLeft + padX, pillTop + padY))
                }
            }

            // Subpane user drawings (filtered & mapped to slot Y-range)
            drawUserDrawings(
                drawings = if (hideAllDrawings) emptyList() else drawings,
                liveOverrideDrawing = if (hideAllDrawings) null else liveOverrideDrawing,
                draftDrawing = draftDrawing,
                draftColorHex = draftColorHex,
                draftStrokeWidth = draftStrokeWidth,
                draftLineStyle = draftLineStyle,
                selectedDrawingId = selectedDrawingId,
                candles = renderCandles,
                geo = geo,
                timeframeMs = timeframeMs,
                minTick = minTick,
                textMeasurer = textMeasurer,
                baseTextStyle = labelTextStyle,
                reusableChannelPath = reusableChannelPath,
                renderCache = renderCache,
                reusableBrushPath = reusableBrushPath,
                activeTimeframe = activeTimeframe,
                paneId = slot.scriptId,
                paneTop = slot.top,
                paneBottom = slot.bottom,
                priceToY = { p -> slot.valueToY(p) },
                activeDrawingAlertIds = activeDrawingAlertIds,
                bullColor = bullColor,
                bearColor = bearColor,
                accentColor = accentColor,
                surfaceColor = surfaceColor,
                infoColor = infoColor,
                warningColor = warningColor
            )

            // Compact Subpane Header Pill (Title · latest value)
            val firstPlot = model.subpanePlots.firstOrNull { it.visible }
            val latestPlotVal = firstPlot?.values?.lastOrNull { it.isFinite() }
            val headerTxt = if (latestPlotVal != null) {
                "${model.scriptTitle} · ${formatSubAxisVal(latestPlotVal)}"
            } else {
                model.scriptTitle
            }
            if (headerTxt.isNotBlank()) {
                val hm = renderCache.measure(
                    textMeasurer = textMeasurer,
                    text = headerTxt,
                    baseStyle = axisStyle,
                    colorOverride = firstPlot?.defaultColor ?: accentColor,
                    boldOverride = true
                )
                val hPadX = 6f
                val hPadY = 2f
                val hw = (hm.size.width + hPadX * 2f).coerceAtMost((geo.plotRight - geo.plotLeft - 12f).coerceAtLeast(24f))
                val hh = hm.size.height + hPadY * 2f
                val hx = geo.plotLeft + 6f
                val hy = slot.top + 4f
                if (slot.bottom - slot.top > hh + 8f) {
                    drawRoundRect(
                        color = surfaceColor.copy(alpha = 0.85f),
                        topLeft = Offset(hx, hy),
                        size = Size(hw, hh),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = borderColor.copy(alpha = 0.65f),
                        topLeft = Offset(hx, hy),
                        size = Size(hw, hh),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1f)
                    )
                    drawText(hm, topLeft = Offset(hx + hPadX, hy + hPadY))
                }
            }
        }
    }
}

private fun DrawScope.drawOverlayLabelsWithCollisionAvoidance(
    labels: List<PineLabel>,
    geo: ChartGeometry,
    textMeasurer: TextMeasurer,
    baseStyle: TextStyle,
    renderCache: ChartRenderCache,
    sourceBarIndices: IntArray? = null
) {
    if (labels.isEmpty()) return
    // Track placed rectangles in screen space for labels sharing an X zone so tight TP1/TP2/ENTRY/SL don't overlap
    val placedRects = mutableListOf<Triple<Float, Float, Float>>() // (leftX, topY, bottomY)

    // labels is already sorted descending by price outside the draw loop.
    // When !isInverted, priceToMainY is descending in price -> forward order is ascending Y.
    // When isInverted, priceToMainY is ascending in price -> reverse order is ascending Y.
    val borderTint = Color.White.copy(alpha = 0.22f)
    val startIdx = if (geo.isInverted) labels.lastIndex else 0
    val endIdx = if (geo.isInverted) 0 else labels.lastIndex
    val step = if (geo.isInverted) -1 else 1
    var li = startIdx
    while (if (step > 0) li <= endIdx else li >= endIdx) {
        val lbl = labels[li]
        li += step
        val x = geo.barToX(mapRawBarToDisplay(lbl.barIndex, sourceBarIndices).toFloat())
        if (x < geo.plotLeft - 140f || x > geo.plotRight + 140f) continue
        val y = geo.priceToMainY(lbl.price)
        if (y < geo.mainTop - 40f || y > geo.mainBottom + 40f) continue

        val fontSizeSp = when (lbl.size) {
            PineTextSize.TINY -> 8.5f
            PineTextSize.SMALL -> 9.5f
            PineTextSize.NORMAL -> 10.5f
            PineTextSize.LARGE -> 11.5f
        }
        val measured = renderCache.measure(
            textMeasurer = textMeasurer,
            text = lbl.text,
            baseStyle = baseStyle,
            colorOverride = lbl.textColor,
            fontSizeSpOverride = fontSizeSp
        )
        val padX = 6f
        val padY = 3f
        val bw = measured.size.width + padX * 2f
        val bh = measured.size.height + padY * 2f

        val leftX = when (lbl.style) {
            PineLabelStyle.LABEL_RIGHT -> x - bw - 4f
            PineLabelStyle.LABEL_LEFT -> x + 4f
            PineLabelStyle.LABEL_LOWER_LEFT -> x - bw / 2f
            PineLabelStyle.LABEL_UP, PineLabelStyle.LABEL_DOWN, PineLabelStyle.NONE -> x - bw / 2f
        }
        var topY = when (lbl.style) {
            PineLabelStyle.LABEL_DOWN -> y - bh - 4f
            PineLabelStyle.LABEL_UP -> y + 4f
            else -> y - bh / 2f
        }

        // Nudge downward slightly if colliding horizontally and vertically with an already-placed pill
        for (placed in placedRects) {
            val (pLeft, pTop, pBot) = placed
            if (abs(leftX - pLeft) < bw * 0.85f && topY < pBot + 2f && (topY + bh) > pTop - 2f) {
                topY = pBot + 2f
            }
        }
        placedRects.add(Triple(leftX, topY, topY + bh))

        drawRoundRect(
            color = lbl.bgColor,
            topLeft = Offset(leftX, topY),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = borderTint,
            topLeft = Offset(leftX, topY),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 1f)
        )
        drawText(measured, topLeft = Offset(leftX + padX, topY + padY))
    }
}

private fun DrawScope.drawTimeAxis(
    candles: List<Candle>,
    geo: ChartGeometry,
    timeframeMs: Long,
    mainBottom: Float,
    subBottom: Float,
    showSubpane: Boolean,
    minTickGapPx: Float,
    textMeasurer: TextMeasurer,
    axisStyle: TextStyle,
    renderCache: ChartRenderCache,
    totalW: Float,
    borderColor: Color,
    sdf1d: SimpleDateFormat,
    sdfHours: SimpleDateFormat,
    sdfIntraday: SimpleDateFormat,
    tzLabel: String = "UTC"
) {
    val yBase = if (showSubpane) subBottom else mainBottom
    drawLine(
        color = borderColor,
        start = Offset(0f, yBase),
        end = Offset(totalW, yBase),
        strokeWidth = 1f
    )
    // Draw automatic phone timezone label centered in bottom-right price-axis gutter
    val gutterWidth = (totalW - geo.plotRight).coerceAtLeast(24f)
    var tzMeasured = renderCache.measure(textMeasurer, tzLabel, axisStyle)
    if (tzMeasured.size.width > gutterWidth - 4f) {
        val shrinkFactor = ((gutterWidth - 4f) / tzMeasured.size.width.coerceAtLeast(1)).coerceIn(0.68f, 1f)
        tzMeasured = renderCache.measure(
            textMeasurer = textMeasurer,
            text = tzLabel,
            baseStyle = axisStyle,
            fontSizeSpOverride = axisStyle.fontSize.value * shrinkFactor
        )
    }
    val gutterCenterX = (geo.plotRight + totalW) * 0.5f
    clipRect(geo.plotRight + 1f, yBase, totalW, yBase + tzMeasured.size.height + 10f) {
        drawText(
            tzMeasured,
            topLeft = Offset(
                (gutterCenterX - tzMeasured.size.width * 0.5f).coerceIn(
                    geo.plotRight + 2f,
                    (totalW - tzMeasured.size.width - 2f).coerceAtLeast(geo.plotRight + 2f)
                ),
                yBase + 4f
            )
        )
    }
    if (candles.isEmpty()) return
    val range = geo.visibleRange()
    val maxTicks = max(2, (geo.plotWidth / minTickGapPx).toInt())
    val count = (range.last - range.first + 1).coerceAtLeast(1)
    val step = max(1, count / maxTicks)
    var lastDrawnX = -Float.MAX_VALUE
    for (i in range.first..range.last step step) {
        val x = geo.barToX(i.toFloat())
        if (x < 30f || x > geo.plotRight - 30f) continue
        if (x - lastDrawnX < minTickGapPx) continue
        val label = renderCache.formatTimestamp(
            openTimeMs = candles[i].openTimeMs,
            timeframeMs = timeframeMs,
            sdf1d = sdf1d,
            sdfHours = sdfHours,
            sdfIntraday = sdfIntraday
        )
        val m = renderCache.measure(textMeasurer, label, axisStyle)
        drawText(m, topLeft = Offset(x - m.size.width / 2f, yBase + 4f))
        lastDrawnX = x
    }
}

private fun DrawScope.drawPrecisionLoupe(
    candles: List<Candle>,
    geo: ChartGeometry,
    focusScreenPos: Offset,
    focusBarFloat: Float,
    focusPrice: Double,
    magnetSnapped: Boolean,
    minTick: Double,
    radiusPx: Float,
    bullColor: Color,
    bearColor: Color,
    surfaceColor: Color,
    borderColor: Color,
    accentColor: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
    renderCache: ChartRenderCache,
    reusableLoupePath: Path
) {
    val margin = 18f
    val placeOnRight = focusScreenPos.x < geo.plotLeft + geo.plotWidth * 0.5f
    val cx = if (placeOnRight) {
        (geo.plotRight - radiusPx - margin).coerceAtLeast(geo.plotLeft + radiusPx + margin)
    } else {
        (geo.plotLeft + radiusPx + margin).coerceAtMost(geo.plotRight - radiusPx - margin)
    }
    val cy = (geo.mainTop + radiusPx + margin + 28f).coerceAtMost(geo.mainBottom - radiusPx - margin)
    val zoomFactor = 2.25f
    val pxPerBar = (geo.barSpacingPx * zoomFactor).coerceIn(6f, 84f)
    val pxPerPrice = (1.0 / max(1e-12, geo.pricePerPx())) * zoomFactor.toDouble()

    reusableLoupePath.reset()
    reusableLoupePath.addOvalFast(cx - radiusPx, cy - radiusPx, cx + radiusPx, cy + radiusPx)

    drawCircle(color = surfaceColor.copy(alpha = 0.96f), radius = radiusPx, center = Offset(cx, cy))

    clipPath(reusableLoupePath) {
        // Subtle crosshair inside lens
        drawLine(
            color = borderColor.copy(alpha = 0.65f),
            start = Offset(cx - radiusPx, cy),
            end = Offset(cx + radiusPx, cy),
            strokeWidth = 1f
        )
        drawLine(
            color = borderColor.copy(alpha = 0.65f),
            start = Offset(cx, cy - radiusPx),
            end = Offset(cx, cy + radiusPx),
            strokeWidth = 1f
        )

        val barsHalfWindow = ((radiusPx / pxPerBar).toInt() + 2).coerceAtLeast(3)
        val centerIdx = focusBarFloat.toInt()
        val startIdx = (centerIdx - barsHalfWindow).coerceAtLeast(0)
        val endIdx = (centerIdx + barsHalfWindow).coerceAtMost(candles.lastIndex)
        val bodyW = max(2f, pxPerBar * 0.68f)
        val wickW = max(1.2f, min(3f, pxPerBar * 0.16f))

        val invSign = if (geo.isInverted) -1f else 1f
        for (i in startIdx..endIdx) {
            val c = candles[i]
            val bx = cx + (i.toFloat() - focusBarFloat) * pxPerBar
            val yHigh = cy - invSign * ((c.high - focusPrice) * pxPerPrice).toFloat()
            val yLow = cy - invSign * ((c.low - focusPrice) * pxPerPrice).toFloat()
            val yOpen = cy - invSign * ((c.open - focusPrice) * pxPerPrice).toFloat()
            val yClose = cy - invSign * ((c.close - focusPrice) * pxPerPrice).toFloat()
            val col = if (c.close >= c.open) bullColor else bearColor
            drawLine(color = col, start = Offset(bx, yHigh), end = Offset(bx, yLow), strokeWidth = wickW)
            val top = min(yOpen, yClose)
            val h = max(1.5f, abs(yClose - yOpen))
            drawRect(color = col, topLeft = Offset(bx - bodyW / 2f, top), size = Size(bodyW, h))
        }

        // Precision center reticle
        val reticleCol = if (magnetSnapped) accentColor else Color.White
        drawCircle(color = reticleCol, radius = if (magnetSnapped) 6f else 4f, center = Offset(cx, cy), style = Stroke(width = 2f))
        drawCircle(color = reticleCol, radius = 2f, center = Offset(cx, cy))
    }

    drawCircle(
        color = if (magnetSnapped) accentColor else borderColor,
        radius = radiusPx,
        center = Offset(cx, cy),
        style = Stroke(width = if (magnetSnapped) 2.6f else 1.8f)
    )

    // Compact price pill directly beneath lens
    val priceStr = PineTechnicalLib.formatPrice(focusPrice, minTick)
    val badgeTxt = if (magnetSnapped) "MAG • $priceStr" else priceStr
    val onBadge = if (accentColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    val measured = renderCache.measure(
        textMeasurer = textMeasurer,
        text = badgeTxt,
        baseStyle = labelStyle,
        colorOverride = if (magnetSnapped) onBadge else labelStyle.color,
        fontSizeSpOverride = 9f,
        boldOverride = true
    )
    val pillW = measured.size.width + 12f
    val pillH = measured.size.height + 4f
    val pillTop = cy + radiusPx + 4f
    drawRoundRect(
        color = if (magnetSnapped) accentColor else surfaceColor.copy(alpha = 0.94f),
        topLeft = Offset(cx - pillW / 2f, pillTop),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    if (!magnetSnapped) {
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(cx - pillW / 2f, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1f)
        )
    }
    drawText(measured, topLeft = Offset(cx - measured.size.width / 2f, pillTop + 2f))
}

private val PINE_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
private val PINE_DOT_EFFECT = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))

private fun pathEffectFor(style: PineLineStyle): PathEffect? = when (style) {
    PineLineStyle.SOLID -> null
    PineLineStyle.DASHED -> PINE_DASH_EFFECT
    PineLineStyle.DOTTED -> PINE_DOT_EFFECT
}

private data class QuickAlertDraft(
    val isIndicator: Boolean,
    val targetPrice: Double?,
    val priceCondition: String,
    val scriptId: String,
    val plotTitle: String,
    val isOverlayIndicator: Boolean,
    val indCondition: String,
    val indThreshold: Double?,
    val isRsiLike: Boolean
)

private data class QuickIndChoice(
    val scriptId: String,
    val plotTitle: String,
    val isOverlay: Boolean,
    val latestValue: Double?,
    val isRsiLike: Boolean
)

@Composable
private fun OnChartQuickAlertPopover(
    draft: QuickAlertDraft,
    minTick: Double,
    indicators: List<IndicatorRenderModel>,
    onDismiss: () -> Unit,
    onConfirmPrice: (conditionType: String, price: Double, customMessage: String?) -> Unit,
    onConfirmIndicator: (scriptId: String, plotTitle: String, conditionType: String, thresholdValue: Double?, customMessage: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    val indChoices = remember(indicators) {
        val list = mutableListOf<QuickIndChoice>()
        val seen = mutableSetOf<String>()
        for (m in indicators) {
            for (p in m.overlayPlots) {
                if (!p.visible) continue
                val key = AlertDispatcher.encodeIndicatorSignal(m.scriptId, p.title)
                if (seen.add(key)) {
                    list.add(
                        QuickIndChoice(
                            scriptId = m.scriptId,
                            plotTitle = p.title,
                            isOverlay = true,
                            latestValue = p.values.lastOrNull { !it.isNaN() },
                            isRsiLike = false
                        )
                    )
                }
            }
            for (p in m.subpanePlots) {
                if (!p.visible) continue
                val key = AlertDispatcher.encodeIndicatorSignal(m.scriptId, p.title)
                if (seen.add(key)) {
                    list.add(
                        QuickIndChoice(
                            scriptId = m.scriptId,
                            plotTitle = p.title,
                            isOverlay = false,
                            latestValue = p.values.lastOrNull { !it.isNaN() },
                            isRsiLike = p.title.contains("RSI", true) || p.title.contains("STOCH", true)
                        )
                    )
                }
            }
        }
        val hasAnyRsi = list.any { it.plotTitle.contains("RSI", true) }
        if (!hasAnyRsi) {
            list.add(
                QuickIndChoice(
                    scriptId = AlertDispatcher.BUILTIN_RSI_SCRIPT_ID,
                    plotTitle = AlertDispatcher.BUILTIN_RSI_PLOT_TITLE,
                    isOverlay = false,
                    latestValue = null,
                    isRsiLike = true
                )
            )
        }
        list
    }

    var isIndicatorMode by remember(draft) { mutableStateOf(draft.isIndicator) }
    var priceText by remember(draft) {
        mutableStateOf(
            draft.targetPrice?.let { PineTechnicalLib.formatPrice(it, minTick) } ?: ""
        )
    }
    var priceCond by remember(draft) { mutableStateOf(draft.priceCondition) }
    var selectedIndKey by remember(draft) {
        mutableStateOf(AlertDispatcher.encodeIndicatorSignal(draft.scriptId, draft.plotTitle))
    }
    var indCond by remember(draft) { mutableStateOf(draft.indCondition) }
    var indValText by remember(draft) {
        mutableStateOf(
            draft.indThreshold?.let { String.format(Locale.US, "%.2f", it) } ?: ""
        )
    }
    var messageText by remember(draft) { mutableStateOf("") }

    val activeIndChoice = indChoices.firstOrNull {
        AlertDispatcher.encodeIndicatorSignal(it.scriptId, it.plotTitle) == selectedIndKey
    } ?: indChoices.first()

    val onWarnTextColor = palette.onWarning

    Surface(
        color = palette.card.copy(alpha = 0.98f),
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(min = 260.dp, max = 330.dp)
            .testTag("on_chart_alert_config_card")
            .border(1.dp, palette.warning.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Final)
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlert,
                        contentDescription = strings.alertQuickTitle,
                        tint = palette.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isIndicatorMode) strings.alertQuickIndTitle else strings.alertQuickTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("on_chart_alert_close")
                        .clickable { onDismiss() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Mode switcher: Price vs Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = !isIndicatorMode,
                    onClick = { isIndicatorMode = false },
                    label = { Text(strings.alertModePrice, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.warning.copy(alpha = 0.2f),
                        selectedLabelColor = palette.warning
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isIndicatorMode,
                    onClick = { isIndicatorMode = true },
                    label = { Text(strings.alertModeIndicator, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.warning.copy(alpha = 0.2f),
                        selectedLabelColor = palette.warning
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!isIndicatorMode) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(strings.targetPrice) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.warning,
                        unfocusedBorderColor = palette.border,
                        focusedLabelColor = palette.warning
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("on_chart_alert_price_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "PRICE_ABOVE" to strings.conditionAbove,
                        "PRICE_BELOW" to strings.conditionBelow,
                        "PRICE_CROSS" to strings.alertConditionCross
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = priceCond == code,
                            onClick = { priceCond = code },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent.copy(alpha = 0.18f),
                                selectedLabelColor = palette.accent
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { if (it.length <= 240) messageText = it },
                    label = { Text(strings.alertMessageLabel) },
                    placeholder = { Text(strings.alertMessagePlaceholder, style = MaterialTheme.typography.bodySmall) },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.warning,
                        unfocusedBorderColor = palette.border,
                        focusedLabelColor = palette.warning
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("on_chart_alert_message_input")
                )
                val parsedPrice = priceText.trim().replace(",", ".").toDoubleOrNull()
                Button(
                    onClick = {
                        if (parsedPrice != null && parsedPrice > 0.0) {
                            onConfirmPrice(priceCond, parsedPrice, messageText.trim().takeIf { it.isNotEmpty() })
                        }
                    },
                    enabled = parsedPrice != null && parsedPrice > 0.0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.warning,
                        contentColor = onWarnTextColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("on_chart_alert_submit")
                ) {
                    Text(strings.alertCreateBtn, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = strings.alertSelectIndicator,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    indChoices.forEach { choice ->
                        val key = AlertDispatcher.encodeIndicatorSignal(choice.scriptId, choice.plotTitle)
                        val selected = key == selectedIndKey
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedIndKey = key
                                if (!choice.isOverlay && AlertDispatcher.isPriceCrossIndicatorCondition(indCond)) {
                                    indCond = "INDICATOR_ABOVE"
                                }
                                if (choice.isRsiLike && indValText.isBlank()) {
                                    indValText = "70.00"
                                } else if (!choice.isRsiLike && choice.latestValue != null && indValText.isBlank()) {
                                    indValText = String.format(Locale.US, "%.2f", choice.latestValue)
                                }
                            },
                            label = { Text(choice.plotTitle, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent.copy(alpha = 0.18f),
                                selectedLabelColor = palette.accent
                            )
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val condOptions = buildList {
                        add("INDICATOR_ABOVE" to strings.conditionAbove)
                        add("INDICATOR_BELOW" to strings.conditionBelow)
                        add("INDICATOR_CROSS" to strings.alertConditionCross)
                        if (activeIndChoice.isOverlay) {
                            add("PRICE_CROSS_IND_ABOVE" to strings.alertPriceCrossIndAbove)
                            add("PRICE_CROSS_IND_BELOW" to strings.alertPriceCrossIndBelow)
                        }
                    }
                    condOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = indCond == code,
                            onClick = { indCond = code },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent.copy(alpha = 0.18f),
                                selectedLabelColor = palette.accent
                            )
                        )
                    }
                }

                val needsThreshold = !AlertDispatcher.isPriceCrossIndicatorCondition(indCond)
                if (needsThreshold) {
                    OutlinedTextField(
                        value = indValText,
                        onValueChange = { indValText = it },
                        label = { Text(strings.alertTargetValue) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.warning,
                            unfocusedBorderColor = palette.border,
                            focusedLabelColor = palette.warning
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("on_chart_alert_ind_input")
                    )
                    if (activeIndChoice.isRsiLike) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "70" to "RSI 70",
                                "50" to "RSI 50",
                                "30" to "RSI 30"
                            ).forEach { (vStr, lbl) ->
                                FilterChip(
                                    selected = indValText.trim().startsWith(vStr),
                                    onClick = { indValText = vStr },
                                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = strings.alertNoOverlayPriceCrossHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { if (it.length <= 240) messageText = it },
                    label = { Text(strings.alertMessageLabel) },
                    placeholder = { Text(strings.alertMessagePlaceholder, style = MaterialTheme.typography.bodySmall) },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.warning,
                        unfocusedBorderColor = palette.border,
                        focusedLabelColor = palette.warning
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("on_chart_alert_message_input")
                )
                val parsedInd = if (needsThreshold) indValText.trim().replace(",", ".").toDoubleOrNull() else null
                Button(
                    onClick = {
                        if (!needsThreshold || parsedInd != null) {
                            onConfirmIndicator(
                                activeIndChoice.scriptId,
                                activeIndChoice.plotTitle,
                                indCond,
                                parsedInd,
                                messageText.trim().takeIf { it.isNotEmpty() }
                            )
                        }
                    },
                    enabled = !needsThreshold || parsedInd != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.warning,
                        contentColor = onWarnTextColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("on_chart_alert_submit")
                ) {
                    Text(strings.alertCreateBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GoToDateDialog(
    candles: List<Candle>,
    onJumpToTimestamp: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val tz = remember { TimeZone.getDefault() }
    val fmtFull = remember(tz.id) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = tz }
    }
    val fmtDay = remember(tz.id) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    }

    val startMs = candles.firstOrNull()?.openTimeMs
    val midMs = candles.getOrNull(candles.size / 2)?.openTimeMs
    val endMs = candles.lastOrNull()?.openTimeMs

    var dateInput by remember(candles.firstOrNull()?.openTimeMs, candles.lastOrNull()?.openTimeMs) {
        mutableStateOf((midMs ?: endMs)?.let { fmtFull.format(Date(it)) } ?: "")
    }
    var showInvalid by remember { mutableStateOf(false) }

    fun parseInput(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        runCatching { fmtFull.parse(trimmed)?.time }.getOrNull()?.let { return it }
        runCatching { fmtDay.parse(trimmed)?.time }.getOrNull()?.let { return it }
        return CompatTime.parseIsoToEpochMs(trimmed)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            color = palette.card.copy(alpha = 0.98f),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(min = 260.dp, max = 360.dp)
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("go_to_date_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = strings.goToDateTitle,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.goToDateTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (startMs != null && endMs != null) {
                    Text(
                        text = "${strings.goToDateRangeHint}: ${fmtFull.format(Date(startMs))} — ${fmtFull.format(Date(endMs))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {
                        dateInput = it
                        showInvalid = false
                    },
                    label = { Text(strings.goToDateInputLabel) },
                    singleLine = true,
                    isError = showInvalid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedLabelColor = palette.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("go_to_date_input")
                )

                if (showInvalid) {
                    Text(
                        text = strings.goToDateInvalidMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.bear
                    )
                }

                if (startMs != null && midMs != null && endMs != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                dateInput = fmtFull.format(Date(startMs))
                                showInvalid = false
                            },
                            label = { Text(strings.goToDateStartBtn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).testTag("go_to_date_preset_start")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                dateInput = fmtFull.format(Date(midMs))
                                showInvalid = false
                            },
                            label = { Text(strings.goToDateMidBtn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).testTag("go_to_date_preset_mid")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                dateInput = fmtFull.format(Date(endMs))
                                showInvalid = false
                            },
                            label = { Text(strings.goToDateEndBtn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).testTag("go_to_date_preset_end")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val parsed = parseInput(dateInput)
                            if (parsed == null) {
                                showInvalid = true
                            } else {
                                onJumpToTimestamp(parsed)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("go_to_date_confirm_button")
                    ) {
                        Text(strings.goToDateApplyBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatRulerDuration(ms: Long): String {
    val mins = (ms / 60_000L).coerceAtLeast(0L)
    return when {
        mins < 60 -> "${mins}m"
        mins < 1440 -> "${mins / 60}h ${mins % 60}m"
        else -> "${mins / 1440}d ${(mins % 1440) / 60}h"
    }
}

