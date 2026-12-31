package com.example.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    ES("es", "Español"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ES
    }
}

@Immutable
sealed interface AppStrings {
    val language: AppLanguage
    // Top bar & status
    val liveWs: String
    val restFallback: String
    val cachedOffline: String
    val loadingHistory: String
    val barsLoadedSuffix: String
    val replayBadge: String
    // Bottom actions / navigation
    val navChart: String
    val navPine: String
    val navReplay: String
    val navAlerts: String
    val navSettings: String
    // Watchlist
    val marketsTitle: String
    val searchSymbolHint: String
    val favoritesOnly: String
    val allExchanges: String
    val addCustomSymbol: String
    val symbolPlaceholder: String
    val add: String
    val assetCrypto: String
    val assetGold: String
    val assetIndex: String
    val assetForex: String
    val assetStock: String
    // Pine Studio
    val pineStudioTitle: String
    val tabInputs: String
    val tabEditor: String
    val tabScripts: String
    val tabLogs: String
    val compileAndApply: String
    val saveScript: String
    val newScript: String
    val duplicateScript: String
    val resetInputs: String
    val activeOnChart: String
    val builtInBadge: String
    val noDiagnostics: String
    val compiledOk: String
    val scriptSaved: String
    val scriptNamePrompt: String
    val scriptFilterHint: String
    // Replay
    val replayTitle: String
    val replaySelectPrompt: String
    val replayStep: String
    val replayPlay: String
    val replayPause: String
    val replayExit: String
    val replayBarLabel: String
    // Alerts
    val alertsTitle: String
    val addPriceAlert: String
    val conditionAbove: String
    val conditionBelow: String
    val targetPrice: String
    val webhookUrlLabel: String
    val enableNotificationsBtn: String
    val notificationsGranted: String
    val alertHistory: String
    val noAlertsYet: String
    val testWebhook: String
    // Complete Settings
    val settingsTitle: String
    val languageSetting: String
    val preferPollingSetting: String
    val preferPollingSubtitle: String
    val clearCacheBtn: String
    val cacheClearedMsg: String
    val aboutLicenseTitle: String
    val aboutLicenseBody: String
    val settingsTabGeneral: String
    val settingsTabChart: String
    val showGridLabel: String
    val showVolumeLabel: String
    val showCountdownLabel: String
    val showHudLabel: String
    val crosshairMagnetLabel: String
    val candleThemeLabel: String
    val historyDepthLabel: String
    val alertSoundLabel: String
    val alertVibrateLabel: String
    val cachedBarsStats: String
    val clearDrawingsBtn: String
    val openBrokersHubTitle: String
    val openBrokersHubSub: String
    // Drawing Tools
    val drawToolsTitle: String
    val toolCursor: String
    val toolHorizontal: String
    val toolTrendLine: String
    val toolRay: String
    val toolFib: String
    val toolRect: String
    val toolLongRr: String
    val toolShortRr: String
    val toolNote: String
    val drawDeleteSelected: String
    val drawClearAll: String
    val drawHintTapDrag: String
    val drawNotePrompt: String
    // Brokers, Exchanges & Custom API Engine
    val brokersHubTitle: String
    val tabExchangesBrokers: String
    val tabCustomApiEngine: String
    val testConnectionBtn: String
    val saveCredentialsBtn: String
    val deleteCredentialsBtn: String
    val environmentLive: String
    val environmentDemo: String
    val connectedBadge: String
    val publicOnlyBadge: String
    val keyRequiredBadge: String
    val addSymbolFromProvider: String
    val customApiNameLabel: String
    val customApiBaseUrlLabel: String
    val customApiPathLabel: String
    val customApiAuthModeLabel: String
    val customApiJsonPathLabel: String
    val customApiCreateBtn: String
    val customApiTestBtn: String
    val customApiQuickTemplate: String
    val customApiAutoDetectedBadge: String
    val customApiProbeSymbolLabel: String
    val validationDialogErrorTitle: String
    val validationDialogCloseBtn: String
    // Chart & Mew Evo HUD
    val rsiLabel: String
    val mewActiveHint: String
    val mewDivOnlyHint: String
    val orbActiveHint: String
    val setupWaitingCross: String
    val entryPendingBadge: String
    val entryActiveBadge: String
    val dashboardResult: String
    val dashboardTotal: String
    val dashboardWinRate: String
    // Fullscreen, Theme, Visibility, Paste, 15 Drawings & Side Drawer
    val fullScreenModeLabel: String
    val fullScreenModeSub: String
    val themeModeLabel: String
    val darkModeBtn: String
    val lightModeBtn: String
    val themePresetsLabel: String
    val accentColorLabel: String
    val chartBgColorLabel: String
    val visibleExchangesLabel: String
    val visibleExchangesSub: String
    val pastePineClipboard: String
    val pasteEmptyMsg: String
    val useLivePrice: String
    val toolHorizRay: String
    val toolVertical: String
    val toolCrossLine: String
    val toolExtended: String
    val toolChannel: String
    val toolPriceRange: String
    val toolArrow: String
    val drawStep1Hint: String
    val drawStep2Hint: String
    val drawSingleTapHint: String
    val drawEditLabel: String
    val drawDuplicate: String
    val sideDrawerTools: String
    val sideDrawerIndicators: String
    val sideDrawerFavorites: String
    val sideDrawerAll: String
    val sideDrawerSearchInd: String
    // Module 1: Drawing Precision, Undo/Redo, Lock, Continuous & Exact Coordinates
    val drawUndo: String
    val drawRedo: String
    val drawLock: String
    val drawUnlock: String
    val drawContinuousMode: String
    val drawCoordsBtn: String
    val drawCoordsTitle: String
    val drawPrice1Label: String
    val drawPrice2Label: String
    val drawEntryPrice: String
    val drawTakeProfitPrice: String
    val drawStopLossPrice: String
    val drawChannelPrice3: String
    val drawSaveCoords: String
    // Module 2: Indicators, Subpanes, Movable HUD & Interactive Alerts
    val indLegendTitle: String
    val indHide: String
    val indShow: String
    val indMoveUp: String
    val indMoveDown: String
    val indRemove: String
    val jumpToLatest: String
    val quickAlertAtPrice: String
    val alertCreatedMsg: String
    val alertMovedMsg: String
    // Module 3: Replay Pro, Watchlist/Stream, Alerts Pro, Pine Studio Copy/Undo & Local Backup
    val replayStepBack: String
    val reconnectStream: String
    val deleteSymbol: String
    val clearAlertHistory: String
    val currentMarketAlerts: String
    val allMarketsAlerts: String
    val editAlertTitle: String
    val copyCodeBtn: String
    val codeCopiedMsg: String
    val undoEditBtn: String
    val backupTitle: String
    val backupSub: String
    val exportBackupBtn: String
    val importBackupBtn: String
    val backupCopiedMsg: String
    val backupInvalidMsg: String
    // Module 1 (Phase 2): API-filtered search & full catalogs
    val searchActiveApisSub: String
    val searchRefreshLabel: String
    val fullCatalogCountSuffix: String
    val enablePublicApiBtn: String
    val disablePublicApiBtn: String
    // Module 2 (Phase 2): Chart types & image snapshot
    val chartTypeTitle: String
    val chartCandles: String
    val chartHollowCandles: String
    val chartHeikinAshi: String
    val chartOhlcBars: String
    val chartLine: String
    val chartArea: String
    val chartBaseline: String
    val chartRenko: String
    val chartKagi: String
    val snapshotBtnDesc: String
    val snapshotSavedMsg: String
    val snapshotShareBtn: String
    val snapshotErrorMsg: String
    // Module 3: Simplified Settings Pine UX & Main-screen copyable errors
    val pineSettingsCardTitle: String
    val pineSettingsCardSub: String
    val pineHubSubtitle: String
    val pineHubEditOption: String
    val pineHubEditOptionSub: String
    val pineHubAddOption: String
    val pineHubAddOptionSub: String
    val pineWizardStep1Title: String
    val pineWizardStep2Title: String
    val pineWizardNextBtn: String
    val pineWizardBackBtn: String
    val pineWizardCodeHint: String
    val pineUpdateAndExitBtn: String
    val pineErrorCopyBtn: String
    val pineErrorCopiedMsg: String
    val myPineScriptsSection: String
    val pineInputsTitle: String
    // Module 4: Complete Pro Drawing Suite (all 39 TradeCanvas tools)
    val toolDatePriceRange: String
    val toolFibExtension: String
    val toolEllipse: String
    val toolBrush: String
    val toolInfoLine: String
    val toolTrendAngle: String
    val toolRegressionChannel: String
    val toolPitchfork: String
    val toolFibChannel: String
    val toolGannBox: String
    val toolXabcdPattern: String
    val toolHeadShoulders: String
    val toolElliottImpulse: String
    val toolElliottCorrection: String
    val toolTriangle: String
    val toolArc: String
    val toolCurve: String
    val toolHighlighter: String
    val toolPriceLabel: String
    val toolCallout: String
    val toolAnchoredVwap: String
    val toolDateRange: String
    val toolForecast: String
    val toolBarsPattern: String
    val drawStep2DragHint: String
    val drawBrushHint: String
    val drawObjectsListBtn: String
    val drawObjectsListTitle: String
    val drawObjectsEmpty: String
    val drawNudgeUp: String
    val drawNudgeDown: String
    val drawNudgeLeft: String
    val drawNudgeRight: String
    val drawCatAll: String
    val drawCatLines: String
    val drawCatFibChannel: String
    val drawCatPatterns: String
    val drawCatShapes: String
    val drawCatMeasurePos: String
    // Module 5: On-Chart '+' Alerts & Full Indicator Alerts (RSI, EMA, Custom Pine Plots)
    val alertModePrice: String
    val alertModeIndicator: String
    val alertConditionCross: String
    val alertPriceCrossIndAbove: String
    val alertPriceCrossIndBelow: String
    val alertSelectIndicator: String
    val alertTargetValue: String
    val alertCreateBtn: String
    val alertQuickTitle: String
    val alertQuickIndTitle: String
    val alertMessageLabel: String
    val alertMessagePlaceholder: String
    val alertDeleteLineDesc: String
    val alertRsiOverbought: String
    val alertRsiMidline: String
    val alertRsiOversold: String
    val alertNoOverlayPriceCrossHint: String
    val alertIndicatorBadge: String
    val alertPriceBadge: String
    val alertPlusDesc: String
    // Module 3 (Phase 3): Movable Crosshair (+) Aiming & Interactive Android Replay
    val drawPlaceHereBtn: String
    val drawSetP1Btn: String
    val drawSetP2Btn: String
    val drawPlaceLongBtn: String
    val drawPlaceShortBtn: String
    val drawUndoP1Btn: String
    val replayConfirmCutBtn: String
    val replayTopBtnDesc: String
    // Module 5: Independent candle colors, Save Session, and consolidated Indicator HUD
    val bullCandleColorLabel: String
    val bearCandleColorLabel: String
    val saveSessionBtnDesc: String
    val sessionSavedMsg: String
    val toggleSubpanesLabel: String
    // Module 1 (UI Overhaul): Top bar fx, Zen mode, symbol cycling & favorite timeframes
    val indicatorsBtnDesc: String
    val zenModeEnterDesc: String
    val zenModeExitDesc: String
    val prevSymbolDesc: String
    val nextSymbolDesc: String
    val allTimeframesDesc: String
    val pinTimeframeDesc: String
    // Module 2 (UI Overhaul): Scale modes (LOG/%/INV/AUTO), Ruler, Go to Date, Watermark
    val scaleAutoLabel: String
    val scaleLogLabel: String
    val scalePercentLabel: String
    val scaleInvertLabel: String
    val rulerToolDesc: String
    val rulerPickP1Hint: String
    val rulerPickP2Hint: String
    val rulerClearBtn: String
    val rulerBarsLabel: String
    val goToDateDesc: String
    val goToDateTitle: String
    val goToDateInputLabel: String
    val goToDateRangeHint: String
    val goToDateApplyBtn: String
    val goToDateInvalidMsg: String
    val goToDateStartBtn: String
    val goToDateMidBtn: String
    val goToDateEndBtn: String
    val showWatermarkLabel: String
    // Module 3 (UI Overhaul): Global Drawing Hide/Lock, Object Tree Pro & Quick Alert
    val drawHideAllDesc: String
    val drawShowAllDesc: String
    val drawLockAllDesc: String
    val drawUnlockAllDesc: String
    val drawObjectsSearchHint: String
    val drawLocateOnChartDesc: String
    val drawAddAlertHere: String
    val drawHiddenBadge: String
    // Module 4 (UI Overhaul): Watchlist Pro 24h quotes, sort modes, asset filter & Market Details popover
    val sortOrderLabel: String
    val sortSymbolLabel: String
    val sortChangeDescLabel: String
    val sortChangeAscLabel: String
    val sortVolumeDescLabel: String
    val assetAllLabel: String
    val high24hLabel: String
    val low24hLabel: String
    val vol24hLabel: String
    val change24hLabel: String
    val minTickLabel: String
    val watchlistSavedSection: String
    val watchlistCatalogSection: String
    val marketDetailsTitle: String
    val openMarketsAction: String
    // Module 5 (UI Overhaul): Indicators Pro filters, HUD add/maximize & Pine Studio UX
    val indCatActive: String
    val indAddMoreBtn: String
    val subpaneMaximizeDesc: String
    val subpaneRestoreDesc: String
    val pineEditSearchHint: String
    val pineFilterCustomOnly: String
    val pineEditValueHint: String
    val indNoMatchesHint: String
    // Module 6 (UI Overhaul): Bar Replay Pro & Alerts Management
    val replayRepickDesc: String
    val alertsStatusAll: String
    val alertsStatusActive: String
    val alertsStatusPaused: String
    val alertsPauseAllBtn: String
    val alertsEnableAllBtn: String
    val alertsClearPausedBtn: String
    val alertStatusActiveBadge: String
    val alertStatusTriggeredBadge: String
    val alertStatusPausedBadge: String
    val alertCloneDesc: String
    // Module 7 (UI Overhaul): Brokers Hub Pro search/filter & Settings Pro search/reset
    val brokersSearchHint: String
    val brokersConfiguredOnly: String
    val brokersNoMatchesHint: String
    val settingsSearchHint: String
    val settingsResetChartDefaults: String
    val settingsChartDefaultsResetMsg: String
    val settingsNoMatchesHint: String
    // Expressive Bottom Bar, Wheel Pickers, Unified Menu & Terminal Log
    val navMenu: String
    val menuToolsSection: String
    val menuMoreToolsDesc: String
    val menuLogTile: String
    val menuTerminalLogTitle: String
    val menuPineConsoleTab: String
    val menuAlertHistoryTab: String
    val menuNoLogsHint: String
    val menuRulerTile: String
    val menuSnapshotTile: String
    val menuIndicatorsTile: String
    val menuGoToDateTile: String
    val menuPineStudioTile: String
    val menuClearLogsBtn: String
    val wheelNoWatchlist: String
    // Module 1 (Drawing Utility, Speed, 3-Pt, 45° Snap & Floating Rail)
    val drawSetP3Btn: String
    val drawStep3Hint: String
    val drawUndoP2Btn: String
    val drawDirectDragLabel: String
    val drawAimModeLabel: String
    val drawAngleSnapLabel: String
    val drawStrokeWidthDesc: String
    val drawFloatingRailToggle: String
    val drawCatFavorites: String
    val drawCatRecents: String
    val drawPrice3Label: String
    val drawRecentsEmpty: String
    val creditsTitle: String
    val creditsBody: String
    // Module 2 & 3: 7-Category Pro Catalog, Multi-Vertex Patterns, Date/Time Coords, Style/ZOrder/TF Visibility & Floating Rail
    val drawCatGannFib: String
    val drawCatChannelsPitchfork: String
    val drawCatProjectionMeasure: String
    val drawCatShapesBrushes: String
    val drawCatTextStickers: String
    val drawSearchToolsHint: String
    val drawRecentsStripLabel: String
    val drawFinishPolylineBtn: String
    val drawSetPointPrefix: String
    val drawStepPolylineHint: String
    val drawStepPatternHintPrefix: String
    val drawVertexTimeLabel: String
    val drawVertexBarLabel: String
    val drawVertexPriceLabel: String
    val drawZOrderLabel: String
    val drawLayerFrontBtn: String
    val drawLayerBackBtn: String
    val drawTfVisibilityLabel: String
    val drawTfAllLabel: String
    val drawTfLe15mLabel: String
    val drawTfLe1hLabel: String
    val drawTfGe1hLabel: String
    val drawTfGe4hLabel: String
    val drawStyleFillAlphaLabel: String
    val drawStyleExtendLeftLabel: String
    val drawStyleExtendRightLabel: String
    val drawStyleMidlineLabel: String
    val drawStyleLabelsLabel: String
    val drawRailRotateDesc: String
    val drawRailTrashDesc: String
    // New Gann & Fib Tools
    val toolFibTimeZone: String
    val toolTrendBasedFibTime: String
    val toolFibCircles: String
    val toolFibArcs: String
    val toolFibWedge: String
    val toolGannFan: String
    val toolGannSquare: String
    // New Channels & Pitchfork Tools
    val toolDisjointChannel: String
    val toolFlatTopBottomChannel: String
    val toolSchiffPitchfork: String
    val toolModifiedSchiffPitchfork: String
    val toolInsidePitchfork: String
    // New Patterns & Elliott Tools
    val toolCypherPattern: String
    val toolAbcdPattern: String
    val toolThreeDrives: String
    val toolElliottTripleCombo: String
    val toolCyclicLines: String
    val toolTimeCycles: String
    // New Projection & Measurement Tools
    val toolProjection: String
    val toolGhostFeed: String
    val toolAnchoredVolumeProfile: String
    // New Shapes & Annotations
    val toolRotatedRectangle: String
    val toolPolyline: String
    val toolAnchoredText: String
    val toolPriceNote: String
    val toolArrowUp: String
    val toolArrowDown: String
    val toolFlagMark: String
    val toolStickerBull: String
    val toolStickerBear: String
    val toolStickerAlert: String
    val toolStickerTarget: String
    // Module 4: Templates, Fib Presets, Smart Magnet & Plot Overrides
    val drawTemplatesBtn: String
    val drawTemplatesTitle: String
    val drawSaveTemplateTitle: String
    val drawTemplateNameHint: String
    val drawSaveTemplateBtn: String
    val drawFibPresetLabel: String
    val drawCustomFibLabel: String
    val drawCustomFibHint: String
    val drawTemplateAppliedMsg: String
    val magnetModeLabel: String
    val magnetOffLabel: String
    val magnetWeakLabel: String
    val magnetStrongLabel: String
    val indCombosTitle: String
    val indSaveComboBtn: String
    val indComboNameHint: String
    val indComboAppliedMsg: String
    val pinePlotStylesTitle: String
    val pinePlotVisibleLabel: String
    val pinePlotWidthLabel: String
    // Module 5: Subpane Drawings, Unified Object Tree & Dynamic Drawing Alerts
    val objectsTabAll: String
    val objectsTabDrawings: String
    val objectsTabIndicators: String
    val paneMainLabel: String
    val paneSubLabel: String
    val drawHideDrawing: String
    val drawShowDrawing: String
    val alertDrawingBadge: String
    val drawAddLineAlert: String
    val alertDrawingCross: String
    val drawTpAlertShort: String
    val drawSlAlertShort: String
    val indObjectsEmpty: String
    // Module 6: Position Risk Calculator, Replay Outcomes, Quick Toggles & Pine v6 Snippets
    val drawAccountSizeLabel: String
    val drawRiskPercentLabel: String
    val drawPositionQtyLabel: String
    val drawExtendRightShort: String
    val drawTfScopeShort: String
    val drawTfAllShort: String
    val drawOutcomeTpHit: String
    val drawOutcomeSlHit: String
    val drawOutcomeOpen: String
    val drawPosStatsLabel: String
    val drawPosStatRatioOnly: String
    val drawPosStatAll: String
    val drawPosStatRatio: String
    val drawPosStatSide: String
    val drawPosStatQty: String
    val drawPosStatTargets: String
    val drawPosColorsLabel: String
    val drawPosColorProfit: String
    val drawPosColorLoss: String
    val drawPosColorEntry: String
    val drawPosColorClassicPreset: String
    val drawPosColorThemePreset: String
    val drawPosColorSetDefaultBtn: String
    val drawPosColorDefaultSavedMsg: String
    val pineSnippetsLabel: String
    val pineValidateBtn: String
    val pineValidateOkMsg: String
    // Module 6 (Catalog & Chart Types Parity): 18 Chart Types, Box/ATR config & Indicator Drawer Filters
    val chartHighLow: String
    val chartColumns: String
    val chartLineMarkers: String
    val chartStepLine: String
    val chartHlcArea: String
    val chartVolumeCandles: String
    val chartLineBreak: String
    val chartPointFigure: String
    val chartRangeBars: String
    val chartBoxConfigBtn: String
    val chartBoxConfigTitle: String
    val chartBoxModeAtr: String
    val chartBoxModeFixed: String
    val chartBoxAtrLenLabel: String
    val chartBoxFixedSizeLabel: String
    val chartBoxReversalLabel: String
    val chartBoxLineBreakLabel: String
    val chartBoxApplyBtn: String
    val chartBoxResetBtn: String
    val indPanelAll: String
    val indPanelOverlay: String
    val indPanelSubpanel: String
    val indBadgeNative: String
    val indBadgePineV6: String
    val indActiveCounterPrefix: String
    val indDefaultParamsPrefix: String
    val indInstanceActiveLabel: String
    // Module 7: Pine Studio v6 Library, Mobile Editor, Live Preview & Strategy Tester
    val pineHubLibraryOption: String
    val pineHubLibraryOptionSub: String
    val pineLibAllTab: String
    val pineLibMyScriptsTab: String
    val pineLibStartersTab: String
    val pineLibBuiltInTab: String
    val pineStarterPreviewBtn: String
    val pineStarterCloneBtn: String
    val pineEditorFormatBtn: String
    val pineEditorFormattedMsg: String
    val pineEditorLivePreviewBtn: String
    val pineEditorLivePreviewTitle: String
    val pineEditorLivePreviewInputsLabel: String
    val pineEditorTabCode: String
    val pineEditorTabStrategy: String
    val pineStrategyNetProfit: String
    val pineStrategyWinRate: String
    val pineStrategyProfitFactor: String
    val pineStrategyMaxDrawdown: String
    val pineStrategyTotalTrades: String
    val pineStrategyTradesLogTitle: String
    val pineStrategyEmptyMsg: String
    val pineExportScriptBtn: String
    val pineImportScriptBtn: String
    val pineExportScriptCopiedMsg: String
    val pineImportScriptOkMsg: String
    val pineImportScriptErrMsg: String
    // Module 8: Quick Drag Ruler, Multi-Chart Symbol Sync & Separate Collections Export/Import
    val quickMeasureBtnLabel: String
    val quickMeasureDragHint: String
    val multiChartToggleLabel: String
    val multiChartPanePrimary: String
    val multiChartPaneSecondary: String
    val multiChartTopLabel: String
    val multiChartBottomLabel: String
    val multiChartSwapPanesDesc: String
    val multiChartSelectPanePairHint: String
    val syncDrawingsBySymbolLabel: String
    val syncDrawingsBySymbolSub: String
    val exportTemplatesBtn: String
    val importTemplatesBtn: String
    val exportDrawingsSymbolBtn: String
    val importDrawingsSymbolBtn: String
    val collectionsBackupTitle: String
    // AI Assistant (Gemini) - Module 1
    val aiSectionTitle: String
    val aiApiKeyLabel: String
    val aiApiKeyPlaceholder: String
    val aiSaveKeyBtn: String
    val aiDeleteKeyBtn: String
    val aiStatusActive: String
    val aiStatusInactive: String
    val aiKeySavedMsg: String
    val aiKeyInvalidFormatMsg: String
    val aiKeyDeletedMsg: String
    val aiShowKeyDesc: String
    val aiHideKeyDesc: String
    val aiAnalystTitle: String
    val aiAnalystEntryDesc: String
    val aiAnalystEmptyHint: String
    val aiAnalystPromptHint: String
    val aiAnalystSendDesc: String
    val aiAnalystClearDesc: String
    val aiAnalystThinking: String
    val aiAnalystRetryBtn: String
    val aiErrorQuotaMsg: String
    val aiErrorInvalidKeyMsg: String
    val aiErrorNetworkMsg: String
    val aiContextCandlesLabel: String
    val aiContextIndicatorsLabel: String
    val aiContextDrawingsLabel: String
    val aiContextScriptsLabel: String
    val aiQuickPromptTrend: String
    val aiQuickPromptLevels: String
    val aiQuickPromptIndicators: String
    val aiQuickPromptRisk: String
    // AI Assistant (Gemini) - Module 2 (Pine Script Copilot)
    val copilotTitle: String
    val copilotBtnDesc: String
    val copilotEmptyHint: String
    val copilotPromptHint: String
    val copilotSendDesc: String
    val copilotPublishBtn: String
    val copilotFixErrorsBtn: String
    val copilotSaveDraftBtn: String
    val copilotDraftSavedMsg: String
    val copilotDraftBadge: String
    val copilotPublishSuccessMsg: String
    val copilotErrorsTitle: String
    val copilotQuotaDraftNotice: String
    val copilotNetworkDraftNotice: String
    val copilotCodeReadyBadge: String
    val copilotEditManualBtn: String
    val copilotThinkingMsg: String
    val copilotQuickEma: String
    val copilotQuickRsi: String
    val copilotQuickStrategy: String
    val copilotQuickBreakout: String
    val copilotFixWithAiBtn: String
    val copilotOpenChatBtn: String
    val copilotBlockedApplyMsg: String
    // Symbol Search, Multi-List Watchlists & Telegram Integration
    val symbolSearchTitle: String
    val symbolSearchSub: String
    val addedToWatchlistShort: String
    val watchlistManagerTitle: String
    val newWatchlistBtn: String
    val watchlistNameLabel: String
    val editWatchlistTitle: String
    val deleteWatchlistBtn: String
    val watchlistColorLabel: String
    val emptyWatchlistGroupHint: String
    val watchlistOpenSearchBtn: String
    val watchlistSwipeDeleteHint: String
    val watchlistMoveUpDesc: String
    val watchlistMoveDownDesc: String
    val telegramSectionTitle: String
    val telegramBotTokenLabel: String
    val telegramBotTokenHint: String
    val telegramChatIdLabel: String
    val telegramChatIdHint: String
    val telegramTestBtn: String
    val telegramSaveBtn: String
    val telegramClearBtn: String
    val telegramEnabledLabel: String
    val telegramStatusActive: String
    val telegramStatusInactive: String
    val telegramWebhookOptionalHint: String
    val cancelLabel: String
    // Restructured Full-Screen Settings, Custom Palette Editor, Icon Packs, Typography & Autosave
    val settingsSectionAppearance: String
    val settingsSectionTypographyIcons: String
    val settingsSectionChartScales: String
    val settingsSectionApisData: String
    val settingsSectionAlertsTelegram: String
    val settingsSectionAutosaveBackup: String
    val settingsSectionCredits: String
    val settingsViewAllTabs: String
    val settingsViewVisualTab: String
    val settingsTabStyle: String
    val settingsTabData: String
    val settingsSecChartElements: String
    val settingsSecChartMagnet: String
    val settingsSecChartLayout: String
    val settingsSecThemes: String
    val settingsSecQuickColors: String
    val settingsSecCustomPalette: String
    val settingsSecStreamHistory: String
    val settingsSecGeminiAi: String
    val settingsSecCacheCleanup: String
    val settingsSecAlertsChannels: String
    val settingsSecBackupJson: String
    val settingsSecLicense: String
    val settingsSecCredits: String
    val alertsChannelsTitle: String
    val paletteEditorTitle: String
    val paletteEditorSub: String
    val paletteSyncedBadge: String
    val paletteRoleBg: String
    val paletteRoleBull: String
    val paletteRoleBear: String
    val paletteRoleGrid: String
    val paletteRoleText: String
    val paletteRoleAccent: String
    val paletteLightnessLabel: String
    val paletteSaturationLabel: String
    val paletteAutoTextBtn: String
    val paletteApplyBtn: String
    val themeActivePreviewLabel: String
    val themeFilterAll: String
    val themeFilterDark: String
    val themeFilterLight: String
    val themeFilterLinuxDev: String
    val themeFilterMinimal: String
    val themeFilterTrading: String
    val themeCustomLabel: String
    val iconPackTitle: String
    val iconPackSub: String
    val fontSelectorTitle: String
    val fontSelectorSub: String
    val textSizeTitle: String
    val textSizeSub: String
    val appFontSizeLabel: String
    val chartFontSizeLabel: String
    val fontSizeResetBtn: String
    val timezoneAutoLabel: String
    val timezoneAutoSub: String
    val autosaveTitle: String
    // Price Scale Contextual Menu & Enhanced Ruler
    val scaleMenuTitle: String
    val scaleAutoFullLabel: String
    val scaleLogFullLabel: String
    val scalePercentFullLabel: String
    val scaleInvertFullLabel: String
    val scaleResetLabel: String
    val scaleAlertHerePrefix: String
    val rulerDiffLabel: String
    val rulerMagnetLabel: String
    val rulerTapOrDragP2Hint: String
    val rulerTapOutsideHint: String
    val rulerPinLabel: String
    val rulerLockP1Label: String
    val rulerLockP2Label: String
    val rulerSaveDrawingLabel: String
    val rulerResetLabel: String
    val rulerCrosshairP1Hint: String
    val rulerCrosshairP2Hint: String
    val autosaveSub: String
    val autosaveOffLabel: String
    val autosaveLastSavedLabel: String
    val autosaveNeverLabel: String
    val autosaveManualBtn: String
    // Redesigned Mockup UI Strings
    val scaleAutoShortLabel: String
    val chartMoreToolsDesc: String
    val manageAlertsTitle: String
    val indActionBtnLabel: String
    // Unified Markets Hub & Consolidated Settings
    val navMarkets: String
    val marketsTabLists: String
    val marketsTabExplore: String
    val alertsConfigureChannelsBtn: String
    val settingsTabAlertsBackup: String
    // Background Alert Monitoring, Manual Color Picker & TradingView Watchlist Columns
    val backgroundAlertsLabel: String
    val backgroundAlertsSub: String
    val backgroundAlertsActiveBadge: String
    val manualColorPickBtn: String
    val manualColorPickTitle: String
    val watchlistColSymbol: String
    val watchlistColLast: String
    val watchlistColChgPct: String
    // Ephemeral Laser Pointer Presentation Tool
    val menuLaserPointerTile: String
    val laserPointerBadgeTitle: String
    val laserPointerActiveHint: String
    val laserPointerCloseDesc: String
    val laserPointerClearBtn: String
    val laserPointerColorDesc: String
    // Cross-Device Cloud Sync (Google Sign-In + Firestore)
    val cloudSyncTitle: String
    val cloudSyncSub: String
    val cloudSyncPrivacyNote: String
    val cloudSyncSignInBtn: String
    val cloudSyncSignOutBtn: String
    val cloudSyncNowBtn: String
    val cloudSyncAutoLabel: String
    val cloudSyncAutoSub: String
    val cloudSyncStatusConnected: String
    val cloudSyncStatusSyncing: String
    val cloudSyncStatusOffline: String
    val cloudSyncLastSyncLabel: String
    val cloudSyncSignedInMsg: String
    val cloudSyncSignedOutMsg: String
    val cloudSyncSuccessMsg: String
    val cloudSyncNoGoogleAccountErr: String
    val cloudSyncErrPermission: String
    val cloudSyncErrNetwork: String
    val cloudSyncErrGeneric: String
    // Compact TradingView-style Drawing Quick-Edit Bar
    val drawMoreOptionsDesc: String
    val drawColorAndStyleTitle: String
    val drawNudgeGroupLabel: String
    val drawLineStyleLabel: String
    val drawStrokeWidthLabel: String
    val drawDeselectDesc: String
    // Background Reliability & Manual-Only Alerts
    val batteryOptimizationTitle: String
    val batteryOptimizationSub: String
    val batteryUnrestrictedBadge: String
    val batteryRestrictedBadge: String
    val batterySettingsBtn: String
    val manualAlertsOnlyNote: String
    // Custom timeframes & Fullscreen Mis listas / Explorer
    val tfAddCustomBtn: String
    val tfAddCustomTitle: String
    val tfCustomHint: String
    val tfCustomExamples: String
    val tfCustomInvalidMsg: String
    val tfCustomSectionLabel: String
    val watchlistAddListPill: String
    val watchlistAddSymbolPill: String
    val watchlistMenuDescriptions: String
    val watchlistMenuLogos: String
    val watchlistMenuFlags: String
    val watchlistMenuCompactChange: String
    val watchlistMenuReorder: String
    val watchlistNewSectionBtn: String
    val watchlistSectionPrompt: String
    val watchlistMoveToSection: String
    val watchlistSectionNone: String
    val watchlistFlagColorTitle: String
    val watchlistFlagClear: String
    val watchlistAllListsTitle: String
    val watchlistExplorerAddTitle: String
    val watchlistExplorerSectionOptional: String
}

