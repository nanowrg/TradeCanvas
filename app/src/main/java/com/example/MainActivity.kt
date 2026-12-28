package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.PineScriptEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.SymbolCatalogService
import com.example.data.repository.AlertDispatcher
import com.example.data.repository.ChartContextSerializer
import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.model.Candle
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import com.example.model.OpenTradePosition
import com.example.model.StreamHealth
import com.example.model.Timeframe
import com.example.ui.chart.ChartAppearanceConfig
import com.example.ui.chart.ChartSnapshotHelper
import com.example.ui.chart.ChartViewportState
import com.example.ui.chart.DrawingAnchorDragState
import com.example.ui.chart.DrawingLineStyle
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.MultiPaneChartCanvas
import com.example.ui.components.AlertsSheet
import com.example.ui.components.BottomChartWheelBar
import com.example.ui.components.BrokerConnectionsSheet
import com.example.ui.components.ChartAiAnalystSheet
import com.example.ui.components.ChartBoxConfigDialog
import com.example.ui.components.ChartDrawingToolbarOverlay
import com.example.ui.components.ChartSideDrawer
import com.example.ui.components.DrawingCoordinatesDialog
import com.example.ui.components.DrawingNoteDialog
import com.example.ui.components.DrawingObjectsListDialog
import com.example.ui.components.DrawingPlacementBanner
import com.example.ui.components.DrawingQuickEditBar
import com.example.ui.components.DrawingTemplatesDialog
import com.example.ui.components.FloatingFavoriteDrawingRail
import com.example.ui.components.GlobalSymbolSearchSheet
import com.example.ui.components.OpenPositionCloseSheet
import com.example.ui.components.PineStudioOpenMode
import com.example.ui.components.PineStudioSheet
import com.example.ui.components.WatchlistSheet
import com.example.ui.components.ReplayControlBar
import com.example.ui.components.SettingsSheet
import com.example.ui.components.EmbeddedChartPricePill
import com.example.data.update.AppUpdateController
import com.example.data.update.AppUpdateState
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.TerminalLogDialog
import com.example.ui.components.TopTerminalBar
import com.example.ui.components.buildWatchlistCarouselItems
import com.example.service.AlertBackgroundScheduler
import com.example.ui.theme.DegenViewTheme
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import com.example.viewmodel.LiveMarketState
import com.example.viewmodel.TerminalUiState
import com.example.viewmodel.TerminalViewModel
import kotlinx.coroutines.launch

private enum class ActiveDrawer {
    NONE,
    MARKETS,
    EXPLORE_SYMBOLS,
    PINE_STUDIO,
    ALERTS,
    SETTINGS,
    BROKERS_HUB
}

private fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

class MainActivity : ComponentActivity() {

    private var immersiveEnabled: Boolean = true
    private var darkModeEnabled: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val vm: TerminalViewModel = viewModel()
            val themeShell by vm.themeShellState.collectAsStateWithLifecycle()

            LaunchedEffect(themeShell.fullScreenImmersive, themeShell.isZenMode, themeShell.isDarkMode) {
                applySystemBarMode(
                    fullScreenImmersive = themeShell.fullScreenImmersive || themeShell.isZenMode,
                    isDarkMode = themeShell.isDarkMode
                )
            }

