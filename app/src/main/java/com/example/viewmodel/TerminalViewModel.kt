package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncUiState
import com.example.data.cloud.TerminalCloudCoordinator
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.AppPrefs
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.LocalBackupManager
import com.example.data.local.PineScriptEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.AuthTestResult
import com.example.data.network.ExchangeAuthTester
import com.example.data.network.MarketDataRepository
import com.example.data.network.MarketTickerQuote
import com.example.data.network.OpenPositionService
import com.example.data.network.ProviderCatalog
import com.example.data.network.RemoteSymbolEntry
import com.example.data.network.SymbolCatalogService
import com.example.data.repository.AlertDispatcher
import com.example.data.repository.ChartContextSerializer
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiResult
import com.example.data.repository.GeminiRole
import com.example.data.repository.TelegramTestResult
import com.example.data.security.GeminiKeyStore
import com.example.data.security.LocalCredentialCrypto
import com.example.data.security.TelegramConfigState
import com.example.data.security.TelegramConfigStore
import com.example.data.security.UrlSecurityValidator
import com.example.engine.pine.BuiltInIndicatorSpec
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.MewEvoSource
import com.example.engine.pine.MewNativeEvaluator
import com.example.engine.pine.NativeIndicatorEvaluator
import com.example.engine.pine.OrbNativeEvaluator
import com.example.engine.pine.PineDiagnostic
import com.example.engine.pine.PineInputDef
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PlotStyleOverrides
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ChartBoxConfig
import com.example.model.ChartType
import com.example.model.ExchangeId
import com.example.model.OpenPositionsUiState
import com.example.model.OpenTradePosition
import com.example.model.StreamHealth
import com.example.model.SymbolMeta
import com.example.model.TradeActionResult
import com.example.model.isPositionManagementSupported
import com.example.model.validateBreakEvenSlMove
import com.example.model.Timeframe
import com.example.model.TimeframeSpec
import com.example.model.allKnownTimeframeSpecs
import com.example.model.parseCustomTimeframe
import com.example.model.resolveTimeframeSpec
import com.example.ui.chart.BuiltInTemplates
import com.example.ui.chart.ChartGeometry
import com.example.ui.chart.ChartViewportState
import com.example.ui.chart.DrawingAnchorDragState
import com.example.ui.chart.DrawingJsonCodec
import com.example.ui.chart.DrawingLineStyle
import com.example.ui.chart.DrawingMath
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingTemplate
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.IndicatorTemplate
import com.example.ui.chart.MagnetMode
import com.example.ui.chart.PriceScaleMode
import com.example.ui.chart.TemplateJsonCodec
import com.example.ui.theme.DegenThemePresets
import com.example.ui.theme.ThemePresetSpec
import com.example.ui.theme.deriveGridHexFromBg
import com.example.ui.theme.deriveSurfaceHexFromBg
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.Collections
import java.util.LinkedHashMap
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject
import java.util.UUID

data class ReplayState(
    val isActive: Boolean = false,
    val isPickingCut: Boolean = false,
    val cursorIndex: Int = 0,
    val totalBars: Int = 0,
    val isPlaying: Boolean = false,
    val speedMultiplier: Int = 1
)

private data class StreamKey(
    val providerId: String,
    val symbol: String,
    val timeframeCode: String,
    val timeframeMs: Long,
    val preferPolling: Boolean,
    val historyTargetBars: Int
)

private data class SecondaryStreamKey(
    val enabled: Boolean,
    val providerId: String,
    val symbol: String,
    val timeframe: Timeframe,
    val preferPolling: Boolean,
    val historyTargetBars: Int
)

@Immutable
data class ThemeShellState(
    val isDarkMode: Boolean = true,
    val fullScreenImmersive: Boolean = false,
    val isZenMode: Boolean = false,
    val accentColorHex: Long = 0xFFCCFF00L,
    val chartBgColorHex: Long = 0xFF0A0A0CL,
    val chartSurfaceColorHex: Long = 0xFF131317L,
    val gridColorHex: Long = 0xFF1D1D24L,
    val bullCandleColorHex: Long = 0xFFF4F4F6L,
    val bearCandleColorHex: Long = 0xFF7D818EL,
    val textColorHex: Long = 0xFFF4F4F6L,
    val fontFamilyId: String = "inter",
    val iconPackId: String = "material",
    val appFontScale: Float = 1.0f,
    val chartFontScale: Float = 1.0f
)

@Immutable
data class LiveMarketState(
    val fullCandles: List<Candle> = emptyList(),
    val visibleCandles: List<Candle> = emptyList(),
    val h1Candles: List<Candle> = emptyList(),
    val streamHealth: StreamHealth = StreamHealth.LOADING,
    val streamError: String? = null,
    val isSwitchingTimeframe: Boolean = false,
    val renderedTimeframe: Timeframe = Timeframe.M15,
    val renderedTimeframeCode: String = Timeframe.M15.code,
    val renderedTimeframeMs: Long = Timeframe.M15.ms,
    val indicatorModels: List<IndicatorRenderModel> = emptyList(),
    val watchlistTickers: Map<String, MarketTickerQuote> = emptyMap(),
    val secondaryCandles: List<Candle> = emptyList(),
    val secondaryH1Candles: List<Candle> = emptyList(),
    val secondaryStreamHealth: StreamHealth = StreamHealth.LOADING,
    val secondaryIndicatorModels: List<IndicatorRenderModel> = emptyList(),
    val visibleScreenBarRange: IntRange? = null,
    val visibleScreenPriceRange: Pair<Double, Double>? = null
)

@Immutable
data class ChromeBadgesState(
    val hasSubpaneModel: Boolean = false,
    val activeIndicatorCount: Int = 0,
    val diagAndLogCount: Int = 0
)

data class TerminalUiState(
    val prefs: AppPrefs = AppPrefs(),
    val activeSymbolMeta: SymbolMeta = SymbolMeta(
        exchange = ExchangeId.BITGET_FUTURES,
        symbol = "BTCUSDT",
        displayName = "BTC/USDT",
        description = "Bitcoin USDT Perpetual",
        assetClass = AssetClass.CRYPTO,
        timezone = "UTC",
        minTick = 0.1,
        isFavorite = true
    ),
    val fullCandles: List<Candle> = emptyList(),
    val visibleCandles: List<Candle> = emptyList(),
    val h1Candles: List<Candle> = emptyList(),
    val streamHealth: StreamHealth = StreamHealth.LOADING,
    val streamError: String? = null,
    val isSwitchingTimeframe: Boolean = false,
    val renderedTimeframe: Timeframe = Timeframe.M15,
    val renderedTimeframeCode: String = Timeframe.M15.code,
    val renderedTimeframeMs: Long = Timeframe.M15.ms,
    val indicatorModels: List<IndicatorRenderModel> = emptyList(),
    val replay: ReplayState = ReplayState(),
    val selectedStudioScriptId: String = OrbNativeEvaluator.ORB_ID,
    val editorDiagnostics: List<PineDiagnostic> = emptyList(),
    val latestAlertBanner: AlertEventEntity? = null,
    val toastMessage: String? = null,
    // Drawing tool state
    val activeDrawingTool: DrawingToolType = DrawingToolType.NONE,
    val drawingLineStyle: DrawingLineStyle = DrawingLineStyle.SOLID,
    val selectedDrawingId: String? = null,
    val pendingNoteAnchor: DrawingAnchorDragState? = null,
    val editingDrawingNoteId: String? = null,
    val editingDrawingCoordsId: String? = null,
    val continuousDrawingMode: Boolean = false,
    val recentDrawingTools: List<String> = emptyList(),
    val canUndoDrawing: Boolean = false,
    val canRedoDrawing: Boolean = false,
    // Module 2: On-chart indicator controls & multi-subpane ordering
    val hiddenIndicatorIds: Set<String> = emptySet(),
    val subpaneOrder: List<String> = emptyList(),
    // Settings / Connections / History UI state
    val cachedCandleCount: Int = 0,
    val isLoadingOlderHistory: Boolean = false,
    val isTestingConnection: Boolean = false,
    val lastAuthTestResult: AuthTestResult? = null,
    // Module 1: Remote Pair Catalogs
    val remoteCatalogSymbols: List<RemoteSymbolEntry> = emptyList(),
    val isLoadingCatalog: Boolean = false,
    // Module 4 (UI Overhaul): Live 24h Watchlist & Market Details Ticker Quotes
    val watchlistTickers: Map<String, MarketTickerQuote> = emptyMap(),
    val isLoadingTickers: Boolean = false,
    // Module 5: Local Session Save state
    val hasUnsavedSessionChanges: Boolean = false,
    // Module 1 (UI Overhaul): Zen fullscreen chart state
    val isZenMode: Boolean = false,
    // Module 8: Multi-Chart secondary pane state
    val secondarySymbolMeta: SymbolMeta = SymbolMeta(
        exchange = ExchangeId.BITGET_FUTURES,
        symbol = "ETHUSDT",
        displayName = "ETH/USDT",
        description = "Ethereum USDT Perpetual",
        assetClass = AssetClass.CRYPTO,
        timezone = "UTC",
        minTick = 0.01,
        isFavorite = true
    ),
    val secondaryCandles: List<Candle> = emptyList(),
    val secondaryH1Candles: List<Candle> = emptyList(),
    val secondaryStreamHealth: StreamHealth = StreamHealth.LOADING,
    val secondaryIndicatorModels: List<IndicatorRenderModel> = emptyList(),
    // AI Assistant (Gemini) - Module 1 (Strict Screen-Only Context)
    val visibleScreenBarRange: IntRange? = null,
    val visibleScreenPriceRange: Pair<Double, Double>? = null,
    val hasActiveGeminiKey: Boolean = false,
    val geminiKeyMask: String = "",
    val aiAnalystMessages: List<GeminiChatTurn> = emptyList(),
    val isAiAnalystLoading: Boolean = false,
    val aiAnalystError: String? = null,
    // Telegram Alerts Integration
    val telegramConfig: TelegramConfigState = TelegramConfigState(),
    val isTestingTelegram: Boolean = false,
    val telegramTestResult: TelegramTestResult? = null,
    // Cross-device Cloud Sync (Google Sign-In + Firestore)
    val cloudSync: CloudSyncUiState = CloudSyncUiState()
)

private sealed interface DrawingUndoAction {
    data class Created(val entity: ChartDrawingEntity) : DrawingUndoAction
    data class Deleted(val entity: ChartDrawingEntity) : DrawingUndoAction
    data class Updated(val before: ChartDrawingEntity, val after: ChartDrawingEntity) : DrawingUndoAction
    data class BatchCleared(val items: List<ChartDrawingEntity>) : DrawingUndoAction
}