object SpanishStrings : AppStrings {
    override val language = AppLanguage.ES
    override val liveWs = "WS VIVO"
    override val restFallback = "REST 2s"
    override val cachedOffline = "CACHÉ"
    override val loadingHistory = "Cargando historial…"
    override val barsLoadedSuffix = "velas"
    override val replayBadge = "REPLAY"
    override val navChart = "Gráfico"
    override val navPine = "Pine v6"
    override val navReplay = "Replay"
    override val navAlerts = "Alertas"
    override val navSettings = "Ajustes"
    override val marketsTitle = "Mercados y Watchlist"
    override val searchSymbolHint = "Buscar par, índice o broker…"
    override val favoritesOnly = "Favoritos"
    override val allExchanges = "Todos"
    override val addCustomSymbol = "Añadir símbolo"
    override val symbolPlaceholder = "Ej. AVAXUSDT"
    override val add = "Añadir"
    override val assetCrypto = "CRIPTO"
    override val assetGold = "ORO"
    override val assetIndex = "ÍNDICE"
    override val assetForex = "FOREX"
    override val assetStock = "ACCIÓN"
    override val pineStudioTitle = "Pine Studio v6"
    override val tabInputs = "Parámetros"
    override val tabEditor = "Código"
    override val tabScripts = "Scripts"
    override val tabLogs = "Consola"
    override val compileAndApply = "Compilar y Aplicar"
    override val saveScript = "Guardar"
    override val newScript = "Nuevo Script"
    override val duplicateScript = "Duplicar"
    override val resetInputs = "Restablecer"
    override val activeOnChart = "Activo"
    override val builtInBadge = "INTEGRADO"
    override val noDiagnostics = "Sin errores ni advertencias de Pine v6."
    override val compiledOk = "Compilado correctamente"
    override val scriptSaved = "Script guardado localmente"
    override val scriptNamePrompt = "Nombre del script"
    override val scriptFilterHint = "Buscar en código…"
    override val replayTitle = "Bar Replay"
    override val replaySelectPrompt = "Arrastra la línea o toca una vela para cortar"
    override val replayStep = "+1 Vela"
    override val replayPlay = "Reproducir"
    override val replayPause = "Pausar"
    override val replayExit = "Salir"
    override val replayBarLabel = "Vela"
    override val alertsTitle = "Alertas y Webhooks"
    override val addPriceAlert = "Nueva alerta de precio"
    override val conditionAbove = "Precio cruza arriba"
    override val conditionBelow = "Precio cruza abajo"
    override val targetPrice = "Precio objetivo"
    override val webhookUrlLabel = "URL Webhook HTTPS POST (Telegram / Bot)"
    override val enableNotificationsBtn = "Activar notificaciones Android"
    override val notificationsGranted = "Notificaciones activas"
    override val alertHistory = "Registro de alertas"
    override val noAlertsYet = "Sin alertas disparadas aún."
    override val testWebhook = "Probar Webhook"
    override val settingsTitle = "Ajustes Completos"
    override val languageSetting = "Idioma / Language"
    override val preferPollingSetting = "Usar respaldo REST polling (2s)"
    override val preferPollingSubtitle = "Útil si la red móvil bloquea WebSockets"
    override val clearCacheBtn = "Limpiar caché de velas"
    override val cacheClearedMsg = "Caché de velas eliminada"
    override val aboutLicenseTitle = "Licencia GPL-3.0-only y Atribución"
    override val aboutLicenseBody = "Terminal móvil TradeCanvas (GPL-3.0-only) con indicadores integrados Orb (© nanowrg) y Mew (© rangfern). Ejecución 100% local en dispositivo."
    override val settingsTabGeneral = "General"
    override val settingsTabChart = "Gráfico"
    override val showGridLabel = "Mostrar cuadrícula de precios"
    override val showVolumeLabel = "Mostrar histograma de volumen"
    override val showCountdownLabel = "Cuenta regresiva de vela"
    override val showHudLabel = "Mostrar HUD de setup / EMA"
    override val crosshairMagnetLabel = "Imán OHLC en mira y dibujo"
    override val candleThemeLabel = "Paleta de velas"
    override val historyDepthLabel = "Profundidad de historial"
    override val alertSoundLabel = "Sonido en alertas locales"
    override val alertVibrateLabel = "Vibración en alertas"
    override val cachedBarsStats = "Velas en caché local"
    override val clearDrawingsBtn = "Borrar todos los dibujos"
    override val openBrokersHubTitle = "Exchanges, Brokers y Motor de APIs"
    override val openBrokersHubSub = "Bitget, Bitunix, SimpleFX, OANDA, TwelveData, Finnhub y APIs personalizadas"
    override val drawToolsTitle = "Dibujo"
    override val toolCursor = "Cursor"
    override val toolHorizontal = "Horiz."
    override val toolTrendLine = "Tendencia"
    override val toolRay = "Rayo"
    override val toolFib = "Fib"
    override val toolRect = "Zona"
    override val toolLongRr = "Long R:R"
    override val toolShortRr = "Short R:R"
    override val toolNote = "Texto"
    override val drawDeleteSelected = "Borrar"
    override val drawClearAll = "Limpiar"
    override val drawHintTapDrag = "Toca o arrastra en el gráfico"
    override val drawNotePrompt = "Texto de nota en gráfico"
    override val brokersHubTitle = "Exchanges, Brokers y APIs"
    override val tabExchangesBrokers = "Exchanges & Brokers"
    override val tabCustomApiEngine = "Motor API Libre"
    override val testConnectionBtn = "Probar Conexión"
    override val saveCredentialsBtn = "Guardar Cifrado"
    override val deleteCredentialsBtn = "Eliminar Claves"
    override val environmentLive = "Real / Live"
    override val environmentDemo = "Demo / Testnet"
    override val connectedBadge = "CLAVE GUARDADA"
    override val publicOnlyBadge = "PÚBLICO GRATIS"
    override val keyRequiredBadge = "REQUIERE API KEY"
    override val addSymbolFromProvider = "Abrir en Gráfico"
    override val customApiNameLabel = "Nombre del proveedor / broker"
    override val customApiBaseUrlLabel = "Base URL (solo https://)"
    override val customApiPathLabel = "Ruta velas ({symbol}, {interval}, {limit})"
    override val customApiAuthModeLabel = "Autenticación"
    override val customApiJsonPathLabel = "Ruta array JSON (ej. data, result.list)"
    override val customApiCreateBtn = "Guardar API Personalizada"
    override val customApiTestBtn = "Probar Endpoint"
    override val customApiQuickTemplate = "Plantilla rápida:"
    override val customApiAutoDetectedBadge = "Auto-detectado"
    override val customApiProbeSymbolLabel = "Símbolo de prueba"
    override val validationDialogErrorTitle = "Error al validar conexión"
    override val validationDialogCloseBtn = "Entendido"
    override val rsiLabel = "RSI"
    override val mewActiveHint = "Mew + RSI"
    override val mewDivOnlyHint = "Divergencias + RSI (TF > 15m)"
    override val orbActiveHint = "ORB Evo v4 + EMA200 1H + RSI"
    override val setupWaitingCross = "Esperando cruce EMA"
    override val entryPendingBadge = "ORDEN PENDIENTE"
    override val entryActiveBadge = "OP. ACTIVA"
    override val dashboardResult = "RESULTADO"
    override val dashboardTotal = "TOTAL"
    override val dashboardWinRate = "WIN RATE"
    override val fullScreenModeLabel = "Pantalla completa inmersiva"
    override val fullScreenModeSub = "Oculta la barra de notificaciones y sistema"
    override val themeModeLabel = "Modo de interfaz"
    override val darkModeBtn = "Oscuro"
    override val lightModeBtn = "Claro"
    override val themePresetsLabel = "Temas y paletas"
    override val accentColorLabel = "Color de acento"
    override val chartBgColorLabel = "Fondo del gráfico"
    override val visibleExchangesLabel = "Brokers y Exchanges visibles"
    override val visibleExchangesSub = "Muestra u oculta conectores en el selector principal"
    override val pastePineClipboard = "Pegar Pine v6"
    override val pasteEmptyMsg = "El portapapeles está vacío"
    override val useLivePrice = "Actual"
    override val toolHorizRay = "Rayo H."
    override val toolVertical = "Vertical"
    override val toolCrossLine = "Cruz"
    override val toolExtended = "Extend."
    override val toolChannel = "Canal"
    override val toolPriceRange = "Rango %"
    override val toolArrow = "Flecha"
    override val drawStep1Hint = "Mueve la cruz + y pulsa Fijar P1"
    override val drawStep2Hint = "Mueve la cruz + y pulsa Fijar P2"
    override val drawSingleTapHint = "Mueve la cruz + y pulsa Fijar"
    override val drawEditLabel = "Texto"
    override val drawDuplicate = "Clonar"
    override val sideDrawerTools = "Herramientas"
    override val sideDrawerIndicators = "Indicadores"
    override val sideDrawerFavorites = "Favoritos"
    override val sideDrawerAll = "Todos"
    override val sideDrawerSearchInd = "Buscar indicador…"
    override val drawUndo = "Deshacer"
    override val drawRedo = "Rehacer"
    override val drawLock = "Bloquear"
    override val drawUnlock = "Desbloquear"
    override val drawContinuousMode = "Continuo"
    override val drawCoordsBtn = "Precios"
    override val drawCoordsTitle = "Coordenadas exactas"
    override val drawPrice1Label = "Precio 1"
    override val drawPrice2Label = "Precio 2"
    override val drawEntryPrice = "Entrada"
    override val drawTakeProfitPrice = "Take Profit (TP)"
    override val drawStopLossPrice = "Stop Loss (SL)"
    override val drawChannelPrice3 = "Canal (Precio 3)"
    override val drawSaveCoords = "Aplicar"
    override val indLegendTitle = "Indicadores"
    override val indHide = "Ocultar"
    override val indShow = "Mostrar"
    override val indMoveUp = "Subir panel"
    override val indMoveDown = "Bajar panel"
    override val indRemove = "Quitar"
    override val jumpToLatest = "Última vela"
    override val quickAlertAtPrice = "+ Alerta aquí"
    override val alertCreatedMsg = "Alerta creada en"
    override val alertMovedMsg = "Alerta movida a"
    override val replayStepBack = "-1 Vela"
    override val reconnectStream = "Reconectar"
    override val deleteSymbol = "Quitar símbolo"
    override val clearAlertHistory = "Limpiar registro"
    override val currentMarketAlerts = "Este par"
    override val allMarketsAlerts = "Todos"
    override val editAlertTitle = "Editar alerta"
    override val copyCodeBtn = "Copiar"
    override val codeCopiedMsg = "Código Pine v6 copiado"
    override val undoEditBtn = "Deshacer"
    override val backupTitle = "Copia de seguridad local (JSON)"
    override val backupSub = "Exporta o restaura scripts, alertas, watchlist, tema y dibujos (sin claves API)"
    override val exportBackupBtn = "Exportar JSON"
    override val importBackupBtn = "Importar JSON"
    override val backupCopiedMsg = "Backup JSON copiado al portapapeles"
    override val backupInvalidMsg = "El portapapeles no tiene un backup válido de TradeCanvas"
    override val searchActiveApisSub = "Mostrando Binance, Bybit, Bitget, Índices/Oro (Yahoo) y APIs activas"
    override val searchRefreshLabel = "Actualizar"
    override val fullCatalogCountSuffix = "pares"
    override val enablePublicApiBtn = "Activar API Pública en Buscador"
    override val disablePublicApiBtn = "Quitar del Buscador"
    override val chartTypeTitle = "Tipo de gráfico"
    override val chartCandles = "Velas"
    override val chartHollowCandles = "Velas huecas"
    override val chartHeikinAshi = "Heikin Ashi"
    override val chartOhlcBars = "Barras OHLC"
    override val chartLine = "Línea"
    override val chartArea = "Área"
    override val chartBaseline = "Línea base"
    override val chartRenko = "Renko"
    override val chartKagi = "Kagi"
    override val snapshotBtnDesc = "Capturar gráfico"
    override val snapshotSavedMsg = "Captura guardada en Imágenes"
    override val snapshotShareBtn = "Compartir"
    override val snapshotErrorMsg = "No se pudo capturar el gráfico"
    override val pineSettingsCardTitle = "Pine Script v6"
    override val pineSettingsCardSub = "Añadir o editar tus indicadores y estrategias en código"
    override val pineHubSubtitle = "Elige si deseas editar un script existente o añadir uno nuevo"
    override val pineHubEditOption = "Editar"
    override val pineHubEditOptionSub = "Abre un script en pantalla completa para modificar su código"
    override val pineHubAddOption = "Añadir nuevo"
    override val pineHubAddOptionSub = "Paso 1: nombre del script • Paso 2: pegar o escribir código"
    override val pineWizardStep1Title = "Paso 1 de 2 · Nombre del script"
    override val pineWizardStep2Title = "Paso 2 de 2 · Código Pine v6"
    override val pineWizardNextBtn = "Siguiente"
    override val pineWizardBackBtn = "Atrás"
    override val pineWizardCodeHint = "Pega aquí tu código Pine Script v6 o escríbelo manualmente…"
    override val pineUpdateAndExitBtn = "Actualizar y salir"
    override val pineErrorCopyBtn = "Copiar error"
    override val pineErrorCopiedMsg = "Error de Pine copiado al portapapeles"
    override val myPineScriptsSection = "Mis Scripts Pine v6"
    override val pineInputsTitle = "Parámetros del indicador"
    override val toolDatePriceRange = "Rango F+P"
    override val toolFibExtension = "Ext. Fib"
    override val toolEllipse = "Elipse"
    override val toolBrush = "Pincel"
    override val toolInfoLine = "Línea Info"
    override val toolTrendAngle = "Ángulo"
    override val toolRegressionChannel = "Regresión"
    override val toolPitchfork = "Tridente"
    override val toolFibChannel = "Canal Fib"
    override val toolGannBox = "Caja Gann"
    override val toolXabcdPattern = "XABCD"
    override val toolHeadShoulders = "H-C-H"
    override val toolElliottImpulse = "Ondas 1-5"
    override val toolElliottCorrection = "Ondas ABC"
    override val toolTriangle = "Triángulo"
    override val toolArc = "Arco"
    override val toolCurve = "Curva"
    override val toolHighlighter = "Marcador"
    override val toolPriceLabel = "Etiq. Precio"
    override val toolCallout = "Globo"
    override val toolAnchoredVwap = "VWAP Ancl."
    override val toolDateRange = "Rango Fecha"
    override val toolForecast = "Proyección"
    override val toolBarsPattern = "Patrón Velas"
    override val drawStep2DragHint = "Mueve la cruz + y fija P1 → P2"
    override val drawBrushHint = "1 dedo dibuja · 2 dedos mueven/zoom"
    override val drawObjectsListBtn = "Lista"
    override val drawObjectsListTitle = "Dibujos en gráfico"
    override val drawObjectsEmpty = "No hay dibujos en este par."
    override val drawNudgeUp = "Subir"
    override val drawNudgeDown = "Bajar"
    override val drawNudgeLeft = "Izq."
    override val drawNudgeRight = "Der."
    override val drawCatAll = "Todos"
    override val drawCatLines = "Líneas"
    override val drawCatFibChannel = "Fib & Canal"
    override val drawCatPatterns = "Patrones"
    override val drawCatShapes = "Formas & Txt"
    override val drawCatMeasurePos = "Posición & %"
    override val alertModePrice = "Precio"
    override val alertModeIndicator = "Indicador"
    override val alertConditionCross = "Cualquier cruce"
    override val alertPriceCrossIndAbove = "Precio cruza arriba"
    override val alertPriceCrossIndBelow = "Precio cruza abajo"
    override val alertSelectIndicator = "Indicador / Serie"
    override val alertTargetValue = "Nivel objetivo"
    override val alertCreateBtn = "Crear alerta"
    override val alertQuickTitle = "Nueva alerta desde gráfico"
    override val alertQuickIndTitle = "Alerta de indicador"
    override val alertMessageLabel = "Mensaje de la alerta (opcional)"
    override val alertMessagePlaceholder = "Ej: Ruptura confirmada, revisar entrada"
    override val alertDeleteLineDesc = "Eliminar alerta"
    override val alertRsiOverbought = "Sobrecompra 70"
    override val alertRsiMidline = "Media 50"
    override val alertRsiOversold = "Sobreventa 30"
    override val alertNoOverlayPriceCrossHint = "Se activará cuando el precio cruce la línea del indicador"
    override val alertIndicatorBadge = "INDICADOR"
    override val alertPriceBadge = "PRECIO"
    override val alertPlusDesc = "Agregar alerta en este nivel (+)"
    override val drawPlaceHereBtn = "Fijar aquí"
    override val drawSetP1Btn = "Fijar P1"
    override val drawSetP2Btn = "Fijar P2"
    override val drawPlaceLongBtn = "Colocar Long (1:2)"
    override val drawPlaceShortBtn = "Colocar Short (1:2)"
    override val drawUndoP1Btn = "↩ P1"
    override val replayConfirmCutBtn = "Cortar aquí"
    override val replayTopBtnDesc = "Bar Replay"
    override val bullCandleColorLabel = "Color vela alcista"
    override val bearCandleColorLabel = "Color vela bajista"
    override val saveSessionBtnDesc = "Guardar sesión en local"
    override val sessionSavedMsg = "Sesión y configuración guardadas en local"
    override val toggleSubpanesLabel = "Panel inferior"
    override val indicatorsBtnDesc = "Indicadores (fx)"
    override val zenModeEnterDesc = "Pantalla completa"
    override val zenModeExitDesc = "Salir pantalla completa"
    override val prevSymbolDesc = "Símbolo anterior"
    override val nextSymbolDesc = "Siguiente símbolo"
    override val allTimeframesDesc = "Todas las temporalidades"
    override val pinTimeframeDesc = "Fijar temporalidad"
    override val scaleAutoLabel = "AUTO"
    override val scaleLogLabel = "LOG"
    override val scalePercentLabel = "%"
    override val scaleInvertLabel = "INV"
    override val rulerToolDesc = "Regla de medición"
    override val rulerPickP1Hint = "Regla: elige el primer punto en el gráfico"
    override val rulerPickP2Hint = "Toca el segundo punto"
    override val rulerClearBtn = "Limpiar regla"
    override val rulerBarsLabel = "velas"
    override val goToDateDesc = "Ir a fecha"
    override val goToDateTitle = "Ir a fecha y hora"
    override val goToDateInputLabel = "Fecha (AAAA-MM-DD HH:mm)"
    override val goToDateRangeHint = "Disponible"
    override val goToDateApplyBtn = "Ir"
    override val goToDateInvalidMsg = "Usa formato AAAA-MM-DD o AAAA-MM-DD HH:mm"
    override val goToDateStartBtn = "Inicio"
    override val goToDateMidBtn = "Centro"
    override val goToDateEndBtn = "Reciente"
    override val showWatermarkLabel = "Mostrar marca de agua del par"
    override val drawHideAllDesc = "Ocultar dibujos"
    override val drawShowAllDesc = "Mostrar dibujos"
    override val drawLockAllDesc = "Bloquear todos"
    override val drawUnlockAllDesc = "Desbloquear todos"
    override val drawObjectsSearchHint = "Buscar dibujo, nota o precio…"
    override val drawLocateOnChartDesc = "Centrar en gráfico"
    override val drawAddAlertHere = "+ Alerta"
    override val drawHiddenBadge = "Dibujos ocultos"
    override val sortOrderLabel = "Orden"
    override val sortSymbolLabel = "A–Z"
    override val sortChangeDescLabel = "% 24h ↓"
    override val sortChangeAscLabel = "% 24h ↑"
    override val sortVolumeDescLabel = "Vol ↓"
    override val assetAllLabel = "Todos"
    override val high24hLabel = "Máx 24h"
    override val low24hLabel = "Mín 24h"
    override val vol24hLabel = "Vol 24h"
    override val change24hLabel = "Cambio 24h"
    override val minTickLabel = "Tick mín"
    override val watchlistSavedSection = "Watchlist"
    override val watchlistCatalogSection = "Catálogo de mercado"
    override val marketDetailsTitle = "Detalles del par"
    override val openMarketsAction = "Cambiar mercado"
    override val indCatActive = "Activos"
    override val indAddMoreBtn = "+ Añadir"
    override val subpaneMaximizeDesc = "Expandir panel"
    override val subpaneRestoreDesc = "Tamaño normal"
    override val pineEditSearchHint = "Buscar script…"
    override val pineFilterCustomOnly = "Solo míos"
    override val pineEditValueHint = "Valor"
    override val indNoMatchesHint = "Sin indicadores con este filtro"
    override val replayRepickDesc = "Elegir otro corte"
    override val alertsStatusAll = "Todas"
    override val alertsStatusActive = "Activas"
    override val alertsStatusPaused = "Pausadas"
    override val alertsPauseAllBtn = "Pausar todas"
    override val alertsEnableAllBtn = "Activar todas"
    override val alertsClearPausedBtn = "Limpiar pausadas"
    override val alertStatusActiveBadge = "ACTIVA"
    override val alertStatusTriggeredBadge = "DISPARADA"
    override val alertStatusPausedBadge = "PAUSADA"
    override val alertCloneDesc = "Clonar alerta"
    override val brokersSearchHint = "Buscar exchange, broker o API…"
    override val brokersConfiguredOnly = "Conectados"
    override val brokersNoMatchesHint = "No hay proveedores que coincidan con el filtro."
    override val settingsSearchHint = "Filtrar ajustes…"
    override val settingsResetChartDefaults = "Restaurar defaults visuales del gráfico"
    override val settingsChartDefaultsResetMsg = "Apariencia del gráfico restaurada"
    override val settingsNoMatchesHint = "Sin ajustes que coincidan con la búsqueda."
    override val navMenu = "Menú"
    override val menuToolsSection = "Herramientas del gráfico"
    override val menuMoreToolsDesc = "Más herramientas"
    override val menuLogTile = "Log"
    override val menuTerminalLogTitle = "Log del Terminal"
    override val menuPineConsoleTab = "Pine v6 & Consola"
    override val menuAlertHistoryTab = "Alertas"
    override val menuNoLogsHint = "Sin registros o errores recientes."
    override val menuRulerTile = "Regla"
    override val menuSnapshotTile = "Captura"
    override val menuIndicatorsTile = "fx"
    override val menuGoToDateTile = "Fecha/Hora"
    override val menuPineStudioTile = "Pine v6"
    override val menuClearLogsBtn = "Limpiar log"
    override val wheelNoWatchlist = "Sin pares"
    override val drawSetP3Btn = "Fijar P3"
    override val drawStep3Hint = "Mueve y fija el 3er punto (P3)"
    override val drawUndoP2Btn = "↩ P2"
    override val drawDirectDragLabel = "Trazo directo"
    override val drawAimModeLabel = "Mira +"
    override val drawAngleSnapLabel = "45°"
    override val drawStrokeWidthDesc = "Grosor de línea"
    override val drawFloatingRailToggle = "Barra rápida lateral"
    override val drawCatFavorites = "Favs"
    override val drawCatRecents = "Recientes"
    override val drawPrice3Label = "Precio 3 (P3)"
    override val drawRecentsEmpty = "Aún no usaste herramientas en esta sesión"
    override val creditsTitle = "Créditos e inspiración"
    override val creditsBody = "La interfaz está inspirada en el proyecto open-source DegenView (https://github.com/nico-belloni/DegenView) como desarrollo independiente."
    override val drawCatGannFib = "Gann y Fib"
    override val drawCatChannelsPitchfork = "Canales y Tridente"
    override val drawCatProjectionMeasure = "Proyección y Medición"
    override val drawCatShapesBrushes = "Formas y Pinceles"
    override val drawCatTextStickers = "Texto y Stickers"
    override val drawSearchToolsHint = "Buscar herramienta (ej. fib, canal, riesgo)…"
    override val drawRecentsStripLabel = "Recientes"
    override val drawFinishPolylineBtn = "Finalizar"
    override val drawSetPointPrefix = "Fijar"
    override val drawStepPolylineHint = "Fija puntos P1..Pn y pulsa Finalizar"
    override val drawStepPatternHintPrefix = "Mueve la cruz + y fija vértice"
    override val drawVertexTimeLabel = "Fecha/Hora"
    override val drawVertexBarLabel = "Vela #"
    override val drawVertexPriceLabel = "Precio"
    override val drawZOrderLabel = "Capa (Z)"
    override val drawLayerFrontBtn = "Al frente"
    override val drawLayerBackBtn = "Al fondo"
    override val drawTfVisibilityLabel = "Visible en TF"
    override val drawTfAllLabel = "Todas"
    override val drawTfLe15mLabel = "≤ 15m"
    override val drawTfLe1hLabel = "≤ 1H"
    override val drawTfGe1hLabel = "≥ 1H"
    override val drawTfGe4hLabel = "≥ 4H"
    override val drawStyleFillAlphaLabel = "Relleno"
    override val drawStyleExtendLeftLabel = "Ext. Izq"
    override val drawStyleExtendRightLabel = "Ext. Der"
    override val drawStyleMidlineLabel = "Línea media"
    override val drawStyleLabelsLabel = "Etiquetas"
    override val drawRailRotateDesc = "Cambiar orientación horizontal/vertical"
    override val drawRailTrashDesc = "Borrar seleccionado o limpiar"
    override val toolFibTimeZone = "Zona Temp. Fib"
    override val toolTrendBasedFibTime = "Tiempo Fib Tend."
    override val toolFibCircles = "Círculos Fib"
    override val toolFibArcs = "Arcos Fib"
    override val toolFibWedge = "Cuña Fib"
    override val toolGannFan = "Abanico Gann"
    override val toolGannSquare = "Cuadrado Gann"
    override val toolDisjointChannel = "Canal Disjunto"
    override val toolFlatTopBottomChannel = "Canal Techo/Suelo"
    override val toolSchiffPitchfork = "Tridente Schiff"
    override val toolModifiedSchiffPitchfork = "Schiff Modif."
    override val toolInsidePitchfork = "Tridente Interior"
    override val toolCypherPattern = "Patrón Cypher"
    override val toolAbcdPattern = "Patrón ABCD"
    override val toolThreeDrives = "Three Drives"
    override val toolElliottTripleCombo = "Triple Combo WXYXZ"
    override val toolCyclicLines = "Líneas Cíclicas"
    override val toolTimeCycles = "Ciclos de Tiempo"
    override val toolProjection = "Proyección 3P"
    override val toolGhostFeed = "Ghost Feed"
    override val toolAnchoredVolumeProfile = "Perfil Volumen"
    override val toolRotatedRectangle = "Rect. Rotado"
    override val toolPolyline = "Polilínea"
    override val toolAnchoredText = "Texto Anclado"
    override val toolPriceNote = "Nota de Precio"
    override val toolArrowUp = "Flecha Arriba"
    override val toolArrowDown = "Flecha Abajo"
    override val toolFlagMark = "Bandera"
    override val toolStickerBull = "Sticker Bull"
    override val toolStickerBear = "Sticker Bear"
    override val toolStickerAlert = "Sticker Alerta"
    override val toolStickerTarget = "Sticker Target"
    override val drawTemplatesBtn = "Plantillas"
    override val drawTemplatesTitle = "Estilo y Plantillas"
    override val drawSaveTemplateTitle = "Guardar estilo actual"
    override val drawTemplateNameHint = "Nombre de plantilla…"
    override val drawSaveTemplateBtn = "Guardar"
    override val drawFibPresetLabel = "Preset Fibonacci"
    override val drawCustomFibLabel = "Niveles Fib personalizados"
    override val drawCustomFibHint = "Ej: 0, 0.382, 0.5, 0.618, 0.65, 1"
    override val drawTemplateAppliedMsg = "Plantilla aplicada"
    override val magnetModeLabel = "Modo de Imán OHLC"
    override val magnetOffLabel = "Desactivado"
    override val magnetWeakLabel = "Débil"
    override val magnetStrongLabel = "Fuerte"
    override val indCombosTitle = "Combos de Indicadores"
    override val indSaveComboBtn = "+ Guardar combo"
    override val indComboNameHint = "Nombre del combo…"
    override val indComboAppliedMsg = "Combo aplicado"
    override val pinePlotStylesTitle = "Estilo visual de trazos"
    override val pinePlotVisibleLabel = "Visible"
    override val pinePlotWidthLabel = "Grosor"
    override val objectsTabAll = "Todos"
    override val objectsTabDrawings = "Dibujos"
    override val objectsTabIndicators = "Indicadores"
    override val paneMainLabel = "Principal"
    override val paneSubLabel = "Subpanel"
    override val drawHideDrawing = "Ocultar dibujo"
    override val drawShowDrawing = "Mostrar dibujo"
    override val alertDrawingBadge = "DIBUJO"
    override val drawAddLineAlert = "Alerta línea"
    override val alertDrawingCross = "Cruce de dibujo"
    override val drawTpAlertShort = "+TP"
    override val drawSlAlertShort = "+SL"
    override val indObjectsEmpty = "No hay indicadores activos."
    override val drawAccountSizeLabel = "Capital ($)"
    override val drawRiskPercentLabel = "Riesgo (%)"
    override val drawPositionQtyLabel = "Cant."
    override val drawExtendRightShort = "Ext. →"
    override val drawTfScopeShort = "Solo TF"
    override val drawTfAllShort = "Todas TF"
    override val drawOutcomeTpHit = "TP ✓"
    override val drawOutcomeSlHit = "SL ✕"
    override val drawOutcomeOpen = "Abierta"
    override val drawPosStatsLabel = "Stats de posición"
    override val drawPosStatRatioOnly = "Solo R:R"
    override val drawPosStatAll = "Todo"
    override val drawPosStatRatio = "R:R"
    override val drawPosStatSide = "Lado / Estado"
    override val drawPosStatQty = "Cant. / $"
    override val drawPosStatTargets = "TP / SL"
    override val drawPosColorsLabel = "Colores Long / Short (indep. del tema)"
    override val drawPosColorProfit = "Ganancia (TP)"
    override val drawPosColorLoss = "Pérdida (SL)"
    override val drawPosColorEntry = "Entrada"
    override val drawPosColorClassicPreset = "Clásico"
    override val drawPosColorThemePreset = "Tema"
    override val drawPosColorSetDefaultBtn = "Usar por defecto"
    override val drawPosColorDefaultSavedMsg = "Colores Long / Short guardados por defecto"
    override val pineSnippetsLabel = "Plantillas Pine v6"
    override val pineValidateBtn = "Validar"
    override val pineValidateOkMsg = "Sintaxis Pine v6 válida (0 errores)"
    override val chartHighLow = "Máximo-Mínimo"
    override val chartColumns = "Columnas"
    override val chartLineMarkers = "Línea con marcadores"
    override val chartStepLine = "Línea escalonada"
    override val chartHlcArea = "Área HLC"
    override val chartVolumeCandles = "Velas de volumen"
    override val chartLineBreak = "Salto de línea (3-LB)"
    override val chartPointFigure = "Punto y Figura (X/O)"
    override val chartRangeBars = "Barras de rango"
    override val chartBoxConfigBtn = "Configurar caja / ATR"
    override val chartBoxConfigTitle = "Parámetros de caja / ATR"
    override val chartBoxModeAtr = "ATR automático"
    override val chartBoxModeFixed = "Tamaño fijo"
    override val chartBoxAtrLenLabel = "Periodo ATR"
    override val chartBoxFixedSizeLabel = "Tamaño de caja fijo"
    override val chartBoxReversalLabel = "Reversión (cajas)"
    override val chartBoxLineBreakLabel = "Líneas de ruptura"
    override val chartBoxApplyBtn = "Aplicar"
    override val chartBoxResetBtn = "Auto ATR"
    override val indPanelAll = "Todos"
    override val indPanelOverlay = "Overlay"
    override val indPanelSubpanel = "Subpanel"
    override val indBadgeNative = "Nativo"
    override val indBadgePineV6 = "Pine v6"
    override val indActiveCounterPrefix = "Activos"
    override val indDefaultParamsPrefix = "Por defecto"
    override val indInstanceActiveLabel = "Activo"
    // Module 7
    override val pineHubLibraryOption = "Biblioteca y Ejemplos"
    override val pineHubLibraryOptionSub = "Mis scripts, 9 plantillas de inicio e integrados"
    override val pineLibAllTab = "Todos"
    override val pineLibMyScriptsTab = "Mis Scripts"
    override val pineLibStartersTab = "Ejemplos (9)"
    override val pineLibBuiltInTab = "Integrados"
    override val pineStarterPreviewBtn = "Vista previa"
    override val pineStarterCloneBtn = "Clonar"
    override val pineEditorFormatBtn = "Formatear"
    override val pineEditorFormattedMsg = "Código formateado"
    override val pineEditorLivePreviewBtn = "Preview en vivo"
    override val pineEditorLivePreviewTitle = "Vista previa en vivo"
    override val pineEditorLivePreviewInputsLabel = "Inputs en vivo"
    override val pineEditorTabCode = "Código"
    override val pineEditorTabStrategy = "Strategy Tester"
    override val pineStrategyNetProfit = "Beneficio Neto"
    override val pineStrategyWinRate = "Win Rate"
    override val pineStrategyProfitFactor = "Profit Factor"
    override val pineStrategyMaxDrawdown = "Max Drawdown"
    override val pineStrategyTotalTrades = "Trades Totales"
    override val pineStrategyTradesLogTitle = "Historial de operaciones"
    override val pineStrategyEmptyMsg = "Sin operaciones cerradas en las velas actuales."
    override val pineExportScriptBtn = "Exportar .pine"
    override val pineImportScriptBtn = "Importar .pine"
    override val pineExportScriptCopiedMsg = "Script .pine copiado al portapapeles"
    override val pineImportScriptOkMsg = "Script .pine importado"
    override val pineImportScriptErrMsg = "Portapapeles vacío o script inválido"
    // Module 8
    override val quickMeasureBtnLabel = "Medir"
    override val quickMeasureDragHint = "Arrastra para medir (suelta para cerrar)"
    override val multiChartToggleLabel = "Multi-Gráfico"
    override val multiChartPanePrimary = "Panel 1"
    override val multiChartPaneSecondary = "Panel 2"
    override val multiChartTopLabel = "Arriba"
    override val multiChartBottomLabel = "Abajo"
    override val multiChartSwapPanesDesc = "Intercambiar arriba y abajo"
    override val multiChartSelectPanePairHint = "Asignar par a:"
    override val syncDrawingsBySymbolLabel = "Sincronizar dibujos por símbolo"
    override val syncDrawingsBySymbolSub = "Comparte dibujos entre paneles del mismo símbolo"
    override val exportTemplatesBtn = "Exp. Plantillas"
    override val importTemplatesBtn = "Imp. Plantillas"
    override val exportDrawingsSymbolBtn = "Exp. Dibujos"
    override val importDrawingsSymbolBtn = "Imp. Dibujos"
    override val collectionsBackupTitle = "Exportar / Importar por colección"
    // AI Assistant (Gemini) - Module 1
    override val aiSectionTitle = "Asistente IA (Gemini)"
    override val aiApiKeyLabel = "API Key de Gemini"
    override val aiApiKeyPlaceholder = "AIza..."
    override val aiSaveKeyBtn = "Guardar"
    override val aiDeleteKeyBtn = "Eliminar"
    override val aiStatusActive = "Activa"
    override val aiStatusInactive = "Inactiva"
    override val aiKeySavedMsg = "API Key de Gemini guardada de forma segura"
    override val aiKeyInvalidFormatMsg = "Ingresa una API Key válida (mín. 16 caracteres)"
    override val aiKeyDeletedMsg = "API Key de Gemini eliminada"
    override val aiShowKeyDesc = "Mostrar API Key"
    override val aiHideKeyDesc = "Ocultar API Key"
    override val aiAnalystTitle = "Analista IA en vivo"
    override val aiAnalystEntryDesc = "Analista IA del gráfico"
    override val aiAnalystEmptyHint = "Pregunta sobre estructura, indicadores activos, dibujos o niveles del gráfico actual."
    override val aiAnalystPromptHint = "Pregunta sobre este gráfico…"
    override val aiAnalystSendDesc = "Enviar consulta IA"
    override val aiAnalystClearDesc = "Limpiar conversación"
    override val aiAnalystThinking = "Analizando contexto del gráfico…"
    override val aiAnalystRetryBtn = "Reintentar"
    override val aiErrorQuotaMsg = "Cuota de Gemini agotada (429). Intenta más tarde."
    override val aiErrorInvalidKeyMsg = "API Key inválida o sin permisos. Verifica tu clave en Ajustes."
    override val aiErrorNetworkMsg = "Error de conexión con Gemini. Verifica tu red."
    override val aiContextCandlesLabel = "velas"
    override val aiContextIndicatorsLabel = "indic."
    override val aiContextDrawingsLabel = "dibujos"
    override val aiContextScriptsLabel = "scripts"
    override val aiQuickPromptTrend = "Sesgo y estructura"
    override val aiQuickPromptLevels = "Soportes y niveles"
    override val aiQuickPromptIndicators = "Confluencia indicadores"
    override val aiQuickPromptRisk = "Escenarios y riesgo"
    // AI Assistant (Gemini) - Module 2 (Pine Script Copilot)
    override val copilotTitle = "Copiloto Pine v6 (Gemini)"
    override val copilotBtnDesc = "Copiloto IA de scripts"
    override val copilotEmptyHint = "Describe el indicador o estrategia paso a paso (ej. cruce de EMAs, RSI, bandas o estrategia con TP/SL)."
    override val copilotPromptHint = "Describe o mejora tu script…"
    override val copilotSendDesc = "Enviar al copiloto"
    override val copilotPublishBtn = "Publicar"
    override val copilotFixErrorsBtn = "Corregir errores"
    override val copilotSaveDraftBtn = "Guardar como borrador"
    override val copilotDraftSavedMsg = "Borrador e historial guardados para retomar luego"
    override val copilotDraftBadge = "Borrador"
    override val copilotPublishSuccessMsg = "Script compilado y aplicado en vista previa"
    override val copilotErrorsTitle = "Errores de validación/compilación"
    override val copilotQuotaDraftNotice = "Cuota de Gemini agotada (429). Guarda como borrador para retomar la autocorrección más tarde sin perder el progreso."
    override val copilotNetworkDraftNotice = "Error de red con Gemini. Guarda como borrador para retomar la autocorrección más tarde."
    override val copilotCodeReadyBadge = "Código generado listo para publicar"
    override val copilotEditManualBtn = "Editar código"
    override val copilotThinkingMsg = "Generando script Pine v6…"
    override val copilotQuickEma = "Cruce EMA 9/21 + alertas"
    override val copilotQuickRsi = "RSI 14 zonas 70/30"
    override val copilotQuickStrategy = "Estrategia EMA + RSI"
    override val copilotQuickBreakout = "Canales Donchian 20"
    override val copilotFixWithAiBtn = "Corregir con IA"
    override val copilotOpenChatBtn = "Abrir chat IA"
    override val copilotBlockedApplyMsg = "No se aplicó al gráfico: corrige los errores primero"
    // Symbol Search, Multi-List Watchlists & Telegram Integration
    override val symbolSearchTitle = "Buscador de Símbolos"
    override val symbolSearchSub = "Cripto, Oro/Metales, Índices, Forex y APIs activas"
    override val addedToWatchlistShort = "+ Lista"
    override val watchlistManagerTitle = "Listas de seguimiento"
    override val newWatchlistBtn = "Nueva lista"
    override val watchlistNameLabel = "Nombre de la lista"
    override val editWatchlistTitle = "Editar lista"
    override val deleteWatchlistBtn = "Eliminar lista"
    override val watchlistColorLabel = "Color identificador"
    override val emptyWatchlistGroupHint = "Esta lista está vacía. Agrega pares desde el buscador de símbolos."
    override val watchlistOpenSearchBtn = "Buscar símbolos"
    override val watchlistSwipeDeleteHint = "Desliza un activo para quitarlo o usa las flechas para reordenar"
    override val watchlistMoveUpDesc = "Subir"
    override val watchlistMoveDownDesc = "Bajar"
    override val telegramSectionTitle = "Alertas en Telegram (Bot API)"
    override val telegramBotTokenLabel = "Bot Token"
    override val telegramBotTokenHint = "123456789:AAH..."
    override val telegramChatIdLabel = "Chat ID"
    override val telegramChatIdHint = "Ej. 123456789 o -100..."
    override val telegramTestBtn = "Probar conexión"
    override val telegramSaveBtn = "Guardar Telegram"
    override val telegramClearBtn = "Limpiar"
    override val telegramEnabledLabel = "Enviar alertas a Telegram"
    override val telegramStatusActive = "Conectado"
    override val telegramStatusInactive = "Inactivo"
    override val telegramWebhookOptionalHint = "Opcional: Webhook HTTPS personalizado"
    override val cancelLabel = "Cancelar"
    override val settingsSectionAppearance = "Apariencia y Tema"
    override val settingsSectionTypographyIcons = "Tipografía e Íconos"
    override val settingsSectionChartScales = "Gráfico y Escalas"
    override val settingsSectionApisData = "APIs y Datos"
    override val settingsSectionAlertsTelegram = "Alertas y Telegram"
    override val settingsSectionAutosaveBackup = "Guardado y Respaldo"
    override val settingsSectionCredits = "Créditos"
    override val settingsViewAllTabs = "Todo"
    override val settingsViewVisualTab = "Estilo y Gráfico"
    override val settingsTabStyle = "Estilo"
    override val settingsTabData = "Datos"
    override val settingsSecChartElements = "Elementos del gráfico"
    override val settingsSecChartMagnet = "Imán OHLC"
    override val settingsSecChartLayout = "Multi-Gráfico y Pantalla"
    override val settingsSecThemes = "Modo y Temas preestablecidos"
    override val settingsSecQuickColors = "Colores rápidos"
    override val settingsSecCustomPalette = "Editor Avanzado HSL / HEX"
    override val settingsSecStreamHistory = "Conexión e Historial"
    override val settingsSecGeminiAi = "Asistente IA (Gemini)"
    override val settingsSecCacheCleanup = "Caché y Limpieza"
    override val settingsSecAlertsChannels = "Sonido, Vibración y Webhook"
    override val settingsSecBackupJson = "Copia JSON y Colecciones"
    override val settingsSecLicense = "Licencia GPL-3.0"
    override val settingsSecCredits = "Créditos e Inspiración"
    override val alertsChannelsTitle = "Canales (Telegram / Webhook / Audio)"
    override val paletteEditorTitle = "Editor de Paleta Personalizada"
    override val paletteEditorSub = "Rueda HSL, Hex y sincronización global de la app"
    override val paletteSyncedBadge = "UI Sincronizada"
    override val paletteRoleBg = "Fondo"
    override val paletteRoleBull = "Vela +"
    override val paletteRoleBear = "Vela -"
    override val paletteRoleGrid = "Cuadrícula"
    override val paletteRoleText = "Textos"
    override val paletteRoleAccent = "Acento"
    override val paletteLightnessLabel = "Luminosidad"
    override val paletteSaturationLabel = "Saturación"
    override val paletteAutoTextBtn = "Texto Auto"
    override val paletteApplyBtn = "Aplicar Paleta"
    override val themeActivePreviewLabel = "Vista previa activa"
    override val themeFilterAll = "Todas"
    override val themeFilterDark = "Oscuros"
    override val themeFilterLight = "Claros"
    override val themeFilterLinuxDev = "Linux / Dev"
    override val themeFilterMinimal = "Minimal"
    override val themeFilterTrading = "Trading"
    override val themeCustomLabel = "Personalizada"
    override val iconPackTitle = "Paquete de Íconos"
    override val iconPackSub = "Cambia la iconografía de toda la app en tiempo real"
    override val fontSelectorTitle = "Tipografía (Google Fonts)"
    override val fontSelectorSub = "13 fuentes locales seleccionables en tiempo real"
    override val textSizeTitle = "Tamaño de letra"
    override val textSizeSub = "Ajusta de forma independiente el texto del gráfico y de la app"
    override val appFontSizeLabel = "Texto de la app"
    override val chartFontSizeLabel = "Texto del gráfico"
    override val fontSizeResetBtn = "Restablecer 100%"
    override val timezoneAutoLabel = "Zona horaria (automática)"
    override val timezoneAutoSub = "Sincronizada con la hora de tu teléfono"
    override val autosaveTitle = "Autoguardado Local"
    override val autosaveSub = "Guarda dibujos, indicadores, paletas y listas en segundo plano"
    override val autosaveOffLabel = "Desactivado"
    override val autosaveLastSavedLabel = "Último guardado"
    override val autosaveNeverLabel = "Aún no guardado"
    override val autosaveManualBtn = "Guardar ahora"
    override val scaleMenuTitle = "Escala de precios"
    override val scaleAutoFullLabel = "Auto-escala (A)"
    override val scaleLogFullLabel = "Logarítmica (L)"
    override val scalePercentFullLabel = "Porcentaje (%)"
    override val scaleInvertFullLabel = "Invertir escala"
    override val scaleResetLabel = "Restablecer escala"
    override val scaleAlertHerePrefix = "+ Alerta en"
    override val rulerDiffLabel = "Dif"
    override val rulerMagnetLabel = "Imán OHLC"
    override val rulerTapOrDragP2Hint = "Toca o arrastra el punto final"
    override val rulerTapOutsideHint = "Toca fuera o ✕ para cerrar"
    override val rulerPinLabel = "Fijar"
    override val rulerLockP1Label = "Fijar P1"
    override val rulerLockP2Label = "Fijar P2"
    override val rulerSaveDrawingLabel = "Guardar"
    override val rulerResetLabel = "Nueva"
    override val rulerCrosshairP1Hint = "Desliza la cruz y toca Fijar"
    override val rulerCrosshairP2Hint = "Mueve la cruz al punto 2"
    override val scaleAutoShortLabel = "Auto"
    override val chartMoreToolsDesc = "Más herramientas"
    override val manageAlertsTitle = "Alertas activas"
    override val indActionBtnLabel = "Indicadores"
    override val navMarkets = "Mercados"
    override val marketsTabLists = "Mis Listas"
    override val marketsTabExplore = "Explorar"
    override val alertsConfigureChannelsBtn = "Configurar canales"
    override val settingsTabAlertsBackup = "Alertas y Respaldo"
    override val backgroundAlertsLabel = "Alertas activas en segundo plano"
    override val backgroundAlertsSub = "Monitorea precios, indicadores y dibujos aunque cierres o minimices la app"
    override val backgroundAlertsActiveBadge = "2º plano"
    override val manualColorPickBtn = "Manual"
    override val manualColorPickTitle = "Color manual (Rueda / HEX)"
    override val watchlistColSymbol = "Símbolo"
    override val watchlistColLast = "Último"
    override val watchlistColChgPct = "Var %"
    override val menuLaserPointerTile = "Puntero Láser (10s)"
    override val laserPointerBadgeTitle = "Puntero Láser"
    override val laserPointerActiveHint = "1 dedo dibuja · 2 dedos mueven/zoom · 10s"
    override val laserPointerCloseDesc = "Desactivar puntero láser"
    override val laserPointerClearBtn = "Limpiar"
    override val laserPointerColorDesc = "Color del láser"
    override val cloudSyncTitle = "Sincronización en la Nube"
    override val cloudSyncSub = "Sincroniza watchlists, dibujos, scripts Pine, alertas, paletas y ajustes entre tus celulares con tu cuenta Google"
    override val cloudSyncPrivacyNote = "Privacidad: tus API Keys de brokers, Gemini y tokens de Telegram permanecen solo en el llavero local de cada dispositivo"
    override val cloudSyncSignInBtn = "Conectar con Google"
    override val cloudSyncSignOutBtn = "Cerrar sesión"
    override val cloudSyncNowBtn = "Sincronizar ahora"
    override val cloudSyncAutoLabel = "Sincronización automática en tiempo real"
    override val cloudSyncAutoSub = "Sube y recibe cambios al instante entre dispositivos conectados"
    override val cloudSyncStatusConnected = "Conectado"
    override val cloudSyncStatusSyncing = "Sincronizando…"
    override val cloudSyncStatusOffline = "Solo local"
    override val cloudSyncLastSyncLabel = "Última sincronización"
    override val cloudSyncSignedInMsg = "Sesión Google conectada"
    override val cloudSyncSignedOutMsg = "Sesión desconectada (modo local)"
    override val cloudSyncSuccessMsg = "Datos sincronizados en la nube"
    override val cloudSyncNoGoogleAccountErr = "No se encontró ninguna cuenta Google configurada en este dispositivo"
    override val cloudSyncErrPermission = "Sin permiso en la nube; vuelve a iniciar sesión con Google"
    override val cloudSyncErrNetwork = "Sin conexión al servidor en la nube; tus cambios locales siguen guardados"
    override val cloudSyncErrGeneric = "Error de sincronización"
    override val drawMoreOptionsDesc = "Más opciones"
    override val drawColorAndStyleTitle = "Color y estilo"
    override val drawNudgeGroupLabel = "Ajuste fino"
    override val drawLineStyleLabel = "Línea"
    override val drawStrokeWidthLabel = "Grosor"
    override val drawDeselectDesc = "Deseleccionar"
    override val batteryOptimizationTitle = "Batería sin restricciones"
    override val batteryOptimizationSub = "Permite que las alertas lleguen aunque cierres la app o bloquees la pantalla"
    override val batteryUnrestrictedBadge = "Sin restricción"
    override val batteryRestrictedBadge = "Optimizada"
    override val batterySettingsBtn = "Ajustar"
    override val manualAlertsOnlyNote = "Solo alertas manuales: ninguna estrategia o indicador disparará alertas por sí solo"
    override val tfAddCustomBtn = "+ Personalizar"
    override val tfAddCustomTitle = "Nuevo marco temporal"
    override val tfCustomHint = "Ej: 7m, 45m, 3h, 2D"
    override val tfCustomExamples = "Unidades válidas: m (minutos), h (horas), D (días), W (semanas)"
    override val tfCustomInvalidMsg = "Formato inválido. Usa por ejemplo 7m, 45m, 3h o 2D"
    override val tfCustomSectionLabel = "Personalizados"
    override val watchlistAddListPill = "+ Añadir lista"
    override val watchlistAddSymbolPill = "+ Añadir símbolo"
    override val watchlistMenuDescriptions = "Descripciones"
    override val watchlistMenuLogos = "Logos"
    override val watchlistMenuFlags = "Banderas de color"
    override val watchlistMenuCompactChange = "Cambio compacto en línea"
    override val watchlistMenuReorder = "Reordenar símbolos"
    override val watchlistNewSectionBtn = "Nueva sección"
    override val watchlistSectionPrompt = "Nombre de sección (ej. FUTUROS, SPOT)"
    override val watchlistMoveToSection = "Mover a sección"
    override val watchlistSectionNone = "Sin sección"
    override val watchlistFlagColorTitle = "Bandera de color"
    override val watchlistFlagClear = "Sin bandera"
    override val watchlistAllListsTitle = "Mis listas"
    override val watchlistExplorerAddTitle = "Añadir a lista"
    override val watchlistExplorerSectionOptional = "Sección (opcional)"
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.EN
    override val liveWs = "WS LIVE"
    override val restFallback = "REST 2s"
    override val cachedOffline = "CACHED"
    override val loadingHistory = "Loading history…"
    override val barsLoadedSuffix = "bars"
    override val replayBadge = "REPLAY"
    override val navChart = "Chart"
    override val navPine = "Pine v6"
    override val navReplay = "Replay"
    override val navAlerts = "Alerts"
    override val navSettings = "Settings"
    override val marketsTitle = "Markets & Watchlist"
    override val searchSymbolHint = "Search pair, index or broker…"
    override val favoritesOnly = "Favorites"
    override val allExchanges = "All"
    override val addCustomSymbol = "Add symbol"
    override val symbolPlaceholder = "e.g. AVAXUSDT"
    override val add = "Add"
    override val assetCrypto = "CRYPTO"
    override val assetGold = "GOLD"
    override val assetIndex = "INDEX"
    override val assetForex = "FOREX"
    override val assetStock = "STOCK"
    override val pineStudioTitle = "Pine Studio v6"
    override val tabInputs = "Inputs"
    override val tabEditor = "Code"
    override val tabScripts = "Scripts"
    override val tabLogs = "Console"
    override val compileAndApply = "Compile & Apply"
    override val saveScript = "Save"
    override val newScript = "New Script"
    override val duplicateScript = "Duplicate"
    override val resetInputs = "Reset"
    override val activeOnChart = "Active"
    override val builtInBadge = "BUILT-IN"
    override val noDiagnostics = "Zero Pine v6 errors or warnings."
    override val compiledOk = "Compiled successfully"
    override val scriptSaved = "Script saved locally"
    override val scriptNamePrompt = "Script name"
    override val scriptFilterHint = "Search code…"
    override val replayTitle = "Bar Replay"
    override val replaySelectPrompt = "Drag line or tap any candle to cut"
    override val replayStep = "+1 Bar"
    override val replayPlay = "Play"
    override val replayPause = "Pause"
    override val replayExit = "Exit"
    override val replayBarLabel = "Bar"
    override val alertsTitle = "Alerts & Webhooks"
    override val addPriceAlert = "New price alert"
    override val conditionAbove = "Price crosses above"
    override val conditionBelow = "Price crosses below"
    override val targetPrice = "Target price"
    override val webhookUrlLabel = "HTTPS POST Webhook URL (Telegram / Bot)"
    override val enableNotificationsBtn = "Enable Android notifications"
    override val notificationsGranted = "Notifications enabled"
    override val alertHistory = "Alert log"
    override val noAlertsYet = "No alerts triggered yet."
    override val testWebhook = "Test Webhook"
    override val settingsTitle = "Complete Settings"
    override val languageSetting = "Language / Idioma"
    override val preferPollingSetting = "Prefer REST polling fallback (2s)"
    override val preferPollingSubtitle = "Useful when mobile networks block WebSockets"
    override val clearCacheBtn = "Clear candle cache"
    override val cacheClearedMsg = "Candle cache cleared"
    override val aboutLicenseTitle = "GPL-3.0-only License & Attribution"
    override val aboutLicenseBody = "TradeCanvas mobile terminal (GPL-3.0-only) with built-in Orb (© nanowrg) and Mew (© rangfern) indicators. 100% local on-device execution."
    override val settingsTabGeneral = "General"
    override val settingsTabChart = "Chart"
    override val showGridLabel = "Show price grid lines"
    override val showVolumeLabel = "Show volume histogram"
    override val showCountdownLabel = "Candle close countdown"
    override val showHudLabel = "Show setup / EMA HUD"
    override val crosshairMagnetLabel = "OHLC magnet snap"
    override val candleThemeLabel = "Candle color palette"
    override val historyDepthLabel = "History backfill depth"
    override val alertSoundLabel = "Local notification sound"
    override val alertVibrateLabel = "Alert vibration"
    override val cachedBarsStats = "Cached bars on device"
    override val clearDrawingsBtn = "Clear all drawings"
    override val openBrokersHubTitle = "Exchanges, Brokers & API Engine"
    override val openBrokersHubSub = "Bitget, Bitunix, SimpleFX, OANDA, TwelveData, Finnhub & Custom APIs"
    override val drawToolsTitle = "Draw"
    override val toolCursor = "Cursor"
    override val toolHorizontal = "Horiz."
    override val toolTrendLine = "Trend"
    override val toolRay = "Ray"
    override val toolFib = "Fib"
    override val toolRect = "Zone"
    override val toolLongRr = "Long R:R"
    override val toolShortRr = "Short R:R"
    override val toolNote = "Text"
    override val drawDeleteSelected = "Delete"
    override val drawClearAll = "Clear"
    override val drawHintTapDrag = "Tap or drag on chart"
    override val drawNotePrompt = "Chart note text"
    override val brokersHubTitle = "Exchanges, Brokers & APIs"
    override val tabExchangesBrokers = "Exchanges & Brokers"
    override val tabCustomApiEngine = "Custom API Engine"
    override val testConnectionBtn = "Test Connection"
    override val saveCredentialsBtn = "Save Encrypted"
    override val deleteCredentialsBtn = "Delete Keys"
    override val environmentLive = "Live"
    override val environmentDemo = "Demo / Testnet"
    override val connectedBadge = "KEY SAVED"
    override val publicOnlyBadge = "FREE PUBLIC"
    override val keyRequiredBadge = "KEY REQUIRED"
    override val addSymbolFromProvider = "Open on Chart"
    override val customApiNameLabel = "Provider / broker name"
    override val customApiBaseUrlLabel = "Base URL (https:// only)"
    override val customApiPathLabel = "Candles path ({symbol}, {interval}, {limit})"
    override val customApiAuthModeLabel = "Auth mode"
    override val customApiJsonPathLabel = "JSON array path (e.g. data, result.list)"
    override val customApiCreateBtn = "Save Custom API"
    override val customApiTestBtn = "Test Endpoint"
    override val customApiQuickTemplate = "Quick template:"
    override val customApiAutoDetectedBadge = "Auto-detected"
    override val customApiProbeSymbolLabel = "Probe symbol"
    override val validationDialogErrorTitle = "Connection Validation Error"
    override val validationDialogCloseBtn = "Got it"
    override val rsiLabel = "RSI"
    override val mewActiveHint = "Mew + RSI"
    override val mewDivOnlyHint = "Divergences + RSI (TF > 15m)"
    override val orbActiveHint = "ORB Evo v4 + EMA200 1H + RSI"
    override val setupWaitingCross = "Waiting EMA cross"
    override val entryPendingBadge = "PENDING ENTRY"
    override val entryActiveBadge = "ACTIVE TRADE"
    override val dashboardResult = "RESULT"
    override val dashboardTotal = "TOTAL"
    override val dashboardWinRate = "WIN RATE"
    override val fullScreenModeLabel = "Immersive Full-Screen"
    override val fullScreenModeSub = "Hide status bar & system navigation bars"
    override val themeModeLabel = "Appearance Mode"
    override val darkModeBtn = "Dark"
    override val lightModeBtn = "Light"
    override val themePresetsLabel = "Theme Presets"
    override val accentColorLabel = "Accent Color"
    override val chartBgColorLabel = "Chart Background"
    override val visibleExchangesLabel = "Visible Brokers & Exchanges"
    override val visibleExchangesSub = "Show or hide connectors from main market picker"
    override val pastePineClipboard = "Paste Pine v6"
    override val pasteEmptyMsg = "Clipboard is empty"
    override val useLivePrice = "Live"
    override val toolHorizRay = "H. Ray"
    override val toolVertical = "Vertical"
    override val toolCrossLine = "Cross"
    override val toolExtended = "Extended"
    override val toolChannel = "Channel"
    override val toolPriceRange = "Range %"
    override val toolArrow = "Arrow"
    override val drawStep1Hint = "Move + crosshair & tap Set P1"
    override val drawStep2Hint = "Move + crosshair & tap Set P2"
    override val drawSingleTapHint = "Move + crosshair & tap Place"
    override val drawEditLabel = "Label"
    override val drawDuplicate = "Clone"
    override val sideDrawerTools = "Tools"
    override val sideDrawerIndicators = "Indicators"
    override val sideDrawerFavorites = "Favorites"
    override val sideDrawerAll = "All"
    override val sideDrawerSearchInd = "Search indicator…"
    override val drawUndo = "Undo"
    override val drawRedo = "Redo"
    override val drawLock = "Lock"
    override val drawUnlock = "Unlock"
    override val drawContinuousMode = "Stay"
    override val drawCoordsBtn = "Prices"
    override val drawCoordsTitle = "Exact Coordinates"
    override val drawPrice1Label = "Price 1"
    override val drawPrice2Label = "Price 2"
    override val drawEntryPrice = "Entry Price"
    override val drawTakeProfitPrice = "Take Profit (TP)"
    override val drawStopLossPrice = "Stop Loss (SL)"
    override val drawChannelPrice3 = "Channel (Price 3)"
    override val drawSaveCoords = "Apply"
    override val indLegendTitle = "Indicators"
    override val indHide = "Hide"
    override val indShow = "Show"
    override val indMoveUp = "Move up"
    override val indMoveDown = "Move down"
    override val indRemove = "Remove"
    override val jumpToLatest = "Latest"
    override val quickAlertAtPrice = "+ Alert here"
    override val alertCreatedMsg = "Alert added at"
    override val alertMovedMsg = "Alert moved to"
    override val replayStepBack = "-1 Bar"
    override val reconnectStream = "Reconnect"
    override val deleteSymbol = "Remove symbol"
    override val clearAlertHistory = "Clear log"
    override val currentMarketAlerts = "This pair"
    override val allMarketsAlerts = "All"
    override val editAlertTitle = "Edit alert"
    override val copyCodeBtn = "Copy"
    override val codeCopiedMsg = "Pine v6 code copied"
    override val undoEditBtn = "Undo"
    override val backupTitle = "Local Backup (JSON)"
    override val backupSub = "Export or restore scripts, alerts, watchlist, theme & drawings (no API keys)"
    override val exportBackupBtn = "Export JSON"
    override val importBackupBtn = "Import JSON"
    override val backupCopiedMsg = "JSON backup copied to clipboard"
    override val backupInvalidMsg = "Clipboard does not contain a valid TradeCanvas backup"
    override val searchActiveApisSub = "Showing Binance, Bybit, Bitget, Indices/Gold (Yahoo) & active APIs"
    override val searchRefreshLabel = "Refresh"
    override val fullCatalogCountSuffix = "pairs"
    override val enablePublicApiBtn = "Enable Public API in Search"
    override val disablePublicApiBtn = "Remove from Search"
    override val chartTypeTitle = "Chart type"
    override val chartCandles = "Candles"
    override val chartHollowCandles = "Hollow candles"
    override val chartHeikinAshi = "Heikin Ashi"
    override val chartOhlcBars = "OHLC bars"
    override val chartLine = "Line"
    override val chartArea = "Area"
    override val chartBaseline = "Baseline"
    override val chartRenko = "Renko"
    override val chartKagi = "Kagi"
    override val snapshotBtnDesc = "Capture chart snapshot"
    override val snapshotSavedMsg = "Snapshot saved to Pictures"
    override val snapshotShareBtn = "Share"
    override val snapshotErrorMsg = "Could not capture chart snapshot"
    override val pineSettingsCardTitle = "Pine Script v6"
    override val pineSettingsCardSub = "Add or edit your custom indicators and strategies"
    override val pineHubSubtitle = "Choose whether to edit an existing script or add a new one"
    override val pineHubEditOption = "Edit"
    override val pineHubEditOptionSub = "Open a script in fullscreen to update its code"
    override val pineHubAddOption = "Add new"
    override val pineHubAddOptionSub = "Step 1: script name • Step 2: paste or write code"
    override val pineWizardStep1Title = "Step 1 of 2 · Script Name"
    override val pineWizardStep2Title = "Step 2 of 2 · Pine v6 Code"
    override val pineWizardNextBtn = "Next"
    override val pineWizardBackBtn = "Back"
    override val pineWizardCodeHint = "Paste your Pine Script v6 code here or type manually…"
    override val pineUpdateAndExitBtn = "Update & Exit"
    override val pineErrorCopyBtn = "Copy error"
    override val pineErrorCopiedMsg = "Pine error copied to clipboard"
    override val myPineScriptsSection = "My Pine v6 Scripts"
    override val pineInputsTitle = "Indicator Inputs"
    override val toolDatePriceRange = "Date & %"
    override val toolFibExtension = "Fib Ext."
    override val toolEllipse = "Ellipse"
    override val toolBrush = "Brush"
    override val toolInfoLine = "Info Line"
    override val toolTrendAngle = "Trend Angle"
    override val toolRegressionChannel = "Regression"
    override val toolPitchfork = "Pitchfork"
    override val toolFibChannel = "Fib Channel"
    override val toolGannBox = "Gann Box"
    override val toolXabcdPattern = "XABCD"
    override val toolHeadShoulders = "H&S"
    override val toolElliottImpulse = "Impulse 1-5"
    override val toolElliottCorrection = "Wave ABC"
    override val toolTriangle = "Triangle"
    override val toolArc = "Arc"
    override val toolCurve = "Curve"
    override val toolHighlighter = "Highlighter"
    override val toolPriceLabel = "Price Label"
    override val toolCallout = "Callout"
    override val toolAnchoredVwap = "Anchored VWAP"
    override val toolDateRange = "Date Range"
    override val toolForecast = "Forecast"
    override val toolBarsPattern = "Bars Pattern"
    override val drawStep2DragHint = "Move + crosshair to set P1 → P2"
    override val drawBrushHint = "1 finger draws · 2 fingers pan/zoom"
    override val drawObjectsListBtn = "List"
    override val drawObjectsListTitle = "Drawings on chart"
    override val drawObjectsEmpty = "No drawings on this pair."
    override val drawNudgeUp = "Up"
    override val drawNudgeDown = "Down"
    override val drawNudgeLeft = "Left"
    override val drawNudgeRight = "Right"
    override val drawCatAll = "All"
    override val drawCatLines = "Lines"
    override val drawCatFibChannel = "Fib & Channel"
    override val drawCatPatterns = "Patterns"
    override val drawCatShapes = "Shapes & Txt"
    override val drawCatMeasurePos = "Pos & Measure"
    override val alertModePrice = "Price"
    override val alertModeIndicator = "Indicator"
    override val alertConditionCross = "Crossing"
    override val alertPriceCrossIndAbove = "Price crosses above"
    override val alertPriceCrossIndBelow = "Price crosses below"
    override val alertSelectIndicator = "Indicator / Plot"
    override val alertTargetValue = "Target level"
    override val alertCreateBtn = "Create alert"
    override val alertQuickTitle = "New on-chart alert"
    override val alertQuickIndTitle = "Indicator alert"
    override val alertMessageLabel = "Alert message (optional)"
    override val alertMessagePlaceholder = "e.g. Breakout confirmed, check entry"
    override val alertDeleteLineDesc = "Delete alert"
    override val alertRsiOverbought = "Overbought 70"
    override val alertRsiMidline = "Midline 50"
    override val alertRsiOversold = "Oversold 30"
    override val alertNoOverlayPriceCrossHint = "Triggers when price crosses this indicator line"
    override val alertIndicatorBadge = "INDICATOR"
    override val alertPriceBadge = "PRICE"
    override val alertPlusDesc = "Add alert at this level (+)"
    override val drawPlaceHereBtn = "Place here"
    override val drawSetP1Btn = "Set P1"
    override val drawSetP2Btn = "Set P2"
    override val drawPlaceLongBtn = "Place Long (1:2)"
    override val drawPlaceShortBtn = "Place Short (1:2)"
    override val drawUndoP1Btn = "↩ P1"
    override val replayConfirmCutBtn = "Cut here"
    override val replayTopBtnDesc = "Bar Replay"
    override val bullCandleColorLabel = "Bull candle color"
    override val bearCandleColorLabel = "Bear candle color"
    override val saveSessionBtnDesc = "Save local session"
    override val sessionSavedMsg = "Session & settings saved locally"
    override val toggleSubpanesLabel = "Bottom pane"
    override val indicatorsBtnDesc = "Indicators (fx)"
    override val zenModeEnterDesc = "Fullscreen Zen"
    override val zenModeExitDesc = "Exit fullscreen"
    override val prevSymbolDesc = "Previous symbol"
    override val nextSymbolDesc = "Next symbol"
    override val allTimeframesDesc = "All timeframes"
    override val pinTimeframeDesc = "Pin timeframe"
    override val scaleAutoLabel = "AUTO"
    override val scaleLogLabel = "LOG"
    override val scalePercentLabel = "%"
    override val scaleInvertLabel = "INV"
    override val rulerToolDesc = "Measurement ruler"
    override val rulerPickP1Hint = "Ruler: tap first point on chart"
    override val rulerPickP2Hint = "Tap second point"
    override val rulerClearBtn = "Clear ruler"
    override val rulerBarsLabel = "bars"
    override val goToDateDesc = "Go to date"
    override val goToDateTitle = "Go to Date & Time"
    override val goToDateInputLabel = "Date (YYYY-MM-DD HH:mm)"
    override val goToDateRangeHint = "Available"
    override val goToDateApplyBtn = "Jump"
    override val goToDateInvalidMsg = "Use YYYY-MM-DD or YYYY-MM-DD HH:mm"
    override val goToDateStartBtn = "Start"
    override val goToDateMidBtn = "Middle"
    override val goToDateEndBtn = "Latest"
    override val showWatermarkLabel = "Show chart symbol watermark"
    override val drawHideAllDesc = "Hide drawings"
    override val drawShowAllDesc = "Show drawings"
    override val drawLockAllDesc = "Lock all"
    override val drawUnlockAllDesc = "Unlock all"
    override val drawObjectsSearchHint = "Search drawing, note or price…"
    override val drawLocateOnChartDesc = "Center on chart"
    override val drawAddAlertHere = "+ Alert"
    override val drawHiddenBadge = "Drawings hidden"
    override val sortOrderLabel = "Order"
    override val sortSymbolLabel = "A–Z"
    override val sortChangeDescLabel = "% 24h ↓"
    override val sortChangeAscLabel = "% 24h ↑"
    override val sortVolumeDescLabel = "Vol ↓"
    override val assetAllLabel = "All Types"
    override val high24hLabel = "24h High"
    override val low24hLabel = "24h Low"
    override val vol24hLabel = "24h Vol"
    override val change24hLabel = "24h Change"
    override val minTickLabel = "Min Tick"
    override val watchlistSavedSection = "Watchlist"
    override val watchlistCatalogSection = "Market Catalog"
    override val marketDetailsTitle = "Market Details"
    override val openMarketsAction = "Switch Market"
    override val indCatActive = "Active"
    override val indAddMoreBtn = "+ Add"
    override val subpaneMaximizeDesc = "Expand pane"
    override val subpaneRestoreDesc = "Restore size"
    override val pineEditSearchHint = "Search script…"
    override val pineFilterCustomOnly = "My scripts"
    override val pineEditValueHint = "Value"
    override val indNoMatchesHint = "No matching indicators"
    override val replayRepickDesc = "Jump to bar"
    override val alertsStatusAll = "All"
    override val alertsStatusActive = "Active"
    override val alertsStatusPaused = "Paused"
    override val alertsPauseAllBtn = "Pause all"
    override val alertsEnableAllBtn = "Enable all"
    override val alertsClearPausedBtn = "Clear paused"
    override val alertStatusActiveBadge = "ACTIVE"
    override val alertStatusTriggeredBadge = "TRIGGERED"
    override val alertStatusPausedBadge = "PAUSED"
    override val alertCloneDesc = "Clone alert"
    override val brokersSearchHint = "Search exchange, broker or API…"
    override val brokersConfiguredOnly = "Configured"
    override val brokersNoMatchesHint = "No providers match the current filter."
    override val settingsSearchHint = "Filter settings…"
    override val settingsResetChartDefaults = "Reset chart visual defaults"
    override val settingsChartDefaultsResetMsg = "Chart visual defaults restored"
    override val settingsNoMatchesHint = "No settings match your search."
    override val navMenu = "Menu"
    override val menuToolsSection = "Chart Tools"
    override val menuMoreToolsDesc = "More tools"
    override val menuLogTile = "Log"
    override val menuTerminalLogTitle = "Terminal Log"
    override val menuPineConsoleTab = "Pine v6 & Console"
    override val menuAlertHistoryTab = "Alerts"
    override val menuNoLogsHint = "No recent logs or errors."
    override val menuRulerTile = "Ruler"
    override val menuSnapshotTile = "Snapshot"
    override val menuIndicatorsTile = "fx"
    override val menuGoToDateTile = "Date/Time"
    override val menuPineStudioTile = "Pine v6"
    override val menuClearLogsBtn = "Clear log"
    override val wheelNoWatchlist = "Empty"
    override val drawSetP3Btn = "Set P3"
    override val drawStep3Hint = "Place 3rd anchor point (P3)"
    override val drawUndoP2Btn = "↩ P2"
    override val drawDirectDragLabel = "Direct drag"
    override val drawAimModeLabel = "Crosshair +"
    override val drawAngleSnapLabel = "45°"
    override val drawStrokeWidthDesc = "Stroke width"
    override val drawFloatingRailToggle = "Side quick rail"
    override val drawCatFavorites = "Favs"
    override val drawCatRecents = "Recents"
    override val drawPrice3Label = "Price 3 (P3)"
    override val drawRecentsEmpty = "No recent tools used yet"
    override val creditsTitle = "Créditos e inspiración"
    override val creditsBody = "Interface inspired by the open-source DegenView project (https://github.com/nico-belloni/DegenView) as an independent development."
    override val drawCatGannFib = "Gann & Fib"
    override val drawCatChannelsPitchfork = "Channels & Fork"
    override val drawCatProjectionMeasure = "Proj & Measure"
    override val drawCatShapesBrushes = "Shapes & Brush"
    override val drawCatTextStickers = "Text & Stickers"
    override val drawSearchToolsHint = "Search tool (e.g. fib, channel, risk)…"
    override val drawRecentsStripLabel = "Recents"
    override val drawFinishPolylineBtn = "Finish"
    override val drawSetPointPrefix = "Set"
    override val drawStepPolylineHint = "Place points P1..Pn then tap Finish"
    override val drawStepPatternHintPrefix = "Aim + crosshair & set vertex"
    override val drawVertexTimeLabel = "Date/Time"
    override val drawVertexBarLabel = "Bar #"
    override val drawVertexPriceLabel = "Price"
    override val drawZOrderLabel = "Z-Order"
    override val drawLayerFrontBtn = "Bring front"
    override val drawLayerBackBtn = "Send back"
    override val drawTfVisibilityLabel = "TF Visibility"
    override val drawTfAllLabel = "All"
    override val drawTfLe15mLabel = "≤ 15m"
    override val drawTfLe1hLabel = "≤ 1H"
    override val drawTfGe1hLabel = "≥ 1H"
    override val drawTfGe4hLabel = "≥ 4H"
    override val drawStyleFillAlphaLabel = "Fill"
    override val drawStyleExtendLeftLabel = "Ext. Left"
    override val drawStyleExtendRightLabel = "Ext. Right"
    override val drawStyleMidlineLabel = "Midline"
    override val drawStyleLabelsLabel = "Labels"
    override val drawRailRotateDesc = "Toggle horizontal/vertical rail"
    override val drawRailTrashDesc = "Delete selected or clear"
    override val toolFibTimeZone = "Fib Time Zone"
    override val toolTrendBasedFibTime = "Trend Fib Time"
    override val toolFibCircles = "Fib Circles"
    override val toolFibArcs = "Fib Arcs"
    override val toolFibWedge = "Fib Wedge"
    override val toolGannFan = "Gann Fan"
    override val toolGannSquare = "Gann Square"
    override val toolDisjointChannel = "Disjoint Channel"
    override val toolFlatTopBottomChannel = "Flat Channel"
    override val toolSchiffPitchfork = "Schiff Fork"
    override val toolModifiedSchiffPitchfork = "Mod. Schiff"
    override val toolInsidePitchfork = "Inside Fork"
    override val toolCypherPattern = "Cypher Pattern"
    override val toolAbcdPattern = "ABCD Pattern"
    override val toolThreeDrives = "Three Drives"
    override val toolElliottTripleCombo = "Triple Combo"
    override val toolCyclicLines = "Cyclic Lines"
    override val toolTimeCycles = "Time Cycles"
    override val toolProjection = "Projection"
    override val toolGhostFeed = "Ghost Feed"
    override val toolAnchoredVolumeProfile = "Volume Profile"
    override val toolRotatedRectangle = "Rotated Rect"
    override val toolPolyline = "Polyline"
    override val toolAnchoredText = "Anchored Text"
    override val toolPriceNote = "Price Note"
    override val toolArrowUp = "Arrow Up"
    override val toolArrowDown = "Arrow Down"
    override val toolFlagMark = "Flag Mark"
    override val toolStickerBull = "Bull Sticker"
    override val toolStickerBear = "Bear Sticker"
    override val toolStickerAlert = "Alert Sticker"
    override val toolStickerTarget = "Target Sticker"
    override val drawTemplatesBtn = "Templates"
    override val drawTemplatesTitle = "Style & Templates"
    override val drawSaveTemplateTitle = "Save current style"
    override val drawTemplateNameHint = "Template name…"
    override val drawSaveTemplateBtn = "Save"
    override val drawFibPresetLabel = "Fibonacci Preset"
    override val drawCustomFibLabel = "Custom Fib levels"
    override val drawCustomFibHint = "e.g. 0, 0.382, 0.5, 0.618, 0.65, 1"
    override val drawTemplateAppliedMsg = "Template applied"
    override val magnetModeLabel = "OHLC Magnet Mode"
    override val magnetOffLabel = "Off"
    override val magnetWeakLabel = "Weak"
    override val magnetStrongLabel = "Strong"
    override val indCombosTitle = "Indicator Combos"
    override val indSaveComboBtn = "+ Save combo"
    override val indComboNameHint = "Combo name…"
    override val indComboAppliedMsg = "Combo applied"
    override val pinePlotStylesTitle = "Plot Visual Styles"
    override val pinePlotVisibleLabel = "Visible"
    override val pinePlotWidthLabel = "Width"
    override val objectsTabAll = "All"
    override val objectsTabDrawings = "Drawings"
    override val objectsTabIndicators = "Indicators"
    override val paneMainLabel = "Main"
    override val paneSubLabel = "Subpane"
    override val drawHideDrawing = "Hide drawing"
    override val drawShowDrawing = "Show drawing"
    override val alertDrawingBadge = "DRAWING"
    override val drawAddLineAlert = "Line alert"
    override val alertDrawingCross = "Drawing cross"
    override val drawTpAlertShort = "+TP"
    override val drawSlAlertShort = "+SL"
    override val indObjectsEmpty = "No active indicators."
    override val drawAccountSizeLabel = "Account ($)"
    override val drawRiskPercentLabel = "Risk (%)"
    override val drawPositionQtyLabel = "Qty"
    override val drawExtendRightShort = "Ext. →"
    override val drawTfScopeShort = "TF Scope"
    override val drawTfAllShort = "All TF"
    override val drawOutcomeTpHit = "TP ✓"
    override val drawOutcomeSlHit = "SL ✕"
    override val drawOutcomeOpen = "Open"
    override val drawPosStatsLabel = "Position stats"
    override val drawPosStatRatioOnly = "R:R only"
    override val drawPosStatAll = "All"
    override val drawPosStatRatio = "R:R"
    override val drawPosStatSide = "Side / Status"
    override val drawPosStatQty = "Qty / $"
    override val drawPosStatTargets = "TP / SL"
    override val drawPosColorsLabel = "Long / Short colors (theme-independent)"
    override val drawPosColorProfit = "Profit (TP)"
    override val drawPosColorLoss = "Loss (SL)"
    override val drawPosColorEntry = "Entry"
    override val drawPosColorClassicPreset = "Classic"
    override val drawPosColorThemePreset = "Theme"
    override val drawPosColorSetDefaultBtn = "Set default"
    override val drawPosColorDefaultSavedMsg = "Long / Short colors saved as default"
    override val pineSnippetsLabel = "Pine v6 Snippets"
    override val pineValidateBtn = "Validate"
    override val pineValidateOkMsg = "Valid Pine v6 syntax (0 errors)"
    override val chartHighLow = "High-Low"
    override val chartColumns = "Columns"
    override val chartLineMarkers = "Line with markers"
    override val chartStepLine = "Step line"
    override val chartHlcArea = "HLC area"
    override val chartVolumeCandles = "Volume candles"
    override val chartLineBreak = "Line break (3-LB)"
    override val chartPointFigure = "Point & Figure (X/O)"
    override val chartRangeBars = "Range bars"
    override val chartBoxConfigBtn = "Box / ATR settings"
    override val chartBoxConfigTitle = "Box / ATR Sizing"
    override val chartBoxModeAtr = "Auto ATR"
    override val chartBoxModeFixed = "Fixed size"
    override val chartBoxAtrLenLabel = "ATR length"
    override val chartBoxFixedSizeLabel = "Fixed box size"
    override val chartBoxReversalLabel = "Reversal (boxes)"
    override val chartBoxLineBreakLabel = "Line break count"
    override val chartBoxApplyBtn = "Apply"
    override val chartBoxResetBtn = "Auto ATR"
    override val indPanelAll = "All"
    override val indPanelOverlay = "Overlay"
    override val indPanelSubpanel = "Subpanel"
    override val indBadgeNative = "Native"
    override val indBadgePineV6 = "Pine v6"
    override val indActiveCounterPrefix = "Active"
    override val indDefaultParamsPrefix = "Defaults"
    override val indInstanceActiveLabel = "Active"
    // Module 7
    override val pineHubLibraryOption = "Library & Starters"
    override val pineHubLibraryOptionSub = "My scripts, 9 starter examples & built-ins"
    override val pineLibAllTab = "All"
    override val pineLibMyScriptsTab = "My Scripts"
    override val pineLibStartersTab = "Starters (9)"
    override val pineLibBuiltInTab = "Built-in"
    override val pineStarterPreviewBtn = "Preview"
    override val pineStarterCloneBtn = "Clone"
    override val pineEditorFormatBtn = "Format"
    override val pineEditorFormattedMsg = "Code formatted"
    override val pineEditorLivePreviewBtn = "Live Preview"
    override val pineEditorLivePreviewTitle = "Live Chart Preview"
    override val pineEditorLivePreviewInputsLabel = "Live Inputs"
    override val pineEditorTabCode = "Code"
    override val pineEditorTabStrategy = "Strategy Tester"
    override val pineStrategyNetProfit = "Net Profit"
    override val pineStrategyWinRate = "Win Rate"
    override val pineStrategyProfitFactor = "Profit Factor"
    override val pineStrategyMaxDrawdown = "Max Drawdown"
    override val pineStrategyTotalTrades = "Total Trades"
    override val pineStrategyTradesLogTitle = "Trade Execution Log"
    override val pineStrategyEmptyMsg = "No closed trades on current candles."
    override val pineExportScriptBtn = "Export .pine"
    override val pineImportScriptBtn = "Import .pine"
    override val pineExportScriptCopiedMsg = ".pine script copied to clipboard"
    override val pineImportScriptOkMsg = ".pine script imported"
    override val pineImportScriptErrMsg = "Clipboard empty or invalid .pine script"
    // Module 8
    override val quickMeasureBtnLabel = "Measure"
    override val quickMeasureDragHint = "Drag to measure (release to dismiss)"
    override val multiChartToggleLabel = "Multi-Chart"
    override val multiChartPanePrimary = "Pane 1"
    override val multiChartPaneSecondary = "Pane 2"
    override val multiChartTopLabel = "Top"
    override val multiChartBottomLabel = "Bottom"
    override val multiChartSwapPanesDesc = "Swap top and bottom charts"
    override val multiChartSelectPanePairHint = "Assign pair to:"
    override val syncDrawingsBySymbolLabel = "Sync drawings by symbol"
    override val syncDrawingsBySymbolSub = "Share drawings across panes of the same symbol"
    override val exportTemplatesBtn = "Exp. Templates"
    override val importTemplatesBtn = "Imp. Templates"
    override val exportDrawingsSymbolBtn = "Exp. Drawings"
    override val importDrawingsSymbolBtn = "Imp. Drawings"
    override val collectionsBackupTitle = "Export / Import by Collection"
    // AI Assistant (Gemini) - Module 1
    override val aiSectionTitle = "AI Assistant (Gemini)"
    override val aiApiKeyLabel = "Gemini API Key"
    override val aiApiKeyPlaceholder = "AIza..."
    override val aiSaveKeyBtn = "Save"
    override val aiDeleteKeyBtn = "Delete"
    override val aiStatusActive = "Active"
    override val aiStatusInactive = "Inactive"
    override val aiKeySavedMsg = "Gemini API Key saved securely"
    override val aiKeyInvalidFormatMsg = "Enter a valid API Key (min. 16 chars)"
    override val aiKeyDeletedMsg = "Gemini API Key removed"
    override val aiShowKeyDesc = "Show API Key"
    override val aiHideKeyDesc = "Hide API Key"
    override val aiAnalystTitle = "Live Chart AI Analyst"
    override val aiAnalystEntryDesc = "AI Chart Analyst"
    override val aiAnalystEmptyHint = "Ask about market structure, active indicators, drawings, or key levels on this chart."
    override val aiAnalystPromptHint = "Ask about this chart…"
    override val aiAnalystSendDesc = "Send AI query"
    override val aiAnalystClearDesc = "Clear conversation"
    override val aiAnalystThinking = "Analyzing live chart context…"
    override val aiAnalystRetryBtn = "Retry"
    override val aiErrorQuotaMsg = "Gemini quota exceeded (429). Try again later."
    override val aiErrorInvalidKeyMsg = "Invalid or unauthorized API Key. Check it in Settings."
    override val aiErrorNetworkMsg = "Network error contacting Gemini. Check connection."
    override val aiContextCandlesLabel = "bars"
    override val aiContextIndicatorsLabel = "ind."
    override val aiContextDrawingsLabel = "drawings"
    override val aiContextScriptsLabel = "scripts"
    override val aiQuickPromptTrend = "Bias & structure"
    override val aiQuickPromptLevels = "Key levels"
    override val aiQuickPromptIndicators = "Indicator confluence"
    override val aiQuickPromptRisk = "Scenarios & risk"
    // AI Assistant (Gemini) - Module 2 (Pine Script Copilot)
    override val copilotTitle = "Pine v6 Copilot (Gemini)"
    override val copilotBtnDesc = "AI Script Copilot"
    override val copilotEmptyHint = "Describe your indicator or strategy step by step (e.g., EMA crosses, RSI zones, or backtestable strategy)."
    override val copilotPromptHint = "Describe or refine script…"
    override val copilotSendDesc = "Send to Copilot"
    override val copilotPublishBtn = "Publish"
    override val copilotFixErrorsBtn = "Fix errors"
    override val copilotSaveDraftBtn = "Save as draft"
    override val copilotDraftSavedMsg = "Draft & chat saved to resume later"
    override val copilotDraftBadge = "Draft"
    override val copilotPublishSuccessMsg = "Script validated & opened in preview"
    override val copilotErrorsTitle = "Validation / compiler errors"
    override val copilotQuotaDraftNotice = "Gemini quota exceeded (429). Save as draft to resume auto-fixing later without losing progress."
    override val copilotNetworkDraftNotice = "Network error contacting Gemini. Save as draft to resume auto-fixing later."
    override val copilotCodeReadyBadge = "Generated code ready to publish"
    override val copilotEditManualBtn = "Edit code"
    override val copilotThinkingMsg = "Generating Pine v6 script…"
    override val copilotQuickEma = "EMA 9/21 cross + alerts"
    override val copilotQuickRsi = "RSI 14 zones 70/30"
    override val copilotQuickStrategy = "EMA + RSI Strategy"
    override val copilotQuickBreakout = "Donchian 20 Breakout"
    override val copilotFixWithAiBtn = "Fix with AI"
    override val copilotOpenChatBtn = "Open AI chat"
    override val copilotBlockedApplyMsg = "Not applied to chart: fix errors first"
    // Symbol Search, Multi-List Watchlists & Telegram Integration
    override val symbolSearchTitle = "Symbol Search"
    override val symbolSearchSub = "Crypto, Gold/Metals, Indices, Forex & active APIs"
    override val addedToWatchlistShort = "+ List"
    override val watchlistManagerTitle = "Watchlists"
    override val newWatchlistBtn = "New list"
    override val watchlistNameLabel = "List name"
    override val editWatchlistTitle = "Edit list"
    override val deleteWatchlistBtn = "Delete list"
    override val watchlistColorLabel = "Color tag"
    override val emptyWatchlistGroupHint = "This list is empty. Add pairs from the symbol search."
    override val watchlistOpenSearchBtn = "Search symbols"
    override val watchlistSwipeDeleteHint = "Swipe an asset to remove or use arrows to reorder"
    override val watchlistMoveUpDesc = "Move up"
    override val watchlistMoveDownDesc = "Move down"
    override val telegramSectionTitle = "Telegram Alerts (Bot API)"
    override val telegramBotTokenLabel = "Bot Token"
    override val telegramBotTokenHint = "123456789:AAH..."
    override val telegramChatIdLabel = "Chat ID"
    override val telegramChatIdHint = "e.g. 123456789 or -100..."
    override val telegramTestBtn = "Test connection"
    override val telegramSaveBtn = "Save Telegram"
    override val telegramClearBtn = "Clear"
    override val telegramEnabledLabel = "Send alerts to Telegram"
    override val telegramStatusActive = "Active"
    override val telegramStatusInactive = "Inactive"
    override val telegramWebhookOptionalHint = "Optional: Custom HTTPS Webhook"
    override val cancelLabel = "Cancel"
    override val settingsSectionAppearance = "Appearance & Theme"
    override val settingsSectionTypographyIcons = "Typography & Icons"
    override val settingsSectionChartScales = "Chart & Scales"
    override val settingsSectionApisData = "APIs & Data"
    override val settingsSectionAlertsTelegram = "Alerts & Telegram"
    override val settingsSectionAutosaveBackup = "Autosave & Backup"
    override val settingsSectionCredits = "Credits"
    override val settingsViewAllTabs = "All"
    override val settingsViewVisualTab = "Style & Chart"
    override val settingsTabStyle = "Style"
    override val settingsTabData = "Data"
    override val settingsSecChartElements = "Chart Elements"
    override val settingsSecChartMagnet = "OHLC Magnet"
    override val settingsSecChartLayout = "Multi-Chart & Screen"
    override val settingsSecThemes = "Mode & Preset Themes"
    override val settingsSecQuickColors = "Quick Colors"
    override val settingsSecCustomPalette = "Advanced HSL / HEX Editor"
    override val settingsSecStreamHistory = "Stream & History"
    override val settingsSecGeminiAi = "AI Assistant (Gemini)"
    override val settingsSecCacheCleanup = "Cache & Cleanup"
    override val settingsSecAlertsChannels = "Sound, Vibration & Webhook"
    override val settingsSecBackupJson = "JSON Backup & Collections"
    override val settingsSecLicense = "GPL-3.0 License"
    override val settingsSecCredits = "Credits & Attribution"
    override val alertsChannelsTitle = "Channels (Telegram / Webhook / Audio)"
    override val paletteEditorTitle = "Custom Palette Editor"
    override val paletteEditorSub = "HSL color wheel, Hex & global app UI tint sync"
    override val paletteSyncedBadge = "Synced UI"
    override val paletteRoleBg = "Background"
    override val paletteRoleBull = "Bull"
    override val paletteRoleBear = "Bear"
    override val paletteRoleGrid = "Grid"
    override val paletteRoleText = "Text"
    override val paletteRoleAccent = "Accent"
    override val paletteLightnessLabel = "Lightness"
    override val paletteSaturationLabel = "Saturation"
    override val paletteAutoTextBtn = "Auto Text"
    override val paletteApplyBtn = "Apply Palette"
    override val themeActivePreviewLabel = "Active preview"
    override val themeFilterAll = "All"
    override val themeFilterDark = "Dark"
    override val themeFilterLight = "Light"
    override val themeFilterLinuxDev = "Linux & Dev"
    override val themeFilterMinimal = "Minimal"
    override val themeFilterTrading = "Trading"
    override val themeCustomLabel = "Custom"
    override val iconPackTitle = "Icon Pack"
    override val iconPackSub = "Switch app-wide iconography in real time"
    override val fontSelectorTitle = "Typography (Google Fonts)"
    override val fontSelectorSub = "13 selectable fonts applied in real time"
    override val textSizeTitle = "Text Size"
    override val textSizeSub = "Independently adjust chart and app text sizes"
    override val appFontSizeLabel = "App text"
    override val chartFontSizeLabel = "Chart text"
    override val fontSizeResetBtn = "Reset 100%"
    override val timezoneAutoLabel = "Time Zone (automatic)"
    override val timezoneAutoSub = "Synced with your phone's clock"
    override val autosaveTitle = "Local Autosave"
    override val autosaveSub = "Automatically saves drawings, indicators, palettes & watchlists"
    override val autosaveOffLabel = "Off"
    override val autosaveLastSavedLabel = "Last saved"
    override val autosaveNeverLabel = "Not saved yet"
    override val autosaveManualBtn = "Save now"
    override val scaleMenuTitle = "Price Scale"
    override val scaleAutoFullLabel = "Auto Scale (A)"
    override val scaleLogFullLabel = "Logarithmic (L)"
    override val scalePercentFullLabel = "Percentage (%)"
    override val scaleInvertFullLabel = "Invert Scale"
    override val scaleResetLabel = "Reset Scale"
    override val scaleAlertHerePrefix = "+ Alert at"
    override val rulerDiffLabel = "Diff"
    override val rulerMagnetLabel = "OHLC Magnet"
    override val rulerTapOrDragP2Hint = "Tap or drag end point"
    override val rulerTapOutsideHint = "Tap outside or ✕ to close"
    override val rulerPinLabel = "Pin"
    override val rulerLockP1Label = "Lock P1"
    override val rulerLockP2Label = "Lock P2"
    override val rulerSaveDrawingLabel = "Save"
    override val rulerResetLabel = "New"
    override val rulerCrosshairP1Hint = "Slide crosshair & tap Lock"
    override val rulerCrosshairP2Hint = "Slide crosshair to point 2"
    override val scaleAutoShortLabel = "Auto"
    override val chartMoreToolsDesc = "More chart tools"
    override val manageAlertsTitle = "Active alerts"
    override val indActionBtnLabel = "Indicators"
    override val navMarkets = "Markets"
    override val marketsTabLists = "My Lists"
    override val marketsTabExplore = "Explore"
    override val alertsConfigureChannelsBtn = "Configure channels"
    override val settingsTabAlertsBackup = "Alerts & Backup"
    override val backgroundAlertsLabel = "Active background alerts"
    override val backgroundAlertsSub = "Monitors price, indicator & drawing alerts even when minimized"
    override val backgroundAlertsActiveBadge = "Background"
    override val manualColorPickBtn = "Custom"
    override val manualColorPickTitle = "Manual Color (Wheel / HEX)"
    override val watchlistColSymbol = "Symbol"
    override val watchlistColLast = "Last"
    override val watchlistColChgPct = "Chg %"
    override val menuLaserPointerTile = "Laser Pointer (10s)"
    override val laserPointerBadgeTitle = "Laser Pointer"
    override val laserPointerActiveHint = "1 finger draws · 2 fingers pan/zoom · 10s"
    override val laserPointerCloseDesc = "Turn off laser pointer"
    override val laserPointerClearBtn = "Clear"
    override val laserPointerColorDesc = "Laser color"
    override val cloudSyncTitle = "Cloud Sync"
    override val cloudSyncSub = "Sync watchlists, drawings, Pine scripts, alerts, palettes & settings across phones with your Google account"
    override val cloudSyncPrivacyNote = "Privacy: Broker API keys, Gemini keys, and Telegram tokens stay strictly in each device's local keystore"
    override val cloudSyncSignInBtn = "Sign in with Google"
    override val cloudSyncSignOutBtn = "Sign out"
    override val cloudSyncNowBtn = "Sync now"
    override val cloudSyncAutoLabel = "Real-time auto-sync"
    override val cloudSyncAutoSub = "Automatically push and receive updates across connected devices"
    override val cloudSyncStatusConnected = "Connected"
    override val cloudSyncStatusSyncing = "Syncing…"
    override val cloudSyncStatusOffline = "Local only"
    override val cloudSyncLastSyncLabel = "Last synced"
    override val cloudSyncSignedInMsg = "Google account connected"
    override val cloudSyncSignedOutMsg = "Signed out (local mode)"
    override val cloudSyncSuccessMsg = "Cloud data synced"
    override val cloudSyncNoGoogleAccountErr = "No Google account found on this device"
    override val cloudSyncErrPermission = "Cloud permission denied; please sign in again with Google"
    override val cloudSyncErrNetwork = "Cloud network unavailable; local changes are preserved"
    override val cloudSyncErrGeneric = "Sync error"
    override val drawMoreOptionsDesc = "More options"
    override val drawColorAndStyleTitle = "Color & Style"
    override val drawNudgeGroupLabel = "Nudge"
    override val drawLineStyleLabel = "Line"
    override val drawStrokeWidthLabel = "Width"
    override val drawDeselectDesc = "Deselect"
    override val batteryOptimizationTitle = "Unrestricted battery"
    override val batteryOptimizationSub = "Keeps manual alerts active when the app is closed or screen is off"
    override val batteryUnrestrictedBadge = "Unrestricted"
    override val batteryRestrictedBadge = "Optimized"
    override val batterySettingsBtn = "Adjust"
    override val manualAlertsOnlyNote = "Manual alerts only: indicators never trigger automatic alerts unless you create a rule"
    override val tfAddCustomBtn = "+ Custom"
    override val tfAddCustomTitle = "New custom timeframe"
    override val tfCustomHint = "e.g. 7m, 45m, 3h, 2D"
    override val tfCustomExamples = "Valid units: m (minutes), h (hours), D (days), W (weeks)"
    override val tfCustomInvalidMsg = "Invalid format. Try e.g. 7m, 45m, 3h or 2D"
    override val tfCustomSectionLabel = "Custom"
    override val watchlistAddListPill = "+ Add list"
    override val watchlistAddSymbolPill = "+ Add symbol"
    override val watchlistMenuDescriptions = "Descriptions"
    override val watchlistMenuLogos = "Logos"
    override val watchlistMenuFlags = "Color flags"
    override val watchlistMenuCompactChange = "Compact inline change"
    override val watchlistMenuReorder = "Reorder symbols"
    override val watchlistNewSectionBtn = "New section"
    override val watchlistSectionPrompt = "Section name (e.g. FUTURES, SPOT)"
    override val watchlistMoveToSection = "Move to section"
    override val watchlistSectionNone = "No section"
    override val watchlistFlagColorTitle = "Flag color"
    override val watchlistFlagClear = "Clear flag"
    override val watchlistAllListsTitle = "My Lists"
    override val watchlistExplorerAddTitle = "Add to watchlist"
    override val watchlistExplorerSectionOptional = "Section (optional)"
}

fun stringsFor(language: AppLanguage): AppStrings =
    when (language) {
        AppLanguage.ES -> SpanishStrings
        AppLanguage.EN -> EnglishStrings
    }

val LocalStrings = staticCompositionLocalOf<AppStrings> { SpanishStrings }
