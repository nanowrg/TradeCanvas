package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalBackupManager
import com.example.data.local.PineScriptEntity
import com.example.data.repository.PineCopilotEngine
import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.MewNativeEvaluator
import com.example.engine.pine.OrbNativeEvaluator
import com.example.engine.pine.PineCodeUtils
import com.example.engine.pine.PineInputDef
import com.example.engine.pine.PineInputType
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PinePlotStyle
import com.example.engine.pine.PineStarterExample
import com.example.engine.pine.PineStarterLibrary
import com.example.engine.pine.PineV6Snippets
import com.example.engine.pine.PlotStyleOverrides
import com.example.engine.pine.StrategyBacktestSummary
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import com.example.ui.chart.DrawingColors
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalDegenColors
import androidx.compose.material.icons.rounded.Warning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class PineStudioOpenMode {
    SETTINGS_HUB,
    INPUTS_ONLY
}

private enum class PineSettingsFlow {
    HUB,
    ADD_STEP_NAME,
    ADD_STEP_CODE,
    EDIT_LIST,
    EDIT_FULLSCREEN,
    INPUTS
}

private enum class PineLibraryTab {
    ALL,
    MY_SCRIPTS,
    STARTERS,
    BUILTIN
}

private enum class PineEditorSubTab {
    CODE,
    STRATEGY_TESTER
}