@OptIn(ExperimentalCoroutinesApi::class)
class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DegenDatabase.getInstance(application)
    private val prefsStore = PreferencesStore(application)
    private val marketRepo = MarketDataRepository(
        candleDao = db.candleDao(),
        apiConnectionDao = db.apiConnectionDao(),
        customProviderDao = db.customProviderDao()
    )
    private val alertDispatcher = AlertDispatcher(application, db.alertDao())
    private val catalogService = SymbolCatalogService(db.apiConnectionDao())

    private val orbEvaluator = OrbNativeEvaluator()
    private val mewNativeEvaluator = MewNativeEvaluator()
    private val pineInterpreter = PineInterpreter()
    private val geminiKeyStore = GeminiKeyStore(application)
    private val telegramConfigStore = TelegramConfigStore(application)
    internal var geminiRepository: GeminiRepository = GeminiRepository()
    private val cloudCoordinator = TerminalCloudCoordinator(application, db, prefsStore)

    private val _uiState = MutableStateFlow(
        TerminalUiState(
            hasActiveGeminiKey = geminiKeyStore.hasActiveGeminiKey.value,
            geminiKeyMask = geminiKeyStore.maskedKeyPreview.value,
            telegramConfig = telegramConfigStore.state.value
        )
    )
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    val themeShellState: StateFlow<ThemeShellState> = _uiState
        .map { st ->
            val p = st.prefs
            ThemeShellState(
                isDarkMode = p.isDarkMode,
                fullScreenImmersive = p.fullScreenImmersive,
                isZenMode = st.isZenMode,
                accentColorHex = p.accentColorHex,
                chartBgColorHex = p.chartBgColorHex,
                chartSurfaceColorHex = p.chartSurfaceColorHex,
                gridColorHex = p.gridColorHex,
                bullCandleColorHex = p.bullCandleColorHex,
                bearCandleColorHex = p.bearCandleColorHex,
                textColorHex = p.textColorHex,
                fontFamilyId = p.fontFamilyId,
                iconPackId = p.iconPackId,
                appFontScale = p.appFontScale,
                chartFontScale = p.chartFontScale
            )
        }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _uiState.value.let { st ->
                val p = st.prefs
                ThemeShellState(
                    isDarkMode = p.isDarkMode,
                    fullScreenImmersive = p.fullScreenImmersive,
                    isZenMode = st.isZenMode,
                    accentColorHex = p.accentColorHex,
                    chartBgColorHex = p.chartBgColorHex,
                    chartSurfaceColorHex = p.chartSurfaceColorHex,
                    gridColorHex = p.gridColorHex,
                    bullCandleColorHex = p.bullCandleColorHex,
                    bearCandleColorHex = p.bearCandleColorHex,
                    textColorHex = p.textColorHex,
                    fontFamilyId = p.fontFamilyId,
                    iconPackId = p.iconPackId,
                    appFontScale = p.appFontScale,
                    chartFontScale = p.chartFontScale
                )
            }
        )

    val liveMarketState: StateFlow<LiveMarketState> = _uiState
        .map { st ->
            LiveMarketState(
                fullCandles = st.fullCandles,
                visibleCandles = st.visibleCandles,
                h1Candles = st.h1Candles,
                streamHealth = st.streamHealth,
                streamError = st.streamError,
                isSwitchingTimeframe = st.isSwitchingTimeframe,
                renderedTimeframe = st.renderedTimeframe,
                renderedTimeframeCode = st.renderedTimeframeCode,
                renderedTimeframeMs = st.renderedTimeframeMs,
                indicatorModels = st.indicatorModels,
                watchlistTickers = st.watchlistTickers,
                secondaryCandles = st.secondaryCandles,
                secondaryH1Candles = st.secondaryH1Candles,
                secondaryStreamHealth = st.secondaryStreamHealth,
                secondaryIndicatorModels = st.secondaryIndicatorModels,
                visibleScreenBarRange = st.visibleScreenBarRange,
                visibleScreenPriceRange = st.visibleScreenPriceRange
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, LiveMarketState())

    val chromeBadgesState: StateFlow<ChromeBadgesState> = _uiState
        .map { st ->
            ChromeBadgesState(
                hasSubpaneModel = st.indicatorModels.any { it.hasSubpane && it.scriptId !in st.hiddenIndicatorIds },
                activeIndicatorCount = st.indicatorModels.count { it.scriptId !in st.hiddenIndicatorIds },
                diagAndLogCount = st.indicatorModels.sumOf { it.diagnostics.size + it.logs.size }
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ChromeBadgesState())

    val chromeUiState: StateFlow<TerminalUiState> = _uiState
        .distinctUntilChanged { old, new ->
            old.prefs === new.prefs &&
                old.activeSymbolMeta == new.activeSymbolMeta &&
                old.replay == new.replay &&
                old.selectedStudioScriptId == new.selectedStudioScriptId &&
                old.editorDiagnostics === new.editorDiagnostics &&
                old.latestAlertBanner == new.latestAlertBanner &&
                old.toastMessage == new.toastMessage &&
                old.activeDrawingTool == new.activeDrawingTool &&
                old.drawingLineStyle == new.drawingLineStyle &&
                old.selectedDrawingId == new.selectedDrawingId &&
                old.pendingNoteAnchor == new.pendingNoteAnchor &&
                old.editingDrawingNoteId == new.editingDrawingNoteId &&
                old.editingDrawingCoordsId == new.editingDrawingCoordsId &&
                old.continuousDrawingMode == new.continuousDrawingMode &&
                old.recentDrawingTools === new.recentDrawingTools &&
                old.canUndoDrawing == new.canUndoDrawing &&
                old.canRedoDrawing == new.canRedoDrawing &&
                old.hiddenIndicatorIds == new.hiddenIndicatorIds &&
                old.subpaneOrder == new.subpaneOrder &&
                old.cachedCandleCount == new.cachedCandleCount &&
                old.isLoadingOlderHistory == new.isLoadingOlderHistory &&
                old.isTestingConnection == new.isTestingConnection &&
                old.lastAuthTestResult == new.lastAuthTestResult &&
                old.remoteCatalogSymbols === new.remoteCatalogSymbols &&
                old.isLoadingCatalog == new.isLoadingCatalog &&
                old.isLoadingTickers == new.isLoadingTickers &&
                old.hasUnsavedSessionChanges == new.hasUnsavedSessionChanges &&
                old.isZenMode == new.isZenMode &&
                old.secondarySymbolMeta == new.secondarySymbolMeta &&
                old.hasActiveGeminiKey == new.hasActiveGeminiKey &&
                old.geminiKeyMask == new.geminiKeyMask &&
                old.aiAnalystMessages === new.aiAnalystMessages &&
                old.isAiAnalystLoading == new.isAiAnalystLoading &&
                old.aiAnalystError == new.aiAnalystError &&
                old.telegramConfig == new.telegramConfig &&
                old.isTestingTelegram == new.isTestingTelegram &&
                old.telegramTestResult == new.telegramTestResult &&
                old.cloudSync == new.cloudSync
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    private val _viewportState = MutableStateFlow(ChartViewportState())
    val viewportState: StateFlow<ChartViewportState> = _viewportState.asStateFlow()

    private val _secondaryViewportState = MutableStateFlow(ChartViewportState())
    val secondaryViewportState: StateFlow<ChartViewportState> = _secondaryViewportState.asStateFlow()

    val watchlist: StateFlow<List<WatchlistEntity>> = db.watchlistDao().observeWatchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlistGroups: StateFlow<List<WatchlistGroupEntity>> = db.watchlistGroupDao().observeGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlistGroupItems: StateFlow<List<WatchlistGroupItemEntity>> = db.watchlistGroupDao().observeAllGroupItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pineScripts: StateFlow<List<PineScriptEntity>> = db.pineScriptDao().observeScripts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertRules: StateFlow<List<AlertRuleEntity>> = alertDispatcher.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertEvents: StateFlow<List<AlertEventEntity>> = alertDispatcher.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apiConnections: StateFlow<List<ApiConnectionEntity>> = db.apiConnectionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customProviders: StateFlow<List<CustomProviderEntity>> = db.customProviderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentDrawings: StateFlow<List<ChartDrawingEntity>> = prefsStore.prefsFlow
        .map { Triple(it.activeProviderId, it.activeSymbol, it.syncDrawingsBySymbol) }
        .distinctUntilChanged()
        .flatMapLatest { (providerId, symbol, syncBySymbol) ->
            if (syncBySymbol) {
                db.drawingDao().observeDrawingsBySymbol(symbol)
            } else {
                db.drawingDao().observeDrawings(providerId, symbol)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val secondaryDrawings: StateFlow<List<ChartDrawingEntity>> = prefsStore.prefsFlow
        .map { Triple(it.secondaryProviderId, it.secondarySymbol, it.syncDrawingsBySymbol) }
        .distinctUntilChanged()
        .flatMapLatest { (providerId, symbol, syncBySymbol) ->
            if (syncBySymbol) {
                db.drawingDao().observeDrawingsBySymbol(symbol)
            } else {
                db.drawingDao().observeDrawings(providerId, symbol)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var streamJob: Job? = null
    private var secondaryStreamJob: Job? = null
    private var prefetchJob: Job? = null
    private var replayPlayJob: Job? = null
    private var aiAnalystJob: Job? = null
    private var openPositionsPollJob: Job? = null
    private var openPositionsMarketKey: Pair<String, String>? = null
    private val _openPositionsState = MutableStateFlow(OpenPositionsUiState())
    val openPositionsState: StateFlow<OpenPositionsUiState> = _openPositionsState.asStateFlow()
    private var lastAiAnalystPrompt: String? = null
    private var pendingNoteFromSecondaryPane: Boolean = false
    private var lastTickPrice: Double? = null
    private var currentStreamMarketKey: Pair<String, String>? = null
    private var currentSecondaryMarketKey: Pair<String, String>? = null
    private var activeStreamKey: StreamKey? = null
    private val exhaustedHistoryKeys = mutableSetOf<String>()
    private data class CachedScriptHash(
        val updatedAtMs: Long,
        val sourceRef: String,
        val overridesRef: String,
        val sourceHash: Int,
        val overridesHash: Int
    )

    private data class FallbackWindowAggregate(
        val key: String,
        val refPrice: Double,
        val prevHigh: Double,
        val prevLow: Double,
        val prevVolQuote: Double
    )

    private val evalRequests = Channel<Unit>(Channel.CONFLATED)
    private var activeIndicatorEvalJob: Job? = null
    private val pendingImmediateEval = AtomicBoolean(true)
    private var lastIndicatorEvalMs: Long = 0L
    private var lastEvalProviderId: String = ""
    private var lastEvalSymbol: String = ""
    private var lastEvalTfCode: String = ""
    private var lastEvalBarCount: Int = 0
    private var lastEvalFirstOpenMs: Long = Long.MIN_VALUE
    private var lastEvalLastOpenMs: Long = Long.MIN_VALUE
    private var lastEvalScriptsSig: Int = 0
    private val scriptHashCache = Collections.synchronizedMap(HashMap<String, CachedScriptHash>())
    @Volatile
    private var cachedFallbackWindow: FallbackWindowAggregate? = null
    private val indicatorModelCache: MutableMap<String, List<IndicatorRenderModel>> = Collections.synchronizedMap(
        object : LinkedHashMap<String, List<IndicatorRenderModel>>(28, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<IndicatorRenderModel>>?): Boolean {
                return size > 24
            }
        }
    )
    private val primarySeriesCache = java.util.concurrent.atomic.AtomicReference<com.example.engine.pine.CandleSeriesSnapshot?>(null)
    private val secondarySeriesCache = java.util.concurrent.atomic.AtomicReference<com.example.engine.pine.CandleSeriesSnapshot?>(null)

    private fun requestIndicatorEval(immediate: Boolean = true) {
        if (immediate) {
            pendingImmediateEval.set(true)
            activeIndicatorEvalJob?.cancel()
        }
        evalRequests.trySend(Unit)
    }

    private fun computeActiveScriptsSignature(scripts: List<PineScriptEntity>): Int {
        var sig = 17
        for (s in scripts) {
            if (!s.isActive) continue
            val cached = scriptHashCache[s.id]
            val sourceHash: Int
            val overridesHash: Int
            if (cached != null &&
                cached.updatedAtMs == s.updatedAtMs &&
                cached.sourceRef === s.sourceCode &&
                cached.overridesRef === s.inputOverridesJson
            ) {
                sourceHash = cached.sourceHash
                overridesHash = cached.overridesHash
            } else {
                sourceHash = s.sourceCode.hashCode()
                overridesHash = s.inputOverridesJson.hashCode()
                scriptHashCache[s.id] = CachedScriptHash(
                    updatedAtMs = s.updatedAtMs,
                    sourceRef = s.sourceCode,
                    overridesRef = s.inputOverridesJson,
                    sourceHash = sourceHash,
                    overridesHash = overridesHash
                )
            }
            sig = 31 * sig + s.id.hashCode()
            sig = 31 * sig + (s.updatedAtMs xor (s.updatedAtMs ushr 32)).toInt()
            sig = 31 * sig + overridesHash
            sig = 31 * sig + sourceHash
        }
        return sig
    }
    private val undoStack = ArrayDeque<DrawingUndoAction>()
    private val redoStack = ArrayDeque<DrawingUndoAction>()

    private var initialSessionPrefsRestored = false
    private val prefsWriteMutex = Mutex()
    private val pendingPrefsWrites = AtomicInteger(0)

    private fun launchPrefsWrite(block: suspend () -> Unit) {
        pendingPrefsWrites.incrementAndGet()
        viewModelScope.launch {
            prefsWriteMutex.withLock {
                try {
                    block()
                } finally {
                    pendingPrefsWrites.decrementAndGet()
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            geminiKeyStore.hasActiveGeminiKey.collectLatest { isActive ->
                _uiState.update { state ->
                    if (isActive) {
                        state.copy(hasActiveGeminiKey = true)
                    } else {
                        aiAnalystJob?.cancel()
                        lastAiAnalystPrompt = null
                        state.copy(
                            hasActiveGeminiKey = false,
                            aiAnalystMessages = emptyList(),
                            isAiAnalystLoading = false,
                            aiAnalystError = null
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            geminiKeyStore.maskedKeyPreview.collectLatest { mask ->
                _uiState.update { it.copy(geminiKeyMask = mask) }
            }
        }

        viewModelScope.launch {
            telegramConfigStore.state.collectLatest { tg ->
                _uiState.update { it.copy(telegramConfig = tg) }
            }
        }

        cloudCoordinator.start(
            scope = viewModelScope,
            languageProvider = { _uiState.value.prefs.language },
            onToast = { showToast(it) }
        )
        viewModelScope.launch {
            cloudCoordinator.state.collectLatest { cs ->
                _uiState.update { it.copy(cloudSync = cs) }
            }
        }

        viewModelScope.launch {
            prefsStore.prefsFlow.collectLatest { prefs ->
                if (!initialSessionPrefsRestored) {
                    initialSessionPrefsRestored = true
                    if (_uiState.value.fullCandles.isEmpty() && pendingPrefsWrites.get() == 0) {
                        val prefScale = PriceScaleMode.fromCode(prefs.priceScaleMode)
                        _viewportState.update { vp ->
                            vp.copy(
                                subpaneHeightFraction = prefs.subpaneHeightFraction,
                                scaleMode = prefScale,
                                invertPriceAxis = prefs.invertPriceAxis
                            )
                        }
                    }
                    _uiState.update { state ->
                        if (pendingPrefsWrites.get() == 0) {
                            state.copy(
                                prefs = prefs,
                                hiddenIndicatorIds = prefs.hiddenIndicatorIds,
                                subpaneOrder = prefs.subpaneOrder,
                                recentDrawingTools = prefs.recentDrawingTools
                            )
                        } else {
                            state
                        }
                    }
                } else if (pendingPrefsWrites.get() == 0) {
                    _uiState.update { state ->
                        state.copy(
                            prefs = prefs,
                            recentDrawingTools = if (prefs.recentDrawingTools.isNotEmpty()) prefs.recentDrawingTools else state.recentDrawingTools
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            for (trigger in evalRequests) {
                val st = _uiState.value
                val candles = st.visibleCandles
                val curSig = computeActiveScriptsSignature(pineScripts.value)
                val curFirstOpen = candles.firstOrNull()?.openTimeMs ?: Long.MIN_VALUE
                val curLastOpen = candles.lastOrNull()?.openTimeMs ?: Long.MIN_VALUE
                val immediate = pendingImmediateEval.getAndSet(false)
                val structuralChange =
                    immediate ||
                        st.indicatorModels.isEmpty() ||
                        st.activeSymbolMeta.providerId != lastEvalProviderId ||
                        !st.activeSymbolMeta.symbol.equals(lastEvalSymbol, ignoreCase = true) ||
                        st.prefs.effectiveTimeframeSpec.code != lastEvalTfCode ||
                        candles.size != lastEvalBarCount ||
                        curFirstOpen != lastEvalFirstOpenMs ||
                        curLastOpen != lastEvalLastOpenMs ||
                        curSig != lastEvalScriptsSig

                if (!structuralChange) {
                    if (activeIndicatorEvalJob?.isActive == true) {
                        continue
                    }
                    val minIntervalMs = if (candles.size > 2500) 320L else 220L
                    var remaining = minIntervalMs - (System.currentTimeMillis() - lastIndicatorEvalMs)
                    while (remaining > 0L && !pendingImmediateEval.get()) {
                        val step = remaining.coerceAtMost(25L)
                        delay(step)
                        remaining -= step
                    }
                    pendingImmediateEval.set(false)
                }

                val evalState = _uiState.value
                val evalCandles = evalState.visibleCandles
                val evalScripts = pineScripts.value
                val evalSig = computeActiveScriptsSignature(evalScripts)
                activeIndicatorEvalJob?.cancel()
                activeIndicatorEvalJob = viewModelScope.launch {
                    runIndicatorEvaluation(evalScripts)
                    if (!isActive) return@launch
                    lastIndicatorEvalMs = System.currentTimeMillis()
                    lastEvalProviderId = evalState.activeSymbolMeta.providerId
                    lastEvalSymbol = evalState.activeSymbolMeta.symbol
                    lastEvalTfCode = evalState.prefs.effectiveTimeframeSpec.code
                    lastEvalBarCount = evalCandles.size
                    lastEvalFirstOpenMs = evalCandles.firstOrNull()?.openTimeMs ?: Long.MIN_VALUE
                    lastEvalLastOpenMs = evalCandles.lastOrNull()?.openTimeMs ?: Long.MIN_VALUE
                    lastEvalScriptsSig = evalSig
                }
            }
        }

        viewModelScope.launch {
            prefsStore.prefsFlow
                .map {
                    val spec = it.effectiveTimeframeSpec
                    StreamKey(
                        providerId = it.activeProviderId,
                        symbol = it.activeSymbol,
                        timeframeCode = spec.code,
                        timeframeMs = spec.ms,
                        preferPolling = it.preferRestPolling,
                        historyTargetBars = it.historyTargetBars
                    )
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    val curPrefs = _uiState.value.prefs
                    if (pendingPrefsWrites.get() > 0 &&
                        (key.providerId != curPrefs.activeProviderId ||
                            !key.symbol.equals(curPrefs.activeSymbol, ignoreCase = true) ||
                            key.timeframeCode != curPrefs.effectiveTimeframeSpec.code)
                    ) {
                        return@collectLatest
                    }
                    if (activeStreamKey == key && currentStreamMarketKey == (key.providerId to key.symbol.uppercase())) {
                        return@collectLatest
                    }
                    val meta = resolveSymbolMeta(key.providerId, key.symbol)
                    val latestPrefs = _uiState.value.prefs
                    if (pendingPrefsWrites.get() > 0 &&
                        (key.providerId != latestPrefs.activeProviderId ||
                            !key.symbol.equals(latestPrefs.activeSymbol, ignoreCase = true) ||
                            key.timeframeCode != latestPrefs.effectiveTimeframeSpec.code)
                    ) {
                        return@collectLatest
                    }
                    applyStreamSwitch(key, meta)
                    refreshCachedCandleCount()
                }
        }

        viewModelScope.launch {
            prefsStore.prefsFlow
                .map {
                    SecondaryStreamKey(
                        enabled = it.multiChartEnabled,
                        providerId = it.secondaryProviderId,
                        symbol = it.secondarySymbol,
                        timeframe = it.secondaryTimeframe,
                        preferPolling = it.preferRestPolling,
                        historyTargetBars = it.historyTargetBars
                    )
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    val curPrefs = _uiState.value.prefs
                    if (pendingPrefsWrites.get() > 0 &&
                        (key.enabled != curPrefs.multiChartEnabled ||
                            key.providerId != curPrefs.secondaryProviderId ||
                            !key.symbol.equals(curPrefs.secondarySymbol, ignoreCase = true) ||
                            key.timeframe != curPrefs.secondaryTimeframe)
                    ) {
                        return@collectLatest
                    }
                    if (!key.enabled) {
                        currentSecondaryMarketKey = null
                        secondaryStreamJob?.cancel()
                        secondaryStreamJob = null
                        _uiState.update {
                            it.copy(
                                secondaryCandles = emptyList(),
                                secondaryH1Candles = emptyList(),
                                secondaryIndicatorModels = emptyList(),
                                secondaryStreamHealth = StreamHealth.LOADING
                            )
                        }
                        return@collectLatest
                    }
                    val meta = resolveSymbolMeta(key.providerId, key.symbol)
                    val latestPrefs = _uiState.value.prefs
                    if (pendingPrefsWrites.get() > 0 &&
                        (key.enabled != latestPrefs.multiChartEnabled ||
                            key.providerId != latestPrefs.secondaryProviderId ||
                            !key.symbol.equals(latestPrefs.secondarySymbol, ignoreCase = true) ||
                            key.timeframe != latestPrefs.secondaryTimeframe)
                    ) {
                        return@collectLatest
                    }
                    val nextSecKey = key.providerId to key.symbol.uppercase()
                    val isSecTfSwitch = currentSecondaryMarketKey == nextSecKey &&
                        _uiState.value.secondaryCandles.isNotEmpty()
                    currentSecondaryMarketKey = nextSecKey
                    if (!isSecTfSwitch) {
                        _secondaryViewportState.value = ChartViewportState(
                            scaleMode = _viewportState.value.scaleMode,
                            invertPriceAxis = _viewportState.value.invertPriceAxis
                        )
                        _uiState.update {
                            it.copy(
                                secondarySymbolMeta = meta,
                                secondaryCandles = emptyList(),
                                secondaryH1Candles = emptyList(),
                                secondaryIndicatorModels = emptyList(),
                                secondaryStreamHealth = StreamHealth.LOADING
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                secondarySymbolMeta = meta,
                                secondaryStreamHealth = StreamHealth.LOADING
                            )
                        }
                    }
                    startSecondaryMarketStream(
                        providerId = key.providerId,
                        meta = meta,
                        timeframe = key.timeframe,
                        preferPolling = key.preferPolling,
                        targetCount = key.historyTargetBars.coerceAtMost(2000),
                        isTimeframeTransition = isSecTfSwitch
                    )
                }
        }

        viewModelScope.launch {
            pineScripts.collectLatest { scripts ->
                requestIndicatorEval(immediate = true)
                val st = _uiState.value
                if (st.prefs.multiChartEnabled && st.secondaryCandles.isNotEmpty()) {
                    val secModels = evaluateIndicatorsFor(
                        scripts = scripts,
                        candles = st.secondaryCandles,
                        h1 = st.secondaryH1Candles,
                        meta = st.secondarySymbolMeta,
                        tf = st.prefs.secondaryTimeframe
                    )
                    _uiState.update { it.copy(secondaryIndicatorModels = secModels) }
                }
            }
        }

        // Reactive remote symbol catalog loader scoped strictly to enabled/configured APIs
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                apiConnections,
                prefsStore.prefsFlow.map { it.hiddenProviderIds to it.activeProviderId }.distinctUntilChanged(),
                customProviders
            ) { conns, (hidden, activePid), customs ->
                val allIds = (ProviderCatalog.builtInProviders.map { it.providerId } +
                    customs.map { it.providerId }).toSet()
                allIds.filterTo(LinkedHashSet()) { pid ->
                    ProviderCatalog.isProviderEnabledForSearch(
                        providerId = pid,
                        apiConnections = conns,
                        customProviders = customs,
                        hiddenProviderIds = hidden,
                        activeProviderId = activePid
                    )
                }
            }.distinctUntilChanged().collectLatest { enabledIds ->
                loadCatalogForSet(enabledIds, forceRefresh = false)
            }
        }

        // Configurable periodic background local autosave
        viewModelScope.launch {
            prefsStore.prefsFlow
                .map { it.autoSaveIntervalMinutes }
                .distinctUntilChanged()
                .collectLatest { intervalMinutes ->
                    if (intervalMinutes <= 0) return@collectLatest
                    val intervalMs = intervalMinutes * 60_000L
                    while (isActive) {
                        delay(intervalMs)
                        performLocalSessionSave(showToast = false)
                    }
                }
        }
    }

    private fun refreshCachedCandleCount() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = marketRepo.getCachedCandleCount()
            _uiState.update { it.copy(cachedCandleCount = count) }
        }
    }

    private suspend fun resolveSymbolMeta(providerId: String, symbol: String): SymbolMeta {
        val memWatch = watchlist.value.firstOrNull {
            it.exchange == providerId && it.symbol.equals(symbol, ignoreCase = true)
        }
        val memCustom = customProviders.value
        if (memWatch != null) {
            return SymbolMeta(
                exchange = ExchangeId.fromId(providerId),
                symbol = memWatch.symbol,
                displayName = memWatch.displayName,
                description = memWatch.description,
                assetClass = runCatching { AssetClass.valueOf(memWatch.assetClass) }.getOrDefault(AssetClass.CRYPTO),
                timezone = memWatch.timezone,
                minTick = memWatch.minTick,
                isFavorite = memWatch.isFavorite,
                providerId = providerId,
                providerShortName = ProviderCatalog.shortNameFor(providerId, memCustom)
            )
        }
        val customList = if (memCustom.isNotEmpty()) memCustom else db.customProviderDao().getAll()
        val shortName = ProviderCatalog.shortNameFor(providerId, customList)
        val found = db.watchlistDao().getAll()
            .firstOrNull { it.exchange == providerId && it.symbol.equals(symbol, ignoreCase = true) }
        if (found != null) {
            return SymbolMeta(
                exchange = ExchangeId.fromId(providerId),
                symbol = found.symbol,
                displayName = found.displayName,
                description = found.description,
                assetClass = runCatching { AssetClass.valueOf(found.assetClass) }.getOrDefault(AssetClass.CRYPTO),
                timezone = found.timezone,
                minTick = found.minTick,
                isFavorite = found.isFavorite,
                providerId = providerId,
                providerShortName = shortName
            )
        }
        val lower = symbol.lowercase()
        val spec = ProviderCatalog.findSpec(providerId, customList)
        val isExplicitCryptoPair = symbol.contains("/") || lower.endsWith("usdt") || lower.endsWith("usdc") || lower.endsWith("btc")
        val assetClass = when {
            lower.contains("xau") || lower.contains("gold") || lower.contains("oro") || lower.contains("paxg") -> AssetClass.GOLD
            isForexPair(symbol) -> AssetClass.FOREX
            providerId == ExchangeId.INDICES.id ||
                lower.contains("spx") || lower.contains("ndx") || lower.contains("nas100") ||
                lower.contains("us30") || lower.contains("dji") || lower.contains("dow") || lower.contains("ws30") ||
                lower.contains("dax") || lower.contains("ger40") || lower.contains("ftse") ||
                lower.contains("jp225") || lower.contains("hsi") || lower.contains("asx") ||
                lower.contains("rut") || lower.contains("us2000") || lower == "spy" || lower == "qqq" -> AssetClass.INDEX
            spec != null && spec.defaultAssetClass == AssetClass.INDEX && !lower.contains("btc") && !lower.contains("eth") && !lower.contains("sol") -> AssetClass.INDEX
            spec != null && spec.defaultAssetClass == AssetClass.STOCK && !isExplicitCryptoPair -> AssetClass.STOCK
            else -> AssetClass.CRYPTO
        }
        return SymbolMeta(
            exchange = ExchangeId.fromId(providerId),
            symbol = symbol.uppercase(),
            displayName = symbol.uppercase(),
            description = "$symbol ($shortName)",
            assetClass = assetClass,
            timezone = if (assetClass == AssetClass.INDEX || assetClass == AssetClass.STOCK) "America/New_York" else "UTC",
            minTick = when (assetClass) {
                AssetClass.INDEX -> 0.25
                AssetClass.FOREX -> if (lower.contains("jpy")) 0.001 else 0.0001
                AssetClass.STOCK -> 0.01
                else -> 0.01
            },
            providerId = providerId,
            providerShortName = shortName
        )
    }

    private fun isForexPair(symbol: String): Boolean {
        val lower = symbol.trim().lowercase()
        return lower.endsWith("=x") ||
            lower.matches(Regex("^(eur|gbp|aud|nzd|usd|cad|chf)[/_-]?(usd|jpy|eur|gbp|cad|chf|aud|nzd)$"))
    }

    private fun activeTelegramCreds(): Pair<String, String> {
        val st = telegramConfigStore.state.value
        return if (st.isConfigured) {
            telegramConfigStore.getBotToken() to telegramConfigStore.getChatId()
        } else {
            "" to ""
        }
    }

    private fun startMarketStream(
        providerId: String,
        meta: SymbolMeta,
        timeframeCode: String,
        timeframeMs: Long,
        preferPolling: Boolean,
        targetCount: Int,
        isTimeframeTransition: Boolean = false
    ) {
        val approxTf = Timeframe.findByCodeOrNull(timeframeCode)
            ?: MarketDataRepository.resolveBaseTimeframeFor((timeframeMs / 60_000L).toInt().coerceAtLeast(1))
        streamJob?.cancel()
        prefetchJob?.cancel()
        activeIndicatorEvalJob?.cancel()
        streamJob = viewModelScope.launch {
            var prevLastBarOpenMs: Long? = null
            var pendingAtomicTransition = isTimeframeTransition
            marketRepo.observeMarketStream(
                providerId = providerId,
                symbol = meta.symbol,
                assetClass = meta.assetClass,
                timeframeCode = timeframeCode,
                timeframeMs = timeframeMs,
                preferRestPolling = preferPolling,
                targetCount = targetCount
            ).collectLatest { update ->
                if (pendingAtomicTransition) {
                    if (update.candles.isEmpty()) {
                        if (update.health == StreamHealth.ERROR) {
                            pendingAtomicTransition = false
                            _uiState.update {
                                it.copy(
                                    streamHealth = update.health,
                                    streamError = update.errorMessage,
                                    isSwitchingTimeframe = false
                                )
                            }
                        }
                        return@collectLatest
                    }
                    val freshCandles = update.candles
                    val cachedModels = peekIndicatorCache(
                        scripts = pineScripts.value,
                        candles = freshCandles,
                        h1 = update.h1Candles,
                        meta = meta,
                        tfCode = timeframeCode
                    )
                    val curVpSnap = _viewportState.value
                    _viewportState.value = ChartViewportState(
                        showSubpane = curVpSnap.showSubpane,
                        subpaneHeightFraction = _uiState.value.prefs.subpaneHeightFraction,
                        scaleMode = curVpSnap.scaleMode,
                        invertPriceAxis = curVpSnap.invertPriceAxis
                    )
                    _uiState.update { state ->
                        val activeKey = SymbolCatalogService.tickerKey(providerId, meta.symbol)
                        val existingQuote = state.watchlistTickers[activeKey]
                        val derivedQuote = buildCandleFallbackQuote(
                            providerId,
                            meta.symbol,
                            freshCandles,
                            timeframeMs,
                            existingQuote
                        )
                        val updatedTickers = if (derivedQuote != null && derivedQuote !== existingQuote) {
                            state.watchlistTickers + (activeKey to derivedQuote)
                        } else {
                            state.watchlistTickers
                        }
                        state.copy(
                            fullCandles = freshCandles,
                            visibleCandles = freshCandles,
                            h1Candles = update.h1Candles,
                            indicatorModels = cachedModels ?: state.indicatorModels,
                            streamHealth = update.health,
                            streamError = update.errorMessage,
                            isSwitchingTimeframe = false,
                            renderedTimeframe = approxTf,
                            renderedTimeframeCode = timeframeCode,
                            renderedTimeframeMs = timeframeMs,
                            watchlistTickers = updatedTickers
                        )
                    }
                    pendingAtomicTransition = false
                    prevLastBarOpenMs = freshCandles.lastOrNull()?.openTimeMs
                    lastTickPrice = freshCandles.lastOrNull()?.close
                    if (cachedModels == null) {
                        requestIndicatorEval(immediate = true)
                    }
                    return@collectLatest
                }

                val currentState = _uiState.value
                val existingFull = currentState.fullCandles
                val canSplicePrefix = currentState.renderedTimeframeCode == timeframeCode &&
                    currentState.activeSymbolMeta.providerId == providerId &&
                    currentState.activeSymbolMeta.symbol.equals(meta.symbol, ignoreCase = true) &&
                    MarketDataRepository.isSeriesConsistentWithTimeframe(existingFull, timeframeMs)
                val mergedCandles = if (canSplicePrefix && update.candles.isNotEmpty() && existingFull.isNotEmpty()) {
                    val updateFirstMs = update.candles.first().openTimeMs
                    val existingFirstMs = existingFull.first().openTimeMs
                    if (updateFirstMs <= existingFirstMs) {
                        update.candles
                    } else {
                        val splitIdx = existingFull.indexOfFirst { it.openTimeMs >= updateFirstMs }
                        if (splitIdx <= 0) {
                            update.candles
                        } else {
                            ArrayList<Candle>(splitIdx + update.candles.size).apply {
                                addAll(existingFull.subList(0, splitIdx))
                                addAll(update.candles)
                            }
                        }
                    }
                } else {
                    update.candles
                }

                val replay = currentState.replay
                val visible = if (replay.isActive && mergedCandles.isNotEmpty()) {
                    val end = replay.cursorIndex.coerceIn(0, mergedCandles.lastIndex)
                    mergedCandles.subList(0, end + 1)
                } else {
                    mergedCandles
                }

                val prevLast = prevLastBarOpenMs
                val newLast = mergedCandles.lastOrNull()?.openTimeMs
                val curVp = _viewportState.value
                if (!replay.isActive &&
                    prevLast != null &&
                    newLast != null &&
                    newLast > prevLast &&
                    curVp.rightOffsetBars < -1f
                ) {
                    var appendedBars = 0
                    for (idx in mergedCandles.lastIndex downTo 0) {
                        if (mergedCandles[idx].openTimeMs > prevLast) appendedBars++ else break
                    }
                    if (appendedBars > 0) {
                        _viewportState.update { vp ->
                            vp.copy(rightOffsetBars = vp.rightOffsetBars - appendedBars.toFloat())
                        }
                    }
                }
                prevLastBarOpenMs = newLast

                val seriesChanged = mergedCandles.size != existingFull.size ||
                    mergedCandles.lastOrNull() != existingFull.lastOrNull() ||
                    mergedCandles.firstOrNull()?.openTimeMs != existingFull.firstOrNull()?.openTimeMs

                val activeKey = SymbolCatalogService.tickerKey(providerId, meta.symbol)
                val existingQuoteSnapshot = currentState.watchlistTickers[activeKey]
                val precomputedQuote = if (visible.isNotEmpty() && !replay.isActive) {
                    buildCandleFallbackQuote(providerId, meta.symbol, visible, timeframeMs, existingQuoteSnapshot)
                } else {
                    null
                }
                _uiState.update { state ->
                    val existingQuote = state.watchlistTickers[activeKey]
                    val updatedTickers = if (
                        precomputedQuote != null &&
                        precomputedQuote !== existingQuote &&
                        precomputedQuote != existingQuote
                    ) {
                        state.watchlistTickers + (activeKey to precomputedQuote)
                    } else {
                        state.watchlistTickers
                    }
                    state.copy(
                        fullCandles = mergedCandles,
                        visibleCandles = visible,
                        h1Candles = update.h1Candles,
                        streamHealth = update.health,
                        streamError = update.errorMessage,
                        isSwitchingTimeframe = false,
                        renderedTimeframe = approxTf,
                        renderedTimeframeCode = timeframeCode,
                        renderedTimeframeMs = timeframeMs,
                        watchlistTickers = updatedTickers,
                        replay = if (replay.isActive) replay.copy(totalBars = mergedCandles.size) else replay
                    )
                }

                if (!replay.isActive && mergedCandles.isNotEmpty()) {
                    val latestBar = mergedCandles.last()
                    val hasPriceAlerts = alertDispatcher.hasEnabledPriceAlerts(providerId, meta.symbol)
                    val hasDrawAlerts = mergedCandles.size >= 2 && alertDispatcher.hasEnabledDrawingAlerts(providerId, meta.symbol)
                    if (hasPriceAlerts || hasDrawAlerts) {
                        val prefs = _uiState.value.prefs
                        val (tgToken, tgChatId) = activeTelegramCreds()
                        val tfLabel = prefs.effectiveTimeframeSpec.label
                        if (hasPriceAlerts) {
                            val alertEvent = alertDispatcher.evaluatePriceTick(
                                providerId = providerId,
                                providerShortName = meta.providerShortName,
                                symbol = meta.symbol,
                                prevPrice = lastTickPrice,
                                currentPrice = latestBar.close,
                                webhookUrl = prefs.webhookUrl,
                                soundEnabled = prefs.alertSoundEnabled,
                                vibrateEnabled = prefs.alertVibrateEnabled,
                                timeframeLabel = tfLabel,
                                telegramBotToken = tgToken,
                                telegramChatId = tgChatId
                            )
                            if (alertEvent != null) {
                                _uiState.update { it.copy(latestAlertBanner = alertEvent) }
                            }
                        }
                        if (hasDrawAlerts) {
                            val drawEvent = alertDispatcher.evaluateDrawingAlerts(
                                providerId = providerId,
                                providerShortName = meta.providerShortName,
                                symbol = meta.symbol,
                                candles = mergedCandles,
                                drawings = currentDrawings.value,
                                webhookUrl = prefs.webhookUrl,
                                soundEnabled = prefs.alertSoundEnabled,
                                vibrateEnabled = prefs.alertVibrateEnabled,
                                timeframeLabel = tfLabel,
                                telegramBotToken = tgToken,
                                telegramChatId = tgChatId
                            )
                            if (drawEvent != null) {
                                _uiState.update { it.copy(latestAlertBanner = drawEvent) }
                            }
                        }
                    }
                    lastTickPrice = latestBar.close
                }
                if (seriesChanged || currentState.indicatorModels.isEmpty()) {
                    requestIndicatorEval(immediate = currentState.indicatorModels.isEmpty())
                }
            }
        }
        prefetchJob = viewModelScope.launch {
            delay(700L)
            marketRepo.prefetchCompanionTimeframes(
                providerId = providerId,
                symbol = meta.symbol,
                activeTimeframeCode = timeframeCode,
                preferredCodes = _uiState.value.prefs.favoriteTimeframes
            )
        }
    }

    private fun applyStreamSwitch(key: StreamKey, meta: SymbolMeta) {
        val approxTf = Timeframe.findByCodeOrNull(key.timeframeCode)
            ?: MarketDataRepository.resolveBaseTimeframeFor((key.timeframeMs / 60_000L).toInt().coerceAtLeast(1))
        replayPlayJob?.cancel()
        val nextMarketKey = key.providerId to key.symbol.uppercase()
        val curStateSnapshot = _uiState.value
        val isTimeframeOnlySwitch = currentStreamMarketKey == nextMarketKey &&
            curStateSnapshot.fullCandles.isNotEmpty()
        currentStreamMarketKey = nextMarketKey
        activeStreamKey = key
        if (!isTimeframeOnlySwitch) {
            syncOpenPositionsPolling(key.providerId, meta.symbol, forceReset = true)
        }

        val ramCandles = marketRepo.peekCachedCandles(key.providerId, meta.symbol, key.timeframeCode)
        val ramH1 = if (meta.assetClass == AssetClass.INDEX) {
            if (key.timeframeCode.equals(Timeframe.H1.code, ignoreCase = true)) ramCandles.orEmpty()
            else marketRepo.peekCachedCandles(key.providerId, meta.symbol, Timeframe.H1.code).orEmpty()
        } else {
            emptyList()
        }
        val ramModels = if (!ramCandles.isNullOrEmpty()) {
            peekIndicatorCache(
                scripts = pineScripts.value,
                candles = ramCandles,
                h1 = ramH1,
                meta = meta,
                tfCode = key.timeframeCode
            )
        } else {
            null
        }

        if (!ramCandles.isNullOrEmpty()) {
            val curVpSnap = _viewportState.value
            _viewportState.value = ChartViewportState(
                showSubpane = curVpSnap.showSubpane,
                subpaneHeightFraction = curStateSnapshot.prefs.subpaneHeightFraction,
                scaleMode = curVpSnap.scaleMode,
                invertPriceAxis = curVpSnap.invertPriceAxis
            )
            _uiState.update { state ->
                val activeKey = SymbolCatalogService.tickerKey(key.providerId, meta.symbol)
                val existingQuote = state.watchlistTickers[activeKey]
                val derivedQuote = buildCandleFallbackQuote(
                    key.providerId,
                    meta.symbol,
                    ramCandles,
                    key.timeframeMs,
                    existingQuote
                )
                state.copy(
                    activeSymbolMeta = meta,
                    fullCandles = ramCandles,
                    visibleCandles = ramCandles,
                    h1Candles = ramH1,
                    indicatorModels = ramModels ?: if (isTimeframeOnlySwitch) state.indicatorModels else emptyList(),
                    streamHealth = StreamHealth.LOADING,
                    streamError = null,
                    isSwitchingTimeframe = false,
                    renderedTimeframe = approxTf,
                    renderedTimeframeCode = key.timeframeCode,
                    renderedTimeframeMs = key.timeframeMs,
                    isLoadingOlderHistory = false,
                    replay = ReplayState(),
                    selectedDrawingId = null,
                    watchlistTickers = if (derivedQuote != null && derivedQuote !== existingQuote) state.watchlistTickers + (activeKey to derivedQuote) else state.watchlistTickers
                )
            }
            if (ramModels == null) {
                requestIndicatorEval(immediate = true)
            }
        } else if (isTimeframeOnlySwitch) {
            _uiState.update {
                it.copy(
                    activeSymbolMeta = meta,
                    streamHealth = StreamHealth.LOADING,
                    streamError = null,
                    isSwitchingTimeframe = true,
                    isLoadingOlderHistory = false,
                    replay = ReplayState(),
                    selectedDrawingId = null
                )
            }
        } else {
            val curShowSubpane = _viewportState.value.showSubpane
            val curSubFrac = curStateSnapshot.prefs.subpaneHeightFraction
            val curScaleMode = _viewportState.value.scaleMode
            val curInverted = _viewportState.value.invertPriceAxis
            _viewportState.value = ChartViewportState(
                showSubpane = curShowSubpane,
                subpaneHeightFraction = curSubFrac,
                scaleMode = curScaleMode,
                invertPriceAxis = curInverted
            )
            _uiState.update {
                it.copy(
                    activeSymbolMeta = meta,
                    fullCandles = emptyList(),
                    visibleCandles = emptyList(),
                    h1Candles = emptyList(),
                    indicatorModels = emptyList(),
                    streamHealth = StreamHealth.LOADING,
                    streamError = null,
                    isSwitchingTimeframe = false,
                    renderedTimeframe = approxTf,
                    renderedTimeframeCode = key.timeframeCode,
                    renderedTimeframeMs = key.timeframeMs,
                    isLoadingOlderHistory = false,
                    replay = ReplayState(),
                    selectedDrawingId = null
                )
            }
        }
        lastTickPrice = ramCandles?.lastOrNull()?.close
        startMarketStream(
            providerId = key.providerId,
            meta = meta,
            timeframeCode = key.timeframeCode,
            timeframeMs = key.timeframeMs,
            preferPolling = key.preferPolling,
            targetCount = key.historyTargetBars,
            isTimeframeTransition = isTimeframeOnlySwitch && ramCandles.isNullOrEmpty()
        )
    }

    private fun startSecondaryMarketStream(
        providerId: String,
        meta: SymbolMeta,
        timeframe: Timeframe,
        preferPolling: Boolean,
        targetCount: Int,
        isTimeframeTransition: Boolean = false
    ) {
        secondaryStreamJob?.cancel()
        secondaryStreamJob = viewModelScope.launch {
            var pendingSecTransition = isTimeframeTransition
            marketRepo.observeMarketStream(
                providerId = providerId,
                symbol = meta.symbol,
                assetClass = meta.assetClass,
                timeframe = timeframe,
                preferRestPolling = preferPolling,
                targetCount = targetCount.coerceAtMost(2000)
            ).collectLatest { update ->
                val candles = update.candles
                if (pendingSecTransition && candles.isEmpty()) {
                    if (update.health == StreamHealth.ERROR) {
                        pendingSecTransition = false
                        _uiState.update { it.copy(secondaryStreamHealth = update.health) }
                    }
                    return@collectLatest
                }
                val models = if (candles.isNotEmpty()) {
                    evaluateIndicatorsFor(
                        scripts = pineScripts.value,
                        candles = candles,
                        h1 = update.h1Candles,
                        meta = meta,
                        tf = timeframe,
                        isSecondary = true
                    )
                } else {
                    emptyList()
                }
                if (pendingSecTransition) {
                    _secondaryViewportState.value = ChartViewportState(
                        scaleMode = _viewportState.value.scaleMode,
                        invertPriceAxis = _viewportState.value.invertPriceAxis
                    )
                    pendingSecTransition = false
                }
                _uiState.update { state ->
                    if (!state.prefs.multiChartEnabled) state
                    else state.copy(
                        secondaryCandles = candles,
                        secondaryH1Candles = update.h1Candles,
                        secondaryStreamHealth = update.health,
                        secondaryIndicatorModels = models
                    )
                }
            }
        }
    }

    fun loadOlderHistoryIfNeeded() {
        val state = _uiState.value
        if (state.isLoadingOlderHistory || state.replay.isActive || state.fullCandles.isEmpty()) return
        val providerId = state.prefs.activeProviderId
        val symbol = state.activeSymbolMeta.symbol
        val spec = state.prefs.effectiveTimeframeSpec
        val key = "${providerId}_${symbol}_${spec.code}"
        if (key in exhaustedHistoryKeys) return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoadingOlderHistory = true) }
            val oldestMs = state.fullCandles.first().openTimeMs
            val older = runCatching {
                marketRepo.loadOlderHistoryPage(providerId, symbol, spec.code, spec.ms, oldestMs)
            }.getOrDefault(emptyList())

            if (older.isEmpty()) {
                exhaustedHistoryKeys.add(key)
                _uiState.update { it.copy(isLoadingOlderHistory = false) }
                return@launch
            }

            _uiState.update { cur ->
                if (cur.prefs.activeProviderId != providerId ||
                    cur.activeSymbolMeta.symbol != symbol ||
                    cur.prefs.effectiveTimeframeSpec.code != spec.code ||
                    cur.replay.isActive
                ) {
                    cur.copy(isLoadingOlderHistory = false)
                } else {
                    val existingFirst = cur.fullCandles.firstOrNull()?.openTimeMs ?: Long.MAX_VALUE
                    val trulyOlder = older.filter { it.openTimeMs < existingFirst }
                    val combined = if (trulyOlder.isNotEmpty()) {
                        (trulyOlder + cur.fullCandles).distinctBy { it.openTimeMs }.sortedBy { it.openTimeMs }
                    } else {
                        cur.fullCandles
                    }
                    cur.copy(
                        fullCandles = combined,
                        visibleCandles = combined,
                        isLoadingOlderHistory = false
                    )
                }
            }
            requestIndicatorEval(immediate = true)
            refreshCachedCandleCount()
        }
    }

    private fun indicatorCacheKey(
        scripts: List<PineScriptEntity>,
        candles: List<Candle>,
        h1: List<Candle>,
        meta: SymbolMeta,
        tfCode: String
    ): String {
        val scriptsSig = computeActiveScriptsSignature(scripts)
        val first = candles.firstOrNull()
        val last = candles.lastOrNull()
        val needsH1 = scripts.any { s ->
            s.isActive && (
                s.id == OrbNativeEvaluator.ORB_ID ||
                    (s.id != MewNativeEvaluator.MEW_ID && !NativeIndicatorEvaluator.isNativeIndicator(s.id))
                )
        }
        val h1Sig = if (needsH1) {
            val h1Last = h1.lastOrNull()
            "${h1.size}_${h1Last?.openTimeMs}_${h1Last?.close}"
        } else {
            "noh1"
        }
        return "${meta.providerId}_${meta.symbol.uppercase()}_${tfCode.lowercase()}_${scriptsSig}_${candles.size}_${first?.openTimeMs}_${last?.openTimeMs}_${last?.high}_${last?.low}_${last?.close}_${last?.volume}_${last?.isConfirmed}_$h1Sig"
    }

    private fun peekIndicatorCache(
        scripts: List<PineScriptEntity>,
        candles: List<Candle>,
        h1: List<Candle>,
        meta: SymbolMeta,
        tfCode: String
    ): List<IndicatorRenderModel>? {
        if (candles.isEmpty()) return emptyList()
        return indicatorModelCache[indicatorCacheKey(scripts, candles, h1, meta, tfCode)]
    }

    private suspend fun evaluateIndicatorsFor(
        scripts: List<PineScriptEntity>,
        candles: List<Candle>,
        h1: List<Candle>,
        meta: SymbolMeta,
        tf: Timeframe,
        tfCode: String = tf.code,
        isSecondary: Boolean = false
    ): List<IndicatorRenderModel> = withContext(Dispatchers.Default) {
        val activeScripts = scripts.filter { it.isActive }
        if (activeScripts.isEmpty() || candles.isEmpty()) return@withContext emptyList()
        val cacheKey = indicatorCacheKey(activeScripts, candles, h1, meta, tfCode)
        indicatorModelCache[cacheKey]?.let { return@withContext it }

        val seriesRef = if (isSecondary) secondarySeriesCache else primarySeriesCache
        val sharedSeries = com.example.engine.pine.CandleSeriesSnapshot.fromCandles(
            candles = candles,
            previous = seriesRef.get()
        )
        seriesRef.set(sharedSeries)

        val evaluated = coroutineScope {
            activeScripts.map { script ->
                async(Dispatchers.Default) {
                    val rawModel = when (script.id) {
                        OrbNativeEvaluator.ORB_ID -> orbEvaluator.evaluate(
                            scriptId = script.id,
                            scriptTitle = script.title,
                            candles = candles,
                            h1Candles = h1,
                            symbolMeta = meta,
                            timeframe = tf,
                            overridesJson = script.inputOverridesJson,
                            series = sharedSeries
                        )
                        MewNativeEvaluator.MEW_ID -> mewNativeEvaluator.evaluate(
                            scriptId = script.id,
                            scriptTitle = script.title,
                            candles = candles,
                            symbolMeta = meta,
                            timeframe = tf,
                            overridesJson = script.inputOverridesJson,
                            series = sharedSeries
                        )
                        else -> {
                        val nativeModel = NativeIndicatorEvaluator.evaluate(
                            scriptId = script.id,
                            scriptTitle = script.title,
                            candles = candles,
                            timeframe = tf,
                            overridesJson = script.inputOverridesJson,
                            series = sharedSeries
                        )
                        nativeModel ?: run {
                            val jobCtx = currentCoroutineContext()
                            val result = pineInterpreter.evaluate(
                                scriptId = script.id,
                                source = script.sourceCode,
                                candles = candles,
                                symbolMeta = meta,
                                timeframe = tf,
                                overridesJson = script.inputOverridesJson,
                                h1Candles = h1,
                                fallbackTitle = script.title,
                                series = sharedSeries,
                                isCancelled = { !jobCtx.isActive }
                            )
                            if (!script.isBuiltIn && script.title.isNotBlank()) {
                                result.copy(scriptTitle = script.title)
                            } else {
                                result
                            }
                        }
                        }
                    }
                    PlotStyleOverrides.applyToModel(rawModel, script.inputOverridesJson)
                }
            }.awaitAll()
        }
        indicatorModelCache[cacheKey] = evaluated
        evaluated
    }

    private suspend fun runIndicatorEvaluation(scripts: List<PineScriptEntity>) {
        val state = _uiState.value
        val candles = state.visibleCandles
        val h1 = state.h1Candles
        val meta = state.activeSymbolMeta
        val tf = state.prefs.activeTimeframe
        val tfCode = state.prefs.effectiveTimeframeSpec.code

        val models = evaluateIndicatorsFor(scripts, candles, h1, meta, tf, tfCode)

        // Guard against writing stale results if the user switched pair/TF while evaluating
        val latest = _uiState.value
        if (latest.activeSymbolMeta.providerId != meta.providerId ||
            !latest.activeSymbolMeta.symbol.equals(meta.symbol, ignoreCase = true) ||
            latest.prefs.effectiveTimeframeSpec.code != tfCode
        ) {
            return
        }
        _uiState.update { it.copy(indicatorModels = models) }

        if (!state.replay.isActive && candles.isNotEmpty() && alertDispatcher.hasEnabledIndicatorAlerts(meta.providerId, meta.symbol)) {
            val prefs = state.prefs
            val (tgToken, tgChatId) = activeTelegramCreds()
            viewModelScope.launch(Dispatchers.IO) {
                val indEv = alertDispatcher.evaluateIndicatorAlerts(
                    providerId = meta.providerId,
                    providerShortName = meta.providerShortName,
                    symbol = meta.symbol,
                    candles = candles,
                    indicatorModels = models,
                    webhookUrl = prefs.webhookUrl,
                    soundEnabled = prefs.alertSoundEnabled,
                    vibrateEnabled = prefs.alertVibrateEnabled,
                    timeframeLabel = prefs.effectiveTimeframeSpec.label,
                    telegramBotToken = tgToken,
                    telegramChatId = tgChatId
                )
                if (indEv != null) {
                    _uiState.update { it.copy(latestAlertBanner = indEv) }
                }
            }
        }
    }

    private fun buildImmediateSymbolMeta(providerId: String, symbol: String): SymbolMeta {
        val customList = customProviders.value
        val shortName = ProviderCatalog.shortNameFor(providerId, customList)
        val found = watchlist.value
            .firstOrNull { it.exchange == providerId && it.symbol.equals(symbol, ignoreCase = true) }
        if (found != null) {
            return SymbolMeta(
                exchange = ExchangeId.fromId(providerId),
                symbol = found.symbol,
                displayName = found.displayName,
                description = found.description,
                assetClass = runCatching { AssetClass.valueOf(found.assetClass) }.getOrDefault(AssetClass.CRYPTO),
                timezone = found.timezone,
                minTick = found.minTick,
                isFavorite = found.isFavorite,
                providerId = providerId,
                providerShortName = shortName
            )
        }
        val lower = symbol.lowercase()
        val spec = ProviderCatalog.findSpec(providerId, customList)
        val isExplicitCryptoPair = symbol.contains("/") || lower.endsWith("usdt") || lower.endsWith("usdc") || lower.endsWith("btc")
        val assetClass = when {
            lower.contains("xau") || lower.contains("gold") || lower.contains("oro") || lower.contains("paxg") -> AssetClass.GOLD
            isForexPair(symbol) -> AssetClass.FOREX
            providerId == ExchangeId.INDICES.id ||
                lower.contains("spx") || lower.contains("ndx") || lower.contains("nas100") ||
                lower.contains("us30") || lower.contains("dji") || lower.contains("dow") || lower.contains("ws30") ||
                lower.contains("dax") || lower.contains("ger40") || lower.contains("ftse") ||
                lower.contains("jp225") || lower.contains("hsi") || lower.contains("asx") ||
                lower.contains("rut") || lower.contains("us2000") || lower == "spy" || lower == "qqq" -> AssetClass.INDEX
            spec != null && spec.defaultAssetClass == AssetClass.INDEX && !lower.contains("btc") && !lower.contains("eth") && !lower.contains("sol") -> AssetClass.INDEX
            spec != null && spec.defaultAssetClass == AssetClass.STOCK && !isExplicitCryptoPair -> AssetClass.STOCK
            else -> AssetClass.CRYPTO
        }
        return SymbolMeta(
            exchange = ExchangeId.fromId(providerId),
            symbol = symbol.uppercase(),
            displayName = symbol.uppercase(),
            description = "$symbol ($shortName)",
            assetClass = assetClass,
            timezone = if (assetClass == AssetClass.INDEX || assetClass == AssetClass.STOCK) "America/New_York" else "UTC",
            minTick = when (assetClass) {
                AssetClass.INDEX -> 0.25
                AssetClass.FOREX -> if (lower.contains("jpy")) 0.001 else 0.0001
                AssetClass.STOCK -> 0.01
                else -> 0.01
            },
            providerId = providerId,
            providerShortName = shortName
        )
    }

    fun selectMarket(providerId: String, symbol: String) {
        val immediateMeta = buildImmediateSymbolMeta(providerId, symbol)
        val curPrefs = _uiState.value.prefs
        val spec = curPrefs.effectiveTimeframeSpec
        _uiState.update { state ->
            state.copy(
                prefs = state.prefs.copy(activeProviderId = providerId, activeSymbol = symbol),
                activeSymbolMeta = immediateMeta,
                selectedDrawingId = null,
                activeDrawingTool = DrawingToolType.NONE
            )
        }
        val key = StreamKey(
            providerId = providerId,
            symbol = symbol,
            timeframeCode = spec.code,
            timeframeMs = spec.ms,
            preferPolling = curPrefs.preferRestPolling,
            historyTargetBars = curPrefs.historyTargetBars
        )
        applyStreamSwitch(key, immediateMeta)
        launchPrefsWrite {
            val meta = resolveSymbolMeta(providerId, symbol)
            _uiState.update { state ->
                if (state.prefs.activeProviderId == providerId &&
                    state.prefs.activeSymbol.equals(symbol, ignoreCase = true)
                ) {
                    state.copy(activeSymbolMeta = meta)
                } else {
                    state
                }
            }
            prefsStore.setActiveMarket(providerId, symbol)
        }
    }

    fun selectTimeframe(tf: Timeframe) {
        selectTimeframeCode(tf.code)
    }

    fun selectTimeframeCode(rawCode: String) {
        val spec = resolveTimeframeSpec(rawCode)
        val approxTf = Timeframe.findByCodeOrNull(spec.code)
            ?: MarketDataRepository.resolveBaseTimeframeFor((spec.ms / 60_000L).toInt().coerceAtLeast(1))
        val curState = _uiState.value
        val curPrefs = curState.prefs
        _uiState.update { state ->
            state.copy(
                prefs = state.prefs.copy(
                    activeTimeframe = approxTf,
                    activeCustomTimeframeCode = if (spec.isCustom) spec.code else null
                ),
                hasUnsavedSessionChanges = true
            )
        }
        val key = StreamKey(
            providerId = curPrefs.activeProviderId,
            symbol = curPrefs.activeSymbol,
            timeframeCode = spec.code,
            timeframeMs = spec.ms,
            preferPolling = curPrefs.preferRestPolling,
            historyTargetBars = curPrefs.historyTargetBars
        )
        applyStreamSwitch(key, curState.activeSymbolMeta)
        launchPrefsWrite {
            prefsStore.setTimeframeCode(spec.code)
        }
    }

    fun addCustomTimeframe(rawInput: String): Boolean {
        val parsed = parseCustomTimeframe(rawInput) ?: return false
        _uiState.update { state ->
            val updatedCustom = if (parsed.isCustom) {
                (state.prefs.customTimeframes + parsed.code).distinct()
            } else {
                state.prefs.customTimeframes
            }
            val approxTf = Timeframe.findByCodeOrNull(parsed.code)
                ?: MarketDataRepository.resolveBaseTimeframeFor((parsed.ms / 60_000L).toInt().coerceAtLeast(1))
            val updatedFavs = state.prefs.favoriteTimeframes + parsed.code
            state.copy(
                prefs = state.prefs.copy(
                    customTimeframes = updatedCustom,
                    activeTimeframe = approxTf,
                    activeCustomTimeframeCode = if (parsed.isCustom) parsed.code else null,
                    favoriteTimeframes = updatedFavs
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            if (parsed.isCustom) {
                prefsStore.addCustomTimeframe(parsed.code)
            }
            prefsStore.setTimeframeCode(parsed.code)
            if (parsed.code !in _uiState.value.prefs.favoriteTimeframes) {
                prefsStore.toggleFavoriteTimeframe(parsed.code)
            }
        }
        return true
    }

    fun removeCustomTimeframe(code: String) {
        val clean = code.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val updatedCustom = state.prefs.customTimeframes.filterNot { it.equals(clean, ignoreCase = true) }
            val wasActiveCustom = state.prefs.activeCustomTimeframeCode?.equals(clean, ignoreCase = true) == true
            state.copy(
                prefs = state.prefs.copy(
                    customTimeframes = updatedCustom,
                    activeCustomTimeframeCode = if (wasActiveCustom) null else state.prefs.activeCustomTimeframeCode,
                    favoriteTimeframes = (state.prefs.favoriteTimeframes - clean).ifEmpty { setOf(Timeframe.M15.code) }
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.removeCustomTimeframe(clean)
        }
    }

    fun toggleFavoriteTimeframe(tf: Timeframe) {
        toggleFavoriteTimeframeCode(tf.code)
    }

    fun toggleFavoriteTimeframeCode(code: String) {
        _uiState.update { state ->
            val current = state.prefs.favoriteTimeframes.toMutableSet()
            if (!current.add(code) && current.size > 1) {
                current.remove(code)
            }
            state.copy(
                prefs = state.prefs.copy(favoriteTimeframes = current),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.toggleFavoriteTimeframe(code)
        }
    }

    fun toggleZenMode() {
        _uiState.update { it.copy(isZenMode = !it.isZenMode) }
    }

    fun setZenMode(enabled: Boolean) {
        _uiState.update { it.copy(isZenMode = enabled) }
    }

    fun cycleWatchlistSymbol(delta: Int) {
        if (delta == 0) return
        val items = watchlist.value
            .sortedWith(compareByDescending<WatchlistEntity> { it.isFavorite }.thenBy { it.sortOrder }.thenBy { it.symbol })
        if (items.size <= 1) return
        val curProvider = _uiState.value.prefs.activeProviderId
        val curSymbol = _uiState.value.activeSymbolMeta.symbol
        val curIdx = items.indexOfFirst {
            it.exchange == curProvider && it.symbol.equals(curSymbol, ignoreCase = true)
        }
        val targetIdx = if (curIdx < 0) {
            if (delta > 0) 0 else items.lastIndex
        } else {
            ((curIdx + delta) % items.size + items.size) % items.size
        }
        val next = items[targetIdx]
        if (next.exchange != curProvider || !next.symbol.equals(curSymbol, ignoreCase = true)) {
            selectMarket(next.exchange, next.symbol)
        }
    }

    fun updateViewport(vp: ChartViewportState) {
        val prev = _viewportState.value
        _viewportState.value = vp
        val scaleChanged = prev.scaleMode != vp.scaleMode
        val invertChanged = prev.invertPriceAxis != vp.invertPriceAxis
        if (scaleChanged || invertChanged) {
            _uiState.update {
                it.copy(
                    prefs = it.prefs.copy(
                        priceScaleMode = vp.scaleMode.code,
                        invertPriceAxis = vp.invertPriceAxis
                    ),
                    hasUnsavedSessionChanges = true
                )
            }
            launchPrefsWrite {
                if (scaleChanged) prefsStore.setPriceScaleMode(vp.scaleMode.code)
                if (invertChanged) prefsStore.setInvertPriceAxis(vp.invertPriceAxis)
            }
        }
    }

    // ── Module 8: Multi-Chart Split Mode & Drawing Symbol Sync ──
    fun updateSecondaryViewport(vp: ChartViewportState) {
        _secondaryViewportState.value = vp
    }

    fun toggleMultiChart() {
        setMultiChartEnabled(!_uiState.value.prefs.multiChartEnabled)
    }

    fun setMultiChartEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(multiChartEnabled = enabled),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setMultiChartEnabled(enabled) }
    }

    fun setSyncDrawingsBySymbol(enabled: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(syncDrawingsBySymbol = enabled),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setSyncDrawingsBySymbol(enabled) }
    }

    fun selectSecondaryMarket(providerId: String, symbol: String) {
        val immediateMeta = buildImmediateSymbolMeta(providerId, symbol)
        _uiState.update { state ->
            state.copy(
                prefs = state.prefs.copy(secondaryProviderId = providerId, secondarySymbol = symbol),
                secondarySymbolMeta = immediateMeta,
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            val meta = resolveSymbolMeta(providerId, symbol)
            _uiState.update { state ->
                if (state.prefs.secondaryProviderId == providerId &&
                    state.prefs.secondarySymbol.equals(symbol, ignoreCase = true)
                ) {
                    state.copy(secondarySymbolMeta = meta)
                } else {
                    state
                }
            }
            prefsStore.setSecondaryMarket(providerId, symbol)
        }
    }

    fun selectSecondaryTimeframe(tf: Timeframe) {
        _uiState.update { state ->
            state.copy(
                prefs = state.prefs.copy(secondaryTimeframe = tf),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setSecondaryTimeframe(tf) }
    }

    fun syncSecondaryToPrimarySymbol() {
        val state = _uiState.value
        selectSecondaryMarket(state.prefs.activeProviderId, state.activeSymbolMeta.symbol)
    }

    fun swapMultiChartPanes() {
        val state = _uiState.value
        val curPrefs = state.prefs
        val newPrimaryProvider = curPrefs.secondaryProviderId
        val newPrimarySymbol = state.secondarySymbolMeta.symbol.ifBlank { curPrefs.secondarySymbol }
        val newPrimaryTf = curPrefs.secondaryTimeframe
        val newSecondaryProvider = curPrefs.activeProviderId
        val newSecondarySymbol = state.activeSymbolMeta.symbol.ifBlank { curPrefs.activeSymbol }
        val newSecondaryTf = curPrefs.activeTimeframe

        val immediatePrimaryMeta = buildImmediateSymbolMeta(newPrimaryProvider, newPrimarySymbol)
        val immediateSecondaryMeta = buildImmediateSymbolMeta(newSecondaryProvider, newSecondarySymbol)
        _uiState.update { cur ->
            cur.copy(
                prefs = cur.prefs.copy(
                    activeProviderId = newPrimaryProvider,
                    activeSymbol = newPrimarySymbol,
                    activeTimeframe = newPrimaryTf,
                    secondaryProviderId = newSecondaryProvider,
                    secondarySymbol = newSecondarySymbol,
                    secondaryTimeframe = newSecondaryTf
                ),
                activeSymbolMeta = immediatePrimaryMeta,
                secondarySymbolMeta = immediateSecondaryMeta,
                selectedDrawingId = null,
                activeDrawingTool = DrawingToolType.NONE,
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            val resolvedPrimary = resolveSymbolMeta(newPrimaryProvider, newPrimarySymbol)
            val resolvedSecondary = resolveSymbolMeta(newSecondaryProvider, newSecondarySymbol)
            _uiState.update { cur ->
                val matchesPrimary = cur.prefs.activeProviderId == newPrimaryProvider &&
                    cur.prefs.activeSymbol.equals(newPrimarySymbol, ignoreCase = true)
                val matchesSecondary = cur.prefs.secondaryProviderId == newSecondaryProvider &&
                    cur.prefs.secondarySymbol.equals(newSecondarySymbol, ignoreCase = true)
                cur.copy(
                    activeSymbolMeta = if (matchesPrimary) resolvedPrimary else cur.activeSymbolMeta,
                    secondarySymbolMeta = if (matchesSecondary) resolvedSecondary else cur.secondarySymbolMeta
                )
            }
            prefsStore.swapPrimaryAndSecondaryMarkets(
                newPrimaryProvider = newPrimaryProvider,
                newPrimarySymbol = newPrimarySymbol,
                newPrimaryTimeframe = newPrimaryTf,
                newSecondaryProvider = newSecondaryProvider,
                newSecondarySymbol = newSecondarySymbol,
                newSecondaryTimeframe = newSecondaryTf
            )
        }
    }

    fun toggleFavorite(item: WatchlistEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistDao().setFavorite(item.exchange, item.symbol, !item.isFavorite)
        }
    }

    fun toggleActiveSymbolFavorite() {
        val state = _uiState.value
        val pid = state.prefs.activeProviderId
        val sym = state.activeSymbolMeta.symbol
        val existing = watchlist.value.firstOrNull {
            it.exchange == pid && it.symbol.equals(sym, ignoreCase = true)
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (existing != null) {
                db.watchlistDao().setFavorite(existing.exchange, existing.symbol, !existing.isFavorite)
            } else {
                val meta = state.activeSymbolMeta
                db.watchlistDao().upsert(
                    WatchlistEntity(
                        exchange = pid,
                        symbol = sym,
                        displayName = meta.displayName,
                        description = meta.description,
                        assetClass = meta.assetClass.name,
                        timezone = meta.timezone,
                        minTick = meta.minTick,
                        isFavorite = true,
                        sortOrder = 0
                    )
                )
            }
        }
    }

    fun removeWatchlistSymbol(item: WatchlistEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistDao().deleteSymbol(item.exchange, item.symbol)
            db.watchlistGroupDao().deleteSymbolFromAllGroups(item.exchange, item.symbol)
            cloudCoordinator.onWatchlistItemDeleted(item)
            val state = _uiState.value
            if (state.prefs.activeProviderId == item.exchange &&
                state.activeSymbolMeta.symbol.equals(item.symbol, ignoreCase = true)
            ) {
                val next = db.watchlistDao().getAll().firstOrNull()
                if (next != null) {
                    prefsStore.setActiveMarket(next.exchange, next.symbol)
                }
            }
        }
    }

    // ── Multi-List Watchlists Actions ──
    fun selectWatchlistGroup(groupId: String) {
        _uiState.update { state ->
            state.copy(prefs = state.prefs.copy(activeWatchlistGroupId = groupId))
        }
        launchPrefsWrite { prefsStore.setActiveWatchlistGroupId(groupId) }
    }

    fun createWatchlistGroup(rawName: String, colorHex: Long) {
        val clean = rawName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.watchlistGroupDao().getGroups()
            val id = "list_${UUID.randomUUID().toString().take(8)}"
            val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
            db.watchlistGroupDao().upsertGroup(
                WatchlistGroupEntity(
                    id = id,
                    name = clean,
                    colorHex = colorHex,
                    sortOrder = nextOrder,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            selectWatchlistGroup(id)
        }
    }

    fun renameWatchlistGroup(groupId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().updateGroupName(groupId, clean)
        }
    }

    fun updateWatchlistGroupColor(groupId: String, colorHex: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().updateGroupColor(groupId, colorHex)
        }
    }

    fun deleteWatchlistGroup(groupId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val groups = db.watchlistGroupDao().getGroups()
            if (groups.size <= 1) return@launch
            val deletedGroup = groups.firstOrNull { it.id == groupId }
            val deletedItems = if (deletedGroup != null) db.watchlistGroupDao().getItemsForGroup(groupId) else emptyList()
            db.watchlistGroupDao().deleteGroupItems(groupId)
            db.watchlistGroupDao().deleteGroup(groupId)
            if (deletedGroup != null) {
                cloudCoordinator.onWatchlistGroupDeleted(deletedGroup, deletedItems)
            }
            val remaining = groups.filter { it.id != groupId }
            if (_uiState.value.prefs.activeWatchlistGroupId == groupId && remaining.isNotEmpty()) {
                selectWatchlistGroup(remaining.first().id)
            }
        }
    }

    fun addSymbolToWatchlistGroup(
        groupId: String,
        providerId: String,
        rawSymbol: String,
        displayNameOverride: String? = null,
        descriptionOverride: String? = null,
        assetClassOverride: AssetClass? = null,
        minTickOverride: Double? = null,
        sectionName: String = ""
    ) {
        val sym = rawSymbol.trim().uppercase()
        if (sym.isEmpty()) return
        val cleanSection = sectionName.trim()
        viewModelScope.launch(Dispatchers.IO) {
            val existingEntity = db.watchlistDao().getAll().firstOrNull {
                it.exchange == providerId && it.symbol.equals(sym, ignoreCase = true)
            }
            if (existingEntity == null) {
                val meta = resolveSymbolMeta(providerId, sym)
                val asset = assetClassOverride ?: meta.assetClass
                val tz = if (asset == AssetClass.INDEX || asset == AssetClass.STOCK) "America/New_York" else "UTC"
                db.watchlistDao().upsert(
                    WatchlistEntity(
                        exchange = providerId,
                        symbol = sym,
                        displayName = displayNameOverride?.takeIf { it.isNotBlank() } ?: meta.displayName,
                        description = descriptionOverride?.takeIf { it.isNotBlank() } ?: meta.description,
                        assetClass = asset.name,
                        timezone = tz,
                        minTick = minTickOverride ?: meta.minTick,
                        isFavorite = false,
                        sortOrder = 50
                    )
                )
            }
            db.watchlistGroupDao().appendGroupItemIfAbsent(groupId, providerId, sym, sectionName = cleanSection)
            val groupName = db.watchlistGroupDao().getGroups().firstOrNull { it.id == groupId }?.name.orEmpty()
            val label = displayNameOverride ?: sym
            _uiState.update {
                it.copy(
                    toastMessage = if (groupName.isNotBlank()) {
                        "$label → $groupName"
                    } else {
                        label
                    }
                )
            }
        }
    }

    fun updateWatchlistItemSection(groupId: String, exchange: String, symbol: String, sectionName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().updateItemSection(groupId, exchange, symbol, sectionName.trim())
        }
    }

    fun renameWatchlistSection(groupId: String, oldSection: String, newSection: String) {
        val cleanNew = newSection.trim()
        if (cleanNew.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().renameSectionInGroup(groupId, oldSection, cleanNew)
        }
    }

    fun updateWatchlistItemFlag(groupId: String, exchange: String, symbol: String, flagColorHex: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().updateItemFlag(groupId, exchange, symbol, flagColorHex)
        }
    }

    fun setWatchlistShowDescriptions(show: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(watchlistShowDescriptions = show)) }
        launchPrefsWrite { prefsStore.setWatchlistShowDescriptions(show) }
    }

    fun setWatchlistShowLogos(show: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(watchlistShowLogos = show)) }
        launchPrefsWrite { prefsStore.setWatchlistShowLogos(show) }
    }

    fun setWatchlistShowFlags(show: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(watchlistShowFlags = show)) }
        launchPrefsWrite { prefsStore.setWatchlistShowFlags(show) }
    }

    fun setWatchlistCompactChange(compact: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(watchlistCompactChange = compact)) }
        launchPrefsWrite { prefsStore.setWatchlistCompactChange(compact) }
    }

    fun toggleWatchlistSectionCollapsed(groupId: String, sectionName: String) {
        val key = "$groupId::$sectionName"
        _uiState.update { state ->
            val next = state.prefs.watchlistCollapsedSections.toMutableSet()
            if (!next.add(key)) next.remove(key)
            state.copy(prefs = state.prefs.copy(watchlistCollapsedSections = next))
        }
        launchPrefsWrite { prefsStore.toggleWatchlistSectionCollapsed(key) }
    }

    fun removeSymbolFromWatchlistGroup(groupId: String, exchange: String, symbol: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.watchlistGroupDao().deleteItemFromGroup(groupId, exchange, symbol)
        }
    }

    fun moveWatchlistGroupItem(groupId: String, exchange: String, symbol: String, delta: Int) {
        if (delta == 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val items = db.watchlistGroupDao().getItemsForGroup(groupId).toMutableList()
            val idx = items.indexOfFirst { it.exchange == exchange && it.symbol.equals(symbol, ignoreCase = true) }
            if (idx < 0) return@launch
            val targetIdx = (idx + delta).coerceIn(0, items.lastIndex)
            if (targetIdx == idx) return@launch
            val moved = items.removeAt(idx)
            items.add(targetIdx, moved)
            val reindexed = items.mapIndexed { orderIdx, item ->
                item.copy(sortOrder = orderIdx)
            }
            db.watchlistGroupDao().replaceGroupOrder(groupId, reindexed)
        }
    }

    fun retryMarketStream() {
        val state = _uiState.value
        val prefs = state.prefs
        val spec = prefs.effectiveTimeframeSpec
        _uiState.update { it.copy(streamHealth = StreamHealth.LOADING, streamError = null) }
        startMarketStream(
            providerId = prefs.activeProviderId,
            meta = state.activeSymbolMeta,
            timeframeCode = spec.code,
            timeframeMs = spec.ms,
            preferPolling = prefs.preferRestPolling,
            targetCount = prefs.historyTargetBars
        )
    }

    fun addCustomSymbol(providerId: String, rawSymbol: String, forSecondaryPane: Boolean = false) {
        val sym = rawSymbol.trim().uppercase()
        if (sym.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val meta = resolveSymbolMeta(providerId, sym)
            db.watchlistDao().upsert(
                WatchlistEntity(
                    exchange = providerId,
                    symbol = sym,
                    displayName = sym,
                    description = "$sym (${meta.providerShortName})",
                    assetClass = meta.assetClass.name,
                    timezone = meta.timezone,
                    minTick = meta.minTick,
                    isFavorite = true,
                    sortOrder = 0
                )
            )
            if (forSecondaryPane) {
                selectSecondaryMarket(providerId, sym)
            } else {
                selectMarket(providerId, sym)
            }
        }
    }

    fun openRemoteSymbol(entry: RemoteSymbolEntry, forSecondaryPane: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val tz = if (entry.assetClass == AssetClass.STOCK || entry.assetClass == AssetClass.INDEX) {
                "America/New_York"
            } else {
                "UTC"
            }
            db.watchlistDao().upsert(
                WatchlistEntity(
                    exchange = entry.providerId,
                    symbol = entry.symbol,
                    displayName = entry.displayName,
                    description = entry.description,
                    assetClass = entry.assetClass.name,
                    timezone = tz,
                    minTick = entry.minTick,
                    isFavorite = false,
                    sortOrder = 50
                )
            )
            if (forSecondaryPane) {
                selectSecondaryMarket(entry.providerId, entry.symbol)
            } else {
                selectMarket(entry.providerId, entry.symbol)
            }
        }
    }

    fun refreshRemoteCatalogs(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val prefs = _uiState.value.prefs
            val conns = apiConnections.value
            val customs = customProviders.value
            val allIds = (ProviderCatalog.builtInProviders.map { it.providerId } +
                customs.map { it.providerId }).toSet()
            val enabledIds = allIds.filterTo(LinkedHashSet()) { pid ->
                ProviderCatalog.isProviderEnabledForSearch(
                    providerId = pid,
                    apiConnections = conns,
                    customProviders = customs,
                    hiddenProviderIds = prefs.hiddenProviderIds,
                    activeProviderId = prefs.activeProviderId
                )
            }
            launch { loadTickersForSet(enabledIds, forceRefresh = forceRefresh) }
            loadCatalogForSet(enabledIds, forceRefresh = forceRefresh)
        }
    }

    fun refreshWatchlistTickers(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val prefs = _uiState.value.prefs
            val conns = apiConnections.value
            val customs = customProviders.value
            val allIds = (ProviderCatalog.builtInProviders.map { it.providerId } +
                customs.map { it.providerId }).toSet()
            val enabledIds = allIds.filterTo(LinkedHashSet()) { pid ->
                ProviderCatalog.isProviderEnabledForSearch(
                    providerId = pid,
                    apiConnections = conns,
                    customProviders = customs,
                    hiddenProviderIds = prefs.hiddenProviderIds,
                    activeProviderId = prefs.activeProviderId
                )
            }
            loadTickersForSet(enabledIds, forceRefresh = forceRefresh)
        }
    }

    private suspend fun loadCatalogForSet(enabledIds: Set<String>, forceRefresh: Boolean) {
        _uiState.update { it.copy(isLoadingCatalog = true) }
        val entries = runCatching {
            catalogService.getCatalogForProviders(enabledIds, forceRefresh)
        }.getOrDefault(emptyList())
        _uiState.update { it.copy(remoteCatalogSymbols = entries, isLoadingCatalog = false) }
    }

    private suspend fun loadTickersForSet(enabledIds: Set<String>, forceRefresh: Boolean) {
        _uiState.update { it.copy(isLoadingTickers = true) }
        val fetched = runCatching {
            catalogService.getTickersForProviders(enabledIds, forceRefresh)
        }.getOrDefault(emptyMap())
        _uiState.update { state ->
            val merged = LinkedHashMap(state.watchlistTickers)
            merged.putAll(fetched)
            state.copy(watchlistTickers = merged, isLoadingTickers = false)
        }
    }

    private fun buildCandleFallbackQuote(
        providerId: String,
        symbol: String,
        candles: List<Candle>,
        timeframeMs: Long,
        existingQuote: MarketTickerQuote?
    ): MarketTickerQuote? {
        val latest = candles.lastOrNull() ?: return existingQuote
        val nowMs = System.currentTimeMillis()
        val freshRestWindow = existingQuote != null &&
            (nowMs - existingQuote.updatedAtMs) < 90_000L &&
            existingQuote.high24h != null
        if (freshRestWindow) {
            if (existingQuote.lastPrice == latest.close) {
                return existingQuote
            }
            val refNet = existingQuote.priceChange24h ?: if (candles.size >= 2) {
                latest.close - candles[candles.size - 2].close
            } else null
            return existingQuote.copy(
                lastPrice = latest.close,
                priceChange24h = refNet,
                updatedAtMs = nowMs
            )
        }

        val lastIdx = candles.lastIndex
        val firstOpenMs = candles.first().openTimeMs
        val windowKey = "${providerId}_${symbol}_${timeframeMs}_${candles.size}_${firstOpenMs}_${latest.openTimeMs}"
        val cachedWindow = cachedFallbackWindow
        val refPrice: Double
        val high24h: Double
        val low24h: Double
        val volQuote: Double

        if (cachedWindow != null && cachedWindow.key == windowKey) {
            refPrice = cachedWindow.refPrice
            high24h = maxOf(cachedWindow.prevHigh, latest.high)
            low24h = minOf(cachedWindow.prevLow, latest.low)
            volQuote = cachedWindow.prevVolQuote + (latest.volume * latest.close)
        } else {
            val cutoffMs = latest.openTimeMs - 24L * 3600_000L
            var windowStartIdx = lastIdx
            var resolvedRef = latest.open
            var prevHigh = Double.NEGATIVE_INFINITY
            var prevLow = Double.POSITIVE_INFINITY
            var prevVolQuote = 0.0

            if (timeframeMs >= 24L * 3600_000L) {
                if (lastIdx >= 1) {
                    val prev = candles[lastIdx - 1]
                    windowStartIdx = lastIdx - 1
                    resolvedRef = prev.close
                    prevHigh = prev.high
                    prevLow = prev.low
                    prevVolQuote = prev.volume * prev.close
                }
            } else {
                var idx = lastIdx - 1
                var foundCutoff = false
                while (idx >= 0) {
                    val c = candles[idx]
                    if (c.openTimeMs >= cutoffMs) {
                        windowStartIdx = idx
                        if (c.high > prevHigh) prevHigh = c.high
                        if (c.low < prevLow) prevLow = c.low
                        prevVolQuote += c.volume * c.close
                        idx--
                    } else {
                        resolvedRef = c.close
                        foundCutoff = true
                        break
                    }
                }
                if (!foundCutoff) {
                    if (lastIdx >= 1 && windowStartIdx == lastIdx) {
                        val prev = candles[lastIdx - 1]
                        if (prev.high > prevHigh) prevHigh = prev.high
                        if (prev.low < prevLow) prevLow = prev.low
                        prevVolQuote += prev.volume * prev.close
                        resolvedRef = prev.open
                    } else {
                        resolvedRef = candles[windowStartIdx].open
                    }
                }
            }
            cachedFallbackWindow = FallbackWindowAggregate(
                key = windowKey,
                refPrice = resolvedRef,
                prevHigh = prevHigh,
                prevLow = prevLow,
                prevVolQuote = prevVolQuote
            )
            refPrice = resolvedRef
            high24h = maxOf(prevHigh, latest.high)
            low24h = minOf(prevLow, latest.low)
            volQuote = prevVolQuote + (latest.volume * latest.close)
        }

        val candleChgPct = if (refPrice > 0.0) ((latest.close - refPrice) / refPrice) * 100.0 else 0.0
        val candleChgNet = if (refPrice > 0.0) latest.close - refPrice else null
        val nextVol = volQuote.takeIf { it > 0.0 }
        if (existingQuote != null &&
            existingQuote.lastPrice == latest.close &&
            existingQuote.high24h == high24h &&
            existingQuote.low24h == low24h &&
            existingQuote.change24hPct == candleChgPct &&
            existingQuote.volume24hQuote == nextVol
        ) {
            return existingQuote
        }
        return MarketTickerQuote(
            providerId = providerId,
            symbol = symbol,
            lastPrice = latest.close,
            change24hPct = candleChgPct,
            priceChange24h = candleChgNet,
            high24h = high24h,
            low24h = low24h,
            volume24hQuote = nextVol
        )
    }

    fun setChartType(type: ChartType) {
        viewModelScope.launch {
            prefsStore.setChartType(type)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun setChartBoxConfig(config: ChartBoxConfig) {
        val sanitized = config.copy(
            atrLength = config.atrLength.coerceIn(2, 100),
            fixedBoxSize = config.fixedBoxSize.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
            reversalAmount = config.reversalAmount.coerceIn(1, 20),
            lineBreakCount = config.lineBreakCount.coerceIn(1, 10)
        )
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    chartBoxSizingMode = sanitized.sizingMode.code,
                    chartBoxAtrLength = sanitized.atrLength,
                    chartBoxFixedSize = sanitized.fixedBoxSize,
                    chartBoxReversalAmount = sanitized.reversalAmount,
                    chartLineBreakCount = sanitized.lineBreakCount
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setChartBoxConfig(sanitized)
        }
    }

    // ── Chart Drawing Tools (Module 1: Undo/Redo, Continuous, Lock, 3-pt, Exact Coords) ──
    private fun pushUndo(action: DrawingUndoAction) {
        if (undoStack.size >= 30) {
            undoStack.removeFirst()
        }
        undoStack.addLast(action)
        redoStack.clear()
        _uiState.update {
            it.copy(canUndoDrawing = undoStack.isNotEmpty(), canRedoDrawing = false)
        }
    }

    private fun syncUndoFlags(selectedId: String? = _uiState.value.selectedDrawingId) {
        _uiState.update {
            it.copy(
                canUndoDrawing = undoStack.isNotEmpty(),
                canRedoDrawing = redoStack.isNotEmpty(),
                selectedDrawingId = selectedId,
                hasUnsavedSessionChanges = true
            )
        }
    }

    fun undoDrawing() {
        val action = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(action)
        viewModelScope.launch(Dispatchers.IO) {
            var nextSel: String? = _uiState.value.selectedDrawingId
            when (action) {
                is DrawingUndoAction.Created -> {
                    db.drawingDao().deleteById(action.entity.id)
                    cloudCoordinator.onDrawingsDeleted(listOf(action.entity))
                    if (nextSel == action.entity.id) nextSel = null
                }
                is DrawingUndoAction.Deleted -> {
                    db.drawingDao().upsert(action.entity)
                    nextSel = action.entity.id
                }
                is DrawingUndoAction.Updated -> {
                    db.drawingDao().upsert(action.before)
                    nextSel = action.before.id
                }
                is DrawingUndoAction.BatchCleared -> {
                    action.items.forEach { db.drawingDao().upsert(it) }
                }
            }
            syncUndoFlags(nextSel)
        }
    }

    fun redoDrawing() {
        val action = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(action)
        viewModelScope.launch(Dispatchers.IO) {
            var nextSel: String? = _uiState.value.selectedDrawingId
            when (action) {
                is DrawingUndoAction.Created -> {
                    db.drawingDao().upsert(action.entity)
                    nextSel = action.entity.id
                }
                is DrawingUndoAction.Deleted -> {
                    db.drawingDao().deleteById(action.entity.id)
                    cloudCoordinator.onDrawingsDeleted(listOf(action.entity))
                    if (nextSel == action.entity.id) nextSel = null
                }
                is DrawingUndoAction.Updated -> {
                    db.drawingDao().upsert(action.after)
                    nextSel = action.after.id
                }
                is DrawingUndoAction.BatchCleared -> {
                    action.items.forEach { db.drawingDao().deleteById(it.id) }
                    cloudCoordinator.onDrawingsDeleted(action.items)
                    nextSel = null
                }
            }
            syncUndoFlags(nextSel)
        }
    }

    fun toggleContinuousDrawingMode() {
        _uiState.update { it.copy(continuousDrawingMode = !it.continuousDrawingMode) }
    }

    fun setDirectDrawMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(directDrawMode = enabled),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setDirectDrawMode(enabled) }
    }

    fun toggleDirectDrawMode() {
        setDirectDrawMode(!_uiState.value.prefs.directDrawMode)
    }

    fun cycleDrawingStrokeWidth() {
        val cur = _uiState.value.prefs.drawingStrokeWidth
        val next = when {
            cur < 2.0f -> 2.5f
            cur < 3.4f -> 4.0f
            else -> 1.5f
        }
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(drawingStrokeWidth = next),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setDrawingStrokeWidth(next) }
    }

    fun setDrawingAngleSnap(enabled: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(drawingAngleSnap = enabled),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setDrawingAngleSnap(enabled) }
    }

    fun toggleDrawingAngleSnap() {
        setDrawingAngleSnap(!_uiState.value.prefs.drawingAngleSnap)
    }

    fun setShowFloatingDrawingRail(show: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(showFloatingDrawingRail = show),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setShowFloatingDrawingRail(show) }
    }

    fun toggleFloatingDrawingRail() {
        setShowFloatingDrawingRail(!_uiState.value.prefs.showFloatingDrawingRail)
    }

    fun setFloatingRailHorizontal(horizontal: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(floatingRailHorizontal = horizontal),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setFloatingRailHorizontal(horizontal) }
    }

    fun setFloatingRailOffset(offsetX: Int, offsetY: Int) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    floatingRailOffsetX = offsetX,
                    floatingRailOffsetY = offsetY
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setFloatingRailOffset(offsetX, offsetY) }
    }

    fun setDrawingTool(tool: DrawingToolType) {
        if (tool != DrawingToolType.NONE && _uiState.value.prefs.hideAllDrawings) {
            setHideAllDrawings(false)
        }
        _uiState.update { state ->
            val updatedRecents = if (tool != DrawingToolType.NONE) {
                (listOf(tool.name) + state.recentDrawingTools.filterNot { it == tool.name }).take(6)
            } else {
                state.recentDrawingTools
            }
            state.copy(
                activeDrawingTool = tool,
                selectedDrawingId = null,
                recentDrawingTools = updatedRecents,
                prefs = if (tool != DrawingToolType.NONE) {
                    state.prefs.copy(recentDrawingTools = updatedRecents)
                } else {
                    state.prefs
                }
            )
        }
        if (tool != DrawingToolType.NONE) {
            launchPrefsWrite { prefsStore.recordRecentDrawingTool(tool.name) }
        }
    }

    fun selectDrawing(id: String?) {
        _uiState.update { it.copy(selectedDrawingId = id) }
    }

    fun setHideAllDrawings(hidden: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(hideAllDrawings = hidden),
                selectedDrawingId = if (hidden) null else it.selectedDrawingId,
                activeDrawingTool = if (hidden) DrawingToolType.NONE else it.activeDrawingTool,
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setHideAllDrawings(hidden)
        }
    }

    fun toggleHideAllDrawings() {
        setHideAllDrawings(!_uiState.value.prefs.hideAllDrawings)
    }

    fun setLockAllDrawings(locked: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(lockAllDrawings = locked),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setLockAllDrawings(locked)
        }
    }

    fun toggleLockAllDrawings() {
        setLockAllDrawings(!_uiState.value.prefs.lockAllDrawings)
    }

    fun jumpToDrawing(drawingId: String) {
        val drawing = currentDrawings.value.firstOrNull { it.id == drawingId } ?: return
        val state = _uiState.value
        if (state.prefs.hideAllDrawings) {
            setHideAllDrawings(false)
        }
        val candles = state.visibleCandles
        if (candles.isNotEmpty()) {
            val tfMs = state.prefs.activeTimeframe.ms
            val tool = DrawingToolType.fromName(drawing.toolType)
            val targetMs = if (tool.isSinglePoint) drawing.timeMs1 else (drawing.timeMs1 + drawing.timeMs2) / 2L
            val targetBarF = DrawingMath.timeToBarFloat(candles, targetMs, tfMs)
            val curVp = _viewportState.value
            val spacing = curVp.barSpacingPx.coerceIn(3f, 64f)
            val estPlotWidth = 900f
            val visibleHalfBars = (estPlotWidth / spacing) * 0.5f
            val desiredRightEdgeBar = targetBarF + visibleHalfBars
            val rawOffset = desiredRightEdgeBar - (candles.size - 1).toFloat()
            val clamped = ChartGeometry.clampRightOffset(
                rightOffset = rawOffset,
                totalBars = candles.size,
                plotWidth = estPlotWidth,
                barSpacingPx = spacing
            )
            _viewportState.update { it.copy(rightOffsetBars = clamped) }
        }
        _uiState.update { it.copy(selectedDrawingId = drawingId, activeDrawingTool = DrawingToolType.NONE) }
    }

    fun cycleDrawingLineStyle() {
        val next = when (_uiState.value.drawingLineStyle) {
            DrawingLineStyle.SOLID -> DrawingLineStyle.DASHED
            DrawingLineStyle.DASHED -> DrawingLineStyle.DOTTED
            DrawingLineStyle.DOTTED -> DrawingLineStyle.SOLID
        }
        _uiState.update { it.copy(drawingLineStyle = next) }
    }

    fun setDrawingColor(colorHex: Long) {
        viewModelScope.launch {
            prefsStore.setDrawingColor(colorHex)
        }
    }

    private fun findDrawingById(id: String): ChartDrawingEntity? =
        currentDrawings.value.firstOrNull { it.id == id }
            ?: secondaryDrawings.value.firstOrNull { it.id == id }

    fun onDrawingCreated(anchor: DrawingAnchorDragState) {
        if (anchor.toolType.isNotePromptTool) {
            pendingNoteFromSecondaryPane = false
            _uiState.update { it.copy(pendingNoteAnchor = anchor) }
            return
        }
        saveDrawingFromAnchor(anchor, label = "")
    }

    fun onSecondaryDrawingCreated(anchor: DrawingAnchorDragState) {
        if (anchor.toolType.isNotePromptTool) {
            pendingNoteFromSecondaryPane = true
            _uiState.update { it.copy(pendingNoteAnchor = anchor) }
            return
        }
        val state = _uiState.value
        saveDrawingFromAnchor(
            anchor = anchor,
            label = "",
            targetProviderId = state.prefs.secondaryProviderId,
            targetSymbol = state.secondarySymbolMeta.symbol,
            candlesForPlacement = state.secondaryCandles,
            tfMsOverride = state.prefs.secondaryTimeframe.ms,
            existingDrawings = secondaryDrawings.value
        )
    }

    fun confirmTextNote(text: String) {
        val pending = _uiState.value.pendingNoteAnchor ?: return
        val isSecondary = pendingNoteFromSecondaryPane
        pendingNoteFromSecondaryPane = false
        _uiState.update { it.copy(pendingNoteAnchor = null) }
        val state = _uiState.value
        if (isSecondary) {
            saveDrawingFromAnchor(
                anchor = pending,
                label = text.trim(),
                targetProviderId = state.prefs.secondaryProviderId,
                targetSymbol = state.secondarySymbolMeta.symbol,
                candlesForPlacement = state.secondaryCandles,
                tfMsOverride = state.prefs.secondaryTimeframe.ms,
                existingDrawings = secondaryDrawings.value
            )
        } else {
            saveDrawingFromAnchor(pending, label = text.trim())
        }
    }

    fun dismissTextNote() {
        pendingNoteFromSecondaryPane = false
        _uiState.update { it.copy(pendingNoteAnchor = null) }
    }

    private fun saveDrawingFromAnchor(
        anchor: DrawingAnchorDragState,
        label: String,
        targetProviderId: String = _uiState.value.prefs.activeProviderId,
        targetSymbol: String = _uiState.value.activeSymbolMeta.symbol,
        candlesForPlacement: List<Candle> = _uiState.value.visibleCandles,
        tfMsOverride: Long = _uiState.value.prefs.activeTimeframe.ms,
        existingDrawings: List<ChartDrawingEntity> = currentDrawings.value
    ) {
        val state = _uiState.value
        val minTick = if (targetSymbol.equals(state.secondarySymbolMeta.symbol, ignoreCase = true) &&
            targetProviderId == state.prefs.secondaryProviderId
        ) {
            state.secondarySymbolMeta.minTick
        } else {
            state.activeSymbolMeta.minTick
        }
        val tfMs = tfMsOverride
        var finalT2 = anchor.timeMs2
        var finalP2 = anchor.price2
        var finalP3 = anchor.price3
        var finalT3 = anchor.timeMs3

        if (anchor.toolType == DrawingToolType.LONG_POSITION || anchor.toolType == DrawingToolType.SHORT_POSITION) {
            val isLong = anchor.toolType == DrawingToolType.LONG_POSITION
            if (anchor.price3 == 0.0 && kotlin.math.abs(anchor.price2 - anchor.price1) <= minTick) {
                val barIdx = DrawingMath.timeToBarFloat(candlesForPlacement, anchor.timeMs1, tfMs).toInt()
                val (tp, sl, t2) = DrawingMath.computeDefaultLongShortPlacement(
                    isLong = isLong,
                    entryPrice = anchor.price1,
                    timeMs1 = anchor.timeMs1,
                    candles = candlesForPlacement,
                    barIdx = barIdx,
                    timeframeMs = tfMs,
                    minTick = minTick
                )
                finalP2 = tp
                finalP3 = sl
                finalT2 = t2
            } else {
                val (sl, tp) = DrawingMath.computeLongShortTargets(isLong, anchor.price1, anchor.price2, anchor.price3, minTick)
                finalP2 = tp
                finalP3 = sl
                if (kotlin.math.abs(finalT2 - anchor.timeMs1) < tfMs * 3L) {
                    finalT2 = anchor.timeMs1 + tfMs * 10L
                }
            }
        } else if ((anchor.toolType.supportsOffsetParallelChannel || anchor.toolType.isPitchforkTool) && finalP3 == 0.0) {
            finalP3 = anchor.price1 + DrawingMath.computeChannelDeltaPrice(anchor.price1, anchor.price2, 0.0)
        } else if ((anchor.toolType == DrawingToolType.FIB_EXTENSION ||
                anchor.toolType == DrawingToolType.TREND_BASED_FIB_TIME ||
                anchor.toolType == DrawingToolType.FIB_WEDGE ||
                anchor.toolType == DrawingToolType.TRIANGLE ||
                anchor.toolType == DrawingToolType.ROTATED_RECTANGLE ||
                anchor.toolType == DrawingToolType.PROJECTION ||
                anchor.toolType == DrawingToolType.DISJOINT_CHANNEL) && finalP3 == 0.0
        ) {
            finalP3 = (anchor.price1 + anchor.price2) * 0.5
        }
        if (anchor.toolType.supportsFreeTimeThirdAnchor && finalT3 <= 0L) {
            finalT3 = ((anchor.timeMs1 + finalT2) / 2L)
        }
        val pointsJson = if ((anchor.toolType.isFreehand ||
                anchor.toolType.isMultiVertexPattern ||
                anchor.toolType.isVariablePolyline) &&
            anchor.strokePoints.isNotEmpty()
        ) {
            DrawingJsonCodec.encodePointsJson(anchor.strokePoints)
        } else {
            "[]"
        }
        val nextZOrder = (existingDrawings.maxOfOrNull { it.zOrder } ?: 0) + 1

        val effectiveStyleConfig = if (anchor.toolType == DrawingToolType.LONG_POSITION || anchor.toolType == DrawingToolType.SHORT_POSITION) {
            anchor.styleConfig.withPositionColorsFromPrefs(
                state.prefs.posProfitColorHex,
                state.prefs.posLossColorHex,
                state.prefs.posEntryColorHex
            )
        } else {
            anchor.styleConfig
        }

        val entity = ChartDrawingEntity(
            id = UUID.randomUUID().toString(),
            exchange = targetProviderId,
            symbol = targetSymbol,
            toolType = anchor.toolType.name,
            timeMs1 = anchor.timeMs1,
            price1 = anchor.price1,
            timeMs2 = finalT2,
            price2 = finalP2,
            colorHex = state.prefs.drawingColorHex,
            strokeWidth = state.prefs.drawingStrokeWidth.coerceIn(1f, 8f),
            lineStyle = state.drawingLineStyle.name,
            labelText = label,
            createdAtMs = System.currentTimeMillis(),
            price3 = finalP3,
            isLocked = false,
            timeMs3 = finalT3,
            pointsJson = pointsJson,
            styleConfigJson = effectiveStyleConfig.toJson(),
            paneId = anchor.paneId,
            zOrder = if (anchor.zOrder > 0) anchor.zOrder else nextZOrder,
            timeframeVisibilityJson = DrawingJsonCodec.encodeTimeframeVisibility(anchor.timeframeVisibility)
        )
        pushUndo(DrawingUndoAction.Created(entity))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(entity)
            _uiState.update { cur ->
                val keepActive = cur.continuousDrawingMode || anchor.toolType.isFreehand
                cur.copy(
                    activeDrawingTool = if (keepActive) anchor.toolType else DrawingToolType.NONE,
                    selectedDrawingId = if (keepActive) null else entity.id,
                    hasUnsavedSessionChanges = true
                )
            }
        }
    }

    fun updateDrawingAnchors(
        id: String,
        t1: Long,
        p1: Double,
        t2: Long,
        p2: Double,
        p3: Double,
        t3: Long? = null,
        pointsJson: String? = null
    ) {
        if (_uiState.value.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val updatedLabel = if (DrawingToolType.fromName(existing.toolType).isFreehand && existing.labelText.startsWith("BRUSH:")) {
            DrawingMath.shiftBrushPoints(existing.labelText, t1 - existing.timeMs1, p1 - existing.price1)
        } else {
            existing.labelText
        }
        val nextPointsJson = pointsJson ?: existing.pointsJson
        val updated = existing.copy(
            timeMs1 = t1,
            price1 = p1,
            timeMs2 = t2,
            price2 = p2,
            price3 = p3,
            timeMs3 = t3 ?: existing.timeMs3,
            labelText = updatedLabel,
            pointsJson = nextPointsJson
        )
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun nudgeSelectedDrawing(deltaBars: Int, deltaTicks: Int) {
        if (_uiState.value.prefs.lockAllDrawings) return
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val state = _uiState.value
        val candles = state.visibleCandles
        val visibleRange = if (candles.isNotEmpty()) {
            val hi = candles.maxOf { it.high }
            val lo = candles.minOf { it.low }
            (hi - lo).coerceAtLeast(state.activeSymbolMeta.minTick * 10.0)
        } else {
            existing.price1 * 0.02
        }
        val priceStep = kotlin.math.max(state.activeSymbolMeta.minTick, visibleRange * 0.008)
        val deltaPrice = deltaTicks.toDouble() * priceStep
        val updated = DrawingMath.nudgeDrawingBy(
            entity = existing,
            deltaBars = deltaBars,
            deltaPrice = deltaPrice,
            timeframeMs = state.prefs.activeTimeframe.ms
        )
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun toggleDrawingLockById(id: String) {
        val existing = findDrawingById(id) ?: return
        val updated = existing.copy(isLocked = !existing.isLocked)
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun toggleDrawingVisibilityById(id: String) {
        val existing = findDrawingById(id) ?: return
        val cfg = DrawingStyleConfig.fromJson(existing.styleConfigJson)
        val updated = existing.copy(styleConfigJson = cfg.copy(isHidden = !cfg.isHidden).toJson())
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun deleteDrawingById(id: String) {
        val existing = findDrawingById(id) ?: return
        pushUndo(DrawingUndoAction.Deleted(existing))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().deleteById(id)
            cloudCoordinator.onDrawingsDeleted(listOf(existing))
            _uiState.update {
                val base = if (it.selectedDrawingId == id) it.copy(selectedDrawingId = null) else it
                base.copy(hasUnsavedSessionChanges = true)
            }
        }
    }

    fun toggleSelectedDrawingLock() {
        val id = _uiState.value.selectedDrawingId ?: return
        toggleDrawingLockById(id)
    }

    fun requestEditDrawingCoords(id: String) {
        _uiState.update { it.copy(editingDrawingCoordsId = id) }
    }

    fun confirmEditDrawingCoords(p1: Double, p2: Double?, p3: Double?) {
        val id = _uiState.value.editingDrawingCoordsId ?: return
        _uiState.update { it.copy(editingDrawingCoordsId = null) }
        if (_uiState.value.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val updated = existing.copy(
            price1 = p1,
            price2 = p2 ?: existing.price2,
            price3 = p3 ?: existing.price3
        )
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun confirmEditDrawingFull(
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
    ) {
        val id = _uiState.value.editingDrawingCoordsId ?: return
        _uiState.update { it.copy(editingDrawingCoordsId = null) }
        if (_uiState.value.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val nextPointsJson = if (points != null && points.isNotEmpty()) {
            DrawingJsonCodec.encodePointsJson(points)
        } else {
            existing.pointsJson
        }
        val finalT1 = if (points != null && points.isNotEmpty()) points.first().first else timeMs1
        val finalP1 = if (points != null && points.isNotEmpty()) points.first().second else price1
        val finalT2 = if (points != null && points.isNotEmpty()) points.last().first else timeMs2
        var finalP2 = if (points != null && points.isNotEmpty()) points.last().second else price2
        var finalP3 = price3
        val tool = DrawingToolType.fromName(existing.toolType)
        if (tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION) {
            val (normSl, normTp) = DrawingMath.computeLongShortTargets(
                isLong = tool == DrawingToolType.LONG_POSITION,
                entry = finalP1,
                price2 = finalP2,
                price3 = finalP3,
                minTick = _uiState.value.activeSymbolMeta.minTick
            )
            finalP2 = normTp
            finalP3 = normSl
        }
        val updated = existing.copy(
            timeMs1 = finalT1,
            price1 = finalP1,
            timeMs2 = finalT2,
            price2 = finalP2,
            timeMs3 = timeMs3,
            price3 = finalP3,
            pointsJson = nextPointsJson,
            zOrder = zOrder,
            timeframeVisibilityJson = DrawingJsonCodec.encodeTimeframeVisibility(tfVisibility),
            styleConfigJson = styleConfig.toJson()
        )
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun updateDrawingZOrder(id: String, delta: Int) {
        val existing = findDrawingById(id) ?: return
        val maxZ = currentDrawings.value.maxOfOrNull { it.zOrder } ?: 0
        val minZ = currentDrawings.value.minOfOrNull { it.zOrder } ?: 0
        val nextZ = when {
            delta >= 999 -> maxZ + 1
            delta <= -999 -> minZ - 1
            else -> existing.zOrder + delta
        }
        val updated = existing.copy(zOrder = nextZ)
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun dismissEditDrawingCoords() {
        _uiState.update { it.copy(editingDrawingCoordsId = null) }
    }

    fun updateSelectedDrawingColor(colorHex: Long) {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val updated = existing.copy(colorHex = colorHex)
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun cycleSelectedDrawingLineStyle() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val next = when (DrawingLineStyle.fromName(existing.lineStyle)) {
            DrawingLineStyle.SOLID -> DrawingLineStyle.DASHED
            DrawingLineStyle.DASHED -> DrawingLineStyle.DOTTED
            DrawingLineStyle.DOTTED -> DrawingLineStyle.SOLID
        }
        val updated = existing.copy(lineStyle = next.name)
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun cycleSelectedDrawingStrokeWidth() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val next = when {
            existing.strokeWidth < 2f -> 2.5f
            existing.strokeWidth < 3.5f -> 4f
            else -> 1f
        }
        val updated = existing.copy(strokeWidth = next)
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun requestEditDrawingNote(id: String) {
        _uiState.update { it.copy(editingDrawingNoteId = id) }
    }

    fun confirmEditDrawingNote(label: String) {
        val id = _uiState.value.editingDrawingNoteId ?: return
        _uiState.update { it.copy(editingDrawingNoteId = null) }
        val existing = findDrawingById(id) ?: return
        val updated = existing.copy(labelText = label.trim())
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun dismissEditDrawingNote() {
        _uiState.update { it.copy(editingDrawingNoteId = null) }
    }

    fun duplicateSelectedDrawing() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val candles = _uiState.value.visibleCandles
        val minP = candles.minOfOrNull { it.low } ?: existing.price1
        val maxP = candles.maxOfOrNull { it.high } ?: existing.price1
        val priceOffset = ((maxP - minP) * 0.025).takeIf { it > 0.0 } ?: (existing.price1 * 0.002)
        val timeOffset = _uiState.value.prefs.activeTimeframe.ms * 2L
        val shiftedPointsJson = if (existing.pointsJson.isNotBlank() && existing.pointsJson != "[]") {
            DrawingJsonCodec.shiftPointsJson(existing.pointsJson, timeOffset, priceOffset)
        } else existing.pointsJson
        val shiftedLabel = if (DrawingToolType.fromName(existing.toolType).isFreehand && existing.labelText.startsWith("BRUSH:")) {
            DrawingMath.shiftBrushPoints(existing.labelText, timeOffset, priceOffset)
        } else existing.labelText
        val nextZ = (currentDrawings.value.maxOfOrNull { it.zOrder } ?: 0) + 1
        val clone = existing.copy(
            id = UUID.randomUUID().toString(),
            timeMs1 = existing.timeMs1 + timeOffset,
            price1 = existing.price1 + priceOffset,
            timeMs2 = existing.timeMs2 + timeOffset,
            price2 = existing.price2 + priceOffset,
            price3 = if (existing.price3 != 0.0) existing.price3 + priceOffset else 0.0,
            isLocked = false,
            timeMs3 = if (existing.timeMs3 > 0L) existing.timeMs3 + timeOffset else 0L,
            pointsJson = shiftedPointsJson,
            labelText = shiftedLabel,
            zOrder = nextZ,
            createdAtMs = System.currentTimeMillis()
        )
        pushUndo(DrawingUndoAction.Created(clone))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(clone)
            _uiState.update { it.copy(selectedDrawingId = clone.id, hasUnsavedSessionChanges = true) }
        }
    }

    fun deleteSelectedDrawing() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id)
        if (existing != null) {
            pushUndo(DrawingUndoAction.Deleted(existing))
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().deleteById(id)
            existing?.let { cloudCoordinator.onDrawingsDeleted(listOf(it)) }
            _uiState.update { it.copy(selectedDrawingId = null, hasUnsavedSessionChanges = true) }
        }
    }

    fun clearMarketDrawings() {
        val state = _uiState.value
        val items = currentDrawings.value
        if (items.isNotEmpty()) {
            pushUndo(DrawingUndoAction.BatchCleared(items))
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().clearForMarket(state.prefs.activeProviderId, state.activeSymbolMeta.symbol)
            if (items.isNotEmpty()) cloudCoordinator.onDrawingsDeleted(items)
            _uiState.update { it.copy(selectedDrawingId = null, hasUnsavedSessionChanges = true) }
        }
    }

    fun clearAllDrawings() {
        val items = currentDrawings.value
        if (items.isNotEmpty()) {
            pushUndo(DrawingUndoAction.BatchCleared(items))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val allDrawings = db.drawingDao().getAll()
            db.drawingDao().clearAll()
            if (allDrawings.isNotEmpty()) cloudCoordinator.onDrawingsDeleted(allDrawings)
            _uiState.update { it.copy(selectedDrawingId = null, toastMessage = "Dibujos eliminados", hasUnsavedSessionChanges = true) }
        }
    }

    fun applyStyleConfigToSelectedDrawing(styleConfig: DrawingStyleConfig) {
        val id = _uiState.value.selectedDrawingId ?: return
        if (_uiState.value.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val updated = existing.copy(styleConfigJson = styleConfig.toJson())
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun setDefaultPositionColors(
        profitHex: Long,
        lossHex: Long,
        entryHex: Long,
        showToast: Boolean = true
    ) {
        val safeProfit = profitHex.coerceAtLeast(0L)
        val safeLoss = lossHex.coerceAtLeast(0L)
        val safeEntry = entryHex.coerceAtLeast(0L)
        val msg = if (showToast) {
            com.example.i18n.stringsFor(_uiState.value.prefs.language).drawPosColorDefaultSavedMsg
        } else null
        _uiState.update { cur ->
            cur.copy(
                prefs = cur.prefs.copy(
                    posProfitColorHex = safeProfit,
                    posLossColorHex = safeLoss,
                    posEntryColorHex = safeEntry
                ),
                hasUnsavedSessionChanges = true,
                toastMessage = msg ?: cur.toastMessage
            )
        }
        launchPrefsWrite {
            prefsStore.setPositionColors(safeProfit, safeLoss, safeEntry)
        }
    }

    fun cycleSelectedDrawingRiskPercent() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val cfg = DrawingStyleConfig.fromJson(existing.styleConfigJson)
        val nextRisk = when {
            cfg.riskPercent < 0.8 -> 1.0
            cfg.riskPercent < 1.5 -> 2.0
            cfg.riskPercent < 3.5 -> 5.0
            else -> 0.5
        }
        applyStyleConfigToSelectedDrawing(cfg.copy(riskPercent = nextRisk))
    }

    fun toggleSelectedDrawingExtendRight() {
        val id = _uiState.value.selectedDrawingId ?: return
        val existing = findDrawingById(id) ?: return
        val cfg = DrawingStyleConfig.fromJson(existing.styleConfigJson)
        applyStyleConfigToSelectedDrawing(cfg.copy(extendRight = !cfg.extendRight))
    }

    fun toggleSelectedDrawingTimeframeScope() {
        val id = _uiState.value.selectedDrawingId ?: return
        if (_uiState.value.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val nextJson = DrawingMath.toggleTimeframeScope(
            currentJson = existing.timeframeVisibilityJson,
            activeTimeframe = _uiState.value.prefs.activeTimeframe
        )
        val updated = existing.copy(timeframeVisibilityJson = nextJson)
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun applyDrawingTemplateToSelected(template: DrawingTemplate) {
        val state = _uiState.value
        val msgPrefix = com.example.i18n.stringsFor(state.prefs.language).drawTemplateAppliedMsg
        val lineStyle = DrawingLineStyle.fromName(template.lineStyle)
        _uiState.update { cur ->
            cur.copy(
                drawingLineStyle = lineStyle,
                prefs = cur.prefs.copy(
                    drawingColorHex = template.colorHex,
                    drawingStrokeWidth = template.strokeWidth.coerceIn(1f, 8f)
                ),
                hasUnsavedSessionChanges = true,
                toastMessage = "$msgPrefix: ${template.name}"
            )
        }
        launchPrefsWrite {
            prefsStore.setDrawingColor(template.colorHex)
            prefsStore.setDrawingStrokeWidth(template.strokeWidth.coerceIn(1f, 8f))
        }

        val id = state.selectedDrawingId ?: return
        if (state.prefs.lockAllDrawings) return
        val existing = findDrawingById(id) ?: return
        if (existing.isLocked) return
        val updated = existing.copy(
            colorHex = template.colorHex,
            strokeWidth = template.strokeWidth.coerceIn(1f, 8f),
            lineStyle = lineStyle.name,
            styleConfigJson = template.styleConfig.toJson()
        )
        if (updated == existing) return
        pushUndo(DrawingUndoAction.Updated(existing, updated))
        viewModelScope.launch(Dispatchers.IO) {
            db.drawingDao().upsert(updated)
        }
    }

    fun saveSelectedDrawingAsTemplate(name: String) {
        val cleanName = name.trim().ifBlank { "Plantilla" }
        val state = _uiState.value
        val selected = state.selectedDrawingId?.let { id -> findDrawingById(id) }
        val newTemplate = if (selected != null) {
            DrawingTemplate(
                id = "custom_tpl_${UUID.randomUUID()}",
                name = cleanName,
                toolType = selected.toolType,
                colorHex = selected.colorHex,
                strokeWidth = selected.strokeWidth.coerceIn(1f, 8f),
                lineStyle = selected.lineStyle,
                styleConfig = DrawingStyleConfig.fromJson(selected.styleConfigJson),
                isBuiltIn = false
            )
        } else {
            DrawingTemplate(
                id = "custom_tpl_${UUID.randomUUID()}",
                name = cleanName,
                toolType = state.activeDrawingTool.name,
                colorHex = state.prefs.drawingColorHex,
                strokeWidth = state.prefs.drawingStrokeWidth.coerceIn(1f, 8f),
                lineStyle = state.drawingLineStyle.name,
                styleConfig = DrawingStyleConfig(),
                isBuiltIn = false
            )
        }
        val current = TemplateJsonCodec.decodeDrawingTemplates(state.prefs.customDrawingTemplatesJson)
        val encoded = TemplateJsonCodec.encodeDrawingTemplates(listOf(newTemplate) + current.filterNot { it.name.equals(cleanName, ignoreCase = true) })
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(customDrawingTemplatesJson = encoded),
                hasUnsavedSessionChanges = true,
                toastMessage = cleanName
            )
        }
        launchPrefsWrite { prefsStore.setCustomDrawingTemplatesJson(encoded) }
    }

    fun deleteDrawingTemplate(templateId: String) {
        val state = _uiState.value
        val current = TemplateJsonCodec.decodeDrawingTemplates(state.prefs.customDrawingTemplatesJson)
        val filtered = current.filterNot { it.id == templateId }
        val encoded = TemplateJsonCodec.encodeDrawingTemplates(filtered)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(customDrawingTemplatesJson = encoded),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setCustomDrawingTemplatesJson(encoded) }
    }

    // ── Brokers, Exchanges & Custom API Engine ──
    fun clearAuthTestResult() {
        _uiState.update { it.copy(lastAuthTestResult = null) }
    }

    fun saveProviderCredentials(providerId: String, creds: Map<String, String>, env: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val encrypted = LocalCredentialCrypto.encryptMap(creds)
            val existing = db.apiConnectionDao().getById(providerId)
            val entity = ApiConnectionEntity(
                providerId = providerId,
                encryptedPayload = encrypted,
                environment = env,
                enabled = true,
                lastTestStatus = existing?.lastTestStatus ?: "UNTESTED",
                lastTestMessage = existing?.lastTestMessage ?: "",
                accountSummary = existing?.accountSummary ?: "",
                updatedAtMs = System.currentTimeMillis()
            )
            db.apiConnectionDao().upsert(entity)
            _uiState.update { it.copy(toastMessage = "Credenciales guardadas con cifrado local") }
            val prefs = _uiState.value.prefs
            if (prefs.activeProviderId.equals(providerId, ignoreCase = true)) {
                val tfSpec = prefs.effectiveTimeframeSpec
                startMarketStream(providerId, _uiState.value.activeSymbolMeta, tfSpec.code, tfSpec.ms, prefs.preferRestPolling, prefs.historyTargetBars)
                syncOpenPositionsPolling(
                    providerId,
                    _uiState.value.activeSymbolMeta.symbol.ifBlank { prefs.activeSymbol },
                    forceReset = true
                )
            }
        }
    }

    fun testProviderConnection(
        providerId: String,
        creds: Map<String, String>,
        env: String,
        customSpec: CustomProviderEntity? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isTestingConnection = true, lastAuthTestResult = null) }
            val res = ExchangeAuthTester.testConnection(
                providerId = providerId,
                creds = creds,
                isDemo = env.equals("DEMO", ignoreCase = true),
                customSpec = customSpec
            )
            val existing = db.apiConnectionDao().getById(providerId)
            if (existing != null) {
                db.apiConnectionDao().upsert(
                    existing.copy(
                        environment = env,
                        lastTestStatus = res.statusCode,
                        lastTestMessage = res.message,
                        accountSummary = res.accountSummary,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update { it.copy(isTestingConnection = false, lastAuthTestResult = res) }
            if (isPositionManagementSupported(providerId)) {
                val prefs = _uiState.value.prefs
                if (prefs.activeProviderId.equals(providerId, ignoreCase = true)) {
                    syncOpenPositionsPolling(
                        providerId,
                        _uiState.value.activeSymbolMeta.symbol.ifBlank { prefs.activeSymbol },
                        forceReset = true
                    )
                }
            }
        }
    }

    fun deleteProviderCredentials(providerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.apiConnectionDao().deleteById(providerId)
            _uiState.update { it.copy(lastAuthTestResult = null, toastMessage = "Credenciales eliminadas") }
            if (isPositionManagementSupported(providerId)) {
                val prefs = _uiState.value.prefs
                if (prefs.activeProviderId.equals(providerId, ignoreCase = true)) {
                    syncOpenPositionsPolling(providerId, _uiState.value.activeSymbolMeta.symbol, forceReset = true)
                }
            }
        }
    }

    fun enablePublicProvider(providerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val encrypted = LocalCredentialCrypto.encryptMap(mapOf("mode" to "PUBLIC"))
            val entity = ApiConnectionEntity(
                providerId = providerId,
                encryptedPayload = encrypted,
                environment = "LIVE",
                enabled = true,
                lastTestStatus = "PUBLIC",
                lastTestMessage = "Public API enabled",
                accountSummary = "Public market data",
                updatedAtMs = System.currentTimeMillis()
            )
            db.apiConnectionDao().upsert(entity)
            val msg = if (_uiState.value.prefs.language == AppLanguage.ES) {
                "API pública habilitada en búsqueda"
            } else {
                "Public API enabled for market search"
            }
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    fun saveCustomProvider(provider: CustomProviderEntity, creds: Map<String, String>) {
        val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(provider.baseUrl)
        if (!urlCheck.isValid) {
            _uiState.update { it.copy(toastMessage = urlCheck.errorMessage) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.customProviderDao().upsert(provider)
            val encrypted = LocalCredentialCrypto.encryptMap(
                if (creds.any { it.value.isNotBlank() }) creds else mapOf("mode" to "PUBLIC")
            )
            db.apiConnectionDao().upsert(
                ApiConnectionEntity(
                    providerId = provider.providerId,
                    encryptedPayload = encrypted,
                    environment = "LIVE",
                    enabled = true,
                    lastTestStatus = if (creds.any { it.value.isNotBlank() }) "UNTESTED" else "PUBLIC",
                    lastTestMessage = "",
                    accountSummary = provider.baseUrl,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            val starterSymbol = when (provider.defaultAssetClass) {
                AssetClass.INDEX.name -> "SPY"
                AssetClass.FOREX.name -> "EURUSD=X"
                AssetClass.STOCK.name -> "AAPL"
                else -> "BTCUSDT"
            }
            val starterTz = if (provider.defaultAssetClass == AssetClass.INDEX.name || provider.defaultAssetClass == AssetClass.STOCK.name) {
                "America/New_York"
            } else {
                "UTC"
            }
            db.watchlistDao().insertIgnore(
                listOf(
                    WatchlistEntity(
                        exchange = provider.providerId,
                        symbol = starterSymbol,
                        displayName = starterSymbol,
                        description = "${provider.name} ($starterSymbol)",
                        assetClass = provider.defaultAssetClass,
                        timezone = starterTz,
                        minTick = 0.01,
                        isFavorite = true,
                        sortOrder = 200
                    )
                )
            )
            _uiState.update { it.copy(toastMessage = "API ${provider.shortName} guardada") }
        }
    }

    fun deleteCustomProvider(providerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.customProviderDao().getById(providerId)
            db.customProviderDao().deleteById(providerId)
            db.apiConnectionDao().deleteById(providerId)
            existing?.let { cloudCoordinator.onCustomProviderDeleted(it) }
            _uiState.update { it.copy(toastMessage = "Proveedor eliminado") }
        }
    }

    // ── Pine Studio Actions ──
    fun selectStudioScript(id: String) {
        _uiState.update { it.copy(selectedStudioScriptId = id, editorDiagnostics = emptyList()) }
    }

    fun toggleScriptActive(script: PineScriptEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.pineScriptDao().upsert(script.copy(isActive = !script.isActive, updatedAtMs = System.currentTimeMillis()))
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun getInputsForScript(script: PineScriptEntity): List<PineInputDef> {
        return when {
            script.id == OrbNativeEvaluator.ORB_ID -> OrbNativeEvaluator.INPUT_DEFS
            script.id == MewNativeEvaluator.MEW_ID -> MewNativeEvaluator.INPUT_DEFS
            NativeIndicatorEvaluator.isNativeIndicator(script.id) ->
                NativeIndicatorEvaluator.getInputsFor(script.id).orEmpty()
            else -> pineInterpreter.analyzeOnly(script.sourceCode).inputDefs
        }
    }

    fun updateScriptInput(script: PineScriptEntity, key: String, newValue: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val obj = runCatching { JSONObject(script.inputOverridesJson) }.getOrElse { JSONObject() }
            obj.put(key, newValue)
            db.pineScriptDao().upsert(
                script.copy(inputOverridesJson = obj.toString(), updatedAtMs = System.currentTimeMillis())
            )
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun resetScriptInputs(script: PineScriptEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.pineScriptDao().upsert(script.copy(inputOverridesJson = "{}", updatedAtMs = System.currentTimeMillis()))
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun compileAndSaveScript(script: PineScriptEntity, newSource: String, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val nativeDefs = NativeIndicatorEvaluator.getInputsFor(script.id)
            val analysis = when {
                script.id == OrbNativeEvaluator.ORB_ID ->
                    PineInterpreter.ParseResult(OrbNativeEvaluator.INPUT_DEFS, emptyList(), script.title, false)
                script.id == MewNativeEvaluator.MEW_ID ->
                    PineInterpreter.ParseResult(MewNativeEvaluator.INPUT_DEFS, emptyList(), script.title, false)
                nativeDefs != null ->
                    PineInterpreter.ParseResult(nativeDefs, emptyList(), script.title, false)
                else -> pineInterpreter.analyzeOnly(newSource)
            }
            _uiState.update { it.copy(editorDiagnostics = analysis.diagnostics) }
            val resolvedTitle = newTitle.ifBlank { analysis.indicatorTitle }
            db.pineScriptDao().upsert(
                script.copy(
                    title = resolvedTitle,
                    sourceCode = if (script.isBuiltIn) script.sourceCode else newSource,
                    isActive = true,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun createNewScript(title: String) {
        createUserPineScript(
            name = title,
            rawCode = MewEvoSource.SAMPLE_EMA_RIBBON_RSI.replace("EMA Ribbon & RSI Momentum", title.ifBlank { "My Pine v6 Script" })
        )
    }

    fun createUserPineScript(name: String, rawCode: String, explicitId: String? = null) {
        val cleanName = name.trim().ifBlank { "Mi Script Pine" }
        val trimmedCode = rawCode.trim()
        val hasDeclaration = Regex("""^\s*(indicator|strategy)\s*\(""", RegexOption.MULTILINE).containsMatchIn(trimmedCode)
        val versionRegex = Regex("""^\s*//@version=\d+""", RegexOption.MULTILINE)
        val finalSource = when {
            trimmedCode.isEmpty() ->
                "//@version=6\nindicator(\"$cleanName\", overlay=true)\nplot(ta.ema(close, 21), title=\"EMA 21\", color=color.lime)"
            versionRegex.containsMatchIn(trimmedCode) && hasDeclaration -> trimmedCode
            versionRegex.containsMatchIn(trimmedCode) && !hasDeclaration ->
                versionRegex.replaceFirst(trimmedCode, "//@version=6\nindicator(\"$cleanName\", overlay=true)")
            !hasDeclaration -> "//@version=6\nindicator(\"$cleanName\", overlay=true)\n$trimmedCode"
            else -> "//@version=6\n$trimmedCode"
        }
        viewModelScope.launch(Dispatchers.IO) {
            val id = explicitId?.takeIf { it.isNotBlank() } ?: "custom_${UUID.randomUUID()}"
            val entity = PineScriptEntity(
                id = id,
                title = cleanName,
                sourceCode = finalSource,
                isBuiltIn = false,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = System.currentTimeMillis()
            )
            db.pineScriptDao().upsert(entity)
            _uiState.update {
                it.copy(
                    selectedStudioScriptId = id,
                    editorDiagnostics = emptyList(),
                    toastMessage = "Pine v6: $cleanName",
                    hasUnsavedSessionChanges = true
                )
            }
            requestIndicatorEval(immediate = true)
        }
    }

    fun updateUserPineScriptAndApply(script: PineScriptEntity, newTitle: String, newSource: String) {
        val cleanTitle = newTitle.trim().ifBlank { script.title }
        val trimmed = newSource.trim()
        val finalSource = if (trimmed.isBlank()) script.sourceCode else trimmed
        viewModelScope.launch(Dispatchers.IO) {
            db.pineScriptDao().upsert(
                script.copy(
                    title = cleanTitle,
                    sourceCode = if (script.isBuiltIn) script.sourceCode else finalSource,
                    isActive = true,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            _uiState.update {
                it.copy(
                    selectedStudioScriptId = script.id,
                    editorDiagnostics = emptyList(),
                    toastMessage = "Pine v6: $cleanTitle",
                    hasUnsavedSessionChanges = true
                )
            }
            requestIndicatorEval(immediate = true)
        }
    }

    fun duplicateScript(script: PineScriptEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "custom_${UUID.randomUUID()}"
            val copySource = if (script.id == OrbNativeEvaluator.ORB_ID || script.id == MewNativeEvaluator.MEW_ID) {
                MewEvoSource.SAMPLE_EMA_RIBBON_RSI
            } else {
                script.sourceCode
            }
            val entity = PineScriptEntity(
                id = id,
                title = "${script.title} (Copy)",
                sourceCode = copySource,
                isBuiltIn = false,
                isActive = true,
                inputOverridesJson = script.inputOverridesJson,
                updatedAtMs = System.currentTimeMillis()
            )
            db.pineScriptDao().upsert(entity)
            _uiState.update { it.copy(selectedStudioScriptId = id) }
        }
    }

    fun deleteCustomScript(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.pineScriptDao().getAll().firstOrNull { it.id == id && !it.isBuiltIn }
            db.pineScriptDao().deleteCustomScript(id)
            existing?.let { cloudCoordinator.onPineScriptDeleted(it) }
            _uiState.update { it.copy(selectedStudioScriptId = OrbNativeEvaluator.ORB_ID) }
        }
    }

    fun importAndCompilePineScript(rawCode: String) {
        val trimmed = rawCode.trim()
        if (trimmed.isEmpty()) return
        val normalized = when {
            Regex("^\\s*//@version=\\d+", RegexOption.MULTILINE).containsMatchIn(trimmed) ->
                Regex("^\\s*//@version=\\d+", RegexOption.MULTILINE).replaceFirst(trimmed, "//@version=6")
            else -> "//@version=6\n$trimmed"
        }
        viewModelScope.launch(Dispatchers.IO) {
            val analysis = pineInterpreter.analyzeOnly(normalized)
            val id = "custom_${UUID.randomUUID()}"
            val title = analysis.indicatorTitle.ifBlank { "Imported Pine v6" }
            val entity = PineScriptEntity(
                id = id,
                title = title,
                sourceCode = normalized,
                isBuiltIn = false,
                isActive = true,
                inputOverridesJson = "{}",
                updatedAtMs = System.currentTimeMillis()
            )
            db.pineScriptDao().upsert(entity)
            _uiState.update {
                it.copy(
                    selectedStudioScriptId = id,
                    editorDiagnostics = analysis.diagnostics,
                    toastMessage = "Pine v6: $title"
                )
            }
        }
    }

    fun toggleCatalogIndicator(spec: BuiltInIndicatorSpec) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = pineScripts.value.firstOrNull { it.id == spec.id }
            if (existing != null) {
                db.pineScriptDao().upsert(
                    existing.copy(
                        isActive = !existing.isActive,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            } else {
                db.pineScriptDao().upsert(
                    PineScriptEntity(
                        id = spec.id,
                        title = spec.title,
                        sourceCode = spec.pineSource,
                        isBuiltIn = true,
                        isActive = true,
                        inputOverridesJson = "{}",
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    // ── Module 2: On-Chart Indicator Visibility, Subpane Reorder & Quick Removal ──
    fun toggleIndicatorVisibility(scriptId: String) {
        var nextIds: Set<String> = emptySet()
        _uiState.update { state ->
            val next = state.hiddenIndicatorIds.toMutableSet()
            if (!next.add(scriptId)) next.remove(scriptId)
            nextIds = next
            state.copy(hiddenIndicatorIds = next, hasUnsavedSessionChanges = true)
        }
        viewModelScope.launch {
            prefsStore.setHiddenIndicatorIds(nextIds)
        }
    }

    fun moveSubpaneIndicator(scriptId: String, delta: Int) {
        if (delta == 0) return
        var nextOrder: List<String>? = null
        _uiState.update { state ->
            val activeIds = state.indicatorModels
                .filter { it.hasSubpane && it.scriptId !in state.hiddenIndicatorIds }
                .map { it.scriptId }
            if (activeIds.size <= 1 || scriptId !in activeIds) return@update state
            val ordered = (state.subpaneOrder.filter { it in activeIds } +
                activeIds.filter { it !in state.subpaneOrder }).toMutableList()
            val idx = ordered.indexOf(scriptId)
            if (idx < 0) return@update state
            val target = (idx + delta).coerceIn(0, ordered.lastIndex)
            if (target == idx) return@update state
            ordered.removeAt(idx)
            ordered.add(target, scriptId)
            nextOrder = ordered
            state.copy(subpaneOrder = ordered, hasUnsavedSessionChanges = true)
        }
        nextOrder?.let { orderToSave ->
            viewModelScope.launch { prefsStore.setSubpaneOrder(orderToSave) }
        }
    }

    fun removeIndicatorFromChart(scriptId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = pineScripts.value.firstOrNull { it.id == scriptId } ?: return@launch
            db.pineScriptDao().upsert(
                existing.copy(
                    isActive = false,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            val nextHidden = _uiState.value.hiddenIndicatorIds - scriptId
            prefsStore.setHiddenIndicatorIds(nextHidden)
            _uiState.update { state ->
                state.copy(
                    hiddenIndicatorIds = nextHidden,
                    hasUnsavedSessionChanges = true
                )
            }
        }
    }

    // ── Module 4: Indicator Combo Templates & Per-Plot Style Overrides ──
    fun applyIndicatorTemplate(template: IndicatorTemplate) {
        val targetIds = template.indicatorIds.toSet()
        if (targetIds.isEmpty()) return
        val state = _uiState.value
        val msgPrefix = com.example.i18n.stringsFor(state.prefs.language).indComboAppliedMsg
        viewModelScope.launch(Dispatchers.IO) {
            val allExisting = db.pineScriptDao().getAll()
            val byId = allExisting.associateBy { it.id }
            val now = System.currentTimeMillis()
            allExisting.forEach { script ->
                val shouldBeActive = script.id in targetIds
                if (script.isActive != shouldBeActive) {
                    db.pineScriptDao().upsert(script.copy(isActive = shouldBeActive, updatedAtMs = now))
                }
            }
            targetIds.forEach { id ->
                if (id !in byId) {
                    val spec = IndicatorCatalog.allIndicators.firstOrNull { it.id == id }
                    if (spec != null) {
                        db.pineScriptDao().upsert(
                            PineScriptEntity(
                                id = spec.id,
                                title = spec.title,
                                sourceCode = spec.pineSource,
                                isBuiltIn = true,
                                isActive = true,
                                inputOverridesJson = "{}",
                                updatedAtMs = now
                            )
                        )
                    }
                }
            }
            val nextHidden = _uiState.value.hiddenIndicatorIds - targetIds
            prefsStore.setHiddenIndicatorIds(nextHidden)
            _uiState.update { cur ->
                cur.copy(
                    hiddenIndicatorIds = nextHidden,
                    hasUnsavedSessionChanges = true,
                    toastMessage = "$msgPrefix: ${template.name}"
                )
            }
            requestIndicatorEval(immediate = true)
        }
    }

    fun saveActiveIndicatorsAsTemplate(name: String) {
        val cleanName = name.trim().ifBlank { "Combo" }
        val activeIds = pineScripts.value.filter { it.isActive }.map { it.id }
        if (activeIds.isEmpty()) return
        val newTemplate = IndicatorTemplate(
            id = "ind_tpl_${UUID.randomUUID()}",
            name = cleanName,
            indicatorIds = activeIds,
            isBuiltIn = false
        )
        val state = _uiState.value
        val existing = TemplateJsonCodec.decodeIndicatorTemplates(state.prefs.customIndicatorTemplatesJson)
        val encoded = TemplateJsonCodec.encodeIndicatorTemplates(
            listOf(newTemplate) + existing.filterNot { it.name.equals(cleanName, ignoreCase = true) }
        )
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(customIndicatorTemplatesJson = encoded),
                hasUnsavedSessionChanges = true,
                toastMessage = cleanName
            )
        }
        launchPrefsWrite { prefsStore.setCustomIndicatorTemplatesJson(encoded) }
    }

    fun deleteIndicatorTemplate(templateId: String) {
        val state = _uiState.value
        val existing = TemplateJsonCodec.decodeIndicatorTemplates(state.prefs.customIndicatorTemplatesJson)
        val encoded = TemplateJsonCodec.encodeIndicatorTemplates(existing.filterNot { it.id == templateId })
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(customIndicatorTemplatesJson = encoded),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setCustomIndicatorTemplatesJson(encoded) }
    }

    fun updateIndicatorPlotStyle(
        script: PineScriptEntity,
        plotIndex: Int,
        colorHex: Long? = null,
        lineWidth: Int? = null,
        visible: Boolean? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val obj = runCatching { JSONObject(script.inputOverridesJson) }.getOrElse { JSONObject() }
            if (colorHex != null) obj.put(PlotStyleOverrides.colorKey(plotIndex), colorHex.toString())
            if (lineWidth != null) obj.put(PlotStyleOverrides.widthKey(plotIndex), lineWidth.coerceIn(1, 6).toString())
            if (visible != null) obj.put(PlotStyleOverrides.visibleKey(plotIndex), visible.toString())
            db.pineScriptDao().upsert(
                script.copy(inputOverridesJson = obj.toString(), updatedAtMs = System.currentTimeMillis())
            )
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
            requestIndicatorEval(immediate = true)
        }
    }

    // ── Bar Replay Actions ──
    fun startReplayPickMode() {
        val full = _uiState.value.fullCandles
        if (full.isEmpty()) return
        replayPlayJob?.cancel()
        _uiState.update {
            it.copy(
                visibleCandles = full,
                replay = it.replay.copy(
                    isPickingCut = true,
                    isPlaying = false,
                    totalBars = full.size
                )
            )
        }
    }

    fun setReplayCutIndex(barIndex: Int) {
        val full = _uiState.value.fullCandles
        if (full.isEmpty()) return
        val clamped = barIndex.coerceIn(30.coerceAtMost(full.lastIndex), full.lastIndex)
        val sliced = full.subList(0, clamped + 1)
        _viewportState.update {
            it.copy(rightOffsetBars = 8f, autoFit = true, manualPriceOffset = 0.0, manualPriceScale = 1f)
        }
        _uiState.update {
            it.copy(
                visibleCandles = sliced,
                replay = ReplayState(
                    isActive = true,
                    isPickingCut = false,
                    cursorIndex = clamped,
                    totalBars = full.size,
                    isPlaying = false,
                    speedMultiplier = it.replay.speedMultiplier
                )
            )
        }
        requestIndicatorEval(immediate = true)
    }

    fun stepReplayForward() {
        val state = _uiState.value
        val full = state.fullCandles
        if (!state.replay.isActive || full.isEmpty()) return
        val next = (state.replay.cursorIndex + 1).coerceAtMost(full.lastIndex)
        if (next == state.replay.cursorIndex) {
            pauseReplay()
            return
        }
        val sliced = full.subList(0, next + 1)
        _uiState.update {
            it.copy(
                visibleCandles = sliced,
                replay = it.replay.copy(cursorIndex = next)
            )
        }
        requestIndicatorEval(immediate = true)
    }

    fun stepReplayBackward() {
        val state = _uiState.value
        val full = state.fullCandles
        if (!state.replay.isActive || full.isEmpty()) return
        pauseReplay()
        val minBar = 30.coerceAtMost(full.lastIndex)
        val prev = (state.replay.cursorIndex - 1).coerceAtLeast(minBar)
        if (prev == state.replay.cursorIndex) return
        val sliced = full.subList(0, prev + 1)
        _uiState.update {
            it.copy(
                visibleCandles = sliced,
                replay = it.replay.copy(cursorIndex = prev)
            )
        }
        requestIndicatorEval(immediate = true)
    }

    fun jumpReplayToIndex(targetIdx: Int) {
        val state = _uiState.value
        val full = state.fullCandles
        if (!state.replay.isActive || full.isEmpty()) return
        val minBar = 30.coerceAtMost(full.lastIndex)
        val clamped = targetIdx.coerceIn(minBar, full.lastIndex)
        if (clamped == state.replay.cursorIndex) return
        val sliced = full.subList(0, clamped + 1)
        _uiState.update {
            it.copy(
                visibleCandles = sliced,
                replay = it.replay.copy(cursorIndex = clamped)
            )
        }
        requestIndicatorEval(immediate = true)
    }

    fun toggleReplayPlay() {
        if (_uiState.value.replay.isPlaying) {
            pauseReplay()
        } else {
            _uiState.update { it.copy(replay = it.replay.copy(isPlaying = true)) }
            replayPlayJob?.cancel()
            replayPlayJob = viewModelScope.launch {
                while (isActive && _uiState.value.replay.isPlaying) {
                    val speed = _uiState.value.replay.speedMultiplier.coerceAtLeast(1)
                    delay(1000L / speed)
                    stepReplayForward()
                }
            }
        }
    }

    fun pauseReplay() {
        replayPlayJob?.cancel()
        _uiState.update { it.copy(replay = it.replay.copy(isPlaying = false)) }
    }

    fun cycleReplaySpeed() {
        val nextSpeed = when (_uiState.value.replay.speedMultiplier) {
            1 -> 2
            2 -> 3
            3 -> 5
            5 -> 10
            else -> 1
        }
        _uiState.update { it.copy(replay = it.replay.copy(speedMultiplier = nextSpeed)) }
    }

    fun exitReplay() {
        replayPlayJob?.cancel()
        val full = _uiState.value.fullCandles
        _uiState.update {
            it.copy(
                visibleCandles = full,
                replay = ReplayState()
            )
        }
        requestIndicatorEval(immediate = true)
    }

    // ── Alerts & Complete Settings Actions ──
    fun addPriceAlert(conditionType: String, price: Double) {
        val meta = _uiState.value.activeSymbolMeta
        val formatted = com.example.engine.pine.PineTechnicalLib.formatPrice(price, meta.minTick)
        val prefix = if (_uiState.value.prefs.language == AppLanguage.ES) "Alerta creada en" else "Alert added at"
        viewModelScope.launch {
            alertDispatcher.addPriceRule(meta.providerId, meta.symbol, conditionType, price)
            _uiState.update { it.copy(toastMessage = "$prefix $formatted", hasUnsavedSessionChanges = true) }
        }
    }

    fun addQuickPriceAlertAt(
        price: Double,
        conditionTypeOverride: String? = null,
        customMessage: String? = null
    ) {
        val state = _uiState.value
        val meta = state.activeSymbolMeta
        val lastClose = state.visibleCandles.lastOrNull()?.close ?: price
        val condition = conditionTypeOverride ?: if (price >= lastClose) "PRICE_ABOVE" else "PRICE_BELOW"
        val formatted = com.example.engine.pine.PineTechnicalLib.formatPrice(price, meta.minTick)
        val prefix = if (state.prefs.language == AppLanguage.ES) "Alerta creada en" else "Alert added at"
        viewModelScope.launch {
            alertDispatcher.addPriceRule(
                providerId = meta.providerId,
                symbol = meta.symbol,
                conditionType = condition,
                thresholdPrice = price,
                customMessage = customMessage
            )
            _uiState.update { it.copy(toastMessage = "$prefix $formatted", hasUnsavedSessionChanges = true) }
        }
    }

    fun addIndicatorAlert(
        scriptId: String,
        plotTitle: String,
        conditionType: String,
        thresholdValue: Double?,
        customMessage: String? = null
    ) {
        val state = _uiState.value
        val meta = state.activeSymbolMeta
        val encodedSignal = AlertDispatcher.encodeIndicatorSignal(scriptId, plotTitle)
        val targetLabel = thresholdValue?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "Price"
        val prefix = if (state.prefs.language == AppLanguage.ES) "Alerta de indicador:" else "Indicator alert:"
        viewModelScope.launch {
            alertDispatcher.addIndicatorRule(
                providerId = meta.providerId,
                symbol = meta.symbol,
                conditionType = conditionType,
                signalName = encodedSignal,
                thresholdValue = thresholdValue,
                customMessage = customMessage
            )
            _uiState.update { it.copy(toastMessage = "$prefix $plotTitle ($targetLabel)", hasUnsavedSessionChanges = true) }
        }
    }

    fun updateAlertRulePrice(ruleId: Long, newPrice: Double) {
        val existing = alertRules.value.firstOrNull { it.id == ruleId } ?: return
        val state = _uiState.value
        val lastClose = state.visibleCandles.lastOrNull()?.close ?: newPrice
        val nextCondition = if (existing.conditionType == "PRICE_CROSS") {
            "PRICE_CROSS"
        } else if (newPrice >= lastClose) {
            "PRICE_ABOVE"
        } else {
            "PRICE_BELOW"
        }
        val formatted = com.example.engine.pine.PineTechnicalLib.formatPrice(newPrice, state.activeSymbolMeta.minTick)
        val prefix = if (state.prefs.language == AppLanguage.ES) "Alerta movida a" else "Alert moved to"
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.onAlertRuleDeleted(existing)
            db.alertDao().upsertRule(
                existing.copy(
                    thresholdPrice = newPrice,
                    conditionType = nextCondition,
                    enabled = true
                )
            )
            AlertDispatcher.markRulesMutated()
            _uiState.update { it.copy(toastMessage = "$prefix $formatted", hasUnsavedSessionChanges = true) }
        }
    }

    fun toggleAlertRule(rule: AlertRuleEntity) {
        viewModelScope.launch {
            alertDispatcher.toggleRule(rule, !rule.enabled)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun addDrawingAlert(
        drawing: ChartDrawingEntity,
        conditionType: String = "DRAWING_CROSS",
        customMessage: String? = null
    ) {
        val state = _uiState.value
        val meta = state.activeSymbolMeta
        if (drawing.paneId != "main") return
        val msgPrefix = if (state.prefs.language == AppLanguage.ES) "Alerta en dibujo:" else "Drawing alert:"
        val formatted = com.example.engine.pine.PineTechnicalLib.formatPrice(drawing.price1, meta.minTick)
        viewModelScope.launch {
            alertDispatcher.addDrawingRule(
                providerId = meta.providerId,
                symbol = meta.symbol,
                conditionType = conditionType,
                drawing = drawing,
                customMessage = customMessage
            )
            _uiState.update { it.copy(toastMessage = "$msgPrefix $formatted", hasUnsavedSessionChanges = true) }
        }
    }

    fun updateAlertRule(rule: AlertRuleEntity, conditionType: String, newThreshold: Double?) {
        val isPrice = !AlertDispatcher.isIndicatorCondition(conditionType) && !AlertDispatcher.isDrawingCondition(conditionType)
        if (isPrice && (newThreshold == null || newThreshold <= 0.0)) return
        if (!isPrice && !AlertDispatcher.isPriceCrossIndicatorCondition(conditionType) && !AlertDispatcher.isDrawingCondition(conditionType) && newThreshold == null) return
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.onAlertRuleDeleted(rule)
            db.alertDao().upsertRule(
                rule.copy(
                    conditionType = conditionType,
                    thresholdPrice = newThreshold,
                    enabled = true
                )
            )
            AlertDispatcher.markRulesMutated()
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun deleteAlertRule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.alertDao().getAllRules().firstOrNull { it.id == id }
            alertDispatcher.deleteRule(id)
            existing?.let { cloudCoordinator.onAlertRuleDeleted(it) }
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun setAllAlertRulesEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = db.alertDao().getAllRules()
            rules.filter { it.enabled != enabled }.forEach { rule ->
                db.alertDao().upsertRule(rule.copy(enabled = enabled))
            }
            AlertDispatcher.markRulesMutated()
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun clearPausedAlertRules() {
        viewModelScope.launch(Dispatchers.IO) {
            val paused = db.alertDao().getAllRules().filter { !it.enabled }
            paused.forEach {
                db.alertDao().deleteRule(it.id)
                cloudCoordinator.onAlertRuleDeleted(it)
            }
            if (paused.isNotEmpty()) {
                AlertDispatcher.markRulesMutated()
                _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
            }
        }
    }

    fun cloneAlertRule(rule: AlertRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.alertDao().upsertRule(
                rule.copy(
                    id = 0,
                    enabled = true,
                    lastTriggeredAtMs = null,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            AlertDispatcher.markRulesMutated()
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun clearAlertEvents() {
        viewModelScope.launch {
            alertDispatcher.clearEvents()
        }
    }

    fun setWebhookUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch { prefsStore.setWebhookUrl("") }
            return
        }
        val check = com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(trimmed)
        if (!check.isValid) {
            _uiState.update { it.copy(toastMessage = "Webhook bloqueado: ${check.errorMessage}") }
            return
        }
        viewModelScope.launch {
            prefsStore.setWebhookUrl(trimmed)
        }
    }

    fun testWebhook(url: String) {
        viewModelScope.launch {
            val status = alertDispatcher.testWebhook(url)
            _uiState.update { it.copy(toastMessage = "Webhook: $status") }
        }
    }

    fun saveTelegramConfig(rawToken: String?, rawChatId: String, enabled: Boolean): Boolean {
        val ok = telegramConfigStore.saveConfig(rawToken, rawChatId, enabled)
        _uiState.update {
            it.copy(
                telegramConfig = telegramConfigStore.state.value,
                toastMessage = if (ok) "Telegram guardado" else "Ingresa Bot Token y Chat ID válidos"
            )
        }
        return ok
    }

    fun setTelegramEnabled(enabled: Boolean) {
        telegramConfigStore.setEnabled(enabled)
        _uiState.update { it.copy(telegramConfig = telegramConfigStore.state.value) }
    }

    fun clearTelegramConfig() {
        telegramConfigStore.clearConfig()
        _uiState.update {
            it.copy(
                telegramConfig = telegramConfigStore.state.value,
                telegramTestResult = null,
                toastMessage = "Configuración de Telegram eliminada"
            )
        }
    }

    fun clearTelegramTestResult() {
        _uiState.update { it.copy(telegramTestResult = null) }
    }

    fun testTelegramConnection(draftToken: String? = null, draftChatId: String? = null) {
        val tokenToUse = draftToken?.trim()?.takeIf { it.isNotBlank() } ?: telegramConfigStore.getBotToken()
        val chatIdToUse = draftChatId?.trim()?.takeIf { it.isNotBlank() } ?: telegramConfigStore.getChatId()
        _uiState.update { it.copy(isTestingTelegram = true, telegramTestResult = null) }
        viewModelScope.launch {
            val result = alertDispatcher.testTelegramConnection(tokenToUse, chatIdToUse)
            _uiState.update {
                it.copy(
                    isTestingTelegram = false,
                    telegramTestResult = result,
                    toastMessage = result.message
                )
            }
        }
    }

    fun dismissAlertBanner() {
        _uiState.update { it.copy(latestAlertBanner = null) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setLanguage(lang)
        }
    }

    fun setPreferRestPolling(prefer: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setPreferRestPolling(prefer)
        }
    }

    fun setShowGrid(show: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setShowGrid(show)
        }
    }

    fun setShowVolume(show: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setShowVolume(show)
        }
    }

    fun setShowCountdown(show: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setShowCountdown(show)
        }
    }

    fun setShowLegendHud(show: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setShowLegendHud(show)
        }
    }

    fun setCrosshairMagnet(magnet: Boolean) {
        val nextMode = if (!magnet) {
            MagnetMode.OFF
        } else {
            val cur = _uiState.value.prefs.resolvedMagnetMode
            if (cur == MagnetMode.OFF) MagnetMode.STRONG else cur
        }
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    crosshairMagnet = magnet,
                    magnetMode = nextMode.code
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCrosshairMagnet(magnet)
        }
    }

    fun setMagnetMode(mode: MagnetMode) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    magnetMode = mode.code,
                    crosshairMagnet = mode.isEnabled
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setMagnetMode(mode)
        }
    }

    fun cycleMagnetMode() {
        val next = when (_uiState.value.prefs.resolvedMagnetMode) {
            MagnetMode.OFF -> MagnetMode.WEAK
            MagnetMode.WEAK -> MagnetMode.STRONG
            MagnetMode.STRONG -> MagnetMode.OFF
        }
        setMagnetMode(next)
    }

    fun setShowWatermark(show: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(showWatermark = show),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setShowWatermark(show)
        }
    }

    fun setCandleColors(bullHex: Long, bearHex: Long) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(bullCandleColorHex = bullHex, bearCandleColorHex = bearHex),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCandleColors(bullHex, bearHex)
        }
    }

    fun setHistoryTargetBars(bars: Int) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setHistoryTargetBars(bars)
        }
    }

    fun setAlertSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAlertSoundEnabled(enabled) }
    }

    fun setAlertVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAlertVibrateEnabled(enabled) }
    }

    fun setBackgroundAlertsEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(backgroundAlertsEnabled = enabled),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setBackgroundAlertsEnabled(enabled) }
    }

    fun setFullScreenImmersive(enabled: Boolean) {
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        viewModelScope.launch {
            prefsStore.setFullScreenImmersive(enabled)
        }
    }

    fun applyThemePreset(preset: ThemePresetSpec) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = preset.id,
                    isDarkMode = preset.isDark,
                    accentColorHex = preset.accentHex,
                    chartBgColorHex = preset.bgHex,
                    chartSurfaceColorHex = preset.surfaceHex,
                    gridColorHex = preset.gridHex,
                    bullCandleColorHex = preset.bullHex,
                    bearCandleColorHex = preset.bearHex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.applyThemePreset(
                presetId = preset.id,
                isDarkMode = preset.isDark,
                accentHex = preset.accentHex,
                bgHex = preset.bgHex,
                surfaceHex = preset.surfaceHex,
                gridHex = preset.gridHex,
                bullHex = preset.bullHex,
                bearHex = preset.bearHex
            )
        }
    }

    fun setDarkMode(isDark: Boolean) {
        val cur = _uiState.value.prefs
        val currentAccent = cur.accentColorHex
        val isMonoMode = cur.themePresetId == "MONOCHROME" ||
            cur.themePresetId == "MONOCHROME_LIGHT"
        val nextAccent = when {
            isMonoMode -> if (isDark) 0xFFF4F4F6L else 0xFF18181BL
            isDark && currentAccent == 0xFF2962FFL -> 0xFFCCFF00L
            !isDark && currentAccent == 0xFFCCFF00L -> 0xFF2962FFL
            else -> currentAccent
        }
        val bgHex = if (isMonoMode) {
            if (isDark) 0xFF0A0A0CL else 0xFFF4F4F6L
        } else {
            if (isDark) 0xFF131722L else 0xFFF4F6FAL
        }
        val surfaceHex = if (isMonoMode) {
            if (isDark) 0xFF131317L else 0xFFFFFFFFL
        } else {
            if (isDark) 0xFF1E222DL else 0xFFFFFFFFL
        }
        val gridHex = if (isMonoMode) {
            if (isDark) 0xFF1D1D24L else 0xFFE2E2E8L
        } else {
            if (isDark) 0xFF1B202EL else 0xFFE2E8F0L
        }
        val nextBull = if (isMonoMode) {
            if (isDark) 0xFFF4F4F6L else 0xFF18181BL
        } else cur.bullCandleColorHex
        val nextBear = if (isMonoMode) {
            if (isDark) 0xFF7D818EL else 0xFF71717AL
        } else cur.bearCandleColorHex
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = if (isMonoMode) {
                        if (isDark) "MONOCHROME" else "MONOCHROME_LIGHT"
                    } else "CUSTOM",
                    isDarkMode = isDark,
                    accentColorHex = nextAccent,
                    chartBgColorHex = bgHex,
                    chartSurfaceColorHex = surfaceHex,
                    gridColorHex = gridHex,
                    bullCandleColorHex = nextBull,
                    bearCandleColorHex = nextBear
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCustomThemeColors(
                isDarkMode = isDark,
                accentHex = nextAccent,
                bgHex = bgHex,
                surfaceHex = surfaceHex,
                gridHex = gridHex,
                bullHex = nextBull,
                bearHex = nextBear
            )
        }
    }

    fun setAccentColor(hex: Long) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = "CUSTOM",
                    accentColorHex = hex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCustomThemeColors(accentHex = hex)
        }
    }

    fun setChartBgColor(hex: Long) {
        val isLightBg = Color(hex).luminance() > 0.50f
        val surfaceHex = deriveSurfaceHexFromBg(hex)
        val gridHex = deriveGridHexFromBg(hex)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = "CUSTOM",
                    isDarkMode = !isLightBg,
                    chartBgColorHex = hex,
                    chartSurfaceColorHex = surfaceHex,
                    gridColorHex = gridHex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCustomThemeColors(
                isDarkMode = !isLightBg,
                bgHex = hex,
                surfaceHex = surfaceHex,
                gridHex = gridHex
            )
        }
    }

    fun saveCustomPalette(
        name: String,
        accentHex: Long,
        bgHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long,
        textHex: Long
    ) {
        val cleanName = name.trim().take(36)
        if (cleanName.isEmpty()) return
        val isDark = Color(bgHex).luminance() <= 0.50f
        val surfaceHex = deriveSurfaceHexFromBg(bgHex)
        val existing = com.example.ui.theme.SavedCustomPaletteCodec.decode(_uiState.value.prefs.savedCustomPalettesJson)
        val matchIdx = existing.indexOfFirst { it.name.equals(cleanName, ignoreCase = true) }
        val newEntry = com.example.ui.theme.SavedCustomPalette(
            id = if (matchIdx >= 0) existing[matchIdx].id else "custom_${System.currentTimeMillis()}",
            name = cleanName,
            isDark = isDark,
            accentHex = accentHex,
            bgHex = bgHex,
            surfaceHex = surfaceHex,
            gridHex = gridHex,
            bullHex = bullHex,
            bearHex = bearHex,
            textHex = textHex
        )
        val updated = if (matchIdx >= 0) {
            existing.toMutableList().apply { set(matchIdx, newEntry) }
        } else {
            existing + newEntry
        }
        val encoded = com.example.ui.theme.SavedCustomPaletteCodec.encode(updated)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    savedCustomPalettesJson = encoded,
                    themePresetId = newEntry.id,
                    isDarkMode = isDark,
                    accentColorHex = accentHex,
                    chartBgColorHex = bgHex,
                    chartSurfaceColorHex = surfaceHex,
                    gridColorHex = gridHex,
                    bullCandleColorHex = bullHex,
                    bearCandleColorHex = bearHex,
                    textColorHex = textHex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setSavedCustomPalettesJson(encoded)
            prefsStore.setCustomThemeColors(
                isDarkMode = isDark,
                accentHex = accentHex,
                bgHex = bgHex,
                surfaceHex = surfaceHex,
                gridHex = gridHex,
                bullHex = bullHex,
                bearHex = bearHex,
                textHex = textHex
            )
        }
    }

    fun deleteCustomPalette(id: String) {
        val existing = com.example.ui.theme.SavedCustomPaletteCodec.decode(_uiState.value.prefs.savedCustomPalettesJson)
        val updated = existing.filterNot { it.id == id }
        val encoded = com.example.ui.theme.SavedCustomPaletteCodec.encode(updated)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(savedCustomPalettesJson = encoded),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setSavedCustomPalettesJson(encoded)
        }
    }

    fun applySavedCustomPalette(palette: com.example.ui.theme.SavedCustomPalette) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = palette.id,
                    isDarkMode = palette.isDark,
                    accentColorHex = palette.accentHex,
                    chartBgColorHex = palette.bgHex,
                    chartSurfaceColorHex = palette.surfaceHex,
                    gridColorHex = palette.gridHex,
                    bullCandleColorHex = palette.bullHex,
                    bearCandleColorHex = palette.bearHex,
                    textColorHex = palette.textHex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCustomThemeColors(
                isDarkMode = palette.isDark,
                accentHex = palette.accentHex,
                bgHex = palette.bgHex,
                surfaceHex = palette.surfaceHex,
                gridHex = palette.gridHex,
                bullHex = palette.bullHex,
                bearHex = palette.bearHex,
                textHex = palette.textHex
            )
        }
    }

    fun applyCustomPalette(
        accentHex: Long,
        bgHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long,
        textHex: Long
    ) {
        val isDark = Color(bgHex).luminance() <= 0.50f
        val surfaceHex = deriveSurfaceHexFromBg(bgHex)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = "CUSTOM",
                    isDarkMode = isDark,
                    accentColorHex = accentHex,
                    chartBgColorHex = bgHex,
                    chartSurfaceColorHex = surfaceHex,
                    gridColorHex = gridHex,
                    bullCandleColorHex = bullHex,
                    bearCandleColorHex = bearHex,
                    textColorHex = textHex
                ),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite {
            prefsStore.setCustomThemeColors(
                isDarkMode = isDark,
                accentHex = accentHex,
                bgHex = bgHex,
                surfaceHex = surfaceHex,
                gridHex = gridHex,
                bullHex = bullHex,
                bearHex = bearHex,
                textHex = textHex
            )
        }
    }

    fun setFontFamily(fontId: String) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(fontFamilyId = fontId),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setFontFamilyId(fontId) }
    }

    fun setAppFontScale(scale: Float) {
        val safe = scale.coerceIn(0.85f, 1.45f)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(appFontScale = safe),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setAppFontScale(safe) }
    }

    fun setChartFontScale(scale: Float) {
        val safe = scale.coerceIn(0.85f, 1.55f)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(chartFontScale = safe),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setChartFontScale(safe) }
    }

    fun setIconPack(packId: String) {
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(iconPackId = packId),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setIconPackId(packId) }
    }

    fun setAutoSaveIntervalMinutes(minutes: Int) {
        val safe = if (minutes in listOf(0, 1, 5, 15, 30)) minutes else 15
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(autoSaveIntervalMinutes = safe),
                hasUnsavedSessionChanges = true
            )
        }
        launchPrefsWrite { prefsStore.setAutoSaveIntervalMinutes(safe) }
    }

    fun resetChartVisualDefaults() {
        val def = DegenThemePresets.presets.first()
        val msg = com.example.i18n.stringsFor(_uiState.value.prefs.language).settingsChartDefaultsResetMsg
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(
                    themePresetId = def.id,
                    isDarkMode = def.isDark,
                    accentColorHex = def.accentHex,
                    chartBgColorHex = def.bgHex,
                    chartSurfaceColorHex = def.surfaceHex,
                    gridColorHex = def.gridHex,
                    textColorHex = 0L,
                    bullCandleColorHex = def.bullHex,
                    bearCandleColorHex = def.bearHex,
                    showGrid = true,
                    showVolume = true,
                    showCountdown = true,
                    showLegendHud = true,
                    showWatermark = true,
                    crosshairMagnet = true,
                    magnetMode = MagnetMode.STRONG.code,
                    chartFontScale = 1.0f
                ),
                hasUnsavedSessionChanges = true,
                toastMessage = msg
            )
        }
        launchPrefsWrite {
            prefsStore.resetChartVisualDefaults(
                presetId = def.id,
                isDarkMode = def.isDark,
                accentHex = def.accentHex,
                bgHex = def.bgHex,
                surfaceHex = def.surfaceHex,
                gridHex = def.gridHex,
                bullHex = def.bullHex,
                bearHex = def.bearHex
            )
        }
    }

    fun setSubpaneHeightFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.14f, 0.68f)
        _viewportState.update { it.copy(subpaneHeightFraction = clamped) }
        _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        launchPrefsWrite {
            prefsStore.setSubpaneHeightFraction(clamped)
        }
    }

    fun saveLocalSession() {
        viewModelScope.launch {
            performLocalSessionSave(showToast = true)
        }
    }

    internal suspend fun performLocalSessionSave(showToast: Boolean): Boolean = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val vpFraction = _viewportState.value.subpaneHeightFraction
        val nowMs = System.currentTimeMillis()
        val prefsSnapshot = state.prefs.copy(
            hiddenIndicatorIds = state.hiddenIndicatorIds,
            subpaneOrder = state.subpaneOrder,
            subpaneHeightFraction = vpFraction,
            lastAutoSavedAtMs = nowMs
        )
        val scripts = runCatching { db.pineScriptDao().getAll() }.getOrDefault(pineScripts.value)
        val wl = runCatching { db.watchlistDao().getAll() }.getOrDefault(watchlist.value)
        val providers = runCatching { db.customProviderDao().getAll() }.getOrDefault(customProviders.value)
        val rules = runCatching { db.alertDao().getAllRules() }.getOrDefault(alertRules.value)
        val draws = runCatching { db.drawingDao().getAll() }.getOrDefault(currentDrawings.value)
        val fileSaved = runCatching {
            val json = LocalBackupManager.exportToJson(
                prefs = prefsSnapshot,
                pineScripts = scripts,
                watchlist = wl,
                customProviders = providers,
                alertRules = rules,
                drawings = draws
            )
            val filesDir = getApplication<Application>().filesDir
            if (!filesDir.exists()) filesDir.mkdirs()
            val sessionFile = java.io.File(filesDir, "degenview_local_session.json")
            val tmpFile = java.io.File(filesDir, "degenview_local_session.json.tmp")
            tmpFile.writeText(json)
            if (!tmpFile.renameTo(sessionFile)) {
                sessionFile.writeText(json)
                tmpFile.delete()
            }
            true
        }.getOrDefault(false)
        prefsWriteMutex.withLock {
            runCatching {
                prefsStore.saveSessionState(
                    hiddenIndicatorIds = state.hiddenIndicatorIds,
                    subpaneOrder = state.subpaneOrder,
                    subpaneHeightFraction = vpFraction,
                    currentPrefs = prefsSnapshot
                )
            }
        }
        if (fileSaved) {
            val msg = if (showToast) com.example.i18n.stringsFor(prefsSnapshot.language).sessionSavedMsg else null
            _uiState.update {
                it.copy(
                    prefs = it.prefs.copy(lastAutoSavedAtMs = nowMs),
                    hasUnsavedSessionChanges = false,
                    toastMessage = msg ?: it.toastMessage
                )
            }
        }
        fileSaved
    }

    fun setProviderHidden(providerId: String, hidden: Boolean) {
        viewModelScope.launch {
            prefsStore.setProviderHidden(providerId, hidden)
            _uiState.update { it.copy(hasUnsavedSessionChanges = true) }
        }
    }

    fun toggleFavoriteDrawingTool(tool: DrawingToolType) {
        viewModelScope.launch { prefsStore.toggleFavoriteDrawingTool(tool.name) }
    }

    fun toggleFavoriteIndicator(indicatorId: String) {
        viewModelScope.launch { prefsStore.toggleFavoriteIndicator(indicatorId) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun trySilentCloudSignIn(activityContext: Context) {
        cloudCoordinator.trySilentSignInOnce(viewModelScope, activityContext)
    }

    fun signInCloudWithGoogle(activityContext: Context) {
        cloudCoordinator.signInWithGoogle(
            scope = viewModelScope,
            activityContext = activityContext,
            languageProvider = { _uiState.value.prefs.language },
            onToast = { showToast(it) }
        )
    }

    fun syncCloudNow() {
        cloudCoordinator.syncNow(
            scope = viewModelScope,
            languageProvider = { _uiState.value.prefs.language },
            onToast = { showToast(it) }
        )
    }

    fun signOutCloud(activityContext: Context) {
        cloudCoordinator.signOut(
            scope = viewModelScope,
            activityContext = activityContext,
            languageProvider = { _uiState.value.prefs.language },
            onToast = { showToast(it) }
        )
    }

    fun setCloudAutoSyncEnabled(enabled: Boolean) {
        cloudCoordinator.setAutoSyncEnabled(viewModelScope, enabled)
    }

    fun clearCandleCache() {
        viewModelScope.launch {
            exhaustedHistoryKeys.clear()
            marketRepo.clearCache()
            val prefs = _uiState.value.prefs
            val tfSpec = prefs.effectiveTimeframeSpec
            startMarketStream(prefs.activeProviderId, _uiState.value.activeSymbolMeta, tfSpec.code, tfSpec.ms, prefs.preferRestPolling, prefs.historyTargetBars)
            refreshCachedCandleCount()
        }
    }

    fun exportLocalBackupJson(onJsonReady: (String) -> Unit) {
        val state = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val json = LocalBackupManager.exportToJson(
                prefs = state.prefs,
                pineScripts = db.pineScriptDao().getAll(),
                watchlist = db.watchlistDao().getAll(),
                customProviders = db.customProviderDao().getAll(),
                alertRules = db.alertDao().getAllRules(),
                drawings = db.drawingDao().getAll()
            )
            withContext(Dispatchers.Main) {
                onJsonReady(json)
            }
        }
    }

    fun importLocalBackupJson(rawJson: String) {
        val currentState = _uiState.value
        val parsed = LocalBackupManager.parseBackupJson(rawJson, currentState.prefs)
        if (parsed == null) {
            val err = if (currentState.prefs.language == AppLanguage.ES) {
                "El portapapeles no tiene un backup válido de TradeCanvas"
            } else {
                "Clipboard does not contain a valid TradeCanvas backup"
            }
            _uiState.update { it.copy(toastMessage = err) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsStore.restoreFromBackup(parsed.prefs)

            val existingScripts = db.pineScriptDao().getAll().associateBy { it.id }
            parsed.pineScripts.forEach { imported ->
                val prev = existingScripts[imported.id]
                if (imported.isBuiltIn && prev != null) {
                    db.pineScriptDao().upsert(
                        prev.copy(
                            isActive = imported.isActive,
                            inputOverridesJson = imported.inputOverridesJson,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                } else if (!imported.isBuiltIn && imported.sourceCode.isNotBlank()) {
                    db.pineScriptDao().upsert(imported)
                }
            }

            if (parsed.watchlist.isNotEmpty()) {
                parsed.watchlist.forEach { db.watchlistDao().upsert(it) }
            }
            if (parsed.customProviders.isNotEmpty()) {
                parsed.customProviders.forEach { db.customProviderDao().upsert(it) }
            }
            if (parsed.drawings.isNotEmpty()) {
                parsed.drawings.forEach { db.drawingDao().upsert(it) }
            }
            if (parsed.alertRules.isNotEmpty()) {
                val existingRules = db.alertDao().getAllRules()
                var insertedAnyAlert = false
                parsed.alertRules.forEach { rule ->
                    val duplicate = existingRules.any {
                        it.exchange == rule.exchange &&
                            it.symbol == rule.symbol &&
                            it.conditionType == rule.conditionType &&
                            it.thresholdPrice == rule.thresholdPrice &&
                            it.signalName == rule.signalName
                    }
                    if (!duplicate) {
                        db.alertDao().upsertRule(rule)
                        insertedAnyAlert = true
                    }
                }
                if (insertedAnyAlert) {
                    AlertDispatcher.markRulesMutated()
                }
            }

            val msg = if (parsed.prefs.language == AppLanguage.ES) {
                "Backup restaurado (${parsed.pineScripts.size} scripts, ${parsed.drawings.size} dibujos)"
            } else {
                "Backup restored (${parsed.pineScripts.size} scripts, ${parsed.drawings.size} drawings)"
            }
            _uiState.update { it.copy(toastMessage = msg) }
            requestIndicatorEval(immediate = true)
        }
    }

    // ── Module 8: Separate Collection Export / Import (Templates, .pine, Symbol Drawings) ──

    fun exportIndicatorTemplatesToJson(): String {
        val state = _uiState.value
        val custom = TemplateJsonCodec.decodeIndicatorTemplates(state.prefs.customIndicatorTemplatesJson)
        val templatesToExport = custom.ifEmpty { BuiltInTemplates.indicatorTemplates }
        return LocalBackupManager.exportIndicatorTemplatesJson(templatesToExport)
    }

    fun importIndicatorTemplatesFromJson(rawJson: String): Boolean {
        val state = _uiState.value
        val parsed = LocalBackupManager.parseIndicatorTemplatesImport(rawJson)
        if (parsed == null) {
            val err = if (state.prefs.language == AppLanguage.ES) {
                "Portapapeles sin plantillas de indicadores válidas"
            } else {
                "Clipboard does not contain valid indicator templates"
            }
            _uiState.update { it.copy(toastMessage = err) }
            return false
        }
        val existing = TemplateJsonCodec.decodeIndicatorTemplates(state.prefs.customIndicatorTemplatesJson)
        val merged = (parsed + existing.filter { cur -> parsed.none { it.name.equals(cur.name, ignoreCase = true) } })
        val encoded = TemplateJsonCodec.encodeIndicatorTemplates(merged)
        val okMsg = if (state.prefs.language == AppLanguage.ES) {
            "Plantillas importadas (${parsed.size})"
        } else {
            "Imported templates (${parsed.size})"
        }
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(customIndicatorTemplatesJson = encoded),
                hasUnsavedSessionChanges = true,
                toastMessage = okMsg
            )
        }
        launchPrefsWrite { prefsStore.setCustomIndicatorTemplatesJson(encoded) }
        return true
    }

    fun importPineScriptText(rawText: String): Boolean {
        val state = _uiState.value
        val parsed = LocalBackupManager.parsePineScriptImport(rawText)
        if (parsed == null) {
            val err = com.example.i18n.stringsFor(state.prefs.language).pineImportScriptErrMsg
            _uiState.update { it.copy(toastMessage = err) }
            return false
        }
        val (title, normalizedCode) = parsed
        val id = "custom_${UUID.randomUUID()}"
        val entity = PineScriptEntity(
            id = id,
            title = title,
            sourceCode = normalizedCode,
            isBuiltIn = false,
            isActive = true,
            inputOverridesJson = "{}",
            updatedAtMs = System.currentTimeMillis()
        )
        val okMsg = "${com.example.i18n.stringsFor(state.prefs.language).pineImportScriptOkMsg}: $title"
        viewModelScope.launch(Dispatchers.IO) {
            db.pineScriptDao().upsert(entity)
            _uiState.update {
                it.copy(
                    selectedStudioScriptId = id,
                    editorDiagnostics = emptyList(),
                    hasUnsavedSessionChanges = true,
                    toastMessage = okMsg
                )
            }
            requestIndicatorEval(immediate = true)
        }
        return true
    }

    fun exportCurrentSymbolDrawingsToJson(): String {
        val state = _uiState.value
        return LocalBackupManager.exportSymbolDrawingsJson(
            symbol = state.activeSymbolMeta.symbol,
            drawings = currentDrawings.value
        )
    }

    fun importCurrentSymbolDrawingsFromJson(rawJson: String): Boolean {
        val state = _uiState.value
        val parsed = LocalBackupManager.parseSymbolDrawingsImport(
            rawJson = rawJson,
            targetExchange = state.prefs.activeProviderId,
            targetSymbol = state.activeSymbolMeta.symbol
        )
        if (parsed == null) {
            val err = if (state.prefs.language == AppLanguage.ES) {
                "Portapapeles sin dibujos válidos para ${state.activeSymbolMeta.symbol}"
            } else {
                "Clipboard has no valid drawings for ${state.activeSymbolMeta.symbol}"
            }
            _uiState.update { it.copy(toastMessage = err) }
            return false
        }
        val okMsg = if (state.prefs.language == AppLanguage.ES) {
            "Dibujos importados (${parsed.size})"
        } else {
            "Imported drawings (${parsed.size})"
        }
        viewModelScope.launch(Dispatchers.IO) {
            parsed.forEach { db.drawingDao().upsert(it) }
            _uiState.update {
                it.copy(
                    hasUnsavedSessionChanges = true,
                    toastMessage = okMsg
                )
            }
        }
        return true
    }

    // ── Gemini AI Assistant (Module 1: Secure Key & Live Chart Analyst) ──

    fun saveGeminiApiKey(rawKey: String): Boolean {
        val strings = stringsFor(_uiState.value.prefs.language)
        val saved = geminiKeyStore.saveApiKey(rawKey)
        _uiState.update {
            it.copy(
                hasActiveGeminiKey = geminiKeyStore.hasActiveGeminiKey.value,
                geminiKeyMask = geminiKeyStore.maskedKeyPreview.value,
                toastMessage = if (saved) strings.aiKeySavedMsg else strings.aiKeyInvalidFormatMsg
            )
        }
        return saved
    }

    fun deleteGeminiApiKey() {
        val strings = stringsFor(_uiState.value.prefs.language)
        aiAnalystJob?.cancel()
        lastAiAnalystPrompt = null
        geminiKeyStore.deleteApiKey()
        _uiState.update {
            it.copy(
                hasActiveGeminiKey = false,
                geminiKeyMask = "",
                aiAnalystMessages = emptyList(),
                isAiAnalystLoading = false,
                aiAnalystError = null,
                toastMessage = strings.aiKeyDeletedMsg
            )
        }
    }

    fun updateVisibleScreenViewport(barRange: IntRange, minPrice: Double, maxPrice: Double) {
        val current = _uiState.value
        val nextPrice = minPrice to maxPrice
        if (current.visibleScreenBarRange == barRange && current.visibleScreenPriceRange == nextPrice) return
        _uiState.update {
            it.copy(
                visibleScreenBarRange = barRange,
                visibleScreenPriceRange = nextPrice
            )
        }
    }

    fun sendChartAnalystPrompt(rawPrompt: String) {
        val cleanPrompt = rawPrompt.trim()
        val state = _uiState.value
        if (cleanPrompt.isEmpty() || !state.hasActiveGeminiKey || state.isAiAnalystLoading) return

        val userTurn = GeminiChatTurn(role = GeminiRole.USER, text = cleanPrompt)
        val nextConversation = (state.aiAnalystMessages + userTurn).takeLast(20)
        lastAiAnalystPrompt = cleanPrompt
        _uiState.update {
            it.copy(
                aiAnalystMessages = nextConversation,
                isAiAnalystLoading = true,
                aiAnalystError = null
            )
        }
        executeChartAnalystRequest(nextConversation)
    }

    fun retryLastChartAnalystPrompt() {
        val state = _uiState.value
        if (!state.hasActiveGeminiKey || state.isAiAnalystLoading) return
        val existing = state.aiAnalystMessages
        val conversationToSend = if (existing.lastOrNull()?.role == GeminiRole.USER) {
            existing.takeLast(20)
        } else {
            val fallback = lastAiAnalystPrompt?.trim().orEmpty()
            if (fallback.isEmpty()) return
            val appended = (existing + GeminiChatTurn(role = GeminiRole.USER, text = fallback)).takeLast(20)
            _uiState.update { it.copy(aiAnalystMessages = appended) }
            appended
        }
        _uiState.update { it.copy(isAiAnalystLoading = true, aiAnalystError = null) }
        executeChartAnalystRequest(conversationToSend)
    }

    fun clearChartAnalystChat() {
        aiAnalystJob?.cancel()
        lastAiAnalystPrompt = null
        _uiState.update {
            it.copy(
                aiAnalystMessages = emptyList(),
                isAiAnalystLoading = false,
                aiAnalystError = null
            )
        }
    }

    fun dismissChartAnalystError() {
        _uiState.update { it.copy(aiAnalystError = null) }
    }

    private fun executeChartAnalystRequest(conversationSnapshot: List<GeminiChatTurn>) {
        aiAnalystJob?.cancel()
        aiAnalystJob = viewModelScope.launch {
            val state = _uiState.value
            val strings = stringsFor(state.prefs.language)
            val apiKey = geminiKeyStore.getApiKey()
            if (apiKey.isBlank()) {
                _uiState.update {
                    it.copy(
                        isAiAnalystLoading = false,
                        aiAnalystError = strings.aiErrorInvalidKeyMsg
                    )
                }
                return@launch
            }

            val systemPrompt = ChartContextSerializer.buildAnalystSystemPrompt(
                language = state.prefs.language,
                symbolMeta = state.activeSymbolMeta,
                timeframe = state.prefs.activeTimeframe,
                chartType = state.prefs.chartType,
                candles = state.visibleCandles,
                tickerQuote = null,
                indicatorModels = state.indicatorModels,
                hiddenIndicatorIds = state.hiddenIndicatorIds,
                drawings = currentDrawings.value,
                hideAllDrawings = state.prefs.hideAllDrawings,
                pineScripts = pineScripts.value,
                isReplayActive = state.replay.isActive,
                visibleBarRange = state.visibleScreenBarRange,
                visiblePriceRange = state.visibleScreenPriceRange,
                strictScreenOnly = true
            )

            when (val result = geminiRepository.generateContent(
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                conversation = conversationSnapshot,
                temperature = 0.3,
                maxOutputTokens = 1600
            )) {
                is GeminiResult.Success -> {
                    val replyTurn = GeminiChatTurn(role = GeminiRole.MODEL, text = result.text)
                    _uiState.update { cur ->
                        cur.copy(
                            aiAnalystMessages = (cur.aiAnalystMessages + replyTurn).takeLast(24),
                            isAiAnalystLoading = false,
                            aiAnalystError = null
                        )
                    }
                }
                is GeminiResult.QuotaExceeded -> {
                    _uiState.update {
                        it.copy(
                            isAiAnalystLoading = false,
                            aiAnalystError = strings.aiErrorQuotaMsg
                        )
                    }
                }
                is GeminiResult.InvalidApiKey -> {
                    _uiState.update {
                        it.copy(
                            isAiAnalystLoading = false,
                            aiAnalystError = strings.aiErrorInvalidKeyMsg
                        )
                    }
                }
                is GeminiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isAiAnalystLoading = false,
                            aiAnalystError = strings.aiErrorNetworkMsg
                        )
                    }
                }
                is GeminiResult.ApiError -> {
                    _uiState.update {
                        it.copy(
                            isAiAnalystLoading = false,
                            aiAnalystError = result.message.ifBlank { strings.aiErrorNetworkMsg }
                        )
                    }
                }
            }
        }
    }

    // =========================================================================
    // Open Position Visualization & Management (Bitget Futures & SimpleFX ONLY)
    // Strictly NO order-opening functionality.
    // =========================================================================

    private suspend fun loadProviderCredentialsForPositions(providerId: String): Pair<Map<String, String>, Boolean>? {
        val conn = db.apiConnectionDao().getById(providerId) ?: return null
        val creds = runCatching { LocalCredentialCrypto.decryptMap(conn.encryptedPayload) }.getOrNull()
            ?: return null
        val hasKeys = if (providerId.equals(ExchangeId.BITGET_FUTURES.id, ignoreCase = true)) {
            !creds["apiKey"].isNullOrBlank() && !creds["apiSecret"].isNullOrBlank() && !creds["passphrase"].isNullOrBlank()
        } else {
            !creds["clientId"].isNullOrBlank() && !creds["clientSecret"].isNullOrBlank()
        }
        if (!hasKeys) return null
        val isDemo = conn.environment.equals("DEMO", ignoreCase = true)
        return creds to isDemo
    }

    private fun syncOpenPositionsPolling(
        providerId: String,
        symbol: String,
        forceReset: Boolean = false,
        preserveExisting: Boolean = false
    ) {
        val supported = isPositionManagementSupported(providerId)
        val marketKey = providerId.uppercase() to symbol.uppercase()
        if (!supported) {
            openPositionsPollJob?.cancel()
            openPositionsPollJob = null
            openPositionsMarketKey = null
            _openPositionsState.update {
                OpenPositionsUiState(
                    isSupportedProvider = false,
                    hasCredentials = false,
                    positions = emptyList(),
                    showOnChart = it.showOnChart
                )
            }
            return
        }
        if (!forceReset && openPositionsMarketKey == marketKey && openPositionsPollJob?.isActive == true) {
            return
        }
        openPositionsPollJob?.cancel()
        openPositionsMarketKey = marketKey
        if (!preserveExisting) {
            _openPositionsState.update {
                it.copy(
                    isSupportedProvider = true,
                    positions = emptyList(),
                    selectedClosePositionId = null,
                    lastError = null
                )
            }
        }
        openPositionsPollJob = viewModelScope.launch(Dispatchers.IO) {
            var isFirst = true
            var lastToastedError: String? = null
            while (true) {
                val auth = loadProviderCredentialsForPositions(providerId)
                if (auth == null) {
                    _openPositionsState.update {
                        it.copy(
                            isSupportedProvider = true,
                            hasCredentials = false,
                            positions = emptyList(),
                            isLoading = false,
                            lastError = null
                        )
                    }
                    break
                }
                if (isFirst && !preserveExisting) {
                    _openPositionsState.update { it.copy(hasCredentials = true, isLoading = true) }
                }
                val liveMark = _uiState.value.fullCandles.lastOrNull()?.close
                val result = OpenPositionService.fetchOpenPositions(
                    providerId = providerId,
                    chartSymbol = symbol,
                    creds = auth.first,
                    isDemo = auth.second,
                    liveMarkPrice = liveMark
                )
                result.onSuccess { list ->
                    lastToastedError = null
                    _openPositionsState.update { cur ->
                        val keepSelected = cur.selectedClosePositionId?.takeIf { sel -> list.any { it.id == sel } }
                        cur.copy(
                            isSupportedProvider = true,
                            hasCredentials = true,
                            positions = list,
                            isLoading = false,
                            lastError = null,
                            selectedClosePositionId = keepSelected
                        )
                    }
                }.onFailure { err ->
                    val errMsg = err.message ?: "Error al consultar posiciones abiertas."
                    _openPositionsState.update { cur ->
                        cur.copy(
                            isSupportedProvider = true,
                            hasCredentials = true,
                            isLoading = false,
                            lastError = errMsg
                        )
                    }
                    if (errMsg != lastToastedError) {
                        lastToastedError = errMsg
                        _uiState.update { it.copy(toastMessage = errMsg) }
                    }
                }
                isFirst = false
                delay(5_000L)
            }
        }
    }

    fun refreshOpenPositions(preserveExisting: Boolean = true) {
        val prefs = _uiState.value.prefs
        val sym = _uiState.value.activeSymbolMeta.symbol.ifBlank { prefs.activeSymbol }
        syncOpenPositionsPolling(
            providerId = prefs.activeProviderId,
            symbol = sym,
            forceReset = true,
            preserveExisting = preserveExisting
        )
    }

    fun toggleShowOpenPositionsOnChart() {
        _openPositionsState.update { it.copy(showOnChart = !it.showOnChart) }
    }

    fun requestOpenClosePositionSheet(positionId: String) {
        _openPositionsState.update { it.copy(selectedClosePositionId = positionId, lastError = null) }
    }

    fun dismissClosePositionSheet() {
        _openPositionsState.update { it.copy(selectedClosePositionId = null, lastError = null) }
    }

    fun closeOpenPosition(pos: OpenTradePosition, closeSize: Double, isFullClose: Boolean) {
        if (!isPositionManagementSupported(pos.providerId)) return
        viewModelScope.launch(Dispatchers.IO) {
            val auth = loadProviderCredentialsForPositions(pos.providerId)
            if (auth == null) {
                val msg = "Configura tus credenciales API para gestionar posiciones."
                _openPositionsState.update { it.copy(isActionInProgress = false, lastError = msg) }
                _uiState.update { it.copy(toastMessage = msg) }
                return@launch
            }
            _openPositionsState.update { it.copy(isActionInProgress = true, lastError = null) }
            when (val res = OpenPositionService.closePosition(pos, closeSize, isFullClose, auth.first, auth.second)) {
                is TradeActionResult.Success -> {
                    _openPositionsState.update {
                        it.copy(
                            isActionInProgress = false,
                            selectedClosePositionId = if (isFullClose) null else it.selectedClosePositionId,
                            lastError = null
                        )
                    }
                    _uiState.update { it.copy(toastMessage = res.message) }
                    refreshOpenPositions()
                }
                is TradeActionResult.Error -> {
                    _openPositionsState.update { it.copy(isActionInProgress = false, lastError = res.message) }
                    _uiState.update { it.copy(toastMessage = res.message) }
                }
            }
        }
    }

    fun updatePositionStopLoss(pos: OpenTradePosition, newSlPrice: Double) {
        if (!isPositionManagementSupported(pos.providerId)) return
        viewModelScope.launch(Dispatchers.IO) {
            val auth = loadProviderCredentialsForPositions(pos.providerId)
            if (auth == null) {
                val msg = "Configura tus credenciales API para modificar el Stop Loss."
                _openPositionsState.update { it.copy(isActionInProgress = false, lastError = msg) }
                _uiState.update { it.copy(toastMessage = msg) }
                return@launch
            }
            _openPositionsState.update { it.copy(isActionInProgress = true, lastError = null) }
            val minTick = _uiState.value.activeSymbolMeta.minTick
            when (val res = OpenPositionService.updateStopLoss(pos, newSlPrice, auth.first, auth.second, minTick)) {
                is TradeActionResult.Success -> {
                    _openPositionsState.update { it.copy(isActionInProgress = false, lastError = null) }
                    _uiState.update { it.copy(toastMessage = res.message) }
                    refreshOpenPositions(preserveExisting = true)
                }
                is TradeActionResult.Error -> {
                    _openPositionsState.update { it.copy(isActionInProgress = false, lastError = res.message) }
                    _uiState.update { it.copy(toastMessage = res.message) }
                }
            }
        }
    }

    fun movePositionSlToBreakEven(pos: OpenTradePosition, liveMarkPrice: Double? = null) {
        val error = validateBreakEvenSlMove(pos, liveMarkPrice)
        if (error != null) {
            _openPositionsState.update { it.copy(lastError = error) }
            _uiState.update { it.copy(toastMessage = error) }
            return
        }
        updatePositionStopLoss(pos, pos.breakEvenPrice)
    }

    fun updatePositionTakeProfit(pos: OpenTradePosition, tpOrderId: String, newTpPrice: Double) {
        if (!isPositionManagementSupported(pos.providerId)) return
        viewModelScope.launch(Dispatchers.IO) {
            val auth = loadProviderCredentialsForPositions(pos.providerId)
            if (auth == null) {
                val msg = "Configura tus credenciales API para modificar el Take Profit."
                _openPositionsState.update { it.copy(isActionInProgress = false, lastError = msg) }
                _uiState.update { it.copy(toastMessage = msg) }
                return@launch
            }
            _openPositionsState.update { it.copy(isActionInProgress = true, lastError = null) }
            val minTick = _uiState.value.activeSymbolMeta.minTick
            when (val res = OpenPositionService.updateTakeProfit(pos, tpOrderId, newTpPrice, auth.first, auth.second, minTick)) {
                is TradeActionResult.Success -> {
                    _openPositionsState.update { it.copy(isActionInProgress = false, lastError = null) }
                    _uiState.update { it.copy(toastMessage = res.message) }
                    refreshOpenPositions(preserveExisting = true)
                }
                is TradeActionResult.Error -> {
                    _openPositionsState.update { it.copy(isActionInProgress = false, lastError = res.message) }
                    _uiState.update { it.copy(toastMessage = res.message) }
                }
            }
        }
    }
}
