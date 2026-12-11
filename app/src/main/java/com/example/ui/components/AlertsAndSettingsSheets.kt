package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraEnhance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppPrefs
import com.example.data.local.CustomProviderEntity
import com.example.data.network.ProviderCatalog
import com.example.data.repository.AlertDispatcher
import com.example.data.repository.TelegramTestResult
import com.example.data.security.TelegramConfigState
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.MagnetMode
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.SymbolMeta
import com.example.ui.theme.DegenThemePresets
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.ThemePresetSpec
import com.example.ui.theme.WarnOrange
import java.util.Locale

private data class IndicatorAlertTarget(
    val scriptId: String,
    val plotTitle: String,
    val scriptTitle: String,
    val isOverlay: Boolean,
    val latestValue: Double?
)

@Composable
fun AlertsSheet(
    symbolMeta: SymbolMeta,
    lastPrice: Double?,
    webhookUrl: String,
    rules: List<AlertRuleEntity>,
    events: List<AlertEventEntity>,
    indicatorModels: List<IndicatorRenderModel> = emptyList(),
    onAddPriceAlert: (conditionType: String, price: Double) -> Unit,
    onAddIndicatorAlert: (scriptId: String, plotTitle: String, conditionType: String, thresholdValue: Double?) -> Unit = { _, _, _, _ -> },
    onToggleRule: (AlertRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onSaveWebhook: (String) -> Unit,
    onTestWebhook: (String) -> Unit,
    onDismiss: () -> Unit,
    onUpdateRule: (AlertRuleEntity, String, Double?) -> Unit = { _, _, _ -> },
    onClearEvents: () -> Unit = {},
    alertSoundEnabled: Boolean = true,
    alertVibrateEnabled: Boolean = true,
    onSetAlertSound: (Boolean) -> Unit = {},
    onSetAlertVibrate: (Boolean) -> Unit = {},
    onCloneRule: (AlertRuleEntity) -> Unit = {},
    onToggleAllRules: (Boolean) -> Unit = {},
    onClearPausedRules: () -> Unit = {},
    telegramConfig: TelegramConfigState = TelegramConfigState(),
    isTestingTelegram: Boolean = false,
    telegramTestResult: TelegramTestResult? = null,
    onSaveTelegramConfig: (rawToken: String?, rawChatId: String, enabled: Boolean) -> Boolean = { _, _, _ -> false },
    onSetTelegramEnabled: (Boolean) -> Unit = {},
    onClearTelegramConfig: () -> Unit = {},
    onTestTelegramConnection: (draftToken: String?, draftChatId: String?) -> Unit = { _, _ -> }
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val context = LocalContext.current

    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    var alertMode by remember { mutableIntStateOf(0) } // 0 = Price, 1 = Indicator
    var condition by remember { mutableStateOf("PRICE_ABOVE") }
    // Key ONLY by symbol/provider so live WebSocket ticks never wipe user input!
    var targetPriceText by remember(symbolMeta.providerId, symbolMeta.symbol) {
        mutableStateOf(lastPrice?.let { PineTechnicalLib.formatPrice(it, symbolMeta.minTick) } ?: "")
    }
    val indicatorTargets = remember(indicatorModels) {
        val list = mutableListOf<IndicatorAlertTarget>()
        indicatorModels.forEach { m ->
            m.subpanePlots.filter { it.visible }.forEach { p ->
                val cur = p.values.lastOrNull { it.isFinite() }
                list.add(IndicatorAlertTarget(m.scriptId, p.title, m.scriptTitle, isOverlay = false, latestValue = cur))
            }
            m.overlayPlots.filter { it.visible }.forEach { p ->
                val cur = p.values.lastOrNull { it.isFinite() }
                list.add(IndicatorAlertTarget(m.scriptId, p.title, m.scriptTitle, isOverlay = true, latestValue = cur))
            }
        }
        val hasRsi = list.any { it.plotTitle.contains("RSI", ignoreCase = true) }
        if (!hasRsi) {
            list.add(
                0,
                IndicatorAlertTarget(
                    scriptId = AlertDispatcher.BUILTIN_RSI_SCRIPT_ID,
                    plotTitle = AlertDispatcher.BUILTIN_RSI_PLOT_TITLE,
                    scriptTitle = "RSI(14)",
                    isOverlay = false,
                    latestValue = null
                )
            )
        }
        list.distinctBy { "${it.scriptId}::${it.plotTitle}" }
    }
    var selectedIndKey by remember(indicatorTargets.size) {
        mutableStateOf(
            indicatorTargets.firstOrNull { it.plotTitle.contains("RSI", ignoreCase = true) }
                ?.let { AlertDispatcher.encodeIndicatorSignal(it.scriptId, it.plotTitle) }
                ?: indicatorTargets.firstOrNull()?.let { AlertDispatcher.encodeIndicatorSignal(it.scriptId, it.plotTitle) }
                ?: AlertDispatcher.encodeIndicatorSignal(AlertDispatcher.BUILTIN_RSI_SCRIPT_ID, AlertDispatcher.BUILTIN_RSI_PLOT_TITLE)
        )
    }
    val selectedIndicator = indicatorTargets.firstOrNull {
        AlertDispatcher.encodeIndicatorSignal(it.scriptId, it.plotTitle) == selectedIndKey
    } ?: indicatorTargets.first()
    var indCondition by remember { mutableStateOf("INDICATOR_ABOVE") }
    var indThresholdText by remember(selectedIndKey) {
        mutableStateOf(
            if (selectedIndicator.plotTitle.contains("RSI", ignoreCase = true)) {
                "70"
            } else {
                selectedIndicator.latestValue?.let { String.format(Locale.US, "%.2f", it) } ?: "0"
            }
        )
    }
    var webhookInput by remember(webhookUrl) { mutableStateOf(webhookUrl) }
    var onlyCurrentSymbol by remember { mutableStateOf(true) }
    var ruleStatusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Paused
    var editingRule by remember { mutableStateOf<AlertRuleEntity?>(null) }

    val scopedRules = remember(rules, onlyCurrentSymbol, symbolMeta.providerId, symbolMeta.symbol) {
        if (!onlyCurrentSymbol) {
            rules
        } else {
            rules.filter {
                it.exchange == symbolMeta.providerId &&
                    it.symbol.equals(symbolMeta.symbol, ignoreCase = true)
            }
        }
    }
    val displayedRules = remember(scopedRules, ruleStatusFilter) {
        when (ruleStatusFilter) {
            1 -> scopedRules.filter { it.enabled }
            2 -> scopedRules.filter { !it.enabled }
            else -> scopedRules
        }
    }
    val timeFmt = remember { java.text.SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxWidth()) {
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 620.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${strings.alertsTitle} • ${symbolMeta.displayName}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_alerts_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .testTag("alerts_sheet_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "alerts_controls_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (notifGranted) palette.bull else palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (notifGranted) strings.notificationsGranted else strings.enableNotificationsBtn,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                    if (!notifGranted) {
                        OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("OK", color = palette.accent)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Segmented Mode Switcher: Price vs Indicator (RSI, EMA, Custom Pine Plots)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(0 to strings.alertModePrice, 1 to "${strings.alertModeIndicator} (RSI / EMA)").forEach { (tabIdx, lbl) ->
                    val sel = alertMode == tabIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (tabIdx == 0) "alert_mode_price_tab" else "alert_mode_indicator_tab")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) palette.accent else Color.Transparent)
                            .clickable { alertMode = tabIdx }
                            .padding(vertical = 7.dp, horizontal = 6.dp)
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) palette.onAccent else palette.textSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            if (alertMode == 0) {
                // Create Price Alert
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "PRICE_ABOVE" to strings.conditionAbove,
                        "PRICE_BELOW" to strings.conditionBelow,
                        "PRICE_CROSS" to strings.alertConditionCross
                    ).forEach { (code, lbl) ->
                        val sel = condition == code
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                .clickable { condition = code }
                                .padding(vertical = 7.dp, horizontal = 4.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetPriceText,
                        onValueChange = { targetPriceText = it },
                        label = { Text(strings.targetPrice, style = MaterialTheme.typography.labelSmall) },
                        trailingIcon = {
                            if (targetPriceText.isNotEmpty()) {
                                IconButton(onClick = { targetPriceText = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("alert_price_input")
                    )
                    if (lastPrice != null) {
                        OutlinedButton(
                            onClick = {
                                targetPriceText = PineTechnicalLib.formatPrice(lastPrice, symbolMeta.minTick)
                            },
                            modifier = Modifier.testTag("fill_live_alert_price_button")
                        ) {
                            Text(strings.useLivePrice, style = MaterialTheme.typography.labelSmall, color = InfoBlue)
                        }
                    }
                    Button(
                        onClick = {
                            val p = targetPriceText.replace(',', '.').toDoubleOrNull()
                            if (p != null && p > 0.0) {
                                onAddPriceAlert(condition, p)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.testTag("add_alert_button")
                    ) {
                        Icon(Icons.Default.AddAlert, contentDescription = strings.addPriceAlert, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.add, fontWeight = FontWeight.Bold)
                    }
                }

                if (lastPrice != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "-2%" to -0.02,
                            "-1%" to -0.01,
                            "-0.5%" to -0.005,
                            "+0.5%" to 0.005,
                            "+1%" to 0.01,
                            "+2%" to 0.02
                        ).forEach { (label, pct) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .testTag("alert_pct_chip_$label")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.card)
                                    .border(
                                        1.dp,
                                        if (pct >= 0) palette.bull.copy(alpha = 0.45f) else palette.bear.copy(alpha = 0.45f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        val target = lastPrice * (1.0 + pct)
                                        targetPriceText = PineTechnicalLib.formatPrice(target, symbolMeta.minTick)
                                        condition = if (pct >= 0.0) "PRICE_ABOVE" else "PRICE_BELOW"
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pct >= 0) palette.bull else palette.bear,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Create Indicator Alert (RSI, EMA, MACD, Custom Pine Scripts)
                Text(strings.alertSelectIndicator, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    indicatorTargets.forEach { target ->
                        val key = AlertDispatcher.encodeIndicatorSignal(target.scriptId, target.plotTitle)
                        val sel = key == selectedIndKey
                        val liveStr = target.latestValue?.let { String.format(Locale.US, " %.2f", it) } ?: ""
                        Box(
                            modifier = Modifier
                                .testTag("ind_alert_target_${target.plotTitle}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedIndKey = key
                                    if (!target.isOverlay && AlertDispatcher.isPriceCrossIndicatorCondition(indCondition)) {
                                        indCondition = "INDICATOR_ABOVE"
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${target.plotTitle}$liveStr",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) palette.accent else palette.textPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                val condChoices = buildList {
                    add("INDICATOR_ABOVE" to strings.conditionAbove)
                    add("INDICATOR_BELOW" to strings.conditionBelow)
                    add("INDICATOR_CROSS" to strings.alertConditionCross)
                    if (selectedIndicator.isOverlay) {
                        add("PRICE_CROSS_IND_ABOVE" to strings.alertPriceCrossIndAbove)
                        add("PRICE_CROSS_IND_BELOW" to strings.alertPriceCrossIndBelow)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    condChoices.forEach { (code, lbl) ->
                        val sel = indCondition == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                .clickable { indCondition = code }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                val needsLevel = !AlertDispatcher.isPriceCrossIndicatorCondition(indCondition)
                if (needsLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = indThresholdText,
                            onValueChange = { indThresholdText = it },
                            label = { Text(strings.alertTargetValue, style = MaterialTheme.typography.labelSmall) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("indicator_alert_threshold_input")
                        )
                        if (selectedIndicator.latestValue != null) {
                            OutlinedButton(
                                onClick = {
                                    indThresholdText = String.format(Locale.US, "%.2f", selectedIndicator.latestValue)
                                }
                            ) {
                                Text(strings.useLivePrice, style = MaterialTheme.typography.labelSmall, color = InfoBlue)
                            }
                        }
                        Button(
                            onClick = {
                                val thresh = indThresholdText.replace(',', '.').toDoubleOrNull() ?: return@Button
                                onAddIndicatorAlert(
                                    selectedIndicator.scriptId,
                                    selectedIndicator.plotTitle,
                                    indCondition,
                                    thresh
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.testTag("add_indicator_alert_button")
                        ) {
                            Icon(Icons.Default.AddAlert, contentDescription = strings.alertCreateBtn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.add, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (selectedIndicator.plotTitle.contains("RSI", ignoreCase = true)) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(strings.alertRsiOverbought, "70", "INDICATOR_ABOVE"),
                                Triple(strings.alertRsiMidline, "50", "INDICATOR_CROSS"),
                                Triple(strings.alertRsiOversold, "30", "INDICATOR_BELOW")
                            ).forEach { (label, valStr, presetCond) ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rsi_preset_$valStr")
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.card)
                                        .border(1.dp, InfoBlue.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            indThresholdText = valStr
                                            indCondition = presetCond
                                        }
                                        .padding(vertical = 5.dp, horizontal = 4.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = InfoBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.alertNoOverlayPriceCrossHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddIndicatorAlert(
                                    selectedIndicator.scriptId,
                                    selectedIndicator.plotTitle,
                                    indCondition,
                                    null
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.testTag("add_indicator_alert_button")
                        ) {
                            Icon(Icons.Default.AddAlert, contentDescription = strings.alertCreateBtn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.add, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Webhook URL
            val webhookValidation = if (webhookInput.isBlank()) {
                com.example.data.security.UrlSecurityValidator.ValidationResult(true)
            } else {
                com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(webhookInput)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = webhookInput,
                    onValueChange = { next ->
                        webhookInput = next
                        val trimmed = next.trim()
                        if (trimmed.isEmpty() || com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(trimmed).isValid) {
                            onSaveWebhook(trimmed)
                        }
                    },
                    label = { Text(strings.webhookUrlLabel, style = MaterialTheme.typography.labelSmall) },
                    isError = webhookInput.isNotBlank() && !webhookValidation.isValid,
                    supportingText = if (webhookInput.isNotBlank() && !webhookValidation.isValid) {
                        { Text(webhookValidation.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    trailingIcon = {
                        if (webhookInput.isNotEmpty()) {
                            IconButton(onClick = {
                                webhookInput = ""
                                onSaveWebhook("")
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = InfoBlue,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("webhook_url_input")
                )
                OutlinedButton(
                    onClick = { onTestWebhook(webhookInput) },
                    modifier = Modifier.testTag("test_webhook_button")
                ) {
                    Text(strings.testWebhook, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
            }

            Spacer(Modifier.height(6.dp))
            SettingsToggleRow(strings.alertSoundLabel, null, alertSoundEnabled, onSetAlertSound)
            Spacer(Modifier.height(6.dp))
            SettingsToggleRow(strings.alertVibrateLabel, null, alertVibrateEnabled, onSetAlertVibrate)

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = onlyCurrentSymbol,
                    onClick = { onlyCurrentSymbol = true },
                    label = { Text("${strings.currentMarketAlerts} (${symbolMeta.displayName})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentDim,
                        selectedLabelColor = palette.accent
                    )
                )
                FilterChip(
                    selected = !onlyCurrentSymbol,
                    onClick = { onlyCurrentSymbol = false },
                    label = { Text("${strings.allMarketsAlerts} (${rules.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentDim,
                        selectedLabelColor = palette.accent
                    )
                )
            }

            if (rules.isNotEmpty()) {
                val activeCount = scopedRules.count { it.enabled }
                val pausedCount = scopedRules.count { !it.enabled }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        0 to "${strings.alertsStatusAll} (${scopedRules.size})",
                        1 to "${strings.alertsStatusActive} ($activeCount)",
                        2 to "${strings.alertsStatusPaused} ($pausedCount)"
                    ).forEach { (idx, lbl) ->
                        val tag = when (idx) {
                            1 -> "alerts_status_ACTIVE"
                            2 -> "alerts_status_PAUSED"
                            else -> "alerts_status_ALL"
                        }
                        FilterChip(
                            selected = ruleStatusFilter == idx,
                            onClick = { ruleStatusFilter = idx },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentDim,
                                selectedLabelColor = palette.accent
                            ),
                            modifier = Modifier.testTag(tag)
                        )
                    }
                    val anyActiveTotal = rules.any { it.enabled }
                    OutlinedButton(
                        onClick = { onToggleAllRules(!anyActiveTotal) },
                        modifier = Modifier.testTag("alerts_toggle_all_button")
                    ) {
                        Text(
                            text = if (anyActiveTotal) strings.alertsPauseAllBtn else strings.alertsEnableAllBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                    if (rules.any { !it.enabled }) {
                        TextButton(
                            onClick = onClearPausedRules,
                            modifier = Modifier.testTag("alerts_clear_paused_button")
                        ) {
                            Text(strings.alertsClearPausedBtn, style = MaterialTheme.typography.labelSmall, color = palette.bear)
                        }
                    }
                }
            }

                        HorizontalDivider(color = palette.border)
                    }
                }
                item(key = "telegram_integration_item") {
                    TelegramIntegrationCard(
                        config = telegramConfig,
                        isTesting = isTestingTelegram,
                        testResult = telegramTestResult,
                        onSaveConfig = onSaveTelegramConfig,
                        onSetEnabled = onSetTelegramEnabled,
                        onClearConfig = onClearTelegramConfig,
                        onTestConnection = onTestTelegramConnection
                    )
                }
                items(displayedRules, key = { "rule_${it.id}" }) { r ->
                    val isInd = AlertDispatcher.isIndicatorCondition(r.conditionType)
                    val isDraw = AlertDispatcher.isDrawingCondition(r.conditionType)
                    val (_, plotTitle) = AlertDispatcher.parseIndicatorSignal(r.signalName)
                    val drawSpec = if (isDraw) AlertDispatcher.parseDrawingSignal(r.signalName) else null
                    val condLabel = when (r.conditionType) {
                        "PRICE_ABOVE", "INDICATOR_ABOVE", "DRAWING_ABOVE" -> strings.conditionAbove
                        "PRICE_BELOW", "INDICATOR_BELOW", "DRAWING_BELOW" -> strings.conditionBelow
                        "PRICE_CROSS", "INDICATOR_CROSS" -> strings.alertConditionCross
                        "DRAWING_CROSS" -> strings.alertDrawingCross
                        "PRICE_CROSS_IND_ABOVE" -> strings.alertPriceCrossIndAbove
                        "PRICE_CROSS_IND_BELOW" -> strings.alertPriceCrossIndBelow
                        else -> r.conditionType
                    }
                    val targetDesc = when {
                        isDraw && drawSpec != null -> {
                            val toolLbl = drawingToolUiMeta(DrawingToolType.fromName(drawSpec.toolType), strings).label
                            val p1Fmt = String.format(Locale.US, "%.2f", drawSpec.price1)
                            val p2Fmt = String.format(Locale.US, "%.2f", drawSpec.price2)
                            if (drawSpec.price2 != drawSpec.price1) "$toolLbl · $p1Fmt → $p2Fmt" else "$toolLbl · $p1Fmt"
                        }
                        isInd -> {
                            if (AlertDispatcher.isPriceCrossIndicatorCondition(r.conditionType)) {
                                "$plotTitle · $condLabel"
                            } else {
                                "$plotTitle · $condLabel ${r.thresholdPrice?.let { String.format(Locale.US, "%.2f", it) } ?: ""}"
                            }
                        }
                        else -> "${r.thresholdPrice ?: r.signalName}"
                    }
                    val statusText = when {
                        r.enabled -> strings.alertStatusActiveBadge
                        r.lastTriggeredAtMs != null -> strings.alertStatusTriggeredBadge
                        else -> strings.alertStatusPausedBadge
                    }
                    val statusColor = when {
                        r.enabled -> palette.bull
                        r.lastTriggeredAtMs != null -> WarnOrange
                        else -> palette.textMuted
                    }
                    val badgeBg = when {
                        isDraw -> palette.accent.copy(alpha = 0.2f)
                        isInd -> InfoBlue.copy(alpha = 0.2f)
                        else -> WarnOrange.copy(alpha = 0.2f)
                    }
                    val badgeFg = when {
                        isDraw -> palette.accent
                        isInd -> InfoBlue
                        else -> WarnOrange
                    }
                    val badgeText = when {
                        isDraw -> strings.alertDrawingBadge
                        isInd -> strings.alertIndicatorBadge
                        else -> strings.alertPriceBadge
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alert_rule_row_${r.id}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeFg,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(statusColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("${r.symbol} • $condLabel", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            }
                            val trigNote = r.lastTriggeredAtMs?.let { " · ${timeFmt.format(java.util.Date(it))}" } ?: ""
                            Text("$targetDesc$trigNote", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        }
                        if (!isDraw && r.thresholdPrice != null) {
                            IconButton(
                                onClick = { editingRule = r },
                                modifier = Modifier.size(34.dp).testTag("edit_alert_${r.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = strings.editAlertTitle, tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                            }
                        }
                        IconButton(
                            onClick = { onCloneRule(r) },
                            modifier = Modifier.size(34.dp).testTag("clone_alert_${r.id}")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.alertCloneDesc, tint = InfoBlue, modifier = Modifier.size(16.dp))
                        }
                        Switch(
                            checked = r.enabled,
                            onCheckedChange = { onToggleRule(r) },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                        )
                        IconButton(
                            onClick = { onDeleteRule(r.id) },
                            modifier = Modifier.size(34.dp).testTag("delete_alert_${r.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete alert", tint = palette.bear, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.alertHistory, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        if (events.isNotEmpty()) {
                            TextButton(
                                onClick = onClearEvents,
                                modifier = Modifier.testTag("clear_alert_events_button")
                            ) {
                                Text(strings.clearAlertHistory, style = MaterialTheme.typography.labelSmall, color = palette.bear)
                            }
                        }
                    }
                }
                if (events.isEmpty()) {
                    item {
                        Text(strings.noAlertsYet, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                } else {
                    items(events, key = { "ev_${it.id}" }) { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.bgVoid)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ev.symbol} • ${ev.title}", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                Text(ev.message, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            if (ev.webhookStatus != "NONE") {
                                Text(ev.webhookStatus, style = MaterialTheme.typography.labelSmall, color = if (ev.webhookSent) palette.bull else palette.bear)
                            }
                        }
                    }
                }
            }
        }
    }

    editingRule?.let { ruleToEdit ->
        BackHandler { editingRule = null }
        val isIndRule = AlertDispatcher.isIndicatorCondition(ruleToEdit.conditionType)
        var editCond by remember(ruleToEdit.id) { mutableStateOf(ruleToEdit.conditionType) }
        var editPrice by remember(ruleToEdit.id) {
            mutableStateOf(
                ruleToEdit.thresholdPrice?.let {
                    if (isIndRule) String.format(Locale.US, "%.2f", it)
                    else PineTechnicalLib.formatPrice(it, symbolMeta.minTick)
                } ?: ""
            )
        }
        val condOptions = if (isIndRule) {
            listOf(
                "INDICATOR_ABOVE" to strings.conditionAbove,
                "INDICATOR_BELOW" to strings.conditionBelow,
                "INDICATOR_CROSS" to strings.alertConditionCross
            )
        } else {
            listOf(
                "PRICE_ABOVE" to strings.conditionAbove,
                "PRICE_BELOW" to strings.conditionBelow,
                "PRICE_CROSS" to strings.alertConditionCross
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(onClick = { editingRule = null })
                .padding(16.dp)
        ) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alert_edit_inline_card")
                    .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "${strings.editAlertTitle} • ${ruleToEdit.symbol}",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        condOptions.forEach { (code, lbl) ->
                            val sel = editCond == code
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) palette.accentDim else palette.card)
                                    .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { editCond = code }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textSecondary)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editPrice,
                        onValueChange = { editPrice = it },
                        label = { Text(if (isIndRule) strings.alertTargetValue else strings.targetPrice, style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("alert_edit_price_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { editingRule = null }) {
                            Text("✕", color = palette.textSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val p = editPrice.replace(',', '.').toDoubleOrNull()
                                if (p != null && (isIndRule || p > 0.0)) {
                                    onUpdateRule(ruleToEdit, editCond, p)
                                    editingRule = null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.testTag("alert_edit_save_btn")
                        ) {
                            Text(strings.drawSaveCoords, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun SettingsSheet(
    prefs: AppPrefs,
    customProviders: List<CustomProviderEntity>,
    cachedCandleCount: Int,
    configuredConnectionCount: Int,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetFullScreenImmersive: (Boolean) -> Unit,
    onSetPreferPolling: (Boolean) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetShowVolume: (Boolean) -> Unit,
    onSetShowCountdown: (Boolean) -> Unit,
    onSetShowLegendHud: (Boolean) -> Unit,
    onSetCrosshairMagnet: (Boolean) -> Unit,
    onSetCandleColors: (Long, Long) -> Unit,
    onApplyThemePreset: (ThemePresetSpec) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetAccentColor: (Long) -> Unit,
    onSetChartBgColor: (Long) -> Unit,
    onSetProviderHidden: (providerId: String, hidden: Boolean) -> Unit,
    onSetHistoryTargetBars: (Int) -> Unit,
    onOpenBrokersHub: () -> Unit,
    onClearCandleCache: () -> Unit,
    onClearAllDrawings: () -> Unit,
    onDismiss: () -> Unit,
    onExportBackupJson: ((String) -> Unit) -> Unit = {},
    onImportBackupJson: (String) -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    onOpenPineManager: () -> Unit = {},
    onSetShowWatermark: (Boolean) -> Unit = {},
    onResetChartVisualDefaults: () -> Unit = {},
    // Unified Menu Quick Actions
    activeAlertCount: Int = 0,
    activeIndicatorCount: Int = 0,
    isReplayActive: Boolean = false,
    logBadgeCount: Int = 0,
    onOpenAlertsFromMenu: () -> Unit = {},
    onActivateRulerFromMenu: () -> Unit = {},
    onCaptureSnapshotFromMenu: () -> Unit = {},
    onOpenIndicatorsFromMenu: () -> Unit = {},
    onToggleReplayFromMenu: () -> Unit = {},
    onOpenGoToDateFromMenu: () -> Unit = {},
    onOpenLogFromMenu: () -> Unit = {},
    onSetMagnetMode: (MagnetMode) -> Unit = { onSetCrosshairMagnet(it.isEnabled) },
    onToggleMultiChart: (Boolean) -> Unit = {},
    onSetSyncDrawingsBySymbol: (Boolean) -> Unit = {},
    onExportIndicatorTemplatesJson: () -> String = { "[]" },
    onImportIndicatorTemplatesJson: (String) -> Unit = {},
    onExportSymbolDrawingsJson: () -> String = { "[]" },
    onImportSymbolDrawingsJson: (String) -> Unit = {},
    onImportPineScriptText: (String) -> Unit = {},
    // Module 1 (AI Assistant): Gemini API Key state & actions
    hasActiveGeminiKey: Boolean = false,
    geminiKeyMask: String = "",
    onSaveGeminiKey: (String) -> Boolean = { false },
    onDeleteGeminiKey: () -> Unit = {},
    // Telegram Bot API & Chat integration
    telegramConfig: TelegramConfigState = TelegramConfigState(),
    isTestingTelegram: Boolean = false,
    telegramTestResult: TelegramTestResult? = null,
    onSaveTelegramConfig: (rawToken: String?, rawChatId: String, enabled: Boolean) -> Boolean = { _, _, _ -> false },
    onSetTelegramEnabled: (Boolean) -> Unit = {},
    onClearTelegramConfig: () -> Unit = {},
    onTestTelegramConnection: (draftToken: String?, draftChatId: String?) -> Unit = { _, _ -> }
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=General, 1=Chart
    var showProvidersVisibility by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var geminiKeyDraft by remember { mutableStateOf("") }
    var revealGeminiKey by remember { mutableStateOf(false) }

    val allProviders = remember(customProviders) {
        ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 730.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.accentDim)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${strings.navMenu} · ${strings.settingsTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp).testTag("close_settings_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }

            Spacer(Modifier.height(6.dp))

            // Unified Menu Expressive Quick-Tools Grid (2 rows x 4 columns)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MenuQuickTile(
                        icon = Icons.Rounded.NotificationsActive,
                        label = strings.navAlerts,
                        badge = if (activeAlertCount > 0) "$activeAlertCount" else null,
                        highlighted = activeAlertCount > 0,
                        highlightColor = WarnOrange,
                        testTag = "menu_alerts_tile",
                        onClick = onOpenAlertsFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.Straighten,
                        label = strings.menuRulerTile,
                        badge = null,
                        highlighted = false,
                        highlightColor = palette.accent,
                        testTag = "menu_ruler_tile",
                        onClick = onActivateRulerFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.CameraEnhance,
                        label = strings.menuSnapshotTile,
                        badge = null,
                        highlighted = false,
                        highlightColor = palette.accent,
                        testTag = "menu_snapshot_tile",
                        onClick = onCaptureSnapshotFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.AutoGraph,
                        label = strings.menuIndicatorsTile,
                        badge = if (activeIndicatorCount > 0) "$activeIndicatorCount" else null,
                        highlighted = activeIndicatorCount > 0,
                        highlightColor = palette.accent,
                        testTag = "menu_indicators_tile",
                        onClick = onOpenIndicatorsFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MenuQuickTile(
                        icon = Icons.Rounded.HistoryToggleOff,
                        label = strings.navReplay,
                        badge = null,
                        highlighted = isReplayActive,
                        highlightColor = palette.accent,
                        testTag = "menu_replay_tile",
                        onClick = onToggleReplayFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.CalendarMonth,
                        label = strings.menuGoToDateTile,
                        badge = null,
                        highlighted = false,
                        highlightColor = palette.accent,
                        testTag = "menu_go_to_date_tile",
                        onClick = onOpenGoToDateFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.Terminal,
                        label = strings.menuLogTile,
                        badge = if (logBadgeCount > 0) "$logBadgeCount" else null,
                        highlighted = logBadgeCount > 0,
                        highlightColor = InfoBlue,
                        testTag = "menu_log_tile",
                        onClick = onOpenLogFromMenu,
                        modifier = Modifier.weight(1f)
                    )
                    MenuQuickTile(
                        icon = Icons.Rounded.Code,
                        label = strings.menuPineStudioTile,
                        badge = null,
                        highlighted = false,
                        highlightColor = palette.accent,
                        testTag = "menu_pine_studio_tile",
                        onClick = onOpenPineManager,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Compact side-by-side Brokers Hub & Pine Studio cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_brokers_hub_button")
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentDim)
                        .border(1.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        .clickable { onOpenBrokersHub() }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.openBrokersHubTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$configuredConnectionCount/${allProviders.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_pine_manager_from_settings")
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable { onOpenPineManager() }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.pineSettingsCardTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            // Settings sub-tabs (General & Chart)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    0 to strings.settingsTabGeneral,
                    1 to strings.settingsTabChart
                ).forEach { (idx, label) ->
                    val sel = selectedTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_tab_$idx")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) palette.accentDim else palette.card)
                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                            .padding(vertical = 7.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.accent else palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.settingsSearchHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.testTag("settings_search_clear")) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                } else null,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input")
            )

            Spacer(Modifier.height(10.dp))

            val q = searchQuery.trim()
            val showGeneral = q.isNotBlank() || selectedTab == 0
            val showChart = q.isNotBlank() || selectedTab == 1
            fun matches(vararg labels: String): Boolean =
                q.isBlank() || labels.any { it.contains(q, ignoreCase = true) }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var renderedCount = 0
                if (showGeneral) {
                    if (matches(strings.languageSetting, "idioma", "language", "español", "english")) {
                        renderedCount++
                        // Language Switcher
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.languageSetting, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    val selected = prefs.language == lang
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lang_option_${lang.code}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) palette.accentDim else palette.bgVoid)
                                            .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onSetLanguage(lang) }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            lang.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) palette.accent else palette.textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.fullScreenModeLabel, strings.fullScreenModeSub, "fullscreen", "immersive", "pantalla")) {
                        renderedCount++
                        SettingsToggleRow(
                            title = strings.fullScreenModeLabel,
                            subtitle = strings.fullScreenModeSub,
                            checked = prefs.fullScreenImmersive,
                            onCheckedChange = onSetFullScreenImmersive
                        )
                    }

                    if (matches(strings.preferPollingSetting, strings.preferPollingSubtitle, "rest", "polling", "websocket")) {
                        renderedCount++
                        SettingsToggleRow(
                            title = strings.preferPollingSetting,
                            subtitle = strings.preferPollingSubtitle,
                            checked = prefs.preferRestPolling,
                            onCheckedChange = onSetPreferPolling
                        )
                    }

                    if (matches(strings.historyDepthLabel, "history", "historial", "bars", "velas")) {
                        renderedCount++
                        // History Depth Selector (expanded for deep backfill)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.historyDepthLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2000, 5000, 10000, 20000).forEach { depth ->
                                    val sel = prefs.historyTargetBars == depth
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) palette.accentDim else palette.bgVoid)
                                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onSetHistoryTargetBars(depth) }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text("$depth", style = MaterialTheme.typography.labelMedium, color = if (sel) palette.accent else palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.visibleExchangesLabel, strings.visibleExchangesSub, "exchange", "broker")) {
                        renderedCount++
                        // Visible Brokers & Exchanges Toggle Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            val visibleCount = allProviders.count { it.providerId !in prefs.hiddenProviderIds }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_visible_exchanges_section")
                                    .clickable { showProvidersVisibility = !showProvidersVisibility },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.visibleExchangesLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text(
                                        "${strings.visibleExchangesSub} ($visibleCount/${allProviders.size})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (showProvidersVisibility) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.accent
                                )
                            }

                            if (showProvidersVisibility) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = palette.border)
                                Spacer(Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    allProviders.forEach { spec ->
                                        val isVisible = spec.providerId !in prefs.hiddenProviderIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.bgVoid)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = spec.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = isVisible,
                                                onCheckedChange = { checked ->
                                                    onSetProviderHidden(spec.providerId, !checked)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = palette.onAccent,
                                                    checkedTrackColor = palette.accent
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.aiSectionTitle, strings.aiApiKeyLabel, "gemini", "ia", "ai", "api key", "asistente", "assistant")) {
                        renderedCount++
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_gemini_section")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(
                                    1.dp,
                                    if (hasActiveGeminiKey) palette.bull.copy(alpha = 0.45f) else palette.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = strings.aiSectionTitle,
                                        tint = if (hasActiveGeminiKey) palette.accent else palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.aiSectionTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (hasActiveGeminiKey) palette.bull.copy(alpha = 0.16f)
                                            else palette.bgVoid
                                        )
                                        .border(
                                            1.dp,
                                            if (hasActiveGeminiKey) palette.bull.copy(alpha = 0.55f) else palette.border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (hasActiveGeminiKey) strings.aiStatusActive else strings.aiStatusInactive,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasActiveGeminiKey) palette.bull else palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("gemini_status_badge")
                                    )
                                }
                            }

                            if (hasActiveGeminiKey && geminiKeyMask.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${strings.aiApiKeyLabel}: $geminiKeyMask",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = geminiKeyDraft,
                                onValueChange = { geminiKeyDraft = it },
                                label = { Text(strings.aiApiKeyLabel) },
                                placeholder = {
                                    Text(
                                        text = if (hasActiveGeminiKey && geminiKeyMask.isNotBlank()) geminiKeyMask else strings.aiApiKeyPlaceholder,
                                        color = palette.textMuted
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (revealGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { revealGeminiKey = !revealGeminiKey },
                                        modifier = Modifier.testTag("gemini_key_visibility_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (revealGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (revealGeminiKey) strings.aiHideKeyDesc else strings.aiShowKeyDesc,
                                            tint = palette.textSecondary
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.border,
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary,
                                    focusedLabelColor = palette.accent,
                                    unfocusedLabelColor = palette.textSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_api_key_input")
                            )

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (onSaveGeminiKey(geminiKeyDraft)) {
                                            geminiKeyDraft = ""
                                            revealGeminiKey = false
                                        }
                                    },
                                    enabled = geminiKeyDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_gemini_key_button")
                                ) {
                                    Text(strings.aiSaveKeyBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        geminiKeyDraft = ""
                                        revealGeminiKey = false
                                        onDeleteGeminiKey()
                                    },
                                    enabled = hasActiveGeminiKey,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("delete_gemini_key_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = strings.aiDeleteKeyBtn,
                                        tint = if (hasActiveGeminiKey) palette.bear else palette.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.aiDeleteKeyBtn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasActiveGeminiKey) palette.bear else palette.textMuted
                                    )
                                }
                            }
                        }
                    }

                    if (matches(strings.telegramSectionTitle, "telegram", "bot", "token", "chat id", "alerta", "alert")) {
                        renderedCount++
                        TelegramIntegrationCard(
                            config = telegramConfig,
                            isTesting = isTestingTelegram,
                            testResult = telegramTestResult,
                            onSaveConfig = onSaveTelegramConfig,
                            onSetEnabled = onSetTelegramEnabled,
                            onClearConfig = onClearTelegramConfig,
                            onTestConnection = onTestTelegramConnection
                        )
                    }

                    if (matches(strings.cachedBarsStats, strings.clearCacheBtn, "cache", "caché")) {
                        renderedCount++
                        // Cache stats + Clear actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.cachedBarsStats, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Text("$cachedCandleCount", style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onClearCandleCache,
                            modifier = Modifier.fillMaxWidth().testTag("clear_cache_button")
                        ) {
                            Text(strings.clearCacheBtn, color = palette.bear)
                        }
                    }

                    if (matches(strings.clearDrawingsBtn, "draw", "dibujo")) {
                        renderedCount++
                        OutlinedButton(
                            onClick = onClearAllDrawings,
                            modifier = Modifier.fillMaxWidth().testTag("settings_clear_drawings_button")
                        ) {
                            Text(strings.clearDrawingsBtn, color = palette.textSecondary)
                        }
                    }

                    if (matches(strings.backupTitle, strings.backupSub, strings.exportBackupBtn, strings.importBackupBtn, "backup", "json")) {
                        renderedCount++
                        // Local JSON Backup & Restore (Clipboard, zero storage permissions)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.backupTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(3.dp))
                            Text(strings.backupSub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onExportBackupJson { json ->
                                            clipboard.setText(AnnotatedString(json))
                                            onNotifyMessage(strings.backupCopiedMsg)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_backup_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.exportBackupBtn, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.exportBackupBtn, color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                                        if (clip.isBlank()) {
                                            onNotifyMessage(strings.backupInvalidMsg)
                                        } else {
                                            onImportBackupJson(clip)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_backup_button")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = strings.importBackupBtn, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.importBackupBtn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = palette.border)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.collectionsBackupTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val json = onExportIndicatorTemplatesJson()
                                        clipboard.setText(AnnotatedString(json))
                                        onNotifyMessage(strings.backupCopiedMsg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_templates_button")
                                ) {
                                    Text(strings.exportTemplatesBtn, color = palette.textPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                                        if (clip.isBlank()) {
                                            onNotifyMessage(strings.backupInvalidMsg)
                                        } else {
                                            onImportIndicatorTemplatesJson(clip)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_templates_button")
                                ) {
                                    Text(strings.importTemplatesBtn, color = palette.accent, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val json = onExportSymbolDrawingsJson()
                                        clipboard.setText(AnnotatedString(json))
                                        onNotifyMessage(strings.backupCopiedMsg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_symbol_drawings_button")
                                ) {
                                    Text(strings.exportDrawingsSymbolBtn, color = palette.textPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                                        if (clip.isBlank()) {
                                            onNotifyMessage(strings.backupInvalidMsg)
                                        } else {
                                            onImportSymbolDrawingsJson(clip)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_symbol_drawings_button")
                                ) {
                                    Text(strings.importDrawingsSymbolBtn, color = palette.accent, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isBlank()) {
                                        onNotifyMessage(strings.pineImportScriptErrMsg)
                                    } else {
                                        onImportPineScriptText(clip)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_pine_clipboard_button")
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pineImportScriptBtn, color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (matches(strings.aboutLicenseTitle, strings.aboutLicenseBody, "gpl", "license", "licencia")) {
                        renderedCount++
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgVoid)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(strings.aboutLicenseTitle, style = MaterialTheme.typography.labelLarge, color = palette.accent)
                            Spacer(Modifier.height(4.dp))
                            Text(strings.aboutLicenseBody, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }

                    if (matches(strings.creditsTitle, strings.creditsBody, "créditos", "creditos", "inspiración", "inspiracion", "credits", "degenview", "github")) {
                        renderedCount++
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_credits_card")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.bgVoid.copy(alpha = 0.72f))
                                .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.creditsTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings.creditsBody,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                if (showChart) {
                    if (matches(strings.themeModeLabel, strings.darkModeBtn, strings.lightModeBtn, "dark", "light", "oscuro", "claro")) {
                        renderedCount++
                        // Light / Dark Mode Switcher
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.themeModeLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(true to strings.darkModeBtn, false to strings.lightModeBtn).forEach { (darkOpt, label) ->
                                    val sel = prefs.isDarkMode == darkOpt
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_mode_${if (darkOpt) "dark" else "light"}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) palette.accentDim else palette.bgVoid)
                                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onSetDarkMode(darkOpt) }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) palette.accent else palette.textSecondary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.themePresetsLabel, "preset", "tema", "theme", "nord", "tradingview", "amoled", "gold")) {
                        renderedCount++
                        // Theme Presets
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.themePresetsLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DegenThemePresets.presets.forEach { preset ->
                                    val sel = prefs.themePresetId == preset.id
                                    val title = if (strings.language == AppLanguage.ES) preset.labelEs else preset.labelEn
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .testTag("theme_preset_${preset.id}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) palette.accentDim else palette.bgVoid)
                                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onApplyThemePreset(preset) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(Modifier.size(11.dp).clip(CircleShape).background(Color(preset.bgHex)).border(1.dp, palette.border, CircleShape))
                                            Box(Modifier.size(11.dp).clip(CircleShape).background(Color(preset.bullHex)))
                                            Box(Modifier.size(11.dp).clip(CircleShape).background(Color(preset.bearHex)))
                                            Box(Modifier.size(11.dp).clip(CircleShape).background(Color(preset.accentHex)))
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(title, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.accentColorLabel, "accent", "acento", "color")) {
                        renderedCount++
                        // Custom Accent Color Swatches
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.accentColorLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DegenThemePresets.accentSwatches.forEach { hex ->
                                    val sel = prefs.accentColorHex == hex
                                    val c = Color(hex)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.textPrimary else palette.border, CircleShape)
                                            .clickable { onSetAccentColor(hex) }
                                    ) {
                                        if (sel) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (c.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.chartBgColorLabel, "background", "fondo", "color")) {
                        renderedCount++
                        // Custom Chart Background Color Swatches
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.chartBgColorLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            val bgSwatches = DegenThemePresets.chartBgDarkSwatches + DegenThemePresets.chartBgLightSwatches
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bgSwatches.forEachIndexed { idx, hex ->
                                    val sel = prefs.chartBgColorHex == hex
                                    val c = Color(hex)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .testTag("chart_bg_swatch_$idx")
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.accent else palette.border, CircleShape)
                                            .clickable { onSetChartBgColor(hex) }
                                    ) {
                                        if (sel) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (c.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.candleThemeLabel, strings.bullCandleColorLabel, strings.bearCandleColorLabel, "vela", "candle", "bull", "bear")) {
                        renderedCount++
                        // Independent Bull & Bear Candle Color Pickers + Quick Pair Presets
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_candle_theme_card")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(12.dp)
                        ) {
                            Text(strings.candleThemeLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Spacer(Modifier.height(8.dp))

                            Text(strings.bullCandleColorLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Spacer(Modifier.height(5.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DegenThemePresets.bullCandleSwatches.forEachIndexed { idx, hex ->
                                    val sel = prefs.bullCandleColorHex == hex
                                    val c = Color(hex)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .testTag("bull_color_swatch_$idx")
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.textPrimary else palette.border, CircleShape)
                                            .clickable { onSetCandleColors(hex, prefs.bearCandleColorHex) }
                                    ) {
                                        if (sel) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (c.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(strings.bearCandleColorLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Spacer(Modifier.height(5.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DegenThemePresets.bearCandleSwatches.forEachIndexed { idx, hex ->
                                    val sel = prefs.bearCandleColorHex == hex
                                    val c = Color(hex)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .testTag("bear_color_swatch_$idx")
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.textPrimary else palette.border, CircleShape)
                                            .clickable { onSetCandleColors(prefs.bullCandleColorHex, hex) }
                                    ) {
                                        if (sel) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (c.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            val themes = listOf(
                                Triple("Neon", 0xFF00E676L, 0xFFFF3B69L),
                                Triple("TradingView", 0xFF089981L, 0xFFF23645L),
                                Triple("Nord", 0xFF26A69AL, 0xFFEF5350L),
                                Triple("Lime/Blue", 0xFFCCFF00L, 0xFF2962FFL),
                                Triple("Amber/Rose", 0xFFFACC15L, 0xFFE91E63L),
                                Triple("B/W Pro", 0xFF10B981L, 0xFF475569L)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                themes.forEach { (title, bull, bear) ->
                                    val sel = prefs.bullCandleColorHex == bull && prefs.bearCandleColorHex == bear
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) palette.accentDim else palette.bgVoid)
                                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onSetCandleColors(bull, bear) }
                                            .padding(vertical = 7.dp, horizontal = 9.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.size(10.dp).background(Color(bull), RoundedCornerShape(2.dp)))
                                            Box(Modifier.size(10.dp).background(Color(bear), RoundedCornerShape(2.dp)))
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(title, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.accent else palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (matches(strings.showGridLabel, "grid", "cuadrícula")) {
                        renderedCount++
                        SettingsToggleRow(strings.showGridLabel, null, prefs.showGrid, onSetShowGrid)
                    }
                    if (matches(strings.showVolumeLabel, "vol", "volumen")) {
                        renderedCount++
                        SettingsToggleRow(strings.showVolumeLabel, null, prefs.showVolume, onSetShowVolume)
                    }
                    if (matches(strings.showCountdownLabel, "countdown", "cuenta")) {
                        renderedCount++
                        SettingsToggleRow(strings.showCountdownLabel, null, prefs.showCountdown, onSetShowCountdown)
                    }
                    if (matches(strings.showHudLabel, "hud", "ema", "setup")) {
                        renderedCount++
                        SettingsToggleRow(strings.showHudLabel, null, prefs.showLegendHud, onSetShowLegendHud)
                    }
                    if (matches(strings.showWatermarkLabel, "watermark", "marca")) {
                        renderedCount++
                        SettingsToggleRow(
                            title = strings.showWatermarkLabel,
                            subtitle = null,
                            checked = prefs.showWatermark,
                            onCheckedChange = onSetShowWatermark,
                            modifier = Modifier.testTag("settings_watermark_toggle")
                        )
                    }
                    if (matches(strings.crosshairMagnetLabel, strings.magnetModeLabel, "magnet", "imán", "ohlc")) {
                        renderedCount++
                        SettingsToggleRow(strings.crosshairMagnetLabel, null, prefs.crosshairMagnet, onSetCrosshairMagnet)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.magnetModeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    MagnetMode.OFF to strings.magnetOffLabel,
                                    MagnetMode.WEAK to strings.magnetWeakLabel,
                                    MagnetMode.STRONG to strings.magnetStrongLabel
                                ).forEach { (mode, label) ->
                                    val sel = prefs.resolvedMagnetMode == mode
                                    FilterChip(
                                        selected = sel,
                                        onClick = { onSetMagnetMode(mode) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("magnet_mode_${mode.name}")
                                    )
                                }
                            }
                        }
                    }
                    if (matches(strings.multiChartToggleLabel, strings.syncDrawingsBySymbolLabel, "multi", "chart", "sync", "dibujo", "símbolo")) {
                        renderedCount++
                        SettingsToggleRow(
                            title = strings.multiChartToggleLabel,
                            subtitle = null,
                            checked = prefs.multiChartEnabled,
                            onCheckedChange = onToggleMultiChart,
                            modifier = Modifier.testTag("settings_multi_chart_toggle")
                        )
                        SettingsToggleRow(
                            title = strings.syncDrawingsBySymbolLabel,
                            subtitle = strings.syncDrawingsBySymbolSub,
                            checked = prefs.syncDrawingsBySymbol,
                            onCheckedChange = onSetSyncDrawingsBySymbol,
                            modifier = Modifier.testTag("settings_sync_drawings_symbol_toggle")
                        )
                    }
                    if (matches(strings.settingsResetChartDefaults, "reset", "default", "restaurar", "tema", "theme", "gráfico", "chart")) {
                        renderedCount++
                        OutlinedButton(
                            onClick = onResetChartVisualDefaults,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_chart_defaults_btn")
                        ) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.settingsResetChartDefaults, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (renderedCount == 0 && q.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_empty_state")
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.settingsNoMatchesHint, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
        )
    }
}

@Composable
private fun MenuQuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badge: String?,
    highlighted: Boolean,
    highlightColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val bg = if (highlighted) highlightColor.copy(alpha = 0.14f) else palette.card
    val border = if (highlighted) highlightColor.copy(alpha = 0.72f) else palette.border.copy(alpha = 0.85f)
    val iconTint = if (highlighted) highlightColor else palette.textPrimary
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 4.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) highlightColor else palette.textSecondary,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
        if (!badge.isNullOrBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
                    .clip(CircleShape)
                    .background(highlightColor)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (highlightColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
                )
            }
        }
    }
}

@Composable
fun TerminalLogDialog(
    indicatorModels: List<IndicatorRenderModel>,
    alertEvents: List<AlertEventEntity>,
    onClearAlertEvents: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    var tabIdx by remember { mutableIntStateOf(0) } // 0 = Pine Console & Diagnostics, 1 = Alert Log
    val timeFmt = remember { java.text.SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()) }

    val pineEntries = remember(indicatorModels) {
        buildList {
            indicatorModels.forEach { m ->
                m.diagnostics.forEach { d ->
                    add(Triple("[${d.severity.name}] ${m.scriptTitle} L${d.line}", d.message, d.severity.name))
                }
                m.logs.forEach { l ->
                    add(Triple("[${l.level}] ${m.scriptTitle} #${l.barIndex}", l.message, l.level))
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Text(strings.menuTerminalLogTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terminal_log_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "${strings.menuPineConsoleTab} (${pineEntries.size})",
                        1 to "${strings.menuAlertHistoryTab} (${alertEvents.size})"
                    ).forEach { (idx, title) ->
                        val sel = tabIdx == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("log_tab_$idx")
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                .clickable { tabIdx = idx }
                                .padding(vertical = 7.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) palette.accent else palette.textSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (tabIdx == 0) {
                        if (pineEntries.isEmpty()) {
                            item(key = "empty_pine_logs") {
                                Text(strings.menuNoLogsHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        } else {
                            items(pineEntries) { (head, body, sev) ->
                                val col = when {
                                    sev.contains("ERR", true) -> palette.bear
                                    sev.contains("WARN", true) -> WarnOrange
                                    else -> InfoBlue
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, col.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(head, style = MaterialTheme.typography.labelSmall, color = col, fontWeight = FontWeight.Bold)
                                    Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    } else {
                        if (alertEvents.isEmpty()) {
                            item(key = "empty_alert_logs") {
                                Text(strings.noAlertsYet, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        } else {
                            items(alertEvents, key = { it.id }) { ev ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.card)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${ev.symbol} · ${ev.title}", style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                        Text(timeFmt.format(java.util.Date(ev.triggeredAtMs)), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    Text(ev.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    if (ev.webhookStatus.isNotBlank()) {
                                        Text("Webhook: ${ev.webhookStatus}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_terminal_log_btn")
            ) {
                Text(strings.goToDateApplyBtn.let { if (strings.language == AppLanguage.ES) "Cerrar" else "Close" }, color = palette.accent)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (tabIdx == 0 && pineEntries.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            val text = pineEntries.joinToString("\n") { "${it.first}: ${it.second}" }
                            clipboard.setText(AnnotatedString(text))
                            onNotifyMessage(strings.pineErrorCopiedMsg)
                        },
                        modifier = Modifier.testTag("copy_terminal_log_btn")
                    ) {
                        Text(strings.pineErrorCopyBtn, color = palette.accent)
                    }
                }
                if (tabIdx == 1 && alertEvents.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAlertEvents,
                        modifier = Modifier.testTag("clear_terminal_log_btn")
                    ) {
                        Text(strings.menuClearLogsBtn, color = palette.bear)
                    }
                }
            }
        }
    )
}

