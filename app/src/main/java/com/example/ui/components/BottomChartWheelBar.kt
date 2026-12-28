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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.model.ChartType
import com.example.model.Timeframe
import com.example.model.allKnownTimeframeSpecs
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Returns ONLY the pairs belonging to the user's active Markets watchlist group,
 * grouped strictly by category (`sectionName`) in appearance order and sorted by
 * `sortOrder` within each category — matching `WatchlistSheet` 1:1.
 */
internal fun buildWatchlistCarouselItems(
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity>,
    watchlistGroupItems: List<WatchlistGroupItemEntity>,
    activeWatchlistGroupId: String
): List<WatchlistEntity> {
    val resolvedGroupId = if (watchlistGroups.any { it.id == activeWatchlistGroupId }) {
        activeWatchlistGroupId
    } else {
        watchlistGroups.firstOrNull()?.id.orEmpty()
    }
    if (resolvedGroupId.isEmpty()) return emptyList()

    val metaByKey = watchlist.associateBy { "${it.exchange}_${it.symbol.uppercase(Locale.US)}" }
    val bySection = LinkedHashMap<String, MutableList<WatchlistGroupItemEntity>>()
    watchlistGroupItems
        .filter { it.groupId == resolvedGroupId }
        .sortedBy { it.sortOrder }
        .forEach { gi ->
            bySection.getOrPut(gi.sectionName.trim()) { mutableListOf() }.add(gi)
        }

    val seen = HashSet<String>()
    val ordered = ArrayList<WatchlistEntity>()
    bySection.values.forEach { sectionItems ->
        sectionItems.forEach { gi ->
            val key = "${gi.exchange}_${gi.symbol.uppercase(Locale.US)}"
            if (!seen.add(key)) return@forEach
            val meta = metaByKey[key] ?: WatchlistEntity(
                exchange = gi.exchange,
                symbol = gi.symbol,
                displayName = if (gi.symbol.endsWith("USDT", ignoreCase = true)) {
                    "${gi.symbol.dropLast(4)}/USDT"
                } else {
                    gi.symbol
                },
                description = gi.exchange,
                assetClass = AssetClass.CRYPTO.name,
                timezone = "UTC",
                minTick = 0.01,
                isFavorite = false,
                sortOrder = gi.sortOrder
            )
            ordered.add(meta)
        }
    }
    return ordered
}

internal data class WatchlistCarouselGroupPreview(
    val group: WatchlistGroupEntity,
    val itemCount: Int,
    val previewSymbols: String
)

internal fun buildWatchlistCarouselGroups(
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity>,
    watchlistGroupItems: List<WatchlistGroupItemEntity>
): List<WatchlistCarouselGroupPreview> {
    if (watchlistGroups.isEmpty()) return emptyList()
    return watchlistGroups
        .sortedBy { it.sortOrder }
        .map { group ->
            val orderedItems = buildWatchlistCarouselItems(
                watchlist = watchlist,
                watchlistGroups = watchlistGroups,
                watchlistGroupItems = watchlistGroupItems,
                activeWatchlistGroupId = group.id
            )
            val preview = orderedItems
                .take(4)
                .joinToString(" · ") { item ->
                    item.displayName.ifBlank { item.symbol }
                        .removeSuffix("PERP")
                        .removeSuffix("/USDT")
                        .take(8)
                }
            WatchlistCarouselGroupPreview(
                group = group,
                itemCount = orderedItems.size,
                previewSymbols = preview
            )
        }
}

private enum class PairPillDragAxis { NONE, HORIZONTAL, VERTICAL }

/**
 * Maps drag distance to a target carousel index with gentle half-step rounding
 * and a small hysteresis band so switching requires a short, comfortable nudge
 * without flickering at boundaries.
 */
internal fun computeCarouselStepIndex(
    startIdx: Int,
    currentIdx: Int,
    deltaPx: Float,
    stepPx: Float,
    lastIndex: Int,
    hysteresis: Float = 0.12f
): Int {
    if (lastIndex <= 0 || stepPx <= 0f) return 0
    val raw = deltaPx / stepPx
    val currentOffset = currentIdx - startIdx
    val targetOffset = when {
        raw > currentOffset + 0.5f + hysteresis -> (raw - hysteresis).roundToInt()
        raw < currentOffset - 0.5f - hysteresis -> (raw + hysteresis).roundToInt()
        else -> currentOffset
    }
    return (startIdx + targetOffset).coerceIn(0, lastIndex)
}

/**
 * Compresses the horizontal drag step size when the user starts scrubbing close to a
 * screen edge so every remaining item in that direction (including index 0 on the left)
 * stays reachable before the thumb hits the physical bezel.
 */
internal fun computeEdgeAwareStepPx(
    baseStepPx: Float,
    availablePx: Float,
    stepsRemaining: Int,
    minStepPx: Float
): Float {
    if (stepsRemaining <= 0 || baseStepPx <= 0f) return baseStepPx
    val naturalSpan = baseStepPx * stepsRemaining
    if (availablePx <= 0f || naturalSpan <= availablePx) return baseStepPx
    val compressed = availablePx / stepsRemaining.toFloat()
    return compressed.coerceIn(minStepPx.coerceAtMost(baseStepPx), baseStepPx)
}

