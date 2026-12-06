package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PineScriptEntity
import com.example.engine.pine.DiagnosticSeverity
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineInputDef
import com.example.engine.pine.PineInputType
import com.example.engine.pine.PineInterpreter
import com.example.engine.pine.PineV6Snippets
import com.example.engine.pine.PlotStyleOverrides
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.chart.DrawingColors
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.WarnOrange
import org.json.JSONObject
import java.util.Locale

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
    onUpdatePlotStyle: ((PineScriptEntity, Int, Long?, Int?, Boolean?) -> Unit)? = null
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    val initialFlow = when (openMode) {
        PineStudioOpenMode.INPUTS_ONLY -> PineSettingsFlow.INPUTS
        PineStudioOpenMode.SETTINGS_HUB -> PineSettingsFlow.HUB
    }
    var flow by remember(openMode) { mutableStateOf(initialFlow) }
    var wizardName by remember { mutableStateOf("") }
    var wizardCode by remember { mutableStateOf("") }

    val customScripts = remember(scripts) { scripts.filter { !it.isBuiltIn } }
    val selectedScript = scripts.firstOrNull { it.id == selectedScriptId } ?: customScripts.firstOrNull() ?: scripts.firstOrNull()

    BackHandler {
        when (flow) {
            PineSettingsFlow.ADD_STEP_CODE -> flow = PineSettingsFlow.ADD_STEP_NAME
            PineSettingsFlow.ADD_STEP_NAME,
            PineSettingsFlow.EDIT_LIST -> flow = PineSettingsFlow.HUB
            PineSettingsFlow.EDIT_FULLSCREEN -> {
                if (openMode == PineStudioOpenMode.INPUTS_ONLY) {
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
                PineTwoOptionHub(
                    customScriptCount = customScripts.size,
                    onChooseAddNew = {
                        wizardName = ""
                        wizardCode = ""
                        flow = PineSettingsFlow.ADD_STEP_NAME
                    },
                    onChooseEdit = {
                        when {
                            customScripts.size == 1 -> {
                                onSelectScript(customScripts.first().id)
                                flow = PineSettingsFlow.EDIT_FULLSCREEN
                            }
                            else -> {
                                flow = PineSettingsFlow.EDIT_LIST
                            }
                        }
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
                    scriptName = wizardName.trim().ifBlank { "Mi Script Pine" },
                    code = wizardCode,
                    onCodeChange = { wizardCode = it },
                    onBack = { flow = PineSettingsFlow.ADD_STEP_NAME },
                    onSaveAndFinish = {
                        onCreateUserPineScript(wizardName, wizardCode)
                        onDismiss()
                    },
                    onNotifyMessage = onNotifyMessage,
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.EDIT_LIST -> {
                PineEditPickerScreen(
                    scripts = scripts,
                    onSelectToEdit = { script ->
                        onSelectScript(script.id)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onToggleActive = onToggleScriptActive,
                    onDuplicate = { script ->
                        onDuplicateScript(script)
                        flow = PineSettingsFlow.EDIT_FULLSCREEN
                    },
                    onDelete = onDeleteCustomScript,
                    onBack = { flow = PineSettingsFlow.HUB },
                    onDismiss = onDismiss
                )
            }

            PineSettingsFlow.EDIT_FULLSCREEN -> {
                val target = selectedScript ?: scripts.firstOrNull()
                if (target != null) {
                    PineFullscreenEditorScreen(
                        script = target,
                        customScripts = customScripts,
                        onSelectOtherScript = { id -> onSelectScript(id) },
                        onUpdateAndExit = { newTitle, newCode ->
                            onUpdateUserPineAndExit(target, newTitle, newCode)
                            onDismiss()
                        },
                        onDuplicateToCustom = { onDuplicateScript(target) },
                        onNotifyMessage = onNotifyMessage,
                        onBack = {
                            if (customScripts.size > 1) {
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
    customScriptCount: Int,
    onChooseAddNew: () -> Unit,
    onChooseEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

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

            Spacer(Modifier.height(16.dp))

            // Option 2: Editar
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
                    Icon(Icons.Default.Edit, contentDescription = strings.pineHubEditOption, tint = palette.textPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (customScriptCount > 0) "${strings.pineHubEditOption} ($customScriptCount)" else strings.pineHubEditOption,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.pineHubEditOptionSub,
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
    scriptName: String,
    code: String,
    onCodeChange: (String) -> Unit,
    onBack: () -> Unit,
    onSaveAndFinish: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current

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
                Text(strings.pineWizardStep2Title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(scriptName, style = MaterialTheme.typography.labelSmall, color = palette.accent, maxLines = 1)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    if (clip.isBlank()) {
                        onNotifyMessage(strings.pasteEmptyMsg)
                    } else {
                        onCodeChange(clip)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentDim, contentColor = palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
                    .testTag("pine_wizard_paste_btn")
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = strings.pastePineClipboard, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.pastePineClipboard, fontWeight = FontWeight.Bold)
            }

            // Ready-to-use Pine v6 Snippets
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.pineSnippetsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PineV6Snippets.snippets.forEach { snip ->
                        val lbl = if (strings.language == AppLanguage.ES) snip.labelEs else snip.labelEn
                        Box(
                            modifier = Modifier
                                .testTag("pine_wizard_snippet_${snip.id}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { onCodeChange(snip.source) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = onCodeChange,
                placeholder = {
                    Text(
                        strings.pineWizardCodeHint,
                        style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp),
                        color = palette.textMuted
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = palette.textPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("pine_wizard_code_input")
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
                onClick = onSaveAndFinish,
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
    onSelectToEdit: (PineScriptEntity) -> Unit,
    onToggleActive: (PineScriptEntity) -> Unit,
    onDuplicate: (PineScriptEntity) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var searchQuery by remember { mutableStateOf("") }
    var customOnly by remember { mutableStateOf(false) }
    val userScripts = remember(scripts, searchQuery) {
        val q = searchQuery.trim()
        scripts.filter { !it.isBuiltIn && (q.isEmpty() || it.title.contains(q, true)) }
    }
    val builtInScripts = remember(scripts, searchQuery, customOnly) {
        if (customOnly) emptyList()
        else {
            val q = searchQuery.trim()
            scripts.filter { it.isBuiltIn && (q.isEmpty() || it.title.contains(q, true)) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.pineWizardBackBtn, tint = palette.textPrimary)
            }
            Text(
                strings.pineHubEditOption,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                            modifier = Modifier.size(28.dp).testTag("pine_edit_search_clear")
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
            FilterChip(
                selected = customOnly,
                onClick = { customOnly = !customOnly },
                label = { Text(strings.pineFilterCustomOnly, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.accentDim,
                    selectedLabelColor = palette.accent
                ),
                modifier = Modifier.testTag("pine_edit_custom_only_chip")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (userScripts.isNotEmpty()) {
                item {
                    Text(
                        strings.myPineScriptsSection,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                items(userScripts, key = { it.id }) { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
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
                        IconButton(onClick = { onSelectToEdit(script) }) {
                            Icon(Icons.Default.Edit, contentDescription = strings.pineHubEditOption, tint = palette.accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(script.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.bear, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (builtInScripts.isNotEmpty()) {
                item {
                    Text(
                        strings.builtInBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                items(builtInScripts, key = { it.id }) { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .clickable { onDuplicate(script) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(script.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(strings.duplicateScript, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        Icon(Icons.Default.ContentCopy, contentDescription = strings.duplicateScript, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PineFullscreenEditorScreen(
    script: PineScriptEntity,
    customScripts: List<PineScriptEntity>,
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
    var code by remember(script.id) { mutableStateOf(script.sourceCode) }
    val undoStack = remember(script.id) { mutableStateListOf<String>() }
    var showSwitchMenu by remember { mutableStateOf(false) }
    val validator = remember { PineInterpreter() }
    var validationMessage by remember(script.id) { mutableStateOf<String?>(null) }
    var validationHasError by remember(script.id) { mutableStateOf(false) }

    fun pushUndo(prev: String) {
        if (undoStack.lastOrNull() != prev) {
            if (undoStack.size >= 25) undoStack.removeAt(0)
            undoStack.add(prev)
        }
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
            if (customScripts.size > 1) {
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
            IconButton(
                onClick = {
                    if (undoStack.isNotEmpty()) {
                        code = undoStack.removeAt(undoStack.lastIndex)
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
                        code = clip
                    }
                }
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = strings.pastePineClipboard, tint = palette.accent, modifier = Modifier.size(18.dp))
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

        // Snippet chips & Syntax Validate strip for custom scripts
        if (!script.isBuiltIn) {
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
                        .clickable {
                            val res = validator.analyzeOnly(code)
                            val firstErr = res.diagnostics.firstOrNull { it.severity == DiagnosticSeverity.ERROR }
                            if (firstErr == null) {
                                validationHasError = false
                                validationMessage = strings.pineValidateOkMsg
                            } else {
                                validationHasError = true
                                validationMessage = "L${firstErr.line}: ${firstErr.message}"
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(strings.pineValidateBtn, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                }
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
                                code = snip.source
                                validationMessage = null
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                    }
                }
            }
            if (validationMessage != null) {
                Text(
                    text = validationMessage!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (validationHasError) BearRed else BullGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("pine_editor_validation_badge")
                )
            }
        }

        // Fullscreen Monospace Code Field
        OutlinedTextField(
            value = code,
            onValueChange = { next ->
                if (!script.isBuiltIn) {
                    pushUndo(code)
                    code = next
                    validationMessage = null
                }
            },
            readOnly = script.isBuiltIn,
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = palette.textPrimary
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface
            ),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("pine_fullscreen_code_editor")
        )

        // Bottom Primary Button: Actualizar y salir
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(12.dp)
        ) {
            if (!script.isBuiltIn) {
                Button(
                    onClick = { onUpdateAndExit(title, code) },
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
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = strings.duplicateScript, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.duplicateScript, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (inputs.isEmpty() && allPlots.isEmpty()) {
                    Text(
                        text = strings.noDiagnostics,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                } else {
                    grouped.forEach { (groupName, groupInputs) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(groupName, style = MaterialTheme.typography.labelMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                            groupInputs.forEach { def ->
                                val currentVal = overrides[def.key] ?: def.defaultValue
                                PineInputRow(
                                    def = def,
                                    value = currentVal,
                                    onChange = { onUpdateInput(def.key, it) }
                                )
                            }
                        }
                    }

                    if (allPlots.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pine_plot_styles_section")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.pinePlotStylesTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            allPlots.forEachIndexed { plotIdx, plot ->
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
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        DrawingColors.palette.take(8).forEachIndexed { cIdx, hex ->
                                            val sel = curColor == hex
                                            val col = Color(hex)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .testTag("pine_plot_color_${plotIdx}_$cIdx")
                                                    .clip(CircleShape)
                                                    .background(col)
                                                    .border(if (sel) 2.dp else 1.dp, if (sel) palette.textPrimary else palette.border, CircleShape)
                                                    .clickable { onUpdatePlotStyle(plotIdx, hex, null, null) }
                                            ) {
                                                if (sel) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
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
    }
}