            DegenViewTheme(
                isDarkMode = themeShell.isDarkMode,
                accentHex = themeShell.accentColorHex,
                chartBgHex = themeShell.chartBgColorHex,
                chartSurfaceHex = themeShell.chartSurfaceColorHex,
                gridHex = themeShell.gridColorHex,
                bullHex = themeShell.bullCandleColorHex,
                bearHex = themeShell.bearCandleColorHex,
                textPrimaryHex = themeShell.textColorHex,
                fontFamilyId = themeShell.fontFamilyId,
                iconPackId = themeShell.iconPackId,
                appFontScale = themeShell.appFontScale,
                chartFontScale = themeShell.chartFontScale
            ) {
                DegenViewApp(vm = vm)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarMode(immersiveEnabled, darkModeEnabled)
        }
    }

    private fun applySystemBarMode(fullScreenImmersive: Boolean, isDarkMode: Boolean) {
        immersiveEnabled = fullScreenImmersive
        darkModeEnabled = isDarkMode
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDarkMode
        controller.isAppearanceLightNavigationBars = !isDarkMode
        if (fullScreenImmersive) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun DegenViewApp(
    vm: TerminalViewModel
) {
    val uiState by vm.chromeUiState.collectAsStateWithLifecycle()
    val chromeBadges by vm.chromeBadgesState.collectAsStateWithLifecycle()
    val watchlist by vm.watchlist.collectAsStateWithLifecycle()
    val watchlistGroups by vm.watchlistGroups.collectAsStateWithLifecycle()
    val watchlistGroupItems by vm.watchlistGroupItems.collectAsStateWithLifecycle()
    val pineScripts by vm.pineScripts.collectAsStateWithLifecycle()
    val alertRules by vm.alertRules.collectAsStateWithLifecycle()
    val alertEvents by vm.alertEvents.collectAsStateWithLifecycle()
    val drawings by vm.currentDrawings.collectAsStateWithLifecycle()
    val secondaryDrawings by vm.secondaryDrawings.collectAsStateWithLifecycle()
    val apiConnections by vm.apiConnections.collectAsStateWithLifecycle()
    val customProviders by vm.customProviders.collectAsStateWithLifecycle()
    val openPositionsState by vm.openPositionsState.collectAsStateWithLifecycle()

    val strings = stringsFor(uiState.prefs.language)
    val palette = LocalDegenColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chartGraphicsLayer = rememberGraphicsLayer()
    var activeDrawer by remember { mutableStateOf(ActiveDrawer.NONE) }
    var settingsInitialTab by remember { mutableIntStateOf(0) }
    var pineOpenMode by remember { mutableStateOf(PineStudioOpenMode.SETTINGS_HUB) }
    var drawingToolbarExpanded by remember { mutableStateOf(false) }
    var showDrawingObjectsDialog by remember { mutableStateOf(false) }
    var showDrawingTemplatesDialog by remember { mutableStateOf(false) }
    var showTerminalLogDialog by remember { mutableStateOf(false) }
    var showChartBoxConfigDialog by remember { mutableStateOf(false) }
    var openGoToDateRequestTick by remember { mutableIntStateOf(0) }
    var toggleRulerRequestTick by remember { mutableIntStateOf(0) }
    var isPrimaryRulerActive by remember { mutableStateOf(false) }
    var toggleLaserRequestTick by remember { mutableIntStateOf(0) }
    var isPrimaryLaserActive by remember { mutableStateOf(false) }
    var sideDrawerOpen by remember { mutableStateOf(false) }
    var sideDrawerTab by remember { mutableIntStateOf(0) }
    var isCapturingSnapshot by remember { mutableStateOf(false) }
    var showChartAiAnalyst by remember { mutableStateOf(false) }
    var watchlistForSecondaryPane by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val updateState by AppUpdateController.state.collectAsStateWithLifecycle()
    val updateDismissedTag by AppUpdateController.bannerDismissedTag.collectAsStateWithLifecycle()
    val showUpdateDialog by AppUpdateController.showDialog.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.trySilentCloudSignIn(context)
        AppUpdateController.checkForUpdates(context, manual = false)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppInForeground by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    isAppInForeground = true
                    AppUpdateController.refreshInstallPermissionState(context)
                }
                Lifecycle.Event.ON_STOP -> isAppInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val enabledAlertCount = remember(alertRules) { alertRules.count { it.enabled } }
    LaunchedEffect(uiState.prefs.backgroundAlertsEnabled, enabledAlertCount, isAppInForeground) {
        AlertBackgroundScheduler.syncMonitoringState(
            context = context,
            isAppInForeground = isAppInForeground,
            backgroundAlertsEnabled = uiState.prefs.backgroundAlertsEnabled,
            enabledRulesCount = enabledAlertCount
        )
    }

    LaunchedEffect(uiState.hasActiveGeminiKey) {
        if (!uiState.hasActiveGeminiKey) {
            showChartAiAnalyst = false
        }
    }
    LaunchedEffect(uiState.prefs.multiChartEnabled) {
        if (!uiState.prefs.multiChartEnabled) {
            watchlistForSecondaryPane = false
        }
    }

    BackHandler(enabled = uiState.isZenMode) {
        vm.setZenMode(false)
    }
    BackHandler(enabled = drawingToolbarExpanded && activeDrawer == ActiveDrawer.NONE && !uiState.isZenMode) {
        drawingToolbarExpanded = false
    }

    suspend fun captureAndSaveSnapshot() {
        isCapturingSnapshot = true
        try {
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            val rawBitmap = chartGraphicsLayer.toImageBitmap().asAndroidBitmap()
            val saveRes = ChartSnapshotHelper.saveAndPrepareShareUri(
                context = context,
                bitmap = rawBitmap,
                symbol = uiState.activeSymbolMeta.symbol,
                timeframe = uiState.prefs.activeTimeframe
            )
            val msg = if (saveRes.savedToGallery) strings.snapshotSavedMsg else strings.snapshotBtnDesc
            val res = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (saveRes.shareUri != null) strings.snapshotShareBtn else null,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed && saveRes.shareUri != null) {
                ChartSnapshotHelper.launchShareIntent(context, saveRes.shareUri, strings.snapshotBtnDesc)
            }
        } catch (_: Throwable) {
            snackbarHostState.showSnackbar(strings.snapshotErrorMsg)
        } finally {
            isCapturingSnapshot = false
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    val hasSubpaneModel = chromeBadges.hasSubpaneModel
    val activeMarketAlerts = remember(alertRules, uiState.prefs.activeProviderId, uiState.activeSymbolMeta.symbol) {
        alertRules.filter {
            it.enabled &&
                it.exchange == uiState.prefs.activeProviderId &&
                it.symbol == uiState.activeSymbolMeta.symbol &&
                !AlertDispatcher.isIndicatorCondition(it.conditionType) &&
                !AlertDispatcher.isDrawingCondition(it.conditionType) &&
                it.thresholdPrice != null
        }
    }
    val activeMarketIndicatorAlerts = remember(alertRules, uiState.prefs.activeProviderId, uiState.activeSymbolMeta.symbol) {
        alertRules.filter {
            it.enabled &&
                it.exchange == uiState.prefs.activeProviderId &&
                it.symbol == uiState.activeSymbolMeta.symbol &&
                AlertDispatcher.isIndicatorCondition(it.conditionType)
        }
    }
    val activeMarketDrawingAlerts = remember(alertRules, uiState.prefs.activeProviderId, uiState.activeSymbolMeta.symbol) {
        alertRules.filter {
            it.enabled &&
                it.exchange == uiState.prefs.activeProviderId &&
                it.symbol == uiState.activeSymbolMeta.symbol &&
                AlertDispatcher.isDrawingCondition(it.conditionType)
        }
    }
    val selectedDrawing = remember(uiState.selectedDrawingId, drawings) {
        drawings.firstOrNull { it.id == uiState.selectedDrawingId }
    }
    val chartAppearance = remember(uiState.prefs, palette) {
        ChartAppearanceConfig(
            showGrid = uiState.prefs.showGrid,
            showVolume = uiState.prefs.showVolume,
            showCountdown = uiState.prefs.showCountdown,
            showLegendHud = uiState.prefs.showLegendHud,
            crosshairMagnet = uiState.prefs.crosshairMagnet,
            magnetMode = uiState.prefs.resolvedMagnetMode,
            showWatermark = uiState.prefs.showWatermark,
            bullColorHex = uiState.prefs.bullCandleColorHex,
            bearColorHex = uiState.prefs.bearCandleColorHex,
            bgColorHex = uiState.prefs.chartBgColorHex,
            surfaceColorHex = uiState.prefs.chartSurfaceColorHex,
            gridColorHex = uiState.prefs.gridColorHex,
            borderColorHex = palette.border.toArgbLong(),
            accentColorHex = uiState.prefs.accentColorHex,
            textPrimaryHex = palette.textPrimary.toArgbLong(),
            textSecondaryHex = palette.textSecondary.toArgbLong(),
            posProfitColorHex = uiState.prefs.posProfitColorHex,
            posLossColorHex = uiState.prefs.posLossColorHex,
            posEntryColorHex = uiState.prefs.posEntryColorHex,
            chartFontScale = uiState.prefs.chartFontScale
        )
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgVoid)
        ) {
            val rootMaxHeight = maxHeight
            val density = LocalDensity.current
            val isImeVisible = WindowInsets.ime.getBottom(density) > 0
            val isCompactHeight = rootMaxHeight < 520.dp
            val isLandscape = maxWidth > rootMaxHeight
            val useFloatingLandscapeNavPill = isLandscape && isCompactHeight
            val useSideNavRail = maxWidth >= 600.dp && !isCompactHeight
            val isTabletOrWide = maxWidth >= 720.dp
            val compactSingleTopRow = isLandscape && isCompactHeight
            val showChromeBars = !uiState.isZenMode
            val showBottomChrome = showChromeBars && !isImeVisible
            val isBottomSheetDrawer = activeDrawer != ActiveDrawer.NONE &&
                activeDrawer != ActiveDrawer.MARKETS &&
                activeDrawer != ActiveDrawer.PINE_STUDIO &&
                activeDrawer != ActiveDrawer.SETTINGS
            val activeIndicatorCount = chromeBadges.activeIndicatorCount
            val logBadgeCount = chromeBadges.diagAndLogCount + alertEvents.size
            val isActiveFavorite = remember(watchlist, uiState.activeSymbolMeta.providerId, uiState.activeSymbolMeta.symbol) {
                watchlist.any {
                    it.exchange == uiState.activeSymbolMeta.providerId &&
                        it.symbol.equals(uiState.activeSymbolMeta.symbol, ignoreCase = true) &&
                        it.isFavorite
                }
            }
            val favoriteCarouselItems = remember(
                watchlist,
                watchlistGroups,
                watchlistGroupItems,
                uiState.prefs.activeWatchlistGroupId
            ) {
                buildWatchlistCarouselItems(
                    watchlist = watchlist,
                    watchlistGroups = watchlistGroups,
                    watchlistGroupItems = watchlistGroupItems,
                    activeWatchlistGroupId = uiState.prefs.activeWatchlistGroupId
                )
            }

            Scaffold(
                containerColor = palette.bgVoid,
                contentWindowInsets = if (uiState.prefs.fullScreenImmersive || uiState.isZenMode) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    WindowInsets.safeDrawing
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (showBottomChrome && activeDrawer == ActiveDrawer.NONE) 56.dp else 0.dp
                        )
                    ) { data ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(10.dp),
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .testTag("terminal_snackbar_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                val actionLabel = data.visuals.actionLabel
                                if (!actionLabel.isNullOrBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(onClick = { data.performAction() }) {
                                        Text(
                                            text = actionLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    AnimatedVisibility(
                        visible = !useSideNavRail && !useFloatingLandscapeNavPill && showBottomChrome,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        TerminalBottomBar(
                            activeDrawer = activeDrawer,
                            fullScreenImmersive = uiState.prefs.fullScreenImmersive,
                            onSelectMarkets = {
                                if (activeDrawer == ActiveDrawer.MARKETS) {
                                    activeDrawer = ActiveDrawer.NONE
                                } else {
                                    watchlistForSecondaryPane = false
                                    activeDrawer = ActiveDrawer.MARKETS
                                    vm.refreshWatchlistTickers(false)
                                }
                            },
                            onSelectChart = { activeDrawer = ActiveDrawer.NONE },
                            onSelectMenu = {
                                if (activeDrawer == ActiveDrawer.SETTINGS) {
                                    activeDrawer = ActiveDrawer.NONE
                                } else {
                                    settingsInitialTab = 0
                                    activeDrawer = ActiveDrawer.SETTINGS
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedVisibility(visible = useSideNavRail && showBottomChrome) {
                        TerminalNavRail(
                            activeDrawer = activeDrawer,
                            compact = isCompactHeight,
                            onSelectMarkets = {
                                if (activeDrawer == ActiveDrawer.MARKETS) {
                                    activeDrawer = ActiveDrawer.NONE
                                } else {
                                    watchlistForSecondaryPane = false
                                    activeDrawer = ActiveDrawer.MARKETS
                                    vm.refreshWatchlistTickers(false)
                                }
                            },
                            onSelectChart = { activeDrawer = ActiveDrawer.NONE },
                            onSelectMenu = {
                                if (activeDrawer == ActiveDrawer.SETTINGS) {
                                    activeDrawer = ActiveDrawer.NONE
                                } else {
                                    settingsInitialTab = 0
                                    activeDrawer = ActiveDrawer.SETTINGS
                                }
                            }
                        )
                    }

                    // Main Chart / Fullscreen Watchlists Column
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (activeDrawer == ActiveDrawer.MARKETS) {
                            val marketLive by vm.liveMarketState.collectAsStateWithLifecycle()
                            WatchlistSheet(
                                watchlist = watchlist,
                                watchlistGroups = watchlistGroups,
                                watchlistGroupItems = watchlistGroupItems,
                                activeGroupId = uiState.prefs.activeWatchlistGroupId,
                                customProviders = customProviders,
                                tickerQuotes = marketLive.watchlistTickers,
                                isLoadingTickers = uiState.isLoadingTickers,
                                activeProviderId = uiState.activeSymbolMeta.providerId,
                                activeSymbol = uiState.activeSymbolMeta.symbol,
                                onSelectGroup = { vm.selectWatchlistGroup(it) },
                                onCreateGroup = { name, colorHex -> vm.createWatchlistGroup(name, colorHex) },
                                onRenameGroup = { gid, newName -> vm.renameWatchlistGroup(gid, newName) },
                                onUpdateGroupColor = { gid, colorHex -> vm.updateWatchlistGroupColor(gid, colorHex) },
                                onDeleteGroup = { gid -> vm.deleteWatchlistGroup(gid) },
                                onMoveItem = { gid, ex, sym, delta -> vm.moveWatchlistGroupItem(gid, ex, sym, delta) },
                                onRemoveFromGroup = { gid, ex, sym -> vm.removeSymbolFromWatchlistGroup(gid, ex, sym) },
                                onSelectMarket = { pid, sym ->
                                    vm.selectMarket(pid, sym)
                                    activeDrawer = ActiveDrawer.NONE
                                },
                                onRefreshTickers = { vm.refreshWatchlistTickers(true) },
                                onOpenSymbolSearch = {
                                    watchlistForSecondaryPane = false
                                    activeDrawer = ActiveDrawer.EXPLORE_SYMBOLS
                                    vm.refreshRemoteCatalogs(false)
                                },
                                onDismiss = { activeDrawer = ActiveDrawer.NONE },
                                embeddedMode = true,
                                showDescriptions = uiState.prefs.watchlistShowDescriptions,
                                showLogos = uiState.prefs.watchlistShowLogos,
                                showFlags = uiState.prefs.watchlistShowFlags,
                                compactChange = uiState.prefs.watchlistCompactChange,
                                collapsedSections = uiState.prefs.watchlistCollapsedSections,
                                onToggleShowDescriptions = { vm.setWatchlistShowDescriptions(it) },
                                onToggleShowLogos = { vm.setWatchlistShowLogos(it) },
                                onToggleShowFlags = { vm.setWatchlistShowFlags(it) },
                                onToggleCompactChange = { vm.setWatchlistCompactChange(it) },
                                onToggleSectionCollapsed = { gid, sec -> vm.toggleWatchlistSectionCollapsed(gid, sec) },
                                onUpdateItemSection = { gid, ex, sym, sec -> vm.updateWatchlistItemSection(gid, ex, sym, sec) },
                                onRenameSection = { gid, oldSec, newSec -> vm.renameWatchlistSection(gid, oldSec, newSec) },
                                onUpdateItemFlag = { gid, ex, sym, hex -> vm.updateWatchlistItemFlag(gid, ex, sym, hex) }
                            )
                        } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                ChartViewportSection(
                                    vm = vm,
                                    uiState = uiState,
                                    hasSubpaneModel = hasSubpaneModel,
                                    chartAppearance = chartAppearance,
                                    drawablesSnapshotLayer = chartGraphicsLayer,
                                    isCapturingSnapshot = isCapturingSnapshot,
                                    drawings = drawings,
                                    secondaryDrawings = secondaryDrawings,
                                    selectedDrawing = selectedDrawing,
                                    activeMarketAlerts = activeMarketAlerts,
                                    activeMarketIndicatorAlerts = activeMarketIndicatorAlerts,
                                    activeMarketDrawingAlerts = activeMarketDrawingAlerts,
                                    pineScripts = pineScripts,
                                    drawingToolbarExpanded = drawingToolbarExpanded,
                                    onToggleDrawingToolbarExpanded = { drawingToolbarExpanded = !drawingToolbarExpanded },
                                    onSetDrawingToolbarExpanded = { drawingToolbarExpanded = it },
                                    sideDrawerOpen = sideDrawerOpen,
                                    sideDrawerTab = sideDrawerTab,
                                    onSelectSideDrawerTab = { sideDrawerTab = it },
                                    onToggleSideDrawer = { sideDrawerOpen = !sideDrawerOpen },
                                    onOpenSideDrawer = {
                                        sideDrawerTab = 0
                                        sideDrawerOpen = true
                                    },
                                    onOpenPineStudio = {
                                        pineOpenMode = PineStudioOpenMode.INPUTS_ONLY
                                        activeDrawer = ActiveDrawer.PINE_STUDIO
                                    },
                                    onOpenDrawingObjectsList = { showDrawingObjectsDialog = true },
                                    onOpenDrawingTemplates = { showDrawingTemplatesDialog = true },
                                    onOpenAlerts = { activeDrawer = ActiveDrawer.ALERTS },
                                    openGoToDateRequestTick = openGoToDateRequestTick,
                                    toggleRulerRequestTick = toggleRulerRequestTick,
                                    onRulerActiveChanged = { isPrimaryRulerActive = it },
                                    toggleLaserRequestTick = toggleLaserRequestTick,
                                    onLaserActiveChanged = { isPrimaryLaserActive = it },
                                    onOpenWatchlistForPane = { isSecondary ->
                                        watchlistForSecondaryPane = isSecondary
                                        activeDrawer = ActiveDrawer.EXPLORE_SYMBOLS
                                        vm.refreshRemoteCatalogs(false)
                                    },
                                    isLandscape = isLandscape,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Embedded live price pill inside top-right of chart canvas (clears right price axis)
                                if (showChromeBars && !isCapturingSnapshot) {
                                    val baseSysScale = com.example.ui.theme.LocalBaseSystemFontScale.current
                                    val chartAxisFactor = (baseSysScale * uiState.prefs.chartFontScale.coerceIn(0.85f, 1.55f)).coerceIn(1f, 1.48f)
                                    val pillDensity = remember(density.density, baseSysScale, uiState.prefs.chartFontScale) {
                                        androidx.compose.ui.unit.Density(
                                            density = density.density,
                                            fontScale = baseSysScale * uiState.prefs.chartFontScale.coerceIn(0.85f, 1.55f)
                                        )
                                    }
                                    CompositionLocalProvider(LocalDensity provides pillDensity) {
                                        LiveEmbeddedPricePillHost(
                                            vm = vm,
                                            symbolMeta = uiState.activeSymbolMeta,
                                            isReplayActive = uiState.replay.isActive,
                                            isLoadingOlderHistory = uiState.isLoadingOlderHistory,
                                            isActiveFavorite = isActiveFavorite,
                                            onToggleActiveFavorite = { vm.toggleActiveSymbolFavorite() },
                                            onOpenExplorer = {
                                                watchlistForSecondaryPane = false
                                                activeDrawer = ActiveDrawer.EXPLORE_SYMBOLS
                                                vm.refreshRemoteCatalogs(false)
                                            },
                                            onRetryStream = { vm.retryMarketStream() },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 8.dp, end = (66f * chartAxisFactor + 2f).dp)
                                                .testTag("embedded_chart_price_pill")
                                        )
                                    }
                                }

                                if (showChartAiAnalyst &&
                                    uiState.hasActiveGeminiKey &&
                                    activeDrawer == ActiveDrawer.NONE &&
                                    !uiState.isZenMode
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.32f))
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    down.consume()
                                                    var movedTooFar = false
                                                    val slop = viewConfiguration.touchSlop
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        event.changes.forEach { change ->
                                                            if ((change.position - down.position).getDistance() > slop) {
                                                                movedTooFar = true
                                                            }
                                                            change.consume()
                                                        }
                                                        if (event.changes.all { !it.pressed }) {
                                                            if (!movedTooFar) showChartAiAnalyst = false
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("ai_analyst_scrim")
                                    )
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showChartAiAnalyst &&
                                        uiState.hasActiveGeminiKey &&
                                        activeDrawer == ActiveDrawer.NONE &&
                                        !uiState.isZenMode,
                                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .imePadding()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitPointerEvent(PointerEventPass.Final)
                                                }
                                            }
                                        }
                                ) {
                                    val aiLive by vm.liveMarketState.collectAsStateWithLifecycle()
                                    val contextSummary = remember(
                                        uiState.activeSymbolMeta,
                                        uiState.prefs.activeTimeframe,
                                        aiLive.visibleCandles,
                                        aiLive.visibleScreenBarRange,
                                        aiLive.visibleScreenPriceRange,
                                        aiLive.indicatorModels,
                                        uiState.hiddenIndicatorIds,
                                        drawings,
                                        uiState.prefs.hideAllDrawings,
                                        pineScripts
                                    ) {
                                        ChartContextSerializer.summarize(
                                            symbolMeta = uiState.activeSymbolMeta,
                                            timeframe = uiState.prefs.activeTimeframe,
                                            candles = aiLive.visibleCandles,
                                            indicatorModels = aiLive.indicatorModels,
                                            hiddenIndicatorIds = uiState.hiddenIndicatorIds,
                                            drawings = drawings,
                                            hideAllDrawings = uiState.prefs.hideAllDrawings,
                                            pineScripts = pineScripts,
                                            visibleBarRange = aiLive.visibleScreenBarRange,
                                            visiblePriceRange = aiLive.visibleScreenPriceRange,
                                            strictScreenOnly = true
                                        )
                                    }
                                    ChartAiAnalystSheet(
                                        contextSummary = contextSummary,
                                        messages = uiState.aiAnalystMessages,
                                        isLoading = uiState.isAiAnalystLoading,
                                        errorMessage = uiState.aiAnalystError,
                                        onSendPrompt = { vm.sendChartAnalystPrompt(it) },
                                        onRetry = { vm.retryLastChartAnalystPrompt() },
                                        onClearChat = { vm.clearChartAnalystChat() },
                                        onDismiss = { showChartAiAnalyst = false }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showBottomChrome,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                BottomChartWheelBar(
                                    watchlist = watchlist,
                                    watchlistGroups = watchlistGroups,
                                    watchlistGroupItems = watchlistGroupItems,
                                    activeWatchlistGroupId = uiState.prefs.activeWatchlistGroupId,
                                    onSelectWatchlistGroup = { groupId -> vm.selectWatchlistGroup(groupId) },
                                    favoriteCarouselItems = favoriteCarouselItems,
                                    activeProviderId = uiState.activeSymbolMeta.providerId,
                                    activeSymbol = uiState.activeSymbolMeta.symbol,
                                    activeDisplayName = uiState.activeSymbolMeta.displayName,
                                    activeAssetClass = uiState.activeSymbolMeta.assetClass,
                                    activeTimeframe = uiState.prefs.activeTimeframe,
                                    favoriteTimeframes = uiState.prefs.favoriteTimeframes,
                                    onSelectMarket = { pid, sym -> vm.selectMarket(pid, sym) },
                                    onOpenWatchlist = {
                                        watchlistForSecondaryPane = false
                                        activeDrawer = ActiveDrawer.MARKETS
                                        vm.refreshWatchlistTickers(false)
                                    },
                                    onOpenSymbolExplorer = {
                                        watchlistForSecondaryPane = false
                                        activeDrawer = ActiveDrawer.EXPLORE_SYMBOLS
                                        vm.refreshRemoteCatalogs(false)
                                    },
                                    onSelectTimeframe = { vm.selectTimeframe(it) },
                                    onToggleFavoriteTimeframe = { vm.toggleFavoriteTimeframe(it) },
                                    isDrawingModeActive = drawingToolbarExpanded || uiState.activeDrawingTool != DrawingToolType.NONE,
                                    onToggleDrawings = {
                                        sideDrawerOpen = false
                                        showChartAiAnalyst = false
                                        drawingToolbarExpanded = !drawingToolbarExpanded
                                    },
                                    activeIndicatorCount = activeIndicatorCount,
                                    isIndicatorsDrawerOpen = sideDrawerOpen && sideDrawerTab == 1,
                                    onToggleIndicators = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        if (sideDrawerOpen && sideDrawerTab == 1) {
                                            sideDrawerOpen = false
                                        } else {
                                            sideDrawerTab = 1
                                            sideDrawerOpen = true
                                        }
                                    },
                                    canUndoDrawing = uiState.canUndoDrawing,
                                    canRedoDrawing = uiState.canRedoDrawing,
                                    onUndoDrawing = { vm.undoDrawing() },
                                    onRedoDrawing = { vm.redoDrawing() },
                                    hasUnsavedChanges = uiState.hasUnsavedSessionChanges,
                                    onSaveSession = { vm.saveLocalSession() },
                                    isZenMode = uiState.isZenMode,
                                    onToggleZenMode = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        vm.toggleZenMode()
                                    },
                                    onCaptureSnapshot = {
                                        coroutineScope.launch { captureAndSaveSnapshot() }
                                    },
                                    chartType = uiState.prefs.chartType,
                                    onSelectChartType = { vm.setChartType(it) },
                                    onOpenBoxConfig = { showChartBoxConfigDialog = true },
                                    isRulerActive = isPrimaryRulerActive,
                                    onToggleRuler = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        toggleRulerRequestTick++
                                    },
                                    isLaserActive = isPrimaryLaserActive,
                                    onToggleLaser = {
                                        activeDrawer = ActiveDrawer.NONE
                                        if (!isPrimaryLaserActive) {
                                            drawingToolbarExpanded = false
                                            if (uiState.activeDrawingTool != DrawingToolType.NONE) {
                                                vm.setDrawingTool(DrawingToolType.NONE)
                                            }
                                        }
                                        toggleLaserRequestTick++
                                    },
                                    multiChartEnabled = uiState.prefs.multiChartEnabled,
                                    onToggleMultiChart = { vm.toggleMultiChart() },
                                    isReplayActive = uiState.replay.isActive,
                                    isReplayPicking = uiState.replay.isPickingCut,
                                    onToggleReplay = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        if (uiState.replay.isActive || uiState.replay.isPickingCut) {
                                            vm.exitReplay()
                                        } else {
                                            vm.startReplayPickMode()
                                        }
                                    },
                                    onOpenGoToDate = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        openGoToDateRequestTick++
                                    },
                                    showFloatingRail = uiState.prefs.showFloatingDrawingRail,
                                    onToggleFloatingRail = {
                                        vm.setShowFloatingDrawingRail(!uiState.prefs.showFloatingDrawingRail)
                                    },
                                    hasActiveGeminiKey = uiState.hasActiveGeminiKey,
                                    isAiAnalystOpen = showChartAiAnalyst && uiState.hasActiveGeminiKey,
                                    onOpenAiAnalyst = {
                                        activeDrawer = ActiveDrawer.NONE
                                        drawingToolbarExpanded = false
                                        showChartAiAnalyst = !showChartAiAnalyst
                                    },
                                    activeTimeframeCode = uiState.prefs.effectiveTimeframeSpec.code,
                                    activeTimeframeLabel = uiState.prefs.effectiveTimeframeSpec.label,
                                    customTimeframes = uiState.prefs.customTimeframes,
                                    onSelectTimeframeCode = { vm.selectTimeframeCode(it) },
                                    onToggleFavoriteTimeframeCode = { vm.toggleFavoriteTimeframeCode(it) },
                                    onAddCustomTimeframe = { vm.addCustomTimeframe(it) },
                                    onRemoveCustomTimeframe = { vm.removeCustomTimeframe(it) },
                                    openTradeCount = openPositionsState.positions.size,
                                    showOpenTradesOnChart = openPositionsState.showOnChart,
                                    onToggleOpenTrades = { vm.toggleShowOpenPositionsOnChart() }
                                )
                            }
                        }
                        }
                    }

                    if (isTabletOrWide && isBottomSheetDrawer) {
                        Box(
                            modifier = Modifier
                                .width(390.dp)
                                .fillMaxHeight()
                                .background(palette.surface)
                                .border(1.dp, palette.border)
                                .imePadding()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Final)
                                        }
                                    }
                                }
                        ) {
                            DrawerSheetContent(
                                activeDrawer = activeDrawer,
                                settingsInitialTab = settingsInitialTab,
                                pineOpenMode = pineOpenMode,
                                vm = vm,
                                uiState = uiState,
                                watchlist = watchlist,
                                watchlistGroups = watchlistGroups,
                                watchlistGroupItems = watchlistGroupItems,
                                pineScripts = pineScripts,
                                alertRules = alertRules,
                                alertEvents = alertEvents,
                                apiConnections = apiConnections,
                                customProviders = customProviders,
                                onOpenBrokersHub = {
                                    vm.clearAuthTestResult()
                                    activeDrawer = ActiveDrawer.BROKERS_HUB
                                },
                                onOpenPineManager = {
                                    pineOpenMode = PineStudioOpenMode.SETTINGS_HUB
                                    activeDrawer = ActiveDrawer.PINE_STUDIO
                                },
                                onOpenAlertChannelsSettings = {
                                    settingsInitialTab = 4
                                    activeDrawer = ActiveDrawer.SETTINGS
                                },
                                onOpenAlertsManager = { activeDrawer = ActiveDrawer.ALERTS },
                                onDismiss = { activeDrawer = ActiveDrawer.NONE },
                                logBadgeCount = logBadgeCount,
                                onOpenLogFromMenu = {
                                    activeDrawer = ActiveDrawer.NONE
                                    showTerminalLogDialog = true
                                },
                                watchlistForSecondaryPane = watchlistForSecondaryPane,
                                onSelectWatchlistTargetPane = { watchlistForSecondaryPane = it }
                            )
                        }
                    }
                }
            }

            if (!isTabletOrWide && isBottomSheetDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                var movedTooFar = false
                                val slop = viewConfiguration.touchSlop
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { change ->
                                        if ((change.position - down.position).getDistance() > slop) {
                                            movedTooFar = true
                                        }
                                        change.consume()
                                    }
                                    if (event.changes.all { !it.pressed }) {
                                        if (!movedTooFar) activeDrawer = ActiveDrawer.NONE
                                        break
                                    }
                                }
                            }
                        }
                        .testTag("bottom_sheet_scrim")
                )
            }

            if (!isTabletOrWide) {
                PhoneBottomSheetOverlay(
                    visible = isBottomSheetDrawer,
                    borderColor = palette.border,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .heightIn(max = rootMaxHeight * 0.90f)
                ) {
                    DrawerSheetContent(
                        activeDrawer = activeDrawer,
                        settingsInitialTab = settingsInitialTab,
                        pineOpenMode = pineOpenMode,
                        vm = vm,
                        uiState = uiState,
                        watchlist = watchlist,
                        watchlistGroups = watchlistGroups,
                        watchlistGroupItems = watchlistGroupItems,
                        pineScripts = pineScripts,
                        alertRules = alertRules,
                        alertEvents = alertEvents,
                        apiConnections = apiConnections,
                        customProviders = customProviders,
                        onOpenBrokersHub = {
                            vm.clearAuthTestResult()
                            activeDrawer = ActiveDrawer.BROKERS_HUB
                        },
                        onOpenPineManager = {
                            pineOpenMode = PineStudioOpenMode.SETTINGS_HUB
                            activeDrawer = ActiveDrawer.PINE_STUDIO
                        },
                        onOpenAlertChannelsSettings = {
                            settingsInitialTab = 4
                            activeDrawer = ActiveDrawer.SETTINGS
                        },
                        onOpenAlertsManager = { activeDrawer = ActiveDrawer.ALERTS },
                        onDismiss = { activeDrawer = ActiveDrawer.NONE },
                        logBadgeCount = logBadgeCount,
                        onOpenLogFromMenu = {
                            activeDrawer = ActiveDrawer.NONE
                            showTerminalLogDialog = true
                        },
                        watchlistForSecondaryPane = watchlistForSecondaryPane,
                        onSelectWatchlistTargetPane = { watchlistForSecondaryPane = it }
                    )
                }
            }

            // Full-Screen Pine Studio v6 overlay (phone + tablet)
            AnimatedVisibility(
                visible = activeDrawer == ActiveDrawer.PINE_STUDIO,
                enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bgVoid)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Final)
                                }
                            }
                        }
                        .imePadding()
                ) {
                    DrawerSheetContent(
                        activeDrawer = ActiveDrawer.PINE_STUDIO,
                        settingsInitialTab = settingsInitialTab,
                        pineOpenMode = pineOpenMode,
                        vm = vm,
                        uiState = uiState,
                        watchlist = watchlist,
                        watchlistGroups = watchlistGroups,
                        watchlistGroupItems = watchlistGroupItems,
                        pineScripts = pineScripts,
                        alertRules = alertRules,
                        alertEvents = alertEvents,
                        apiConnections = apiConnections,
                        customProviders = customProviders,
                        onOpenBrokersHub = {
                            vm.clearAuthTestResult()
                            activeDrawer = ActiveDrawer.BROKERS_HUB
                        },
                        onOpenPineManager = {
                            pineOpenMode = PineStudioOpenMode.SETTINGS_HUB
                            activeDrawer = ActiveDrawer.PINE_STUDIO
                        },
                        onDismiss = { activeDrawer = ActiveDrawer.NONE }
                    )
                }
            }

            // Full-Screen Settings & Customization overlay (phone + tablet)
            AnimatedVisibility(
                visible = activeDrawer == ActiveDrawer.SETTINGS,
                enter = slideInVertically(initialOffsetY = { it / 5 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 5 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bgVoid)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Final)
                                }
                            }
                        }
                        .imePadding()
                ) {
                    DrawerSheetContent(
                        activeDrawer = ActiveDrawer.SETTINGS,
                        settingsInitialTab = settingsInitialTab,
                        pineOpenMode = pineOpenMode,
                        vm = vm,
                        uiState = uiState,
                        watchlist = watchlist,
                        watchlistGroups = watchlistGroups,
                        watchlistGroupItems = watchlistGroupItems,
                        pineScripts = pineScripts,
                        alertRules = alertRules,
                        alertEvents = alertEvents,
                        apiConnections = apiConnections,
                        customProviders = customProviders,
                        onOpenBrokersHub = {
                            vm.clearAuthTestResult()
                            activeDrawer = ActiveDrawer.BROKERS_HUB
                        },
                        onOpenPineManager = {
                            pineOpenMode = PineStudioOpenMode.SETTINGS_HUB
                            activeDrawer = ActiveDrawer.PINE_STUDIO
                        },
                        onOpenAlertsManager = { activeDrawer = ActiveDrawer.ALERTS },
                        onDismiss = { activeDrawer = ActiveDrawer.NONE },
                        logBadgeCount = logBadgeCount,
                        onOpenLogFromMenu = {
                            activeDrawer = ActiveDrawer.NONE
                            showTerminalLogDialog = true
                        },
                        watchlistForSecondaryPane = watchlistForSecondaryPane,
                        onSelectWatchlistTargetPane = { watchlistForSecondaryPane = it }
                    )
                }
            }

            if (isImeVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsBottomHeight(WindowInsets.ime)
                        .zIndex(100f)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            }
                        }
                        .testTag("ime_bottom_touch_blocker")
                )
            }

            val editingDrawing = remember(uiState.editingDrawingNoteId, drawings) {
                drawings.firstOrNull { it.id == uiState.editingDrawingNoteId }
            }
            val editingCoordsDrawing = remember(uiState.editingDrawingCoordsId, drawings) {
                drawings.firstOrNull { it.id == uiState.editingDrawingCoordsId }
            }
            if (uiState.pendingNoteAnchor != null) {
                DrawingNoteDialog(
                    initialText = "",
                    onConfirm = { vm.confirmTextNote(it) },
                    onDismiss = { vm.dismissTextNote() }
                )
            } else if (editingDrawing != null) {
                DrawingNoteDialog(
                    initialText = editingDrawing.labelText,
                    onConfirm = { vm.confirmEditDrawingNote(it) },
                    onDismiss = { vm.dismissEditDrawingNote() }
                )
            } else if (editingCoordsDrawing != null) {
                val coordsLive by vm.liveMarketState.collectAsStateWithLifecycle()
                DrawingCoordinatesDialog(
                    drawing = editingCoordsDrawing,
                    minTick = uiState.activeSymbolMeta.minTick,
                    candles = coordsLive.visibleCandles,
                    timeframeMs = uiState.prefs.effectiveTimeframeSpec.ms,
                    maxZOrder = drawings.maxOfOrNull { it.zOrder } ?: 0,
                    onConfirm = { p1, p2, p3 -> vm.confirmEditDrawingCoords(p1, p2, p3) },
                    onConfirmFull = { pts, t1, p1, t2, p2, t3, p3, z, tfVis, styleCfg ->
                        vm.confirmEditDrawingFull(pts, t1, p1, t2, p2, t3, p3, z, tfVis, styleCfg)
                    },
                    onDismiss = { vm.dismissEditDrawingCoords() }
                )
            } else if (showDrawingObjectsDialog) {
                val objLive by vm.liveMarketState.collectAsStateWithLifecycle()
                DrawingObjectsListDialog(
                    drawings = drawings,
                    selectedDrawingId = uiState.selectedDrawingId,
                    minTick = uiState.activeSymbolMeta.minTick,
                    hideAllDrawings = uiState.prefs.hideAllDrawings,
                    lockAllDrawings = uiState.prefs.lockAllDrawings,
                    onToggleHideAll = { vm.toggleHideAllDrawings() },
                    onToggleLockAll = { vm.toggleLockAllDrawings() },
                    onSelect = { id -> vm.selectDrawing(id) },
                    onJumpToDrawing = { id -> vm.jumpToDrawing(id) },
                    onEditLabel = { id -> vm.requestEditDrawingNote(id) },
                    onToggleLock = { id -> vm.toggleDrawingLockById(id) },
                    onDelete = { id -> vm.deleteDrawingById(id) },
                    onMoveZOrder = { id, delta -> vm.updateDrawingZOrder(id, delta) },
                    indicators = objLive.indicatorModels,
                    hiddenIndicatorIds = uiState.hiddenIndicatorIds,
                    subpaneOrder = uiState.subpaneOrder,
                    onToggleDrawingVisibility = { id -> vm.toggleDrawingVisibilityById(id) },
                    onToggleIndicatorVisibility = { id -> vm.toggleIndicatorVisibility(id) },
                    onMoveSubpaneIndicator = { id, delta -> vm.moveSubpaneIndicator(id, delta) },
                    onOpenIndicatorSettings = { scriptId ->
                        showDrawingObjectsDialog = false
                        vm.selectStudioScript(scriptId)
                        pineOpenMode = PineStudioOpenMode.INPUTS_ONLY
                        activeDrawer = ActiveDrawer.PINE_STUDIO
                    },
                    onRemoveIndicator = { id -> vm.removeIndicatorFromChart(id) },
                    onExportSymbolDrawings = { vm.exportCurrentSymbolDrawingsToJson() },
                    onImportSymbolDrawings = { json -> vm.importCurrentSymbolDrawingsFromJson(json) },
                    onNotifyMessage = { msg -> vm.showToast(msg) },
                    onDismiss = { showDrawingObjectsDialog = false }
                )
            } else if (showDrawingTemplatesDialog && selectedDrawing != null) {
                DrawingTemplatesDialog(
                    drawing = selectedDrawing,
                    customTemplatesJson = uiState.prefs.customDrawingTemplatesJson,
                    onApplyStyleConfig = { cfg -> vm.applyStyleConfigToSelectedDrawing(cfg) },
                    onApplyTemplate = { tpl -> vm.applyDrawingTemplateToSelected(tpl) },
                    onSaveTemplate = { name -> vm.saveSelectedDrawingAsTemplate(name) },
                    onDeleteTemplate = { id -> vm.deleteDrawingTemplate(id) },
                    onDismiss = { showDrawingTemplatesDialog = false },
                    onSaveDefaultPosColors = { p, l, e -> vm.setDefaultPositionColors(p, l, e) }
                )
            }

            if (showTerminalLogDialog) {
                val logLive by vm.liveMarketState.collectAsStateWithLifecycle()
                TerminalLogDialog(
                    indicatorModels = logLive.indicatorModels,
                    alertEvents = alertEvents,
                    onClearAlertEvents = { vm.clearAlertEvents() },
                    onNotifyMessage = { vm.showToast(it) },
                    onDismiss = { showTerminalLogDialog = false }
                )
            }
            if (showChartBoxConfigDialog) {
                ChartBoxConfigDialog(
                    chartType = uiState.prefs.chartType,
                    initialConfig = uiState.prefs.chartBoxConfig,
                    onApply = { cfg ->
                        vm.setChartBoxConfig(cfg)
                        showChartBoxConfigDialog = false
                    },
                    onDismiss = { showChartBoxConfigDialog = false }
                )
            }

            val selectedClosePos = openPositionsState.selectedClosePositionId?.let { selId ->
                openPositionsState.positions.firstOrNull { it.id == selId }
            }
            if (selectedClosePos != null) {
                val closeLive by vm.liveMarketState.collectAsStateWithLifecycle()
                OpenPositionCloseSheet(
                    position = selectedClosePos,
                    liveMarkPrice = closeLive.fullCandles.lastOrNull()?.close,
                    minTick = uiState.activeSymbolMeta.minTick,
                    isActionInProgress = openPositionsState.isActionInProgress,
                    lastError = openPositionsState.lastError,
                    onDismiss = { vm.dismissClosePositionSheet() },
                    onConfirmClose = { size, isFull ->
                        vm.closeOpenPosition(selectedClosePos, size, isFull)
                    },
                    onMoveSlToBreakEven = {
                        vm.movePositionSlToBreakEven(selectedClosePos, closeLive.fullCandles.lastOrNull()?.close)
                    }
                )
            }

            if (activeDrawer == ActiveDrawer.NONE && !uiState.isZenMode) {
                AppUpdateBanner(
                    updateState = updateState,
                    dismissedTag = updateDismissedTag,
                    onOpenDetails = { AppUpdateController.openDialog() },
                    onDismiss = { AppUpdateController.dismissBannerForCurrentRelease() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp)
                        .zIndex(20f)
                )
            }

            if (useFloatingLandscapeNavPill && showBottomChrome) {
                val pillBottomPad = when {
                    activeDrawer != ActiveDrawer.NONE -> 12.dp
                    maxWidth >= 560.dp -> 1.dp
                    else -> 54.dp
                }
                FloatingLandscapeNavPill(
                    activeDrawer = activeDrawer,
                    onSelectMarkets = {
                        if (activeDrawer == ActiveDrawer.MARKETS) {
                            activeDrawer = ActiveDrawer.NONE
                        } else {
                            watchlistForSecondaryPane = false
                            activeDrawer = ActiveDrawer.MARKETS
                            vm.refreshWatchlistTickers(false)
                        }
                    },
                    onSelectChart = { activeDrawer = ActiveDrawer.NONE },
                    onSelectMenu = {
                        if (activeDrawer == ActiveDrawer.SETTINGS) {
                            activeDrawer = ActiveDrawer.NONE
                        } else {
                            settingsInitialTab = 0
                            activeDrawer = ActiveDrawer.SETTINGS
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = pillBottomPad)
                        .zIndex(18f)
                )
            }

            if (useFloatingLandscapeNavPill && showBottomChrome) {
                val pillBottomPad = when {
                    activeDrawer != ActiveDrawer.NONE -> 12.dp
                    maxWidth >= 560.dp -> 1.dp
                    else -> 54.dp
                }
                FloatingLandscapeNavPill(
                    activeDrawer = activeDrawer,
                    onSelectMarkets = {
                        if (activeDrawer == ActiveDrawer.MARKETS) {
                            activeDrawer = ActiveDrawer.NONE
                        } else {
                            watchlistForSecondaryPane = false
                            activeDrawer = ActiveDrawer.MARKETS
                            vm.refreshWatchlistTickers(false)
                        }
                    },
                    onSelectChart = { activeDrawer = ActiveDrawer.NONE },
                    onSelectMenu = {
                        if (activeDrawer == ActiveDrawer.SETTINGS) {
                            activeDrawer = ActiveDrawer.NONE
                        } else {
                            settingsInitialTab = 0
                            activeDrawer = ActiveDrawer.SETTINGS
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = pillBottomPad)
                        .zIndex(18f)
                )
            }

            if (showUpdateDialog) {
                AppUpdateDialog(
                    updateState = updateState,
                    onStartDownload = { release -> AppUpdateController.startDownload(context, release) },
                    onCancelDownload = { AppUpdateController.cancelDownload() },
                    onInstallApk = { release, file -> AppUpdateController.installApk(context, release, file) },
                    onOpenPermissionSettings = { AppUpdateController.openInstallUnknownAppsSettings(context) },
                    onOpenInGitHub = { url -> AppUpdateController.openReleaseInBrowser(context, url) },
                    onDismiss = { AppUpdateController.closeDialog() }
                )
            }
        }
    }
}