internal fun computeCenteredCarouselStepIndex(
    startIdx: Int,
    currentIdx: Int,
    deltaPx: Float,
    baseStepPx: Float,
    lastIndex: Int,
    availableLeftPx: Float,
    availableRightPx: Float,
    minStepPx: Float,
    hysteresis: Float = 0.12f
): Int {
    if (lastIndex <= 0 || baseStepPx <= 0f) return 0
    val safeStart = startIdx.coerceIn(0, lastIndex)
    val effectiveStepPx = if (deltaPx < 0f) {
        computeEdgeAwareStepPx(
            baseStepPx = baseStepPx,
            availablePx = availableLeftPx,
            stepsRemaining = safeStart,
            minStepPx = minStepPx
        )
    } else {
        computeEdgeAwareStepPx(
            baseStepPx = baseStepPx,
            availablePx = availableRightPx,
            stepsRemaining = lastIndex - safeStart,
            minStepPx = minStepPx
        )
    }
    return computeCarouselStepIndex(
        startIdx = safeStart,
        currentIdx = currentIdx,
        deltaPx = deltaPx,
        stepPx = effectiveStepPx,
        lastIndex = lastIndex,
        hysteresis = hysteresis
    )
}

private suspend fun LazyListState.centerItem(
    index: Int,
    estimatedItemWidthPx: Int,
    animate: Boolean
) {
    val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible != null) {
        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
        val itemCenter = visible.offset + visible.size / 2f
        val delta = itemCenter - viewportCenter
        if (abs(delta) > 1f) {
            if (animate) animateScrollBy(delta) else scrollBy(delta)
        }
    } else {
        val halfEstimate = (estimatedItemWidthPx / 2).coerceAtLeast(0)
        if (animate) {
            animateScrollToItem(index, halfEstimate)
        } else {
            scrollToItem(index, halfEstimate)
        }
        val laidOut = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        if (laidOut != null) {
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
            val itemCenter = laidOut.offset + laidOut.size / 2f
            val delta = itemCenter - viewportCenter
            if (abs(delta) > 1f) scrollBy(delta)
        }
    }
}

private fun aboveAnchorPositionProvider(
    marginStartPx: Int,
    gapAbovePx: Int
): PopupPositionProvider = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - marginStartPx).coerceAtLeast(marginStartPx)
        val x = (anchorBounds.left + marginStartPx).coerceIn(marginStartPx, maxX)
        val y = (anchorBounds.top - popupContentSize.height - gapAbovePx).coerceAtLeast(marginStartPx)
        return IntOffset(x, y)
    }
}

private fun centeredAboveAnchorPositionProvider(
    marginPx: Int,
    gapAbovePx: Int
): PopupPositionProvider = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = ((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(marginPx)
        val y = (anchorBounds.top - popupContentSize.height - gapAbovePx).coerceAtLeast(marginPx)
        return IntOffset(x, y)
    }
}

/**
 * Clean TradingView-inspired bottom chart action toolbar:
 *  - Left cluster: unified [Icon + Pair | TF] pill (pair tap -> Explorer, pair slide horizontally ->
 *    floating carousel of the active Markets list in category order, pair slide vertically ->
 *    floating switcher of watchlist groups; TF tap -> all built-in + custom TFs, TF slide horizontally ->
 *    floating carousel of favorite TFs), Chart Type icon, simple `fx`.
 *  - Right cluster: Draw toggle, Undo only, Fullscreen toggle, and `•••`
 *    secondary tools menu (including Chart AI Analyst when Gemini API key is active).
 */