@Composable
fun PineStudioSheet(
    scripts: List<PineScriptEntity>,
    selectedScriptId: String,
    openMode: PineStudioOpenMode = PineStudioOpenMode.SETTINGS_HUB,
    getInputsForScript: (PineScriptEntity) -> List<PineInputDef>,
    onSelectScript: (String) -> Unit,
    onToggleScriptActive: (PineScriptEntity) -> Unit,
    onUpdateInput: (PineScriptEntity, String, String) -> Unit,
    onResetInputs: (PineScriptEntity) -> Unit,
    onCreateUserPineScript: (name: String, code: String) -> Unit,
    onUpdateUserPineAndExit: (script: PineScriptEntity, title: String, code: String) -> Unit,
    onDuplicateScript: (PineScriptEntity) -> Unit,
    onDeleteCustomScript: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    indicatorModels: List<IndicatorRenderModel> = emptyList(),
    onUpdatePlotStyle: ((PineScriptEntity, Int, Long?, Int?, Boolean?) -> Unit)? = null,
    candles: List<Candle> = emptyList(),
    h1Candles: List<Candle> = emptyList(),
    symbolMeta: SymbolMeta? = null,
    timeframe: Timeframe = Timeframe.M5,
    onCreateUserPineScriptWithId: ((name: String, code: String, explicitId: String) -> Unit)? = null
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    val initialFlow = when (openMode) {
        PineStudioOpenMode.INPUTS_ONLY -> PineSettingsFlow.INPUTS
        PineStudioOpenMode.SETTINGS_HUB -> PineSettingsFlow.HUB
    }
    var flow by remember(openMode) { mutableStateOf(initialFlow) }
    var libraryInitialTab by remember { mutableStateOf(PineLibraryTab.ALL) }
    var previewStarter by remember { mutableStateOf<PineStarterExample?>(null) }
    var openPreviewOnEnter by remember { mutableStateOf(false) }
    var wizardScriptId by remember { mutableStateOf("custom_${UUID.randomUUID()}") }
    var wizardName by remember { mutableStateOf("") }
    var wizardCode by remember { mutableStateOf("") }
    var pendingCreatedScript by remember { mutableStateOf<PineScriptEntity?>(null) }

    val customScripts = remember(scripts) { scripts.filter { !it.isBuiltIn } }
    val selectedScript = scripts.firstOrNull { it.id == selectedScriptId }
        ?: pendingCreatedScript?.takeIf { it.id == selectedScriptId }
        ?: customScripts.firstOrNull()
        ?: scripts.firstOrNull()

    BackHandler {
        when (flow) {
            PineSettingsFlow.ADD_STEP_CODE -> flow = PineSettingsFlow.ADD_STEP_NAME
            PineSettingsFlow.ADD_STEP_NAME,
            PineSettingsFlow.EDIT_LIST -> flow = PineSettingsFlow.HUB
            PineSettingsFlow.EDIT_FULLSCREEN -> {
                if (previewStarter != null) {
                    previewStarter = null
                    openPreviewOnEnter = false
                    flow = PineSettingsFlow.EDIT_LIST
                } else if (openMode == PineStudioOpenMode.INPUTS_ONLY) {
                    flow = PineSettingsFlow.INPUTS
                } else if (customScripts.size > 1) {
                    flow = PineSettingsFlow.EDIT_LIST
                } else {
                    flow = PineSettingsFlow.HUB
                }
            }
            PineSettingsFlow.INPUTS,
            PineSettingsFlow.HUB -> onDismiss()
        }
    }

    Surface(
        color = palette.bgVoid,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        when (flow) {
            PineSettingsFlow.HUB -> {
                val nativeMineIds = remember { setOf(OrbNativeEvaluator.ORB_ID, MewNativeEvaluator.MEW_ID) }
                val myScriptsCount = remember(scripts, customScripts, nativeMineIds) {
                    customScripts.size + nativeMineIds.size
                }
                PineTwoOptionHub(
                    myScriptsCount = myScriptsCount,
                    onChooseAddNew = {
                        previewStarter = null
                        pendingCreatedScript = null
                        wizardScriptId = "custom_${UUID.randomUUID()}"
                        wizardName = ""
                        wizardCode = ""
                        flow = PineSettingsFlow.ADD_STEP_NAME
                    },
                    onChooseEdit = {
                        previewStarter = null
                        pendingCreatedScript = null
                        openPreviewOnEnter = false
                        libraryInitialTab = PineLibraryTab.MY_SCRIPTS
                        flow = PineSettingsFlow.EDIT_LIST
                    },
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.ADD_STEP_NAME -> {
                PineAddWizardStep1Name(
                    name = wizardName,
                    onNameChange = { wizardName = it },
                    onBack = { flow = PineSettingsFlow.HUB },
                    onNext = { flow = PineSettingsFlow.ADD_STEP_CODE },
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.ADD_STEP_CODE -> {
                PineAddWizardStep2Code(
                    scriptId = wizardScriptId,
                    scriptName = wizardName.trim().ifBlank { "Mi Script Pine" },
                    code = wizardCode,
                    candles = candles,
                    h1Candles = h1Candles,
                    symbolMeta = symbolMeta,
                    timeframe = timeframe,
                    onCodeChange = { wizardCode = it },
                    onBack = { flow = PineSettingsFlow.ADD_STEP_NAME },
                    onSaveAndFinish = {
                        if (onCreateUserPineScriptWithId != null) {
                            onCreateUserPineScriptWithId(wizardName, wizardCode, wizardScriptId)
                        } else {
                            onCreateUserPineScript(wizardName, wizardCode)
                        }
                        onDismiss()
                    },
                    onCopilotPublishedOpenPreview = { savedEntity ->
                        pendingCreatedScript = savedEntity
                        wizardCode = savedEntity.sourceCode
                        onSelectScript(savedEntity.id)
                        openPreviewOnEnter = true
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onNotifyMessage = onNotifyMessage,
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.EDIT_LIST -> {
                PineEditPickerScreen(
                    scripts = scripts,
                    draftWithErrorIds = emptySet(),
                    initialTab = libraryInitialTab,
                    onSelectToEdit = { script ->
                        previewStarter = null
                        pendingCreatedScript = null
                        openPreviewOnEnter = false
                        onSelectScript(script.id)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onToggleActive = onToggleScriptActive,
                    onDuplicate = { script ->
                        previewStarter = null
                        pendingCreatedScript = null
                        openPreviewOnEnter = false
                        onDuplicateScript(script)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onPreviewStarter = { starter ->
                        previewStarter = starter
                        pendingCreatedScript = null
                        openPreviewOnEnter = true
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onCloneStarter = { starter ->
                        previewStarter = null
                        pendingCreatedScript = null
                        openPreviewOnEnter = false
                        val title = if (strings.language == AppLanguage.ES) starter.titleEs else starter.titleEn
                        onCreateUserPineScript(title, starter.sourceCode)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onImportPineScript = { importedTitle, importedCode ->
                        previewStarter = null
                        pendingCreatedScript = null
                        openPreviewOnEnter = false
                        onCreateUserPineScript(importedTitle, importedCode)
                        onNotifyMessage(strings.pineImportScriptOkMsg)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onDelete = onDeleteCustomScript,
                    onNotifyMessage = onNotifyMessage,
                    onBack = { flow = PineSettingsFlow.HUB },
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.EDIT_FULLSCREEN -> {
                val starter = previewStarter
                val target = if (starter != null) {
                    PineScriptEntity(
                        id = starter.id,
                        title = if (strings.language == AppLanguage.ES) starter.titleEs else starter.titleEn,
                        sourceCode = starter.sourceCode,
                        isBuiltIn = true,
                        isActive = false,
                        inputOverridesJson = "{}",
                        updatedAtMs = 0L
                    )
                } else {
                    selectedScript ?: scripts.firstOrNull()
                }
                if (target != null) {
                    PineFullscreenEditorScreen(
                        script = target,
                        customScripts = customScripts,
                        initialLivePreview = openPreviewOnEnter,
                        candles = candles,
                        h1Candles = h1Candles,
                        symbolMeta = symbolMeta,
                        timeframe = timeframe,
                        onSelectOtherScript = { id ->
                            previewStarter = null
                            pendingCreatedScript = null
                            openPreviewOnEnter = false
                            onSelectScript(id)
                        },
                        onUpdateAndExit = { newTitle, newCode ->
                            onUpdateUserPineAndExit(target, newTitle, newCode)
                            onDismiss()
                        },
                        onDuplicateToCustom = {
                            if (starter != null) {
                                val title = if (strings.language == AppLanguage.ES) starter.titleEs else starter.titleEn
                                previewStarter = null
                                openPreviewOnEnter = false
                                onCreateUserPineScript(title, starter.sourceCode)
                            } else {
                                onDuplicateScript(target)
                            }
                        },
                        onNotifyMessage = onNotifyMessage,
                        onBack = {
                            if (starter != null) {
                                previewStarter = null
                                openPreviewOnEnter = false
                                flow = PineSettingsFlow.EDIT_LIST
                            } else if (customScripts.size > 1) {
                                flow = PineSettingsFlow.EDIT_LIST
                            } else {
                                flow = PineSettingsFlow.HUB
                            }
                        },
                        onDismiss = onDismiss
                    )
                }
            }

            PineSettingsFlow.INPUTS -> {
                val target = selectedScript ?: scripts.firstOrNull()
                if (target != null) {
                    PineInputsSheetView(
                        script = target,
                        inputs = getInputsForScript(target),
                        activeModel = indicatorModels.firstOrNull { it.scriptId == target.id },
                        onToggleActive = { onToggleScriptActive(target) },
                        onUpdateInput = { k, v -> onUpdateInput(target, k, v) },
                        onUpdatePlotStyle = { idx, colorHex, width, visible ->
                            if (onUpdatePlotStyle != null) {
                                onUpdatePlotStyle(target, idx, colorHex, width, visible)
                            } else {
                                if (colorHex != null) {
                                    onUpdateInput(target, PlotStyleOverrides.colorKey(idx), String.format("#%08X", colorHex))
                                }
                                if (width != null) {
                                    onUpdateInput(target, PlotStyleOverrides.widthKey(idx), width.toString())
                                }
                                if (visible != null) {
                                    onUpdateInput(target, PlotStyleOverrides.visibleKey(idx), visible.toString())
                                }
                            }
                        },
                        onReset = { onResetInputs(target) },
                        onOpenCodeEditor = if (!target.isBuiltIn) {
                            { flow = PineSettingsFlow.EDIT_FULLSCREEN }
                        } else null,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun PineTwoOptionHub(
    myScriptsCount: Int,
    onChooseAddNew: () -> Unit,
    onChooseEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val isEs = strings.language == AppLanguage.ES

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Code, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Column {
                    Text(strings.pineSettingsCardTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text(strings.pineHubSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_pine_studio_button")) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Option 1: Añadir nuevo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pine_hub_add_new_btn")
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.accentDim)
                    .border(1.5.dp, palette.accent, RoundedCornerShape(16.dp))
                    .clickable { onChooseAddNew() }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accent)
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.pineHubAddOption, tint = palette.onAccent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.pineHubAddOption,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.pineHubAddOptionSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = palette.accent)
            }

            Spacer(Modifier.height(14.dp))

            // Option 2: Mis Scripts (Orb, Mew + scripts creados)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pine_hub_edit_btn")
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .clickable { onChooseEdit() }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Edit, contentDescription = strings.pineLibMyScriptsTab, tint = palette.textPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (isEs) "Mis Scripts" else "My Scripts"} ($myScriptsCount)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isEs) "Orb, Mew y tus scripts creados con Pine Script" else "Orb, Mew and your custom Pine Scripts",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = palette.textSecondary)
            }
        }
    }
}

@Composable
private fun PineAddWizardStep1Name(
    name: String,
    onNameChange: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.pineWizardBackBtn, tint = palette.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.pineWizardStep1Title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(strings.pineHubAddOption, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = strings.scriptNamePrompt,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Ej. Mi Estrategia EMA + RSI", color = palette.textMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pine_wizard_name_input")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(0.38f).minimumInteractiveComponentSize()
            ) {
                Text(strings.pineWizardBackBtn, color = palette.textSecondary)
            }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier
                    .weight(0.62f)
                    .minimumInteractiveComponentSize()
                    .testTag("pine_wizard_step1_next")
            ) {
                Text(strings.pineWizardNextBtn, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PineAddWizardStep2Code(
    scriptId: String,
    scriptName: String,
    code: String,
    candles: List<Candle> = emptyList(),
    h1Candles: List<Candle> = emptyList(),
    symbolMeta: SymbolMeta? = null,
    timeframe: Timeframe = Timeframe.M5,
    onCodeChange: (String) -> Unit,
    onBack: () -> Unit,
    onSaveAndFinish: () -> Unit,
    onCopilotPublishedOpenPreview: (PineScriptEntity) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var tfv by remember(scriptId) { mutableStateOf(TextFieldValue(code, TextRange(code.length))) }
    var wizardValidationErrors by remember(scriptId) { mutableStateOf<List<String>>(emptyList()) }
    var isValidating by remember(scriptId) { mutableStateOf(false) }

    if (tfv.text != code) {
        tfv = TextFieldValue(code, TextRange(code.length))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.pineWizardBackBtn, tint = palette.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.pineWizardStep2Title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(scriptName, style = MaterialTheme.typography.labelSmall, color = palette.accent, maxLines = 1)
            }
            IconButton(
                onClick = {
                    val formatted = PineCodeUtils.formatPineCode(tfv.text)
                    tfv = TextFieldValue(formatted, TextRange(formatted.length))
                    wizardValidationErrors = emptyList()
                    onCodeChange(formatted)
                    onNotifyMessage(strings.pineEditorFormattedMsg)
                },
                modifier = Modifier.testTag("pine_wizard_format_btn")
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = strings.pineEditorFormatBtn, tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fixed non-scrolling quick actions: Seleccionar todo + Pegar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("pine_wizard_select_all_btn")
                ) {
                    Icon(Icons.Default.SelectAll, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.language == AppLanguage.ES) "Seleccionar todo" else "Select all",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isBlank()) {
                            onNotifyMessage(strings.pasteEmptyMsg)
                        } else {
                            val (nextText, nextCaret) = if (tfv.selection.length == tfv.text.length || tfv.text.isEmpty()) {
                                clip to clip.length
                            } else {
                                val start = min(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
                                val end = max(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
                                tfv.text.replaceRange(start, end, clip) to (start + clip.length)
                            }
                            tfv = TextFieldValue(nextText, TextRange(nextCaret))
                            wizardValidationErrors = emptyList()
                            onCodeChange(nextText)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentDim, contentColor = palette.accent),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
                        .testTag("pine_wizard_paste_btn")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = strings.pastePineClipboard, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.language == AppLanguage.ES) "Pegar" else "Paste",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            PineCodeEditorWithGutter(
                value = tfv,
                onValueChange = { next ->
                    if (next.text != tfv.text) {
                        wizardValidationErrors = emptyList()
                    }
                    tfv = next
                    onCodeChange(next.text)
                },
                readOnly = false,
                placeholder = strings.pineWizardCodeHint,
                testTag = "pine_wizard_code_input",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            if (wizardValidationErrors.isNotEmpty()) {
                PineValidationBlockedErrorCard(
                    errors = wizardValidationErrors,
                    panelTag = "pine_wizard_error_panel",
                    onNotifyMessage = onNotifyMessage
                )
            }

            PineQuickTokensBar(
                onInsertToken = { tok ->
                    val next = insertPineTokenAtSelection(tfv, tok.insertText)
                    tfv = next
                    wizardValidationErrors = emptyList()
                    onCodeChange(next.text)
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(0.36f).minimumInteractiveComponentSize()
            ) {
                Text(strings.pineWizardBackBtn, color = palette.textSecondary)
            }
            Button(
                enabled = !isValidating,
                onClick = {
                    val currentText = tfv.text.trim()
                    if (currentText.isEmpty()) {
                        wizardValidationErrors = emptyList()
                        onSaveAndFinish()
                    } else if (!isValidating) {
                        val sourceSnapshot = tfv.text
                        val candlesSnapshot = candles.takeLast(160)
                        val h1Snapshot = h1Candles.takeLast(80)
                        isValidating = true
                        scope.launch {
                            val report = withContext(Dispatchers.Default) {
                                PineCopilotEngine.validatePineScript(
                                    scriptId = scriptId,
                                    title = scriptName,
                                    sourceCode = sourceSnapshot,
                                    candles = candlesSnapshot,
                                    h1Candles = h1Snapshot,
                                    symbolMeta = symbolMeta,
                                    timeframe = timeframe
                                )
                            }
                            isValidating = false
                            if (report.isValid) {
                                wizardValidationErrors = emptyList()
                                onCodeChange(report.normalizedCode)
                                onSaveAndFinish()
                            } else {
                                wizardValidationErrors = report.formattedErrors
                                onNotifyMessage(strings.copilotBlockedApplyMsg)
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier
                    .weight(0.64f)
                    .minimumInteractiveComponentSize()
                    .testTag("pine_wizard_step2_finish")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.pineWizardNextBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PineEditPickerScreen(
    scripts: List<PineScriptEntity>,
    draftWithErrorIds: Set<String> = emptySet(),
    initialTab: PineLibraryTab = PineLibraryTab.ALL,
    onSelectToEdit: (PineScriptEntity) -> Unit,
    onToggleActive: (PineScriptEntity) -> Unit,
    onDuplicate: (PineScriptEntity) -> Unit,
    onPreviewStarter: (PineStarterExample) -> Unit,
    onCloneStarter: (PineStarterExample) -> Unit,
    onImportPineScript: (title: String, sourceCode: String) -> Unit,
    onDelete: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    val isEs = strings.language == AppLanguage.ES
    val nativeMineScripts = remember(scripts, searchQuery) {
        val q = searchQuery.trim()
        val orb = scripts.firstOrNull { it.id == OrbNativeEvaluator.ORB_ID } ?: PineScriptEntity(
            id = OrbNativeEvaluator.ORB_ID,
            title = OrbNativeEvaluator.ORB_TITLE,
            sourceCode = OrbNativeEvaluator.HEADER_SOURCE,
            isBuiltIn = true,
            isActive = false,
            inputOverridesJson = "{}",
            updatedAtMs = 0L
        )
        val mew = scripts.firstOrNull { it.id == MewNativeEvaluator.MEW_ID } ?: PineScriptEntity(
            id = MewNativeEvaluator.MEW_ID,
            title = MewNativeEvaluator.MEW_TITLE,
            sourceCode = MewNativeEvaluator.HEADER_SOURCE,
            isBuiltIn = true,
            isActive = false,
            inputOverridesJson = "{}",
            updatedAtMs = 0L
        )
        listOf(orb, mew).filter { q.isEmpty() || it.title.contains(q, true) }
    }
    val userScripts = remember(scripts, searchQuery) {
        val q = searchQuery.trim()
        scripts.filter { !it.isBuiltIn && it.id != OrbNativeEvaluator.ORB_ID && it.id != MewNativeEvaluator.MEW_ID && (q.isEmpty() || it.title.contains(q, true)) }
            .distinctBy { it.id }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.pineWizardBackBtn, tint = palette.textPrimary)
            }
            Text(
                text = if (isEs) "Mis Scripts" else "My Scripts",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            OutlinedButton(
                onClick = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    val parsed = LocalBackupManager.parsePineScriptImport(clip)
                    if (parsed == null) {
                        onNotifyMessage(strings.pineImportScriptErrMsg)
                    } else {
                        onImportPineScript(parsed.first, parsed.second)
                    }
                },
                modifier = Modifier
                    .padding(end = 4.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("pine_import_script_btn")
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.pineImportScriptBtn, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.pineEditSearchHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp)) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("pine_edit_search_clear")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                } else null,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pine_edit_search_input")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("pine_library_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (nativeMineScripts.isNotEmpty()) {
                item(key = "header_native_mine") {
                    Text(
                        text = if (isEs) "IMPLEMENTADOS (NATIVOS)" else "IMPLEMENTED (NATIVE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                    )
                }
                items(nativeMineScripts, key = { "native_${it.id}" }) { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pine_my_native_${script.id}")
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (script.isActive) palette.accentDim else palette.surface)
                            .border(1.dp, if (script.isActive) palette.accent else palette.border, RoundedCornerShape(12.dp))
                            .clickable { onSelectToEdit(script) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(script.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isEs) "Nativo · Propios" else "Native · Mine",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.bull
                            )
                        }
                        Switch(
                            checked = script.isActive,
                            onCheckedChange = { onToggleActive(script) },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                        )
                        IconButton(onClick = { onSelectToEdit(script) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Visibility, contentDescription = "View", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDuplicate(script) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.duplicateScript, tint = palette.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (userScripts.isNotEmpty()) {
                item(key = "header_user_scripts") {
                    Text(
                        text = if (isEs) "CREADOS CON PINE SCRIPT" else "CREATED WITH PINE SCRIPT",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(userScripts, key = { "my_${it.id}" }) { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pine_my_custom_${script.id}")
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (script.isActive) palette.accentDim else palette.surface)
                            .border(1.dp, if (script.isActive) palette.accent else palette.border, RoundedCornerShape(12.dp))
                            .clickable { onSelectToEdit(script) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(script.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text("Pine v6", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        }
                        Switch(
                            checked = script.isActive,
                            onCheckedChange = { onToggleActive(script) },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                        )
                        IconButton(onClick = { onSelectToEdit(script) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Edit, contentDescription = strings.pineHubEditOption, tint = palette.accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(script.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.bear, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (nativeMineScripts.isEmpty() && userScripts.isEmpty()) {
                item(key = "pine_my_empty") {
                    Text(
                        text = if (isEs) "No hay scripts que coincidan con tu búsqueda." else "No scripts match your search.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PineFullscreenEditorScreen(
    script: PineScriptEntity,
    customScripts: List<PineScriptEntity>,
    initialLivePreview: Boolean = false,
    candles: List<Candle> = emptyList(),
    h1Candles: List<Candle> = emptyList(),
    symbolMeta: SymbolMeta? = null,
    timeframe: Timeframe = Timeframe.M5,
    onSelectOtherScript: (String) -> Unit,
    onUpdateAndExit: (title: String, code: String) -> Unit,
    onDuplicateToCustom: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current

    var title by remember(script.id) { mutableStateOf(script.title) }
    var tfv by remember(script.id) { mutableStateOf(TextFieldValue(script.sourceCode, TextRange(script.sourceCode.length))) }
    val code = tfv.text
    val undoStack = remember(script.id) { mutableStateListOf<String>() }
    var showSwitchMenu by remember { mutableStateOf(false) }
    val validator = remember { PineInterpreter() }
    var validationMessage by remember(script.id) { mutableStateOf<String?>(null) }
    var validationHasError by remember(script.id) { mutableStateOf(false) }
    var livePreviewEnabled by remember(script.id, initialLivePreview) { mutableStateOf(initialLivePreview) }
    var editorTab by remember(script.id) { mutableStateOf(PineEditorSubTab.CODE) }
    val previewOverrides = remember(script.id) { mutableStateMapOf<String, String>() }
    var editorValidationErrors by remember(script.id) { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()
    var isValidating by remember(script.id) { mutableStateOf(false) }

    val effectiveCandles = remember(candles) {
        if (candles.size >= 20) candles else buildFallbackPreviewCandles(96)
    }
    val effectiveMeta = remember(symbolMeta) {
        symbolMeta ?: SymbolMeta(
            exchange = ExchangeId.BITGET_FUTURES,
            symbol = "BTCUSDT",
            displayName = "BTC/USDT",
            description = "Preview Feed",
            assetClass = AssetClass.CRYPTO,
            timezone = "UTC",
            minTick = 0.1
        )
    }

    val isStrategyScript = remember(code) {
        code.contains("strategy(", ignoreCase = true) || code.contains("strategy.", ignoreCase = true)
    }
    val parsedInputs = remember(code) {
        runCatching { validator.analyzeOnly(code).inputDefs }.getOrDefault(emptyList())
    }
    val overridesJson = remember(previewOverrides.toMap()) {
        if (previewOverrides.isEmpty()) "{}"
        else JSONObject(previewOverrides.toMap()).toString()
    }
    val liveModel = remember(code, livePreviewEnabled, editorTab, isStrategyScript, effectiveCandles, overridesJson) {
        if (livePreviewEnabled || editorTab == PineEditorSubTab.STRATEGY_TESTER || isStrategyScript) {
            validator.evaluate(
                scriptId = script.id,
                source = code,
                candles = effectiveCandles,
                symbolMeta = effectiveMeta,
                timeframe = timeframe,
                overridesJson = overridesJson,
                h1Candles = h1Candles,
                fallbackTitle = title
            )
        } else {
            null
        }
    }

    fun pushUndo(prev: String) {
        if (undoStack.lastOrNull() != prev) {
            if (undoStack.size >= 25) undoStack.removeAt(0)
            undoStack.add(prev)
        }
    }

    fun setCodeText(nextText: String, cursorPos: Int = nextText.length) {
        editorValidationErrors = emptyList()
        tfv = TextFieldValue(nextText, TextRange(cursorPos.coerceIn(0, nextText.length)))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fullscreen Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.pineWizardBackBtn, tint = palette.textPrimary)
            }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (!script.isBuiltIn) title = it },
                    readOnly = script.isBuiltIn,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (customScripts.size > 1 && !script.isBuiltIn) {
                Box {
                    IconButton(onClick = { showSwitchMenu = true }) {
                        Icon(Icons.Default.Code, contentDescription = "Switch", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = showSwitchMenu,
                        onDismissRequest = { showSwitchMenu = false },
                        containerColor = palette.surface
                    ) {
                        customScripts.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        item.title,
                                        color = if (item.id == script.id) palette.accent else palette.textPrimary
                                    )
                                },
                                onClick = {
                                    showSwitchMenu = false
                                    onSelectOtherScript(item.id)
                                }
                            )
                        }
                    }
                }
            }
            if (!script.isBuiltIn) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            setCodeText(undoStack.removeAt(undoStack.lastIndex))
                        }
                    },
                    enabled = undoStack.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = strings.undoEditBtn,
                        tint = if (undoStack.isNotEmpty()) palette.textPrimary else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isBlank()) {
                            onNotifyMessage(strings.pasteEmptyMsg)
                        } else {
                            pushUndo(code)
                            setCodeText(clip)
                        }
                    }
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = strings.pastePineClipboard, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = {
                    val pineText = LocalBackupManager.exportPineScriptText(title, code)
                    clipboard.setText(AnnotatedString(pineText))
                    onNotifyMessage(strings.pineExportScriptCopiedMsg)
                },
                modifier = Modifier.testTag("pine_export_script_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = strings.pineExportScriptBtn, tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    onNotifyMessage(strings.codeCopiedMsg)
                }
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = strings.copyCodeBtn, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }

        // Toolbar strip: Validate, Format, Live Preview, Strategy Tester tab, and Quick Snippets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface.copy(alpha = 0.7f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .testTag("pine_editor_validate_btn")
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accentDim)
                    .border(1.dp, palette.accent, RoundedCornerShape(8.dp))
                    .clickable(enabled = !isValidating) {
                        if (isValidating) return@clickable
                        val codeSnapshot = code
                        val titleSnapshot = title
                        val candlesSnapshot = effectiveCandles.takeLast(160)
                        val h1Snapshot = h1Candles.takeLast(80)
                        isValidating = true
                        scope.launch {
                            val report = withContext(Dispatchers.Default) {
                                PineCopilotEngine.validatePineScript(
                                    scriptId = script.id,
                                    title = titleSnapshot,
                                    sourceCode = codeSnapshot,
                                    candles = candlesSnapshot,
                                    h1Candles = h1Snapshot,
                                    symbolMeta = effectiveMeta,
                                    timeframe = timeframe,
                                    interpreter = validator
                                )
                            }
                            isValidating = false
                            if (report.isValid) {
                                validationHasError = false
                                validationMessage = strings.pineValidateOkMsg
                                editorValidationErrors = emptyList()
                            } else {
                                validationHasError = true
                                validationMessage = report.formattedErrors.firstOrNull()
                                editorValidationErrors = report.formattedErrors
                            }
                        }
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    if (isValidating) "..." else strings.pineValidateBtn,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!script.isBuiltIn) {
                Box(
                    modifier = Modifier
                        .testTag("pine_editor_format_btn")
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable {
                            pushUndo(code)
                            val formatted = PineCodeUtils.formatPineCode(code)
                            setCodeText(formatted)
                            validationMessage = strings.pineEditorFormattedMsg
                            validationHasError = false
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(strings.pineEditorFormatBtn, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Box(
                modifier = Modifier
                    .testTag("pine_editor_live_preview_btn")
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (livePreviewEnabled) palette.accent else palette.card)
                    .border(1.dp, if (livePreviewEnabled) palette.accent else palette.border, RoundedCornerShape(8.dp))
                    .clickable { livePreviewEnabled = !livePreviewEnabled }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (livePreviewEnabled) palette.onAccent else palette.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        strings.pineEditorLivePreviewBtn,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (livePreviewEnabled) palette.onAccent else palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isStrategyScript || liveModel?.strategySummary != null) {
                val stratSelected = editorTab == PineEditorSubTab.STRATEGY_TESTER
                Box(
                    modifier = Modifier
                        .testTag("pine_editor_tab_code")
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!stratSelected) palette.accentDim else palette.card)
                        .border(1.dp, if (!stratSelected) palette.accent else palette.border, RoundedCornerShape(8.dp))
                        .clickable { editorTab = PineEditorSubTab.CODE }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(strings.pineEditorTabCode, style = MaterialTheme.typography.labelSmall, color = if (!stratSelected) palette.accent else palette.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .testTag("pine_editor_tab_strategy")
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (stratSelected) palette.accent else palette.card)
                        .border(1.dp, if (stratSelected) palette.accent else palette.border, RoundedCornerShape(8.dp))
                        .clickable { editorTab = PineEditorSubTab.STRATEGY_TESTER }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Default.Assessment,
                            contentDescription = null,
                            tint = if (stratSelected) palette.onAccent else palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            strings.pineEditorTabStrategy,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stratSelected) palette.onAccent else palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!script.isBuiltIn) {
                PineV6Snippets.snippets.forEach { snip ->
                    val lbl = if (strings.language == AppLanguage.ES) snip.labelEs else snip.labelEn
                    Box(
                        modifier = Modifier
                            .testTag("pine_editor_snippet_${snip.id}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable {
                                pushUndo(code)
                                setCodeText(snip.source)
                                validationMessage = null
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                    }
                }
            }
        }

        validationMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = if (validationHasError) BearRed else BullGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("pine_editor_validation_badge")
            )
        }

        // Main Body: Adaptive Copilot Overlay/Split OR Live Preview + Code Editor
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Split Live Preview Panel inside Pine Studio
                if (livePreviewEnabled && liveModel != null) {
                    PineStudioLivePreviewPanel(
                        candles = effectiveCandles,
                        model = liveModel,
                        inputDefs = parsedInputs,
                        overrides = previewOverrides,
                        onUpdateOverride = { key, value -> previewOverrides[key] = value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (editorTab == PineEditorSubTab.STRATEGY_TESTER) {
                    PineStrategyTesterPanel(
                        summary = liveModel?.strategySummary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                } else {
                    // Fixed non-scrolling quick actions: Seleccionar todo + Pegar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val editorClipboard = LocalClipboardManager.current
                        OutlinedButton(
                            onClick = {
                                tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pine_editor_select_all_btn")
                        ) {
                            Icon(Icons.Default.SelectAll, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.ES) "Seleccionar todo" else "Select all",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            enabled = !script.isBuiltIn,
                            onClick = {
                                val clip = editorClipboard.getText()?.text.orEmpty()
                                if (clip.isBlank()) {
                                    onNotifyMessage(strings.pasteEmptyMsg)
                                } else {
                                    pushUndo(code)
                                    val (nextText, nextCaret) = if (tfv.selection.length == tfv.text.length || tfv.text.isEmpty()) {
                                        clip to clip.length
                                    } else {
                                        val start = min(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
                                        val end = max(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
                                        tfv.text.replaceRange(start, end, clip) to (start + clip.length)
                                    }
                                    tfv = TextFieldValue(nextText, TextRange(nextCaret))
                                    validationMessage = null
                                    validationHasError = false
                                    editorValidationErrors = emptyList()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentDim, contentColor = palette.accent),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .border(1.dp, if (!script.isBuiltIn) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                .testTag("pine_editor_paste_btn")
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.ES) "Pegar" else "Paste",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    // Mobile-adapted Line-Numbered + Syntax-Highlighted Code Editor
                    PineCodeEditorWithGutter(
                        value = tfv,
                        onValueChange = { next ->
                            if (!script.isBuiltIn) {
                                if (next.text != code) {
                                    pushUndo(code)
                                    validationMessage = null
                                    validationHasError = false
                                    editorValidationErrors = emptyList()
                                }
                                tfv = next
                            }
                        },
                        readOnly = script.isBuiltIn,
                        placeholder = strings.pineWizardCodeHint,
                        testTag = "pine_fullscreen_code_editor",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    if (!script.isBuiltIn && editorValidationErrors.isNotEmpty()) {
                        PineValidationBlockedErrorCard(
                            errors = editorValidationErrors,
                            panelTag = "pine_editor_error_panel",
                            onNotifyMessage = onNotifyMessage,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (!script.isBuiltIn) {
                        PineQuickTokensBar(
                            onInsertToken = { tok ->
                                pushUndo(code)
                                val next = insertPineTokenAtSelection(tfv, tok.insertText)
                                tfv = next
                                validationMessage = null
                                validationHasError = false
                                editorValidationErrors = emptyList()
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Bottom Primary Button: Actualizar y salir / Clonar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(12.dp)
        ) {
            if (!script.isBuiltIn) {
                Button(
                    enabled = !isValidating,
                    onClick = {
                        if (isValidating) return@Button
                        val codeSnapshot = code
                        val titleSnapshot = title
                        val candlesSnapshot = effectiveCandles.takeLast(160)
                        val h1Snapshot = h1Candles.takeLast(80)
                        isValidating = true
                        scope.launch {
                            val report = withContext(Dispatchers.Default) {
                                PineCopilotEngine.validatePineScript(
                                    scriptId = script.id,
                                    title = titleSnapshot,
                                    sourceCode = codeSnapshot,
                                    candles = candlesSnapshot,
                                    h1Candles = h1Snapshot,
                                    symbolMeta = effectiveMeta,
                                    timeframe = timeframe,
                                    interpreter = validator
                                )
                            }
                            isValidating = false
                            if (report.isValid) {
                                editorValidationErrors = emptyList()
                                validationMessage = null
                                validationHasError = false
                                onUpdateAndExit(titleSnapshot, report.normalizedCode)
                            } else {
                                editorValidationErrors = report.formattedErrors
                                validationHasError = true
                                validationMessage = strings.copilotBlockedApplyMsg
                                onNotifyMessage(strings.copilotBlockedApplyMsg)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("pine_update_and_exit_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = strings.pineUpdateAndExitBtn, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pineUpdateAndExitBtn, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onDuplicateToCustom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("pine_editor_clone_readonly_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = strings.pineStarterCloneBtn, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pineStarterCloneBtn, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun insertPineTokenAtSelection(current: TextFieldValue, token: String): TextFieldValue {
    val start = current.selection.start.coerceIn(0, current.text.length)
    val end = current.selection.end.coerceIn(0, current.text.length)
    val minIdx = min(start, end)
    val maxIdx = max(start, end)
    val nextText = buildString {
        append(current.text, 0, minIdx)
        append(token)
        append(current.text, maxIdx, current.text.length)
    }
    val nextCursor = minIdx + token.length
    return TextFieldValue(nextText, TextRange(nextCursor))
}

@Composable
private fun PineQuickTokensBar(
    onInsertToken: (com.example.engine.pine.PineQuickToken) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PineCodeUtils.QUICK_TOKENS.forEach { tok ->
            Box(
                modifier = Modifier
                    .testTag("pine_token_${tok.id}")
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.card)
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                    .clickable { onInsertToken(tok) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = tok.label,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                )
            }
        }
    }
}

@Composable
private fun PineCodeEditorWithGutter(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    readOnly: Boolean,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val lineCount = remember(value.text) { value.text.count { it == '\n' } + 1 }
    val lineNumbersText = remember(lineCount) {
        (1..lineCount).joinToString("\n")
    }
    val syntaxTransform = remember(palette.accent) {
        var cachedRaw: String? = null
        var cachedResult = AnnotatedString("")
        VisualTransformation { text ->
            val raw = text.text
            val highlighted = if (raw == cachedRaw) {
                cachedResult
            } else {
                PineCodeUtils.highlightPineSyntax(raw, accentColor = palette.accent).also {
                    cachedRaw = raw
                    cachedResult = it
                }
            }
            TransformedText(highlighted, OffsetMapping.Identity)
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .verticalScroll(vScroll)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Text(
            text = lineNumbersText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = palette.textMuted,
                textAlign = TextAlign.End
            ),
            modifier = Modifier
                .width(34.dp)
                .padding(end = 8.dp)
                .testTag("${testTag}_gutter")
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height((lineCount.coerceAtLeast(10) * 17).dp)
                .background(palette.border.copy(alpha = 0.6f))
        )
        Spacer(Modifier.width(8.dp))
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val minEditorWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScroll)
            ) {
                if (value.text.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = palette.textMuted
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    readOnly = readOnly,
                    maxLines = Int.MAX_VALUE,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    visualTransformation = syntaxTransform,
                    modifier = Modifier
                        .widthIn(min = minEditorWidth)
                        .testTag(testTag)
                )
            }
        }
    }
}

@Composable
private fun PineStudioLivePreviewPanel(
    candles: List<Candle>,
    model: IndicatorRenderModel,
    inputDefs: List<PineInputDef>,
    overrides: Map<String, String>,
    onUpdateOverride: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val firstErr = model.diagnostics.firstOrNull { it.severity == DiagnosticSeverity.ERROR }

    Column(
        modifier = modifier
            .testTag("pine_live_preview_panel")
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
            .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${strings.pineEditorLivePreviewTitle} • ${model.scriptTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
                fontWeight = FontWeight.Bold
            )
            val badgeText = if (firstErr != null) {
                "ERR L${firstErr.line}"
            } else {
                val plotsCount = model.overlayPlots.size + model.subpanePlots.size
                "${plotsCount} plots • ${model.labels.size} labels"
            }
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = if (firstErr != null) BearRed else palette.textSecondary
            )
        }

        if (firstErr != null) {
            Text(
                text = "L${firstErr.line}: ${firstErr.message}",
                style = MaterialTheme.typography.bodySmall,
                color = BearRed
            )
        } else {
            val previewBars = remember(candles) { candles.takeLast(64) }
            val startOffset = (candles.size - previewBars.size).coerceAtLeast(0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (model.hasSubpane) 142.dp else 104.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.bgVoid)
                    .testTag("pine_live_preview_canvas")
            ) {
                if (previewBars.isEmpty()) return@Canvas
                val totalH = size.height
                val priceH = if (model.hasSubpane) totalH * 0.66f else totalH
                val subTop = priceH + 4f
                val subH = (totalH - subTop).coerceAtLeast(16f)

                var minP = Double.POSITIVE_INFINITY
                var maxP = Double.NEGATIVE_INFINITY
                previewBars.forEach { c ->
                    if (c.low < minP) minP = c.low
                    if (c.high > maxP) maxP = c.high
                }
                model.overlayPlots.forEach { ps ->
                    for (i in previewBars.indices) {
                        val v = ps.values.getOrNull(startOffset + i) ?: Double.NaN
                        if (!v.isNaN()) {
                            if (v < minP) minP = v
                            if (v > maxP) maxP = v
                        }
                    }
                }
                if (!minP.isFinite() || !maxP.isFinite() || maxP <= minP) {
                    minP = 90.0; maxP = 110.0
                }
                val padP = (maxP - minP) * 0.08
                minP -= padP; maxP += padP
                val stepX = size.width / previewBars.size.coerceAtLeast(1).toFloat()

                fun priceToY(p: Double): Float {
                    val frac = ((p - minP) / (maxP - minP)).toFloat().coerceIn(0f, 1f)
                    return priceH * (1f - frac)
                }

                // Candlesticks
                previewBars.forEachIndexed { i, c ->
                    val cx = (i + 0.5f) * stepX
                    val col = if (c.close >= c.open) BullGreen else BearRed
                    drawLine(
                        color = col.copy(alpha = 0.8f),
                        start = Offset(cx, priceToY(c.high)),
                        end = Offset(cx, priceToY(c.low)),
                        strokeWidth = 1.5f
                    )
                    val topY = priceToY(max(c.open, c.close))
                    val botY = priceToY(min(c.open, c.close))
                    drawRect(
                        color = col,
                        topLeft = Offset(cx - stepX * 0.3f, topY),
                        size = Size((stepX * 0.6f).coerceAtLeast(2f), (botY - topY).coerceAtLeast(2f))
                    )
                }

                // Overlay plots
                model.overlayPlots.forEach { ps ->
                    val path = Path()
                    var started = false
                    for (i in previewBars.indices) {
                        val v = ps.values.getOrNull(startOffset + i) ?: Double.NaN
                        if (v.isNaN()) {
                            started = false
                            continue
                        }
                        val x = (i + 0.5f) * stepX
                        val y = priceToY(v)
                        if (ps.style == PinePlotStyle.CIRCLES) {
                            drawCircle(ps.defaultColor, radius = 2.5f, center = Offset(x, y))
                        } else {
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    if (ps.style != PinePlotStyle.CIRCLES) {
                        drawPath(path, color = ps.defaultColor, style = Stroke(width = ps.lineWidth.toFloat().coerceIn(1f, 4f), cap = StrokeCap.Round))
                    }
                }

                // Entry / Exit / PlotShape markers
                model.labels.forEach { lbl ->
                    val localIdx = lbl.barIndex - startOffset
                    if (localIdx in previewBars.indices) {
                        val x = (localIdx + 0.5f) * stepX
                        val y = priceToY(lbl.price)
                        drawCircle(color = lbl.bgColor, radius = 4f, center = Offset(x, y))
                    }
                }

                // Subpane plots
                if (model.hasSubpane && model.subpanePlots.isNotEmpty()) {
                    drawLine(
                        color = palette.border,
                        start = Offset(0f, priceH + 2f),
                        end = Offset(size.width, priceH + 2f),
                        strokeWidth = 1f
                    )
                    var subMin = Double.POSITIVE_INFINITY
                    var subMax = Double.NEGATIVE_INFINITY
                    model.subpanePlots.forEach { ps ->
                        for (i in previewBars.indices) {
                            val v = ps.values.getOrNull(startOffset + i) ?: Double.NaN
                            if (!v.isNaN()) {
                                if (v < subMin) subMin = v
                                if (v > subMax) subMax = v
                            }
                        }
                    }
                    if (!subMin.isFinite() || !subMax.isFinite() || subMax <= subMin) {
                        subMin = 0.0; subMax = 100.0
                    }
                    fun subToY(v: Double): Float {
                        val frac = ((v - subMin) / (subMax - subMin)).toFloat().coerceIn(0f, 1f)
                        return subTop + subH * (1f - frac)
                    }
                    val zeroY = if (0.0 in subMin..subMax) subToY(0.0) else (subTop + subH)
                    model.subpanePlots.forEach { ps ->
                        val path = Path()
                        var started = false
                        for (i in previewBars.indices) {
                            val v = ps.values.getOrNull(startOffset + i) ?: Double.NaN
                            if (v.isNaN()) {
                                started = false
                                continue
                            }
                            val x = (i + 0.5f) * stepX
                            val y = subToY(v)
                            if (ps.style == PinePlotStyle.HISTOGRAM) {
                                val top = min(y, zeroY)
                                val h = abs(zeroY - y).coerceAtLeast(1.5f)
                                val col = ps.colors?.getOrNull(startOffset + i) ?: ps.defaultColor
                                drawRect(col, topLeft = Offset(x - stepX * 0.3f, top), size = Size((stepX * 0.6f).coerceAtLeast(2f), h))
                            } else {
                                if (!started) {
                                    path.moveTo(x, y)
                                    started = true
                                } else {
                                    path.lineTo(x, y)
                                }
                            }
                        }
                        if (ps.style != PinePlotStyle.HISTOGRAM) {
                            drawPath(path, color = ps.defaultColor, style = Stroke(width = 1.8f))
                        }
                    }
                }
            }
        }

        // Quick Live Inputs tweaker strip
        val quickNumericInputs = inputDefs.filter { it.type is PineInputType.IntInput || it.type is PineInputType.FloatInput }.take(4)
        if (quickNumericInputs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.pineEditorLivePreviewInputsLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                quickNumericInputs.forEach { def ->
                    val raw = overrides[def.key] ?: def.defaultValue
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(def.title, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontSize = 10.sp)
                        when (val t = def.type) {
                            is PineInputType.IntInput -> {
                                val v = raw.toIntOrNull() ?: def.defaultValue.toIntOrNull() ?: 14
                                Text(
                                    "-",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .testTag("pine_preview_dec_${def.key}")
                                        .clickable { onUpdateOverride(def.key, (v - t.step).coerceIn(t.min, t.max).toString()) }
                                        .padding(horizontal = 4.dp)
                                )
                                Text(v.toString(), style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    "+",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .testTag("pine_preview_inc_${def.key}")
                                        .clickable { onUpdateOverride(def.key, (v + t.step).coerceIn(t.min, t.max).toString()) }
                                        .padding(horizontal = 4.dp)
                                )
                            }
                            is PineInputType.FloatInput -> {
                                val v = raw.toDoubleOrNull() ?: def.defaultValue.toDoubleOrNull() ?: 2.0
                                Text(
                                    "-",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .testTag("pine_preview_dec_${def.key}")
                                        .clickable { onUpdateOverride(def.key, String.format(Locale.US, "%.2f", (v - t.step).coerceIn(t.min, t.max))) }
                                        .padding(horizontal = 4.dp)
                                )
                                Text(String.format(Locale.US, "%.2f", v), style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    "+",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .testTag("pine_preview_inc_${def.key}")
                                        .clickable { onUpdateOverride(def.key, String.format(Locale.US, "%.2f", (v + t.step).coerceIn(t.min, t.max))) }
                                        .padding(horizontal = 4.dp)
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PineStrategyTesterPanel(
    summary: StrategyBacktestSummary?,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    Column(
        modifier = modifier
            .testTag("pine_strategy_summary_card")
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (summary == null) {
            Text(strings.pineStrategyEmptyMsg, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            return
        }

        val pnlSign = if (summary.netProfit >= 0) "+" else ""
        val pnlColor = if (summary.netProfit >= 0) BullGreen else BearRed

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StrategyMetricTile(
                label = strings.pineStrategyNetProfit,
                value = "$pnlSign$${String.format(Locale.US, "%.2f", summary.netProfit)} ($pnlSign${String.format(Locale.US, "%.1f", summary.netProfitPct)}%)",
                valueColor = pnlColor,
                modifier = Modifier.weight(1f)
            )
            StrategyMetricTile(
                label = strings.pineStrategyWinRate,
                value = "${String.format(Locale.US, "%.1f", summary.winRatePct)}% (${summary.winningTrades}/${summary.totalTrades})",
                valueColor = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StrategyMetricTile(
                label = strings.pineStrategyProfitFactor,
                value = String.format(Locale.US, "%.2f", summary.profitFactor),
                valueColor = palette.accent,
                modifier = Modifier.weight(1f)
            )
            StrategyMetricTile(
                label = strings.pineStrategyMaxDrawdown,
                value = "${String.format(Locale.US, "%.2f", summary.maxDrawdownPct)}%",
                valueColor = palette.warning,
                modifier = Modifier.weight(1f)
            )
            StrategyMetricTile(
                label = strings.pineStrategyTotalTrades,
                value = summary.totalTrades.toString(),
                valueColor = palette.textPrimary,
                modifier = Modifier.weight(0.75f)
            )
        }

        Text(
            text = strings.pineStrategyTradesLogTitle,
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
            fontWeight = FontWeight.Bold
        )
        if (summary.trades.isEmpty()) {
            Text(strings.pineStrategyEmptyMsg, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        } else {
            summary.trades.asReversed().take(24).forEach { tr ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${if (tr.isEntry) "ENTRY" else "EXIT"} • ${tr.direction} • ${tr.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tr.direction == "LONG") BullGreen else BearRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bar #${tr.barIndex} @ ${String.format(Locale.US, "%.2f", tr.price)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (!tr.isEntry) {
                        val tSign = if (tr.pnlUsd >= 0) "+" else ""
                        Text(
                            text = "$tSign$${String.format(Locale.US, "%.2f", tr.pnlUsd)} ($tSign${String.format(Locale.US, "%.1f", tr.pnlPct)}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tr.pnlUsd >= 0) BullGreen else BearRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrategyMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontSize = 10.sp)
        Text(value, style = MaterialTheme.typography.labelMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

private fun buildFallbackPreviewCandles(count: Int): List<Candle> {
    val startMs = 1_700_000_000_000L
    val out = ArrayList<Candle>(count)
    var price = 42_000.0
    for (i in 0 until count) {
        val wave = sin(i * 0.24) * 280.0 + cos(i * 0.09) * 180.0
        val open = price
        val close = (42_000.0 + i * 25.0 + wave).coerceAtLeast(1000.0)
        val high = max(open, close) + 110.0 + abs(sin(i * 0.5)) * 75.0
        val low = min(open, close) - 110.0 - abs(cos(i * 0.4)) * 75.0
        val vol = 900.0 + abs(sin(i * 0.35)) * 1800.0
        out.add(Candle(startMs + i * 300_000L, open, high, low, close, vol, isConfirmed = true))
        price = close
    }
    return out
}

@Composable
private fun PineInputsSheetView(
    script: PineScriptEntity,
    inputs: List<PineInputDef>,
    activeModel: IndicatorRenderModel? = null,
    onToggleActive: () -> Unit,
    onUpdateInput: (String, String) -> Unit,
    onUpdatePlotStyle: (plotIndex: Int, colorHex: Long?, width: Int?, visible: Boolean?) -> Unit = { idx, colorHex, width, visible ->
        if (colorHex != null) {
            onUpdateInput(PlotStyleOverrides.colorKey(idx), String.format("#%08X", colorHex))
        }
        if (width != null) {
            onUpdateInput(PlotStyleOverrides.widthKey(idx), width.toString())
        }
        if (visible != null) {
            onUpdateInput(PlotStyleOverrides.visibleKey(idx), visible.toString())
        }
    },
    onReset: () -> Unit,
    onOpenCodeEditor: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val overrides = remember(script.inputOverridesJson) {
        if (script.inputOverridesJson.isBlank() || script.inputOverridesJson == "{}") {
            emptyMap()
        } else {
            runCatching {
                val obj = JSONObject(script.inputOverridesJson)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.optString(k))
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }

    val grouped = remember(inputs) { inputs.groupBy { it.group } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Column {
                    Text(strings.pineInputsTitle, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                    Text(script.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
                }
            }
            if (onOpenCodeEditor != null) {
                OutlinedButton(onClick = onOpenCodeEditor, modifier = Modifier.padding(end = 6.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.pineHubEditOption, color = palette.accent, style = MaterialTheme.typography.labelSmall)
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_pine_studio_button")) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Column(modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.activeOnChart, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Default.RestartAlt, contentDescription = strings.resetInputs, tint = palette.textSecondary)
                    }
                    Switch(
                        checked = script.isActive,
                        onCheckedChange = { onToggleActive() },
                        colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.border)
            Spacer(Modifier.height(10.dp))

            val allPlots = remember(activeModel) {
                activeModel?.let { it.overlayPlots + it.subpanePlots } ?: emptyList()
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeModel?.strategySummary?.let { summary ->
                    item(key = "strategy_summary") {
                        PineStrategyTesterPanel(
                            summary = summary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (inputs.isEmpty() && allPlots.isEmpty() && activeModel?.strategySummary == null) {
                    item(key = "empty_inputs") {
                        Text(
                            text = strings.noDiagnostics,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                } else {
                    grouped.forEach { (groupName, groupInputs) ->
                        item(key = "grp_hdr_$groupName") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .background(palette.surface)
                                    .border(1.dp, palette.border, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    groupName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        items(
                            items = groupInputs,
                            key = { def -> "inp_${def.key}" }
                        ) { def ->
                            val currentVal = overrides[def.key] ?: def.defaultValue
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .border(1.dp, palette.border.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                PineInputRow(
                                    def = def,
                                    value = currentVal,
                                    onChange = { onUpdateInput(def.key, it) }
                                )
                            }
                        }
                    }

                    if (allPlots.isNotEmpty()) {
                        item(key = "plot_styles_hdr") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("pine_plot_styles_section")
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .background(palette.surface)
                                    .border(1.dp, palette.border, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = strings.pinePlotStylesTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        items(
                            count = allPlots.size,
                            key = { plotIdx -> "plot_style_${plotIdx}_${allPlots[plotIdx].id}" }
                        ) { plotIdx ->
                            val plot = allPlots[plotIdx]
                            val curColor = overrides[PlotStyleOverrides.colorKey(plotIdx)]?.let {
                                PlotStyleOverrides.parseColorLong(it)
                            } ?: (plot.defaultColor.toArgb().toLong() and 0xFFFFFFFFL)
                            val curWidth = overrides[PlotStyleOverrides.widthKey(plotIdx)]?.toIntOrNull()?.coerceIn(1, 6)
                                ?: plot.lineWidth
                            val curVisible = overrides[PlotStyleOverrides.visibleKey(plotIdx)]?.let {
                                it.equals("true", ignoreCase = true)
                            } ?: plot.visible

                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = plot.title.ifBlank { "Plot ${plotIdx + 1}" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = curVisible,
                                        onCheckedChange = { vis -> onUpdatePlotStyle(plotIdx, null, null, vis) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.onAccent,
                                            checkedTrackColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("pine_plot_visible_$plotIdx")
                                    )
                                }
                                ColorSwatchesWithManualPicker(
                                    swatches = DrawingColors.palette,
                                    selectedHex = curColor,
                                    testTagPrefix = "pine_plot_color_$plotIdx",
                                    swatchTagPrefix = "pine_plot_color_${plotIdx}",
                                    swatchSize = 22.dp,
                                    onColorSelected = { hex -> onUpdatePlotStyle(plotIdx, hex, null, null) }
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.pinePlotWidthLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                    listOf(1, 2, 3, 4).forEach { w ->
                                        val sel = curWidth == w
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .testTag("pine_plot_width_${plotIdx}_$w")
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (sel) palette.accentDim else palette.bgVoid)
                                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                                .clickable { onUpdatePlotStyle(plotIdx, null, w, null) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("${w}px", style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textPrimary)
                                        }
                                    }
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
private fun PineInputRow(
    def: PineInputDef,
    value: String,
    onChange: (String) -> Unit
) {
    val palette = LocalDegenColors.current
    when (val t = def.type) {
        PineInputType.BoolInput -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(def.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                Switch(
                    checked = value.equals("true", ignoreCase = true),
                    onCheckedChange = { onChange(if (it) "true" else "false") },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                )
            }
        }
        is PineInputType.IntInput -> {
            val intVal = value.toIntOrNull() ?: def.defaultValue.toIntOrNull() ?: 0
            val coarseStep = t.step * 10
            val showCoarse = (t.max - t.min) >= coarseStep
            var isEditingText by remember(def.key) { mutableStateOf(false) }
            var draftText by remember(def.key, value) { mutableStateOf(intVal.toString()) }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(def.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (showCoarse) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("pine_input_coarse_dec_${def.key}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable { onChange((intVal - coarseStep).coerceIn(t.min, t.max).toString()) }
                                    .padding(horizontal = 7.dp, vertical = 6.dp)
                            ) {
                                Text("-${coarseStep}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_dec_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable { onChange((intVal - t.step).coerceIn(t.min, t.max).toString()) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("-", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_val_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accentDim)
                                .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .clickable {
                                    draftText = intVal.toString()
                                    isEditingText = !isEditingText
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(intVal.toString(), style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_inc_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable { onChange((intVal + t.step).coerceIn(t.min, t.max).toString()) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        if (showCoarse) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("pine_input_coarse_inc_${def.key}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable { onChange((intVal + coarseStep).coerceIn(t.min, t.max).toString()) }
                                    .padding(horizontal = 7.dp, vertical = 6.dp)
                            ) {
                                Text("+${coarseStep}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (isEditingText) {
                    val strings = LocalStrings.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = { Text("${strings.pineEditValueHint} (${t.min}..${t.max})", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pine_input_edit_field_${def.key}")
                        )
                        Button(
                            onClick = {
                                draftText.trim().toIntOrNull()?.let { parsed ->
                                    onChange(parsed.coerceIn(t.min, t.max).toString())
                                }
                                isEditingText = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.testTag("pine_input_edit_apply_${def.key}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Apply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        is PineInputType.FloatInput -> {
            val fVal = value.toDoubleOrNull() ?: def.defaultValue.toDoubleOrNull() ?: 0.0
            val coarseStep = t.step * 5.0
            val showCoarse = (t.max - t.min) >= coarseStep * 2.0
            var isEditingText by remember(def.key) { mutableStateOf(false) }
            var draftText by remember(def.key, value) { mutableStateOf(String.format(Locale.US, "%.2f", fVal)) }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(def.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (showCoarse) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("pine_input_coarse_dec_${def.key}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable {
                                        val next = (fVal - coarseStep).coerceIn(t.min, t.max)
                                        onChange(String.format(Locale.US, "%.2f", next))
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text("-5x", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_dec_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable {
                                    val next = (fVal - t.step).coerceIn(t.min, t.max)
                                    onChange(String.format(Locale.US, "%.2f", next))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("-", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_val_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accentDim)
                                .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .clickable {
                                    draftText = String.format(Locale.US, "%.2f", fVal)
                                    isEditingText = !isEditingText
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(String.format(Locale.US, "%.2f", fVal), style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pine_input_inc_${def.key}")
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .clickable {
                                    val next = (fVal + t.step).coerceIn(t.min, t.max)
                                    onChange(String.format(Locale.US, "%.2f", next))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        if (showCoarse) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("pine_input_coarse_inc_${def.key}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                    .clickable {
                                        val next = (fVal + coarseStep).coerceIn(t.min, t.max)
                                        onChange(String.format(Locale.US, "%.2f", next))
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text("+5x", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (isEditingText) {
                    val strings = LocalStrings.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = { Text(strings.pineEditValueHint, style = MaterialTheme.typography.labelSmall) },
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
                                .testTag("pine_input_edit_field_${def.key}")
                        )
                        Button(
                            onClick = {
                                draftText.trim().replace(',', '.').toDoubleOrNull()?.let { parsed ->
                                    onChange(String.format(Locale.US, "%.2f", parsed.coerceIn(t.min, t.max)))
                                }
                                isEditingText = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.testTag("pine_input_edit_apply_${def.key}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Apply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        is PineInputType.StringOptionsInput -> {
            var expanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(def.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                Box {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(value, color = palette.accent)
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = palette.surface
                    ) {
                        t.options.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt, color = palette.textPrimary) },
                                onClick = {
                                    onChange(opt)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
        PineInputType.StringTextInput -> {
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                label = { Text(def.title, style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        PineInputType.ColorInput -> {
            PineColorInputRow(
                def = def,
                value = value,
                onChange = onChange
            )
        }
    }
}

private val PINE_COLOR_SWATCHES: List<Long> = listOf(
    0xFF2196F3L, 0xFF2962FFL, 0xFF4CAF50L, 0xFF00E676L,
    0xFFFF5252L, 0xFFF44336L, 0xFFFFEB3BL, 0xFFFF9800L,
    0xFF9C27B0L, 0xFF00BCD4L, 0xFF487A63L, 0xFF8B5256L,
    0xFFEEF2F4L, 0xFFFFFFFFL, 0xFF78909CL, 0xFF000000L
)

@Composable
private fun PineColorInputRow(
    def: PineInputDef,
    value: String,
    onChange: (String) -> Unit
) {
    val palette = LocalDegenColors.current
    var expanded by remember(def.key) { mutableStateOf(false) }
    val currentArgb = remember(value, def.defaultValue) {
        PlotStyleOverrides.parseColorLong(value)
            ?: PlotStyleOverrides.parseColorLong(def.defaultValue)
            ?: 0xFF2196F3L
    }
    val currentAlphaInt = ((currentArgb ushr 24) and 0xFFL).toInt().coerceIn(0, 255)
    val currentAlphaFraction = currentAlphaInt / 255f
    val currentOpaqueRgb = 0xFF000000L or (currentArgb and 0x00FFFFFFL)
    val hexText = remember(currentArgb) {
        String.format(Locale.US, "#%08X", currentArgb.toInt())
    }
    val opacityPct = (currentAlphaFraction * 100f).toInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = def.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "$hexText · $opacityPct%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.textSecondary
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pine_color_input_${def.key}")
                    .clickable { expanded = !expanded }
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.cardElevated)
                        .border(
                            width = if (expanded) 1.5.dp else 1.dp,
                            color = if (expanded) palette.accent else palette.border,
                            shape = RoundedCornerShape(6.dp)
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = Color.White, size = Size(size.width / 2f, size.height))
                        drawRect(
                            color = Color(0xFF444854),
                            topLeft = Offset(size.width / 2f, 0f),
                            size = Size(size.width / 2f, size.height)
                        )
                        drawRect(color = Color(currentArgb))
                    }
                }
            }
        }
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.cardElevated.copy(alpha = 0.55f))
                    .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorSwatchesWithManualPicker(
                    swatches = PINE_COLOR_SWATCHES,
                    selectedHex = currentOpaqueRgb,
                    testTagPrefix = "pine_color_${def.key}",
                    swatchTagPrefix = "pine_color_swatch_${def.key}",
                    swatchSize = 26.dp,
                    onColorSelected = { picked ->
                        val nextArgb = (currentAlphaInt.toLong() shl 24) or (picked and 0x00FFFFFFL)
                        onChange(String.format(Locale.US, "#%08X", nextArgb.toInt()))
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Alpha $opacityPct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.textSecondary,
                        modifier = Modifier.width(68.dp)
                    )
                    Slider(
                        value = currentAlphaFraction,
                        onValueChange = { nextFrac ->
                            val nextAlpha = (nextFrac.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
                            val nextArgb = (nextAlpha.toLong() shl 24) or (currentArgb and 0x00FFFFFFL)
                            onChange(String.format(Locale.US, "#%08X", nextArgb.toInt()))
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pine_color_alpha_${def.key}")
                    )
                }
            }
        }
    }
}

@Composable
private fun PineValidationBlockedErrorCard(
    errors: List<String>,
    panelTag: String,
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    val isEs = strings.language == AppLanguage.ES

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BearRed.copy(alpha = 0.11f))
            .border(1.dp, BearRed.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(10.dp)
            .testTag(panelTag),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = strings.copilotErrorsTitle,
                tint = BearRed,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.copilotErrorsTitle} (${errors.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = BearRed,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.copilotBlockedApplyMsg,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            OutlinedButton(
                onClick = {
                    val report = errors.joinToString("\n")
                    clipboard.setText(AnnotatedString(report))
                    onNotifyMessage(
                        if (isEs) "Errores copiados (${errors.size})" else "Errors copied (${errors.size})"
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${panelTag}_copy_errors_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = BearRed, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isEs) "Copiar errores" else "Copy errors",
                    style = MaterialTheme.typography.labelSmall,
                    color = BearRed,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 150.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            errors.forEach { err ->
                Text(
                    text = "• $err",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp
                    ),
                    color = palette.textPrimary
                )
            }
        }
    }
}