@Composable
private fun ChartViewportSection(
    vm: TerminalViewModel,
    uiState: TerminalUiState,
    hasSubpaneModel: Boolean,
    chartAppearance: ChartAppearanceConfig,
    drawablesSnapshotLayer: GraphicsLayer,
    isCapturingSnapshot: Boolean,
    drawings: List<ChartDrawingEntity>,
    secondaryDrawings: List<ChartDrawingEntity> = emptyList(),
    selectedDrawing: ChartDrawingEntity?,
    activeMarketAlerts: List<AlertRuleEntity>,
    activeMarketIndicatorAlerts: List<AlertRuleEntity>,
    activeMarketDrawingAlerts: List<AlertRuleEntity> = emptyList(),
    pineScripts: List<PineScriptEntity>,
    drawingToolbarExpanded: Boolean,
    onToggleDrawingToolbarExpanded: () -> Unit,
    onSetDrawingToolbarExpanded: (Boolean) -> Unit,
    sideDrawerOpen: Boolean,
    sideDrawerTab: Int,
    onSelectSideDrawerTab: (Int) -> Unit,
    onToggleSideDrawer: () -> Unit,
    onOpenSideDrawer: () -> Unit,
    onOpenPineStudio: () -> Unit,
    onOpenDrawingObjectsList: () -> Unit,
    onOpenDrawingTemplates: () -> Unit = {},
    onOpenAlerts: () -> Unit = {},
    openGoToDateRequestTick: Int = 0,
    toggleRulerRequestTick: Int = 0,
    onRulerActiveChanged: (Boolean) -> Unit = {},
    toggleLaserRequestTick: Int = 0,
    onLaserActiveChanged: (Boolean) -> Unit = {},
    onOpenWatchlistForPane: (isSecondary: Boolean) -> Unit = {},
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val clipboardManager = LocalClipboardManager.current
    val viewportSnapshotState = vm.viewportState.collectAsStateWithLifecycle()
    val liveState by vm.liveMarketState.collectAsStateWithLifecycle()
    val openPositionsState by vm.openPositionsState.collectAsStateWithLifecycle()

    val pineErrorPairs = remember(liveState.indicatorModels) {
        liveState.indicatorModels.flatMap { model ->
            model.diagnostics
                .filter { it.severity == DiagnosticSeverity.ERROR }
                .map { diag -> "${model.scriptTitle} [L${diag.line}]: ${diag.message}" }
        }
    }
    val pineErrorText = remember(pineErrorPairs) {
        pineErrorPairs.joinToString(separator = "\n")
    }
    var dismissedErrorSignature by remember { mutableStateOf<String?>(null) }
    var drawingDraftStep by remember { mutableIntStateOf(1) }

    val latestSideDrawerOpen by rememberUpdatedState(sideDrawerOpen)
    val latestOnSelectSideDrawerTab by rememberUpdatedState(onSelectSideDrawerTab)
    val latestOnToggleSideDrawer by rememberUpdatedState(onToggleSideDrawer)
    val latestOnOpenPineStudio by rememberUpdatedState(onOpenPineStudio)

    val onViewportChangeCb = remember(vm) { { vp: ChartViewportState -> vm.updateViewport(vp) } }
    val onSubpaneFractionCommittedCb = remember(vm) { { f: Float -> vm.setSubpaneHeightFraction(f) } }
    val onLoadMoreHistoryCb = remember(vm) { { vm.loadOlderHistoryIfNeeded() } }
    val onReplayBarPickedCb = remember(vm) { { idx: Int -> vm.setReplayCutIndex(idx) } }
    val onCancelReplayPickCb = remember(vm) { { vm.exitReplay() } }
    val onSelectDrawingCb = remember(vm) { { id: String? -> vm.selectDrawing(id) } }
    val onDrawingCreatedCb = remember(vm) { { d: DrawingAnchorDragState -> vm.onDrawingCreated(d) } }
    val onDrawingUpdatedCb = remember(vm) {
        { id: String, t1: Long, p1: Double, t2: Long, p2: Double, p3: Double ->
            vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3)
        }
    }
    val onDrawingAnchors3UpdateCb = remember(vm) {
        { id: String, t1: Long, p1: Double, t2: Long, p2: Double, t3: Long, p3: Double ->
            vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3, t3)
        }
    }
    val onDrawingPointsUpdateCb = remember(vm) {
        { id: String, t1: Long, p1: Double, t2: Long, p2: Double, t3: Long, p3: Double, ptsJson: String ->
            vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3, t3, ptsJson)
        }
    }
    val onDraftStepChangedCb = remember { { step: Int -> drawingDraftStep = step } }
    val onMovePriceAlertCb = remember(vm) { { ruleId: Long, newPrice: Double -> vm.updateAlertRulePrice(ruleId, newPrice) } }
    val onDeleteAlertCb = remember(vm) { { rule: AlertRuleEntity -> vm.deleteAlertRule(rule.id) } }
    val onCreateAlertAtPriceCb = remember(vm) { { p: Double -> vm.addQuickPriceAlertAt(p) } }
    val onCreateAlertAtPriceWithConditionCb = remember(vm) {
        { cond: String, p: Double, msg: String? -> vm.addQuickPriceAlertAt(p, cond, msg) }
    }
    val onCreateIndicatorAlertCb = remember(vm) {
        { sid: String, title: String, cond: String, thresh: Double?, msg: String? ->
            vm.addIndicatorAlert(sid, title, cond, thresh, msg)
        }
    }
    val onToggleIndicatorVisibilityCb = remember(vm) { { id: String -> vm.toggleIndicatorVisibility(id) } }
    val onMoveSubpaneIndicatorCb = remember(vm) { { id: String, delta: Int -> vm.moveSubpaneIndicator(id, delta) } }
    val onOpenIndicatorSettingsCb = remember(vm) {
        { scriptId: String ->
            vm.selectStudioScript(scriptId)
            latestOnOpenPineStudio()
        }
    }
    val onRemoveIndicatorCb = remember(vm) { { id: String -> vm.removeIndicatorFromChart(id) } }
    val onOpenIndicatorsDrawerCb = remember {
        {
            latestOnSelectSideDrawerTab(1)
            if (!latestSideDrawerOpen) latestOnToggleSideDrawer()
        }
    }

    val primarySymbolLabel = remember(
        uiState.prefs.multiChartEnabled,
        strings.multiChartPanePrimary,
        uiState.activeSymbolMeta.displayName
    ) {
        if (uiState.prefs.multiChartEnabled) {
            "${strings.multiChartPanePrimary}: ${uiState.activeSymbolMeta.displayName}"
        } else {
            uiState.activeSymbolMeta.displayName
        }
    }

    Column(modifier = modifier) {
    BoxWithConstraints(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
    ) {
        val subpaneReserveDp by remember(hasSubpaneModel, maxHeight) {
            derivedStateOf {
                val vp = viewportSnapshotState.value
                if (hasSubpaneModel && vp.showSubpane) {
                    (maxHeight * vp.subpaneHeightFraction + 30.dp)
                } else {
                    32.dp
                }
            }
        }

        val density = LocalDensity.current
        var topCenterBannerHeightPx by remember { mutableIntStateOf(0) }
        var chartTopLeftHudHeightPx by remember { mutableIntStateOf(0) }
        var expandedToolbarHeightPx by remember { mutableIntStateOf(0) }
        var quickEditBarHeightPx by remember { mutableIntStateOf(0) }
        var replayControlBarHeightPx by remember { mutableIntStateOf(0) }
        val showAnyTopBanner = uiState.latestAlertBanner != null ||
            (!isCapturingSnapshot && uiState.activeDrawingTool != DrawingToolType.NONE) ||
            (!isCapturingSnapshot && pineErrorPairs.isNotEmpty() && pineErrorText != dismissedErrorSignature)
        val showQuickEditBar = !isCapturingSnapshot &&
            selectedDrawing != null &&
            !uiState.prefs.hideAllDrawings &&
            uiState.activeDrawingTool == DrawingToolType.NONE
        val showReplayControlBar = !isCapturingSnapshot &&
            uiState.replay.isActive &&
            !uiState.replay.isPickingCut
        LaunchedEffect(showAnyTopBanner) {
            if (!showAnyTopBanner) topCenterBannerHeightPx = 0
        }
        LaunchedEffect(drawingToolbarExpanded, uiState.replay.isActive, uiState.replay.isPickingCut, isCapturingSnapshot) {
            if (!drawingToolbarExpanded || uiState.replay.isActive || uiState.replay.isPickingCut || isCapturingSnapshot) {
                expandedToolbarHeightPx = 0
            }
        }
        LaunchedEffect(showQuickEditBar) {
            if (!showQuickEditBar) quickEditBarHeightPx = 0
        }
        LaunchedEffect(showReplayControlBar) {
            if (!showReplayControlBar) replayControlBarHeightPx = 0
        }
        val mainTopBannerClearanceDp = maxOf(
            8.dp,
            if (uiState.isZenMode) 50.dp else 8.dp,
            if (chartTopLeftHudHeightPx > 0) with(density) { chartTopLeftHudHeightPx.toDp() } + 12.dp else 8.dp
        )
        val topOverlayClearanceDp = if (topCenterBannerHeightPx > 0) {
            mainTopBannerClearanceDp + with(density) { topCenterBannerHeightPx.toDp() } + 4.dp
        } else {
            0.dp
        }
        val expandedToolbarHeightDp = if (drawingToolbarExpanded && expandedToolbarHeightPx > 0) {
            with(density) { expandedToolbarHeightPx.toDp() }
        } else 0.dp
        val quickEditBottomDp = if (drawingToolbarExpanded) {
            subpaneReserveDp + maxOf(142.dp, expandedToolbarHeightDp + 12.dp)
        } else {
            subpaneReserveDp + 8.dp
        }
        val externalBottomOverlayHeightDp = maxOf(
            expandedToolbarHeightDp,
            if (showQuickEditBar && quickEditBarHeightPx > 0) {
                val qDp = with(density) { quickEditBarHeightPx.toDp() }
                (quickEditBottomDp - subpaneReserveDp) + qDp
            } else 0.dp,
            if (showReplayControlBar && replayControlBarHeightPx > 0) {
                with(density) { replayControlBarHeightPx.toDp() } + 4.dp
            } else 0.dp
        )
        val hasExternalBottomOverlayBar = drawingToolbarExpanded ||
            showQuickEditBar ||
            showReplayControlBar

        PrimaryChartCanvasSlot(
            candles = liveState.visibleCandles,
            indicators = liveState.indicatorModels,
            minTick = uiState.activeSymbolMeta.minTick,
            renderedTimeframe = liveState.renderedTimeframe,
            targetTimeframe = uiState.prefs.activeTimeframe,
            renderedTimeframeMs = liveState.renderedTimeframeMs,
            renderedTimeframeLabel = liveState.renderedTimeframeCode,
            targetTimeframeLabel = uiState.prefs.effectiveTimeframeSpec.label,
            isSwitchingTimeframe = liveState.isSwitchingTimeframe,
            viewportSnapshotState = viewportSnapshotState,
            onViewportChange = onViewportChangeCb,
            onSubpaneFractionCommitted = onSubpaneFractionCommittedCb,
            onLoadMoreHistory = onLoadMoreHistoryCb,
            isReplayPickingCut = uiState.replay.isPickingCut,
            onReplayBarPicked = onReplayBarPickedCb,
            onCancelReplayPick = onCancelReplayPickCb,
            appearance = chartAppearance,
            drawings = drawings,
            activeDrawingTool = uiState.activeDrawingTool,
            drawingColorHex = uiState.prefs.drawingColorHex,
            drawingStrokeWidth = uiState.prefs.drawingStrokeWidth,
            drawingLineStyle = uiState.drawingLineStyle,
            selectedDrawingId = uiState.selectedDrawingId,
            onSelectDrawing = onSelectDrawingCb,
            onDrawingCreated = onDrawingCreatedCb,
            onDrawingUpdated = onDrawingUpdatedCb,
            onDrawingAnchors3Update = onDrawingAnchors3UpdateCb,
            onDrawingPointsUpdate = onDrawingPointsUpdateCb,
            directDrawMode = uiState.prefs.directDrawMode,
            angleSnapEnabled = uiState.prefs.drawingAngleSnap,
            onDraftStepChanged = onDraftStepChangedCb,
            priceAlerts = activeMarketAlerts,
            indicatorAlerts = activeMarketIndicatorAlerts,
            drawingAlerts = activeMarketDrawingAlerts,
            onMovePriceAlert = onMovePriceAlertCb,
            onDeleteAlert = onDeleteAlertCb,
            onCreateAlertAtPrice = onCreateAlertAtPriceCb,
            onCreateAlertAtPriceWithCondition = onCreateAlertAtPriceWithConditionCb,
            onCreateIndicatorAlert = onCreateIndicatorAlertCb,
            hiddenIndicatorIds = uiState.hiddenIndicatorIds,
            subpaneOrder = uiState.subpaneOrder,
            onToggleIndicatorVisibility = onToggleIndicatorVisibilityCb,
            onMoveSubpaneIndicator = onMoveSubpaneIndicatorCb,
            onOpenIndicatorSettings = onOpenIndicatorSettingsCb,
            onRemoveIndicator = onRemoveIndicatorCb,
            onOpenIndicatorsDrawer = onOpenIndicatorsDrawerCb,
            chartType = uiState.prefs.chartType,
            chartBoxConfig = uiState.prefs.chartBoxConfig,
            isCapturingSnapshot = isCapturingSnapshot,
            symbolLabel = primarySymbolLabel,
            hideAllDrawings = uiState.prefs.hideAllDrawings,
            lockAllDrawings = uiState.prefs.lockAllDrawings,
            openGoToDateRequestTick = openGoToDateRequestTick,
            toggleRulerRequestTick = toggleRulerRequestTick,
            onRulerActiveChanged = onRulerActiveChanged,
            toggleLaserRequestTick = toggleLaserRequestTick,
            onLaserActiveChanged = onLaserActiveChanged,
            isZenMode = uiState.isZenMode,
            topOverlayClearanceDp = topOverlayClearanceDp,
            hasExternalBottomOverlayBar = hasExternalBottomOverlayBar,
            externalBottomOverlayHeightDp = externalBottomOverlayHeightDp,
            onTopLeftHudHeightChange = { chartTopLeftHudHeightPx = it },
            onVisibleViewportInfoChanged = { range, minP, maxP ->
                vm.updateVisibleScreenViewport(range, minP, maxP)
            },
            openPositions = openPositionsState.positions,
            showOpenPositions = openPositionsState.showOnChart,
            onOpenPositionCloseSheet = { posId -> vm.requestOpenClosePositionSheet(posId) },
            onCommitPositionStopLoss = { pos, newPrice -> vm.updatePositionStopLoss(pos, newPrice) },
            onCommitPositionTakeProfit = { pos, tpOrderId, newPrice -> vm.updatePositionTakeProfit(pos, tpOrderId, newPrice) },
            drawablesSnapshotLayer = drawablesSnapshotLayer
        )

        if (!isCapturingSnapshot) {
        if (!uiState.replay.isActive && !uiState.replay.isPickingCut) {
            if (drawingToolbarExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                var movedTooFar = false
                                val slop = viewConfiguration.touchSlop
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { change ->
                                        if ((change.position - down.position).getDistance() > slop) {
                                            movedTooFar = true
                                        }
                                        change.consume()
                                    }
                                    if (event.changes.all { !it.pressed }) {
                                        if (!movedTooFar) onSetDrawingToolbarExpanded(false)
                                        break
                                    }
                                }
                            }
                        }
                        .testTag("drawing_toolbar_scrim")
                )
            }
            ChartDrawingToolbarOverlay(
            isExpanded = drawingToolbarExpanded,
            activeTool = uiState.activeDrawingTool,
            favoriteToolNames = uiState.prefs.favoriteDrawingTools,
            drawingColorHex = uiState.prefs.drawingColorHex,
            drawingLineStyle = uiState.drawingLineStyle,
            selectedDrawingId = uiState.selectedDrawingId,
            drawingCount = drawings.size,
            canUndo = uiState.canUndoDrawing,
            canRedo = uiState.canRedoDrawing,
            continuousMode = uiState.continuousDrawingMode,
            magnetEnabled = uiState.prefs.crosshairMagnet,
            hideAllDrawings = uiState.prefs.hideAllDrawings,
            lockAllDrawings = uiState.prefs.lockAllDrawings,
            onToggleExpanded = onToggleDrawingToolbarExpanded,
            onSelectTool = {
                vm.setDrawingTool(it)
                if (it != DrawingToolType.NONE) {
                    onSetDrawingToolbarExpanded(false)
                }
            },
            onSelectColor = { vm.setDrawingColor(it) },
            onCycleLineStyle = { vm.cycleDrawingLineStyle() },
            onUndo = { vm.undoDrawing() },
            onRedo = { vm.redoDrawing() },
            onToggleContinuousMode = { vm.toggleContinuousDrawingMode() },
            onToggleMagnet = { vm.setCrosshairMagnet(!uiState.prefs.crosshairMagnet) },
            onToggleHideAll = { vm.toggleHideAllDrawings() },
            onToggleLockAll = { vm.toggleLockAllDrawings() },
            onDeleteSelected = { vm.deleteSelectedDrawing() },
            onClearAll = { vm.clearMarketDrawings() },
            onOpenSideDrawer = onOpenSideDrawer,
            onOpenObjectsList = onOpenDrawingObjectsList,
            showCollapsedTogglePill = false,
            recentToolNames = uiState.recentDrawingTools,
            drawingStrokeWidth = uiState.prefs.drawingStrokeWidth,
            directDrawMode = uiState.prefs.directDrawMode,
            angleSnapEnabled = uiState.prefs.drawingAngleSnap,
            onCycleStrokeWidth = { vm.cycleDrawingStrokeWidth() },
            onToggleDirectDrawMode = { vm.toggleDirectDrawMode() },
            onToggleAngleSnap = { vm.toggleDrawingAngleSnap() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = 8.dp,
                    end = 74.dp,
                    bottom = subpaneReserveDp + 6.dp
                )
                .onSizeChanged {
                    expandedToolbarHeightPx = if (drawingToolbarExpanded) it.height else 0
                }
        )
        }

        val showDrawingRail = uiState.prefs.showFloatingDrawingRail &&
            !uiState.replay.isPickingCut &&
            !uiState.isZenMode
        if (showDrawingRail) {
            val railVisibility by animateFloatAsState(
                targetValue = if (sideDrawerOpen) 0f else 1f,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                label = "floating_rail_vis"
            )
            val railTopPadDp = if (isLandscape) 42.dp else 68.dp
            val railBottomPadDp = subpaneReserveDp + if (isLandscape) 8.dp else 52.dp
            val maxRailDragX = with(density) { (this@BoxWithConstraints.maxWidth - 76.dp).roundToPx() }.coerceAtLeast(80)
            val maxRailDragY = with(density) { (this@BoxWithConstraints.maxHeight - subpaneReserveDp - (if (isLandscape) 56.dp else 140.dp)).roundToPx() }.coerceAtLeast(80)
            val minRailDragY = with(density) { (-32.dp).roundToPx() }
            val containerRailWidthPx = with(density) { (this@BoxWithConstraints.maxWidth - 12.dp).roundToPx() }.coerceAtLeast(80)
            val containerRailHeightPx = with(density) { (this@BoxWithConstraints.maxHeight - railTopPadDp - railBottomPadDp).roundToPx() }.coerceAtLeast(80)
            FloatingFavoriteDrawingRail(
                activeTool = uiState.activeDrawingTool,
                favoriteToolNames = uiState.prefs.favoriteDrawingTools,
                recentToolNames = uiState.recentDrawingTools,
                directDrawMode = uiState.prefs.directDrawMode,
                magnetEnabled = uiState.prefs.crosshairMagnet,
                angleSnapEnabled = uiState.prefs.drawingAngleSnap,
                continuousMode = uiState.continuousDrawingMode,
                lockAllDrawings = uiState.prefs.lockAllDrawings,
                hideAllDrawings = uiState.prefs.hideAllDrawings,
                onSelectTool = { tool ->
                    vm.setDrawingTool(tool)
                    onSetDrawingToolbarExpanded(false)
                },
                onToggleDirectDrawMode = { vm.toggleDirectDrawMode() },
                onToggleMagnet = { vm.setCrosshairMagnet(!uiState.prefs.crosshairMagnet) },
                onToggleAngleSnap = { vm.toggleDrawingAngleSnap() },
                onToggleContinuousMode = { vm.toggleContinuousDrawingMode() },
                onToggleLockAll = { vm.toggleLockAllDrawings() },
                onToggleHideAll = { vm.toggleHideAllDrawings() },
                onOpenAllTools = {
                    onSelectSideDrawerTab(0)
                    onOpenSideDrawer()
                },
                selectedDrawingId = uiState.selectedDrawingId,
                onDeleteSelected = { vm.deleteSelectedDrawing() },
                onTrashAction = {
                    if (uiState.selectedDrawingId != null) vm.deleteSelectedDrawing()
                    else vm.clearMarketDrawings()
                },
                onClearAll = { vm.clearMarketDrawings() },
                initialCollapsed = true,
                autoExpandKey = false,
                isHorizontal = uiState.prefs.floatingRailHorizontal,
                savedOffset = IntOffset(uiState.prefs.floatingRailOffsetX, uiState.prefs.floatingRailOffsetY),
                minDragX = 0,
                maxDragX = maxRailDragX,
                minDragY = minRailDragY,
                maxDragY = maxRailDragY,
                containerWidthPx = containerRailWidthPx,
                containerHeightPx = containerRailHeightPx,
                onOrientationChange = { horizontal -> vm.setFloatingRailHorizontal(horizontal) },
                onOffsetCommitted = { off -> vm.setFloatingRailOffset(off.x, off.y) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = 6.dp,
                        top = railTopPadDp,
                        bottom = railBottomPadDp
                    )
                    .graphicsLayer {
                        alpha = railVisibility
                        translationX = -22f * (1f - railVisibility)
                    }
            )
        }

        if (selectedDrawing != null && !uiState.prefs.hideAllDrawings && uiState.activeDrawingTool == DrawingToolType.NONE) {
            DrawingQuickEditBar(
                drawing = selectedDrawing,
                minTick = uiState.activeSymbolMeta.minTick,
                globalLocked = uiState.prefs.lockAllDrawings,
                onChangeColor = { vm.updateSelectedDrawingColor(it) },
                onCycleLineStyle = { vm.cycleSelectedDrawingLineStyle() },
                onCycleStrokeWidth = { vm.cycleSelectedDrawingStrokeWidth() },
                onEditLabel = { vm.requestEditDrawingNote(selectedDrawing.id) },
                onEditCoords = { vm.requestEditDrawingCoords(selectedDrawing.id) },
                onToggleLock = { vm.toggleSelectedDrawingLock() },
                onDuplicate = { vm.duplicateSelectedDrawing() },
                onDelete = { vm.deleteSelectedDrawing() },
                onDismissSelection = { vm.selectDrawing(null) },
                onNudge = { dBars, dTicks -> vm.nudgeSelectedDrawing(dBars, dTicks) },
                onCreateAlertAtDrawing = { p -> vm.addQuickPriceAlertAt(p) },
                onToggleHidden = { vm.toggleDrawingVisibilityById(selectedDrawing.id) },
                onCreateDrawingAlert = { vm.addDrawingAlert(selectedDrawing) },
                onCreateTargetAlert = { cond, p -> vm.addQuickPriceAlertAt(p, cond) },
                onCycleRiskPercent = { vm.cycleSelectedDrawingRiskPercent() },
                onToggleExtendRight = { vm.toggleSelectedDrawingExtendRight() },
                onToggleTimeframeScope = { vm.toggleSelectedDrawingTimeframeScope() },
                onOpenTemplates = onOpenDrawingTemplates,
                onUpdateStyleConfig = { vm.applyStyleConfigToSelectedDrawing(it) },
                onSaveDefaultPosColors = { p, l, e -> vm.setDefaultPositionColors(p, l, e) },
                onPrimaryBarHeightChanged = { quickEditBarHeightPx = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 10.dp,
                        end = 72.dp,
                        bottom = quickEditBottomDp
                    )
            )
        }

        if (showAnyTopBanner) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = mainTopBannerClearanceDp, start = 12.dp, end = 68.dp)
                    .onSizeChanged { topCenterBannerHeightPx = it.height }
            ) {
                uiState.latestAlertBanner?.let { ev ->
                    Surface(
                        color = palette.accent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .testTag("alert_triggered_banner")
                            .clickable {
                                vm.dismissAlertBanner()
                                onOpenAlerts()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(iconPack.alerts, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${ev.symbol}: ${ev.title} — ${ev.message}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = iconPack.close,
                                contentDescription = "Dismiss",
                                tint = palette.onAccent,
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("alert_banner_dismiss_button")
                                    .clickable { vm.dismissAlertBanner() }
                                    .padding(2.dp)
                            )
                        }
                    }
                }

                if (uiState.activeDrawingTool != DrawingToolType.NONE) {
                    DrawingPlacementBanner(
                        activeTool = uiState.activeDrawingTool,
                        magnetEnabled = uiState.prefs.crosshairMagnet,
                        continuousMode = uiState.continuousDrawingMode,
                        draftStep = drawingDraftStep,
                        directDrawMode = uiState.prefs.directDrawMode,
                        angleSnapEnabled = uiState.prefs.drawingAngleSnap,
                        onToggleMagnet = { vm.setCrosshairMagnet(!uiState.prefs.crosshairMagnet) },
                        magnetMode = uiState.prefs.resolvedMagnetMode,
                        onCycleMagnetMode = { vm.cycleMagnetMode() },
                        onToggleContinuous = { vm.toggleContinuousDrawingMode() },
                        onToggleDirectDrawMode = { vm.toggleDirectDrawMode() },
                        onToggleAngleSnap = { vm.toggleDrawingAngleSnap() },
                        onCancel = { vm.setDrawingTool(DrawingToolType.NONE) }
                    )
                }

                if (pineErrorPairs.isNotEmpty() && pineErrorText != dismissedErrorSignature) {
                    Surface(
                        color = palette.cardElevated.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .testTag("pine_runtime_error_banner")
                            .border(1.dp, palette.bear, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = palette.bear,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = pineErrorPairs.first() + if (pineErrorPairs.size > 1) " (+${pineErrorPairs.size - 1})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = palette.bear.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .testTag("copy_pine_error_button")
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(pineErrorText))
                                        vm.showToast(strings.pineErrorCopiedMsg)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        iconPack.copy,
                                        contentDescription = strings.pineErrorCopyBtn,
                                        tint = palette.bear,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.pineErrorCopyBtn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.bear,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                iconPack.close,
                                contentDescription = "Dismiss",
                                tint = palette.textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { dismissedErrorSignature = pineErrorText }
                                    .padding(2.dp)
                            )
                        }
                    }
                }
            }
        }

        if (sideDrawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            var movedTooFar = false
                            val slop = viewConfiguration.touchSlop
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if ((change.position - down.position).getDistance() > slop) {
                                        movedTooFar = true
                                    }
                                    change.consume()
                                }
                                if (event.changes.all { !it.pressed }) {
                                    if (!movedTooFar) onToggleSideDrawer()
                                    break
                                }
                            }
                        }
                    }
                    .testTag("side_drawer_scrim")
            )
        }

        ChartSideDrawer(
            isOpen = sideDrawerOpen,
            activeTool = uiState.activeDrawingTool,
            favoriteDrawingTools = uiState.prefs.favoriteDrawingTools,
            favoriteIndicatorIds = uiState.prefs.favoriteIndicatorIds,
            pineScripts = pineScripts,
            onToggleOpen = onToggleSideDrawer,
            onSelectDrawingTool = {
                vm.setDrawingTool(it)
                onSetDrawingToolbarExpanded(false)
            },
            onToggleFavoriteDrawingTool = { vm.toggleFavoriteDrawingTool(it) },
            onToggleCatalogIndicator = { vm.toggleCatalogIndicator(it) },
            onToggleFavoriteIndicator = { vm.toggleFavoriteIndicator(it) },
            onOpenIndicatorSettings = { scriptId ->
                vm.selectStudioScript(scriptId)
                onOpenPineStudio()
            },
            onToggleUserScriptActive = { vm.toggleScriptActive(it) },
            selectedTab = sideDrawerTab,
            onSelectTab = onSelectSideDrawerTab,
            showEdgeToggleTab = !uiState.prefs.showFloatingDrawingRail,
            recentDrawingTools = uiState.recentDrawingTools,
            customIndicatorTemplatesJson = uiState.prefs.customIndicatorTemplatesJson,
            onApplyIndicatorTemplate = { vm.applyIndicatorTemplate(it) },
            onSaveIndicatorTemplate = { vm.saveActiveIndicatorsAsTemplate(it) },
            onDeleteIndicatorTemplate = { vm.deleteIndicatorTemplate(it) },
            onExportIndicatorTemplates = { vm.exportIndicatorTemplatesToJson() },
            onImportIndicatorTemplates = { json -> vm.importIndicatorTemplatesFromJson(json) },
            onNotifyMessage = { msg -> vm.showToast(msg) },
            modifier = Modifier.align(Alignment.CenterStart)
        )

        if (uiState.isZenMode) {
            val zenPrice = liveState.visibleCandles.lastOrNull()?.close?.let {
                PineTechnicalLib.formatPrice(it, uiState.activeSymbolMeta.minTick)
            }
            Surface(
                color = palette.surface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 66.dp)
                    .heightIn(min = 36.dp)
                    .testTag("exit_zen_mode_button")
                    .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable { vm.setZenMode(false) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (zenPrice != null) {
                            "${uiState.activeSymbolMeta.displayName} · ${uiState.prefs.effectiveTimeframeSpec.label} · $zenPrice"
                        } else {
                            "${uiState.activeSymbolMeta.displayName} · ${uiState.prefs.effectiveTimeframeSpec.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = iconPack.fullscreenExit,
                        contentDescription = strings.zenModeExitDesc,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (liveState.visibleCandles.isEmpty() && liveState.streamHealth == StreamHealth.LOADING) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(34.dp))
                Spacer(Modifier.size(10.dp))
                Text(strings.loadingHistory, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }

        if (uiState.replay.isActive && !uiState.replay.isPickingCut) {
            val currentReplayBar = liveState.visibleCandles.lastOrNull()
            ReplayControlBar(
                replay = uiState.replay,
                onStepForward = { vm.stepReplayForward() },
                onTogglePlay = { vm.toggleReplayPlay() },
                onCycleSpeed = { vm.cycleReplaySpeed() },
                onExitReplay = { vm.exitReplay() },
                onStepBackward = { vm.stepReplayBackward() },
                onJumpToBar = { vm.jumpReplayToIndex(it) },
                currentBarTimeMs = currentReplayBar?.openTimeMs,
                currentBarClose = currentReplayBar?.close,
                minTick = uiState.activeSymbolMeta.minTick,
                onRePickCut = { vm.startReplayPickMode() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = subpaneReserveDp + 10.dp)
                    .onSizeChanged { replayControlBarHeightPx = it.height }
            )
        }
        } // end if (!isCapturingSnapshot) overlays
    }

    if (uiState.prefs.multiChartEnabled) {
        val secondaryViewportSnapshotState = vm.secondaryViewportState.collectAsStateWithLifecycle()
        val syncActive = uiState.prefs.syncDrawingsBySymbol
        val secondaryTimeframes = remember {
            listOf(Timeframe.M5, Timeframe.M15, Timeframe.H1, Timeframe.H4, Timeframe.D1)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border.copy(alpha = 0.7f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("multi_chart_control_bar")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("multi_chart_primary_symbol_btn")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .clickable { onOpenWatchlistForPane(false) }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "▲ ${strings.multiChartPanePrimary}: ${uiState.activeSymbolMeta.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = iconPack.chevronDown,
                    contentDescription = strings.multiChartTopLabel,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("multi_chart_swap_panes_btn")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .clickable { vm.swapMultiChartPanes() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = iconPack.swap,
                    contentDescription = strings.multiChartSwapPanesDesc,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("multi_chart_secondary_symbol_btn")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.accentDim)
                    .border(1.dp, palette.accent, RoundedCornerShape(6.dp))
                    .clickable { onOpenWatchlistForPane(true) }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "▼ ${strings.multiChartPaneSecondary}: ${uiState.secondarySymbolMeta.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = iconPack.chevronDown,
                    contentDescription = strings.multiChartBottomLabel,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("multi_chart_match_symbol_btn")
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .clickable { vm.syncSecondaryToPrimarySymbol() }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "= ${uiState.activeSymbolMeta.symbol}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            secondaryTimeframes.forEach { tf ->
                val isSelectedTf = uiState.prefs.secondaryTimeframe == tf
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("secondary_tf_${tf.code}")
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelectedTf) palette.accentDim else palette.card)
                        .border(1.dp, if (isSelectedTf) palette.accent else palette.border, RoundedCornerShape(6.dp))
                        .clickable { vm.selectSecondaryTimeframe(tf) }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = tf.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isSelectedTf) palette.accent else palette.textSecondary,
                        fontWeight = if (isSelectedTf) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("sync_drawings_symbol_toggle")
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (syncActive) palette.accentDim else palette.card)
                    .border(1.dp, if (syncActive) palette.accent else palette.border, RoundedCornerShape(6.dp))
                    .clickable { vm.setSyncDrawingsBySymbol(!syncActive) }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = strings.syncDrawingsBySymbolLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (syncActive) palette.accent else palette.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(0.82f)
                .fillMaxWidth()
                .testTag("secondary_multi_chart_container")
        ) {
            MultiPaneChartCanvas(
                candles = liveState.secondaryCandles,
                indicators = liveState.secondaryIndicatorModels,
                minTick = uiState.secondarySymbolMeta.minTick,
                timeframe = uiState.prefs.secondaryTimeframe,
                viewportSnapshotState = secondaryViewportSnapshotState,
                onViewportChange = { vm.updateSecondaryViewport(it) },
                isReplayPickingCut = false,
                onReplayBarPicked = {},
                appearance = chartAppearance,
                drawings = secondaryDrawings,
                activeDrawingTool = uiState.activeDrawingTool,
                drawingColorHex = uiState.prefs.drawingColorHex,
                drawingStrokeWidth = uiState.prefs.drawingStrokeWidth,
                drawingLineStyle = uiState.drawingLineStyle,
                selectedDrawingId = uiState.selectedDrawingId,
                onSelectDrawing = { vm.selectDrawing(it) },
                onDrawingCreated = { vm.onSecondaryDrawingCreated(it) },
                onDrawingUpdated = { id, t1, p1, t2, p2, p3 ->
                    vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3)
                },
                onDrawingAnchors3Update = { id, t1, p1, t2, p2, t3, p3 ->
                    vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3, t3)
                },
                onDrawingPointsUpdate = { id, t1, p1, t2, p2, t3, p3, ptsJson ->
                    vm.updateDrawingAnchors(id, t1, p1, t2, p2, p3, t3, ptsJson)
                },
                directDrawMode = uiState.prefs.directDrawMode,
                angleSnapEnabled = uiState.prefs.drawingAngleSnap,
                hiddenIndicatorIds = uiState.hiddenIndicatorIds,
                subpaneOrder = uiState.subpaneOrder,
                chartType = uiState.prefs.chartType,
                chartBoxConfig = uiState.prefs.chartBoxConfig,
                isCapturingSnapshot = isCapturingSnapshot,
                symbolLabel = "${strings.multiChartPaneSecondary}: ${uiState.secondarySymbolMeta.displayName}",
                hideAllDrawings = uiState.prefs.hideAllDrawings,
                lockAllDrawings = uiState.prefs.lockAllDrawings,
                showFloatingUtilityButtons = false,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("secondary_multi_chart_canvas")
            )
            if (liveState.secondaryCandles.isEmpty() && liveState.secondaryStreamHealth == StreamHealth.LOADING) {
                CircularProgressIndicator(
                    color = palette.accent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(26.dp)
                )
            }
        }
    }
    } // end ChartViewportSection Column
}