@Composable
fun BottomChartWheelBar(
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity> = emptyList(),
    watchlistGroupItems: List<WatchlistGroupItemEntity> = emptyList(),
    activeWatchlistGroupId: String = "",
    onSelectWatchlistGroup: (groupId: String) -> Unit = {},
    favoriteCarouselItems: List<WatchlistEntity> = watchlist.filter { it.isFavorite },
    activeProviderId: String,
    activeSymbol: String,
    activeDisplayName: String,
    activeAssetClass: AssetClass = AssetClass.CRYPTO,
    activeTimeframe: Timeframe,
    favoriteTimeframes: Set<String>,
    onSelectMarket: (providerId: String, symbol: String) -> Unit,
    onOpenWatchlist: () -> Unit,
    onOpenSymbolExplorer: () -> Unit = onOpenWatchlist,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleFavoriteTimeframe: (Timeframe) -> Unit,
    isDrawingModeActive: Boolean,
    onToggleDrawings: () -> Unit,
    activeIndicatorCount: Int,
    isIndicatorsDrawerOpen: Boolean,
    onToggleIndicators: () -> Unit,
    canUndoDrawing: Boolean,
    canRedoDrawing: Boolean = false,
    onUndoDrawing: () -> Unit,
    onRedoDrawing: () -> Unit = {},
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
    hasActiveGeminiKey: Boolean = false,
    isAiAnalystOpen: Boolean = false,
    onOpenAiAnalyst: () -> Unit = {},
    activeTimeframeCode: String = activeTimeframe.code,
    activeTimeframeLabel: String = activeTimeframe.label,
    customTimeframes: List<String> = emptyList(),
    onSelectTimeframeCode: (String) -> Unit = { Timeframe.findByCodeOrNull(it)?.let(onSelectTimeframe) },
    onToggleFavoriteTimeframeCode: (String) -> Unit = { Timeframe.findByCodeOrNull(it)?.let(onToggleFavoriteTimeframe) },
    onAddCustomTimeframe: (String) -> Boolean = { false },
    onRemoveCustomTimeframe: (String) -> Unit = {},
    openTradeCount: Int = 0,
    showOpenTradesOnChart: Boolean = true,
    onToggleOpenTrades: () -> Unit = {},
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

    // Timeframes: menu shows all (built-in + custom); horizontal carousel shows ONLY favorites.
    val allTimeframeSpecs = remember(customTimeframes) {
        allKnownTimeframeSpecs(customTimeframes)
    }
    val favoriteTfSpecs = remember(allTimeframeSpecs, favoriteTimeframes, activeTimeframeCode) {
        val favs = allTimeframeSpecs.filter { spec ->
            favoriteTimeframes.any { it.equals(spec.code, ignoreCase = true) }
        }
        if (favs.isNotEmpty()) {
            favs
        } else {
            allTimeframeSpecs.filter { it.code.equals(activeTimeframeCode, ignoreCase = true) }
                .ifEmpty { allTimeframeSpecs.take(1) }
        }
    }
    val activeFavTfIdx = remember(favoriteTfSpecs, activeTimeframeCode) {
        favoriteTfSpecs.indexOfFirst { it.code.equals(activeTimeframeCode, ignoreCase = true) }
            .coerceAtLeast(0)
    }
    val latestFavTfIdx by rememberUpdatedState(activeFavTfIdx)
    val latestFavTfSpecs by rememberUpdatedState(favoriteTfSpecs)
    val latestOnSelectTfCode by rememberUpdatedState(onSelectTimeframeCode)

    var isScrubbingTf by remember { mutableStateOf(false) }
    var scrubTfPreviewIdx by remember { mutableIntStateOf(activeFavTfIdx) }

    // Pair carousel: ONLY pairs in the active Markets list, ordered by category.
    val carouselPairs = remember(favoriteCarouselItems, activeProviderId, activeSymbol, activeDisplayName, activeAssetClass) {
        if (favoriteCarouselItems.isNotEmpty()) {
            favoriteCarouselItems
        } else {
            listOf(
                WatchlistEntity(
                    exchange = activeProviderId,
                    symbol = activeSymbol,
                    displayName = activeDisplayName,
                    description = activeDisplayName,
                    assetClass = activeAssetClass.name,
                    timezone = "UTC",
                    minTick = 0.01,
                    isFavorite = false,
                    sortOrder = 0
                )
            )
        }
    }
    val activePairIdx = remember(carouselPairs, activeProviderId, activeSymbol) {
        carouselPairs.indexOfFirst {
            it.exchange == activeProviderId && it.symbol.equals(activeSymbol, ignoreCase = true)
        }.coerceAtLeast(0)
    }
    val latestPairIdx by rememberUpdatedState(activePairIdx)
    val latestPairs by rememberUpdatedState(carouselPairs)
    val latestOnSelectMarket by rememberUpdatedState(onSelectMarket)

    var isScrubbingPair by remember { mutableStateOf(false) }
    var scrubPairPreviewIdx by remember { mutableIntStateOf(activePairIdx) }

    // Watchlist groups switcher (vertical slide on the pair pill).
    val carouselGroups = remember(watchlist, watchlistGroups, watchlistGroupItems) {
        buildWatchlistCarouselGroups(watchlist, watchlistGroups, watchlistGroupItems)
    }
    val activeGroupIdx = remember(carouselGroups, activeWatchlistGroupId) {
        carouselGroups.indexOfFirst { it.group.id == activeWatchlistGroupId }
            .coerceAtLeast(0)
    }
    val activeGroupPreview = carouselGroups.getOrNull(activeGroupIdx)
    val latestGroupIdx by rememberUpdatedState(activeGroupIdx)
    val latestGroups by rememberUpdatedState(carouselGroups)
    val latestActiveGroupId by rememberUpdatedState(activeWatchlistGroupId)
    val latestOnSelectWatchlistGroup by rememberUpdatedState(onSelectWatchlistGroup)

    var isScrubbingGroup by remember { mutableStateOf(false) }
    var scrubGroupPreviewIdx by remember { mutableIntStateOf(activeGroupIdx) }

    val pairStepPx = with(density) { 28.dp.toPx() }.coerceAtLeast(18f)
    val minPairStepPx = with(density) { 8.dp.toPx() }.coerceAtLeast(8f)
    val groupStepPx = with(density) { 24.dp.toPx() }.coerceAtLeast(16f)
    val tfStepPx = with(density) { 22.dp.toPx() }.coerceAtLeast(16f)
    val minTfStepPx = with(density) { 8.dp.toPx() }.coerceAtLeast(8f)
    val edgeSafeMarginLeftPx = with(density) { 10.dp.toPx() }
    val edgeSafeMarginRightPx = with(density) { 12.dp.toPx() }
    val estimatedPairItemWidthPx = with(density) { 88.dp.roundToPx() }
    val estimatedTfItemWidthPx = with(density) { 48.dp.roundToPx() }
    val popupMarginPx = with(density) { 8.dp.roundToPx() }
    val popupGapPx = with(density) { 8.dp.roundToPx() }
    val popupPositionProvider = remember(popupMarginPx, popupGapPx) {
        aboveAnchorPositionProvider(marginStartPx = popupMarginPx, gapAbovePx = popupGapPx)
    }
    val centeredPopupPositionProvider = remember(popupMarginPx, popupGapPx) {
        centeredAboveAnchorPositionProvider(marginPx = popupMarginPx, gapAbovePx = popupGapPx)
    }
    var barWindowLeftPx by remember { mutableFloatStateOf(0f) }
    var barWindowWidthPx by remember { mutableFloatStateOf(0f) }
    var pairPillWindowLeftPx by remember { mutableFloatStateOf(0f) }
    var tfPillWindowLeftPx by remember { mutableFloatStateOf(0f) }
    val iconCorner = iconPack.style.cornerRadius
    val activeChipBg = iconPack.style.softTint?.copy(alpha = 0.22f) ?: palette.accentDim

    val isLineFamily = chartType == ChartType.LINE ||
        chartType == ChartType.LINE_MARKERS ||
        chartType == ChartType.STEP_LINE ||
        chartType == ChartType.AREA ||
        chartType == ChartType.HLC_AREA ||
        chartType == ChartType.BASELINE ||
        chartType == ChartType.KAGI

    val compactPairLabel = remember(activeDisplayName, activeSymbol) {
        val raw = activeDisplayName.ifBlank { activeSymbol }.trim()
        raw.removeSuffix("PERP").take(11)
    }

    val closeAnyMenu: () -> Unit = {
        tfMenuOpen = false
        chartTypeMenuOpen = false
        moreToolsMenuOpen = false
    }

    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        barWindowLeftPx = coords.positionInWindow().x
                        barWindowWidthPx = coords.size.width.toFloat()
                    }
            ) {
                val maxPairTextWidth = when {
                    maxWidth < 360.dp -> 50.dp
                    maxWidth < 430.dp -> 60.dp
                    else -> 98.dp
                }
                val pairPopupMaxWidth = (maxWidth - 16.dp).coerceAtLeast(220.dp)
                val pairHalfCenterPad = ((pairPopupMaxWidth - 16.dp) / 2f).coerceAtLeast(0.dp)
                val tfPopupWidth = (maxWidth - 16.dp).coerceIn(220.dp, 380.dp)
                val tfHalfCenterPad = ((tfPopupWidth - 16.dp) / 2f).coerceAtLeast(0.dp)

                // Floating horizontal pair carousel (centered horizontally on screen over the active asset)
                if (isScrubbingPair && carouselPairs.isNotEmpty()) {
                    val safeIdx = scrubPairPreviewIdx.coerceIn(carouselPairs.indices)
                    val listState = rememberLazyListState(
                        initialFirstVisibleItemIndex = safeIdx,
                        initialFirstVisibleItemScrollOffset = estimatedPairItemWidthPx / 2
                    )
                    var hasCenteredPair by remember { mutableStateOf(false) }
                    LaunchedEffect(safeIdx) {
                        listState.centerItem(
                            index = safeIdx,
                            estimatedItemWidthPx = estimatedPairItemWidthPx,
                            animate = hasCenteredPair
                        )
                        hasCenteredPair = true
                    }
                    Popup(popupPositionProvider = centeredPopupPositionProvider) {
                        Surface(
                            color = palette.bgVoid.copy(alpha = 0.96f),
                            shape = RoundedCornerShape(20.dp),
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .width(pairPopupMaxWidth)
                                .border(1.dp, palette.border.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
                                .testTag("pair_swipe_carousel_popup")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (activeGroupPreview != null || carouselGroups.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        activeGroupPreview?.let { Color(it.group.colorHex) } ?: palette.accent
                                                    )
                                            )
                                            Text(
                                                text = activeGroupPreview?.group?.name
                                                    ?: if (strings.language == AppLanguage.ES) "Favoritos" else "Favorites",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (carouselGroups.size > 1) {
                                            Spacer(Modifier.width(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SwapVert,
                                                    contentDescription = null,
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (strings.language == AppLanguage.ES) "lista" else "list",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = palette.textMuted,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                LazyRow(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = pairHalfCenterPad),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(carouselPairs, key = { idx, item -> "car_${item.exchange}_${item.symbol}_$idx" }) { idx, item ->
                                        val highlighted = idx == safeIdx
                                        val assetCls = runCatching { AssetClass.valueOf(item.assetClass) }.getOrDefault(AssetClass.CRYPTO)
                                        val label = item.displayName.ifBlank { item.symbol }.removeSuffix("PERP").take(10)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(if (highlighted) palette.card else Color.Transparent)
                                                .border(
                                                    width = if (highlighted) 1.dp else 0.dp,
                                                    color = if (highlighted) palette.accent.copy(alpha = 0.85f) else Color.Transparent,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            SymbolIconBadge(
                                                symbol = item.symbol,
                                                assetClass = assetCls,
                                                size = if (highlighted) 24.dp else 20.dp,
                                                accentFallback = palette.accent
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = if (highlighted) 12.sp else 11.sp,
                                                    fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Medium
                                                ),
                                                color = if (highlighted) palette.textPrimary else palette.textMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating vertical watchlist-groups switcher (appears while scrubbing vertically on the pair pill)
                if (isScrubbingGroup && carouselGroups.isNotEmpty()) {
                    val safeIdx = scrubGroupPreviewIdx.coerceIn(carouselGroups.indices)
                    val listState = rememberLazyListState()
                    LaunchedEffect(safeIdx) {
                        listState.animateScrollToItem((safeIdx - 1).coerceAtLeast(0))
                    }
                    Popup(popupPositionProvider = popupPositionProvider) {
                        Surface(
                            color = palette.bgVoid.copy(alpha = 0.97f),
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .widthIn(min = 210.dp, max = (maxWidth - 24.dp).coerceAtLeast(210.dp))
                                .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                .testTag("watchlist_swipe_carousel_popup")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (strings.language == AppLanguage.ES) "Listas de favoritos" else "Watchlists",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "${safeIdx + 1}/${carouselGroups.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        maxLines = 1
                                    )
                                }
                                LazyColumn(
                                    state = listState,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.heightIn(max = 260.dp)
                                ) {
                                    itemsIndexed(
                                        carouselGroups,
                                        key = { _, entry -> "car_grp_${entry.group.id}" }
                                    ) { idx, entry ->
                                        val highlighted = idx == safeIdx
                                        val isCurrent = entry.group.id == activeWatchlistGroupId
                                        val dotColor = Color(entry.group.colorHex)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (highlighted) palette.card else Color.Transparent)
                                                .border(
                                                    width = if (highlighted) 1.dp else 0.dp,
                                                    color = if (highlighted) palette.accent.copy(alpha = 0.85f) else Color.Transparent,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.group.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.SemiBold
                                                    ),
                                                    color = if (highlighted) palette.textPrimary else palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (entry.previewSymbols.isNotBlank()) {
                                                    Text(
                                                        text = entry.previewSymbols,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = palette.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Surface(
                                                color = if (highlighted) palette.accentDim else palette.surface,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = entry.itemCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (highlighted) palette.accent else palette.textMuted,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating horizontal favorite-timeframes carousel (centered horizontally on screen over the active TF)
                if (isScrubbingTf && favoriteTfSpecs.isNotEmpty()) {
                    val safeIdx = scrubTfPreviewIdx.coerceIn(favoriteTfSpecs.indices)
                    val listState = rememberLazyListState(
                        initialFirstVisibleItemIndex = safeIdx,
                        initialFirstVisibleItemScrollOffset = estimatedTfItemWidthPx / 2
                    )
                    var hasCenteredTf by remember { mutableStateOf(false) }
                    LaunchedEffect(safeIdx) {
                        listState.centerItem(
                            index = safeIdx,
                            estimatedItemWidthPx = estimatedTfItemWidthPx,
                            animate = hasCenteredTf
                        )
                        hasCenteredTf = true
                    }
                    Popup(popupPositionProvider = centeredPopupPositionProvider) {
                        Surface(
                            color = palette.bgVoid.copy(alpha = 0.96f),
                            shape = RoundedCornerShape(22.dp),
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .width(tfPopupWidth)
                                .border(1.dp, palette.border.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
                                .testTag("timeframe_swipe_preview_popup")
                        ) {
                            LazyRow(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = tfHalfCenterPad),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                itemsIndexed(favoriteTfSpecs, key = { _, spec -> "car_tf_${spec.code}" }) { idx, spec ->
                                    val highlighted = idx == safeIdx
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (highlighted) palette.card else Color.Transparent)
                                            .border(
                                                width = if (highlighted) 1.dp else 0.dp,
                                                color = if (highlighted) palette.accent.copy(alpha = 0.85f) else Color.Transparent,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = spec.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = if (highlighted) 13.sp else 12.sp,
                                                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Medium
                                            ),
                                            color = if (highlighted) palette.accent else palette.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val barScrollModifier = if (maxWidth >= 480.dp) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                }

                Row(
                    modifier = barScrollModifier
                        .height(50.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (maxWidth >= 480.dp) Arrangement.SpaceBetween else Arrangement.spacedBy(0.dp)
                ) {
                    // Left cluster: unified [Icon Pair | TF] pill + [Chart Type] + [fx]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        // Combined Pair + Timeframe pill sharing one capsule frame while keeping 48.dp touch targets
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pair_tf_combined_pill")
                        ) {
                            // Shared visual capsule (36.dp tall) spanning both segments
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.card)
                                    .border(
                                        width = 1.dp,
                                        color = if (isScrubbingPair || isScrubbingTf || isScrubbingGroup) {
                                            palette.accent
                                        } else {
                                            palette.border.copy(alpha = 0.85f)
                                        },
                                        shape = RoundedCornerShape(18.dp)
                                    )
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(48.dp)
                            ) {
                                // Left segment: Pair selector (tap -> Explorer, slide horizontally -> active list pairs, slide vertically -> watchlist groups)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .testTag("ticker_selector_button")
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .systemGestureExclusion()
                                        .onGloballyPositioned { coords ->
                                            pairPillWindowLeftPx = coords.positionInWindow().x
                                        }
                                        .pointerInput(carouselPairs.size, carouselGroups.size, pairStepPx, minPairStepPx, groupStepPx) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val startPairIdx = latestPairIdx
                                                var currentPairIdx = startPairIdx
                                                val startGroupIdx = latestGroupIdx
                                                var currentGroupIdx = startGroupIdx
                                                val downWindowX = pairPillWindowLeftPx + down.position.x
                                                val availableLeftPx = if (barWindowWidthPx > 0f) {
                                                    (downWindowX - barWindowLeftPx - edgeSafeMarginLeftPx).coerceAtLeast(0f)
                                                } else {
                                                    Float.MAX_VALUE
                                                }
                                                val availableRightPx = if (barWindowWidthPx > 0f) {
                                                    (barWindowLeftPx + barWindowWidthPx - edgeSafeMarginRightPx - downWindowX).coerceAtLeast(0f)
                                                } else {
                                                    Float.MAX_VALUE
                                                }
                                                var axis = PairPillDragAxis.NONE
                                                val slop = viewConfiguration.touchSlop * 0.45f
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                        ?: event.changes.firstOrNull()
                                                        ?: break
                                                    if (!change.pressed) {
                                                        when (axis) {
                                                            PairPillDragAxis.HORIZONTAL -> {
                                                                change.consume()
                                                                val items = latestPairs
                                                                val target = items.getOrNull(currentPairIdx)
                                                                if (target != null) {
                                                                    latestOnSelectMarket(target.exchange, target.symbol)
                                                                }
                                                                isScrubbingPair = false
                                                            }
                                                            PairPillDragAxis.VERTICAL -> {
                                                                change.consume()
                                                                val groups = latestGroups
                                                                val target = groups.getOrNull(currentGroupIdx)
                                                                if (target != null && target.group.id != latestActiveGroupId) {
                                                                    latestOnSelectWatchlistGroup(target.group.id)
                                                                }
                                                                isScrubbingGroup = false
                                                            }
                                                            PairPillDragAxis.NONE -> Unit
                                                        }
                                                        break
                                                    }
                                                    val dx = change.position.x - down.position.x
                                                    val dy = change.position.y - down.position.y
                                                    if (axis == PairPillDragAxis.NONE) {
                                                        if (abs(dy) > slop && abs(dy) > abs(dx) && latestGroups.isNotEmpty()) {
                                                            axis = PairPillDragAxis.VERTICAL
                                                            closeAnyMenu()
                                                            isScrubbingTf = false
                                                            isScrubbingPair = false
                                                            scrubGroupPreviewIdx = startGroupIdx
                                                            isScrubbingGroup = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        } else if (abs(dx) > slop && abs(dx) >= abs(dy)) {
                                                            axis = PairPillDragAxis.HORIZONTAL
                                                            closeAnyMenu()
                                                            isScrubbingTf = false
                                                            isScrubbingGroup = false
                                                            scrubPairPreviewIdx = startPairIdx
                                                            isScrubbingPair = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                    when (axis) {
                                                        PairPillDragAxis.HORIZONTAL -> {
                                                            change.consume()
                                                            val items = latestPairs
                                                            if (items.isNotEmpty()) {
                                                                val nextIdx = computeCenteredCarouselStepIndex(
                                                                    startIdx = startPairIdx,
                                                                    currentIdx = currentPairIdx,
                                                                    deltaPx = dx,
                                                                    baseStepPx = pairStepPx,
                                                                    lastIndex = items.lastIndex,
                                                                    availableLeftPx = availableLeftPx,
                                                                    availableRightPx = availableRightPx,
                                                                    minStepPx = minPairStepPx
                                                                )
                                                                if (nextIdx != currentPairIdx) {
                                                                    currentPairIdx = nextIdx
                                                                    scrubPairPreviewIdx = nextIdx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        }
                                                        PairPillDragAxis.VERTICAL -> {
                                                            change.consume()
                                                            val groups = latestGroups
                                                            if (groups.isNotEmpty()) {
                                                                val nextIdx = computeCarouselStepIndex(
                                                                    startIdx = startGroupIdx,
                                                                    currentIdx = currentGroupIdx,
                                                                    deltaPx = dy,
                                                                    stepPx = groupStepPx,
                                                                    lastIndex = groups.lastIndex
                                                                )
                                                                if (nextIdx != currentGroupIdx) {
                                                                    currentGroupIdx = nextIdx
                                                                    scrubGroupPreviewIdx = nextIdx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        }
                                                        PairPillDragAxis.NONE -> Unit
                                                    }
                                                }
                                            }
                                        }
                                        .clickable {
                                            closeAnyMenu()
                                            onOpenSymbolExplorer()
                                        }
                                        .padding(vertical = 6.dp)
                                        .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                                        .background(if (isScrubbingPair || isScrubbingGroup) palette.accentDim else Color.Transparent)
                                        .padding(start = 6.dp, end = 8.dp)
                                ) {
                                    SymbolIconBadge(
                                        symbol = activeSymbol,
                                        assetClass = activeAssetClass,
                                        size = 20.dp,
                                        accentFallback = palette.accent
                                    )
                                    Text(
                                        text = compactPairLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isScrubbingPair || isScrubbingGroup) palette.accent else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = maxPairTextWidth)
                                    )
                                }

                                // Subtle vertical divider separating Pair and Timeframe inside the shared pill
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(palette.border.copy(alpha = 0.7f))
                                )

                                // Right segment: Timeframe selector (tap -> all TFs menu, slide horizontally -> favorite TFs carousel)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.testTag("timeframe_wheel_picker")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .testTag("timeframe_picker_button")
                                            .minimumInteractiveComponentSize()
                                            .height(48.dp)
                                            .systemGestureExclusion()
                                            .onGloballyPositioned { coords ->
                                                tfPillWindowLeftPx = coords.positionInWindow().x
                                            }
                                            .pointerInput(favoriteTfSpecs.size, tfStepPx, minTfStepPx) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val startIdx = latestFavTfIdx
                                                    var currentIdx = startIdx
                                                    val downWindowX = tfPillWindowLeftPx + down.position.x
                                                    val availableLeftPx = if (barWindowWidthPx > 0f) {
                                                        (downWindowX - barWindowLeftPx - edgeSafeMarginLeftPx).coerceAtLeast(0f)
                                                    } else {
                                                        Float.MAX_VALUE
                                                    }
                                                    val availableRightPx = if (barWindowWidthPx > 0f) {
                                                        (barWindowLeftPx + barWindowWidthPx - edgeSafeMarginRightPx - downWindowX).coerceAtLeast(0f)
                                                    } else {
                                                        Float.MAX_VALUE
                                                    }
                                                    var totalDx = 0f
                                                    var totalDy = 0f
                                                    var dragging = false
                                                    val slop = viewConfiguration.touchSlop * 0.45f
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                            ?: break
                                                        if (!change.pressed) {
                                                            if (dragging) {
                                                                change.consume()
                                                                val specs = latestFavTfSpecs
                                                                val target = specs.getOrNull(currentIdx)
                                                                if (target != null) {
                                                                    latestOnSelectTfCode(target.code)
                                                                }
                                                                isScrubbingTf = false
                                                            }
                                                            break
                                                        }
                                                        totalDx = change.position.x - down.position.x
                                                        totalDy = change.position.y - down.position.y
                                                        if (!dragging && abs(totalDx) > slop && abs(totalDx) >= abs(totalDy)) {
                                                            dragging = true
                                                            closeAnyMenu()
                                                            isScrubbingPair = false
                                                            isScrubbingGroup = false
                                                            scrubTfPreviewIdx = startIdx
                                                            isScrubbingTf = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        if (dragging) {
                                                            change.consume()
                                                            val specs = latestFavTfSpecs
                                                            if (specs.isNotEmpty()) {
                                                                val nextIdx = computeCenteredCarouselStepIndex(
                                                                    startIdx = startIdx,
                                                                    currentIdx = currentIdx,
                                                                    deltaPx = totalDx,
                                                                    baseStepPx = tfStepPx,
                                                                    lastIndex = specs.lastIndex,
                                                                    availableLeftPx = availableLeftPx,
                                                                    availableRightPx = availableRightPx,
                                                                    minStepPx = minTfStepPx
                                                                )
                                                                if (nextIdx != currentIdx) {
                                                                    currentIdx = nextIdx
                                                                    scrubTfPreviewIdx = nextIdx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .clickable {
                                                chartTypeMenuOpen = false
                                                moreToolsMenuOpen = false
                                                tfMenuOpen = true
                                            }
                                            .padding(vertical = 6.dp)
                                            .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                                            .background(if (isScrubbingTf) palette.accentDim else Color.Transparent)
                                            .padding(start = 8.dp, end = 10.dp)
                                    ) {
                                        Text(
                                            text = activeTimeframeLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isScrubbingTf) palette.accent else palette.textPrimary,
                                            maxLines = 1
                                        )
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
                                allTimeframeSpecs.forEach { spec ->
                                    val isSel = spec.code.equals(activeTimeframeCode, ignoreCase = true)
                                    val isPinned = favoriteTimeframes.any { it.equals(spec.code, ignoreCase = true) }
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
                                                        contentDescription = spec.label,
                                                        tint = if (isPinned) palette.accent else palette.textMuted,
                                                        modifier = Modifier.size(15.dp)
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
                    }
                        }

                        // Chart Type picker icon
                        Box {
                            ExpressiveChartBarIcon(
                                icon = if (isLineFamily) iconPack.lineChart else iconPack.candleChart,
                                contentDescription = strings.chartTypeTitle,
                                active = chartTypeMenuOpen,
                                cornerRadius = iconCorner,
                                activeBgColor = activeChipBg,
                                onClick = {
                                    tfMenuOpen = false
                                    moreToolsMenuOpen = false
                                    chartTypeMenuOpen = true
                                },
                                testTag = "chart_type_picker_button"
                            )
                            ChartTypeDropdownMenu(
                                chartType = chartType,
                                expanded = chartTypeMenuOpen,
                                onSelectChartType = { type ->
                                    onSelectChartType(type)
                                    chartTypeMenuOpen = false
                                },
                                onOpenBoxConfig = {
                                    chartTypeMenuOpen = false
                                    onOpenBoxConfig()
                                },
                                onDismiss = { chartTypeMenuOpen = false },
                                strings = strings
                            )
                        }

                        // Simple `fx` button — NO label, NO counter badge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("top_indicators_button")
                                .minimumInteractiveComponentSize()
                                .size(width = 34.dp, height = 34.dp)
                                .clip(RoundedCornerShape(iconCorner))
                                .background(if (isIndicatorsDrawerOpen) activeChipBg else Color.Transparent)
                                .clickable {
                                    closeAnyMenu()
                                    onToggleIndicators()
                                }
                        ) {
                            Text(
                                text = "fx",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (isIndicatorsDrawerOpen || activeIndicatorCount > 0) palette.accent else palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    // Right cluster: conditional Open Trades toggle + Draw + Undo (no Redo) + Fullscreen + More (•••)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (openTradeCount > 0) {
                            Box(contentAlignment = Alignment.Center) {
                                ExpressiveChartBarIcon(
                                    icon = if (showOpenTradesOnChart) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (showOpenTradesOnChart) {
                                        "Ocultar trades abiertos ($openTradeCount)"
                                    } else {
                                        "Mostrar trades abiertos ($openTradeCount)"
                                    },
                                    active = showOpenTradesOnChart,
                                    cornerRadius = iconCorner,
                                    activeBgColor = activeChipBg,
                                    onClick = {
                                        closeAnyMenu()
                                        onToggleOpenTrades()
                                    },
                                    testTag = "bottom_open_trades_toggle"
                                )
                                if (openTradeCount > 1) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 6.dp, end = 4.dp)
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                    ) {
                                        Text(
                                            text = openTradeCount.coerceAtMost(9).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        ExpressiveChartBarIcon(
                            icon = iconPack.drawTool,
                            contentDescription = strings.drawToolsTitle,
                            active = isDrawingModeActive,
                            cornerRadius = iconCorner,
                            activeBgColor = activeChipBg,
                            onClick = {
                                closeAnyMenu()
                                onToggleDrawings()
                            },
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
                            icon = if (isZenMode) iconPack.fullscreenExit else iconPack.fullscreenEnter,
                            contentDescription = if (isZenMode) strings.zenModeExitDesc else strings.zenModeEnterDesc,
                            active = isZenMode,
                            cornerRadius = iconCorner,
                            activeBgColor = activeChipBg,
                            onClick = {
                                closeAnyMenu()
                                onToggleZenMode()
                            },
                            testTag = "zen_mode_button"
                        )

                        Box {
                            ExpressiveChartBarIcon(
                                icon = iconPack.moreTools,
                                contentDescription = strings.chartMoreToolsDesc,
                                active = moreToolsMenuOpen || isRulerActive || isLaserActive || multiChartEnabled || isReplayActive || isReplayPicking || (hasActiveGeminiKey && isAiAnalystOpen),
                                cornerRadius = iconCorner,
                                activeBgColor = activeChipBg,
                                onClick = {
                                    tfMenuOpen = false
                                    chartTypeMenuOpen = false
                                    moreToolsMenuOpen = true
                                },
                                testTag = "chart_more_tools_button"
                            )

                            DropdownMenu(
                                expanded = moreToolsMenuOpen,
                                onDismissRequest = { moreToolsMenuOpen = false },
                                modifier = Modifier.background(palette.surface)
                            ) {
                                if (hasActiveGeminiKey) {
                                    ChartMoreMenuItem(
                                        icon = iconPack.aiSparkle,
                                        label = strings.aiAnalystEntryDesc,
                                        active = isAiAnalystOpen,
                                        testTag = "ai_chart_analyst_button",
                                        onClick = {
                                            moreToolsMenuOpen = false
                                            onOpenAiAnalyst()
                                        }
                                    )
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                                }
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
            .size(width = 32.dp, height = 34.dp)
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