@Composable
private fun PrimaryChartCanvasSlot(
    candles: List<Candle>,
    indicators: List<IndicatorRenderModel>,
    minTick: Double,
    renderedTimeframe: Timeframe,
    targetTimeframe: Timeframe,
    isSwitchingTimeframe: Boolean,
    viewportSnapshotState: State<ChartViewportState>,
    onViewportChange: (ChartViewportState) -> Unit,
    onSubpaneFractionCommitted: (Float) -> Unit,
    onLoadMoreHistory: () -> Unit,
    isReplayPickingCut: Boolean,
    onReplayBarPicked: (Int) -> Unit,
    onCancelReplayPick: () -> Unit,
    appearance: ChartAppearanceConfig,
    drawings: List<ChartDrawingEntity>,
    activeDrawingTool: DrawingToolType,
    drawingColorHex: Long,
    drawingStrokeWidth: Float,
    drawingLineStyle: DrawingLineStyle,
    selectedDrawingId: String?,
    onSelectDrawing: (String?) -> Unit,
    onDrawingCreated: (DrawingAnchorDragState) -> Unit,
    onDrawingUpdated: (String, Long, Double, Long, Double, Double) -> Unit,
    onDrawingAnchors3Update: (String, Long, Double, Long, Double, Long, Double) -> Unit,
    onDrawingPointsUpdate: (String, Long, Double, Long, Double, Long, Double, String) -> Unit,
    directDrawMode: Boolean,
    angleSnapEnabled: Boolean,
    onDraftStepChanged: (Int) -> Unit,
    priceAlerts: List<AlertRuleEntity>,
    indicatorAlerts: List<AlertRuleEntity>,
    drawingAlerts: List<AlertRuleEntity>,
    onMovePriceAlert: (Long, Double) -> Unit,
    onDeleteAlert: (AlertRuleEntity) -> Unit,
    onCreateAlertAtPrice: (Double) -> Unit,
    onCreateAlertAtPriceWithCondition: (String, Double, String?) -> Unit,
    onCreateIndicatorAlert: (String, String, String, Double?, String?) -> Unit,
    hiddenIndicatorIds: Set<String>,
    subpaneOrder: List<String>,
    onToggleIndicatorVisibility: (String) -> Unit,
    onMoveSubpaneIndicator: (String, Int) -> Unit,
    onOpenIndicatorSettings: (String) -> Unit,
    onRemoveIndicator: (String) -> Unit,
    onOpenIndicatorsDrawer: () -> Unit,
    chartType: ChartType,
    chartBoxConfig: ChartBoxConfig,
    isCapturingSnapshot: Boolean,
    symbolLabel: String,
    hideAllDrawings: Boolean,
    lockAllDrawings: Boolean,
    openGoToDateRequestTick: Int,
    toggleRulerRequestTick: Int,
    onRulerActiveChanged: (Boolean) -> Unit = {},
    toggleLaserRequestTick: Int = 0,
    onLaserActiveChanged: (Boolean) -> Unit = {},
    isZenMode: Boolean = false,
    topOverlayClearanceDp: Dp = 0.dp,
    hasExternalBottomOverlayBar: Boolean = false,
    externalBottomOverlayHeightDp: Dp = 0.dp,
    onTopLeftHudHeightChange: (Int) -> Unit = {},
    onVisibleViewportInfoChanged: (IntRange, Double, Double) -> Unit = { _, _, _ -> },
    openPositions: List<OpenTradePosition> = emptyList(),
    showOpenPositions: Boolean = false,
    onOpenPositionCloseSheet: (String) -> Unit = {},
    onCommitPositionStopLoss: (OpenTradePosition, Double) -> Unit = { _, _ -> },
    onCommitPositionTakeProfit: (OpenTradePosition, String, Double) -> Unit = { _, _, _ -> },
    drawablesSnapshotLayer: GraphicsLayer,
    renderedTimeframeMs: Long = renderedTimeframe.ms,
    renderedTimeframeLabel: String = renderedTimeframe.label,
    targetTimeframeLabel: String = targetTimeframe.label
) {
    val palette = LocalDegenColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        MultiPaneChartCanvas(
            candles = candles,
            indicators = indicators,
            minTick = minTick,
            timeframe = renderedTimeframe,
            timeframeMsOverride = renderedTimeframeMs,
            timeframeLabelOverride = renderedTimeframeLabel,
            viewportSnapshotState = viewportSnapshotState,
            onViewportChange = onViewportChange,
            onSubpaneFractionCommitted = onSubpaneFractionCommitted,
            onLoadMoreHistory = onLoadMoreHistory,
            isReplayPickingCut = isReplayPickingCut,
            onReplayBarPicked = onReplayBarPicked,
            onCancelReplayPick = onCancelReplayPick,
            appearance = appearance,
            drawings = drawings,
            activeDrawingTool = activeDrawingTool,
            drawingColorHex = drawingColorHex,
            drawingStrokeWidth = drawingStrokeWidth,
            drawingLineStyle = drawingLineStyle,
            selectedDrawingId = selectedDrawingId,
            onSelectDrawing = onSelectDrawing,
            onDrawingCreated = onDrawingCreated,
            onDrawingUpdated = onDrawingUpdated,
            onDrawingAnchors3Update = onDrawingAnchors3Update,
            onDrawingPointsUpdate = onDrawingPointsUpdate,
            directDrawMode = directDrawMode,
            angleSnapEnabled = angleSnapEnabled,
            onDraftStepChanged = onDraftStepChanged,
            priceAlerts = priceAlerts,
            indicatorAlerts = indicatorAlerts,
            drawingAlerts = drawingAlerts,
            onMovePriceAlert = onMovePriceAlert,
            onDeleteAlert = onDeleteAlert,
            onCreateAlertAtPrice = onCreateAlertAtPrice,
            onCreateAlertAtPriceWithCondition = onCreateAlertAtPriceWithCondition,
            onCreateIndicatorAlert = onCreateIndicatorAlert,
            hiddenIndicatorIds = hiddenIndicatorIds,
            subpaneOrder = subpaneOrder,
            onToggleIndicatorVisibility = onToggleIndicatorVisibility,
            onMoveSubpaneIndicator = onMoveSubpaneIndicator,
            onOpenIndicatorSettings = onOpenIndicatorSettings,
            onRemoveIndicator = onRemoveIndicator,
            onOpenIndicatorsDrawer = onOpenIndicatorsDrawer,
            chartType = chartType,
            chartBoxConfig = chartBoxConfig,
            isCapturingSnapshot = isCapturingSnapshot,
            symbolLabel = symbolLabel,
            hideAllDrawings = hideAllDrawings,
            lockAllDrawings = lockAllDrawings,
            showFloatingUtilityButtons = false,
            openGoToDateRequestTick = openGoToDateRequestTick,
            toggleRulerRequestTick = toggleRulerRequestTick,
            onRulerActiveChanged = onRulerActiveChanged,
            toggleLaserRequestTick = toggleLaserRequestTick,
            onLaserActiveChanged = onLaserActiveChanged,
            topOverlayClearanceDp = topOverlayClearanceDp,
            hasExternalBottomOverlayBar = hasExternalBottomOverlayBar,
            externalBottomOverlayHeightDp = externalBottomOverlayHeightDp,
            isZenMode = isZenMode,
            isSwitchingTimeframe = isSwitchingTimeframe,
            onTopLeftHudHeightChange = onTopLeftHudHeightChange,
            onVisibleViewportInfoChanged = onVisibleViewportInfoChanged,
            openPositions = openPositions,
            showOpenPositions = showOpenPositions,
            onOpenPositionCloseSheet = onOpenPositionCloseSheet,
            onCommitPositionStopLoss = onCommitPositionStopLoss,
            onCommitPositionTakeProfit = onCommitPositionTakeProfit,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawablesSnapshotLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(drawablesSnapshotLayer)
                }
        )

        if (!isCapturingSnapshot && isSwitchingTimeframe && candles.isNotEmpty()) {
            Surface(
                color = palette.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (isZenMode) 50.dp else 8.dp, end = 72.dp)
                    .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .testTag("timeframe_switching_indicator")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = targetTimeframeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveEmbeddedPricePillHost(
    vm: TerminalViewModel,
    symbolMeta: com.example.model.SymbolMeta,
    isReplayActive: Boolean,
    isLoadingOlderHistory: Boolean,
    isActiveFavorite: Boolean,
    onToggleActiveFavorite: () -> Unit,
    onOpenExplorer: () -> Unit,
    onRetryStream: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveState by vm.liveMarketState.collectAsStateWithLifecycle()
    val activeTickerQuote = liveState.watchlistTickers[
        SymbolCatalogService.tickerKey(symbolMeta.providerId, symbolMeta.symbol)
    ]
    EmbeddedChartPricePill(
        symbolMeta = symbolMeta,
        candles = liveState.visibleCandles,
        streamHealth = liveState.streamHealth,
        isReplayActive = isReplayActive,
        isLoadingOlderHistory = isLoadingOlderHistory,
        activeTickerQuote = activeTickerQuote,
        isActiveFavorite = isActiveFavorite,
        onToggleActiveFavorite = onToggleActiveFavorite,
        onOpenExplorer = onOpenExplorer,
        onRetryStream = onRetryStream,
        modifier = modifier
    )
}

@Composable
private fun DrawerSheetContent(
    activeDrawer: ActiveDrawer,
    settingsInitialTab: Int = 0,
    pineOpenMode: PineStudioOpenMode,
    vm: TerminalViewModel,
    uiState: TerminalUiState,
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity> = emptyList(),
    watchlistGroupItems: List<WatchlistGroupItemEntity> = emptyList(),
    pineScripts: List<PineScriptEntity>,
    alertRules: List<AlertRuleEntity>,
    alertEvents: List<AlertEventEntity>,
    apiConnections: List<ApiConnectionEntity>,
    customProviders: List<CustomProviderEntity>,
    onOpenBrokersHub: () -> Unit,
    onOpenPineManager: () -> Unit,
    onOpenAlertChannelsSettings: () -> Unit = {},
    onOpenAlertsManager: () -> Unit = {},
    onDismiss: () -> Unit,
    logBadgeCount: Int = 0,
    onOpenLogFromMenu: () -> Unit = {},
    watchlistForSecondaryPane: Boolean = false,
    onSelectWatchlistTargetPane: (isSecondary: Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val liveState: LiveMarketState by vm.liveMarketState.collectAsStateWithLifecycle()
    val lastPrice = liveState.visibleCandles.lastOrNull()?.close
    when (activeDrawer) {
        ActiveDrawer.EXPLORE_SYMBOLS -> {
            val targetSecondary = watchlistForSecondaryPane && uiState.prefs.multiChartEnabled
            GlobalSymbolSearchSheet(
                watchlist = watchlist,
                watchlistGroups = watchlistGroups,
                customProviders = customProviders,
                apiConnections = apiConnections,
                remoteCatalog = uiState.remoteCatalogSymbols,
                tickerQuotes = liveState.watchlistTickers,
                isLoadingCatalog = uiState.isLoadingCatalog,
                isLoadingTickers = uiState.isLoadingTickers,
                hiddenProviderIds = uiState.prefs.hiddenProviderIds,
                activeProviderId = uiState.activeSymbolMeta.providerId,
                activeSymbol = uiState.activeSymbolMeta.symbol,
                onSelectMarket = { pid, sym ->
                    if (targetSecondary) vm.selectSecondaryMarket(pid, sym)
                    else vm.selectMarket(pid, sym)
                },
                onToggleFavorite = { vm.toggleFavorite(it) },
                onAddCustomSymbol = { pid, sym ->
                    vm.addCustomSymbol(pid, sym, forSecondaryPane = targetSecondary)
                },
                onSelectRemoteSymbol = {
                    vm.openRemoteSymbol(it, forSecondaryPane = targetSecondary)
                },
                onAddSymbolToGroup = { gid, pid, sym, disp, desc, cls, tick ->
                    vm.addSymbolToWatchlistGroup(gid, pid, sym, disp, desc, cls, tick)
                },
                onRefreshCatalog = { vm.refreshRemoteCatalogs(true) },
                onOpenBrokersHub = onOpenBrokersHub,
                onDismiss = onDismiss,
                onDeleteSymbol = { vm.removeWatchlistSymbol(it) },
                multiChartEnabled = uiState.prefs.multiChartEnabled,
                editingSecondaryPane = targetSecondary,
                onSelectTargetPane = onSelectWatchlistTargetPane,
                secondaryProviderId = uiState.prefs.secondaryProviderId,
                secondarySymbol = uiState.secondarySymbolMeta.symbol,
                secondaryDisplayName = uiState.secondarySymbolMeta.displayName,
                watchlistGroupItems = watchlistGroupItems,
                onAddSymbolToGroupInSection = { gid, pid, sym, disp, desc, cls, tick, sec ->
                    vm.addSymbolToWatchlistGroup(gid, pid, sym, disp, desc, cls, tick, sectionName = sec)
                }
            )
        }
        ActiveDrawer.MARKETS -> Unit
        ActiveDrawer.PINE_STUDIO -> PineStudioSheet(
            scripts = pineScripts,
            selectedScriptId = uiState.selectedStudioScriptId,
            openMode = pineOpenMode,
            getInputsForScript = { vm.getInputsForScript(it) },
            onSelectScript = { vm.selectStudioScript(it) },
            onToggleScriptActive = { vm.toggleScriptActive(it) },
            onUpdateInput = { script, key, v -> vm.updateScriptInput(script, key, v) },
            onResetInputs = { vm.resetScriptInputs(it) },
            onCreateUserPineScript = { name, code -> vm.createUserPineScript(name, code) },
            onUpdateUserPineAndExit = { script, title, code -> vm.updateUserPineScriptAndApply(script, title, code) },
            onDuplicateScript = { vm.duplicateScript(it) },
            onDeleteCustomScript = { vm.deleteCustomScript(it) },
            onNotifyMessage = { msg -> vm.showToast(msg) },
            onDismiss = onDismiss,
            indicatorModels = liveState.indicatorModels,
            onUpdatePlotStyle = { script, idx, c, w, v -> vm.updateIndicatorPlotStyle(script, idx, c, w, v) },
            candles = liveState.visibleCandles,
            h1Candles = liveState.h1Candles,
            symbolMeta = uiState.activeSymbolMeta,
            timeframe = uiState.prefs.activeTimeframe,
            onCreateUserPineScriptWithId = { name, code, explicitId ->
                vm.createUserPineScript(name, code, explicitId = explicitId)
            }
        )
        ActiveDrawer.ALERTS -> AlertsSheet(
            symbolMeta = uiState.activeSymbolMeta,
            lastPrice = lastPrice,
            webhookUrl = uiState.prefs.webhookUrl,
            rules = alertRules,
            events = alertEvents,
            indicatorModels = liveState.indicatorModels,
            onAddPriceAlert = { cond, p -> vm.addPriceAlert(cond, p) },
            onAddIndicatorAlert = { sid, title, cond, thresh -> vm.addIndicatorAlert(sid, title, cond, thresh) },
            onToggleRule = { vm.toggleAlertRule(it) },
            onDeleteRule = { vm.deleteAlertRule(it) },
            onDismiss = onDismiss,
            onUpdateRule = { rule, cond, price -> vm.updateAlertRule(rule, cond, price) },
            onClearEvents = { vm.clearAlertEvents() },
            alertSoundEnabled = uiState.prefs.alertSoundEnabled,
            alertVibrateEnabled = uiState.prefs.alertVibrateEnabled,
            onCloneRule = { vm.cloneAlertRule(it) },
            onToggleAllRules = { vm.setAllAlertRulesEnabled(it) },
            onClearPausedRules = { vm.clearPausedAlertRules() },
            telegramConfig = uiState.telegramConfig,
            onOpenAlertChannelsSettings = onOpenAlertChannelsSettings,
            backgroundAlertsEnabled = uiState.prefs.backgroundAlertsEnabled,
            onSetBackgroundAlertsEnabled = { vm.setBackgroundAlertsEnabled(it) }
        )
        ActiveDrawer.SETTINGS -> SettingsSheet(
            prefs = uiState.prefs,
            customProviders = customProviders,
            cachedCandleCount = uiState.cachedCandleCount,
            configuredConnectionCount = apiConnections.count { it.encryptedPayload.isNotBlank() },
            onSetLanguage = { vm.setLanguage(it) },
            onSetFullScreenImmersive = { vm.setFullScreenImmersive(it) },
            onSetPreferPolling = { vm.setPreferRestPolling(it) },
            onSetShowGrid = { vm.setShowGrid(it) },
            onSetShowVolume = { vm.setShowVolume(it) },
            onSetShowCountdown = { vm.setShowCountdown(it) },
            onSetShowLegendHud = { vm.setShowLegendHud(it) },
            onSetCrosshairMagnet = { vm.setCrosshairMagnet(it) },
            onSetShowWatermark = { vm.setShowWatermark(it) },
            onSetCandleColors = { bull, bear -> vm.setCandleColors(bull, bear) },
            onSetPositionColors = { p, l, e -> vm.setDefaultPositionColors(p, l, e, showToast = false) },
            onApplyThemePreset = { vm.applyThemePreset(it) },
            onSetDarkMode = { vm.setDarkMode(it) },
            onSetAccentColor = { vm.setAccentColor(it) },
            onSetChartBgColor = { vm.setChartBgColor(it) },
            onSetProviderHidden = { pid, hidden -> vm.setProviderHidden(pid, hidden) },
            onSetHistoryTargetBars = { vm.setHistoryTargetBars(it) },
            onOpenBrokersHub = onOpenBrokersHub,
            onClearCandleCache = { vm.clearCandleCache() },
            onClearAllDrawings = { vm.clearAllDrawings() },
            onDismiss = onDismiss,
            onExportBackupJson = { cb -> vm.exportLocalBackupJson(cb) },
            onImportBackupJson = { json -> vm.importLocalBackupJson(json) },
            onNotifyMessage = { vm.showToast(it) },
            onOpenPineManager = onOpenPineManager,
            onResetChartVisualDefaults = { vm.resetChartVisualDefaults() },
            initialTab = settingsInitialTab,
            logBadgeCount = logBadgeCount,
            onOpenLogFromMenu = onOpenLogFromMenu,
            onSetMagnetMode = { vm.setMagnetMode(it) },
            onSetSyncDrawingsBySymbol = { vm.setSyncDrawingsBySymbol(it) },
            onExportIndicatorTemplatesJson = { vm.exportIndicatorTemplatesToJson() },
            onImportIndicatorTemplatesJson = { json -> vm.importIndicatorTemplatesFromJson(json) },
            onExportSymbolDrawingsJson = { vm.exportCurrentSymbolDrawingsToJson() },
            onImportSymbolDrawingsJson = { json -> vm.importCurrentSymbolDrawingsFromJson(json) },
            onImportPineScriptText = { txt -> vm.importPineScriptText(txt) },
            hasActiveGeminiKey = uiState.hasActiveGeminiKey,
            geminiKeyMask = uiState.geminiKeyMask,
            onSaveGeminiKey = { key -> vm.saveGeminiApiKey(key) },
            onDeleteGeminiKey = { vm.deleteGeminiApiKey() },
            telegramConfig = uiState.telegramConfig,
            isTestingTelegram = uiState.isTestingTelegram,
            telegramTestResult = uiState.telegramTestResult,
            onSaveTelegramConfig = { rawToken, rawChatId, enabled ->
                vm.saveTelegramConfig(rawToken, rawChatId, enabled)
            },
            onSetTelegramEnabled = { vm.setTelegramEnabled(it) },
            onClearTelegramConfig = { vm.clearTelegramConfig() },
            onTestTelegramConnection = { draftToken, draftChatId ->
                vm.testTelegramConnection(draftToken, draftChatId)
            },
            alertSoundEnabled = uiState.prefs.alertSoundEnabled,
            alertVibrateEnabled = uiState.prefs.alertVibrateEnabled,
            webhookUrl = uiState.prefs.webhookUrl,
            onSetAlertSound = { vm.setAlertSoundEnabled(it) },
            onSetAlertVibrate = { vm.setAlertVibrateEnabled(it) },
            onSaveWebhook = { vm.setWebhookUrl(it) },
            onTestWebhook = { vm.testWebhook(it) },
            onApplyCustomPalette = { accentHex, bgHex, gridHex, bullHex, bearHex, textHex ->
                vm.applyCustomPalette(accentHex, bgHex, gridHex, bullHex, bearHex, textHex)
            },
            onSaveCustomPalette = { name, accentHex, bgHex, gridHex, bullHex, bearHex, textHex ->
                vm.saveCustomPalette(name, accentHex, bgHex, gridHex, bullHex, bearHex, textHex)
            },
            onApplySavedPalette = { palette ->
                vm.applySavedCustomPalette(palette)
            },
            onDeleteSavedPalette = { id ->
                vm.deleteCustomPalette(id)
            },
            onSetFontFamily = { vm.setFontFamily(it) },
            onSetAppFontScale = { vm.setAppFontScale(it) },
            onSetChartFontScale = { vm.setChartFontScale(it) },
            onSetIconPack = { vm.setIconPack(it) },
            onSetAutoSaveIntervalMinutes = { vm.setAutoSaveIntervalMinutes(it) },
            onManualSaveSession = { vm.saveLocalSession() },
            activeAlertCount = alertRules.count { it.enabled },
            onOpenAlertsManager = onOpenAlertsManager,
            backgroundAlertsEnabled = uiState.prefs.backgroundAlertsEnabled,
            onSetBackgroundAlertsEnabled = { vm.setBackgroundAlertsEnabled(it) },
            cloudSync = uiState.cloudSync,
            onCloudSignIn = { vm.signInCloudWithGoogle(context) },
            onCloudSyncNow = { vm.syncCloudNow() },
            onCloudSignOut = { vm.signOutCloud(context) },
            onSetCloudAutoSync = { vm.setCloudAutoSyncEnabled(it) }
        )
        ActiveDrawer.BROKERS_HUB -> BrokerConnectionsSheet(
            connections = apiConnections,
            customProviders = customProviders,
            isTestingConnection = uiState.isTestingConnection,
            lastTestResult = uiState.lastAuthTestResult,
            onSaveCredentials = { pid, creds, env -> vm.saveProviderCredentials(pid, creds, env) },
            onTestCredentials = { pid, creds, env, custom -> vm.testProviderConnection(pid, creds, env, custom) },
            onDeleteCredentials = { vm.deleteProviderCredentials(it) },
            onSaveCustomProvider = { spec, creds -> vm.saveCustomProvider(spec, creds) },
            onDeleteCustomProvider = { vm.deleteCustomProvider(it) },
            onOpenProviderSymbol = { pid, sym -> vm.addCustomSymbol(pid, sym) },
            onDismiss = onDismiss,
            onEnablePublicProvider = { vm.enablePublicProvider(it) }
        )
        ActiveDrawer.NONE -> Unit
    }
}

@Composable
private fun TerminalBottomBar(
    activeDrawer: ActiveDrawer,
    fullScreenImmersive: Boolean,
    onSelectMarkets: () -> Unit,
    onSelectChart: () -> Unit,
    onSelectMenu: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val isMarketsSel = activeDrawer == ActiveDrawer.MARKETS
    val isChartSel = activeDrawer == ActiveDrawer.NONE
    val isMenuSel = activeDrawer == ActiveDrawer.SETTINGS ||
        activeDrawer == ActiveDrawer.BROKERS_HUB ||
        activeDrawer == ActiveDrawer.PINE_STUDIO ||
        activeDrawer == ActiveDrawer.ALERTS

    Surface(
        color = palette.surface,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fullScreenImmersive) Modifier else Modifier.navigationBarsPadding())
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SlimBottomNavItem(
                    label = strings.navMarkets,
                    selected = isMarketsSel,
                    selectedIcon = iconPack.navWatchlistSelected,
                    unselectedIcon = iconPack.navWatchlistUnselected,
                    onClick = onSelectMarkets,
                    testTag = "nav_watchlist",
                    modifier = Modifier.weight(1f)
                )
                SlimBottomNavItem(
                    label = strings.navChart,
                    selected = isChartSel,
                    selectedIcon = iconPack.navChartSelected,
                    unselectedIcon = iconPack.navChartUnselected,
                    onClick = onSelectChart,
                    testTag = "nav_chart",
                    modifier = Modifier.weight(1f)
                )
                SlimBottomNavItem(
                    label = strings.navMenu,
                    selected = isMenuSel,
                    selectedIcon = iconPack.navMenuSelected,
                    unselectedIcon = iconPack.navMenuUnselected,
                    onClick = onSelectMenu,
                    testTag = "nav_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SlimBottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val tint = if (selected) palette.accent else palette.textSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(iconPack.style.cornerRadius))
            .background(if (selected) palette.accentDim else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TerminalNavRail(
    activeDrawer: ActiveDrawer,
    compact: Boolean = false,
    onSelectMarkets: () -> Unit,
    onSelectChart: () -> Unit,
    onSelectMenu: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = palette.accent,
        selectedTextColor = palette.accent,
        indicatorColor = palette.accentDim,
        unselectedIconColor = palette.textSecondary,
        unselectedTextColor = palette.textSecondary
    )
    val isMarketsSel = activeDrawer == ActiveDrawer.MARKETS
    val isChartSel = activeDrawer == ActiveDrawer.NONE
    val isMenuSel = activeDrawer == ActiveDrawer.SETTINGS ||
        activeDrawer == ActiveDrawer.BROKERS_HUB ||
        activeDrawer == ActiveDrawer.PINE_STUDIO ||
        activeDrawer == ActiveDrawer.ALERTS

    NavigationRail(
        containerColor = palette.surface,
        modifier = Modifier
            .fillMaxHeight()
            .then(if (compact) Modifier.width(56.dp) else Modifier)
    ) {
        NavigationRailItem(
            selected = isMarketsSel,
            onClick = onSelectMarkets,
            icon = {
                Icon(
                    if (isMarketsSel) iconPack.navWatchlistSelected else iconPack.navWatchlistUnselected,
                    contentDescription = strings.navMarkets
                )
            },
            label = if (compact) null else {
                { Text(strings.navMarkets, style = MaterialTheme.typography.labelSmall) }
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_watchlist")
        )
        NavigationRailItem(
            selected = isChartSel,
            onClick = onSelectChart,
            icon = {
                Icon(
                    if (isChartSel) iconPack.navChartSelected else iconPack.navChartUnselected,
                    contentDescription = strings.navChart
                )
            },
            label = if (compact) null else {
                { Text(strings.navChart, style = MaterialTheme.typography.labelSmall) }
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_chart")
        )
        NavigationRailItem(
            selected = isMenuSel,
            onClick = onSelectMenu,
            icon = {
                Icon(
                    if (isMenuSel) iconPack.navMenuSelected else iconPack.navMenuUnselected,
                    contentDescription = strings.navMenu
                )
            },
            label = if (compact) null else {
                { Text(strings.navMenu, style = MaterialTheme.typography.labelSmall) }
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_settings")
        )
    }
}

@Composable
private fun FloatingLandscapeNavPill(
    activeDrawer: ActiveDrawer,
    onSelectMarkets: () -> Unit,
    onSelectChart: () -> Unit,
    onSelectMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val isMarketsSel = activeDrawer == ActiveDrawer.MARKETS
    val isChartSel = activeDrawer == ActiveDrawer.NONE
    val isMenuSel = activeDrawer == ActiveDrawer.SETTINGS ||
        activeDrawer == ActiveDrawer.BROKERS_HUB ||
        activeDrawer == ActiveDrawer.PINE_STUDIO ||
        activeDrawer == ActiveDrawer.ALERTS

    Surface(
        shape = CircleShape,
        color = palette.surface.copy(alpha = 0.90f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .border(1.dp, palette.border.copy(alpha = 0.72f), CircleShape)
            .testTag("floating_landscape_nav_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            val entries = listOf(
                Triple(
                    "nav_watchlist",
                    strings.navMarkets,
                    isMarketsSel to (if (isMarketsSel) iconPack.navWatchlistSelected else iconPack.navWatchlistUnselected)
                ) to onSelectMarkets,
                Triple(
                    "nav_chart",
                    strings.navChart,
                    isChartSel to (if (isChartSel) iconPack.navChartSelected else iconPack.navChartUnselected)
                ) to onSelectChart,
                Triple(
                    "nav_settings",
                    strings.navMenu,
                    isMenuSel to (if (isMenuSel) iconPack.navMenuSelected else iconPack.navMenuUnselected)
                ) to onSelectMenu
            )
            entries.forEach { (meta, onClick) ->
                val (tag, desc, stateAndIcon) = meta
                val (selected, icon) = stateAndIcon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .testTag(tag)
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 40.dp, height = 34.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.accentDim else Color.Transparent)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = if (selected) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingLandscapeNavPill(
    activeDrawer: ActiveDrawer,
    onSelectMarkets: () -> Unit,
    onSelectChart: () -> Unit,
    onSelectMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val isMarketsSel = activeDrawer == ActiveDrawer.MARKETS
    val isChartSel = activeDrawer == ActiveDrawer.NONE
    val isMenuSel = activeDrawer == ActiveDrawer.SETTINGS ||
        activeDrawer == ActiveDrawer.BROKERS_HUB ||
        activeDrawer == ActiveDrawer.PINE_STUDIO ||
        activeDrawer == ActiveDrawer.ALERTS

    Surface(
        shape = CircleShape,
        color = palette.surface.copy(alpha = 0.90f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .border(1.dp, palette.border.copy(alpha = 0.72f), CircleShape)
            .testTag("floating_landscape_nav_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            val entries = listOf(
                Triple(
                    "nav_watchlist",
                    strings.navMarkets,
                    isMarketsSel to (if (isMarketsSel) iconPack.navWatchlistSelected else iconPack.navWatchlistUnselected)
                ) to onSelectMarkets,
                Triple(
                    "nav_chart",
                    strings.navChart,
                    isChartSel to (if (isChartSel) iconPack.navChartSelected else iconPack.navChartUnselected)
                ) to onSelectChart,
                Triple(
                    "nav_settings",
                    strings.navMenu,
                    isMenuSel to (if (isMenuSel) iconPack.navMenuSelected else iconPack.navMenuUnselected)
                ) to onSelectMenu
            )
            entries.forEach { (meta, onClick) ->
                val (tag, desc, stateAndIcon) = meta
                val (selected, icon) = stateAndIcon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .testTag(tag)
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 40.dp, height = 34.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.accentDim else Color.Transparent)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = if (selected) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneBottomSheetOverlay(
    visible: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .border(1.dp, borderColor, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Final)
                        }
                    }
                }
        ) {
            content()
        }
    }
}
